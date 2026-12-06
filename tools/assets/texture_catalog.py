"""Hand-written catalogue of Starhaven's block textures for the external asset author (read by texture_assets.py).

What the game files cannot say lives here: what each block *is*, where the player meets it, how much of the landscape
it covers, what it must read well with, what is wrong with it today, and the mood and palette of each world. The
faces, file names, sizes, alpha class and animation of every texture are read from the game by texture_assets.py.

* ``WORLDS`` — one entry per world/system/family; becomes the shared palette block of TEXTURE_SPECIFICATIONS.md that
  every brief of that world carries (``<!-- batch:shared:start scope=world_<key> -->``).
* ``BATCHES`` — the hand-over order (what the player sees most first: the Moon, which the player named, then Mars …),
  notes for each batch and the in-game screenshots attached to it.
* ``ASSETS`` — one entry per block that owns textures (spoiler blocks are in
  docs/spoilers/assets/texture_catalog_spoilers.json, never here).
* ``OWNER`` — which block owns a texture several blocks share; ``LEGACY`` — unused textures of other assets.

Public text only: nothing here may describe ancient ruins' secrets (docs/STAGE7_PLAN.md spoiler policy).
"""

PLAYER_REQUEST = ('remake all the block textures in the mod not just tech all the textures like the moon and all that')
PLAYER_REQUEST_DATE = '2026-12-06'

OWNER = {
    'habitat_ceiling': 'habitat_roof',
    'habitat_panel': 'habitat_wall_panel',
    'odyssey_ceiling': 'odyssey_hull',
}
LEGACY = {'machine/fusion_plasma_sheath': 'starhaven:fusion_reactor'}

# ------------------------------------------------------------------------------------------------ worlds
# palette: (role, hex) — the target ramp for that world; a texture of the world draws its colours from these ramps
# (plus 1-2 accent colours of its own). Taken from the sky profiles (assets/starhaven/skies/<world>.json), the biome
# fog/water colours in data/starhaven/worldgen/biome and the world documents.

