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

## 7D — Equipment (workstream 7D)

✅ = in the game and tested (`EquipmentGameTests`, `ProgressionGameTests`, real-client screenshots); 🛠 = not done.

### The six families
All are crafted at an ordinary crafting table in the vanilla shapes (material where iron would go, sticks for handles);
the recipes are taught (vanilla recipe-book unlock advancement `starhaven:recipes/equipment/<family>`) the moment the
player holds the material. The PDA handbook chapter of a family (`equipment_<family>`) and the sealing chapter appear
only once one of its recipes is known (`assets/starhaven/handbook_gates.json`). No research, no Fabricator step.

| Family | Material (where) | Items | Purpose | Look |
|---|---|---|---|---|
| ✅ **Titanium** | `titanium_ingot` (Moon: ilmenite) | sword, pickaxe, axe, shovel, hoe, helmet, chestplate, leggings, boots | light explorer kit: highest enchantability (18), between iron and diamond; armour softens falls | blue-grey brushed metal, white enamel, teal bindings; open-face helmet with a teal brow band, sleek plates |
| ✅ **Infernite forge gear** | `infernite_ingot` (Infernum) | Forge Pickaxe, Forge Axe, Forge Shovel, helmet, chestplate, leggings, boots | auto-smelting tools; heat armour; nothing burns in lava | basalt-black metal with glowing orange seams; jagged double-pointed pick, glowing axe edge; closed visor with two glowing slits, a glowing crest, a V of heat on the chest |
| ✅ **Ferrite excavation gear** | `ferrite_ingot` (Ferrus) | Excavator (pickaxe), Trench Shovel, Hard Hat, chestplate, leggings, boots | 3×3 excavation, very durable but slow; mining-hazard armour | rust-red heavy iron, safety-yellow/black hazard bands; pick-hammer head, square trench blade with a D-grip; a hard hat with a lamp and brim (open face), bulky shoulders, steel-toe boots |
| ✅ **Abyssal diving gear** | `abyssal_nodule` (Neridia) | pickaxe, shovel, Diving Helmet, chestplate, leggings, Fin Boots | mining and moving under water | deep-teal nodular shell, bioluminescent cyan dots, coral-red bands; hooked claw pick, ribbed shell scoop; a diving helmet with a big porthole, scaled chest, two air cylinders on the back |
| ✅ **Cryo-crystal gear** | `cryo_crystal` (Glacius) | Rimeglass Sword, helmet, chestplate, leggings, boots | cold-world combat and freezing protection | pale translucent crystal facets; a wide faceted blade with a bright ridge and crystal-shard guard; a crown of crystal points, a crystal heart in a faceted cuirass, shoulder spikes |
| ✅ **Verdant gardening gear** | `vitalis_root` (Aurora) | Verdant Hoe, Verdant Garden Boots | farming | green vitalis bio-wood, gold buds, blue-violet glowwood handle wrapped in vine; a leaf-shaped blade; vine-wrapped boots with leaf cuffs |
Plus the ✅ **Suit Seal Kit** (Fabricator, Equipment: 1 titanium ingot, 1 copper ingot, 2 wool; no gate).

