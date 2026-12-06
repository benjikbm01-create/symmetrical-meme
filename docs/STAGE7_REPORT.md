# Stage 7 — completion report (0.7.0-stage7, 2026-12-06)

Spoiler policy: this report says what kinds of things exist and how they were tested. It never describes the great
guardians, puzzle answers, secret places, unique rewards or the 7D equipment families. Those are only in
`docs/spoilers/`.

**Deliverables**
- `release/starhaven-0.7.0-stage7.jar` — the mod. Minecraft 1.21.1, Fabric Loader ≥ 0.16, Fabric API 0.116.x;
  87,971,846 bytes; sha256 `b09449f9ffc8993f862cd90d9a02db7ab88bcfb31055516e02bbc93f696faf91`.
- `release/StarhavenShaders-0.7.0-stage7.zip` — the optional Iris shader pack. Its content is identical to 0.6.0 (same
  sha256 `1ad70ce0…0207a5`); it is renamed only so the version matches.
- Guides: `docs/ODYSSEY_GUIDE.md`, `docs/SERVER_GUIDE.md`, the PDA handbook in game (new chapters for every Stage 7
  system). Workstream pages: `STAGE7_AUDIT`, `STAGE7_MATERIALS`, `STAGE7_EXPLORATION`, `STAGE7_WILDLIFE_FOOD`,
  `STAGE7_AUTOMATION`, `STAGE7_HABITATS`, `STAGE7_PROGRESSION`, `STAGE7_GUI`, `STAGE7_AMENDMENT_FLIGHT`.
- Pushed to `claude/bold-maxwell-qebtye` at the player's request. Stage 8 has not been started: it waits for the
  player's feedback on Stage 7.

**Versions used for the release tests**: Minecraft 1.21.1 · Java 21 · Fabric Loader 0.16.14 (production server) and
0.19.2 (production clients, development) · Fabric API 0.116.18+1.21.1 · Loom 1.13.6 · optional: Sodium 0.8.13, Iris
1.8.14-beta.1, Distant Horizons 3.3.3.

**Updating**: no world reset. Worlds from 0.5.x, 0.6.0 and the interim 0.7.0 build load and convert once (data version
8; `[migrate]` lines in the log). Make a backup first (`SERVER_GUIDE.md`). A world opened by 0.7.0 must not be opened by
an older version again.

