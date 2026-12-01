# Stage 6A — audit of the Stage 5 build (0.5.0-stage5 + post-release fixes)

Sources: the code, the Stage 5 test record (`TESTING.md`), and player reports since the release. "Verified" means a
real run recorded in `TESTING.md`; "unverified" means nobody has seen or heard it yet.

## State of each system
| System | State | Evidence / gap |
|---|---|---|
| Solar-system destinations (13 places) | ✅ working | Grand tour 105/105 on a fresh world, after the Stage 5 fixes |
| Viridia, Neridia, Aetheris, Vulkar | ✅ working | Halcyon round trip (phase 7h); world check counts; 11 real-client screenshots |
| Alien ecosystems | ✅ working, thin | 17 species, 19 plants (below the Stage 5 target); Halcyon wildlife never seen in a real client |
| Local flight | ✅ fixed after release | Dock-landing camera shake fixed (client/server hand-over), verified with a per-tick client/server log |
| Multiplayer spacecraft | ✅ code + mock players | Condor 6 seats, Kestrel 2; never flown by several real people |
| Landing pads | ✅ | owner/access/size checks, "bring onto pad"; GameTests |
| Orbital surveys | ✅ | GameTests + phase checks |
| Planetary power | ✅ | Battery Banks and three Stage 3 machines did not conduct until Stage 5's final round (fixed) |
| Finite oxygen | ✅ | conservation tests; no free refills found |
| Research | ✅ | crew-shared research; capstones teach routes |
| Timed travel | ✅ fixed after release | Ships were invisible in the transit lane (renderer skipped TRANSIT), fixed and verified in a real client |
| Hazards | ✅ | Jovian storms, Venus pressure, geysers, spores, void falls |
| Sound effects, music | ⚠ unverified | 153 events, 31 tracks; never heard (no sound device in the sandbox) |
| Shaders | ⚠ partly verified | Iris loads the pack; the sun drew a hard grey disc with long rays (player report). A fix is in progress in its own workstream |
| Existing spacecraft interiors | ✅ | Wayfarer 11×7×23 cell; the base the Odyssey builds on |
| Planet ores | ✅ added after release | 21 ores in 12 worlds; GameTests 97/97; not yet seen in a real client |

## Critical regressions found
None open. The three post-release reports (invisible ships in transit, dock-landing shake, sun shader) are the critical
ones from player feedback; the first two are fixed and verified, the third is being fixed in the shader workstream.

## Player-feedback checklist (brief §7)
| Topic | Finding |
|---|---|
| Confusing progression | Stage 5 hint chain covers the first habitat; late game (capstones → Halcyon) is explained in the PDA. Stage 6 adds Odyssey/galaxy guidance. |
| Unobtainable resources / broken recipes | `check_lang` 0 missing; every Stage 5 item has a recipe or drop (STAGE5_CONTENT). Stage 6 re-audits all recipes at 6J. |
| Expensive equipment, oxygen and fuel balance | Not measured with real players (NEXT_STEPS "needs a person playing"). |
| Vehicle controls / cockpit visibility | `check_cockpit` passes for every seated model; local-flight hand-over fixed. |
| Passenger transport, pad reliability | Passenger seats and pad access tested by GameTests and self-tests. |
| World generation | Halcyon and ore world checks pass; Mars biome feature order guarded. |
| Creature behaviour | Tested by GameTests (spawning, caps); not watched by a person. |
| Audio interruptions | The music director replaces vanilla music in Starhaven places; not heard. |
| Shader compatibility | See above. |
| Dedicated-server performance | Measured in Stage 4/5 production runs (TESTING.md); no many-player test. |

## Save compatibility review
- Data version 4; Stage 5 added no saved-meaning changes. Stage 6 rule: new NBT fields default safely; a changed
  meaning bumps `DataVersions` with a tested one-time migration on a copy of a Stage 5 world.
- A Stage 5 test world copy is kept for the 6J migration test (`SERVER_GUIDE.md` lists test copies).

## Dedicated server review
- Common/client split holds (Stage 5 production server + production client joined). The dev self-test shutdown spin
  (about 1 run in 4 after phase 6, vanilla `ChunkMap.processUnloads`) remains open; never seen on production servers.

## Travel state verification
- Journeys persist (`StateTicks`, `TransitFrom`, `Departure`), pause while nobody aboard is online, and resume after a
  restart (phases 3–6 and 7h). Stage 6A generalised interstellar crossings to any pair of stars (`Planets.Star`),
  keeping Sol ↔ Halcyon unchanged (20 min, 2,400 base fuel, 40 ly).

## Persistent interior architecture review
- `VesselRecord` + shell + interior cell is sound: one authority, stale shells remove themselves, interior built once.
  The Odyssey reuses it (STAGE6_PLAN.md). Limits found: interior cells are 128 wide on x (the Odyssey fits in one);
  the interior's machines need a link to the record's reserves (the Stage 6 "ship taps").
