# SPOILERS — hand to the asset author without reading

> This bundle contains Stage 7 secrets (equipment, guardians, rewards). The player asked not to see them before playing.

# Block texture specifications (spoilers)

**Generated** by `tools/assets/texture_assets.py` from the game's blockstates, models and textures and the hand-written catalogue (`tools/assets/texture_catalog.py`, `docs/spoilers/assets/texture_catalog_spoilers.json`); do not edit by hand. One section per block that owns textures (all its faces, states, crop stages and variants); the manifest entries are in `docs/spoilers/assets/manifest/textures_ancient.json`. Rules: [`TECHNICAL_STANDARDS.md`](../../assets/TECHNICAL_STANDARDS.md) §4A; workflow: [`INTEGRATION_GUIDE.md`](../../assets/INTEGRATION_GUIDE.md), "Block textures".

**Why:** the player asked on 2026-12-06 (verbatim): "remake all the block textures in the mod not just tech all the textures like the moon and all that"

<!-- batch:shared:start scope=texture_block -->
### Rules for every block texture

- **Same files, same places.** Deliver exactly the PNGs listed under each block (same file names; they go back to the same paths). The models are not touched: a texture can only change how the block's faces look.
- **16 x 16** per face (a file that is larger today keeps its size). Animated files are vertical strips of square frames with a `.png.mcmeta` beside them.
- **Deliberate pixel art**, light from the top-left: shapes built from runs and clusters of texels with a lit edge and a shaded edge. **No noise, no random speckle, no filters, no photo sources, no recolours of vanilla or any other game's textures, no copied assets.** About 8-24 colours per 16 x 16 is typical for terrain.
- **Tiling classes** (column "tiling"): `seamless` = tiles with itself on every edge (a field of it shows no grid); `seamless_x` = tiles side by side (left/right edges match); the top edge meets the block's top face (a turf or crust band), the bottom edge the block below; `framed` = a panel with its own frame or joints: placed in a wall or floor, the frames line up (edges meet cleanly, no half-joints); `single` = a one-off sprite or state face, never tiled (cut-out plants, crops, mechanisms).
- **Alpha classes** (column "alpha"): `opaque` = every texel opaque (alpha 255); `cutout` = texels fully opaque or fully clear (alpha 0 or 255): cut-out render layer; `translucent` = semi-transparent texels allowed (translucent render layer: glass, ice, cloud).
- **Landscape share** (how calm it must be): `dominant` = covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast; `common` = large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed; `accent` = small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette; `rare` = rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away; `structure` = built structures the player explores (derelicts, stations, ruins): framed panels that line up into walls and floors; `interior` = indoor or player-built surfaces (habitats, the Odyssey, farms and trays): clean and readable, consistent with the machines beside them.
- **Today's numbers** (per file): colours = distinct colours; isolated = share of texels unlike all four neighbours (speckle; hand-drawn terrain sits around 0.05-0.25); contrast = spread of brightness (0-255); seam x, y = brightness step across the wrap edge divided by the step inside (about 1 tiles smoothly, above 2 shows a grid). "Same drawing as" = the brightness pattern correlates at r >= 0.9 with another file: a recolour.
- **A world reads as one family**: each world's palette block below gives the ramps; its ground, rock and plants share them. Neighbouring blocks listed under "must read well next to" are drawn in the same batch or an earlier one: put them side by side before delivering.
- Glowing blocks have **no emissive overlay**: their light level comes from the block; draw the glow into the texture.
- Deliver a preview of your own if you like (`<block>/<block>_preview.png`, optional): a 3 x 3 field of the texture, or the block in context.
<!-- batch:shared:end -->

## Worlds and palettes

<!-- batch:shared:start scope=world_ancient -->
### The ancients' ruins: mood and palette