WORLDS = {
    'moon': dict(
        title='The Moon', system='Sol (Earth\'s Moon)',
        mood='Stark, silent, airless. A black sky with every star, a big blue Earth hanging over the horizon, hard '
             'white sunlight and pitch-black shadows. The ground is the only colour: grey on grey. It must feel like '
             'the photographs — fine powder over rock, crater rims, boot-print-soft dust — and still feel like '
             'Minecraft blocks.',
        palette=[('highland regolith (light, warm grey)', 'b9b6ae'), ('regolith mid', '9d9a93'),
                 ('regolith shadow', '7b7973'), ('mare basalt (dark, cool grey)', '4f5257'),
                 ('basalt deep', '35383d'), ('anorthosite (bright, chalky)', 'd9d6cf'),
                 ('ice (cold blue-white, in shadowed craters only)', 'cfe3f0')],
        rules='Almost no hue: warm grey for highlands, cool grey for maria. Contrast comes from value, not colour. '
              'Craters and pebbles are drawn as tiny lit-rim + shadow pairs lit from the top-left, never as dots of '
              'a second colour. Under the black sky the regolith is the brightest thing in view: keep it a little '
              'below white so the Earth, the base and the player stay readable on it.',
        screenshots=['docs/screenshots/14_moon_terrain.jpg', 'docs/screenshots/12_moon_landed.jpg',
                     'docs/screenshots/stage7_geology/geo_moon_lava_tube.jpg',
                     'docs/screenshots/stage7_geology/geo_moon_ilmenite_outcrop.jpg']),
    'mars': dict(
        title='Mars', system='Sol',
        mood='The rust world. Dusty rose-orange days fading to butterscotch at the horizon, cold blue sunsets, dust '
             'storms that swallow the sky. Six regions: plains, canyons (layered walls), highlands, polar caps, '
             'volcanic fields and dust basins. It should feel dry, old and wind-worked.',
        palette=[('dust (butterscotch)', 'd49a6a'), ('regolith (rust orange)', 'b5643a'),
                 ('regolith shadow', '8a4428'), ('rock (red-brown)', '6e3a2a'), ('basalt (warm black)', '2e2624'),
                 ('sediment (ochre bands)', 'c88a4a'), ('polar ice (dusty white)', 'eef2f4'),
                 ('cinder glow (sparingly)', 'f08a24')],
        rules='Every Mars block shares one rust family; difference is value and texture, not hue jumps. Dust is the '
              'softest surface (fine ripples), regolith grittier, rock blockier, basalt darkest. Layered sediment '
              'reads as horizontal strata from far away (canyon walls). Ice is the only cold colour and still '
              'carries some rust dust.',
        screenshots=['docs/screenshots/stage3_5/terrain_plains.jpg', 'docs/screenshots/stage3_5/terrain_canyons.jpg',
                     'docs/screenshots/stage3_5/terrain_polar.jpg', 'docs/screenshots/stage3_5/terrain_volcanic.jpg']),
    'mercury': dict(
        title='Mercury', system='Sol',
        mood='A scorched, airless world under a Sun three times the size of Mars\'. Dark grey-brown ground, harsher '
             'and darker than the Moon, glinting with glassy melt; the bright blue-white "hollows" are strange pale '
             'patches in crater floors.',
        palette=[('regolith (dark brown-grey)', '4a443e'), ('regolith lit', '6a6258'), ('rock (charcoal)', '2f2c2a'),
                 ('hollows (blue-white)', 'd6e8f2'), ('impact glass (bottle green)', '1f4a36'),
                 ('glint', 'f2f0e8')],
        rules='Darker and browner than the Moon so the two never look alike. Glints are rare single lit texels on '
              'rock, not stars on every block.',
        screenshots=['docs/screenshots/stage4/s4_mercury_day.jpg', 'docs/screenshots/stage4/s4_mercury_site.jpg',
                     'docs/screenshots/stage7_geology/geo_mercury_hollows_cavern.jpg',
                     'docs/screenshots/stage7_geology/geo_mercury_melt_sheet.jpg']),
    'venus': dict(
        title='Venus', system='Sol',
        mood='Crushing heat under an amber overcast that never shows a star; nights lit by the dull red glow of the '
             'ground. Rust-brown regolith, cracked basalt plains with glowing seams, folded "tessera" highlands and '
             'bright sulfur crusts around fumaroles.',
        palette=[('regolith (burnt sienna)', '6b3418'), ('regolith lit', '8c4a22'), ('basalt (smoky black)', '2a2220'),
                 ('heat seam (sparingly)', 'e0601e'), ('tessera (folded tan-grey)', '8a7a62'),
                 ('sulfur (mustard)', 'd8b432')],
        rules='Everything sits in the amber light: avoid cold greys. The glow in basalt seams is a thin accent, not a '
              'pattern that tiles as a grid.',
        screenshots=['docs/screenshots/stage4/s4_venus_day.jpg', 'docs/screenshots/stage4/s4_venus_dusk.jpg',
                     'docs/screenshots/stage7_geology/geo_venus_fumarole.jpg',
                     'docs/screenshots/stage7_geology/geo_venus_lava_tube.jpg']),
    'asteroid_belt': dict(
        title='Asteroid belt and Saturn\'s rings', system='Sol (orbits)',
        mood='Rocks drifting in black space under the densest starfield: dark carbon chunks, glinting nickel-iron, '
             'dirty ice. Saturn\'s rings are clean bright water ice. Seen as floating islands from every side.',
        palette=[('carbonaceous rock (near-black brown)', '2b2723'), ('rock lit', '4a443c'),
                 ('nickel-iron (blue steel)', '7d848c'), ('iron glint', 'c8d0d8'), ('dirty ice', '8fa6b8'),
                 ('ring ice (clean)', 'e6f2fa')],
        rules='Floating chunks are seen from below and the side as often as from above: every face must work '
              'without a "top" (all-sided textures).',
        screenshots=['docs/screenshots/stage4/s4_belt_field.jpg', 'docs/screenshots/stage4/s4_belt_site.jpg',
                     'docs/screenshots/stage4/s4_saturn_orbit_rings.jpg']),
    'europa': dict(
        title='Europa', system='Sol (Jupiter)',
        mood='A cracked ice shell under black sky with Jupiter huge overhead; below the ice, a dark ocean with '
             'hydrothermal vents. Surface: cream-white ice with brown "lineae" cracks and chaos terrain.',
        palette=[('ice (cream white)', 'efe8da'), ('ice shadow', 'cfc4b0'), ('lineae (red-brown)', '9a5a3a'),
                 ('frost (blue white)', 'f6f9fc'), ('ocean silt (deep navy)', '18242e'),
                 ('vent rock (black)', '1a1614'), ('vent glow (sparingly)', 'f0a030')],
        rules='Surface ice is warm cream (Europa\'s real tint), not pale blue, so it never looks like Enceladus. '
              'The ocean floor is dark and readable only by the vents\' light.',
        screenshots=['docs/screenshots/stage4/s4_europa_plains.jpg', 'docs/screenshots/stage4/s4_europa_vents.jpg',
                     'docs/screenshots/stage7_geology/geo_europa_chaos_rafts.jpg']),
    'titan': dict(
        title='Titan', system='Sol (Saturn)',
        mood='Amber haze, no stars, Saturn a pale ghost; methane rain and lakes. Ground of water ice "bedrock" '
             'under brown-orange tholin sand dunes; dark, still methane lakes.',
        palette=[('tholin sand (orange-brown)', '7a4220'), ('tholin lit', '9a5a2c'),
                 ('bedrock ice (blue-grey in amber light)', '3c4c5c'), ('pebbles (pale ice)', 'cfc6b8'),
                 ('liquid methane (black-brown)', '1c140c')],
        rules='Under the amber sky, keep the ice slate-blue but muted so the scene stays warm.',
        screenshots=['docs/screenshots/stage4/s4_titan_dunes.jpg', 'docs/screenshots/stage4/s4_titan_site.jpg',
                     'docs/screenshots/stage7_geology/geo_titan_methane_cave.jpg']),
    'enceladus': dict(
        title='Enceladus', system='Sol (Saturn)',
        mood='Blinding white ice under a black sky, Saturn enormous overhead; blue "tiger stripe" rifts at the south '
             'pole with geysers that throw plumes into space.',
        palette=[('snow (blinding white)', 'f8fbfd'), ('snow shadow', 'd8e6ef'), ('ice (pale blue)', 'b8d6ea'),
                 ('tiger stripe (deep blue)', '1f4c8a'), ('stripe shadow', '102a50'), ('plume crystal (violet glint)', 'b8a8f0')],
        rules='The whitest world in the game: keep shading cool and very soft so snowfields do not look grey.',
        screenshots=['docs/screenshots/stage4/s4_enceladus_saturn.jpg', 'docs/screenshots/stage4/s4_enceladus_site.jpg',
                     'docs/screenshots/stage7_geology/geo_enceladus_plume_frost.jpg',
                     'docs/screenshots/stage7_geology/geo_enceladus_penitentes.jpg']),
    'viridia': dict(
        title='Viridia', system='Halcyon',
        mood='The first breathable alien world: a teal sky fading to mint, warm orange-white sun, gold sunsets. '
             'Jungle, highlands and spore hollows of giant parasol fungi. Lush but clearly not Earth: teal and '
             'violet instead of grass green and dirt brown.',
        palette=[('turf (teal)', '2fa58f'), ('turf lit', '5fd0b4'), ('loam (plum)', '4a2a3e'), ('loam shadow', '32202e'),
                 ('stone (sage grey)', '7c8a84'), ('glow (cyan accents)', '6fe8e0'), ('gold (sun, sparingly)', 'e8c25a')],
        rules='Teal turf over plum soil is Viridia\'s signature: no Earth green, no brown dirt. Glowing flora uses '
              'cyan; the parasol fungi bring violet and cream.',
        screenshots=['docs/screenshots/stage5_halcyon/halcyon_viridia_day.jpg',
                     'docs/screenshots/stage5_halcyon/halcyon_viridia_night.jpg',
                     'docs/screenshots/stage7_geology/geo_viridia_groves.jpg']),
    'aetheris': dict(
        title='Aetheris', system='Halcyon',
        mood='Floating islands high above a luminous lilac-and-gold cloud sea; a deep blue-violet sky with stars by '
             'day. Light, airy, pastel.',
        palette=[('skystone (lilac grey)', 'b0a8c8'), ('skystone shadow', '857ca0'), ('turf (sky blue)', '6aa4d8'),
                 ('turf lit', '9cc8f0'), ('aether crystal (pale gold)', 'f0dc8c'), ('moss (powder blue)', '9cc4ee')],
        rules='Islands are seen from below: skystone undersides matter as much as the tops.',
        screenshots=['docs/screenshots/stage5_halcyon/halcyon_aetheris_day.jpg',
                     'docs/screenshots/stage5_halcyon/halcyon_aetheris_below.jpg']),
    'vulkar': dict(
        title='Vulkar', system='Halcyon',
        mood='A volcanic world under an ember-red haze, Halcyon huge and dim through the ash. Ash wastes, basalt '
             'plains, lava rifts.',
        palette=[('ash (warm dark grey)', '4a423e'), ('ash lit', '6a605a'), ('basalt (black)', '211c1c'),
                 ('basalt lit', '3a3232'), ('ember (sparingly)', 'f06a20'), ('ember moss glow', 'ff9030')],
        rules='Darker and redder than Venus; embers are rare points of light that read at night.',
        screenshots=['docs/screenshots/stage5_halcyon/halcyon_vulkar_day.jpg',
                     'docs/screenshots/stage5_halcyon/halcyon_vulkar_night.jpg',
                     'docs/screenshots/stage7_geology/geo_vulkar_basalt_columns.jpg']),
    'neridia': dict(
        title='Neridia', system='Halcyon',
        mood='An ocean world of island chains and reefs under a warm, humid, pale blue-green sky; strong tides. '
             'Lilac sand beaches, dark basalt sea floor, turquoise reefs.',
        palette=[('sand (lilac grey)', 'b4a8c4'), ('sand shadow', '8c80a0'), ('basalt (green-black)', '1c2824'),
                 ('reefstone (turquoise)', '8cd8c8'), ('glowcoral (bright blue)', '3ab0f0'), ('seep foam (white)', 'eef4f6')],
        rules='Water colour (biome water 1f6fb8 isles, 2a9fc2 reefs, 15457a deep) tints everything seen under water: '
              'test sea-floor blocks against blue.',
        screenshots=['docs/screenshots/stage5_halcyon/halcyon_neridia_day.jpg',
                     'docs/screenshots/stage5_halcyon/halcyon_neridia_dusk.jpg']),
    'aurora': dict(
        title='Aurora', system='Elysian',
        mood='The garden world: a soft blue-green sky, white cloud streets, giant glowwood forests with luminous teal '
             'canopies, prism meadows and misty vales; every night a green-cyan aurora.',
        palette=[('turf (deep green)', '2f8a4a'), ('turf lit', '58b86a'), ('soil (dark plum-brown)', '3a2a30'),
                 ('stone (green-grey)', '2e3a36'), ('stone veins (pale mint)', 'c8f0dc'),
                 ('glow teal', '5fe0c8'), ('glowwood bark (blue-violet)', '3a3a7a')],
        rules='Richer and greener than Viridia; the glow colours (teal, mint, magenta duskbloom) are what makes the '
              'night forest special — keep them for glowing blocks only.',
        screenshots=['docs/screenshots/stage6_elysian/elysian_aurora_1_forest_day.jpg',
                     'docs/screenshots/stage6_elysian/elysian_aurora_4_night_forest.jpg',
                     'docs/screenshots/stage6_elysian/elysian_aurora_2_vale.jpg']),
    'zephyria': dict(
        title='Zephyria', system='Elysian',
        mood='High and clear: floating landmasses over cloud banks, mint-and-gold meadows, waterfalls off the rims, '
             'rose-cream horizons and long rose sunsets.',
        palette=[('turf (mint)', '6ac08a'), ('turf gold', 'd8c86a'), ('soil (rose)', '9a6a64'),
                 ('stone (pale banded)', 'd8c8b0'), ('stone band (lavender)', 'a898c0'), ('aerolith (foam blue-white)', 'd8e8f4'),
                 ('cloud (white)', 'f4f6fa')],
        rules='Pastel and airy: values high, contrast low. The landmasses are seen from below too.',
        screenshots=['docs/screenshots/stage6_elysian/elysian_zephyria_1_meadow_day.jpg',
                     'docs/screenshots/stage6_elysian/elysian_zephyria_2_rim_and_falls.jpg',
                     'docs/screenshots/stage6_elysian/elysian_zephyria_3_valley_below.jpg']),
    'pelagia': dict(
        title='Pelagia', system='Elysian',
        mood='A tropical ocean world: deep blue sky, turquoise lagoons, coral-white beaches, volcanic islands with '
             'dark soil and green-grey tuff, sunlit reefs of gold coral.',
        palette=[('sand (coral white)', 'ecdcc4'), ('sand shadow', 'cdb89c'), ('tuff (green-grey)', '6a7a68'),
                 ('soil (volcanic brown-black)', '3a2c22'), ('coralstone (pale limestone)', 'efe6da'),
                 ('lagoon (turquoise)', '3ae6d6'), ('coral gold', 'f0a83a')],
        rules='Bright and sunny; shadows warm. Under-water blocks are seen through turquoise water.',
        screenshots=['docs/screenshots/stage6_elysian/elysian_pelagia_1_island_day.jpg',
                     'docs/screenshots/stage6_elysian/elysian_pelagia_2_lagoon_from_above.jpg',
                     'docs/screenshots/stage6_elysian/elysian_pelagia_3_reef_underwater.jpg']),
    'ferrus': dict(
        title='Ferrus', system='Obsidian',
        mood='Thin cold air full of iron dust: a dark rusty-brown sky, ochre horizon, ember-orange star. Rust dunes, '
             'dark iron plains, banded iron mountains with silver glints.',
        palette=[('rock (dark iron brown)', '3a2a22'), ('rock lit', '5a4234'), ('rust sand', 'b0562a'),
                 ('rust shadow', '7a3418'), ('ironstone (banded grey)', '6a6e74'), ('metal glint', 'c8ccd2'),
                 ('magnetite (blue-black)', '1a1a2a')],
        rules='Iron everywhere: rust oranges and steel greys. Glints are what makes it metallic — few, deliberate, '
              'on lit edges.',
        screenshots=['docs/screenshots/stage6_obsidian/o_ferrus_wide.jpg',
                     'docs/screenshots/stage6_obsidian/o_ferrus_plains.jpg',
                     'docs/screenshots/stage6_obsidian/o_ferrus_formation.jpg']),
    'tempest': dict(
        title='Tempest', system='Obsidian',
        mood='Under a permanent storm deck: slate-blue sky, dark billows, rain-grey haze, lightning. Wind-combed blue '
             'grass plains, grey stone, copper-veined spires, lightning-fused glass.',
        palette=[('turf (storm blue-green)', '2e5a5a'), ('turf lit', '4a8080'), ('stone (slate grey)', '5a606a'),
                 ('stone shadow', '3a4048'), ('copper vein', 'c87a3a'), ('fulgurite (sand + white glass)', 'c8b48a'),
                 ('static spark (sparingly)', 'a8e0ff')],
        rules='Cold, desaturated, wet. The only warm colour is the copper in spire rock.',
        screenshots=['docs/screenshots/stage6_obsidian/o_tempest_plains.jpg',
                     'docs/screenshots/stage6_obsidian/o_tempest_wide.jpg',
                     'docs/screenshots/stage6_obsidian/o_tempest_spire.jpg']),
    'infernum': dict(
        title='Infernum', system='Obsidian',
        mood='Close to its star: a smoky red-black sky, the horizon glowing orange, a huge fierce sun, ash drifting. '
             'Basalt, pyroclast gravel and magma fissures.',
        palette=[('basalt (black)', '1e1a1c'), ('basalt lit', '3a3236'), ('pyroclast (brown-black)', '2e2420'),
                 ('magma (orange)', 'f08a24'), ('magma hot (yellow)', 'ffd060'), ('crust (dark red)', '6a2010')],
        rules='The darkest world surface in the game; light comes from magma only.',
        screenshots=['docs/screenshots/stage6_obsidian/o_infernum_wide.jpg',
                     'docs/screenshots/stage6_obsidian/o_infernum_fissure.jpg',
                     'docs/screenshots/stage6_obsidian/o_infernum_night.jpg']),
    'noctis': dict(
        title='Noctis', system='Nyx',
        mood='Tidally locked, in an eternal late dusk: a deep indigo sky full of stars, the Veil nebula, a teal-violet '
             'aurora, a violet-rose afterglow on one side. Gloomwood forests, fungal reaches of giant glowing '
             'lumicaps, lumen valleys of glowing lakes.',
        palette=[('moss (deep violet)', '2a2050'), ('moss lit', '4a3a80'), ('soil (black-plum)', '1c1424'),
                 ('stone (indigo grey)', '2e2c40'), ('glow cyan', '5fe8e8'), ('glow magenta', 'e05ad0'),
                 ('lumicap (pale teal glow)', 'a8f0e8')],
        rules='Everything dark and violet so the glowing flora carries the scene; glowing texels are bright and '
              'saturated (they are the light sources at night).',
        screenshots=['docs/screenshots/stage6_nyx/nyx_noctis_lumen_valley.png',
                     'docs/screenshots/stage6_nyx/nyx_noctis_fungal_reach.png',
                     'docs/screenshots/stage6_nyx/nyx_noctis_landing.png']),
    'glacius': dict(
        title='Glacius', system='Nyx',
        mood='Thin cold air under a dim violet star: washed pale blue sky, frozen plains, ice peaks, geothermal vales '
             'with steaming lava pools, crystal caverns.',
        palette=[('snow (lilac white)', 'eef0f8'), ('snow shadow', 'c8cce0'), ('glacial ice (blue)', '8cc0e8'),
                 ('deep ice (dark blue)', '1e3c7a'), ('rock (cold grey)', '5a6070'), ('geothermal (warm brown + lava)', '5a3a24'),
                 ('rime crystal (cyan glow)', '9ef0ff')],
        rules='Cold blues with a violet cast (the star); the geothermal vales are the only warm patches.',
        screenshots=['docs/screenshots/stage6_nyx/nyx_glacius_day.png',
                     'docs/screenshots/stage6_nyx/nyx_glacius_geothermal.png',
                     'docs/screenshots/stage6_nyx/nyx_glacius_ice_cave.png']),
    'umbra': dict(
        title='Umbra', system='Nyx',
        mood='Airless and dark: black sky by day and night, Nyx a hard violet point. Dark dust plains, rift valleys, '
             'drift fields of floating rocks and violet graviton crystals in bent gravity.',
        palette=[('regolith (violet-black)', '24202c'), ('regolith lit', '3a3446'), ('drift moss glow (faint teal)', '4ac8b0'),
                 ('graviton crystal (violet)', 'a05aff'), ('thistle grey', '6a6878')],
        rules='A dark world that must still read: values a step above pure black, cool violet cast.',
        screenshots=['docs/screenshots/stage6_nyx/nyx_umbra_landing.png', 'docs/screenshots/stage6_nyx/nyx_umbra_rift.png',
                     'docs/screenshots/stage6_nyx/nyx_umbra_gravity_well.png']),
    'deep_space': dict(
        title='Derelicts, stations and wreck salvage', system='deep space (all systems)',
        mood='Things people built and lost: derelict ships and stations in the dark between stars, an old outer-belt '
             'graveyard, abandoned sites on many worlds. Same engineering language as the player\'s own white '
             'habitat panels — but old, dark, scorched, rusted, scoured. The Ember Nebula glows red around one field.',
        palette=[('derelict plating (cold graphite)', '2e343c'), ('plating lit', '4a525c'), ('old white panel', 'c8ccc8'),
                 ('grime', '8a8470'), ('rust', '8a3a1a'), ('scorch (black-brown)', '1e1a18'),
                 ('livery orange (faded)', 'c86a2a'), ('ember rock glow', 'e0602a')],
        rules='Panels tile as a deliberate grid (they are plates): seams on the block edges, damage in a few places '
              'so a wall of them does not repeat the same dent every block.',
        screenshots=['docs/screenshots/stage6_deepspace/deepspace_brightwater_exterior.png',
                     'docs/screenshots/stage6_deepspace/deepspace_station_exterior.png',
                     'docs/screenshots/stage2/20_abandoned_outpost.jpg',
                     'docs/screenshots/stage6_deepspace/deepspace_nebula_sky.png']),
    'habitat': dict(
        title='Habitats and construction', system='the player\'s bases (every world)',
        mood='Home. The white habitat modules the player builds on every world (walls, roofs, ribs, floors, windows, '
             'domes, port collars) and the construction blocks around them. Clean white-panel sci-fi in the '
             'machine style: white enamel, graphite frames, teal life-support tags, lit panels. It must look '
             'welcoming inside and engineered outside, and sit well next to the machines.',
        palette=[('enamel (white)', 'e3e8eb'), ('enamel lit', 'f8fafb'), ('enamel shade', 'c8d0d6'),
                 ('line', '9ba6af'), ('graphite', '2d3239'), ('teal tag', '2bb3a8'), ('light panel (warm white)', 'fff4d8'),
                 ('hazard yellow', 'f2c53d')],
        rules='Use the machine material ramps of TECHNICAL_STANDARDS §4 exactly, so a habitat and the machines in it '
              'are one family. Panels tile as a grid on purpose (seams on the block edges); interior floors are '
              'calmer than walls.',
        screenshots=['docs/screenshots/stage7_habitats/base_exterior.png',
                     'docs/screenshots/stage7_habitats/interior_quarters.png',
                     'docs/screenshots/stage3_5/m_25_habitat_interior.jpg',
                     'docs/screenshots/15_moon_base.jpg']),
    'odyssey': dict(
        title='The Odyssey (interior decor)', system='the expedition flagship',
        mood='The capital ship the player lives on: warmer and more refined than a habitat — navy and white with a '
             'teal pinstripe, warm pale floor tiles in living areas, carpet in quarters, grates and hazard edges in '
             'the hangar and engineering. It should feel like a ship with a crew, not a station.',
        palette=[('hull white', 'e8ecee'), ('hull shade', 'c4ccd2'), ('navy band', '1e2c4a'), ('teal pinstripe', '3ac0b0'),
                 ('floor tile (warm pale)', 'e8e0d0'), ('carpet (navy)', '24304e'), ('grate graphite', '2d3239'),
                 ('hazard yellow', 'f2c53d')],
        rules='Same material ramps as the habitats and machines (TECHNICAL_STANDARDS §4) plus the navy/teal livery. '
              'Decks are seen across long corridors: seams align on block edges, no busy centre motif.',
        screenshots=['docs/screenshots/stage6_odyssey/odyssey_corridor_upper.jpg',
                     'docs/screenshots/stage6_odyssey/odyssey_hangar_floor.jpg',
                     'docs/screenshots/stage6_odyssey/live_galley.jpg',
                     'docs/screenshots/stage6_odyssey/live_bridge_stations.jpg']),
    'ores': dict(
        title='Planet ores (one family)', system='every world',
        mood='Every world hides the vanilla resources (iron, copper, gold, redstone, lapis, emerald, diamond, coal) in '
             'its own host rock, plus its own minerals (ilmenite, hematite, iridium, rhenium, ferrite, infernite, '
             'vent sulfides, abyssal nodules, aether crystal). A player must recognise "that is gold" on any world '
             'at a glance, and "that is Venus rock" too.',
        palette=[('iron (pink-beige)', 'd8af93'), ('copper (orange + verdigris)', 'e0804a'), ('gold (yellow)', 'f8d038'),
                 ('redstone (red, slightly glowing)', 'e02818'), ('lapis (deep blue)', '2a50c8'),
                 ('emerald (green)', '3ad86a'), ('diamond (cyan)', '6ae8e0'), ('coal (black, glossy)', '1c1c1c')],
        rules='Family rules: (1) the host rock texels are **exactly** that world\'s rock texture (from its own batch), '
              'so an ore block sits in a wall of its host without a seam; (2) each resource has **one** mineral '
              'shape language across all worlds (iron = rounded nuggets, copper = branching veins with verdigris, '
              'gold = bright flecks and nuggets, redstone = glowing dots, lapis = flat chips, emerald = faceted '
              'crystals, diamond = faceted cyan gems, coal = glossy black lumps) in that resource\'s vanilla-like '
              'colour, so it is recognised anywhere; (3) the layout of the mineral differs between worlds (do not '
              'stamp the same pattern into every host); (4) 3-5 mineral clusters, each with a lit top-left rim and a '
              'dark outline so it reads at 10 blocks; (5) Starhaven\'s own minerals get their own shape and colour, '
              'never a recolour of a vanilla one.',
        screenshots=['docs/screenshots/stage7_geology/geo_moon_ilmenite_outcrop.jpg',
                     'docs/screenshots/stage7_geology/geo_mars_hematite_bed.jpg',
                     'docs/screenshots/stage6_obsidian/o_ferrus_lode.jpg']),
}

