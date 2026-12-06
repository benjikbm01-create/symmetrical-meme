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
./gradlew runSelftest7          # Stage 4 grand tour on a FRESH world (runDir build/selftest7): every destination
./gradlew runSelftest7h         # Stage 5: the road to Halcyon alone (relay, route, Wayfarer jump, home) on a fresh world
./gradlew runSelftestMigr       # phase 6 checks on a COPY of an older world in build/selftest-migr (migration test)
./gradlew runSelftest8          # Stage 6: the Odyssey expedition loop on a FRESH world (build/selftest8, port 25715)
./gradlew runSelftest8b         # Stage 6: the same world after a restart (journey resumes, claims, the shuttle in its bay)
./gradlew runHalcyonCheck       # Halcyon worlds generated on a dev server, counted (fresh world, build/halcyoncheck)
./gradlew runCreatureCheck      # natural wildlife spawning on a dev server (fresh world, build/creaturecheck)
./gradlew runOreCheck           # vanilla-resource ores generated on every world, counted (fresh world, build/orecheck)
./gradlew runElysianCheck       # Stage 6E: Elysian worlds generated + wildlife spawned, counted (fresh world, build/elysiancheck)
xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runElysianShots  # Elysian screenshots (copy build/elysiancheck/world to
                                # build/elysianshots/saves/elysian, marker file build/elysianshots/elysian-shots)
./gradlew runNyxCheck           # Stage 6G Nyx: worlds, ores, plants, stations, wildlife, a gravity well (fresh world, build/nyxcheck)
xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runNyxClientshots  # Nyx screenshots (copy build/nyxcheck/world to build/nyxclient/saves/nyx, marker nyx-shots)
xvfb-run -a ./gradlew prodClientJoin -PjoinName=Pilot1             # production client joins a server on localhost:25599
xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runClientshots   # real client screenshots (copy the selftest world first;
                                # which set runs depends on the expect-*.properties / cockpit-shots / sky-shots marker in build/clientrun)