### Abilities (exact)
| Family | Tools | Armour, each piece | Full set (4 pieces) |
|---|---|---|---|
| Titanium | — (enchantability 18) | 2 protection points vs falls (`#minecraft:is_fall`) | +5 % movement speed |
| Infernite | **Auto-smelt**: every mined drop becomes its furnace result, one for one, after the loot table ran (so Fortune multiplies raw drops first); not with Silk Touch (the block drops whole), not while sneaking (raw drops), drops without a smelting recipe unchanged; no smelting XP. Items are fire-resistant (float in lava). | 3 points vs fire/lava (`#minecraft:is_fire`), burning time −10 %, movement −2 % | burning time −20 % more (−60 % in all) |
| Ferrite | **Excavate**: the block plus its 3×3 plane facing the player (the axis the player looks along; looking >50° up/down: horizontal), each extra block broken by the player's own game mode (`ServerPlayerGameMode.destroyBlock`: drops with the tool's enchantments, durability, Fabric break events, protection), only if the tool is right for it, it has no block entity, is not harder than 1.6× the centre + 0.5 (stone never takes obsidian), and the player may interact there; stops before the tool would break; sneak = single block. While excavating (holding it, not sneaking) block-break speed ×0.4. Durability 2,400. | 3 points vs blasts, falling blocks/anvils, stalactites, stalagmites (`starhaven:equipment_mining`), +0.15 explosion knockback resistance, 0.05 knockback resistance, movement −2 % | +0.1 knockback resistance (0.3 in all) |
| Abyssal | **Water mining**: no ×0.2 under-water slowdown and no ÷5 floating slowdown while held | +0.15 water movement efficiency (Depth Strider-like) | the water-mining effect for any tool |
| Cryo | **Frostbite**: Slowness I 2 s on hit; +3 damage to fire-immune targets (blazes, magma cubes, heat-born wildlife); attack speed 1.8 | 3 points vs freezing (`#minecraft:is_freezing`); powder snow cannot freeze the wearer (`#minecraft:freeze_immune_wearables`) | **Frost ward**: a melee attacker that hurts you gets Slowness I 2 s |
| Verdant | **Harvest**: use on a ripe crop → harvested with the hoe's loot (Fortune works) and replanted with one seed taken out of that harvest (no seed, no replant; unripe: nothing); on soil tills 3×3 (sneak: one) at 1 durability a block | Boots: **garden step** — never trample farmland, berry bushes neither hurt nor slow | — |
Protection points are added to the enchantments' points before vanilla's cap (`CombatRules`: 20 points = 80 %): a
titanium set with Feather Falling IV boots reaches exactly the cap (tested). Starhaven hazards keep their counters:
vacuum (the suit), cold/heat breathing (Thermal Lining), Venus/Europa pressure (Pressure Layer), radiation (Radiation
Shielding), Infernum radiant heat (Radiant Heat Shield; it is fire damage, so fire protection — enchanted or infernite —
softens it within the same cap, as Fire Protection always did), Glacius deep cold (Thermal Lining; freeze damage, same).

### Suit sealing (spacesuit integration, §30)
- Family armour is ordinary armour: never sealed against vacuum, never holds oxygen (tested: capacity 0, total 0).
- Smithing Table: **Suit Seal Kit** (template) + family armour piece (base, tag `starhaven:sealable_armor`, not already
  sealed) + the **matching** spacesuit piece (addition, used up) → the same armour piece with `starhaven:suit_sealed`
  (stats, enchantments, damage, trims and abilities kept). A chestplate takes over the suit chestplate's modules and
  jetpack propellant. Recipe type `starhaven:suit_seal` (no fixed result: invisible to recipe books and audits).
- `Suits.isSuitPiece(stack, slot)` (spacesuit item or sealed piece for that slot) is now what every suit rule checks:
  `Oxygen.wearsFullSuit`, module installation, Viridia spores (closed helmet), Pelagia tidebloom stings (chestplate).
- Oxygen is unchanged: the suit's supply (player attachment, 300/600/1,200 by module) plus tanks; sealed armour adds no
  capacity (tested equal to the plain spacesuit). Any mix of sealed pieces and spacesuit pieces is a full suit.
- Tooltips: every armour piece says "Suit-sealed …" or "Breathable air only: not sealed …" and how to seal it.

### Balance against Netherite
Numbers read from the items by the GameTest `balanceTable` (`build/gametest/equipment-balance.txt`). Netherite stays the
best all-rounder: no family matches it in armour (20), toughness (3), attack damage or mining speed (9); only the
Excavator/Trench Shovel exceed its durability, by design, and every excavated block costs durability (≈ 267 full 3×3
digs).

