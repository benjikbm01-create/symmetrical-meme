**The player's request (verbatim, 2026-12-06):** "remake all the block textures in the mod not just tech all the textures like the moon and all that"

Until now only machines were being remade; this batch is part of remaking **every block texture**: the ground, rock, ice, plants and building blocks of every world.

**This batch: The Moon** (5 blocks, 6 files). The Moon is the first world every player lands on and the one the player named. This batch is the **pilot of the block-texture format**: five blocks, so the look of Starhaven terrain is agreed before the other worlds follow. Today the Moon reads as flat plastic: the regolith is one pale grey with the same three crater dots on every block (see `14_moon_terrain.jpg`: whole crater rims become one grey sheet, only ambient occlusion shows the terraces), the rock looks like cobblestone in a grid, and the ice is a stamped crystal pattern. Aim: a real lunar surface — powdery highland regolith with soft micro-craters and pebbles, darker cool maria basalt, chunky grey rock with fractures, bright anorthosite, and ice that looks like frost in rock, not crystals on a tile. The Moon's ores (`moon_iron_ore`, `moon_copper_ore`, `ilmenite_ore`) follow in `t08_ores_sol` on top of your new `lunar_rock`.

**Direction for The Moon:** Almost no hue: warm grey for highlands, cool grey for maria. Contrast comes from value, not colour. Craters and pebbles are drawn as tiny lit-rim + shadow pairs lit from the top-left, never as dots of a second colour. Under the black sky the regolith is the brightest thing in view: keep it a little below white so the Earth, the base and the player stay readable on it.

**Start with** (they cover the most ground): `lunar_regolith`, `lunar_rock`.

**How to look at today's textures:** `reference/contact_sheet_t01_moon.png` shows every file of this batch at 6 x (nearest neighbour) with a 3 x 3 tiled preview of each tiling texture; the current PNGs are in `reference/assets/starhaven/textures/block/`; in-game screenshots of the worlds are in `reference/attached/`.

**Deliver** one folder per block with exactly the files its section lists (same names). We validate them, put them in the game and send back screenshots of the world with your textures.