xvfb-run -a ./gradlew prodClientCompat                             # production client: built JAR + build/compat/*.jar (Sodium, Iris)
python3 tools/art/generate_textures.py                              # regenerate textures + docs/art/contact_sheet.png
python3 tools/art/generate_textures_stage2.py                       # Stage 2 textures/models + contact_sheet_stage2.png
python3 tools/art/generate_habitat_hull.py                          # Stage 3.5 hull variants + contact_sheet_habitat.png
python3 tools/art/render_habitat_preview.py                         # docs/art/habitat_preview.png (after runGametest)
python3 tools/art/generate_ship_textures.py                         # ship models (Skylark, Kestrel, Wayfarer) + ShipGeometry.java
python3 tools/art/generate_vehicle_models.py                        # rover, exosuit + submersible models, VehicleGeometry/VehicleSeats.java
python3 tools/art/generate_textures_stage3.py                       # Stage 3 textures/models + contact_sheet_stage3.png
python3 tools/art/generate_sky_textures.py                          # planets, clouds, nebulae, galaxy, rings (sky/) + contact_sheet_sky.png
python3 tools/data/generate_mars_data.py                            # Mars dimension, terrain, biomes, ores (datapack JSON)
python3 tools/data/generate_stage3_data.py                          # Stage 3 loot, tags, smelting, advancements, lang
python3 tools/audio/generate_audio.py                               # sound effects + music (ffmpeg/libvorbis)
python3 tools/audio/generate_audio_stage3.py                        # Stage 3 effects + Mars music
python3 tools/data/generate_stage4_worlds.py                         # Stage 4 dimensions, terrain wiring, biomes, ores, features
python3 tools/data/generate_stage4_data.py                           # Stage 4 tags, smelting, advancements, all Stage 4 text
python3 tools/art/generate_textures_stage4.py                       # Stage 4 oxygen blocks/items + contact_sheet_stage4.png
python3 tools/art/generate_textures_stage4_worlds.py                # Stage 4 destination blocks/items/machines
python3 tools/art/generate_sky_textures_stage4.py                   # Stage 4 pixel-art sky bodies (px_*) + profile validation
python3 tools/art/generate_submarine_items.py                       # Selkie Submersible kit/crate/upgrade items (model: generate_vehicle_models.py)
python3 tools/audio/generate_audio_stage4.py                        # Stage 4 effects + destination music
python3 tools/data/generate_stage5_data.py                           # Stage 5 blockstates/models/loot/tags/lang + PDA handbook
python3 tools/data/generate_stage5_worlds.py                         # Halcyon dimensions, terrain, biomes, features
python3 tools/data/generate_creature_data.py                         # creature lang/data
python3 tools/art/generate_textures_stage5.py                       # Stage 5 machines/items + contact_sheet_stage5.png
python3 tools/art/generate_textures_stage5_worlds.py                # Halcyon blocks/plants/items
python3 tools/art/generate_sky_textures_stage5.py                   # Halcyon sky bodies
python3 tools/art/generate_creatures.py                             # creature models + CreatureGeometry.java + contact sheet
python3 tools/audio/generate_audio_stage5.py                        # Stage 5 effects + music (stage5_music.py)
python3 tools/audio/generate_audio_stage6.py                        # Stage 6: Odyssey, drive, new worlds, deep space + music (stage6_music.py); --verify
python3 tools/shaders/package_shaderpack.py                         # Starhaven Shaders: check + zip (release/StarhavenShaders-*.zip)
python3 tools/data/generate_ore_data.py                              # planet ores: loot, tags, recipes, lang (table: tools/data/vanilla_ores.py)
python3 tools/art/generate_textures_ores.py                         # planet ore textures + contact_sheet_ores.png
python3 tools/data/generate_stage6_elysian_worlds.py                 # Stage 6E Elysian dimensions, terrain, biomes, loot, tags
python3 tools/data/generate_stage6_elysian_data.py                   # Stage 6E Elysian text, advancements, PDA chapters
python3 tools/art/generate_textures_stage6_elysian.py               # Stage 6E blocks/items + contact_sheet_stage6_elysian.png
python3 tools/art/generate_sky_textures_stage6_elysian.py           # Stage 6E sky bodies + nebulae + contact_sheet_sky_stage6_elysian.png
python3 tools/art/generate_creatures_elysian.py                     # Stage 6E wildlife models + ElysianCreatureGeometry.java
python3 tools/art/generate_odyssey_decor.py                         # Stage 6 Odyssey decor blocks + contact_sheet_odyssey.png
python3 tools/art/generate_odyssey.py                               # Odyssey interior (interior.gz), OdysseyLayout.java, deck plans
python3 tools/art/generate_odyssey_exterior.py                      # Odyssey exterior model (OdysseyGeometry.java + textures)
python3 tools/data/generate_odyssey_decor_data.py                    # Odyssey decor lang, loot tables, tags
python3 tools/art/generate_textures_stage6.py                       # Stage 6 Odyssey system blocks/items + contact_sheet_stage6.png
python3 tools/data/generate_stage6_data.py                           # Stage 6 Odyssey blockstates, loot, tags, lang, PDA chapters
python3 tools/data/generate_stage6_core.py                           # Stage 6 shared text (star names)
xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runClientshotsOdyssey  # live Odyssey shots: phase 8b world in
                                # build/clientrun-odyssey/saves/odyssey + marker odyssey-live-shots (OdysseyLiveShots)
python3 tools/data/generate_stage7_equipment_data.py               # Stage 7D equipment: lang, models, recipes, unlocks, tags, handbook (spoilers: docs/spoilers/)
python3 tools/art/generate_stage7_equipment.py                      # Stage 7D equipment icons + armour layers (contact sheet in docs/screenshots/spoilers/)
xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runEquipmentShots  # 7D equipment screenshots (marker equipment-shots) — spoiler set
# ---- Stage 7G: industry and automation — docs/STAGE7_AUTOMATION.md ----
python3 tools/data/generate_stage7_automation_data.py                # 7G text, loot, tags (excavatable ground, harvester plants), advancement, handbook
python3 tools/art/generate_automation_models.py                      # 7G shaped machine models + AutomationShapeData.java + contact_sheet_automation.png
./gradlew runAutomationCheck    # farm, quarry, sorting line, auto-smelter on real terrain for N min (-PautomationMinutes), then
                                # chunk unload/reload with counts (fresh world, build/automationcheck, port 25761)
