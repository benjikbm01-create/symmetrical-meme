# Stage 7 — The Exploration & Discovery Update: plan

Version `0.7.0-stage7`. Brief: depth, exploration, equipment and visual quality on the existing five star systems.
No new planets or major spacecraft. ✅ = done, 🛠 = in progress/planned. Final state goes to `STAGE7_REPORT.md`.

## Rules that hold for every workstream
- Everything in CLAUDE.md (finite oxygen/fuel/power, no unloaded/offline production, no permanent chunk loading, no
  remote management, no automated interplanetary transport, common code never touches client classes, never rename or
  remove registry ids, versioned migrations tested on copies, original assets, honest testing).
- Stage 7 exclusions: no new planets/star systems, no new major spacecraft, no NPC crews, no living civilizations,
  merchants or settlements, no companions, no taming or rideable creatures, no mandatory quests/story, no artifact
  slots, no energy guns, no final boss, no strict planet order, no spacecraft maintenance or breakdowns.
- **Spoiler policy:** boss appearances and attacks, secret rooms, puzzle solutions, rare structure designs and locations,
  unique boss rewards and hidden outcomes are never written in public docs, reports or the public screenshot set.
  They live only in `docs/spoilers/STAGE7_SPOILERS.md` (clearly marked) and `docs/screenshots/spoilers/`.
- **GUI rule:** every new or redesigned screen follows `docs/STAGE7_GUI.md` (full-screen, adjusted to GUI scale, text
  never unreadable and never leaves its box, checked automatically).
- **Model rule:** machines follow `docs/STAGE7_MACHINE_MODELS.md`; representative models approved in-game first.
- Commit locally; the lead pushes only with the user's authorization.

## Checkpoints
| | Checkpoint | Scope |
|---|---|---|
| 7A | Fixes and balancing | ✅ audit, critical bugs, breathing sounds removed, audio mix, Complementary, Distant Horizons fixes, vehicle seats/cameras, survival balance |
| 7B | Visual overhaul | ✅ GUI framework + pilot (Oxygen Generator, Fabricator, Navigation; text check, see STAGE7_GUI.md); representative models (Battery Bank, Oxygen Generator, Fusion Reactor, Wind Turbine, Fabricator) reviewed in-game, then every machine; textures; animations tied to real state; collisions/placement; GUI redesign pilot then all screens |
| 7C | Planetary purposes | ✅ destination audit, weak destinations (Enceladus, staging orbits), geology, mining variety, renewables, orbital specialisation |
| 7D | Equipment | ✅ 6 craftable families (35 items: tools, swords, armour) from planetary materials + a suit-sealing kit; vanilla enchanting/anvil/Mending/trims; recipes taught when the material is picked up; armour seals for vacuum only with a spacesuit piece (DECISIONS 79); details in the spoiler doc only |
| 7E | Ancient exploration | ✅ ruins in four tiers (small, complexes and sunken temples, vaults, three great sites) and orbital fragments on 20 worlds and 8 orbits, three puzzle kinds, sentinels, traps, wards (protection) until completed, per-player reliquaries, ancient building set, 3 great guardians (spoilers only in `docs/spoilers/STAGE7_SPOILERS.md`; public: `STAGE7_EXPLORATION.md`) |
| 7F | Wildlife, farming, cooking | ✅ creature audit and balance of temperaments, drops, Overworld alien farming, foods, galley, potions, discovery log |
| 7G | Industry and automation | ✅ 7 machines (Crop Harvester, Excavator, Transfer Node, Sorting Hub, Storage Vault, Induction Furnace, Auto-Fabricator), local only, power-drawing, loaded-only; the Excavator never digs placed blocks; fusion pellets rebalanced (DECISIONS 81–83); exploit GameTests; see STAGE7_AUTOMATION.md |
| 7H | Habitats and stations | ✅ hand-built rooms of any shape (7 construction blocks; an Atmosphere Controller seals them and finds leaks), 3 furniture blocks, room purposes with base-only bonuses (quarters, laboratory, workshop + repair bay, greenhouse, observation deck), solar flares and meteor showers (warned, shelter by preparation, only where players are, never break bases, game rule), Odyssey lighting themes (DECISIONS 84–87); see STAGE7_HABITATS.md |
| 7I | Progression and usability | ✅ recipe unlocking (every crafting/cooking/stonecutting recipe joins the recipe book by its own ingredient; Fabricator padlocks audited), advancements for every Stage 7 system (10 new, tree checked by GameTest), discovery tracking (Discovery Log "Ruins" page: tiers and worlds found, never where), first-time hints for 7C/7D/7F potions/7G, handbook chapter "Recipes and progress" (DECISIONS 94–95; see STAGE7_PROGRESSION.md); searchable guide and in-game config (Mod Menu) were done in 7B GUI-all |
| 7K | Spacecraft movement (player amendment) | ✅ local flight replaced by ground maneuvering, pad-to-pad transport, orbital repositioning; launch countdown, derelict hops (`STAGE7_AMENDMENT_FLIGHT.md`; DECISIONS 89); not yet tuned by a person playing |
| 7J | Integration and release | ✅ bug list (state sync, lights, centring), radiation removed (player request), GameTests 303/303, self-test chain 1–8b on fresh worlds, deep-space check, migration of two 0.5.0 world copies, production dedicated server + client, Sodium/Iris; report `STAGE7_REPORT.md`. Not played by a person yet |

## Release (2026-12-06)
`release/starhaven-0.7.0-stage7.jar` is the final 0.7.0 build (it replaces the interim build pushed earlier the same day):
every checkpoint above, the flight amendment, the sky fixes and radiation removal. Completion report:
`STAGE7_REPORT.md`. The remaining art (models, textures, animations) comes from the external artist (`docs/assets/`).
Stage 8 waits for the player's feedback on Stage 7.
