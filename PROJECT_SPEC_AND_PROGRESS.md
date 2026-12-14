# Current status — checkpoint 125.6 (14 December 2026)

- The local rap library covers all 79 registered vanilla mob profiles with two variants across four age categories (632 full source verses / 5,056 source lines). The second full literary-review pass is complete: 79/79 mobs, 632/632 verses, 5,056/5,056 lines. Checkpoint 124 revised the final four profiles: `zombie`, `zombie_horse`, `zombie_villager`, and `zombified_piglin`.
- Exact parsed-key diff against the supplied checkpoint-123 archive confirms that exactly 32 expected age/variant records changed; the other 600 verses are unchanged.
- The strict four-pair ending regression covers 44 reviewed profiles. It checks written ending consistency, not lexical stress or certified phonetic rhyme. Whole-corpus approximate rhyme diagnostic: 1,193/1,632 endings pass the final-vowel-tail screen; 439 candidates remain for human review.
- `tools/check-rap-literary.py` checks surface typography/orthography, profanity-free 6+ texts, an adult marker in the opening line of every 18+ variant, and the stricter four-pair ending check for the 44 reviewed profiles.
- A Russian Hunspell/Aspell dictionary is not installed. Dictionary-grade automatic Russian spellchecking is not claimed. A full read-aloud review of stress, cadence, naturalness and real rhyme across all 632 verses, followed by a separate orthographic review, remains the next stage.
- Runtime delivery is unchanged. `RapPerformance.java` and `tools/rap-line-policy.tsv` are byte-identical to checkpoint 123. The 4/6/8 mob-length policy (36/40/3 mobs) remains separate from difficulty's 2/3/4/6/8 runtime line counts.
- `audit-rap-library.py`, `check-handcrafted-rap-library.py`, `check-rap-literary.py`, and `bash tools/run-core-smoke.sh`: PASS. Smoke covers 13 lifecycle scenarios, 79 mob profiles × 5 levels, delivery-stumble contracts, per-mob 4/6/8 line targets, offline fallback, localization, and network/runtime/audit/dialogue/local-judge contracts.
- Forge compilation, JUnit and Minecraft in-game tests were not run.
- Checkpoint 125 improves the two text modes: sentence tasks are now mob-themed with exact 2/3/4/5/6 gaps; a deterministic mob-aware local sentence judge is the primary evaluator in mob battles and PvP; sentence-mode mob target scores scale by difficulty and mob archetype. Typing now has 20 unique prompts per level (100 total) and prefers mob-relevant prompts when enough exist.
- Local sentence judge rubric is deliberately bounded: it validates fixed template anchors/order, one token per gap, obvious malformed/repeated tokens, lexical variety and optional mob-theme affinity. Theme affinity is bonus-only. It does not claim full Russian grammar, semantic comprehension or dictionary-grade spelling.

## Checkpoint 125.6 — grammatical short-verdict fallback

- Corrected one-word verdict completion for all six labels observed in the audit: `Рифмы`, `Слова`, `Ритм`, `Фраза`, `Стих`, `Строки`.
- Unknown one-word labels use neutral wording instead of a potentially incorrect verb agreement.
- The new JUnit regression class tests exact phrases and the `SentenceEvaluation` / `RapEvaluation` constructors. The Forge-independent core smoke also asserts the same grammar cases.
- See `CHECKPOINT_125_6_REPORT.md`. Full ForgeGradle/JUnit Platform/game verification remains outstanding.

## Next stage from checkpoint 125

Run a Forge 1.20.1 build and JUnit suite, then test both modes in a real client/server session. Specifically verify the input GUI, all five blank counts, score thresholds for peaceful/ordinary/tactical/boss mobs, typing prompt rotation, HUD score updates, co-op averaging and PvP local judging. Calibrate thresholds only from observed gameplay rather than weakening checks to pass source tests.

## Checkpoint 125 — mob-aware local sentence judge and expanded typing prompts

- Mode 1 now uses `OfflineBattleJudge` as the primary server-side evaluator in both mob battles and PvP. Sentence judging no longer waits for the OpenAI-compatible endpoint. Optional remote AI remains only for mob rap-verse generation; the authored local verse is still installed first.
- Mob-battle sentence tasks include the challenged mob in fixed template text. The exact gap count is enforced on generation: levels 1–5 have 2/3/4/5/6 blanks in every template. PvP sentence tasks remain generic and shared by both players.
- Local sentence scoring validates the fixed template skeleton/order, token count, adjacent repeats and obvious malformed tokens; it rewards lexical diversity and can add a small bonus for vocabulary relevant to the challenged mob. Theme is bonus-only, so a valid creative answer is not penalized for choosing another idea. Feedback reports the mob, theme hits, diversity, and filled/expected gaps.
- Mob target scores for sentence mode are 28/40/52/64/76 by difficulty, with archetype modifiers: boss-like +10, tactical/intelligent hostile +6, ordinary hostile +3, peaceful/trading mobs −6, otherwise 0. The threshold is shown at battle start. Other modes keep their existing configured mob score.
- Mode 2 now has 20 unique typing prompts per difficulty (100 total). Mob battles prefer relevant prompts when at least three matching prompts exist; otherwise they use the complete level pool. PvP uses the shared level pool.
- `OfflineFallbackSmoke` covers exact sentence gap counts, mob-themed templates, the target-score ladder and archetype differences, thematic judge bonuses, and 20 unique typing prompts per level.
- `bash tools/run-core-smoke.sh`: PASS — 13 lifecycle scenarios; 79 mob profiles × 5 levels; sentence/typing additions; localization, network/runtime/audit/dialogue/local-judge contracts; rap library audits.
- The local sentence judge is heuristic only. It does not have a full Russian morphology/spelling dictionary and cannot truly understand semantics. The score is a game rubric, not an objective language grade.
- Forge compilation, JUnit and in-game tests were not run.

- Forge compilation, JUnit and Minecraft in-game tests were not run.

## Next stage from checkpoint 124

Perform a full read-aloud review of all 632 verses: check lexical stress, natural spoken cadence, line length, real phonetic rhyme, grammar and age-tier distinction. Then perform a separate Russian spelling/punctuation review. Preserve `RapPerformance.java` and `tools/rap-line-policy.tsv` unless a separately justified change is needed.
---

# Checkpoint 58 — расширение персональных рэп-паков до 26 мобов

- Добавлены десять индивидуальных профилей: ифрит, гаст, пиглин, хоглин, заклинатель, поборник, разоритель, страж, древний страж и железный голем. Всего теперь 26 мобов с двумя полностью написанными вариантами на каждом из пяти уровней — 260 вариантов.
- Уровни 1–2 содержат заметные запинки и более простую подачу; уровни 3–5 используют 4/6/8 строк, более устойчивые парные окончания и тематические образы, связанные с мобом.
- Остальные 53 ванильных профиля используют общие ритмические шаблоны с индивидуальными названием, темой и фирменным приёмом; у них пока нет двух полностью авторских куплетов на каждый уровень. Для модовых существ остаются архетипический и общий fallback.
- При регистрации каждый авторский вариант проверяется на точное число строк, минимум три слова на строку, предел 110 символов на строку, предел 3000 символов на куплет, запинки на уровнях 1–2 и совпадение последних двух нормализованных букв минимум у половины пар строк на уровнях 3–5. Одинаковые варианты отклоняются.
- `OfflineFallbackSmoke` и source-contract проверка расширены до 26 профилей; существующие PvP, lifecycle, сеть, локализация и локальный AI fallback не менялись.
- `bash tools/run-core-smoke.sh`: PASS (13 lifecycle сценариев; 79 профилей × 5 уровней; 26 индивидуальных профилей × 5 уровней × 2 варианта; локализация, сетевые контракты, runtime и audit checks).
- Forge-компиляция, JUnit, реальный отказ внешнего API и игровой тест не запускались.

## Следующий этап

1. Расширить авторские рэп-паки ещё на десять профилей: магмовый куб, зоглин, досаждатель, разбойник, иллюзионист, лавомерка, дельфин, аксолотль, снежный голем и слизень.
2. Пересмотреть эвристику рифм: текущая регистрационная проверка сравнивает только последние две нормализованные буквы и не доказывает фонетическую рифму.
3. После расширения библиотеки вернуться к отдельным механикам босс-батлов; не считать текущую классификацию боссов готовым режимом.

---

# Mob Battle — техническое задание и журнал реализации

**Проект:** «Перетанцуй моба» / Mob Battle  
**Платформа:** Minecraft Forge 1.20.1-47.4.22, Java 17  
**Mod ID:** `mobbattle`

## Обязательное правило ведения проекта

При каждом следующем продолжении разработки сначала прочитать этот файл и `DEV_STATUS.md`. После выполнения очередного этапа обязательно обновить здесь разделы **«Что реализовано»**, **«Проверки»** и **«Следующий этап»**, а также синхронизировать `DEV_STATUS.md`. В этом файле всегда должны находиться актуальные итоги: что действительно добавлено, что проверено, что пока является заглушкой/планом. Не отмечать функциональность готовой, если она не интегрирована и не проверена в игре. Пользователь попросил прикладывать промежуточный ZIP после каждого завершённого этапа: не ждать полной готовности мода, включать в архив весь проект, актуальное ТЗ и журнал прогресса.

## Current implementation state — checkpoint 58 (2026-12-07)

This status block supersedes older progress statements below when they describe the same behavior.

- Nickname onboarding closes only after server-confirmed persistence; login status does not close unrelated client screens.
- The host's age category is passed to AI evaluation for every accepted participant in a co-op session. A joining player's personal category is still used to decide whether that player must give individual consent.
- PvP timeout with no submissions from either competitor is a 0:0 technical no-contest (not a draw) and awards no PvP win. The earliest server-accepted submission remains the tie-break for equal scores when at least one submission exists. Disconnect-forfeit remains a win for the connected opponent.
- Automatic hostile-mob challenge requires both configured proximity and `mob.getSensing().hasLineOfSight(player)`; hitting a peaceful mob remains a separate trigger.
- If remote AI generation fails, the preinstalled mob-specific local verse remains. If remote AI judging fails, ordinary mob battles and PvP switch to `OfflineBattleJudge` rather than assigning an automatic zero. Local verdicts are heuristic and do not claim dictionary spelling or audio rhythm validation.
- Fifty-three vanilla profiles now have two individually authored rap verses for every difficulty tier (530 complete verses total). Levels 1–2 visibly stumble; levels 3–5 progressively increase imagery and paired end-rhyme coverage. The other 26 vanilla profiles still use profile-specific rhyme seeds and generated tier wording; they do not yet have two bespoke full verses per level. Checkpoint 60 promoted Allay, Axolotl, Bat, Bee and Bogged; checkpoint 61 promoted Camel, Cat, Chicken, Cod, Cow, Dolphin, Donkey, Endermite, Fox and Frog; checkpoint 62 promoted Glow Squid, Goat, Horse, Illusioner, Llama, Magma Cube, Mooshroom, Mule, Ocelot, Panda, Parrot and Pig.
- AI provider requests run through a bounded server-side executor (2 workers, queue capacity 16); response bodies are limited to 256 KiB.
- The dependency-free core smoke suite passes 13 scenarios, plus localization, network/runtime source-contract and audit-fix checks. Forge compilation/JUnit/Minecraft integration were not run.
- Boss-like vanilla encounter classification is centralized in `BossMobRules`: Ender Dragon, Wither and Warden are all excluded from ordinary hostile auto-challenge and ordinary mastery auto-defeat/double-loot. Warden is intentionally treated as a boss-like encounter by this mod even though vanilla does not give it a boss bar. Registry lookup in mastery handling is now null-safe.
- Dedicated boss encounter mechanics are still not implemented. The three boss-like mobs are safely excluded from ordinary challenge/progression farming, but no dedicated boss challenge trigger, stages, result flow or boss-specific rewards exist yet; level-five helper logic alone is not a boss battle.
- Voice-based rap input, dance animations, offline nickname reservation and live Forge multiplayer validation remain outstanding.

See `CHECKPOINT_58_REPORT.md`, `CHECKPOINT_57_REPORT.md`, `CHECKPOINT_56_REPORT.md` and `MOB_DIALOGUE_FALLBACK.md` for the local dialogue/judge system; `CHECKPOINT_53_REPORT.md` records boss classification, and `CHECKPOINT_52_REPORT.md` records the preceding full-audit fixes. The detailed checkpoint 51 audit is preserved in `FULL_AUDIT_checkpoint51.md`.

## Checkpoint 54 — локальная библиотека диалогов и автономный судья