# ------------------------------------------------------------------------------------------------ batches
# (name, title, worlds, priority, notes, attachments). Order = hand-over order.

BATCHES = [
    dict(name='t01_moon', title='The Moon', worlds=['moon'],
         notes='The Moon is the first world every player lands on and the one the player named. This batch is the '
               '**pilot of the block-texture format**: five blocks, so the look of Starhaven terrain is agreed before '
               'the other worlds follow. Today the Moon reads as flat plastic: the regolith is one pale grey with '
               'the same three crater dots on every block (see `14_moon_terrain.jpg`: whole crater rims become one '
               'grey sheet, only ambient occlusion shows the terraces), the rock looks like cobblestone in a grid, '
               'and the ice is a stamped crystal pattern. Aim: a real lunar surface — powdery highland regolith '
               'with soft micro-craters and pebbles, darker cool maria basalt, chunky grey rock with fractures, '
               'bright anorthosite, and ice that looks like frost in rock, not crystals on a tile. The Moon\'s ores '
               '(`moon_iron_ore`, `moon_copper_ore`, `ilmenite_ore`) follow in `t08_ores_sol` on top of your new '
               '`lunar_rock`.'),
    dict(name='t02_mars', title='Mars', worlds=['mars'],
         notes='Mars is the second world and the first big one (six regions). Today its blocks are clean but plain: '
               'flat dust with faint stripes, a regolith side whose horizontal bands show as stripes when stacked, '
               'basalt that looks like brick columns, ice that looks like a stamped decal. Aim: wind-worked dust '
               'ripples, gritty rust regolith, blocky red rock, warm-black basalt, canyon walls of layered sediment '
               'that read as strata from far away, and polar ice dusted with rust. `mars_dust` and '
               '`layered_sediment` have **two** random variants each: make them differ in detail but not in '
               'brightness, so fields do not checkerboard.'),
    dict(name='t03_habitats', title='Habitats and construction blocks', worlds=['habitat'],
         notes='These are the walls, roofs, floors and windows of the player\'s home on every world, so after the Moon '
               'and Mars they are what the player looks at most. The habitat modules are built by the Habitat '
               'Builder from these blocks (the shapes are fixed models; you only remake their textures). They must '
               'match the new machine look (white enamel, graphite, teal tags; TECHNICAL_STANDARDS §4) because the '
               'machines stand inside them. Several textures are shared by several blocks (see "also used by").'),
    dict(name='t04_mercury_venus', title='Mercury and Venus', worlds=['mercury', 'venus'],
         notes='Two inner worlds the player visits early in Stage 4. Mercury must never be mistaken for the Moon '
               '(darker, browner, glassier); Venus is hot rust and black basalt under amber light. Today Mercury\'s '
               'regolith top is a field of identical dark pits, Venus regolith repeats the same cracked tile, the '
               'basalt glow seams form a perfect grid when tiled and the sulfur crust is a flat yellow stamp.'),
    dict(name='t05_asteroids_rings', title='Asteroid belt and Saturn\'s rings', worlds=['asteroid_belt'],
         notes='Floating rock and ice chunks seen from every side. Today the carbonaceous rock is speckle on black, '
               'nickel-iron is a diagonal check that shows a grid, ice is a stripe stamp.'),
    dict(name='t06_europa', title='Europa', worlds=['europa'],
         notes='The cracked ice shell and the ocean floor under it. Today the chaos ice is a diagonal stripe that '
               'tiles into a barber pole, and the vent tops are a big orange sun stamped in the middle of every '
               'block (unreadable in a field of vents).'),
    dict(name='t07_titan_enceladus', title='Titan and Enceladus', worlds=['titan', 'enceladus'],
         notes='Saturn\'s two moons: amber dunes and methane lakes; blinding snow and blue tiger stripes. Today the '
               'tiger-stripe ice and geyser vents tile into a regular pattern of dashes and holes, and the methane '
               'liquid side shows hard horizontal bands.'),
    dict(name='t08_ores_sol', title='Ores of the Sol system', worlds=['ores'],
         notes='All ores on the Sol worlds, made as **one family** with the later exoplanet ores (`t16`). Draw each '
               'ore on the **new** host rock of its world (from batches t01–t07; if a host rock is not delivered '
               'yet, use the current one in `reference/` and we will repaint the host texels when it is). Today '
               'every ore uses the same blob layout with recoloured blobs (the contact sheet shows it), so a '
               'player cannot tell copper from iron at a distance on some worlds. The family rules are in the '
               'shared "Planet ores" block below.'),
    dict(name='t09_halcyon_terrain', title='Halcyon worlds: ground', worlds=['viridia', 'aetheris', 'vulkar', 'neridia'],
         notes='The first star system beyond the Sun (Stage 5). Four worlds with distinct palettes: teal Viridia, '
               'pastel floating Aetheris, ember Vulkar, ocean Neridia. Today the ground textures are colourful but '
               'busy (Viridia turf is a mosaic of small squares; skystone is wavy stripes that tile as a pattern).'),
    dict(name='t10_halcyon_flora', title='Halcyon worlds: plants, fungi, wood and crops',
         worlds=['viridia', 'aetheris', 'vulkar', 'neridia'],
         notes='Plants (cross sprites), mosses (thin carpets), the parasol fungus (cap, stem wood and planks), '
               'spirecane and the two Halcyon crops. Plants are cut-out sprites: clear background, readable '
               'silhouette, and glowing ones bright where they glow. Crops show four growth stages that must read '
               'as one plant growing.'),
    dict(name='t11_elysian_terrain', title='Elysian worlds: ground', worlds=['aurora', 'zephyria', 'pelagia'],
         notes='The most colourful system (Stage 6). Aurora\'s forest floor, Zephyria\'s floating pastel landmasses and '
               'clouds, Pelagia\'s tropical islands and reefs.'),
    dict(name='t12_elysian_flora', title='Aurora and Zephyria: trees and plants', worlds=['aurora', 'zephyria'],
         notes='The giant glowwood (trunk, leaves, planks), duskbloom blossom, plume trees (cloudwood), meadow grass '
               'and flowers. At night Aurora\'s forest is lit by its leaves and flowers: glowing texels bright and '
               'saturated, the rest dark enough to let them glow.'),
    dict(name='t13_elysian_sea_crops', title='Pelagia plants, reefs and the Elysian crops', worlds=['pelagia', 'aurora'],
         notes='Spiral palms, beach shrubs, reef corals and anemones, kelp, and the four Elysian crops (each four '
               'growth stages; several stages share a texture today, see the files).'),
    dict(name='t14_obsidian', title='Obsidian worlds: Ferrus, Tempest, Infernum',
         worlds=['ferrus', 'tempest', 'infernum'],
         notes='Iron, storm and fire. Ground, minerals, plants and the ferrite cladding of the system. Today Ferrus '
               'rust sand is a diagonal stripe that tiles into a pattern, spire rock is vertical stripes, fulgurite a '
               'repeated lightning sign.'),
    dict(name='t15_nyx', title='Nyx worlds: Noctis, Glacius, Umbra', worlds=['noctis', 'glacius', 'umbra'],
         notes='Dusk, ice and darkness. On Noctis the glowing plants and giant lumicaps are the light: they must glow '
               'against deep violet ground. Today Noctis moss is a starfield of dots and the giant fungus is plain.'),
    dict(name='t16_ores_exoplanets', title='Ores of Halcyon, Elysian, Obsidian and Nyx', worlds=['ores'],
         notes='The second half of the ore family: the same mineral shape language as `t08_ores_sol` (use its '
               'delivered textures as the reference if you have them), on each exoplanet\'s new host rock.'),
    dict(name='t17_deep_space', title='Derelicts, stations and salvage', worlds=['deep_space'],
         notes='Hull plating, gratings and viewports of derelict ships and stations, the Ember Nebula rock, and the '
               'salvage the player finds at abandoned sites on many worlds. Old versions of the player\'s own '
               'engineering, not alien.'),
    dict(name='t18_odyssey_decor', title='The Odyssey: decks, hull, beams', worlds=['odyssey'],
         notes='The flagship\'s interior surfaces (deck styles, hull wall panels, beams, carpet, tiles, grates, vents, '
               'viewport glass). The Odyssey\'s exterior model is a separate asset (`b19_odyssey`).'),
]

# ------------------------------------------------------------------------------------------------ assets


def a(world, batch, category, coverage, what, where, reads=(), problems='', direction='', priority='medium',
      glow='', tiling=None):
    """One texture asset: ``what`` it is; ``where`` the player meets it; ``reads`` = blocks it must read well with;
    ``problems`` = what is wrong today; ``direction`` = what the new one must achieve; ``glow`` = its block light;
    ``tiling`` = {file name: tiling class} where the default (from the file) is wrong."""
    return dict(world=world, batch=batch, category=category, coverage=coverage, what=what, where=where,
                reads=list(reads), problems=problems, direction=direction, priority=priority, glow=glow,
                tiling=tiling or {})


T, O, F, B = 'terrain', 'ores', 'flora', 'building_blocks'
M, MA, HB = 't01_moon', 't02_mars', 't03_habitats'