| item | durability | mining speed | attack damage | attack speed | enchantability | armour | toughness | knockback res. |
|---|---|---|---|---|---|---|---|---|
| starhaven:titanium_sword | 780 |  | 6.5 | 1.7 | 18 |  |  |  |
| starhaven:titanium_pickaxe | 780 | 7.0 | 4.5 | 1.2 | 18 |  |  |  |
| starhaven:titanium_axe | 780 | 7.0 | 9.0 | 1.0 | 18 |  |  |  |
| starhaven:titanium_shovel | 780 | 7.0 | 5.0 | 1.0 | 18 |  |  |  |
| starhaven:titanium_hoe | 780 | 7.0 | 1.0 | 3.5 | 18 |  |  |  |
| starhaven:titanium_helmet | 242 |  |  |  | 18 | 2 | 1.0 | 0.0 |
| starhaven:titanium_chestplate | 352 |  |  |  | 18 | 6 | 1.0 | 0.0 |
| starhaven:titanium_leggings | 330 |  |  |  | 18 | 5 | 1.0 | 0.0 |
| starhaven:titanium_boots | 286 |  |  |  | 18 | 2 | 1.0 | 0.0 |
| starhaven:infernite_pickaxe | 1250 | 7.5 | 5.0 | 1.2 | 9 |  |  |  |
| starhaven:infernite_axe | 1250 | 7.5 | 9.0 | 1.0 | 9 |  |  |  |
| starhaven:infernite_shovel | 1250 | 7.5 | 5.5 | 1.0 | 9 |  |  |  |
| starhaven:infernite_helmet | 330 |  |  |  | 9 | 3 | 2.0 | 0.0 |
| starhaven:infernite_chestplate | 480 |  |  |  | 9 | 7 | 2.0 | 0.0 |
| starhaven:infernite_leggings | 450 |  |  |  | 9 | 6 | 2.0 | 0.0 |
| starhaven:infernite_boots | 390 |  |  |  | 9 | 3 | 2.0 | 0.0 |
| starhaven:ferrite_pickaxe | 2400 | 5.5 | 5.0 | 1.0 | 8 |  |  |  |
| starhaven:ferrite_shovel | 2400 | 5.5 | 5.5 | 0.8 | 8 |  |  |  |
| starhaven:ferrite_helmet | 396 |  |  |  | 8 | 3 | 2.5 | 0.05 |
| starhaven:ferrite_chestplate | 576 |  |  |  | 8 | 7 | 2.5 | 0.05 |
| starhaven:ferrite_leggings | 540 |  |  |  | 8 | 5 | 2.5 | 0.05 |
| starhaven:ferrite_boots | 468 |  |  |  | 8 | 3 | 2.5 | 0.05 |
| starhaven:abyssal_pickaxe | 1100 | 7.0 | 4.0 | 1.2 | 16 |  |  |  |
| starhaven:abyssal_shovel | 1100 | 7.0 | 4.5 | 1.0 | 16 |  |  |  |
| starhaven:abyssal_helmet | 264 |  |  |  | 16 | 2 | 1.0 | 0.0 |
| starhaven:abyssal_chestplate | 384 |  |  |  | 16 | 5 | 1.0 | 0.0 |
| starhaven:abyssal_leggings | 360 |  |  |  | 16 | 4 | 1.0 | 0.0 |
| starhaven:abyssal_boots | 312 |  |  |  | 16 | 2 | 1.0 | 0.0 |
| starhaven:cryo_sword | 900 |  | 7.0 | 1.8 | 14 |  |  |  |
| starhaven:cryo_helmet | 198 |  |  |  | 14 | 2 | 1.5 | 0.0 |
| starhaven:cryo_chestplate | 288 |  |  |  | 14 | 6 | 1.5 | 0.0 |
| starhaven:cryo_leggings | 270 |  |  |  | 14 | 5 | 1.5 | 0.0 |
| starhaven:cryo_boots | 234 |  |  |  | 14 | 2 | 1.5 | 0.0 |
| starhaven:verdant_hoe | 640 | 6.0 | 1.0 | 3.0 | 16 |  |  |  |
| starhaven:verdant_boots | 156 |  |  |  | 16 | 1 | 0.0 | 0.0 |
| minecraft:netherite_sword | 2031 |  | 8.0 | 1.6 | 15 |  |  |  |
| minecraft:netherite_pickaxe | 2031 | 9.0 | 6.0 | 1.2 | 15 |  |  |  |
| minecraft:netherite_axe | 2031 | 9.0 | 10.0 | 1.0 | 15 |  |  |  |
| minecraft:netherite_shovel | 2031 | 9.0 | 6.5 | 1.0 | 15 |  |  |  |
| minecraft:netherite_hoe | 2031 | 9.0 | 1.0 | 4.0 | 15 |  |  |  |
| minecraft:netherite_helmet | 407 |  |  |  | 15 | 3 | 3.0 | 0.1 |
| minecraft:netherite_chestplate | 592 |  |  |  | 15 | 8 | 3.0 | 0.1 |
| minecraft:netherite_leggings | 555 |  |  |  | 15 | 6 | 3.0 | 0.1 |
| minecraft:netherite_boots | 481 |  |  |  | 15 | 3 | 3.0 | 0.1 |
| minecraft:diamond_pickaxe | 1561 | 8.0 | 5.0 | 1.2 | 10 |  |  |  |
| minecraft:diamond_sword | 1561 |  | 7.0 | 1.6 | 10 |  |  |  |
| minecraft:iron_pickaxe | 250 | 6.0 | 4.0 | 1.2 | 14 |  |  |  |
(attack damage/speed as on the tooltip, base 1 and 4 included; armour per piece; Netherite/diamond/iron rows from vanilla.)