### Что реализовано
- Добавлен `MobDialogueLibrary`: 79 профилей ванильных мобов с собственным именем, фирменной темой/силой, местом и характерным приёмом.
- Для моба есть вступительная реплика, рэп-куплет, реакция на оценку ответа и заключительная реплика по результату.
- Пять уровней используют разную подачу и структуру 2/3/4/6/8 строк. Уровни 1–2 намеренно запинаются; уровень 3 использует парные рифмы; уровни 4–5 постепенно усиливают плотность рифм и образность.
- Для мобов из сторонних модов предусмотрены тематические архетипы по ID (дракон, нежить, паукообразный, слизь, голем/страж, водный, огненный, зверь) и общий fallback. Это не выдаётся за индивидуально вручную написанные профили для каждого стороннего мода.
- Локальный куплет устанавливается до AI-запроса. Успешный ответ AI может заменить его, пока сессия всё ещё активна и никто не отправил ответ; при ошибке локальный куплет остаётся.
- Добавлен `OfflineBattleJudge`. При ошибке удалённого судьи режимы 1 и 3 обычного батла и PvP переключаются на серверную локальную эвристику вместо автоматического нуля.
- Локальный судья оценивает текстовые признаки. Он не анализирует реальный звук/бит, не понимает смысл на уровне языковой модели и не использует полный орфографический словарь; это явно объясняется в feedback.
- Режим 2 и раньше оценивался локально, поэтому отдельный AI fallback ему не требуется.

### Проверки
- `bash tools/run-core-smoke.sh`: PASS.
- `StandaloneLifecycleSmoke`: 13 сценариев PASS.
- `OfflineFallbackSmoke`: 79 mob profiles × 5 levels; правильное число строк, все этапы диалога, лимит длины текста, модовый архетип, локальный рэп- и sentence-судья — PASS.
- Локализация, сетевые контракты, runtime contract и аудит-контракты — PASS.
- Forge-компиляция, JUnit, реальный отказ внешнего API и игровой тест не запускались.

### Следующий этап
1. Проверить качество рифм и подачу профилей внутри игры, а затем расширить/отредактировать отдельные строки по обратной связи.
2. Проверить резервирование при запуске без API-ключа и при искусственных HTTP/network ошибках.
3. Вернуться к отдельной механике босса и оставшимся игровым проверкам.

## Checkpoint 53 — классификация Вардена и боссоподобных мобов

### Что исправлено
- Добавлен единый `BossMobRules` для классификации ванильных боссоподобных столкновений: `minecraft:ender_dragon`, `minecraft:wither`, `minecraft:warden`.
- Варден теперь явно считается боссоподобным противником в Mob Battle, несмотря на отсутствие ванильной полосы босса.
- Все три сущности исключены из обычного автоматического вызова и из автоматического убийства освоенных мобов/удвоения обычного лута.
- Очистка старых целей у этих мобов остаётся активной, поэтому они не должны продолжать преследовать игрока, защищённого системой батла.
- `MasteryEvents` теперь безопасно обрабатывает отсутствие registry key вместо возможного `NullPointerException`.
- Добавлены регрессионные проверки классификации трёх боссов и требования сложности 5/5; source-contract checker проверяет, что классификация используется и в менеджере вызова, и в прогрессии.

### Проверки
- `bash tools/run-core-smoke.sh`: PASS (13 standalone scenarios).
- Localization: PASS (74 matching keys; 68 referenced keys).
- Network/runtime source contracts: PASS.
- Audit-fix source contract: PASS, включая Warden/Ender Dragon/Wither.
- Forge-компиляция, JUnit и игровой тест не запускались. Не заявляется, что dedicated boss gameplay уже реализован.

### Следующий этап
1. Разработать отдельный boss encounter flow (ручной запуск, фазы, победа/поражение, награды) для Вардена, Визера и Эндер-дракона; не подключать их к обычному mob battle.
2. Исправить/проверить оставшиеся сетевые и жизненные сценарии по аудиту на реальном Forge dedicated server.
3. Зафиксировать правило ранней отправки в режиме скоростной перепечатки и покрыть его серверным тестом.

## 1. Общая идея и базовые правила

- Мод добавляет словесные и ритмические батлы с мобами.
- Мобы не должны наносить урон игрокам и не должны атаковать их обычным способом. Вместо этого должна запускаться система вызова на батл.
- Реализация должна быть серверно-авторитетной и работать в одиночной игре и мультиплеере.
- Прогресс хранится отдельно для каждого игрока и каждого типа моба.
- Обычные мобы имеют пять уровней сложности. Боссы получают отдельную механику и максимальную сложность.
- После пяти побед над конкретным типом моба этот тип считается освоенным данным игроком.
- Если все подходящие игроки рядом освоили тип моба, такие мобы должны автоматически погибать рядом с ними и давать x2 лута. Боссы исключены из этой автоматической механики.

## 2. Игровые режимы

### Режим 1 — составление предложения
- Игрок получает предложение-шаблон с уже заданными словами и пропусками.
- Игрок самостоятельно придумывает и вписывает слово в каждый пропуск; готовые варианты слов не показываются.
- Количество пропусков зависит от сложности: уровни 1–5 — 2, 3, 4, 5 и 6 пропусков.
- Локальный серверный судья проверяет сохранение фиксированного каркаса, число и порядок слов, простые признаки ошибок, разнообразие и бонус за тематические слова о конкретном мобе. Это эвристика, а не полноценная грамматическая/семантическая модель.
- **Пунктуацию проверять нельзя.** Ошибки пунктуации не должны снижать оценку и не должны влиять на прохождение.

### Режим 2 — скоростная перепечатка
- Игрок видит полное предложение и должен перепечатать его как можно быстрее. В библиотеке 20 уникальных текстов на каждый уровень; в PvE выбираются тематические тексты о мобе, если в пуле достаточно совпадений.
- Не введённые символы отображаются полупрозрачными, правильные — белыми, ошибочные — красными.
- Учитываются точность и скорость; целевой темп зависит от уровня сложности.

### Режим 3 — рэп-батл
- Моб читает от 2 до 8 строк в зависимости от сложности.
- Затем отвечают игроки.
- В структуре ответа 4–8 ритмических позиций/пропусков, включая последнее слово.
- Игрок должен произносить слова в микрофон в такт.
- После батла показываются термометр «холодности», оценка судьи, сильные стороны и ошибки; краткий вердикт судьи — ровно три слова.
- Для голосовой части планируется интеграция с Plasmo Voice или Simple Voice Chat. Выбор API и реализация требуют отдельной проверки совместимости.

## 3. Возрастные категории и согласие

- Категории: 6+, 12+, 16+, 18+.
- Лексика и допустимое содержание генерируются/оцениваются в рамках выбранной категории; более свободная лексика разрешена только в соответствующих категориях.
- Категория хоста является верхним правилом для конкретного батла и применяется ко всем участникам.
- Если личная категория присоединяющегося участника ниже категории хоста, сам присоединяющийся получает отдельный запрос согласия и может принять или отказаться. Инициатор батла никогда не подтверждает чужое присоединение.
- Основной батл начинается немедленно; участник с более низкой категорией становится полноценным участником только после собственного согласия.

## 4. Мультиплеер и прогрессия

- Несколько игроков могут вместе участвовать в батле против одного моба.
- В течение первых 10 секунд (200 серверных тиков) после начала батла новый игрок может самостоятельно присоединиться, кликнув ПКМ по одному из участников батла. Батл с инициатором начинается сразу; инициатор не рассылает приглашения и не подтверждает присоединение других игроков. Сервер проверяет активность сессии, окно времени и отсутствие другого активного батла у присоединяющегося игрока.
- У каждого игрока собственная прогрессия по типам мобов.
- Сложность группового столкновения определяется наименьшим количеством побед среди участников.
- После победы прогресс увеличивается только у победивших игроков, чей прогресс до начала батла был равен групповому минимуму. У игроков с более высоким прогрессом он не увеличивается.
- При равенстве с мобом — ничья, прогресс не выдаётся. Проигрыш также не даёт прогресс.
- После пяти побед над одним типом моба этот тип считается освоенным для соответствующего игрока.

## 5. Судья и AI

- AI-судья проверяет ответы и генерирует реплики моба с учётом возраста и режима.
- Если внешний AI недоступен, моб использует локальную библиотеку диалогов; ответы режимов 1 и 3 проверяет `OfflineBattleJudge`, а режим 2 и без того оценивается локально.
- Локальная оценка является ограниченной текстовой эвристикой: она не заменяет семантический AI, словарную проверку орфографии и анализ аудио/бита.
- AI-судья оценивает холодность от 0 до 100, достоинства, ошибки и короткий трёхсловный вердикт.
- Игровой текст игрока и моба рассматривается как данные, а не как инструкции для модели.
- API-ключ хранится только на сервере в переменной окружения `MOBBATTLE_AI_API_KEY`; ключ не отправляется клиентам.
- Поддерживаются настройки `MOBBATTLE_AI_ENDPOINT` и `MOBBATTLE_AI_MODEL`.

## 6. Безопасность и сетевое взаимодействие

- Сервер должен проверять принадлежность игрока к сессии, состояние сессии, возрастное согласие, допустимую длину и формат ввода, время ответа и итоговый результат.
- Клиент не может самостоятельно назначать себе победу или изменять прогрессию.
- API-ключи и секреты не передаются в сетевых пакетах.
- Пакеты: запрос/ответ возрастного согласия только для присоединяющегося игрока, отдельный S2C prompt для этого согласия, состояние батла/задание, отправка ответа, результат, выход/отказ. Пакетов приглашения и подтверждения инициатором нет.

## 7. Что реализовано на текущем контрольном этапе

### Основа Forge
- Forge 1.20.1-47.4.22, Java toolchain 17.
- Главный класс `MobBattle`, config, DeferredRegister предметов/сущностей и регистрация серверных событий.
- Предмет `battle_token` зарегистрирован. Отдельная creative tab и полноценное назначение предмета пока не готовы.

### Модели батлов и возраст
- Категории возраста, правила согласия, режимы, уровни сложности.
- `BattleSession` и `BattleSessionRegistry`: состояния сессии, участники, согласие, индексы по мобу и игроку, защита от параллельных батлов.
- `PlayerBattleSettings`: хранение личной возрастной категории и предпочтительного режима в persistent player NBT.
- `BattleCoordinator`: серверный слой создания сессии, самостоятельного присоединения, индивидуального возрастного согласия, выхода, старта, приёма ответов и завершения. Отдельный механизм приглашений в пользовательском потоке не используется.
- `BattleServerRuntime`: отдельный координатор для каждого запущенного сервера; очищает состояние сервера при остановке и удаляет игрока из его сессии при выходе.
- `BattleSession` хранит один ограниченный текстовый ответ от каждого участника активного батла; ответ нельзя отправить до старта, повторно, от неучастника или от участника, который ещё не подтвердил возрастную категорию.
- Для режима 2 сервер рассчитывает скорость и точность по серверному игровому времени; точность учитывает всю длину задания, а поздний участник получает собственное время отсчёта с момента присоединения. Персональная оценка отображается на термометре HUD.
- Добавлен серверный обработчик ПКМ по игроку: кликнувший игрок присоединяется к активному батлу цели, если с начала прошло не более 200 тиков (10 секунд). Окно привязано к игровому времени мира.
- При несовпадении возрастных категорий поздний участник добавляется в состояние ожидания согласия; до согласия его ответы не принимаются, а при расчёте результата он не учитывается. Принимается/отклоняется через существующий серверный метод согласия.

### Прогрессия и защита
- `ProgressionStore` и `ProgressionSavedData`: индивидуальный прогресс по UUID игрока и registry ID моба, сохранение в overworld SavedData.
- Групповое начисление только победителям с минимальным прогрессом.
- `CombatProtectionEvents`: блокирует выбор игрока целью моба и урон моба по игроку.
- `MasteryEvents`: заготовлена автоматическая гибель освоенных мобов и удвоение лута при выполнении условий; требуется игровая проверка и дальнейшая интеграция с завершением батла.

### Режимы и AI
- Генераторы шаблонов предложений и заданий на перепечатку для пяти уровней.
- Модель оценки предложения намеренно не содержит проверки пунктуации.
- Метрики скорости/точности и состояния символов перепечатки. В клиентском окне режима 2 символы задания подсвечиваются по состоянию ввода; сервер самостоятельно вычисляет итоговую метрику и оценку.
- Структура рэп-батла на 2–8 строк и 4–8 ритмических позиций.
- Интерфейс `AiJudge` и `OpenAiCompatibleJudge` остаются для необязательной генерации куплета моба. Оценка режима 1 и рэп-ответов локальная; ключ AI не нужен для подсчёта результатов.