ASSETS = {
    # ---------------------------------------------------------------- the Moon
    'lunar_regolith': a('moon', M, T, 'dominant', 'Lunar Regolith: the powdery grey topsoil of the Moon.',
        'The surface of the whole Moon (every biome), a few blocks deep over lunar rock; the floor of every crater and '
        'the ground round the player\'s first base.',
        ['lunar_rock', 'lunar_basalt', 'anorthosite', 'lunar_ice', 'habitat_base'],
        'Top: one flat grey with the same three crater dots on every block; from the air the Moon is a uniform sheet '
        'and the terrain reads only through ambient occlusion. Side: almost a flat fill with a faint band.',
        'Fine powder with soft micro-craters (lit rim top-left, shadow bottom-right), a few pebbles and a hint of '
        'footprint-soft texture; calm enough to cover kilometres, varied enough that no crater repeats every block. '
        'The side shows the powder over a slightly darker, grittier layer so terraces and crater rims read.',
        priority='high'),
    'lunar_rock': a('moon', M, T, 'dominant', 'Lunar Rock: the Moon\'s bedrock (its "stone").',
        'Everything under the regolith; exposed in crater walls, lava tubes, every cave and mine. Host of the Moon\'s '
        'iron, copper and ilmenite ores.',
        ['lunar_regolith', 'lunar_basalt', 'moon_iron_ore', 'moon_copper_ore', 'ilmenite_ore', 'anorthosite'],
        'Reads like vanilla cobblestone in grey: rounded cells with dark outlines that line up into a grid when '
        'tiled (seam ratio 1.5-1.8 measured).',
        'Massive grey rock with angular fractures and a few vesicles, more like stone than cobble; seamless; the '
        'ores of t08 are painted on top of it, so leave room (no big feature in the middle).', priority='high'),
    'lunar_basalt': a('moon', M, T, 'common', 'Mare Basalt: dark volcanic rock of the lunar seas (maria).',
        'Under the regolith of the dark maria regions, in lava tube walls and the ilmenite outcrops.',
        ['lunar_regolith', 'lunar_rock', 'ilmenite_ore'],
        'Dark grey with scattered dots; fine as a colour, but featureless at a distance.',
        'Cool dark grey basalt with small gas vesicles and a faint flow direction; clearly darker and cooler than '
        'lunar rock.'),
    'lunar_ice': a('moon', M, T, 'rare', 'Lunar Ice: water ice frozen in permanently shadowed craters.',
        'Pockets in the shadowed floors of polar craters and lava tubes: a prize to find (oxygen and water).',
        ['lunar_rock', 'lunar_regolith', 'lunar_basalt'],
        'Five stamped crystals on near-black: reads as a gem block, not ice, and repeats obviously.',
        'Frost-white and pale blue ice mixed with grey regolith grains — dirty, granular, glinting; it must pop out '
        'of a dark crater floor but still look like part of the ground.'),
    'anorthosite': a('moon', M, T, 'common', 'Anorthosite: the bright, chalky rock of the lunar highlands.',
        'Veins and outcrops in the highlands; research material (grows Photonic Crystals in orbit).',
        ['lunar_rock', 'lunar_regolith'],
        'White with scattered grey specks, close to the regolith in value.',
        'Bright, slightly warm white rock with feldspar-like blocky crystal faces; brighter than regolith, never '
        'pure white.'),
    # ---------------------------------------------------------------- Mars
    'mars_regolith': a('mars', MA, T, 'dominant', 'Martian Regolith: rust-orange soil, the ground of Mars.',
        'The top layer of the plains, highlands and canyons; what the player walks on most on Mars.',
        ['mars_dust', 'mars_rock', 'ferric_clay', 'layered_sediment', 'mars_basalt'],
        'Top: orange with dark blobs in a regular spacing; side: horizontal stripes that line up into bars when '
        'stacked (seam_y 7.6 measured); bottom almost a flat fill.',
        'Gritty rust soil with small stones and wind-scoured texture, seamless; the side shows the soil grading '
        'into rock; the bottom is the darker, damp-looking underside.', priority='high'),
    'mars_dust': a('mars', MA, T, 'dominant', 'Martian Dust: soft butterscotch dust in drifts and basins.',
        'The dust basins and drifts on top of the plains; two random variants of the top.',
        ['mars_regolith', 'mars_rock', 'layered_sediment'],
        'Pale stripes of nearly one colour; the side is a 3-colour fill.',
        'Fine wind ripples (curved, irregular, not parallel stripes), very calm; the two top variants differ in '
        'ripple layout but not brightness. Lighter than regolith.', priority='high'),
    'mars_rock': a('mars', MA, T, 'dominant', 'Martian Rock: the red-brown bedrock of Mars.',
        'Under the soil everywhere, cliffs, hoodoos and arches, caves; host of the Mars ores.',
        ['mars_regolith', 'mars_basalt', 'layered_sediment', 'mars_copper_ore', 'mars_redstone_ore', 'hematite_ore'],
        'Blocky cells with dark outlines like brown cobblestone.',
        'Massive rust-brown rock with fractures and a few embedded pebbles; leave space for ores.', priority='high'),
    'mars_basalt': a('mars', MA, T, 'common', 'Martian Basalt: dark volcanic rock of the volcanic region.',
        'Volcanic fields and the lower canyon walls; columnar where exposed.',
        ['mars_rock', 'volcanic_cinder', 'mars_regolith'],
        'The side looks like dark bricks (vertical rectangles in rows).',
        'Warm black basalt; the side reads as columnar jointing (vertical, irregular), the top as hexagon-ish '
        'column ends.'),
    'layered_sediment': a('mars', MA, T, 'common', 'Layered Sediment: banded sedimentary rock of the canyons.',
        'Canyon walls and arches: whole cliffs of it. Two random side variants.',
        ['mars_rock', 'mars_regolith', 'mars_dust', 'ferric_clay'],
        'Soft ochre bands; fine, but the bands are too uniform to read as strata from far away.',
        'Strong horizontal strata in ochre, tan and rust that read from 50 blocks; seamless left-right, the band '
        'layout of the two variants offset so a cliff does not look striped like a flag.', priority='high',
        tiling={'layered_sediment_side.png': 'seamless', 'layered_sediment_side_b.png': 'seamless'}),
    'ferric_clay': a('mars', MA, T, 'accent', 'Ferric Clay: iron-rich red clay of the plains.',
        'Beds in the plains near water ice; research material.', ['mars_regolith', 'mars_rock'],
        'Flat red with a few lines: almost a solid colour.',
        'Smooth, slightly glossy brick-red clay with drying cracks; redder and smoother than regolith.'),
    'volcanic_cinder': a('mars', MA, T, 'accent', 'Volcanic Cinder: loose glassy cinder of the volcanic region.',
        'Volcanic fields round the vents and the hematite beds.', ['mars_basalt', 'mars_rock'],
        'Dark with orange dots evenly spread: reads as glowing embers everywhere.',
        'Porous dark red-black cinder grains, an occasional dull orange glint; not glowing.'),
    'polar_ice': a('mars', MA, T, 'common', 'Polar Ice: the ice of the Martian polar caps (also in Mercury\'s shadowed craters).',
        'The polar region\'s caps and glacier caves; small deposits in Mercury\'s polar craters.',
        ['mars_regolith', 'subsurface_ice', 'mars_rock'],
        'Top almost plain white; side white with brown stripes that tile into bars.',
        'Dusty white ice with wind-polished swirls; the side shows annual layers of ice and rust dust, irregular so '
        'a stacked wall does not stripe.'),
    'subsurface_ice': a('mars', MA, T, 'rare', 'Subsurface Ice: ice lenses in the Martian soil.',
        'Under the plains, highlands and dust basins; glacier caves. Mined for water.',
        ['mars_regolith', 'mars_rock', 'polar_ice'],
        'Blue blobs stamped on brown in a regular grid.',
        'Rust soil with veins and lenses of blue-white ice, irregular, granular.'),
    # ---------------------------------------------------------------- habitats and construction
    'habitat_wall_panel': a('habitat', HB, B, 'structure', 'Habitat Wall Panel: the wall of a habitat module (plain, stripe, vent and hatch styles).',
        'Every habitat wall on every world, inside and out; `habitat_panel` is also the plain face of the collar, '
        'hazard frame, hull edge, rib, roof and ceiling light.',
        ['habitat_roof', 'habitat_rib', 'habitat_floor', 'habitat_window', 'habitat_hazard_frame'],
        'Clean but flat; the stripe and vent styles are close to the plain one.',
        'White enamel panel with graphite seams on the block edges, a lit top-left bevel; stripe = a teal '
        'life-support band, vent = a recessed graphite grille, hatch = a service hatch with a handle. Calm enough '
        'for a whole wall.', priority='high', tiling={'habitat_panel.png': 'framed'}),
    'habitat_roof': a('habitat', HB, B, 'structure', 'Habitat Roof: the roof plating of a module (and `habitat_ceiling`, its inside face).',
        'Every module roof; the ceiling texture is the inside of the roof, rib and hull edge.',
        ['habitat_wall_panel', 'habitat_rib', 'habitat_ceiling_light'], '',
        'Roof: weatherproof plating, slightly darker than the walls; ceiling: a calm light panel grid that makes '
        'rooms feel lit.', priority='high'),
    'habitat_rib': a('habitat', HB, B, 'structure', 'Habitat Rib: the structural rib between module sections.',
        'Corners and frames of modules, the base ring, the dome\'s frame.', ['habitat_wall_panel', 'habitat_roof'],
        '', 'Graphite structural member with bolts and a teal tag, reading as the frame the panels hang on.'),
    'habitat_floor': a('habitat', HB, B, 'interior', 'Habitat Floor: the floor plate of every module.',
        'Inside every habitat (also the top of the base and the floor trim).', ['habitat_floor_trim', 'habitat_base'],
        '', 'Calm graphite-and-steel floor plate with anti-slip tread, seams on the block edges; darker than the walls.',
        priority='high'),
    'habitat_floor_trim': a('habitat', HB, B, 'interior', 'Habitat Floor Trim: the edge strip where floor meets wall (straight and corner).',
        'Along every inside wall of a module.', ['habitat_floor', 'habitat_wall_panel'], '',
        'A teal or white skirting strip matching the floor plate; the corner version turns 90 degrees cleanly.'),
    'habitat_base': a('habitat', HB, B, 'structure', 'Habitat Base: the foundation ring a module stands on.',
        'Under every module, touching the ground of each world.', ['habitat_floor', 'habitat_rib', 'lunar_regolith', 'mars_regolith'],
        '', 'Heavy graphite foundation with feet and hazard marks; must sit well on grey and rust ground alike.'),
    'habitat_window': a('habitat', HB, B, 'structure', 'Habitat Window Frame: a window module (frame and pane).',
        'Window walls of modules.', ['habitat_wall_panel', 'habitat_glass'], '',
        'White frame with a graphite gasket; the pane translucent pale glass with one gloss streak (TECHNICAL_STANDARDS §7).'),
    'habitat_glass': a('habitat', HB, B, 'structure', 'Habitat Window glass (full block).',
        'Glass walls and the observation module.', ['habitat_window', 'habitat_dome_glass'], '',
        'Clean translucent glass with a thin frame line, as the block glass ramp of §4.'),
    'habitat_dome_glass': a('habitat', HB, B, 'structure', 'Habitat Dome Glass: the panes of the greenhouse/observation dome.',
        'The dome module.', ['habitat_rib', 'habitat_window'], '',
        'Translucent panes in a thin hex/triangle frame, so the dome reads as a geodesic structure.'),
    'habitat_collar': a('habitat', HB, B, 'structure', 'Habitat Port Collar: the docking collar joining two modules (face and lip).',
        'Between modules, round every port.', ['habitat_wall_panel', 'habitat_hazard_frame'], '',
        'Heavy ring plating with a hazard-striped lip and clamp bolts.'),
    'habitat_hazard_frame': a('habitat', HB, B, 'structure', 'Airlock Door Frame: the hazard-striped frame round an airlock (and its lamp).',
        'Round every airlock door.', ['habitat_collar', 'habitat_wall_panel'], '',
        'Yellow/black hazard border (one of the few places hazard stripes belong), the lamp face a dark lens that '
        'reads as an airlock status light.'),
    'habitat_hull_edge': a('habitat', HB, B, 'structure', 'Habitat Hull Edge: the rounded edge between wall and roof (its light strip).',
        'Top edges of every module; the light strip runs along the inside.', ['habitat_roof', 'habitat_wall_panel'], '',
        'A warm white light strip in a graphite channel.'),
    'habitat_light': a('habitat', HB, B, 'interior', 'Habitat Light: a light panel block (also inside the dome and ceiling light).',
        'Ceilings and walls of rooms.', ['habitat_roof', 'habitat_ceiling_light'], '',
        'A diffuser panel of warm white light in a slim white frame: the brightest thing in the room.', glow='lit'),
    'habitat_ceiling_light': a('habitat', HB, B, 'interior', 'Habitat Ceiling Light (its roof face).',
        'Module ceilings.', ['habitat_roof', 'habitat_light'], '', 'Roof plating with an inset light panel.'),
    'deck_plating': a('habitat', HB, B, 'structure', 'Deck Plating: the station/landing deck (top and side).',
        'Foundations of station modules and landing decks; floors of abandoned outposts.',
        ['habitat_base', 'landing_pad'], 'Top is a hazard-cornered grate that tiles into a loud grid of yellow corners.',
        'Graphite grating with a white edge trim; hazard marks only on the edges so a large deck stays calm.'),
    'sulfur_concrete': a('habitat', HB, B, 'common', 'Sulfur Concrete: cast building block for bases on airless worlds.',
        'Player-built walls and floors of permanent bases (Moon, Mercury, Mars …).', ['habitat_base', 'lunar_regolith'],
        '', 'Cast concrete with formwork seams and a faint warm sulfur tint; calm, buildable, not a stone texture.'),
    # ---------------------------------------------------------------- Mercury, Venus
    'mercury_regolith': a('mercury', 't04_mercury_venus', T, 'dominant', 'Mercurian Regolith: dark scorched topsoil of Mercury.',
        'The whole surface of Mercury.', ['mercury_rock', 'mercury_hollows', 'impact_glass'],
        'Top: a regular field of identical dark pits; side shows hard bands.',
        'Dark brown-grey powder with glassy glints and small craters, distinctly darker and browner than the Moon.',
        priority='high'),
    'mercury_rock': a('mercury', 't04_mercury_venus', T, 'dominant', 'Mercurian Rock: Mercury\'s bedrock.',
        'Under the regolith, crater walls, caves; host of Mercury\'s ores.',
        ['mercury_regolith', 'mercury_iron_ore', 'mercury_gold_ore'], 'Dark blocky cells with white dots.',
        'Charcoal-brown rock with fractures and rare bright glints.'),
    'mercury_hollows': a('mercury', 't04_mercury_venus', T, 'accent', 'Hollows Crust: the bright blue-white crust of Mercury\'s hollows.',
        'Patches in crater floors and the hollows caverns.', ['mercury_regolith', 'mercury_rock'],
        'White blocks with a brick-like pattern.', 'Bright, flaky, eroded crust with shallow pits — strange and pale.'),
    'impact_glass': a('mercury', 't04_mercury_venus', T, 'accent', 'Impact Glass: green glass melted by impacts.',
        'Melt sheets and caverns on Mercury.', ['mercury_rock', 'mercury_regolith'],
        'Dark green with evenly spread bright dots.', 'Dark bottle-green glass with flow lines and bubbles, glossy highlights.'),
    'venus_regolith': a('venus', 't04_mercury_venus', T, 'dominant', 'Venusian Regolith: hot rust-brown soil of Venus.',
        'The plains of Venus.', ['venus_basalt', 'venus_tessera', 'sulfur_crust'],
        'Top: one cracked tile repeated; side and bottom with regular dots.',
        'Baked rust-brown soil with heat-cracked plates of varying size, seamless.', priority='high'),
    'venus_basalt': a('venus', 't04_mercury_venus', T, 'dominant', 'Venusian Basalt: dark basalt with glowing seams.',
        'Bedrock of Venus; lava tubes and fumaroles; host of Venus\' ores.', ['venus_regolith', 'venus_tessera', 'venus_gold_ore'],
        'Black bricks with orange seams that form a perfect grid when tiled.',
        'Smoky black basalt; a few thin dull-orange heat cracks that wander and never line up block to block.'),
    'venus_tessera': a('venus', 't04_mercury_venus', T, 'common', 'Tessera Rock: folded, deformed highland rock.',
        'The tessera highlands.', ['venus_basalt', 'venus_regolith'], 'Diagonal / zigzag stripes that read as a pattern.',
        'Tightly folded tan-grey rock layers, irregular, readable as crumpled strata.'),
    'sulfur_crust': a('venus', 't04_mercury_venus', T, 'accent', 'Sulfur Crust: yellow sulfur deposits.',
        'Round fumaroles and in lava tubes on Venus; mined for sulfur.', ['venus_basalt', 'venus_regolith'],
        'Flat yellow blobs, too saturated and toy-like.', 'Crystalline mustard-yellow crust with darker hollows.'),
    # ---------------------------------------------------------------- belt and rings
    'asteroid_rock': a('asteroid_belt', 't05_asteroids_rings', T, 'dominant', 'Carbonaceous Rock: dark carbon-rich asteroid rock.',
        'The bulk of the asteroid belt\'s floating rocks; host of its gold and diamonds.',
        ['metallic_asteroid', 'asteroid_ice', 'asteroid_gold_ore', 'asteroid_diamond_ore'],
        'Near-black with grey speckle (reads as noise).', 'Very dark brown-black rock with chondrules (small round grains) and a few lit edges.'),
    'metallic_asteroid': a('asteroid_belt', 't05_asteroids_rings', T, 'common', 'Nickel-Iron: metallic asteroid.',
        'Metal-rich rocks in the belt; host of iridium.', ['asteroid_rock', 'iridium_ore'],
        'A diagonal check that shows a grid.', 'Blue-steel metal with Widmanstätten-like crystal lines and glints.'),
    'asteroid_ice': a('asteroid_belt', 't05_asteroids_rings', T, 'common', 'Asteroid Ice: dirty ice in the belt.',
        'Icy chunks in the belt.', ['asteroid_rock'], 'Horizontal stripe stamp.', 'Grey-blue dirty ice with dust inclusions.'),
    'ring_ice': a('asteroid_belt', 't05_asteroids_rings', T, 'common', 'Ring Ice: the clean water ice of Saturn\'s rings.',
        'Ice chunks in Saturn orbit.', ['asteroid_ice'], 'Brick-like outlines.', 'Clean, bright, slightly translucent-looking ice with fractures.'),
    # ---------------------------------------------------------------- Europa
    'europa_ice': a('europa', 't06_europa', T, 'dominant', 'Europan Ice: the cream-white ice shell.',
        'The whole surface of Europa.', ['europa_frost', 'europa_chaos_ice'], 'Pale with random dashes.',
        'Cream ice with thin red-brown lineae cracks that meander across block edges.', priority='high'),
    'europa_frost': a('europa', 't06_europa', T, 'dominant', 'Europan Frost: fresh frost on the ice.', 'Frost fields on top of the ice.',
        ['europa_ice'], 'Almost plain white.', 'Granular blue-white frost, very calm, slightly sparkly.'),
    'europa_chaos_ice': a('europa', 't06_europa', T, 'common', 'Chaos Ice: broken, refrozen ice rafts.',
        'Chaos terrain and penitentes.', ['europa_ice'], 'Diagonal barber-pole stripes.', 'Jumbled ice blocks with brown contamination in the cracks.'),
    'europa_silt': a('europa', 't06_europa', T, 'common', 'Ocean Silt: the floor of Europa\'s ocean.', 'Ocean floor under the ice.',
        ['vent_rock', 'hydrothermal_vent'], 'Navy with white dots (looks like a starfield).', 'Dark navy silt with soft ripples.'),
    'vent_rock': a('europa', 't06_europa', T, 'common', 'Vent Rock: black rock round hydrothermal vents.', 'Ocean floor near vents; host of vent ores.',
        ['hydrothermal_vent', 'europa_silt', 'vent_sulfide_ore'], 'Black with orange hooks.', 'Black mineral-crusted rock with faint warm deposits.'),
    'hydrothermal_vent': a('europa', 't06_europa', T, 'accent', 'Hydrothermal Vent (top and side).', 'Vent chimneys on the ocean floor.',
        ['vent_rock', 'europa_silt'], 'Top: an orange sun in the middle of the block; side: drips.',
        'Top: a mineral chimney mouth with a dull orange glow inside; side: layered chimney deposits.'),
    # ---------------------------------------------------------------- Titan and Enceladus
    'titan_bedrock_ice': a('titan', 't07_titan_enceladus', T, 'dominant', 'Titan Bedrock Ice: water ice as hard as rock.',
        'Under Titan\'s sand; arches and spires.', ['tholin_sand', 'titan_pebbles'], 'Blue-grey cobble cells.',
        'Slate-blue ice rock with fractures, muted for the amber light.'),
    'tholin_sand': a('titan', 't07_titan_enceladus', T, 'dominant', 'Tholin Sand: orange-brown organic sand of the dunes.',
        'Titan\'s dune fields.', ['titan_bedrock_ice', 'liquid_methane'], 'Wavy rows of dashes.',
        'Fine brown-orange sand with soft dune ripples.', priority='high'),
    'titan_pebbles': a('titan', 't07_titan_enceladus', T, 'common', 'Ice Pebbles: rounded ice pebbles.', 'Riverbeds and shores.',
        ['tholin_sand', 'liquid_methane'], 'Evenly spaced pale blobs.', 'Rounded pebbles of pale ice in brown sand, varied sizes.'),
    'liquid_methane': a('titan', 't07_titan_enceladus', T, 'common', 'Liquid Methane (a solid block of lake surface: top and side).',
        'Titan\'s lakes and methane caves.', ['tholin_sand', 'titan_pebbles'], 'Side shows hard horizontal bands.',
        'Top: still dark liquid with faint ripples; side: deep dark brown with depth.'),
    'enceladus_ice': a('enceladus', 't07_titan_enceladus', T, 'dominant', 'Enceladus Ice.', 'Under the snow everywhere; arches, sea pockets.',
        ['enceladus_snow', 'tiger_stripe_ice'], 'Diagonal lines in a grid.', 'Pale blue ice with fractures.'),
    'enceladus_snow': a('enceladus', 't07_titan_enceladus', T, 'dominant', 'Enceladus Snow (top and side).', 'The whole surface.',
        ['enceladus_ice', 'tiger_stripe_ice', 'geyser_vent'], 'Plain white.', 'Blinding white snow with very soft cool shading and sparkles.',
        priority='high'),
    'tiger_stripe_ice': a('enceladus', 't07_titan_enceladus', T, 'common', 'Tiger-Stripe Ice: the deep blue rift ice of the south pole.',
        'The tiger stripes and round the geysers.', ['enceladus_snow', 'geyser_vent'], 'Regular rows of dashes.',
        'Deep blue rifted ice with fresh frost in the cracks.'),
    'geyser_vent': a('enceladus', 't07_titan_enceladus', T, 'accent', 'Geyser Vent (top and side).', 'Geyser mouths on the tiger stripes.',
        ['tiger_stripe_ice', 'plume_crystal_cluster'], 'Top: a black hole in the middle of every block.', 'A frosted vent mouth with a dark throat.'),
    'plume_crystal_cluster': a('enceladus', 't07_titan_enceladus', T, 'rare', 'Plume Crystal Cluster: frozen plume spray (a sprite).',
        'On the ice round geysers and in sea pockets.', ['tiger_stripe_ice', 'enceladus_ice'], '',
        'A cluster of violet-white crystals, cut-out sprite.'),
}

