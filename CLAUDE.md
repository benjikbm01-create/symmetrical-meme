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
./gradlew runSelftest3          # Stage 2 loop (on a world left by phase 1, ideally from the Stage 1 build)
./gradlew runSelftest4          # Stage 2 after a restart
./gradlew runSelftest5          # Stage 3 loop: Mars journey, base, vehicles, storm, Mars orbit, home (world left by phase 4)
./gradlew runSelftest6          # Stage 3 after a restart
xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runClientshots   # real client screenshots (copy the selftest world first;
                                # which set runs depends on the expect-*.properties / cockpit-shots / sky-shots marker in build/clientrun)
xvfb-run -a ./gradlew prodClientCompat                             # production client: built JAR + build/compat/*.jar (Sodium, Iris)
python3 tools/art/generate_textures.py                              # regenerate textures + docs/art/contact_sheet.png
python3 tools/art/generate_textures_stage2.py                       # Stage 2 textures/models + contact_sheet_stage2.png
python3 tools/art/generate_habitat_hull.py                          # Stage 3.5 hull variants + contact_sheet_habitat.png
python3 tools/art/render_habitat_preview.py                         # docs/art/habitat_preview.png (after runGametest)
python3 tools/art/generate_ship_textures.py                         # ship models (Skylark, Kestrel, Wayfarer) + ShipGeometry.java
python3 tools/art/generate_vehicle_models.py                        # rover + exosuit models, VehicleGeometry/VehicleSeats.java
python3 tools/art/generate_textures_stage3.py                       # Stage 3 textures/models + contact_sheet_stage3.png
python3 tools/art/generate_sky_textures.py                          # planets, clouds, nebulae, galaxy, rings (sky/) + contact_sheet_sky.png
python3 tools/data/generate_mars_data.py                            # Mars dimension, terrain, biomes, ores (datapack JSON)
python3 tools/data/generate_stage3_data.py                          # Stage 3 loot, tags, smelting, advancements, lang
python3 tools/audio/generate_audio.py                               # sound effects + music (ffmpeg/libvorbis)
python3 tools/audio/generate_audio_stage3.py                        # Stage 3 effects + Mars music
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
- Vehicles you sit in (spacecraft, rover, exosuit) implement `CockpitVehicle`, and their models must pass
  `check_cockpit` in `tools/art/generate_ship_textures.py` (clear first-person view through glass). Seats are generated.
- Mars biomes must list shared features in one global order (`ORE_ORDER` in `generate_mars_data.py`); the GameTest
  `marsBiomeFeatureOrder` guards it.
- Skies are data: `assets/starhaven/skies/<name>.json`, drawn by `client.sky.celestial.CelestialRenderer`. A new
  destination gets a profile (and textures from `generate_sky_textures.py`), not new render code. Beauty over realism.
- Celestial textures are the one exception to 16×16 pixel art (high-res, procedural, linearly filtered).
- Machines pause when unloaded. Habitats/ships keep exactly one authoritative copy of their state (no duplication).
- Art: deliberate original pixel art via `tools/art` (clean white panels, coloured accents, dark mechanics, lit
  displays). Preview on `docs/art/contact_sheet.png` before batches. No noise textures, no recolours, no copied assets.
- Distinguish ✅ implemented from 🛠 planned in all docs; record real test results in `docs/TESTING.md`.
- Commit locally; **do not push** unless the user asks.
- **Always commit the built JAR** to `release/starhaven-<version>.jar` (copy it from `build/libs/` after `./gradlew build`).

## Docs
`docs/MASTER_DESIGN.md`, `ARCHITECTURE.md`, `PROGRESS.md`, `TESTING.md`, `NEXT_STEPS.md`, `DECISIONS.md`, and the id
contracts `STAGE2_CONTENT.md`, `STAGE3_CONTENT.md`.
