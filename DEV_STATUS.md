# Checkpoint 125.8 — серверная блокировка движения (2026-12-14)

- Добавлен серверный `BattleMovementLockEvents`: игроки в активном кооперативном батле или PvP удерживаются на серверной позиции.
- Блокировка не действует до старта и не действует на участников с неподтверждённым возрастным согласием.
- Survival/adventure: блокировка движения, спринта и скорости; при включении снимает с транспорта. Creative/spectator освобождены.
- Серверные `/tp` и `/spreadplayers` обновляют якорь; Ender Pearl/Chorus Fruit возвращаются к якорю; порталы блокируются. Для других same-dimension телепортаций модов доступен `refreshAfterServerTeleport`.
- Якоря очищаются при disconnect, окончании активного участия и остановке сервера.
- Добавлены policy-тесты. Выполнены статические проверки исходников; Gradle/Forge/JUnit/Minecraft не запускались.
- Подробности: `CHECKPOINT_125_8_REPORT.md`. Следующая проверочная матрица: `NEXT_TASK_125_9_PROMPT.md`.

# Checkpoint 125.6 — short verdict grammar regression fix (2026-12-14)

- Fixed grammatical agreement for the six one-word verdict labels found in the checkpoint 125.5 audit: `Рифмы`, `Слова`, `Ритм`, `Фраза`, `Стих`, `Строки`.
- Unknown one-word labels now use neutral wording (`Это звучит мощно`) rather than guessing grammatical gender/number.
- Added `AiJudgeTest` with assertions for all six labels, neutral fallback, exactly-three-word output, `SentenceEvaluation` and `RapEvaluation` normalization.
- Extended `OfflineFallbackSmoke` and `check-audit-fixes.py` so the core smoke suite directly asserts the grammar cases; the former output-only false positive is closed.
- See `CHECKPOINT_125_6_REPORT.md`. ForgeGradle build, JUnit Platform and in-game tests are not run.

# Checkpoint 125.2 — targeted network/PvP/judge fixes (2026-12-14)

- HUD evaluation feedback is bounded to the 240-character packet limit after verdict + feedback concatenation, including error paths and PvP feedback.
- PvP finalization is now exactly-once: the finished match is atomically claimed from its registry before progression is recorded or results are sent.
- Local judge tokenization retains hyphenated compounds as one word.
- One-word fallback verdict `Слова` now uses grammatically correct `звучат`.
- No Forge/Gradle compilation, JUnit, or in-game tests were run. Other audit findings remain open; see `CHECKPOINT_125_2_REPORT.md`.

# Checkpoint 125 — local sentence judge and mob-themed text modes (2026-12-11)

- Mode 1 now uses `OfflineBattleJudge` as the primary deterministic server evaluator in both mob battles and PvP. Sentence evaluation no longer calls the remote provider. Optional remote AI remains for mob rap-verse generation only.
- PvE sentence templates include the challenged mob in their fixed text. Exact gap counts are enforced: difficulty 1–5 = 2/3/4/5/6 blanks. PvP continues to use neutral shared templates.
- The local sentence judge checks template anchors and order, exact token placement, adjacent repetition, obvious malformed repeated-letter tokens, lexical diversity and optional mob-theme vocabulary. Theme matches add a small bonus only; absence of theme words is not penalized. Feedback explains the checks and their limitations.
- Sentence-mode mob target score ladder: 28/40/52/64/76 by difficulty, modified by archetype (boss-like +10, tactical/intelligent hostile +6, ordinary hostile +3, peaceful/trading mobs −6, otherwise 0). The target is shown to participants when the battle starts. Other modes retain configured mob score.
- Mode 2 now has 20 unique prompts per difficulty (100 total). Mob battles prefer mob-relevant prompts where at least three exist for that mob and level; otherwise the full level pool remains available. PvP uses the shared pool.
- `OfflineFallbackSmoke` now covers the exact gap count across every difficulty, mob-themed tasks, the target ladder, boss-vs-peaceful modifier, theme bonus and unique typing prompt count.
- `bash tools/run-core-smoke.sh`: PASS — 13 lifecycle scenarios, all 79 mob profiles × 5 levels, exact mode-1 gap contracts, 100 unique typing prompts, localization, network/runtime/audit/dialogue/local-judge contracts and rap library audits.
- The local sentence judge remains a transparent heuristic, not a Russian grammar/semantic model or dictionary spellchecker. Forge compilation, JUnit and Minecraft in-game tests were not run.

# DEV STATUS

## Rap text coverage
- Age-specific fallback profiles: 79/79 vanilla mobs.
- Individually authored age-specific packs: 79/79 mobs (checkpoint 92).
- Each individual pack: 4 age categories × 2 variants × 8 lines.
- Total individual content: 632 verses / 5,056 lines.
- Checkpoint 82 added zoglin, ender_dragon, wither, warden, guardian.
- Checkpoint 83 added elder_guardian, dolphin, turtle, squid, glow_squid.
- Checkpoint 84 added cod, salmon, pufferfish, tropical_fish, axolotl.
- Checkpoint 85 added cow, mooshroom, sheep, pig, chicken.
- Checkpoint 87 added allay, bat, bee, camel, cat.
- Checkpoint 88 added donkey, fox, frog, goat, horse.
- Checkpoint 89 added iron_golem, llama, mule, ocelot, panda.
- Checkpoint 90 added parrot, polar_bear, rabbit, skeleton_horse, slime.
- Checkpoint 91 added sniffer, snow_golem, strider, tadpole, trader_llama.
- Checkpoint 92 added villager, wandering_trader, wolf, zombie_horse.
- Remaining generic age-aware fallback profiles: none.
- Second literary-review pass: complete for 79/79 mobs, 632/632 verses / 5,056/5,056 lines. Checkpoint 124 completed the final four profiles: `zombie`, `zombie_horse`, `zombie_villager`, `zombified_piglin`. A full read-aloud stress/cadence and separate orthographic review remain pending.
- Strict four-pair ending regression covers 44 individually reviewed profiles. It checks written endings only and does not infer lexical stress or prove phonetic rhyme.
- Whole-corpus approximate rhyme diagnostic at checkpoint 124: 1,193/1,632 paired endings pass its final-vowel-tail screen; 439 candidates remain for human review. Russian Hunspell/Aspell dictionary is unavailable; surface checks and manual proofreading are not dictionary-grade spellchecking.
- Coverage completion does not mean literary editing is complete; a separate editorial pass is still needed.

## Verification
- Core smoke checks are run via tools/run-core-smoke.sh.
- Forge build and in-game tests are intentionally not run per user instruction.


## Checkpoint 86 — Rap library reconciliation (2026-12-09)