HT, HF = 't09_halcyon_terrain', 't10_halcyon_flora'
ASSETS.update({
    # ---------------------------------------------------------------- Halcyon: Viridia
    'viridia_soil': a('viridia', HT, T, 'dominant', 'Viridia Soil: mossy teal turf over plum loam (top and side).',
        'The ground of Viridia\'s jungle and highlands; crops and spirecane grow on it.',
        ['viridia_loam', 'viridia_stone', 'glowfrond', 'spirecane', 'sporewood'],
        'Top: a mosaic of tiny squares that shimmers at a distance; side: a fringe that tiles into a hard band.',
        'Soft teal moss with clumps and a few cyan glints; the side a mossy fringe hanging over plum loam, '
        'irregular so a slope does not show a straight line.', priority='high'),
    'viridia_loam': a('viridia', HT, T, 'common', 'Viridia Loam: the plum-coloured soil under the turf.',
        'Under the turf; exposed on slopes and in hollows.', ['viridia_soil', 'viridia_stone'], 'Plum with even dots.',
        'Damp plum loam with roots and small stones.'),
    'viridia_stone': a('viridia', HT, T, 'dominant', 'Viridia Stone: sage-grey bedrock with golden veins.',
        'Bedrock, cliffs, caves; host of Viridia\'s coal and emerald.', ['viridia_soil', 'viridia_loam', 'viridia_coal_ore'],
        'Cobble cells with gold dashes in a grid.', 'Sage-grey stone with fine fractures and rare gold mineral threads.'),
    # ---------------------------------------------------------------- Aetheris
    'aether_turf': a('aetheris', HT, T, 'dominant', 'Aether Turf: sky-blue turf of the floating islands (top and side).',
        'The tops of Aetheris\' islands.', ['skystone', 'aether_moss', 'skybell'],
        'Top: diagonal streaks; side: a lilac stripe band.', 'Soft powder-blue grass tufts; the side drapes over lilac skystone.',
        priority='high'),
    'skystone': a('aetheris', HT, T, 'dominant', 'Skystone: the light lilac rock of Aetheris\' islands.',
        'Islands\' bodies and undersides; host of aether crystal and diamonds.', ['aether_turf', 'aether_crystal_ore', 'skybell'],
        'Wavy horizontal stripes that tile into a pattern.', 'Pale porous lilac rock, airy and light, seamless on every face.'),
    # ---------------------------------------------------------------- Vulkar
    'vulkar_ash': a('vulkar', HT, T, 'dominant', 'Vulkar Ash: the ash that covers the wastes.', 'The ash wastes.',
        ['vulkar_basalt', 'cinderbrush', 'ashcap', 'ember_moss'], 'Dark with evenly spread orange dots.',
        'Soft warm-grey ash drifts with rare ember flecks.', priority='high'),
    'vulkar_basalt': a('vulkar', HT, T, 'dominant', 'Vulkar Basalt (top and side).', 'Basalt plains, columns, rift walls; host of Vulkar\'s ores.',
        ['vulkar_ash', 'rhenium_ore', 'vulkar_gold_ore'], 'Side is plain vertical stripes.',
        'Black basalt columns (side), column ends (top), with faint heat glow only in rift walls (not here).'),
    # ---------------------------------------------------------------- Neridia
    'neridia_sand': a('neridia', HT, T, 'dominant', 'Neridia Sand: lilac-grey beach sand (also the base of the methane seep).',
        'Beaches and shallows.', ['neridia_basalt', 'reefstone', 'methane_seep', 'brinebloom'], 'Diagonal dashes.',
        'Fine lilac-grey sand with shell fragments.', priority='high'),
    'neridia_basalt': a('neridia', HT, T, 'dominant', 'Neridia Basalt: the dark sea floor.', 'Sea floor and island cores; host of Neridia\'s ores.',
        ['neridia_sand', 'reefstone', 'abyssal_nodules'], 'Very dark with scattered dots.', 'Green-black basalt with pillow-lava rounding.'),
    'reefstone': a('neridia', HT, T, 'common', 'Reefstone: turquoise reef rock.', 'Reefs in the shallows.', ['glowcoral', 'tidefan', 'lantern_kelp'],
        'Pale turquoise with dark dots.', 'Porous turquoise reef rock with coral-polyp pits.'),
    'methane_seep': a('neridia', HT, T, 'accent', 'Methane Seep: fizzing methane hydrate on the shores (top and side).',
        'Neridia\'s shores; fuel source for the Methane Harvester.', ['neridia_sand'], 'White with black dots.',
        'White icy hydrate crust with bubbling holes; the side frozen hydrate over sand.'),
})

