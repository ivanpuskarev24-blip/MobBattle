#!/usr/bin/env python3
"""Static source-contract checks for the split Forge packet layer (not a runtime codec test)."""
import re
import sys
from pathlib import Path

root = Path(__file__).resolve().parents[1]
network = (root / "src/main/java/ru/mobbattle/network/BattleNetwork.java").read_text(encoding="utf-8")
c2s_path = root / "src/main/java/ru/mobbattle/network/BattleC2SPackets.java"
c2s = c2s_path.read_text(encoding="utf-8") if c2s_path.exists() else ""
s2c_path = root / "src/main/java/ru/mobbattle/network/BattleS2CPackets.java"
s2c = s2c_path.read_text(encoding="utf-8") if s2c_path.exists() else ""
handlers_path = root / "src/main/java/ru/mobbattle/network/BattleS2CHandlers.java"
handlers = handlers_path.read_text(encoding="utf-8") if handlers_path.exists() else ""
errors = []

if 'private static final String PROTOCOL = "9";' not in network:
    errors.append("protocol must remain explicitly pinned to version 9")
if ".clientAcceptedVersions(PROTOCOL::equals)" not in network or ".serverAcceptedVersions(PROTOCOL::equals)" not in network:
    errors.append("client and server must both require the exact protocol version")

registrations = re.findall(
    r"CHANNEL\.messageBuilder\(([\w.]+)\.class,.*?NetworkDirection\.(PLAY_TO_(?:SERVER|CLIENT))\)(.*?\.add\(\);)",
    network,
    flags=re.S,
)
if len(registrations) != 11:
    errors.append(f"expected 11 registrations, found {len(registrations)}")

server_packets = []
registration_order = []
for packet_type, direction, body in registrations:
    short_name = packet_type.rsplit(".", 1)[-1]
    registration_order.append((short_name, direction))
    if direction == "PLAY_TO_SERVER":
        server_packets.append(short_name)
        if "consumerMainThread" not in body:
            errors.append(f"C2S packet {short_name} is not handled on the main thread")
        if f"{short_name}::handle" not in body:
            errors.append(f"C2S packet {short_name} does not delegate to its isolated handler")
        if not packet_type.startswith("BattleC2SPackets."):
            errors.append(f"C2S payload {short_name} is not owned by BattleC2SPackets")

expected_server_packets = {
    "AgeConsentC2S", "LeaveBattleC2S", "SubmitAnswerC2S",
    "SetNicknameC2S", "RequestPlayerSettingsC2S", "UpdatePlayerSettingsC2S",
}
if set(server_packets) != expected_server_packets or len(server_packets) != 6:
    errors.append(f"unexpected C2S registration set: {sorted(server_packets)}")

expected_order = [
    ("AgeConsentC2S", "PLAY_TO_SERVER"),
    ("LeaveBattleC2S", "PLAY_TO_SERVER"),
    ("SubmitAnswerC2S", "PLAY_TO_SERVER"),
    ("NicknameStatusS2C", "PLAY_TO_CLIENT"),
    ("SetNicknameC2S", "PLAY_TO_SERVER"),
    ("AgeConsentPromptS2C", "PLAY_TO_CLIENT"),
    ("BattleResultsS2C", "PLAY_TO_CLIENT"),
    ("BattleHudStateS2C", "PLAY_TO_CLIENT"),
    ("RequestPlayerSettingsC2S", "PLAY_TO_SERVER"),
    ("UpdatePlayerSettingsC2S", "PLAY_TO_SERVER"),
    ("PlayerSettingsS2C", "PLAY_TO_CLIENT"),
]
if registration_order != expected_order:
    errors.append(f"packet registration order/directions changed: {registration_order}")

# All six C2S records must live in the extracted class and handle only authenticated senders.
for packet in sorted(expected_server_packets):
    match = re.search(rf"public record {packet}\(.*?(?=\n    public record |\n}})", c2s, re.S)
    if not match:
        errors.append(f"C2S payload {packet} is missing from BattleC2SPackets")
        continue
    body = match.group(0)
    if "static void handle(" not in body or "getSender()" not in body:
        errors.append(f"C2S payload {packet} lacks a handler using authenticated sender")
    if "context.enqueueWork(" not in body:
        errors.append(f"C2S payload {packet} does not enqueue server work on the main thread")

if "readUtf(512)" not in c2s or "writeUtf(packet.answer(), 512)" not in c2s:
    errors.append("SubmitAnswerC2S must cap encoded and decoded answer strings at 512")
if "readUtf(5)" not in c2s or "writeUtf(packet.nickname(), 5)" not in c2s:
    errors.append("SetNicknameC2S must cap encoded and decoded nickname strings at 5")
if "readUtf(16)" not in c2s or "readUtf(32)" not in c2s:
    errors.append("UpdatePlayerSettingsC2S is missing bounded string reads")
