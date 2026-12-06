# Equipment specifications — Starhaven (public)

Asset brief for the player's equipment from Stages 1-6 of Starhaven (Fabric mod for Minecraft Java 1.21.1, mod id `starhaven`): the spacesuit and its armour layers, suit modules, PDA, scanner, oxygen tanks and the other tools and consumables that need art. Written for an external asset author who cannot see the code; ids, paths and numbers are read from the code. Machine-readable list: `docs/assets/manifest/equipment.json`.

## Conventions

### Item icons

- `item_flat`: one 16 x 16 PNG per item at `assets/starhaven/textures/item/<id>.png`, RGBA, transparent background,
  original pixel art (clean white panels, coloured accents, dark mechanics, lit displays; no noise, no recolours, no
  copied assets). Models are generated: tools and weapons use `minecraft:item/handheld` (held diagonally like vanilla
  tools: draw the head top-right, the handle bottom-left), everything else `minecraft:item/generated` (held flat).
- Extra states (fill levels, active, pulling) are extra 16 x 16 PNGs named `<id>_<state>.png`; Claude wires them with
  item model overrides and predicates (`ItemProperties`). No custom display transforms exist today; propose one only
  if a 3D held model is delivered (`java_block_model` item model JSON with `display` for the hands).
- Durability-style bars that exist today are drawn by the game (oxygen, water, charge); icons need not show them, but
  fill-level states are welcome where the section asks for them.

### Armour layer textures (vanilla humanoid armour, 64 x 32)

Minecraft 1.21.1 draws worn armour on the vanilla humanoid armour model from two 64 x 32 textures per material:
`assets/starhaven/textures/models/armor/<material>_layer_1.png` (helmet, chestplate, boots) and
`<material>_layer_2.png` (leggings). The geometry is fixed (vanilla boxes, slightly inflated: +1.0 px for layer 1,
+0.5 px for layer 2); only the paint changes. Box UV, 1 texel = 1 px of the player model:

| Region (layer) | Box (w x h x d px) | Texture area (x, y, w, h) | Face order inside the area |
|---|---|---|---|
| Head (layer 1: helmet) | 8 x 8 x 8 | 0, 0, 32, 16 | top 8-16/0-8, bottom 16-24/0-8; row 8-16: right 0-8, front 8-16, left 16-24, back 24-32 |
| Hat overlay (layer 1: helmet, drawn 0.5 px further out) | 8 x 8 x 8 | 32, 0, 32, 16 | same layout shifted +32 in x |
| Body (layer 1: chestplate; layer 2: leggings waist) | 8 x 12 x 4 | 16, 16, 24, 16 | top 20-28/16-20, bottom 28-36/16-20; row 20-32: right 16-20, front 20-28, left 28-32, back 32-40 |
| Right arm (layer 1: chestplate; left arm mirrors it) | 4 x 12 x 4 | 40, 16, 16, 16 | top 44-48/16-20, bottom 48-52/16-20; row 20-32: outer 40-44, front 44-48, inner 48-52, back 52-56 |
| Right leg (layer 1: boots, paint the lower part; layer 2: leggings; left leg mirrors) | 4 x 12 x 4 | 0, 16, 16, 16 | top 4-8/16-20, bottom 8-12/16-20; row 20-32: outer 0-4, front 4-8, inner 8-12, back 12-16 |

Rules: transparent pixels are not drawn (use them to shape edges); no translucency (armour is cutout); no emissive
pixels (worn armour has no glow pass today); dyeable tint is not used. The left arm and leg reuse the right ones
mirrored, so the two sides are identical. Geometry cannot be added through the layers (hard-hat brims, tanks, fins,
spikes and portholes are painted onto the vanilla boxes); a true 3D worn model would need a custom armour renderer
(Claude can integrate one from a `bbmodel_entity` attachment, see "optional 3D" notes).

**Trims.** Armour items in the vanilla tag `minecraft:trimmable_armor` get vanilla armour trims (smithing template +
material) drawn automatically over the layers with vanilla's own trim textures; no asset is needed for that. The
inventory icons do not show trims (no `trim_type` overrides exist); Claude can add vanilla-style trim icon overrides
using vanilla's trim overlay textures, so new icons should leave the usual trim-overlay areas readable.

### Dynamic textures (how states reach an icon)

Item icons can switch with item model overrides on a numeric predicate that Claude registers in Java (`ItemProperties.register`), read from the item's data components: `starhaven:o2` (oxygen held), `starhaven:water`, `starhaven:detector_target`, `starhaven:suit_modules` (list on the torso), `starhaven:jetpack_fuel`; or from use state (using / gliding). Today only vanilla bars show these values. Each section lists the states worth drawing and the predicate it would use.

## Summary