ASSETS.update({
    # ---------------------------------------------------------------- Halcyon flora
    'glowfrond': a('viridia', HF, F, 'common', 'Glowfrond: glowing undergrowth of Viridia.', 'Jungle floor.', ['viridia_soil'],
        '', 'Curling teal fronds with cyan glowing tips.', glow='light'),
    'spirecane': a('viridia', HF, F, 'common', 'Spirecane: Halcyon\'s fast-growing jointed cane (up to six high).',
        'Viridia soil, hydroponic trays.', ['viridia_soil', 'halcyon_planks'], 'Yellow stripes.', 'Jointed pale-gold cane with leaf sheaths; stacks seamlessly vertically.'),
    'sporebell': a('viridia', HF, F, 'common', 'Sporebell: a bell flower that sheds spores.', 'Spore hollows.', ['viridia_soil'], '',
        'Magenta bell with spore dots.'),
    'parasol_cap': a('viridia', HF, F, 'common', 'Parasol Cap: the cap of a giant parasol fungus (top, side, gills).',
        'Spore hollows: giant fungus trees.', ['sporewood', 'viridia_soil'], '',
        'Top: cream-violet cap skin; side: the rim; bottom: glowing gills (faint).'),
    'sporewood': a('viridia', HF, F, 'common', 'Sporewood: the fibrous stem of a parasol fungus (side and end).',
        'Parasol fungus stems; makes Halcyon Planks.', ['parasol_cap', 'halcyon_planks'], '',
        'Pale fibrous stem with vertical fibres; the end shows rings of fibre.'),
    'halcyon_planks': a('viridia', HF, B, 'common', 'Halcyon Planks: boards from sporewood or spirecane.', 'Player builds.',
        ['sporewood', 'spirecane'], '', 'Light cream boards with fibre grain, clearly not oak.'),
    'parasol_sprout': a('viridia', HF, F, 'rare', 'Parasol Sprout: sapling of the parasol tree.', 'Planted by players.', ['viridia_soil'], '',
        'A small parasol mushroom sprout.'),
    'skybell': a('aetheris', HF, F, 'common', 'Skybell: a glowing gas bladder hanging under islands.', 'Undersides of Aetheris\' islands.',
        ['skystone'], '', 'A translucent-looking blue bladder on a stalk, glowing.', glow='light'),
    'aether_moss': a('aetheris', HF, F, 'common', 'Aether Moss: powder-blue moss carpet.', 'Island tops.', ['aether_turf'],
        'Cloud-like blobs.', 'Low powder-blue moss tufts (carpet).'),
    'driftvine': a('aetheris', HF, F, 'common', 'Driftvine: hangs under blocks.', 'Under islands.', ['skystone'], '', 'Hanging blue tendrils.'),
    'windreed': a('aetheris', HF, F, 'common', 'Windreed: silver reed combed by the wind.', 'Island tops.', ['aether_turf'], '', 'Silver reeds leaning one way.'),
    'cinderbrush': a('vulkar', HF, F, 'common', 'Cinderbrush: charred shrub.', 'Ash wastes.', ['vulkar_ash'], '', 'Black twiggy shrub with ash grey tips.'),
    'ashcap': a('vulkar', HF, F, 'common', 'Ashcap: grey fungus of the ash wastes.', 'Ash wastes.', ['vulkar_ash'], '', 'Small grey mushrooms.'),
    'emberbloom': a('vulkar', HF, F, 'accent', 'Emberbloom: glowing flower by the lava.', 'Lava edges.', ['vulkar_basalt'], '',
        'Orange flower glowing like embers.', glow='light'),
    'ember_moss': a('vulkar', HF, F, 'accent', 'Ember Moss: faintly glowing moss near lava (carpet).', 'Near lava.', ['vulkar_basalt', 'vulkar_ash'],
        'Orange dots evenly spread.', 'Dark moss with ember-orange glowing tips in clusters.', glow='light'),
    'glowcoral': a('neridia', HF, F, 'accent', 'Glowcoral: bioluminescent coral (full block).', 'Neridia\'s reefs.', ['reefstone'],
        'Repeating blue branches.', 'Branching bright-blue coral that glows, readable under water.', glow='light'),
    'tidefan': a('neridia', HF, F, 'common', 'Tidefan: violet sea fan.', 'Under water.', ['reefstone'], '', 'Violet lace fan.'),
    'lantern_kelp': a('neridia', HF, F, 'common', 'Lantern Kelp: glowing kelp.', 'Under water.', ['neridia_basalt'], '', 'Kelp with lime glowing bulbs.', glow='light'),
    'brinebloom': a('neridia', HF, F, 'common', 'Brinebloom: salt-loving beach flower.', 'Beaches.', ['neridia_sand'], '', 'Red salt-crusted flower.'),
    'sunpod_crop': a('viridia', HF, F, 'interior', 'Sunpod: a Halcyon crop (4 growth stages).',
        'Farms on Viridia soil and hydroponic trays in habitats.', ['viridia_soil'], '',
        'Stage 0 sprout, 1 leaves, 2 young pods, 3 ripe golden pods.'),
    'threadleaf_crop': a('viridia', HF, F, 'interior', 'Threadleaf: a fibre crop (4 growth stages).', 'Farms and trays.', ['viridia_soil'], '',
        'Fine thread-like leaves growing into a tuft with fibre seed heads.'),
})

ET, EF, ES = 't11_elysian_terrain', 't12_elysian_flora', 't13_elysian_sea_crops'
ASSETS.update({
    'aurora_turf': a('aurora', ET, T, 'dominant', 'Aurora Turf: deep green turf flecked with light (top and side).',
        'The forest floor and meadows of Aurora.', ['aurora_soil', 'aurora_stone', 'glowwood', 'prism_grass', 'lumen_fern'],
        'Top: a rigid grid of green squares.', 'Lush deep-green turf with soft clumps and a few tiny glowing flecks.', priority='high'),
    'aurora_soil': a('aurora', ET, T, 'common', 'Aurora Soil: rich dark soil.', 'Under the turf.', ['aurora_turf'], '', 'Dark plum-brown soil with roots.'),
    'aurora_stone': a('aurora', ET, T, 'dominant', 'Aurora Stone: dark green-grey stone with pale veins.',
        'Bedrock, cliffs and caves; host of Aurora\'s emerald and lapis.', ['aurora_turf', 'glowcap', 'aurora_emerald_ore'],
        'White squiggles that repeat strongly.', 'Dark green-grey stone with a few meandering mint mineral veins.'),
    'zephyr_turf': a('zephyria', ET, T, 'dominant', 'Zephyr Turf: mint-and-gold meadow turf (top and side).', 'Meadows on the landmasses.',
        ['zephyr_soil', 'zephyr_stone', 'zephyr_grass', 'skyblossom'], 'Vertical streaks.', 'Mint grass with gold highlights, pastel and calm.', priority='high'),
    'zephyr_soil': a('zephyria', ET, T, 'common', 'Zephyr Soil: rosy loose soil.', 'Under the meadows.', ['zephyr_turf'], '', 'Rose-brown crumbly soil.'),
    'zephyr_stone': a('zephyria', ET, T, 'dominant', 'Zephyr Stone: pale banded stone.', 'Landmass bodies, cliffs.', ['zephyr_turf', 'aerolith'],
        'Wavy candy-coloured bands that tile as a pattern.', 'Pale cream stone with soft lavender bands, irregular.'),
    'aerolith': a('zephyria', ET, T, 'common', 'Aerolith: foamy gas-filled rock that makes landmasses float.', 'Landmass undersides.',
        ['zephyr_stone'], '', 'Light blue-white foam rock full of round pores.'),
    'zephyr_cloud': a('zephyria', ET, T, 'common', 'Cloud Bank: a translucent cloud block.', 'Cloud banks below the landmasses.',
        ['zephyr_stone'], '', 'Soft white cloud puffs, translucent, no hard edges inside.'),
    'windglass': a('zephyria', ET, T, 'rare', 'Windglass: lightning-fused glass (translucent).', 'High meadows.', ['zephyr_turf'],
        'Repeated lightning sign.', 'Clear pale glass with a branching fused-sand core.'),
    'pelagia_sand': a('pelagia', ET, T, 'dominant', 'Pelagia Sand: coral-white beach sand.', 'Beaches and lagoons.',
        ['pelagia_tuff', 'coralstone', 'sunfrond'], 'Pink dots.', 'Warm coral-white sand with shell bits.', priority='high'),
    'pelagia_tuff': a('pelagia', ET, T, 'dominant', 'Pelagia Tuff: green-grey volcanic tuff.', 'Island bedrock and sea floor; host of ores.',
        ['pelagia_sand', 'pelagia_soil', 'pelagia_copper_ore'], 'Cobble cells.', 'Green-grey compacted ash rock with small clasts.'),
    'pelagia_soil': a('pelagia', ET, T, 'common', 'Pelagia Soil: dark volcanic island soil.', 'Island interiors.', ['pelagia_tuff', 'spiralpalm'],
        '', 'Dark brown-black soil with green specks of growth.'),
    'coralstone': a('pelagia', ET, T, 'common', 'Coralstone: porous pale reef limestone.', 'Reefs.', ['sunreef_coral', 'coralstone_bricks'],
        '', 'Pale limestone with coral pores.'),
    'coralstone_bricks': a('pelagia', ET, B, 'common', 'Coralstone Bricks: cut reef limestone.', 'Player builds, underwater bases.',
        ['coralstone'], '', 'Neat pale bricks with coral texture.', tiling={'coralstone_bricks.png': 'framed'}),
    'biolume_lamp': a('aurora', ET, B, 'accent', 'Biolume Lamp: living biolume gel in glass.', 'Player builds.', ['glowwood_planks'],
        '', 'Glowing teal gel in a framed glass block.', glow='light 15'),
})

ASSETS.update({
    'glowwood': a('aurora', EF, F, 'common', 'Glowwood: trunk of Aurora\'s giant trees (side and end).', 'Giant glowwood forests.',
        ['glowwood_leaves', 'duskbloom_leaves', 'aurora_turf'], '', 'Blue-violet bark with glowing teal seams.', glow='seams'),
    'glowwood_leaves': a('aurora', EF, F, 'common', 'Glowwood Leaves: luminous teal canopy.', 'Forest canopies.', ['glowwood'],
        '', 'Teal leaves with glowing veins, cut-out edges.', glow='light'),
    'glowwood_planks': a('aurora', EF, B, 'common', 'Glowwood Planks: deep blue boards.', 'Player builds.', ['glowwood'], '', 'Deep blue planks.'),
    'glowwood_sapling': a('aurora', EF, F, 'rare', 'Glowwood Sapling.', 'Planted by players.', ['aurora_turf'], '', 'A young glowing sapling.'),
    'duskbloom_leaves': a('aurora', EF, F, 'common', 'Duskbloom Blossom: magenta blossom of a duskbloom tree.', 'Tree crowns.', ['glowwood'],
        '', 'Magenta blossom clusters, softly glowing.', glow='light'),
    'prism_grass': a('aurora', EF, F, 'common', 'Prism Grass: many-coloured meadow grass.', 'Prism meadows.', ['aurora_turf'], '', 'Grass blades in prism colours.'),
    'lumen_fern': a('aurora', EF, F, 'common', 'Lumen Fern: glowing fern.', 'Forest floor.', ['aurora_turf'], '', 'Lime glowing fern.', glow='light'),
    'aurora_lily': a('aurora', EF, F, 'common', 'Aurora Lily: pale blue lily.', 'Meadows.', ['aurora_turf'], '', 'Pale blue lily.', glow='faint'),
    'mistreed': a('aurora', EF, F, 'common', 'Mistreed: silver reed of riverbanks.', 'Mist vales.', ['aurora_turf'], '', 'Tall silver reed.'),
    'glowcap': a('aurora', EF, F, 'accent', 'Glowcap: glowing cave fungus.', 'Caves and shade.', ['aurora_stone'], '', 'Cluster of glowing teal caps.', glow='light'),
    'cloudwood': a('zephyria', EF, F, 'common', 'Cloudwood: the pale trunk of a plume tree.', 'Zephyria\'s plume trees.', ['plume_leaves'],
        '', 'Pale smooth bark with light rings.'),
    'cloudwood_planks': a('zephyria', EF, B, 'common', 'Cloudwood Planks: pale boards.', 'Player builds.', ['cloudwood'], '', 'Pale light planks.'),
    'cloudwood_sapling': a('zephyria', EF, F, 'rare', 'Cloudwood Sapling.', 'Planted by players.', ['zephyr_turf'], '', 'Young plume tree.'),
    'plume_leaves': a('zephyria', EF, F, 'common', 'Plume Leaves: coral-pink foliage.', 'Plume trees.', ['cloudwood'], '', 'Feathery coral-pink leaves.'),
    'zephyr_grass': a('zephyria', EF, F, 'common', 'Zephyr Grass: feathery meadow grass.', 'Meadows.', ['zephyr_turf'], '', 'Feathery mint grass.'),
    'skyblossom': a('zephyria', EF, F, 'common', 'Skyblossom: coral-pink meadow flower.', 'Meadows.', ['zephyr_turf'], '', 'Pink flower.'),
    'cascade_fern': a('zephyria', EF, F, 'common', 'Cascade Fern: teal fern by waterfalls.', 'Waterfall spray.', ['zephyr_stone'], '', 'Teal fern.'),
    'cliffbell': a('zephyria', EF, F, 'common', 'Cliffbell: glowing lavender bells under overhangs.', 'Under landmass overhangs.', ['zephyr_stone'],
        '', 'Hanging lavender bells.', glow='light'),
    'gossamer_puff': a('zephyria', EF, F, 'common', 'Gossamer Puff: white seed puff.', 'Meadows.', ['zephyr_turf'], '', 'White fluffy seed head.'),
})

