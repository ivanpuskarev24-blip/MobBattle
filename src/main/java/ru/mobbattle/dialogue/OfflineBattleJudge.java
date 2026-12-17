package ru.mobbattle.dialogue;

import ru.mobbattle.ai.AiJudge;
import ru.mobbattle.game.mode.RapStructure;
import ru.mobbattle.game.mode.SentenceEvaluation;
import ru.mobbattle.game.mode.SentenceTask;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Deterministic, bounded local judge. Rap scoring is always local; sentence scoring is also used
 * when the remote judge is unavailable. It scores observable text features and does not claim
 * semantic, dictionary, stress or audio analysis.
 */
public final class OfflineBattleJudge {
    private static final Pattern WORD_PATTERN = Pattern.compile("[\\p{L}\\p{N}]+(?:[-‐‑‒][\\p{L}\\p{N}]+)*");
    private OfflineBattleJudge() {}

    /**
     * Deterministic text-only rap scoring. This is the primary rap judge, not merely an AI failover.
     * It estimates paired word endings, rhyme-target alignment, syllable balance, vocabulary
     * diversity and lexical callbacks. It cannot verify stress, grammar, meaning or the actual beat.
     */
    public static AiJudge.RapEvaluation evaluateRap(String transcript, String opponentText, RapStructure structure) {
        String safeAnswer = transcript == null ? "" : transcript.strip();
        List<String> words = tokens(safeAnswer);
        RapScoreBreakdown breakdown = analyzeRap(words, opponentText, structure);
        if (words.isEmpty()) {
            return new AiJudge.RapEvaluation(0, "Пустой ответ игрока",
                    "Нет заполненных позиций", "Нечего оценивать: отправь слова в ритм-позиции");
        }

        String verdict = breakdown.score() >= 85 ? "Рифмы звучат мощно"
                : breakdown.score() >= 70 ? "Сильная связная подача"
                : breakdown.score() >= 50 ? "Есть хороший потенциал"
                : "Рифмы надо усилить";
        String strengths = "Рифмы " + breakdown.rhyme() + "/100, слоговый баланс "
                + breakdown.rhythm() + "/100, разнообразие " + breakdown.originality()
                + "/100, переклички " + breakdown.response() + "/100 · позиции "
                + breakdown.usedSlots() + "/" + breakdown.requiredSlots();
        String errors;
        if (!breakdown.slotCountValid()) {
            errors = "Число слов не совпало с числом ритм-позиций";
        } else if (breakdown.repeatedWords() > 0) {
            errors = "Есть повторы слов: замени дубли новыми панчами";
        } else if (breakdown.rhyme() < 45) {
            errors = "Слабо связаны парные окончания и рифма с ориентиром «"
                    + safeTarget(structure) + "»";
        } else if (breakdown.rhythm() < 50) {
            errors = "Сильно различается примерное число слогов в позициях";
        } else if (breakdown.originality() < 60) {
            errors = "Добавь больше неповторяющихся слов и образов";
        } else if (breakdown.response() < 40 && opponentText != null && !opponentText.isBlank()) {
            errors = "Мало точных словесных перекличек с куплетом соперника";
        } else {
            errors = "Текстовая структура выглядит устойчиво";
        }
        errors += ". Оценка приблизительная: ударение, грамматика, смысл, произношение и бит не анализируются";
        double bad = AnswerQuality.badRatio(words);
        int finalScore = bad >= 0.25 ? Math.min(breakdown.score(), 15) : bad > 0 ? Math.min(breakdown.score(), 40) : breakdown.score();
        if (bad > 0) verdict = "Слова не осмысленны";
        return new AiJudge.RapEvaluation(finalScore, verdict, strengths, errors);
    }

    /** Observable score components for deterministic regression tests and diagnostics. */
    public record RapScoreBreakdown(int score, int rhyme, int rhythm, int originality, int response,
                                    int usedSlots, int requiredSlots, int repeatedWords,
                                    boolean slotCountValid) {}

    public static RapScoreBreakdown analyzeRap(String transcript, String opponentText, RapStructure structure) {
        return analyzeRap(tokens(transcript == null ? "" : transcript.strip()), opponentText, structure);
    }

