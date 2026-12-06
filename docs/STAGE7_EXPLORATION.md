# Stage 7E — ancient exploration (public, spoiler-free)

Workstream **7E** of Stage 7 (`STAGE7_PLAN.md`, brief §34–48). ✅ = implemented, 🛠 = planned. This page follows the
**spoiler policy**: it says what kinds of ruins exist, roughly where, how the wards work and how everything was tested —
never what the great guardians look like or do, what the puzzles' answers are, where the secrets lie or what the unique
rewards are. All of that is in `docs/spoilers/STAGE7_SPOILERS.md` (section 7E) and `docs/screenshots/spoilers/ruins/`.

## What a player finds ✅
Long before us, someone built across every star system and vanished. Nothing of them lives on: no villages, no
traders, no voices — only their stone, their machines and a few lamps that still burn. Their origins stay a mystery;
the ruins tell their story through architecture alone.

- **Four tiers of ruins**:
  1. **small surface ruins** — five kinds, reasonably frequent on the worlds that have them;
  2. **complexes** — buried halls reached from a ruined entrance on the surface (two variants), and **sunken
     temples** on deep sea floors;
  3. **vaults** — larger buried complexes, less common;
  4. **great sites** — three, rare, each on one world, each guarded.
  Plus **orbital fragments** drifting in eight orbits.
- **Where**: on the existing planets and moons of all five star systems that have land or sea (20 worlds) and in eight
  orbits; never on Earth, in the Nether or the End, never in deep-space places. Density is tuned per world (see the
  census below): crowded worlds get fewer small ruins, open plains a few more; larger ruins keep clear of each other.
- **Environment shapes them**: vacuum keeps edges sharp and buries ruins in dust; storms and roots crack and overgrow
  them; ice creeps into the cold worlds' ruins; sand piles against the walls of desert worlds; sea temples are crusted
  with reef stone; the dark worlds keep more of the old lamps burning.
- **Inside**: halls with pillars and glyph friezes, side rooms (galleries, stores, labs, machine rooms, shafts,
  collapses), coffers, environmental puzzles of three kinds (observe the room, try things; no outside guide needed),
  sealed chambers, traps that always announce themselves, ancient sentinels, and per-player **reliquaries**.
- **Natural discovery only**: no scanner points at ruins and nothing marks them on a map. Clues are what you see —
  silhouettes on the horizon, odd stone breaking the ground, exhaust stacks of buried halls, a lamp burning in the
  dark. Afterwards, the Discovery Log's **Ruins** page (Stage 7I) remembers which kinds you have walked into and on
  which worlds — never where they are, and nothing about the kinds you have not found.
- **Challenges**: puzzles, damaged machinery to bring back to life, locked chambers, mechanical guardians, traps,
  platforming, hazards, and traversal in low gravity and under water.
- **Three great guardians**, each in its own great site, each with its own arena, readable telegraphed attacks with
  counterplay, and a unique reward. None is mandatory; there is no final boss.

## The ancient building set ✅ (ids are a contract)
Mined from ruins, the stone is building material like any other (every piece drops itself); everything else is crafted
from it and from what the ruins hold.

| id | how | notes |
|---|---|---|
| `ancient_stone` | mined in ruins | the base block |
| `ancient_bricks`, `ancient_tiles`, `ancient_pillar`, `ancient_glyph_stone`, `ancient_marker` | crafting or stonecutter from ancient stone | glyph stones (six glyphs) and markers (1–3 marks) change with a click of an empty hand (not inside an active ward) |
| `cracked_ancient_bricks` | smelt ancient bricks | |
| `ancient_brick_stairs/_slab/_wall`, `ancient_stone_stairs/_slab` | crafting or stonecutter | |
| `ancient_alloy_block` (Ancient Alloy Cladding), `ancient_alloy_grate` | ingot + 4 stone → 4; grate on the stonecutter | blast resistance 12 |
| `ancient_lamp`, `ancient_conduit` | with an Ancient Power Cell | lamp light 13; conduit glows when powered |
| `ancient_coffer` | 8 bricks + a chest | 27-slot storage |
| `ancient_alloy_scrap` → `ancient_alloy_ingot` | ruins, sentinels; 4 scrap + 2 titanium → 1 ingot | mends the rarest finds |
| `ancient_power_cell` | ruins (and sentinels, rarely) | wakes dead sockets; lamps and conduits |