ASSETS.update({
    'spiralpalm': a('pelagia', ES, F, 'common', 'Spiralpalm: ringed trunk of a spiral palm.', 'Pelagia\'s islands.', ['spiralpalm_fronds'],
        '', 'Ringed tan trunk with a spiral twist.'),
    'spiralpalm_fronds': a('pelagia', ES, F, 'common', 'Spiralpalm Fronds.', 'Palm crowns.', ['spiralpalm'], '', 'Long green fronds, cut-out.'),
    'spiralpalm_sprout': a('pelagia', ES, F, 'rare', 'Spiral Palm Sprout.', 'Planted by players.', ['pelagia_sand'], '', 'Young palm.'),
    'sunfrond': a('pelagia', ES, F, 'common', 'Sunfrond: golden beach shrub.', 'Beaches.', ['pelagia_sand'], '', 'Golden shrub.'),
    'sunreef_coral': a('pelagia', ES, F, 'common', 'Sunreef Coral: orange-gold branching coral (full block).', 'Sunlit reefs.',
        ['coralstone'], '', 'Branching gold coral.'),
    'tidebloom': a('pelagia', ES, F, 'accent', 'Tidebloom: glowing reef anemone that stings.', 'Reefs.', ['coralstone'], '',
        'Magenta anemone with glowing tips.', glow='light'),
    'brightkelp': a('pelagia', ES, F, 'common', 'Brightkelp: sunlit reef plant.', 'Reefs.', ['pelagia_sand'], '', 'Bright green kelp.'),
    'gossamer_crop': a('zephyria', ES, F, 'interior', 'Gossamer: fibre crop (4 stage files).', 'Farms on zephyr turf, trays.', ['zephyr_turf'],
        'Stages 0 and 1 are the same generic sprout files as sweetglow and vitalis (identical PNGs): the crops cannot be '
        'told apart until stage 2.', 'Four stages of its own from the first sprout (feathery grey-green leaves), '
        'ending in white seed puffs.'),
    'seagrape_crop': a('pelagia', ES, F, 'interior', 'Seagrape: crop (4 stage files).', 'Farms and trays.', ['pelagia_soil'],
        'Thin sprite: a single stem with a few leaves at every stage; reads weakly on a farm.', 'Four stages with a '
        'fuller vine, ending in clusters of sea-green grapes.'),
    'sweetglow_crop': a('aurora', ES, F, 'interior', 'Sweetglow: glowing fruit crop (4 stage files).', 'Farms and trays.', ['aurora_turf'],
        'Stages 0 and 1 are the same generic sprout files as gossamer and vitalis (identical PNGs).', 'Four stages of '
        'its own, ending in softly glowing amber fruit.'),
    'vitalis_crop': a('aurora', ES, F, 'interior', 'Vitalis: medicinal crop (4 stage files).', 'Farms and trays.', ['aurora_turf'],
        'Stages 0 and 1 are the same generic sprout files as gossamer and sweetglow (identical PNGs).', 'Four stages of '
        'its own, ending in a red medicinal herb flower.'),
})

OB = 't14_obsidian'
ASSETS.update({
    'ferrus_rock': a('ferrus', OB, T, 'dominant', 'Ferrus Rock: dark iron-rich bedrock.', 'Everywhere on Ferrus; host of its ores.',
        ['rust_sand', 'ironstone', 'magnetite', 'ferrus_iron_ore'], 'Cobble cells.', 'Dark iron-brown rock with rust stains and rare glints.',
        priority='high'),
    'rust_sand': a('ferrus', OB, T, 'dominant', 'Rust Sand: iron-red dune sand.', 'Rust dunes.', ['ferrus_rock', 'rustcap'],
        'Diagonal stripes that tile into a pattern.', 'Fine rust sand with soft ripples.', priority='high'),
    'ironstone': a('ferrus', OB, T, 'common', 'Ironstone: banded metallic rock.', 'Iron mountains.', ['ferrus_rock', 'magnetite'],
        'Horizontal bars.', 'Banded grey/red iron formation with metallic glints.'),
    'magnetite': a('ferrus', OB, T, 'accent', 'Magnetite (top and side).', 'Formations on Ferrus.', ['ironstone'], 'Purple grid.',
        'Blue-black octahedral crystals, metallic.'),
    'ferrus_lode': a('ferrus', OB, T, 'rare', 'Ferrus Lode: a rich iron seam for the Deep Drill.', 'Plains of Ferrus.', ['ferrus_rock'],
        '', 'Dense metallic ore seam, unmistakably richer than ores.'),
    'metal_lichen': a('ferrus', OB, F, 'common', 'Metal Lichen: crust that feeds on metal (carpet).', 'Rock surfaces.', ['ferrus_rock'],
        '', 'Patchy grey-green metallic lichen.'),
    'rustcap': a('ferrus', OB, F, 'common', 'Rustcap: rust-coloured fungus.', 'Plains.', ['rust_sand'], '', 'Rust mushrooms.'),
    'wireweed': a('ferrus', OB, F, 'common', 'Wireweed: wiry iron-stemmed plant.', 'Plains.', ['ferrus_rock'], '', 'Wiry grey stems.'),
    'tempest_turf': a('tempest', OB, T, 'dominant', 'Tempest Turf: storm-grass turf (top and side).', 'Storm plains.',
        ['tempest_stone', 'storm_grass', 'spire_rock'], 'Diagonal dashes.', 'Wind-combed blue-green grass lying one way.', priority='high'),
    'tempest_stone': a('tempest', OB, T, 'dominant', 'Tempest Stone: grey bedrock.', 'Everywhere under the turf.', ['tempest_turf'],
        'Brick-like.', 'Wet slate grey stone with fractures.'),
    'spire_rock': a('tempest', OB, T, 'accent', 'Spire Rock: copper-veined conductive rock (top and side).', 'Spires on the plains.',
        ['tempest_stone'], 'Vertical stripes.', 'Dark rock with branching copper veins.'),
    'fulgurite': a('tempest', OB, T, 'rare', 'Fulgurite: lightning-fused glass (translucent).', 'Where lightning struck turf.',
        ['tempest_turf'], 'Repeated lightning sign.', 'Fused sandy glass with a branching white core.'),
    'storm_grass': a('tempest', OB, F, 'common', 'Storm Grass.', 'Plains.', ['tempest_turf'], '', 'Blue grass bent by wind.'),
    'ion_reed': a('tempest', OB, F, 'common', 'Ion Reed: violet reed.', 'Valleys.', ['tempest_turf'], '', 'Violet reed.'),
    'static_bloom': a('tempest', OB, F, 'accent', 'Static Bloom: glows and sparks in storms.', 'Plains.', ['tempest_turf'], '',
        'Pale blue flower with spark-like petals.', glow='in storms'),
    'infernum_basalt': a('infernum', OB, T, 'dominant', 'Infernum Basalt (top and side).', 'Everywhere; host of ores.',
        ['pyroclast', 'magma_fissure'], '', 'Black basalt; side columnar, top rough.', priority='high'),
    'pyroclast': a('infernum', OB, T, 'dominant', 'Pyroclast: loose volcanic gravel.', 'Ash basins.', ['infernum_basalt'], '', 'Brown-black gravel.'),
    'magma_fissure': a('infernum', OB, T, 'accent', 'Magma Fissure: glowing magma crack.', 'Fissure fields.', ['infernum_basalt', 'pyre_cap'],
        'Orange with dark blobs in a grid.', 'Cracked dark crust over bright orange magma.', glow='light'),
    'pyre_cap': a('infernum', OB, F, 'accent', 'Pyre Cap: glows like coal.', 'Beside fissures.', ['magma_fissure'], '', 'Ember-red cap.', glow='light'),
    'glass_thorn': a('infernum', OB, F, 'common', 'Glass Thorn: volcanic glass spines.', 'Basalt plains.', ['infernum_basalt'], '', 'Black glass spikes.'),
    'thermal_bloom': a('infernum', OB, F, 'common', 'Thermal Bloom: pale flower opening in heat.', 'Fissures.', ['infernum_basalt'], '', 'Pale flower.'),
    'ferrite_plating': a('ferrus', OB, B, 'common', 'Ferrite Plating: blast-resistant cladding.', 'Player builds (Stage 6).', ['ironstone'],
        '', 'Dark metallic plates with rivets.', tiling={'ferrite_plating.png': 'framed'}),
})

NY = 't15_nyx'
ASSETS.update({
    'noctis_moss': a('noctis', NY, T, 'dominant', 'Noctis Moss: dark moss of the forest floor (top and side).', 'Noctis\' forests.',
        ['noctis_soil', 'noctis_stone', 'veilgrass', 'gloomwood_log'], 'A starfield of cyan dots.', 'Deep violet moss, soft clumps, very few faint glints.',
        priority='high'),
    'noctis_soil': a('noctis', NY, T, 'common', 'Noctis Soil.', 'Under the moss.', ['noctis_moss'], '', 'Black-plum soil.'),
    'noctis_stone': a('noctis', NY, T, 'dominant', 'Noctis Stone.', 'Bedrock; host of coal and lapis.', ['noctis_moss', 'glimmershroom'],
        'Cobble cells.', 'Indigo-grey stone.'),
    'gloomwood_log': a('noctis', NY, F, 'common', 'Gloomwood Log (side and end).', 'Gloomwood forests.', ['gloomwood_canopy'], '', 'Dark violet bark.'),
    'gloomwood_canopy': a('noctis', NY, F, 'common', 'Gloomwood Canopy: crown with glowing seed pods.', 'Forests.', ['gloomwood_log'],
        '', 'Dark leaves with a few glowing pods.', glow='light 4'),
    'gloomwood_planks': a('noctis', NY, B, 'common', 'Gloomwood Planks.', 'Player builds.', ['gloomwood_log'], '', 'Deep violet planks.'),
    'gloomwood_sapling': a('noctis', NY, F, 'rare', 'Gloomwood Sapling.', 'Planted by players.', ['noctis_moss'], '', 'Young gloomwood.'),
    'lumicap': a('noctis', NY, F, 'common', 'Lumicap: glowing cap of a giant fungus (top, side, underside).', 'Fungal reaches.',
        ['lumicap_stem'], 'Plain.', 'Pale teal glowing cap with spots; gills underneath.', glow='light 12'),
    'lumicap_stem': a('noctis', NY, F, 'common', 'Lumicap Stem (side and end).', 'Fungal reaches.', ['lumicap'], '', 'Pale fibrous stem.'),
    'lumicap_lantern': a('noctis', NY, B, 'accent', 'Lumicap Lantern: living light block.', 'Player builds.', ['gloomwood_planks'], '',
        'Glowing gel in a frame.', glow='light 15'),
    'lumicap_spore': a('noctis', NY, F, 'rare', 'Lumicap Spore.', 'Planted by players.', ['noctis_moss'], '', 'A small glowing spore.'),
    'glimmershroom': a('noctis', NY, F, 'common', 'Glimmershroom: small glowing mushroom.', 'Forests and caves.', ['noctis_stone'], '',
        'Cyan glowing mushrooms.', glow='light 9'),
    'lantern_pod': a('noctis', NY, F, 'accent', 'Lantern Pod: glowing seed pod hanging under blocks.', 'Under branches.', ['gloomwood_log'], '',
        'Hanging bright pod.', glow='light 13'),
    'duskfern': a('noctis', NY, F, 'common', 'Duskfern.', 'Forest floor.', ['noctis_moss'], '', 'Glowing cyan fern.', glow='light 7'),
    'shadebloom': a('noctis', NY, F, 'common', 'Shadebloom.', 'Forest floor.', ['noctis_moss'], '', 'Dark flower with magenta glow.', glow='light 5'),
    'starwort': a('noctis', NY, F, 'common', 'Starwort: glowing water plant.', 'Lake beds.', ['noctis_soil'], '', 'Star-shaped glowing leaves.', glow='light 11'),
    'veilgrass': a('noctis', NY, F, 'common', 'Veilgrass.', 'Forests.', ['noctis_moss'], '', 'Tall dark grass.'),
    'voidbloom': a('noctis', NY, F, 'common', 'Voidbloom.', 'Valleys.', ['noctis_moss'], '', 'Violet flower with motes.', glow='light 6'),
    'glacius_rock': a('glacius', NY, T, 'dominant', 'Glacius Rock.', 'Bedrock; host of iron and emerald.', ['rime_snow', 'glacial_ice'],
        'Brick-like.', 'Cold grey rock with frost in cracks.', priority='high'),
    'rime_snow': a('glacius', NY, T, 'dominant', 'Rime Snow.', 'Surface.', ['glacius_rock', 'frostbloom'], '', 'Lilac-white snow.'),
    'glacial_ice': a('glacius', NY, T, 'common', 'Glacial Ice.', 'Peaks and plains.', ['deep_ice', 'rime_snow'], 'Diagonal stripes.', 'Blue ice with cracks.'),
    'deep_ice': a('glacius', NY, T, 'common', 'Deep Ice: ancient blue ice.', 'Under glacial ice.', ['glacial_ice'], '', 'Dark blue dense ice with bubbles.'),
    'geothermal_rock': a('glacius', NY, T, 'accent', 'Geothermal Rock.', 'Geothermal vales.', ['thermal_moss'], '', 'Warm brown rock with faint lava cracks.'),
    'rime_crystal': a('glacius', NY, T, 'rare', 'Rime Crystal.', 'Crystal caverns.', ['deep_ice'], '', 'Cyan glowing crystal cluster block.', glow='light 6'),
    'rime_lichen': a('glacius', NY, F, 'common', 'Rime Lichen (carpet).', 'Rocks.', ['glacius_rock'], '', 'Pale frosty lichen.'),
    'thermal_moss': a('glacius', NY, F, 'accent', 'Thermal Moss (carpet).', 'By warm vents.', ['geothermal_rock'], '', 'Glowing warm moss.', glow='light 5'),
    'frostbloom': a('glacius', NY, F, 'common', 'Frostbloom.', 'On snow.', ['rime_snow'], '', 'White glowing flower.', glow='light 3'),
    'umbra_regolith': a('umbra', NY, T, 'dominant', 'Umbra Regolith: dark dust.', 'Surface of Umbra.', ['umbral_thistle', 'drift_moss'],
        'Nearly invisible dots on black.', 'Violet-black dust with soft craters.', priority='high'),
    'umbral_thistle': a('umbra', NY, F, 'common', 'Umbral Thistle.', 'Dust plains.', ['umbra_regolith'], '', 'Spiny grey plant.'),
    'drift_moss': a('umbra', NY, F, 'common', 'Drift Moss (carpet).', 'Floating rocks.', ['umbra_regolith'], '', 'Faintly glowing teal moss.', glow='light 2'),
    'graviton_crystal': a('umbra', NY, T, 'rare', 'Graviton Crystal.', 'Graviton vaults.', ['umbra_regolith'], '', 'Violet crystal.', glow='light 9'),
})

