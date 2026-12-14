# Checkpoint 125 — mob-aware local sentence judge and expanded typing prompts

**Date:** 11 December 2026  
**Base:** `MobBattle_checkpoint_124_literary_batch16.zip`  
**Scope:** Mode 1 local judging and mob-specific task generation; Mode 2 prompt library expansion.

## Mode 1 — sentence completion

- `OfflineBattleJudge.evaluateSentence` is now the primary deterministic evaluator in mob battles and PvP. Sentence submissions no longer wait for the remote AI endpoint.
- Mob-battle tasks are themed to the challenged mob in their fixed template anchors. PvP retains neutral shared prompts.
- Exact blank counts are enforced for all difficulty tiers: L1=2, L2=3, L3=4, L4=5, L5=6. A runtime guard rejects a malformed template rather than silently sending a mismatched task.
- The local rubric checks preservation and order of fixed template words, exact one-token-per-gap structure, adjacent duplicate words, obvious repeated-letter anomalies, lexical diversity and optional mob-specific vocabulary affinity.
- Mob-theme affinity is bonus-only and cannot subtract points. Feedback reports the mob ID, theme hits, diversity and inserted/expected token count.
- Mob target score ladder: 28/40/52/64/76 for levels 1–5. Archetype modifiers: boss-like +10; tactical/intelligent hostile +6; ordinary hostile +3; peaceful/trading mobs −6; default 0. The target is shown at battle start. The target affects only sentence-mode PvE; typing and rap keep the configured target score. PvP compares player scores directly.
- The score is a game rubric, not an objective measure of Russian proficiency. The judge cannot fully parse Russian grammar, semantics, lexical stress or dictionary spelling. Punctuation remains intentionally ignored.

## Mode 2 — speed typing

- Expanded from 3 prompts to 20 unique prompts per difficulty: 100 unique prompts total.
- Prompts now include Minecraft-specific and mob-specific facts. PvE chooses a mob-relevant subset when at least three matching prompts exist for that mob and difficulty; otherwise the full difficulty pool is used. PvP uses the full shared pool.
- Existing server-side timing, accuracy, WPM and score calculation are unchanged.

## Files changed

- `src/main/java/ru/mobbattle/game/mode/SentenceTaskFactory.java`
- `src/main/java/ru/mobbattle/game/mode/TypingTaskFactory.java`
- `src/main/java/ru/mobbattle/dialogue/OfflineBattleJudge.java`
- `src/main/java/ru/mobbattle/battle/BattleSession.java`
- `src/main/java/ru/mobbattle/battle/BattleChallengeAiService.java`
- `src/main/java/ru/mobbattle/battle/BattleServerLifecycleService.java`
- `src/main/java/ru/mobbattle/battle/BattleServerRuntime.java`
- `src/main/java/ru/mobbattle/battle/PvpBattleRuntimeService.java`
- `src/main/java/ru/mobbattle/game/mode/SentenceEvaluation.java`
- `tools/OfflineFallbackSmoke.java`
- `tools/check-runtime-contract.py`
- `AI_SETUP.md`, `PROJECT_SPEC_AND_PROGRESS.md`, `DEV_STATUS.md`, `README.md`, `MOB_DIALOGUE_FALLBACK.md`

## Verification

- `bash tools/run-core-smoke.sh`: PASS.
- `StandaloneLifecycleSmoke`: PASS (13 scenarios).
- `OfflineFallbackSmoke`: PASS (79 profiles × 5 levels; sentence gap counts and mob themes; mob target score ladder/modifiers; thematic bonus; 20 unique typing prompts per level; rap fallback contracts).
- Localization, network, runtime, audit-fix, dialogue/offline-fallback, handcrafted rap library and literary checks: PASS.
- Forge compilation, JUnit and Minecraft in-game tests were not run.

## Remaining limitations / next work

1. Run Forge 1.20.1 compilation and JUnit tests.
2. Test mode 1 and mode 2 in a real client/server game: input GUI, score HUD, cooperative averaging, timeout, late join and PvP.
3. Calibrate the target ladder and mob modifiers using actual playtests. Current values are explicit design defaults, not empirically balanced.
4. If full grammar/spelling evaluation is required, a real Russian morphology/spelling resource or local language model will be needed. The current local judge is intentionally bounded and deterministic.
