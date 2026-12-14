# Checkpoint 125.5 — dedicated-server classloading isolation

## Scope

Address the dedicated-server audit concern around `BattleS2CHandlers` referencing Minecraft client classes from a common/network package.

## Changes

- Reduced `network/BattleS2CHandlers` to a common-side packet bridge.
- Moved all client effects (`Minecraft.getInstance()`, screen creation, HUD updates, nickname UI updates) into `client/BattleS2CClientHandlers`.
- Each client dispatch is guarded by `DistExecutor.unsafeRunWhenOn(Dist.CLIENT, ...)`.
- Packet handled state remains set on the common path, including packets that do not open the settings screen.
- Existing client event subscribers were inspected; their `@Mod.EventBusSubscriber` declarations are restricted to `Dist.CLIENT`.
- No packet IDs, payload formats, or server-side battle logic were changed.

## Static verification

- `tools/check-audit-fixes.py` — PASS.
- `tools/check-runtime-contract.py` — PASS.
- Common-source scan for `net.minecraft.client` references — PASS (none outside client package).
- Common-source scan for client package references — PASS (only the guarded `DistExecutor` bridge).
- Client event subscriber distribution scan — PASS.
- S2C bridge guard scan — PASS.
- ZIP integrity — PASS.

## Not verified

- Gradle / Forge compilation was not run.
- Dedicated server was not launched.
- Client and integrated-server startup were not tested.
- This static isolation reduces the classloading risk but does not prove runtime compatibility; a real Forge dedicated-server launch is still required.

## Remaining audit items

- Validate H5 nickname migration against players who have not logged in since the registry was introduced.
- Verify full client/dedicated-server behavior in Forge 1.20.1.
- Re-run the full Claude audit against this checkpoint to confirm no unrelated regressions.
