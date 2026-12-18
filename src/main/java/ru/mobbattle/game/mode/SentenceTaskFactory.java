package ru.mobbattle.game.mode;

import ru.mobbattle.battle.Difficulty;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

/** Deterministic mob-themed sentence templates with an exact blank count per difficulty. */
public final class SentenceTaskFactory {
    private static final List<String> LEVEL_1 = List.of(
            "_____ заметил следы @MOB@ возле _____.",
            "_____ услышал шаги @MOB@ за _____.",
            "Рядом с _____ появился @MOB@, и _____ отступил.",
            "Ночью _____ спрятался от @MOB@ за _____.",
            "_____ бросил _____ в сторону @MOB@.",
            "Возле _____ _____ встретил @MOB@.",
            "_____ не испугался @MOB@ и взял _____.",
            "Утром _____ нашёл _____ после встречи с @MOB@."
    );
    private static final List<String> LEVEL_2 = List.of(
            "Когда _____ увидел @MOB@ возле _____, он быстро _____.",
            "_____ приготовил _____, чтобы отвлечь @MOB@ от _____.",
            "После _____ @MOB@ оставил _____ возле _____.",
            "Чтобы победить @MOB@, _____ взял _____ и позвал _____.",
            "Сначала _____ посмотрел на @MOB@, потом _____ и наконец _____.",
            "_____ заманил @MOB@ к _____ и закрыл _____.",
            "Пока @MOB@ искал _____, _____ тихо унёс _____.",
            "На рассвете _____ принёс _____ тому, кто прогнал @MOB@ из _____."
    );
    private static final List<String> LEVEL_3 = List.of(
            "Хотя _____ предупредил _____ о @MOB@, _____ всё равно пошёл к _____.",
            "Когда _____ обнаружил _____ рядом с @MOB@, он позвал _____ и _____.",
            "_____ решил _____, потому что @MOB@ неожиданно появился возле _____ и _____.",
            "Пока @MOB@ бродил у _____, _____ собрал _____ и спрятал _____.",
            "_____ пообещал _____, что @MOB@ не тронет _____ и _____.",
            "Когда @MOB@ ушёл, _____ вернулся к _____, взял _____ и _____.",
            "_____ рассказал _____ историю про @MOB@, _____ и _____.",
            "Чтобы напугать @MOB@, _____ надел _____, достал _____ и крикнул _____."
    );
    private static final List<String> LEVEL_4 = List.of(
            "Если _____ заметит следы @MOB@ возле _____, он _____, предупредит _____ и заберёт _____.",
            "Несмотря на _____, _____ решил _____, пока @MOB@ находился возле _____ и наблюдал за _____.",
            "Когда _____ рассказал _____ о @MOB@, _____ предложил _____, а затем приготовил _____.",
            "Когда @MOB@ приблизился к _____, _____ схватил _____, позвал _____ и закрыл _____.",
            "_____ долго думал про _____, а @MOB@ тем временем _____, _____ и _____.",
            "Если @MOB@ придёт к _____, то _____ возьмёт _____, найдёт _____ и построит _____.",
            "Хотя @MOB@ был рядом, _____ не бросил _____, не забыл _____, не потерял _____ и не оставил _____.",
            "Пока _____ спорил с _____ о @MOB@, кто-то незаметно _____, _____ и _____."
    );
    private static final List<String> LEVEL_5 = List.of(
            "Хотя _____ утверждал, что _____ сможет перехитрить @MOB@, события показали: _____, _____ и _____ должны _____.",
            "Если _____ действительно _____, почему @MOB@, несмотря на _____, продолжал _____, _____ и _____?",
            "Тот, кто _____ ради _____, иногда забывает, что @MOB@ может _____, _____ и _____, пока _____ ищет выход.",
            "Если бы @MOB@ узнал, что _____ спрятал _____ под _____, он бы _____, _____ и _____.",
            "Когда _____ наконец понял, почему @MOB@ _____, он _____, _____, _____ и _____.",
            "Хотя все говорили, что _____ слишком _____, именно _____ заставил @MOB@ _____, _____ и _____.",
            "_____ рассчитывал на _____, но @MOB@ внезапно _____, _____, _____ и _____.",
            "Пусть @MOB@ _____ и _____, зато _____ всегда помнит о _____, _____ и _____."
    );

