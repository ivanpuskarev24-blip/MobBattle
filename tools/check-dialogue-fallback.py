#!/usr/bin/env python3
"""Source contracts for all-offline dialogue and evaluation fallback."""
from pathlib import Path
import sys
root = Path(__file__).resolve().parents[1]

def read(path):
    return (root / path).read_text(encoding="utf-8")

errors = []
library = read("src/main/java/ru/mobbattle/dialogue/MobDialogueLibrary.java")
age_rap = read("src/main/java/ru/mobbattle/dialogue/AgeRapLibrary.java")
judge = read("src/main/java/ru/mobbattle/dialogue/OfflineBattleJudge.java")
handcrafted = read("src/main/java/ru/mobbattle/dialogue/HandcraftedAgeRapLibrary.java")
service = read("src/main/java/ru/mobbattle/battle/BattleChallengeAiService.java")
pvp = read("src/main/java/ru/mobbattle/battle/PvpBattleRuntimeService.java")
runtime = read("src/main/java/ru/mobbattle/battle/BattleServerRuntime.java")
join_events = read("src/main/java/ru/mobbattle/battle/BattleJoinEvents.java")
network_packets = read("src/main/java/ru/mobbattle/network/BattleC2SPackets.java")

for token in ["case LEVEL_1", "case LEVEL_2", "case LEVEL_3", "case LEVEL_4", "case LEVEL_5",
              "public static String opening", "public static String reaction", "public static String closing",
              "public static String rapVerse", "curatedMobIds", "Archetype fallbacks",
              "populateCuratedRap", "addCuratedRap", "validateCuratedVerse",
              "curatedRapMobCount", "hasCuratedRapProfile", "curatedRapVariantCount"]:
    if token not in library:
        errors.append(f"dialogue library missing {token}")
for token in ["evaluateRap", "evaluateSentence", "rhymeScore", "rhythmScore", "originalityScore",
              "inspectTemplate", "meaningPreserved", "diversity", "!first.equals(second)"]:
    if token not in judge:
        errors.append(f"offline judge missing {token}")
if "populateRemainingCuratedRap" not in library or "Missing authored rhyme seed for vanilla mob" not in library:
    errors.append("remaining vanilla mobs do not receive per-mob authored rhyme seeds")
if "if (CURATED_RAP.size() != PROFILES.size())" not in library:
    errors.append("curated rap coverage is not enforced for every registered vanilla mob")
if "MobDialogueLibrary.rapVerse(session.mobType(), session.difficulty(), session.rapStructure(), session.hostCategory())" not in service:
    errors.append("age-specific mob verse is not installed before the remote AI request")
if "applyAgeTone" not in library or "case AGE_18" not in library or "AgeCategory.AGE_6" not in library:
    errors.append("rap verse age-category handling is missing")
if "AgeRapLibrary.supports(mobType)" not in library or "AgeRapLibrary.verse(mobType, ageCategory, difficulty, structure)" not in library:
    errors.append("age-specific authored packs are not selected before generic fallback")
for token in ["AGE_6", "AGE_12", "AGE_16", "AGE_18", "supportedMobCount", "variantCount", "ThreadLocalRandom.current().nextInt(2)"]:
    if token not in age_rap:
        errors.append(f"age-specific rap library missing {token}")
if age_rap.count('put("') != 79:
    errors.append("eight age-specific rap batches must contain exactly seventy-nine mob profiles")
if "HandcraftedAgeRapLibrary.verse(id, age, variant)" not in age_rap or handcrafted.count("VERSES.put(\"") != 79 * 4 * 2:
    errors.append("all seventy-nine mobs must have individually authored verses for every age and variant")
if "VERSES.keySet().stream().anyMatch(key -> key.startsWith(prefix))" not in handcrafted:
    errors.append("handcrafted mob support must derive from actual verse keys, not a second hardcoded ID list")
if "map(key -> key.substring(0, key.indexOf('|')))" not in handcrafted or ".distinct()" not in handcrafted:
    errors.append("handcrafted mob count must derive from unique verse-key prefixes")
session = read("src/main/java/ru/mobbattle/battle/BattleSession.java")
registry = read("src/main/java/ru/mobbattle/battle/BattleSessionRegistry.java")
if "participants.values().stream().noneMatch(BattleParticipant::acceptedHostCategory)" not in session:
    errors.append("session does not cancel when only unaccepted consent participants remain")
if "session.state() == BattleSession.State.CANCELLED" not in registry:
    errors.append("registry does not remove a session cancelled after host departure")
for token in ["safe.length() > MAX_MOB_RAP_TEXT_LENGTH", "normalizedLine.length() > 110", "return true;", "return false;"]:
    if token not in session:
        errors.append(f"server mob-verse validation missing {token}")
if "boolean accepted = current.setMobRapText(verse)" not in service:
    errors.append("invalid AI verse does not retain/report the local fallback")
if "OfflineBattleJudge.evaluateRap" not in service or "OfflineBattleJudge.evaluateSentence" not in service:
    errors.append("mob rap/local sentence judging is not wired")
if "aiJudge().evaluateRap(" in service:
    errors.append("mob rap judging still calls remote AI instead of the local judge")
if "OfflineBattleJudge.evaluateRap" not in pvp or "OfflineBattleJudge.evaluateSentence" not in pvp:
    errors.append("PvP local rap/sentence fallback is not wired")
if "aiJudge().evaluateRap(" in pvp:
    errors.append("PvP rap judging still calls remote AI instead of the local judge")
if "MobDialogueLibrary.announceOpening" in runtime:
    # The opening is intentionally routed through the challenge service, not called from runtime.
    pass
if "BattleChallengeAiService.announceOpening(server, session)" not in runtime:
    errors.append("mob opening dialogue is not announced to participants")
if "MobDialogueLibrary.closing" not in runtime:
    errors.append("mob ending dialogue is not displayed at battle completion")
if "MobDialogueLibrary.opening" not in join_events or "MobDialogueLibrary.opening" not in network_packets:
    errors.append("late joiners/age-consent participants do not receive their mob opening line")
if "MobDialogueLibrary.reaction" not in service:
    errors.append("mob does not react to a judged rap answer")

if errors:
    print("Dialogue/offline-fallback contract: FAIL", file=sys.stderr)
    for error in errors:
        print(" - " + error, file=sys.stderr)
    raise SystemExit(1)
print("Dialogue/offline-fallback contract: PASS (5 difficulty tiers, 79 handcrafted mobs, mob profiles + modded archetypes, local judges in mob/PvP)")
