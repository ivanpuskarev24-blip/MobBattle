import ru.mobbattle.ai.AiJudge;
import ru.mobbattle.battle.Difficulty;
import ru.mobbattle.battle.AgeCategory;
import ru.mobbattle.dialogue.MobDialogueLibrary;
import ru.mobbattle.dialogue.OfflineBattleJudge;
import ru.mobbattle.game.mode.RapStructure;
import ru.mobbattle.game.mode.SentenceTask;

import java.util.List;

/** Fast, Forge-independent regression checks for local dialogue and judge fallbacks. */
public final class OfflineFallbackSmoke {
    private static final int[] LINES = {2, 3, 4, 6, 8};
    private static final int[] SLOTS = {4, 5, 6, 7, 8};

    public static void main(String[] args) {
        if (MobDialogueLibrary.curatedMobCount() < 60) {
            throw new AssertionError("Expected curated vanilla dialogue profiles for common mobs");
        }
        if (MobDialogueLibrary.curatedRapMobCount() != MobDialogueLibrary.curatedMobCount()) {
            throw new AssertionError("Every registered vanilla mob must have a complete curated rap pack");
        }
        for (String mobId : MobDialogueLibrary.curatedMobIds()) {
            if (!MobDialogueLibrary.hasCuratedRapProfile("minecraft:" + mobId)) {
                throw new AssertionError("Missing curated rap profile for " + mobId);
            }
            for (Difficulty difficulty : Difficulty.values()) {
                if (MobDialogueLibrary.curatedRapVariantCount("minecraft:" + mobId, difficulty) != 2) {
                    throw new AssertionError("Expected two complete variants for " + mobId
                            + " level " + difficulty.level());
                }
                int level = difficulty.level() - 1;
                RapStructure structure = new RapStructure(LINES[level], SLOTS[level], "сила");
                java.util.Set<String> selectedVariants = new java.util.HashSet<>();
                for (int attempt = 0; attempt < 32; attempt++) {
                    selectedVariants.add(MobDialogueLibrary.rapVerse("minecraft:" + mobId, difficulty, structure));
                }
                if (selectedVariants.size() < 2 || selectedVariants.size() > 4) {
                    throw new AssertionError("Both authored rap variants must be selectable (with at most one rare delivery variation) for " + mobId
                            + " level " + difficulty.level());
                }
            }
        }

        for (String mobId : MobDialogueLibrary.curatedMobIds()) {
            for (Difficulty difficulty : Difficulty.values()) {
                int level = difficulty.level() - 1;
                RapStructure structure = new RapStructure(LINES[level], SLOTS[level], "сила");
                String verse = MobDialogueLibrary.rapVerse("minecraft:" + mobId, difficulty, structure);
                String[] lines = verse.split("\\n");
                if (lines.length != structure.lineCount()) {
                    throw new AssertionError("Wrong line count for " + mobId + " level " + difficulty.level());
                }
                if (verse.length() > 3000 || verse.isBlank()) {
                    throw new AssertionError("Invalid fallback verse length/content for " + mobId);
                }
                for (String line : lines) {
                    if (line.length() > 110 || line.trim().split("\\s+").length < 3) {
                        throw new AssertionError("Fallback verse line violates server display bounds for " + mobId);
                    }
                }
                assertRapDelivery(verse, difficulty, mobId, AgeCategory.AGE_6);
                if (difficulty.level() >= 3 && !ru.mobbattle.dialogue.AgeRapLibrary.hasHandcraftedVerses(mobId)) {
                    int pairs = lines.length / 2;
                    int matchedPairs = 0;
                    for (int pair = 0; pair < lines.length; pair += 2) {
                        if (rhymeTail(lines[pair]).equals(rhymeTail(lines[pair + 1]))) matchedPairs++;
                    }
                    if (matchedPairs < (pairs + 1) / 2) {
                        throw new AssertionError("Too few paired end-rhymes at level " + difficulty.level() + " for " + mobId);
                    }
                }
                if (MobDialogueLibrary.opening("minecraft:" + mobId, difficulty).isBlank()
                        || MobDialogueLibrary.closing("minecraft:" + mobId, difficulty, true).isBlank()
                        || MobDialogueLibrary.reaction("minecraft:" + mobId, difficulty, 75).isBlank()) {
                    throw new AssertionError("Dialogue stage missing for " + mobId + " level " + difficulty.level());
                }
            }
        }

        String[] ageBatch = {
                "zombie", "drowned", "husk", "stray", "wither_skeleton", "phantom", "spider", "cave_spider", "enderman", "shulker",
                "blaze", "ghast", "piglin", "hoglin", "evoker", "vindicator", "pillager", "ravager", "vex", "illusioner",
                "zombie_villager", "zombified_piglin", "skeleton", "bogged", "creeper", "silverfish", "endermite", "magma_cube", "piglin_brute", "zoglin",
                "ender_dragon", "wither", "warden", "witch", "guardian", "elder_guardian", "dolphin", "turtle", "squid", "glow_squid",
                "cod", "salmon", "pufferfish", "tropical_fish", "axolotl", "cow", "mooshroom", "sheep", "pig", "chicken",
                "rabbit", "horse", "donkey", "mule", "llama", "trader_llama", "wolf", "cat", "ocelot", "fox",
                "goat", "bee", "polar_bear", "panda", "parrot", "bat", "frog", "tadpole", "allay", "villager",
                "wandering_trader", "iron_golem", "snow_golem", "strider", "camel", "sniffer", "skeleton_horse", "zombie_horse", "slime"};
        int handcraftedFound = 0;
        for (String mobId : ageBatch) {
            if (ru.mobbattle.dialogue.AgeRapLibrary.hasHandcraftedVerses(mobId)) handcraftedFound++;
        }
        if (ru.mobbattle.dialogue.AgeRapLibrary.handcraftedMobCount() != 79 || handcraftedFound != 79) {
            throw new AssertionError("Expected exactly 79 distinct handcrafted age-rap profiles; found " + handcraftedFound);
        }
        if (ru.mobbattle.dialogue.AgeRapLibrary.supportedMobCount() != 79) {
            throw new AssertionError("Eight age-authored batches must contain exactly seventy-nine mob profiles");
        }
        for (String mobId : ageBatch) {
            for (AgeCategory age : AgeCategory.values()) {
                for (Difficulty difficulty : Difficulty.values()) {
                    int level = difficulty.level() - 1;
                    RapStructure structure = new RapStructure(LINES[level], SLOTS[level], "сила");
                    java.util.Set<String> ageVariants = new java.util.HashSet<>();
                    for (int attempt = 0; attempt < 40; attempt++) {
                        String verse = MobDialogueLibrary.rapVerse("minecraft:" + mobId, difficulty, structure, age);
                        ageVariants.add(verse);
                        String[] ageLines = verse.split("\\n");
                        if (ageLines.length != structure.lineCount() || verse.length() > 3000) {
                            throw new AssertionError("Age rap line count/length invalid for " + mobId + " " + age);
                        }
                        assertRapDelivery(verse, difficulty, mobId, age);
                        for (String line : ageLines) {
                            if (line.length() > 110 || line.trim().split("\\s+").length < 3) {
                                throw new AssertionError("Age rap line violates display bounds for " + mobId + " " + age);
                            }
                        }
                    }
                    if (ageVariants.size() < 2 || ageVariants.size() > 4
                            || ru.mobbattle.dialogue.AgeRapLibrary.variantCount(mobId, age, difficulty) != 2) {
                        throw new AssertionError("Expected two age-specific variants for " + mobId + " " + age
                                + " level " + difficulty.level());
                    }
                }
            }
            for (Difficulty difficulty : Difficulty.values()) {
                int level = difficulty.level() - 1;
                RapStructure structure = new RapStructure(LINES[level], SLOTS[level], "сила");
                String child = MobDialogueLibrary.rapVerse("minecraft:" + mobId, difficulty, structure, AgeCategory.AGE_6);
                String teen = MobDialogueLibrary.rapVerse("minecraft:" + mobId, difficulty, structure, AgeCategory.AGE_16);
                String adult = MobDialogueLibrary.rapVerse("minecraft:" + mobId, difficulty, structure, AgeCategory.AGE_18);
                String preteen = MobDialogueLibrary.rapVerse("minecraft:" + mobId, difficulty, structure, AgeCategory.AGE_12);
                boolean adultMarkerVisible = adult.toLowerCase(java.util.Locale.ROOT)
                        .matches("(?s).*(бляд|пизд|разъеб|сран|бух|самогон|похмел|флирт|любовник).*");
                if (child.equals(adult) || !adultMarkerVisible) {
                    throw new AssertionError("Age categories must use distinct authored wording and keep the adult 18+ marker visible for " + mobId);
                }
                if (child.toLowerCase(java.util.Locale.ROOT).matches("(?s).*(бляд|пизд|разъеб|бух|самогон|похмел).*")
                        || preteen.toLowerCase(java.util.Locale.ROOT).matches("(?s).*(бляд|пизд|разъеб).*")
                        || teen.equals(preteen) || teen.equals(adult)) {
                    throw new AssertionError("Age separation leaked adult wording or collapsed categories for " + mobId);
                }
            }
        }

        // Extra mob-specific line-length coverage: passive/ambient mobs use 4-line
        // test prefixes, ordinary hostile/defensive mobs use 6, and the three
        // boss-like encounters use 8. This is a regression fixture only; the
        // live battle progression still chooses length from Difficulty.
        java.nio.file.Path linePolicyPath = args.length > 0
                ? java.nio.file.Path.of(args[0]) : java.nio.file.Path.of("tools/rap-line-policy.tsv");
        java.util.Map<String, Integer> linePolicy;
        try {
            linePolicy = RapLinePolicy.load(linePolicyPath);
        } catch (java.io.IOException exception) {
            throw new AssertionError("Cannot load mob-specific rap line policy", exception);
        }
        java.util.Set<String> canonicalMobs = new java.util.HashSet<>(MobDialogueLibrary.curatedMobIds());
        if (!linePolicy.keySet().equals(canonicalMobs)) {
            throw new AssertionError("4/6/8 rap line policy must cover each canonical mob exactly once");
        }
        int fourLineMobs = 0;
        int sixLineMobs = 0;
        int eightLineMobs = 0;
        for (String mobId : canonicalMobs) {
            int expectedLineCount = linePolicy.get(mobId);
            int targetLevel = switch (expectedLineCount) {
                case 4 -> 3;
                case 6 -> 4;
                case 8 -> 5;
                default -> throw new AssertionError("Unsupported mob-specific line target for " + mobId);
            };
            if (expectedLineCount == 4) fourLineMobs++;
            else if (expectedLineCount == 6) sixLineMobs++;
            else eightLineMobs++;
            Difficulty targetDifficulty = Difficulty.fromLevel(targetLevel);
            RapStructure targetStructure = new RapStructure(expectedLineCount, SLOTS[targetLevel - 1], "сила");
            for (AgeCategory age : AgeCategory.values()) {
                java.util.Set<String> variants = new java.util.HashSet<>();
                for (int attempt = 0; attempt < 64; attempt++) {
                    String verse = MobDialogueLibrary.rapVerse("minecraft:" + mobId, targetDifficulty,
                            targetStructure, age);
                    if (verse.split("\\n").length != expectedLineCount) {
                        throw new AssertionError("Wrong mob-specific line count for " + mobId + " " + age);
                    }
                    variants.add(verse);
                }
                if (variants.size() < 2 || variants.size() > 4) {
                    throw new AssertionError("Both variants must work at the mob-specific "
                            + expectedLineCount + "-line target (with at most one rare delivery variation) for " + mobId + " " + age);
                }
            }
        }
        if (fourLineMobs != 36 || sixLineMobs != 40 || eightLineMobs != 3) {
            throw new AssertionError("Unexpected mob-specific 4/6/8 line distribution: "
                    + fourLineMobs + "/" + sixLineMobs + "/" + eightLineMobs);
        }
        int advancedHesitations = 0;
        RapStructure advancedStructure = new RapStructure(6, 7, "сила");
        for (int attempt = 0; attempt < 512; attempt++) {
            String verse = MobDialogueLibrary.rapVerse("minecraft:zombie", Difficulty.LEVEL_4,
                    advancedStructure, AgeCategory.AGE_6);
            if (java.util.Arrays.stream(verse.split("\\n")).anyMatch(line -> line.startsWith("Э-э… "))) {
                advancedHesitations++;
            }
        }
        if (advancedHesitations < 30 || advancedHesitations > 100) {
            throw new AssertionError("Level 4 hesitation should remain rare (roughly 1 in 8); observed "
                    + advancedHesitations + "/512");
        }
        System.out.println("Mob-specific rap line policy: PASS (" + fourLineMobs + " mobs x 4 lines; "
                + sixLineMobs + " mobs x 6 lines; " + eightLineMobs
                + " bosses x 8 lines; all age categories and both variants)");

        String moddedVerse = MobDialogueLibrary.rapVerse("examplemod:crystal_dragon", Difficulty.LEVEL_5,
                new RapStructure(8, 8, "сила"));
        if (moddedVerse.split("\\n").length != 8 || !MobDialogueLibrary.mobName("examplemod:crystal_dragon").contains("дракон")) {
            throw new AssertionError("Modded mob archetype fallback failed");
        }

        java.util.Map<String, String> shortVerdicts = java.util.Map.of(
                "Рифмы", "Рифмы звучат мощно",
                "Слова", "Слова звучат мощно",
                "Ритм", "Ритм звучит мощно",
                "Фраза", "Фраза звучит мощно",
                "Стих", "Стих звучит мощно",
                "Строки", "Строки звучат мощно"
        );
        shortVerdicts.forEach((input, expected) -> {
            String actual = AiJudge.exactlyThreeWords(input);
            if (!expected.equals(actual) || actual.split("\\s+").length != 3) {
                throw new AssertionError("Short verdict agreement/word count failed for " + input
                        + ": expected '" + expected + "', got '" + actual + "'");
            }
        });
        if (!"Это звучит мощно".equals(AiJudge.exactlyThreeWords("Неизвестно"))) {
            throw new AssertionError("Unknown one-word verdict must use neutral grammatical wording");
        }
        System.out.println("Short judge verdict grammar: PASS (6 known labels + neutral fallback)");

        AiJudge.RapEvaluation rap = OfflineBattleJudge.evaluateRap("сила игра победа дорога", "мой дракон хранит огонь", 
                new RapStructure(2, 4, "сила"));
        if (rap.coldness() < 0 || rap.coldness() > 100 || rap.verdict().split("\\s+").length != 3) {
            throw new AssertionError("Invalid local rap verdict");
        }
        SentenceTask sentenceTask = new SentenceTask("_____ встретил _____ возле дома", List.of(), 2);
        var sentence = OfflineBattleJudge.evaluateSentence(sentenceTask, "воин, встретил друга! возле дома.");
        if (sentence.serverScore() < 0 || sentence.serverScore() > 100
                || sentence.verdict().split("\\s+").length != 3 || !sentence.meaningPreserved()) {
            throw new AssertionError("Valid filled template should preserve all fixed anchors");
        }
        var changedTemplate = OfflineBattleJudge.evaluateSentence(sentenceTask, "воин атаковал врага возле дома");
        if (changedTemplate.meaningPreserved() || changedTemplate.passed()) {
            throw new AssertionError("Local sentence judge must reject answers that alter fixed template words");
        }
        for (Difficulty difficulty : Difficulty.values()) {
            int expectedBlanks = difficulty.level() + 1;
            for (String mob : List.of("zombie", "witch", "warden", "villager", "ender_dragon")) {
                for (int attempt = 0; attempt < 30; attempt++) {
                    SentenceTask themedTask = ru.mobbattle.game.mode.SentenceTaskFactory.create(difficulty, mob);
                    if (themedTask.blankCount() != expectedBlanks
                            || ru.mobbattle.game.mode.SentenceTaskFactory.countBlanks(themedTask.template()) != expectedBlanks
                            || !themedTask.template().contains(ru.mobbattle.game.mode.SentenceTaskFactory.mobGenitive(mob))) {
                        throw new AssertionError("Mob-themed sentence task has wrong blank count or misses mob theme: " + mob + " L" + difficulty.level());
                    }
                }
            }
        }
        int[] expectedMobTargets = {22, 34, 46, 58, 70};
        for (Difficulty difficulty : Difficulty.values()) {
            int score = OfflineBattleJudge.mobSentenceTargetScore("villager", difficulty);
            if (score != expectedMobTargets[difficulty.level() - 1]) {
                throw new AssertionError("Sentence mob target ladder changed unexpectedly at level " + difficulty.level());
            }
        }
        if (OfflineBattleJudge.mobSentenceTargetScore("warden", Difficulty.LEVEL_5)
                <= OfflineBattleJudge.mobSentenceTargetScore("villager", Difficulty.LEVEL_5)) {
            throw new AssertionError("Boss-like mobs must set a higher sentence target than peaceful villagers");
        }
        var themedJudge = OfflineBattleJudge.evaluateSentence(
                new SentenceTask("_____ заметил _____ возле _____.", List.of(), 3),
                "смельчак заметил ведьмоборца возле болота", "witch", Difficulty.LEVEL_1);
        var neutralJudge = OfflineBattleJudge.evaluateSentence(
                new SentenceTask("_____ заметил _____ возле _____.", List.of(), 3),
                "смельчак заметил ведьмоборца возле болота", "villager", Difficulty.LEVEL_1);
        if (themedJudge.serverScore() <= neutralJudge.serverScore()
                || !themedJudge.feedback().contains("тематические совпадения")) {
            throw new AssertionError("Mob-aware local judge must reward matching thematic vocabulary transparently");
        }
        for (Difficulty difficulty : Difficulty.values()) {
            if (ru.mobbattle.game.mode.TypingTaskFactory.promptCount(difficulty) < 20
                    || ru.mobbattle.game.mode.TypingTaskFactory.distinctPromptCount(difficulty)
                    != ru.mobbattle.game.mode.TypingTaskFactory.promptCount(difficulty)) {
                throw new AssertionError("Typing prompt pool must contain at least twenty unique prompts per level");
            }
        }

        RapStructure rhymeStructure = new RapStructure(2, 4, "пора");
        int coherentRhyme = OfflineBattleJudge.evaluateRap("игра гора жара пора", "", rhymeStructure).coldness();
        int unrelatedWords = OfflineBattleJudge.evaluateRap("кот лес дом свет", "", rhymeStructure).coldness();
        int repeatedWordSpam = OfflineBattleJudge.evaluateRap("победа победа победа победа", "", rhymeStructure).coldness();
        if (coherentRhyme <= unrelatedWords || repeatedWordSpam >= 40) {
            throw new AssertionError("Offline rap judge must reward distinct rhymes and cap repeated-word spam");
        }
        var strongBreakdown = OfflineBattleJudge.analyzeRap("игра гора жара пора", "", rhymeStructure);
        var weakBreakdown = OfflineBattleJudge.analyzeRap("кот лес дом свет", "", rhymeStructure);
        if (!strongBreakdown.slotCountValid() || strongBreakdown.rhyme() <= weakBreakdown.rhyme()
                || strongBreakdown.score() <= weakBreakdown.score()) {
            throw new AssertionError("Local rap rubric must reward paired endings and target-rhyme alignment");
        }
        var repeatedBreakdown = OfflineBattleJudge.analyzeRap("победа победа победа победа", "", rhymeStructure);
        if (repeatedBreakdown.repeatedWords() != 3 || repeatedBreakdown.score() > 30) {
            throw new AssertionError("Repeated-word spam must be counted and capped");
        }
        var wrongSlotCount = OfflineBattleJudge.analyzeRap("игра гора", "", rhymeStructure);
        if (wrongSlotCount.slotCountValid() || wrongSlotCount.score() > 20) {
            throw new AssertionError("A rap answer with the wrong number of slots must receive a strict score cap");
        }
        var emptyRap = OfflineBattleJudge.analyzeRap("", "", rhymeStructure);
        if (emptyRap.slotCountValid() || emptyRap.score() != 0) {
            throw new AssertionError("An empty rap answer must never be treated as a valid slot submission");
        }
        var matchedReply = OfflineBattleJudge.analyzeRap("ветер холодный снег игра", "холодный ветер, тёмная дорога", rhymeStructure);
        var unmatchedReply = OfflineBattleJudge.analyzeRap("крыша поляна огонь перо", "холодный ветер, тёмная дорога", rhymeStructure);
        if (matchedReply.response() <= unmatchedReply.response()) {
            throw new AssertionError("Local rap judge must reward explicit lexical callbacks to the opponent");
        }
        var evenRhythm = OfflineBattleJudge.analyzeRap("пора игра гора жара", "", rhymeStructure);
        var unevenRhythm = OfflineBattleJudge.analyzeRap("пора великолепно удивительный гром", "", rhymeStructure);
        if (evenRhythm.rhythm() <= unevenRhythm.rhythm()) {
            throw new AssertionError("Syllable-balance rubric must distinguish even and uneven slot lengths");
        }
        if (OfflineBattleJudge.evaluateRap("игра гора жара пора", "", rhymeStructure).verdict().split("\\s+").length != 3) {
            throw new AssertionError("The local rap judge must return a three-word verdict");
        }

        var rapSession = new ru.mobbattle.battle.BattleSession(java.util.UUID.randomUUID(), "minecraft:zombie",
                ru.mobbattle.battle.BattleMode.RAP_BATTLE, ru.mobbattle.battle.AgeCategory.AGE_6, Difficulty.LEVEL_3);
        String localVerse = MobDialogueLibrary.rapVerse("minecraft:zombie", Difficulty.LEVEL_3, rapSession.rapStructure());
        if (!rapSession.setMobRapText(localVerse)) throw new AssertionError("Authored local verse did not pass server format validation");
        String retainedVerse = rapSession.mobRapText();
        if (rapSession.setMobRapText("AI returned a single invalid line") || !rapSession.mobRapText().equals(retainedVerse)) {
            throw new AssertionError("Invalid AI verse must not replace the authored local fallback");
        }
        if (rapSession.setMobRapText(String.join("\n", java.util.Collections.nCopies(4, "x".repeat(111) + " words here")))
                || !rapSession.mobRapText().equals(retainedVerse)) {
            throw new AssertionError("Oversized AI verse line must not replace the authored local fallback");
        }
        System.out.println("OfflineFallbackSmoke: PASS (" + MobDialogueLibrary.curatedMobCount()
                + " mob profiles x 5 levels; every vanilla mob has 2 complete offline fallback variants per level; "
                + "dialogue stages, template anchors, anti-repeat scoring and AI verse validation)");
    }

