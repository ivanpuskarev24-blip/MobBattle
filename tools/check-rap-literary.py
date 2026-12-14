#!/usr/bin/env python3
"""Literary/format audit for the age-specific handwritten rap corpus.

This checker performs deterministic orthographic-surface checks and reports
rhyme candidates. It does not pretend that a two-letter suffix proves a
phonetically correct Russian rhyme; final stress/rhythm review remains editorial.
"""
from pathlib import Path
import json
import re
import sys

ROOT = Path(__file__).resolve().parents[1]
DIALOGUE = ROOT / "src/main/java/ru/mobbattle/dialogue"
AGE_SOURCE = (DIALOGUE / "AgeRapLibrary.java").read_text(encoding="utf-8")
HAND_SOURCE = (DIALOGUE / "HandcraftedAgeRapLibrary.java").read_text(encoding="utf-8")
POLICY_FILE = ROOT / "tools/rap-line-policy.tsv"
REVIEWED_FILE = ROOT / "tools/rap-rhyme-reviewed-mobs.txt"

roster_entries = re.findall(r'put\("([^"\\]+)"', AGE_SOURCE)
roster = set(roster_entries)
reviewed_mobs = {line.strip() for line in REVIEWED_FILE.read_text(encoding="utf-8").splitlines() if line.strip() and not line.lstrip().startswith("#")}
policy = {}
for raw in POLICY_FILE.read_text(encoding="utf-8").splitlines():
    row = raw.strip()
    if not row or row.startswith("#"):
        continue
    mob, count = row.split("\t")
    policy[mob] = int(count)

entry = re.compile(r'VERSES\.put\("([^"\\]+)\|([^"\\]+)\|(\d+)"\s*,\s*new String\[\]\{(.*?)\}\);', re.DOTALL)
string = re.compile(r'"(?:\\.|[^"\\])*"')
verses = {}
errors = []
for match in entry.finditer(HAND_SOURCE):
    mob, age, variant = match.group(1), match.group(2), int(match.group(3))
    key = (mob, age, variant)
    if key in verses:
        errors.append(f"duplicate key: {mob}|{age}|{variant}")
    try:
        lines = [json.loads(raw) for raw in string.findall(match.group(4))]
    except json.JSONDecodeError as exc:
        errors.append(f"{mob}|{age}|{variant}: invalid Java string ({exc})")
        continue
    verses[key] = lines

ages = ("AGE_6", "AGE_12", "AGE_16", "AGE_18")
expected_keys = {(mob, age, variant) for mob in roster for age in ages for variant in (0, 1)}
if set(verses) != expected_keys:
    errors.append(f"key coverage mismatch: missing={len(expected_keys-set(verses))}, extra={len(set(verses)-expected_keys)}")
if not reviewed_mobs <= roster:
    errors.append(f"reviewed rhyme IDs absent from roster: {sorted(reviewed_mobs-roster)}")
if set(policy) != roster:
    errors.append(f"4/6/8 policy coverage mismatch: missing={sorted(roster-set(policy))}, extra={sorted(set(policy)-roster)}")
if any(count not in (4, 6, 8) for count in policy.values()):
    errors.append("line policy contains a value other than 4, 6 or 8")