| Id | Name | Category | Priority | Status | Deliver |
|---|---|---|---|---|---|
| `starhaven:spacesuit` | Spacesuit (armour layers) | armor | high | needs_improvement | armor_layers |
| `starhaven:spacesuit_helmet` | Spacesuit Helmet | armor | high | needs_improvement | item_flat |
| `starhaven:spacesuit_chestplate` | Spacesuit Torso | armor | high | needs_improvement | item_flat |
| `starhaven:spacesuit_leggings` | Spacesuit Leggings | armor | high | needs_improvement | item_flat |
| `starhaven:spacesuit_boots` | Spacesuit Boots | armor | high | needs_improvement | item_flat |
| `starhaven:pda` | Personal Data Assistant | tools_weapons | high | needs_improvement | item_flat |
| `starhaven:scanner` | Scanner | tools_weapons | high | needs_improvement | item_flat |
| `starhaven:habitat_builder` | Habitat Builder | tools_weapons | medium | needs_improvement | item_flat |
| `starhaven:gravimeter` | Gravimeter | tools_weapons | low | needs_improvement | item_flat |
| `starhaven:resource_detector` | Resource Detector | tools_weapons | medium | needs_improvement | item_flat |
| `starhaven:advanced_resource_detector` | Advanced Resource Detector | tools_weapons | medium | needs_improvement | item_flat |
| `starhaven:gossamer_glider` | Gossamer Glider | tools_weapons | medium | needs_improvement | item_flat |
| `starhaven:oxygen_tank` | Oxygen Tank | oxygen_life_support | high | needs_improvement | item_flat |
| `starhaven:high_capacity_oxygen_tank` | High-Capacity Oxygen Tank | oxygen_life_support | high | needs_improvement | item_flat |
| `starhaven:oxygen_candle` | Oxygen Candle | oxygen_life_support | low | ok_reference | keep |
| `starhaven:emergency_shelter_pack` | Emergency Shelter Pack | oxygen_life_support | low | needs_improvement | item_flat |
| `starhaven:water_canister` | Water Canister | oxygen_life_support | low | needs_improvement | item_flat |
| `starhaven:suit_oxygen_reserve` | Suit Module: Oxygen Reserve | oxygen_life_support | low | ok_reference | keep |
| `starhaven:suit_life_support` | Suit Module: Advanced Life Support | oxygen_life_support | low | ok_reference | keep |
| `starhaven:suit_thermal_lining` | Suit Module: Thermal Lining | oxygen_life_support | low | ok_reference | keep |
| `starhaven:suit_radiation_shielding` | Suit Module: Radiation Shielding | oxygen_life_support | low | ok_reference | keep |
| `starhaven:suit_pressure_layer` | Suit Module: Pressure Layer | oxygen_life_support | low | ok_reference | keep |
| `starhaven:suit_radiant_shield` | Suit Module: Radiant Heat Shield | oxygen_life_support | low | ok_reference | keep |
| `starhaven:suit_maneuvering_unit` | Suit Module: Maneuvering Unit | oxygen_life_support | medium | needs_improvement | item_flat |
| `starhaven:suit_helmet_lamp` | Suit Module: Helmet Lamp | oxygen_life_support | medium | needs_improvement | item_flat |
| `starhaven:jetpack` | Jetpack | oxygen_life_support | medium | needs_improvement | item_flat |
| `starhaven:repair_kit` | Repair Kit | other | low | ok_reference | keep |
| `starhaven:portable_power_cell` | Portable Power Cell | other | low | ok_reference | keep |
| `starhaven:fuel_canister` | Fuel Canister | other | low | ok_reference | keep |
| `starhaven:sample_canister` | Sample Canister | other | low | ok_reference | keep |
| `starhaven:vitalis_salve` | Vitalis Salve | other | low | ok_reference | keep |
| `starhaven:reef_tonic` | Reef Tonic | other | low | ok_reference | keep |
| `starhaven:gene_therapy_kit` | Gene-Therapy Kit | other | low | ok_reference | keep |

Counts: 33 assets — armor: high 5; tools_weapons: high 2, low 1, medium 4; oxygen_life_support: high 2, low 9, medium 3; other: low 7.

Skipped on purpose (one line each): `starhaven:emergency_beacon` (retired item, kept registered only for old worlds); vehicle kits, packed vehicles and vehicle/ship upgrades (vehicle workstream); habitat plating items (habitat workstream); plain materials, ingots, ores and food (ordinary resource icons that already read fine).

## Armour — the spacesuit

### starhaven:spacesuit

**Spacesuit armour layers** (armour material `starhaven:spacesuit`) — what the player wears on every world; seen constantly by other players and in third person.

| Field | Value |
|---|---|
| Material id | `starhaven:spacesuit` (defense helmet 2, chest 5, legs 4, boots 2; toughness 0; enchantability 9; repair iron ingot; iron equip sound) |
| Category / priority / status | armor / high / needs_improvement |
| Current textures | `assets/starhaven/textures/models/armor/spacesuit_layer_1.png` (helmet, torso, boots) and `spacesuit_layer_2.png` (leggings), 64 x 32 each, generated by `tools/art/generate_textures.py` |
| Renderer | vanilla humanoid armour (cutout, no glow pass); `SpacesuitItem` extends `ArmorItem` |
| Trims | not trimmable (not in `minecraft:trimmable_armor`); keep it that way unless asked |

**Current look.** White pressure-suit panels with teal stripes and orange accents, dark mechanics; the helmet has a dark navy visor with a cyan glint and an orange chin light, the back carries a blue-lit life-support pack; the leggings have teal knee bands and orange piping.

**Direction.** A believable, friendly hard-suit: clean white panels with panel lines, teal stripe identity, orange accents and lights, a big dark visor on the helmet (front 8 x 8 face of the head and hat overlay: the visor should cover most of the front with a cyan highlight), shoulder/back life-support pack painted on the body back (32-40 x 20-32) with a lit blue indicator, gloves on the arm ends, boot treads on the leg bottoms. Since geometry is fixed, suggest depth with shading. The helmet hat overlay can carry a slightly larger visor rim.

**Optional 3D (Claude integrates).** A `bbmodel_entity` "suit attachments" model (back pack with lights, helmet lamp housing, maneuvering thrusters) drawn by a custom render layer; deliver as separate groups named `pack`, `lamp`, `thrusters` so modules can toggle them.

**Deliver** (`armor_layers`): `incoming/spacesuit/spacesuit_layer_1.png`, `incoming/spacesuit/spacesuit_layer_2.png` (64 x 32 RGBA, vanilla layout below).

### starhaven:spacesuit_helmet

**Spacesuit Helmet** — Part of the four-piece spacesuit that keeps the player alive in vacuum (oxygen, hazards); worn all the time off-world.