    private static void assertRapDelivery(String verse, Difficulty difficulty, String mobId, AgeCategory age) {
        String[] lines = verse.split("\\n");
        int truncated = 0;
        int hesitations = 0;
        for (String line : lines) {
            if (line.endsWith("…")) truncated++;
            if (line.startsWith("Э-э… ")) hesitations++;
        }
        switch (difficulty.level()) {
            case 1 -> {
                if (lines.length != 2 || truncated != 2 || !lines[0].startsWith("Э-э… ")) {
                    throw new AssertionError("Level 1 must lose both rhyme endings and hesitate: " + mobId + " " + age);
                }
            }
            case 2 -> {
                if (lines.length != 3 || truncated != 1 || !lines[1].endsWith("…")
                        || !lines[2].startsWith("Э-э… ")) {
                    throw new AssertionError("Level 2 must have one broken rhyme and one hesitation: " + mobId + " " + age);
                }
            }
            case 3 -> {
                if (lines.length != 4 || truncated != 1 || !lines[3].endsWith("…") || hesitations != 0) {
                    throw new AssertionError("Level 3 must have one isolated dropped ending: " + mobId + " " + age);
                }
            }
            case 4 -> {
                if (lines.length != 6 || truncated != 0 || hesitations > 1
                        || (hesitations == 1 && !lines[4].startsWith("Э-э… "))) {
                    throw new AssertionError("Level 4 may only have one rare hesitation, not a broken rhyme: " + mobId + " " + age);
                }
            }
            case 5 -> {
                if (lines.length != 8 || truncated != 0 || hesitations != 0) {
                    throw new AssertionError("Level 5 must be delivered cleanly: " + mobId + " " + age);
                }
            }
            default -> throw new AssertionError("Unsupported rap difficulty " + difficulty.level());
        }
    }

    private static String rhymeTail(String line) {
        String[] words = line.toLowerCase(java.util.Locale.ROOT).replace('ё', 'е').split("\\s+");
        String last = words[words.length - 1].replaceAll("[^а-яa-z]", "");
        return last.length() < 2 ? last : last.substring(last.length() - 2);
    }
}
