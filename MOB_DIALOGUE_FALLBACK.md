# Mob dialogue and offline judge fallback

## Purpose

Mob Battle must remain playable when the configured OpenAI-compatible provider is missing, rate-limited, offline or returns an invalid response. The bundled Russian dialogue library is local Java content and does not require network access, API keys or downloaded models.

## Dialogue coverage — checkpoint 65; scoring integration — checkpoint 66; sentence/typing improvements — checkpoint 125

`ru.mobbattle.dialogue.MobDialogueLibrary` содержит 79 зарегистрированных профилей ванильных мобов Minecraft 1.20.1. Для каждого профиля теперь зарегистрировано по два полных куплета на каждом из пяти уровней: **79 × 5 × 2 = 790 вариантов**.

Все **79 мобов** теперь имеют индивидуально написанные куплеты — 790 вариантов. Checkpoint 65 добавляет последний профиль, Zombified Piglin (10 вариантов); в реестре больше не осталось ванильных мобов, использующих `RhymeSeed`/`buildSeededVerse` для формирования рэп-текста. Это завершает покрытие авторскими текстами, но не означает, что все строки уже прошли литературную редактуру.

Структурная проверка `bash tools/run-core-smoke.sh` прошла: 13 lifecycle-сценариев, 79 × 5 уровней, два выбираемых варианта на каждом уровне, локализация и сетевые/runtime/audit/dialogue source-contract проверки. Forge/JUnit/игровые тесты не запускались. Smoke гарантирует формат и простое совпадение последних двух букв в парных окончаниях, но не фонетическую рифму и не качество русского текста.

Неизвестные и модифицированные entity ID по-прежнему не отклоняются: для них используются архетипы (дракон, нежить, членистоногое, слизь, конструкция, водное, огненное существо, зверь) или безопасный общий профиль. Сторонние мобы не входят в число 79 ванильных профилей и пока не имеют индивидуальных паков.

Библиотека предоставляет четыре этапа диалога: вступление, рэп-куплет, реакцию на ответ и заключительную реплику. Тексты fallback рассчитаны на возрастной режим 6+.

## Age-separated rap packs — checkpoint 68

The first ten mobs now use `AgeRapLibrary`, with separately worded 6+, 12+, 16+ and 18+ versions. Each age/mob pair has two selectable verse variants, with five difficulty line counts (2/3/4/6/8): 400 selections across the first ten mobs. The 18+ set includes strong profanity, drinking references, black humour and non-explicit sexual innuendo. The 6+ and 12+ content is kept separate from that adult wording. This first pass uses shared age-specific line frameworks populated with mob-specific vocabulary; bespoke line-by-line writing and a phonetic-rhyme audit remain outstanding.

The other 69 mobs have not yet received independent age-specific verse bodies; their current path still uses the generic age-tone fallback. This is an incremental batch, not completion of age separation for all vanilla mobs.

## Difficulty progression

| Level | Verse lines | Writing behavior |
|---|---:|---|
| 1 | 2 | Намеренные запинки, простая или несовершенная рифма |
| 2 | 3 | Больше попыток рифмовать, но остаются сбивки и простая подача |
| 3 | 4 | Уверенная подача и две парные рифмующиеся связки |
| 4 | 6 | Более плотные рифмы, образы и панчлайны |
| 5 | 8 | Самая длинная и уверенная подача, повторяющиеся рифмующиеся пары и более сложные образы |

Уровни 1–2 содержат заметные запинки; уровни 3–5 — без запинок. Текущая регистрационная валидация сравнивает последние две нормализованные буквы, но **это ещё не проверка качества рифмы**: она не учитывает ударение, фонетику, богатство рифмы, размер, естественность фразы или смысл. Поэтому все 790 вариантов нуждаются в отдельном литературном аудите.

## План проверки и локальной оценки

Покрытие текстами завершено: все 79 зарегистрированных ванильных профилей имеют два куплета на каждом из пяти уровней. После этого выполнена структурная проверка всех профилей и добавлен первый локальный судья рэп-ответов без AI в батлах с мобами и PvP.

