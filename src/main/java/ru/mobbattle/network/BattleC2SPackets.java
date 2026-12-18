package ru.mobbattle.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import ru.mobbattle.battle.BattleCoordinator;
import ru.mobbattle.battle.BattleMode;
import ru.mobbattle.battle.BattleServerRuntime;
import ru.mobbattle.battle.PvpBattleRuntimeService;
import ru.mobbattle.battle.BattleSession;
import ru.mobbattle.battle.PvpMatchSession;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Client-to-server packet payloads and handlers.
 * Every operation derives identity from NetworkEvent.Context#getSender; no client-supplied UUID
 * is treated as an authenticated player identity.
 */
public final class BattleC2SPackets {
    private BattleC2SPackets() {}

    public record AgeConsentC2S(UUID sessionId, boolean accepted) {
        static void encode(AgeConsentC2S packet, FriendlyByteBuf buffer) {
            buffer.writeUUID(packet.sessionId());
            buffer.writeBoolean(packet.accepted());
        }

        static AgeConsentC2S decode(FriendlyByteBuf buffer) {
            return new AgeConsentC2S(buffer.readUUID(), buffer.readBoolean());
        }

        static void handle(AgeConsentC2S packet, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            ServerPlayer sender = context.getSender();
            if (sender != null) {
                context.enqueueWork(() -> {
                    BattleSession owned = BattleSessionAuthorization.ownedSession(sender, packet.sessionId());
                    if (owned == null) return;
                    BattleCoordinator coordinator = BattleServerRuntime.coordinator(sender.getServer());
                    if (coordinator.answerAgeConsent(packet.sessionId(), sender.getUUID(), packet.accepted(),
                            sender.getServer().overworld().getGameTime())) {
                        coordinator.byPlayer(sender.getUUID()).ifPresent(session -> {
                            BattleNetwork.syncBattleHud(session, sender.getServer());
                        });
                    } else {
                        BattleNetwork.sendHudHide(sender);
                    }
                });
            }
            context.setPacketHandled(true);
        }
    }

    public record LeaveBattleC2S(UUID sessionId) {
        static void encode(LeaveBattleC2S packet, FriendlyByteBuf buffer) {
            buffer.writeUUID(packet.sessionId());
        }

        static LeaveBattleC2S decode(FriendlyByteBuf buffer) {
            return new LeaveBattleC2S(buffer.readUUID());
        }

        static void handle(LeaveBattleC2S packet, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            ServerPlayer sender = context.getSender();
            if (sender != null) {
                context.enqueueWork(() -> {
                    BattleSession session = BattleSessionAuthorization.ownedSession(sender, packet.sessionId());
                    if (session != null) {
                        BattleCoordinator coordinator = BattleServerRuntime.coordinator(sender.getServer());
                        if (coordinator.leaveVoluntarily(packet.sessionId(), sender.getUUID())) {
                            BattleNetwork.sendHudHide(sender);
                            if (!session.participants().isEmpty()) {
                                BattleNetwork.syncBattleHud(session, sender.getServer());
                            }
                        } else {
                            BattleNotices.notify(sender, "Нельзя покинуть активный батл. Он завершается только победой или поражением.");
                        }
                    } else {
                        // PvP cannot be voluntarily abandoned; disconnect handling decides its result.
                        BattleNotices.notify(sender, "Нельзя покинуть PvP-матч до его завершения. Победитель определяется по результату.");
                    }
                });
            }
            context.setPacketHandled(true);
        }
    }

    public record SubmitAnswerC2S(UUID sessionId, String answer) {
        static void encode(SubmitAnswerC2S packet, FriendlyByteBuf buffer) {
            buffer.writeUUID(packet.sessionId());
            buffer.writeUtf(packet.answer(), 512);
        }

        static SubmitAnswerC2S decode(FriendlyByteBuf buffer) {
            return new SubmitAnswerC2S(buffer.readUUID(), buffer.readUtf(512));
        }

