package ru.mobbattle.battle;

public enum BattleMode {
    SENTENCE_COMPLETION("Составь предложение"),
    SPEED_TYPING("Перепечатка на скорость"),
    RAP_BATTLE("Рэп-батл");

    private final String displayName;
    BattleMode(String displayName) { this.displayName = displayName; }
    public String displayName() { return displayName; }
}