*every star system (ruins on 20 worlds, orbital fragments in 8 orbits).* A vanished people's architecture, clearly not ours and not vanilla's: pale lilac-grey carved stone in large fitted blocks, dark bronze-green alloy streaked with verdigris, six glyphs inlaid in cyan glyph-glass, a few lamps that still burn after aeons. Quiet, precise, sacred-feeling; weathered by each world (dust, roots, ice, reef crust) but never crude. The mechanisms (seals, dials, sockets, sequence tiles, cores, reliquaries, vents, crumbling tiles) must read as deliberate machines the player can learn to read: a dead state and a live state that differ clearly at a glance.

| role | colour |
|---|---|
| ancient stone (lilac-grey ramp) | `857f91` |
| stone light | `d6d2df` |
| stone shadow | `3a3443` |
| dark seal stone | `3a3443` |
| ancient alloy (bronze-green) | `3b4a40` |
| alloy light | `8aa08c` |
| verdigris | `78c7a6` |
| glyph-glass (cyan) | `6fe2ee` |
| glyph-glass core | `d8fcff` |
| amber (sequence tile / warning) | `f2b142` |
| violet (sequence tile) | `b796f0` |
| green (sequence tile) | `8fdc6a` |
| warning red-orange (vent trap) | `ef6b3c` |
| soot | `302a30` |

**Rules for this world:** Light from the top-left; every pixel from a deliberate row grid or geometric rule; no noise, no vanilla recolours (it must not read as purpur, prismarine or stone bricks). The six glyphs are fixed shapes (ring, eye, chevrons, rising triangle, spiral, gate) and must stay recognisable and identical wherever they appear: glyph stones, dials and sequence tiles use the same glyph for the same index. Lit states glow cyan (amber/violet/green for the sequence tiles) and are the only bright pixels in a ruin. Building blocks tile seamlessly in walls and floors; mechanisms are framed single blocks.

In-game screenshots of today's look: `spoiler_temple.png`, `spoiler_complex_hall.png`, `spoiler_complex_puzzle.png`, `spoiler_vault_puzzle.png` (in a batch: `reference/attached/`).

<!-- batch:shared:end -->

## Batches

Hand-over order (the Moon first: the player named it).

| batch | title | worlds | blocks | files |
|---|---|---|---|---|
| `st01_ancient_building` | Ancient building set | The ancients' ruins | 12 | 26 |
| `st02_ancient_mechanisms` | Ancient mechanisms | The ancients' ruins | 9 | 35 |

## Batch `st01_ancient_building`: Ancient building set

The stone, bricks, tiles, pillar, glyph stones, markers, alloy, lamp, conduit and coffer: what every ruin is built from and what players later build with. Do the plain stone first; bricks, tiles and pillar derive from it.

<a id="starhaven:ancient_stone"></a>
### starhaven:ancient_stone

**Ancient Stone** · ancient ruins · The ancients' ruins · batch `st01_ancient_building` (Ancient building set) · priority **high** · landscape share **structure**

- **What it is:** Ancient Stone: the base carved stone of every ruin.
- **Where the player meets it:** Walls and floors of every ruin; mined and built with by players.
- **How much of the view it fills:** structure: built structures the player explores (derelicts, stations, ruins): framed panels that line up into walls and floors.
- **Must read well next to:** `ancient_bricks`, `ancient_tiles`, `ancient_alloy_block`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Reads close to a smooth vanilla stone variant. Measured: `ancient_stone.png` shows a vertical seam when tiled (5.0 x the inner step); `ancient_stone.png` shows a horizontal seam when tiled (5.0 x the inner step).
- **Direction:** Pale lilac-grey dressed stone with a soft tooled surface and faint strata; calm enough for whole walls.