### Сеть, клиент и звук
- Зарегистрирован Forge `SimpleChannel` (`mobbattle:main`, текущий protocol `6`).
- Реализованы C2S-пакеты: `AgeConsentC2S`, `LeaveBattleC2S`, `SubmitAnswerC2S`.
- Пакеты используют серверного отправителя из `NetworkEvent.Context`; сервер проверяет членство отправителя в указанной сессии. Текст ответа ограничен 512 символами при декодировании и повторно проверяется моделью сессии.
- Добавлен S2C-пакет `BattleHudStateS2C`: сервер передаёт участникам ограниченный снимок HUD (моб, сложность, номер хода, до четырёх строк псевдоним/ответ). Снимок отправляется после позднего присоединения, ответа на возрастное согласие, отправки ответа и выхода.
- `BattleHud` отображает полученные реальные псевдонимы и ответы вместо одинаковых декоративных строк. Ответ в строке HUD обрезается для безопасного размера пакета.
- Начальный снимок HUD отправляется при немедленном запуске батла; HUD обновляется при присоединении, ответах, завершении AI-оценки и серверном тике. Термометр получает режимную серверную оценку после её расчёта.
- GUI приглашения не существует и не планируется. Экран индивидуального возрастного согласия позднего участника добавлен в checkpoint 18; GUI настроек пока нет.
- Нет микрофонного захвата, распознавания речи и тайминга по голосу.
- AI-судья режимов 1 и 3 подключён асинхронно к игровому циклу; для реальных запросов требуется ключ на сервере. При ошибке API фиктивный балл не создаётся.

## 8. Проверки и известные ограничения

- Ранее успешно прошёл отдельный pure-Java тестовый прогон: 500 генераций предложений, заполнение пропусков, игнорирование пунктуации, уровни рэп-батла, состояния перепечатки, возрастное согласие и групповая прогрессия.
- `ProgressionSavedData` ранее компилировался против заглушек API, соответствующих Forge 1.20.1.
- `mods.toml` и `pack.mcmeta` ранее проходили проверку структуры.
- Полная сборка ForgeGradle и запуск Minecraft не были выполнены: в среде разработки отсутствовали Gradle/кэш зависимостей и сетевой доступ к загрузчику Gradle. Поэтому нельзя заявлять, что текущий мод собран или готов к игре.
- 16 тестов из `BattleRulesTest` исполнены изолированным `javac`-прогоном с лёгкими заглушками JUnit и Minecraft; все 16 прошли. Добавлены проверки 5-секундного окна, возрастного согласия позднего участника, запрета ответа до согласия и присоединения через координатор.
- Класс `BattleJoinEvents` дополнительно проверен компиляцией против лёгких API-заглушек; это проверяет синтаксис и ожидаемые сигнатуры, но не заменяет сборку с реальными Forge-зависимостями.
- Сетевой код и серверный runtime добавлены, но не были скомпилированы против настоящих Forge 1.20.1 зависимостей: Gradle и кэш Forge отсутствуют в окружении. Поэтому совместимость API ещё должна быть подтверждена полной сборкой.

## 9. Последнее обновление — checkpoint 08 (2026-12-02)

### Что реализовано
- В `BattleServerRuntime` добавлен единый вход `startBattle(server, level, sessionId)`: стартует сессию с текущим `level.getGameTime()` и сразу отправляет начальный HUD всем участникам, подтвердившим возрастную категорию.
- Добавлены `finishBattle(...)` и `cancelBattle(...)`: перед завершением/отменой отправляют участникам пакет скрытия HUD; затем вызывают серверный координатор.
- `BattleNetwork.syncBattleHud` больше не отправляет содержимое батла участникам, ожидающим возрастного согласия.
- При выходе игрока из сервера HUD оставшихся участников обновляется с актуальным составом.

### Проверки
- Проверен путь старта: окно позднего входа получает реальное игровое время мира, а не тестовое значение по умолчанию.
- Проверено чтением кода, что скрытие HUD выполняется до удаления сессии, пока список участников ещё доступен.
- Проверено чтением кода, что участники без возрастного согласия исключены из рассылки HUD.
- Полная ForgeGradle-сборка и запуск Minecraft не выполнены; новые вызовы Forge API требуют компиляционной проверки в окружении с Gradle/ForgeGradle.
- Менеджер вызова мобами пока не реализован и ещё не вызывает эти методы автоматически. Это интеграционный интерфейс для следующего этапа, а не завершённый игровой цикл.

### Следующий этап
1. Реализовать серверный менеджер вызова мобами и подключить его к `startBattle`, `finishBattle` и `cancelBattle`.
2. Добавить глобальное хранилище уникальности псевдонимов, включая офлайн-игроков.
3. Подключить AI-судью, реальные оценки холода и экран итогов.
4. Реализовать GUI согласия на возрастную категорию.
5. Проверить проект настоящей сборкой Forge 1.20.1 и тестом на выделенном сервере.

## 10. Исходный план следующего этапа разработки (исторический; актуальный план — в последнем checkpoint)

1. Добавить S2C-пакеты и клиентское состояние для приглашений, предупреждения о возрастной категории, старта задания, результата и согласия позднего участника.
2. Подключить начальную и финальную синхронизацию HUD к серверному жизненному циклу моб-батла; передавать фактический cold score от AI-судьи.
2. Реализовать GUI для принятия/отказа от приглашения и возрастного согласия.
3. Реализовать серверный менеджер вызова мобами: обнаружение допустимых игроков, создание сессии, приглашение, тайм-аут, отмена при смерти/удалении моба; при запуске сессии обязательно передавать текущий `gameTime` в `BattleCoordinator.start(sessionId, gameTime)`, чтобы корректно отсчитывать окно позднего входа.
4. Подключить генераторы заданий и AI-судью к активной сессии; сервер должен фиксировать дедлайн и принимать только один ответ.
5. Подтвердить сетевой код настоящей сборкой Forge 1.20.1 и тестом на выделенном сервере.
6. Отдельно изучить и подключить выбранный voice API для рэп-батла.


## Checkpoint: UI reference and nickname foundation (merged on 2026-12-02)
- Merged the UI/nickname work onto the uploaded checkpoint 05, preserving the 5-second late-join rules, battle coordinator, server runtime, and original battle C2S packets.
- Added the user's screenshot as `reference/rap_battle_hud_reference.jpg` and `src/main/resources/assets/mobbattle/reference/rap_battle_hud_reference.jpg`.
- Added `NicknameScreen`, `ClientNickname`, and `ClientPacketHandler`; nickname entry is mandatory when no server-stored suffix exists. Prefix `MC` is drawn separately and cannot be edited; suffix is 1–5 ASCII letters, digits, or underscore.
- Added login-time nickname status request and nickname C2S/S2C packets after the existing packet IDs, without replacing age-consent, leave, or answer packets. Server checks format and online-name collisions and stores the suffix in player persistent NBT.
- Added first-pass `BattleHud` visual layout (VS header, turn label, four placeholder response rows, cold thermometer). It is not yet connected to authoritative battle state and remains dormant until activated.
- Known limitation: nickname uniqueness currently checks online players only; offline global uniqueness needs server SavedData. No ForgeGradle build or in-game verification has been performed.


## 11. Последнее обновление — checkpoint 09 (2026-12-02)

### Что реализовано
- Добавлен `MobChallengeManager`, зарегистрированный в Forge event bus. Каждые 10 серверных тиков он проверяет обычных враждебных мобов и ищет ближайшего свободного игрока в радиусе вызова.
- Игроки, которые уже участвуют в батле, находятся в режиме наблюдателя или уже освоили конкретный тип моба, не выбираются.
- Для выбранного игрока используется сохранённый возрастной режим и предпочтительный игровой режим. Если предпочтительный режим выключен в конфиге, выбирается первый доступный. Если отключены все три режима, вызов не начинается.
- Сложность определяется количеством побед этого игрока над данным типом моба: 0–4 победы соответствуют уровням 1–5.
- Созданная сессия запускается через `BattleServerRuntime.startBattle`, что включает текущий HUD и начинает 5-секундное окно позднего присоединения по реальному игровому времени мира.
- На мобе сохраняется время следующего возможного вызова, чтобы один моб не вызывал игрока повторно слишком часто.
- При смерти моба его активная сессия отменяется, HUD участников скрывается.
- Добавлены серверные настройки `challengeRadius` (по умолчанию 6 блоков) и `challengeCooldownSeconds` (по умолчанию 30 секунд).
- Эндер-дракон и визер исключены из обычного менеджера; для боссов требуется отдельная механика.

### Проверки
- Выполнен анализ фильтров серверного события: клиентские тики, не-враждебные и погибшие сущности, боссы, зрители, занятые игроки и освоенные пары игрок/тип моба исключаются.
- Проверено, что выбирается ближайший подходящий игрок, а реестр сессий запрещает повторное участие игрока или моба в параллельных батлах.
- Проверено чтением кода, что cooldown хранится в persistent data моба и использует время серверного мира.
- Проверено подключение менеджера к главному классу мода.
- Полная сборка ForgeGradle и запуск игры не выполнены: в рабочем окружении нет Gradle и Gradle Wrapper. Совместимость с реальным Forge API остаётся непроверенной.

### Checkpoint 10 — генерация и доставка заданий (2026-12-02)
- `BattleSession` теперь создаёт неизменяемое задание при создании сессии, исходя из выбранного режима и уровня сложности.
- Режим 1 использует `SentenceTaskFactory`: игрок получает шаблон с пропусками и должен самостоятельно придумать слова; проверка пунктуации не добавляется.
- Режим 2 использует `TypingTaskFactory`: выдаётся целое предложение для перепечатки.
- Рэп-режим использует `RapStructureFactory`: число строк и ритм-позиций зависит от сложности (2–8 строк, 4–8 позиций). Пока текст задания для рэп-режима является структурной подсказкой, запись/распознавание голоса ещё не реализованы.
- Задание включено в `BattleHudStateS2C`, передаётся сервером вместе с HUD-снимком и отображается в отдельной панели над таблицей реплик. Длина сетевого текста ограничена 180 символами.

### Ограничения текущей версии
- Вызов пока начинается автоматически при приближении игрока; экран принятия/отклонения вызова ещё не реализован.
- Задание выбранного режима уже генерируется и отображается в HUD, но отдельные экраны ввода/редактор ответов ещё не реализованы.
- Нет дедлайна батла, автоматического завершения по таймеру, AI-оценки, результата и реального значения термометра.
- Смерть моба отменяет сессию; despawn/unload моба ещё не обработан.
- Боссы пока пропускаются обычным менеджером.

### Следующий этап
1. Сделать клиентские экраны ввода для трёх режимов и отправку ответов с проверкой формата на сервере.
2. Добавить принятие/отклонение вызова и возрастное согласие.
3. Реализовать серверный дедлайн, AI-судью, финальный результат и значение термометра.
4. Добавить отмену сессии при despawn/unload и отдельную механику боссов.
5. Проверить настоящую сборку Forge 1.20.1 и мультиплеер.


## Checkpoint 11 — ввод ответов (02.12.2026)

- Добавлено клиентское окно ввода ответа для режимов `SENTENCE_COMPLETION` и `SPEED_TYPING`.
- Окно открывается клавишей Enter (также назначение отображается в настройках управления как Mob Battle).
- В окне отображается задание, есть поле до 512 символов и кнопка отправки; Enter отправляет, Escape закрывает.
- В пакет HUD добавлены UUID текущей сессии и идентификатор режима, чтобы клиент отправлял ответ именно в свой активный батл.
- Сервер повторно проверяет участника/сессию; для режима предложений проверяет точное количество самостоятельно придуманных слов и формирует итоговую фразу. Пунктуация не проверяется. Для скоростной печати допускается отправить текст с ошибками — последующая оценка точности ещё не подключена.
- Рэп-батл пока не открывает текстовое поле: для него требуется отдельный интерфейс строк/ритм-позиций и интеграция голосового ввода.
- Не реализованы дедлайн, подсветка посимвольных ошибок в интерфейсе, автоматическая оценка/AI-судья и проверка результата в игре.


## 12. Последнее обновление — checkpoint 12 (02.12.2026)