        static void handle(SubmitAnswerC2S packet, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            ServerPlayer sender = context.getSender();
            if (sender != null && packet.answer() != null && packet.answer().length() <= 512) {
                context.enqueueWork(() -> {
                    BattleSession owned = BattleSessionAuthorization.ownedSession(sender, packet.sessionId());
                    PvpMatchSession pvpForGuard = owned != null ? null : BattleServerRuntime.pvpMatches(sender.getServer())
                            .matchForPlayer(sender.getUUID()).orElse(null);
                    boolean rapAttempt = (owned != null && owned.mode() == BattleMode.RAP_BATTLE)
                            || (pvpForGuard != null && pvpForGuard.mode() == BattleMode.RAP_BATTLE);
                    if (rapAttempt && !ru.mobbattle.battle.VoiceGateway.isAvailable()) {
                        // A typed text is never a rap performance: no score, no win.
                        BattleNotices.notify(sender, "Рэп-батл требует голосового ввода. Текст не засчитывается.");
                        return;
                    }
                    if (owned != null) {
                        BattleCoordinator coordinator = BattleServerRuntime.coordinator(sender.getServer());
                        if (coordinator.submitAnswer(packet.sessionId(), sender.getUUID(), packet.answer(),
                                sender.getServer().overworld().getGameTime())) {
                            coordinator.byPlayer(sender.getUUID()).ifPresent(session -> {
                                BattleNetwork.syncBattleHud(session, sender.getServer());
                                if (session.mode() == BattleMode.SENTENCE_COMPLETION) {
                                    BattleServerRuntime.evaluateSentenceAnswer(sender.getServer(), session.id(), sender.getUUID());
                                } else if (session.mode() == BattleMode.RAP_BATTLE) {
                                    BattleServerRuntime.evaluateRapAnswer(sender.getServer(), session.id(), sender.getUUID());
                                }
                            });
                        } else {
                            String reason = owned.mode() == BattleMode.RAP_BATTLE
                                    ? "Ответ не принят: заполни каждую ритм-позицию ровно одним словом."
                                    : owned.mode() == BattleMode.SENTENCE_COMPLETION
                                    ? "Ответ не принят: напиши предложение целиком, ничего не пропуская и не меняя."
                                    : "Ответ не принят: сейчас не твой ход или ответ уже отправлен.";
                            BattleNotices.notify(sender, reason);
                        }
                        return;
                    }

                    PvpMatchSession match = BattleServerRuntime.pvpMatches(sender.getServer())
                            .matchForPlayer(sender.getUUID()).orElse(null);
                    if (match != null && match.id().equals(packet.sessionId())) {
                        if (match.submitAnswer(sender.getUUID(), packet.answer(),
                                sender.getServer().overworld().getGameTime())) {
                            BattleNetwork.syncPvpHud(match, sender.getServer());
                            PvpBattleRuntimeService.evaluatePvpAnswer(sender.getServer(), match.id(), sender.getUUID());
                        } else {
                            BattleNotices.notify(sender, match.mode() == BattleMode.RAP_BATTLE
                                            ? "PvP-ответ не принят: проверь число ритм-позиций."
                                            : "PvP-ответ не принят: проверь формат задания или время матча.");
                        }
                    }
                });
            }
            context.setPacketHandled(true);
        }
    }

    public record SetNicknameC2S(String nickname) {
        static void encode(SetNicknameC2S packet, FriendlyByteBuf buffer) {
            buffer.writeUtf(packet.nickname(), 5);
        }

        static SetNicknameC2S decode(FriendlyByteBuf buffer) {
            return new SetNicknameC2S(buffer.readUtf(5));
        }

        static void handle(SetNicknameC2S packet, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            ServerPlayer sender = context.getSender();
            if (sender != null) context.enqueueWork(() -> {
                PlayerNicknameService.SaveResult result = PlayerNicknameService.save(sender, packet.nickname());
                switch (result) {
                    case SAVED -> {
                        BattleNetwork.requestNicknameStatus(sender);
                        if (!ru.mobbattle.battle.PlayerBattleSettings.isOnboarded(sender)) BattleNetwork.sendOnboarding(sender);
                    }
                    case TAKEN -> BattleNotices.notify(sender, "Этот псевдоним уже занят. Выбери другой.");
                    case INVALID -> BattleNotices.notify(sender, "Ник должен содержать от 1 до 5 латинских букв, цифр или _.");
                }
            });
            context.setPacketHandled(true);
        }
    }

    public record RequestPlayerSettingsC2S() {
        static void encode(RequestPlayerSettingsC2S packet, FriendlyByteBuf buffer) {}
        static RequestPlayerSettingsC2S decode(FriendlyByteBuf buffer) { return new RequestPlayerSettingsC2S(); }