| Field | Value |
|---|---|
| Item id | `starhaven:spacesuit_helmet` |
| Category / priority / status | armor / high / needs_improvement |
| Stack / durability / stats | 1; durability 220 (vanilla helmet base 11 x 20); defense 2 |
| Current model | `assets/starhaven/models/item/spacesuit_helmet.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/spacesuit_helmet.png`, 16 x 16, generated by `tools/art/generate_textures.py` |
| Code | `src/main/java/com/starhaven/item/SpacesuitItem.java` (registered in registry/ModItems.java suit()) |
| Dynamic today | none |
| Worn | armour slot `head`; material `starhaven:spacesuit`, layers `spacesuit_layer_1/2` (see `starhaven:spacesuit`); not in `minecraft:trimmable_armor` (no trims) |

**Direction.** Icon of a round space helmet seen three-quarter: white shell, big dark visor with a cyan glint, teal stripe, small orange lamp; readable at 16 px next to vanilla helmets.

**Deliver** (`item_flat`, 16 x 16 RGBA each): `incoming/spacesuit_helmet/spacesuit_helmet.png`.

### starhaven:spacesuit_chestplate

**Spacesuit Torso** — The suit torso: carries the suit modules (`starhaven:suit_modules`, 3 slots) and the jetpack propellant (`starhaven:jetpack_fuel`).

| Field | Value |
|---|---|
| Item id | `starhaven:spacesuit_chestplate` |
| Category / priority / status | armor / high / needs_improvement |
| Stack / durability / stats | 1; durability 320; defense 5 |
| Current model | `assets/starhaven/models/item/spacesuit_chestplate.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/spacesuit_chestplate.png`, 16 x 16, generated by `tools/art/generate_textures.py` |
| Code | `src/main/java/com/starhaven/registry/ModItems.java` survival/Suits.java (SLOTS = 3) |
| Dynamic today | none (modules are data only; nothing shows on the icon or the worn suit) |
| Worn | armour slot `chest`; material `starhaven:spacesuit`, layers `spacesuit_layer_1/2` (see `starhaven:spacesuit`); not in `minecraft:trimmable_armor` (no trims) |

| Extra state | Trigger (Claude wires it) | What it shows |
|---|---|---|
| `modules` | proposal: `starhaven:modules` = installed module count 0..3 | small indicator lights on the chest panel (1-3 lit) |

**Direction.** Suit torso icon with the chest control panel and a hint of the back pack.

**Deliver** (`item_flat`, 16 x 16 RGBA each): `incoming/spacesuit_chestplate/spacesuit_chestplate.png`, `incoming/spacesuit_chestplate/spacesuit_chestplate_modules.png`.

### starhaven:spacesuit_leggings

**Spacesuit Leggings** — Suit legs (pressure layer of the four-piece suit).

| Field | Value |
|---|---|
| Item id | `starhaven:spacesuit_leggings` |
| Category / priority / status | armor / high / needs_improvement |
| Stack / durability / stats | 1; durability 300; defense 4 |
| Current model | `assets/starhaven/models/item/spacesuit_leggings.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/spacesuit_leggings.png`, 16 x 16, generated by `tools/art/generate_textures.py` |
| Code | `src/main/java/com/starhaven/registry/ModItems.java` |
| Dynamic today | none |
| Worn | armour slot `legs`; material `starhaven:spacesuit`, layers `spacesuit_layer_1/2` (see `starhaven:spacesuit`); not in `minecraft:trimmable_armor` (no trims) |

**Direction.** White suit trousers with teal knee bands and orange piping.

**Deliver** (`item_flat`, 16 x 16 RGBA each): `incoming/spacesuit_leggings/spacesuit_leggings.png`.

### starhaven:spacesuit_boots

**Spacesuit Boots** — Suit boots of the four-piece spacesuit.

| Field | Value |
|---|---|
| Item id | `starhaven:spacesuit_boots` |
| Category / priority / status | armor / high / needs_improvement |
| Stack / durability / stats | 1; durability 260; defense 2 |
| Current model | `assets/starhaven/models/item/spacesuit_boots.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/spacesuit_boots.png`, 16 x 16, generated by `tools/art/generate_textures.py` |
| Code | `src/main/java/com/starhaven/registry/ModItems.java` |
| Dynamic today | none |
| Worn | armour slot `feet`; material `starhaven:spacesuit`, layers `spacesuit_layer_1/2` (see `starhaven:spacesuit`); not in `minecraft:trimmable_armor` (no trims) |

**Direction.** Chunky white boots with dark treads and a teal cuff.

**Deliver** (`item_flat`, 16 x 16 RGBA each): `incoming/spacesuit_boots/spacesuit_boots.png`.

## Tools

### starhaven:pda

**Personal Data Assistant** — Right-click to open the database, blueprints, survival notes, the handbook and destinations; the player's main reference tool.

| Field | Value |
|---|---|
| Item id | `starhaven:pda` |
| Category / priority / status | tools_weapons / high / needs_improvement |
| Stack / durability / stats | 1 |
| Current model | `assets/starhaven/models/item/pda.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/pda.png`, 16 x 16, generated by `tools/art/generate_textures.py` |
| Code | `src/main/java/com/starhaven/item/PdaItem.java` |
| Dynamic today | none |

**Direction.** A rugged handheld tablet: white frame, teal accents, lit cyan screen with a few UI lines; reads as "sci-fi datapad", not a phone. Optional: a 3D in-hand model (`java_block_model`, 1-2 px thick slab) held like a map.

**Deliver** (`item_flat`, 16 x 16 RGBA each): `incoming/pda/pda.png`.

### starhaven:scanner

**Scanner** — Hold right-click on rocks, ores, ice and other discoveries for 1.5 s (30 ticks, range 6 blocks) to scan them into the PDA; the player holds it up like a spyglass.

| Field | Value |
|---|---|
| Item id | `starhaven:scanner` |
| Category / priority / status | tools_weapons / high / needs_improvement |
| Stack / durability / stats | 1 |
| Current model | `assets/starhaven/models/item/scanner.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/scanner.png`, 16 x 16, generated by `tools/art/generate_textures.py` |
| Code | `src/main/java/com/starhaven/item/ScannerItem.java` (UseAnim.SPYGLASS, SCAN_TICKS 30) |
| Dynamic today | none |