- Audited the three rap sources instead of assuming previous batch reports were a reliable roster.
- `AgeRapLibrary` is the canonical vanilla roster: 79 unique mob IDs.
- `HandcraftedAgeRapLibrary` contains 50 unique mob IDs × 4 age tiers × 2 variants = 400 individually stored 8-line verses (3,200 lines).
- The remaining 29 IDs are exactly: allay, bat, bee, camel, cat, donkey, fox, frog, goat, horse, iron_golem, llama, mule, ocelot, panda, parrot, polar_bear, rabbit, skeleton_horse, slime, sniffer, snow_golem, strider, tadpole, trader_llama, villager, wandering_trader, wolf, zombie_horse. These still use the age-aware generic fallback; they are not counted as individually handcrafted.
- `MobDialogueLibrary` retains legacy curated rap for 41 IDs. For all 41, the age-aware `AgeRapLibrary` branch takes precedence, so those legacy curated entries are currently shadowed in the rap battle path. They are retained for compatibility; no content was deleted.
- Removed the duplicate hardcoded 50-mob support switch and hardcoded count from `HandcraftedAgeRapLibrary`; support/count now derive from actual verse keys.
- Reworked `check-handcrafted-rap-library.py` to derive the canonical roster from `AgeRapLibrary`, verify exact 4×2 coverage for every handcrafted mob, and list the remaining 29. Added `audit-rap-library.py` to print the three-way coverage inventory.
- Updated source-contract checks and smoke-test wording so generated fallback variants are not mislabeled as individually curated verses.
- Core smoke suite: PASS (13 lifecycle scenarios plus offline, localization, network, runtime, audit, dialogue, handcrafted-library and local-judge checks). Forge compilation and in-game tests are intentionally not run.


## Checkpoint 87 — Handcrafted rap batch 11 (2026-12-09)

- Continued from checkpoint 86's source-derived 29-mob missing list; did not re-add any existing profile.
- Added exactly five previously missing profiles: `allay`, `bat`, `bee`, `camel`, `cat`.
- Each profile has 4 age categories × 2 distinct variants × 8 lines.
- New total: 55/79 handcrafted age-specific profiles, 440 verses / 3,520 lines; 24 profiles remain on generic age-aware fallback.
- Updated `OfflineFallbackSmoke` to verify the exact 55 handcrafted IDs and updated dialogue contract assertions.
- Full `bash tools/run-core-smoke.sh`: PASS, including 13 lifecycle scenarios, all 79 mob profiles × 5 difficulty levels, network/runtime/localization/audit contracts, handcrafted library audit and local rap judge.
- Forge compilation and in-game tests remain intentionally unrun.

## Checkpoint 88 — Handcrafted rap batch 12 (2026-12-09)

- Continued from the source-derived missing list in checkpoint 87.
- Added exactly five previously missing profiles: `donkey`, `fox`, `frog`, `goat`, `horse`.
- Each profile has 4 age categories × 2 distinct variants × 8 lines.
- New total: 60/79 handcrafted age-specific profiles, 480 verses / 3,840 lines; 19 profiles remain on generic age-aware fallback.
- Updated `OfflineFallbackSmoke` to verify the exact 60 handcrafted IDs and updated dialogue contract assertions.
- Full `bash tools/run-core-smoke.sh`: PASS, including 13 lifecycle scenarios, all 79 mob profiles × 5 difficulty levels, network/runtime/localization/audit contracts, handcrafted library audit and local rap judge.
- Forge compilation and in-game tests remain intentionally unrun.


## Checkpoint 89 — Handcrafted rap batch 13 (2026-12-09)

- Continued from checkpoint 88's source-derived 19-mob missing list; checked actual `VERSES` keys before editing.
- Added exactly five previously missing profiles: `iron_golem`, `llama`, `mule`, `ocelot`, `panda`. No existing profile was overwritten or duplicated.
- Each profile has 4 age categories × 2 distinct variants × 8 lines.
- New total: 65/79 handcrafted age-specific profiles, 520 verses / 4,160 lines; 14 profiles remain on generic age-aware fallback.
- Removed the second hardcoded 60-mob handcrafted list from `OfflineFallbackSmoke`; the check now counts actual supported IDs while iterating the existing roster array.
- Updated `check-handcrafted-rap-library.py` and dialogue source-contract checks to require 65 actual profiles / 520 verse entries.
- Full `bash tools/run-core-smoke.sh`: PASS (13 lifecycle scenarios, offline fallback, localization, network/runtime/audit contracts, dialogue contract, handcrafted library audit and local rap judge).
- Forge compilation and in-game tests are intentionally not run per user instruction.


## Checkpoint 90 — Handcrafted rap batch 14 (2026-12-09)

- Continued from checkpoint 89's source-derived 14-mob missing list; checked actual `VERSES` keys before editing.
- Added exactly five previously missing profiles: `parrot`, `polar_bear`, `rabbit`, `skeleton_horse`, `slime`. No existing profile was overwritten or duplicated.
- Each profile has 4 age categories × 2 distinct variants × 8 lines.
- New total: 70/79 handcrafted age-specific profiles, 560 verses / 4,480 lines; 9 profiles remain on generic age-aware fallback.
- Updated `OfflineFallbackSmoke`, `check-dialogue-fallback.py` and `check-handcrafted-rap-library.py` to expect 70 actual profiles / 560 verse entries.
- Added a few wording corrections during review of the new batch (e.g. awkward phrases and a Latin-character typo caught by the checker).
- Full `bash tools/run-core-smoke.sh`: PASS (13 lifecycle scenarios, offline fallback, localization, network/runtime/audit contracts, dialogue contract, handcrafted library audit and local rap judge).
- Forge compilation and in-game tests are intentionally not run per user instruction.


## Checkpoint 91 — Handcrafted rap batch 15 (2026-12-09)

- Continued from checkpoint 90's source-derived 9-mob missing list; checked actual `VERSES` keys before editing.
- Added exactly five previously missing profiles: `sniffer`, `snow_golem`, `strider`, `tadpole`, `trader_llama`. No existing profile was overwritten or duplicated.
- Each profile has 4 age categories × 2 distinct variants × 8 lines.
- New total: 75/79 handcrafted age-specific profiles, 600 verses / 4,800 lines; 4 profiles remain on generic age-aware fallback.
- Updated `OfflineFallbackSmoke`, `check-dialogue-fallback.py` and `check-handcrafted-rap-library.py` to verify 75 actual profiles / 600 verse entries.
- Tightened the adult-language smoke marker to recognize `сран*`; added an adult-language marker to the snow-golem 18+ verse after the test exposed the gap.
- Full `bash tools/run-core-smoke.sh`: PASS (13 lifecycle scenarios, offline fallback, localization, network/runtime/audit contracts, dialogue contract, handcrafted library audit and local rap judge).
- Forge compilation and in-game tests are intentionally not run per user instruction.