| Set (4 pieces) | armour | toughness | knockback | specialty |
|---|---|---|---|---|
| Netherite | 20 | 12 | 0.4 | — (fire-resistant items) |
| Titanium | 15 | 4 | 0 | 8 pts vs falls, +5 % speed, enchantability 18 |
| Infernite | 19 | 8 | 0 | 12 pts vs fire, −60 % burning, fire-resistant items; −8 % speed; enchantability 9 |
| Ferrite | 18 | 10 | 0.3 | 12 pts vs mining hazards, +0.6 blast knockback res.; −8 % speed; enchantability 8 |
| Abyssal | 13 | 4 | 0 | +0.6 water movement, water mining with any tool; enchantability 16 |
| Cryo | 15 | 6 | 0 | 12 pts vs freezing, powder-snow-proof, frost ward; least durable (×18); enchantability 14 |
Trade-offs: titanium = weaker than diamond but very enchantable; infernite = strong but heavy and hard to enchant;
ferrite = durable/excavating but slow, heavy and the hardest to enchant; abyssal = weak on land; cryo = brittle;
verdant = barely armour.

### Id contract (never rename or remove)
Items (36): `titanium_{sword,pickaxe,axe,shovel,hoe,helmet,chestplate,leggings,boots}`,
`infernite_{pickaxe,axe,shovel,helmet,chestplate,leggings,boots}`, `ferrite_{pickaxe,shovel,helmet,chestplate,leggings,boots}`,
`abyssal_{pickaxe,shovel,helmet,chestplate,leggings,boots}`, `cryo_{sword,helmet,chestplate,leggings,boots}`,
`verdant_{hoe,boots}`, `suit_seal_kit`. Armour materials: `starhaven:{titanium,infernite,ferrite,abyssal,cryo,verdant}`.
Data component `starhaven:suit_sealed` (boolean). Recipe serializer `starhaven:suit_seal`. Creative tab
`starhaven:equipment`. Tags: item `starhaven:sealable_armor`; damage type `starhaven:equipment_{fall,heat,mining,cold}`.
Recipes `starhaven:<item>` + `starhaven:suit_seal`; advancements `starhaven:recipes/equipment/<family>`.

### Hooks for 7E (unique rewards)
`com.starhaven.equipment`: `Family` (protection kind and points per piece), `EquipmentItems.*_TIER` / `*_ARMOR`
(reuse a tier or armour material), `FamilyItem.Ability` (AUTO_SMELT, EXCAVATE, WATER_MINING, FROSTBITE, HARVEST,
GARDEN_STEP — looked up through the `FamilyItem` interface, never by id, so a unique item can combine any of them),
`FamilyArmorItem` / `FamilyTools.*` (subclass for a reward), `EquipmentAbilities` (the ability code), the
`starhaven:sealable_armor` tag (add a reward armour to make it sealable).

### Files
Code `src/main/java/com/starhaven/equipment/`, mixins `mixin/equipment/` (block drops, destroy speed, protection points,
farmland, berry bush), `client/screen/HandbookGates`. Data `tools/data/generate_stage7_equipment_data.py`; art
`tools/art/generate_stage7_equipment.py` (contact sheet `docs/screenshots/spoilers/equipment/contact_sheet_equipment.png`).
Tests `src/gametest/java/com/starhaven/test/EquipmentGameTests.java`; screenshots `EquipmentShots`
(`./gradlew runEquipmentShots`, marker `equipment-shots`).