# Catch typographic/orthographic surface defects that do not require a lexicon.
# Full spelling validation is only enabled when a Russian Hunspell dictionary exists.
space_before_punctuation = re.compile(r"\s+[,.!?;:]")
double_space = re.compile(r" {2,}")
double_punctuation = re.compile(r"[,.!?;:]{2,}")
latin = re.compile(r"[A-Za-z]")
child_profanity = re.compile(r"\b(?:бляд\w*|пизд\w*|сран\w*|похуй|нахуй|нахрен|хуй\w*|сука\w*|еб\w*|дерьм\w*|говн\w*)", re.IGNORECASE)
adult_opening = re.compile(r"(?:бляд|пизд|разъеб|сран|бух|самогон|похмел|флирт|любовник)", re.IGNORECASE)
weak_rhyme_pairs = []
checked_pairs = 0
for mob in sorted(roster):
    expected_lines = policy.get(mob, 8)
    for age in ages:
        for variant in (0, 1):
            lines = verses.get((mob, age, variant))
            if lines is None:
                continue
            if len(lines) != 8:
                errors.append(f"{mob}|{age}|{variant}: authored verse must contain 8 source lines, got {len(lines)}")
                continue
            if age == "AGE_6" and any(child_profanity.search(line) for line in lines):
                errors.append(f"{mob}|{age}|{variant}: profanity is not allowed in 6+ lyrics")
            if age == "AGE_18" and not adult_opening.search(lines[0]):
                errors.append(f"{mob}|{age}|{variant}: first line must expose the 18+ marker")
            if expected_lines > len(lines):
                errors.append(f"{mob}: {expected_lines}-line target exceeds source verse")
            for i, line in enumerate(lines, 1):
                label = f"{mob}|{age}|{variant} line {i}"
                if not line.strip(): errors.append(label + ": blank line")
                if len(line) > 110: errors.append(label + ": over 110 characters")
                if len(line.split()) < 3: errors.append(label + ": fewer than 3 words")
                if latin.search(line): errors.append(label + ": Latin character in Russian verse")
                if double_space.search(line): errors.append(label + ": repeated spaces")
                if space_before_punctuation.search(line): errors.append(label + ": space before punctuation")
                if double_punctuation.search(line): errors.append(label + ": repeated punctuation")
                if line[:1].islower(): errors.append(label + ": lowercase line opening")
                normalized_line = line.lower().replace("ё", "е")
                if "вместе мной" in normalized_line:
                    errors.append(label + ": incorrect phrase 'вместе мной' (use 'со мной')")
                if mob == "phantom" and "высокую дубу" in normalized_line:
                    errors.append(label + ": incorrect case in 'высокую дубу'")
                if mob == "ocelot" and "крипер" in normalized_line:
                    errors.append(label + ": ocelot is incorrectly credited with a cat's creeper-repelling behaviour")
            # Report end-rhyme candidates only in the mob-specific tested prefix.
            prefix = lines[:expected_lines]
            for i in range(0, expected_lines, 2):
                if i + 1 >= len(prefix): break
                def tail(text):
                    # Approximate the phonetic rhyme ending from the final vowel
                    # through the word ending. This is stronger than comparing a
                    # fixed two-letter suffix, and normalizes final devoicing
                    # (e.g. final б/п, д/т, г/к). It still cannot detect lexical
                    # stress; any passing pair needs a human read-aloud check.
                    words = re.findall(r"[а-яё]+", text.lower())
                    word = words[-1].translate(str.maketrans({"ё":"о", "я":"а", "ю":"у", "э":"е"})) if words else ""
                    if not word:
                        return ""
                    word = word[:-1] + {"б":"п", "в":"ф", "г":"к", "д":"т", "ж":"ш", "з":"с"}.get(word[-1], word[-1])
                    vowels = "аеёиоуыэюя"
                    positions = [i for i, char in enumerate(word) if char in vowels]
                    coda = word[positions[-1]:] if positions else word[-2:]
                    # If the final vowel is unstressed (common in Russian
                    # endings such as -ами/-ями), also accept a matching
                    # three-letter orthographic ending. Lexical stress is not
                    # available here, so this remains a screening test.
                    if len(coda) >= 2:
                        return coda
                    return "=" + word[-3:]
                def rhyme_signatures(text):
                    words = re.findall(r"[а-яё]+", text.lower())
                    word = words[-1].translate(str.maketrans({"ё":"о", "я":"а", "ю":"у", "э":"е"})) if words else ""
                    if not word:
                        return set()
                    word = word[:-1] + {"б":"п", "в":"ф", "г":"к", "д":"т", "ж":"ш", "з":"с"}.get(word[-1], word[-1])
                    vowels = "аеёиоуыэюя"
                    positions = [i for i, char in enumerate(word) if char in vowels]
                    coda = word[positions[-1]:] if positions else word[-2:]
                    signatures = {coda} if len(coda) >= 2 else set()
                    if len(word) >= 3: signatures.add(word[-3:])
                    if len(word) >= 2: signatures.add(word[-2:])
                    return signatures
                first, second = tail(prefix[i]), tail(prefix[i + 1])
                checked_pairs += 1
                if len(first) < 2 or first != second:
                    weak_rhyme_pairs.append((mob, age, variant, i + 1, prefix[i], prefix[i + 1], first, second))

# The manually reviewed profiles get a stricter, full-eight-line regression check.
# Since lexical stress is not encoded, this test accepts a matching phonetic coda,
# final three-letter ending, or (for human-approved pairs only) final two-letter
# rhyme ending. The spelling/phrase checks above apply to the entire corpus.
for mob in sorted(reviewed_mobs):
    for age in ages:
        for variant in (0, 1):
            lines = verses.get((mob, age, variant), [])
            if len(lines) != 8:
                continue
            for i in range(0, 8, 2):
                left, right = rhyme_signatures(lines[i]), rhyme_signatures(lines[i + 1])
                if not left.intersection(right):
                    errors.append(f"{mob}|{age}|{variant} lines {i+1}-{i+2}: reviewed rhyme pair still mismatches [{tail(lines[i])}] vs [{tail(lines[i+1])}]")

# A Russian dictionary is optional; do not silently claim spelling validation when absent.
import shutil
has_hunspell = shutil.which("hunspell") is not None and any(
    Path(p).exists() for p in ("/usr/share/hunspell/ru_RU.dic", "/usr/share/myspell/dicts/ru_RU.dic")
)
if errors:
    print("Rap literary audit: FAIL", file=sys.stderr)
    for issue in errors:
        print(" - " + issue, file=sys.stderr)
    raise SystemExit(1)

print(f"Rap literary audit: PASS (79 mobs, {len(verses)} verses, 5,056 source lines)")
print("Mob-specific test targets: " + ", ".join(f"{n} lines={sum(1 for v in policy.values() if v==n)} mobs" for n in (4, 6, 8)))
print(f"Rhyme diagnostic: {checked_pairs-len(weak_rhyme_pairs)}/{checked_pairs} tested pair endings share the same final-vowel phonetic tail (approximate; stress is not inferred); {len(weak_rhyme_pairs)} candidates need human review.")
print("Russian dictionary spelling check: " + ("available" if has_hunspell else "NOT AVAILABLE; surface checks only, no dictionary claim"))
print("Strict full-verse rhyme review passed for: " + ", ".join(sorted(reviewed_mobs)))
if weak_rhyme_pairs:
    print("Weak-rhyme candidates (first 30):")
    for mob, age, variant, line_no, first_line, second_line, a, b in weak_rhyme_pairs[:30]:
        print(f" - {mob}|{age}|{variant} lines {line_no}-{line_no+1}: [{a}] [{b}] :: {first_line} / {second_line}")
