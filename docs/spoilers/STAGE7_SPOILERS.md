# ⚠ SPOILERS — Stage 7 secrets (not for players)

This file holds what the Stage 7 spoiler policy (`docs/STAGE7_PLAN.md`) keeps out of the public docs: rare structure
designs and locations, hidden rewards. Each workstream adds its own section.

## 7C — the staging orbits' derelict satellites (`geology.OrbitalWreck`)
- **Where**: lunar, Mars, Halcyon, Elysian, Obsidian and Nyx orbit; one try per chunk at 1 in 48 (`rarity_filter`), never
  within 96 blocks of the line of station slots (x = n × 2048, z = 0); height station level ± 50 (y 50..150). In old worlds
  too (their new chunks).
  Measured: 7 wrecks per 361 generated chunks in each orbit (`runGeologyCheck`).
- **Design**: a 3×3×3 bus of derelict hull with corner panels in the orbit's accent (lunar/Halcyon weathered panel, Mars and
  Obsidian scorched hull, Elysian livery hull, Nyx derelict hull), one face blown open (2 blocks), a barrel inside facing
  the hatch, an emergency light on top (light 6: how it is spotted), a dead console at the back, one whole solar wing of
  rusted grating (3–5 long, 2 high) and one snapped wing bent down, 2–4 loose debris blocks.
- **Loot** (`loot_table/chests/orbital_wreck_<orbit>`): 2–3 rolls of salvaged components (2–5), circuit boards (1–2), lunar
  ice crystals (1–3), titanium (1–2), a photovoltaic wafer; plus one roll of the orbit's own (1–3): lunar raw ilmenite,
  Mars raw hematite, Halcyon aether crystal, Elysian windglass shard, Obsidian raw ferrite, Nyx cryo crystal — or 1–2
  Helium-3 Cells (weight 1 in 4).
- Screenshots: `docs/screenshots/spoilers/geo_*_wreck.png`.

## 7E — ancient exploration: everything a player should discover alone

Code: `com.starhaven.ancient` (designs in `ancient.ruin.RuinDesigns`, `Complexes`, `GreatSites`). Model previews of
the guardians: `docs/screenshots/spoilers/ruins/ancient_preview_*.png`; in-game shots in the same folder.

### Where the ruins are (structure sets, chunks spacing/separation; `tools/data/generate_stage7_ruins.py`)
| tier | worlds | spacing |
|---|---|---|
| small (shrine, watchtower, half-buried dome, monolith ring, broken engine) | Moon, Mars, Mercury, Venus, Europa, Titan, Enceladus, Viridia, Aetheris, Vulkar, Zephyria, Aurora, Pelagia, Ferrus, Tempest, Infernum, Noctis, Glacius, Umbra | 9/3 (Moon, Mars 8/3; Aetheris 7/2; Enceladus, Infernum 11/4; Pelagia 12/4) |
| orbital fragment (a quarter-arc of a vast broken ring with a pod) | lunar, Mars, Jupiter, Saturn, Halcyon, Elysian, Obsidian, Nyx orbit | 12/4, never within 96 + 12 blocks of the station line |
| complex / research facility (buried; pavilion + stair + hall + 2 wings + puzzle room + sealed vault) | Moon, Mars, Mercury, Titan, Viridia, Aurora, Ferrus, Glacius | 22/7 |
| sunken temple (sea floor ≥ 16 deep) | Neridia, Pelagia | 20/6 |
| vault (two puzzle rooms in a row, pit crossing, hidden closet) | Moon, Vulkar, Tempest, Noctis, Umbra | 32/10 |
| great site | **Bastion** (Mars), **Hollow Temple** (Viridia), **Orrery Citadel** (Jupiter orbit) | 40/12 (citadel 24/8) |

A ruin keeps clear (by placement arithmetic) of its world's larger ruins: small 3 chunks, complex/sunken 5, vault 6.

