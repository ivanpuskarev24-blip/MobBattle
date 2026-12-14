# Checkpoint 125.2 — HUD feedback bounds and deterministic PvP finalization

**Base:** `MobBattle_checkpoint_125_1_network_fix.zip`  
**Scope:** confirmed audit defects with narrow, source-level fixes. No Forge/Gradle compilation or Minecraft runtime test was run.

## Fixes

1. **HUD feedback length:** sentence and rap verdict/feedback combinations are bounded to 240 UTF-16 code units before packet construction. Error feedback and PvP feedback use the same bounded sanitizer. Truncation avoids splitting a surrogate pair.
2. **PvP double finalization:** `PvpMatchRegistry.removeFinished` now atomically claims/removes the exact finished match and returns whether the claim succeeded. `finishPvpIfReady` claims the match before recording progression or sending result screens, preventing the server tick and answer callback from applying the same win twice.
3. **Hyphenated tokens:** the local judge tokenizer now treats compounds joined by hyphen variants as one token, so forms such as `по-моему` and `кто-то` remain single words.
4. **Known verdict grammar case:** the one-word fallback `Слова` now produces `Слова звучат мощно`, matching the existing regression expectation.

## Regression coverage added

- `BattleHudNetworkSyncTest`: verifies the 240-character HUD cap and surrogate-pair-safe truncation.
- `OfflineBattleJudgeTokenizationTest`: verifies `по-моему`, `кто-то`, and `из-за` each remain one token.
- Existing `OpenAiCompatibleJudgeTest` already asserts the exact `Слова звучат мощно` fallback.

## Verification boundary

- Source-level assertions: PASS for feedback bounds, exactly-once PvP claim ordering, hyphen tokenization, and regression-test presence.
- Existing Python source-contract checks: PASS (`check-network-contract.py`, `check-runtime-contract.py`, `check-audit-fixes.py`, `check-local-rap-judge.py`).
- No Gradle/Forge compilation, JUnit execution, dedicated-server test, or in-game test was performed.
- The remaining Claude audit findings (empty-participant consent lifecycle, 420-character mob verse rejection, case-insensitive offline nick uniqueness, and suspected dedicated-server/client classloading issue) are not claimed fixed in this checkpoint.