## What changed for players (✅ = implemented and exercised by a test in `TESTING.md`)
| Area | Result |
|---|---|
| 7A fixes and balance | ✅ An audit of all 0.6.0 content (`STAGE7_AUDIT.md`): every survival item is obtainable, every place is reachable and has a way home, the breathing sounds are retired, the audio mix is reworked, Complementary and Distant Horizons sky fixes are in, and vehicle seats and cameras are fixed. Planet lighting no longer shows terminator artefacts. |
| Radiation removed (player request) | ✅ No dose, sickness, HUD line or PDA gauge, and no shielding gate for Jupiter. Solar flares now only knock solar panels offline for 90 s. Old radiation gear is retired, not deleted: using it salvages it into its full cost. On first login, old worlds refund a fitted module and convert Radiation Ward potions and arrows (DECISIONS 110–114). |
| 7K spacecraft movement (player amendment) | ✅ Manual local flight is gone. A landed ship can only manoeuvre (a low hover within 24 blocks of its landing spot). Longer moves are pad trips to established pads or orbital repositioning. Launches have an abortable countdown. Every move is destination-based, timed and server-authoritative (DECISIONS 89). Not yet tuned by a person playing. |
| 7B GUI | ✅ Every Starhaven screen uses one layout framework: full-window panels, icons and gauges, tabs, scrolling lists and maps. It works at GUI scales 1–4 and from 854×480 to 2560×1440. A text check of all screens found 0 overlaps, clipped or unreadable labels. There are accessibility settings: larger text, high contrast and reduced motion (no launch or landing camera shake). The HUD hint card and vessel panel moved to the top centre. |
| 7B models and art | Partly done. Shaped models exist for the five pilot machines and the 7G/7H blocks. The player then moved the remaining models, textures and animations to an external artist. Every ship, vehicle, machine, creature and block texture now has a written specification and a batch with references (`docs/assets/`, batches b01–b21 and t01–t18). The art arrives in later deliveries; the import tools are ready. |
| 7C planetary purposes | ✅ A purpose for each weak destination (Enceladus, the staging orbits). Geology features and mining variety, renewables, orbital specialisation (the Orbital Collector, Helium-3), and planetary materials, each with at least two recurring uses, checked by a GameTest (`STAGE7_MATERIALS.md`). The scanner recognises landforms. |
| 7D equipment | ✅ Six craftable families of tools, swords and armour, made from planetary materials, plus a suit-sealing kit. They work with vanilla enchanting, anvils, Mending and trims. Recipes are taught when you pick up the material. Details are only in the spoiler document. |
| 7E ancient exploration | ✅ Ruins in four tiers on 20 worlds and 8 orbits: small surface ruins, buried complexes and sunken temples, vaults, and three great sites. There are also orbital fragments. Three kinds of puzzle, sentinels and traps; ruins are protected until completed; reliquaries are per player; an ancient building set; three great guardians. The public page is `STAGE7_EXPLORATION.md`. |
| 7F wildlife, farming, cooking | ✅ An audit of all 40 species, with balanced temperaments and drops, and two new hunters. Alien crops and saplings grow in the Overworld. New foods and a Galley, alien potions brewed in a vanilla Brewing Stand, and a Discovery Log. |
| 7G automation | ✅ Seven local machines: Crop Harvester, Excavator, Transfer Node, Sorting Hub, Storage Vault, Induction Furnace and Auto-Fabricator. They draw power, pause when unloaded and have no tiers. The Excavator never digs placed blocks. Exploits are checked by GameTests. |
| 7H habitats and stations | ✅ Hand-built rooms of any shape: an Atmosphere Controller seals a room and finds leaks. Room purposes give base-only bonuses (quarters, laboratory, workshop and repair bay, greenhouse, observation deck). Solar flares and meteor showers are warned in advance, happen only where players are, never break bases, and have a game rule. The Odyssey's lighting is reworked. |
| 7I progression | ✅ All 130 crafting, cooking and stonecutting recipes that were missing from the recipe book now unlock from their own ingredients. 10 new advancements cover every Stage 7 system, with the tree checked by a GameTest. The Discovery Log has a "Ruins" page (tiers and worlds found, never where). There are new hints and the handbook chapter "Recipes and progress". |
| 7J bug list | ✅ 39 animation states the server knew are now sent to clients (block states, update tags, block events). The Odyssey's port and starboard lights were fixed, and the Skylark and Condor are drawn centred on their pads. Also fixed: the rover mast, jetpack flames seen by other players, Moon ilmenite near the surface (3,517 → 168 blocks in the census), and handbook sources. |
| Fixed during release testing | ✅ After a landing, stepping out of a shuttle within 30 s pulled you back into the seat once, from up to 128 blocks away; this is fixed. Scanning a landform's rock now also records its mineral. Boarding the Odyssey works from the airlock: the hull is clickable from any side. |

## Release testing (all on 2026-12-06; details and numbers in `TESTING.md`)
| Test | Result |
|---|---|
| GameTests | **303/303** on the final tree |
| Id contract | `check_ids.py`: every id shipped in 0.5.1, 0.6.0 and the interim 0.7.0 is still registered |
| Text and assets | `check_lang.py` 0 missing keys · `tools/assets/test_assets.py` OK · asset manifest 0 errors |
| Self-test chain, fresh worlds, dev dedicated servers | phases 1–6, 7 (grand tour of every Sol destination), 8 and 8b (the Odyssey with two players, then after a restart): **0 failures**, 299 PASS lines |
| Deep-space check | 56 PASS, 0 FAIL (every site generated and matched with its plan) |
| Migration | Two copies of real 0.5.0 worlds, **8/8 each**. Old radiation gear was written into one save first; it converted exactly once, and a second start produced no `[migrate]` line. `world_summary.py` before and after showed no data lost. |
| Production dedicated server | Release JAR with Fabric API, `nogui`. Ready in 10.3 s. All 35 Starhaven dimensions generated from the console; tick time afterwards: mean 0.6 ms, P99 1.3 ms; no Starhaven error. A production client joined, and its HUD and tooltips were screenshotted on the Moon. |
| Sodium + Iris | Production client, 60 mods: an old test save loaded and migrated (7 `[migrate]` lines), the sky drew, no Starhaven error |

**Not tested**
- **No person has played Stage 7.** 7K movement, the boss fights' difficulty and the overall balance are unjudged by a human.
- **Sound** has never been heard (no audio device).
- **Real GPU:** every client ran on Xvfb with software GL.
- **Distant Horizons and shader packs** were run in the 7A sky matrix earlier today, not repeated on this exact JAR.
- **Migration from 0.6.0:** no real 0.6.0 save was migrated. That path changes only spacecraft data, which the 7K migration GameTests cover.
- **The Radiation migration** was tested on a real world, but the gear in it was written in by a script.
