# Network protocol audit — checkpoint 42

This is a source-level review of `BattleNetwork.java`. It is not a packet codec integration test; Forge networking was not executable in the build environment.

## Confirmed protections

- The channel requires exact protocol version `9` on both client and server.
- Client-to-server registrations are explicitly `PLAY_TO_SERVER`; server-to-client registrations are `PLAY_TO_CLIENT`.
- Server handlers obtain identity from `NetworkEvent.Context#getSender()`. No packet accepts a client-supplied player UUID as the acting identity.
- Battle consent and cooperative leave resolve the session through the authenticated sender's UUID and compare the requested session UUID with that sender's current session.
- Answer submission first resolves the sender's cooperative session; otherwise it resolves the PvP match through `matchForPlayer(sender UUID)` and compares the match UUID.
- Nicknames are capped at five characters by the packet codec and validated against `[A-Za-z0-9_]{1,5}` on the server.
- Answer text is capped at 512 characters in the codec and checked again before dispatch.
- Age-category and preferred-mode strings are bounded in the codec and parsed as server-side enums before saving.
- HUD/result collections have bounded element counts and bounded string lengths during decoding. HUD turn and evaluation status use language-neutral tokens, with localization performed on the client.

## Remaining network work

- Add Forge-backed encode/decode round-trip tests for every packet, including truncated and oversized buffers.
- Add handler tests proving a player cannot act on another player's session UUID, including consent and leave requests.
- Add rate limiting for repeated settings requests and other low-cost request packets if abuse is observed.
- Verify protocol compatibility and disconnect behavior with an actual dedicated server and two clients.

No claim is made that the source-level review substitutes for these integration tests.


## Checkpoint 43 — automated source-contract guardrails

`tools/check-network-contract.py` now runs as part of the dependency-free smoke command. It guards the current 11 packet registrations, exact protocol version 9, all six C2S registrations, main-thread dispatch, the delegated authenticated-sender handlers, bounded nickname/settings/answer string decoding, and server-side nickname allow-list validation.

This is a static source-contract regression check. It does not instantiate `FriendlyByteBuf`, exercise Forge's packet pipeline, fuzz malformed buffers, or prove runtime authorization. Those remain Forge-backed integration-test tasks.


## Checkpoint 44 — выделение HUD-синхронизации
Синхронизация состояния HUD и скрытие HUD вынесены в `BattleHudNetworkSync`. `BattleNetwork` сохраняет прежние публичные точки входа и делегирует вызовы новому классу. Это не меняет направления пакетов, порядок регистрации, packet IDs или версию протокола 9. Статический контракт дополнительно проверяет наличие слоя и делегирование. Реальный codec/integration-тест пока не выполнен.

## Checkpoint 46 — C2S payload/handler extraction

All six client-to-server packet records and their bounded codecs/handlers now live in `BattleC2SPackets`; `BattleNetwork` owns channel registration and outbound facade methods. The handlers derive player identity exclusively from `NetworkEvent.Context#getSender()` and enqueue server mutations with `context.enqueueWork(...)`. Session UUIDs are checked against the authenticated sender's currently owned session. The source-contract script checks these properties and confirms the previous registration order/directions.

This remains a static source check. It does not execute Forge handlers, instantiate `FriendlyByteBuf`, or prove behavior against malicious clients. Forge-backed codec and handler integration tests remain required.

## Checkpoint 48 service boundaries

Authenticated cooperative-session lookup is implemented by `BattleSessionAuthorization`; nickname validation/persistence by `PlayerNicknameService`; and settings validation/persistence by `PlayerSettingsService`. `BattleNetwork` remains the channel registration and packet-send facade. These checks are source-level contracts, not live packet or multiplayer tests.
