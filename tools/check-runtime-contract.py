#!/usr/bin/env python3
"""Static source-contract checks for battle runtime/lifecycle extraction and async safety."""
from pathlib import Path
import sys

root = Path(__file__).resolve().parents[1]
runtime = (root / "src/main/java/ru/mobbattle/battle/BattleServerRuntime.java").read_text(encoding="utf-8")
pvp_service = (root / "src/main/java/ru/mobbattle/battle/PvpBattleRuntimeService.java").read_text(encoding="utf-8")
lifecycle = (root / "src/main/java/ru/mobbattle/battle/BattleServerLifecycleService.java").read_text(encoding="utf-8")
ai_service = (root / "src/main/java/ru/mobbattle/battle/BattleChallengeAiService.java").read_text(encoding="utf-8")
packets = (root / "src/main/java/ru/mobbattle/network/BattleC2SPackets.java").read_text(encoding="utf-8")
match_session = (root / "src/main/java/ru/mobbattle/battle/PvpMatchSession.java").read_text(encoding="utf-8")
errors = []

if "private static final AiJudge AI_JUDGE" not in runtime:
    errors.append("shared AI judge instance for optional mob rap generation is missing")
for method_name, delegate in (("evaluateSentenceAnswer", "BattleChallengeAiService.evaluateSentenceAnswer"),
                              ("evaluateRapAnswer", "BattleChallengeAiService.evaluateRapAnswer")):
    if f"public static void {method_name}(" in runtime:
        body = runtime.split(f"public static void {method_name}(", 1)[1].split("\n    }", 1)[0]
        if delegate not in body or body.count(";") != 1:
            errors.append(f"{method_name} is not a thin compatibility delegate")
if "BattleChallengeAiService.evaluateSentenceAnswer(" not in runtime or "BattleChallengeAiService.evaluateRapAnswer(" not in runtime:
    errors.append("BattleServerRuntime does not delegate ordinary battle AI evaluation")
if "BattleChallengeAiService.generateMobRap(server, session)" not in runtime:
    errors.append("mob rap generation is not delegated to BattleChallengeAiService")
if "server.execute(() ->" not in ai_service:
    errors.append("optional mob-rap generation callback is not marshalled onto the server thread")
if "current != session || current.state() != BattleSession.State.ACTIVE" not in ai_service:
    errors.append("optional mob-rap generation callback lacks stale-session protection")
if "OfflineBattleJudge.evaluateSentence(task, answer, session.mobType(), session.difficulty())" not in ai_service:
    errors.append("mob sentence mode is not scored by the mob-aware local judge")
if "public static void evaluatePvpAnswer(" in runtime:
    errors.append("PvP answer evaluation still lives in BattleServerRuntime")
if "PvpBattleRuntimeService.evaluatePvpAnswer(" not in packets:
    errors.append("PvP answer packet handler does not delegate to PvpBattleRuntimeService")
if "PvpBattleRuntimeService.evaluatePvpAnswer(" not in lifecycle:
    errors.append("deadline-triggered PvP evaluation does not delegate to PvpBattleRuntimeService")
if "PvpBattleRuntimeService.finishPvpIfReady(" not in lifecycle:
    errors.append("lifecycle service does not delegate PvP finalization")
if "OfflineBattleJudge.evaluateSentence(task, match.answer(playerId), \"pvp\", match.difficulty())" not in pvp_service:
    errors.append("PvP sentence mode is not scored by the deterministic local judge")
if "submissionOrder.put(playerId, nextSubmissionOrder++)" not in match_session:
    errors.append("PvP submissions no longer record server acceptance order")
if "resolveWithTieBreak(firstPlayer, scores.get(firstPlayer)," not in match_session:
    errors.append("equal-score PvP outcome no longer uses submission-order tie-break")
if "BattleServerLifecycleService.onServerTick(event.getServer())" not in runtime:
    errors.append("END server tick is not delegated to lifecycle service")
if "BattleServerLifecycleService.onPlayerLoggedOut(player)" not in runtime:
    errors.append("logout event is not delegated to lifecycle service")
if "activePvp.forfeit(playerId)" not in lifecycle:
    errors.append("PvP disconnect does not forfeit the leaving player")
forfeit_body = match_session.split("public boolean forfeit(UUID playerId)", 1)[-1].split("/** Internal cancellation", 1)[0]
if "state = State.FINISHED" not in forfeit_body or "evaluationPending.clear()" not in forfeit_body:
    errors.append("PvP forfeit does not close pending evaluations and transition the match to FINISHED")
if "coordinator.leave(session.id(), playerId)" not in lifecycle:
    errors.append("co-op participant logout no longer removes that participant")
if "if (mob == null || !mob.isAlive())" not in lifecycle:
    errors.append("dead/unloaded challenged mobs no longer cancel their sessions")
if "session.expireUnanswered(now)" not in lifecycle or "session.allParticipantsCompleted()" not in lifecycle:
    errors.append("mob battle deadline/finalization loop was not preserved")
if "match.expireUnanswered(now)" not in lifecycle:
    errors.append("PvP deadline watcher was not preserved")
if "COORDINATORS.remove(server)" not in runtime or "PVP_MATCH_REGISTRIES.remove(server)" not in runtime:
    errors.append("per-server registries are not cleared on server stop")
if errors:
    print("Runtime source-contract check: FAIL", file=sys.stderr)
    for error in errors:
        print(" - " + error, file=sys.stderr)
    raise SystemExit(1)
print("Runtime source-contract check: PASS (mob-aware local sentence judge, deterministic PvP sentence judge, optional rap-generation callback guards, tick/logout lifecycle, disconnect forfeit, deadlines and submission-order tie-break retained)")