    private SentenceTaskFactory() {}

    /** Generic task retained for PvP and compatibility callers. */
    public static SentenceTask create(Difficulty difficulty) {
        return create(difficulty, "");
    }

    /** Mob encounter task: the challenged creature is embedded into the fixed sentence anchors. */
    public static SentenceTask create(Difficulty difficulty, String mobType) {
        return create(difficulty, mobType, ru.mobbattle.battle.AgeCategory.AGE_12);
    }

    /** Mob encounter task whose tone follows the age category (6+/12+/16+/18+). */
    public static SentenceTask create(Difficulty difficulty, String mobType, ru.mobbattle.battle.AgeCategory age) {
        List<String> agePool = SentenceAgeTemplates.pool(age, difficulty);
        List<String> pool = agePool != null ? agePool : switch (difficulty) {
            case LEVEL_1 -> LEVEL_1;
            case LEVEL_2 -> LEVEL_2;
            case LEVEL_3 -> LEVEL_3;
            case LEVEL_4 -> LEVEL_4;
            case LEVEL_5 -> LEVEL_5;
        };
        String mob = mobGenitive(mobType);
        String scene = ThreadLocalRandom.current().nextInt(3) == 0 ? null
                : MobSceneTemplates.template(mobType, age, difficulty, ThreadLocalRandom.current());
        String template = scene != null ? scene : pool.get(ThreadLocalRandom.current().nextInt(pool.size())).replace("@MOB@", mob);
        int blanks = countBlanks(template);
        int expected = difficulty.level() + 1;
        if (blanks != expected) throw new IllegalStateException("Sentence template has " + blanks
                + " blanks at level " + difficulty.level() + "; expected " + expected);
        return new SentenceTask(template, List.of(), blanks);
    }

    public static int expectedBlankCount(Difficulty difficulty) {
        return difficulty == null ? 0 : difficulty.level() + 1;
    }

    /** Stable nominative/genitive labels used only in fixed template text. */
    public static String mobGenitive(String mobType) {
        String id = mobType == null ? "" : mobType.toLowerCase(Locale.ROOT)
                .replace("minecraft:", "").replace('-', '_');
        return switch (id) {
            case "zombie", "drowned", "husk" -> "зомби";
            case "zombified_piglin" -> "зомбифицированного пиглина";
            case "zombie_villager" -> "зомби-жителя";
            case "zombie_horse" -> "зомби-лошади";
            case "skeleton", "stray", "wither_skeleton", "skeleton_horse" -> "скелета";
            case "creeper" -> "крипера";
            case "witch" -> "ведьмы";
            case "villager" -> "жителя";
            case "wandering_trader" -> "странствующего торговца";
            case "vindicator" -> "поборника";
            case "evoker" -> "вызывателя";
            case "illusioner" -> "иллюзиониста";
            case "vex" -> "досаждателя";
            case "warden" -> "вардена";
            case "wither" -> "визера";
            case "ender_dragon" -> "дракона Края";
            case "iron_golem" -> "железного голема";
            case "snow_golem" -> "снежного голема";
            case "spider", "cave_spider" -> "паука";
            case "phantom" -> "фантома";
            case "blaze" -> "ифрита";
            case "ghast" -> "гаста";
            case "piglin", "piglin_brute" -> "пиглина";
            case "ravager" -> "разорителя";
            case "wolf" -> "волка";
            case "slime" -> "слизня";
            case "magma_cube" -> "магмового куба";
            case "guardian", "elder_guardian" -> "стража";
            case "shulker" -> "шалкера";
            case "allay" -> "эйлая";
            case "axolotl" -> "аксолотля";
            case "bat" -> "летучей мыши";
            case "bee" -> "пчелы";
            case "bogged" -> "болотника";
            case "camel" -> "верблюда";
            case "cat" -> "кошки";
            case "chicken" -> "курицы";
            case "cod" -> "трески";
            case "cow" -> "коровы";
            case "dolphin" -> "дельфина";
            case "donkey" -> "осла";
            case "fox" -> "лисы";
            case "frog" -> "лягушки";
            case "glow_squid" -> "светящегося спрута";
            case "goat" -> "козы";
            case "hoglin" -> "хоглина";
            case "horse" -> "лошади";
            case "llama", "trader_llama" -> "ламы";
            case "mooshroom" -> "грибной коровы";
            case "mule" -> "мула";
            case "ocelot" -> "оцелота";
            case "panda" -> "панды";
            case "parrot" -> "попугая";
            case "pig" -> "свиньи";
            case "polar_bear" -> "белого медведя";
            case "pufferfish" -> "иглобрюха";
            case "rabbit" -> "кролика";
            case "salmon" -> "лосося";
            case "sheep" -> "овцы";
            case "silverfish" -> "чешуйницы";
            case "sniffer" -> "нюхача";
            case "squid" -> "спрута";
            case "strider" -> "лавомерки";
            case "tadpole" -> "головастика";
            case "tropical_fish" -> "тропической рыбы";
            case "turtle" -> "черепахи";
            default -> "противника";
        };
    }

