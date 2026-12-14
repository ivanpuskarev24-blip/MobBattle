package ru.mobbattle.client;

import net.minecraft.client.Minecraft;

public final class ClientPacketHandler {
    private ClientPacketHandler() {}

    public static void handleNicknameStatus(boolean hasNickname, String nickname) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientNickname.set(hasNickname ? "MC" + nickname : "");
        if (hasNickname) {
            // Do not close an unrelated screen when the login status arrives. Only the
            // mandatory nickname screen is dismissed after the server confirms the save.
            if (minecraft.screen instanceof NicknameScreen) minecraft.setScreen(null);
        } else if (!(minecraft.screen instanceof NicknameScreen)) {
            minecraft.setScreen(new NicknameScreen());
        }
    }
}