| Extra state | Trigger (Claude wires it) | What it shows |
|---|---|---|
| `scanning` | proposal: `starhaven:scanning` = 1 while in use | emitter lit, screen bright (a 2-frame flicker welcome) |

**Direction.** A pistol-grip handheld scanner with an emitter head and a small screen; teal/white with an orange trigger.

**Deliver** (`item_flat`, 16 x 16 RGBA each): `incoming/scanner/scanner.png`, `incoming/scanner/scanner_scanning.png`.

### starhaven:habitat_builder

**Habitat Builder** — Hold it to see a live preview of the selected habitat module; right-click the ground or a module port to build it, the air to choose another module, sneak-right-click a module to take it down (full refund); also repairs damaged modules.

| Field | Value |
|---|---|
| Item id | `starhaven:habitat_builder` |
| Category / priority / status | tools_weapons / medium / needs_improvement |
| Stack / durability / stats | 1 |
| Current model | `assets/starhaven/models/item/habitat_builder.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/habitat_builder.png`, 16 x 16, generated by `tools/art/generate_textures.py` |
| Code | `src/main/java/com/starhaven/item/HabitatBuilderItem.java` |
| Dynamic today | none |

**Direction.** A construction tool with a holo projector: white body, cyan hologram cube above the emitter.

**Deliver** (`item_flat`, 16 x 16 RGBA each): `incoming/habitat_builder/habitat_builder.png`.

### starhaven:gravimeter

**Gravimeter** — Use it: shows the gravity here and the distance and direction of the nearest gravity well (96 blocks).

| Field | Value |
|---|---|
| Item id | `starhaven:gravimeter` |
| Category / priority / status | tools_weapons / low / needs_improvement |
| Stack / durability / stats | 1 |
| Current model | `assets/starhaven/models/item/gravimeter.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/gravimeter.png`, 16 x 16, generated by `tools/art/generate_textures_stage6_nyx.py` |
| Code | `src/main/java/com/starhaven/nyx/GravityWells.java` (Gravimeter) |
| Dynamic today | none (the result is a chat/action-bar readout) |

| Extra state | Trigger (Claude wires it) | What it shows |
|---|---|---|
| `needle_0..7` | proposal: 8 needle angles like the vanilla compass, pointing at the last measured well | needle frames |

**Direction.** A round instrument with a needle and a violet graviton bead.

**Deliver** (`item_flat`, 16 x 16 RGBA each): `incoming/gravimeter/gravimeter.png`, `incoming/gravimeter/gravimeter_needle_0.png`, `incoming/gravimeter/gravimeter_needle_1.png`, `incoming/gravimeter/gravimeter_needle_2.png`, `incoming/gravimeter/gravimeter_needle_3.png`, `incoming/gravimeter/gravimeter_needle_4.png`, `incoming/gravimeter/gravimeter_needle_5.png`, `incoming/gravimeter/gravimeter_needle_6.png`, `incoming/gravimeter/gravimeter_needle_7.png`.

### starhaven:resource_detector

**Resource Detector** — Right-click: pulse (24 blocks); the nearest deposit shows with an arrow and distance. Sneak-right-click to tune (`starhaven:detector_target`).

| Field | Value |
|---|---|
| Item id | `starhaven:resource_detector` |
| Category / priority / status | tools_weapons / medium / needs_improvement |
| Stack / durability / stats | 1 |
| Current model | `assets/starhaven/models/item/resource_detector.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/resource_detector.png`, 16 x 16, generated by `tools/art/generate_textures_stage3.py` |
| Code | `src/main/java/com/starhaven/explore/ResourceDetectorItem.java` (range 24) |
| Dynamic today | none |

| Extra state | Trigger (Claude wires it) | What it shows |
|---|---|---|
| `pulse` | proposal: `starhaven:pulse` = 1 for 2 s after a pulse | dish/antenna lit |

**Direction.** Handheld detector with a small dish and a status light; distinct from the advanced model by colour (teal).

**Deliver** (`item_flat`, 16 x 16 RGBA each): `incoming/resource_detector/resource_detector.png`, `incoming/resource_detector/resource_detector_pulse.png`.

### starhaven:advanced_resource_detector

**Advanced Resource Detector** — The same with a 48-block pulse.

| Field | Value |
|---|---|
| Item id | `starhaven:advanced_resource_detector` |
| Category / priority / status | tools_weapons / medium / needs_improvement |
| Stack / durability / stats | 1 |
| Current model | `assets/starhaven/models/item/advanced_resource_detector.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/advanced_resource_detector.png`, 16 x 16, generated by `tools/art/generate_textures_stage3.py` |
| Code | `src/main/java/com/starhaven/explore/ResourceDetectorItem.java` (range 48) |
| Dynamic today | none |

| Extra state | Trigger (Claude wires it) | What it shows |
|---|---|---|
| `pulse` | proposal: as the Resource Detector | lit |

**Direction.** The detector with a bigger dish and gold/orange trim (clearly the upgrade).

**Deliver** (`item_flat`, 16 x 16 RGBA each): `incoming/advanced_resource_detector/advanced_resource_detector.png`, `incoming/advanced_resource_detector/advanced_resource_detector_pulse.png`.

### starhaven:gossamer_glider

**Gossamer Glider** — Hold it (either hand) while falling: the canopy opens and you float down; sneak to fold it; wears a little each second it is open (durability 600).

| Field | Value |
|---|---|
| Item id | `starhaven:gossamer_glider` |
| Category / priority / status | tools_weapons / medium / needs_improvement |
| Stack / durability / stats | 1; durability 600 |
| Current model | `assets/starhaven/models/item/gossamer_glider.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/gossamer_glider.png`, 16 x 16, generated by `tools/art/generate_textures_stage6_elysian.py` |
| Code | `src/main/java/com/starhaven/elysian/ElysianItems.java` (GliderItem) |
| Dynamic today | none: there is no visible canopy today (only the folded item in hand) |

