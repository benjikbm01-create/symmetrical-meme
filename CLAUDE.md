# CLAUDE.md — Starbound Frontier

Fabric addon for **Ad Astra 1.16.26**, Minecraft **1.21.1**, Java **21**. Mod id `starbound_frontier`, package
`com.starboundfrontier`. Singleplayer-first space survival/engineering expansion. Read `docs/MASTER_DESIGN.md` first.

## Build & test

```bash
./gradlew build                 # jar -> build/libs/starbound-frontier-<version>.jar
./gradlew runGametest           # GameTests (src/gametest), report build/gametest/junit.xml
./gradlew runSelftest1          # real-world end-to-end test (needs build/selftest/{eula.txt,server.properties})
./gradlew runSelftest2          # same world after restart: persistence checks
xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runClientshots   # real client screenshots
python3 tools/art/generate_textures.py                              # regenerate textures + contact sheet
```
See `docs/TESTING.md` for set-up details. Maven Central sometimes answers 429 in the sandbox; `gradle.properties`
raises Gradle's retry count — just rerun.

## Rules of this codebase

- **Reuse Ad Astra** (planets, oxygen, temperature, gravity, energy, pipes, machines, landers, stations). Never copy its
  textures/models/sounds/lang (All Rights Reserved). Its code/data are MIT.
- Mixins into Ad Astra use **name-only selectors with `remap = false`**; Minecraft overrides use `remap = true`.
  Never put Minecraft types in a selector descriptor for an Ad Astra method.
- CSL storages persist only on `update()`. Direct `insert/extract` on our own storages must go through the committing
  views (`CapacityLimitedFluidStorage`, `FuelDepotBlockEntity.tank()`, `ShipyardConsoleBlockEntity.energy()`).
- Storages bound to Ad Astra data attachments must re-read after load (`SpacecraftHolder.sbf$afterLoad`,
  `AttachmentBacked`).
- Spacecraft state has exactly one authoritative copy (entity or item). Keep it that way (no duplication).
- No unloaded simulation, no permanent chunk loading, no automated interplanetary cargo, no crew, no free piloting.
- Distinguish ✅ implemented from 🛠 planned in all docs. Record test results honestly in `docs/TESTING.md`.
- Art: deliberate pixel art via `tools/art`, reviewed on `docs/art/contact_sheet.png`; no palette swaps.

## Docs

`docs/MASTER_DESIGN.md`, `ARCHITECTURE.md`, `PROGRESS.md`, `TESTING.md`, `NEXT_STEPS.md`, `DECISIONS.md`,
`CONTENT_REGISTRY.md`, `PLANET_SPECIALIZATION.md`, `TECHNOLOGY_PROGRESSION.md`, `SPACECRAFT_DESIGN.md`.
