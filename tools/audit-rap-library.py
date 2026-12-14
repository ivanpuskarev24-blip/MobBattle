#!/usr/bin/env python3
"""Print a source-derived inventory of canonical, handcrafted and legacy rap coverage."""
from pathlib import Path
import re

root = Path(__file__).resolve().parents[1]
d = root / "src/main/java/ru/mobbattle/dialogue"
age = (d / "AgeRapLibrary.java").read_text(encoding="utf-8")
hand = (d / "HandcraftedAgeRapLibrary.java").read_text(encoding="utf-8")
legacy = (d / "MobDialogueLibrary.java").read_text(encoding="utf-8")
roster = set(re.findall(r'put\("([^"\\]+)"', age))
hand_ids = set(re.findall(r'VERSES\.put\("([^|]+)\|', hand))
legacy_ids = set(re.findall(r'addCuratedRap\("([^"\\]+)"', legacy))
print(f"Canonical vanilla roster: {len(roster)}")
print(f"Handcrafted age-specific profiles: {len(hand_ids)}")
print(f"Still using generic age-aware fallback: {len(roster - hand_ids)}")
print(f"Legacy curated profile IDs: {len(legacy_ids)}")
print(f"Legacy curated IDs shadowed by AgeRapLibrary routing: {len(roster & legacy_ids)}")
print("\nHandcrafted profiles:")
print(", ".join(sorted(hand_ids)))
print("\nRemaining profiles:")
print(", ".join(sorted(roster - hand_ids)))
print("\nLegacy curated IDs outside canonical roster:")
print(", ".join(sorted(legacy_ids - roster)) or "none")