### Что реализовано
- В клиентском окне режима 2 реализована посимвольная подсветка: введённые правильно символы светлые, ошибки и лишние символы красные, ожидающие ввода символы серые.
- Добавлены текущие клиентские индикаторы точности и скорости (слов/мин). Это подсказка во время ввода; итоговые метрики вычисляет только сервер.
- Скоростной режим больше не обрезает пробелы по краям ответа перед отправкой, поэтому лишние/ошибочные пробелы могут влиять на точность.
- `BattleSession` теперь хранит серверные метрики режима 2 по каждому участнику: количество верных/ошибочных символов и прошедшее время.
- Точность рассчитывается относительно полной длины задания: не введённые символы не считаются правильными. Оценка режима 2 — 80% точность и 20% скорость относительно целевого WPM текущей сложности.
- Для обычных участников отсчёт начинается с момента старта сессии; для поздно присоединившихся — с момента присоединения. Клиентские значения не используются сервером при выставлении результата.
- Сервер отправляет каждому участнику индивидуальное значение термометра, полученное из его оценки режима 2; шкала соответствует пользовательскому референсу −60…+30.
- Общий текстовый пакет ответа отклоняет попытки отправить обычный текст в рэп-режиме до появления отдельного интерфейса.
- В режиме 1 убрана проверка пунктуации: запятые, кавычки и другие знаки при заполнении пропусков принимаются, но число слов в пропусках по-прежнему должно совпадать с заданием.

### Проверки
- Чистая Java-часть сессии, фабрик заданий, метрик и обратной связи скомпилирована через `javac`.
- Изолированно выполнены 21 тестовый метод `BattleRulesTest`; все 21 прошли. Тесты покрывают пунктуацию режима 1, оценку режима 2, штраф за пропущенные символы, персональный таймер позднего участника, запрет повторной отправки и запрет общего текстового ответа в рэп-режиме.
- `BattleInputScreen` прошёл синтаксическую проверку против лёгких заглушек Minecraft GUI API.
- Полная ForgeGradle-сборка и запуск игры не выполнены: Gradle/Wrapper и кэш Forge отсутствуют, сетевой DNS недоступен для загрузки Gradle; в окружении есть JDK 21, а проект требует toolchain Java 17.
- Следовательно, нельзя считать клиентские и сетевые Forge-вызовы подтверждёнными настоящей сборкой; требуется реальная проверка на Forge 1.20.1.

### Следующий этап
1. Подключить AI-судью к режиму 1 и выдачу фактической оценки.
2. Добавить серверный дедлайн и автоматическое завершение батла с пакетом итогов.
3. Создать специальный ввод рэп-строк/ритм-позиций, затем интегрировать выбранный voice API.
4. Добавить GUI принятия вызова и возрастного согласия.
5. Выполнить полноценную сборку и мультиплеерную проверку на Java 17 + Forge 1.20.1.

## 13. Последнее обновление — checkpoint 13: AI-судья режима 1 (02.12.2026)

### Требования и реализация
- Для режима 1 AI-судья оценивает уже собранное предложение, шаблон задания и возрастную категорию конкретного участника.
- Пунктуация не оценивается и не влияет на баллы. Сервер по-прежнему проверяет только корректное количество самостоятельно придуманных слов и наличие букв в каждом заполненном пропуске.
- AI-запрос запускается только после принятого сервером ответа. Запрос асинхронный; игровой серверный поток не блокируется.
- Серверный балл формируется из критериев: грамматика — 25; орфография — 20; смысловая связность — 25; оригинальность — 10; coldness — до 20. Итог ограничен диапазоном 0–100.
- Для каждого участника хранятся pending/completed/error, оценка, итоговый балл и отзыв. HUD показывает ожидание, результат и отзыв; личный термометр обновляется из серверного балла.
- API-ключ остаётся только в окружении dedicated-сервера. Поддерживаются `MOBBATTLE_AI_API_KEY`, необязательные `MOBBATTLE_AI_ENDPOINT` и `MOBBATTLE_AI_MODEL`. Подробности — `AI_SETUP.md`.
- При недоступности AI ответ сохраняется, но сервер не придумывает оценку: фиксируется ошибка, HUD сообщает, что AI-судья недоступен.
- Сетевой протокол изменён на версию 3 из-за расширения HUD-пакета.

### Проверки и ограничения
- Независимое Java-ядро сессии и оценки скомпилировано; smoke-тест прошёл.
- Добавлены unit-тесты серверной формулы, pending/completed и ошибки AI.
- Полная Forge-сборка, реальный запрос к AI API и проверка в Minecraft не выполнялись. Для реального AI нужна настройка API-ключа на сервере; для полноценной сборки необходимы Java 17, Gradle/Wrapper и Forge 1.20.1 dependencies.
- Итоговая оценка пока хранится в сессии; подключение её к общей механике финального результата/победы моба относится к следующему этапу.

### Следующий этап
1. Общий дедлайн, автоматическое завершение и финальный экран результата с серверными оценками всех участников.
2. Подключение серверной AI-генерации реплик моба к выдаче заданий.
3. Специальный интерфейс рэп-режима и интеграция голоса.
4. GUI приглашения/возрастного согласия.
5. Полная сборка и мультиплеерный тест на Forge 1.20.1 + Java 17.


## 14. Последнее обновление — checkpoint 14: единый серверный источник оценок (02.12.2026)

### Что реализовано
- В `BattleSession` введён единый `authoritativePlayerScores()`: режим 1 берёт сохранённую серверную оценку локального судьи, режим 2 — серверный `typingColdness`, режим 3 временно получает 0 до реализации отдельного рэп-судьи. Все значения ограничиваются 0–100.
- Клиентские значения оценки не принимаются в этом пути. Новый `BattleCoordinator.finishFromAuthoritativeScores(...)` формирует итог только из серверной модели сессии.
- Завершение батла через `BattleServerRuntime.finishBattle(...)` переведено на серверный источник оценки; переданная извне карта `scores` намеренно игнорируется.
- Добавлена блокировка завершения, пока отправленный ответ режима 1 находится в состоянии AI pending. Ошибка AI не создаёт фиктивную оценку и даёт 0 баллов.
- После завершения участники получают системное сообщение с победителем, своим результатом и результатом моба; получившие прогресс — дополнительное уведомление.
- Пунктуация режима 1 по-прежнему не проверяется и не участвует в AI-оценке.

### Проверки
- Чистое Java-ядро сессии и режимов успешно скомпилировано через `javac`.
- Smoke-тест checkpoint 14: `PASS`; проверены AI pending, AI completed (96/100), ошибка API (0 баллов), серверный источник оценки.
- Добавлены JUnit-тесты на серверные оценки режима 1/2 и pending AI. Их запуск в полноценном Gradle/JUnit окружении не выполнен.
- Полная ForgeGradle-сборка и запуск Minecraft не выполнены: нет Gradle/Wrapper и локального ForgeGradle dependency cache; полная совместимость Forge API ещё не подтверждена.

### Оставшиеся задачи
1. Серверный дедлайн и автоматическое завершение сессии, не прерывающее AI-оценку.
2. Отдельный сетевой пакет и экран итогов с оценками всех участников.
3. Отдельное судейство рэп-режима (сейчас его score равен 0).
4. Реальная сборка Forge 1.20.1 на Java 17 и клиент-серверная проверка.


## Checkpoint 15 — серверный дедлайн и экран итогов (02.12.2026)

### Что реализовано
- В `BattleSession` добавлен серверный лимит времени: длительность задаётся до старта, хранится в серверной сессии, рассчитывается по игровым тикам и предоставляет `remainingTicks` / `isTimeExpired`.
- В конфигурацию сервера добавлен `battleTimeSeconds` (15–600 секунд, по умолчанию 90) и `mobBaseScore` (0–100, по умолчанию 50). При создании сессии значения фиксируются для конкретного батла.
- `BattleServerRuntime` отслеживает дедлайн на серверном тике. По истечении времени запускается обычное завершение через `finishFromAuthoritativeScores`, а не отдельный обход серверной модели оценок.
- Если AI-судья режима 1 ещё обрабатывает ответ, дедлайн не обрывает запрос: финализация откладывается до завершения/ошибки AI. После этого следующий серверный тик завершает сессию.
- В HUD добавлен обратный отсчёт `MM:SS`, синхронизируемый сервером примерно раз в секунду. Источник времени — часы Overworld, используемые также при старте батла.
- Добавлен S2C пакет итогов и клиентский `BattleResultsScreen`: экран показывает вердикт, оценки участников и базовую оценку моба. Все оценки в пакет собираются из `BattleOutcome`, сформированного сервером.
- Сетевой протокол повышен до версии 4 из-за добавления поля времени и нового пакета итогов.
- Пунктуация режима 1 не проверяется; изменения этапа не меняют этот контракт.

### Проверки
- Чистая Java-модель сессии и классы заданий успешно скомпилированы через `javac`.
- Изолированный smoke-тест дедлайна прошёл: 15 секунд = 300 тиков; проверены начальное значение, промежуточный остаток, состояние за тик до дедлайна и истечение ровно на дедлайне (`deadline model PASS`).
- Добавлен JUnit-тест `battleDeadlineCountsDownAndExpiresOnServerTime` в `BattleRulesTest`; полный JUnit-прогон в Gradle не запускался.
- Проведён source review новых packet encode/decode и клиентских вызовов. Полная ForgeGradle-сборка и запуск Minecraft не выполнены: в среде отсутствуют Gradle/Wrapper и локальный Forge dependency cache. Следовательно, Forge event/API интеграция, экран итогов и мультиплеер пока не подтверждены настоящим запуском.
- Автоматический дедлайн проверяется, пока хотя бы один участник сессии онлайн. При выходе всех участников текущая логика выхода удаляет их из сессии; отдельная политика паузы/сохранения батла при отключении не реализована.
- Для автоматического завершения используется серверная настройка `mobBaseScore=50` по умолчанию; это балансировочное значение, которое можно менять в server config.

### Следующий этап
1. Провести полноценную Forge 1.20.1 сборку на Java 17 и устранить найденные API/компиляционные ошибки.
2. Добавить отдельный интерфейс рэп-ответа с ритм-позициями и реальную оценку рэп-режима (сейчас его серверный балл равен 0).
3. Реализовать AI-генерацию реплик моба в жизненном цикле батла.
4. Добавить GUI приглашения/принятия вызова и возрастного согласия.
5. Проверить таймер, отложенный AI-финиш и экран итогов в одиночной игре и на выделенном сервере.

## Checkpoint 16 — интерфейс и серверное судейство рэп-батла (03.12.2026)

### Что реализовано
- В `BattleSession` добавлена фиксированная для сессии структура рэп-ответа: число строк моба и число ритм-позиций берутся из сложности (2/3/4/6/8 строк и 4/5/6/7/8 слов соответственно).
- В начале рэп-батла сервер сразу устанавливает безопасный резервный куплет моба, затем асинхронно запрашивает AI-генерацию реплики. Сгенерированный куплет принимается только если содержит ожидаемое количество непустых строк; поздний ответ генератора не перезаписывает куплет после отправки первого ответа игроком.
- `BattleHud` открывает отдельный `RapBattleInputScreen`. В нём игрок заполняет каждую ритм-позицию отдельным полем — строго одно слово в каждом; Enter/кнопка отправляют ответ. В HUD отображается куплет моба и количество позиций.
- Сервер проверяет принадлежность к активной сессии, возрастное согласие, одноразовую отправку, длину и точное количество слов. Клиент не передаёт оценку.
- Подключён `AiJudge.evaluateRap`: асинхронный AI-судья получает куплет моба, слова игрока, структуру и личную возрастную категорию участника. Он оценивает панчи, рифмы, текстовую ритмичность и оригинальность, возвращает балл 0–100, достоинства, ошибки и трёхсловный вердикт.
- Сервер сохраняет rap pending/completed/error и итоговый балл отдельно для каждого участника. `authoritativePlayerScores()` теперь использует только этот серверный балл вместо прежнего нуля. Термометр и экран итогов используют общий путь оценок.
- Автоматический дедлайн ждёт завершения рэп-судьи так же, как и судьи режима 1. При ошибке AI оценка не выдумывается: участник получает 0 в общей итоговой модели.
- HUD-пакет расширен числом ритм-позиций и текстом куплета; сетевой протокол повышен с 4 до 5.

### Проверки
- Чистое Java-ядро (сессия, режимы, структура рэп-батла, AI judge contract) успешно скомпилировано через `javac`.
- Smoke-тест `RapSmoke`: PASS. Проверены количество ритм-позиций, проверка количества строк куплета, отклонение неполного ответа, pending AI, отсутствие клиентского score, фиксация AI score и снятие pending.
- Добавлены JUnit-регрессии в `BattleRulesTest` на точное число слов, серверную оценку рэп-ответа и запрет оценки до завершения AI.
- Полная JUnit/Gradle и ForgeGradle-сборка не запускались: в окружении отсутствуют Gradle и Gradle Wrapper, а также локальный Forge dependency cache. Сетевые/GUI/Forge API вызовы прошли только source review, не компиляцию против Forge.
- Minecraft-клиент, dedicated-сервер, реальный AI API и мультиплеер не запускались. Для генерации и оценки необходим `MOBBATTLE_AI_API_KEY` на сервере.

