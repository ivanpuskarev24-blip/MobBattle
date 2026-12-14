#!/usr/bin/env python3
"""Source-contract regressions for fixes identified by the checkpoint 51 audit."""
from pathlib import Path
import sys

root = Path(__file__).resolve().parents[1]
def read(path):
    return (root / path).read_text(encoding="utf-8")

nickname = read("src/main/java/ru/mobbattle/client/ClientPacketHandler.java")
ai_service = read("src/main/java/ru/mobbattle/battle/BattleChallengeAiService.java")
pvp = read("src/main/java/ru/mobbattle/battle/PvpMatchSession.java")
mobs = read("src/main/java/ru/mobbattle/battle/MobChallengeManager.java")
mastery = read("src/main/java/ru/mobbattle/battle/MasteryEvents.java")
boss_rules = read("src/main/java/ru/mobbattle/battle/BossMobRules.java")
ai_judge = read("src/main/java/ru/mobbattle/ai/OpenAiCompatibleJudge.java")
sentence = read("src/main/java/ru/mobbattle/game/mode/SentenceEvaluation.java")
verdict = read("src/main/java/ru/mobbattle/ai/AiJudge.java")
smoke = read("tools/OfflineFallbackSmoke.java")
errors = []

if "minecraft.screen instanceof NicknameScreen" not in nickname or "minecraft.setScreen(null)" not in nickname:
    errors.append("confirmed nickname save does not dismiss the active NicknameScreen")
if "session.hostCategory())" not in ai_service or "participant.personalCategory())" in ai_service:
    errors.append("mob-battle AI requests do not consistently use the host age category")
if "firstOrder == Long.MAX_VALUE && secondOrder == Long.MAX_VALUE" not in pvp:
    errors.append("PvP without submissions still has no explicit no-winner path")
if "PvpMatchRules.noContest(firstPlayer, secondPlayer)" not in pvp:
    errors.append("PvP with no submissions does not use a non-rewarding no-contest outcome")
pvp_service = read("src/main/java/ru/mobbattle/battle/PvpBattleRuntimeService.java")
if "case DRAW, NO_CONTEST -> null" not in pvp_service or "if (winnerId != null) progression.recordPvpWin(winnerId)" not in pvp_service:
    errors.append("technical no-contest can still increment a PvP win counter")
if "PvP завершился без результата" not in pvp_service:
    errors.append("players are not shown the technical no-contest result")
if "mob.getSensing().hasLineOfSight(player)" not in mobs:
    errors.append("automatic hostile mob challenge does not require line of sight")
if "AiJudge.exactlyThreeWords(verdict)" not in sentence:
    errors.append("sentence verdict is not normalized to exactly three words")
for phrase in (
        'case "рифмы" -> "Рифмы звучат мощно"',
        'case "строки" -> "Строки звучат мощно"',
        'case "слова" -> "Слова звучат мощно"',
        'default -> "Это звучит мощно"'):
    if phrase not in verdict:
        errors.append("short judge verdict grammar mapping is missing: " + phrase)
if "Short judge verdict grammar: PASS" not in smoke:
    errors.append("core smoke does not assert short-verdict grammar regressions")
if "MAX_AI_CONCURRENT_REQUESTS = 2" not in ai_judge or "MAX_AI_QUEUED_REQUESTS = 16" not in ai_judge:
    errors.append("AI requests do not use a bounded worker pool and queue")
if "MAX_RESPONSE_BYTES = 256 * 1024" not in ai_judge or "readBoundedBody(stream, MAX_RESPONSE_BYTES)" not in ai_judge:
    errors.append("AI HTTP response body is not size-limited")
if "OfflineBattleJudge.evaluateRap" not in ai_service or "OfflineBattleJudge.evaluateSentence" not in ai_service:
    errors.append("ordinary mob battles do not switch to the local judge when AI fails")

if errors:
    print("Audit-fix source-contract check: FAIL", file=sys.stderr)
    for error in errors:
        print(" - " + error, file=sys.stderr)
    raise SystemExit(1)
print("Audit-fix source-contract check: PASS (nickname confirmation, host age limit, PvP no-contest/no-win, mob LOS, sentence verdict grammar, bounded AI concurrency/body size and local AI fallback)")
