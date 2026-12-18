package ru.mobbattle.client;

import net.minecraft.client.Minecraft;
import ru.mobbattle.network.BattleS2CPackets;

/** Client-only implementation of server-to-client packet effects. Never reference from common initialization. */
public final class BattleS2CClientHandlers {
    private BattleS2CClientHandlers() {}

    public static void handleNicknameStatus(BattleS2CPackets.NicknameStatusS2C msg) {
        ClientPacketHandler.handleNicknameStatus(msg.hasNickname(), msg.nickname());
    }

    public static void handleAgeConsentPrompt(BattleS2CPackets.AgeConsentPromptS2C msg) {
        Minecraft.getInstance().setScreen(new AgeConsentScreen(msg.sessionId(), msg.hostCategory()));
    }

    public static void handleBattleResults(BattleS2CPackets.BattleResultsS2C msg) {
        Minecraft.getInstance().setScreen(new BattleResultsScreen(msg.title(), msg.rows()));
    }

    public static void handleBattleHudState(BattleS2CPackets.BattleHudStateS2C msg) {
        if (!msg.active()) {
            BattleHud.hide();
        } else {
            BattleHud.update(msg.sessionId(), msg.mode(), msg.enemy(), msg.difficulty(), msg.turn(), msg.cold(),
                    msg.task(), msg.rows(), msg.sentenceScore(), msg.evaluationStatus(),
                    msg.evaluationFeedback(), msg.remainingSeconds(), msg.rapSlots(),
                    msg.round(), msg.phase(), msg.mobLine());
        }
    }

    public static void handlePlayerSettings(BattleS2CPackets.PlayerSettingsS2C msg) {
        ClientAiState.canConfigure = msg.canConfigureAi();
        ClientAiState.configured = msg.aiConfigured();
        ClientAiState.skipped = msg.aiSkipped();
        ClientAiState.tier = msg.judgeTier();
        if (!msg.openScreen()) return; // a plain status refresh must not reopen the settings window
        Minecraft.getInstance().setScreen(msg.onboarding()
                ? new OnboardingScreen(msg.ageCategory(), msg.preferredMode())
                : new PlayerSettingsScreen(msg.ageCategory(), msg.preferredMode()));
    }
}