DS, OD = 't17_deep_space', 't18_odyssey_decor'
ASSETS.update({
    'derelict_hull': a('deep_space', DS, B, 'structure', 'Derelict Hull: dark plating of derelict ships.', 'Derelicts.', ['rusted_grating', 'cracked_viewport'],
        '', 'Cold graphite plating, worn and dented.', tiling={'derelict_hull.png': 'framed'}),
    'scorched_hull': a('deep_space', DS, B, 'structure', 'Scorched Hull: fire-blackened plating.', 'Derelicts.', ['derelict_hull'],
        '', 'Black-brown scorched plating.', tiling={'scorched_hull.png': 'framed'}),
    'livery_hull': a('deep_space', DS, B, 'structure', 'Livery Hull: freighter plating with a faded orange stripe.', 'The freighter derelict.',
        ['derelict_hull'], '', 'Faded orange stripe on dark plating.', tiling={'livery_hull.png': 'framed'}),
    'rusted_grating': a('deep_space', DS, B, 'structure', 'Rusted Grating.', 'Derelict decks.', ['derelict_hull'], '', 'Rust-red grating.',
        tiling={'rusted_grating.png': 'framed'}),
    'cracked_viewport': a('deep_space', DS, B, 'structure', 'Cracked Viewport (translucent).', 'Derelict windows.', ['derelict_hull'], '',
        'Glass with a spider-web crack.'),
    'weathered_panel': a('deep_space', DS, B, 'structure', 'Weathered Station Panel.', 'Abandoned stations.', ['weathered_floor'], '',
        'Grey aged wall panel.', tiling={'weathered_panel.png': 'framed'}),
    'weathered_floor': a('deep_space', DS, B, 'structure', 'Weathered Station Floor.', 'Abandoned stations.', ['weathered_panel'], '',
        'Worn decking.', tiling={'weathered_floor.png': 'framed'}),
    'weathered_hull': a('deep_space', DS, B, 'structure', 'Weathered Hull Panel (side and top).', 'Abandoned sites on many worlds.',
        ['salvage_debris'], '', 'Dusty old white panel.', tiling={'weathered_hull.png': 'framed', 'weathered_hull_top.png': 'framed'}),
    'salvage_debris': a('deep_space', DS, B, 'structure', 'Salvage Debris.', 'Crash sites.', ['weathered_hull'], 'Diagonal stamp.', 'Twisted panels and cable.'),
    'ember_rock': a('deep_space', DS, T, 'dominant', 'Ember Rock: rock of the Ember Nebula.', 'Ember Nebula field.', [], 'Diagonal glowing stripes.',
        'Dark rock with faintly glowing veins.', glow='light 3'),
    'odyssey_deck': a('odyssey', OD, B, 'interior', 'Odyssey Deck: the flagship\'s deck styles (plating, edge, guide, hazard, pad).',
        'Every deck of the Odyssey.', ['odyssey_hull', 'odyssey_floor_tile'], '', 'Navy/graphite plating family.',
        tiling={'odyssey_deck_plating.png': 'framed', 'odyssey_deck_edge.png': 'framed', 'odyssey_deck_guide.png': 'framed',
                'odyssey_deck_hazard.png': 'framed', 'odyssey_deck_pad.png': 'framed'}),
    'odyssey_hull': a('odyssey', OD, B, 'interior', 'Odyssey Hull: wall panels (dark, rib, trim, vent, window frame) and ceiling.',
        'Walls of every room.', ['odyssey_deck'], '', 'White panels with navy band and teal pinstripe.',
        tiling={n: 'framed' for n in ('odyssey_hull_dark.png', 'odyssey_hull_rib.png', 'odyssey_hull_trim.png',
                                      'odyssey_hull_vent.png', 'odyssey_window_frame.png', 'odyssey_ceiling.png')}),
    'odyssey_beam': a('odyssey', OD, B, 'interior', 'Odyssey Beam (side and end).', 'Structural beams.', ['odyssey_hull'], '', 'Graphite beam.'),
    'odyssey_carpet': a('odyssey', OD, B, 'interior', 'Odyssey Carpet.', 'Quarters.', ['odyssey_deck'], '', 'Navy carpet with teal weave.'),
    'odyssey_floor_tile': a('odyssey', OD, B, 'interior', 'Odyssey Floor Tile.', 'Living areas.', ['odyssey_deck'], '', 'Warm pale tile.',
        tiling={'odyssey_floor_tile.png': 'framed'}),
    'odyssey_floor_grate': a('odyssey', OD, B, 'interior', 'Odyssey Floor Grate.', 'Engineering.', ['odyssey_deck'], '', 'Industrial grate.',
        tiling={'odyssey_floor_grate.png': 'framed'}),
    'odyssey_vent': a('odyssey', OD, B, 'interior', 'Odyssey Vent.', 'Walls.', ['odyssey_hull'], '', 'Ventilation grille.'),
    'odyssey_viewport': a('odyssey', OD, B, 'interior', 'Odyssey Viewport: window glass.', 'Windows.', ['odyssey_hull'], '', 'Clear glass.'),
})

# ---------------------------------------------------------------- ores (one family, two batches)
_ORE_SOL = {
    'moon_iron_ore': ('moon', 'lunar_rock', 'iron'), 'moon_copper_ore': ('moon', 'lunar_rock', 'copper'),
    'ilmenite_ore': ('moon', 'lunar_rock', 'ilmenite (black titanium oxide plates; Starhaven\'s own)'),
    'hematite_ore': ('mars', 'mars_rock', 'hematite (grey-red metallic "blueberries"; Starhaven\'s own)'),
    'mars_copper_ore': ('mars', 'mars_rock', 'copper'), 'mars_redstone_ore': ('mars', 'mars_rock', 'redstone'),
    'mercury_iron_ore': ('mercury', 'mercury_rock', 'iron'), 'mercury_gold_ore': ('mercury', 'mercury_rock', 'gold'),
    'venus_gold_ore': ('venus', 'venus_basalt', 'gold'), 'venus_redstone_ore': ('venus', 'venus_basalt', 'redstone'),
    'asteroid_gold_ore': ('asteroid_belt', 'metallic_asteroid', 'gold'),
    'asteroid_diamond_ore': ('asteroid_belt', 'asteroid_rock', 'diamond'),
    'iridium_ore': ('asteroid_belt', 'metallic_asteroid', 'iridium (silver-white dense grains; Starhaven\'s own)'),
    'europa_copper_ore': ('europa', 'vent_rock', 'copper'), 'europa_lapis_ore': ('europa', 'vent_rock', 'lapis'),
    'vent_sulfide_ore': ('europa', 'vent_rock', 'vent sulfides (brassy metallic crusts; Starhaven\'s own)'),
    'titan_coal_ore': ('titan', 'titan_bedrock_ice', 'coal'),
    'enceladus_emerald_ore': ('enceladus', 'enceladus_ice', 'emerald'),
}
_ORE_EXO = {
    'viridia_coal_ore': ('viridia', 'viridia_stone', 'coal'), 'viridia_emerald_ore': ('viridia', 'viridia_stone', 'emerald'),
    'aether_crystal_ore': ('aetheris', 'skystone', 'aether crystal (pale gold light-focusing crystals; Starhaven\'s own)'),
    'aetheris_diamond_ore': ('aetheris', 'skystone', 'diamond'),
    'vulkar_gold_ore': ('vulkar', 'vulkar_basalt', 'gold'), 'vulkar_redstone_ore': ('vulkar', 'vulkar_basalt', 'redstone'),
    'rhenium_ore': ('vulkar', 'vulkar_basalt', 'rhenium (silvery needles in rift rock; Starhaven\'s own)'),
    'neridia_copper_ore': ('neridia', 'neridia_basalt', 'copper'), 'neridia_lapis_ore': ('neridia', 'neridia_basalt', 'lapis'),
    'abyssal_nodules': ('neridia', 'neridia_basalt', 'cobalt-manganese nodules (dark rounded lumps; Starhaven\'s own)'),
    'aurora_emerald_ore': ('aurora', 'aurora_stone', 'emerald'), 'aurora_lapis_ore': ('aurora', 'aurora_stone', 'lapis'),
    'zephyria_coal_ore': ('zephyria', 'zephyr_stone', 'coal'), 'zephyria_copper_ore': ('zephyria', 'zephyr_stone', 'copper'),
    'pelagia_copper_ore': ('pelagia', 'pelagia_tuff', 'copper'), 'pelagia_gold_ore': ('pelagia', 'pelagia_tuff', 'gold'),
    'ferrus_iron_ore': ('ferrus', 'ferrus_rock', 'iron'), 'ferrus_copper_ore': ('ferrus', 'ferrus_rock', 'copper'),
    'ferrus_gold_ore': ('ferrus', 'ferrus_rock', 'gold'),
    'ferrite_ore': ('ferrus', 'ferrus_rock', 'ferrite (dark magnetic metal veins; Starhaven\'s own)'),
    'tempest_copper_ore': ('tempest', 'tempest_stone', 'copper'), 'tempest_redstone_ore': ('tempest', 'tempest_stone', 'redstone'),
    'infernum_gold_ore': ('infernum', 'infernum_basalt', 'gold'), 'infernum_diamond_ore': ('infernum', 'infernum_basalt', 'diamond'),
    'infernum_redstone_ore': ('infernum', 'infernum_basalt', 'redstone'),
    'infernite_ore': ('infernum', 'infernum_basalt', 'infernite (glowing orange-red heat crystals; Starhaven\'s own)'),
    'noctis_coal_ore': ('noctis', 'noctis_stone', 'coal'), 'noctis_lapis_ore': ('noctis', 'noctis_stone', 'lapis'),
    'glacius_iron_ore': ('glacius', 'glacius_rock', 'iron'), 'glacius_emerald_ore': ('glacius', 'glacius_rock', 'emerald'),
    'umbra_diamond_ore': ('umbra', 'umbra_regolith', 'diamond'), 'umbra_redstone_ore': ('umbra', 'umbra_regolith', 'redstone'),
}
for _batch, _table in (('t08_ores_sol', _ORE_SOL), ('t16_ores_exoplanets', _ORE_EXO)):
    for _ore, (_w, _host, _mineral) in _table.items():
        _place = WORLDS[_w]['title'].replace('The ', 'the ')
        ASSETS[_ore] = a('ores', _batch, O, 'rare',
                         f'{_mineral[0].upper() + _mineral[1:]} ore on {_place}, in `{_host}`.',
                         f'Veins and scattered blocks in `{_host}` on {_place} (surface outcrops and caves); mined by '
                         f'the player.', [_host],
                         'Same blob layout as most other ores today, recoloured.',
                         f'The host texels are `{_host}` (its new texture); the mineral follows the family shape for '
                         f'{_mineral.split(" (")[0]}.', priority='high' if _batch == 't08_ores_sol' else 'medium')
        ASSETS[_ore]['host'] = _host
        ASSETS[_ore]['host_world'] = _w