        static void handle(RequestPlayerSettingsC2S packet, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            ServerPlayer sender = context.getSender();
            if (sender != null) context.enqueueWork(() -> {
                if (PlayerSettingsService.isBusy(sender)) {
                    BattleNotices.notify(sender, "Настройки нельзя открывать во время батла.");
                    return;
                }
                BattleNetwork.sendPlayerSettings(sender, true);
            });
            context.setPacketHandled(true);
        }
    }

    public record UpdatePlayerSettingsC2S(String ageCategory, String preferredMode) {
        static void encode(UpdatePlayerSettingsC2S packet, FriendlyByteBuf buffer) {
            buffer.writeUtf(packet.ageCategory(), 16).writeUtf(packet.preferredMode(), 32);
        }

        static UpdatePlayerSettingsC2S decode(FriendlyByteBuf buffer) {
            return new UpdatePlayerSettingsC2S(buffer.readUtf(16), buffer.readUtf(32));
        }

        static void handle(UpdatePlayerSettingsC2S packet, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            ServerPlayer sender = context.getSender();
            if (sender != null) context.enqueueWork(() -> {
                PlayerSettingsService.SaveResult result = PlayerSettingsService.save(
                        sender, packet.ageCategory(), packet.preferredMode());
                switch (result) {
                    case SAVED -> {
                        ru.mobbattle.battle.PlayerBattleSettings.markOnboarded(sender);
                        BattleNotices.notify(sender, "Настройки Mob Battle сохранены.");
                        BattleNetwork.sendPlayerSettings(sender, false);
                    }
                    case BUSY -> {
                        BattleNotices.notify(sender, "Настройки нельзя менять во время батла.");
                        BattleNetwork.sendPlayerSettings(sender, false);
                    }
                    case INVALID -> {
                        BattleNotices.notify(sender, "Некорректные настройки Mob Battle.");
                        BattleNetwork.sendPlayerSettings(sender, false);
                    }
                }
            });
            context.setPacketHandled(true);
        }
    }

    /** AI judge setup from the in-game screen. Server owner / operator only; the key never goes back to clients. */
    public record SetAiSettingsC2S(String endpoint, String model, String key, String tier, boolean skipped) {
        static void encode(SetAiSettingsC2S p, FriendlyByteBuf buffer) {
            buffer.writeUtf(p.endpoint(), 300).writeUtf(p.model(), 100).writeUtf(p.key(), 300)
                    .writeUtf(p.tier(), 16).writeBoolean(p.skipped());
        }

        static SetAiSettingsC2S decode(FriendlyByteBuf buffer) {
            return new SetAiSettingsC2S(buffer.readUtf(300), buffer.readUtf(100), buffer.readUtf(300),
                    buffer.readUtf(16), buffer.readBoolean());
        }

        static void handle(SetAiSettingsC2S packet, Supplier<NetworkEvent.Context> contextSupplier) {
            NetworkEvent.Context context = contextSupplier.get();
            ServerPlayer sender = context.getSender();
            if (sender != null) context.enqueueWork(() -> {
                if (!BattleNetwork.canConfigureAi(sender)) {
                    BattleNotices.notify(sender, "ИИ-судью настраивает владелец сервера или оператор.");
                    return;
                }
                String endpoint = packet.endpoint().trim();
                if (!endpoint.isEmpty() && !endpoint.startsWith("http://") && !endpoint.startsWith("https://")) {
                    BattleNotices.notify(sender, "Адрес ИИ должен начинаться с http:// или https://");
                    BattleNetwork.sendPlayerSettings(sender, false);
                    return;
                }
                if (endpoint.startsWith("http://") && !ru.mobbattle.ai.AiRuntimeSettings.isLocal(endpoint)) {
                    BattleNotices.notify(sender, "Для внешнего ИИ нужен https:// (http разрешён только для локальной ИИ).");
                    BattleNetwork.sendPlayerSettings(sender, false);
                    return;
                }
                boolean skipped = packet.skipped();
                ru.mobbattle.ai.JudgeTier tier = skipped ? ru.mobbattle.ai.JudgeTier.FAST : ru.mobbattle.ai.JudgeTier.parse(packet.tier());
                ru.mobbattle.ai.AiRuntimeSettings.update(skipped ? "" : endpoint, skipped ? "" : packet.model(),
                        skipped ? "" : packet.key(), tier, skipped);
                BattleNotices.notify(sender, skipped ? "ИИ пропущен: судья — только быстрый, очки приблизительные."
                        : "ИИ-судья сохранён: " + tier.title() + ".");
                BattleNetwork.sendPlayerSettings(sender, false);
            });
            context.setPacketHandled(true);
        }
    }
}
