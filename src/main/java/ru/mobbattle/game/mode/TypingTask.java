package ru.mobbattle.game.mode;

import ru.mobbattle.battle.Difficulty;

public record TypingTask(String text, Difficulty difficulty, int timeLimitSeconds) {
    public TypingTask {
        if (text == null || text.isBlank()) throw new IllegalArgumentException("Typing text is required");
        if (timeLimitSeconds < 5) throw new IllegalArgumentException("Time limit is too short");
    }
}