| Extra state | Trigger (Claude wires it) | What it shows |
|---|---|---|
| `open` | proposal: `starhaven:open` = 1 while gliding | icon of the opened canopy |
| `canopy_3d` | optional: a worn/held canopy model drawn over the player while gliding | `bbmodel_entity` attachment, about 2 x 1.5 blocks |

**Direction.** Folded: a bundle of white gossamer silk on a light frame. Open: a translucent white canopy with fine threads.

**Deliver** (`item_flat`, 16 x 16 RGBA each): `incoming/gossamer_glider/gossamer_glider.png`, `incoming/gossamer_glider/gossamer_glider_open.png`, `incoming/gossamer_glider/gossamer_glider_canopy_3d.bbmodel (optional)`, `incoming/gossamer_glider/gossamer_glider_canopy_3d.png (optional)`.

## Oxygen, life support and suit modules

### starhaven:oxygen_tank

**Oxygen Tank** — Carried oxygen (300 s): keep it anywhere in the inventory; fill it at a Suit Refill Station, an Oxygen Generator or a storage tank. Made empty.

| Field | Value |
|---|---|
| Item id | `starhaven:oxygen_tank` |
| Category / priority / status | oxygen_life_support / high / needs_improvement |
| Stack / durability / stats | 1 |
| Current model | `assets/starhaven/models/item/oxygen_tank.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/oxygen_tank.png`, 16 x 16, generated by `tools/art/generate_textures.py` |
| Code | `src/main/java/com/starhaven/item/OxygenTankItem.java` (component `starhaven:o2`, bar colour 0x5BC8F5) |
| Dynamic today | durability-style bar = `starhaven:o2` / capacity |

| Extra state | Trigger (Claude wires it) | What it shows |
|---|---|---|
| `fill_0..3` | proposal: `starhaven:fill` = o2/capacity, overrides at 0, 0.01, 0.34, 0.67 | empty / low / half / full: a gauge window on the cylinder |

**Direction.** A white cylinder with a teal band, valve and a gauge window that shows the fill.

**Deliver** (`item_flat`, 16 x 16 RGBA each): `incoming/oxygen_tank/oxygen_tank.png`, `incoming/oxygen_tank/oxygen_tank_fill_0.png`, `incoming/oxygen_tank/oxygen_tank_fill_1.png`, `incoming/oxygen_tank/oxygen_tank_fill_2.png`, `incoming/oxygen_tank/oxygen_tank_fill_3.png`.

### starhaven:high_capacity_oxygen_tank

**High-Capacity Oxygen Tank** — Double tank (600 s); otherwise like the Oxygen Tank.

| Field | Value |
|---|---|
| Item id | `starhaven:high_capacity_oxygen_tank` |
| Category / priority / status | oxygen_life_support / high / needs_improvement |
| Stack / durability / stats | 1 |
| Current model | `assets/starhaven/models/item/high_capacity_oxygen_tank.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/high_capacity_oxygen_tank.png`, 16 x 16, generated by `tools/art/generate_textures.py` |
| Code | `src/main/java/com/starhaven/item/OxygenTankItem.java` |
| Dynamic today | durability-style bar = `starhaven:o2` / capacity |

| Extra state | Trigger (Claude wires it) | What it shows |
|---|---|---|
| `fill_0..3` | proposal: as the Oxygen Tank | gauge window |

**Direction.** Twin cylinders strapped together, orange band (the bigger version at a glance).

**Deliver** (`item_flat`, 16 x 16 RGBA each): `incoming/high_capacity_oxygen_tank/high_capacity_oxygen_tank.png`, `incoming/high_capacity_oxygen_tank/high_capacity_oxygen_tank_fill_0.png`, `incoming/high_capacity_oxygen_tank/high_capacity_oxygen_tank_fill_1.png`, `incoming/high_capacity_oxygen_tank/high_capacity_oxygen_tank_fill_2.png`, `incoming/high_capacity_oxygen_tank/high_capacity_oxygen_tank_fill_3.png`.

### starhaven:oxygen_candle

**Oxygen Candle** — A last resort: right-click while wearing the suit to release a burst of O2 into suit and tanks (one use).

| Field | Value |
|---|---|
| Item id | `starhaven:oxygen_candle` |
| Category / priority / status | oxygen_life_support / low / ok_reference |
| Stack / durability / stats | 8 |
| Current model | `assets/starhaven/models/item/oxygen_candle.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/oxygen_candle.png`, 16 x 16, generated by `tools/art/generate_textures_stage4.py` |
| Code | `src/main/java/com/starhaven/item/OxygenCandleItem.java` |
| Dynamic today | none |

**Direction.** Keep (style reference).

**Deliver.** Nothing required (keep as a style reference). If redrawn for consistency: `incoming/oxygen_candle/oxygen_candle.png` (`item_flat`, 16 x 16).

### starhaven:emergency_shelter_pack

**Emergency Shelter Pack** — Right-click: inflate a shelter around you with the air the pack holds; charge it at a Suit Refill Station.

| Field | Value |
|---|---|
| Item id | `starhaven:emergency_shelter_pack` |
| Category / priority / status | oxygen_life_support / low / needs_improvement |
| Stack / durability / stats | 1 |
| Current model | `assets/starhaven/models/item/emergency_shelter_pack.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/emergency_shelter_pack.png`, 16 x 16, generated by `tools/art/generate_textures_stage3.py` |
| Code | `src/main/java/com/starhaven/explore/ShelterPackItem.java` (bar `starhaven:o2`, 0x6FD2E8) |
| Dynamic today | durability-style bar = charge |

| Extra state | Trigger (Claude wires it) | What it shows |
|---|---|---|
| `charged` | proposal: `starhaven:fill` > 0 | green status light; empty = red light |

