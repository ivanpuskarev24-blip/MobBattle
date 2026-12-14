package ru.mobbattle.game.mode;

import java.util.Arrays;
import java.util.Optional;

/** Shared server-side validation for cooperative and PvP rap answers. */
public final class RapAnswerValidator {
    private RapAnswerValidator() {}

    /**
     * Normalizes a rap answer to single-space-separated rhythm slots.
     * Every slot must contain at least one Unicode letter and be at most 48 UTF-16 chars.
     */
    public static Optional<String> normalize(String answer, RapStructure structure) {
        if (answer == null || structure == null || answer.isBlank()) return Optional.empty();
        String[] words = answer.strip().split("\\s+");
        if (words.length != structure.rhythmSlots() || words.length > 8
                || Arrays.stream(words).anyMatch(word -> word.length() > 48
                || word.codePoints().noneMatch(Character::isLetter))) {
            return Optional.empty();
        }
        return Optional.of(String.join(" ", words));
    }
}