### Screenshots (real dev client under Xvfb, `runEquipmentShots`, 2026-12-05, after the 7C merge)
`docs/screenshots/spoilers/equipment/`: `eq_lineup_front/back` (all six families side by side on a player model),
`eq_<family>_front/side/back` (each set on a player model, holding the family tool), `eq_held_3p_front_<family>` (the
player wearing the set, third person), `eq_held_fp_*` (one tool per family in first person; all 14 were shot, six kept),
`eq_inventory_icons` (every icon in the inventory, with an armour tooltip on two-line entries), `eq_smithing_seal` (a
Smithing Table sealing a titanium helmet with the spacesuit helmet; the log confirms the result is sealed), and the
contact sheet. Observations: the six sets read as different at a glance (light/teal, black with glowing seams,
rust with hazard bands and a hard hat, teal porthole diver, pale crystal, green garden boots); the first long tooltip
ran off the screen at GUI scale 2 and was split into two-line entries (checked again in the second run). Software
rendering only (no GPU, no shaders).
## 7E — ancient exploration: everything a player should discover alone

Code: `com.starhaven.ancient` (designs in `ancient.ruin.RuinDesigns`, `Complexes`, `GreatSites`). Model previews of
the guardians: `docs/screenshots/spoilers/ruins/ancient_preview_*.png`; in-game shots in the same folder.

### Where the ruins are (structure sets, chunks spacing/separation; `tools/data/generate_stage7_ruins.py`)
| tier | worlds | spacing |
|---|---|---|
| small (shrine, watchtower, half-buried dome, monolith ring, broken engine) | Moon, Mars, Mercury, Venus, Europa, Titan, Enceladus, Viridia, Aetheris, Vulkar, Zephyria, Aurora, Ferrus, Tempest, Infernum, Noctis, Glacius, Umbra | 20/6 (Moon, Mars 18/6; Aetheris 16/5; Enceladus, Infernum 24/8) |
| orbital fragment (a quarter-arc of a vast broken ring with a pod) | lunar, Mars, Jupiter, Saturn, Halcyon, Elysian, Obsidian, Nyx orbit | 32/10, never within 96 + 12 blocks of the station line |
| complex / research facility (buried; pavilion + stair + hall + 2 wings + puzzle room + sealed vault) | Moon, Mars, Mercury, Titan, Viridia, Aurora, Ferrus, Glacius | 44/14 |
| sunken temple (sea floor ≥ 16 deep) | Neridia, Pelagia | 28/9 |
| vault (two puzzle rooms in a row, pit crossing, hidden closet) | Moon, Vulkar, Tempest, Noctis, Umbra | 64/20 |
| great site | **Bastion** (Mars), **Hollow Temple** (Viridia), **Orrery Citadel** (Jupiter orbit) | 144/48 (citadel 96/32) |

A ruin keeps clear (by placement arithmetic) of its world's larger ruins: orbital 4 chunks, sunken 6, small 7, complex 9,
vault 10. Pelagia has no small ruins (only sunken temples). Spacings were tuned on the first census (9/3 gave 30–45
small ruins per km², which was spam).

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
   short claws down its length. Health 340, armour 9 (was 260/8: two players who never dodged won in 38 s).
   - *Burrow* (roar, 16 ticks of digging — still hittable — then under the floor, out of reach for 30 ticks): picks the
     nearest player's spot 24 ticks before it bursts out there (dust, cracking floor, green ring of 2.4, rumbles):
     14 crush damage and a launch. The ring follows its target for 8 ticks, then holds still for the last 16 (0.8 s):
     keep moving, or walk off it once it stops. Then *dazed* 34 ticks, guard down.
   - *Spit* (18 ticks: rears back, throat glows, gurgle): 3 globs in a fan (5 in phase 2), 6 damage and slowness,
     slow and arcing — sidestep or block.
   - *Lunge* (within 5.5 blocks; 12 ticks: head back, jaws wide; aim locks after 8): an 8-tick dash, 12 damage,
     blockable.
   - Phase 2 (≤ 40 %): burrows after every spit, more globs.
3. **The Gyre Warden** (Jupiter orbit, the Orrery Citadel: a ribbed sphere of radius 12 in a broken torus ring of
   corridor (radius 31, two gaps you fly across), three pods outward on the ring with the power cells; the gate room's
   power puzzle opens into the sphere. Inside the sphere and the gate room an ancient gravity field of 0.5 g; the ring
   has none). A floating machine: a violet-white glowing core in six stone shell plates with violet seams, three
   turning stone rings (two of them vertical), four spikes. Health 280, armour 14 (was 240: two players who never dodged sometimes won).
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