### Secrets of the small ruins
- **Shrine** and **monolith ring**: a cracked tile beside the altar (shrine) or at the centre of the glyph floor
  (monoliths) hides a 3×3 chamber below with a coffer and a dead lamp. Nothing marks it but the crack.
- **Watchtower**: the coffer is on the middle floor, reached by the ladder on the back wall.
- **Dome**: a sentinel sleeps inside in half of them.
- **Engine**: the salvage coffer by the core housing holds the `engine` table (more scrap and power cells).
- A monolith in a ring sometimes still burns (palette lit-lamp chance × 3) — a mystery with no explanation.

### Puzzles (solutions)
- **Dials**: three glyph dials on the puzzle room's left wall, each above 1/2/3 carved marks. The answer is on the
  hall's walls: three glyph stones each above the same number of marks, each lit by a still-burning lamp. Set dial *n*
  to the glyph above *n* marks. (Sunken temple: the three clues are over three of the four arches, the dials on three
  pillars, the seal is the floor in the middle — it opens down into the sanctum.)
- **Sequence**: four glyph tiles in the floor (cyan ring, amber triangle, violet chevrons, green gate). While someone
  stands in the room idle for 5 s (or uses the mechanism) the tiles light one by one with a tone each (4 steps in a
  complex, 5 in a vault; never the same tile twice in a row). Walk the tiles in the same order; a wrong tile buzzes,
  smokes and the sequence replays soon after.
- **Power**: three dead sockets on pedestals; Ancient Power Cells are in "cradle" coffers elsewhere in the same ruin
  (complex: one in each wing room + two in the hall; vault: pit ledge, gallery end, two in the hall corners; citadel:
  one in each of the three ring pods, one torn open to space, and a spare by the gate room door). There is always at
  least one spare. Cells are also rare loot elsewhere (sentinels 8 %, most chest tables).
- Vaults: the first room is always dials; the second sequence or power.
- **Hidden closet** (vault): behind two cracked bricks in the east gallery's right wall, a coffer with vault loot.
- **Pit crossing** (vault, west): five stepping pillars over a 4-deep pit; the middle one is a crumbling tile. Ladders
  at both ends bring you back up; a coffer lies at the bottom.

### Traps
- Scorched vents: in machine rooms (a row across the doorway) and the Bastion's long hall (two rows down the middle; the
  sides are safe). Hiss 24 ticks (steam), burst 20 ticks (3 damage per half second, shove up), rest 40.
- Crumbling tiles: collapse rooms (over a 3-deep pit with a ladder and a coffer) and the pit crossing.

### The three great guardians (appearance, attacks, counterplay)
All: woken by a survival/adventure player entering the arena (60-tick rumble), co-op health ×(1 + 0.6 per extra player,
up to 4), boss bar, never leave the arena (teleported back), reset after 200 ticks with nobody alive inside, never
saved. Armour drops to 0 while "exposed". Damage types `ancient_crush` / `ancient_shockwave` bypass shields (the counter
is to move); spins, bites and projectiles are blockable.

1. **The Bastion Engine** (Mars, the Bastion: a ring of six leaning fins round a sunken gate with a glyph lintel; a
   five-wide grand stair 18 down to a sequence gate room, a long vented hall with two sentinels, then a domed round
   hall of radius 12 with four cover pillars and a dais). A 3.7-block walking machine: stone-armoured hips, stout legs,
   a broad back with two exhaust stacks, front chest plates over a glowing cyan core, a helm with an amber eye slit,
   huge alloy fists. Health 300, armour 12/toughness 4.
   - *Slam* (24-tick wind-up: right arm climbs overhead, red dust ring of radius 2.6 marks where you stood when it
     began): 14 crush damage in the ring. Step out. Then *stuck* 34 ticks (26 in phase 2), chest plates open: hit it.
   - *Shockwave* (after two slams; 30 ticks: crouch, arms out, sparks round it, deep hum): a cyan ring along the floor
     from 1.5 to 14 blocks at 0.6 b/t; 8 damage to anyone on the ground when it passes. Jump it. Then *vents* 24 ticks
     open.
   - *Spin* (anyone within ~4 blocks; 16 ticks: arms out, orange ring of 4.6): 9 damage, blockable. Shield or back off.
   - *Call* (once, at half health): two sentinels rise at the arena's sides.
   - Phase 2 (≤ 50 %): shorter pauses and openings.