xvfb-run -a -s "-screen 0 2560x1440x24" ./gradlew runAutomationShots  # 7G screenshots + text check of the 7 screens (build/automationshots:
                                # marker automation-shots, saves/automation = any Overworld save, options.txt with
                                # onboardAccessibility:false; -Dstarhaven.automationshot.only=shots|audit; existing PNGs are kept)
python3 tools/check/check_lang.py                                    # every translation key used in code exists
python3 tools/data/generate_stage7_progression_data.py               # 7I recipe unlocks (advancement/recipes/unlock), advancements, hints, handbook
# ---- Stage 7H: habitats and stations (hand-built rooms, purposes, events, Odyssey lighting) — docs/STAGE7_HABITATS.md ----
python3 tools/data/generate_stage7_habitat_data.py                   # 7H text, tags, loot, advancements, handbook chapters, hints
python3 tools/art/generate_stage7_habitats.py                        # 7H blocks/furniture + HabitatShapeData.java + contact_sheet_habitats.png
./gradlew runHabitatCheck       # a Moon room sealed/filled/breached, a flare + meteor shower, unload/reload, game rule (fresh world,
                                # build/habitatcheck with eula.txt + server.properties port 25770); writes habitat-report.txt
xvfb-run -a -s "-screen 0 2560x1440x24" ./gradlew runHabitatShots   # base screenshots + room screen TextAudit (build/habitatshots:
                                # marker habitat-shots, saves/habitat = any world copy) -> docs/screenshots/stage7_habitats/
# ---- Stage 6F: the Obsidian system (Ferrus, Tempest, Infernum) — docs/STAGE6_OBSIDIAN.md ----
python3 tools/data/generate_stage6_obsidian_worlds.py                # Obsidian dimensions, terrain, caverns, biomes, features, loot, tags
python3 tools/data/generate_stage6_obsidian_data.py                  # Obsidian models, advancements, PDA chapters, all Obsidian text
python3 tools/art/generate_textures_stage6_obsidian.py               # Obsidian blocks/items/machines + contact_sheet_stage6_obsidian.png
python3 tools/art/generate_sky_textures_stage6_obsidian.py           # Obsidian planet maps, storm clouds, debris ring + sky sheet
./gradlew runObsidianCheck      # Obsidian worlds generated + wildlife + machines tried for real (fresh world, build/obsidiancheck, port 25731)
xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runObsidianShots   # Obsidian screenshots (build/obsidianshots: marker obsidian-shots,
                                # saves/obsidian = a copy of build/obsidiancheck/world)
python3 tools/data/generate_stage6_nyx_worlds.py                     # Stage 6G Nyx: dimensions, terrain wiring, biomes, ores, loot, tags
python3 tools/data/generate_stage6_nyx_data.py                       # Stage 6G Nyx: all text, advancements, PDA chapters (then generate_ore_data.py)
python3 tools/art/generate_textures_stage6_nyx.py                   # Nyx blocks/items/machines + contact_sheet_stage6_nyx.png (then generate_textures_ores.py)
python3 tools/art/generate_creatures_nyx.py                         # Nyx creature models + NyxCreatureGeometry.java + contact_sheet_creatures_nyx.png
python3 tools/art/generate_sky_textures_nyx.py                      # Nyx sky bodies, the Veil nebula + contact_sheet_sky_nyx.png
# ---- Stage 6H: deep space (derelicts, Threshold Station, Ember Nebula, Erebus) — docs/STAGE6_DEEPSPACE.md ----
python3 tools/data/generate_stage6_deepspace_worlds.py               # deep-space dimensions, biomes, site feature, loot, tags
python3 tools/data/generate_stage6_deepspace_data.py                 # all deep-space text, logs, advancements, PDA chapters
python3 tools/art/generate_textures_stage6_deepspace.py             # wreck/station/hazard/anomaly blocks, machines, items + contact sheet
python3 tools/art/generate_sky_textures_stage6_deepspace.py         # Morrow, Tarrow, Corvane, Ember nebulae, Erebus disk + lens
./gradlew runDeepSpaceCheck     # every site generated + matched with its plan, anomalies cycling (fresh world, build/deepspacecheck, port 25800)
xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runDeepspaceClientshots  # deep-space screenshots (copy build/deepspacecheck/world to
                                # build/deepspaceclient/saves/deepspace, marker build/deepspaceclient/deepspace-shots)