Files (deliver as `ancient_stone/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ancient_stone.png` | all | 16x16 | opaque | seamless | — | 3 / 0.06 / 25.4 / 5.0, 5.0 |


<a id="starhaven:ancient_bricks"></a>
### starhaven:ancient_bricks

**Ancient Bricks** · ancient ruins · The ancients' ruins · batch `st01_ancient_building` (Ancient building set) · priority **high** · landscape share **structure**

- **What it is:** Ancient Bricks: large fitted blocks with hairline joints.
- **Where the player meets it:** Ruin walls, stairs, slabs and walls (the stairs/slab/wall models reuse this file).
- **How much of the view it fills:** structure: built structures the player explores (derelicts, stations, ruins): framed panels that line up into walls and floors.
- **Must read well next to:** `ancient_stone`, `cracked_ancient_bricks`, `ancient_glyph_stone`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Joint grid reads like vanilla stone bricks.
- **Direction:** Large, unequal fitted blocks with hairline joints and soft bevels: unmistakably not stone bricks.

Files (deliver as `ancient_bricks/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ancient_bricks.png` | all | 16x16 | opaque | framed | — | 4 / 0.02 / 37.6 / 0.96, 1.79 |


<a id="starhaven:cracked_ancient_bricks"></a>
### starhaven:cracked_ancient_bricks

**Cracked Ancient Bricks** · ancient ruins · The ancients' ruins · batch `st01_ancient_building` (Ancient building set) · priority **medium** · landscape share **structure**

- **What it is:** Cracked Ancient Bricks.
- **Where the player meets it:** Weathered walls; also the subtle tell of hidden places (the crack must be noticeable to an attentive player but not shout).
- **How much of the view it fills:** structure: built structures the player explores (derelicts, stations, ruins): framed panels that line up into walls and floors.
- **Must read well next to:** `ancient_bricks`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Same brick layout as ancient_bricks with one or two clean cracks and a chipped corner.

Files (deliver as `cracked_ancient_bricks/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `cracked_ancient_bricks.png` | all | 16x16 | opaque | framed | — | 4 / 0.08 / 40.7 / 0.66, 1.22 |


<a id="starhaven:ancient_tiles"></a>
### starhaven:ancient_tiles

**Ancient Tiles** · ancient ruins · The ancients' ruins · batch `st01_ancient_building` (Ancient building set) · priority **medium** · landscape share **structure**

- **What it is:** Ancient Tiles: square floor tiles with alloy studs at the crossings.
- **Where the player meets it:** Ruin floors.
- **How much of the view it fills:** structure: built structures the player explores (derelicts, stations, ruins): framed panels that line up into walls and floors.
- **Must read well next to:** `ancient_stone`, `sequence_tile`, `crumbling_tiles`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Square tiles with an alloy stud at each crossing; floors of whole halls must stay calm.

Files (deliver as `ancient_tiles/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ancient_tiles.png` | all | 16x16 | opaque | framed | — | 7 / 0.04 / 31.6 / 0.0, 0.1 |


<a id="starhaven:ancient_pillar"></a>
### starhaven:ancient_pillar

**Ancient Pillar** · ancient ruins · The ancients' ruins · batch `st01_ancient_building` (Ancient building set) · priority **medium** · landscape share **structure**

- **What it is:** Ancient Pillar (side and end): fluted drums banded in alloy.
- **Where the player meets it:** Halls, arches, stepping pillars.
- **How much of the view it fills:** structure: built structures the player explores (derelicts, stations, ruins): framed panels that line up into walls and floors.
- **Must read well next to:** `ancient_bricks`.
- **Shape:** pillar/log: end texture on top and bottom, side texture around; pillar/log lying on its side (axis x/z). Placed along an axis (x/y/z) like a log: the side texture turns with it.
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `ancient_pillar.png` shows a vertical seam when tiled (3.18 x the inner step).
- **Direction:** Fluted stone drum with an alloy band; the end a round drum face. Stacks seamlessly vertically.

Files (deliver as `ancient_pillar/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ancient_pillar.png` | sides, sides (log on its side) | 16x16 | opaque | seamless_x | — | 7 / 0.03 / 41.0 / 3.18, 0.0 |
| `ancient_pillar_top.png` | up, down, ends (log on its side) | 16x16 | opaque | framed | — | 6 / 0.02 / 38.2 / 0.0, 0.0 |


<a id="starhaven:ancient_glyph_stone"></a>
### starhaven:ancient_glyph_stone

**Ancient Glyph Stone** · ancient ruins · The ancients' ruins · batch `st01_ancient_building` (Ancient building set) · priority **high** · landscape share **accent**

- **What it is:** Ancient Glyph Stone: carved stone with one of six inlaid glyphs (symbol states 0-5).
- **Where the player meets it:** Friezes in halls; clues read by the player.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `ancient_bricks`, `glyph_dial`, `sequence_tile`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Each file the same carved panel with one glyph (ring, eye, chevrons, rising triangle, spiral, gate) in cyan glyph-glass, identical to the glyph of the same index on dials.

Files (deliver as `ancient_glyph_stone/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ancient_glyph_stone_0.png` | sides | 16x16 | opaque | framed | — | 7 / 0.07 / 42.6 / 2.5, 2.5 |
| `ancient_glyph_stone_1.png` | sides | 16x16 | opaque | framed | — | 7 / 0.09 / 40.5 / 2.57, 2.57 |
| `ancient_glyph_stone_2.png` | sides | 16x16 | opaque | framed | — | 7 / 0.11 / 37.5 / 2.67, 2.67 |
| `ancient_glyph_stone_3.png` | sides | 16x16 | opaque | framed | — | 7 / 0.07 / 42.9 / 2.56, 2.56 |
| `ancient_glyph_stone_4.png` | sides | 16x16 | opaque | framed | — | 7 / 0.04 / 48.8 / 2.12, 2.12 |
| `ancient_glyph_stone_5.png` | sides | 16x16 | opaque | framed | — | 7 / 0.04 / 45.0 / 2.4, 2.4 |


<a id="starhaven:ancient_marker"></a>
### starhaven:ancient_marker

**Ancient Marker** · ancient ruins · The ancients' ruins · batch `st01_ancient_building` (Ancient building set) · priority **medium** · landscape share **accent**

- **What it is:** Ancient Marker: carved stone with one, two or three marks (count states).
- **Where the player meets it:** Under clues and dials.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `ancient_glyph_stone`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Clean vertical carved notches, 1/2/3, readable from five blocks.

Files (deliver as `ancient_marker/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ancient_marker_1.png` | sides | 16x16 | opaque | framed | — | 4 / 0.07 / 25.3 / 5.82, 5.82 |
| `ancient_marker_2.png` | sides | 16x16 | opaque | framed | — | 4 / 0.08 / 28.2 / 4.86, 4.86 |
| `ancient_marker_3.png` | sides | 16x16 | opaque | framed | — | 4 / 0.09 / 30.5 / 4.29, 4.29 |


<a id="starhaven:ancient_alloy_block"></a>
### starhaven:ancient_alloy_block

**Ancient Alloy Cladding** · ancient ruins · The ancients' ruins · batch `st01_ancient_building` (Ancient building set) · priority **medium** · landscape share **structure**

- **What it is:** Ancient Alloy Cladding: riveted bronze-green metal.
- **Where the player meets it:** Machine rooms, orbital fragments; built by players.
- **How much of the view it fills:** structure: built structures the player explores (derelicts, stations, ruins): framed panels that line up into walls and floors.
- **Must read well next to:** `ancient_alloy_grate`, `ancient_stone`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `ancient_alloy_block.png` is the same drawing as `ancient_mechanism_top.png` (r 1.0), `ancient_reliquary_side.png` (r 0.98).
- **Direction:** Dark bronze-green plates with rivets and verdigris streaks running down from them.

Files (deliver as `ancient_alloy_block/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ancient_alloy_block.png` | all | 16x16 | opaque | framed | — | 6 / 0.05 / 26.7 / 3.69, 3.25 |


<a id="starhaven:ancient_alloy_grate"></a>
### starhaven:ancient_alloy_grate

**Ancient Alloy Grate** · ancient ruins · The ancients' ruins · batch `st01_ancient_building` (Ancient building set) · priority **low** · landscape share **structure**

- **What it is:** Ancient Alloy Grate (cut-out).
- **Where the player meets it:** Floors and windows of machine rooms.
- **How much of the view it fills:** structure: built structures the player explores (derelicts, stations, ruins): framed panels that line up into walls and floors.
- **Must read well next to:** `ancient_alloy_block`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** An alloy lattice with see-through gaps (cutout alpha only).

Files (deliver as `ancient_alloy_grate/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ancient_alloy_grate.png` | all | 16x16 | cutout | framed | — | 4 / 0.04 / 29.3 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:ancient_lamp"></a>
### starhaven:ancient_lamp

**Ancient Glyph Lamp** · ancient ruins · The ancients' ruins · batch `st01_ancient_building` (Ancient building set) · priority **high** · landscape share **accent**

- **What it is:** Ancient Lamp: dead and lit (lit = light 13).
- **Where the player meets it:** Halls; a lit lamp in the dark is how ruins are found.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `ancient_bricks`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light 13 when lit).
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** An alloy cage round a glyph-glass core: dull when dead, bright cyan when lit.

Files (deliver as `ancient_lamp/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ancient_lamp.png` | all | 16x16 | opaque | framed | — | 7 / 0.02 / 24.8 / 4.8, 4.8 |
| `ancient_lamp_on.png` | all | 16x16 | opaque | framed | — | 7 / 0.02 / 60.3 / 2.53, 2.53 |

- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:ancient_conduit"></a>
### starhaven:ancient_conduit

**Ancient Conduit** · ancient ruins · The ancients' ruins · batch `st01_ancient_building` (Ancient building set) · priority **medium** · landscape share **accent**

- **What it is:** Ancient Conduit (side and top, unpowered and powered).
- **Where the player meets it:** Machine rooms, between sockets and doors.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `power_socket`, `ancient_alloy_block`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (when powered).
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** An alloy pipe block with a glyph-glass channel: dark when off, glowing cyan when powered.

Files (deliver as `ancient_conduit/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ancient_conduit.png` | sides | 16x16 | opaque | framed | — | 7 / 0.06 / 34.1 / 4.21, 3.18 |
| `ancient_conduit_on.png` | sides | 16x16 | opaque | framed | — | 7 / 0.06 / 34.6 / 3.29, 2.73 |
| `ancient_conduit_top.png` | up, down | 16x16 | opaque | framed | — | 5 / 0.06 / 31.0 / 4.37, 4.37 |
| `ancient_conduit_top_on.png` | up, down | 16x16 | opaque | framed | — | 5 / 0.06 / 31.6 / 3.93, 3.93 |

- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:ancient_coffer"></a>
### starhaven:ancient_coffer

**Ancient Coffer** · ancient ruins · The ancients' ruins · batch `st01_ancient_building` (Ancient building set) · priority **high** · landscape share **accent**

- **What it is:** Ancient Coffer: the ruins' storage chest (front, side, top).
- **Where the player meets it:** Everywhere loot lies.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `ancient_bricks`.
- **Shape:** cube with a front face. Has a facing: the front texture faces the player who placed it.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** A carved stone chest with an alloy lid band and a glyph latch on the front.

Files (deliver as `ancient_coffer/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ancient_coffer_front.png` | front | 16x16 | opaque | framed | — | 8 / 0.0 / 34.0 / 3.07, 0.68 |
| `ancient_coffer_side.png` | sides | 16x16 | opaque | framed | — | 6 / 0.0 / 31.8 / 4.99, 1.1 |
| `ancient_coffer_top.png` | up, down | 16x16 | opaque | framed | — | 5 / 0.01 / 20.6 / 5.34, 5.34 |


## Batch `st02_ancient_mechanisms`: Ancient mechanisms

The ruins' working parts: seals, glyph dials, power sockets, sequence tiles, the mechanism, the guardian core, reliquaries, vent traps and crumbling tiles. Every state file is a clue the player reads; dead and live states must differ at a glance, and a trap's warning state must be obvious before it fires.

<a id="starhaven:ancient_seal"></a>
### starhaven:ancient_seal

**Ancient Seal** · ancient ruins · The ancients' ruins · batch `st02_ancient_mechanisms` (Ancient mechanisms) · priority **high** · landscape share **accent**

- **What it is:** Ancient Seal: the barrier closing sealed chambers.
- **Where the player meets it:** Doorways of sealed chambers and vaults.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `ancient_bricks`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Dark stone run through with concentric cyan rings: obviously a closed door, not a wall.

Files (deliver as `ancient_seal/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ancient_seal.png` | all | 16x16 | opaque | framed | — | 5 / 0.17 / 64.8 / 1.34, 1.34 |


<a id="starhaven:glyph_dial"></a>
### starhaven:glyph_dial

**Glyph Dial** · ancient ruins · The ancients' ruins · batch `st02_ancient_mechanisms` (Ancient mechanisms) · priority **high** · landscape share **accent**

- **What it is:** Glyph Dial: a turnable dial showing one of the six glyphs (front per symbol).
- **Where the player meets it:** Dial puzzles.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `ancient_glyph_stone`, `ancient_marker`.
- **Shape:** cube with a front face. Has a facing: the front texture faces the player who placed it.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** A round alloy dial in a stone frame with the glyph in its window; the same six glyph shapes as the glyph stones.

Files (deliver as `glyph_dial/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `glyph_dial_0.png` | front | 16x16 | opaque | framed | — | 10 / 0.1 / 46.4 / 1.6, 1.72 |
| `glyph_dial_1.png` | front | 16x16 | opaque | framed | — | 10 / 0.13 / 43.9 / 1.71, 1.85 |
| `glyph_dial_2.png` | front | 16x16 | opaque | framed | — | 10 / 0.15 / 39.9 / 1.76, 1.9 |
| `glyph_dial_3.png` | front | 16x16 | opaque | framed | — | 10 / 0.11 / 46.8 / 1.64, 1.77 |
| `glyph_dial_4.png` | front | 16x16 | opaque | framed | — | 10 / 0.08 / 54.0 / 1.4, 1.51 |
| `glyph_dial_5.png` | front | 16x16 | opaque | framed | — | 10 / 0.07 / 49.3 / 1.6, 1.73 |


<a id="starhaven:power_socket"></a>
### starhaven:power_socket

**Ancient Socket** · ancient ruins · The ancients' ruins · batch `st02_ancient_mechanisms` (Ancient mechanisms) · priority **high** · landscape share **accent**

- **What it is:** Power Socket: empty and charged.
- **Where the player meets it:** Power puzzles on pedestals.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `ancient_conduit`.
- **Shape:** cube with a front face. Has a facing: the front texture faces the player who placed it.
- **Light:** none as a layer; the block emits light (when charged).
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** A cell-shaped recess: dark and empty vs a glowing cell seated in it.

Files (deliver as `power_socket/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `power_socket.png` | front | 16x16 | opaque | framed | — | 8 / 0.06 / 29.3 / 3.98, 3.5 |
| `power_socket_on.png` | front | 16x16 | opaque | framed | — | 9 / 0.06 / 42.6 / 2.99, 2.63 |

- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:sequence_tile"></a>
### starhaven:sequence_tile

**Glyph Tile** · ancient ruins · The ancients' ruins · batch `st02_ancient_mechanisms` (Ancient mechanisms) · priority **high** · landscape share **accent**

- **What it is:** Sequence Tile: four floor tiles (cyan ring, amber triangle, violet chevrons, green gate), each dark and lit.
- **Where the player meets it:** Sequence puzzle floors.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `ancient_tiles`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (when lit).
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Each tile its glyph in its own colour; the lit file is the same tile blazing. The four colours must be told apart by colour-blind players too (shape carries it).

Files (deliver as `sequence_tile/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `sequence_tile_0.png` | up | 16x16 | opaque | framed | — | 8 / 0.06 / 31.9 / 0.0, 0.09 |
| `sequence_tile_0_lit.png` | up | 16x16 | opaque | framed | — | 8 / 0.06 / 40.9 / 0.0, 0.06 |
| `sequence_tile_1.png` | up | 16x16 | opaque | framed | — | 8 / 0.05 / 32.1 / 0.0, 0.09 |
| `sequence_tile_1_lit.png` | up | 16x16 | opaque | framed | — | 8 / 0.05 / 39.2 / 0.0, 0.07 |
| `sequence_tile_2.png` | up | 16x16 | opaque | framed | — | 8 / 0.07 / 30.4 / 0.0, 0.1 |
| `sequence_tile_2_lit.png` | up | 16x16 | opaque | framed | — | 8 / 0.07 / 37.9 / 0.0, 0.07 |
| `sequence_tile_3.png` | up | 16x16 | opaque | framed | — | 8 / 0.05 / 31.6 / 0.0, 0.09 |
| `sequence_tile_3_lit.png` | up | 16x16 | opaque | framed | — | 8 / 0.05 / 40.2 / 0.0, 0.07 |

- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:ancient_mechanism"></a>
### starhaven:ancient_mechanism

**Ancient Mechanism** · ancient ruins · The ancients' ruins · batch `st02_ancient_mechanisms` (Ancient mechanisms) · priority **medium** · landscape share **accent**

- **What it is:** Ancient Mechanism: the puzzle's console (side unsolved/solved, top).
- **Where the player meets it:** Puzzle rooms.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `ancient_alloy_block`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (when solved).
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `ancient_mechanism_top.png` is the same drawing as `ancient_alloy_block.png` (r 1.0), `ancient_reliquary_side.png` (r 0.98).
- **Direction:** An alloy console with a glyph eye: dim when unsolved, bright when solved.

Files (deliver as `ancient_mechanism/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ancient_mechanism.png` | sides | 16x16 | opaque | framed | — | 8 / 0.07 / 27.2 / 3.01, 2.65 |
| `ancient_mechanism_on.png` | sides | 16x16 | opaque | framed | — | 9 / 0.23 / 60.6 / 1.23, 1.08 |
| `ancient_mechanism_top.png` | up, down | 16x16 | opaque | framed | — | 6 / 0.05 / 26.7 / 3.69, 3.25 |

- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:guardian_core"></a>
### starhaven:guardian_core

**Guardian Core** · ancient ruins · The ancients' ruins · batch `st02_ancient_mechanisms` (Ancient mechanisms) · priority **medium** · landscape share **rare**

- **What it is:** Guardian Core: the block of a great site's arena (three states, top).
- **Where the player meets it:** Great-site arenas.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Must read well next to:** `ancient_alloy_block`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (by state).
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** An alloy housing round a core that is dormant, waking and spent across the three states.

Files (deliver as `guardian_core/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `guardian_core_0.png` | sides | 16x16 | opaque | framed | — | 9 / 0.0 / 30.6 / 5.13, 3.66 |
| `guardian_core_1.png` | sides | 16x16 | opaque | framed | — | 9 / 0.0 / 24.1 / 6.89, 4.91 |
| `guardian_core_2.png` | sides | 16x16 | opaque | framed | — | 9 / 0.0 / 36.9 / 4.75, 3.38 |
| `guardian_core_top.png` | up, down | 16x16 | opaque | framed | — | 6 / 0.02 / 18.0 / 7.78, 7.78 |

- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:ancient_reliquary"></a>
### starhaven:ancient_reliquary

**Ancient Reliquary** · ancient ruins · The ancients' ruins · batch `st02_ancient_mechanisms` (Ancient mechanisms) · priority **high** · landscape share **rare**

- **What it is:** Ancient Reliquary: the per-player reward shrine (front closed/open, side, top).
- **Where the player meets it:** The end of complexes, vaults and great sites.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Must read well next to:** `ancient_coffer`.
- **Shape:** cube with a front face. Has a facing: the front texture faces the player who placed it.
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `ancient_reliquary_side.png` is the same drawing as `ancient_alloy_block.png` (r 0.98), `ancient_mechanism_top.png` (r 0.98).
- **Direction:** Grander than the coffer: alloy and glyph-glass, closed vs opened with a glow inside.

Files (deliver as `ancient_reliquary/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ancient_reliquary.png` | front | 16x16 | opaque | framed | — | 10 / 0.09 / 31.8 / 2.42, 2.12 |
| `ancient_reliquary_open.png` | front | 16x16 | opaque | framed | — | 10 / 0.11 / 53.5 / 2.07, 1.82 |
| `ancient_reliquary_side.png` | sides | 16x16 | opaque | framed | — | 7 / 0.05 / 26.3 / 3.55, 3.12 |
| `ancient_reliquary_top.png` | up, down | 16x16 | opaque | framed | — | 8 / 0.12 / 45.9 / 1.82, 1.6 |


<a id="starhaven:vent_trap"></a>
### starhaven:vent_trap

**Scorched Vent** · ancient ruins · The ancients' ruins · batch `st02_ancient_mechanisms` (Ancient mechanisms) · priority **high** · landscape share **accent**

- **What it is:** Vent Trap: a floor vent with three phases (rest, hiss, burst) and a side.
- **Where the player meets it:** Machine rooms and long halls.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `ancient_tiles`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** A sooty grille: cold at rest, glowing warning red-orange while hissing, white-hot at the burst. The warning phase must be unmistakable.

Files (deliver as `vent_trap/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `vent_trap_0.png` | up | 16x16 | opaque | framed | — | 6 / 0.0 / 51.3 / 1.91, 1.91 |
| `vent_trap_1.png` | up | 16x16 | opaque | framed | — | 8 / 0.04 / 56.7 / 1.23, 1.23 |
| `vent_trap_2.png` | up | 16x16 | opaque | framed | — | 7 / 0.07 / 51.7 / 1.02, 1.02 |
| `vent_trap_side.png` | sides | 16x16 | opaque | framed | — | 6 / 0.02 / 43.0 / 0.34, 2.33 |


<a id="starhaven:crumbling_tiles"></a>
### starhaven:crumbling_tiles

**Crumbling Tiles** · ancient ruins · The ancients' ruins · batch `st02_ancient_mechanisms` (Ancient mechanisms) · priority **medium** · landscape share **accent**

- **What it is:** Crumbling Tiles: floor tiles in three crack stages.
- **Where the player meets it:** Collapse rooms and pit crossings.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `ancient_tiles`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** The ancient tile pattern with progressively wider cracks: stage 0 looks almost sound (an attentive player notices), stage 2 visibly about to fall.

Files (deliver as `crumbling_tiles/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `crumbling_tiles_0.png` | up | 16x16 | opaque | framed | — | 8 / 0.05 / 34.2 / 0.0, 0.08 |
| `crumbling_tiles_1.png` | up | 16x16 | opaque | framed | — | 7 / 0.08 / 35.5 / 0.0, 0.07 |
| `crumbling_tiles_2.png` | up | 16x16 | opaque | framed | — | 7 / 0.1 / 40.9 / 0.0, 0.06 |


## Textures remade with other assets

These block textures belong to assets of the other specification documents (machines, habitat and ship interior blocks, …): they are remade with their asset (its model and texture page), not in a texture batch.

| texture | covered by | note |
|---|---|---|
