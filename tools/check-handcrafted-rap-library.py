#!/usr/bin/env python3
"""Audit the handcrafted age-specific rap library against the canonical mob roster."""
from pathlib import Path
import json
import re
import sys

ROOT = Path(__file__).resolve().parents[1]
DIALOGUE = ROOT / "src/main/java/ru/mobbattle/dialogue"
AGE_SOURCE = (DIALOGUE / "AgeRapLibrary.java").read_text(encoding="utf-8")
HAND_SOURCE = (DIALOGUE / "HandcraftedAgeRapLibrary.java").read_text(encoding="utf-8")
LEGACY_SOURCE = (DIALOGUE / "MobDialogueLibrary.java").read_text(encoding="utf-8")

# AgeRapLibrary is the one canonical vanilla roster. Do not maintain a second
# handwritten 50/79 list here: that duplication caused the previous drift.
roster_entries = re.findall(r'put\("([^"\\]+)"', AGE_SOURCE)
roster = set(roster_entries)
if len(roster_entries) != len(roster):
    print("Rap library audit: FAIL (duplicate canonical mob IDs)", file=sys.stderr)
    raise SystemExit(1)

entry = re.compile(r'VERSES\.put\("([^"\\]+)\|([^"\\]+)\|(\d+)"\s*,\s*new String\[\]\{(.*?)\}\);', re.DOTALL)
string = re.compile(r'"(?:\\.|[^"\\])*"')
verses = {}
errors = []
for match in entry.finditer(HAND_SOURCE):
    mob, age, variant = match.group(1), match.group(2), int(match.group(3))
    key = (mob, age, variant)
    if key in verses:
        errors.append(f"duplicate handcrafted key: {mob}|{age}|{variant}")
    try:
        lines = [json.loads(raw) for raw in string.findall(match.group(4))]
    except json.JSONDecodeError as exc:
        errors.append(f"{mob}|{age}|{variant}: invalid string ({exc})")
        continue
    verses[key] = lines

ages = ("AGE_6", "AGE_12", "AGE_16", "AGE_18")
handcrafted = {mob for mob, _, _ in verses}
if len(handcrafted) != 79:
    errors.append(f"expected 79 individually authored profiles after checkpoint 92, found {len(handcrafted)}")
unknown = handcrafted - roster
if unknown:
    errors.append("handcrafted IDs absent from canonical roster: " + ", ".join(sorted(unknown)))

for mob in sorted(handcrafted):
    for age in ages:
        for variant in (0, 1):
            lines = verses.get((mob, age, variant))
            if lines is None:
                errors.append(f"missing verse: {mob}|{age}|{variant}")
                continue
            if len(lines) != 8:
                errors.append(f"{mob}|{age}|{variant}: expected 8 lines, got {len(lines)}")
            for i, line in enumerate(lines, 1):
                if len(line) > 110:
                    errors.append(f"{mob}|{age}|{variant} line {i}: over 110 chars")
                if len(line.split()) < 3:
                    errors.append(f"{mob}|{age}|{variant} line {i}: fewer than 3 words")
                if re.search(r"[A-Za-z]", line):
                    errors.append(f"{mob}|{age}|{variant} line {i}: Latin characters")
        first = verses.get((mob, age, 0))
        second = verses.get((mob, age, 1))
        if first is not None and second is not None and first == second:
            errors.append(f"{mob}/{age}: variants are identical")

# Curated legacy sets are retained in MobDialogueLibrary for compatibility,
# but AgeRapLibrary now takes precedence for the canonical roster. Record the
# overlap so it cannot be mistaken for missing/new handcrafted work.
legacy_curated = set(re.findall(r'addCuratedRap\("([^"\\]+)"', LEGACY_SOURCE))
shadowed_legacy = legacy_curated & roster

if errors:
    print("Handcrafted rap library check: FAIL", file=sys.stderr)
    for error in errors:
        print(" - " + error, file=sys.stderr)
    raise SystemExit(1)

missing = roster - handcrafted
print(
    "Handcrafted rap library check: PASS "
    f"({len(handcrafted)}/{len(roster)} canonical mobs have 4 age tiers × 2 distinct 8-line verses; "
    f"{len(verses)} verses / {sum(map(len, verses.values()))} lines; "
    f"{len(missing)} mobs still use the age-aware generic fallback)"
)
print("Legacy curated rap entries shadowed by age-aware routing: " + str(len(shadowed_legacy)))
if missing:
    print("Remaining mobs: " + ", ".join(sorted(missing)))
