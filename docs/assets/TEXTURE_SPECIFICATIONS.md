# Block texture specifications

**Generated** by `tools/assets/texture_assets.py` from the game's blockstates, models and textures and the hand-written catalogue (`tools/assets/texture_catalog.py`); do not edit by hand. One section per block that owns textures (all its faces, states, crop stages and variants); the manifest entries are in `docs/assets/manifest/textures_block.json`. Rules: [`TECHNICAL_STANDARDS.md`](TECHNICAL_STANDARDS.md) §4A; workflow: [`INTEGRATION_GUIDE.md`](INTEGRATION_GUIDE.md), "Block textures".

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

<!-- batch:shared:start scope=world_moon -->
### The Moon: mood and palette

*Sol (Earth's Moon).* Stark, silent, airless. A black sky with every star, a big blue Earth hanging over the horizon, hard white sunlight and pitch-black shadows. The ground is the only colour: grey on grey. It must feel like the photographs — fine powder over rock, crater rims, boot-print-soft dust — and still feel like Minecraft blocks.

| role | colour |
|---|---|
| highland regolith (light, warm grey) | `b9b6ae` |
| regolith mid | `9d9a93` |
| regolith shadow | `7b7973` |
| mare basalt (dark, cool grey) | `4f5257` |
| basalt deep | `35383d` |
| anorthosite (bright, chalky) | `d9d6cf` |
| ice (cold blue-white, in shadowed craters only) | `cfe3f0` |

**Rules for this world:** Almost no hue: warm grey for highlands, cool grey for maria. Contrast comes from value, not colour. Craters and pebbles are drawn as tiny lit-rim + shadow pairs lit from the top-left, never as dots of a second colour. Under the black sky the regolith is the brightest thing in view: keep it a little below white so the Earth, the base and the player stay readable on it.

In-game screenshots of today's look: `14_moon_terrain.jpg`, `12_moon_landed.jpg`, `geo_moon_lava_tube.jpg`, `geo_moon_ilmenite_outcrop.jpg` (in a batch: `reference/attached/`).

<!-- batch:shared:end -->

<!-- batch:shared:start scope=world_mars -->
### Mars: mood and palette

*Sol.* The rust world. Dusty rose-orange days fading to butterscotch at the horizon, cold blue sunsets, dust storms that swallow the sky. Six regions: plains, canyons (layered walls), highlands, polar caps, volcanic fields and dust basins. It should feel dry, old and wind-worked.

| role | colour |
|---|---|
| dust (butterscotch) | `d49a6a` |
| regolith (rust orange) | `b5643a` |
| regolith shadow | `8a4428` |
| rock (red-brown) | `6e3a2a` |
| basalt (warm black) | `2e2624` |
| sediment (ochre bands) | `c88a4a` |
| polar ice (dusty white) | `eef2f4` |
| cinder glow (sparingly) | `f08a24` |

**Rules for this world:** Every Mars block shares one rust family; difference is value and texture, not hue jumps. Dust is the softest surface (fine ripples), regolith grittier, rock blockier, basalt darkest. Layered sediment reads as horizontal strata from far away (canyon walls). Ice is the only cold colour and still carries some rust dust.

In-game screenshots of today's look: `terrain_plains.jpg`, `terrain_canyons.jpg`, `terrain_polar.jpg`, `terrain_volcanic.jpg` (in a batch: `reference/attached/`).

<!-- batch:shared:end -->

<!-- batch:shared:start scope=world_mercury -->
### Mercury: mood and palette

*Sol.* A scorched, airless world under a Sun three times the size of Mars'. Dark grey-brown ground, harsher and darker than the Moon, glinting with glassy melt; the bright blue-white "hollows" are strange pale patches in crater floors.

| role | colour |
|---|---|
| regolith (dark brown-grey) | `4a443e` |
| regolith lit | `6a6258` |
| rock (charcoal) | `2f2c2a` |
| hollows (blue-white) | `d6e8f2` |
| impact glass (bottle green) | `1f4a36` |
| glint | `f2f0e8` |

**Rules for this world:** Darker and browner than the Moon so the two never look alike. Glints are rare single lit texels on rock, not stars on every block.

In-game screenshots of today's look: `s4_mercury_day.jpg`, `s4_mercury_site.jpg`, `geo_mercury_hollows_cavern.jpg`, `geo_mercury_melt_sheet.jpg` (in a batch: `reference/attached/`).

<!-- batch:shared:end -->

<!-- batch:shared:start scope=world_venus -->
### Venus: mood and palette

*Sol.* Crushing heat under an amber overcast that never shows a star; nights lit by the dull red glow of the ground. Rust-brown regolith, cracked basalt plains with glowing seams, folded "tessera" highlands and bright sulfur crusts around fumaroles.

| role | colour |
|---|---|
| regolith (burnt sienna) | `6b3418` |
| regolith lit | `8c4a22` |
| basalt (smoky black) | `2a2220` |
| heat seam (sparingly) | `e0601e` |
| tessera (folded tan-grey) | `8a7a62` |
| sulfur (mustard) | `d8b432` |

**Rules for this world:** Everything sits in the amber light: avoid cold greys. The glow in basalt seams is a thin accent, not a pattern that tiles as a grid.

In-game screenshots of today's look: `s4_venus_day.jpg`, `s4_venus_dusk.jpg`, `geo_venus_fumarole.jpg`, `geo_venus_lava_tube.jpg` (in a batch: `reference/attached/`).

<!-- batch:shared:end -->

<!-- batch:shared:start scope=world_asteroid_belt -->
### Asteroid belt and Saturn's rings: mood and palette

*Sol (orbits).* Rocks drifting in black space under the densest starfield: dark carbon chunks, glinting nickel-iron, dirty ice. Saturn's rings are clean bright water ice. Seen as floating islands from every side.

| role | colour |
|---|---|
| carbonaceous rock (near-black brown) | `2b2723` |
| rock lit | `4a443c` |
| nickel-iron (blue steel) | `7d848c` |
| iron glint | `c8d0d8` |
| dirty ice | `8fa6b8` |
| ring ice (clean) | `e6f2fa` |

**Rules for this world:** Floating chunks are seen from below and the side as often as from above: every face must work without a "top" (all-sided textures).

In-game screenshots of today's look: `s4_belt_field.jpg`, `s4_belt_site.jpg`, `s4_saturn_orbit_rings.jpg` (in a batch: `reference/attached/`).

<!-- batch:shared:end -->

<!-- batch:shared:start scope=world_europa -->
### Europa: mood and palette

*Sol (Jupiter).* A cracked ice shell under black sky with Jupiter huge overhead; below the ice, a dark ocean with hydrothermal vents. Surface: cream-white ice with brown "lineae" cracks and chaos terrain.

| role | colour |
|---|---|
| ice (cream white) | `efe8da` |
| ice shadow | `cfc4b0` |
| lineae (red-brown) | `9a5a3a` |
| frost (blue white) | `f6f9fc` |
| ocean silt (deep navy) | `18242e` |
| vent rock (black) | `1a1614` |
| vent glow (sparingly) | `f0a030` |

**Rules for this world:** Surface ice is warm cream (Europa's real tint), not pale blue, so it never looks like Enceladus. The ocean floor is dark and readable only by the vents' light.

In-game screenshots of today's look: `s4_europa_plains.jpg`, `s4_europa_vents.jpg`, `geo_europa_chaos_rafts.jpg` (in a batch: `reference/attached/`).

<!-- batch:shared:end -->

<!-- batch:shared:start scope=world_titan -->
### Titan: mood and palette

*Sol (Saturn).* Amber haze, no stars, Saturn a pale ghost; methane rain and lakes. Ground of water ice "bedrock" under brown-orange tholin sand dunes; dark, still methane lakes.

| role | colour |
|---|---|
| tholin sand (orange-brown) | `7a4220` |
| tholin lit | `9a5a2c` |
| bedrock ice (blue-grey in amber light) | `3c4c5c` |
| pebbles (pale ice) | `cfc6b8` |
| liquid methane (black-brown) | `1c140c` |

**Rules for this world:** Under the amber sky, keep the ice slate-blue but muted so the scene stays warm.

In-game screenshots of today's look: `s4_titan_dunes.jpg`, `s4_titan_site.jpg`, `geo_titan_methane_cave.jpg` (in a batch: `reference/attached/`).

<!-- batch:shared:end -->

<!-- batch:shared:start scope=world_enceladus -->
### Enceladus: mood and palette

*Sol (Saturn).* Blinding white ice under a black sky, Saturn enormous overhead; blue "tiger stripe" rifts at the south pole with geysers that throw plumes into space.

| role | colour |
|---|---|
| snow (blinding white) | `f8fbfd` |
| snow shadow | `d8e6ef` |
| ice (pale blue) | `b8d6ea` |
| tiger stripe (deep blue) | `1f4c8a` |
| stripe shadow | `102a50` |
| plume crystal (violet glint) | `b8a8f0` |

**Rules for this world:** The whitest world in the game: keep shading cool and very soft so snowfields do not look grey.

In-game screenshots of today's look: `s4_enceladus_saturn.jpg`, `s4_enceladus_site.jpg`, `geo_enceladus_plume_frost.jpg`, `geo_enceladus_penitentes.jpg` (in a batch: `reference/attached/`).

<!-- batch:shared:end -->

<!-- batch:shared:start scope=world_viridia -->
### Viridia: mood and palette

*Halcyon.* The first breathable alien world: a teal sky fading to mint, warm orange-white sun, gold sunsets. Jungle, highlands and spore hollows of giant parasol fungi. Lush but clearly not Earth: teal and violet instead of grass green and dirt brown.

| role | colour |
|---|---|
| turf (teal) | `2fa58f` |
| turf lit | `5fd0b4` |
| loam (plum) | `4a2a3e` |
| loam shadow | `32202e` |
| stone (sage grey) | `7c8a84` |
| glow (cyan accents) | `6fe8e0` |
| gold (sun, sparingly) | `e8c25a` |

**Rules for this world:** Teal turf over plum soil is Viridia's signature: no Earth green, no brown dirt. Glowing flora uses cyan; the parasol fungi bring violet and cream.

In-game screenshots of today's look: `halcyon_viridia_day.jpg`, `halcyon_viridia_night.jpg`, `geo_viridia_groves.jpg` (in a batch: `reference/attached/`).

<!-- batch:shared:end -->

<!-- batch:shared:start scope=world_aetheris -->
### Aetheris: mood and palette

*Halcyon.* Floating islands high above a luminous lilac-and-gold cloud sea; a deep blue-violet sky with stars by day. Light, airy, pastel.

| role | colour |
|---|---|
| skystone (lilac grey) | `b0a8c8` |
| skystone shadow | `857ca0` |
| turf (sky blue) | `6aa4d8` |
| turf lit | `9cc8f0` |
| aether crystal (pale gold) | `f0dc8c` |
| moss (powder blue) | `9cc4ee` |

**Rules for this world:** Islands are seen from below: skystone undersides matter as much as the tops.

In-game screenshots of today's look: `halcyon_aetheris_day.jpg`, `halcyon_aetheris_below.jpg` (in a batch: `reference/attached/`).

<!-- batch:shared:end -->

<!-- batch:shared:start scope=world_vulkar -->
### Vulkar: mood and palette

*Halcyon.* A volcanic world under an ember-red haze, Halcyon huge and dim through the ash. Ash wastes, basalt plains, lava rifts.

| role | colour |
|---|---|
| ash (warm dark grey) | `4a423e` |
| ash lit | `6a605a` |
| basalt (black) | `211c1c` |
| basalt lit | `3a3232` |
| ember (sparingly) | `f06a20` |
| ember moss glow | `ff9030` |

**Rules for this world:** Darker and redder than Venus; embers are rare points of light that read at night.

In-game screenshots of today's look: `halcyon_vulkar_day.jpg`, `halcyon_vulkar_night.jpg`, `geo_vulkar_basalt_columns.jpg` (in a batch: `reference/attached/`).

<!-- batch:shared:end -->

<!-- batch:shared:start scope=world_neridia -->
### Neridia: mood and palette

*Halcyon.* An ocean world of island chains and reefs under a warm, humid, pale blue-green sky; strong tides. Lilac sand beaches, dark basalt sea floor, turquoise reefs.

| role | colour |
|---|---|
| sand (lilac grey) | `b4a8c4` |
| sand shadow | `8c80a0` |
| basalt (green-black) | `1c2824` |
| reefstone (turquoise) | `8cd8c8` |
| glowcoral (bright blue) | `3ab0f0` |
| seep foam (white) | `eef4f6` |

**Rules for this world:** Water colour (biome water 1f6fb8 isles, 2a9fc2 reefs, 15457a deep) tints everything seen under water: test sea-floor blocks against blue.

In-game screenshots of today's look: `halcyon_neridia_day.jpg`, `halcyon_neridia_dusk.jpg` (in a batch: `reference/attached/`).

<!-- batch:shared:end -->

<!-- batch:shared:start scope=world_aurora -->
### Aurora: mood and palette

*Elysian.* The garden world: a soft blue-green sky, white cloud streets, giant glowwood forests with luminous teal canopies, prism meadows and misty vales; every night a green-cyan aurora.

| role | colour |
|---|---|
| turf (deep green) | `2f8a4a` |
| turf lit | `58b86a` |
| soil (dark plum-brown) | `3a2a30` |
| stone (green-grey) | `2e3a36` |
| stone veins (pale mint) | `c8f0dc` |
| glow teal | `5fe0c8` |
| glowwood bark (blue-violet) | `3a3a7a` |

**Rules for this world:** Richer and greener than Viridia; the glow colours (teal, mint, magenta duskbloom) are what makes the night forest special — keep them for glowing blocks only.

In-game screenshots of today's look: `elysian_aurora_1_forest_day.jpg`, `elysian_aurora_4_night_forest.jpg`, `elysian_aurora_2_vale.jpg` (in a batch: `reference/attached/`).

<!-- batch:shared:end -->

<!-- batch:shared:start scope=world_zephyria -->
### Zephyria: mood and palette

*Elysian.* High and clear: floating landmasses over cloud banks, mint-and-gold meadows, waterfalls off the rims, rose-cream horizons and long rose sunsets.

| role | colour |
|---|---|
| turf (mint) | `6ac08a` |
| turf gold | `d8c86a` |
| soil (rose) | `9a6a64` |
| stone (pale banded) | `d8c8b0` |
| stone band (lavender) | `a898c0` |
| aerolith (foam blue-white) | `d8e8f4` |
| cloud (white) | `f4f6fa` |

**Rules for this world:** Pastel and airy: values high, contrast low. The landmasses are seen from below too.

In-game screenshots of today's look: `elysian_zephyria_1_meadow_day.jpg`, `elysian_zephyria_2_rim_and_falls.jpg`, `elysian_zephyria_3_valley_below.jpg` (in a batch: `reference/attached/`).

<!-- batch:shared:end -->

<!-- batch:shared:start scope=world_pelagia -->
### Pelagia: mood and palette

*Elysian.* A tropical ocean world: deep blue sky, turquoise lagoons, coral-white beaches, volcanic islands with dark soil and green-grey tuff, sunlit reefs of gold coral.

| role | colour |
|---|---|
| sand (coral white) | `ecdcc4` |
| sand shadow | `cdb89c` |
| tuff (green-grey) | `6a7a68` |
| soil (volcanic brown-black) | `3a2c22` |
| coralstone (pale limestone) | `efe6da` |
| lagoon (turquoise) | `3ae6d6` |
| coral gold | `f0a83a` |

**Rules for this world:** Bright and sunny; shadows warm. Under-water blocks are seen through turquoise water.

In-game screenshots of today's look: `elysian_pelagia_1_island_day.jpg`, `elysian_pelagia_2_lagoon_from_above.jpg`, `elysian_pelagia_3_reef_underwater.jpg` (in a batch: `reference/attached/`).

<!-- batch:shared:end -->

<!-- batch:shared:start scope=world_ferrus -->
### Ferrus: mood and palette

*Obsidian.* Thin cold air full of iron dust: a dark rusty-brown sky, ochre horizon, ember-orange star. Rust dunes, dark iron plains, banded iron mountains with silver glints.

| role | colour |
|---|---|
| rock (dark iron brown) | `3a2a22` |
| rock lit | `5a4234` |
| rust sand | `b0562a` |
| rust shadow | `7a3418` |
| ironstone (banded grey) | `6a6e74` |
| metal glint | `c8ccd2` |
| magnetite (blue-black) | `1a1a2a` |

**Rules for this world:** Iron everywhere: rust oranges and steel greys. Glints are what makes it metallic — few, deliberate, on lit edges.

In-game screenshots of today's look: `o_ferrus_wide.jpg`, `o_ferrus_plains.jpg`, `o_ferrus_formation.jpg` (in a batch: `reference/attached/`).

<!-- batch:shared:end -->

<!-- batch:shared:start scope=world_tempest -->
### Tempest: mood and palette

*Obsidian.* Under a permanent storm deck: slate-blue sky, dark billows, rain-grey haze, lightning. Wind-combed blue grass plains, grey stone, copper-veined spires, lightning-fused glass.

| role | colour |
|---|---|
| turf (storm blue-green) | `2e5a5a` |
| turf lit | `4a8080` |
| stone (slate grey) | `5a606a` |
| stone shadow | `3a4048` |
| copper vein | `c87a3a` |
| fulgurite (sand + white glass) | `c8b48a` |
| static spark (sparingly) | `a8e0ff` |

**Rules for this world:** Cold, desaturated, wet. The only warm colour is the copper in spire rock.

In-game screenshots of today's look: `o_tempest_plains.jpg`, `o_tempest_wide.jpg`, `o_tempest_spire.jpg` (in a batch: `reference/attached/`).

<!-- batch:shared:end -->

<!-- batch:shared:start scope=world_infernum -->
### Infernum: mood and palette

*Obsidian.* Close to its star: a smoky red-black sky, the horizon glowing orange, a huge fierce sun, ash drifting. Basalt, pyroclast gravel and magma fissures.

| role | colour |
|---|---|
| basalt (black) | `1e1a1c` |
| basalt lit | `3a3236` |
| pyroclast (brown-black) | `2e2420` |
| magma (orange) | `f08a24` |
| magma hot (yellow) | `ffd060` |
| crust (dark red) | `6a2010` |

**Rules for this world:** The darkest world surface in the game; light comes from magma only.

In-game screenshots of today's look: `o_infernum_wide.jpg`, `o_infernum_fissure.jpg`, `o_infernum_night.jpg` (in a batch: `reference/attached/`).

<!-- batch:shared:end -->

<!-- batch:shared:start scope=world_noctis -->
### Noctis: mood and palette

*Nyx.* Tidally locked, in an eternal late dusk: a deep indigo sky full of stars, the Veil nebula, a teal-violet aurora, a violet-rose afterglow on one side. Gloomwood forests, fungal reaches of giant glowing lumicaps, lumen valleys of glowing lakes.

| role | colour |
|---|---|
| moss (deep violet) | `2a2050` |
| moss lit | `4a3a80` |
| soil (black-plum) | `1c1424` |
| stone (indigo grey) | `2e2c40` |
| glow cyan | `5fe8e8` |
| glow magenta | `e05ad0` |
| lumicap (pale teal glow) | `a8f0e8` |

**Rules for this world:** Everything dark and violet so the glowing flora carries the scene; glowing texels are bright and saturated (they are the light sources at night).

In-game screenshots of today's look: `nyx_noctis_lumen_valley.png`, `nyx_noctis_fungal_reach.png`, `nyx_noctis_landing.png` (in a batch: `reference/attached/`).

<!-- batch:shared:end -->

<!-- batch:shared:start scope=world_glacius -->
### Glacius: mood and palette

*Nyx.* Thin cold air under a dim violet star: washed pale blue sky, frozen plains, ice peaks, geothermal vales with steaming lava pools, crystal caverns.

| role | colour |
|---|---|
| snow (lilac white) | `eef0f8` |
| snow shadow | `c8cce0` |
| glacial ice (blue) | `8cc0e8` |
| deep ice (dark blue) | `1e3c7a` |
| rock (cold grey) | `5a6070` |
| geothermal (warm brown + lava) | `5a3a24` |
| rime crystal (cyan glow) | `9ef0ff` |

**Rules for this world:** Cold blues with a violet cast (the star); the geothermal vales are the only warm patches.

In-game screenshots of today's look: `nyx_glacius_day.png`, `nyx_glacius_geothermal.png`, `nyx_glacius_ice_cave.png` (in a batch: `reference/attached/`).

<!-- batch:shared:end -->

<!-- batch:shared:start scope=world_umbra -->
### Umbra: mood and palette

*Nyx.* Airless and dark: black sky by day and night, Nyx a hard violet point. Dark dust plains, rift valleys, drift fields of floating rocks and violet graviton crystals in bent gravity.

| role | colour |
|---|---|
| regolith (violet-black) | `24202c` |
| regolith lit | `3a3446` |
| drift moss glow (faint teal) | `4ac8b0` |
| graviton crystal (violet) | `a05aff` |
| thistle grey | `6a6878` |

**Rules for this world:** A dark world that must still read: values a step above pure black, cool violet cast.

In-game screenshots of today's look: `nyx_umbra_landing.png`, `nyx_umbra_rift.png`, `nyx_umbra_gravity_well.png` (in a batch: `reference/attached/`).

<!-- batch:shared:end -->

<!-- batch:shared:start scope=world_deep_space -->
### Derelicts, stations and wreck salvage: mood and palette

*deep space (all systems).* Things people built and lost: derelict ships and stations in the dark between stars, an old outer-belt graveyard, abandoned sites on many worlds. Same engineering language as the player's own white habitat panels — but old, dark, scorched, rusted, scoured. The Ember Nebula glows red around one field.

| role | colour |
|---|---|
| derelict plating (cold graphite) | `2e343c` |
| plating lit | `4a525c` |
| old white panel | `c8ccc8` |
| grime | `8a8470` |
| rust | `8a3a1a` |
| scorch (black-brown) | `1e1a18` |
| livery orange (faded) | `c86a2a` |
| ember rock glow | `e0602a` |

**Rules for this world:** Panels tile as a deliberate grid (they are plates): seams on the block edges, damage in a few places so a wall of them does not repeat the same dent every block.

In-game screenshots of today's look: `deepspace_brightwater_exterior.png`, `deepspace_station_exterior.png`, `20_abandoned_outpost.jpg`, `deepspace_nebula_sky.png` (in a batch: `reference/attached/`).

<!-- batch:shared:end -->

<!-- batch:shared:start scope=world_habitat -->
### Habitats and construction: mood and palette

*the player's bases (every world).* Home. The white habitat modules the player builds on every world (walls, roofs, ribs, floors, windows, domes, port collars) and the construction blocks around them. Clean white-panel sci-fi in the machine style: white enamel, graphite frames, teal life-support tags, lit panels. It must look welcoming inside and engineered outside, and sit well next to the machines.

| role | colour |
|---|---|
| enamel (white) | `e3e8eb` |
| enamel lit | `f8fafb` |
| enamel shade | `c8d0d6` |
| line | `9ba6af` |
| graphite | `2d3239` |
| teal tag | `2bb3a8` |
| light panel (warm white) | `fff4d8` |
| hazard yellow | `f2c53d` |

**Rules for this world:** Use the machine material ramps of TECHNICAL_STANDARDS §4 exactly, so a habitat and the machines in it are one family. Panels tile as a grid on purpose (seams on the block edges); interior floors are calmer than walls.

In-game screenshots of today's look: `base_exterior.png`, `interior_quarters.png`, `m_25_habitat_interior.jpg`, `15_moon_base.jpg` (in a batch: `reference/attached/`).

<!-- batch:shared:end -->

<!-- batch:shared:start scope=world_odyssey -->
### The Odyssey (interior decor): mood and palette

*the expedition flagship.* The capital ship the player lives on: warmer and more refined than a habitat — navy and white with a teal pinstripe, warm pale floor tiles in living areas, carpet in quarters, grates and hazard edges in the hangar and engineering. It should feel like a ship with a crew, not a station.

| role | colour |
|---|---|
| hull white | `e8ecee` |
| hull shade | `c4ccd2` |
| navy band | `1e2c4a` |
| teal pinstripe | `3ac0b0` |
| floor tile (warm pale) | `e8e0d0` |
| carpet (navy) | `24304e` |
| grate graphite | `2d3239` |
| hazard yellow | `f2c53d` |

**Rules for this world:** Same material ramps as the habitats and machines (TECHNICAL_STANDARDS §4) plus the navy/teal livery. Decks are seen across long corridors: seams align on block edges, no busy centre motif.

In-game screenshots of today's look: `odyssey_corridor_upper.jpg`, `odyssey_hangar_floor.jpg`, `live_galley.jpg`, `live_bridge_stations.jpg` (in a batch: `reference/attached/`).

<!-- batch:shared:end -->

<!-- batch:shared:start scope=world_ores -->
### Planet ores (one family): mood and palette

*every world.* Every world hides the vanilla resources (iron, copper, gold, redstone, lapis, emerald, diamond, coal) in its own host rock, plus its own minerals (ilmenite, hematite, iridium, rhenium, ferrite, infernite, vent sulfides, abyssal nodules, aether crystal). A player must recognise "that is gold" on any world at a glance, and "that is Venus rock" too.

| role | colour |
|---|---|
| iron (pink-beige) | `d8af93` |
| copper (orange + verdigris) | `e0804a` |
| gold (yellow) | `f8d038` |
| redstone (red, slightly glowing) | `e02818` |
| lapis (deep blue) | `2a50c8` |
| emerald (green) | `3ad86a` |
| diamond (cyan) | `6ae8e0` |
| coal (black, glossy) | `1c1c1c` |

**Rules for this world:** Family rules: (1) the host rock texels are **exactly** that world's rock texture (from its own batch), so an ore block sits in a wall of its host without a seam; (2) each resource has **one** mineral shape language across all worlds (iron = rounded nuggets, copper = branching veins with verdigris, gold = bright flecks and nuggets, redstone = glowing dots, lapis = flat chips, emerald = faceted crystals, diamond = faceted cyan gems, coal = glossy black lumps) in that resource's vanilla-like colour, so it is recognised anywhere; (3) the layout of the mineral differs between worlds (do not stamp the same pattern into every host); (4) 3-5 mineral clusters, each with a lit top-left rim and a dark outline so it reads at 10 blocks; (5) Starhaven's own minerals get their own shape and colour, never a recolour of a vanilla one.

In-game screenshots of today's look: `geo_moon_ilmenite_outcrop.jpg`, `geo_mars_hematite_bed.jpg`, `o_ferrus_lode.jpg` (in a batch: `reference/attached/`).

<!-- batch:shared:end -->

## Batches

Hand-over order (the Moon first: the player named it).

| batch | title | worlds | blocks | files |
|---|---|---|---|---|
| `t01_moon` | The Moon | The Moon | 5 | 6 |
| `t02_mars` | Mars | Mars | 9 | 17 |
| `t03_habitats` | Habitats and construction blocks | Habitats and construction | 16 | 25 |
| `t04_mercury_venus` | Mercury and Venus | Mercury, Venus | 8 | 13 |
| `t05_asteroids_rings` | Asteroid belt and Saturn's rings | Asteroid belt and Saturn's rings | 4 | 4 |
| `t06_europa` | Europa | Europa | 6 | 8 |
| `t07_titan_enceladus` | Titan and Enceladus | Titan, Enceladus | 9 | 13 |
| `t08_ores_sol` | Ores of the Sol system | Planet ores (one family) | 18 | 18 |
| `t09_halcyon_terrain` | Halcyon worlds: ground | Viridia, Aetheris, Vulkar, Neridia | 11 | 15 |
| `t10_halcyon_flora` | Halcyon worlds: plants, fungi, wood and crops | Viridia, Aetheris, Vulkar, Neridia | 21 | 30 |
| `t11_elysian_terrain` | Elysian worlds: ground | Aurora, Zephyria, Pelagia | 15 | 17 |
| `t12_elysian_flora` | Aurora and Zephyria: trees and plants | Aurora, Zephyria | 19 | 21 |
| `t13_elysian_sea_crops` | Pelagia plants, reefs and the Elysian crops | Pelagia, Aurora | 11 | 24 |
| `t14_obsidian` | Obsidian worlds: Ferrus, Tempest, Infernum | Ferrus, Tempest, Infernum | 22 | 26 |
| `t15_nyx` | Nyx worlds: Noctis, Glacius, Umbra | Noctis, Glacius, Umbra | 31 | 36 |
| `t16_ores_exoplanets` | Ores of Halcyon, Elysian, Obsidian and Nyx | Planet ores (one family) | 32 | 32 |
| `t17_deep_space` | Derelicts, stations and salvage | Derelicts, stations and wreck salvage | 10 | 11 |
| `t18_odyssey_decor` | The Odyssey: decks, hull, beams | The Odyssey (interior decor) | 8 | 18 |

## Batch `t01_moon`: The Moon

The Moon is the first world every player lands on and the one the player named. This batch is the **pilot of the block-texture format**: five blocks, so the look of Starhaven terrain is agreed before the other worlds follow. Today the Moon reads as flat plastic: the regolith is one pale grey with the same three crater dots on every block (see `14_moon_terrain.jpg`: whole crater rims become one grey sheet, only ambient occlusion shows the terraces), the rock looks like cobblestone in a grid, and the ice is a stamped crystal pattern. Aim: a real lunar surface — powdery highland regolith with soft micro-craters and pebbles, darker cool maria basalt, chunky grey rock with fractures, bright anorthosite, and ice that looks like frost in rock, not crystals on a tile. The Moon's ores (`moon_iron_ore`, `moon_copper_ore`, `ilmenite_ore`) follow in `t08_ores_sol` on top of your new `lunar_rock`.

<a id="starhaven:lunar_regolith"></a>
### starhaven:lunar_regolith

**Lunar Regolith** · terrain · The Moon · batch `t01_moon` (The Moon) · priority **high** · landscape share **dominant**

- **What it is:** Lunar Regolith: the powdery grey topsoil of the Moon.
- **Where the player meets it:** The surface of the whole Moon (every biome), a few blocks deep over lunar rock; the floor of every crater and the ground round the player's first base.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `lunar_rock`, `lunar_basalt`, `anorthosite`, `lunar_ice`, `habitat_base`.
- **Shape:** full cube with its own top/bottom. No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the texture must look right in any rotation (no directional detail except the top-left light).
- **Today:** Top: one flat grey with the same three crater dots on every block; from the air the Moon is a uniform sheet and the terrain reads only through ambient occlusion. Side: almost a flat fill with a faint band.
- **Direction:** Fine powder with soft micro-craters (lit rim top-left, shadow bottom-right), a few pebbles and a hint of footprint-soft texture; calm enough to cover kilometres, varied enough that no crater repeats every block. The side shows the powder over a slightly darker, grittier layer so terraces and crater rims read.

Files (deliver as `lunar_regolith/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `lunar_regolith.png` | up, down | 16x16 | opaque | seamless | — | 6 / 0.1 / 9.4 / 0.36, 0.81 |
| `lunar_regolith_side.png` | sides | 16x16 | opaque | seamless_x | — | 7 / 0.03 / 9.4 / 0.0, 0.0 |

- Random rotation: the top (and the sides, which swap with it) appear in four rotations.


<a id="starhaven:lunar_rock"></a>
### starhaven:lunar_rock

**Lunar Rock** · terrain · The Moon · batch `t01_moon` (The Moon) · priority **high** · landscape share **dominant**

- **What it is:** Lunar Rock: the Moon's bedrock (its "stone").
- **Where the player meets it:** Everything under the regolith; exposed in crater walls, lava tubes, every cave and mine. Host of the Moon's iron, copper and ilmenite ores.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `lunar_regolith`, `lunar_basalt`, `moon_iron_ore`, `moon_copper_ore`, `ilmenite_ore`, `anorthosite`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Reads like vanilla cobblestone in grey: rounded cells with dark outlines that line up into a grid when tiled (seam ratio 1.5-1.8 measured).
- **Direction:** Massive grey rock with angular fractures and a few vesicles, more like stone than cobble; seamless; the ores of t08 are painted on top of it, so leave room (no big feature in the middle).

Files (deliver as `lunar_rock/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `lunar_rock.png` | all | 16x16 | opaque | seamless | — | 5 / 0.08 / 26.0 / 1.46, 1.76 |


<a id="starhaven:lunar_basalt"></a>
### starhaven:lunar_basalt

**Mare Basalt** · terrain · The Moon · batch `t01_moon` (The Moon) · priority **medium** · landscape share **common**

- **What it is:** Mare Basalt: dark volcanic rock of the lunar seas (maria).
- **Where the player meets it:** Under the regolith of the dark maria regions, in lava tube walls and the ilmenite outcrops.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `lunar_regolith`, `lunar_rock`, `ilmenite_ore`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Dark grey with scattered dots; fine as a colour, but featureless at a distance.
- **Direction:** Cool dark grey basalt with small gas vesicles and a faint flow direction; clearly darker and cooler than lunar rock.

Files (deliver as `lunar_basalt/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `lunar_basalt.png` | all | 16x16 | opaque | seamless | — | 6 / 0.06 / 9.8 / 0.23, 0.0 |


<a id="starhaven:lunar_ice"></a>
### starhaven:lunar_ice

**Lunar Ice** · terrain · The Moon · batch `t01_moon` (The Moon) · priority **medium** · landscape share **rare**

- **What it is:** Lunar Ice: water ice frozen in permanently shadowed craters.
- **Where the player meets it:** Pockets in the shadowed floors of polar craters and lava tubes: a prize to find (oxygen and water).
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Must read well next to:** `lunar_rock`, `lunar_regolith`, `lunar_basalt`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Five stamped crystals on near-black: reads as a gem block, not ice, and repeats obviously.
- **Direction:** Frost-white and pale blue ice mixed with grey regolith grains — dirty, granular, glinting; it must pop out of a dark crater floor but still look like part of the ground.

Files (deliver as `lunar_ice/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `lunar_ice.png` | all | 16x16 | opaque | seamless | — | 10 / 0.07 / 57.2 / 0.81, 0.56 |


<a id="starhaven:anorthosite"></a>
### starhaven:anorthosite

**Anorthosite** · terrain · The Moon · batch `t01_moon` (The Moon) · priority **medium** · landscape share **common**

- **What it is:** Anorthosite: the bright, chalky rock of the lunar highlands.
- **Where the player meets it:** Veins and outcrops in the highlands; research material (grows Photonic Crystals in orbit).
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `lunar_rock`, `lunar_regolith`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** White with scattered grey specks, close to the regolith in value.
- **Direction:** Bright, slightly warm white rock with feldspar-like blocky crystal faces; brighter than regolith, never pure white.

Files (deliver as `anorthosite/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `anorthosite.png` | all | 16x16 | opaque | seamless | — | 8 / 0.2 / 18.3 / 0.8, 0.66 |


## Batch `t02_mars`: Mars

Mars is the second world and the first big one (six regions). Today its blocks are clean but plain: flat dust with faint stripes, a regolith side whose horizontal bands show as stripes when stacked, basalt that looks like brick columns, ice that looks like a stamped decal. Aim: wind-worked dust ripples, gritty rust regolith, blocky red rock, warm-black basalt, canyon walls of layered sediment that read as strata from far away, and polar ice dusted with rust. `mars_dust` and `layered_sediment` have **two** random variants each: make them differ in detail but not in brightness, so fields do not checkerboard.

<a id="starhaven:mars_regolith"></a>
### starhaven:mars_regolith

**Martian Regolith** · terrain · Mars · batch `t02_mars` (Mars) · priority **high** · landscape share **dominant**

- **What it is:** Martian Regolith: rust-orange soil, the ground of Mars.
- **Where the player meets it:** The top layer of the plains, highlands and canyons; what the player walks on most on Mars.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `mars_dust`, `mars_rock`, `ferric_clay`, `layered_sediment`, `mars_basalt`.
- **Shape:** full cube with its own top/bottom. No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the texture must look right in any rotation (no directional detail except the top-left light).
- **Today:** Top: orange with dark blobs in a regular spacing; side: horizontal stripes that line up into bars when stacked (seam_y 7.6 measured); bottom almost a flat fill.
- **Direction:** Gritty rust soil with small stones and wind-scoured texture, seamless; the side shows the soil grading into rock; the bottom is the darker, damp-looking underside.

Files (deliver as `mars_regolith/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `mars_regolith_bottom.png` | down | 16x16 | opaque | seamless | — | 6 / 0.04 / 4.9 / 0.0, 0.0 |
| `mars_regolith_side.png` | sides | 16x16 | opaque | seamless_x | — | 11 / 0.06 / 13.7 / 0.0, 7.59 |
| `mars_regolith_top.png` | up | 16x16 | opaque | seamless | — | 9 / 0.08 / 15.7 / 0.75, 1.28 |

- Random rotation: the top (and the sides, which swap with it) appear in four rotations.


<a id="starhaven:mars_dust"></a>
### starhaven:mars_dust

**Martian Dust** · terrain · Mars · batch `t02_mars` (Mars) · priority **high** · landscape share **dominant**

- **What it is:** Martian Dust: soft butterscotch dust in drifts and basins.
- **Where the player meets it:** The dust basins and drifts on top of the plains; two random variants of the top.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `mars_regolith`, `mars_rock`, `layered_sediment`.
- **Shape:** full cube with its own top/bottom. No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the texture must look right in any rotation (no directional detail except the top-left light).
- **Today:** Pale stripes of nearly one colour; the side is a 3-colour fill. Measured: `mars_dust_side.png` shows a horizontal seam when tiled (2.52 x the inner step).
- **Direction:** Fine wind ripples (curved, irregular, not parallel stripes), very calm; the two top variants differ in ripple layout but not brightness. Lighter than regolith.

Files (deliver as `mars_dust/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `mars_dust_side.png` | down, sides | 16x16 | opaque | seamless | — | 3 / 0.0 / 5.9 / 0.61, 2.52 |
| `mars_dust_top.png` | up | 16x16 | opaque | seamless | — | 5 / 0.03 / 8.5 / 0.46, 0.25 |
| `mars_dust_top_b.png` | up | 16x16 | opaque | seamless | — | 5 / 0.03 / 8.4 / 0.48, 0.81 |

- The blockstate picks between several models at random (variants such as `_b`): every variant file is delivered and all of them must tile with each other.
- Random rotation: the top (and the sides, which swap with it) appear in four rotations.


<a id="starhaven:mars_rock"></a>
### starhaven:mars_rock

**Martian Rock** · terrain · Mars · batch `t02_mars` (Mars) · priority **high** · landscape share **dominant**

- **What it is:** Martian Rock: the red-brown bedrock of Mars.
- **Where the player meets it:** Under the soil everywhere, cliffs, hoodoos and arches, caves; host of the Mars ores.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `mars_regolith`, `mars_basalt`, `layered_sediment`, `mars_copper_ore`, `mars_redstone_ore`, `hematite_ore`.
- **Shape:** full cube, one texture on all six faces. No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the texture must look right in any rotation (no directional detail except the top-left light).
- **Today:** Blocky cells with dark outlines like brown cobblestone.
- **Direction:** Massive rust-brown rock with fractures and a few embedded pebbles; leave space for ores.

Files (deliver as `mars_rock/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `mars_rock.png` | all | 16x16 | opaque | seamless | — | 8 / 0.1 / 16.0 / 0.65, 1.02 |

- Random rotation: the top (and the sides, which swap with it) appear in four rotations.


<a id="starhaven:mars_basalt"></a>
### starhaven:mars_basalt

**Martian Basalt** · terrain · Mars · batch `t02_mars` (Mars) · priority **medium** · landscape share **common**

- **What it is:** Martian Basalt: dark volcanic rock of the volcanic region.
- **Where the player meets it:** Volcanic fields and the lower canyon walls; columnar where exposed.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `mars_rock`, `volcanic_cinder`, `mars_regolith`.
- **Shape:** full cube with its own top/bottom. No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the texture must look right in any rotation (no directional detail except the top-left light).
- **Today:** The side looks like dark bricks (vertical rectangles in rows).
- **Direction:** Warm black basalt; the side reads as columnar jointing (vertical, irregular), the top as hexagon-ish column ends.

Files (deliver as `mars_basalt/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `mars_basalt_side.png` | sides | 16x16 | opaque | seamless_x | — | 5 / 0.04 / 15.6 / 1.1, 0.0 |
| `mars_basalt_top.png` | up, down | 16x16 | opaque | seamless | — | 4 / 0.05 / 21.7 / 0.75, 1.51 |

- Random rotation: the top (and the sides, which swap with it) appear in four rotations.


<a id="starhaven:layered_sediment"></a>
### starhaven:layered_sediment

**Layered Sediment** · terrain · Mars · batch `t02_mars` (Mars) · priority **high** · landscape share **common**

- **What it is:** Layered Sediment: banded sedimentary rock of the canyons.
- **Where the player meets it:** Canyon walls and arches: whole cliffs of it. Two random side variants.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `mars_rock`, `mars_regolith`, `mars_dust`, `ferric_clay`.
- **Shape:** full cube with its own top/bottom. No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the texture must look right in any rotation (no directional detail except the top-left light).
- **Today:** Soft ochre bands; fine, but the bands are too uniform to read as strata from far away.
- **Direction:** Strong horizontal strata in ochre, tan and rust that read from 50 blocks; seamless left-right, the band layout of the two variants offset so a cliff does not look striped like a flag.

Files (deliver as `layered_sediment/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `layered_sediment_side.png` | sides | 16x16 | opaque | seamless | — | 8 / 0.04 / 12.0 / 0.81, 0.95 |
| `layered_sediment_side_b.png` | sides | 16x16 | opaque | seamless | — | 8 / 0.04 / 11.5 / 0.54, 1.1 |
| `layered_sediment_top.png` | up, down | 16x16 | opaque | seamless | — | 3 / 0.0 / 6.1 / 0.43, 0.0 |

- The blockstate picks between several models at random (variants such as `_b`): every variant file is delivered and all of them must tile with each other.
- Random rotation: the top (and the sides, which swap with it) appear in four rotations.


<a id="starhaven:ferric_clay"></a>
### starhaven:ferric_clay

**Ferric Clay** · terrain · Mars · batch `t02_mars` (Mars) · priority **medium** · landscape share **accent**

- **What it is:** Ferric Clay: iron-rich red clay of the plains.
- **Where the player meets it:** Beds in the plains near water ice; research material.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `mars_regolith`, `mars_rock`.
- **Shape:** full cube, one texture on all six faces. No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the texture must look right in any rotation (no directional detail except the top-left light).
- **Today:** Flat red with a few lines: almost a solid colour.
- **Direction:** Smooth, slightly glossy brick-red clay with drying cracks; redder and smoother than regolith.

Files (deliver as `ferric_clay/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ferric_clay.png` | all | 16x16 | opaque | seamless | — | 7 / 0.02 / 7.4 / 0.11, 0.0 |

- Random rotation: the top (and the sides, which swap with it) appear in four rotations.


<a id="starhaven:volcanic_cinder"></a>
### starhaven:volcanic_cinder

**Volcanic Cinder** · terrain · Mars · batch `t02_mars` (Mars) · priority **medium** · landscape share **accent**

- **What it is:** Volcanic Cinder: loose glassy cinder of the volcanic region.
- **Where the player meets it:** Volcanic fields round the vents and the hematite beds.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `mars_basalt`, `mars_rock`.
- **Shape:** full cube, one texture on all six faces. No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the texture must look right in any rotation (no directional detail except the top-left light).
- **Today:** Dark with orange dots evenly spread: reads as glowing embers everywhere.
- **Direction:** Porous dark red-black cinder grains, an occasional dull orange glint; not glowing.

Files (deliver as `volcanic_cinder/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `volcanic_cinder.png` | all | 16x16 | opaque | seamless | — | 8 / 0.16 / 18.7 / 0.88, 0.0 |

- Random rotation: the top (and the sides, which swap with it) appear in four rotations.


<a id="starhaven:polar_ice"></a>
### starhaven:polar_ice

**Polar Ice** · terrain · Mars · batch `t02_mars` (Mars) · priority **medium** · landscape share **common**

- **What it is:** Polar Ice: the ice of the Martian polar caps (also in Mercury's shadowed craters).
- **Where the player meets it:** The polar region's caps and glacier caves; small deposits in Mercury's polar craters.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `mars_regolith`, `subsurface_ice`, `mars_rock`.
- **Shape:** full cube with its own top/bottom. No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the texture must look right in any rotation (no directional detail except the top-left light).
- **Today:** Top almost plain white; side white with brown stripes that tile into bars.
- **Direction:** Dusty white ice with wind-polished swirls; the side shows annual layers of ice and rust dust, irregular so a stacked wall does not stripe.

Files (deliver as `polar_ice/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `polar_ice_side.png` | sides | 16x16 | opaque | seamless_x | — | 7 / 0.03 / 33.9 / 0.0, 3.35 |
| `polar_ice_top.png` | up, down | 16x16 | opaque | seamless | — | 4 / 0.03 / 8.2 / 1.46, 1.7 |

- Random rotation: the top (and the sides, which swap with it) appear in four rotations.


<a id="starhaven:subsurface_ice"></a>
### starhaven:subsurface_ice

**Subsurface Ice** · terrain · Mars · batch `t02_mars` (Mars) · priority **medium** · landscape share **rare**

- **What it is:** Subsurface Ice: ice lenses in the Martian soil.
- **Where the player meets it:** Under the plains, highlands and dust basins; glacier caves. Mined for water.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Must read well next to:** `mars_regolith`, `mars_rock`, `polar_ice`.
- **Shape:** full cube, one texture on all six faces. No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the texture must look right in any rotation (no directional detail except the top-left light).
- **Today:** Blue blobs stamped on brown in a regular grid.
- **Direction:** Rust soil with veins and lenses of blue-white ice, irregular, granular.

Files (deliver as `subsurface_ice/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `subsurface_ice.png` | all | 16x16 | opaque | seamless | — | 13 / 0.14 / 60.9 / 0.48, 0.37 |

- Random rotation: the top (and the sides, which swap with it) appear in four rotations.


## Batch `t03_habitats`: Habitats and construction blocks

These are the walls, roofs, floors and windows of the player's home on every world, so after the Moon and Mars they are what the player looks at most. The habitat modules are built by the Habitat Builder from these blocks (the shapes are fixed models; you only remake their textures). They must match the new machine look (white enamel, graphite, teal tags; TECHNICAL_STANDARDS §4) because the machines stand inside them. Several textures are shared by several blocks (see "also used by").

<a id="starhaven:habitat_wall_panel"></a>
### starhaven:habitat_wall_panel

**Habitat Wall Panel** · building blocks · Habitats and construction · batch `t03_habitats` (Habitats and construction blocks) · priority **high** · landscape share **structure**

- **What it is:** Habitat Wall Panel: the wall of a habitat module (plain, stripe, vent and hatch styles).
- **Where the player meets it:** Every habitat wall on every world, inside and out; `habitat_panel` is also the plain face of the collar, hazard frame, hull edge, rib, roof and ceiling light.
- **How much of the view it fills:** structure: built structures the player explores (derelicts, stations, ruins): framed panels that line up into walls and floors.
- **Must read well next to:** `habitat_roof`, `habitat_rib`, `habitat_floor`, `habitat_window`, `habitat_hazard_frame`.
- **Shape:** block. Has a facing: the front texture faces the player who placed it.
- **Today:** Clean but flat; the stripe and vent styles are close to the plain one.
- **Direction:** White enamel panel with graphite seams on the block edges, a lit top-left bevel; stripe = a teal life-support band, vent = a recessed graphite grille, hatch = a service hatch with a handle. Calm enough for a whole wall.

Files (deliver as `habitat_wall_panel/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `habitat_panel.png` | up, down, sides | 16x16 | opaque | framed | — | 3 / 0.01 / 8.2 / 0.0, 21.55 |
| `habitat_panel_hatch.png` | north | 16x16 | opaque | framed | — | 11 / 0.02 / 45.6 / 0.0, 2.09 |
| `habitat_panel_stripe.png` | north, south | 16x16 | opaque | framed | — | 7 / 0.01 / 44.0 / 0.0, 3.53 |
| `habitat_panel_vent.png` | north, south | 16x16 | opaque | framed | — | 11 / 0.0 / 75.3 / 0.0, 1.38 |

- Also drawn by `habitat_ceiling_light`, `habitat_collar`, `habitat_hazard_frame`, `habitat_hull_edge`, `habitat_rib`, `habitat_roof` (stairs, slabs, walls, variants): the texture must also work cut into those shapes.


<a id="starhaven:habitat_roof"></a>
### starhaven:habitat_roof

**Habitat Roof** · building blocks · Habitats and construction · batch `t03_habitats` (Habitats and construction blocks) · priority **high** · landscape share **structure**

- **What it is:** Habitat Roof: the roof plating of a module (and `habitat_ceiling`, its inside face).
- **Where the player meets it:** Every module roof; the ceiling texture is the inside of the roof, rib and hull edge.
- **How much of the view it fills:** structure: built structures the player explores (derelicts, stations, ruins): framed panels that line up into walls and floors.
- **Must read well next to:** `habitat_wall_panel`, `habitat_rib`, `habitat_ceiling_light`.
- **Shape:** block. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Roof: weatherproof plating, slightly darker than the walls; ceiling: a calm light panel grid that makes rooms feel lit.

Files (deliver as `habitat_roof/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `habitat_ceiling.png` | down | 16x16 | opaque | framed | — | 4 / 0.0 / 24.8 / 3.83, 3.83 |
| `habitat_roof.png` | up | 16x16 | opaque | framed | — | 3 / 0.03 / 11.2 / 9.78, 9.78 |

- Also drawn by `habitat_hull_edge`, `habitat_rib` (stairs, slabs, walls, variants): the texture must also work cut into those shapes.


<a id="starhaven:habitat_rib"></a>
### starhaven:habitat_rib

**Habitat Rib** · building blocks · Habitats and construction · batch `t03_habitats` (Habitats and construction blocks) · priority **medium** · landscape share **structure**

- **What it is:** Habitat Rib: the structural rib between module sections.
- **Where the player meets it:** Corners and frames of modules, the base ring, the dome's frame.
- **How much of the view it fills:** structure: built structures the player explores (derelicts, stations, ruins): framed panels that line up into walls and floors.
- **Must read well next to:** `habitat_wall_panel`, `habitat_roof`.
- **Shape:** block. Has a facing: the front texture faces the player who placed it.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Graphite structural member with bolts and a teal tag, reading as the frame the panels hang on.

Files (deliver as `habitat_rib/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `habitat_rib.png` | up, down, sides | 16x16 | opaque | framed | — | 5 / 0.06 / 16.9 / 0.0, 1.89 |

- Also drawn by `habitat_base`, `habitat_dome_glass`, `habitat_hull_edge` (stairs, slabs, walls, variants): the texture must also work cut into those shapes.


<a id="starhaven:habitat_floor"></a>
### starhaven:habitat_floor

**Habitat Floor** · building blocks · Habitats and construction · batch `t03_habitats` (Habitats and construction blocks) · priority **high** · landscape share **interior**

- **What it is:** Habitat Floor: the floor plate of every module.
- **Where the player meets it:** Inside every habitat (also the top of the base and the floor trim).
- **How much of the view it fills:** interior: indoor or player-built surfaces (habitats, the Odyssey, farms and trays): clean and readable, consistent with the machines beside them.
- **Must read well next to:** `habitat_floor_trim`, `habitat_base`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Calm graphite-and-steel floor plate with anti-slip tread, seams on the block edges; darker than the walls.

Files (deliver as `habitat_floor/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `habitat_floor.png` | all | 16x16 | opaque | framed | — | 4 / 0.17 / 20.9 / 2.07, 2.07 |

- Also drawn by `habitat_floor_trim` (stairs, slabs, walls, variants): the texture must also work cut into those shapes.


<a id="starhaven:habitat_floor_trim"></a>
### starhaven:habitat_floor_trim

**Habitat Floor Trim** · building blocks · Habitats and construction · batch `t03_habitats` (Habitats and construction blocks) · priority **medium** · landscape share **interior**

- **What it is:** Habitat Floor Trim: the edge strip where floor meets wall (straight and corner).
- **Where the player meets it:** Along every inside wall of a module.
- **How much of the view it fills:** interior: indoor or player-built surfaces (habitats, the Odyssey, farms and trays): clean and readable, consistent with the machines beside them.
- **Must read well next to:** `habitat_floor`, `habitat_wall_panel`.
- **Shape:** block. Has a facing: the front texture faces the player who placed it.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** A teal or white skirting strip matching the floor plate; the corner version turns 90 degrees cleanly.

Files (deliver as `habitat_floor_trim/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `habitat_floor_trim.png` | up | 16x16 | opaque | framed | — | 8 / 0.13 / 34.9 / 1.26, 2.59 |
| `habitat_floor_trim_corner.png` | up | 16x16 | opaque | framed | — | 9 / 0.11 / 43.7 / 2.22, 2.22 |


<a id="starhaven:habitat_base"></a>
### starhaven:habitat_base

**Habitat Base** · building blocks · Habitats and construction · batch `t03_habitats` (Habitats and construction blocks) · priority **medium** · landscape share **structure**

- **What it is:** Habitat Base: the foundation ring a module stands on.
- **Where the player meets it:** Under every module, touching the ground of each world.
- **How much of the view it fills:** structure: built structures the player explores (derelicts, stations, ruins): framed panels that line up into walls and floors.
- **Must read well next to:** `habitat_floor`, `habitat_rib`, `lunar_regolith`, `mars_regolith`.
- **Shape:** block. Has a facing: the front texture faces the player who placed it.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Heavy graphite foundation with feet and hazard marks; must sit well on grey and rust ground alike.

Files (deliver as `habitat_base/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `habitat_base.png` | north, west | 16x16 | opaque | framed | — | 7 / 0.0 / 45.7 / 0.0, 14.55 |


<a id="starhaven:habitat_window"></a>
### starhaven:habitat_window

**Habitat Window Frame** · building blocks · Habitats and construction · batch `t03_habitats` (Habitats and construction blocks) · priority **medium** · landscape share **structure**

- **What it is:** Habitat Window Frame: a window module (frame and pane).
- **Where the player meets it:** Window walls of modules.
- **How much of the view it fills:** structure: built structures the player explores (derelicts, stations, ruins): framed panels that line up into walls and floors.
- **Must read well next to:** `habitat_wall_panel`, `habitat_glass`.
- **Shape:** block. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** White frame with a graphite gasket; the pane translucent pale glass with one gloss streak (TECHNICAL_STANDARDS §7).

Files (deliver as `habitat_window/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `habitat_window_frame.png` | up, down, sides | 16x16 | opaque | framed | — | 4 / 0.0 / 20.5 / 3.83, 3.83 |
| `habitat_window_pane.png` | up, down, sides | 16x16 | translucent | framed | — | 3 / 0.04 / 5.7 / 0.0, 0.0 |

- Translucent: semi-transparent texels allowed; keep the overall opacity close to today so what is behind stays readable.
- Also drawn by `habitat_dome_glass` (stairs, slabs, walls, variants): the texture must also work cut into those shapes.


<a id="starhaven:habitat_glass"></a>
### starhaven:habitat_glass

**Habitat Window** · building blocks · Habitats and construction · batch `t03_habitats` (Habitats and construction blocks) · priority **medium** · landscape share **structure**

- **What it is:** Habitat Window glass (full block).
- **Where the player meets it:** Glass walls and the observation module.
- **How much of the view it fills:** structure: built structures the player explores (derelicts, stations, ruins): framed panels that line up into walls and floors.
- **Must read well next to:** `habitat_window`, `habitat_dome_glass`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Clean translucent glass with a thin frame line, as the block glass ramp of §4.

Files (deliver as `habitat_glass/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `habitat_glass.png` | all | 16x16 | translucent | framed | — | 7 / 0.05 / 22.9 / 3.49, 3.49 |

- Translucent: semi-transparent texels allowed; keep the overall opacity close to today so what is behind stays readable.


<a id="starhaven:habitat_dome_glass"></a>
### starhaven:habitat_dome_glass

**Habitat Dome Glass** · building blocks · Habitats and construction · batch `t03_habitats` (Habitats and construction blocks) · priority **medium** · landscape share **structure**

- **What it is:** Habitat Dome Glass: the panes of the greenhouse/observation dome.
- **Where the player meets it:** The dome module.
- **How much of the view it fills:** structure: built structures the player explores (derelicts, stations, ruins): framed panels that line up into walls and floors.
- **Must read well next to:** `habitat_rib`, `habitat_window`.
- **Shape:** block. Has a facing: the front texture faces the player who placed it.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Translucent panes in a thin hex/triangle frame, so the dome reads as a geodesic structure.

Files (deliver as `habitat_dome_glass/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `habitat_dome_pane.png` | up, down, sides | 16x16 | translucent | framed | — | 2 / 0.03 / 7.0 / 0.0, 0.0 |

- Translucent: semi-transparent texels allowed; keep the overall opacity close to today so what is behind stays readable.


<a id="starhaven:habitat_collar"></a>
### starhaven:habitat_collar

**Habitat Port Collar** · building blocks · Habitats and construction · batch `t03_habitats` (Habitats and construction blocks) · priority **medium** · landscape share **structure**

- **What it is:** Habitat Port Collar: the docking collar joining two modules (face and lip).
- **Where the player meets it:** Between modules, round every port.
- **How much of the view it fills:** structure: built structures the player explores (derelicts, stations, ruins): framed panels that line up into walls and floors.
- **Must read well next to:** `habitat_wall_panel`, `habitat_hazard_frame`.
- **Shape:** block. Has a facing: the front texture faces the player who placed it.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Heavy ring plating with a hazard-striped lip and clamp bolts.

Files (deliver as `habitat_collar/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `habitat_collar.png` | up, down, sides | 16x16 | opaque | framed | — | 5 / 0.06 / 13.8 / 5.45, 6.23 |
| `habitat_collar_lip.png` | up, down, north, east, west | 16x16 | opaque | framed | — | 3 / 0.0 / 22.0 / 15.0, 15.0 |


<a id="starhaven:habitat_hazard_frame"></a>
### starhaven:habitat_hazard_frame

**Airlock Door Frame** · building blocks · Habitats and construction · batch `t03_habitats` (Habitats and construction blocks) · priority **medium** · landscape share **structure**

- **What it is:** Airlock Door Frame: the hazard-striped frame round an airlock (and its lamp).
- **Where the player meets it:** Round every airlock door.
- **How much of the view it fills:** structure: built structures the player explores (derelicts, stations, ruins): framed panels that line up into walls and floors.
- **Must read well next to:** `habitat_collar`, `habitat_wall_panel`.
- **Shape:** block. Has a facing: the front texture faces the player who placed it.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Yellow/black hazard border (one of the few places hazard stripes belong), the lamp face a dark lens that reads as an airlock status light.

Files (deliver as `habitat_hazard_frame/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `habitat_airlock_lamp.png` | up, down, sides | 16x16 | opaque | framed | — | 7 / 0.0 / 51.6 / 0.0, 0.0 |
| `habitat_hazard.png` | up, down, sides | 16x16 | opaque | framed | — | 3 / 0.12 / 90.3 / 1.0, 1.0 |


<a id="starhaven:habitat_hull_edge"></a>
### starhaven:habitat_hull_edge

**Habitat Hull Edge** · building blocks · Habitats and construction · batch `t03_habitats` (Habitats and construction blocks) · priority **medium** · landscape share **structure**

- **What it is:** Habitat Hull Edge: the rounded edge between wall and roof (its light strip).
- **Where the player meets it:** Top edges of every module; the light strip runs along the inside.
- **How much of the view it fills:** structure: built structures the player explores (derelicts, stations, ruins): framed panels that line up into walls and floors.
- **Must read well next to:** `habitat_roof`, `habitat_wall_panel`.
- **Shape:** block. Has a facing: the front texture faces the player who placed it.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** A warm white light strip in a graphite channel.

Files (deliver as `habitat_hull_edge/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `habitat_light_strip.png` | up, down, north, east, west | 16x16 | opaque | framed | — | 4 / 0.0 / 39.7 / 0.0, 0.0 |


<a id="starhaven:habitat_light"></a>
### starhaven:habitat_light

**Habitat Light** · building blocks · Habitats and construction · batch `t03_habitats` (Habitats and construction blocks) · priority **medium** · landscape share **interior**

- **What it is:** Habitat Light: a light panel block (also inside the dome and ceiling light).
- **Where the player meets it:** Ceilings and walls of rooms.
- **How much of the view it fills:** interior: indoor or player-built surfaces (habitats, the Odyssey, farms and trays): clean and readable, consistent with the machines beside them.
- **Must read well next to:** `habitat_roof`, `habitat_ceiling_light`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (lit).
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** A diffuser panel of warm white light in a slim white frame: the brightest thing in the room.

Files (deliver as `habitat_light/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `habitat_light.png` | all | 16x16 | opaque | framed | — | 7 / 0.03 / 27.5 / 6.26, 6.26 |

- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.
- Also drawn by `habitat_ceiling_light`, `habitat_dome_glass` (stairs, slabs, walls, variants): the texture must also work cut into those shapes.


<a id="starhaven:habitat_ceiling_light"></a>
### starhaven:habitat_ceiling_light

**Habitat Ceiling Light** · building blocks · Habitats and construction · batch `t03_habitats` (Habitats and construction blocks) · priority **medium** · landscape share **interior**

- **What it is:** Habitat Ceiling Light (its roof face).
- **Where the player meets it:** Module ceilings.
- **How much of the view it fills:** interior: indoor or player-built surfaces (habitats, the Odyssey, farms and trays): clean and readable, consistent with the machines beside them.
- **Must read well next to:** `habitat_roof`, `habitat_light`.
- **Shape:** block. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Roof plating with an inset light panel.

Files (deliver as `habitat_ceiling_light/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `habitat_roof_light.png` | up | 16x16 | opaque | framed | — | 9 / 0.03 / 73.9 / 1.69, 1.69 |


<a id="starhaven:deck_plating"></a>
### starhaven:deck_plating

**Deck Plating** · building blocks · Habitats and construction · batch `t03_habitats` (Habitats and construction blocks) · priority **medium** · landscape share **structure**

- **What it is:** Deck Plating: the station/landing deck (top and side).
- **Where the player meets it:** Foundations of station modules and landing decks; floors of abandoned outposts.
- **How much of the view it fills:** structure: built structures the player explores (derelicts, stations, ruins): framed panels that line up into walls and floors.
- **Must read well next to:** `habitat_base`, `landing_pad`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Today:** Top is a hazard-cornered grate that tiles into a loud grid of yellow corners.
- **Direction:** Graphite grating with a white edge trim; hazard marks only on the edges so a large deck stays calm.

Files (deliver as `deck_plating/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `deck_plating.png` | up | 16x16 | opaque | framed | — | 10 / 0.15 / 86.3 / 1.5, 1.5 |
| `deck_plating_side.png` | down, sides | 16x16 | opaque | framed | — | 8 / 0.02 / 74.3 / 0.75, 8.76 |


<a id="starhaven:sulfur_concrete"></a>
### starhaven:sulfur_concrete

**Sulfur Concrete** · building blocks · Habitats and construction · batch `t03_habitats` (Habitats and construction blocks) · priority **medium** · landscape share **common**

- **What it is:** Sulfur Concrete: cast building block for bases on airless worlds.
- **Where the player meets it:** Player-built walls and floors of permanent bases (Moon, Mercury, Mars …).
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `habitat_base`, `lunar_regolith`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Cast concrete with formwork seams and a faint warm sulfur tint; calm, buildable, not a stone texture.

Files (deliver as `sulfur_concrete/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `sulfur_concrete.png` | all | 16x16 | opaque | framed | — | 4 / 0.08 / 26.6 / 2.76, 3.68 |


## Batch `t04_mercury_venus`: Mercury and Venus

Two inner worlds the player visits early in Stage 4. Mercury must never be mistaken for the Moon (darker, browner, glassier); Venus is hot rust and black basalt under amber light. Today Mercury's regolith top is a field of identical dark pits, Venus regolith repeats the same cracked tile, the basalt glow seams form a perfect grid when tiled and the sulfur crust is a flat yellow stamp.

<a id="starhaven:mercury_regolith"></a>
### starhaven:mercury_regolith

**Mercurian Regolith** · terrain · Mercury · batch `t04_mercury_venus` (Mercury and Venus) · priority **high** · landscape share **dominant**

- **What it is:** Mercurian Regolith: dark scorched topsoil of Mercury.
- **Where the player meets it:** The whole surface of Mercury.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `mercury_rock`, `mercury_hollows`, `impact_glass`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Today:** Top: a regular field of identical dark pits; side shows hard bands.
- **Direction:** Dark brown-grey powder with glassy glints and small craters, distinctly darker and browner than the Moon.

Files (deliver as `mercury_regolith/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `mercury_regolith_bottom.png` | down | 16x16 | opaque | seamless | — | 4 / 0.02 / 9.1 / 0.0, 0.59 |
| `mercury_regolith_side.png` | sides | 16x16 | opaque | seamless_x | — | 10 / 0.1 / 20.2 / 0.57, 1.17 |
| `mercury_regolith_top.png` | up | 16x16 | opaque | seamless | — | 8 / 0.12 / 18.3 / 0.88, 1.24 |


<a id="starhaven:mercury_rock"></a>
### starhaven:mercury_rock

**Mercurian Rock** · terrain · Mercury · batch `t04_mercury_venus` (Mercury and Venus) · priority **medium** · landscape share **dominant**

- **What it is:** Mercurian Rock: Mercury's bedrock.
- **Where the player meets it:** Under the regolith, crater walls, caves; host of Mercury's ores.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `mercury_regolith`, `mercury_iron_ore`, `mercury_gold_ore`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Dark blocky cells with white dots.
- **Direction:** Charcoal-brown rock with fractures and rare bright glints.

Files (deliver as `mercury_rock/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `mercury_rock.png` | all | 16x16 | opaque | seamless | — | 9 / 0.16 / 30.4 / 1.27, 1.15 |


<a id="starhaven:mercury_hollows"></a>
### starhaven:mercury_hollows

**Hollows Crust** · terrain · Mercury · batch `t04_mercury_venus` (Mercury and Venus) · priority **medium** · landscape share **accent**

- **What it is:** Hollows Crust: the bright blue-white crust of Mercury's hollows.
- **Where the player meets it:** Patches in crater floors and the hollows caverns.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `mercury_regolith`, `mercury_rock`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** White blocks with a brick-like pattern.
- **Direction:** Bright, flaky, eroded crust with shallow pits — strange and pale.

Files (deliver as `mercury_hollows/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `mercury_hollows.png` | all | 16x16 | opaque | seamless | — | 10 / 0.08 / 52.2 / 1.02, 0.85 |


<a id="starhaven:impact_glass"></a>
### starhaven:impact_glass

**Impact Glass** · terrain · Mercury · batch `t04_mercury_venus` (Mercury and Venus) · priority **medium** · landscape share **accent**

- **What it is:** Impact Glass: green glass melted by impacts.
- **Where the player meets it:** Melt sheets and caverns on Mercury.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `mercury_rock`, `mercury_regolith`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Dark green with evenly spread bright dots.
- **Direction:** Dark bottle-green glass with flow lines and bubbles, glossy highlights.

Files (deliver as `impact_glass/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `impact_glass.png` | all | 16x16 | opaque | seamless | — | 7 / 0.13 / 41.2 / 0.18, 0.07 |


<a id="starhaven:venus_regolith"></a>
### starhaven:venus_regolith

**Venusian Regolith** · terrain · Venus · batch `t04_mercury_venus` (Mercury and Venus) · priority **high** · landscape share **dominant**

- **What it is:** Venusian Regolith: hot rust-brown soil of Venus.
- **Where the player meets it:** The plains of Venus.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `venus_basalt`, `venus_tessera`, `sulfur_crust`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Today:** Top: one cracked tile repeated; side and bottom with regular dots.
- **Direction:** Baked rust-brown soil with heat-cracked plates of varying size, seamless.

Files (deliver as `venus_regolith/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `venus_regolith_bottom.png` | down | 16x16 | opaque | seamless | — | 4 / 0.02 / 11.2 / 0.0, 0.0 |
| `venus_regolith_side.png` | sides | 16x16 | opaque | seamless_x | — | 10 / 0.03 / 19.2 / 0.0, 2.85 |
| `venus_regolith_top.png` | up | 16x16 | opaque | seamless | — | 7 / 0.13 / 29.6 / 0.72, 0.91 |


<a id="starhaven:venus_basalt"></a>
### starhaven:venus_basalt

**Venusian Basalt** · terrain · Venus · batch `t04_mercury_venus` (Mercury and Venus) · priority **medium** · landscape share **dominant**

- **What it is:** Venusian Basalt: dark basalt with glowing seams.
- **Where the player meets it:** Bedrock of Venus; lava tubes and fumaroles; host of Venus' ores.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `venus_regolith`, `venus_tessera`, `venus_gold_ore`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Black bricks with orange seams that form a perfect grid when tiled.
- **Direction:** Smoky black basalt; a few thin dull-orange heat cracks that wander and never line up block to block.

Files (deliver as `venus_basalt/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `venus_basalt.png` | all | 16x16 | opaque | seamless | — | 9 / 0.07 / 31.5 / 0.64, 0.85 |


<a id="starhaven:venus_tessera"></a>
### starhaven:venus_tessera

**Tessera Rock** · terrain · Venus · batch `t04_mercury_venus` (Mercury and Venus) · priority **medium** · landscape share **common**

- **What it is:** Tessera Rock: folded, deformed highland rock.
- **Where the player meets it:** The tessera highlands.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `venus_basalt`, `venus_regolith`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Today:** Diagonal / zigzag stripes that read as a pattern.
- **Direction:** Tightly folded tan-grey rock layers, irregular, readable as crumpled strata.

Files (deliver as `venus_tessera/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `venus_tessera_side.png` | sides | 16x16 | opaque | seamless_x | — | 9 / 0.19 / 30.3 / 1.53, 2.15 |
| `venus_tessera_top.png` | up, down | 16x16 | opaque | seamless | — | 8 / 0.27 / 28.7 / 1.32, 1.66 |


<a id="starhaven:sulfur_crust"></a>
### starhaven:sulfur_crust

**Sulfur Crust** · terrain · Venus · batch `t04_mercury_venus` (Mercury and Venus) · priority **medium** · landscape share **accent**

- **What it is:** Sulfur Crust: yellow sulfur deposits.
- **Where the player meets it:** Round fumaroles and in lava tubes on Venus; mined for sulfur.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `venus_basalt`, `venus_regolith`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Flat yellow blobs, too saturated and toy-like.
- **Direction:** Crystalline mustard-yellow crust with darker hollows.

Files (deliver as `sulfur_crust/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `sulfur_crust.png` | all | 16x16 | opaque | seamless | — | 7 / 0.11 / 38.3 / 1.01, 1.36 |


## Batch `t05_asteroids_rings`: Asteroid belt and Saturn's rings

Floating rock and ice chunks seen from every side. Today the carbonaceous rock is speckle on black, nickel-iron is a diagonal check that shows a grid, ice is a stripe stamp.

<a id="starhaven:asteroid_rock"></a>
### starhaven:asteroid_rock

**Carbonaceous Rock** · terrain · Asteroid belt and Saturn's rings · batch `t05_asteroids_rings` (Asteroid belt and Saturn's rings) · priority **medium** · landscape share **dominant**

- **What it is:** Carbonaceous Rock: dark carbon-rich asteroid rock.
- **Where the player meets it:** The bulk of the asteroid belt's floating rocks; host of its gold and diamonds.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `metallic_asteroid`, `asteroid_ice`, `asteroid_gold_ore`, `asteroid_diamond_ore`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Near-black with grey speckle (reads as noise).
- **Direction:** Very dark brown-black rock with chondrules (small round grains) and a few lit edges.

Files (deliver as `asteroid_rock/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `asteroid_rock.png` | all | 16x16 | opaque | seamless | — | 9 / 0.16 / 43.7 / 0.92, 1.09 |


<a id="starhaven:metallic_asteroid"></a>
### starhaven:metallic_asteroid

**Nickel-Iron** · terrain · Asteroid belt and Saturn's rings · batch `t05_asteroids_rings` (Asteroid belt and Saturn's rings) · priority **medium** · landscape share **common**

- **What it is:** Nickel-Iron: metallic asteroid.
- **Where the player meets it:** Metal-rich rocks in the belt; host of iridium.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `asteroid_rock`, `iridium_ore`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** A diagonal check that shows a grid.
- **Direction:** Blue-steel metal with Widmanstätten-like crystal lines and glints.

Files (deliver as `metallic_asteroid/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `metallic_asteroid.png` | all | 16x16 | opaque | seamless | — | 4 / 0.21 / 39.8 / 0.76, 0.94 |


<a id="starhaven:asteroid_ice"></a>
### starhaven:asteroid_ice

**Asteroid Ice** · terrain · Asteroid belt and Saturn's rings · batch `t05_asteroids_rings` (Asteroid belt and Saturn's rings) · priority **medium** · landscape share **common**

- **What it is:** Asteroid Ice: dirty ice in the belt.
- **Where the player meets it:** Icy chunks in the belt.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `asteroid_rock`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Horizontal stripe stamp.
- **Direction:** Grey-blue dirty ice with dust inclusions.

Files (deliver as `asteroid_ice/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `asteroid_ice.png` | all | 16x16 | opaque | seamless | — | 6 / 0.05 / 30.8 / 0.63, 0.1 |


<a id="starhaven:ring_ice"></a>
### starhaven:ring_ice

**Ring Ice** · terrain · Asteroid belt and Saturn's rings · batch `t05_asteroids_rings` (Asteroid belt and Saturn's rings) · priority **medium** · landscape share **common**

- **What it is:** Ring Ice: the clean water ice of Saturn's rings.
- **Where the player meets it:** Ice chunks in Saturn orbit.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `asteroid_ice`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Brick-like outlines.
- **Direction:** Clean, bright, slightly translucent-looking ice with fractures.

Files (deliver as `ring_ice/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ring_ice.png` | all | 16x16 | opaque | seamless | — | 4 / 0.05 / 30.9 / 0.91, 1.73 |


## Batch `t06_europa`: Europa

The cracked ice shell and the ocean floor under it. Today the chaos ice is a diagonal stripe that tiles into a barber pole, and the vent tops are a big orange sun stamped in the middle of every block (unreadable in a field of vents).

<a id="starhaven:europa_ice"></a>
### starhaven:europa_ice

**Europan Ice** · terrain · Europa · batch `t06_europa` (Europa) · priority **high** · landscape share **dominant**

- **What it is:** Europan Ice: the cream-white ice shell.
- **Where the player meets it:** The whole surface of Europa.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `europa_frost`, `europa_chaos_ice`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Pale with random dashes.
- **Direction:** Cream ice with thin red-brown lineae cracks that meander across block edges.

Files (deliver as `europa_ice/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `europa_ice.png` | all | 16x16 | opaque | seamless | — | 6 / 0.03 / 17.0 / 0.56, 0.0 |


<a id="starhaven:europa_frost"></a>
### starhaven:europa_frost

**Europan Frost** · terrain · Europa · batch `t06_europa` (Europa) · priority **medium** · landscape share **dominant**

- **What it is:** Europan Frost: fresh frost on the ice.
- **Where the player meets it:** Frost fields on top of the ice.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `europa_ice`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Today:** Almost plain white.
- **Direction:** Granular blue-white frost, very calm, slightly sparkly.

Files (deliver as `europa_frost/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `europa_frost_side.png` | sides | 16x16 | opaque | seamless_x | — | 5 / 0.01 / 10.8 / 0.91, 3.76 |
| `europa_frost_top.png` | up, down | 16x16 | opaque | seamless | — | 4 / 0.04 / 5.1 / 0.62, 0.62 |


<a id="starhaven:europa_chaos_ice"></a>
### starhaven:europa_chaos_ice

**Chaos Ice** · terrain · Europa · batch `t06_europa` (Europa) · priority **medium** · landscape share **common**

- **What it is:** Chaos Ice: broken, refrozen ice rafts.
- **Where the player meets it:** Chaos terrain and penitentes.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `europa_ice`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Diagonal barber-pole stripes. Measured: `europa_chaos_ice.png` is speckled (62 % isolated texels: reads as noise).
- **Direction:** Jumbled ice blocks with brown contamination in the cracks.

Files (deliver as `europa_chaos_ice/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `europa_chaos_ice.png` | all | 16x16 | opaque | seamless | — | 11 / 0.62 / 56.0 / 1.02, 0.77 |


<a id="starhaven:europa_silt"></a>
### starhaven:europa_silt

**Ocean Silt** · terrain · Europa · batch `t06_europa` (Europa) · priority **medium** · landscape share **common**

- **What it is:** Ocean Silt: the floor of Europa's ocean.
- **Where the player meets it:** Ocean floor under the ice.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `vent_rock`, `hydrothermal_vent`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Navy with white dots (looks like a starfield).
- **Direction:** Dark navy silt with soft ripples.

Files (deliver as `europa_silt/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `europa_silt.png` | all | 16x16 | opaque | seamless | — | 7 / 0.05 / 25.7 / 1.31, 0.0 |


<a id="starhaven:vent_rock"></a>
### starhaven:vent_rock

**Vent Rock** · terrain · Europa · batch `t06_europa` (Europa) · priority **medium** · landscape share **common**

- **What it is:** Vent Rock: black rock round hydrothermal vents.
- **Where the player meets it:** Ocean floor near vents; host of vent ores.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `hydrothermal_vent`, `europa_silt`, `vent_sulfide_ore`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Black with orange hooks.
- **Direction:** Black mineral-crusted rock with faint warm deposits.

Files (deliver as `vent_rock/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `vent_rock.png` | all | 16x16 | opaque | seamless | — | 8 / 0.11 / 32.7 / 0.19, 0.3 |

- Also drawn by `hydrothermal_vent` (stairs, slabs, walls, variants): the texture must also work cut into those shapes.


<a id="starhaven:hydrothermal_vent"></a>
### starhaven:hydrothermal_vent

**Hydrothermal Vent** · terrain · Europa · batch `t06_europa` (Europa) · priority **medium** · landscape share **accent**

- **What it is:** Hydrothermal Vent (top and side).
- **Where the player meets it:** Vent chimneys on the ocean floor.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `vent_rock`, `europa_silt`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Today:** Top: an orange sun in the middle of the block; side: drips.
- **Direction:** Top: a mineral chimney mouth with a dull orange glow inside; side: layered chimney deposits.

Files (deliver as `hydrothermal_vent/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `hydrothermal_vent_side.png` | sides | 16x16 | opaque | seamless_x | — | 9 / 0.12 / 52.7 / 0.0, 5.07 |
| `hydrothermal_vent_top.png` | up | 16x16 | opaque | seamless | — | 12 / 0.11 / 67.5 / 0.1, 0.16 |


## Batch `t07_titan_enceladus`: Titan and Enceladus

Saturn's two moons: amber dunes and methane lakes; blinding snow and blue tiger stripes. Today the tiger-stripe ice and geyser vents tile into a regular pattern of dashes and holes, and the methane liquid side shows hard horizontal bands.

<a id="starhaven:titan_bedrock_ice"></a>
### starhaven:titan_bedrock_ice

**Titan Bedrock Ice** · terrain · Titan · batch `t07_titan_enceladus` (Titan and Enceladus) · priority **medium** · landscape share **dominant**

- **What it is:** Titan Bedrock Ice: water ice as hard as rock.
- **Where the player meets it:** Under Titan's sand; arches and spires.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `tholin_sand`, `titan_pebbles`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Blue-grey cobble cells.
- **Direction:** Slate-blue ice rock with fractures, muted for the amber light.

Files (deliver as `titan_bedrock_ice/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `titan_bedrock_ice.png` | all | 16x16 | opaque | seamless | — | 7 / 0.04 / 24.5 / 1.72, 1.74 |


<a id="starhaven:tholin_sand"></a>
### starhaven:tholin_sand

**Tholin Sand** · terrain · Titan · batch `t07_titan_enceladus` (Titan and Enceladus) · priority **high** · landscape share **dominant**

- **What it is:** Tholin Sand: orange-brown organic sand of the dunes.
- **Where the player meets it:** Titan's dune fields.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `titan_bedrock_ice`, `liquid_methane`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Today:** Wavy rows of dashes. Measured: `tholin_sand_side.png` shows a horizontal seam when tiled (3.5 x the inner step).
- **Direction:** Fine brown-orange sand with soft dune ripples.

Files (deliver as `tholin_sand/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `tholin_sand_side.png` | down, sides | 16x16 | opaque | seamless | — | 5 / 0.07 / 10.6 / 0.45, 3.5 |
| `tholin_sand_top.png` | up | 16x16 | opaque | seamless | — | 6 / 0.1 / 13.2 / 0.33, 0.47 |


<a id="starhaven:titan_pebbles"></a>
### starhaven:titan_pebbles

**Ice Pebbles** · terrain · Titan · batch `t07_titan_enceladus` (Titan and Enceladus) · priority **medium** · landscape share **common**

- **What it is:** Ice Pebbles: rounded ice pebbles.
- **Where the player meets it:** Riverbeds and shores.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `tholin_sand`, `liquid_methane`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Evenly spaced pale blobs.
- **Direction:** Rounded pebbles of pale ice in brown sand, varied sizes.

Files (deliver as `titan_pebbles/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `titan_pebbles.png` | all | 16x16 | opaque | seamless | — | 7 / 0.26 / 60.2 / 0.7, 1.5 |


<a id="starhaven:liquid_methane"></a>
### starhaven:liquid_methane

**Liquid Methane** · terrain · Titan · batch `t07_titan_enceladus` (Titan and Enceladus) · priority **medium** · landscape share **common**

- **What it is:** Liquid Methane (a solid block of lake surface: top and side).
- **Where the player meets it:** Titan's lakes and methane caves.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `tholin_sand`, `titan_pebbles`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Today:** Side shows hard horizontal bands. Measured: `liquid_methane_side.png` shows a horizontal seam when tiled (24.15 x the inner step).
- **Direction:** Top: still dark liquid with faint ripples; side: deep dark brown with depth.

Files (deliver as `liquid_methane/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `liquid_methane_side.png` | down, sides | 16x16 | translucent | seamless | — | 4 / 0.0 / 8.2 / 0.0, 24.15 |
| `liquid_methane_top.png` | up | 16x16 | translucent | seamless | — | 7 / 0.11 / 16.3 / 0.32, 0.42 |

- Translucent: semi-transparent texels allowed; keep the overall opacity close to today so what is behind stays readable.


<a id="starhaven:enceladus_ice"></a>
### starhaven:enceladus_ice

**Enceladus Ice** · terrain · Enceladus · batch `t07_titan_enceladus` (Titan and Enceladus) · priority **medium** · landscape share **dominant**

- **What it is:** Enceladus Ice.
- **Where the player meets it:** Under the snow everywhere; arches, sea pockets.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `enceladus_snow`, `tiger_stripe_ice`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Diagonal lines in a grid.
- **Direction:** Pale blue ice with fractures.

Files (deliver as `enceladus_ice/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `enceladus_ice.png` | all | 16x16 | opaque | seamless | — | 6 / 0.22 / 26.4 / 0.69, 0.82 |


<a id="starhaven:enceladus_snow"></a>
### starhaven:enceladus_snow

**Enceladus Snow** · terrain · Enceladus · batch `t07_titan_enceladus` (Titan and Enceladus) · priority **high** · landscape share **dominant**

- **What it is:** Enceladus Snow (top and side).
- **Where the player meets it:** The whole surface.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `enceladus_ice`, `tiger_stripe_ice`, `geyser_vent`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Today:** Plain white.
- **Direction:** Blinding white snow with very soft cool shading and sparkles.

Files (deliver as `enceladus_snow/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `enceladus_snow_side.png` | sides | 16x16 | opaque | seamless_x | — | 4 / 0.02 / 4.7 / 0.65, 1.79 |
| `enceladus_snow_top.png` | up, down | 16x16 | opaque | seamless | — | 4 / 0.06 / 5.4 / 0.12, 0.12 |


<a id="starhaven:tiger_stripe_ice"></a>
### starhaven:tiger_stripe_ice

**Tiger-Stripe Ice** · terrain · Enceladus · batch `t07_titan_enceladus` (Titan and Enceladus) · priority **medium** · landscape share **common**

- **What it is:** Tiger-Stripe Ice: the deep blue rift ice of the south pole.
- **Where the player meets it:** The tiger stripes and round the geysers.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `enceladus_snow`, `geyser_vent`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Regular rows of dashes.
- **Direction:** Deep blue rifted ice with fresh frost in the cracks.

Files (deliver as `tiger_stripe_ice/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `tiger_stripe_ice.png` | all | 16x16 | opaque | seamless | — | 7 / 0.05 / 36.5 / 0.0, 0.0 |

- Also drawn by `geyser_vent` (stairs, slabs, walls, variants): the texture must also work cut into those shapes.


<a id="starhaven:geyser_vent"></a>
### starhaven:geyser_vent

**Geyser Vent** · terrain · Enceladus · batch `t07_titan_enceladus` (Titan and Enceladus) · priority **medium** · landscape share **accent**

- **What it is:** Geyser Vent (top and side).
- **Where the player meets it:** Geyser mouths on the tiger stripes.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `tiger_stripe_ice`, `plume_crystal_cluster`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Today:** Top: a black hole in the middle of every block.
- **Direction:** A frosted vent mouth with a dark throat.

Files (deliver as `geyser_vent/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `geyser_vent_side.png` | sides | 16x16 | opaque | seamless_x | — | 10 / 0.07 / 79.9 / 0.46, 7.58 |
| `geyser_vent_top.png` | up | 16x16 | opaque | seamless | — | 13 / 0.09 / 81.8 / 0.25, 0.49 |


<a id="starhaven:plume_crystal_cluster"></a>
### starhaven:plume_crystal_cluster

**Plume Crystal Cluster** · terrain · Enceladus · batch `t07_titan_enceladus` (Titan and Enceladus) · priority **medium** · landscape share **rare**

- **What it is:** Plume Crystal Cluster: frozen plume spray (a sprite).
- **Where the player meets it:** On the ice round geysers and in sea pockets.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Must read well next to:** `tiger_stripe_ice`, `enceladus_ice`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). Has a facing: the front texture faces the player who placed it.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** A cluster of violet-white crystals, cut-out sprite.

Files (deliver as `plume_crystal_cluster/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `plume_crystal_cluster.png` | cross | 16x16 | cutout | single | — | 5 / 0.08 / 56.1 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


## Batch `t08_ores_sol`: Ores of the Sol system

All ores on the Sol worlds, made as **one family** with the later exoplanet ores (`t16`). Draw each ore on the **new** host rock of its world (from batches t01–t07; if a host rock is not delivered yet, use the current one in `reference/` and we will repaint the host texels when it is). Today every ore uses the same blob layout with recoloured blobs (the contact sheet shows it), so a player cannot tell copper from iron at a distance on some worlds. The family rules are in the shared "Planet ores" block below.

<a id="starhaven:moon_iron_ore"></a>
### starhaven:moon_iron_ore

**Moon Iron Ore** · ores · Planet ores (one family) · batch `t08_ores_sol` (Ores of the Sol system) · priority **high** · landscape share **rare**

- **What it is:** Iron ore on the Moon, in `lunar_rock`.
- **Where the player meets it:** Veins and scattered blocks in `lunar_rock` on the Moon (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `lunar_rock` (The Moon): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `lunar_rock`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `lunar_rock` (its new texture); the mineral follows the family shape for iron.

Files (deliver as `moon_iron_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `moon_iron_ore.png` | all | 16x16 | opaque | seamless | — | 14 / 0.26 / 38.4 / 0.96, 0.92 |


<a id="starhaven:moon_copper_ore"></a>
### starhaven:moon_copper_ore

**Moon Copper Ore** · ores · Planet ores (one family) · batch `t08_ores_sol` (Ores of the Sol system) · priority **high** · landscape share **rare**

- **What it is:** Copper ore on the Moon, in `lunar_rock`.
- **Where the player meets it:** Veins and scattered blocks in `lunar_rock` on the Moon (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `lunar_rock` (The Moon): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `lunar_rock`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `lunar_rock` (its new texture); the mineral follows the family shape for copper.

Files (deliver as `moon_copper_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `moon_copper_ore.png` | all | 16x16 | opaque | seamless | — | 15 / 0.29 / 34.6 / 0.86, 0.9 |


<a id="starhaven:ilmenite_ore"></a>
### starhaven:ilmenite_ore

**Ilmenite Ore** · ores · Planet ores (one family) · batch `t08_ores_sol` (Ores of the Sol system) · priority **high** · landscape share **rare**

- **What it is:** Ilmenite (black titanium oxide plates; Starhaven's own) ore on the Moon, in `lunar_rock`.
- **Where the player meets it:** Veins and scattered blocks in `lunar_rock` on the Moon (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `lunar_rock` (The Moon): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `lunar_rock`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `lunar_rock` (its new texture); the mineral follows the family shape for ilmenite.

Files (deliver as `ilmenite_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ilmenite_ore.png` | all | 16x16 | opaque | seamless | — | 10 / 0.16 / 47.1 / 0.62, 1.12 |


<a id="starhaven:hematite_ore"></a>
### starhaven:hematite_ore

**Hematite Ore** · ores · Planet ores (one family) · batch `t08_ores_sol` (Ores of the Sol system) · priority **high** · landscape share **rare**

- **What it is:** Hematite (grey-red metallic "blueberries"; Starhaven's own) ore on Mars, in `mars_rock`.
- **Where the player meets it:** Veins and scattered blocks in `mars_rock` on Mars (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `mars_rock` (Mars): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `mars_rock`.
- **Shape:** full cube, one texture on all six faces. No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the texture must look right in any rotation (no directional detail except the top-left light).
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `mars_rock` (its new texture); the mineral follows the family shape for hematite.

Files (deliver as `hematite_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `hematite_ore.png` | all | 16x16 | opaque | seamless | — | 13 / 0.21 / 24.6 / 0.57, 0.76 |

- Random rotation: the top (and the sides, which swap with it) appear in four rotations.


<a id="starhaven:mars_copper_ore"></a>
### starhaven:mars_copper_ore

**Mars Copper Ore** · ores · Planet ores (one family) · batch `t08_ores_sol` (Ores of the Sol system) · priority **high** · landscape share **rare**

- **What it is:** Copper ore on Mars, in `mars_rock`.
- **Where the player meets it:** Veins and scattered blocks in `mars_rock` on Mars (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `mars_rock` (Mars): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `mars_rock`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `mars_rock` (its new texture); the mineral follows the family shape for copper.

Files (deliver as `mars_copper_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `mars_copper_ore.png` | all | 16x16 | opaque | seamless | — | 21 / 0.28 / 33.4 / 0.34, 0.41 |


<a id="starhaven:mars_redstone_ore"></a>
### starhaven:mars_redstone_ore

**Mars Redstone Ore** · ores · Planet ores (one family) · batch `t08_ores_sol` (Ores of the Sol system) · priority **high** · landscape share **rare**

- **What it is:** Redstone ore on Mars, in `mars_rock`.
- **Where the player meets it:** Veins and scattered blocks in `mars_rock` on Mars (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `mars_rock` (Mars): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `mars_rock`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `mars_rock` (its new texture); the mineral follows the family shape for redstone.

Files (deliver as `mars_redstone_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `mars_redstone_ore.png` | all | 16x16 | opaque | seamless | — | 20 / 0.31 / 31.7 / 0.25, 0.44 |


<a id="starhaven:mercury_iron_ore"></a>
### starhaven:mercury_iron_ore

**Mercury Iron Ore** · ores · Planet ores (one family) · batch `t08_ores_sol` (Ores of the Sol system) · priority **high** · landscape share **rare**

- **What it is:** Iron ore on Mercury, in `mercury_rock`.
- **Where the player meets it:** Veins and scattered blocks in `mercury_rock` on Mercury (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `mercury_rock` (Mercury): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `mercury_rock`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `mercury_rock` (its new texture); the mineral follows the family shape for iron.

Files (deliver as `mercury_iron_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `mercury_iron_ore.png` | all | 16x16 | opaque | seamless | — | 18 / 0.29 / 45.1 / 0.64, 0.63 |


<a id="starhaven:mercury_gold_ore"></a>
### starhaven:mercury_gold_ore

**Mercury Gold Ore** · ores · Planet ores (one family) · batch `t08_ores_sol` (Ores of the Sol system) · priority **high** · landscape share **rare**

- **What it is:** Gold ore on Mercury, in `mercury_rock`.
- **Where the player meets it:** Veins and scattered blocks in `mercury_rock` on Mercury (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `mercury_rock` (Mercury): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `mercury_rock`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `mercury_rock` (its new texture); the mineral follows the family shape for gold.

Files (deliver as `mercury_gold_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `mercury_gold_ore.png` | all | 16x16 | opaque | seamless | — | 19 / 0.31 / 49.5 / 0.71, 0.63 |


<a id="starhaven:venus_gold_ore"></a>
### starhaven:venus_gold_ore

**Venus Gold Ore** · ores · Planet ores (one family) · batch `t08_ores_sol` (Ores of the Sol system) · priority **high** · landscape share **rare**

- **What it is:** Gold ore on Venus, in `venus_basalt`.
- **Where the player meets it:** Veins and scattered blocks in `venus_basalt` on Venus (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `venus_basalt` (Venus): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `venus_basalt`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `venus_basalt` (its new texture); the mineral follows the family shape for gold.

Files (deliver as `venus_gold_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `venus_gold_ore.png` | all | 16x16 | opaque | seamless | — | 22 / 0.23 / 52.6 / 0.48, 0.42 |


<a id="starhaven:venus_redstone_ore"></a>
### starhaven:venus_redstone_ore

**Venus Redstone Ore** · ores · Planet ores (one family) · batch `t08_ores_sol` (Ores of the Sol system) · priority **high** · landscape share **rare**

- **What it is:** Redstone ore on Venus, in `venus_basalt`.
- **Where the player meets it:** Veins and scattered blocks in `venus_basalt` on Venus (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `venus_basalt` (Venus): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `venus_basalt`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `venus_basalt` (its new texture); the mineral follows the family shape for redstone.

Files (deliver as `venus_redstone_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `venus_redstone_ore.png` | all | 16x16 | opaque | seamless | — | 23 / 0.27 / 39.8 / 0.35, 0.65 |


<a id="starhaven:asteroid_gold_ore"></a>
### starhaven:asteroid_gold_ore

**Asteroid Gold Ore** · ores · Planet ores (one family) · batch `t08_ores_sol` (Ores of the Sol system) · priority **high** · landscape share **rare**

- **What it is:** Gold ore on Asteroid belt and Saturn's rings, in `metallic_asteroid`.
- **Where the player meets it:** Veins and scattered blocks in `metallic_asteroid` on Asteroid belt and Saturn's rings (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `metallic_asteroid` (Asteroid belt and Saturn's rings): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `metallic_asteroid`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured. Measured: `asteroid_gold_ore.png` is speckled (36 % isolated texels: reads as noise).
- **Direction:** The host texels are `metallic_asteroid` (its new texture); the mineral follows the family shape for gold.

Files (deliver as `asteroid_gold_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `asteroid_gold_ore.png` | all | 16x16 | opaque | seamless | — | 12 / 0.36 / 49.7 / 0.71, 0.67 |


<a id="starhaven:asteroid_diamond_ore"></a>
### starhaven:asteroid_diamond_ore

**Asteroid Diamond Ore** · ores · Planet ores (one family) · batch `t08_ores_sol` (Ores of the Sol system) · priority **high** · landscape share **rare**

- **What it is:** Diamond ore on Asteroid belt and Saturn's rings, in `asteroid_rock`.
- **Where the player meets it:** Veins and scattered blocks in `asteroid_rock` on Asteroid belt and Saturn's rings (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `asteroid_rock` (Asteroid belt and Saturn's rings): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `asteroid_rock`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured. Measured: `asteroid_diamond_ore.png` is speckled (36 % isolated texels: reads as noise).
- **Direction:** The host texels are `asteroid_rock` (its new texture); the mineral follows the family shape for diamond.

Files (deliver as `asteroid_diamond_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `asteroid_diamond_ore.png` | all | 16x16 | opaque | seamless | — | 20 / 0.36 / 58.0 / 0.44, 0.96 |


<a id="starhaven:iridium_ore"></a>
### starhaven:iridium_ore

**Iridium Ore** · ores · Planet ores (one family) · batch `t08_ores_sol` (Ores of the Sol system) · priority **high** · landscape share **rare**

- **What it is:** Iridium (silver-white dense grains; Starhaven's own) ore on Asteroid belt and Saturn's rings, in `metallic_asteroid`.
- **Where the player meets it:** Veins and scattered blocks in `metallic_asteroid` on Asteroid belt and Saturn's rings (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `metallic_asteroid` (Asteroid belt and Saturn's rings): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `metallic_asteroid`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured. Measured: `iridium_ore.png` is speckled (35 % isolated texels: reads as noise).
- **Direction:** The host texels are `metallic_asteroid` (its new texture); the mineral follows the family shape for iridium.

Files (deliver as `iridium_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `iridium_ore.png` | all | 16x16 | opaque | seamless | — | 11 / 0.35 / 49.1 / 0.8, 0.87 |


<a id="starhaven:europa_copper_ore"></a>
### starhaven:europa_copper_ore

**Europa Copper Ore** · ores · Planet ores (one family) · batch `t08_ores_sol` (Ores of the Sol system) · priority **high** · landscape share **rare**

- **What it is:** Copper ore on Europa, in `vent_rock`.
- **Where the player meets it:** Veins and scattered blocks in `vent_rock` on Europa (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `vent_rock` (Europa): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `vent_rock`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `vent_rock` (its new texture); the mineral follows the family shape for copper.

Files (deliver as `europa_copper_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `europa_copper_ore.png` | all | 16x16 | opaque | seamless | — | 21 / 0.25 / 46.4 / 0.25, 0.18 |


<a id="starhaven:europa_lapis_ore"></a>
### starhaven:europa_lapis_ore

**Europa Lapis Ore** · ores · Planet ores (one family) · batch `t08_ores_sol` (Ores of the Sol system) · priority **high** · landscape share **rare**

- **What it is:** Lapis ore on Europa, in `vent_rock`.
- **Where the player meets it:** Veins and scattered blocks in `vent_rock` on Europa (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `vent_rock` (Europa): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `vent_rock`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `vent_rock` (its new texture); the mineral follows the family shape for lapis.

Files (deliver as `europa_lapis_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `europa_lapis_ore.png` | all | 16x16 | opaque | seamless | — | 18 / 0.27 / 40.6 / 0.39, 0.39 |


<a id="starhaven:vent_sulfide_ore"></a>
### starhaven:vent_sulfide_ore

**Vent Sulfide Ore** · ores · Planet ores (one family) · batch `t08_ores_sol` (Ores of the Sol system) · priority **high** · landscape share **rare**

- **What it is:** Vent sulfides (brassy metallic crusts; Starhaven's own) ore on Europa, in `vent_rock`.
- **Where the player meets it:** Veins and scattered blocks in `vent_rock` on Europa (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `vent_rock` (Europa): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `vent_rock`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `vent_rock` (its new texture); the mineral follows the family shape for vent sulfides.

Files (deliver as `vent_sulfide_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `vent_sulfide_ore.png` | all | 16x16 | opaque | seamless | — | 15 / 0.23 / 53.5 / 0.24, 0.3 |


<a id="starhaven:titan_coal_ore"></a>
### starhaven:titan_coal_ore

**Titan Coal Ore** · ores · Planet ores (one family) · batch `t08_ores_sol` (Ores of the Sol system) · priority **high** · landscape share **rare**

- **What it is:** Coal ore on Titan, in `titan_bedrock_ice`.
- **Where the player meets it:** Veins and scattered blocks in `titan_bedrock_ice` on Titan (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `titan_bedrock_ice` (Titan): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `titan_bedrock_ice`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `titan_bedrock_ice` (its new texture); the mineral follows the family shape for coal.

Files (deliver as `titan_coal_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `titan_coal_ore.png` | all | 16x16 | opaque | seamless | — | 16 / 0.24 / 32.1 / 0.72, 0.63 |


<a id="starhaven:enceladus_emerald_ore"></a>
### starhaven:enceladus_emerald_ore

**Enceladus Emerald Ore** · ores · Planet ores (one family) · batch `t08_ores_sol` (Ores of the Sol system) · priority **high** · landscape share **rare**

- **What it is:** Emerald ore on Enceladus, in `enceladus_ice`.
- **Where the player meets it:** Veins and scattered blocks in `enceladus_ice` on Enceladus (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `enceladus_ice` (Enceladus): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `enceladus_ice`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `enceladus_ice` (its new texture); the mineral follows the family shape for emerald.

Files (deliver as `enceladus_emerald_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `enceladus_emerald_ore.png` | all | 16x16 | opaque | seamless | — | 15 / 0.31 / 46.5 / 0.48, 0.57 |


## Batch `t09_halcyon_terrain`: Halcyon worlds: ground

The first star system beyond the Sun (Stage 5). Four worlds with distinct palettes: teal Viridia, pastel floating Aetheris, ember Vulkar, ocean Neridia. Today the ground textures are colourful but busy (Viridia turf is a mosaic of small squares; skystone is wavy stripes that tile as a pattern).

<a id="starhaven:viridia_soil"></a>
### starhaven:viridia_soil

**Viridia Soil** · terrain · Viridia · batch `t09_halcyon_terrain` (Halcyon worlds: ground) · priority **high** · landscape share **dominant**

- **What it is:** Viridia Soil: mossy teal turf over plum loam (top and side).
- **Where the player meets it:** The ground of Viridia's jungle and highlands; crops and spirecane grow on it.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `viridia_loam`, `viridia_stone`, `glowfrond`, `spirecane`, `sporewood`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Today:** Top: a mosaic of tiny squares that shimmers at a distance; side: a fringe that tiles into a hard band.
- **Direction:** Soft teal moss with clumps and a few cyan glints; the side a mossy fringe hanging over plum loam, irregular so a slope does not show a straight line.

Files (deliver as `viridia_soil/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `viridia_soil_side.png` | sides | 16x16 | opaque | seamless_x | — | 10 / 0.23 / 30.4 / 0.7, 4.26 |
| `viridia_soil_top.png` | up | 16x16 | opaque | seamless | — | 7 / 0.14 / 49.7 / 1.12, 1.36 |


<a id="starhaven:viridia_loam"></a>
### starhaven:viridia_loam

**Viridia Loam** · terrain · Viridia · batch `t09_halcyon_terrain` (Halcyon worlds: ground) · priority **medium** · landscape share **common**

- **What it is:** Viridia Loam: the plum-coloured soil under the turf.
- **Where the player meets it:** Under the turf; exposed on slopes and in hollows.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `viridia_soil`, `viridia_stone`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Plum with even dots. Measured: `viridia_loam.png` is the same drawing as `zephyr_soil.png` (r 0.99).
- **Direction:** Damp plum loam with roots and small stones.

Files (deliver as `viridia_loam/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `viridia_loam.png` | all | 16x16 | opaque | seamless | — | 5 / 0.21 / 12.1 / 1.19, 0.35 |

- Also drawn by `viridia_soil` (stairs, slabs, walls, variants): the texture must also work cut into those shapes.


<a id="starhaven:viridia_stone"></a>
### starhaven:viridia_stone

**Viridia Stone** · terrain · Viridia · batch `t09_halcyon_terrain` (Halcyon worlds: ground) · priority **medium** · landscape share **dominant**

- **What it is:** Viridia Stone: sage-grey bedrock with golden veins.
- **Where the player meets it:** Bedrock, cliffs, caves; host of Viridia's coal and emerald.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `viridia_soil`, `viridia_loam`, `viridia_coal_ore`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Cobble cells with gold dashes in a grid.
- **Direction:** Sage-grey stone with fine fractures and rare gold mineral threads.

Files (deliver as `viridia_stone/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `viridia_stone.png` | all | 16x16 | opaque | seamless | — | 7 / 0.1 / 52.4 / 0.64, 1.38 |


<a id="starhaven:aether_turf"></a>
### starhaven:aether_turf

**Aether Turf** · terrain · Aetheris · batch `t09_halcyon_terrain` (Halcyon worlds: ground) · priority **high** · landscape share **dominant**

- **What it is:** Aether Turf: sky-blue turf of the floating islands (top and side).
- **Where the player meets it:** The tops of Aetheris' islands.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `skystone`, `aether_moss`, `skybell`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Today:** Top: diagonal streaks; side: a lilac stripe band.
- **Direction:** Soft powder-blue grass tufts; the side drapes over lilac skystone.

Files (deliver as `aether_turf/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `aether_turf_side.png` | sides | 16x16 | opaque | seamless_x | — | 8 / 0.11 / 43.1 / 0.29, 1.03 |
| `aether_turf_top.png` | up | 16x16 | opaque | seamless | — | 4 / 0.07 / 30.9 / 0.51, 0.67 |


<a id="starhaven:skystone"></a>
### starhaven:skystone

**Skystone** · terrain · Aetheris · batch `t09_halcyon_terrain` (Halcyon worlds: ground) · priority **medium** · landscape share **dominant**

- **What it is:** Skystone: the light lilac rock of Aetheris' islands.
- **Where the player meets it:** Islands' bodies and undersides; host of aether crystal and diamonds.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `aether_turf`, `aether_crystal_ore`, `skybell`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Wavy horizontal stripes that tile into a pattern.
- **Direction:** Pale porous lilac rock, airy and light, seamless on every face.

Files (deliver as `skystone/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `skystone.png` | all | 16x16 | opaque | seamless | — | 5 / 0.03 / 41.7 / 0.0, 1.79 |

- Also drawn by `aether_turf` (stairs, slabs, walls, variants): the texture must also work cut into those shapes.


<a id="starhaven:vulkar_ash"></a>
### starhaven:vulkar_ash

**Vulkar Ash** · terrain · Vulkar · batch `t09_halcyon_terrain` (Halcyon worlds: ground) · priority **high** · landscape share **dominant**

- **What it is:** Vulkar Ash: the ash that covers the wastes.
- **Where the player meets it:** The ash wastes.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `vulkar_basalt`, `cinderbrush`, `ashcap`, `ember_moss`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Dark with evenly spread orange dots.
- **Direction:** Soft warm-grey ash drifts with rare ember flecks.

Files (deliver as `vulkar_ash/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `vulkar_ash.png` | all | 16x16 | opaque | seamless | — | 6 / 0.24 / 18.4 / 0.91, 0.0 |


<a id="starhaven:vulkar_basalt"></a>
### starhaven:vulkar_basalt

**Vulkar Basalt** · terrain · Vulkar · batch `t09_halcyon_terrain` (Halcyon worlds: ground) · priority **medium** · landscape share **dominant**

- **What it is:** Vulkar Basalt (top and side).
- **Where the player meets it:** Basalt plains, columns, rift walls; host of Vulkar's ores.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `vulkar_ash`, `rhenium_ore`, `vulkar_gold_ore`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Today:** Side is plain vertical stripes. Measured: `vulkar_basalt_side.png` shows a vertical seam when tiled (2.93 x the inner step).
- **Direction:** Black basalt columns (side), column ends (top), with faint heat glow only in rift walls (not here).

Files (deliver as `vulkar_basalt/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `vulkar_basalt_side.png` | sides | 16x16 | opaque | seamless_x | — | 4 / 0.0 / 17.2 / 2.93, 0.65 |
| `vulkar_basalt_top.png` | up, down | 16x16 | opaque | seamless | — | 5 / 0.07 / 19.9 / 0.0, 1.22 |


<a id="starhaven:neridia_sand"></a>
### starhaven:neridia_sand

**Neridia Sand** · terrain · Neridia · batch `t09_halcyon_terrain` (Halcyon worlds: ground) · priority **high** · landscape share **dominant**

- **What it is:** Neridia Sand: lilac-grey beach sand (also the base of the methane seep).
- **Where the player meets it:** Beaches and shallows.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `neridia_basalt`, `reefstone`, `methane_seep`, `brinebloom`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Diagonal dashes.
- **Direction:** Fine lilac-grey sand with shell fragments.

Files (deliver as `neridia_sand/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `neridia_sand.png` | all | 16x16 | opaque | seamless | — | 6 / 0.21 / 21.0 / 1.1, 0.93 |

- Also drawn by `methane_seep` (stairs, slabs, walls, variants): the texture must also work cut into those shapes.


<a id="starhaven:neridia_basalt"></a>
### starhaven:neridia_basalt

**Neridia Basalt** · terrain · Neridia · batch `t09_halcyon_terrain` (Halcyon worlds: ground) · priority **medium** · landscape share **dominant**

- **What it is:** Neridia Basalt: the dark sea floor.
- **Where the player meets it:** Sea floor and island cores; host of Neridia's ores.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `neridia_sand`, `reefstone`, `abyssal_nodules`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Very dark with scattered dots.
- **Direction:** Green-black basalt with pillow-lava rounding.

Files (deliver as `neridia_basalt/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `neridia_basalt.png` | all | 16x16 | opaque | seamless | — | 6 / 0.17 / 13.9 / 0.86, 0.85 |


<a id="starhaven:reefstone"></a>
### starhaven:reefstone

**Reefstone** · terrain · Neridia · batch `t09_halcyon_terrain` (Halcyon worlds: ground) · priority **medium** · landscape share **common**

- **What it is:** Reefstone: turquoise reef rock.
- **Where the player meets it:** Reefs in the shallows.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `glowcoral`, `tidefan`, `lantern_kelp`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Pale turquoise with dark dots.
- **Direction:** Porous turquoise reef rock with coral-polyp pits.

Files (deliver as `reefstone/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `reefstone.png` | all | 16x16 | opaque | seamless | — | 5 / 0.25 / 32.6 / 0.94, 0.94 |


<a id="starhaven:methane_seep"></a>
### starhaven:methane_seep

**Methane Seep** · terrain · Neridia · batch `t09_halcyon_terrain` (Halcyon worlds: ground) · priority **medium** · landscape share **accent**

- **What it is:** Methane Seep: fizzing methane hydrate on the shores (top and side).
- **Where the player meets it:** Neridia's shores; fuel source for the Methane Harvester.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `neridia_sand`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Today:** White with black dots.
- **Direction:** White icy hydrate crust with bubbling holes; the side frozen hydrate over sand.

Files (deliver as `methane_seep/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `methane_seep_side.png` | sides | 16x16 | opaque | seamless_x | — | 11 / 0.12 / 45.9 / 0.39, 4.05 |
| `methane_seep_top.png` | up | 16x16 | opaque | seamless | — | 5 / 0.23 / 38.8 / 0.49, 0.51 |


## Batch `t10_halcyon_flora`: Halcyon worlds: plants, fungi, wood and crops

Plants (cross sprites), mosses (thin carpets), the parasol fungus (cap, stem wood and planks), spirecane and the two Halcyon crops. Plants are cut-out sprites: clear background, readable silhouette, and glowing ones bright where they glow. Crops show four growth stages that must read as one plant growing.

<a id="starhaven:glowfrond"></a>
### starhaven:glowfrond

**Glowfrond** · flora · Viridia · batch `t10_halcyon_flora` (Halcyon worlds: plants, fungi, wood and crops) · priority **medium** · landscape share **common**

- **What it is:** Glowfrond: glowing undergrowth of Viridia.
- **Where the player meets it:** Jungle floor.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `viridia_soil`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light).
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Curling teal fronds with cyan glowing tips.

Files (deliver as `glowfrond/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `glowfrond.png` | cross | 16x16 | cutout | single | — | 5 / 0.25 / 59.8 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).
- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:spirecane"></a>
### starhaven:spirecane

**Spirecane** · flora · Viridia · batch `t10_halcyon_flora` (Halcyon worlds: plants, fungi, wood and crops) · priority **medium** · landscape share **common**

- **What it is:** Spirecane: Halcyon's fast-growing jointed cane (up to six high).
- **Where the player meets it:** Viridia soil, hydroponic trays.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `viridia_soil`, `halcyon_planks`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** Yellow stripes.
- **Direction:** Jointed pale-gold cane with leaf sheaths; stacks seamlessly vertically.

Files (deliver as `spirecane/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `spirecane.png` | cross | 16x16 | cutout | single | — | 7 / 0.1 / 72.2 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:sporebell"></a>
### starhaven:sporebell

**Sporebell** · flora · Viridia · batch `t10_halcyon_flora` (Halcyon worlds: plants, fungi, wood and crops) · priority **medium** · landscape share **common**

- **What it is:** Sporebell: a bell flower that sheds spores.
- **Where the player meets it:** Spore hollows.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `viridia_soil`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Magenta bell with spore dots.

Files (deliver as `sporebell/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `sporebell.png` | cross | 16x16 | cutout | single | — | 7 / 0.15 / 44.0 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:parasol_cap"></a>
### starhaven:parasol_cap

**Parasol Cap** · flora · Viridia · batch `t10_halcyon_flora` (Halcyon worlds: plants, fungi, wood and crops) · priority **medium** · landscape share **common**

- **What it is:** Parasol Cap: the cap of a giant parasol fungus (top, side, gills).
- **Where the player meets it:** Spore hollows: giant fungus trees.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `sporewood`, `viridia_soil`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Top: cream-violet cap skin; side: the rim; bottom: glowing gills (faint).

Files (deliver as `parasol_cap/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `parasol_cap_bottom.png` | down | 16x16 | opaque | seamless | — | 6 / 0.3 / 48.5 / 1.06, 0.47 |
| `parasol_cap_side.png` | sides | 16x16 | opaque | seamless_x | — | 11 / 0.09 / 43.2 / 0.15, 3.57 |
| `parasol_cap_top.png` | up | 16x16 | opaque | seamless | — | 7 / 0.33 / 39.1 / 0.6, 0.9 |


<a id="starhaven:sporewood"></a>
### starhaven:sporewood

**Sporewood** · flora · Viridia · batch `t10_halcyon_flora` (Halcyon worlds: plants, fungi, wood and crops) · priority **medium** · landscape share **common**

- **What it is:** Sporewood: the fibrous stem of a parasol fungus (side and end).
- **Where the player meets it:** Parasol fungus stems; makes Halcyon Planks.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `parasol_cap`, `halcyon_planks`.
- **Shape:** pillar/log: end texture on top and bottom, side texture around; pillar/log lying on its side (axis x/z). Placed along an axis (x/y/z) like a log: the side texture turns with it.
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `sporewood_top.png` is the same drawing as `cloudwood_top.png` (r 0.96), `lumicap_stem_top.png` (r 0.99), `spiralpalm_top.png` (r 0.95).
- **Direction:** Pale fibrous stem with vertical fibres; the end shows rings of fibre.

Files (deliver as `sporewood/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `sporewood_side.png` | sides, sides (log on its side) | 16x16 | opaque | seamless | — | 6 / 0.05 / 40.9 / 0.96, 0.74 |
| `sporewood_top.png` | up, down, ends (log on its side) | 16x16 | opaque | seamless | — | 7 / 0.06 / 52.7 / 0.0, 0.0 |


<a id="starhaven:halcyon_planks"></a>
### starhaven:halcyon_planks

**Halcyon Planks** · building blocks · Viridia · batch `t10_halcyon_flora` (Halcyon worlds: plants, fungi, wood and crops) · priority **medium** · landscape share **common**

- **What it is:** Halcyon Planks: boards from sporewood or spirecane.
- **Where the player meets it:** Player builds.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `sporewood`, `spirecane`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `halcyon_planks.png` is the same drawing as `cloudwood_planks.png` (r 0.99).
- **Direction:** Light cream boards with fibre grain, clearly not oak.

Files (deliver as `halcyon_planks/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `halcyon_planks.png` | all | 16x16 | opaque | framed | — | 5 / 0.02 / 39.2 / 0.0, 3.67 |


<a id="starhaven:parasol_sprout"></a>
### starhaven:parasol_sprout

**Parasol Sprout** · flora · Viridia · batch `t10_halcyon_flora` (Halcyon worlds: plants, fungi, wood and crops) · priority **medium** · landscape share **rare**

- **What it is:** Parasol Sprout: sapling of the parasol tree.
- **Where the player meets it:** Planted by players.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Must read well next to:** `viridia_soil`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** A small parasol mushroom sprout.

Files (deliver as `parasol_sprout/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `parasol_sprout.png` | cross | 16x16 | cutout | single | — | 8 / 0.26 / 59.8 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:skybell"></a>
### starhaven:skybell

**Skybell** · flora · Aetheris · batch `t10_halcyon_flora` (Halcyon worlds: plants, fungi, wood and crops) · priority **medium** · landscape share **common**

- **What it is:** Skybell: a glowing gas bladder hanging under islands.
- **Where the player meets it:** Undersides of Aetheris' islands.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `skystone`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light).
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** A translucent-looking blue bladder on a stalk, glowing.

Files (deliver as `skybell/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `skybell.png` | cross | 16x16 | cutout | single | — | 6 / 0.18 / 55.1 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).
- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:aether_moss"></a>
### starhaven:aether_moss

**Aether Moss** · flora · Aetheris · batch `t10_halcyon_flora` (Halcyon worlds: plants, fungi, wood and crops) · priority **medium** · landscape share **common**

- **What it is:** Aether Moss: powder-blue moss carpet.
- **Where the player meets it:** Island tops.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `aether_turf`.
- **Shape:** carpet (a 1 px slab on the ground). No facing: one model for every placement.
- **Today:** Cloud-like blobs.
- **Direction:** Low powder-blue moss tufts (carpet).

Files (deliver as `aether_moss/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `aether_moss.png` | carpet (1 px slab) | 16x16 | opaque | seamless | — | 4 / 0.12 / 48.9 / 0.59, 1.24 |


<a id="starhaven:driftvine"></a>
### starhaven:driftvine

**Driftvine** · flora · Aetheris · batch `t10_halcyon_flora` (Halcyon worlds: plants, fungi, wood and crops) · priority **medium** · landscape share **common**

- **What it is:** Driftvine: hangs under blocks.
- **Where the player meets it:** Under islands.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `skystone`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `driftvine.png` is speckled (50 % isolated texels: reads as noise).
- **Direction:** Hanging blue tendrils.

Files (deliver as `driftvine/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `driftvine.png` | cross | 16x16 | cutout | single | — | 5 / 0.5 / 41.6 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:windreed"></a>
### starhaven:windreed

**Windreed** · flora · Aetheris · batch `t10_halcyon_flora` (Halcyon worlds: plants, fungi, wood and crops) · priority **medium** · landscape share **common**

- **What it is:** Windreed: silver reed combed by the wind.
- **Where the player meets it:** Island tops.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `aether_turf`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Silver reeds leaning one way.

Files (deliver as `windreed/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `windreed.png` | cross | 16x16 | cutout | single | — | 5 / 0.3 / 47.7 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:cinderbrush"></a>
### starhaven:cinderbrush

**Cinderbrush** · flora · Vulkar · batch `t10_halcyon_flora` (Halcyon worlds: plants, fungi, wood and crops) · priority **medium** · landscape share **common**

- **What it is:** Cinderbrush: charred shrub.
- **Where the player meets it:** Ash wastes.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `vulkar_ash`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Black twiggy shrub with ash grey tips.

Files (deliver as `cinderbrush/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `cinderbrush.png` | cross | 16x16 | cutout | single | — | 2 / 0.05 / 47.3 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:ashcap"></a>
### starhaven:ashcap

**Ashcap** · flora · Vulkar · batch `t10_halcyon_flora` (Halcyon worlds: plants, fungi, wood and crops) · priority **medium** · landscape share **common**

- **What it is:** Ashcap: grey fungus of the ash wastes.
- **Where the player meets it:** Ash wastes.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `vulkar_ash`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Small grey mushrooms.

Files (deliver as `ashcap/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ashcap.png` | cross | 16x16 | cutout | single | — | 4 / 0.18 / 34.9 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:emberbloom"></a>
### starhaven:emberbloom

**Emberbloom** · flora · Vulkar · batch `t10_halcyon_flora` (Halcyon worlds: plants, fungi, wood and crops) · priority **medium** · landscape share **accent**

- **What it is:** Emberbloom: glowing flower by the lava.
- **Where the player meets it:** Lava edges.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `vulkar_basalt`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light).
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `emberbloom.png` is speckled (35 % isolated texels: reads as noise).
- **Direction:** Orange flower glowing like embers.

Files (deliver as `emberbloom/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `emberbloom.png` | cross | 16x16 | cutout | single | — | 5 / 0.35 / 73.3 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).
- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:ember_moss"></a>
### starhaven:ember_moss

**Ember Moss** · flora · Vulkar · batch `t10_halcyon_flora` (Halcyon worlds: plants, fungi, wood and crops) · priority **medium** · landscape share **accent**

- **What it is:** Ember Moss: faintly glowing moss near lava (carpet).
- **Where the player meets it:** Near lava.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `vulkar_basalt`, `vulkar_ash`.
- **Shape:** carpet (a 1 px slab on the ground). No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light).
- **Today:** Orange dots evenly spread.
- **Direction:** Dark moss with ember-orange glowing tips in clusters.

Files (deliver as `ember_moss/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ember_moss.png` | carpet (1 px slab) | 16x16 | opaque | seamless | — | 5 / 0.21 / 33.8 / 0.71, 0.37 |

- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:glowcoral"></a>
### starhaven:glowcoral

**Glowcoral** · flora · Neridia · batch `t10_halcyon_flora` (Halcyon worlds: plants, fungi, wood and crops) · priority **medium** · landscape share **accent**

- **What it is:** Glowcoral: bioluminescent coral (full block).
- **Where the player meets it:** Neridia's reefs.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `reefstone`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light).
- **Today:** Repeating blue branches.
- **Direction:** Branching bright-blue coral that glows, readable under water.

Files (deliver as `glowcoral/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `glowcoral.png` | all | 16x16 | opaque | seamless | — | 5 / 0.05 / 58.4 / 1.05, 1.38 |

- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:tidefan"></a>
### starhaven:tidefan

**Tidefan** · flora · Neridia · batch `t10_halcyon_flora` (Halcyon worlds: plants, fungi, wood and crops) · priority **medium** · landscape share **common**

- **What it is:** Tidefan: violet sea fan.
- **Where the player meets it:** Under water.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `reefstone`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Violet lace fan.

Files (deliver as `tidefan/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `tidefan.png` | cross | 16x16 | cutout | single | — | 5 / 0.0 / 38.5 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:lantern_kelp"></a>
### starhaven:lantern_kelp

**Lantern Kelp** · flora · Neridia · batch `t10_halcyon_flora` (Halcyon worlds: plants, fungi, wood and crops) · priority **medium** · landscape share **common**

- **What it is:** Lantern Kelp: glowing kelp.
- **Where the player meets it:** Under water.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `neridia_basalt`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light).
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Kelp with lime glowing bulbs.

Files (deliver as `lantern_kelp/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `lantern_kelp.png` | cross | 16x16 | cutout | single | — | 7 / 0.28 / 63.3 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).
- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:brinebloom"></a>
### starhaven:brinebloom

**Brinebloom** · flora · Neridia · batch `t10_halcyon_flora` (Halcyon worlds: plants, fungi, wood and crops) · priority **medium** · landscape share **common**

- **What it is:** Brinebloom: salt-loving beach flower.
- **Where the player meets it:** Beaches.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `neridia_sand`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Red salt-crusted flower.

Files (deliver as `brinebloom/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `brinebloom.png` | cross | 16x16 | cutout | single | — | 7 / 0.14 / 45.1 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:sunpod_crop"></a>
### starhaven:sunpod_crop

**Sunpod** · flora · Viridia · batch `t10_halcyon_flora` (Halcyon worlds: plants, fungi, wood and crops) · priority **medium** · landscape share **interior**

- **What it is:** Sunpod: a Halcyon crop (4 growth stages).
- **Where the player meets it:** Farms on Viridia soil and hydroponic trays in habitats.
- **How much of the view it fills:** interior: indoor or player-built surfaces (habitats, the Odyssey, farms and trays): clean and readable, consistent with the machines beside them.
- **Must read well next to:** `viridia_soil`.
- **Shape:** crop sprite (four quads in a # shape). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `sunpod_crop_stage0.png` is speckled (70 % isolated texels: reads as noise); `sunpod_crop_stage1.png` is speckled (56 % isolated texels: reads as noise); `sunpod_crop_stage2.png` is speckled (44 % isolated texels: reads as noise).
- **Direction:** Stage 0 sprout, 1 leaves, 2 young pods, 3 ripe golden pods.

Files (deliver as `sunpod_crop/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `sunpod_crop_stage0.png` | crop | 16x16 | cutout | single | — | 3 / 0.7 / 19.0 / — |
| `sunpod_crop_stage1.png` | crop | 16x16 | cutout | single | — | 3 / 0.57 / 21.9 / — |
| `sunpod_crop_stage2.png` | crop | 16x16 | cutout | single | — | 4 / 0.44 / 32.8 / — |
| `sunpod_crop_stage3.png` | crop | 16x16 | cutout | single | — | 7 / 0.34 / 67.9 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:threadleaf_crop"></a>
### starhaven:threadleaf_crop

**Threadleaf** · flora · Viridia · batch `t10_halcyon_flora` (Halcyon worlds: plants, fungi, wood and crops) · priority **medium** · landscape share **interior**

- **What it is:** Threadleaf: a fibre crop (4 growth stages).
- **Where the player meets it:** Farms and trays.
- **How much of the view it fills:** interior: indoor or player-built surfaces (habitats, the Odyssey, farms and trays): clean and readable, consistent with the machines beside them.
- **Must read well next to:** `viridia_soil`.
- **Shape:** crop sprite (four quads in a # shape). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `threadleaf_crop_stage0.png` is speckled (50 % isolated texels: reads as noise).
- **Direction:** Fine thread-like leaves growing into a tuft with fibre seed heads.

Files (deliver as `threadleaf_crop/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `threadleaf_crop_stage0.png` | crop | 16x16 | cutout | single | — | 3 / 0.5 / 37.8 / — |
| `threadleaf_crop_stage1.png` | crop | 16x16 | cutout | single | — | 4 / 0.29 / 48.9 / — |
| `threadleaf_crop_stage2.png` | crop | 16x16 | cutout | single | — | 4 / 0.15 / 51.0 / — |
| `threadleaf_crop_stage3.png` | crop | 16x16 | cutout | single | — | 4 / 0.03 / 49.8 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


## Batch `t11_elysian_terrain`: Elysian worlds: ground

The most colourful system (Stage 6). Aurora's forest floor, Zephyria's floating pastel landmasses and clouds, Pelagia's tropical islands and reefs.

<a id="starhaven:aurora_turf"></a>
### starhaven:aurora_turf

**Aurora Turf** · terrain · Aurora · batch `t11_elysian_terrain` (Elysian worlds: ground) · priority **high** · landscape share **dominant**

- **What it is:** Aurora Turf: deep green turf flecked with light (top and side).
- **Where the player meets it:** The forest floor and meadows of Aurora.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `aurora_soil`, `aurora_stone`, `glowwood`, `prism_grass`, `lumen_fern`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Today:** Top: a rigid grid of green squares.
- **Direction:** Lush deep-green turf with soft clumps and a few tiny glowing flecks.

Files (deliver as `aurora_turf/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `aurora_turf_side.png` | sides | 16x16 | opaque | seamless_x | — | 9 / 0.22 / 24.6 / 0.87, 3.9 |
| `aurora_turf_top.png` | up | 16x16 | opaque | seamless | — | 5 / 0.02 / 26.6 / 0.4, 1.01 |


<a id="starhaven:aurora_soil"></a>
### starhaven:aurora_soil

**Aurora Soil** · terrain · Aurora · batch `t11_elysian_terrain` (Elysian worlds: ground) · priority **medium** · landscape share **common**

- **What it is:** Aurora Soil: rich dark soil.
- **Where the player meets it:** Under the turf.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `aurora_turf`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Dark plum-brown soil with roots.

Files (deliver as `aurora_soil/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `aurora_soil.png` | all | 16x16 | opaque | seamless | — | 5 / 0.2 / 15.2 / 0.96, 0.3 |

- Also drawn by `aurora_turf` (stairs, slabs, walls, variants): the texture must also work cut into those shapes.


<a id="starhaven:aurora_stone"></a>
### starhaven:aurora_stone

**Aurora Stone** · terrain · Aurora · batch `t11_elysian_terrain` (Elysian worlds: ground) · priority **medium** · landscape share **dominant**

- **What it is:** Aurora Stone: dark green-grey stone with pale veins.
- **Where the player meets it:** Bedrock, cliffs and caves; host of Aurora's emerald and lapis.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `aurora_turf`, `glowcap`, `aurora_emerald_ore`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** White squiggles that repeat strongly.
- **Direction:** Dark green-grey stone with a few meandering mint mineral veins.

Files (deliver as `aurora_stone/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `aurora_stone.png` | all | 16x16 | opaque | seamless | — | 9 / 0.16 / 56.9 / 0.67, 0.93 |


<a id="starhaven:zephyr_turf"></a>
### starhaven:zephyr_turf

**Zephyr Turf** · terrain · Zephyria · batch `t11_elysian_terrain` (Elysian worlds: ground) · priority **high** · landscape share **dominant**

- **What it is:** Zephyr Turf: mint-and-gold meadow turf (top and side).
- **Where the player meets it:** Meadows on the landmasses.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `zephyr_soil`, `zephyr_stone`, `zephyr_grass`, `skyblossom`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Today:** Vertical streaks.
- **Direction:** Mint grass with gold highlights, pastel and calm.

Files (deliver as `zephyr_turf/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `zephyr_turf_side.png` | sides | 16x16 | opaque | seamless_x | — | 9 / 0.22 / 28.0 / 1.11, 4.48 |
| `zephyr_turf_top.png` | up | 16x16 | opaque | seamless | — | 5 / 0.02 / 27.7 / 0.38, 1.16 |


<a id="starhaven:zephyr_soil"></a>
### starhaven:zephyr_soil

**Zephyr Soil** · terrain · Zephyria · batch `t11_elysian_terrain` (Elysian worlds: ground) · priority **medium** · landscape share **common**

- **What it is:** Zephyr Soil: rosy loose soil.
- **Where the player meets it:** Under the meadows.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `zephyr_turf`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `zephyr_soil.png` is the same drawing as `viridia_loam.png` (r 0.99).
- **Direction:** Rose-brown crumbly soil.

Files (deliver as `zephyr_soil/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `zephyr_soil.png` | all | 16x16 | opaque | seamless | — | 5 / 0.2 / 20.0 / 1.1, 0.36 |

- Also drawn by `zephyr_turf` (stairs, slabs, walls, variants): the texture must also work cut into those shapes.


<a id="starhaven:zephyr_stone"></a>
### starhaven:zephyr_stone

**Zephyr Stone** · terrain · Zephyria · batch `t11_elysian_terrain` (Elysian worlds: ground) · priority **medium** · landscape share **dominant**

- **What it is:** Zephyr Stone: pale banded stone.
- **Where the player meets it:** Landmass bodies, cliffs.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `zephyr_turf`, `aerolith`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Wavy candy-coloured bands that tile as a pattern.
- **Direction:** Pale cream stone with soft lavender bands, irregular.

Files (deliver as `zephyr_stone/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `zephyr_stone.png` | all | 16x16 | opaque | seamless | — | 13 / 0.13 / 30.8 / 0.0, 1.04 |


<a id="starhaven:aerolith"></a>
### starhaven:aerolith

**Aerolith** · terrain · Zephyria · batch `t11_elysian_terrain` (Elysian worlds: ground) · priority **medium** · landscape share **common**

- **What it is:** Aerolith: foamy gas-filled rock that makes landmasses float.
- **Where the player meets it:** Landmass undersides.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `zephyr_stone`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Light blue-white foam rock full of round pores.

Files (deliver as `aerolith/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `aerolith.png` | all | 16x16 | opaque | seamless | — | 5 / 0.07 / 38.0 / 0.47, 0.71 |


<a id="starhaven:zephyr_cloud"></a>
### starhaven:zephyr_cloud

**Cloud Bank** · terrain · Zephyria · batch `t11_elysian_terrain` (Elysian worlds: ground) · priority **medium** · landscape share **common**

- **What it is:** Cloud Bank: a translucent cloud block.
- **Where the player meets it:** Cloud banks below the landmasses.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `zephyr_stone`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `zephyr_cloud.png` shows a horizontal seam when tiled (8.07 x the inner step).
- **Direction:** Soft white cloud puffs, translucent, no hard edges inside.

Files (deliver as `zephyr_cloud/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `zephyr_cloud.png` | all | 16x16 | translucent | seamless | — | 5 / 0.0 / 7.9 / 0.24, 8.07 |

- Translucent: semi-transparent texels allowed; keep the overall opacity close to today so what is behind stays readable.


<a id="starhaven:windglass"></a>
### starhaven:windglass

**Windglass** · terrain · Zephyria · batch `t11_elysian_terrain` (Elysian worlds: ground) · priority **medium** · landscape share **rare**

- **What it is:** Windglass: lightning-fused glass (translucent).
- **Where the player meets it:** High meadows.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Must read well next to:** `zephyr_turf`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Repeated lightning sign. Measured: `windglass.png` shows a vertical seam when tiled (6.56 x the inner step); `windglass.png` shows a horizontal seam when tiled (5.4 x the inner step).
- **Direction:** Clear pale glass with a branching fused-sand core.

Files (deliver as `windglass/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `windglass.png` | all | 16x16 | translucent | seamless | — | 7 / 0.07 / 30.3 / 6.56, 5.4 |

- Translucent: semi-transparent texels allowed; keep the overall opacity close to today so what is behind stays readable.


<a id="starhaven:pelagia_sand"></a>
### starhaven:pelagia_sand

**Pelagia Sand** · terrain · Pelagia · batch `t11_elysian_terrain` (Elysian worlds: ground) · priority **high** · landscape share **dominant**

- **What it is:** Pelagia Sand: coral-white beach sand.
- **Where the player meets it:** Beaches and lagoons.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `pelagia_tuff`, `coralstone`, `sunfrond`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Pink dots.
- **Direction:** Warm coral-white sand with shell bits.

Files (deliver as `pelagia_sand/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `pelagia_sand.png` | all | 16x16 | opaque | seamless | — | 7 / 0.32 / 15.6 / 0.92, 0.92 |


<a id="starhaven:pelagia_tuff"></a>
### starhaven:pelagia_tuff

**Pelagia Tuff** · terrain · Pelagia · batch `t11_elysian_terrain` (Elysian worlds: ground) · priority **medium** · landscape share **dominant**

- **What it is:** Pelagia Tuff: green-grey volcanic tuff.
- **Where the player meets it:** Island bedrock and sea floor; host of ores.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `pelagia_sand`, `pelagia_soil`, `pelagia_copper_ore`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Cobble cells.
- **Direction:** Green-grey compacted ash rock with small clasts.

Files (deliver as `pelagia_tuff/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `pelagia_tuff.png` | all | 16x16 | opaque | seamless | — | 8 / 0.11 / 34.9 / 0.29, 1.36 |


<a id="starhaven:pelagia_soil"></a>
### starhaven:pelagia_soil

**Pelagia Soil** · terrain · Pelagia · batch `t11_elysian_terrain` (Elysian worlds: ground) · priority **medium** · landscape share **common**

- **What it is:** Pelagia Soil: dark volcanic island soil.
- **Where the player meets it:** Island interiors.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `pelagia_tuff`, `spiralpalm`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Dark brown-black soil with green specks of growth.

Files (deliver as `pelagia_soil/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `pelagia_soil.png` | all | 16x16 | opaque | seamless | — | 5 / 0.2 / 14.2 / 0.95, 0.3 |


<a id="starhaven:coralstone"></a>
### starhaven:coralstone

**Coralstone** · terrain · Pelagia · batch `t11_elysian_terrain` (Elysian worlds: ground) · priority **medium** · landscape share **common**

- **What it is:** Coralstone: porous pale reef limestone.
- **Where the player meets it:** Reefs.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `sunreef_coral`, `coralstone_bricks`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Pale limestone with coral pores.

Files (deliver as `coralstone/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `coralstone.png` | all | 16x16 | opaque | seamless | — | 5 / 0.15 / 18.8 / 0.52, 0.78 |


<a id="starhaven:coralstone_bricks"></a>
### starhaven:coralstone_bricks

**Coralstone Bricks** · building blocks · Pelagia · batch `t11_elysian_terrain` (Elysian worlds: ground) · priority **medium** · landscape share **common**

- **What it is:** Coralstone Bricks: cut reef limestone.
- **Where the player meets it:** Player builds, underwater bases.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `coralstone`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Neat pale bricks with coral texture.

Files (deliver as `coralstone_bricks/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `coralstone_bricks.png` | all | 16x16 | opaque | framed | — | 5 / 0.06 / 49.2 / 1.11, 2.95 |


<a id="starhaven:biolume_lamp"></a>
### starhaven:biolume_lamp

**Biolume Lamp** · building blocks · Aurora · batch `t11_elysian_terrain` (Elysian worlds: ground) · priority **medium** · landscape share **accent**

- **What it is:** Biolume Lamp: living biolume gel in glass.
- **Where the player meets it:** Player builds.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `glowwood_planks`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light 15).
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Glowing teal gel in a framed glass block.

Files (deliver as `biolume_lamp/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `biolume_lamp.png` | all | 16x16 | opaque | framed | — | 6 / 0.0 / 56.6 / 3.06, 2.67 |

- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


## Batch `t12_elysian_flora`: Aurora and Zephyria: trees and plants

The giant glowwood (trunk, leaves, planks), duskbloom blossom, plume trees (cloudwood), meadow grass and flowers. At night Aurora's forest is lit by its leaves and flowers: glowing texels bright and saturated, the rest dark enough to let them glow.

<a id="starhaven:glowwood"></a>
### starhaven:glowwood

**Glowwood** · flora · Aurora · batch `t12_elysian_flora` (Aurora and Zephyria: trees and plants) · priority **medium** · landscape share **common**

- **What it is:** Glowwood: trunk of Aurora's giant trees (side and end).
- **Where the player meets it:** Giant glowwood forests.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `glowwood_leaves`, `duskbloom_leaves`, `aurora_turf`.
- **Shape:** pillar/log: end texture on top and bottom, side texture around; pillar/log lying on its side (axis x/z). Placed along an axis (x/y/z) like a log: the side texture turns with it.
- **Light:** none as a layer; the block emits light (seams).
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `glowwood_top.png` is the same drawing as `spiralpalm_top.png` (r 0.96).
- **Direction:** Blue-violet bark with glowing teal seams.

Files (deliver as `glowwood/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `glowwood_side.png` | sides, sides (log on its side) | 16x16 | opaque | seamless | — | 6 / 0.04 / 41.6 / 0.0, 1.25 |
| `glowwood_top.png` | up, down, ends (log on its side) | 16x16 | opaque | seamless | — | 6 / 0.06 / 40.6 / 0.0, 0.0 |

- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:glowwood_leaves"></a>
### starhaven:glowwood_leaves

**Glowwood Leaves** · flora · Aurora · batch `t12_elysian_flora` (Aurora and Zephyria: trees and plants) · priority **medium** · landscape share **common**

- **What it is:** Glowwood Leaves: luminous teal canopy.
- **Where the player meets it:** Forest canopies.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `glowwood`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light).
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `glowwood_leaves.png` is speckled (49 % isolated texels: reads as noise).
- **Direction:** Teal leaves with glowing veins, cut-out edges.

Files (deliver as `glowwood_leaves/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `glowwood_leaves.png` | all | 16x16 | cutout | single | — | 6 / 0.49 / 59.0 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).
- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:glowwood_planks"></a>
### starhaven:glowwood_planks

**Glowwood Planks** · building blocks · Aurora · batch `t12_elysian_flora` (Aurora and Zephyria: trees and plants) · priority **medium** · landscape share **common**

- **What it is:** Glowwood Planks: deep blue boards.
- **Where the player meets it:** Player builds.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `glowwood`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Deep blue planks.

Files (deliver as `glowwood_planks/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `glowwood_planks.png` | all | 16x16 | opaque | framed | — | 6 / 0.04 / 26.5 / 0.0, 3.3 |


<a id="starhaven:glowwood_sapling"></a>
### starhaven:glowwood_sapling

**Glowwood Sapling** · flora · Aurora · batch `t12_elysian_flora` (Aurora and Zephyria: trees and plants) · priority **medium** · landscape share **rare**

- **What it is:** Glowwood Sapling.
- **Where the player meets it:** Planted by players.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Must read well next to:** `aurora_turf`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** A young glowing sapling.

Files (deliver as `glowwood_sapling/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `glowwood_sapling.png` | cross | 16x16 | cutout | single | — | 7 / 0.24 / 80.7 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:duskbloom_leaves"></a>
### starhaven:duskbloom_leaves

**Duskbloom Blossom** · flora · Aurora · batch `t12_elysian_flora` (Aurora and Zephyria: trees and plants) · priority **medium** · landscape share **common**

- **What it is:** Duskbloom Blossom: magenta blossom of a duskbloom tree.
- **Where the player meets it:** Tree crowns.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `glowwood`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light).
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `duskbloom_leaves.png` is speckled (44 % isolated texels: reads as noise).
- **Direction:** Magenta blossom clusters, softly glowing.

Files (deliver as `duskbloom_leaves/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `duskbloom_leaves.png` | all | 16x16 | cutout | single | — | 6 / 0.44 / 57.3 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).
- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:prism_grass"></a>
### starhaven:prism_grass

**Prism Grass** · flora · Aurora · batch `t12_elysian_flora` (Aurora and Zephyria: trees and plants) · priority **medium** · landscape share **common**

- **What it is:** Prism Grass: many-coloured meadow grass.
- **Where the player meets it:** Prism meadows.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `aurora_turf`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Grass blades in prism colours.

Files (deliver as `prism_grass/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `prism_grass.png` | cross | 16x16 | cutout | single | — | 7 / 0.02 / 28.7 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:lumen_fern"></a>
### starhaven:lumen_fern

**Lumen Fern** · flora · Aurora · batch `t12_elysian_flora` (Aurora and Zephyria: trees and plants) · priority **medium** · landscape share **common**

- **What it is:** Lumen Fern: glowing fern.
- **Where the player meets it:** Forest floor.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `aurora_turf`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light).
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Lime glowing fern.

Files (deliver as `lumen_fern/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `lumen_fern.png` | cross | 16x16 | cutout | single | — | 5 / 0.34 / 58.2 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).
- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:aurora_lily"></a>
### starhaven:aurora_lily

**Aurora Lily** · flora · Aurora · batch `t12_elysian_flora` (Aurora and Zephyria: trees and plants) · priority **medium** · landscape share **common**

- **What it is:** Aurora Lily: pale blue lily.
- **Where the player meets it:** Meadows.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `aurora_turf`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (faint).
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Pale blue lily.

Files (deliver as `aurora_lily/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `aurora_lily.png` | cross | 16x16 | cutout | single | — | 6 / 0.19 / 60.5 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).
- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:mistreed"></a>
### starhaven:mistreed

**Mistreed** · flora · Aurora · batch `t12_elysian_flora` (Aurora and Zephyria: trees and plants) · priority **medium** · landscape share **common**

- **What it is:** Mistreed: silver reed of riverbanks.
- **Where the player meets it:** Mist vales.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `aurora_turf`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Tall silver reed.

Files (deliver as `mistreed/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `mistreed.png` | cross | 16x16 | cutout | single | — | 4 / 0.32 / 30.4 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:glowcap"></a>
### starhaven:glowcap

**Glowcap** · flora · Aurora · batch `t12_elysian_flora` (Aurora and Zephyria: trees and plants) · priority **medium** · landscape share **accent**

- **What it is:** Glowcap: glowing cave fungus.
- **Where the player meets it:** Caves and shade.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `aurora_stone`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light).
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Cluster of glowing teal caps.

Files (deliver as `glowcap/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `glowcap.png` | cross | 16x16 | cutout | single | — | 4 / 0.33 / 52.2 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).
- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:cloudwood"></a>
### starhaven:cloudwood

**Cloudwood** · flora · Zephyria · batch `t12_elysian_flora` (Aurora and Zephyria: trees and plants) · priority **medium** · landscape share **common**

- **What it is:** Cloudwood: the pale trunk of a plume tree.
- **Where the player meets it:** Zephyria's plume trees.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `plume_leaves`.
- **Shape:** pillar/log: end texture on top and bottom, side texture around; pillar/log lying on its side (axis x/z). Placed along an axis (x/y/z) like a log: the side texture turns with it.
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `cloudwood_top.png` is the same drawing as `lumicap_stem_top.png` (r 0.97), `sporewood_top.png` (r 0.96).
- **Direction:** Pale smooth bark with light rings.

Files (deliver as `cloudwood/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `cloudwood_side.png` | sides, sides (log on its side) | 16x16 | opaque | seamless | — | 5 / 0.1 / 31.9 / 0.0, 0.16 |
| `cloudwood_top.png` | up, down, ends (log on its side) | 16x16 | opaque | seamless | — | 6 / 0.06 / 53.3 / 0.0, 0.0 |


<a id="starhaven:cloudwood_planks"></a>
### starhaven:cloudwood_planks

**Cloudwood Planks** · building blocks · Zephyria · batch `t12_elysian_flora` (Aurora and Zephyria: trees and plants) · priority **medium** · landscape share **common**

- **What it is:** Cloudwood Planks: pale boards.
- **Where the player meets it:** Player builds.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `cloudwood`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `cloudwood_planks.png` is the same drawing as `halcyon_planks.png` (r 0.99).
- **Direction:** Pale light planks.

Files (deliver as `cloudwood_planks/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `cloudwood_planks.png` | all | 16x16 | opaque | framed | — | 5 / 0.02 / 41.4 / 0.0, 3.74 |


<a id="starhaven:cloudwood_sapling"></a>
### starhaven:cloudwood_sapling

**Cloudwood Sapling** · flora · Zephyria · batch `t12_elysian_flora` (Aurora and Zephyria: trees and plants) · priority **medium** · landscape share **rare**

- **What it is:** Cloudwood Sapling.
- **Where the player meets it:** Planted by players.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Must read well next to:** `zephyr_turf`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Young plume tree.

Files (deliver as `cloudwood_sapling/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `cloudwood_sapling.png` | cross | 16x16 | cutout | single | — | 7 / 0.32 / 81.0 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:plume_leaves"></a>
### starhaven:plume_leaves

**Plume Leaves** · flora · Zephyria · batch `t12_elysian_flora` (Aurora and Zephyria: trees and plants) · priority **medium** · landscape share **common**

- **What it is:** Plume Leaves: coral-pink foliage.
- **Where the player meets it:** Plume trees.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `cloudwood`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `plume_leaves.png` is speckled (47 % isolated texels: reads as noise).
- **Direction:** Feathery coral-pink leaves.

Files (deliver as `plume_leaves/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `plume_leaves.png` | all | 16x16 | cutout | single | — | 6 / 0.47 / 51.0 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:zephyr_grass"></a>
### starhaven:zephyr_grass

**Zephyr Grass** · flora · Zephyria · batch `t12_elysian_flora` (Aurora and Zephyria: trees and plants) · priority **medium** · landscape share **common**

- **What it is:** Zephyr Grass: feathery meadow grass.
- **Where the player meets it:** Meadows.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `zephyr_turf`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Feathery mint grass.

Files (deliver as `zephyr_grass/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `zephyr_grass.png` | cross | 16x16 | cutout | single | — | 4 / 0.16 / 32.8 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:skyblossom"></a>
### starhaven:skyblossom

**Skyblossom** · flora · Zephyria · batch `t12_elysian_flora` (Aurora and Zephyria: trees and plants) · priority **medium** · landscape share **common**

- **What it is:** Skyblossom: coral-pink meadow flower.
- **Where the player meets it:** Meadows.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `zephyr_turf`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `skyblossom.png` is speckled (51 % isolated texels: reads as noise).
- **Direction:** Pink flower.

Files (deliver as `skyblossom/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `skyblossom.png` | cross | 16x16 | cutout | single | — | 6 / 0.51 / 32.2 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:cascade_fern"></a>
### starhaven:cascade_fern

**Cascade Fern** · flora · Zephyria · batch `t12_elysian_flora` (Aurora and Zephyria: trees and plants) · priority **medium** · landscape share **common**

- **What it is:** Cascade Fern: teal fern by waterfalls.
- **Where the player meets it:** Waterfall spray.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `zephyr_stone`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `cascade_fern.png` is speckled (45 % isolated texels: reads as noise).
- **Direction:** Teal fern.

Files (deliver as `cascade_fern/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `cascade_fern.png` | cross | 16x16 | cutout | single | — | 4 / 0.45 / 40.1 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:cliffbell"></a>
### starhaven:cliffbell

**Cliffbell** · flora · Zephyria · batch `t12_elysian_flora` (Aurora and Zephyria: trees and plants) · priority **medium** · landscape share **common**

- **What it is:** Cliffbell: glowing lavender bells under overhangs.
- **Where the player meets it:** Under landmass overhangs.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `zephyr_stone`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light).
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Hanging lavender bells.

Files (deliver as `cliffbell/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `cliffbell.png` | cross | 16x16 | cutout | single | — | 4 / 0.03 / 52.1 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).
- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:gossamer_puff"></a>
### starhaven:gossamer_puff

**Gossamer Puff** · flora · Zephyria · batch `t12_elysian_flora` (Aurora and Zephyria: trees and plants) · priority **medium** · landscape share **common**

- **What it is:** Gossamer Puff: white seed puff.
- **Where the player meets it:** Meadows.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `zephyr_turf`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** White fluffy seed head.

Files (deliver as `gossamer_puff/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `gossamer_puff.png` | cross | 16x16 | cutout | single | — | 6 / 0.25 / 37.0 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


## Batch `t13_elysian_sea_crops`: Pelagia plants, reefs and the Elysian crops

Spiral palms, beach shrubs, reef corals and anemones, kelp, and the four Elysian crops (each four growth stages; several stages share a texture today, see the files).

<a id="starhaven:spiralpalm"></a>
### starhaven:spiralpalm

**Spiralpalm** · flora · Pelagia · batch `t13_elysian_sea_crops` (Pelagia plants, reefs and the Elysian crops) · priority **medium** · landscape share **common**

- **What it is:** Spiralpalm: ringed trunk of a spiral palm.
- **Where the player meets it:** Pelagia's islands.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `spiralpalm_fronds`.
- **Shape:** pillar/log: end texture on top and bottom, side texture around; pillar/log lying on its side (axis x/z). Placed along an axis (x/y/z) like a log: the side texture turns with it.
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `spiralpalm_top.png` is the same drawing as `glowwood_top.png` (r 0.96), `lumicap_stem_top.png` (r 0.92), `sporewood_top.png` (r 0.95).
- **Direction:** Ringed tan trunk with a spiral twist.

Files (deliver as `spiralpalm/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `spiralpalm_side.png` | sides, sides (log on its side) | 16x16 | opaque | seamless | — | 4 / 0.02 / 24.6 / 1.51, 1.51 |
| `spiralpalm_top.png` | up, down, ends (log on its side) | 16x16 | opaque | seamless | — | 6 / 0.06 / 46.7 / 0.0, 0.0 |


<a id="starhaven:spiralpalm_fronds"></a>
### starhaven:spiralpalm_fronds

**Spiralpalm Fronds** · flora · Pelagia · batch `t13_elysian_sea_crops` (Pelagia plants, reefs and the Elysian crops) · priority **medium** · landscape share **common**

- **What it is:** Spiralpalm Fronds.
- **Where the player meets it:** Palm crowns.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `spiralpalm`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Long green fronds, cut-out.

Files (deliver as `spiralpalm_fronds/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `spiralpalm_fronds.png` | all | 16x16 | cutout | single | — | 4 / 0.33 / 41.5 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:spiralpalm_sprout"></a>
### starhaven:spiralpalm_sprout

**Spiral Palm Sprout** · flora · Pelagia · batch `t13_elysian_sea_crops` (Pelagia plants, reefs and the Elysian crops) · priority **medium** · landscape share **rare**

- **What it is:** Spiral Palm Sprout.
- **Where the player meets it:** Planted by players.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Must read well next to:** `pelagia_sand`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `spiralpalm_sprout.png` is speckled (37 % isolated texels: reads as noise).
- **Direction:** Young palm.

Files (deliver as `spiralpalm_sprout/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `spiralpalm_sprout.png` | cross | 16x16 | cutout | single | — | 7 / 0.37 / 59.9 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:sunfrond"></a>
### starhaven:sunfrond

**Sunfrond** · flora · Pelagia · batch `t13_elysian_sea_crops` (Pelagia plants, reefs and the Elysian crops) · priority **medium** · landscape share **common**

- **What it is:** Sunfrond: golden beach shrub.
- **Where the player meets it:** Beaches.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `pelagia_sand`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Golden shrub.

Files (deliver as `sunfrond/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `sunfrond.png` | cross | 16x16 | cutout | single | — | 4 / 0.2 / 62.1 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:sunreef_coral"></a>
### starhaven:sunreef_coral

**Sunreef Coral** · flora · Pelagia · batch `t13_elysian_sea_crops` (Pelagia plants, reefs and the Elysian crops) · priority **medium** · landscape share **common**

- **What it is:** Sunreef Coral: orange-gold branching coral (full block).
- **Where the player meets it:** Sunlit reefs.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `coralstone`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Branching gold coral.

Files (deliver as `sunreef_coral/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `sunreef_coral.png` | all | 16x16 | opaque | seamless | — | 5 / 0.27 / 40.3 / 0.21, 0.23 |


<a id="starhaven:tidebloom"></a>
### starhaven:tidebloom

**Tidebloom** · flora · Pelagia · batch `t13_elysian_sea_crops` (Pelagia plants, reefs and the Elysian crops) · priority **medium** · landscape share **accent**

- **What it is:** Tidebloom: glowing reef anemone that stings.
- **Where the player meets it:** Reefs.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `coralstone`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light).
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Magenta anemone with glowing tips.

Files (deliver as `tidebloom/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `tidebloom.png` | cross | 16x16 | cutout | single | — | 4 / 0.08 / 44.8 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).
- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:brightkelp"></a>
### starhaven:brightkelp

**Brightkelp** · flora · Pelagia · batch `t13_elysian_sea_crops` (Pelagia plants, reefs and the Elysian crops) · priority **medium** · landscape share **common**

- **What it is:** Brightkelp: sunlit reef plant.
- **Where the player meets it:** Reefs.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `pelagia_sand`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `brightkelp.png` is speckled (64 % isolated texels: reads as noise).
- **Direction:** Bright green kelp.

Files (deliver as `brightkelp/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `brightkelp.png` | cross | 16x16 | cutout | single | — | 4 / 0.64 / 43.2 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:gossamer_crop"></a>
### starhaven:gossamer_crop

**Gossamer** · flora · Zephyria · batch `t13_elysian_sea_crops` (Pelagia plants, reefs and the Elysian crops) · priority **medium** · landscape share **interior**

- **What it is:** Gossamer: fibre crop (4 stage files).
- **Where the player meets it:** Farms on zephyr turf, trays.
- **How much of the view it fills:** interior: indoor or player-built surfaces (habitats, the Odyssey, farms and trays): clean and readable, consistent with the machines beside them.
- **Must read well next to:** `zephyr_turf`.
- **Shape:** crop sprite (four quads in a # shape). No facing: one model for every placement.
- **Today:** Stages 0 and 1 are the same generic sprout files as sweetglow and vitalis (identical PNGs): the crops cannot be told apart until stage 2.
- **Direction:** Four stages of its own from the first sprout (feathery grey-green leaves), ending in white seed puffs.

Files (deliver as `gossamer_crop/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `gossamer_crop_stage0.png` | crop | 16x16 | cutout | single | — | 2 / 0.17 / 12.4 / — |
| `gossamer_crop_stage1.png` | crop | 16x16 | cutout | single | — | 2 / 0.18 / 12.8 / — |
| `gossamer_crop_stage2.png` | crop | 16x16 | cutout | single | — | 4 / 0.23 / 34.1 / — |
| `gossamer_crop_stage3.png` | crop | 16x16 | cutout | single | — | 5 / 0.11 / 75.2 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:seagrape_crop"></a>
### starhaven:seagrape_crop

**Seagrape** · flora · Pelagia · batch `t13_elysian_sea_crops` (Pelagia plants, reefs and the Elysian crops) · priority **medium** · landscape share **interior**

- **What it is:** Seagrape: crop (4 stage files).
- **Where the player meets it:** Farms and trays.
- **How much of the view it fills:** interior: indoor or player-built surfaces (habitats, the Odyssey, farms and trays): clean and readable, consistent with the machines beside them.
- **Must read well next to:** `pelagia_soil`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** Thin sprite: a single stem with a few leaves at every stage; reads weakly on a farm. Measured: `seagrape_crop_stage0.png` is speckled (40 % isolated texels: reads as noise); `seagrape_crop_stage2.png` is speckled (48 % isolated texels: reads as noise); `seagrape_crop_stage3.png` is speckled (62 % isolated texels: reads as noise).
- **Direction:** Four stages with a fuller vine, ending in clusters of sea-green grapes.

Files (deliver as `seagrape_crop/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `seagrape_crop_stage0.png` | cross | 16x16 | cutout | single | — | 3 / 0.4 / 24.5 / — |
| `seagrape_crop_stage1.png` | cross | 16x16 | cutout | single | — | 3 / 0.31 / 23.1 / — |
| `seagrape_crop_stage2.png` | cross | 16x16 | cutout | single | — | 4 / 0.48 / 21.9 / — |
| `seagrape_crop_stage3.png` | cross | 16x16 | cutout | single | — | 6 / 0.62 / 29.6 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:sweetglow_crop"></a>
### starhaven:sweetglow_crop

**Sweetglow** · flora · Aurora · batch `t13_elysian_sea_crops` (Pelagia plants, reefs and the Elysian crops) · priority **medium** · landscape share **interior**

- **What it is:** Sweetglow: glowing fruit crop (4 stage files).
- **Where the player meets it:** Farms and trays.
- **How much of the view it fills:** interior: indoor or player-built surfaces (habitats, the Odyssey, farms and trays): clean and readable, consistent with the machines beside them.
- **Must read well next to:** `aurora_turf`.
- **Shape:** crop sprite (four quads in a # shape). No facing: one model for every placement.
- **Today:** Stages 0 and 1 are the same generic sprout files as gossamer and vitalis (identical PNGs). Measured: `sweetglow_crop_stage3.png` is speckled (38 % isolated texels: reads as noise).
- **Direction:** Four stages of its own, ending in softly glowing amber fruit.

Files (deliver as `sweetglow_crop/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `sweetglow_crop_stage0.png` | crop | 16x16 | cutout | single | — | 2 / 0.17 / 12.4 / — |
| `sweetglow_crop_stage1.png` | crop | 16x16 | cutout | single | — | 2 / 0.18 / 12.8 / — |
| `sweetglow_crop_stage2.png` | crop | 16x16 | cutout | single | — | 4 / 0.23 / 19.4 / — |
| `sweetglow_crop_stage3.png` | crop | 16x16 | cutout | single | — | 5 / 0.38 / 54.2 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:vitalis_crop"></a>
### starhaven:vitalis_crop

**Vitalis** · flora · Aurora · batch `t13_elysian_sea_crops` (Pelagia plants, reefs and the Elysian crops) · priority **medium** · landscape share **interior**

- **What it is:** Vitalis: medicinal crop (4 stage files).
- **Where the player meets it:** Farms and trays.
- **How much of the view it fills:** interior: indoor or player-built surfaces (habitats, the Odyssey, farms and trays): clean and readable, consistent with the machines beside them.
- **Must read well next to:** `aurora_turf`.
- **Shape:** crop sprite (four quads in a # shape). No facing: one model for every placement.
- **Today:** Stages 0 and 1 are the same generic sprout files as gossamer and sweetglow (identical PNGs). Measured: `vitalis_crop_stage3.png` is speckled (36 % isolated texels: reads as noise).
- **Direction:** Four stages of its own, ending in a red medicinal herb flower.

Files (deliver as `vitalis_crop/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `vitalis_crop_stage0.png` | crop | 16x16 | cutout | single | — | 2 / 0.17 / 12.4 / — |
| `vitalis_crop_stage1.png` | crop | 16x16 | cutout | single | — | 2 / 0.18 / 12.8 / — |
| `vitalis_crop_stage2.png` | crop | 16x16 | cutout | single | — | 4 / 0.23 / 18.7 / — |
| `vitalis_crop_stage3.png` | crop | 16x16 | cutout | single | — | 6 / 0.36 / 33.5 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


## Batch `t14_obsidian`: Obsidian worlds: Ferrus, Tempest, Infernum

Iron, storm and fire. Ground, minerals, plants and the ferrite cladding of the system. Today Ferrus rust sand is a diagonal stripe that tiles into a pattern, spire rock is vertical stripes, fulgurite a repeated lightning sign.

<a id="starhaven:ferrus_rock"></a>
### starhaven:ferrus_rock

**Ferrus Rock** · terrain · Ferrus · batch `t14_obsidian` (Obsidian worlds: Ferrus, Tempest, Infernum) · priority **high** · landscape share **dominant**

- **What it is:** Ferrus Rock: dark iron-rich bedrock.
- **Where the player meets it:** Everywhere on Ferrus; host of its ores.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `rust_sand`, `ironstone`, `magnetite`, `ferrus_iron_ore`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Cobble cells.
- **Direction:** Dark iron-brown rock with rust stains and rare glints.

Files (deliver as `ferrus_rock/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ferrus_rock.png` | all | 16x16 | opaque | seamless | — | 6 / 0.06 / 24.5 / 0.76, 1.62 |


<a id="starhaven:rust_sand"></a>
### starhaven:rust_sand

**Rust Sand** · terrain · Ferrus · batch `t14_obsidian` (Obsidian worlds: Ferrus, Tempest, Infernum) · priority **high** · landscape share **dominant**

- **What it is:** Rust Sand: iron-red dune sand.
- **Where the player meets it:** Rust dunes.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `ferrus_rock`, `rustcap`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Diagonal stripes that tile into a pattern. Measured: `rust_sand.png` is speckled (38 % isolated texels: reads as noise).
- **Direction:** Fine rust sand with soft ripples.

Files (deliver as `rust_sand/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `rust_sand.png` | all | 16x16 | opaque | seamless | — | 5 / 0.38 / 24.3 / 1.1, 1.1 |


<a id="starhaven:ironstone"></a>
### starhaven:ironstone

**Ironstone** · terrain · Ferrus · batch `t14_obsidian` (Obsidian worlds: Ferrus, Tempest, Infernum) · priority **medium** · landscape share **common**

- **What it is:** Ironstone: banded metallic rock.
- **Where the player meets it:** Iron mountains.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `ferrus_rock`, `magnetite`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Horizontal bars.
- **Direction:** Banded grey/red iron formation with metallic glints.

Files (deliver as `ironstone/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ironstone.png` | all | 16x16 | opaque | seamless | — | 5 / 0.02 / 29.5 / 0.0, 1.49 |


<a id="starhaven:magnetite"></a>
### starhaven:magnetite

**Magnetite** · terrain · Ferrus · batch `t14_obsidian` (Obsidian worlds: Ferrus, Tempest, Infernum) · priority **medium** · landscape share **accent**

- **What it is:** Magnetite (top and side).
- **Where the player meets it:** Formations on Ferrus.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `ironstone`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Today:** Purple grid.
- **Direction:** Blue-black octahedral crystals, metallic.

Files (deliver as `magnetite/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `magnetite_side.png` | sides | 16x16 | opaque | seamless_x | — | 5 / 0.02 / 18.8 / 0.77, 0.0 |
| `magnetite_top.png` | up, down | 16x16 | opaque | seamless | — | 5 / 0.03 / 34.6 / 0.77, 0.88 |


<a id="starhaven:ferrus_lode"></a>
### starhaven:ferrus_lode

**Ferrus Lode** · terrain · Ferrus · batch `t14_obsidian` (Obsidian worlds: Ferrus, Tempest, Infernum) · priority **medium** · landscape share **rare**

- **What it is:** Ferrus Lode: a rich iron seam for the Deep Drill.
- **Where the player meets it:** Plains of Ferrus.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Must read well next to:** `ferrus_rock`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `ferrus_lode.png` is speckled (44 % isolated texels: reads as noise).
- **Direction:** Dense metallic ore seam, unmistakably richer than ores.

Files (deliver as `ferrus_lode/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ferrus_lode.png` | all | 16x16 | opaque | seamless | — | 13 / 0.44 / 66.0 / 0.93, 1.2 |


<a id="starhaven:metal_lichen"></a>
### starhaven:metal_lichen

**Metal Lichen** · flora · Ferrus · batch `t14_obsidian` (Obsidian worlds: Ferrus, Tempest, Infernum) · priority **medium** · landscape share **common**

- **What it is:** Metal Lichen: crust that feeds on metal (carpet).
- **Where the player meets it:** Rock surfaces.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `ferrus_rock`.
- **Shape:** carpet (a 1 px slab on the ground). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Patchy grey-green metallic lichen.

Files (deliver as `metal_lichen/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `metal_lichen.png` | carpet (1 px slab) | 16x16 | opaque | seamless | — | 5 / 0.25 / 36.0 / 0.65, 0.74 |


<a id="starhaven:rustcap"></a>
### starhaven:rustcap

**Rustcap** · flora · Ferrus · batch `t14_obsidian` (Obsidian worlds: Ferrus, Tempest, Infernum) · priority **medium** · landscape share **common**

- **What it is:** Rustcap: rust-coloured fungus.
- **Where the player meets it:** Plains.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `rust_sand`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Rust mushrooms.

Files (deliver as `rustcap/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `rustcap.png` | cross | 16x16 | cutout | single | — | 7 / 0.11 / 38.3 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:wireweed"></a>
### starhaven:wireweed

**Wireweed** · flora · Ferrus · batch `t14_obsidian` (Obsidian worlds: Ferrus, Tempest, Infernum) · priority **medium** · landscape share **common**

- **What it is:** Wireweed: wiry iron-stemmed plant.
- **Where the player meets it:** Plains.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `ferrus_rock`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Wiry grey stems.

Files (deliver as `wireweed/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `wireweed.png` | cross | 16x16 | cutout | single | — | 4 / 0.28 / 28.5 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:tempest_turf"></a>
### starhaven:tempest_turf

**Tempest Turf** · terrain · Tempest · batch `t14_obsidian` (Obsidian worlds: Ferrus, Tempest, Infernum) · priority **high** · landscape share **dominant**

- **What it is:** Tempest Turf: storm-grass turf (top and side).
- **Where the player meets it:** Storm plains.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `tempest_stone`, `storm_grass`, `spire_rock`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Today:** Diagonal dashes.
- **Direction:** Wind-combed blue-green grass lying one way.

Files (deliver as `tempest_turf/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `tempest_turf_side.png` | sides | 16x16 | opaque | seamless_x | — | 9 / 0.14 / 24.3 / 0.0, 2.09 |
| `tempest_turf_top.png` | up | 16x16 | opaque | seamless | — | 5 / 0.33 / 24.9 / 0.87, 1.18 |


<a id="starhaven:tempest_stone"></a>
### starhaven:tempest_stone

**Tempest Stone** · terrain · Tempest · batch `t14_obsidian` (Obsidian worlds: Ferrus, Tempest, Infernum) · priority **medium** · landscape share **dominant**

- **What it is:** Tempest Stone: grey bedrock.
- **Where the player meets it:** Everywhere under the turf.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `tempest_turf`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Brick-like. Measured: `tempest_stone.png` shows a horizontal seam when tiled (2.67 x the inner step).
- **Direction:** Wet slate grey stone with fractures.

Files (deliver as `tempest_stone/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `tempest_stone.png` | all | 16x16 | opaque | seamless | — | 5 / 0.02 / 24.3 / 0.64, 2.67 |

- Also drawn by `tempest_turf` (stairs, slabs, walls, variants): the texture must also work cut into those shapes.


<a id="starhaven:spire_rock"></a>
### starhaven:spire_rock

**Spire Rock** · terrain · Tempest · batch `t14_obsidian` (Obsidian worlds: Ferrus, Tempest, Infernum) · priority **medium** · landscape share **accent**

- **What it is:** Spire Rock: copper-veined conductive rock (top and side).
- **Where the player meets it:** Spires on the plains.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `tempest_stone`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Today:** Vertical stripes.
- **Direction:** Dark rock with branching copper veins.

Files (deliver as `spire_rock/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `spire_rock_side.png` | sides | 16x16 | opaque | seamless_x | — | 9 / 0.12 / 38.4 / 1.94, 1.14 |
| `spire_rock_top.png` | up, down | 16x16 | opaque | seamless | — | 6 / 0.04 / 28.2 / 0.0, 0.0 |


<a id="starhaven:fulgurite"></a>
### starhaven:fulgurite

**Fulgurite** · terrain · Tempest · batch `t14_obsidian` (Obsidian worlds: Ferrus, Tempest, Infernum) · priority **medium** · landscape share **rare**

- **What it is:** Fulgurite: lightning-fused glass (translucent).
- **Where the player meets it:** Where lightning struck turf.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Must read well next to:** `tempest_turf`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Repeated lightning sign.
- **Direction:** Fused sandy glass with a branching white core.

Files (deliver as `fulgurite/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `fulgurite.png` | all | 16x16 | translucent | seamless | — | 6 / 0.14 / 23.0 / 0.0, 0.17 |

- Translucent: semi-transparent texels allowed; keep the overall opacity close to today so what is behind stays readable.


<a id="starhaven:storm_grass"></a>
### starhaven:storm_grass

**Storm Grass** · flora · Tempest · batch `t14_obsidian` (Obsidian worlds: Ferrus, Tempest, Infernum) · priority **medium** · landscape share **common**

- **What it is:** Storm Grass.
- **Where the player meets it:** Plains.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `tempest_turf`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Blue grass bent by wind.

Files (deliver as `storm_grass/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `storm_grass.png` | cross | 16x16 | cutout | single | — | 4 / 0.28 / 34.1 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:ion_reed"></a>
### starhaven:ion_reed

**Ion Reed** · flora · Tempest · batch `t14_obsidian` (Obsidian worlds: Ferrus, Tempest, Infernum) · priority **medium** · landscape share **common**

- **What it is:** Ion Reed: violet reed.
- **Where the player meets it:** Valleys.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `tempest_turf`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Violet reed.

Files (deliver as `ion_reed/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ion_reed.png` | cross | 16x16 | cutout | single | — | 4 / 0.21 / 36.4 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:static_bloom"></a>
### starhaven:static_bloom

**Static Bloom** · flora · Tempest · batch `t14_obsidian` (Obsidian worlds: Ferrus, Tempest, Infernum) · priority **medium** · landscape share **accent**

- **What it is:** Static Bloom: glows and sparks in storms.
- **Where the player meets it:** Plains.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `tempest_turf`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (in storms).
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Pale blue flower with spark-like petals.

Files (deliver as `static_bloom/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `static_bloom.png` | cross | 16x16 | cutout | single | — | 5 / 0.32 / 74.7 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).
- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:infernum_basalt"></a>
### starhaven:infernum_basalt

**Infernum Basalt** · terrain · Infernum · batch `t14_obsidian` (Obsidian worlds: Ferrus, Tempest, Infernum) · priority **high** · landscape share **dominant**

- **What it is:** Infernum Basalt (top and side).
- **Where the player meets it:** Everywhere; host of ores.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `pyroclast`, `magma_fissure`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Black basalt; side columnar, top rough.

Files (deliver as `infernum_basalt/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `infernum_basalt_side.png` | sides | 16x16 | opaque | seamless_x | — | 5 / 0.05 / 16.6 / 0.9, 0.44 |
| `infernum_basalt_top.png` | up, down | 16x16 | opaque | seamless | — | 4 / 0.07 / 14.1 / 1.44, 1.75 |


<a id="starhaven:pyroclast"></a>
### starhaven:pyroclast

**Pyroclast** · terrain · Infernum · batch `t14_obsidian` (Obsidian worlds: Ferrus, Tempest, Infernum) · priority **medium** · landscape share **dominant**

- **What it is:** Pyroclast: loose volcanic gravel.
- **Where the player meets it:** Ash basins.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `infernum_basalt`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Brown-black gravel.

Files (deliver as `pyroclast/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `pyroclast.png` | all | 16x16 | opaque | seamless | — | 6 / 0.27 / 21.7 / 1.11, 0.79 |


<a id="starhaven:magma_fissure"></a>
### starhaven:magma_fissure

**Magma Fissure** · terrain · Infernum · batch `t14_obsidian` (Obsidian worlds: Ferrus, Tempest, Infernum) · priority **medium** · landscape share **accent**

- **What it is:** Magma Fissure: glowing magma crack.
- **Where the player meets it:** Fissure fields.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `infernum_basalt`, `pyre_cap`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light).
- **Today:** Orange with dark blobs in a grid.
- **Direction:** Cracked dark crust over bright orange magma.

Files (deliver as `magma_fissure/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `magma_fissure.png` | all | 16x16 | opaque | seamless | — | 6 / 0.3 / 64.2 / 1.09, 0.57 |

- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:pyre_cap"></a>
### starhaven:pyre_cap

**Pyre Cap** · flora · Infernum · batch `t14_obsidian` (Obsidian worlds: Ferrus, Tempest, Infernum) · priority **medium** · landscape share **accent**

- **What it is:** Pyre Cap: glows like coal.
- **Where the player meets it:** Beside fissures.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `magma_fissure`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light).
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Ember-red cap.

Files (deliver as `pyre_cap/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `pyre_cap.png` | cross | 16x16 | cutout | single | — | 6 / 0.21 / 69.5 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).
- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:glass_thorn"></a>
### starhaven:glass_thorn

**Glass Thorn** · flora · Infernum · batch `t14_obsidian` (Obsidian worlds: Ferrus, Tempest, Infernum) · priority **medium** · landscape share **common**

- **What it is:** Glass Thorn: volcanic glass spines.
- **Where the player meets it:** Basalt plains.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `infernum_basalt`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Black glass spikes.

Files (deliver as `glass_thorn/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `glass_thorn.png` | cross | 16x16 | cutout | single | — | 4 / 0.16 / 32.0 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:thermal_bloom"></a>
### starhaven:thermal_bloom

**Thermal Bloom** · flora · Infernum · batch `t14_obsidian` (Obsidian worlds: Ferrus, Tempest, Infernum) · priority **medium** · landscape share **common**

- **What it is:** Thermal Bloom: pale flower opening in heat.
- **Where the player meets it:** Fissures.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `infernum_basalt`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `thermal_bloom.png` is speckled (35 % isolated texels: reads as noise).
- **Direction:** Pale flower.

Files (deliver as `thermal_bloom/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `thermal_bloom.png` | cross | 16x16 | cutout | single | — | 6 / 0.35 / 74.0 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:ferrite_plating"></a>
### starhaven:ferrite_plating

**Ferrite Plating** · building blocks · Ferrus · batch `t14_obsidian` (Obsidian worlds: Ferrus, Tempest, Infernum) · priority **medium** · landscape share **common**

- **What it is:** Ferrite Plating: blast-resistant cladding.
- **Where the player meets it:** Player builds (Stage 6).
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `ironstone`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Dark metallic plates with rivets.

Files (deliver as `ferrite_plating/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ferrite_plating.png` | all | 16x16 | opaque | framed | — | 7 / 0.11 / 30.5 / 3.12, 6.78 |


## Batch `t15_nyx`: Nyx worlds: Noctis, Glacius, Umbra

Dusk, ice and darkness. On Noctis the glowing plants and giant lumicaps are the light: they must glow against deep violet ground. Today Noctis moss is a starfield of dots and the giant fungus is plain.

<a id="starhaven:noctis_moss"></a>
### starhaven:noctis_moss

**Noctis Moss** · terrain · Noctis · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **high** · landscape share **dominant**

- **What it is:** Noctis Moss: dark moss of the forest floor (top and side).
- **Where the player meets it:** Noctis' forests.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `noctis_soil`, `noctis_stone`, `veilgrass`, `gloomwood_log`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Today:** A starfield of cyan dots.
- **Direction:** Deep violet moss, soft clumps, very few faint glints.

Files (deliver as `noctis_moss/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `noctis_moss_side.png` | sides | 16x16 | opaque | seamless_x | — | 8 / 0.24 / 22.9 / 0.5, 2.09 |
| `noctis_moss_top.png` | up | 16x16 | opaque | seamless | — | 6 / 0.12 / 42.5 / 0.56, 0.4 |


<a id="starhaven:noctis_soil"></a>
### starhaven:noctis_soil

**Noctis Soil** · terrain · Noctis · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **medium** · landscape share **common**

- **What it is:** Noctis Soil.
- **Where the player meets it:** Under the moss.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `noctis_moss`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Black-plum soil.

Files (deliver as `noctis_soil/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `noctis_soil.png` | all | 16x16 | opaque | seamless | — | 5 / 0.2 / 8.6 / 0.8, 0.8 |

- Also drawn by `noctis_moss` (stairs, slabs, walls, variants): the texture must also work cut into those shapes.


<a id="starhaven:noctis_stone"></a>
### starhaven:noctis_stone

**Noctis Stone** · terrain · Noctis · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **medium** · landscape share **dominant**

- **What it is:** Noctis Stone.
- **Where the player meets it:** Bedrock; host of coal and lapis.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `noctis_moss`, `glimmershroom`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Cobble cells.
- **Direction:** Indigo-grey stone.

Files (deliver as `noctis_stone/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `noctis_stone.png` | all | 16x16 | opaque | seamless | — | 5 / 0.02 / 21.1 / 0.36, 0.3 |


<a id="starhaven:gloomwood_log"></a>
### starhaven:gloomwood_log

**Gloomwood Log** · flora · Noctis · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **medium** · landscape share **common**

- **What it is:** Gloomwood Log (side and end).
- **Where the player meets it:** Gloomwood forests.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `gloomwood_canopy`.
- **Shape:** pillar/log: end texture on top and bottom, side texture around; pillar/log lying on its side (axis x/z). Placed along an axis (x/y/z) like a log: the side texture turns with it.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Dark violet bark.

Files (deliver as `gloomwood_log/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `gloomwood_log.png` | sides, sides (log on its side) | 16x16 | opaque | seamless | — | 7 / 0.09 / 23.7 / 1.31, 0.33 |
| `gloomwood_log_top.png` | up, down, ends (log on its side) | 16x16 | opaque | seamless | — | 6 / 0.06 / 33.6 / 0.0, 0.0 |


<a id="starhaven:gloomwood_canopy"></a>
### starhaven:gloomwood_canopy

**Gloomwood Canopy** · flora · Noctis · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **medium** · landscape share **common**

- **What it is:** Gloomwood Canopy: crown with glowing seed pods.
- **Where the player meets it:** Forests.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `gloomwood_log`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light 4).
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Dark leaves with a few glowing pods.

Files (deliver as `gloomwood_canopy/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `gloomwood_canopy.png` | all | 16x16 | opaque | seamless | — | 7 / 0.24 / 41.0 / 0.48, 1.12 |

- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:gloomwood_planks"></a>
### starhaven:gloomwood_planks

**Gloomwood Planks** · building blocks · Noctis · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **medium** · landscape share **common**

- **What it is:** Gloomwood Planks.
- **Where the player meets it:** Player builds.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `gloomwood_log`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Deep violet planks.

Files (deliver as `gloomwood_planks/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `gloomwood_planks.png` | all | 16x16 | opaque | framed | — | 5 / 0.03 / 18.0 / 0.29, 3.42 |


<a id="starhaven:gloomwood_sapling"></a>
### starhaven:gloomwood_sapling

**Gloomwood Sapling** · flora · Noctis · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **medium** · landscape share **rare**

- **What it is:** Gloomwood Sapling.
- **Where the player meets it:** Planted by players.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Must read well next to:** `noctis_moss`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Young gloomwood.

Files (deliver as `gloomwood_sapling/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `gloomwood_sapling.png` | cross | 16x16 | cutout | single | — | 7 / 0.2 / 40.2 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:lumicap"></a>
### starhaven:lumicap

**Lumicap** · flora · Noctis · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **medium** · landscape share **common**

- **What it is:** Lumicap: glowing cap of a giant fungus (top, side, underside).
- **Where the player meets it:** Fungal reaches.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `lumicap_stem`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light 12).
- **Today:** Plain.
- **Direction:** Pale teal glowing cap with spots; gills underneath.

Files (deliver as `lumicap/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `lumicap_bottom.png` | down | 16x16 | opaque | seamless | — | 4 / 0.25 / 78.1 / 0.0, 0.22 |
| `lumicap_side.png` | sides | 16x16 | opaque | seamless_x | — | 6 / 0.07 / 49.1 / 0.0, 2.25 |
| `lumicap_top.png` | up | 16x16 | opaque | seamless | — | 6 / 0.26 / 41.8 / 0.76, 0.57 |

- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:lumicap_stem"></a>
### starhaven:lumicap_stem

**Lumicap Stem** · flora · Noctis · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **medium** · landscape share **common**

- **What it is:** Lumicap Stem (side and end).
- **Where the player meets it:** Fungal reaches.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `lumicap`.
- **Shape:** pillar/log: end texture on top and bottom, side texture around; pillar/log lying on its side (axis x/z). Placed along an axis (x/y/z) like a log: the side texture turns with it.
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `lumicap_stem_top.png` is the same drawing as `cloudwood_top.png` (r 0.97), `spiralpalm_top.png` (r 0.92), `sporewood_top.png` (r 0.99).
- **Direction:** Pale fibrous stem.

Files (deliver as `lumicap_stem/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `lumicap_stem.png` | sides, sides (log on its side) | 16x16 | opaque | seamless | — | 5 / 0.02 / 40.6 / 0.0, 0.71 |
| `lumicap_stem_top.png` | up, down, ends (log on its side) | 16x16 | opaque | seamless | — | 5 / 0.06 / 51.1 / 0.0, 0.0 |


<a id="starhaven:lumicap_lantern"></a>
### starhaven:lumicap_lantern

**Lumicap Lantern** · building blocks · Noctis · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **medium** · landscape share **accent**

- **What it is:** Lumicap Lantern: living light block.
- **Where the player meets it:** Player builds.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `gloomwood_planks`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light 15).
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Glowing gel in a frame.

Files (deliver as `lumicap_lantern/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `lumicap_lantern.png` | all | 16x16 | opaque | framed | — | 7 / 0.04 / 69.4 / 0.0, 0.0 |

- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:lumicap_spore"></a>
### starhaven:lumicap_spore

**Lumicap Spore** · flora · Noctis · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **medium** · landscape share **rare**

- **What it is:** Lumicap Spore.
- **Where the player meets it:** Planted by players.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Must read well next to:** `noctis_moss`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** A small glowing spore.

Files (deliver as `lumicap_spore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `lumicap_spore.png` | cross | 16x16 | cutout | single | — | 7 / 0.17 / 90.3 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:glimmershroom"></a>
### starhaven:glimmershroom

**Glimmershroom** · flora · Noctis · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **medium** · landscape share **common**

- **What it is:** Glimmershroom: small glowing mushroom.
- **Where the player meets it:** Forests and caves.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `noctis_stone`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light 9).
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Cyan glowing mushrooms.

Files (deliver as `glimmershroom/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `glimmershroom.png` | cross | 16x16 | cutout | single | — | 4 / 0.0 / 36.9 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).
- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:lantern_pod"></a>
### starhaven:lantern_pod

**Lantern Pod** · flora · Noctis · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **medium** · landscape share **accent**

- **What it is:** Lantern Pod: glowing seed pod hanging under blocks.
- **Where the player meets it:** Under branches.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `gloomwood_log`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light 13).
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Hanging bright pod.

Files (deliver as `lantern_pod/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `lantern_pod.png` | cross | 16x16 | cutout | single | — | 5 / 0.11 / 57.7 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).
- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:duskfern"></a>
### starhaven:duskfern

**Duskfern** · flora · Noctis · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **medium** · landscape share **common**

- **What it is:** Duskfern.
- **Where the player meets it:** Forest floor.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `noctis_moss`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light 7).
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Glowing cyan fern.

Files (deliver as `duskfern/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `duskfern.png` | cross | 16x16 | cutout | single | — | 5 / 0.12 / 59.5 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).
- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:shadebloom"></a>
### starhaven:shadebloom

**Shadebloom** · flora · Noctis · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **medium** · landscape share **common**

- **What it is:** Shadebloom.
- **Where the player meets it:** Forest floor.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `noctis_moss`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light 5).
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `shadebloom.png` is speckled (69 % isolated texels: reads as noise).
- **Direction:** Dark flower with magenta glow.

Files (deliver as `shadebloom/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `shadebloom.png` | cross | 16x16 | cutout | single | — | 6 / 0.69 / 77.4 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).
- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:starwort"></a>
### starhaven:starwort

**Starwort** · flora · Noctis · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **medium** · landscape share **common**

- **What it is:** Starwort: glowing water plant.
- **Where the player meets it:** Lake beds.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `noctis_soil`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light 11).
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Star-shaped glowing leaves.

Files (deliver as `starwort/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `starwort.png` | cross | 16x16 | cutout | single | — | 4 / 0.05 / 40.4 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).
- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:veilgrass"></a>
### starhaven:veilgrass

**Veilgrass** · flora · Noctis · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **medium** · landscape share **common**

- **What it is:** Veilgrass.
- **Where the player meets it:** Forests.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `noctis_moss`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Tall dark grass.

Files (deliver as `veilgrass/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `veilgrass.png` | cross | 16x16 | cutout | single | — | 3 / 0.13 / 14.9 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:voidbloom"></a>
### starhaven:voidbloom

**Voidbloom** · flora · Noctis · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **medium** · landscape share **common**

- **What it is:** Voidbloom.
- **Where the player meets it:** Valleys.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `noctis_moss`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light 6).
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Violet flower with motes.

Files (deliver as `voidbloom/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `voidbloom.png` | cross | 16x16 | cutout | single | — | 5 / 0.21 / 64.4 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).
- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:glacius_rock"></a>
### starhaven:glacius_rock

**Glacius Rock** · terrain · Glacius · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **high** · landscape share **dominant**

- **What it is:** Glacius Rock.
- **Where the player meets it:** Bedrock; host of iron and emerald.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `rime_snow`, `glacial_ice`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Brick-like. Measured: `glacius_rock.png` shows a horizontal seam when tiled (3.07 x the inner step).
- **Direction:** Cold grey rock with frost in cracks.

Files (deliver as `glacius_rock/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `glacius_rock.png` | all | 16x16 | opaque | seamless | — | 5 / 0.05 / 32.0 / 0.27, 3.07 |


<a id="starhaven:rime_snow"></a>
### starhaven:rime_snow

**Rime Snow** · terrain · Glacius · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **medium** · landscape share **dominant**

- **What it is:** Rime Snow.
- **Where the player meets it:** Surface.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `glacius_rock`, `frostbloom`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Lilac-white snow.

Files (deliver as `rime_snow/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `rime_snow.png` | all | 16x16 | opaque | seamless | — | 4 / 0.02 / 18.7 / 1.21, 0.0 |


<a id="starhaven:glacial_ice"></a>
### starhaven:glacial_ice

**Glacial Ice** · terrain · Glacius · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **medium** · landscape share **common**

- **What it is:** Glacial Ice.
- **Where the player meets it:** Peaks and plains.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `deep_ice`, `rime_snow`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Diagonal stripes.
- **Direction:** Blue ice with cracks.

Files (deliver as `glacial_ice/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `glacial_ice.png` | all | 16x16 | opaque | seamless | — | 4 / 0.04 / 28.6 / 0.84, 0.84 |


<a id="starhaven:deep_ice"></a>
### starhaven:deep_ice

**Deep Ice** · terrain · Glacius · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **medium** · landscape share **common**

- **What it is:** Deep Ice: ancient blue ice.
- **Where the player meets it:** Under glacial ice.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `glacial_ice`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Dark blue dense ice with bubbles.

Files (deliver as `deep_ice/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `deep_ice.png` | all | 16x16 | opaque | seamless | — | 5 / 0.07 / 31.7 / 0.0, 0.0 |


<a id="starhaven:geothermal_rock"></a>
### starhaven:geothermal_rock

**Geothermal Rock** · terrain · Glacius · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **medium** · landscape share **accent**

- **What it is:** Geothermal Rock.
- **Where the player meets it:** Geothermal vales.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `thermal_moss`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Warm brown rock with faint lava cracks.

Files (deliver as `geothermal_rock/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `geothermal_rock.png` | all | 16x16 | opaque | seamless | — | 6 / 0.07 / 32.7 / 0.48, 0.0 |


<a id="starhaven:rime_crystal"></a>
### starhaven:rime_crystal

**Rime Crystal** · terrain · Glacius · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **medium** · landscape share **rare**

- **What it is:** Rime Crystal.
- **Where the player meets it:** Crystal caverns.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Must read well next to:** `deep_ice`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light 6).
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Cyan glowing crystal cluster block.

Files (deliver as `rime_crystal/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `rime_crystal.png` | all | 16x16 | opaque | seamless | — | 6 / 0.02 / 79.6 / 1.57, 0.2 |

- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:rime_lichen"></a>
### starhaven:rime_lichen

**Rime Lichen** · flora · Glacius · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **medium** · landscape share **common**

- **What it is:** Rime Lichen (carpet).
- **Where the player meets it:** Rocks.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `glacius_rock`.
- **Shape:** carpet (a 1 px slab on the ground). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Pale frosty lichen.

Files (deliver as `rime_lichen/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `rime_lichen.png` | carpet (1 px slab) | 16x16 | cutout | single | — | 3 / 0.2 / 24.4 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:thermal_moss"></a>
### starhaven:thermal_moss

**Thermal Moss** · flora · Glacius · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **medium** · landscape share **accent**

- **What it is:** Thermal Moss (carpet).
- **Where the player meets it:** By warm vents.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `geothermal_rock`.
- **Shape:** carpet (a 1 px slab on the ground). No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light 5).
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Glowing warm moss.

Files (deliver as `thermal_moss/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `thermal_moss.png` | carpet (1 px slab) | 16x16 | cutout | single | — | 4 / 0.3 / 28.9 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).
- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:frostbloom"></a>
### starhaven:frostbloom

**Frostbloom** · flora · Glacius · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **medium** · landscape share **common**

- **What it is:** Frostbloom.
- **Where the player meets it:** On snow.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `rime_snow`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light 3).
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** White glowing flower.

Files (deliver as `frostbloom/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `frostbloom.png` | cross | 16x16 | cutout | single | — | 4 / 0.0 / 32.7 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).
- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:umbra_regolith"></a>
### starhaven:umbra_regolith

**Umbra Regolith** · terrain · Umbra · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **high** · landscape share **dominant**

- **What it is:** Umbra Regolith: dark dust.
- **Where the player meets it:** Surface of Umbra.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `umbral_thistle`, `drift_moss`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Nearly invisible dots on black.
- **Direction:** Violet-black dust with soft craters.

Files (deliver as `umbra_regolith/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `umbra_regolith.png` | all | 16x16 | opaque | seamless | — | 6 / 0.17 / 11.3 / 1.01, 0.85 |


<a id="starhaven:umbral_thistle"></a>
### starhaven:umbral_thistle

**Umbral Thistle** · flora · Umbra · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **medium** · landscape share **common**

- **What it is:** Umbral Thistle.
- **Where the player meets it:** Dust plains.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `umbra_regolith`.
- **Shape:** cross sprite (two crossed quads, cut-out plant). No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `umbral_thistle.png` is speckled (43 % isolated texels: reads as noise).
- **Direction:** Spiny grey plant.

Files (deliver as `umbral_thistle/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `umbral_thistle.png` | cross | 16x16 | cutout | single | — | 4 / 0.43 / 35.6 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).


<a id="starhaven:drift_moss"></a>
### starhaven:drift_moss

**Drift Moss** · flora · Umbra · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **medium** · landscape share **common**

- **What it is:** Drift Moss (carpet).
- **Where the player meets it:** Floating rocks.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `umbra_regolith`.
- **Shape:** carpet (a 1 px slab on the ground). No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light 2).
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Faintly glowing teal moss.

Files (deliver as `drift_moss/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `drift_moss.png` | carpet (1 px slab) | 16x16 | cutout | single | — | 3 / 0.34 / 36.2 / — |

- Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).
- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


<a id="starhaven:graviton_crystal"></a>
### starhaven:graviton_crystal

**Graviton Crystal** · terrain · Umbra · batch `t15_nyx` (Nyx worlds: Noctis, Glacius, Umbra) · priority **medium** · landscape share **rare**

- **What it is:** Graviton Crystal.
- **Where the player meets it:** Graviton vaults.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Must read well next to:** `umbra_regolith`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light 9).
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Violet crystal.

Files (deliver as `graviton_crystal/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `graviton_crystal.png` | all | 16x16 | opaque | seamless | — | 5 / 0.08 / 60.0 / 0.62, 0.37 |

- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


## Batch `t16_ores_exoplanets`: Ores of Halcyon, Elysian, Obsidian and Nyx

The second half of the ore family: the same mineral shape language as `t08_ores_sol` (use its delivered textures as the reference if you have them), on each exoplanet's new host rock.

<a id="starhaven:viridia_coal_ore"></a>
### starhaven:viridia_coal_ore

**Viridia Coal Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Coal ore on Viridia, in `viridia_stone`.
- **Where the player meets it:** Veins and scattered blocks in `viridia_stone` on Viridia (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `viridia_stone` (Viridia): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `viridia_stone`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `viridia_stone` (its new texture); the mineral follows the family shape for coal.

Files (deliver as `viridia_coal_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `viridia_coal_ore.png` | all | 16x16 | opaque | seamless | — | 17 / 0.32 / 54.1 / 0.57, 1.31 |


<a id="starhaven:viridia_emerald_ore"></a>
### starhaven:viridia_emerald_ore

**Viridia Emerald Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Emerald ore on Viridia, in `viridia_stone`.
- **Where the player meets it:** Veins and scattered blocks in `viridia_stone` on Viridia (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `viridia_stone` (Viridia): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `viridia_stone`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `viridia_stone` (its new texture); the mineral follows the family shape for emerald.

Files (deliver as `viridia_emerald_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `viridia_emerald_ore.png` | all | 16x16 | opaque | seamless | — | 17 / 0.21 / 50.4 / 0.59, 1.27 |


<a id="starhaven:aether_crystal_ore"></a>
### starhaven:aether_crystal_ore

**Aether Crystal Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Aether crystal (pale gold light-focusing crystals; Starhaven's own) ore on Aetheris, in `skystone`.
- **Where the player meets it:** Veins and scattered blocks in `skystone` on Aetheris (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `skystone` (Aetheris): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `skystone`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `skystone` (its new texture); the mineral follows the family shape for aether crystal.

Files (deliver as `aether_crystal_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `aether_crystal_ore.png` | all | 16x16 | opaque | seamless | — | 9 / 0.18 / 43.3 / 0.56, 1.57 |


<a id="starhaven:aetheris_diamond_ore"></a>
### starhaven:aetheris_diamond_ore

**Aetheris Diamond Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Diamond ore on Aetheris, in `skystone`.
- **Where the player meets it:** Veins and scattered blocks in `skystone` on Aetheris (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `skystone` (Aetheris): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `skystone`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `skystone` (its new texture); the mineral follows the family shape for diamond.

Files (deliver as `aetheris_diamond_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `aetheris_diamond_ore.png` | all | 16x16 | opaque | seamless | — | 13 / 0.34 / 51.7 / 0.11, 1.21 |


<a id="starhaven:vulkar_gold_ore"></a>
### starhaven:vulkar_gold_ore

**Vulkar Gold Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Gold ore on Vulkar, in `vulkar_basalt`.
- **Where the player meets it:** Veins and scattered blocks in `vulkar_basalt` on Vulkar (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `vulkar_basalt` (Vulkar): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `vulkar_basalt`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured. Measured: `vulkar_gold_ore.png` is the same drawing as `infernum_gold_ore.png` (r 0.9).
- **Direction:** The host texels are `vulkar_basalt` (its new texture); the mineral follows the family shape for gold.

Files (deliver as `vulkar_gold_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `vulkar_gold_ore.png` | all | 16x16 | opaque | seamless | — | 12 / 0.22 / 52.3 / 1.36, 0.26 |


<a id="starhaven:vulkar_redstone_ore"></a>
### starhaven:vulkar_redstone_ore

**Vulkar Redstone Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Redstone ore on Vulkar, in `vulkar_basalt`.
- **Where the player meets it:** Veins and scattered blocks in `vulkar_basalt` on Vulkar (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `vulkar_basalt` (Vulkar): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `vulkar_basalt`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `vulkar_basalt` (its new texture); the mineral follows the family shape for redstone.

Files (deliver as `vulkar_redstone_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `vulkar_redstone_ore.png` | all | 16x16 | opaque | seamless | — | 13 / 0.27 / 38.8 / 1.25, 0.64 |


<a id="starhaven:rhenium_ore"></a>
### starhaven:rhenium_ore

**Rhenium Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Rhenium (silvery needles in rift rock; Starhaven's own) ore on Vulkar, in `vulkar_basalt`.
- **Where the player meets it:** Veins and scattered blocks in `vulkar_basalt` on Vulkar (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `vulkar_basalt` (Vulkar): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `vulkar_basalt`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `vulkar_basalt` (its new texture); the mineral follows the family shape for rhenium.

Files (deliver as `rhenium_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `rhenium_ore.png` | all | 16x16 | opaque | seamless | — | 8 / 0.16 / 63.2 / 1.0, 0.48 |


<a id="starhaven:neridia_copper_ore"></a>
### starhaven:neridia_copper_ore

**Neridia Copper Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Copper ore on Neridia, in `neridia_basalt`.
- **Where the player meets it:** Veins and scattered blocks in `neridia_basalt` on Neridia (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `neridia_basalt` (Neridia): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `neridia_basalt`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `neridia_basalt` (its new texture); the mineral follows the family shape for copper.

Files (deliver as `neridia_copper_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `neridia_copper_ore.png` | all | 16x16 | opaque | seamless | — | 15 / 0.34 / 38.5 / 0.53, 0.39 |


<a id="starhaven:neridia_lapis_ore"></a>
### starhaven:neridia_lapis_ore

**Neridia Lapis Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Lapis ore on Neridia, in `neridia_basalt`.
- **Where the player meets it:** Veins and scattered blocks in `neridia_basalt` on Neridia (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `neridia_basalt` (Neridia): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `neridia_basalt`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured. Measured: `neridia_lapis_ore.png` is speckled (37 % isolated texels: reads as noise).
- **Direction:** The host texels are `neridia_basalt` (its new texture); the mineral follows the family shape for lapis.

Files (deliver as `neridia_lapis_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `neridia_lapis_ore.png` | all | 16x16 | opaque | seamless | — | 16 / 0.37 / 33.8 / 0.66, 0.59 |


<a id="starhaven:abyssal_nodules"></a>
### starhaven:abyssal_nodules

**Abyssal Nodules** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Cobalt-manganese nodules (dark rounded lumps; Starhaven's own) ore on Neridia, in `neridia_basalt`.
- **Where the player meets it:** Veins and scattered blocks in `neridia_basalt` on Neridia (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `neridia_basalt` (Neridia): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `neridia_basalt`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `neridia_basalt` (its new texture); the mineral follows the family shape for cobalt-manganese nodules.

Files (deliver as `abyssal_nodules/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `abyssal_nodules.png` | all | 16x16 | opaque | seamless | — | 10 / 0.2 / 32.7 / 0.92, 0.52 |


<a id="starhaven:aurora_emerald_ore"></a>
### starhaven:aurora_emerald_ore

**Aurora Emerald Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Emerald ore on Aurora, in `aurora_stone`.
- **Where the player meets it:** Veins and scattered blocks in `aurora_stone` on Aurora (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `aurora_stone` (Aurora): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `aurora_stone`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `aurora_stone` (its new texture); the mineral follows the family shape for emerald.

Files (deliver as `aurora_emerald_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `aurora_emerald_ore.png` | all | 16x16 | opaque | seamless | — | 22 / 0.29 / 55.5 / 0.68, 0.95 |


<a id="starhaven:aurora_lapis_ore"></a>
### starhaven:aurora_lapis_ore

**Aurora Lapis Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Lapis ore on Aurora, in `aurora_stone`.
- **Where the player meets it:** Veins and scattered blocks in `aurora_stone` on Aurora (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `aurora_stone` (Aurora): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `aurora_stone`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured. Measured: `aurora_lapis_ore.png` is speckled (35 % isolated texels: reads as noise).
- **Direction:** The host texels are `aurora_stone` (its new texture); the mineral follows the family shape for lapis.

Files (deliver as `aurora_lapis_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `aurora_lapis_ore.png` | all | 16x16 | opaque | seamless | — | 22 / 0.35 / 54.0 / 0.78, 0.8 |


<a id="starhaven:zephyria_coal_ore"></a>
### starhaven:zephyria_coal_ore

**Zephyria Coal Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Coal ore on Zephyria, in `zephyr_stone`.
- **Where the player meets it:** Veins and scattered blocks in `zephyr_stone` on Zephyria (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `zephyr_stone` (Zephyria): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `zephyr_stone`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `zephyr_stone` (its new texture); the mineral follows the family shape for coal.

Files (deliver as `zephyria_coal_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `zephyria_coal_ore.png` | all | 16x16 | opaque | seamless | — | 28 / 0.3 / 65.1 / 0.0, 0.75 |


<a id="starhaven:zephyria_copper_ore"></a>
### starhaven:zephyria_copper_ore

**Zephyria Copper Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Copper ore on Zephyria, in `zephyr_stone`.
- **Where the player meets it:** Veins and scattered blocks in `zephyr_stone` on Zephyria (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `zephyr_stone` (Zephyria): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `zephyr_stone`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `zephyr_stone` (its new texture); the mineral follows the family shape for copper.

Files (deliver as `zephyria_copper_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `zephyria_copper_ore.png` | all | 16x16 | opaque | seamless | — | 30 / 0.34 / 47.8 / 0.14, 0.76 |


<a id="starhaven:pelagia_copper_ore"></a>
### starhaven:pelagia_copper_ore

**Pelagia Copper Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Copper ore on Pelagia, in `pelagia_tuff`.
- **Where the player meets it:** Veins and scattered blocks in `pelagia_tuff` on Pelagia (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `pelagia_tuff` (Pelagia): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `pelagia_tuff`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured. Measured: `pelagia_copper_ore.png` is speckled (36 % isolated texels: reads as noise).
- **Direction:** The host texels are `pelagia_tuff` (its new texture); the mineral follows the family shape for copper.

Files (deliver as `pelagia_copper_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `pelagia_copper_ore.png` | all | 16x16 | opaque | seamless | — | 18 / 0.36 / 41.2 / 0.3, 0.96 |


<a id="starhaven:pelagia_gold_ore"></a>
### starhaven:pelagia_gold_ore

**Pelagia Gold Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Gold ore on Pelagia, in `pelagia_tuff`.
- **Where the player meets it:** Veins and scattered blocks in `pelagia_tuff` on Pelagia (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `pelagia_tuff` (Pelagia): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `pelagia_tuff`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `pelagia_tuff` (its new texture); the mineral follows the family shape for gold.

Files (deliver as `pelagia_gold_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `pelagia_gold_ore.png` | all | 16x16 | opaque | seamless | — | 18 / 0.3 / 47.3 / 0.31, 0.88 |


<a id="starhaven:ferrus_iron_ore"></a>
### starhaven:ferrus_iron_ore

**Ferrus Iron Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Iron ore on Ferrus, in `ferrus_rock`.
- **Where the player meets it:** Veins and scattered blocks in `ferrus_rock` on Ferrus (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `ferrus_rock` (Ferrus): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `ferrus_rock`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `ferrus_rock` (its new texture); the mineral follows the family shape for iron.

Files (deliver as `ferrus_iron_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ferrus_iron_ore.png` | all | 16x16 | opaque | seamless | — | 16 / 0.28 / 46.3 / 0.61, 1.11 |


<a id="starhaven:ferrus_copper_ore"></a>
### starhaven:ferrus_copper_ore

**Ferrus Copper Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Copper ore on Ferrus, in `ferrus_rock`.
- **Where the player meets it:** Veins and scattered blocks in `ferrus_rock` on Ferrus (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `ferrus_rock` (Ferrus): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `ferrus_rock`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `ferrus_rock` (its new texture); the mineral follows the family shape for copper.

Files (deliver as `ferrus_copper_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ferrus_copper_ore.png` | all | 16x16 | opaque | seamless | — | 17 / 0.3 / 40.2 / 0.53, 1.11 |


<a id="starhaven:ferrus_gold_ore"></a>
### starhaven:ferrus_gold_ore

**Ferrus Gold Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Gold ore on Ferrus, in `ferrus_rock`.
- **Where the player meets it:** Veins and scattered blocks in `ferrus_rock` on Ferrus (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `ferrus_rock` (Ferrus): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `ferrus_rock`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `ferrus_rock` (its new texture); the mineral follows the family shape for gold.

Files (deliver as `ferrus_gold_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ferrus_gold_ore.png` | all | 16x16 | opaque | seamless | — | 16 / 0.32 / 50.0 / 0.59, 0.91 |


<a id="starhaven:ferrite_ore"></a>
### starhaven:ferrite_ore

**Ferrite Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Ferrite (dark magnetic metal veins; Starhaven's own) ore on Ferrus, in `ferrus_rock`.
- **Where the player meets it:** Veins and scattered blocks in `ferrus_rock` on Ferrus (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `ferrus_rock` (Ferrus): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `ferrus_rock`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `ferrus_rock` (its new texture); the mineral follows the family shape for ferrite.

Files (deliver as `ferrite_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ferrite_ore.png` | all | 16x16 | opaque | seamless | — | 10 / 0.2 / 38.6 / 0.48, 0.86 |


<a id="starhaven:tempest_copper_ore"></a>
### starhaven:tempest_copper_ore

**Tempest Copper Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Copper ore on Tempest, in `tempest_stone`.
- **Where the player meets it:** Veins and scattered blocks in `tempest_stone` on Tempest (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `tempest_stone` (Tempest): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `tempest_stone`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `tempest_stone` (its new texture); the mineral follows the family shape for copper.

Files (deliver as `tempest_copper_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `tempest_copper_ore.png` | all | 16x16 | opaque | seamless | — | 14 / 0.26 / 35.2 / 0.42, 1.51 |


<a id="starhaven:tempest_redstone_ore"></a>
### starhaven:tempest_redstone_ore

**Tempest Redstone Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Redstone ore on Tempest, in `tempest_stone`.
- **Where the player meets it:** Veins and scattered blocks in `tempest_stone` on Tempest (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `tempest_stone` (Tempest): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `tempest_stone`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `tempest_stone` (its new texture); the mineral follows the family shape for redstone.

Files (deliver as `tempest_redstone_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `tempest_redstone_ore.png` | all | 16x16 | opaque | seamless | — | 14 / 0.24 / 34.7 / 0.38, 1.79 |


<a id="starhaven:infernum_gold_ore"></a>
### starhaven:infernum_gold_ore

**Infernum Gold Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Gold ore on Infernum, in `infernum_basalt`.
- **Where the player meets it:** Veins and scattered blocks in `infernum_basalt` on Infernum (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `infernum_basalt` (Infernum): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `infernum_basalt`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured. Measured: `infernum_gold_ore.png` is the same drawing as `vulkar_gold_ore.png` (r 0.9).
- **Direction:** The host texels are `infernum_basalt` (its new texture); the mineral follows the family shape for gold.

Files (deliver as `infernum_gold_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `infernum_gold_ore.png` | all | 16x16 | opaque | seamless | — | 13 / 0.24 / 52.1 / 0.44, 0.19 |


<a id="starhaven:infernum_diamond_ore"></a>
### starhaven:infernum_diamond_ore

**Infernum Diamond Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Diamond ore on Infernum, in `infernum_basalt`.
- **Where the player meets it:** Veins and scattered blocks in `infernum_basalt` on Infernum (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `infernum_basalt` (Infernum): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `infernum_basalt`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured. Measured: `infernum_diamond_ore.png` is the same drawing as `umbra_diamond_ore.png` (r 0.93).
- **Direction:** The host texels are `infernum_basalt` (its new texture); the mineral follows the family shape for diamond.

Files (deliver as `infernum_diamond_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `infernum_diamond_ore.png` | all | 16x16 | opaque | seamless | — | 13 / 0.32 / 52.3 / 0.45, 0.54 |


<a id="starhaven:infernum_redstone_ore"></a>
### starhaven:infernum_redstone_ore

**Infernum Redstone Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Redstone ore on Infernum, in `infernum_basalt`.
- **Where the player meets it:** Veins and scattered blocks in `infernum_basalt` on Infernum (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `infernum_basalt` (Infernum): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `infernum_basalt`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `infernum_basalt` (its new texture); the mineral follows the family shape for redstone.

Files (deliver as `infernum_redstone_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `infernum_redstone_ore.png` | all | 16x16 | opaque | seamless | — | 15 / 0.3 / 38.8 / 0.4, 0.34 |


<a id="starhaven:infernite_ore"></a>
### starhaven:infernite_ore

**Infernite Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Infernite (glowing orange-red heat crystals; Starhaven's own) ore on Infernum, in `infernum_basalt`.
- **Where the player meets it:** Veins and scattered blocks in `infernum_basalt` on Infernum (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `infernum_basalt` (Infernum): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `infernum_basalt`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `infernum_basalt` (its new texture); the mineral follows the family shape for infernite.

Files (deliver as `infernite_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `infernite_ore.png` | all | 16x16 | opaque | seamless | — | 9 / 0.23 / 38.6 / 0.45, 0.34 |


<a id="starhaven:noctis_coal_ore"></a>
### starhaven:noctis_coal_ore

**Noctis Coal Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Coal ore on Noctis, in `noctis_stone`.
- **Where the player meets it:** Veins and scattered blocks in `noctis_stone` on Noctis (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `noctis_stone` (Noctis): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `noctis_stone`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `noctis_stone` (its new texture); the mineral follows the family shape for coal.

Files (deliver as `noctis_coal_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `noctis_coal_ore.png` | all | 16x16 | opaque | seamless | — | 14 / 0.25 / 31.3 / 0.17, 0.36 |


<a id="starhaven:noctis_lapis_ore"></a>
### starhaven:noctis_lapis_ore

**Noctis Lapis Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Lapis ore on Noctis, in `noctis_stone`.
- **Where the player meets it:** Veins and scattered blocks in `noctis_stone` on Noctis (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `noctis_stone` (Noctis): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `noctis_stone`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured.
- **Direction:** The host texels are `noctis_stone` (its new texture); the mineral follows the family shape for lapis.

Files (deliver as `noctis_lapis_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `noctis_lapis_ore.png` | all | 16x16 | opaque | seamless | — | 14 / 0.27 / 36.5 / 0.41, 0.4 |


<a id="starhaven:glacius_iron_ore"></a>
### starhaven:glacius_iron_ore

**Glacius Iron Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Iron ore on Glacius, in `glacius_rock`.
- **Where the player meets it:** Veins and scattered blocks in `glacius_rock` on Glacius (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `glacius_rock` (Glacius): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `glacius_rock`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured. Measured: `glacius_iron_ore.png` shows a horizontal seam when tiled (2.05 x the inner step).
- **Direction:** The host texels are `glacius_rock` (its new texture); the mineral follows the family shape for iron.

Files (deliver as `glacius_iron_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `glacius_iron_ore.png` | all | 16x16 | opaque | seamless | — | 14 / 0.24 / 42.2 / 0.48, 2.05 |


<a id="starhaven:glacius_emerald_ore"></a>
### starhaven:glacius_emerald_ore

**Glacius Emerald Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Emerald ore on Glacius, in `glacius_rock`.
- **Where the player meets it:** Veins and scattered blocks in `glacius_rock` on Glacius (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `glacius_rock` (Glacius): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `glacius_rock`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured. Measured: `glacius_emerald_ore.png` shows a horizontal seam when tiled (2.28 x the inner step).
- **Direction:** The host texels are `glacius_rock` (its new texture); the mineral follows the family shape for emerald.

Files (deliver as `glacius_emerald_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `glacius_emerald_ore.png` | all | 16x16 | opaque | seamless | — | 14 / 0.2 / 38.5 / 0.2, 2.28 |


<a id="starhaven:umbra_diamond_ore"></a>
### starhaven:umbra_diamond_ore

**Umbra Diamond Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Diamond ore on Umbra, in `umbra_regolith`.
- **Where the player meets it:** Veins and scattered blocks in `umbra_regolith` on Umbra (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `umbra_regolith` (Umbra): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `umbra_regolith`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured. Measured: `umbra_diamond_ore.png` is speckled (54 % isolated texels: reads as noise); `umbra_diamond_ore.png` is the same drawing as `infernum_diamond_ore.png` (r 0.93).
- **Direction:** The host texels are `umbra_regolith` (its new texture); the mineral follows the family shape for diamond.

Files (deliver as `umbra_diamond_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `umbra_diamond_ore.png` | all | 16x16 | opaque | seamless | — | 14 / 0.54 / 53.3 / 0.09, 0.7 |


<a id="starhaven:umbra_redstone_ore"></a>
### starhaven:umbra_redstone_ore

**Umbra Redstone Ore** · ores · Planet ores (one family) · batch `t16_ores_exoplanets` (Ores of Halcyon, Elysian, Obsidian and Nyx) · priority **medium** · landscape share **rare**

- **What it is:** Redstone ore on Umbra, in `umbra_regolith`.
- **Where the player meets it:** Veins and scattered blocks in `umbra_regolith` on Umbra (surface outcrops and caves); mined by the player.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Host rock:** `umbra_regolith` (Umbra): draw the host texels from that block's new texture; see the ore family rules.
- **Must read well next to:** `umbra_regolith`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Same blob layout as most other ores today, recoloured. Measured: `umbra_redstone_ore.png` is speckled (48 % isolated texels: reads as noise).
- **Direction:** The host texels are `umbra_regolith` (its new texture); the mineral follows the family shape for redstone.

Files (deliver as `umbra_redstone_ore/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `umbra_redstone_ore.png` | all | 16x16 | opaque | seamless | — | 15 / 0.48 / 39.4 / 0.0, 0.85 |


## Batch `t17_deep_space`: Derelicts, stations and salvage

Hull plating, gratings and viewports of derelict ships and stations, the Ember Nebula rock, and the salvage the player finds at abandoned sites on many worlds. Old versions of the player's own engineering, not alien.

<a id="starhaven:derelict_hull"></a>
### starhaven:derelict_hull

**Derelict Hull** · building blocks · Derelicts, stations and wreck salvage · batch `t17_deep_space` (Derelicts, stations and salvage) · priority **medium** · landscape share **structure**

- **What it is:** Derelict Hull: dark plating of derelict ships.
- **Where the player meets it:** Derelicts.
- **How much of the view it fills:** structure: built structures the player explores (derelicts, stations, ruins): framed panels that line up into walls and floors.
- **Must read well next to:** `rusted_grating`, `cracked_viewport`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Cold graphite plating, worn and dented.

Files (deliver as `derelict_hull/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `derelict_hull.png` | all | 16x16 | opaque | framed | — | 4 / 0.05 / 13.2 / 3.24, 3.47 |


<a id="starhaven:scorched_hull"></a>
### starhaven:scorched_hull

**Scorched Hull** · building blocks · Derelicts, stations and wreck salvage · batch `t17_deep_space` (Derelicts, stations and salvage) · priority **medium** · landscape share **structure**

- **What it is:** Scorched Hull: fire-blackened plating.
- **Where the player meets it:** Derelicts.
- **How much of the view it fills:** structure: built structures the player explores (derelicts, stations, ruins): framed panels that line up into walls and floors.
- **Must read well next to:** `derelict_hull`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Black-brown scorched plating.

Files (deliver as `scorched_hull/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `scorched_hull.png` | all | 16x16 | opaque | framed | — | 8 / 0.12 / 15.5 / 2.56, 2.74 |


<a id="starhaven:livery_hull"></a>
### starhaven:livery_hull

**Livery Hull** · building blocks · Derelicts, stations and wreck salvage · batch `t17_deep_space` (Derelicts, stations and salvage) · priority **medium** · landscape share **structure**

- **What it is:** Livery Hull: freighter plating with a faded orange stripe.
- **Where the player meets it:** The freighter derelict.
- **How much of the view it fills:** structure: built structures the player explores (derelicts, stations, ruins): framed panels that line up into walls and floors.
- **Must read well next to:** `derelict_hull`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Faded orange stripe on dark plating.

Files (deliver as `livery_hull/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `livery_hull.png` | all | 16x16 | opaque | framed | — | 8 / 0.04 / 30.6 / 1.56, 2.13 |


<a id="starhaven:rusted_grating"></a>
### starhaven:rusted_grating

**Rusted Grating** · building blocks · Derelicts, stations and wreck salvage · batch `t17_deep_space` (Derelicts, stations and salvage) · priority **medium** · landscape share **structure**

- **What it is:** Rusted Grating.
- **Where the player meets it:** Derelict decks.
- **How much of the view it fills:** structure: built structures the player explores (derelicts, stations, ruins): framed panels that line up into walls and floors.
- **Must read well next to:** `derelict_hull`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Rust-red grating.

Files (deliver as `rusted_grating/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `rusted_grating.png` | all | 16x16 | opaque | framed | — | 6 / 0.07 / 27.1 / 1.35, 1.72 |


<a id="starhaven:cracked_viewport"></a>
### starhaven:cracked_viewport

**Cracked Viewport** · building blocks · Derelicts, stations and wreck salvage · batch `t17_deep_space` (Derelicts, stations and salvage) · priority **medium** · landscape share **structure**

- **What it is:** Cracked Viewport (translucent).
- **Where the player meets it:** Derelict windows.
- **How much of the view it fills:** structure: built structures the player explores (derelicts, stations, ruins): framed panels that line up into walls and floors.
- **Must read well next to:** `derelict_hull`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Glass with a spider-web crack.

Files (deliver as `cracked_viewport/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `cracked_viewport.png` | all | 16x16 | translucent | framed | — | 6 / 0.05 / 55.5 / 1.44, 1.44 |

- Translucent: semi-transparent texels allowed; keep the overall opacity close to today so what is behind stays readable.


<a id="starhaven:weathered_panel"></a>
### starhaven:weathered_panel

**Weathered Station Panel** · building blocks · Derelicts, stations and wreck salvage · batch `t17_deep_space` (Derelicts, stations and salvage) · priority **medium** · landscape share **structure**

- **What it is:** Weathered Station Panel.
- **Where the player meets it:** Abandoned stations.
- **How much of the view it fills:** structure: built structures the player explores (derelicts, stations, ruins): framed panels that line up into walls and floors.
- **Must read well next to:** `weathered_floor`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Grey aged wall panel.

Files (deliver as `weathered_panel/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `weathered_panel.png` | all | 16x16 | opaque | framed | — | 8 / 0.05 / 31.3 / 5.8, 5.8 |


<a id="starhaven:weathered_floor"></a>
### starhaven:weathered_floor

**Weathered Station Floor** · building blocks · Derelicts, stations and wreck salvage · batch `t17_deep_space` (Derelicts, stations and salvage) · priority **medium** · landscape share **structure**

- **What it is:** Weathered Station Floor.
- **Where the player meets it:** Abandoned stations.
- **How much of the view it fills:** structure: built structures the player explores (derelicts, stations, ruins): framed panels that line up into walls and floors.
- **Must read well next to:** `weathered_panel`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Worn decking.

Files (deliver as `weathered_floor/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `weathered_floor.png` | all | 16x16 | opaque | framed | — | 7 / 0.16 / 24.9 / 3.67, 4.36 |


<a id="starhaven:weathered_hull"></a>
### starhaven:weathered_hull

**Weathered Hull Panel** · building blocks · Derelicts, stations and wreck salvage · batch `t17_deep_space` (Derelicts, stations and salvage) · priority **medium** · landscape share **structure**

- **What it is:** Weathered Hull Panel (side and top).
- **Where the player meets it:** Abandoned sites on many worlds.
- **How much of the view it fills:** structure: built structures the player explores (derelicts, stations, ruins): framed panels that line up into walls and floors.
- **Must read well next to:** `salvage_debris`.
- **Shape:** full cube with its own top/bottom. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Dusty old white panel.

Files (deliver as `weathered_hull/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `weathered_hull.png` | sides | 16x16 | opaque | framed | — | 17 / 0.05 / 29.8 / 2.79, 6.12 |
| `weathered_hull_top.png` | up, down | 16x16 | opaque | framed | — | 6 / 0.06 / 22.7 / 4.98, 5.65 |


<a id="starhaven:salvage_debris"></a>
### starhaven:salvage_debris

**Salvage Debris** · building blocks · Derelicts, stations and wreck salvage · batch `t17_deep_space` (Derelicts, stations and salvage) · priority **medium** · landscape share **structure**

- **What it is:** Salvage Debris.
- **Where the player meets it:** Crash sites.
- **How much of the view it fills:** structure: built structures the player explores (derelicts, stations, ruins): framed panels that line up into walls and floors.
- **Must read well next to:** `weathered_hull`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** Diagonal stamp.
- **Direction:** Twisted panels and cable.

Files (deliver as `salvage_debris/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `salvage_debris.png` | all | 16x16 | opaque | framed | — | 14 / 0.23 / 84.7 / 3.11, 3.34 |


<a id="starhaven:ember_rock"></a>
### starhaven:ember_rock

**Ember Rock** · terrain · Derelicts, stations and wreck salvage · batch `t17_deep_space` (Derelicts, stations and salvage) · priority **medium** · landscape share **dominant**

- **What it is:** Ember Rock: rock of the Ember Nebula.
- **Where the player meets it:** Ember Nebula field.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Light:** none as a layer; the block emits light (light 3).
- **Today:** Diagonal glowing stripes.
- **Direction:** Dark rock with faintly glowing veins.

Files (deliver as `ember_rock/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ember_rock.png` | all | 16x16 | opaque | seamless | — | 6 / 0.11 / 34.9 / 0.73, 0.08 |

- Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts bright and saturated; they render at the block's light level and darken with it.


## Batch `t18_odyssey_decor`: The Odyssey: decks, hull, beams

The flagship's interior surfaces (deck styles, hull wall panels, beams, carpet, tiles, grates, vents, viewport glass). The Odyssey's exterior model is a separate asset (`b19_odyssey`).

<a id="starhaven:odyssey_deck"></a>
### starhaven:odyssey_deck

**Odyssey Deck** · building blocks · The Odyssey (interior decor) · batch `t18_odyssey_decor` (The Odyssey: decks, hull, beams) · priority **medium** · landscape share **interior**

- **What it is:** Odyssey Deck: the flagship's deck styles (plating, edge, guide, hazard, pad).
- **Where the player meets it:** Every deck of the Odyssey.
- **How much of the view it fills:** interior: indoor or player-built surfaces (habitats, the Odyssey, farms and trays): clean and readable, consistent with the machines beside them.
- **Must read well next to:** `odyssey_hull`, `odyssey_floor_tile`.
- **Shape:** block. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Navy/graphite plating family.

Files (deliver as `odyssey_deck/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `odyssey_deck_edge.png` | sides | 16x16 | opaque | framed | — | 8 / 0.0 / 60.8 / 0.0, 5.63 |
| `odyssey_deck_guide.png` | up | 16x16 | opaque | framed | — | 8 / 0.1 / 42.1 / 1.4, 2.12 |
| `odyssey_deck_hazard.png` | up | 16x16 | opaque | framed | — | 8 / 0.04 / 58.8 / 0.91, 1.58 |
| `odyssey_deck_pad.png` | up | 16x16 | opaque | framed | — | 6 / 0.02 / 46.8 / 1.8, 2.4 |
| `odyssey_deck_plating.png` | up | 16x16 | opaque | framed | — | 4 / 0.08 / 19.6 / 2.69, 3.58 |


<a id="starhaven:odyssey_hull"></a>
### starhaven:odyssey_hull

**Odyssey Hull** · building blocks · The Odyssey (interior decor) · batch `t18_odyssey_decor` (The Odyssey: decks, hull, beams) · priority **medium** · landscape share **interior**

- **What it is:** Odyssey Hull: wall panels (dark, rib, trim, vent, window frame) and ceiling.
- **Where the player meets it:** Walls of every room.
- **How much of the view it fills:** interior: indoor or player-built surfaces (habitats, the Odyssey, farms and trays): clean and readable, consistent with the machines beside them.
- **Must read well next to:** `odyssey_deck`.
- **Shape:** block. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `odyssey_hull_rib.png` is the same drawing as `odyssey_beam_side.png` (r 1.0).
- **Direction:** White panels with navy band and teal pinstripe.

Files (deliver as `odyssey_hull/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `odyssey_ceiling.png` | up, down, sides | 16x16 | opaque | framed | — | 3 / 0.06 / 19.4 / 3.67, 3.67 |
| `odyssey_hull_dark.png` | up, down, sides | 16x16 | opaque | framed | — | 5 / 0.03 / 14.8 / 4.39, 5.01 |
| `odyssey_hull_rib.png` | up, down, sides | 16x16 | opaque | framed | — | 9 / 0.02 / 77.6 / 3.12, 0.0 |
| `odyssey_hull_trim.png` | sides | 16x16 | opaque | framed | — | 9 / 0.0 / 87.8 / 1.84, 11.33 |
| `odyssey_hull_vent.png` | sides | 16x16 | opaque | framed | — | 6 / 0.0 / 91.9 / 0.91, 1.53 |
| `odyssey_window_frame.png` | up, down, sides | 16x16 | opaque | framed | — | 8 / 0.0 / 75.1 / 2.46, 2.46 |

- Also drawn by `odyssey_deck`, `odyssey_wainscot` (stairs, slabs, walls, variants): the texture must also work cut into those shapes.


<a id="starhaven:odyssey_beam"></a>
### starhaven:odyssey_beam

**Odyssey Beam** · building blocks · The Odyssey (interior decor) · batch `t18_odyssey_decor` (The Odyssey: decks, hull, beams) · priority **medium** · landscape share **interior**

- **What it is:** Odyssey Beam (side and end).
- **Where the player meets it:** Structural beams.
- **How much of the view it fills:** interior: indoor or player-built surfaces (habitats, the Odyssey, farms and trays): clean and readable, consistent with the machines beside them.
- **Must read well next to:** `odyssey_hull`.
- **Shape:** block. Placed along an axis (x/y/z) like a log: the side texture turns with it.
- **Today:** No specific complaint: bring it up to the world's new look. Measured: `odyssey_beam_side.png` is the same drawing as `odyssey_hull_rib.png` (r 1.0).
- **Direction:** Graphite beam.

Files (deliver as `odyssey_beam/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `odyssey_beam_end.png` | up, down, north, south | 16x16 | opaque | framed | — | 7 / 0.0 / 83.3 / 0.0, 4.81 |
| `odyssey_beam_side.png` | up, down, sides | 16x16 | opaque | framed | — | 9 / 0.02 / 77.6 / 3.12, 0.0 |


<a id="starhaven:odyssey_carpet"></a>
### starhaven:odyssey_carpet

**Odyssey Carpet** · building blocks · The Odyssey (interior decor) · batch `t18_odyssey_decor` (The Odyssey: decks, hull, beams) · priority **medium** · landscape share **interior**

- **What it is:** Odyssey Carpet.
- **Where the player meets it:** Quarters.
- **How much of the view it fills:** interior: indoor or player-built surfaces (habitats, the Odyssey, farms and trays): clean and readable, consistent with the machines beside them.
- **Must read well next to:** `odyssey_deck`.
- **Shape:** block. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Navy carpet with teal weave.

Files (deliver as `odyssey_carpet/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `odyssey_carpet.png` | up, down, sides | 16x16 | opaque | framed | — | 4 / 0.03 / 11.5 / 3.49, 3.49 |

- Also drawn by `odyssey_deck` (stairs, slabs, walls, variants): the texture must also work cut into those shapes.


<a id="starhaven:odyssey_floor_tile"></a>
### starhaven:odyssey_floor_tile

**Odyssey Floor Tile** · building blocks · The Odyssey (interior decor) · batch `t18_odyssey_decor` (The Odyssey: decks, hull, beams) · priority **medium** · landscape share **interior**

- **What it is:** Odyssey Floor Tile.
- **Where the player meets it:** Living areas.
- **How much of the view it fills:** interior: indoor or player-built surfaces (habitats, the Odyssey, farms and trays): clean and readable, consistent with the machines beside them.
- **Must read well next to:** `odyssey_deck`.
- **Shape:** block. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Warm pale tile.

Files (deliver as `odyssey_floor_tile/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `odyssey_floor_tile.png` | up, down, sides | 16x16 | opaque | framed | — | 3 / 0.0 / 10.4 / 3.39, 3.0 |

- Also drawn by `odyssey_deck` (stairs, slabs, walls, variants): the texture must also work cut into those shapes.


<a id="starhaven:odyssey_floor_grate"></a>
### starhaven:odyssey_floor_grate

**Odyssey Floor Grate** · building blocks · The Odyssey (interior decor) · batch `t18_odyssey_decor` (The Odyssey: decks, hull, beams) · priority **medium** · landscape share **interior**

- **What it is:** Odyssey Floor Grate.
- **Where the player meets it:** Engineering.
- **How much of the view it fills:** interior: indoor or player-built surfaces (habitats, the Odyssey, farms and trays): clean and readable, consistent with the machines beside them.
- **Must read well next to:** `odyssey_deck`.
- **Shape:** block. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Industrial grate.

Files (deliver as `odyssey_floor_grate/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `odyssey_floor_grate.png` | up, down, sides | 16x16 | opaque | framed | — | 5 / 0.0 / 38.1 / 2.66, 0.0 |

- Also drawn by `odyssey_deck` (stairs, slabs, walls, variants): the texture must also work cut into those shapes.


<a id="starhaven:odyssey_vent"></a>
### starhaven:odyssey_vent

**Odyssey Vent** · building blocks · The Odyssey (interior decor) · batch `t18_odyssey_decor` (The Odyssey: decks, hull, beams) · priority **medium** · landscape share **interior**

- **What it is:** Odyssey Vent.
- **Where the player meets it:** Walls.
- **How much of the view it fills:** interior: indoor or player-built surfaces (habitats, the Odyssey, farms and trays): clean and readable, consistent with the machines beside them.
- **Must read well next to:** `odyssey_hull`.
- **Shape:** block. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Ventilation grille.

Files (deliver as `odyssey_vent/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `odyssey_vent.png` | up, down, sides | 16x16 | opaque | framed | — | 7 / 0.0 / 86.0 / 2.29, 2.29 |


<a id="starhaven:odyssey_viewport"></a>
### starhaven:odyssey_viewport

**Odyssey Viewport** · building blocks · The Odyssey (interior decor) · batch `t18_odyssey_decor` (The Odyssey: decks, hull, beams) · priority **medium** · landscape share **interior**

- **What it is:** Odyssey Viewport: window glass.
- **Where the player meets it:** Windows.
- **How much of the view it fills:** interior: indoor or player-built surfaces (habitats, the Odyssey, farms and trays): clean and readable, consistent with the machines beside them.
- **Must read well next to:** `odyssey_hull`.
- **Shape:** full cube, one texture on all six faces. No facing: one model for every placement.
- **Today:** No specific complaint: bring it up to the world's new look.
- **Direction:** Clear glass.

Files (deliver as `odyssey_viewport/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `odyssey_viewport.png` | all | 16x16 | translucent | framed | — | 3 / 0.02 / 4.7 / 0.0, 0.0 |

- Translucent: semi-transparent texels allowed; keep the overall opacity close to today so what is behind stays readable.


## Textures remade with other assets

These block textures belong to assets of the other specification documents (machines, habitat and ship interior blocks, …): they are remade with their asset (its model and texture page), not in a texture batch.

| texture | covered by | note |
|---|---|---|
| `advanced_solar_panel_side.png` | `starhaven:advanced_solar_panel` | listed in its current textures |
| `advanced_solar_panel_top.png` | `starhaven:advanced_solar_panel` | listed in its current textures |
| `airlock_door_bottom.png` | `starhaven:airlock_door` | listed in its current textures |
| `airlock_door_top.png` | `starhaven:airlock_door` | listed in its current textures |
| `airlock_hatch_bottom.png` | `starhaven:airlock_hatch` | listed in its current textures |
| `airlock_hatch_top.png` | `starhaven:airlock_hatch` | listed in its current textures |
| `arc_conduit.png` | `starhaven:arc_conduit` | listed in its current textures |
| `arc_conduit_active.png` | `starhaven:arc_conduit` | listed in its current textures |
| `arc_furnace_front.png` | `starhaven:arc_furnace` | listed in its current textures |
| `arc_furnace_front_on.png` | `starhaven:arc_furnace` | listed in its current textures |
| `arc_furnace_side.png` | `starhaven:arc_furnace` | listed in its current textures |
| `arc_furnace_top.png` | `starhaven:arc_furnace` | listed in its current textures |
| `asteroid_drill_front.png` | `starhaven:asteroid_drill` | listed in its current textures |
| `asteroid_drill_front_on.png` | `starhaven:asteroid_drill` | listed in its current textures |
| `asteroid_drill_side.png` | `starhaven:asteroid_drill` | listed in its current textures |
| `asteroid_drill_top.png` | `starhaven:asteroid_drill` | listed in its current textures |
| `atmospheric_collector_front.png` | `starhaven:atmospheric_collector` | listed in its current textures |
| `atmospheric_collector_front_on.png` | `starhaven:atmospheric_collector` | listed in its current textures |
| `atmospheric_collector_side.png` | `starhaven:atmospheric_collector` | listed in its current textures |
| `atmospheric_collector_top.png` | `starhaven:atmospheric_collector` | listed in its current textures |
| `atmospheric_processor_front.png` | `starhaven:atmospheric_processor` | listed in its current textures |
| `atmospheric_processor_front_on.png` | `starhaven:atmospheric_processor` | listed in its current textures |
| `atmospheric_processor_side.png` | `starhaven:atmospheric_processor` | listed in its current textures |
| `atmospheric_processor_top.png` | `starhaven:atmospheric_processor` | listed in its current textures |
| `battery_bank_side.png` | `starhaven:battery_bank` | unused legacy face texture of this asset (its shaped model replaced the cube; no model draws it today) |
| `battery_bank_top.png` | `starhaven:battery_bank` | unused legacy face texture of this asset (its shaped model replaced the cube; no model draws it today) |
| `battery_front_0.png` | `starhaven:battery` | listed in its current textures |
| `battery_front_1.png` | `starhaven:battery` | listed in its current textures |
| `battery_front_2.png` | `starhaven:battery` | listed in its current textures |
| `battery_front_3.png` | `starhaven:battery` | listed in its current textures |
| `battery_front_4.png` | `starhaven:battery` | listed in its current textures |
| `battery_side.png` | `starhaven:battery` | listed in its current textures |
| `battery_top.png` | `starhaven:battery` | listed in its current textures |
| `berth_plaque.png` | `starhaven:berth_plaque` | listed in its current textures |
| `broken_machinery.png` | `starhaven:broken_machinery` | listed in its current textures |
| `bunk_frame.png` | `starhaven:bunk` | listed in its current textures |
| `bunk_mattress.png` | `starhaven:bunk` | listed in its current textures |
| `ceiling_panel_off.png` | `starhaven:ceiling_panel` | listed in its current textures |
| `ceiling_panel_on.png` | `starhaven:ceiling_panel` | listed in its current textures |
| `chair.png` | `starhaven:chair` | listed in its current textures |
| `comms_console_front.png` | `starhaven:comms_console` | listed in its current textures |
| `comms_console_side.png` | `starhaven:comms_console` | listed in its current textures |
| `comms_console_top.png` | `starhaven:comms_console` | listed in its current textures |
| `cryo_condenser_front.png` | `starhaven:cryo_condenser` | listed in its current textures |
| `cryo_condenser_front_on.png` | `starhaven:cryo_condenser` | listed in its current textures |
| `cryo_condenser_side.png` | `starhaven:cryo_condenser` | listed in its current textures |
| `cryo_condenser_top.png` | `starhaven:cryo_condenser` | listed in its current textures |
| `cryo_pod_front.png` | `starhaven:cryo_pod` | listed in its current textures |
| `cryo_pod_side.png` | `starhaven:cryo_pod` | listed in its current textures |
| `cryo_pod_top.png` | `starhaven:cryo_pod` | listed in its current textures |
| `data_terminal_body.png` | `starhaven:data_terminal` | listed in its current textures |
| `data_terminal_screen.png` | `starhaven:data_terminal` | listed in its current textures |
| `data_terminal_screen_off.png` | `starhaven:data_terminal` | listed in its current textures |
| `dead_console_front.png` | `starhaven:dead_console` | listed in its current textures |
| `dead_console_side.png` | `starhaven:dead_console` | listed in its current textures |
| `dead_console_top.png` | `starhaven:dead_console` | listed in its current textures |
| `deck_map_terminal_screen.png` | `starhaven:deck_map_terminal` | listed in its current textures |
| `deep_cryo_plant_front.png` | `starhaven:deep_cryo_plant` | listed in its current textures |
| `deep_cryo_plant_front_on.png` | `starhaven:deep_cryo_plant` | listed in its current textures |
| `deep_cryo_plant_side.png` | `starhaven:deep_cryo_plant` | listed in its current textures |
| `deep_cryo_plant_top.png` | `starhaven:deep_cryo_plant` | listed in its current textures |
| `deep_drill_front.png` | `starhaven:deep_drill` | listed in its current textures |
| `deep_drill_front_on.png` | `starhaven:deep_drill` | listed in its current textures |
| `deep_drill_side.png` | `starhaven:deep_drill` | listed in its current textures |
| `deep_drill_top.png` | `starhaven:deep_drill` | listed in its current textures |
| `deep_space_observatory_front.png` | `starhaven:deep_space_observatory` | listed in its current textures |
| `deep_space_observatory_front_on.png` | `starhaven:deep_space_observatory` | listed in its current textures |
| `deep_space_observatory_side.png` | `starhaven:deep_space_observatory` | listed in its current textures |
| `deep_space_observatory_top.png` | `starhaven:deep_space_observatory` | listed in its current textures |
| `deep_space_relay_front.png` | `starhaven:deep_space_relay` | listed in its current textures |
| `deep_space_relay_front_on.png` | `starhaven:deep_space_relay` | listed in its current textures |
| `deep_space_relay_side.png` | `starhaven:deep_space_relay` | listed in its current textures |
| `deep_space_relay_top.png` | `starhaven:deep_space_relay` | listed in its current textures |
| `docking_port_front.png` | `starhaven:docking_port` | listed in its current textures |
| `docking_port_front_on.png` | `starhaven:docking_port` | listed in its current textures |
| `docking_port_side.png` | `starhaven:docking_port` | listed in its current textures |
| `docking_port_top.png` | `starhaven:docking_port` | listed in its current textures |
| `emergency_light.png` | `starhaven:emergency_light` | listed in its current textures |
| `engineering_console_front.png` | `starhaven:engineering_console` | listed in its current textures |
| `engineering_console_side.png` | `starhaven:engineering_console` | listed in its current textures |
| `engineering_console_top.png` | `starhaven:engineering_console` | listed in its current textures |
| `equipment_rack_front.png` | `starhaven:equipment_rack` | listed in its current textures |
| `equipment_rack_side.png` | `starhaven:equipment_rack` | listed in its current textures |
| `equipment_rack_top.png` | `starhaven:equipment_rack` | listed in its current textures |
| `fabricator_front.png` | `starhaven:fabricator` | unused legacy face texture of this asset (its shaped model replaced the cube; no model draws it today) |
| `fabricator_side.png` | `starhaven:fabricator` | unused legacy face texture of this asset (its shaped model replaced the cube; no model draws it today) |
| `fabricator_top.png` | `starhaven:fabricator` | unused legacy face texture of this asset (its shaped model replaced the cube; no model draws it today) |
| `fissure_tap_front.png` | `starhaven:fissure_tap` | listed in its current textures |
| `fissure_tap_front_on.png` | `starhaven:fissure_tap` | listed in its current textures |
| `fissure_tap_side.png` | `starhaven:fissure_tap` | listed in its current textures |
| `fissure_tap_top.png` | `starhaven:fissure_tap` | listed in its current textures |
| `flagship_yard_front.png` | `starhaven:flagship_yard` | listed in its current textures |
| `flagship_yard_front_on.png` | `starhaven:flagship_yard` | listed in its current textures |
| `flagship_yard_side.png` | `starhaven:flagship_yard` | listed in its current textures |
| `flagship_yard_top.png` | `starhaven:flagship_yard` | listed in its current textures |
| `floor_panel.png` | `starhaven:floor_panel` | listed in its current textures |
| `fuel_cell_generator_front.png` | `starhaven:fuel_cell_generator` | listed in its current textures |
| `fuel_cell_generator_front_on.png` | `starhaven:fuel_cell_generator` | listed in its current textures |
| `fuel_cell_generator_side.png` | `starhaven:fuel_cell_generator` | listed in its current textures |
| `fuel_cell_generator_top.png` | `starhaven:fuel_cell_generator` | listed in its current textures |
| `fuel_refinery_front.png` | `starhaven:fuel_refinery` | listed in its current textures |
| `fuel_refinery_front_on.png` | `starhaven:fuel_refinery` | listed in its current textures |
| `fuel_refinery_side.png` | `starhaven:fuel_refinery` | listed in its current textures |
| `fuel_refinery_top.png` | `starhaven:fuel_refinery` | listed in its current textures |
| `fuel_storage_tank_bottom.png` | `starhaven:fuel_storage_tank` | listed in its current textures |
| `fuel_storage_tank_side_0.png` | `starhaven:fuel_storage_tank` | listed in its current textures |
| `fuel_storage_tank_side_1.png` | `starhaven:fuel_storage_tank` | listed in its current textures |
| `fuel_storage_tank_side_2.png` | `starhaven:fuel_storage_tank` | listed in its current textures |
| `fuel_storage_tank_side_3.png` | `starhaven:fuel_storage_tank` | listed in its current textures |
| `fuel_storage_tank_side_4.png` | `starhaven:fuel_storage_tank` | listed in its current textures |
| `fuel_storage_tank_top.png` | `starhaven:fuel_storage_tank` | listed in its current textures |
| `fusion_reactor_front.png` | `starhaven:fusion_reactor` | unused legacy face texture of this asset (its shaped model replaced the cube; no model draws it today) |
| `fusion_reactor_front_on.png` | `starhaven:fusion_reactor` | unused legacy face texture of this asset (its shaped model replaced the cube; no model draws it today) |
| `fusion_reactor_side.png` | `starhaven:fusion_reactor` | unused legacy face texture of this asset (its shaped model replaced the cube; no model draws it today) |
| `fusion_reactor_top.png` | `starhaven:fusion_reactor` | unused legacy face texture of this asset (its shaped model replaced the cube; no model draws it today) |
| `galley_front.png` | `starhaven:galley` | listed in its current textures |
| `galley_front_on.png` | `starhaven:galley` | listed in its current textures |
| `galley_side.png` | `starhaven:galley` | listed in its current textures |
| `galley_top.png` | `starhaven:galley` | listed in its current textures |
| `galley_top_on.png` | `starhaven:galley` | listed in its current textures |
| `garage_console.png` | `starhaven:garage_console` | listed in its current textures |
| `garage_console_on.png` | `starhaven:garage_console` | listed in its current textures |
| `geothermal_generator_front.png` | `starhaven:geothermal_generator` | listed in its current textures |
| `geothermal_generator_front_on.png` | `starhaven:geothermal_generator` | listed in its current textures |
| `geothermal_generator_side.png` | `starhaven:geothermal_generator` | listed in its current textures |
| `geothermal_generator_top.png` | `starhaven:geothermal_generator` | listed in its current textures |
| `geyser_tap_front.png` | `starhaven:geyser_tap` | listed in its current textures |
| `geyser_tap_front_on.png` | `starhaven:geyser_tap` | listed in its current textures |
| `geyser_tap_side.png` | `starhaven:geyser_tap` | listed in its current textures |
| `geyser_tap_top.png` | `starhaven:geyser_tap` | listed in its current textures |
| `gravimetric_generator_front.png` | `starhaven:gravimetric_generator` | listed in its current textures |
| `gravimetric_generator_front_on.png` | `starhaven:gravimetric_generator` | listed in its current textures |
| `gravimetric_generator_side.png` | `starhaven:gravimetric_generator` | listed in its current textures |
| `gravimetric_generator_top.png` | `starhaven:gravimetric_generator` | listed in its current textures |
| `gravity_eddy.png` | `starhaven:gravity_eddy` | listed in its current textures |
| `gravity_eddy_active.png` | `starhaven:gravity_eddy` | listed in its current textures |
| `gravity_well_core_side.png` | `starhaven:gravity_well_core` | listed in its current textures |
| `gravity_well_core_top.png` | `starhaven:gravity_well_core` | listed in its current textures |
| `habitat_collar_side.png` | `starhaven:habitat_port` | listed in its current textures |
| `habitat_elevator_side.png` | `starhaven:habitat_elevator` | listed in its current textures |
| `habitat_elevator_top.png` | `starhaven:habitat_elevator` | listed in its current textures |
| `habitat_hull.png` | `starhaven:habitat_hull` | listed in its current textures |
| `habitat_port.png` | `starhaven:habitat_port` | listed in its current textures |
| `habitat_port_0.png` | `starhaven:habitat_port` | listed in its current textures |
| `habitat_port_1.png` | `starhaven:habitat_port` | listed in its current textures |
| `habitat_port_2.png` | `starhaven:habitat_port` | listed in its current textures |
| `habitat_port_3.png` | `starhaven:habitat_port` | listed in its current textures |
| `habitat_port_4.png` | `starhaven:habitat_port` | listed in its current textures |
| `habitat_port_5.png` | `starhaven:habitat_port` | listed in its current textures |
| `habitat_port_6.png` | `starhaven:habitat_port` | listed in its current textures |
| `habitat_port_7.png` | `starhaven:habitat_port` | listed in its current textures |
| `habitat_port_8.png` | `starhaven:habitat_port` | listed in its current textures |
| `helm_body.png` | `starhaven:helm_console` | listed in its current textures |
| `helm_screen.png` | `starhaven:helm_console` | listed in its current textures |
| `horizon_array_front.png` | `starhaven:horizon_array` | listed in its current textures |
| `horizon_array_front_on.png` | `starhaven:horizon_array` | listed in its current textures |
| `horizon_array_side.png` | `starhaven:horizon_array` | listed in its current textures |
| `horizon_array_top.png` | `starhaven:horizon_array` | listed in its current textures |
| `hub_console_front.png` | `starhaven:hub_console` | listed in its current textures |
| `hub_console_front_on.png` | `starhaven:hub_console` | listed in its current textures |
| `hub_console_side.png` | `starhaven:hub_console` | listed in its current textures |
| `hub_console_top.png` | `starhaven:hub_console` | listed in its current textures |
| `hull_breach.png` | `starhaven:hull_breach` | listed in its current textures |
| `hull_panel.png` | `starhaven:hull_panel` | listed in its current textures |
| `hydroponic_tray_rim.png` | `starhaven:hydroponic_tray` | listed in its current textures |
| `hydroponic_tray_side.png` | `starhaven:hydroponic_tray` | listed in its current textures |
| `hydroponic_tray_side_water_0.png` | `starhaven:hydroponic_tray` | listed in its current textures |
| `hydroponic_tray_side_water_1.png` | `starhaven:hydroponic_tray` | listed in its current textures |
| `hydroponic_tray_side_water_2.png` | `starhaven:hydroponic_tray` | listed in its current textures |
| `hydroponic_tray_top.png` | `starhaven:hydroponic_tray` | listed in its current textures |
| `interstellar_nav_array_front.png` | `starhaven:interstellar_nav_array` | listed in its current textures |
| `interstellar_nav_array_front_on.png` | `starhaven:interstellar_nav_array` | listed in its current textures |
| `interstellar_nav_array_side.png` | `starhaven:interstellar_nav_array` | listed in its current textures |
| `interstellar_nav_array_top.png` | `starhaven:interstellar_nav_array` | listed in its current textures |
| `lab_bench_parts.png` | `starhaven:lab_bench` | listed in its current textures |
| `lab_bench_side.png` | `starhaven:lab_bench` | listed in its current textures |
| `lab_bench_top.png` | `starhaven:lab_bench` | listed in its current textures |
| `landing_light.png` | `starhaven:landing_light` | listed in its current textures |
| `landing_pad.png` | `starhaven:landing_pad` | listed in its current textures |
| `landing_pad_marking.png` | `starhaven:landing_pad_marking` | listed in its current textures |
| `large_oxygen_storage_tank_bottom.png` | `starhaven:large_oxygen_storage_tank` | listed in its current textures |
| `large_oxygen_storage_tank_side_0.png` | `starhaven:large_oxygen_storage_tank` | listed in its current textures |
| `large_oxygen_storage_tank_side_1.png` | `starhaven:large_oxygen_storage_tank` | listed in its current textures |
| `large_oxygen_storage_tank_side_2.png` | `starhaven:large_oxygen_storage_tank` | listed in its current textures |
| `large_oxygen_storage_tank_side_3.png` | `starhaven:large_oxygen_storage_tank` | listed in its current textures |
| `large_oxygen_storage_tank_side_4.png` | `starhaven:large_oxygen_storage_tank` | listed in its current textures |
| `large_oxygen_storage_tank_top.png` | `starhaven:large_oxygen_storage_tank` | listed in its current textures |
| `leaking_reactor_core.png` | `starhaven:leaking_reactor_core` | listed in its current textures |
| `life_support_core_front.png` | `starhaven:life_support_core` | listed in its current textures |
| `life_support_core_side.png` | `starhaven:life_support_core` | listed in its current textures |
| `life_support_core_top.png` | `starhaven:life_support_core` | listed in its current textures |
| `lightning_harvester_front.png` | `starhaven:lightning_harvester` | listed in its current textures |
| `lightning_harvester_front_on.png` | `starhaven:lightning_harvester` | listed in its current textures |
| `lightning_harvester_side.png` | `starhaven:lightning_harvester` | listed in its current textures |
| `lightning_harvester_top.png` | `starhaven:lightning_harvester` | listed in its current textures |
| `locker_front.png` | `starhaven:locker` | listed in its current textures |
| `locker_side.png` | `starhaven:locker` | listed in its current textures |
| `locker_top.png` | `starhaven:locker` | listed in its current textures |
| `machine/atmosphere_controller_0.png` | `starhaven:atmosphere_controller` | listed in its current textures |
| `machine/auto_fabricator_0.png` | `starhaven:auto_fabricator` | listed in its current textures |
| `machine/auto_fabricator_1.png` | `starhaven:auto_fabricator` | listed in its current textures |
| `machine/battery_0.png` | `starhaven:battery` | listed in its current textures |
| `machine/battery_bank_0.png` | `starhaven:battery_bank` | listed in its current textures |
| `machine/crop_harvester_0.png` | `starhaven:crop_harvester` | listed in its current textures |
| `machine/display_case_0.png` | `starhaven:display_case` | listed in its current textures |
| `machine/electrolysis_bubbles.png` | `starhaven:oxygen_generator` | listed in its current textures |
| `machine/excavator_0.png` | `starhaven:excavator` | listed in its current textures |
| `machine/excavator_1.png` | `starhaven:excavator` | listed in its current textures |
| `machine/fabricator_0.png` | `starhaven:fabricator` | listed in its current textures |
| `machine/fabricator_1.png` | `starhaven:fabricator` | listed in its current textures |
| `machine/fuel_cell_generator_0.png` | `starhaven:fuel_cell_generator` | listed in its current textures |
| `machine/fusion_plasma.png` | `starhaven:fusion_reactor` | listed in its current textures |
| `machine/fusion_plasma_sheath.png` | `starhaven:fusion_reactor` | unused legacy texture of this asset (no model draws it today) |
| `machine/fusion_reactor_0.png` | `starhaven:fusion_reactor` | listed in its current textures |
| `machine/fusion_reactor_1.png` | `starhaven:fusion_reactor` | listed in its current textures |
| `machine/fusion_reactor_2.png` | `starhaven:fusion_reactor` | listed in its current textures |
| `machine/fusion_reactor_3.png` | `starhaven:fusion_reactor` | listed in its current textures |
| `machine/fusion_reactor_4.png` | `starhaven:fusion_reactor` | listed in its current textures |
| `machine/fusion_reactor_plasma_swirl.png` | `starhaven:fusion_reactor` | listed in its current textures |
| `machine/induction_furnace_0.png` | `starhaven:induction_furnace` | listed in its current textures |
| `machine/large_oxygen_storage_tank_0.png` | `starhaven:large_oxygen_storage_tank` | listed in its current textures |
| `machine/oxygen_distributor_0.png` | `starhaven:oxygen_distributor` | listed in its current textures |
| `machine/oxygen_generator_0.png` | `starhaven:oxygen_generator` | listed in its current textures |
| `machine/oxygen_generator_1.png` | `starhaven:oxygen_generator` | listed in its current textures |
| `machine/oxygen_generator_electrolysis_bubbles.png` | `starhaven:oxygen_generator` | listed in its current textures |
| `machine/oxygen_refill_station_0.png` | `starhaven:oxygen_refill_station` | listed in its current textures |
| `machine/oxygen_storage_tank_0.png` | `starhaven:oxygen_storage_tank` | listed in its current textures |
| `machine/science_desk_0.png` | `starhaven:science_desk` | listed in its current textures |
| `machine/sorting_hub_0.png` | `starhaven:sorting_hub` | listed in its current textures |
| `machine/storage_cabinet_0.png` | `starhaven:storage_cabinet` | listed in its current textures |
| `machine/storage_vault_0.png` | `starhaven:storage_vault` | listed in its current textures |
| `machine/transfer_node_0.png` | `starhaven:transfer_node` | listed in its current textures |
| `machine/wind_turbine_0.png` | `starhaven:wind_turbine` | listed in its current textures |
| `machine/wind_turbine_1.png` | `starhaven:wind_turbine` | listed in its current textures |
| `medical_station_side.png` | `starhaven:medical_station` | listed in its current textures |
| `medical_station_top.png` | `starhaven:medical_station` | listed in its current textures |
| `methane_harvester_front.png` | `starhaven:methane_harvester` | listed in its current textures |
| `methane_harvester_front_on.png` | `starhaven:methane_harvester` | listed in its current textures |
| `methane_harvester_side.png` | `starhaven:methane_harvester` | listed in its current textures |
| `methane_harvester_top.png` | `starhaven:methane_harvester` | listed in its current textures |
| `nav_table_side.png` | `starhaven:nav_table` | listed in its current textures |
| `nav_table_top.png` | `starhaven:nav_table` | listed in its current textures |
| `nebula_gas_collector_front.png` | `starhaven:nebula_gas_collector` | listed in its current textures |
| `nebula_gas_collector_front_on.png` | `starhaven:nebula_gas_collector` | listed in its current textures |
| `nebula_gas_collector_side.png` | `starhaven:nebula_gas_collector` | listed in its current textures |
| `nebula_gas_collector_top.png` | `starhaven:nebula_gas_collector` | listed in its current textures |
| `odyssey_arm_panel.png` | `starhaven:odyssey_captain_chair` | listed in its current textures |
| `odyssey_arrow.png` | `starhaven:odyssey_arrow_sign` | listed in its current textures |
| `odyssey_captain.png` | `starhaven:odyssey_captain_chair` | listed in its current textures |
| `odyssey_conduit_end.png` | `starhaven:odyssey_conduit` | listed in its current textures |
| `odyssey_conduit_side.png` | `starhaven:odyssey_conduit` | listed in its current textures |
| `odyssey_console_front.png` | `starhaven:odyssey_console` | listed in its current textures |
| `odyssey_console_side.png` | `starhaven:odyssey_console` | listed in its current textures |
| `odyssey_console_top.png` | `starhaven:odyssey_console` | listed in its current textures |
| `odyssey_counter_front.png` | `starhaven:odyssey_counter` | listed in its current textures |
| `odyssey_counter_top.png` | `starhaven:odyssey_counter` | listed in its current textures |
| `odyssey_cushion.png` | `starhaven:odyssey_sofa` | listed in its current textures |
| `odyssey_frame.png` | `starhaven:odyssey_ceiling_light` | listed in its current textures |
| `odyssey_hangar_field.png` | `starhaven:odyssey_hangar_field` | listed in its current textures |
| `odyssey_light_panel.png` | `starhaven:odyssey_ceiling_light` | listed in its current textures |
| `odyssey_light_strip.png` | `starhaven:odyssey_light_strip` | listed in its current textures |
| `odyssey_railing.png` | `starhaven:odyssey_railing` | listed in its current textures |
| `odyssey_reactor_front.png` | `starhaven:odyssey_reactor` | listed in its current textures |
| `odyssey_reactor_side.png` | `starhaven:odyssey_reactor` | listed in its current textures |
| `odyssey_reactor_top.png` | `starhaven:odyssey_reactor` | listed in its current textures |
| `odyssey_seat_shell.png` | `starhaven:odyssey_captain_chair` | listed in its current textures |
| `odyssey_sign_airlock.png` | `starhaven:odyssey_sign` | listed in its current textures |
| `odyssey_sign_back.png` | `starhaven:deck_map_terminal` | listed in its current textures |
| `odyssey_sign_bridge.png` | `starhaven:odyssey_sign` | listed in its current textures |
| `odyssey_sign_cargo.png` | `starhaven:odyssey_sign` | listed in its current textures |
| `odyssey_sign_comms.png` | `starhaven:odyssey_sign` | listed in its current textures |
| `odyssey_sign_elevator.png` | `starhaven:odyssey_sign` | listed in its current textures |
| `odyssey_sign_engineering.png` | `starhaven:odyssey_sign` | listed in its current textures |
| `odyssey_sign_fuel.png` | `starhaven:odyssey_sign` | listed in its current textures |
| `odyssey_sign_galley.png` | `starhaven:odyssey_sign` | listed in its current textures |
| `odyssey_sign_hangar.png` | `starhaven:odyssey_sign` | listed in its current textures |
| `odyssey_sign_hydroponics.png` | `starhaven:odyssey_sign` | listed in its current textures |
| `odyssey_sign_lab.png` | `starhaven:odyssey_sign` | listed in its current textures |
| `odyssey_sign_life_support.png` | `starhaven:odyssey_sign` | listed in its current textures |
| `odyssey_sign_medical.png` | `starhaven:odyssey_sign` | listed in its current textures |
| `odyssey_sign_navigation.png` | `starhaven:odyssey_sign` | listed in its current textures |
| `odyssey_sign_observation.png` | `starhaven:odyssey_sign` | listed in its current textures |
| `odyssey_sign_quarters.png` | `starhaven:odyssey_sign` | listed in its current textures |
| `odyssey_sign_reactor.png` | `starhaven:odyssey_sign` | listed in its current textures |
| `odyssey_sign_workshop.png` | `starhaven:odyssey_sign` | listed in its current textures |
| `odyssey_tank_side.png` | `starhaven:odyssey_tank` | listed in its current textures |
| `odyssey_tank_top.png` | `starhaven:odyssey_tank` | listed in its current textures |
| `odyssey_wall_panel.png` | `starhaven:deck_map_terminal` | listed in its current textures |
| `odyssey_wall_panel_dark.png` | `starhaven:odyssey_captain_chair` | listed in its current textures |
| `orbital_collector_front.png` | `starhaven:orbital_collector` | listed in its current textures |
| `orbital_collector_front_on.png` | `starhaven:orbital_collector` | listed in its current textures |
| `orbital_collector_side.png` | `starhaven:orbital_collector` | listed in its current textures |
| `orbital_collector_top.png` | `starhaven:orbital_collector` | listed in its current textures |
| `orbital_crystallizer_front.png` | `starhaven:orbital_crystallizer` | listed in its current textures |
| `orbital_crystallizer_front_on.png` | `starhaven:orbital_crystallizer` | listed in its current textures |
| `orbital_crystallizer_side.png` | `starhaven:orbital_crystallizer` | listed in its current textures |
| `orbital_crystallizer_top.png` | `starhaven:orbital_crystallizer` | listed in its current textures |
| `oxygen_distributor_front.png` | `starhaven:oxygen_distributor` | listed in its current textures |
| `oxygen_distributor_front_on.png` | `starhaven:oxygen_distributor` | listed in its current textures |
| `oxygen_distributor_side.png` | `starhaven:oxygen_distributor` | listed in its current textures |
| `oxygen_distributor_top.png` | `starhaven:oxygen_distributor` | listed in its current textures |
| `oxygen_generator_front.png` | `starhaven:oxygen_generator` | unused legacy face texture of this asset (its shaped model replaced the cube; no model draws it today) |
| `oxygen_generator_front_on.png` | `starhaven:oxygen_generator` | unused legacy face texture of this asset (its shaped model replaced the cube; no model draws it today) |
| `oxygen_generator_side.png` | `starhaven:oxygen_generator` | unused legacy face texture of this asset (its shaped model replaced the cube; no model draws it today) |
| `oxygen_generator_top.png` | `starhaven:oxygen_generator` | unused legacy face texture of this asset (its shaped model replaced the cube; no model draws it today) |
| `oxygen_pipe.png` | `starhaven:oxygen_pipe` | listed in its current textures |
| `oxygen_refill_station_front.png` | `starhaven:oxygen_refill_station` | listed in its current textures |
| `oxygen_refill_station_front_on.png` | `starhaven:oxygen_refill_station` | listed in its current textures |
| `oxygen_refill_station_side.png` | `starhaven:oxygen_refill_station` | listed in its current textures |
| `oxygen_refill_station_top.png` | `starhaven:oxygen_refill_station` | listed in its current textures |
| `oxygen_storage_tank_bottom.png` | `starhaven:oxygen_storage_tank` | listed in its current textures |
| `oxygen_storage_tank_side_0.png` | `starhaven:oxygen_storage_tank` | listed in its current textures |
| `oxygen_storage_tank_side_1.png` | `starhaven:oxygen_storage_tank` | listed in its current textures |
| `oxygen_storage_tank_side_2.png` | `starhaven:oxygen_storage_tank` | listed in its current textures |
| `oxygen_storage_tank_side_3.png` | `starhaven:oxygen_storage_tank` | listed in its current textures |
| `oxygen_storage_tank_side_4.png` | `starhaven:oxygen_storage_tank` | listed in its current textures |
| `oxygen_storage_tank_top.png` | `starhaven:oxygen_storage_tank` | listed in its current textures |
| `plasma_lattice.png` | `starhaven:plasma_lattice` | listed in its current textures |
| `plasma_lattice_active.png` | `starhaven:plasma_lattice` | listed in its current textures |
| `power_cable.png` | `starhaven:power_cable` | listed in its current textures |
| `pressure_window_frame.png` | `starhaven:pressure_window` | listed in its current textures |
| `pressure_window_pane.png` | `starhaven:pressure_window` | listed in its current textures |
| `project_console_front.png` | `starhaven:project_console` | listed in its current textures |
| `project_console_front_on.png` | `starhaven:project_console` | listed in its current textures |
| `project_console_side.png` | `starhaven:project_console` | listed in its current textures |
| `project_console_top.png` | `starhaven:project_console` | listed in its current textures |
| `regolith_processor_front.png` | `starhaven:regolith_processor` | listed in its current textures |
| `regolith_processor_front_on.png` | `starhaven:regolith_processor` | listed in its current textures |
| `regolith_processor_side.png` | `starhaven:regolith_processor` | listed in its current textures |
| `regolith_processor_top.png` | `starhaven:regolith_processor` | listed in its current textures |
| `research_station_front.png` | `starhaven:research_station` | listed in its current textures |
| `research_station_front_on.png` | `starhaven:research_station` | listed in its current textures |
| `research_station_side.png` | `starhaven:research_station` | listed in its current textures |
| `research_station_top.png` | `starhaven:research_station` | listed in its current textures |
| `shelter_core_side.png` | `starhaven:shelter_core` | listed in its current textures |
| `shelter_core_top.png` | `starhaven:shelter_core` | listed in its current textures |
| `shelter_wall.png` | `starhaven:shelter_wall` | listed in its current textures |
| `ship_log_front.png` | `starhaven:ship_log` | listed in its current textures |
| `ship_oxygen_tap_front.png` | `starhaven:ship_oxygen_tap` | listed in its current textures |
| `ship_oxygen_tap_front_on.png` | `starhaven:ship_oxygen_tap` | listed in its current textures |
| `ship_oxygen_tap_side.png` | `starhaven:ship_oxygen_tap` | listed in its current textures |
| `ship_oxygen_tap_top.png` | `starhaven:ship_oxygen_tap` | listed in its current textures |
| `ship_power_tap_front.png` | `starhaven:ship_power_tap` | listed in its current textures |
| `ship_power_tap_front_on.png` | `starhaven:ship_power_tap` | listed in its current textures |
| `ship_power_tap_side.png` | `starhaven:ship_power_tap` | listed in its current textures |
| `ship_power_tap_top.png` | `starhaven:ship_power_tap` | listed in its current textures |
| `shipyard_console_front.png` | `starhaven:shipyard_console` | listed in its current textures |
| `shipyard_console_front_on.png` | `starhaven:shipyard_console` | listed in its current textures |
| `shipyard_console_side.png` | `starhaven:shipyard_console` | listed in its current textures |
| `shipyard_console_top.png` | `starhaven:shipyard_console` | listed in its current textures |
| `signal_source.png` | `starhaven:signal_source` | listed in its current textures |
| `signal_source_active.png` | `starhaven:signal_source` | listed in its current textures |
| `solar_panel_side.png` | `starhaven:solar_panel` | listed in its current textures |
| `solar_panel_top.png` | `starhaven:solar_panel` | listed in its current textures |
| `status_display.png` | `starhaven:status_display` | listed in its current textures |
| `storm_capacitor_front_0.png` | `starhaven:storm_capacitor` | listed in its current textures |
| `storm_capacitor_front_1.png` | `starhaven:storm_capacitor` | listed in its current textures |
| `storm_capacitor_front_2.png` | `starhaven:storm_capacitor` | listed in its current textures |
| `storm_capacitor_front_3.png` | `starhaven:storm_capacitor` | listed in its current textures |
| `storm_capacitor_front_4.png` | `starhaven:storm_capacitor` | listed in its current textures |
| `storm_capacitor_side.png` | `starhaven:storm_capacitor` | listed in its current textures |
| `storm_capacitor_top.png` | `starhaven:storm_capacitor` | listed in its current textures |
| `strange_object.png` | `starhaven:strange_object` | listed in its current textures |
| `strange_object_active.png` | `starhaven:strange_object` | listed in its current textures |
| `structural_frame.png` | `starhaven:structural_frame` | listed in its current textures |
| `structural_frame_end.png` | `starhaven:structural_frame` | listed in its current textures |
| `survey_beacon.png` | `starhaven:survey_beacon` | listed in its current textures |
| `survey_scanner_front.png` | `starhaven:survey_scanner` | listed in its current textures |
| `survey_scanner_front_on.png` | `starhaven:survey_scanner` | listed in its current textures |
| `survey_scanner_side.png` | `starhaven:survey_scanner` | listed in its current textures |
| `survey_scanner_top.png` | `starhaven:survey_scanner` | listed in its current textures |
| `table.png` | `starhaven:table` | listed in its current textures |
| `table_top.png` | `starhaven:table` | listed in its current textures |
| `telescope.png` | `starhaven:telescope` | listed in its current textures |
| `tidal_buoy.png` | `starhaven:tidal_buoy` | listed in its current textures |
| `tidal_generator_front.png` | `starhaven:tidal_generator` | listed in its current textures |
| `tidal_generator_front_on.png` | `starhaven:tidal_generator` | listed in its current textures |
| `tidal_generator_side.png` | `starhaven:tidal_generator` | listed in its current textures |
| `tidal_generator_top.png` | `starhaven:tidal_generator` | listed in its current textures |
| `umbra_stone.png` | `starhaven:gravity_well_core` | listed in its current textures |
| `updraft_turbine_front.png` | `starhaven:updraft_turbine` | listed in its current textures |
| `updraft_turbine_front_on.png` | `starhaven:updraft_turbine` | listed in its current textures |
| `updraft_turbine_side.png` | `starhaven:updraft_turbine` | listed in its current textures |
| `updraft_turbine_top.png` | `starhaven:updraft_turbine` | listed in its current textures |
| `vehicle_charging_pad_side.png` | `starhaven:vehicle_charging_pad` | listed in its current textures |
| `vehicle_charging_pad_top.png` | `starhaven:vehicle_charging_pad` | listed in its current textures |
| `vehicle_charging_pad_top_on.png` | `starhaven:vehicle_charging_pad` | listed in its current textures |
| `vent_generator_front.png` | `starhaven:vent_generator` | listed in its current textures |
| `vent_generator_front_on.png` | `starhaven:vent_generator` | listed in its current textures |
| `vent_generator_side.png` | `starhaven:vent_generator` | listed in its current textures |
| `vent_generator_top.png` | `starhaven:vent_generator` | listed in its current textures |
| `vessel_floor.png` | `starhaven:vessel_floor` | listed in its current textures |
| `vessel_hatch.png` | `starhaven:vessel_hatch` | listed in its current textures |
| `vessel_hull.png` | `starhaven:vessel_hatch` | listed in its current textures |
| `vessel_light.png` | `starhaven:vessel_light` | listed in its current textures |
| `vessel_window.png` | `starhaven:vessel_window` | listed in its current textures |
| `wall_lamp.png` | `starhaven:wall_lamp` | listed in its current textures |
| `water_extractor_front.png` | `starhaven:water_extractor` | listed in its current textures |
| `water_extractor_front_on.png` | `starhaven:water_extractor` | listed in its current textures |
| `water_extractor_side.png` | `starhaven:water_extractor` | listed in its current textures |
| `water_extractor_top.png` | `starhaven:water_extractor` | listed in its current textures |
| `wave_generator_front.png` | `starhaven:wave_generator` | listed in its current textures |
| `wave_generator_front_on.png` | `starhaven:wave_generator` | listed in its current textures |
| `wave_generator_side.png` | `starhaven:wave_generator` | listed in its current textures |
| `wave_generator_top.png` | `starhaven:wave_generator` | listed in its current textures |
| `wind_turbine_front.png` | `starhaven:wind_turbine` | unused legacy face texture of this asset (its shaped model replaced the cube; no model draws it today) |
| `wind_turbine_front_on.png` | `starhaven:wind_turbine` | unused legacy face texture of this asset (its shaped model replaced the cube; no model draws it today) |
| `wind_turbine_side.png` | `starhaven:wind_turbine` | unused legacy face texture of this asset (its shaped model replaced the cube; no model draws it today) |
| `wind_turbine_top.png` | `starhaven:wind_turbine` | unused legacy face texture of this asset (its shaped model replaced the cube; no model draws it today) |

## Not in these batches

Other texture folders (not block textures; counts of PNGs today): `textures/entity/` 120 (creature, vehicle, ship and guardian sheets (covered by their own model assets)); `textures/environment/` 83 (sky bodies, nebulae, clouds, rings (high-resolution celestial textures: out of scope by the art rules)); `textures/gui/` 83 (screens, buttons and HUD (made by tools/art/generate_gui.py; a separate GUI workstream)); `textures/item/` 240 (inventory icons (16 x 16; equipment icons are in the equipment specs, the rest are not yet assets)); `textures/mob_effect/` 3 (status effect icons); `textures/models/` 14 (armour layers (covered by the armour assets)).