Следующий этап — полноценная литературная редактура 790 вариантов: проверить настоящую фонетическую рифму и ударение, размер, грамматику, смысл, панчлайны, различимость мобов и рост сложности. По её результатам нужно откалибровать локальную оценку. Нынешний `OfflineBattleJudge` — уже подключённая рабочая эвристика, но не доказанно качественный литературный судья и не финальная калибровка.

## AI fallback behavior

For a mob rap battle, a mob-specific local verse is installed before the remote generation request starts. A valid remote verse may replace it only while the same session is active and no participant has submitted an answer. If the provider fails, the local verse remains and players are told that the mob is using its prepared text.

Sentence judging in mob battles and PvP is now always performed by `OfflineBattleJudge` locally; it does not wait for or depend on the remote provider. Rap answers in mob battles and PvP are also always scored locally; no remote AI scoring request is made. Mob-verse generation may still ask the provider for a fresh verse, but the mob-specific authored local verse is installed first and remains active if the remote generation fails or returns invalid formatting. Typing mode is also evaluated locally.

The offline judge is intentionally described as a **heuristic**:

- Rap (primary judge for mob battles and PvP): estimates adjacent paired word endings, rhyme-target alignment, approximate syllable balance, vocabulary diversity/repetition and simple stemmed callbacks to the opponent text. Repeating the same token does not count as a rhyme pair; low diversity and wrong slot counts cap the score. This is deterministic and does not call AI.
- Sentence: verifies the fixed template words and their order, exact one-token-per-gap structure, repeated adjacent words, obvious malformed repeated-letter tokens, lexical diversity and a small mob-specific vocabulary affinity. The mob-specific affinity is a bonus only; missing theme words never subtract points. Each mob also has a target score adjusted by difficulty and a small temperament modifier. Punctuation is ignored. Every difficulty level adds 12 points to the base mob target; boss-like and tactical mobs receive a higher target, while peaceful villagers/animals receive a lower one. The local judge does not have a full Russian morphology or spelling dictionary.
- It does not detect Russian stress, compare full phonetics, hear a beat, score vocal timing, understand grammar/semantics/punchlines or verify spelling against a dictionary. The displayed feedback reports template integrity, diversity, thematic matches, blank count and the current mob. These limitations are stated explicitly.

A local fallback score is preferable to a fake claim that AI judged the text. It is not expected to be identical to the remote judge's score.

## Regression coverage

A remote-generated mob verse is accepted only when it has exactly the required number of non-empty lines, each line has at least three words and is no longer than 110 characters, and the total text is no longer than 3000 characters. Invalid AI text leaves the pre-installed local verse untouched and players are informed.

`tools/OfflineFallbackSmoke.java` проверяет два варианта каждого уровня для всех 79 профилей, поведение локальной оценки (рифмы, повторения, число слотов, слоговый баланс и переклички) и локальный fallback. `bash tools/run-core-smoke.sh` проходит в checkpoint 66. Эти тесты подтверждают структуру и программные контракты, но не доказывают художественное качество текстов или корректность фонетической оценки.

Run:

```bash
bash tools/run-core-smoke.sh
```


## Sentence and typing mode improvements — checkpoint 125

- Mob-battle sentence templates now include the challenged mob in their fixed text, while preserving the exact 2/3/4/5/6 blank count for difficulty levels 1–5. PvP keeps neutral templates.
- `OfflineBattleJudge.evaluateSentence` is the primary deterministic server judge for mob battles and PvP. It checks template integrity, token count/order, adjacent repetition, obvious malformed tokens, lexical diversity and optional mob-theme matches. A thematic match can add a small bonus but never penalizes a player for choosing another valid idea.
- The mob's target score for sentence mode uses a difficulty ladder (28/40/52/64/76) plus a mob-archetype modifier: boss-like +10, tactical/intelligent hostile +6, ordinary hostile +3, peaceful/trading mobs −6, otherwise 0. The score is visible to participants at battle start. This is a designed challenge threshold, not an assertion that the mob literally understands language.
- Speed-typing has 20 unique prompts at every difficulty level (100 prompts total). Mob battles prefer relevant prompts when the library contains at least three for that mob; otherwise they use the full level pool.
- The judge remains heuristic: it cannot prove grammatical correctness, dictionary spelling or semantic quality. Forge/JUnit/in-game verification is still required.
