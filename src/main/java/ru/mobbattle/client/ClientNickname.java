package ru.mobbattle.client;

public final class ClientNickname {
    private static String value = "";
    private ClientNickname() {}
    public static void set(String nickname) { value = nickname == null ? "" : nickname; }
    public static String get() { return value.isBlank() ? net.minecraft.network.chat.Component.translatable("hud.mobbattle.nickname_fallback").getString() : value; }
}