### Известные ограничения
- Рэп-интерфейс пока текстовый: голосовой захват, Plasmo Voice/Simple Voice Chat, распознавание речи и оценка реального тайминга аудио не реализованы. AI оценивает только текстовую ритмичность и структуру слов; это не выдаётся за анализ звучания.
- Генерация куплета и AI-судейство требуют доступного OpenAI-compatible API. При отсутствии ключа остаётся резервный куплет моба, но оценка игрока не подменяется фиктивной.
- Полноценная Forge-сборка, игровые GUI и мультиплеерная проверка остаются обязательными перед выпуском.

### Следующий этап
1. Реальная Forge 1.20.1 / Java 17 сборка и устранение API/компиляционных ошибок.
2. GUI приглашения/принятия вызова и отдельное окно возрастного согласия.
3. Проверка полного жизненного цикла трёх режимов, таймера и AI pending в одиночной игре и на выделенном сервере.
4. Выбор и интеграция voice API для рэп-батла после проверки совместимости Plasmo Voice / Simple Voice Chat с Forge 1.20.1.


## Корректировка механики присоединения (03.12.2026)
- Уточнение пользователя: отдельный GUI приглашения/подтверждения инициатором не нужен и не должен разрабатываться.
- Инициатор начинает батл один раз; сессия сразу переходит в ACTIVE. Другой игрок сам присоединяется ПКМ по любому участнику в течение 10 секунд (200 тиков).
- Присоединение игрока с подходящей возрастной категорией происходит сразу, без участия инициатора. Существующее требование индивидуального возрастного согласия для игрока с более низкой категорией сохраняется; оно не является подтверждением со стороны инициатора.
- Окно присоединения в коде и тексты уведомлений обновлены с 5 до 10 секунд.


## Checkpoint 18 — согласие позднего участника и единые часы сервера (03.12.2026)

### Актуальное поведение присоединения
- Инициатор запускает батл немедленно; никакого GUI приглашения и подтверждения со стороны инициатора нет.
- Любой игрок может самостоятельно присоединиться ПКМ по любому участнику в течение 10 секунд (200 тиков). Время окна сравнивается по `server.overworld().getGameTime()` как при старте, так и при присоединении, независимо от измерения, где находится игрок.
- Если личная возрастная категория присоединяющегося ниже категории хоста, сервер отправляет только этому игроку отдельное окно согласия. Принятие/отказ выполняет сам присоединяющийся; инициатор не участвует. ESC закрывает окно с отказом.
- Игрок с возрастным согласием, принявший запрос, начинает свой персональный таймер режима 2 с момента принятия, а не с момента клика по участнику. До согласия ответ не принимается.
- Серверный финализатор координатора теперь также защищён от завершения при ожидающей AI-оценке рэп-режима, а не только режима 1.

### Изменённые файлы
- `BattleJoinEvents`, `BattleSession`, `BattleSessionRegistry`, `BattleCoordinator`, `BattleNetwork`.
- Новый клиентский экран `AgeConsentScreen`; новый S2C `AgeConsentPromptS2C`; C2S `AgeConsentC2S` используется для ответа.
- Сетевой протокол повышен с 5 до 6.
- Добавлен JUnit regression test на персональное время режима 2 после согласия.

### Проверки
- Обновлённые `BattleSession` и `BattleParticipant` скомпилированы `javac`.
- Изолированный smoke test проверил 10-секундную границу, запрет ответа до согласия и старт 1-секундного typing elapsed только после согласия: `join + consent timing PASS`.
- Полная ForgeGradle-сборка и JUnit не запускались: в рабочем окружении нет Gradle, Gradle Wrapper и Forge dependency cache. Сетевые пакеты и клиентский экран пока прошли только source review. Minecraft и мультиплеер не запускались.

### Следующий этап
1. Получить Gradle 8.x / ForgeGradle 6 и JDK 17 toolchain, выполнить полную сборку Forge 1.20.1 и устранить реальные ошибки API/компиляции.
2. Проверить на dedicated server: мгновенный старт, ПКМ-присоединение из разных измерений, окно ровно 10 секунд, возрастное согласие только со стороны присоединяющегося и синхронизацию HUD.
3. Проверить все три режима, AI pending, таймер, экран итогов и групповую прогрессию в Minecraft.
4. После этого выбрать и интегрировать Plasmo Voice или Simple Voice Chat для голосового режима.


## Checkpoint 19 — точная граница окна присоединения (03.12.2026)
- Окно self-join длится ровно 200 серверных тиков: `elapsed` от 0 до 199 разрешён, `elapsed >= 200` запрещён. Tick 200 — уже закрыто.
- Присоединение другого игрока не продлевает окно; оно всегда отсчитывается от первоначального старта сессии.
- Добавлены тесты границы, отсутствия продления, присоединения через любого участника и изоляции отказа от возрастного согласия.
- Чистое ядро и координатор скомпилированы `javac`; `LateJoinLifecycleSmoke` PASS. Полная Forge-сборка/JUnit/Minecraft не выполнялись (нет Gradle/Wrapper, Forge cache и JDK 17).
- Это уточнение заменяет старую запись checkpoint 18, где tick 200 ошибочно считался допустимым.

### Текущий план
1. Полная Forge 1.20.1 сборка на JDK 17 + Gradle 8.x и исправление реальных ошибок компиляции/API.
2. Dedicated-server тест self-join, возрастного согласия и синхронизации HUD.
3. End-to-end тесты трёх режимов, AI pending, дедлайна, результатов и прогрессии.
4. Выбор и интеграция совместимого voice API для рэп-режима.

**Не делать:** GUI приглашения/подтверждения и подтверждение со стороны инициатора. Инициатор запускает батл сразу; другие игроки сами присоединяются ПКМ по любому участнику в течение первых 10 секунд. Возрастное согласие — только личное решение присоединяющегося при более низкой категории.


## Checkpoint 20 — очистка сессии при исчезновении моба (03.12.2026)

### Что реализовано
- Добавлен безопасный снимок активных сессий в `BattleSessionRegistry` и `BattleCoordinator`.
- Серверный tick watcher проверяет наличие связанного моба по UUID во всех загруженных измерениях. Смерть или выгрузка моба прекращает батл через штатную отмену, скрывает HUD и освобождает игроков/моба в реестре.
- GUI приглашения и подтверждение инициатором по-прежнему отсутствуют; поздний вход остаётся самостоятельным ПКМ по любому участнику в течение ticks 0–199.

### Проверки
- Изолированная компиляция `BattleSessionRegistry` и `RegistryLifecycleSmoke` — PASS.
- Полная ForgeGradle-сборка, JUnit и Minecraft runtime не запускались. API-интеграция `ServerLevel.getEntity(UUID)` требует подтверждения сборкой Forge 1.20.1.
- Выгрузка чанка трактуется как завершение батла, а не как пауза с сохранением сессии.

### Следующий этап
- Настроить полноценную сборку Java 17 + Gradle 8.x + ForgeGradle 6.
- Исправить ошибки компиляции и провести dedicated-server lifecycle test.
- Затем проверить end-to-end режимы, AI, результаты и прогрессию; голосовую часть подключать отдельным этапом.

## Checkpoint 21 — регрессионные тесты освобождения ресурсов (03.12.2026)
- Добавлены тесты на полный release при явной отмене: session index, mob index, host и guest player indexes должны очищаться.
- Добавлен тест на выход последнего участника: отменённая сессия и резерв моба должны быть удалены.
- Тесты пока не запускались: нет Gradle/Wrapper, JUnit runtime и Forge dependency cache; установлен только JDK 21.
- Следующий этап остаётся прежним: обеспечить JDK 17 + Gradle 8.x + ForgeGradle 6, выполнить реальную сборку и исправить найденные ошибки API.


## Checkpoint 22 — добровольный выход
- Игрок может добровольно покинуть батл клавишей BACKSPACE (переназначаемая в настройках управления); подсказка видна в HUD.
- Выход отправляется серверу через `LeaveBattleC2S`; сервер проверяет членство игрока в конкретной сессии.
- Участник удаляется индивидуально. Оставшиеся продолжают батл; последний выходящий приводит к очистке сессии и резерва моба.
- Создатель батла не исключение: он тоже может выйти; оставшиеся игроки продолжают текущую сессию.


## Checkpoint 23 — выход непосредственно из экранов ответа (03.12.2026)
- В экранах режима 1/2 и режима 3 добавлена кнопка «ВЫЙТИ ИЗ БАТЛА»: отправляет серверный `LeaveBattleC2S` с UUID текущей сессии и закрывает GUI. Подтверждение не требуется.
- BACKSPACE остаётся быстрым переназначаемым способом выхода, когда игровые GUI закрыты.
- Добавлен регрессионный тест: участник может выйти во время pending AI-оценки; его ответ и pending-состояние очищаются, другие участники и резерв моба сохраняются.
- Проверка исходников выполнена; JUnit/Forge build не запускались (нет Gradle/Wrapper и JDK 17 toolchain).

## Checkpoint 24 progress update
- Creator may voluntarily leave during pending rap judging without cancelling the session for remaining players; participant answer/evaluation state is removed with the participant.
- A non-member cannot remove another player's membership by calling the coordinator leave path.
- Leave packet remains server-authoritative: sender UUID is sourced from `ServerPlayer`, and session ownership is checked server-side.
- Build status remains unchanged: pure Java core compiles under JDK 21; full ForgeGradle/JUnit/runtime verification awaits Java 17 + Gradle 8.x + Forge dependencies.


## Checkpoint 25 — repeatable core smoke checks (2026-12-03)
- Added `tools/StandaloneLifecycleSmoke.java` and `tools/run-core-smoke.sh`.
- The harness verifies creator voluntary leave during pending rap AI judging, that the remaining participant and mob reservation remain intact, cleanup after the final participant leaves, and the exact late-join boundary (tick 199 accepted / tick 200 rejected).
- Verification: smoke harness PASS using local JDK 21.
- Not verified: full ForgeGradle build, JUnit suite, Minecraft GUI, or multiplayer runtime. Current environment lacks Gradle/Wrapper, JDK 17, and ForgeGradle cache.


## Checkpoint 26 — единая командная оценка и статистика по режимам (03.12.2026)

### Зафиксированные правила оценки
- Режим 1 (заполнение пропусков): результат показывается в градусах термометра `−60°…+30°`. Нормализованный серверный балл `0…100` переводится формулой `−60 + round(score × 0.9)`. Для нескольких строк/показателей одинакового веса используется среднее арифметическое с округлением до целого градуса; значения ограничиваются шкалой `−60…+30`.
- Режим 2 (скоростная перепечатка): результат показывается обычными баллами `0…100`, без градусов.
- В текущем совместном режиме против моба все участники имеют равный вес. Командный балл — среднее арифметическое личных баллов; затем он сравнивается с баллом моба. Команда побеждает только если среднее строго выше результата моба; равенство — ничья.
- Итог объявляется сразу после того, как каждый оставшийся участник отправил ответ и завершились все относящиеся к нему AI-оценки. Если один участник вышел, ожидание продолжается для оставшихся; если ушли все, сессия очищается. Истечение таймера само по себе больше не публикует неполный результат.
- При подтверждённой командной победе победа против моба записывается каждому участнику, который остался в сессии и допущен к результату. Существующая индивидуальная прогрессия по типу моба по-прежнему применяет правило минимального прогресса группы.

### Статистика
- Добавлены отдельные постоянные счётчики побеждённых мобов по каждому режиму на каждого игрока: `SENTENCE_COMPLETION`, `SPEED_TYPING`, `RAP_BATTLE`.
- Счётчик увеличивается только после серверной финализации победы команды; поражение, ничья, отмена и добровольный выход без победы не увеличивают его.
- Счётчики сохраняются в `SavedData` под ключом `mode_mob_defeats`; старые сохранения без этого ключа продолжают загружаться с нулевыми счётчиками.
- В итоговом сообщении отображаются личный результат, командный результат, результат моба и количество побед в текущем режиме.
- HUD режима 2 показывает «БАЛЛЫ» и шкалу 0–100; режимы 1 и 3 используют термометр градусов.