## Checkpoint 92 — Handcrafted rap batch 16 (2026-12-09)

- Continued from the audited checkpoint 91 remainder; confirmed the four missing IDs from actual verse keys.
- Added exactly four individual profiles: `villager`, `wandering_trader`, `wolf`, `zombie_horse`.
- Each profile has 4 age categories × 2 distinct variants × 8 lines. Added 32 verses / 256 lines.
- Complete total: 79/79 canonical vanilla mobs, 632 verses / 5,056 lines; no mob uses the generic age-aware fallback for rap verses.
- Updated `OfflineFallbackSmoke`, `check-dialogue-fallback.py`, and `check-handcrafted-rap-library.py` to enforce 79 actual individual profiles.
- Smoke testing caught adult-language markers that appeared too late in a couple of 18+ verses for the shorter difficulty structures; moved explicit adult-register markers into the opening lines.
- Full `bash tools/run-core-smoke.sh`: PASS (13 lifecycle scenarios; offline fallback across all 79 mobs and five difficulty tiers; localization, network/runtime/audit contracts; 79-profile dialogue and handcrafted-library checks; local deterministic rap judge contract).
- Forge compilation and in-game tests were not run, per instruction. The checks do not assess rhyme quality, meter, naturalness, or every mob-specific factual detail.


## Checkpoint 93 — Editorial review batch 1 (2026-12-09)

- Started the separate literary review after completing all 79 mob profiles.
- Reviewed and revised all 40 verses / 320 lines for the first five canonical mobs: `allay`, `axolotl`, `bat`, `bee`, `blaze`.
- Corrected awkward phrasing, grammar, weak or nonsensical lines, and strengthened mob-specific details while preserving the four age tiers and two variants per tier.
- This is an initial editorial pass; approximate rhymes and meter still require further polishing. No claim is made that the full 632-verse library is now editorially complete.
- Handcrafted structure check and full core smoke suite: PASS.
- Forge compilation and in-game tests remain unrun per instruction.

## Rap editorial progress
- Checkpoint 93: first editorial batch completed (`allay`, `axolotl`, `bat`, `bee`, `blaze`) — 40 verses / 320 lines.
- Checkpoint 94: second editorial batch completed (`bogged`, `camel`, `cat`, `cave_spider`, `chicken`) — 40 verses / 320 lines.
- Editorial review completed so far: 10/79 mobs, 80/632 verses, 640/5,056 lines. Remaining profiles are not yet editorially reviewed.
- Both batches passed the core smoke suite. Literary meter and stress still need a later read-aloud polish pass.

## Checkpoint 95 — Rap editorial review batch 3 (2026-12-09)

- Continued from checkpoint 94 and checked actual verse keys to avoid repeating already reviewed profiles.
- Reviewed and revised `cod`, `cow`, `creeper`, `dolphin`, and `donkey`: 40 verses / 320 lines across all four age tiers and both variants.
- Corrected awkward phrasing and weak imagery; strengthened fish schooling/depth, cow/farm/bass, creeper stealth/fuse/explosion, dolphin echolocation/pod/swimming, and donkey endurance/load/trail motifs.
- Full core smoke suite: PASS. No Forge compile or in-game tests, per instruction.
- Editorial progress: 15/79 mobs; 120/632 verses; 960/5,056 lines. 64 mobs remain. A later meter/stress read-aloud pass is still needed.


## Checkpoint 96 — Rap editorial review batch 4 (2026-12-09)

- Reviewed and revised `drowned`, `elder_guardian`, `ender_dragon`, `enderman`, and `endermite`: 40 verses / 320 lines across all four age tiers and both variants.
- Corrected awkward phrasing and weak or inaccurate images; strengthened underwater/monument, End dragon/crystal, Enderman teleportation/block-carrying, and Endermite pearl/portal motifs.
- Full core smoke suite: PASS. No Forge compile or in-game tests, per instruction.
- Editorial progress: 20/79 mobs; 160/632 verses; 1,280/5,056 lines. 59 mobs remain. A later meter/stress read-aloud pass is still needed.

## Checkpoint 97 — Rap editorial review batch 5 (2026-12-09)

- Checked the actual verse keys before editing; reviewed the next five profiles: `evoker`, `fox`, `frog`, `ghast`, `glow_squid`.
- Revised 40 verses / 320 lines across all four age tiers and both variants.
- Strengthened evoker spell/woodland-mansion identity, fox stealth and non-aggressive behaviour, frog habitat/jumping/tongue, ghast Nether/fireball motifs, and glow-squid underwater appearance. Corrected misleading glow-squid lamp/illumination claims and awkward phrasing.
- Full core smoke suite: PASS. No Forge compile or in-game tests, per user instruction.
- Editorial progress: 25/79 mobs; 200/632 verses; 1,600/5,056 lines. 54 mobs remain. A later meter/stress read-aloud pass is still needed.

## Checkpoint 98 — Rap editorial review batch 6 (2026-12-09)

- Checked the actual verse keys and reviewed `goat`, `guardian`, `hoglin`, `horse`, and `husk`; no already-reviewed mob was repeated.
- Revised 40 verses / 320 lines across all four age tiers and both variants.
- Strengthened mountain-goat ledge/horn details, guardian monument/beam/spikes, hoglin crimson-forest charge/tusks, horse gallop/agency, and husk desert/heat identity.
- Smoke testing caught that adult-language markers could appear after the first two lines, while difficulty 1 only displays a two-line prefix. Moved an explicit 18+ marker into the opening line of both variants for every mob in this batch; reran the full suite successfully.
- Full `bash tools/run-core-smoke.sh`: PASS (13 lifecycle scenarios, offline fallback, localization, network/runtime/audit contracts, dialogue contract, handcrafted library audit and local rap judge contract).
- Editorial progress: 30/79 mobs; 240/632 verses; 1,920/5,056 lines. 49 mobs remain. A later meter/stress read-aloud pass is still needed.
- Forge compilation and in-game tests were not run, per user instruction.

## Checkpoint 99 — Rap editorial review batch 7 (2026-12-09)

- Checked actual verse keys and reviewed the next five canonical profiles: `illusioner`, `iron_golem`, `llama`, `magma_cube`, and `mooshroom`; no previously reviewed profile was repeated.
- Revised 40 verses / 320 lines across all four age tiers and both variants.
- Strengthened illusionist misdirection, iron-golem village protection, llama caravan/spit behaviour, magma-cube splitting and Nether heat, and mooshroom/mycelium identity. Kept ordinary llama distinct from trader llama.
- Full `bash tools/run-core-smoke.sh`: PASS (13 lifecycle scenarios, offline fallback, localization, network/runtime/audit contracts, dialogue contract, handcrafted library audit and local rap judge contract).
- Editorial progress: 35/79 mobs; 280/632 verses; 2,240/5,056 lines. 44 mobs remain. A later meter/stress read-aloud pass is still needed.
- Forge compilation and in-game tests were not run, per instruction.

