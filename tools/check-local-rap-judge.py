#!/usr/bin/env python3
"""Ensure rap scoring is local in both server battle paths, not an AI failover."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
service_paths = [
    ROOT / "src/main/java/ru/mobbattle/battle/BattleChallengeAiService.java",
    ROOT / "src/main/java/ru/mobbattle/battle/PvpBattleRuntimeService.java",
]
for path in service_paths:
    source = path.read_text(encoding="utf-8")
    if "aiJudge().evaluateRap(" in source:
        raise SystemExit(f"AI rap evaluation call remains in {path.name}")
    if "OfflineBattleJudge.evaluateRap(" not in source:
        raise SystemExit(f"Local rap judge call is missing from {path.name}")

judge = (ROOT / "src/main/java/ru/mobbattle/dialogue/OfflineBattleJudge.java").read_text(encoding="utf-8")
for required in ("RapScoreBreakdown", "paired", "repeatedWordCount", "rhythmScore", "responseScore"):
    if required not in judge:
        raise SystemExit(f"Local rap judge is missing expected rubric feature: {required}")

ai_contract = (ROOT / "src/main/java/ru/mobbattle/ai/AiJudge.java").read_text(encoding="utf-8")
provider = (ROOT / "src/main/java/ru/mobbattle/ai/OpenAiCompatibleJudge.java").read_text(encoding="utf-8")
if "evaluateRap(" in ai_contract or "evaluateRap(" in provider:
    raise SystemExit("Remote AI rap-scoring API remains exposed; rap scoring must be local-only")

print("Local rap judge source-contract check: PASS (mob rap and PvP use local deterministic judge; remote AI rap-scoring API removed)")
