# Stage 7A — existing-content audit (Part II §5)

Legend: ✅ fixed or verified · 🛠 open (with the workstream it belongs to). Real results and dates are in `TESTING.md`
("Stage 7A"); balance numbers in `BALANCE.md`. Scope: the 0.6.0 content as merged at `0.7.0-stage7`. What was checked
by a test, what by reading code, and what not at all is said for each line.

## How it was audited
| Check | Result | How |
|---|---|---|
| Unobtainable items, progression gates | ✅ 483 Starhaven items, 475 survival items, **0 unobtainable**, every milestone reached (Earth round −1 … Erebus round 14) | GameTest `ProgressionGameTests` (real data: generators, loot tables, recipes, travel rules), `build/gametest/progression-report.txt` |
| Registry ids kept | ✅ "every id shipped before is still registered" against both `starhaven-0.6.0-stage6.jar` and `0.5.1` | `tools/check/check_ids.py build/gametest/registry-ids.txt release/…` |
| Missing translations | ✅ 0 missing keys | `tools/check/check_lang.py` |
| Every place reachable and every way home | ✅ all 46 places connected to Earth both ways by legs some class can fly; only Saturn orbit/Titan → Venus need staging | new GameTest `BalanceReport` (asks `Travel.routeProblem` itself) |
| Sound definitions | ✅ every registered sound defined, every file present; the retired breath events silent | `Stage6AudioGameTests` (+ new `breathingSoundsRetired`), `generate_audio_stage5.py --verify` → VERIFY OK |
| Whole GameTest suite | ✅ 192/192 (one known-flaky test made deterministic, below) | `./gradlew runGametest` |
| Regression after the changes | see TESTING.md: `runSelftest7h`, `runSelftest8`, `runSelftest8b` | dedicated dev servers, fresh worlds |
| Worldgen (ores, wildlife, sites per world) | not re-run in 7A: no worldgen code changed; last real runs are the 6J checks (TESTING.md) | — |
| Multiplayer | code review only (below); no session with several people | — |

## Free oxygen, fuel or power — every path read (✅ no free source found)
Rule: oxygen, fuel and power are only moved, never created, except by a machine that uses something up.
| Path | Where | Finding |
|---|---|---|
| Sitting in a ship (Skylark, Kestrel, Condor — every seat) | `Breathing.air` → COCKPIT only while `ship.oxygen() > 0`; `SurvivalTicker` takes 1 O₂/s per occupant from the cabin; suit top-ups go through `OxygenTransfers.toPlayer` (moved) | ✅ entering a craft creates nothing; an empty cabin = you breathe from the suit (`craft_no_air` hint) |
| Rover, exosuit, Selkie cab | `VehicleEntity.lifeSupport()` = battery > 0 **and** oxygen > 0; 1 O₂/s per occupant | ✅ |
| Wayfarer / Odyssey interior | VESSEL only while `lifeSupportOnline()`; `Vessels.tick` / `Odysseys` take 1 O₂/s per person plus life-support energy; electrolysis takes water + 40 E per O₂ | ✅ (GameTest `odysseyConservation`) |
| Habitats, shelters | breathed per person per second from the habitat / shelter supply; habitats never refill suits | ✅ |
| Docks, pads, taps, hub service | move from the network/tanks into the craft (`DockingPortBlockEntity`, `BayService`, `OxygenTapBlockEntity`) | ✅ (`hubServicesOnlyFromTheStationsTanksAndGrid`) |
| Old craft without a data version | Skylark/vehicle `readAdditionalSaveData` half-fills the reservoir **once** for pre-Stage-4 data; every save writes `StarhavenDataVersion`, packed vehicle crates keep it | ✅ no pack/unpack refill loop |
| Kits | a new vehicle kit is delivered half charged (energy, not air); a new ship's cabin is empty | ✅ by design (documented) |
| Portable Power Cell | crafting makes an 8,000 E single-use cell (consumes copper, redstone, iron), vehicles only | ✅ by design, like the Oxygen Candle |
| Fuel tanks, canisters, jetpack | canisters are consumed when poured; tank → canister takes 100; jetpack refills need room for 200 | ✅ |
| Breathable worlds | Earth, Viridia, Aurora: breathing the air refills nothing; the Oxygen Generator compresses air there (power) | ✅ |

## Fixed in 7A
| | Finding | Fix |
|---|---|---|
| ✅ | **Breathing sounds** (player request): continuous suit breathing, inhale/exhale takes, breathing driven by walking and sprinting, breathing in vehicles and ships | removed completely; ids kept silent and vetoed from every source; any still playing stopped on world change (DECISIONS 72, AUDIO.md) |
| ✅ | **Oxygen warnings fired late** wherever breathing is faster (30 s / 10 s left in heat or cold, 24 s / 8 s in a cold storm; none at all after a rate rise until the critical crossing) | warnings at 60 s / 20 s of air at the current rate; the message shows the real time (DECISIONS 74) |
| ✅ | **Repetitive sounds over the music**: exosuit jump jets (five stacked copies), rover drive, base drills | lowered at the source (DECISIONS 73, AUDIO.md mix table) |
| ✅ | **Flaky GameTest** `alienCropsGrowOnTraysAndSoil` (60 random ticks: ≈ 10 % chance of no growth; failed again in the first 7A run) | 300 random ticks (test only; growth rules unchanged) |
| ✅ | Audio log could not show tick-driven loops starting, so "no breathing" could not be proven | every Starhaven sound start is logged with `-Dstarhaven.audiolog=true` (`[loop]` marks loops) |

## Open (🛠) — not critical for ordinary survival
| Finding | Evidence | Belongs to |
|---|---|---|
| A crossing between stars costs less fuel than Mars or Saturn (Wayfarer from Earth orbit: Halcyon 1,536, Nyx 2,578; Mars orbit 4,320, Saturn orbit 5,973) | `BalanceReport` | design decision with players (BALANCE.md §9) |
| Fusion pellets make late-game power and, via the Atmospheric Processor, fuel almost free (one pellet = 4 M E = 500 canisters) | constants in `FusionReactor`, `InfraContent`, `AtmosphericProcessorBlockEntity` | 7G industry |
| The HUD's O₂ time counts units as seconds (wrong by ×2–2.5 in heat, cold, storms) | `Oxygen.time` in the HUD | GUI redesign |
| The jetpack's burn is reported by the client (`Jetpack.burn`): a modified client could fly without fuel | code review | anti-cheat, low priority (needs a modified client) |
| Per-player hazard maps (`NyxContent.EXPOSED`, `TempestStorms.CHARGING`) are cleared when the hazard ends, not on disconnect: a few bytes per player who left mid-hazard | code review | cleanup, harmless |
| Several real people on separate machines; a 100 % interstellar journey; audio heard by a person | NEXT_STEPS | needs people |
| Worldgen/ore/wildlife checks not re-run in 7A (no worldgen change) | — | 7J release round |