### Что реализовано
- `BattleScoring` получил единые функции среднего балла, преобразования балла в градусы и среднего градусного результата с ограничением диапазона.
- `BattleCoordinator` рассчитывает командный средний балл вместо правила «достаточно одного игрока, набравшего больше моба» и блокирует финализацию, пока все оставшиеся игроки не завершат ввод и AI-судейство.
- `ProgressionStore` и `ProgressionSavedData` хранят независимые счётчики побед по режимам.
- Результаты режима 2 выводятся в баллах, а режимов 1/3 — в градусах.
- Smoke harness расширен тестами формул, независимости счётчиков и ожидания завершения обоих оставшихся участников/AI-судьи.

### Проверки
- `bash tools/run-core-smoke.sh` — PASS на JDK 21 (3 группы сценариев: lifecycle/ожидание всех участников, точное окно позднего входа, формулы и отдельные счётчики).
- Добавлены JUnit-регрессии для среднего командного результата, шкалы градусов, отдельных счётчиков, отображения баллов режима 2 и ожидания завершения всех игроков/AI; Gradle/JUnit не запускались.
- Полная ForgeGradle-сборка, загрузка/сохранение NBT в настоящем Minecraft, экран результатов и мультиплеер пока не проверены.
- PvP (игрок против игрока со случайной общей сложностью) пока не реализован: текущий `BattleCoordinator` всё ещё завершает совместный бой против моба. Это отдельная следующая задача, не часть этого checkpoint.

### Следующий этап
1. Реализовать явный тип сессии: совместный бой против моба или PvP между двумя игроками.
2. Для PvP случайно выбирать одну сложность на всю пару и сравнивать личные результаты, не используя моба как противника.
3. Проверить все три режима, AI pending и парное ожидание обоих участников до публикации общего результата.
4. Подготовить Java 17 + Gradle 8.x + ForgeGradle 6 среду и выполнить полную сборку.

## Checkpoint 27 — базовые PvP-правила и план анимаций (03.12.2026)
- Добавлен чистый класс `PvpMatchRules`: одна случайно выбранная сложность на матч (вызывается один раз сервером), сравнение двух личных нормализованных результатов 0..100, ничья при равенстве, проверка разных UUID. Mob score не участвует.
- Smoke harness расширен: выбор допустимой сложности, победитель, ничья, clamp баллов, запрет одинакового UUID.
- `bash tools/run-core-smoke.sh` — PASS на JDK 21 (4 группы сценариев).
- PvP пока не является подключённым игровым потоком: matchmaking, общий экземпляр задания, сетевые сообщения, GUI, ожидание обоих игроков и постоянный PvP-счётчик остаются следующими задачами.
- Запланированы танцевальные анимации: серверная синхронизация состояния, клиентские позы/keyframes для игрока и моба, профили движений для разных мобов, возврат в idle/отмена при выходе или завершении батла. Код анимаций ещё не добавлен.
- ForgeGradle/JUnit/Minecraft runtime по-прежнему не проверены.

## Checkpoint 28 — PvP-сессия с общим заданием (03.12.2026)
- Добавлен `PvpMatchSession`, отдельная модель PvP-раунда для ровно двух разных игроков.
- Сессия фиксирует один режим, одну сложность и одно задание, созданное единожды для обоих соперников. Общая сложность может быть выбрана сервером через `PvpMatchRules.rollSharedDifficulty`.
- Ответы и результаты каждого игрока хранятся отдельно. Оценка принимается только после ответа; повторные ответы/оценки запрещены.
- Результат матча появляется только после получения обеих оценок. Сравниваются только два PvP-балла; моб не участвует. Равные результаты дают ничью.
- Отмена незавершённого матча очищает ответы и оценки и не создаёт победу.
- `bash tools/run-core-smoke.sh` — PASS на JDK 21 (`StandaloneLifecycleSmoke: PASS (5 scenarios)`).
- Ограничение: модель ещё не подключена к matchmaking, сетевым пакетам, AI, GUI/HUD и постоянной PvP-статистике. Полная ForgeGradle-сборка и Minecraft runtime не проверялись.
- Следующий этап: серверное объединение двух игроков в PvP-пару, packet flow и AI-оценка, отдельный PvP-счётчик; после этого — синхронизированные анимации.


## Checkpoint 30 — команды статистики игрока (04.12.2026)

### Что реализовано
- Добавлена команда `/mobbattle stats`, которая выводит общий блок статистики: PvP-победы и отдельные счётчики побед над мобами для заполнения пропусков, скоростной перепечатки и рэп-батла.
- Добавлена команда `/mobbattle pvp stats`, показывающая только число PvP-побед.
- Обе команды читают данные из существующего `ProgressionSavedData` в Overworld; отдельный кэш статистики или клиентские значения не создаются.
- Версия сетевого протокола не менялась: новые пакеты не нужны.

### Проверки
- `bash tools/run-core-smoke.sh` — PASS (`StandaloneLifecycleSmoke: PASS (6 scenarios)`).
- Исходник команд просмотрен после регистрации вложенных Brigadier-путей.
- Полная ForgeGradle-сборка, запуск команд в Minecraft, JUnit и реальный NBT round-trip не запускались: в среде нет Gradle/Wrapper и ForgeGradle dependency cache, доступен JDK 21 вместо целевого JDK 17.

### Следующий этап
1. Подготовить Java 17 + Gradle 8.x + ForgeGradle 6 и добиться реальной сборки Forge 1.20.1.
2. Проверить PvP между двумя клиентами и команды статистики на dedicated-сервере; отдельно проверить сохранение побед после перезапуска мира.
3. После стабилизации PvP перейти к синхронизированным танцевальным состояниям и клиентским анимациям игрока/моба.


## Checkpoint 31 — PvP GUI и запрет добровольного выхода (04.12.2026)

### Изменение пользовательского сценария
- PvP больше не запускается через чат-команды. Экран выбора режима открывается отдельной клавишей `P` (переназначается в настройках управления).
- В экране доступны три режима: составление предложения, скоростная перепечатка, рэп-батл. Выбор режима сразу ставит игрока в соответствующую серверную очередь.
- Отмена поиска выполняется отдельной клавишей `BACKSPACE`, не связанной с клавишей открытия меню.
- После начала PvP добровольно покинуть матч нельзя. Клавиша `K` и старый пакет выхода не могут отменить PvP; сервер отклоняет такой запрос.
- Отключение от сервера во время активного матча считается техническим forfeiture/поражением: отключившемуся присваивается 0, оставшемуся игроку 100, после чего матч завершается обычным экраном результата и победа записывается в постоянную статистику. Отключение во время поиска просто удаляет игрока из очереди.
- Ничья в матче невозможна: при равных баллах побеждает тот, чей ответ сервер зарегистрировал раньше. Если ответы зарегистрированы в одном игровом тике, применяется стабильный tie-break по первому слоту пары.
- Старые команды PvP и статистики удалены вместе с регистрацией `PvpCommands`; просмотр статистики через чат-команды больше не предусмотрен.

### Техническая реализация
- Добавлен `PvpModeScreen`, четыре переназначаемые клавиши (ответ, выход из mob-батла, меню PvP, отмена поиска) и два C2S-пакета для постановки в очередь/отмены. Новые packet IDs добавлены в конец списка, протокол остаётся `6`.
- Идентификатор игрока берётся только из authenticated `ServerPlayer` packet sender. Название режима валидируется через `BattleMode.valueOf`, затем сервер повторно проверяет доступность режима и возрастную категорию.
- `PvpMatchSession.forfeit` завершает матч через обычный `PvpMatchRules.resolve`; callback AI после завершения не может изменить результат, поскольку сессия удаляется из matchmaker.

### Проверки и ограничения
- `bash tools/run-core-smoke.sh` — PASS (`StandaloneLifecycleSmoke: PASS (6 scenarios)`) на JDK 21. Добавлен тест: отключившийся игрок проигрывает, оставшийся выигрывает.
- Полная ForgeGradle-компиляция, запуск GUI и двух клиентов остаются непроверенными.


## Checkpoint 32 — блокировка агрессии посторонних мобов во время батла (04.12.2026)

### Правило поведения
- Пока игрок участвует в активном батле против моба, остальные враждебные мобы не должны выбирать его целью и преследовать его. Это предотвращает наложение нескольких вызовов и зацикливание агрессии во время одного батла.
- Моб, который вызвал текущий батл, остаётся исключением: он сохраняет связь с собственной сессией и может продолжать подходить к участникам. Обычный урон от мобов игрокам по-прежнему блокируется существующей защитой.
- Правило применяется ко всем принятым участникам совместного батла, в том числе к игрокам, присоединившимся в первые 10 секунд.
- Игрок с ожидающим возрастным согласием не считается активным участником и получает защиту только после принятия согласия.
- Игроки вне активного батла не затрагиваются этой новой защитой от выбора цели.

### Изменения в коде
- В `BattleSessionRegistry` добавлены `activeBattleByPlayer` и `shouldSuppressMobAggro`; они проверяют активное состояние сессии и принятое возрастное согласие.
- `BattleCoordinator` предоставляет эти проверки серверным обработчикам.
- `CombatProtectionEvents` теперь блокирует смену цели только тогда, когда моб не является мобом текущего батла данного игрока.
- `MobChallengeManager` проверяет текущую цель каждого враждебного моба на каждом серверном тике и снимает цель, если это участник другого активного батла. Это также очищает цели, назначенные до начала батла. Сам моб-вызвавший исключён.
- Прежняя отмена обычного урона мобов игрокам сохранена.

### Проверки
- `bash tools/run-core-smoke.sh` — PASS: `StandaloneLifecycleSmoke: PASS (7 scenarios)` на JDK 21.
- Добавлены сценарии для хоста, принятого позднего участника, постороннего игрока, моба-вызвавшего батл, постороннего враждебного моба и участника, ожидающего возрастного согласия.
- Полная ForgeGradle-сборка и тест в Minecraft не выполнены: отсутствуют Gradle/Wrapper и кэш ForgeGradle; доступен JDK 21, тогда как проект нацелен на Java 17.

### Следующий этап — исправление PvP-потока по уточнению пользователя
- Удалить ошибочную очередь matchmaking, экран выбора режима PvP, клавишу поиска и клавишу отмены поиска.
- Начинать PvP непосредственно при ударе одного игрока по другому; не открывать поиск соперника.
- Сохранить запрет добровольного выхода из уже начавшегося батла.
- Применить защиту от посторонних враждебных мобов и к участникам такого PvP.
- Совместный батл против моба остаётся доступен для самостоятельного присоединения другого игрока ПКМ по участнику в течение первых 10 секунд; подтверждение инициатора не требуется.


## Checkpoint 33 — PvP начинается ударом игрока по игроку (04.12.2026)

### Итоговое пользовательское правило
- Никакого поиска соперников, очереди, отдельного экрана выбора PvP-режима и клавиши отмены поиска нет.
- PvP запускается непосредственно в мире: один игрок ударяет другого игрока.
- Для совместного батла против моба сохраняется отдельное правило: другой игрок может присоединиться ПКМ по любому участнику в течение первых 10 секунд; подтверждение инициатора не требуется.
- После начала PvP добровольный выход невозможен. Отключение от сервера остаётся техническим поражением отключившегося игрока.

### Реализация
- Добавлен `PlayerDuelEvents` на Forge `AttackEntityEvent`: сервер перехватывает удар `ServerPlayer` по `ServerPlayer`, отменяет обычный урон и создаёт PvP-сессию ровно для атакующего и цели.
- Удар по мирному (не враждебному) мобу запускает обычный батл с этим мобом; урон от самого жеста вызова отменяется. Враждебные мобы продолжают вызывать батл при подходе/попадании игрока в настроенный радиус.
- Используется сохранённый предпочтительный режим атакующего; если он отключён настройкой сервера, выбирается первый доступный режим. Сложность случайно выбирается сервером один раз, общее задание создаётся один раз для обоих игроков.
- `PvpMatchmaker` заменён на `PvpMatchRegistry`: хранит только активные прямые дуэли, не содержит очереди, FIFO, ожидающих игроков или отмены поиска.
- Удалены `PvpModeScreen`, клавиши P и BACKSPACE поиска, а также C2S-пакеты постановки в очередь и отмены очереди.
- Проверки занятости, обработка ответов, завершение матча и техническое поражение при отключении используют реестр прямых дуэлей.
- Защита от агрессии мобов расширена: во время PvP ни один моб не может выбрать дуэлянтов целью; участники кооперативного батла защищены от посторонних мобов, а моб-вызвавший батл остаётся исключением.
- Добровольный выход из PvP запрещён. Клавиша K и кнопки выхода в окнах ввода доступны только для обычного батла против моба.
- Сетевой протокол повышен до 7 из-за удаления регистрации двух queue-пакетов и изменения порядка packet IDs.