**Direction.** A compact orange/white pack with straps and a status light.

**Deliver** (`item_flat`, 16 x 16 RGBA each): `incoming/emergency_shelter_pack/emergency_shelter_pack.png`, `incoming/emergency_shelter_pack/emergency_shelter_pack_charged.png`.

### starhaven:water_canister

**Water Canister** — Holds 8 units of water (`starhaven:water`) from a Water Extractor; right-click a Hydroponic Tray to water it; an Atmospheric Processor takes water from it too.

| Field | Value |
|---|---|
| Item id | `starhaven:water_canister` |
| Category / priority / status | oxygen_life_support / low / needs_improvement |
| Stack / durability / stats | 1 |
| Current model | `assets/starhaven/models/item/water_canister.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/water_canister.png`, 16 x 16, generated by `tools/art/generate_textures_stage3.py` |
| Code | `src/main/java/com/starhaven/item/WaterCanisterItem.java` (bar 0x4FA8E0) |
| Dynamic today | durability-style bar = water level |

| Extra state | Trigger (Claude wires it) | What it shows |
|---|---|---|
| `fill_0..2` | proposal: `starhaven:fill` = water/capacity at 0, 0.01, 0.5 | empty / some / full: blue window |

**Direction.** A jerrycan-like canister with a blue window.

**Deliver** (`item_flat`, 16 x 16 RGBA each): `incoming/water_canister/water_canister.png`, `incoming/water_canister/water_canister_fill_0.png`, `incoming/water_canister/water_canister_fill_1.png`, `incoming/water_canister/water_canister_fill_2.png`.

### starhaven:suit_oxygen_reserve

**Suit Module: Oxygen Reserve** — Improved suit: 10 minutes of oxygen in the suit itself.

| Field | Value |
|---|---|
| Item id | `starhaven:suit_oxygen_reserve` |
| Category / priority / status | oxygen_life_support / low / ok_reference |
| Stack / durability / stats | 16 |
| Current model | `assets/starhaven/models/item/suit_oxygen_reserve.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/suit_oxygen_reserve.png`, 16 x 16, generated by `tools/art/generate_textures_stage2.py` |
| Code | `src/main/java/com/starhaven/registry/ModItems.java` (suitModule) |
| Dynamic today | none |

**Direction.** Keep; modules share one cartridge silhouette with a coloured symbol.

**Deliver.** Nothing required (keep as a style reference). If redrawn for consistency: `incoming/suit_oxygen_reserve/suit_oxygen_reserve.png` (`item_flat`, 16 x 16).

### starhaven:suit_life_support

**Suit Module: Advanced Life Support** — Advanced suit: 20 minutes of oxygen in the suit itself.

| Field | Value |
|---|---|
| Item id | `starhaven:suit_life_support` |
| Category / priority / status | oxygen_life_support / low / ok_reference |
| Stack / durability / stats | 16 |
| Current model | `assets/starhaven/models/item/suit_life_support.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/suit_life_support.png`, 16 x 16, generated by `tools/art/generate_textures_stage4.py` |
| Code | `src/main/java/com/starhaven/registry/ModItems.java` |
| Dynamic today | none |

**Direction.** Keep.

**Deliver.** Nothing required (keep as a style reference). If redrawn for consistency: `incoming/suit_life_support/suit_life_support.png` (`item_flat`, 16 x 16).

### starhaven:suit_thermal_lining

**Suit Module: Thermal Lining** — Keeps the wearer comfortable in heat and cold: no extra oxygen for heating or cooling.

| Field | Value |
|---|---|
| Item id | `starhaven:suit_thermal_lining` |
| Category / priority / status | oxygen_life_support / low / ok_reference |
| Stack / durability / stats | 16 |
| Current model | `assets/starhaven/models/item/suit_thermal_lining.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/suit_thermal_lining.png`, 16 x 16, generated by `tools/art/generate_textures_stage2.py` |
| Code | `src/main/java/com/starhaven/registry/ModItems.java` |
| Dynamic today | none |

**Direction.** Keep.

**Deliver.** Nothing required (keep as a style reference). If redrawn for consistency: `incoming/suit_thermal_lining/suit_thermal_lining.png` (`item_flat`, 16 x 16).

### starhaven:suit_radiation_shielding

**Suit Module: Radiation Shielding** — Quarters the radiation taken on spacewalks.

| Field | Value |
|---|---|
| Item id | `starhaven:suit_radiation_shielding` |
| Category / priority / status | oxygen_life_support / low / ok_reference |
| Stack / durability / stats | 16 |
| Current model | `assets/starhaven/models/item/suit_radiation_shielding.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/suit_radiation_shielding.png`, 16 x 16, generated by `tools/art/generate_textures_stage2.py` |
| Code | `src/main/java/com/starhaven/registry/ModItems.java` |
| Dynamic today | none |

**Direction.** Keep.

**Deliver.** Nothing required (keep as a style reference). If redrawn for consistency: `incoming/suit_radiation_shielding/suit_radiation_shielding.png` (`item_flat`, 16 x 16).

### starhaven:suit_pressure_layer

**Suit Module: Pressure Layer** — Ceramic plates against crushing pressure and acid: Venus' surface, Europa's deep ocean.

| Field | Value |
|---|---|
| Item id | `starhaven:suit_pressure_layer` |
| Category / priority / status | oxygen_life_support / low / ok_reference |
| Stack / durability / stats | 16 |
| Current model | `assets/starhaven/models/item/suit_pressure_layer.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/suit_pressure_layer.png`, 16 x 16, generated by `tools/art/generate_textures_stage4_worlds.py` |
| Code | `src/main/java/com/starhaven/registry/ModItems.java` |
| Dynamic today | none |

**Direction.** Keep.

