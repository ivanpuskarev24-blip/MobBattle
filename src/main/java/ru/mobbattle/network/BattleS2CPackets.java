package ru.mobbattle.network;

import net.minecraft.network.FriendlyByteBuf;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Client-bound packet payloads and their bounded wire codecs. Registration remains in BattleNetwork. */
public final class BattleS2CPackets {
    private BattleS2CPackets() {}

    public record BattleHudStateS2C(boolean active, UUID sessionId, String mode, String enemy, String difficulty,
                                   String turn, int cold, String task, List<String> rows, int sentenceScore,
                                   String evaluationStatus, String evaluationFeedback, int remainingSeconds, int rapSlots,
                                   int round, String phase, String mobLine) {
        static void encode(BattleHudStateS2C msg, FriendlyByteBuf buf) {
            buf.writeBoolean(msg.active);
            buf.writeUUID(msg.sessionId);
            buf.writeUtf(msg.mode, 32);
            buf.writeUtf(msg.enemy, 64);
            buf.writeUtf(msg.difficulty, 32);
            buf.writeUtf(msg.turn, 32);
            buf.writeInt(msg.cold);
            buf.writeUtf(msg.task, 3000);
            buf.writeVarInt(Math.min(msg.rows.size(), 4));
            for (int i = 0; i < Math.min(msg.rows.size(), 4); i++) buf.writeUtf(msg.rows.get(i), 160);
            buf.writeInt(msg.sentenceScore);
            buf.writeUtf(msg.evaluationStatus, 64);
            buf.writeUtf(msg.evaluationFeedback, 240);
            buf.writeVarInt(Math.max(0, Math.min(600, msg.remainingSeconds)));
            buf.writeVarInt(Math.max(0, Math.min(8, msg.rapSlots)));
            buf.writeVarInt(Math.max(0, Math.min(8, msg.round)));
            buf.writeUtf(msg.phase, 16);
            buf.writeUtf(msg.mobLine, 240);
        }
        static BattleHudStateS2C decode(FriendlyByteBuf buf) {
            boolean active = buf.readBoolean(); UUID sessionId = buf.readUUID(); String mode = buf.readUtf(32);
            String enemy = buf.readUtf(64); String difficulty = buf.readUtf(32);
            String turn = buf.readUtf(32); int cold = buf.readInt(); String task = buf.readUtf(3000);
            int count = Math.max(0, Math.min(4, buf.readVarInt()));
            List<String> rows = new ArrayList<>(); for (int i = 0; i < count; i++) rows.add(buf.readUtf(160));
            int score = buf.readInt(); String status = buf.readUtf(64); String feedback = buf.readUtf(240);
            int remaining = Math.max(0, Math.min(600, buf.readVarInt()));
            int rapSlots = Math.max(0, Math.min(8, buf.readVarInt()));
            int round = Math.max(0, Math.min(8, buf.readVarInt()));
            String phase = buf.readUtf(16);
            String mobLine = buf.readUtf(240);
            return new BattleHudStateS2C(active, sessionId, mode, enemy, difficulty, turn, cold, task, rows,
                    score, status, feedback, remaining, rapSlots, round, phase, mobLine);
        }
    }

    public record BattleResultsS2C(String title, List<String> rows) {
        static void encode(BattleResultsS2C msg, FriendlyByteBuf buf) {
            buf.writeUtf(msg.title, 80).writeVarInt(Math.min(8, msg.rows.size()));
            for (int i = 0; i < Math.min(8, msg.rows.size()); i++) buf.writeUtf(msg.rows.get(i), 100);
        }
        static BattleResultsS2C decode(FriendlyByteBuf buf) {
            String title = buf.readUtf(80); int count = Math.max(0, Math.min(8, buf.readVarInt()));
            List<String> rows = new ArrayList<>(); for (int i = 0; i < count; i++) rows.add(buf.readUtf(100));
            return new BattleResultsS2C(title, rows);
        }
    }

    public record AgeConsentPromptS2C(UUID sessionId, String hostCategory) {
        static void encode(AgeConsentPromptS2C msg, FriendlyByteBuf buf) {
            buf.writeUUID(msg.sessionId).writeUtf(msg.hostCategory, 16);
        }
        static AgeConsentPromptS2C decode(FriendlyByteBuf buf) {
            return new AgeConsentPromptS2C(buf.readUUID(), buf.readUtf(16));
        }
    }

    public record NicknameStatusS2C(boolean hasNickname, String nickname) {
        static void encode(NicknameStatusS2C msg, FriendlyByteBuf buf) {
            buf.writeBoolean(msg.hasNickname());
            buf.writeUtf(msg.nickname(), 5);
        }
        static NicknameStatusS2C decode(FriendlyByteBuf buf) {
            return new NicknameStatusS2C(buf.readBoolean(), buf.readUtf(5));
        }
    }

    public record PlayerSettingsS2C(String ageCategory, String preferredMode, boolean openScreen, boolean onboarding,
                                    boolean canConfigureAi, boolean aiConfigured, String judgeTier, boolean aiSkipped) {
        static void encode(PlayerSettingsS2C msg, FriendlyByteBuf buf) {
            buf.writeUtf(msg.ageCategory(), 16).writeUtf(msg.preferredMode(), 32).writeBoolean(msg.openScreen());
            buf.writeBoolean(msg.onboarding()).writeBoolean(msg.canConfigureAi()).writeBoolean(msg.aiConfigured());
            buf.writeUtf(msg.judgeTier(), 16).writeBoolean(msg.aiSkipped());
        }
        static PlayerSettingsS2C decode(FriendlyByteBuf buf) {
            return new PlayerSettingsS2C(buf.readUtf(16), buf.readUtf(32), buf.readBoolean(), buf.readBoolean(),
                    buf.readBoolean(), buf.readBoolean(), buf.readUtf(16), buf.readBoolean());
        }
    }
}