    private static RapScoreBreakdown analyzeRap(List<String> words, String opponentText, RapStructure structure) {
        int slots = structure == null ? 0 : structure.rhythmSlots();
        if (words.isEmpty()) {
            return new RapScoreBreakdown(0, 0, 0, 0, 0, 0, slots, 0, false);
        }
        int repeated = repeatedWordCount(words);
        int rhyme = rhymeScore(words, structure == null ? "" : structure.rhymeTarget());
        int rhythm = rhythmScore(words);
        int originality = originalityScore(words);
        int response = responseScore(words, opponentText);
        boolean slotCountValid = structure != null && words.size() == slots;
        double diversity = diversity(words);
        int score = (int) Math.round(rhyme * 0.45 + rhythm * 0.20
                + originality * 0.20 + response * 0.15);
        if (diversity < 0.50) score = Math.min(score, 30);
        else if (diversity < 0.75) score = Math.min(score, 55);
        if (repeated > 0) score = Math.min(score, 55);
        if (!slotCountValid) score = Math.min(score, 20);
        score = Math.max(0, Math.min(100, score));
        return new RapScoreBreakdown(score, rhyme, rhythm, originality, response,
                words.size(), slots, repeated, slotCountValid);
    }

    public static SentenceEvaluation evaluateSentence(SentenceTask task, String answer) {
        return evaluateSentence(task, answer, "", ru.mobbattle.battle.Difficulty.LEVEL_1);
    }

    /**
     * Deterministic sentence judge used as the primary mode-1 evaluator. It checks the immutable
     * template skeleton, answer shape, obvious malformed tokens, lexical variety and a small
     * mob-theme vocabulary. It does not claim full Russian grammar, dictionary spelling or semantic
     * understanding; thematic vocabulary is a bonus and never a penalty.
     */
    public static SentenceEvaluation evaluateSentence(SentenceTask task, String answer,
                                                       String mobType, ru.mobbattle.battle.Difficulty difficulty) {
        String safe = answer == null ? "" : answer.strip();
        List<String> words = tokens(safe);
        TemplateInspection inspection = inspectTemplate(task, words);
        int repeatedNeighbours = 0;
        int suspiciousTokens = 0;
        for (int i = 0; i < words.size(); i++) {
            String normalized = normalize(words.get(i));
            if (normalized.matches(".*([а-я])\\1{3,}.*")) suspiciousTokens++;
            if (i > 0 && normalized.equals(normalize(words.get(i - 1)))) repeatedNeighbours++;
        }

        double badRatio = inspection.insertedWords().isEmpty() ? 1.0 : AnswerQuality.badRatio(inspection.insertedWords());
        boolean gibberish = !inspection.insertedWords().isEmpty() && badRatio > 0.0;
        boolean structureCorrect = inspection.matches() && !words.isEmpty() && repeatedNeighbours == 0;
        boolean spellingHeuristic = !inspection.insertedWords().isEmpty() && suspiciousTokens == 0 && !gibberish
                && inspection.insertedWords().stream().allMatch(w -> w.codePoints().anyMatch(Character::isLetter));
        boolean meaningPreserved = inspection.matches();
        double diversity = diversity(inspection.insertedWords());
        boolean original = inspection.matches() && !inspection.insertedWords().isEmpty()
                && diversity >= 0.50
                && uniqueCount(inspection.insertedWords()) >= Math.min(2, inspection.insertedWords().size());

        int longWords = 0;
        for (String word : inspection.insertedWords()) if (normalize(word).length() >= 7) longWords++;
        int themeHits = mobThemeHits(inspection.insertedWords(), mobType);
        int creativity = (int) Math.round(diversity * 45.0 + Math.min(longWords, 3) * 5.0
                + Math.min(themeHits, 2) * 12.5 + (original ? 8 : 0));
        int coldness = Math.max(0, Math.min(100, creativity));
        // Nonsense, random characters and keyboard smashes can never earn a competitive score.
        if (gibberish) coldness = Math.min(coldness, 10);

        int expected = difficulty == null ? (task == null ? 0 : task.blankCount())
                : ru.mobbattle.game.mode.SentenceTaskFactory.expectedBlankCount(difficulty);
        int level = difficulty == null ? 1 : difficulty.level();
        String mobName = safeMobId(mobType);
        String feedback = "Локальный судья · уровень " + level + ": каркас "
                + (meaningPreserved ? "сохранён" : "нарушен") + ", разнообразие "
                + Math.round(diversity * 100) + "%, тематические совпадения " + themeHits
                + ", пропусков " + inspection.insertedWords().size() + "/" + expected
                + ". Соперник: " + mobName + ". Пунктуация не оценивается; грамматика не разбирается полноценно, орфография — только эвристически, без словаря.";
        String verdict = gibberish ? "Слова не осмысленны" : !meaningPreserved ? "Шаблон нарушен" : !structureCorrect ? "Структура требует правки"
                : !spellingHeuristic ? "Проверь написание слов" : !original ? "Добавь разнообразия словам"
                : themeHits > 0 ? "Тема моба раскрыта" : "Предложение собрано";
        return new SentenceEvaluation(structureCorrect, spellingHeuristic, meaningPreserved,
                original, coldness, verdict, feedback);
    }