**Deliver.** Nothing required (keep as a style reference). If redrawn for consistency: `incoming/suit_pressure_layer/suit_pressure_layer.png` (`item_flat`, 16 x 16).

### starhaven:suit_radiant_shield

**Suit Module: Radiant Heat Shield** — Reflects radiant heat from fissures and lava (Infernum); works with Thermal Lining.

| Field | Value |
|---|---|
| Item id | `starhaven:suit_radiant_shield` |
| Category / priority / status | oxygen_life_support / low / ok_reference |
| Stack / durability / stats | 16 |
| Current model | `assets/starhaven/models/item/suit_radiant_shield.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/suit_radiant_shield.png`, 16 x 16, generated by `tools/art/generate_textures_stage6_obsidian.py` |
| Code | `src/main/java/com/starhaven/obsidian/ObsidianItems.java` |
| Dynamic today | none |

**Direction.** Keep.

**Deliver.** Nothing required (keep as a style reference). If redrawn for consistency: `incoming/suit_radiant_shield/suit_radiant_shield.png` (`item_flat`, 16 x 16).

### starhaven:suit_maneuvering_unit

**Suit Module: Maneuvering Unit** — Doubles the wearer's speed on spacewalks.

| Field | Value |
|---|---|
| Item id | `starhaven:suit_maneuvering_unit` |
| Category / priority / status | oxygen_life_support / medium / needs_improvement |
| Stack / durability / stats | 16 |
| Current model | `assets/starhaven/models/item/suit_maneuvering_unit.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/suit_maneuvering_unit.png`, 16 x 16, generated by `tools/art/generate_textures_stage2.py` |
| Code | `src/main/java/com/starhaven/registry/ModItems.java` |
| Dynamic today | none; nothing shows on the worn suit |

| Extra state | Trigger (Claude wires it) | What it shows |
|---|---|---|
| `worn` | optional: small thruster packs on the suit back while installed | `bbmodel_entity` attachment on the body (Claude adds the render layer) |

**Direction.** Icon fine to keep; the optional worn attachment is the improvement.

**Deliver** (`item_flat`, 16 x 16 RGBA each): `incoming/suit_maneuvering_unit/suit_maneuvering_unit.png`, `incoming/suit_maneuvering_unit/suit_maneuvering_unit_worn.bbmodel (optional)`, `incoming/suit_maneuvering_unit/suit_maneuvering_unit_worn.png (optional)`.

### starhaven:suit_helmet_lamp

**Suit Module: Helmet Lamp** — Lights dark places on other worlds (night vision while it is dark around the wearer); also keeps light-shy wildlife away.

| Field | Value |
|---|---|
| Item id | `starhaven:suit_helmet_lamp` |
| Category / priority / status | oxygen_life_support / medium / needs_improvement |
| Stack / durability / stats | 16 |
| Current model | `assets/starhaven/models/item/suit_helmet_lamp.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/suit_helmet_lamp.png`, 16 x 16, generated by `tools/art/generate_textures_stage2.py` |
| Code | `src/main/java/com/starhaven/registry/ModItems.java` survival/Suits.java (HELMET_LAMP) |
| Dynamic today | none; the worn helmet does not show a lamp |

| Extra state | Trigger (Claude wires it) | What it shows |
|---|---|---|
| `worn_lamp` | optional: a lamp on the worn helmet, lit (emissive) when the module is installed | small `bbmodel_entity` attachment or a layer_1 overlay `spacesuit_lamp_layer_1.png` + glow |

**Direction.** Icon fine; the visible worn lamp is the improvement.

**Deliver** (`item_flat`, 16 x 16 RGBA each): `incoming/suit_helmet_lamp/suit_helmet_lamp.png`, `incoming/suit_helmet_lamp/suit_helmet_lamp_worn_lamp.bbmodel (optional)`, `incoming/suit_helmet_lamp/suit_helmet_lamp_worn_lamp.png (optional)`.

### starhaven:jetpack

**Jetpack** — Suit module: hold jump in the air for upward thrust while propellant lasts (600 ticks full; +200 per Fuel Canister); flame particles below the player.

| Field | Value |
|---|---|
| Item id | `starhaven:jetpack` |
| Category / priority / status | oxygen_life_support / medium / needs_improvement |
| Stack / durability / stats | 16 |
| Current model | `assets/starhaven/models/item/jetpack.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/jetpack.png`, 16 x 16, generated by `tools/art/generate_textures_stage3.py` |
| Code | `src/main/java/com/starhaven/explore/Jetpack.java` (CAPACITY 600, PER_CANISTER 200), client/stage3/Stage3Client.java |
| Dynamic today | none; nothing shows on the worn suit (HUD gauge only) |

| Extra state | Trigger (Claude wires it) | What it shows |
|---|---|---|
| `worn` | optional: a back-mounted jetpack model while the module is installed | `bbmodel_entity` attachment on the body, about 8 x 10 x 4 px |
| `thrust` | optional: nozzle glow while thrusting (client knows when jump is held) | emissive nozzle group |

**Direction.** Icon: a compact twin-nozzle pack, white with orange nozzles. Worn: matches the suit (white/teal/orange).

**Deliver** (`item_flat`, 16 x 16 RGBA each): `incoming/jetpack/jetpack.png`, `incoming/jetpack/jetpack_worn.bbmodel (optional)`, `incoming/jetpack/jetpack_worn.png (optional)`, `incoming/jetpack/jetpack_worn_glow.png (optional)`.

## Consumables and kits

### starhaven:repair_kit

