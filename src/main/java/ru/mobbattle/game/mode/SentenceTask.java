package ru.mobbattle.game.mode;

import java.util.List;
import java.util.Objects;

/** Mode 1 task. Punctuation is deliberately not part of the validation contract. */
public record SentenceTask(String template, List<String> requiredConcepts, int blankCount) {
    public SentenceTask {
        Objects.requireNonNull(template);
        requiredConcepts = List.copyOf(requiredConcepts);
        if (blankCount < 1) throw new IllegalArgumentException("blankCount must be positive");
    }
}