    /** Mob's target score: difficulty creates a clear 12–13 point ladder, temperament adds a small modifier. */
    public static int mobSentenceTargetScore(String mobType, ru.mobbattle.battle.Difficulty difficulty) {
        int level = difficulty == null ? 1 : difficulty.level();
        int[] ladder = {28, 40, 52, 64, 76};
        return Math.max(10, Math.min(95, ladder[Math.max(1, Math.min(5, level)) - 1]
                + mobChallengeModifier(mobType)));
    }

    public static int mobChallengeModifier(String mobType) {
        String id = safeMobId(mobType);
        if (Set.of("ender_dragon", "wither", "warden").contains(id)) return 10;
        if (Set.of("evoker", "witch", "vindicator", "pillager", "illusioner", "piglin_brute",
                "ravager", "shulker", "elder_guardian").contains(id)) return 6;
        if (Set.of("zombie", "zombie_villager", "zombified_piglin", "drowned", "husk",
                "skeleton", "stray", "wither_skeleton", "bogged", "creeper", "spider", "cave_spider",
                "phantom", "enderman", "blaze", "ghast", "piglin", "hoglin", "zoglin",
                "silverfish", "endermite", "slime", "magma_cube", "guardian").contains(id)) return 3;
        if (Set.of("villager", "wandering_trader", "allay", "axolotl", "bat", "bee", "camel",
                "cat", "chicken", "cod", "cow", "dolphin", "donkey", "fox", "frog", "glow_squid",
                "goat", "horse", "llama", "mooshroom", "mule", "ocelot", "panda", "parrot", "pig",
                "polar_bear", "pufferfish", "rabbit", "salmon", "sheep", "sniffer", "squid", "strider",
                "tadpole", "trader_llama", "tropical_fish", "turtle", "wolf").contains(id)) return -6;
        return 0;
    }

    private static int mobThemeHits(List<String> inserted, String mobType) {
        if (inserted == null || inserted.isEmpty()) return 0;
        String id = safeMobId(mobType);
        Set<String> themes = switch (id) {
            case "zombie", "zombie_villager", "husk", "drowned", "zombified_piglin", "wither_skeleton" ->
                    Set.of("нежить", "могила", "мозг", "ночь", "кости", "скелет", "кладбище", "зомби", "труп", "воскреш");
            case "skeleton", "stray" -> Set.of("кости", "стрела", "лук", "кость", "скелет", "выстрел", "прицел");
            case "creeper" -> Set.of("взрыв", "порох", "фитиль", "шип", "грохот", "крипер", "пепел");
            case "villager", "wandering_trader" -> Set.of("торг", "изумруд", "обмен", "товар", "деревн", "житель", "професс", "лам");
            case "witch" -> Set.of("зель", "колб", "яд", "котёл", "ведьм", "варево", "ингредиент");
            case "warden" -> Set.of("вибрац", "эхо", "запах", "тишин", "слух", "сонар", "варден");
            case "wither", "ender_dragon" -> Set.of("дракон", "визер", "кристалл", "край", "башн", "иссуш", "взрыв", "полёт");
            case "vindicator", "evoker", "pillager", "ravager" -> Set.of("топор", "набег", "рейд", "илладж", "щит", "деревн", "заклин", "призыв");
            case "wolf" -> Set.of("волк", "стая", "вой", "клык", "след", "охот", "поводок", "шерсть");
            case "piglin", "piglin_brute" -> Set.of("золот", "бастион", "пиглин", "обмен", "слиток", "незерит", "свин");
            case "enderman" -> Set.of("эндер", "взгляд", "телепорт", "блок", "край", "вода");
            case "spider", "cave_spider" -> Set.of("паук", "паутина", "яд", "нить", "лап", "полз");
            case "iron_golem", "snow_golem" -> Set.of("голем", "желез", "снег", "тыкв", "защит", "деревн");
            default -> Set.of();
        };
        int hits = 0;
        for (String word : inserted) {
            String token = normalize(word);
            if (token.length() < 3) continue;
            for (String theme : themes) {
                if (token.contains(theme) || theme.contains(token)) { hits++; break; }
            }
        }
        return hits;
    }

