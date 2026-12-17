package ru.mobbattle.battle;

/**
 * Boundary for real voice input (Plasmo Voice / Simple Voice Chat + speech recognition).
 * No voice provider is integrated yet, so rap battles are unavailable: a typed text is never
 * accepted as a rap performance and a rap battle can never be won from text input.
 */
public final class VoiceGateway {
    private VoiceGateway() {}

    /** True only when a real voice capture + recognition provider is installed and verified. */
    public static boolean isAvailable() { return false; }
}
