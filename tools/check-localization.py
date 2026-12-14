#!/usr/bin/env python3
"""Validate Mob Battle language JSON and literal translation-key references."""
import json
import re
import sys
from pathlib import Path

root = Path(__file__).resolve().parents[1]
lang_dir = root / "src/main/resources/assets/mobbattle/lang"
source_dir = root / "src/main/java/ru/mobbattle/client"

try:
    languages = {
        locale: json.loads((lang_dir / f"{locale}.json").read_text(encoding="utf-8"))
        for locale in ("en_us", "ru_ru")
    }
except (OSError, json.JSONDecodeError) as exc:
    print(f"Localization JSON: FAIL: {exc}", file=sys.stderr)
    raise SystemExit(1)

keys = set(languages["en_us"])
if keys != set(languages["ru_ru"]):
    missing_en = sorted(set(languages["ru_ru"]) - keys)
    missing_ru = sorted(keys - set(languages["ru_ru"]))
    print(f"Language key mismatch: en_us missing={missing_en}; ru_ru missing={missing_ru}", file=sys.stderr)
    raise SystemExit(1)

references = set()
for source in source_dir.glob("*.java"):
    references.update(key for key in re.findall(r'Component\.translatable\("([^"$]+)"', source.read_text(encoding="utf-8")) if not key.endswith("."))
# Difficulty and mode keys are assembled from enum names.
references.update(f"difficulty.mobbattle.level_{level}" for level in range(1, 6))
references.update(("mode.mobbattle.sentence_completion", "mode.mobbattle.speed_typing", "mode.mobbattle.rap_battle"))
missing = sorted(references - keys)
if missing:
    print(f"Missing translation keys: {missing}", file=sys.stderr)
    raise SystemExit(1)

print(f"Localization check: PASS ({len(keys)} matching keys; {len(references)} referenced keys)")