2. **The Hollowmaw** (Viridia, the Hollow Temple: a four-tier stepped pyramid, overgrown, with a roofed shrine on top;
   inside, a 22-step stair down to a clue hall, the dial puzzle, then 12 more steps into the Nest — an uneven cavern of
   radius ~12–15 with root pillars, broken temple columns and lamps that still burn at its edge). A 6-block segmented
   burrower: armoured dark-green plates with glowing lime seams, a huge brow, two bone mandibles, a glowing throat,
   short claws down its length. Health 260, armour 8.
   - *Burrow* (roar, 16 ticks of digging — still hittable — then under the floor, out of reach for 30 ticks): picks the
     nearest player's spot 24 ticks before it bursts out there (dust, cracking floor, green ring of 2.4, rumbles):
     12 crush damage and a launch. Move off the marked spot. Then *dazed* 34 ticks, guard down.
   - *Spit* (18 ticks: rears back, throat glows, gurgle): 3 globs in a fan (5 in phase 2), 5 damage and slowness,
     slow and arcing — sidestep or block.
   - *Lunge* (within 5.5 blocks; 12 ticks: head back, jaws wide; aim locks after 8): an 8-tick dash, 10 damage,
     blockable.
   - Phase 2 (≤ 40 %): burrows after every spit, more globs.
3. **The Gyre Warden** (Jupiter orbit, the Orrery Citadel: a ribbed sphere of radius 12 in a broken torus ring of
   corridor (radius 31, two gaps you fly across), three pods outward on the ring with the power cells; the gate room's
   power puzzle opens into the sphere. Inside the sphere and the gate room an ancient gravity field of 0.5 g; the ring
   has none). A floating machine: a violet-white glowing core in six stone shell plates with violet seams, three
   turning stone rings (two of them vertical), four spikes. Health 240, armour 14.
   - *Volley* (24 ticks: rings spin up, five (seven) points of light gather round it, rising glass): shards fired one
     by one every 4 ticks at your eyes, 6 damage each, blockable. Keep moving. Then *open* 30 ticks (plates apart).
   - *Pulse* (36 ticks: draws everyone within 12 blocks in, reverse-portal streams, violet ring of 5.5 on the floor):
     a blast of 9 within 6.5 blocks unless solid blocks stand between you (the four pillars are cover). Run out or hide.
   - *Descent*: every fourth move it sinks to the floor and *cools* for 50 ticks (plates open, steam) — the melee
     window — then a 20-tick spin-up and a ring sweeps the floor to 8 blocks (7 damage): jump it.
   - Phase 2 (≤ 50 %): seven shards, shorter pauses.

### Unique rewards (one per eligible player per site claim; in `chests/ruins/reliquary_*`)
- **Engine Hammer** (Bastion): a heavy axe, 1800 uses, attack 10 / speed 0.9, mines like diamond; a critical
  (falling) blow sends a quake: 5 damage + knockback to other creatures (not players) within 3 blocks, 30-tick cooldown.
- **Hollowmaw Carapace** (Hollowmaw): chestplate, defense 8, toughness 3, knockback resistance 0.1, +20 % block break
  speed, −50 % burning time.
- **Gyre Bow** (Gyre Warden): 900 uses; arrows ×1.35 speed, ×0.25 spread.
- All three: enchantable as their kind, mended with Ancient Alloy Ingots, fire-resistant item entities.
- Each reliquary share also: 3–5 alloy ingots, 2–3 of (diamonds, an enchanted book, power cells, rarely an enchanted
  golden apple), and the world's own materials.

### Not done / known limits (7E)
- Only three great guardians (the brief allows 3–5).
- Guardians are fought where they were generated; there is no locator (by design).
