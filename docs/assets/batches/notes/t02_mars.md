**The player's request (verbatim, 2026-12-06):** "remake all the block textures in the mod not just tech all the textures like the moon and all that"

Until now only machines were being remade; this batch is part of remaking **every block texture**: the ground, rock, ice, plants and building blocks of every world.

**This batch: Mars** (9 blocks, 17 files). Mars is the second world and the first big one (six regions). Today its blocks are clean but plain: flat dust with faint stripes, a regolith side whose horizontal bands show as stripes when stacked, basalt that looks like brick columns, ice that looks like a stamped decal. Aim: wind-worked dust ripples, gritty rust regolith, blocky red rock, warm-black basalt, canyon walls of layered sediment that read as strata from far away, and polar ice dusted with rust. `mars_dust` and `layered_sediment` have **two** random variants each: make them differ in detail but not in brightness, so fields do not checkerboard.

**Direction for Mars:** Every Mars block shares one rust family; difference is value and texture, not hue jumps. Dust is the softest surface (fine ripples), regolith grittier, rock blockier, basalt darkest. Layered sediment reads as horizontal strata from far away (canyon walls). Ice is the only cold colour and still carries some rust dust.

**Start with** (they cover the most ground): `layered_sediment`, `mars_dust`, `mars_regolith`, `mars_rock`.

**How to look at today's textures:** `reference/contact_sheet_t02_mars.png` shows every file of this batch at 6 x (nearest neighbour) with a 3 x 3 tiled preview of each tiling texture; the current PNGs are in `reference/assets/starhaven/textures/block/`; in-game screenshots of the worlds are in `reference/attached/`.

**Deliver** one folder per block with exactly the files its section lists (same names). We validate them, put them in the game and send back screenshots of the world with your textures.
