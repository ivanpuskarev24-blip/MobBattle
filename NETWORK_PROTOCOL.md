# Mob Battle network protocol (protocol 9)

All requests and battle outcomes remain server-authoritative. The authenticated sender UUID is obtained from `NetworkEvent.Context.getSender()`; clients never provide another player's UUID or a score.

| Packet | Direction | Fields / validation |
|---|---|---|
| `AgeConsentC2S` | C2S | Session UUID and accepted flag. Sender must be the pending late-join participant in that session; the host never approves another player. |
| `AgeConsentPromptS2C` | S2C | Session UUID and host age label. Opens a consent-only prompt for the joining player; no invitation or host confirmation is involved. |
| `LeaveBattleC2S` | C2S | Session UUID. Sender must be a participant in that exact co-op mob session. PvP cannot be voluntarily abandoned; the client does not send this packet for PvP. |
| `SubmitAnswerC2S` | C2S | Session UUID and answer (max 512 chars). Sender must be an accepted co-op participant or one of the two players in the exact active PvP match. One non-empty, control-free answer only. Mode 1 validates gap words and ignores punctuation; mode 2 is scored using server task/time; mode 3 requires exactly the difficulty-specific one-word rhythm slots. |
| `SetNicknameC2S` | C2S | Nickname suffix (1–5 ASCII letters/digits/underscore); server validates format and online collisions. |
| `NicknameStatusS2C` | S2C | Whether nickname exists and the stored suffix. |
| `BattleHudStateS2C` | S2C | Active flag, session UUID, mode, opponent, difficulty, turn, personal thermometer, task/rap verse, up to four answer rows, evaluation status/feedback, remaining seconds and rap rhythm-slot count. |
| `BattleResultsS2C` | S2C | Final title and bounded leaderboard rows; values are generated from the server's `BattleOutcome`. |

Protocol version 7 removes the obsolete matchmaking queue/cancel packets and changes PvP initiation to a server-side player-hit event. Version 6 added the late-join age-consent prompt. Version 5 added rap rhythm-slot metadata to the HUD packet. Do not connect a client using an older protocol version.

## Rap battle flow
1. Server creates the session-specific `RapStructure` from difficulty (2/3/4/6/8 mob lines and 4/5/6/7/8 player rhythm slots).
2. At start, server installs a fallback verse and asynchronously asks the configured AI adapter to generate a replacement. A generated verse is accepted only if it contains the expected number of non-empty lines and no participant has submitted yet.
3. Client opens `RapBattleInputScreen` and sends the words from its rhythm slots through `SubmitAnswerC2S`.
4. Server validates participant/session/state, one-time submission, bounds and exact slot count. The client cannot send a score.
5. Server calls `AiJudge.evaluateRap` asynchronously. Only the server stores `RapEvaluation.coldness`; pending AI evaluation delays deadline finalization.
6. On success, the authoritative rap score feeds the same result/progression path as modes 1 and 2. On AI failure, no fabricated score is created.

## Important limitations
- The current rap input is text-only. Microphone capture, Plasmo Voice/Simple Voice Chat integration, speech-to-text and real audio timing analysis are not implemented.
- Rap AI evaluates text-based rhyme, punchlines, originality and inferred textual rhythm; it does not hear the player's delivery.
- AI generation/judging requires server-side `MOBBATTLE_AI_API_KEY`; the key is never sent to clients.
- The full Forge 1.20.1 build and multiplayer runtime have not yet been verified.


## Self-join flow (no invitation GUI)
1. Mob challenge selects the nearest eligible host and activates the session immediately.
2. For the first 200 Overworld server ticks, any player may right-click any current participant. Start, join and answer timestamps use the same Overworld game clock, regardless of the players' dimensions.
3. A player with a sufficient personal age category is added and receives the active HUD immediately. The initiating player is not asked to approve the join.
4. If the joining player's category is lower, only that player receives `AgeConsentPromptS2C`. Accepting sends `AgeConsentC2S(true)`; declining or closing the screen sends `AgeConsentC2S(false)`. The player cannot answer before accepting.
5. A late joiner's mode-2 typing clock starts at their join tick, or at their age-consent acceptance tick if consent was required.


## Direct PvP flow (checkpoint 33)
- There is no matchmaking queue, opponent search, mode-selection screen, or search-cancel key.
- When one `ServerPlayer` hits another, the server cancels vanilla player damage and creates a PvP minigame session for exactly those two players, provided neither is already in a mob battle or PvP duel.
- The attacker's saved preferred mode is used; if that mode is disabled, the server selects the first enabled mode. One shared random difficulty and one shared task are generated for both.
- The active-duel registry is not a matchmaking queue. It only reserves the two participants, routes answer packets, applies the no-voluntary-leave rule, and handles disconnect forfeits/results.
- Both participants are protected from every mob's target acquisition during the PvP duel. The same third-party-mob protection continues for accepted participants in co-op mob battles, while the challenged mob remains exempt.
- PvP disconnect remains a technical forfeit; the connected opponent receives the win. PvP cannot be abandoned through the leave key or packet.

## Player statistics commands (checkpoint 30)
- `/mobbattle stats` and `/mobbattle pvp stats` are server commands; they read the authoritative overworld `ProgressionSavedData` for the requesting player.
- They do not introduce packets, expose another player's UUID, or accept client-supplied counters. Protocol remains version 6.


## Player settings packets (protocol 8)
| Packet | Direction | Payload and validation |
|---|---|---|
| `RequestPlayerSettingsC2S` | C2S | Empty request; sender is resolved from authenticated connection. Server responds with that player's saved settings and opens the client settings screen. |
| `UpdatePlayerSettingsC2S` | C2S | Age-category enum name and preferred-mode enum name. Server validates both enum values, rejects changes during an active battle, and persists the settings in player persistent NBT. |
| `PlayerSettingsS2C` | S2C | Authoritative age category, preferred mode and open-screen flag. Appended after all previous packet registrations. |

Protocol version is now `8`. Existing packet IDs were not reordered; clients using protocol 7 or older are incompatible.


## Localization payload update (protocol 9)

- HUD turn and evaluation status strings are now language-neutral tokens (`TURN:n`, `PVP_EVALUATION`, `PVP_ONE_ON_ONE`, `AI_EVALUATING`, `RAP_EVALUATING`, `AI_ERROR`, `RAP_ERROR`, `AI_SCORE:n`, `RAP_SCORE:n`, `SCORE:n`, `WAITING_SCORE`, `WAITING_ANSWER`). The client maps them through the selected language file.
- The PvP participant row uses the `__WAITING__` marker for an unanswered opponent; the client renders a localized label.
- Packet layouts are unchanged, but protocol version is bumped to `9` so clients with older status-string semantics do not mix with this build.
