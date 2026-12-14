package ru.mobbattle.dialogue;

import ru.mobbattle.battle.Difficulty;

import java.util.Arrays;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Applies visible delivery mistakes to an otherwise complete authored verse.
 * The source library stays grammatically complete; only the mob's displayed
 * performance changes with difficulty.
 */
public final class RapPerformance {
    private static final int[] LINE_COUNTS = {2, 3, 4, 6, 8};

    private RapPerformance() { }

    /** Returns the difficulty-sized prefix with intentionally imperfect delivery. */
    public static String render(String[] authoredLines, Difficulty difficulty) {
        Objects.requireNonNull(authoredLines, "authoredLines");
        Objects.requireNonNull(difficulty, "difficulty");
        int level = difficulty.level();
        int expected = LINE_COUNTS[level - 1];
        if (authoredLines.length < expected) {
            throw new IllegalArgumentException("Not enough authored lines for difficulty " + level);
        }

        String[] displayed = Arrays.copyOf(authoredLines, expected);
        for (String line : displayed) {
            if (line == null || line.isBlank()) {
                throw new IllegalArgumentException("Authored rap lines must not be blank");
            }
        }

        switch (level) {
            case 1 -> {
                // Beginner: the mob hesitates and loses the rhyme ending twice.
                displayed[0] = omitLastWord(displayed[0]);
                displayed[0] = hesitate(displayed[0]);
                displayed[1] = omitLastWord(displayed[1]);
            }
            case 2 -> {
                // Noticeable but less frequent: one lost rhyme ending and one hesitation.
                displayed[1] = omitLastWord(displayed[1]);
                displayed[2] = hesitate(displayed[2]);
            }
            case 3 -> {
                // Intermediate: one isolated stumble at the end of the verse.
                displayed[3] = omitLastWord(displayed[3]);
            }
            case 4 -> {
                // Advanced: a rare hesitation, never a lost final word or rhyme marker.
                if (ThreadLocalRandom.current().nextInt(8) == 0) {
                    displayed[4] = hesitate(displayed[4]);
                }
            }
            case 5 -> {
                // Expert: clean, complete delivery.
            }
            default -> throw new IllegalStateException("Unsupported rap difficulty: " + level);
        }
        return String.join("\n", displayed);
    }

    private static String omitLastWord(String line) {
        String trimmed = line.stripTrailing();
        int separator = trimmed.lastIndexOf(' ');
        if (separator <= 0) {
            return "…";
        }
        String body = trimmed.substring(0, separator).stripTrailing()
                .replaceAll("[,.;:!?…]+$", "");
        return body.isBlank() ? "…" : body + "…";
    }

    private static String hesitate(String line) {
        String trimmed = line.stripLeading();
        if (trimmed.isEmpty()) return "Э-э…";
        return "Э-э… " + Character.toLowerCase(trimmed.charAt(0)) + trimmed.substring(1);
    }
}