    private static String safeMobId(String mobType) {
        return mobType == null ? "unknown" : mobType.toLowerCase(Locale.ROOT)
                .replace("minecraft:", "").replace('-', '_').replaceAll("[^a-z0-9_]", "");
    }

    private static TemplateInspection inspectTemplate(SentenceTask task, List<String> answerWords) {
        if (task == null || answerWords == null) return new TemplateInspection(false, List.of());
        String[] parts = task.template().split("_____", -1);
        if (parts.length - 1 != task.blankCount()) return new TemplateInspection(false, List.of());
        List<String> inserted = new ArrayList<>();
        int cursor = 0;
        for (int partIndex = 0; partIndex < parts.length; partIndex++) {
            for (String anchor : tokens(parts[partIndex])) {
                if (cursor >= answerWords.size() || !normalize(anchor).equals(normalize(answerWords.get(cursor)))) {
                    return new TemplateInspection(false, List.copyOf(inserted));
                }
                cursor++;
            }
            if (partIndex < parts.length - 1) {
                if (cursor >= answerWords.size()) return new TemplateInspection(false, List.copyOf(inserted));
                inserted.add(answerWords.get(cursor++));
            }
        }
        return new TemplateInspection(cursor == answerWords.size(), List.copyOf(inserted));
    }

    private record TemplateInspection(boolean matches, List<String> insertedWords) {}

    private static int rhymeScore(List<String> words, String target) {
        if (words.size() < 2) return 0;
        int pairs = words.size() / 2;
        int matchedPairs = 0;
        for (int i = 0; i + 1 < words.size(); i += 2) {
            String first = normalize(words.get(i));
            String second = normalize(words.get(i + 1));
            if (!first.equals(second) && similarEnding(rhymeEnding(first), rhymeEnding(second))) {
                matchedPairs++;
            }
        }
        int pairScore = pairs == 0 ? 0 : (int) Math.round(100.0 * matchedPairs / pairs);

        String cleanTarget = normalize(target);
        int targetMatches = 0;
        int distinct = 0;
        Set<String> seen = new HashSet<>();
        if (!cleanTarget.isBlank()) {
            for (String word : words) {
                String normalized = normalize(word);
                if (!normalized.isBlank() && seen.add(normalized)) {
                    distinct++;
                    if (!normalized.equals(cleanTarget)
                            && similarEnding(rhymeEnding(normalized), rhymeEnding(cleanTarget))) {
                        targetMatches++;
                    }
                }
            }
        }
        int targetScore = distinct == 0 ? 0 : (int) Math.round(100.0 * targetMatches / distinct);
        return Math.max(0, Math.min(100, (int) Math.round(pairScore * 0.70 + targetScore * 0.30)));
    }

    private static int rhythmScore(List<String> words) {
        if (words.isEmpty()) return 0;
        int[] syllables = new int[words.size()];
        for (int i = 0; i < words.size(); i++) syllables[i] = Math.max(1, vowelCount(normalize(words.get(i))));

        int pairs = words.size() / 2;
        int pairFit = 0;
        for (int i = 0; i + 1 < syllables.length; i += 2) {
            int difference = Math.abs(syllables[i] - syllables[i + 1]);
            pairFit += difference <= 1 ? 100 : difference == 2 ? 70 : difference == 3 ? 40 : 15;
        }
        pairFit = pairs == 0 ? 50 : pairFit / pairs;

        double mean = 0;
        for (int value : syllables) mean += value;
        mean /= syllables.length;
        double variance = 0;
        for (int value : syllables) variance += (value - mean) * (value - mean);
        variance /= syllables.length;
        int globalBalance = Math.max(20, Math.min(100, 100 - (int) Math.round(Math.sqrt(variance) * 18)));
        return Math.max(0, Math.min(100, (int) Math.round(pairFit * 0.65 + globalBalance * 0.35)));
    }