## Checkpoint 100 — Rap editorial review batch 8 (2026-12-09)

- Checked actual verse keys and reviewed `pig`, `piglin`, `piglin_brute`, `pillager`, and `polar_bear`; no previously reviewed profile was repeated.
- Revised 40 verses / 320 lines across all four age tiers and both variants.
- Strengthened pig/mud/farm identity, piglin gold bartering, brute treasure guarding, pillager crossbow/outpost tactics, and polar-bear ice/cub-protection themes. Kept piglin distinct from piglin brute.
- Ensured both 18+ variants for each of these five mobs begin with explicit adult-language markers, visible at the shortest difficulty prefix.
- Full `bash tools/run-core-smoke.sh`: PASS (13 lifecycle scenarios, offline fallback, localization, network/runtime/audit contracts, dialogue co
## Checkpoint 111 — second literary review cycle, batch 4 (2026-12-09)

- Reviewed the next five profiles after checkpoint 110: `drowned`, `elder_guardian`, `ender_dragon`, `enderman`, and `endermite`.
- Reworked 40 verses / 320 lines across all four age tiers and both variants. Parsed diff against checkpoint 110 confirms only those 40 verse keys changed.
- Tightened Minecraft-specific details: drowned trident rarity, Elder Guardian beam/spikes/mining fatigue, Ender Dragon crystal healing and breath, Enderman eye-contact/teleport/water behaviour, and Endermite's rare pearl-triggered appearance.
- Both 18+ variants per mob start with recognized adult-language markers; 6+ remains profanity-free.
- Removed checkpoint report files through 108 from this working folder; retained reports 109 and 110 and added 111. Source files and status history were retained.
- `audit-rap-library.py`, `check-handcrafted-rap-library.py`, the exact-key editorial diff, age/line checks and full `run-core-smoke.sh`: PASS.
- No Forge compile, JUnit or in-game test was run, per instruction.
- First editorial pass: 79/79 mobs (checkpoints 93–107). Second editorial pass: 20/79 mobs, 160/632 verses, 1,280/5,056 lines (checkpoints 108–111). Meter/stress read-aloud pass remains pending.

## Checkpoint 112 — second literary review cycle, batch 5 (2026-12-10)

- Reviewed the next five profiles after checkpoint 111: `evoker`, `fox`, `frog`, `ghast`, and `glow_squid`.
- Reworked 40 verses / 320 lines across all four age tiers and both variants.
- Strengthened evoker mansion/spell identity, fox stealth and taiga behaviour, frog jump/tongue and Minecraft prey, ghast Nether/fireball/deflection details, and glow-squid visual glow/ink without claiming it illuminates its surroundings.
- Removed inaccurate frog insect-feeding references and several awkward/forced lines. Both 18+ variants per mob start with explicit adult-language markers; 6+ remains profanity-free.
- Exact-key diff against checkpoint 111: precisely the 40 expected verse entries changed, with no unrelated verse changes. All verses remain eight lines; maximum line length 110 characters.
- `audit-rap-library.py`, `check-handcrafted-rap-library.py`, age/line checks and full `run-core-smoke.sh`: PASS.
- Checkpoint report artifacts through 108 inclusive are absent; reports 109–112 are retained. Historical source/status history was not deleted.
- No Forge compile, JUnit or in-game test was run, per instruction.
- First editorial pass: 79/79 mobs. Second editorial pass: 25/79 mobs, 200/632 verses, 1,600/5,056 lines. 54 mobs remain. A separate read-aloud stress/cadence pass remains pending.

## Checkpoint 113 — second literary review cycle, batch 6 (2026-12-10)

- Reviewed the next five profiles after checkpoint 112: `goat`, `guardian`, `hoglin`, `horse`, and `husk`.
- Reworked exactly 40 verses / 320 lines across all four age tiers and both variants.
- Strengthened goat mountain movement/ramming, guardian monument beam and spikes, hoglin crimson-forest behaviour and warped-fungus fear, horse taming/saddle/jumping (without incorrectly giving it chest storage), and husk desert/daylight/hunger identity.
- Corrected awkward phrasing and gameplay inaccuracies. 18+ variants have explicit adult-language openings; 6+ remains profanity-free.
- Exact-key diff against checkpoint 112: precisely the 40 expected verse entries changed, with no unrelated verse changes. All verses remain eight lines; maximum line length 110 characters.
- `audit-rap-library.py`, `check-handcrafted-rap-library.py`, age/line checks and full `run-core-smoke.sh`: PASS.
- Checkpoint report artifacts through 108 inclusive are absent; reports 109–113 are retained. Historical `DEV_STATUS.md` entries were preserved; temporary status file removed.
- No Forge compile, JUnit or in-game test was run, per instruction.
- First editorial pass: 79/79 mobs. Second editorial pass: 30/79 mobs, 240/632 verses, 1,920/5,056 lines. 49 mobs remain. A separate read-aloud stress/cadence pass remains pending.

## Checkpoint 114 — second literary review cycle, batch 7 (2026-12-10)

- Reviewed the next five profiles after checkpoint 113: `illusioner`, `iron_golem`, `llama`, `magma_cube`, and `mooshroom`.
- Reworked exactly 40 verses / 320 lines across all four age tiers and both variants.
- Strengthened illusioner duplicate-image/bow tactics, iron-golem village defence, llama caravan and chest role, magma-cube splitting/jumping, and mooshroom shearing/stew mechanics.
- Corrected grammar and weak or nonsensical imagery; removed inaccurate implications that mooshrooms regrow their mushrooms after shearing or that llamas are rideable.
- Exact-key diff against checkpoint 113: precisely the 40 expected verse entries changed, with no unrelated verse changes. All verses remain eight lines; maximum line length 45 characters.
- Both 18+ variants per mob begin with explicit adult-language markers; 6+ remains profanity-free.
- `audit-rap-library.py`, `check-handcrafted-rap-library.py`, age/line checks and full `run-core-smoke.sh`: PASS.
- Checkpoint report artifacts through 108 inclusive remain absent; reports 109–114 are retained. Historical `DEV_STATUS.md` entries were preserved.
- No Forge compile, JUnit or in-game test was run, per instruction.
- First editorial pass: 79/79 mobs. Second editorial pass: 35/79 mobs, 280/632 verses, 2,240/5,056 lines. 44 mobs remain. A separate read-aloud stress/cadence pass remains pending.


## Checkpoint 115 — рифма, орфография и тесты длины куплетов (2026-12-10)

- Проверены и отредактированы следующие пять профилей после checkpoint 114: `mule`, `ocelot`, `panda`, `parrot`, `phantom`. Изменено ровно 40 возрастных вариантов (320 строк); точечный diff подтвердил отсутствие изменений в остальных 592 записях.
- Проверялись рифмующиеся окончания, грамотность и естественность русских фраз, а также соответствие Minecraft-механикам. Устранены неверная способность оцелота отпугивать криперов, неестественные формулировки о мулах/пандах/попугаях и ошибки в описании фантома.
- Добавлена тестовая политика 4/6/8 строк на весь ростер: 36 пассивных/фоновых/спутниковых мобов — 4 строки; 40 обычных враждебных или обороняющихся — 6; `ender_dragon`, `wither`, `warden` — 8. `OfflineFallbackSmoke` проверяет реальный `MobDialogueLibrary.rapVerse` для каждого моба, всех четырёх возрастных категорий и обоих вариантов. Игровая сложность не менялась: runtime по-прежнему выбирает префиксы 2/3/4/6/8 строк по уровню.
- Добавлен `check-rap-literary.py`: проверка 632 записей, поверхностные орфографические/типографические правила, покрытие политики и диагностический экран рифм. Для пяти обработанных профилей вычитаны все 40 куплетов; регрессионная проверка четырёх рифмующихся пар каждого восьмистрочного куплета (160 пар) проходит.
- Ограничение: фонетический экран не распознаёт ударения. По тестируемым отрывкам всего корпуса 967/1 632 окончаний проходят приближённое сравнение; 665 пар требуют ручной оценки и часть может быть ложными срабатываниями. Русский Hunspell-словарь отсутствует, поэтому полная словарная орфографическая проверка не заявляется. Вычитка вслух на ударения/ритм остаётся отдельным этапом.
- `audit-rap-library.py`, `check-handcrafted-rap-library.py`, `check-rap-literary.py` и полный `run-core-smoke.sh`: PASS. Forge compile, JUnit и in-game tests не запускались по прежней договорённости.
- Второй редакторский проход: 40/79 мобов, 320/632 куплетов, 2 560/5 056 строк; осталось 39 мобов.

## Correction to checkpoint 115 — проверка запинок

- Предыдущая проверка запинок оказалась недостаточной: она проверяла наличие маркера «Э-э…», но не требовала реального пропуска последнего слова и срыва рифмующейся концовки. Поэтому утверждение checkpoint 115 о заметных сбоях на низких уровнях было чрезмерным.
- В checkpoint 116 эта проверка заменена тестом фактического отображаемого текста на всех уровнях сложности.

## Checkpoint 116 — исполнение по сложности и регрессия 4/6/8 (2026-12-10)

- Добавлен `RapPerformance`, который меняет только вывод моба, не разрушая исходный восьмистрочный текст в библиотеке. Уровень 1: два пропуска конечных слов и заметная запинка; уровень 2: один сорванный конец рифмы и одна запинка; уровень 3: один локальный пропуск конечного слова; уровень 4: только редкая запинка с вероятностью 1/8, без обрезания концов; уровень 5: чистое исполнение.
- Запинки не зависят от возрастной категории: 6+, 12+, 16+ и 18+ используют одну и ту же частоту сбоев, меняется только сам текст. В одном стартовом куплете зомби 18+ ругательство перенесено ближе к началу, чтобы срыв последнего слова на уровне 1 не скрывал весь взрослый маркер.
- `OfflineFallbackSmoke` теперь проверяет реальный результат `MobDialogueLibrary.rapVerse`, а не просто наличие любого маркера: точное число строк, конкретные позиции потерянных окончаний, наличие/отсутствие запинок, чистое исполнение на уровне 5. Проверка выполняется для всех 79 ванильных мобов, пяти уровней, четырёх возрастных категорий и двух авторских вариантов. Отдельная серия из 512 вызовов контролирует, что вероятность запинки на уровне 4 остаётся редкой (примерно 1/8).
- Дополнительно сохранена отдельная политика 4/6/8 строк по роли моба: 36 профилей × 4 строки, 40 × 6 строк, 3 босса × 8 строк. Тест сверяет полный ростер и фактический вывод для всех возрастных категорий/вариантов. Игровая сложность отдельно сохраняет структуру 2/3/4/6/8 строк.
- Добавлен `RAP_DELIVERY_LEVELS.md` с правилами поведения и границами тестирования. Обновлены README и верхний статус `PROJECT_SPEC_AND_PROGRESS.md`.
- Удалены неиспользуемые одноразовые скрипты `add_batch62.py`, `add_batch63.py` и устаревший отчёт checkpoint 115, заменённый актуальным `CHECKPOINT_116_REPORT.md`. История прогресса сохранена в `DEV_STATUS.md`.
- Полный `bash tools/run-core-smoke.sh`: PASS — 13 lifecycle сценариев; OfflineFallbackSmoke; политика 4/6/8 (36/40/3); локализация; network/runtime/audit/dialogue контракты; библиотека 79 мобов; литературный и локальный судья.
- Forge-компиляция, JUnit и запуск в Minecraft не выполнялись.


## Checkpoint 117 — второй литературный проход, партия 9 (2026-12-10)

- После checkpoint 116 вручную проверены следующие пять ещё не прошедших второй редакторский цикл профилей: `pig`, `piglin`, `piglin_brute`, `pillager`, `polar_bear`.
- Переработаны ровно 40 куплетов / 320 исходных строк: 4 возрастные категории × 2 варианта × 5 мобов. Diff по разобранным ключам подтверждает, что изменились только эти 40 записей; остальные 592 куплета не затронуты.
- Проверены парные рифмующиеся окончания во всех четырёх парах каждого куплета, орфография/пунктуация/грамматика на уровне ручной вычитки, естественность русских фраз и соответствие Minecraft-механикам. Исправлены неточные формулировки о бартере и золотой броне пиглинов, поведении пиглина-брута, арбалетчика и защите медвежонка белым медведем.
- В `check-rap-literary.py` добавлены регрессии: 6+ не содержит обсценной лексики; первая строка каждого 18+ варианта обязана показывать взрослый маркер; все четыре пары полных восьмистрочных куплетов проверяются для десяти вручную рассмотренных профилей. Автоматический рифменный экран по всему корпусу остаётся эвристикой без словарного ударения.
- Текущая диагностика всего корпуса: 998/1 632 окончаний проходят приближённое сравнение по финальной гласной/окончанию; 634 пары остаются кандидатами для ручной проверки. Для этой партии строгая парная проверка проходит для всех 40 куплетов (160 пар).
- `tools/rap-line-policy.tsv` и поведение уровней 1–5 сохранены без изменения. Проверка 4/6/8 продолжает охватывать 36/40/3 моба; runtime-исполнение продолжает использовать 2/3/4/6/8 строк по сложности.
- `python3 tools/check-rap-literary.py`, `python3 tools/check-handcrafted-rap-library.py`, `python3 tools/audit-rap-library.py` и полный `bash tools/run-core-smoke.sh`: PASS. Core suite: 13 lifecycle сценариев; 79 профилей × 5 уровней; delivery stumbles; четыре возрастные категории; обе версии; тесты политики 4/6/8; локализация, сетевые/runtime/audit/dialogue/local-judge source-contracts.
- Русский Hunspell/Aspell словарь недоступен: заявляется ручная вычитка партии и поверхностные автоматические проверки, а не словарная проверка всей библиотеки. Ударения и ритм под бит ещё требуют отдельного чтения вслух.
- Второй редакторский проход: 45/79 мобов, 360/632 куплетов, 2 880/5 056 строк; осталось 34 моба. Следующая партия: `pufferfish`, `rabbit`, `ravager`, `salmon`, `sheep`.
- Forge-компиляция, JUnit и игровой тест не запускались.


## Checkpoint 118 — второй редакторский проход, партия 10 (2026-12-10)

- Проверены и переработаны `pufferfish`, `rabbit`, `ravager`, `salmon`, `sheep`: 40 куплетов / 320 исходных строк, четыре возрастные категории и два варианта.
- Точный diff разобранных ключей против checkpoint 117 подтвердил ровно 40 ожидаемых изменений; остальные 592 куплета не затронуты.
- Перепроверены рифмующиеся пары, русская грамматика/орфография/пунктуация и соответствие механикам Minecraft. Для лосося убраны утверждения об активной миграции против течения; для разорителя уточнена рейдовая роль; для овцы — связь отрастания шерсти с поеданием травы; для кролика и иглобрюха уточнены игровые особенности.
- `tools/rap-rhyme-reviewed-mobs.txt` расширен до 15 профилей; строгая регрессия четырёх пар окончаний проверяет все 40 куплетов этой партии. Она не доказывает словарное ударение и не заменяет чтение вслух.
- `audit-rap-library.py`, `check-handcrafted-rap-library.py`, `check-rap-literary.py` и полный `bash tools/run-core-smoke.sh`: PASS. Core suite: 13 lifecycle сценариев; 79 мобов × 5 уровней; 4/6/8 политика (36/40/3); четыре возрастные категории, два варианта; offline fallback, локализация, network/runtime/audit/dialogue/local-judge contracts.
- Рифменная диагностика: 1 022/1 632 пар проходят приближённую проверку финального звукового хвоста; 610 требуют человеческой оценки. Русский Hunspell/Aspell словарь отсутствует; словарная автоматическая проверка орфографии не заявляется.
- `RapPerformance`, runtime 2/3/4/6/8 и `rap-line-policy.tsv` (4/6/8) не менялись. Forge-компиляция, JUnit и игровой тест не запускались.
- Второй редакторский проход: 50/79 мобов, 400/632 куплета, 3 200/5 056 строк; осталось 29 мобов. Следующая партия: `shulker`, `silverfish`, `skeleton`, `skeleton_horse`, `slime`.


## Checkpoint 119 — второй литературный проход, партия 11 (2026-12-11)

- Обработаны следующие пять профилей: `shulker`, `silverfish`, `skeleton`, `skeleton_horse`, `slime`. Переработаны ровно 40 куплетов / 320 исходных строк для четырёх возрастных категорий и двух вариантов.
- Точный diff по разобранным ключам против checkpoint 118 подтвердил ровно 40 ожидаемых изменений; остальные 592 куплета не затронуты.
- Проверены парные окончания всех четырёх строфических пар; пять профилей добавлены в `tools/rap-rhyme-reviewed-mobs.txt`, теперь строгая проверка охватывает 20 профилей. Тематические детали уточнены для шалкера, чешуйницы, скелета, скелетной лошади и слизня.
- Сохранены 6+ без обсценной лексики и явный взрослый маркер в первой строке 18+. Smoke-тест обнаружил схлопывание возрастных вариантов после первой редакции; возрастные фреймы 12+/16+ добавлены и проверка повторно пройдена. При этом стилистическое различие категорий и естественность отдельных строк всё ещё требуют отдельной литературной доводки; прохождение smoke не является оценкой художественного качества.
- `audit-rap-library.py`, `check-handcrafted-rap-library.py`, `check-rap-literary.py`, точный diff и полный `bash tools/run-core-smoke.sh`: PASS. Core suite: 13 lifecycle сценариев; 79 профилей × 5 уровней; 4/6/8 политика (36/40/3); возрастные категории и два варианта; offline fallback, локализация, network/runtime/audit/dialogue/local-judge contracts.
- Рифменная диагностика: 1 061/1 632 пар проходят приближённую проверку финального звукового хвоста; 571 остаётся кандидатом для ручной оценки. Алгоритм не определяет словарное ударение. Русский Hunspell/Aspell словарь отсутствует, поэтому словарная автоматическая орфография не заявляется.
- `RapPerformance`, runtime 2/3/4/6/8 и `rap-line-policy.tsv` (4/6/8) не менялись. Forge-компиляция, JUnit и игровой тест не запускались.
- Второй редакторский проход: 55/79 мобов, 440/632 куплета, 3 520/5 056 строк; осталось 24 моба. Следующая партия: `sniffer`, `snow_golem`, `spider`, `squid`, `stray`.


## Checkpoint 120 — второй литературный проход, партия 12 (2026-12-11)

- Проверены `sniffer`, `snow_golem`, `spider`, `squid`, `stray`: переработаны 40 куплетов / 320 исходных строк, все четыре возрастные категории и оба варианта.
- Точный diff по разобранным ключам против checkpoint 119 подтвердил ровно 40 ожидаемых изменений; остальные 592 куплета не затронуты.
- Перепроверены четыре пары окончаний всех 40 куплетов. Для паука удалены игровые утверждения о самостоятельном плетении паутины/ловушек; акцент перенесён на лазание по стенам, ночное поведение и атаку сверху. Для нюхача, снежного голема, кальмара и зимогора уточнены игровые детали.
- `tools/rap-rhyme-reviewed-mobs.txt` расширен до 25 профилей. Строгая проверка окончания пар проходит, но не распознаёт лексическое ударение и не заменяет чтение вслух. 6+ без обсценной лексики; 18+ с взрослым маркером в первой строке.
- `audit-rap-library.py`, `check-handcrafted-rap-library.py`, `check-rap-literary.py` и полный `bash tools/run-core-smoke.sh`: PASS. Core suite: 13 lifecycle сценариев; 79 профилей × 5 уровней; политика 4/6/8 (36/40/3); четыре возрастные категории и два варианта; offline fallback, локализация, network/runtime/audit/dialogue/local-judge contracts.
- Рифменная диагностика: 1 075/1 632 пар проходят приближённое сравнение финального звукового хвоста; 557 остаются кандидатами для человеческой оценки. Алгоритм не определяет ударения. Русский Hunspell/Aspell словарь отсутствует; словарная автоматическая проверка орфографии не заявляется.
- `RapPerformance`, runtime 2/3/4/6/8 и `rap-line-policy.tsv` (4/6/8) не менялись. Forge-компиляция, JUnit и игровой тест не запускались.
- Второй редакторский проход: 60/79 мобов, 480/632 куплета, 3 840/5 056 строк; осталось 19 мобов. Следующая партия: `strider`, `tadpole`, `trader_llama`, `tropical_fish`, `turtle`.


## Checkpoint 121 — второй литературный проход, партия 13 (2026-12-11)

- Переработаны следующие пять профилей после checkpoint 120: `strider`, `tadpole`, `trader_llama`, `tropical_fish`, `turtle`. Изменены ровно 40 куплетов / 320 исходных строк: четыре возрастные категории × два варианта × пять мобов. Точный разбор ключей и diff против реально приложенного архива checkpoint 120 подтвердили, что изменились ровно эти 40 записей; остальные 592 куплета совпадают с исходником.
- Проверены и отредактированы окончания всех четырёх пар в каждом куплете, естественность русских фраз, орфография/пунктуация на уровне ручной вычитки и игровые детали Minecraft 1.20.1. Для лавомерки уточнены седло, удочка с искажённым грибом, движение по лаве и дрожь вне тёплой среды; для головастика — превращение в лягушку и зависимость её окраса от биома взросления; для ламы торговца — караван, привязь, ковёр и плевок; для тропической рыбы — разнообразие окраски без приписывания дельфиньих способностей; для черепахи — домашний пляж, кладка на песке и щитки при взрослении.
- `tools/rap-rhyme-reviewed-mobs.txt` расширен до 30 профилей. Строгая проверка четырёх пар окончаний проходит для всех 40 куплетов партии. Это регрессионная проверка написанных окончаний, а не доказательство ударной/фонетической рифмы.
- `python3 tools/audit-rap-library.py`: PASS (79 профилей, 79 age-aware профилей, generic fallback отсутствует). `python3 tools/check-handcrafted-rap-library.py`: PASS (632 куплета / 5 056 строк, 4 возрастные категории × 2 варианта). `python3 tools/check-rap-literary.py`: PASS; 6+ без обсценной лексики, 18+ с взрослым маркером в первой строке, политика 4/6/8 сохранена.
- Диагностика всего корпуса: 1 103/1 632 парных окончаний проходят приближённую проверку финального звукового хвоста; 529 остаются кандидатами для человеческой оценки. Алгоритм не определяет лексическое ударение. Русский Hunspell/Aspell словарь недоступен, поэтому словарная автоматическая проверка орфографии не заявляется.
- Полный `bash tools/run-core-smoke.sh`: PASS — 13 lifecycle-сценариев; 79 мобов × 5 уровней; тесты исполнения и запинок; политика 4/6/8 (36/40/3); четыре возрастные категории и два варианта; offline fallback; локализация; network/runtime/audit/dialogue/local-judge contracts.
- `RapPerformance` и `tools/rap-line-policy.tsv` не изменялись. Forge-компиляция, JUnit и внутриигровые тесты не запускались.
- Второй редакторский проход: 65/79 мобов, 520/632 куплета, 4 160/5 056 строк; осталось 14 мобов. Следующая партия: `vex`, `villager`, `vindicator`, `wandering_trader`, `warden`.

## Checkpoint 124 — второй литературный проход, заключительная партия (2026-12-11)

- Завершён второй редакторский проход по всем 79 мобам. Последняя партия: `zombie`, `zombie_horse`, `zombie_villager`, `zombified_piglin`; изменены ровно 32 куплета / 256 строк. Точный parsed-key diff против checkpoint 123 подтвердил, что остальные 600 куплетов не изменились.
- В текстах сохранены особенности: зомби горит под прямым солнцем; зомби-лошадь не появляется естественно в обычном выживании и может быть призвана; зомби-житель лечится эффектом слабости и золотым яблоком с ожиданием превращения; зомбифицированный пиглин нейтрален до провокации, после которой группа становится враждебной.
- `tools/rap-rhyme-reviewed-mobs.txt` теперь охватывает 44 профиля. `audit-rap-library.py`, `check-handcrafted-rap-library.py`, `check-rap-literary.py` и `run-core-smoke.sh` прошли. Smoke: 13 lifecycle-сценариев и основные offline/localization/network/runtime/audit/dialogue/local-judge контракты.
- Диагностика окончаний: 1 193/1 632 проходят приближённый финальный звуковой хвост; 439 требуют человеческой оценки. Эвристика не распознаёт ударения; словарь Hunspell/Aspell недоступен. Полная вычитка вслух и отдельная орфографическая проверка ещё впереди.
- `RapPerformance.java` и `tools/rap-line-policy.tsv` побайтно не изменены. Forge-компиляция, JUnit и внутриигровые тесты не запускались. ZIP проверен `unzip -t`.
- Второй редакторский проход завершён: 79/79 мобов, 632/632 куплета, 5 056/5 056 строк. Следующий этап — полный read-aloud проход по ударениям, ритму, естественности и отдельная орфографическая проверка.

## Checkpoint 123 — второй литературный проход, партия 15 (2026-12-11)

- Переработаны пять профилей после checkpoint 122: `witch`, `wither`, `wither_skeleton`, `wolf`, `zoglin`. Обновлены ровно 40 куплетов / 320 строк: четыре возрастные категории × два варианта × пять мобов.
- Точный diff по разобранным ключам против checkpoint 122 подтвердил ровно 40 изменений; остальные 592 куплета остались идентичными.
- При редактуре разведены ведьма, визер и визер-скелет: ведьма использует зелья; визер летает и запускает черепа; визер-скелет сражается каменным мечом в крепости Незера и не получает способностей визера. Для волка использованы вой, стая, кость для приручения и ошейник; запах/след — художественный образ, не отдельная ванильная механика. Зоглин представлен как нежить, в которую превращается хоглин в обычном мире; приручение ему не приписывается.
- `tools/rap-rhyme-reviewed-mobs.txt` расширен до 40 профилей. Строгая проверка четырёх пар всех восьми строк проходит для новой партии; она проверяет окончания, но не распознаёт словарное ударение.
- `python3 tools/audit-rap-library.py`: PASS. `python3 tools/check-handcrafted-rap-library.py`: PASS — 79/79 профилей, 632 куплета / 5 056 строк, четыре возрастные категории × два восьмистрочных варианта.
- `python3 tools/check-rap-literary.py`: PASS. Диагностика всего корпуса: 1 164/1 632 парных окончаний проходят приближённую проверку финального звукового хвоста; 468 остаются кандидатами для человеческой оценки. Русский Hunspell/Aspell словарь недоступен, поэтому словарная автоматическая проверка орфографии не заявляется.
- Полный `bash tools/run-core-smoke.sh`: PASS — 13 lifecycle-сценариев; 79 мобов × 5 уровней; delivery-stumble contracts; политика 4/6/8 (36/40/3); offline fallback; локализация; network/runtime/audit/dialogue/local-judge contracts.
- Пофайловое сравнение с checkpoint 122 подтвердило, что изменились только `HandcraftedAgeRapLibrary.java` и `tools/rap-rhyme-reviewed-mobs.txt`. `RapPerformance.java` и `tools/rap-line-policy.tsv` не изменялись. Forge-компиляция, JUnit и внутриигровые тесты не запускались.
- Второй редакторский проход: 75/79 мобов, 600/632 куплета, 4 800/5 056 строк; осталось 4 моба. Следующая партия: `zombie`, `zombie_horse`, `zombie_villager`, `zombified_piglin`.


## Checkpoint 122 — второй литературный проход, партия 14 (2026-12-11)

- Проверены и отредактированы пять профилей после checkpoint 121: `vex`, `villager`, `vindicator`, `wandering_trader`, `warden`. Переработаны ровно 40 куплетов / 320 исходных строк: четыре возрастные категории × два варианта × пять мобов.
- Точный разбор ключей `HandcraftedAgeRapLibrary` против реально приложенного архива checkpoint 121 подтвердил ровно 40 изменённых записей; остальные 592 куплета совпадают с базой. Во всём корпусе осталось 632 ключа и по восемь строк в каждой записи.
- В вычитке учитывались игровые особенности: досаждатель призывается заклинателем, летает и проходит сквозь блоки, вооружён железным мечом; житель связан с профессией/рабочим местом, колоколом и торговлей за изумруды; поборник атакует в ближнем бою топором; странствующий торговец путешествует с двумя ламами и предлагает меняющийся набор сделок; варден слеп, улавливает вибрации/звуки и атакует звуковым импульсом. Не фиксировался гарантированный ассортимент странствующего торговца.
- Исправлены слабые и неестественные формулировки в парах строк; сохранены четыре возрастные категории, два различимых варианта, 6+ без обсценной лексики и взрослый маркер в первой строке каждого 18+ варианта. Пять ID добавлены в `tools/rap-rhyme-reviewed-mobs.txt`; строгая проверка четырёх пар охватывает теперь 35 профилей.
- `python3 tools/audit-rap-library.py`: PASS — 79 канонических профилей, 79 age-aware/handcrafted профилей, generic fallback отсутствует.
- `python3 tools/check-handcrafted-rap-library.py`: PASS — 79/79 профилей, 632 куплета / 5 056 строк, четыре возрастные категории × два восьмистрочных варианта.
- `python3 tools/check-rap-literary.py`: PASS — покрытие, поверхностные орфографические/типографические правила, 6+ без обсценной лексики, 18+ маркер в первой строке, строгая проверка четырёх пар всех 40 куплетов партии. Диагностика всего корпуса: 1 127/1 632 окончаний проходят приближённую проверку финального звукового хвоста; 505 остаются кандидатами на ручную оценку. Эвристика не определяет ударения и не доказывает фонетическую рифму.
- Полный `bash tools/run-core-smoke.sh`: PASS — 13 lifecycle-сценариев; 79 профилей × 5 уровней; delivery-stumble contracts; политика 4/6/8 (36/40/3); offline fallback; локализация; network/runtime/audit/dialogue/local-judge contracts; литературный и библиотечный аудиты.
- Точный diff подтвердил, что вне библиотеки куплетов изменился только список `tools/rap-rhyme-reviewed-mobs.txt`. `RapPerformance.java` и `tools/rap-line-policy.tsv` не изменялись.
- Русский Hunspell/Aspell словарь недоступен: словарная автоматическая проверка орфографии не заявляется. Отдельная вычитка вслух на ударения/ритм остаётся необходимой. Forge-компиляция, JUnit и внутриигровые тесты не запускались.
- Второй редакторский проход: 70/79 мобов, 560/632 куплета, 4 480/5 056 строк; осталось 9 мобов. Следующая партия: `witch`, `wither`, `wither_skeleton`, `wolf`, `zoglin`.


## Checkpoint 125.3 — consent lifecycle and mob verse packet limit (2026-12-14)

- Исправлен H3 из аудита Claude: при выходе хоста сессия отменяется, если среди оставшихся участников нет ни одного подтвердившего возрастную категорию хоста. Реестр сразу удаляет отменённую сессию и её индексы игрока/моба; запоздалый ответ на согласие не может оживить отменённую сессию.
- Исправлен H4: общий лимит стиха моба поднят с 420 до 3000 символов. Один константный лимит используется в серверной валидации, проверке авторских куплетов и HUD-пакете (кодек S2C с обеих сторон). Ограничение 110 символов на строку и точное число строк сохранены.
- Добавлены два JUnit-регрессионных теста: выход хоста при ожидающем согласия позднем участнике; приём корректного шестистрочного куплета длиной более 420 символов.
- Все восемь Python source-contract проверок прошли; `python3 -m py_compile tools/check*.py` прошёл. Forge/Gradle-компиляция, JUnit, выделенный сервер и игра не запускались.
- H5 (уникальность офлайн-ников с учётом регистра) и подозрение на dedicated-server/client classloading остаются открытыми. Переработка HUD рэп-батла и серверная блокировка движения не входят в этот checkpoint.

## Checkpoint 125.4
- H5 partially addressed: global persistent, case-insensitive nickname reservations keyed by UUID; online-only lookup removed.
- Legacy nickname migration runs on login. See `CHECKPOINT_125_4_REPORT.md` for the migration limitation affecting owners who have not logged in since the update.
- Pure Java registry compiled with javac and 4 smoke scenarios passed; no Gradle/Forge/game run.

## Checkpoint 125.5 — dedicated-server classloading isolation

- Moved client-only S2C packet effects into `client/BattleS2CClientHandlers`.
- Common `BattleS2CHandlers` now dispatches client work only through `DistExecutor` guarded by `Dist.CLIENT`.
- Static source-contract and distribution scans pass.
- Gradle, Forge, and real dedicated-server startup were not run; runtime compatibility remains unverified.