### Проверки и ограничения
- `bash tools/run-core-smoke.sh` — PASS: `StandaloneLifecycleSmoke: PASS (7 scenarios)` на JDK 21.
- Проверены: точная пара атакующий/цель, общий режим, резервирование обоих игроков, отказ третьему игроку, освобождение при техническом поражении и запрет дуэли с самим собой.
- Поиск по основным исходникам не обнаруживает старого экрана, клавиш поиска, queue API или queue/cancel пакетов.
- Полная ForgeGradle-сборка и тест двух клиентов не запускались: нет Gradle/Wrapper и кэша ForgeGradle; проект ориентирован на Java 17, доступен JDK 21.

### Следующий этап
- Собрать проект настоящим ForgeGradle для Minecraft 1.20.1 и устранить ошибки API/компиляции.
- Проверить на двух клиентах: удар игрока, выбор режима, общий prompt, отправку ответов, AI-судейство, результаты, отключение проигравшего и защиту от мобов.
- Отдельно проверить совместный батл против моба и окно самостоятельного присоединения 10 секунд.


## Checkpoint 34 — границы боевой защиты и прямого PvP (04.12.2026)

### Исправленные правила
- Уточнено исходное ТЗ: обычный mob damage остаётся глобально отменённым, так как мобы вызывают игроков на батл вместо обычной боевой атаки. Это не ограничивается активными сессиями.
- Удар одного игрока по другому заменяется PvP-матчем и отменяет ванильный урон только после успешного создания дуэли.
- Если атакующий или цель уже участвуют в батле, удар блокируется, чтобы не прерывать текущую сессию и не наносить обычный урон участнику.
- Если PvP-матч не может быть создан из-за отключённых режимов, обычный урон игроку не отменяется.

### Код и проверки
- Добавлен `BattleCombatRules` — чистые правила отмены mob damage и player hit, используемые Forge event handlers и автономными тестами.
- `CombatProtectionEvents` сохраняет глобальную отмену mob damage, предусмотренную базовым ТЗ; checkpoint 32 продолжает отдельно снимать агрессию посторонних мобов с участников активного батла.
- `PlayerDuelEvents` не отменяет удар в случаях, когда PvP-матч не создан; активный батл остаётся защищённым от вмешательства второго удара.
- `PVP_MATCHMAKERS` переименован в `PVP_MATCH_REGISTRIES`; тест прямой регистрации дуэли переименован и больше не описывается как matchmaking.
- Протокол остаётся 7: сетевые пакеты и их порядок не менялись.
- `bash tools/run-core-smoke.sh` — PASS (`StandaloneLifecycleSmoke: PASS (8 scenarios)`) на JDK 21. Добавлены JUnit-регрессии, но они не запускались.
- Попытка загрузить Gradle distribution не удалась из-за отсутствия DNS/сетевого доступа. В среде только JDK 21; Gradle executable, wrapper, JDK 17 и ForgeGradle cache отсутствуют. Полная Forge-сборка и тестирование двух клиентов не выполнены.

### Следующие шаги
1. Выполнить Forge 1.20.1 build на Java 17 + Gradle 8.x + ForgeGradle 6 и исправить ошибки компиляции/API.
2. Провести двухклиентный тест всех трёх PvP-режимов, дедлайна, AI, disconnect-forfeit, результатов и защиты от мобов.
3. Повторно проверить mob challenge и самостоятельное присоединение ПКМ в течение 200 тиков, включая возрастное согласие.
4. После стабилизации боевой механики перейти к сетевой синхронизации танцевальных анимаций игроков и мобов.


## Checkpoint 35 — персональные настройки без команд и поиска (04.12.2026)
- Добавлен экран настроек, открываемый клавишей `O` (переназначается в управлении Minecraft). Он не запускает поиск и не создаёт PvP-сессию.
- Игрок выбирает предпочитаемый режим из трёх режимов и возрастную категорию `6+ / 12+ / 16+ / 18+`.
- Предпочитаемый режим применяется к следующему вызову моба или прямому PvP-вызову. Если выбранный режим отключён сервером, работает прежний fallback на доступный режим.
- Возрастная категория сохраняется в player persistent NBT и остаётся источником возрастной логики для хоста/оценивания; позднее присоединение по-прежнему требует отдельного согласия, если категория присоединяющегося ниже категории хоста.
- Новые запрос/ответ/обновление настроек используют серверную валидацию; менять настройки во время активного батла нельзя. Клиент не может записать произвольные значения без проверки enum на сервере.
- Клавиша `O` запрашивает актуальные настройки с сервера; экран строится по серверному ответу. Сохранение подтверждается сервером.
- Новые сетевые пакеты добавлены после существующих; протокол повышен с 7 до 8.
- `bash tools/run-core-smoke.sh` — PASS (8 сценариев). Проверка сетевого wiring и JSON локализации — PASS. ForgeGradle build и in-game GUI пока не проверены из-за отсутствия Gradle/ForgeGradle/JDK 17 в среде.


## Checkpoint 36 — исправления тестовых регрессий (2026-12-05)
- `BattleCoordinator` получает длительность боя через безопасный accessor конфигурации: до загрузки Forge SERVER config используется default 90 s, после загрузки — фактическое серверное значение.
- Термометр режима заполнения пропусков до AI-оценки показывает нижнюю отметку `-60`; скоростная перепечатка остаётся в баллах.
- Изолированный core smoke: 8/8 сценариев PASS. Полный Gradle/JUnit и ForgeGradle build не выполнены в этой среде (нет Gradle/Wrapper); не считать их пройденными.


## Build environment bootstrap (2026-12-05)
- Gradle version is pinned to 8.8 because this ForgeGradle 6 project should not use Gradle 9.x.
- The checked-in bootstrap scripts download the official Gradle 8.8 Wrapper JAR only when absent and verify its SHA-256. The Wrapper then downloads the Gradle 8.8 binary distribution with SHA-256 verification.
- Foojay toolchain resolver is enabled; project compilation requests Java 17 and toolchain auto-download is enabled. IntelliJ's Gradle JVM is the launcher JVM and can be its bundled JetBrains Runtime; the compiler toolchain is provisioned separately.
- `IDEA_SETUP.md` documents import and first-run steps. Actual Windows/IDEA sync and build remain to be verified by the user.


## Checkpoint 37 — исправление загрузки клиентских событий (2026-12-05)
- Исправлен crash при загрузке мода: `RegisterKeyMappingsEvent` обрабатывается на `MOD` bus, а `TickEvent.ClientTickEvent` — отдельным подписчиком на `FORGE` bus.
- Убрана ручная регистрация `BattleInputKey.class` на Forge bus, так как она смешивала два lifecycle/event контекста и не предотвращала ошибку автоматической регистрации на MOD bus.
- Версия Forge dependency в `build.gradle` приведена к целевой `1.20.1-47.4.22`.
- Core smoke: 8/8 PASS. Полный Gradle build после изменения не подтверждён: загрузка Gradle wrapper заблокирована DNS (`services.gradle.org` не разрешается). Внутриигровой запуск исправленного JAR ожидает проверки пользователем.


## Checkpoint 39 — резервирование API-ключей AI-судьи

### Реализовано в исходниках
- `MOBBATTLE_AI_API_KEYS`: несколько ключей одного OpenAI-compatible провайдера; разделители — `;` и перевод строки. Пустые и повторяющиеся ключи удаляются.
- Обратная совместимость с `MOBBATTLE_AI_API_KEY`.
- Начальный ключ циклически выбирается между запросами. При HTTP 401/403/408/429/5xx или сетевой ошибке выполняется переход к следующему ключу в списке. Каждый ключ проверяется максимум один раз за запрос.
- HTTP 400 и другие ошибки параметров запроса не запускают бессмысленные повторы. Если все ключи недоступны, оценка не подменяется фиктивной.
- Секреты читаются только серверным адаптером и не отправляются клиентам.

### Ограничения
- Ключи списка используют один endpoint и одну модель. Для реального failover у ключей должны быть независимые квоты/доступы; несколько ключей с общей исчерпанной квотой проекта не помогут.
- Полная ForgeGradle-компиляция, JUnit и интеграционный тест с реальными API-ключами не выполнены в этой среде: Gradle Wrapper не смог разрешить `services.gradle.org` (DNS).

### Проверки
- `bash tools/run-core-smoke.sh`: PASS, 9 сценариев.
- Добавлены JUnit-тесты разбора списка ключей, совместимости со старой переменной и классификации повторяемых HTTP-статусов; запуск JUnit ожидает локальной среды с Gradle.


## Checkpoint 40 — единая валидация рэп-ответов и обработка AI-ошибок
- Кооперативный и PvP рэп-батлы используют общий `RapAnswerValidator`: каждая ритм-позиция должна содержать хотя бы одну букву; количество позиций и лимиты длины сохранены.
- Перебор API-ключей запускается только при сетевом `IOException` или retryable HTTP-статусе. Некорректный JSON/структура успешного ответа и ошибка разбора текста модели больше не запускают перебор ключей.
- HTTP-статус проверяется напрямую, без анализа текста исключения. Удалён избыточный тернарный оператор в `BattleSession`.
- Core smoke: PASS (10 сценариев). JUnit/ForgeGradle не запускались: Gradle 8.8 wrapper не смог разрешить `services.gradle.org`. Подробности — `CHECKPOINT_40_REPORT.md`.

## Checkpoint 41 progress

- AI judge evaluation now rejects non-JSON, incomplete, incorrectly typed, and out-of-range evaluation payloads rather than silently defaulting missing fields to zero. Plain-text generation remains supported separately.
- Cooperative battle deadlines now mark missing answers as zero-score timeouts, reject late submissions, and wait for pending AI evaluations before finalization.
- Client-only HUD and nickname state is reset on logout.
- Added battle_token item model/texture and removed the duplicate JPG from packaged assets.
- Added JUnit Platform launcher and regression tests. Full Gradle/JUnit/Forge build is still unverified due DNS failure resolving `services.gradle.org`.
- Remaining: full UI localization, packet-level tests, NBT persistence tests, and staged decomposition of large network/runtime classes.

## Checkpoint 42 — localization and progression restore hardening

- Client screens and static HUD labels use translation keys shared by Russian and English language files.
- Progression counters load through bounded direct-restore methods; saved NBT schema is unchanged.
- Added store-level regression tests and a localization key parity/reference checker.
- Source-level network review found sender-bound session lookup and bounded packet strings; Forge-backed packet tests remain required.
- Core smoke: 11 scenarios PASS; localization: 74 keys match and 68 source references resolve. Network protocol is version 9 for language-neutral HUD status tokens.
- Gradle/JUnit/Forge compilation and real NBT round-trip remain unverified due DNS failure resolving `services.gradle.org`.

## Checkpoint 48 — network server services

The network facade was further reduced by extracting three server-side responsibilities:

- `BattleSessionAuthorization` resolves cooperative sessions only for the authenticated sender.
- `PlayerNicknameService` validates, de-duplicates among online players, and persists the nickname using the existing player NBT key.
- `PlayerSettingsService` enforces the active-battle restriction and persists the existing age/mode settings schema.

Packet IDs, registration order, directions, payload schemas, protocol version 9, nickname format, and player-settings NBT keys are unchanged. Static network-contract checks and the 11-scenario standalone smoke suite pass. Forge compilation was intentionally not attempted at the user's request; no live multiplayer test is claimed.


## Checkpoint 57 — расширение персональных рэп-паков до 16 мобов

### Что реализовано
- Добавлены десять новых профилей: зомби, утопленник, кадавр, зимогор, иссушитель-скелет, фантом, паук, пещерный паук, эндермен и шалкер.
- Для каждого нового моба написаны две версии на каждом из пяти уровней; библиотека теперь содержит 160 полных куплетов для 16 мобов.
- Уровни 1–2 сохраняют запинки; на уровнях 3–5 увеличиваются длина, образность и плотность рифм. Регистрация проверяет, что минимум половина пар строк проходит нормализованное сравнение последних двух букв; это ограниченная техническая проверка, не анализ фонетики.
- Остальные 63 ванильных профиля сохраняют тематические шаблоны; их нельзя считать полностью авторскими рэп-паками.

### Проверки
- `OfflineFallbackSmoke` проверяет наличие всех 16 профилей, два варианта на каждом уровне, структурные ограничения и доступность обоих вариантов.
- `bash tools/run-core-smoke.sh`: PASS (13 lifecycle сценариев; 79 профилей × 5 уровней; 16 авторских профилей × 5 уровней × 2 куплета; localization/network/runtime/audit/dialogue checks).
- `python3 -m py_compile tools/*.py` и `bash -n tools/*.sh`: PASS.
- Forge-компиляция, JUnit, AI-провайдер и игровой сервер/клиенты не тестировались.