    private static int originalityScore(List<String> words) {
        if (words.isEmpty()) return 0;
        double ratio = diversity(words);
        int repeated = repeatedWordCount(words);
        int lengthPenalty = 0;
        for (String word : words) {
            int length = normalize(word).length();
            if (length > 18) lengthPenalty += Math.min(8, length - 18);
        }
        return Math.max(0, Math.min(100, (int) Math.round(ratio * 100 - repeated * 10 - lengthPenalty)));
    }

    private static int responseScore(List<String> words, String opponentText) {
        if (opponentText == null || opponentText.isBlank()) return 50;
        Set<String> opponent = new HashSet<>();
        for (String token : tokens(opponentText)) {
            String normalized = normalize(token);
            if (normalized.length() >= 4) opponent.add(stem(normalized));
        }
        Set<String> consideredWords = new HashSet<>();
        int matches = 0;
        for (String word : words) {
            String normalized = normalize(word);
            if (normalized.length() < 4) continue;
            String root = stem(normalized);
            if (!consideredWords.add(root)) continue;
            if (opponent.contains(root)) matches++;
        }
        if (consideredWords.isEmpty()) return 25;
        return Math.min(100, 25 + (int) Math.round(75.0 * matches / consideredWords.size()));
    }

    private static int repeatedWordCount(List<String> words) {
        Set<String> seen = new HashSet<>();
        int repeated = 0;
        for (String word : words) {
            String normalized = normalize(word);
            if (!normalized.isBlank() && !seen.add(normalized)) repeated++;
        }
        return repeated;
    }

    private static String stem(String word) {
        // Deliberately small suffix list: catches common Russian inflections without claiming full morphology.
        String[] suffixes = {"ами", "ями", "ого", "ему", "ыми", "ими", "иях", "иях", "ать", "ять", "ить",
                "ого", "его", "ому", "ему", "ая", "яя", "ое", "ее", "ые", "ие", "ой", "ый", "ий",
                "ам", "ям", "ах", "ях", "ов", "ев", "ей", "ом", "ем", "у", "ю", "а", "я", "ы", "и", "е"};
        for (String suffix : suffixes) {
            if (word.length() > suffix.length() + 3 && word.endsWith(suffix)) return word.substring(0, word.length() - suffix.length());
        }
        return word;
    }

    private static String rhymeEnding(String word) {
        String clean = normalize(word);
        return clean.length() <= 2 ? clean : clean.substring(clean.length() - 2);
    }

    /** A lightweight orthographic proxy: stress and phonetic reductions are not available offline. */
    private static boolean similarEnding(String first, String second) {
        return first != null && second != null && first.length() == 2 && first.equals(second);
    }

    static List<String> tokens(String value) {
        if (value == null || value.isBlank()) return List.of();
        List<String> result = new ArrayList<>();
        Matcher matcher = WORD_PATTERN.matcher(value);
        while (matcher.find()) result.add(matcher.group());
        return List.copyOf(result);
    }

    private static double diversity(List<String> words) {
        if (words == null || words.isEmpty()) return 0.0;
        Set<String> unique = new HashSet<>();
        for (String word : words) {
            String normalized = normalize(word);
            if (!normalized.isBlank()) unique.add(normalized);
        }
        return (double) unique.size() / words.size();
    }

    private static int uniqueCount(List<String> words) {
        Set<String> unique = new HashSet<>();
        for (String word : words) unique.add(normalize(word));
        return unique.size();
    }

    private static String safeTarget(RapStructure structure) {
        return structure == null || structure.rhymeTarget() == null ? "заданием" : structure.rhymeTarget();
    }

    private static int vowelCount(String text) {
        int count = 0;
        for (int i = 0; i < text.length(); i++) {
            if ("аеёиоуыэюяaeiouy".indexOf(text.charAt(i)) >= 0) count++;
        }
        return count;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT).replace('ё', 'е').replaceAll("[^а-яa-z0-9]", "");
    }
}
