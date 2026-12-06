# SPOILERS — hand to the asset author without reading

> This bundle contains Stage 7 secrets (equipment, guardians, rewards). The player asked not to see them before playing.

**The player's request (verbatim, 2026-12-06):** "remake all the block textures in the mod not just tech all the textures like the moon and all that"

Until now only machines were being remade; this batch is part of remaking **every block texture**: the ground, rock, ice, plants and building blocks of every world.

**This batch: Ancient mechanisms** (9 blocks, 35 files). The ruins' working parts: seals, glyph dials, power sockets, sequence tiles, the mechanism, the guardian core, reliquaries, vent traps and crumbling tiles. Every state file is a clue the player reads; dead and live states must differ at a glance, and a trap's warning state must be obvious before it fires.

**Direction for The ancients' ruins:** Light from the top-left; every pixel from a deliberate row grid or geometric rule; no noise, no vanilla recolours (it must not read as purpur, prismarine or stone bricks). The six glyphs are fixed shapes (ring, eye, chevrons, rising triangle, spiral, gate) and must stay recognisable and identical wherever they appear: glyph stones, dials and sequence tiles use the same glyph for the same index. Lit states glow cyan (amber/violet/green for the sequence tiles) and are the only bright pixels in a ruin. Building blocks tile seamlessly in walls and floors; mechanisms are framed single blocks.

**Start with** (they cover the most ground): `ancient_reliquary`, `ancient_seal`, `glyph_dial`, `power_socket`, `sequence_tile`, `vent_trap`.

**How to look at today's textures:** `reference/contact_sheet_st02_ancient_mechanisms.png` shows every file of this batch at 6 x (nearest neighbour) with a 3 x 3 tiled preview of each tiling texture; the current PNGs are in `reference/assets/starhaven/textures/block/`; in-game screenshots of the worlds are in `reference/attached/`.

**Deliver** one folder per block with exactly the files its section lists (same names). We validate them, put them in the game and send back screenshots of the world with your textures.
