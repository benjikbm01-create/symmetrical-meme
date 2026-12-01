# Stage 5 — The Frontier Update: completion report (0.5.0-stage5, 2026-12-01)

**Deliverables**
- `release/starhaven-0.5.0-stage5.jar`: the mod (Minecraft 1.21.1, Fabric API 0.116.x; 63 MB, most of it audio).
- `release/StarhavenShaders-0.5.0-stage5.zip`: the optional Iris shader pack (`docs/SHADERS.md`).
- Player guide: `docs/STAGE5_CREATIVE_TEST.md`.
- Server guide (install, update, rollback): `docs/SERVER_GUIDE.md`.
- Everything is committed locally on `claude/bold-maxwell-qebtye`. Nothing was pushed. Stage 6 was not started.

No world reset is needed. Existing worlds load unchanged: no saved meaning changed, no `[migrate]` lines, and data
version 4. This was tested on copies of a Stage 4 world, both on a dev server and on a production server with a
production client.

## What is in the game (✅ = implemented and exercised by a test in `TESTING.md`)
| Area | Result |
|---|---|
| Revitalised solar system | ✅ Each world has a power or resource reason to build: vent power on Europa, geothermal on Venus and Vulkar, wind on Mars, Titan and Aetheris, geyser taps on Enceladus, tidal power on Neridia; regolith oxygen on the Moon; Venus/Titan polymer; cryogenic superconductors; asteroid iridium → alloy. Four industry machines, five materials, no factory chains. |
| Recovery Beacon removed | ✅ The id is kept. Using one salvages it into its parts; it has no recipe and is hidden from the creative tab. |
| Oxygen onboarding, honest pressure | ✅ A 7-step first-habitat guide (hints and advancements). The HUD names the habitat's state; a habitat is breathable from 30 % air. |
| Landing pads | ✅ Owner and access (public / crew / private) and size checks. A busy pad means landing beside it, and "bring it onto the pad". Decorative pad blocks. |
| Orbital surveys | ✅ Orbital Survey Scanner (Moon, Mars, Europa, Titan, Viridia sites on the PDA map). |
| Local manual flight | ✅ Arcade flight inside one dimension: G/L keys, fuel, auto-landing on pads. Interplanetary travel stays destination-based. |
| Timed journeys | ✅ 20 s to orbit, 1 min to the Moon, ~3 min to Mars, 8–12 min to the outer planets, 30–60 s between moons, 20 min to Halcyon. Better engines are faster. Journeys run server-side through a transit lane, are saved, pause while nobody aboard is online, and show an ETA. |
| Multiplayer | ✅ Passengers (Kestrel 2 seats, Condor dropship 6); crews share research and survey finds and use crew pads. 🛠 No expedition cruiser. |
| First alien star system | ✅ Halcyon: orbit plus Viridia (breathable jungle, food), Neridia (ocean, fuel stop), Aetheris (floating islands, wind, crystal), Vulkar (volcanic, geothermal, rhenium). Survey-probe wrecks and Halcyon Survey research. |
| Creatures | ✅ 17 original species (5 on Europa, 12 on Halcyon) on a reusable creature architecture. They are scannable, spawn naturally and are never saved unloaded. Below the 25–35 target: quality was put first. |
| Plants | ✅ 19 Halcyon plants and crops. Below the 40–60 target. |
| Dynamic hazards | ✅ Jovian radiation storms, Venus pressure by altitude, Enceladus geysers; the Spore Hollows are allergenic, and Aetheris has falls into the void. |
| Habitats | ✅ Elevator Pads; honest airlock states. 🛠 Hangars (DECISIONS 51). |
| Food and hydroponics | ✅ Space Rations; Viridia sunpod (food) and threadleaf (fibre) crops grow in trays. |
| Capstones | ✅ Deep-Space Relay, Interstellar Navigation Array, Interstellar Drive. 🛠 No cruiser. |
| PDA handbook | ✅ 54 chapters (systems and places), with scrolling. |
| Audio (4.5) | ✅ Breathing, vacuum muffling, ambience, vehicle loops, creature kit, 31 music tracks (88 min, 13 new), a continuous music director and audio settings. Never heard: there is no sound device here. |
| Shaders (4.6) | ✅ Starhaven Shaders: Low/Balanced/Ultra, a profile per dimension, macOS-safe GLSL (checked by the packager, never run on macOS). Known issues: Overworld clouds, a horizon band. |
| Visuals | ✅ Overworld sky overhaul (lit Moon with the real phase, Milky Way, planets, rain); Halcyon skies; planets fade correctly into a daylit sky. |
| User-reported UI fixes | ✅ Shipyard, Navigation, Docking Port, Selkie steering and buoyancy (`NEXT_STEPS.md`). |

## Counts (measured from the code and data)
| Count | Value |
|---|---|
| New blocks | 50 |
| New items | 17 (not counting block items) |
| New entities | 18 (the Condor and 17 species) |
| Advancements added | 11 |
| Hint cards added | 20 |
| New translation keys | 644 (1,933 in total) |
| Sound events | 153 in total |
| Music tracks | 31 in total |
| GameTests | 83, all passing |

## Tests (details and real numbers in `TESTING.md`)
| Test | Result |
|---|---|
| GameTests | 83/83 |
| Survival self-tests, fresh world, phases 1–6 | 149/149 |
| Grand tour plus the road to Halcyon | the final run is recorded in `TESTING.md` |
| Halcyon round trip on its own (relay → route → jump → Viridia → home) | all passed |
| Migration of a Stage 4 world copy | dev 5/5; production server 0 errors; a production client joined |
| Production client | Sodium + Iris + shader pack loads on the 0.5 JAR |
| Real-client screenshots | 35 (Overworld sky, every Stage 5 screen at GUI scale 2/3, Halcyon) |

**Bugs found by this testing and fixed**
- Battery Banks and three other Stage 3 machines never conducted power.
- Origin sites were missing at negative coordinates (Stage 4).
- A creature model broke every production client.
- Planets showed as black discs in daylit skies.
- Mercury habitats needed Jupiter-only radiation lining.
- Orbital research sites lay beyond the suit tether.
- Several harness problems in the self-tests.

## Not done or not verified
- Hangars and an expedition cruiser (🛠).
- The creature and plant counts are below the brief's targets.
- Nobody has heard the audio.
- The shaders have not been run on macOS, Windows or a real GPU, and not with the Overworld or Halcyon skies on 0.5.
- No session with several real people.
- No GUI scale 1 or 4 screenshots.
- No performance test with many players.
- Halcyon wildlife has not been seen in a real client.

The full list, with what needs a person playing, is in `NEXT_STEPS.md`.