The ruins' own mechanisms (`ancient_seal`, `glyph_dial`, `power_socket`, `sequence_tile`, `ancient_mechanism`,
`guardian_core`, `ancient_reliquary`, `vent_trap`, `crumbling_tiles`) have no items; once their ward is lifted they can
be mined like stone (they yield scrap or their stone). Entities: `ancient_sentinel` and the three great guardians;
`ancient_bolt` (a guardian's projectile). Unique reward ids: spoiler file.

## Wards: how protection works and how it is told ✅
- **What is warded**: only a ruin's **puzzle rooms**, their **sealed chambers**, and the **great guardians' arenas** —
  plus two blocks of rock round them, so nobody tunnels in beside the walls. Never a whole ruin, never the land round
  it, never a whole world, never a player's base: a ward is found through the chunk's own structure references, and
  chunks generated before 0.7 have none.
- **What a ward stops**: mining, placing blocks, pouring liquids, explosions and pistons. Opening coffers, using
  mechanisms, fighting and walking are never stopped. Creative players are not stopped.
- **How it is told**: the first time, a hint card ("Ancient Wards"); every time, an action-bar line saying why
  ("…until its mechanism is solved" / "…while its guardian stands"), a shimmer on the block and a glassy chime.
- **When it ends**: when the room's puzzle is solved or its guardian defeated — for good (saved per world in
  `data/starhaven_ruins.dat`, versioned like every Starhaven store). After that, normal rules apply.
- **Automation**: the Excavator (Stage 7G) never digs into a ruin — not inside any of its parts nor the block of
  ground round them, solved or not — through `ExcavationRules.protect` (GameTest `excavatorNeverDigsIntoARuin`).
- **Never trapped**: wards only stop changes to blocks, never movement; seals only ever open; every warded room has an
  open way out. A GameTest walks every standing place inside every warded room of every design and finds a way out on
  foot (with the seals closed, and again with crumbling tiles fallen).

## Fairness in multiplayer ✅
- A guardian wakes when someone steps into its arena, with a warning; its health scales with the players who join
  (up to four).
- If everyone in the fight dies, leaves or disconnects, the guardian returns to rest after ten seconds and the fight
  starts over (the arena's way out never closes; a guardian is never saved, so a server restart mid-fight starts over
  too).
- Every player who took part in a victory — even one who died or disconnected during it — can take **their own share**
  from the reliquary, once. One player taking theirs never takes anything from another. A player who arrives later
  can wake the guardian again at its core and earn their own share.
- Vault reliquaries are per-player too: everyone who reaches the reliquary gets their own share, once.

## New chunks only ✅
Ruins are vanilla structures: they are only started in newly generated chunks and only placed into chunks still being
generated. Nothing is ever placed into land that existed before 0.7; a ruin that would reach into old land is simply cut
at its edge. **On an existing world, go further out than you have been** (a few hundred blocks past the explored area,
more for the rarer tiers). Old worlds need no migration: the new store is created on first use.

## How it was tested
See `docs/TESTING.md` (Stage 7E) for the dated numbers: GameTests, the `runRuinsCheck` census and generation costs,
the `runEncounterCheck` fights on a dedicated server, and the client screenshots (public set:
`docs/screenshots/stage7_ruins/`).

## Commands
```bash
python3 tools/data/generate_stage7_ruins.py               # structures, sets, tags, loot, recipes, text, advancements
python3 tools/art/generate_textures_stage7_ruins.py       # the building set, mechanisms, items + contact_sheet_stage7_ruins.png
python3 tools/art/generate_ancients.py                    # sentinel and guardian models (previews of the guardians: spoiler folder)
python3 tools/audio/generate_audio_stage7_ancient.py      # 50 synthesised sounds + sounds.json + subtitles
./gradlew runRuinsCheck         # census, sample generation, wards, MSPT (fresh world, build/ruinscheck, port 25790)
./gradlew runEncounterCheck     # the three guardians fought by two scripted players (build/encountercheck, port 25791)
xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runRuinsShots   # screenshots (copy build/ruinscheck/world to
                                # build/ruinsshots/saves/ruins, ruins-positions.txt + marker file ruins-shots beside it)
```