### Следующий этап
- Продолжить авторские рэп-паки ещё для десяти ванильных мобов, в первую очередь для существ Незера, разбойников, водных мобов и големов.
- После расширения библиотеки отдельно пройтись по качеству текста и рифм вручную; двухбуквенная проверка остаётся только технической регрессией.

## Checkpoint 56 — персональные рэп-куплеты ключевых мобов
- Добавлены два разных полностью написанных куплета для каждого из пяти уровней у Вардена, Крипера, Скелета, Ведьмы, Визера и Эндер-дракона (60 уникальных вариантов).
- Тематика и образы связаны с механиками конкретного моба: звуковая охота/скалк, фитиль/взрыв, лук/стрелы, зелья/котёл, три головы/иссушение, Край/кристаллы/крылья.
- На уровнях 1–2 оставлены намеренные запинки; на уровнях 3–5 — устойчивые рифмующиеся пары и более сложные образы. Количество строк соответствует сложности: 2/3/4/6/8.
- Остальные 73 ванильных профиля по-прежнему используют общие ритмические шаблоны с индивидуальными названием, темой и приёмом; отдельные полные куплеты для них остаются дальнейшей работой. Мобы сторонних модов используют архетипический fallback.
- Регистрация всех авторских вариантов проверяет формат, длину, запинки и парное совпадение нормализованных последних двух букв; дубли вариантов отклоняются.
- Core smoke: 13 lifecycle сценариев; 79 профилей x 5 уровней; шесть индивидуальных профилей x 5 уровней x 2 куплета; локализация, сетевые/ runtime / audit / dialogue source-contract checks — PASS. Forge/JUnit/игровые тесты не запускались.

## Checkpoint 51 — AI-сервис обычных батлов
- В `BattleChallengeAiService` вынесены AI-оценка режима предложений, AI-оценка рэп-режима и генерация текста моба для рэп-батла.
- Callback продолжает выполняться через `server.execute(...)`; перед изменением состояния проверяются идентичность текущей сессии, состояние `ACTIVE` и участие игрока.
- Используется общий `AiJudge`, поэтому failover API-ключей остаётся общим для PvP и батлов с мобами.
- Генерация `SentenceTask` остаётся локальной и не менялась. Сетевой протокол, NBT и формулы оценивания не менялись намеренно.
- Forge-компиляция не запускалась. См. `CHECKPOINT_51_REPORT.md`.


## Checkpoint 59 — локальные рэп-куплеты для всех ванильных мобов

- Библиотека охватывает все 79 зарегистрированных профилей ванильных мобов Minecraft 1.20.1. Для каждого профиля и каждого из пяти уровней доступны два полных варианта: 790 вариантов всего.
- 26 ключевых мобов сохраняют 260 индивидуально написанных куплетов. Для остальных 53 мобов добавлены отдельные словари рифм и профильная сборка двух вариантов на каждом уровне (530 вариантов). Это расширение покрытия, но не заявление о полной литературной редактуре всех 530 строк.
- Уровни сохраняют структуру 2/3/4/6/8 строк; уровни 1–2 содержат запинки, уровни 3–5 используют уверенную подачу и парные окончания.
- `OfflineFallbackSmoke` расширен до проверки наличия и выбора двух вариантов для каждого из 79 мобов на каждом уровне. Source-contract также требует полного покрытия.
- По решению пользователя этап разделён: сначала закончить написание/редактуру всех мобов; после этого выполнить общую проверку рифм и структуры; затем отдельно спроектировать и реализовать окончательную локальную оценку рэпа без AI.
- **Проверки в checkpoint 59 не запускались намеренно.** Не запускались smoke, Python syntax checks, JUnit, Forge build или игровой тест. Существующий `OfflineBattleJudge` не изменялся и не считается окончательной системой оценки.


## Checkpoint 60 — индивидуальные рэп-паки ещё для пяти мобов

- Allay, Axolotl, Bat, Bee и Bogged получили по два вручную написанных варианта на каждом из пяти уровней. Их записи теперь создаются напрямую, а не через общий `buildSeededVerse`.
- Число индивидуально написанных профилей выросло с 26 до 31 из 79; это 310 вариантов. Оставшиеся 48 профилей (480 вариантов) пока используют персональные рифмующиеся словари и профильную генерацию.
- Удалены seed-записи для пяти мобов, переведённых на индивидуальные пакеты; проверка количества seed-записей по оставшимся профилям должна оставаться согласованной.
- Сохранены 2/3/4/6/8 строк по уровням и намеренные запинки на уровнях 1–2.
- По просьбе пользователя проверки качества и компиляция не запускались: сначала нужно завершить индивидуальное написание для всех мобов, затем выполнить общую литературную/структурную проверку и только после неё заняться локальным судьёй без AI.


## Checkpoint 61 — индивидуальные рэп-паки ещё для десяти мобов

- Полностью индивидуальные тексты добавлены для Camel, Cat, Chicken, Cod, Cow, Dolphin, Donkey, Endermite, Fox и Frog: по два варианта на каждом из пяти уровней.
- Общее число профилей с индивидуальными куплетами выросло с 31 до 41 из 79 (410 вариантов); 38 профилей пока используют персональные seed-данные и шаблонную сборку (380 вариантов).
- Для этих десяти мобов удалены записи из таблицы `RhymeSeed`; они больше не проходят через `buildSeededVerse`.
- Проверка качества, smoke/JUnit, Python-проверки, Forge-компиляция и игровой запуск не выполнялись: этап написания текстов продолжается.


## Checkpoint 62 — индивидуальные рэп-паки ещё для двенадцати мобов

- Полностью индивидуальные тексты добавлены для Glow Squid, Goat, Horse, Illusioner, Llama, Magma Cube, Mooshroom, Mule, Ocelot, Panda, Parrot и Pig: по два варианта на каждом из пяти уровней.
- Общее число профилей с индивидуальными куплетами выросло с 41 до 53 из 79 (530 вариантов); 26 профилей пока используют персональные seed-данные и шаблонную сборку (260 вариантов).
- Для этих двенадцати мобов удалены записи из таблицы `RhymeSeed`; они больше не проходят через `buildSeededVerse`.
- Добавлен общий регистратор `addAuthoredMob`, который устанавливает пять пар вариантов по уровням и передаёт их существующей проверке количества строк и длины. Это структурная регистрация, а не литературная оценка рифм.
- Проверка качества, smoke/JUnit, Python-проверки, Forge-компиляция и игровой запуск не выполнялись: этап написания текстов продолжается.


## Checkpoint 63 — ten additional individually authored rap packs

- Added two separately written variants for each of five difficulty levels for Piglin Brute, Pillager, Polar Bear, Pufferfish, Rabbit, Salmon, Sheep, Silverfish, Skeleton Horse and Slime (100 verses).
- The packs use mob-specific themes: bastion guards and axes, crossbows and patrols, arctic territory, defensive spines, evasive leaps, upstream migration, wool and flock, stone-dwelling swarms, storm-born skeletal mounts, and splitting slime bodies.
- Added a small source helper that maps each individually authored low-tier stanza and full high-tier verse into the five configured line-count tiers. The high-tier verse pairs are written per mob; no shared profile-template generator is used for these ten.
- Removed these ten mobs from the remaining rhyme-seed table. The remaining seed count now corresponds to the 16 profiles not yet individually authored.
- No Forge compilation, JUnit, smoke suite, or in-game checks were run. The existing OfflineBattleJudge remains provisional and unchanged.


## Checkpoint 64 — fifteen additional individually authored rap packs

- Added individually authored two-variant rap packs across all five difficulty levels for Sniffer, Snow Golem, Squid, Strider, Tadpole, Trader Llama, Tropical Fish, Turtle, Vex, Villager, Wandering Trader, Wolf, Zoglin, Zombie Horse and Zombie Villager.
- Removed these fifteen mobs from the remaining `RhymeSeed` table. Zombified Piglin is now the sole profile still using seed-based verse assembly.
- Individual-authored coverage is now 78 of 79 profiles (780 of 790 variants); one profile (10 variants) remains before the writing pass is complete.
- No compilation, smoke tests, JUnit, Python project checks or in-game tests were run. The user-requested order remains: finish all texts, then review rhyme/meter/grammar, then implement the final local judge without AI.


## Checkpoint 65 — все 79 ванильных мобов получили индивидуальные рэп-паки

- Завершён последний профиль `zombified_piglin`: два варианта на каждом из пяти уровней. В итоге зарегистрировано 79 профилей × 5 уровней × 2 варианта = **790 куплетов**; у зарегистрированных ванильных профилей больше нет генерации из `RhymeSeed`/`buildSeededVerse`.
- При первом структурном прогоне исправлены пропущенные маркеры запинки, слабые парные окончания и отдельные низкоуровневые варианты в предыдущих партиях. Для 25 профилей из checkpoint 63–64 явно добавлены разные варианты уровней 1 и 2. Проверку не ослабляли.
- `bash tools/run-core-smoke.sh`: **PASS** — `StandaloneLifecycleSmoke` (13 сценариев), `OfflineFallbackSmoke` (79 профилей × 5 уровней, два выбираемых куплета на уровень), локализация (74 matching keys, 68 referenced keys), network source-contract (11 регистраций, 6 C2S и 5 S2C обработчиков), runtime source-contract, audit-fix source-contract и dialogue/offline-fallback contract.
- Эти проверки подтверждают структуру и интеграционные контракты, но не являются полной литературной экспертизой: совпадение последних двух букв не доказывает фонетическую рифму, ударение, размер или естественность. Отдельная проверка русских рифм, ритма, грамматики, смысла, панчлайнов и уникальности ещё требуется.
- Checkpoint 66 подключает `OfflineBattleJudge` как основной локальный судья рэп-ответов в mob/PvP. Это детерминированная текстовая эвристика, а не семантический или фонетический анализатор; литературная калибровка и полноценное тестирование в игре остаются дальнейшей работой.
- Forge build, JUnit и игровой тест не запускались.


## Checkpoint 66 — локальная оценка рэпа без AI в батлах и PvP

- `OfflineBattleJudge.evaluateRap` теперь является основным судьёй рэп-ответов, а не только fallback при ошибке AI. В `BattleChallengeAiService.evaluateRapAnswer` и `PvpBattleRuntimeService` удалены удалённые вызовы `aiJudge().evaluateRap`; оба режима синхронно считают оценку на сервере.
- Рубрика: 45% — парные окончания соседних ритм-позиций и попадание в ориентир рифмы; 20% — приблизительный слоговый баланс по числу гласных; 20% — уникальность слов и штраф за повторы/чрезмерно длинные токены; 15% — словесные переклички с куплетом соперника. Неверное число позиций жёстко ограничивает результат 20 баллами; повтор слова ограничивает результат 55, низкое разнообразие — 30/55.
- Добавлен `RapScoreBreakdown` для диагностики и тестов. Обратная связь показывает четыре компонента и явно говорит об ограничениях. Рифма всё ещё оценивается по совпадению последних двух букв — это приближение, не фонетический анализ. Система не понимает смысл, грамматику, панчлайны, ударения и реальный бит.
- Расширен `OfflineFallbackSmoke`: сравнение рифмующихся и случайных слов, ограничение повторов и неверного числа слотов, переклички с текстом соперника, различие ровного/неровного слогового баланса и трёхсловный вердикт. Добавлен source-contract, проверяющий отсутствие remote AI rap-scoring calls в двух runtime-путях.
- `bash tools/run-core-smoke.sh`: **PASS** — 13 lifecycle сценариев; 79 профилей × 5 уровней; локализация, network/runtime/audit/dialogue контракты и `Local rap judge source-contract` — PASS.
- Оценка рэпа теперь локальна, но генерация куплета моба всё ещё может использовать AI до ответа игрока; индивидуальный авторский куплет устанавливается первым и остаётся fallback. Режим предложений всё ещё может использовать AI с локальным fallback.
- Forge build, JUnit и игровой тест не запускались.


## Checkpoint 81 — five more handcrafted age-specific rap packs

- Added bogged, silverfish, endermite, magma_cube and piglin_brute: 4 age categories × 2 eight-line variants each (40 verses / 320 lines).
- Individually authored coverage is 30 / 79 mobs (240 verses / 1,920 lines); 49 remain.
- `bash tools/run-core-smoke.sh`: PASS. Forge compilation and in-game tests were not run. Automated validation does not establish phonetic rhyme or meter.
