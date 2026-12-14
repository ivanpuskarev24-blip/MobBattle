## Текущий статус разработки

Текущий архив — **checkpoint 125.6**. Последнее изменение исправляет согласование коротких вердиктов локального судьи; см. [CHECKPOINT_125_6_REPORT.md](CHECKPOINT_125_6_REPORT.md). Все 79 зарегистрированных ванильных мобов имеют по два индивидуальных рэп-варианта на каждом из пяти уровней — всего 790. Для рэп-ответов в батлах с мобами и PvP подключён детерминированный локальный судья без AI-запросов; его оценка эвристическая и не распознаёт фонетику, ударения и смысл. Второй редакторский проход по 79/79 мобам завершён: 632 куплета / 5 056 строк. Строгая проверка парных окончаний охватывает 44 профиля, но не распознаёт словарные ударения. Следующий этап — полный проход вслух по ударениям, ритму и естественности всех куплетов, затем отдельная орфографическая вычитка. См. [CHECKPOINT_124_REPORT.md](CHECKPOINT_124_REPORT.md).

# Mob Battle

Minecraft Forge 1.20.1 mod. This repository is the clean implementation baseline.

## Current checkpoint — 125.6

The local dialogue library covers all 79 registered vanilla mob profiles with two authored variants across four age categories (632 source verses). The second literary-review pass is complete for all 79 mobs; checkpoint 124 revised the final four profiles (`zombie`, `zombie_horse`, `zombie_villager`, `zombified_piglin`). The full core smoke suite passes, including 4/6/8-line policy coverage (36/40/3 mobs), difficulty delivery behavior, offline fallback, localization and network/runtime/audit contracts. The approximate whole-corpus rhyme screen is not stress-aware; 439 ending pairs remain candidates for human review, and no Russian dictionary-based spellcheck is available. A full read-aloud stress/cadence pass and a separate orthographic review remain pending. Forge compilation, JUnit and in-game tests have not been run.

Current checkpoint report: [CHECKPOINT_125_6_REPORT.md](CHECKPOINT_125_6_REPORT.md).