nickname_service_path = root / "src/main/java/ru/mobbattle/network/PlayerNicknameService.java"
nickname_service = nickname_service_path.read_text(encoding="utf-8") if nickname_service_path.exists() else ""
if 'nickname.matches("[A-Za-z0-9_]{1,5}")' not in nickname_service:
    errors.append("server-side nickname allow-list validation is missing from PlayerNicknameService")
if "BattleSession ownedSession(ServerPlayer sender" not in (root / "src/main/java/ru/mobbattle/network/BattleSessionAuthorization.java").read_text(encoding="utf-8"):
    errors.append("session ownership helper is missing from BattleSessionAuthorization")
if "session.id().equals(requestedSessionId)" not in (root / "src/main/java/ru/mobbattle/network/BattleSessionAuthorization.java").read_text(encoding="utf-8"):
    errors.append("session ownership must compare the authenticated sender's session UUID")
settings_service_path = root / "src/main/java/ru/mobbattle/network/PlayerSettingsService.java"
settings_service = settings_service_path.read_text(encoding="utf-8") if settings_service_path.exists() else ""
if "BattleServerRuntime.isPlayerBusy" not in settings_service or "new PlayerBattleSettings(age, mode).save(player)" not in settings_service:
    errors.append("player settings busy-check and NBT persistence must live in PlayerSettingsService")
if "BattleNetwork.saveNickname" in c2s or "BattleNetwork.savePlayerSettings" in c2s:
    errors.append("C2S handlers still delegate server-side persistence to BattleNetwork")
if "static void saveNickname(" in network or "static void savePlayerSettings(" in network or "static BattleSession ownedSession(" in network:
    errors.append("server request logic remains in BattleNetwork facade")

# No C2S record definitions/handler bodies should remain in the channel facade.
for packet in expected_server_packets:
    if re.search(rf"record {packet}\(", network):
        errors.append(f"{packet} definition remains in BattleNetwork facade")

for packet in ("BattleHudStateS2C", "BattleResultsS2C", "AgeConsentPromptS2C", "NicknameStatusS2C", "PlayerSettingsS2C"):
    if f"record {packet}(" not in s2c:
        errors.append(f"S2C payload {packet} is missing from BattleS2CPackets")
    if f"BattleS2CPackets.{packet}.class" not in network:
        errors.append(f"S2C payload {packet} is not registered by BattleNetwork")

hud_sync_path = root / "src/main/java/ru/mobbattle/network/BattleHudNetworkSync.java"
hud_sync = hud_sync_path.read_text(encoding="utf-8") if hud_sync_path.exists() else ""
for method in ("syncBattleHud", "syncPvpHud", "hidePvpHud", "hideBattleHud"):
    if f"public static void {method}(" not in hud_sync:
        errors.append(f"HUD synchronization method {method} is missing from BattleHudNetworkSync")
    if f"BattleHudNetworkSync.{method}(" not in network:
        errors.append(f"BattleNetwork facade no longer delegates {method}")

# S2C client effects must be isolated from the channel facade and guarded for client distribution.
expected_s2c_handlers = {
    "NicknameStatusS2C": "handleNicknameStatus",
    "AgeConsentPromptS2C": "handleAgeConsentPrompt",
    "BattleResultsS2C": "handleBattleResults",
    "BattleHudStateS2C": "handleBattleHudState",
    "PlayerSettingsS2C": "handlePlayerSettings",
}
for packet, handler in expected_s2c_handlers.items():
    if f"BattleS2CHandlers::{handler}" not in network:
        errors.append(f"{packet} registration does not delegate to {handler}")
    if f"void {handler}(" not in handlers:
        errors.append(f"S2C client handler {handler} is missing")
    if f"BattleS2CPackets.{packet}::encode" not in network or f"BattleS2CPackets.{packet}::decode" not in network:
        errors.append(f"{packet} registration must use its packet-owned codec")
if "DistExecutor.unsafeRunWhenOn" not in handlers:
    errors.append("S2C client handlers must guard client-only calls with DistExecutor")
if "ru.mobbattle.client." in network or "net.minecraft.client." in network:
    errors.append("client-only class references remain in BattleNetwork registration facade")
for packet in ("NicknameStatusS2C", "PlayerSettingsS2C"):
    if f"static void encode({packet} msg" not in s2c or f"static {packet} decode(" not in s2c:
        errors.append(f"{packet} codec is not owned by BattleS2CPackets")

if errors:
    print("Network source-contract check: FAIL", file=sys.stderr)
    for error in errors:
        print(f" - {error}", file=sys.stderr)
    raise SystemExit(1)

print(f"Network source-contract check: PASS ({len(registrations)} registrations; {len(server_packets)} isolated C2S handlers; 5 isolated S2C handlers; server services extracted; order preserved)")