    public static int countBlanks(String template) {
        if (template == null || template.isEmpty()) return 0;
        int count = 0;
        int at = 0;
        while ((at = template.indexOf("_____", at)) >= 0) {
            count++;
            at += 5;
        }
        return count;
    }

    private static final java.util.regex.Pattern TEMPLATE_TOKEN = java.util.regex.Pattern.compile(
            "_{5}|[\\p{L}\\p{N}]+(?:-[\\p{L}\\p{N}]+)*");
    private static final java.util.regex.Pattern ANSWER_TOKEN = java.util.regex.Pattern.compile(
            "[\\p{L}\\p{N}]+(?:-[\\p{L}\\p{N}]+)*");

    private static String foldWord(String word) {
        return word.toLowerCase(Locale.ROOT).replace('ё', 'е');
    }

    /**
     * Mode 1 input: the player writes the WHOLE sentence. The server keeps the mandatory (non-blank)
     * words of the template, requires every blank to be replaced by exactly one word and rejects missing,
     * extra, reordered or altered words. Punctuation, case and spacing are not validated.
     *
     * @return the canonical completed sentence, or {@code null} when the input is not acceptable
     */
    public static String parseFullSentence(String template, String sentence) {
        if (template == null || sentence == null) return null;
        java.util.List<String> expected = new java.util.ArrayList<>();
        java.util.regex.Matcher t = TEMPLATE_TOKEN.matcher(template);
        while (t.find()) expected.add(t.group());
        java.util.List<String> given = new java.util.ArrayList<>();
        java.util.regex.Matcher a = ANSWER_TOKEN.matcher(sentence);
        while (a.find()) given.add(a.group());
        if (expected.isEmpty() || expected.size() != given.size()) return null;
        java.util.List<String> blanks = new java.util.ArrayList<>();
        for (int i = 0; i < expected.size(); i++) {
            String want = expected.get(i);
            String have = given.get(i);
            if (want.equals("_____")) {
                if (have.codePoints().noneMatch(Character::isLetter)) return null;
                blanks.add(have);
            } else if (!foldWord(want).equals(foldWord(have))) {
                return null;
            }
        }
        return blanks.isEmpty() ? null : fill(template, String.join(" ", blanks));
    }

    /** Exactly one independently invented word per gap. Punctuation is intentionally ignored. */
    public static String fill(String template, String words) {
        if (template == null || words == null) return null;
        int expected = countBlanks(template);
        String trimmed = words.trim();
        if (expected == 0 || trimmed.isEmpty()) return null;
        String[] supplied = trimmed.split("\\s+");
        if (supplied.length != expected) return null;
        for (String word : supplied) {
            if (word.codePoints().noneMatch(Character::isLetter)
                    || word.codePoints().anyMatch(Character::isISOControl)) return null;
        }
        StringBuilder result = new StringBuilder();
        int from = 0;
        for (String word : supplied) {
            int gap = template.indexOf("_____", from);
            result.append(template, from, gap).append(word);
            from = gap + 5;
        }
        result.append(template.substring(from));
        return result.toString().replaceAll("\\s+", " ").trim();
    }
}
