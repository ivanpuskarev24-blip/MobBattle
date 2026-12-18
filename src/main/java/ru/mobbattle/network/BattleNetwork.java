package ru.mobbattle.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.PacketDistributor;
import net.minecraft.server.level.ServerPlayer;
import java.util.List;
import java.util.UUID;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.simple.SimpleChannel;
import ru.mobbattle.MobBattle;
import ru.mobbattle.battle.BattleSession;
import ru.mobbattle.battle.PvpMatchSession;


/** Client-to-server requests. All identity and session checks use the authenticated sender. */
public final class BattleNetwork {
    private static final String PROTOCOL = "9";
    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(new ResourceLocation(MobBattle.MOD_ID, "main"))
            .networkProtocolVersion(() -> PROTOCOL)
            .clientAcceptedVersions(PROTOCOL::equals)
            .serverAcceptedVersions(PROTOCOL::equals)
            .simpleChannel();

    private static int packetId;

    private BattleNetwork() {}

    public static void register() {
        CHANNEL.messageBuilder(BattleC2SPackets.AgeConsentC2S.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(BattleC2SPackets.AgeConsentC2S::encode).decoder(BattleC2SPackets.AgeConsentC2S::decode)
                .consumerMainThread(BattleC2SPackets.AgeConsentC2S::handle).add();
        CHANNEL.messageBuilder(BattleC2SPackets.LeaveBattleC2S.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(BattleC2SPackets.LeaveBattleC2S::encode).decoder(BattleC2SPackets.LeaveBattleC2S::decode)
                .consumerMainThread(BattleC2SPackets.LeaveBattleC2S::handle).add();
        CHANNEL.messageBuilder(BattleC2SPackets.SubmitAnswerC2S.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(BattleC2SPackets.SubmitAnswerC2S::encode).decoder(BattleC2SPackets.SubmitAnswerC2S::decode)
                .consumerMainThread(BattleC2SPackets.SubmitAnswerC2S::handle).add();
        CHANNEL.messageBuilder(BattleS2CPackets.NicknameStatusS2C.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(BattleS2CPackets.NicknameStatusS2C::encode)
                .decoder(BattleS2CPackets.NicknameStatusS2C::decode)
                .consumerMainThread(BattleS2CHandlers::handleNicknameStatus).add();
        CHANNEL.messageBuilder(BattleC2SPackets.SetNicknameC2S.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(BattleC2SPackets.SetNicknameC2S::encode)
                .decoder(BattleC2SPackets.SetNicknameC2S::decode)
                .consumerMainThread(BattleC2SPackets.SetNicknameC2S::handle).add();
        CHANNEL.messageBuilder(BattleS2CPackets.AgeConsentPromptS2C.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(BattleS2CPackets.AgeConsentPromptS2C::encode).decoder(BattleS2CPackets.AgeConsentPromptS2C::decode)
                .consumerMainThread(BattleS2CHandlers::handleAgeConsentPrompt).add();
        CHANNEL.messageBuilder(BattleS2CPackets.BattleResultsS2C.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(BattleS2CPackets.BattleResultsS2C::encode).decoder(BattleS2CPackets.BattleResultsS2C::decode)
                .consumerMainThread(BattleS2CHandlers::handleBattleResults).add();
        CHANNEL.messageBuilder(BattleS2CPackets.BattleHudStateS2C.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(BattleS2CPackets.BattleHudStateS2C::encode).decoder(BattleS2CPackets.BattleHudStateS2C::decode)
                .consumerMainThread(BattleS2CHandlers::handleBattleHudState).add();

        CHANNEL.messageBuilder(BattleC2SPackets.RequestPlayerSettingsC2S.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(BattleC2SPackets.RequestPlayerSettingsC2S::encode)
                .decoder(BattleC2SPackets.RequestPlayerSettingsC2S::decode)
                .consumerMainThread(BattleC2SPackets.RequestPlayerSettingsC2S::handle).add();
        CHANNEL.messageBuilder(BattleC2SPackets.UpdatePlayerSettingsC2S.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(BattleC2SPackets.UpdatePlayerSettingsC2S::encode)
                .decoder(BattleC2SPackets.UpdatePlayerSettingsC2S::decode)
                .consumerMainThread(BattleC2SPackets.UpdatePlayerSettingsC2S::handle).add();
        CHANNEL.messageBuilder(BattleC2SPackets.SetAiSettingsC2S.class, packetId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(BattleC2SPackets.SetAiSettingsC2S::encode)
                .decoder(BattleC2SPackets.SetAiSettingsC2S::decode)
                .consumerMainThread(BattleC2SPackets.SetAiSettingsC2S::handle).add();
        CHANNEL.messageBuilder(BattleS2CPackets.PlayerSettingsS2C.class, packetId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(BattleS2CPackets.PlayerSettingsS2C::encode)
                .decoder(BattleS2CPackets.PlayerSettingsS2C::decode)
                .consumerMainThread(BattleS2CHandlers::handlePlayerSettings).add();
    }

    public static void syncBattleHud(BattleSession session, net.minecraft.server.MinecraftServer server) { BattleHudNetworkSync.syncBattleHud(session, server); }

    /** Synchronizes one shared PvP task and the two individual answers to both competitors. */
    public static void syncPvpHud(PvpMatchSession match, net.minecraft.server.MinecraftServer server) { BattleHudNetworkSync.syncPvpHud(match, server); }

    public static void hidePvpHud(PvpMatchSession match, net.minecraft.server.MinecraftServer server) { BattleHudNetworkSync.hidePvpHud(match, server); }

    public static void sendPvpHudHide(ServerPlayer player) { BattleHudNetworkSync.sendPvpHudHide(player); }

    public static void hideBattleHud(BattleSession session, net.minecraft.server.MinecraftServer server) { BattleHudNetworkSync.hideBattleHud(session, server); }

    static void sendHudHide(ServerPlayer player) { BattleHudNetworkSync.sendHudHide(player); }



    public static void showBattleResults(ServerPlayer player, String title, List<String> rows) {
        if (player == null) return;
        List<String> safeRows = rows == null ? List.of() : rows.stream().limit(8)
                .map(row -> row == null ? "" : row.replaceAll("[\\p{Cntrl}]", " ").substring(0,
                        Math.min(100, row.replaceAll("[\\p{Cntrl}]", " ").length())))
                .toList();
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new BattleS2CPackets.BattleResultsS2C(
                title == null ? "ИТОГИ БАТЛА" : title.substring(0, Math.min(80, title.length())), safeRows));
    }



    public static void requestPlayerSettings() {
        CHANNEL.sendToServer(new BattleC2SPackets.RequestPlayerSettingsC2S());
    }

    public static void updatePlayerSettings(String ageCategory, String preferredMode) {
        CHANNEL.sendToServer(new BattleC2SPackets.UpdatePlayerSettingsC2S(ageCategory, preferredMode));
    }

    public static void requestNicknameStatus(ServerPlayer player) {
        if (player == null) return;
        String nickname = player.getPersistentData().getString("mobbattle_nickname");
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new BattleS2CPackets.NicknameStatusS2C(!nickname.isBlank(), nickname));
    }

    static void sendPlayerSettings(ServerPlayer player, boolean openScreen) {
        sendPlayerSettings(player, openScreen, false);
    }

    /** First-run flow: nickname → age category → mode (→ AI setup for the server owner/operator). */
    public static void sendOnboarding(ServerPlayer player) {
        sendPlayerSettings(player, true, true);
    }

    /** Only the single-player owner or an operator may change the server-wide AI judge. */
    public static boolean canConfigureAi(ServerPlayer player) {
        if (player == null || player.getServer() == null) return false;
        return player.hasPermissions(2) || player.getServer().isSingleplayerOwner(player.getGameProfile());
    }

    static void sendPlayerSettings(ServerPlayer player, boolean openScreen, boolean onboarding) {
        if (player == null) return;
        ru.mobbattle.battle.PlayerBattleSettings settings = ru.mobbattle.battle.PlayerBattleSettings.load(player);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new BattleS2CPackets.PlayerSettingsS2C(settings.ageCategory().name(), settings.preferredMode().name(),
                        openScreen, onboarding, canConfigureAi(player), ru.mobbattle.ai.AiRuntimeSettings.configured(),
                        ru.mobbattle.ai.AiRuntimeSettings.tier().name(), ru.mobbattle.ai.AiRuntimeSettings.skipped()));
    }

    public static void submitAiSettings(String endpoint, String model, String key, String tier, boolean skipped) {
        CHANNEL.sendToServer(new BattleC2SPackets.SetAiSettingsC2S(endpoint, model, key, tier, skipped));
    }

    public static void submitNickname(String nickname) {
        CHANNEL.sendToServer(new BattleC2SPackets.SetNicknameC2S(nickname));
    }

    public static void submitAgeConsent(UUID sessionId, boolean accepted) {
        if (sessionId != null) CHANNEL.sendToServer(new BattleC2SPackets.AgeConsentC2S(sessionId, accepted));
    }

    public static void showAgeConsentPrompt(ServerPlayer player, UUID sessionId, ru.mobbattle.battle.AgeCategory hostCategory) {
        if (player == null || sessionId == null || hostCategory == null) return;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new BattleS2CPackets.AgeConsentPromptS2C(sessionId, hostCategory.label()));
    }



    public static void leaveBattle(UUID sessionId) {
        if (sessionId != null) CHANNEL.sendToServer(new BattleC2SPackets.LeaveBattleC2S(sessionId));
    }

    public static void submitAnswer(UUID sessionId, String answer) {
        if (sessionId != null && answer != null && answer.length() <= 512) {
            CHANNEL.sendToServer(new BattleC2SPackets.SubmitAnswerC2S(sessionId, answer));
        }
    }




}
