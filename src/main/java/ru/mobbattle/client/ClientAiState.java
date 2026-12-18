package ru.mobbattle.client;

/** Last AI-judge status received from the server (never contains the key). */
final class ClientAiState {
    static volatile boolean canConfigure;
    static volatile boolean configured;
    static volatile boolean skipped;
    static volatile String tier = "FAST";

    private ClientAiState() {}
}