## Requirements and automatic setup
- IntelliJ IDEA (current version with Gradle support)
- Internet access for the first import/build
- A Java runtime for launching Gradle (IntelliJ's bundled JetBrains Runtime is sufficient)
- The project compiles with a Java 17 toolchain. The Foojay resolver in `settings.gradle` lets Gradle provision JDK 17 automatically when it is missing.

This project includes a Gradle 8.8 bootstrap wrapper. On the first run, `gradlew.bat` / `gradlew` downloads the official Gradle 8.8 Wrapper JAR from `services.gradle.org`, checks its SHA-256, then the Wrapper downloads the pinned Gradle 8.8 binary distribution and verifies its SHA-256. No separately installed Gradle is required.

## Open in IntelliJ IDEA
1. Extract the archive into a normal folder.
2. In IntelliJ IDEA choose **File → Open** and select the folder containing `settings.gradle` and `build.gradle`.
3. When prompted, import the project as a **Gradle** project and select **Use Gradle from: gradle-wrapper.properties** (Gradle Wrapper).
4. Set the Gradle JVM to the bundled JetBrains Runtime or another installed JDK 17/21. Gradle 8.8 can run on those Java versions; compilation uses the provisioned Java 17 toolchain.
5. Wait for Gradle sync. On first sync it downloads Gradle and the required dependencies; the Java 17 toolchain is resolved through Foojay if needed.

For a command-line bootstrap and test run on Windows, double-click `setup-idea.bat`. It runs the wrapper and then `test`. In IntelliJ's Gradle tool window, use `build` to compile/package the mod or `test` to run unit tests. The mod JAR is written to `build/libs/`.

Useful commands:
- Windows: `gradlew.bat test` / `gradlew.bat build`
- Linux/macOS: `./gradlew test` / `./gradlew build`

## Current implementation
- Rap scoring in both mob battles and PvP is deterministic and local (no AI request). The rubric uses paired word endings, rhyme-target alignment, approximate syllable balance, vocabulary diversity/repetition and simple lexical callbacks to the opponent. It does not understand meaning, grammar, stress or the real beat.
- Forge mod entry point and registration bootstrap
- Server-authoritative battle session model
- Three mode identifiers and difficulty model
- Per-player, per-mob progression model and minimum-level group rule
- World-persistent progression storage using Minecraft SavedData
- Encounter difficulty selection from the lowest group progression; the difficulty helper maps bosses to level 5, but a separate boss challenge route is not yet implemented
- Hostile auto-challenges require mob line of sight as well as proximity
- Co-op AI judging uses the host's age category for every accepted participant
- PvP with no submitted answers by either player times out as a technical `NO_CONTEST` (not a draw); submission-order tie-break applies only when at least one player submitted
- AI requests use a bounded worker pool and bounded HTTP response bodies
- Age category consent rules (6+, 12+, 16+, 18+)
- Per-player age and preferred-mode settings stored in player NBT
- Mode 1 sentence templates with 2–6 independent word gaps; punctuation is not validated
- Mode 2 typing prompts, per-character correct / incorrect / upcoming feedback, and server-side accuracy/speed scoring
- Mode 3 rap structure scaling from 2 to 8 opponent lines and 4 to 8 rhythm slots
- Mob-specific opening/rap/reaction/closing dialogue with five authored difficulty tiers; rap answers are scored locally without AI in mob battles and PvP
- Rap delivery changes with difficulty: levels 1–3 visibly lose rhyme endings/hesitate, level 4 has only a rare hesitation, and level 5 is clean; age category changes wording, not stumble frequency
- Per-mob 4/6/8-line regression targets cover all 79 vanilla mobs; see `RAP_DELIVERY_LEVELS.md`
- During an active mob battle, hostile mobs other than the challenged mob cannot acquire or keep accepted participants as targets; during PvP, all mobs are prevented from targeting either duelist. Pre-existing third-party targets are cleared every server tick. Ordinary mob damage to players remains globally suppressed by the base design: mobs challenge players through the mod rather than dealing vanilla damage.
- Mastered hostile mobs (after five wins) are automatically defeated near the player and drop twice as much loot; Wither and Ender Dragon are excluded
- Configuration defaults

Checkpoint 34 corrects player-hit event boundaries: player damage is replaced only when a PvP duel starts (or blocked to protect someone already in a battle). The base rule that mobs do not deal ordinary vanilla damage is preserved. The dependency-free core smoke suite passes 8 scenarios. This remains an in-progress development build, not a complete playable release. Server-authoritative co-op battle orchestration, HUD synchronization, task delivery, sentence/rap AI judging, automatic deadlines/results, text-based rap input, and self-join are implemented in source. There is no invitation GUI: a mob battle starts immediately and players self-join by right-clicking any participant within 10 seconds. A separate age-consent prompt is shown only to a joining player whose personal age category is lower than the host category; the initiator never confirms joins.

PvP begins directly when one player hits another player. When a duel can start, the server cancels vanilla damage and starts a two-player minigame using the attacker’s preferred enabled mode; if either player is already in a battle, the hit is blocked to protect that session; hitting a peaceful mob likewise triggers its mob battle instead of dealing damage; there is no opponent-search queue, mode-selection screen, or search-cancel UI. A direct-hit PvP duel reserves both players and protects them from all mob aggro. A duel cannot be voluntarily abandoned; disconnect is a technical forfeit.

Settings UI, microphone transcription, Simple Voice Chat / Plasmo Voice adapters, and dance animations are still outstanding. Full ForgeGradle build, JUnit execution, and in-game multiplayer verification have not yet been completed.

## Optional AI setup
Sentence-mode judging and rap-answer scoring in both mob battles and PvP are deterministic and local; they do not call an AI provider. The optional AI adapter is used only for mob-verse generation in rap battles. A mob-specific local verse is installed first and remains the fallback. The adapter uses an OpenAI-compatible Chat Completions endpoint. Configure these environment variables on the dedicated server (never on clients):
- `MOBBATTLE_AI_API_KEYS` — multiple secret keys separated by semicolons or newlines; the adapter rotates and falls back when a key is rate-limited or unavailable.
- `MOBBATTLE_AI_API_KEY` — legacy single-key fallback.
- `MOBBATTLE_AI_ENDPOINT` — optional endpoint or API base URL (defaults to OpenAI).
- `MOBBATTLE_AI_MODEL` — optional model name (defaults to `gpt-4o-mini`).

Keys remain server-side and are never sent to clients. All keys in one list use the same endpoint/model and must have independent available quotas for failover to help. See [AI_SETUP.md](AI_SETUP.md) for examples and retry behavior.


## Project specification and progress

See [CHECKPOINT_125_6_REPORT.md](CHECKPOINT_125_6_REPORT.md), [CHECKPOINT_125_5_REPORT.md](CHECKPOINT_125_5_REPORT.md), [CHECKPOINT_125_REPORT.md](CHECKPOINT_125_REPORT.md), [CHECKPOINT_124_REPORT.md](CHECKPOINT_124_REPORT.md), [CHECKPOINT_123_REPORT.md](CHECKPOINT_123_REPORT.md), [CHECKPOINT_122_REPORT.md](CHECKPOINT_122_REPORT.md), [CHECKPOINT_121_REPORT.md](CHECKPOINT_121_REPORT.md), [CHECKPOINT_120_REPORT.md](CHECKPOINT_120_REPORT.md), [CHECKPOINT_119_REPORT.md](CHECKPOINT_119_REPORT.md), [CHECKPOINT_118_REPORT.md](CHECKPOINT_118_REPORT.md), [CHECKPOINT_117_REPORT.md](CHECKPOINT_117_REPORT.md), [CHECKPOINT_116_REPORT.md](CHECKPOINT_116_REPORT.md), [MOB_DIALOGUE_FALLBACK.md](MOB_DIALOGUE_FALLBACK.md) and [PROJECT_SPEC_AND_PROGRESS.md](PROJECT_SPEC_AND_PROGRESS.md) for the latest implementation and verification status.


## Historical note — automatic mob challenges (checkpoint 09; superseded by later checkpoints)
Hostile ordinary mobs start a server-side battle when a free, non-mastered player approaches within the configured challenge radius. Hitting a peaceful, non-mastered mob starts its battle directly; the triggering hit does not deal vanilla damage. The nearest eligible player is selected, difficulty is based on wins against that mob type, and the HUD receives the generated mode-specific task. The mob has a configurable challenge cooldown. Basic text input is available for sentence completion and speed typing; age-consent UI, local sentence judging, automatic battle timeout/results, and rap input are still pending.


## Checkpoint 12 — speed-typing evaluation
- The speed-typing screen highlights correct, incorrect, and not-yet-entered characters and displays live approximate accuracy/WPM.
- The server computes the authoritative score using its own game clock (80% accuracy, 20% speed), including missing characters in the accuracy denominator.
- Each participant receives their own thermometer value; late joiners have a separate start tick.
- Sentence-mode gap filling accepts punctuation without validating it; gap count remains enforced.

## AI-судья режима 1

Для настройки OpenAI-compatible AI-провайдера на dedicated-сервере см. [`AI_SETUP.md`](AI_SETUP.md). API-ключ задаётся только через переменную окружения сервера; не добавляйте его в архив или клиент.


### Checkpoint 14
Единая карта серверных оценок подключена к пути завершения батла: AI score режима 1 и server-side typing score режима 2. Завершение ожидает pending AI-оценку; итог рассылается участникам системным сообщением. См. `CHECKPOINT_14_REPORT.md`.


## Historical checkpoint note — checkpoint 33

Checkpoint 33 removes the obsolete PvP matchmaking UI and queue and starts PvP directly from a player-hit event. Both duelists are protected from mob aggro. The dependency-free core smoke suite passes (7 scenarios). Full Forge 1.20.1 compilation and in-game multiplayer verification remain outstanding. See `PROJECT_SPEC_AND_PROGRESS.md`, `DEV_STATUS.md`, and `CHECKPOINT_33_REPORT.md`.


**Battle joining rule:** the initiator starts the battle immediately. Other players join themselves by right-clicking any current participant within the first 10 seconds (server ticks 0–199; the window closes at tick 200). There is no invitation GUI and the initiator never confirms join requests. Individual age-category consent remains applicable when a joining player has a lower category than the host.


## Checkpoint 20 — battle lifecycle cleanup
The server now checks every active session's mob UUID across loaded dimensions. If the challenged mob dies or is no longer loaded, the battle is cancelled through the normal cleanup path: participant HUDs are hidden and player/mob reservations are released. This behavior is source-implemented but still requires a real Forge 1.20.1 build and dedicated-server verification. Chunk unload currently ends the battle rather than pausing it.


### Checkpoint 23 — voluntary leave from answer screens
The sentence/typing answer screen and rap composer now both include a dedicated «ВЫЙТИ ИЗ БАТЛА» button. This allows leaving while an answer GUI is open; the server still validates session ownership. BACKSPACE remains a configurable shortcut when no GUI is open.

### Checkpoint 24 — leave lifecycle regression
Added regression coverage for the battle creator leaving while rap AI judging is pending, preserving the other participant and active mob reservation. Added a negative test ensuring an unrelated player cannot remove a participant from a session. Pure Java core compiles with JDK 21; JUnit and full Forge build remain unexecuted because Gradle/JDK 17/ForgeGradle dependencies are unavailable. ESC only closes the input screen; use the explicit leave button or BACKSPACE to leave the battle.


### Checkpoint 25 — repeatable core smoke checks
- Added `tools/run-core-smoke.sh` and `tools/StandaloneLifecycleSmoke.java` for dependency-free lifecycle regression checks.
- Verified creator leave during pending rap AI evaluation, final-participant cleanup, and the 200-tick late-join boundary.
- Smoke command result in the development container: PASS. Full Forge build and runtime testing remain outstanding.


## Checkpoint 26 — cooperative scoring and mode counters
- Co-op battles compare the mob score against the average of all accepted participants; one player's individual high score no longer decides the team outcome. Results wait until all remaining players have submitted and AI judging has completed.
- Mode 1 and rap display thermometer degrees (`-60..+30`); speed typing displays points (`0..100`).
- Persistent per-player mob-defeat counters are stored independently for all three modes.
- PvP (player vs player) is not implemented yet; full Forge build and runtime testing remain outstanding.


## Checkpoint 29 — PvP matchmaking (historical; controls replaced in checkpoint 31)
- Earlier builds exposed PvP matchmaking through commands; those commands have since been removed. Current controls are documented in checkpoint 31.
- Two compatible players share exactly one random difficulty and one task. Individual answers and scores are held separately; the mob score is not used.
- Mode 1 and mode 3 use AI judging. Mode 2 is scored from server-side elapsed ticks, accuracy and speed. The final result waits for both scores.
- PvP wins are persisted separately under `pvp_wins`, without changing mob mastery or mob defeat counters.
- `bash tools/run-core-smoke.sh` passes. Full Forge build, actual SavedData loading/saving and client/server multiplayer remain unverified. Details: `CHECKPOINT_29_REPORT.md`.


## Checkpoint 30 — player statistics commands (historical; command UI removed in checkpoint 31)
- Temporary chat commands for statistics were introduced in checkpoint 30, then removed when the user requested command-free PvP interaction.


## Checkpoint 31 — superseded PvP GUI experiment
- The `P` mode selector and `BACKSPACE` matchmaking-cancel key existed temporarily and were removed in checkpoint 33.
- PvP cannot be voluntarily abandoned. Disconnect during an active match is a forfeit.
- Equal scores are broken by earliest server-recorded submission; a completed PvP match always has a winner.
- See `CHECKPOINT_31_REPORT.md`.


## Персональные настройки (checkpoint 35)
- Нажми `O` (клавишу можно переназначить в Minecraft), чтобы открыть настройки Mob Battle.
- Выбери предпочитаемый режим и возрастную категорию `6+ / 12+ / 16+ / 18+`, затем нажми «СОХРАНИТЬ».
- Настройки хранятся на сервере в данных игрока и применяются при следующем вызове на батл. Во время активного батла изменение настроек запрещено.
- PvP по-прежнему начинается только от удара игрока по игроку; поиска соперников нет.


## Checkpoint 38 — source audit
The full source review fixed the stale Forge version property, made Gradle use the single version source in `gradle.properties`, corrected same-tick PvP tie-break ordering, and made disconnect-forfeit behavior consistent in the registry helper. The dependency-free core smoke suite passes 9 scenarios. Full ForgeGradle build/JUnit and in-game verification remain blocked by unavailable Gradle distribution DNS; see `CHECKPOINT_38_REPORT.md`.

AI judge multi-key fallback configuration is documented in [AI_SETUP.md](AI_SETUP.md).


## Historical checkpoint note — checkpoint 40
See `CHECKPOINT_40_REPORT.md` for the fixes to shared rap-answer validation and AI API response/error handling. The dependency-free core smoke test passes; Gradle/JUnit and Forge compilation remain blocked by unavailable Gradle distribution DNS.

## Checkpoint 41

See `CHECKPOINT_41_REPORT.md` for the latest implementation notes, validation status, and remaining work. Cooperative answers are now deadline-bound; missing answers resolve to zero while already-running AI evaluations are allowed to finish.

## Checkpoint 42

Client UI strings are localized through `ru_ru.json` and `en_us.json`. Progression counters are restored from saved data using bounded bulk operations. Run `bash tools/run-core-smoke.sh` to execute the 11 dependency-free core scenarios and the localization-key check (74 matching keys, 68 source references). The network protocol is now version 9 because HUD evaluation statuses use language-neutral tokens. See `CHECKPOINT_42_REPORT.md` and `NETWORK_AUDIT.md`. Gradle/JUnit and Forge-backed integration tests remain unverified because the Gradle 8.8 bootstrap could not resolve `services.gradle.org` in the build environment.


### Developer validation
Run `bash tools/run-core-smoke.sh` to execute the pure-core lifecycle smoke checks, localization consistency check, and static network source-contract check. These checks do not replace a ForgeGradle build or live client/server integration tests.


Последнее архитектурное обновление: checkpoint 44 выделяет серверную синхронизацию HUD в `BattleHudNetworkSync`, сохраняя прежний API `BattleNetwork` и протокол 9. Подробности и ограничения проверок — `CHECKPOINT_44_REPORT.md`.

## Checkpoint 45

Пять S2C payload records и их bounded codecs вынесены в `BattleS2CPackets`. Порядок/направления 11 регистраций и протокол 9 сохранены. Core smoke (11 сценариев), локализация и статический сетевой контракт проходят; ForgeGradle и реальные packet codec tests пока не подтверждены. Подробности: `CHECKPOINT_45_REPORT.md`.

## Checkpoint 46

C2S packet payloads, bounded codecs and main-thread handlers are extracted into `BattleC2SPackets`. Protocol 9 and the exact order/directions of all 11 registrations are preserved. Run `bash tools/run-core-smoke.sh` for the 11 core lifecycle scenarios plus localization and network source-contract checks. ForgeGradle compilation and live packet codec tests remain unverified; see `CHECKPOINT_46_REPORT.md`.

### Historical checkpoint entry

Checkpoint 47 isolates server-to-client packet handling in `BattleS2CHandlers` and keeps packet codecs with their payload records. Protocol 9 and the existing 11-packet registration order are retained. Run `bash tools/run-core-smoke.sh` for the standalone lifecycle, localization, and static network-contract checks. A successful ForgeGradle build is still required before treating the mod as compile-verified.

### Historical checkpoint entry

Checkpoint 48 extracts authenticated session lookup, nickname persistence, and player-settings validation/persistence into dedicated server-side services. See `CHECKPOINT_48_REPORT.md`.

### Checkpoint 49 — PvP runtime service
PvP scoring and result finalization are isolated in `PvpBattleRuntimeService`; the shared AI judge remains centralized so API-key failover state is not split. Static runtime contract checks cover server-thread callback dispatch, stale-match rejection, and the submission-order tie-break. See `CHECKPOINT_49_REPORT.md`. Forge compilation and live multiplayer verification remain outstanding.


### Historical checkpoint entry

Checkpoint 50 extracts server tick and player logout orchestration into `BattleServerLifecycleService`. See `CHECKPOINT_50_REPORT.md` for the exact scope and verification limits.


## Checkpoint 52 — full-audit fixes

The mandatory nickname screen now closes after server confirmation; co-op AI evaluation applies the host's age category; PvP with no submissions is a technical `NO_CONTEST` (not a draw); hostile mob calls require line of sight; sentence and rap verdicts share three-word normalization; AI failure messages disclose the zero-score result; and AI traffic is bounded to two concurrent requests, 16 queued requests and 256 KiB response bodies. See `CHECKPOINT_52_REPORT.md` and `FULL_AUDIT_checkpoint51.md`. Boss-specific rules remain a separate unresolved design task.