# ---- Stage 6I: infrastructure (fusion power, transportation hubs, science projects) — docs/STAGE6_INFRA.md ----
python3 tools/data/generate_stage6_infra_data.py                     # 6I text, advancements, handbook chapters, tags, loot tables
python3 tools/art/generate_textures_stage6_infra.py                  # 6I machines/items + contact_sheet_stage6_infra.png
./gradlew runInfraCheck         # 6I on a dedicated server: hub + real Odyssey arrival/mooring/service, fusion, unload, Mercury project (build/infracheck, port 25750)
xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runInfraShots      # 6I screenshots (copy build/infracheck/world to build/infrashots/saves/infra, marker infra-shots)
# ---- Stage 6 screenshot sets and production runs (each needs its world copy + marker; see docs/TESTING.md) ----
xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runGalaxyshots       # galaxy map + observatory (build/galaxyshots, marker galaxy-shots)
xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runPropulsionshots   # engine page, route planner (build/propulsionshots, marker propulsion-shots)
xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runJourneyshots      # journey sky (build/journeyshots, marker journey-sky-shots)
xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runKestrelShots      # Kestrel/Condor cabins (build/kestrelshots, marker kestrel-shots)
                                # runClientshotsOdyssey: + marker odyssey-live-part2 (journey to lunar orbit) or
                                # odyssey-live-part3 (interstellar journey to Elysian, lounge + the ship in Elysian orbit)
xvfb-run -a ./gradlew prodClientShaders -PshaderWorld=compat         # production client + Sodium/Iris + the shader ZIP in run/shaderpacks
xvfb-run -a ./gradlew prodClientDH                                   # the same with Distant Horizons (build/compat-dh)
# ---- Stage 6J release checks ----
./gradlew runSelftestMigr -PmigrPhase=migr6   # on a COPY of a 0.5.x world in build/selftest-migr: history, old vessels/docks/research,
                                # every Stage 6 dimension generating on first use, new routes listed once known
python3 tools/check/check_ids.py build/gametest/registry-ids.txt release/starhaven-0.5.1-stage5.jar  # no id ever removed
                                # (registry-ids.txt and progression-report.txt are written by runGametest)
python3 tools/check/world_summary.py <world> [<world after>]        # a world's Starhaven data, before/after a migration
# ---- Stage 7E: ancient exploration — docs/STAGE7_EXPLORATION.md (spoilers: docs/spoilers/STAGE7_SPOILERS.md) ----
python3 tools/data/generate_stage7_ruins.py                          # ruin structures/sets/tags, loot, recipes, text, advancements
python3 tools/art/generate_textures_stage7_ruins.py                  # ancient blocks/items + contact_sheet_stage7_ruins.png
python3 tools/art/generate_ancients.py                               # sentinel + guardian models (AncientGeometry.java)
python3 tools/audio/generate_audio_stage7_ancient.py                 # 7E sounds + sounds.json + subtitles
./gradlew runRuinsCheck         # ruins census per world/tier, sample generation, wards, MSPT (fresh world, build/ruinscheck);
                                # MSPT comparison: -PwalkOnly (ruins, no census) vs -PruinsOff, each on a fresh world
./gradlew runEncounterCheck     # the great guardians fought by two scripted players on a dedicated server (build/encountercheck);
                                # -PencounterSites=<guardian id,...> fights only those
xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runRuinsShots   # ruin screenshots (copy build/ruinscheck/world to
                                # build/ruinsshots/saves/ruins + ruins-positions.txt + marker ruins-shots)
