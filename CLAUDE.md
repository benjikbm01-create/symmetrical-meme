# CLAUDE.md — Starhaven

Original, standalone Minecraft space-survival mod inspired by Subnautica's atmosphere (lone astronaut, oxygen, habitats
that feel like home, exploration, scanning). Fabric, Minecraft **1.21.1**, Java **21**, only **Fabric API** required.
Mod id `starhaven`, package `com.starhaven`. Read `docs/MASTER_DESIGN.md` first.

The previous project (Starbound Frontier, an Ad Astra addon) was abandoned; it is archived on branch
`archive/starbound-frontier`, tag `starbound-frontier-final` and `/home/user/project-archives/`. Do not resurrect it.

## Build & test
```bash
./gradlew build                 # jar -> build/libs/starhaven-<version>.jar
./gradlew runGametest           # GameTests (src/gametest), report build/gametest/junit.xml
./gradlew runSelftest1          # real-world survival-loop test (needs build/selftest/{eula.txt,server.properties})
./gradlew runSelftest2          # same world after a restart: persistence checks
xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runClientshots   # real client screenshots (copy the selftest world first)
python3 tools/art/generate_textures.py                              # regenerate textures + docs/art/contact_sheet.png
```
Maven Central sometimes answers 429 in the sandbox; `gradle.properties` raises Gradle's retry count — just rerun.

## Rules of this codebase
- **User-friendly first.** Every interaction explains itself in game (hints, tooltips, status lines, previews). No
  admin commands or keybind combos for ordinary play. If a player could be confused, add guidance.
- **Small and polished beats large.** Never register unfinished items/blocks. Everything must be obtainable in survival.
- **Not an industrial mod.** No factory chains, voltage tiers, cable zoos or long intermediate-component trees.
- Exclusions: no NPC crew/companions, no automated interplanetary cargo, no remote base management or remote
  inventories, no unloaded/offline production, no permanent force-loading, no manual piloting or seamless atmospheric
  entry, no orbital mechanics simulation, no mandatory story/quests, no large-scale combat.
- Machines pause when unloaded. Habitats/ships keep exactly one authoritative copy of their state (no duplication).
- Art: deliberate original pixel art via `tools/art` (clean white panels, coloured accents, dark mechanics, lit
  displays). Preview on `docs/art/contact_sheet.png` before batches. No noise textures, no recolours, no copied assets.
- Distinguish ✅ implemented from 🛠 planned in all docs; record real test results in `docs/TESTING.md`.
- Commit locally; **do not push** unless the user asks.
- **Always commit the built JAR** to `release/starhaven-<version>.jar` (copy it from `build/libs/` after `./gradlew build`).

## Docs
`docs/MASTER_DESIGN.md`, `ARCHITECTURE.md`, `PROGRESS.md`, `TESTING.md`, `NEXT_STEPS.md`, `DECISIONS.md`.
