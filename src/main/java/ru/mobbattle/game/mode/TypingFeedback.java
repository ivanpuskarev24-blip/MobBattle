package ru.mobbattle.game.mode;

import java.util.ArrayList;
import java.util.List;

/** Character-by-character display state for the speed-typing screen. */
public record TypingFeedback(List<CharacterState> characters, TypingMetrics metrics, boolean complete) {
    public enum State { UPCOMING, CORRECT, INCORRECT }
    public record CharacterState(char expected, char typed, State state) {}

    public TypingFeedback {
        characters = List.copyOf(characters);
    }

    public static TypingFeedback compare(String target, String input, long elapsedMillis) {
        String expected = target == null ? "" : target;
        String typed = input == null ? "" : input;
        List<CharacterState> states = new ArrayList<>(expected.length());
        int correct = 0;
        int incorrect = 0;
        for (int i = 0; i < expected.length(); i++) {
            if (i >= typed.length()) {
                states.add(new CharacterState(expected.charAt(i), '\0', State.UPCOMING));
            } else if (typed.charAt(i) == expected.charAt(i)) {
                states.add(new CharacterState(expected.charAt(i), typed.charAt(i), State.CORRECT));
                correct++;
            } else {
                states.add(new CharacterState(expected.charAt(i), typed.charAt(i), State.INCORRECT));
                incorrect++;
            }
        }
        // Extra characters beyond the target are counted as errors as well.
        for (int i = expected.length(); i < typed.length(); i++) {
            states.add(new CharacterState('\0', typed.charAt(i), State.INCORRECT));
            incorrect++;
        }
        return new TypingFeedback(states, new TypingMetrics(correct, incorrect, elapsedMillis),
                typed.length() >= expected.length());
    }
}