**Repair Kit** — Right-click a spacecraft (or use it at a vessel's engineering console) to restore 30 % hull integrity.

| Field | Value |
|---|---|
| Item id | `starhaven:repair_kit` |
| Category / priority / status | other / low / ok_reference |
| Stack / durability / stats | 8 |
| Current model | `assets/starhaven/models/item/repair_kit.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/repair_kit.png`, 16 x 16, generated by `tools/art/generate_textures_stage2.py` |
| Code | `src/main/java/com/starhaven/registry/ModItems.java` (HintItem) |
| Dynamic today | none |

**Direction.** Keep.

**Deliver.** Nothing required (keep as a style reference). If redrawn for consistency: `incoming/repair_kit/repair_kit.png` (`item_flat`, 16 x 16).

### starhaven:portable_power_cell

**Portable Power Cell** — Right-click a rover or exosuit to add energy (used up).

| Field | Value |
|---|---|
| Item id | `starhaven:portable_power_cell` |
| Category / priority / status | other / low / ok_reference |
| Stack / durability / stats | 8 |
| Current model | `assets/starhaven/models/item/portable_power_cell.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/portable_power_cell.png`, 16 x 16, generated by `tools/art/generate_textures_stage3.py` |
| Code | `src/main/java/com/starhaven/vehicle/PowerCellItem.java` |
| Dynamic today | none |

**Direction.** Keep.

**Deliver.** Nothing required (keep as a style reference). If redrawn for consistency: `incoming/portable_power_cell/portable_power_cell.png` (`item_flat`, 16 x 16).

### starhaven:fuel_canister

**Fuel Canister** — 100 units of rocket fuel for the shuttle cockpit's fuel slot; also refills the jetpack (+200 ticks).

| Field | Value |
|---|---|
| Item id | `starhaven:fuel_canister` |
| Category / priority / status | other / low / ok_reference |
| Stack / durability / stats | 16 |
| Current model | `assets/starhaven/models/item/fuel_canister.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/fuel_canister.png`, 16 x 16, generated by `tools/art/generate_textures_stage2.py` |
| Code | `src/main/java/com/starhaven/registry/ModItems.java` |
| Dynamic today | none |

**Direction.** Keep.

**Deliver.** Nothing required (keep as a style reference). If redrawn for consistency: `incoming/fuel_canister/fuel_canister.png` (`item_flat`, 16 x 16).

### starhaven:sample_canister

**Sample Canister** — Right-click outdoors on Mars to take an atmospheric sample (science).

| Field | Value |
|---|---|
| Item id | `starhaven:sample_canister` |
| Category / priority / status | other / low / ok_reference |
| Stack / durability / stats | 16 |
| Current model | `assets/starhaven/models/item/sample_canister.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/sample_canister.png`, 16 x 16, generated by `tools/art/generate_textures_stage3.py` |
| Code | `src/main/java/com/starhaven/science/SampleCanisterItem.java` |
| Dynamic today | none |

**Direction.** Keep.

**Deliver.** Nothing required (keep as a style reference). If redrawn for consistency: `incoming/sample_canister/sample_canister.png` (`item_flat`, 16 x 16).

### starhaven:vitalis_salve

**Vitalis Salve** — Drink: heals 3 hearts, regeneration 10 s; clears poison, weakness, nausea, hunger, mining fatigue; the bottle comes back.

| Field | Value |
|---|---|
| Item id | `starhaven:vitalis_salve` |
| Category / priority / status | other / low / ok_reference |
| Stack / durability / stats | 16 |
| Current model | `assets/starhaven/models/item/vitalis_salve.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/vitalis_salve.png`, 16 x 16, generated by `tools/art/generate_textures_stage6_elysian.py` |
| Code | `src/main/java/com/starhaven/elysian/ElysianItems.java` (Medicine) |
| Dynamic today | none |

**Direction.** Keep.

**Deliver.** Nothing required (keep as a style reference). If redrawn for consistency: `incoming/vitalis_salve/vitalis_salve.png` (`item_flat`, 16 x 16).

### starhaven:reef_tonic

**Reef Tonic** — Drink: heals 2 hearts, resistance 90 s; clears poison, nausea, hunger; the bottle comes back.

| Field | Value |
|---|---|
| Item id | `starhaven:reef_tonic` |
| Category / priority / status | other / low / ok_reference |
| Stack / durability / stats | 16 |
| Current model | `assets/starhaven/models/item/reef_tonic.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/reef_tonic.png`, 16 x 16, generated by `tools/art/generate_textures_stage6_elysian.py` |
| Code | `src/main/java/com/starhaven/elysian/ElysianItems.java` (Medicine) |
| Dynamic today | none |

**Direction.** Keep.

**Deliver.** Nothing required (keep as a style reference). If redrawn for consistency: `incoming/reef_tonic/reef_tonic.png` (`item_flat`, 16 x 16).

### starhaven:gene_therapy_kit

**Gene-Therapy Kit** — Heals 8 hearts, Regeneration II 20 s, Resistance 60 s, clears harmful effects and repairs radiation damage (24-tick use).

| Field | Value |
|---|---|
| Item id | `starhaven:gene_therapy_kit` |
| Category / priority / status | other / low / ok_reference |
| Stack / durability / stats | 16 |
| Current model | `assets/starhaven/models/item/gene_therapy_kit.json` (parent `minecraft:item/generated`, no overrides, no custom display) |
| Current texture | `assets/starhaven/textures/item/gene_therapy_kit.png`, 16 x 16, generated by `tools/art/generate_textures_stage6_infra.py` |
| Code | `src/main/java/com/starhaven/infra/InfraItems.java` (UseAnim.BOW, 24 ticks) |
| Dynamic today | none |

**Direction.** Keep.

**Deliver.** Nothing required (keep as a style reference). If redrawn for consistency: `incoming/gene_therapy_kit/gene_therapy_kit.png` (`item_flat`, 16 x 16).

## Stage 7 equipment (spoiler spec)

Stage 7 adds further equipment the player wants to discover in game. It is specified, with its armour layers, icons and trims, in `docs/spoilers/assets/EQUIPMENT_SPOILER_SPECIFICATIONS.md` (manifest `docs/spoilers/assets/manifest/equipment_7d.json`). Player: hand that file to the asset author without reading it. Stage 7 equipment — see spoiler spec.
