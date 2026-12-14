package ru.mobbattle.game.mode;

public record RapStructure(int lineCount, int rhythmSlots, String rhymeTarget) {
    public RapStructure {
        if (lineCount < 2 || lineCount > 8) throw new IllegalArgumentException("lineCount must be 2..8");
        if (rhythmSlots < 4 || rhythmSlots > 8) throw new IllegalArgumentException("rhythmSlots must be 4..8");
        if (rhymeTarget == null || rhymeTarget.isBlank()) throw new IllegalArgumentException("rhymeTarget required");
    }
}
