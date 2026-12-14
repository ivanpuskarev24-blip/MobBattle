#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/.." && pwd)"
BUILD_DIR="${TMPDIR:-/tmp}/mobbattle-core-smoke-classes"
rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR"
javac -encoding UTF-8 -d "$BUILD_DIR" \
  "$ROOT/src/main/java/ru/mobbattle/ai/AiJudge.java" \
  "$ROOT"/src/main/java/ru/mobbattle/battle/AgeCategory.java \
  "$ROOT"/src/main/java/ru/mobbattle/battle/AgeConsentRules.java \
  "$ROOT"/src/main/java/ru/mobbattle/battle/BattleMode.java \
  "$ROOT"/src/main/java/ru/mobbattle/battle/BattleParticipant.java \
  "$ROOT"/src/main/java/ru/mobbattle/battle/Difficulty.java \
  "$ROOT"/src/main/java/ru/mobbattle/battle/BattleScoring.java \
  "$ROOT"/src/main/java/ru/mobbattle/battle/BattleCombatRules.java \
  "$ROOT"/src/main/java/ru/mobbattle/battle/PvpMatchRules.java \
  "$ROOT"/src/main/java/ru/mobbattle/battle/PvpMatchRegistry.java \
  "$ROOT"/src/main/java/ru/mobbattle/battle/PvpMatchSession.java \
  "$ROOT"/src/main/java/ru/mobbattle/battle/BattleSession.java \
  "$ROOT"/src/main/java/ru/mobbattle/battle/BattleSessionRegistry.java \
  "$ROOT"/src/main/java/ru/mobbattle/progression/ProgressionStore.java \
  "$ROOT"/src/main/java/ru/mobbattle/game/mode/*.java \
  "$ROOT"/src/main/java/ru/mobbattle/dialogue/AgeRapLibrary.java \
  "$ROOT"/src/main/java/ru/mobbattle/dialogue/HandcraftedAgeRapLibrary.java \
  "$ROOT"/src/main/java/ru/mobbattle/dialogue/RapPerformance.java \
  "$ROOT"/src/main/java/ru/mobbattle/dialogue/MobDialogueLibrary.java \
  "$ROOT"/src/main/java/ru/mobbattle/dialogue/OfflineBattleJudge.java \
  "$ROOT/tools/StandaloneLifecycleSmoke.java" \
  "$ROOT/tools/OfflineFallbackSmoke.java" \
  "$ROOT/tools/RapLinePolicy.java"
java -ea -cp "$BUILD_DIR" ru.mobbattle.StandaloneLifecycleSmoke
java -ea -cp "$BUILD_DIR" OfflineFallbackSmoke "$ROOT/tools/rap-line-policy.tsv"
if command -v python3 >/dev/null 2>&1; then
  python3 "$ROOT/tools/check-localization.py"
  python3 "$ROOT/tools/check-network-contract.py"
  python3 "$ROOT/tools/check-runtime-contract.py"
  python3 "$ROOT/tools/check-audit-fixes.py"
  python3 "$ROOT/tools/check-dialogue-fallback.py"
  python3 "$ROOT/tools/check-handcrafted-rap-library.py"
  python3 "$ROOT/tools/check-rap-literary.py"
  python3 "$ROOT/tools/audit-rap-library.py"
  python3 "$ROOT/tools/check-local-rap-judge.py"
elif command -v python >/dev/null 2>&1; then
  python "$ROOT/tools/check-localization.py"
  python "$ROOT/tools/check-network-contract.py"
  python "$ROOT/tools/check-runtime-contract.py"
  python "$ROOT/tools/check-audit-fixes.py"
  python "$ROOT/tools/check-dialogue-fallback.py"
  python "$ROOT/tools/check-handcrafted-rap-library.py"
  python "$ROOT/tools/check-rap-literary.py"
  python "$ROOT/tools/audit-rap-library.py"
  python "$ROOT/tools/check-local-rap-judge.py"
else
  echo "Localization check: SKIPPED (Python 3 is not installed)" >&2
  exit 1
fi