```
Maven Central sometimes answers 429 in the sandbox; `gradle.properties` raises Gradle's retry count — just rerun.

## Rules of this codebase
- **User-friendly first.** Every interaction explains itself in game (hints, tooltips, status lines, previews). No
  admin commands or keybind combos for ordinary play. If a player could be confused, add guidance.
- **Small and polished beats large.** Never register unfinished items/blocks. Everything must be obtainable in survival.
- **Not an industrial mod.** No factory chains, voltage tiers, cable zoos or long intermediate-component trees.
- Exclusions: no NPC crew/companions, no automated interplanetary cargo, no remote base management or remote
  inventories, no unloaded/offline production, no permanent force-loading, no manual interplanetary piloting or seamless
  atmospheric entry, no manual spacecraft flight at all (Stage 7K: a landed ship only *maneuvers* — a low hover within
  24 blocks of its landing spot — and moves further on a world only by pad trips to established pads or orbital
  repositioning; every move is destination-based, timed and server-authoritative), no orbital mechanics simulation, no mandatory story/quests, no large-scale combat.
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

## Permanent policies (Stage 4 onward)
- **Dedicated servers are first-class.** Common code never touches client classes (`net.minecraft.client`, anything in
  `com.starhaven.client`); client behaviour is injected through hooks set by the client entrypoint. Every release is
  started on a real Fabric dedicated server with the production JAR before it is called done.
- **Backwards compatibility.** Never rename or remove a registry id (blocks, items, entities, block entities, data
  components, menus, sounds, dimensions); retire things by keeping the id registered and converting old data.
- **Versioned data, tested migrations.** Every store Starhaven writes carries `StarhavenDataVersion`
  (`data/DataVersions`). A change to saved meaning bumps the version and adds a one-time, non-repeatable, non-fatal
  migration, tested on a copy of a world from the previous stage (never on the only copy).
- **Finite resources.** Oxygen (and fuel and power) is only ever moved, never created, except by a machine that consumes
  something (water + power, methane + power). No free refills, no "breathable room = full suit".
- **No unloaded production, no permanent planet loading** (machines and vessels pause when nobody is there; no chunk
  is force-loaded beyond short arrival tickets), **no automated interplanetary transport, no remote management, no
  manual spacecraft piloting (ground maneuvering, pad trips and repositioning only; DECISIONS 89), no mandatory story, no unnecessary complexity.**
- **Optional shaders.** Everything must look right without shaders; shader packs (Iris) are a compatibility target,
  never a requirement. Stage 4.5 (audio) and 4.6 (shaders) are separate, not started without the user.
- **Original assets only**; **actual testing** (GameTests, real-server self-tests, real-client screenshots); **honest
  reporting** — say what was simulated, what ran for real, and what was not tested.

## Compatibility testing workflow (every release)
1. `./gradlew build runGametest` → all GameTests pass.
2. Self-tests on a fresh world: `runSelftest1` … `runSelftest6` in order (they chain through `build/selftest`), and
   `runSelftest7` (fresh, `build/selftest7`).
3. Migration: copy a world from the previous release (`docs/SERVER_GUIDE.md` lists where the test copies live), open
   it with the new production JAR on a dedicated server, read the `[migrate]` log lines, then run phase 2/4/6 checks.
4. Production dedicated server: the built JAR + Fabric API in `mods/`, `nogui`, join with a real client if available;
   otherwise say so in `docs/TESTING.md`.
5. `xvfb-run -a ./gradlew prodClientCompat` (Sodium, Iris) and the client screenshot sets.
Record every result in `docs/TESTING.md` (real numbers, date, what was skipped and why).

## Docs
`docs/MASTER_DESIGN.md`, `ARCHITECTURE.md`, `PROGRESS.md`, `TESTING.md`, `NEXT_STEPS.md`, `DECISIONS.md`,
`SERVER_GUIDE.md` (dedicated servers, backups, updates, rollback), the Creative test guides, and the id contracts
`STAGE2_CONTENT.md`, `STAGE3_CONTENT.md`, `STAGE4_CONTENT.md`, `STAGE5_CONTENT.md`, `STAGE6_CONTENT.md`; `AUDIO.md`, `CREATURES.md`, `SHADERS.md`.
Stage 6: `STAGE6_REPORT.md` (completion report), `STAGE6_PLAN.md`, `ODYSSEY_GUIDE.md`, `STAGE6_CREATIVE_TEST.md`,
`PLANETARY_PURPOSES.md` and one file per workstream (`STAGE6_ODYSSEY_INTERIOR`, `_GALAXY`, `_PROPULSION`, `_ELYSIAN`,
`_OBSIDIAN`, `_NYX`, `_DEEPSPACE`, `_INFRA`, `_AUDIT`).
