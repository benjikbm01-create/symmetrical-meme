# ⚠⚠⚠ SPOILERS — hand to the asset author without reading ⚠⚠⚠

> **Player: stop here.** This file names and describes the Stage 7 equipment families (looks, abilities, materials),
> the Suit Seal Kit and the guardians' unique rewards. It exists so the external asset author can redraw them. Pass it
> on unread if you want to discover them in game.


# Stage 7 equipment and unique rewards — asset specifications (spoiler)

Asset brief for the Stage 7D equipment families (35 items and 6 armour-layer sets), the Suit Seal Kit and the three unique guardian rewards of Starhaven (Fabric mod, Minecraft Java 1.21.1, mod id `starhaven`). Written for an external asset author who cannot see the code; ids, paths and numbers are read from the code. Tool icons currently come from `tools/art/generate_stage7_equipment.py` (contact sheet `docs/screenshots/spoilers/equipment/contact_sheet_equipment.png`), the rewards from `tools/art/generate_textures_stage7_ruins.py`.

<!-- batch:shared:start -->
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

### Family identity

| Family | Material | Armour defense H/C/L/B | Toughness | Enchant. | Durability x | Tool tier (uses, speed, attack bonus, level) | Look |
|---|---|---|---|---|---|---|---|
| Titanium (`titanium`) | `titanium_ingot` (Moon: ilmenite) | 2/6/5/2 | 1.0 | 18 | 22 | 780, 7.0, 2.5, iron | blue-grey brushed metal, white enamel, teal bindings; open-face helmet with a teal brow band, sleek plates |
| Infernite forge gear (`infernite`) | `infernite_ingot` (Infernum) | 3/7/6/3 | 2.0 | 9 | 30 | 1250, 7.5, 3.0, diamond | basalt-black metal with glowing orange seams; jagged double-pointed pick, glowing axe edge; closed visor with two glowing slits, a glowing crest, a V of heat on the chest |
| Ferrite excavation gear (`ferrite`) | `ferrite_ingot` (Ferrus) | 3/7/5/3 | 2.5 | 8 | 36 | 2400, 5.5, 2.5, diamond | rust-red heavy iron, safety-yellow/black hazard bands; pick-hammer head, square trench blade with a D-grip; a hard hat with a lamp and brim (open face), bulky shoulders, steel-toe boots |
| Abyssal diving gear (`abyssal`) | `abyssal_nodule` (Neridia) | 2/5/4/2 | 1.0 | 16 | 24 | 1100, 7.0, 2.0, iron | deep-teal nodular shell, bioluminescent cyan dots, coral-red bands; hooked claw pick, ribbed shell scoop; a diving helmet with a big porthole, scaled chest, two air cylinders on the back |
| Cryo-crystal gear (`cryo`) | `cryo_crystal` (Glacius) | 2/6/5/2 | 1.5 | 14 | 18 | 900, 6.0, 3.0, iron | pale translucent-looking crystal facets; a wide faceted blade with a bright ridge and crystal-shard guard; a crown of crystal points, a crystal heart in a faceted cuirass, shoulder spikes |
| Verdant gardening gear (`verdant`) | `vitalis_root` (Aurora) | 1/3/2/1 | 0.0 | 16 | 12 | 640, 6.0, 1.0, iron | green vitalis bio-wood, gold buds, blue-violet glowwood handle wrapped in vine; a leaf-shaped blade; vine-wrapped boots with leaf cuffs |

Every family must read at a glance in the hotbar and on a player at 10 blocks: one dominant material colour, one accent colour, one signature shape (brow band, glowing slits, hazard bands and hard hat, porthole, crystal crown, leaves).

Counts: 45 assets — armor: high 7, medium 22; tools_weapons: high 2, medium 14.
<!-- batch:shared:end -->

## Titanium — `titanium_ingot` (Moon: ilmenite)

**Purpose.** light explorer kit: highest enchantability (18), between iron and diamond; armour softens falls (2 fall-protection points a piece; full set +5 % speed).

<a id="starhaven:titanium"></a>

### starhaven:titanium

**Titanium armour layers** (armour material `starhaven:titanium`, material `titanium_ingot` (Moon: ilmenite)) — light explorer kit: highest enchantability (18), between iron and diamond; armour softens falls (2 fall-protection points a piece; full set +5 % speed).

| Field | Value |
|---|---|
| Defense helmet/chest/legs/boots | 2 / 6 / 5 / 2; toughness 1.0; knockback resistance 0.0 a piece; enchantability 18 |
| Textures | `assets/starhaven/textures/models/armor/titanium_layer_1.png` and `assets/starhaven/textures/models/armor/titanium_layer_2.png`, 64 x 32, generated by `tools/art/generate_stage7_equipment.py` |
| Pieces | `titanium_helmet`, `titanium_chestplate`, `titanium_leggings`, `titanium_boots` |
| Trims | all pieces trimmable (vanilla trims drawn over the layers automatically) |
| Priority / status | high / needs_improvement |

**Look.** blue-grey brushed metal, white enamel, teal bindings; open-face helmet with a teal brow band, sleek plates. Palette: titanium #1b2430 #566a80 #8a9db2 #b9c8d8 #eef4fa; teal #0b3532 #16766e #2bb3a8 #68d5ca #baf2ea; graphite handles #0e1014 .. #67717c.

**Deliver** (`armor_layers`): `titanium/titanium_layer_1.png`, `titanium/titanium_layer_2.png` (64 x 32 RGBA, vanilla humanoid layout in Conventions). Paint 3D features (brims, portholes, cylinders, fins, crystal points) onto the fixed boxes; optional 3D attachments as a separate `bbmodel_entity` with named groups.

<a id="starhaven:titanium_sword"></a>

### starhaven:titanium_sword

**Titanium Sword** — Titanium family tool. Direction: sword: slim blade, teal-wrapped grip; attack +3, speed -2.3.

| Field | Value |
|---|---|
| Item id | `starhaven:titanium_sword` |
| Model | `assets/starhaven/models/item/titanium_sword.json`, parent `minecraft:item/handheld` (held diagonally: head top-right, handle bottom-left) |
| Stats | durability 780, mining speed 7.0, tier attack bonus 2.5, mines like iron |
| Current texture | `assets/starhaven/textures/item/titanium_sword.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `titanium_sword/titanium_sword.png` (16 x 16 RGBA). Family palette: titanium #1b2430 #566a80 #8a9db2 #b9c8d8 #eef4fa; teal #0b3532 #16766e #2bb3a8 #68d5ca #baf2ea; graphite handles #0e1014 .. #67717c.

<a id="starhaven:titanium_pickaxe"></a>

### starhaven:titanium_pickaxe

**Titanium Pickaxe** — Titanium family tool. Direction: clean pick head with a teal binding.

| Field | Value |
|---|---|
| Item id | `starhaven:titanium_pickaxe` |
| Model | `assets/starhaven/models/item/titanium_pickaxe.json`, parent `minecraft:item/handheld` (held diagonally: head top-right, handle bottom-left) |
| Stats | durability 780, mining speed 7.0, tier attack bonus 2.5, mines like iron |
| Current texture | `assets/starhaven/textures/item/titanium_pickaxe.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `titanium_pickaxe/titanium_pickaxe.png` (16 x 16 RGBA). Family palette: titanium #1b2430 #566a80 #8a9db2 #b9c8d8 #eef4fa; teal #0b3532 #16766e #2bb3a8 #68d5ca #baf2ea; graphite handles #0e1014 .. #67717c.

<a id="starhaven:titanium_axe"></a>

### starhaven:titanium_axe

**Titanium Axe** — Titanium family tool. Direction: brushed head, white enamel cheek.

| Field | Value |
|---|---|
| Item id | `starhaven:titanium_axe` |
| Model | `assets/starhaven/models/item/titanium_axe.json`, parent `minecraft:item/handheld` (held diagonally: head top-right, handle bottom-left) |
| Stats | durability 780, mining speed 7.0, tier attack bonus 2.5, mines like iron |
| Current texture | `assets/starhaven/textures/item/titanium_axe.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `titanium_axe/titanium_axe.png` (16 x 16 RGBA). Family palette: titanium #1b2430 #566a80 #8a9db2 #b9c8d8 #eef4fa; teal #0b3532 #16766e #2bb3a8 #68d5ca #baf2ea; graphite handles #0e1014 .. #67717c.

<a id="starhaven:titanium_shovel"></a>

### starhaven:titanium_shovel

**Titanium Shovel** — Titanium family tool. Direction: rounded spade, teal collar.

| Field | Value |
|---|---|
| Item id | `starhaven:titanium_shovel` |
| Model | `assets/starhaven/models/item/titanium_shovel.json`, parent `minecraft:item/handheld` (held diagonally: head top-right, handle bottom-left) |
| Stats | durability 780, mining speed 7.0, tier attack bonus 2.5, mines like iron |
| Current texture | `assets/starhaven/textures/item/titanium_shovel.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `titanium_shovel/titanium_shovel.png` (16 x 16 RGBA). Family palette: titanium #1b2430 #566a80 #8a9db2 #b9c8d8 #eef4fa; teal #0b3532 #16766e #2bb3a8 #68d5ca #baf2ea; graphite handles #0e1014 .. #67717c.

<a id="starhaven:titanium_hoe"></a>

### starhaven:titanium_hoe

**Titanium Hoe** — Titanium family tool. Direction: slim blade.

| Field | Value |
|---|---|
| Item id | `starhaven:titanium_hoe` |
| Model | `assets/starhaven/models/item/titanium_hoe.json`, parent `minecraft:item/handheld` (held diagonally: head top-right, handle bottom-left) |
| Stats | durability 780, mining speed 7.0, tier attack bonus 2.5, mines like iron |
| Current texture | `assets/starhaven/textures/item/titanium_hoe.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `titanium_hoe/titanium_hoe.png` (16 x 16 RGBA). Family palette: titanium #1b2430 #566a80 #8a9db2 #b9c8d8 #eef4fa; teal #0b3532 #16766e #2bb3a8 #68d5ca #baf2ea; graphite handles #0e1014 .. #67717c.

<a id="starhaven:titanium_helmet"></a>

### starhaven:titanium_helmet

**Titanium Helmet** — Titanium family armour piece. Direction: open-face helmet with a teal brow band.

| Field | Value |
|---|---|
| Item id | `starhaven:titanium_helmet` |
| Model | `assets/starhaven/models/item/titanium_helmet.json`, parent `minecraft:item/generated` |
| Stats | slot head; defense 2; toughness 1.0; durability 242 (11 x 22) |
| Worn layer | `assets/starhaven/textures/models/armor/titanium_layer_1.png` (64 x 32, see the family's `starhaven:titanium` section) |
| Trims | yes: in `minecraft:trimmable_armor`; sealable with the Suit Seal Kit (`starhaven:sealable_armor`) |
| Current texture | `assets/starhaven/textures/item/titanium_helmet.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `titanium_helmet/titanium_helmet.png` (16 x 16 RGBA). Family palette: titanium #1b2430 #566a80 #8a9db2 #b9c8d8 #eef4fa; teal #0b3532 #16766e #2bb3a8 #68d5ca #baf2ea; graphite handles #0e1014 .. #67717c.

<a id="starhaven:titanium_chestplate"></a>

### starhaven:titanium_chestplate

**Titanium Chestplate** — Titanium family armour piece. Direction: sleek plates, white enamel, teal bindings.

| Field | Value |
|---|---|
| Item id | `starhaven:titanium_chestplate` |
| Model | `assets/starhaven/models/item/titanium_chestplate.json`, parent `minecraft:item/generated` |
| Stats | slot chest; defense 6; toughness 1.0; durability 352 (16 x 22) |
| Worn layer | `assets/starhaven/textures/models/armor/titanium_layer_1.png` (64 x 32, see the family's `starhaven:titanium` section) |
| Trims | yes: in `minecraft:trimmable_armor`; sealable with the Suit Seal Kit (`starhaven:sealable_armor`) |
| Current texture | `assets/starhaven/textures/item/titanium_chestplate.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `titanium_chestplate/titanium_chestplate.png` (16 x 16 RGBA). Family palette: titanium #1b2430 #566a80 #8a9db2 #b9c8d8 #eef4fa; teal #0b3532 #16766e #2bb3a8 #68d5ca #baf2ea; graphite handles #0e1014 .. #67717c.

<a id="starhaven:titanium_leggings"></a>

### starhaven:titanium_leggings

**Titanium Leggings** — Titanium family armour piece. Direction: sleek plated legs.

| Field | Value |
|---|---|
| Item id | `starhaven:titanium_leggings` |
| Model | `assets/starhaven/models/item/titanium_leggings.json`, parent `minecraft:item/generated` |
| Stats | slot legs; defense 5; toughness 1.0; durability 330 (15 x 22) |
| Worn layer | `assets/starhaven/textures/models/armor/titanium_layer_2.png` (64 x 32, see the family's `starhaven:titanium` section) |
| Trims | yes: in `minecraft:trimmable_armor`; sealable with the Suit Seal Kit (`starhaven:sealable_armor`) |
| Current texture | `assets/starhaven/textures/item/titanium_leggings.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `titanium_leggings/titanium_leggings.png` (16 x 16 RGBA). Family palette: titanium #1b2430 #566a80 #8a9db2 #b9c8d8 #eef4fa; teal #0b3532 #16766e #2bb3a8 #68d5ca #baf2ea; graphite handles #0e1014 .. #67717c.

<a id="starhaven:titanium_boots"></a>

### starhaven:titanium_boots

**Titanium Boots** — Titanium family armour piece. Direction: light plated boots.

| Field | Value |
|---|---|
| Item id | `starhaven:titanium_boots` |
| Model | `assets/starhaven/models/item/titanium_boots.json`, parent `minecraft:item/generated` |
| Stats | slot feet; defense 2; toughness 1.0; durability 286 (13 x 22) |
| Worn layer | `assets/starhaven/textures/models/armor/titanium_layer_1.png` (64 x 32, see the family's `starhaven:titanium` section) |
| Trims | yes: in `minecraft:trimmable_armor`; sealable with the Suit Seal Kit (`starhaven:sealable_armor`) |
| Current texture | `assets/starhaven/textures/item/titanium_boots.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `titanium_boots/titanium_boots.png` (16 x 16 RGBA). Family palette: titanium #1b2430 #566a80 #8a9db2 #b9c8d8 #eef4fa; teal #0b3532 #16766e #2bb3a8 #68d5ca #baf2ea; graphite handles #0e1014 .. #67717c.

## Infernite forge gear — `infernite_ingot` (Infernum)

**Purpose.** auto-smelting tools (fire-resistant items); heat armour (3 fire-protection points a piece, less burning).

<a id="starhaven:infernite"></a>

### starhaven:infernite

**Infernite forge gear armour layers** (armour material `starhaven:infernite`, material `infernite_ingot` (Infernum)) — auto-smelting tools (fire-resistant items); heat armour (3 fire-protection points a piece, less burning).

| Field | Value |
|---|---|
| Defense helmet/chest/legs/boots | 3 / 7 / 6 / 3; toughness 2.0; knockback resistance 0.0 a piece; enchantability 9 |
| Textures | `assets/starhaven/textures/models/armor/infernite_layer_1.png` and `assets/starhaven/textures/models/armor/infernite_layer_2.png`, 64 x 32, generated by `tools/art/generate_stage7_equipment.py` |
| Pieces | `infernite_helmet`, `infernite_chestplate`, `infernite_leggings`, `infernite_boots` |
| Trims | all pieces trimmable (vanilla trims drawn over the layers automatically) |
| Priority / status | high / needs_improvement |

**Look.** basalt-black metal with glowing orange seams; jagged double-pointed pick, glowing axe edge; closed visor with two glowing slits, a glowing crest, a V of heat on the chest. Palette: basalt #0c0a0b #1e1a1c #302a2c #4a4144 #6d6264; ember #4a1204 #b8380c #f07a1c #ffb547 #fff0b0; graphite handles.

**Deliver** (`armor_layers`): `infernite/infernite_layer_1.png`, `infernite/infernite_layer_2.png` (64 x 32 RGBA, vanilla humanoid layout in Conventions). Paint 3D features (brims, portholes, cylinders, fins, crystal points) onto the fixed boxes; optional 3D attachments as a separate `bbmodel_entity` with named groups.

<a id="starhaven:infernite_pickaxe"></a>

### starhaven:infernite_pickaxe

**Infernite Forge Pickaxe** — Infernite forge gear family tool. Direction: jagged double-pointed pick, ember seams.

| Field | Value |
|---|---|
| Item id | `starhaven:infernite_pickaxe` |
| Model | `assets/starhaven/models/item/infernite_pickaxe.json`, parent `minecraft:item/handheld` (held diagonally: head top-right, handle bottom-left) |
| Stats | durability 1250, mining speed 7.5, tier attack bonus 3.0, mines like diamond |
| Current texture | `assets/starhaven/textures/item/infernite_pickaxe.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `infernite_pickaxe/infernite_pickaxe.png` (16 x 16 RGBA). Family palette: basalt #0c0a0b #1e1a1c #302a2c #4a4144 #6d6264; ember #4a1204 #b8380c #f07a1c #ffb547 #fff0b0; graphite handles.

<a id="starhaven:infernite_axe"></a>

### starhaven:infernite_axe

**Infernite Forge Axe** — Infernite forge gear family tool. Direction: heavy head with a glowing edge.

| Field | Value |
|---|---|
| Item id | `starhaven:infernite_axe` |
| Model | `assets/starhaven/models/item/infernite_axe.json`, parent `minecraft:item/handheld` (held diagonally: head top-right, handle bottom-left) |
| Stats | durability 1250, mining speed 7.5, tier attack bonus 3.0, mines like diamond |
| Current texture | `assets/starhaven/textures/item/infernite_axe.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `infernite_axe/infernite_axe.png` (16 x 16 RGBA). Family palette: basalt #0c0a0b #1e1a1c #302a2c #4a4144 #6d6264; ember #4a1204 #b8380c #f07a1c #ffb547 #fff0b0; graphite handles.

<a id="starhaven:infernite_shovel"></a>

### starhaven:infernite_shovel

**Infernite Forge Shovel** — Infernite forge gear family tool. Direction: basalt spade with an ember rim.

| Field | Value |
|---|---|
| Item id | `starhaven:infernite_shovel` |
| Model | `assets/starhaven/models/item/infernite_shovel.json`, parent `minecraft:item/handheld` (held diagonally: head top-right, handle bottom-left) |
| Stats | durability 1250, mining speed 7.5, tier attack bonus 3.0, mines like diamond |
| Current texture | `assets/starhaven/textures/item/infernite_shovel.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `infernite_shovel/infernite_shovel.png` (16 x 16 RGBA). Family palette: basalt #0c0a0b #1e1a1c #302a2c #4a4144 #6d6264; ember #4a1204 #b8380c #f07a1c #ffb547 #fff0b0; graphite handles.

<a id="starhaven:infernite_helmet"></a>

### starhaven:infernite_helmet

**Infernite Helmet** — Infernite forge gear family armour piece. Direction: closed visor with two glowing slits and a glowing crest.

| Field | Value |
|---|---|
| Item id | `starhaven:infernite_helmet` |
| Model | `assets/starhaven/models/item/infernite_helmet.json`, parent `minecraft:item/generated` |
| Stats | slot head; defense 3; toughness 2.0; durability 330 (11 x 30) |
| Worn layer | `assets/starhaven/textures/models/armor/infernite_layer_1.png` (64 x 32, see the family's `starhaven:infernite` section) |
| Trims | yes: in `minecraft:trimmable_armor`; sealable with the Suit Seal Kit (`starhaven:sealable_armor`) |
| Current texture | `assets/starhaven/textures/item/infernite_helmet.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `infernite_helmet/infernite_helmet.png` (16 x 16 RGBA). Family palette: basalt #0c0a0b #1e1a1c #302a2c #4a4144 #6d6264; ember #4a1204 #b8380c #f07a1c #ffb547 #fff0b0; graphite handles.

<a id="starhaven:infernite_chestplate"></a>

### starhaven:infernite_chestplate

**Infernite Chestplate** — Infernite forge gear family armour piece. Direction: basalt plates with a V of heat on the chest.

| Field | Value |
|---|---|
| Item id | `starhaven:infernite_chestplate` |
| Model | `assets/starhaven/models/item/infernite_chestplate.json`, parent `minecraft:item/generated` |
| Stats | slot chest; defense 7; toughness 2.0; durability 480 (16 x 30) |
| Worn layer | `assets/starhaven/textures/models/armor/infernite_layer_1.png` (64 x 32, see the family's `starhaven:infernite` section) |
| Trims | yes: in `minecraft:trimmable_armor`; sealable with the Suit Seal Kit (`starhaven:sealable_armor`) |
| Current texture | `assets/starhaven/textures/item/infernite_chestplate.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `infernite_chestplate/infernite_chestplate.png` (16 x 16 RGBA). Family palette: basalt #0c0a0b #1e1a1c #302a2c #4a4144 #6d6264; ember #4a1204 #b8380c #f07a1c #ffb547 #fff0b0; graphite handles.

<a id="starhaven:infernite_leggings"></a>

### starhaven:infernite_leggings

**Infernite Leggings** — Infernite forge gear family armour piece. Direction: basalt plates, ember seams.

| Field | Value |
|---|---|
| Item id | `starhaven:infernite_leggings` |
| Model | `assets/starhaven/models/item/infernite_leggings.json`, parent `minecraft:item/generated` |
| Stats | slot legs; defense 6; toughness 2.0; durability 450 (15 x 30) |
| Worn layer | `assets/starhaven/textures/models/armor/infernite_layer_2.png` (64 x 32, see the family's `starhaven:infernite` section) |
| Trims | yes: in `minecraft:trimmable_armor`; sealable with the Suit Seal Kit (`starhaven:sealable_armor`) |
| Current texture | `assets/starhaven/textures/item/infernite_leggings.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `infernite_leggings/infernite_leggings.png` (16 x 16 RGBA). Family palette: basalt #0c0a0b #1e1a1c #302a2c #4a4144 #6d6264; ember #4a1204 #b8380c #f07a1c #ffb547 #fff0b0; graphite handles.

<a id="starhaven:infernite_boots"></a>

### starhaven:infernite_boots

**Infernite Boots** — Infernite forge gear family armour piece. Direction: heavy basalt boots with ember seams.

| Field | Value |
|---|---|
| Item id | `starhaven:infernite_boots` |
| Model | `assets/starhaven/models/item/infernite_boots.json`, parent `minecraft:item/generated` |
| Stats | slot feet; defense 3; toughness 2.0; durability 390 (13 x 30) |
| Worn layer | `assets/starhaven/textures/models/armor/infernite_layer_1.png` (64 x 32, see the family's `starhaven:infernite` section) |
| Trims | yes: in `minecraft:trimmable_armor`; sealable with the Suit Seal Kit (`starhaven:sealable_armor`) |
| Current texture | `assets/starhaven/textures/item/infernite_boots.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `infernite_boots/infernite_boots.png` (16 x 16 RGBA). Family palette: basalt #0c0a0b #1e1a1c #302a2c #4a4144 #6d6264; ember #4a1204 #b8380c #f07a1c #ffb547 #fff0b0; graphite handles.

## Ferrite excavation gear — `ferrite_ingot` (Ferrus)

**Purpose.** 3x3 excavation tools, very durable but slow; mining-hazard armour (blasts, falling blocks, stalactites; knockback resistance).

<a id="starhaven:ferrite"></a>

### starhaven:ferrite

**Ferrite excavation gear armour layers** (armour material `starhaven:ferrite`, material `ferrite_ingot` (Ferrus)) — 3x3 excavation tools, very durable but slow; mining-hazard armour (blasts, falling blocks, stalactites; knockback resistance).

| Field | Value |
|---|---|
| Defense helmet/chest/legs/boots | 3 / 7 / 5 / 3; toughness 2.5; knockback resistance 0.05 a piece; enchantability 8 |
| Textures | `assets/starhaven/textures/models/armor/ferrite_layer_1.png` and `assets/starhaven/textures/models/armor/ferrite_layer_2.png`, 64 x 32, generated by `tools/art/generate_stage7_equipment.py` |
| Pieces | `ferrite_helmet`, `ferrite_chestplate`, `ferrite_leggings`, `ferrite_boots` |
| Trims | all pieces trimmable (vanilla trims drawn over the layers automatically) |
| Priority / status | high / needs_improvement |

**Look.** rust-red heavy iron, safety-yellow/black hazard bands; pick-hammer head, square trench blade with a D-grip; a hard hat with a lamp and brim (open face), bulky shoulders, steel-toe boots. Palette: rust #2a0f08 #6e2b17 #9c4426 #c4683f #e59a6c; safety #3a2a08 #8a6414 #c99a22 #f2c53d #ffe9a0; iron handles #1a1c20 .. #b7bec7.

**Deliver** (`armor_layers`): `ferrite/ferrite_layer_1.png`, `ferrite/ferrite_layer_2.png` (64 x 32 RGBA, vanilla humanoid layout in Conventions). Paint 3D features (brims, portholes, cylinders, fins, crystal points) onto the fixed boxes; optional 3D attachments as a separate `bbmodel_entity` with named groups.

<a id="starhaven:ferrite_pickaxe"></a>

### starhaven:ferrite_pickaxe

**Ferrite Excavator** — Ferrite excavation gear family tool. Direction: heavy pick-hammer: a square hammer face on the upper end and a short pick; hazard band.

| Field | Value |
|---|---|
| Item id | `starhaven:ferrite_pickaxe` |
| Model | `assets/starhaven/models/item/ferrite_pickaxe.json`, parent `minecraft:item/handheld` (held diagonally: head top-right, handle bottom-left) |
| Stats | durability 2400, mining speed 5.5, tier attack bonus 2.5, mines like diamond |
| Current texture | `assets/starhaven/textures/item/ferrite_pickaxe.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `ferrite_pickaxe/ferrite_pickaxe.png` (16 x 16 RGBA). Family palette: rust #2a0f08 #6e2b17 #9c4426 #c4683f #e59a6c; safety #3a2a08 #8a6414 #c99a22 #f2c53d #ffe9a0; iron handles #1a1c20 .. #b7bec7.

<a id="starhaven:ferrite_shovel"></a>

### starhaven:ferrite_shovel

**Ferrite Trench Shovel** — Ferrite excavation gear family tool. Direction: big square blade with a hazard band and a D-grip.

| Field | Value |
|---|---|
| Item id | `starhaven:ferrite_shovel` |
| Model | `assets/starhaven/models/item/ferrite_shovel.json`, parent `minecraft:item/handheld` (held diagonally: head top-right, handle bottom-left) |
| Stats | durability 2400, mining speed 5.5, tier attack bonus 2.5, mines like diamond |
| Current texture | `assets/starhaven/textures/item/ferrite_shovel.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `ferrite_shovel/ferrite_shovel.png` (16 x 16 RGBA). Family palette: rust #2a0f08 #6e2b17 #9c4426 #c4683f #e59a6c; safety #3a2a08 #8a6414 #c99a22 #f2c53d #ffe9a0; iron handles #1a1c20 .. #b7bec7.

<a id="starhaven:ferrite_helmet"></a>

### starhaven:ferrite_helmet

**Ferrite Hard Hat** — Ferrite excavation gear family armour piece. Direction: hard hat with a lamp and a brim, open face.

| Field | Value |
|---|---|
| Item id | `starhaven:ferrite_helmet` |
| Model | `assets/starhaven/models/item/ferrite_helmet.json`, parent `minecraft:item/generated` |
| Stats | slot head; defense 3; toughness 2.5; durability 396 (11 x 36) |
| Worn layer | `assets/starhaven/textures/models/armor/ferrite_layer_1.png` (64 x 32, see the family's `starhaven:ferrite` section) |
| Trims | yes: in `minecraft:trimmable_armor`; sealable with the Suit Seal Kit (`starhaven:sealable_armor`) |
| Current texture | `assets/starhaven/textures/item/ferrite_helmet.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `ferrite_helmet/ferrite_helmet.png` (16 x 16 RGBA). Family palette: rust #2a0f08 #6e2b17 #9c4426 #c4683f #e59a6c; safety #3a2a08 #8a6414 #c99a22 #f2c53d #ffe9a0; iron handles #1a1c20 .. #b7bec7.

<a id="starhaven:ferrite_chestplate"></a>

### starhaven:ferrite_chestplate

**Ferrite Chestplate** — Ferrite excavation gear family armour piece. Direction: bulky shoulders, hazard bands.

| Field | Value |
|---|---|
| Item id | `starhaven:ferrite_chestplate` |
| Model | `assets/starhaven/models/item/ferrite_chestplate.json`, parent `minecraft:item/generated` |
| Stats | slot chest; defense 7; toughness 2.5; durability 576 (16 x 36) |
| Worn layer | `assets/starhaven/textures/models/armor/ferrite_layer_1.png` (64 x 32, see the family's `starhaven:ferrite` section) |
| Trims | yes: in `minecraft:trimmable_armor`; sealable with the Suit Seal Kit (`starhaven:sealable_armor`) |
| Current texture | `assets/starhaven/textures/item/ferrite_chestplate.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `ferrite_chestplate/ferrite_chestplate.png` (16 x 16 RGBA). Family palette: rust #2a0f08 #6e2b17 #9c4426 #c4683f #e59a6c; safety #3a2a08 #8a6414 #c99a22 #f2c53d #ffe9a0; iron handles #1a1c20 .. #b7bec7.

<a id="starhaven:ferrite_leggings"></a>

### starhaven:ferrite_leggings

**Ferrite Leggings** — Ferrite excavation gear family armour piece. Direction: heavy iron legs with knee guards.

| Field | Value |
|---|---|
| Item id | `starhaven:ferrite_leggings` |
| Model | `assets/starhaven/models/item/ferrite_leggings.json`, parent `minecraft:item/generated` |
| Stats | slot legs; defense 5; toughness 2.5; durability 540 (15 x 36) |
| Worn layer | `assets/starhaven/textures/models/armor/ferrite_layer_2.png` (64 x 32, see the family's `starhaven:ferrite` section) |
| Trims | yes: in `minecraft:trimmable_armor`; sealable with the Suit Seal Kit (`starhaven:sealable_armor`) |
| Current texture | `assets/starhaven/textures/item/ferrite_leggings.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `ferrite_leggings/ferrite_leggings.png` (16 x 16 RGBA). Family palette: rust #2a0f08 #6e2b17 #9c4426 #c4683f #e59a6c; safety #3a2a08 #8a6414 #c99a22 #f2c53d #ffe9a0; iron handles #1a1c20 .. #b7bec7.

<a id="starhaven:ferrite_boots"></a>

### starhaven:ferrite_boots

**Ferrite Boots** — Ferrite excavation gear family armour piece. Direction: steel-toe boots.

| Field | Value |
|---|---|
| Item id | `starhaven:ferrite_boots` |
| Model | `assets/starhaven/models/item/ferrite_boots.json`, parent `minecraft:item/generated` |
| Stats | slot feet; defense 3; toughness 2.5; durability 468 (13 x 36) |
| Worn layer | `assets/starhaven/textures/models/armor/ferrite_layer_1.png` (64 x 32, see the family's `starhaven:ferrite` section) |
| Trims | yes: in `minecraft:trimmable_armor`; sealable with the Suit Seal Kit (`starhaven:sealable_armor`) |
| Current texture | `assets/starhaven/textures/item/ferrite_boots.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `ferrite_boots/ferrite_boots.png` (16 x 16 RGBA). Family palette: rust #2a0f08 #6e2b17 #9c4426 #c4683f #e59a6c; safety #3a2a08 #8a6414 #c99a22 #f2c53d #ffe9a0; iron handles #1a1c20 .. #b7bec7.

## Abyssal diving gear — `abyssal_nodule` (Neridia)

**Purpose.** mining and moving under water (no underwater mining slowdown; armour adds water movement).

<a id="starhaven:abyssal"></a>

### starhaven:abyssal

**Abyssal diving gear armour layers** (armour material `starhaven:abyssal`, material `abyssal_nodule` (Neridia)) — mining and moving under water (no underwater mining slowdown; armour adds water movement).

| Field | Value |
|---|---|
| Defense helmet/chest/legs/boots | 2 / 5 / 4 / 2; toughness 1.0; knockback resistance 0.0 a piece; enchantability 16 |
| Textures | `assets/starhaven/textures/models/armor/abyssal_layer_1.png` and `assets/starhaven/textures/models/armor/abyssal_layer_2.png`, 64 x 32, generated by `tools/art/generate_stage7_equipment.py` |
| Pieces | `abyssal_helmet`, `abyssal_chestplate`, `abyssal_leggings`, `abyssal_boots` |
| Trims | all pieces trimmable (vanilla trims drawn over the layers automatically) |
| Priority / status | high / needs_improvement |

**Look.** deep-teal nodular shell, bioluminescent cyan dots, coral-red bands; hooked claw pick, ribbed shell scoop; a diving helmet with a big porthole, scaled chest, two air cylinders on the back. Palette: abyss #061a22 #0f3b48 #1b6170 #2f8d98 #6cc7c4; coral #1f0a1c #4d1a40 #7a2c5e #a8487e #d884ac; glow cyan #08303a .. #e8ffff.

**Deliver** (`armor_layers`): `abyssal/abyssal_layer_1.png`, `abyssal/abyssal_layer_2.png` (64 x 32 RGBA, vanilla humanoid layout in Conventions). Paint 3D features (brims, portholes, cylinders, fins, crystal points) onto the fixed boxes; optional 3D attachments as a separate `bbmodel_entity` with named groups.

<a id="starhaven:abyssal_pickaxe"></a>

### starhaven:abyssal_pickaxe

**Abyssal Pickaxe** — Abyssal diving gear family tool. Direction: hooked pick: one long curved claw, a rounded nodule knob, cyan lights.

| Field | Value |
|---|---|
| Item id | `starhaven:abyssal_pickaxe` |
| Model | `assets/starhaven/models/item/abyssal_pickaxe.json`, parent `minecraft:item/handheld` (held diagonally: head top-right, handle bottom-left) |
| Stats | durability 1100, mining speed 7.0, tier attack bonus 2.0, mines like iron |
| Current texture | `assets/starhaven/textures/item/abyssal_pickaxe.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `abyssal_pickaxe/abyssal_pickaxe.png` (16 x 16 RGBA). Family palette: abyss #061a22 #0f3b48 #1b6170 #2f8d98 #6cc7c4; coral #1f0a1c #4d1a40 #7a2c5e #a8487e #d884ac; glow cyan #08303a .. #e8ffff.

<a id="starhaven:abyssal_shovel"></a>

### starhaven:abyssal_shovel

**Abyssal Shovel** — Abyssal diving gear family tool. Direction: long shell scoop with lengthwise ribs, a coral collar, one glowing nodule.

| Field | Value |
|---|---|
| Item id | `starhaven:abyssal_shovel` |
| Model | `assets/starhaven/models/item/abyssal_shovel.json`, parent `minecraft:item/handheld` (held diagonally: head top-right, handle bottom-left) |
| Stats | durability 1100, mining speed 7.0, tier attack bonus 2.0, mines like iron |
| Current texture | `assets/starhaven/textures/item/abyssal_shovel.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `abyssal_shovel/abyssal_shovel.png` (16 x 16 RGBA). Family palette: abyss #061a22 #0f3b48 #1b6170 #2f8d98 #6cc7c4; coral #1f0a1c #4d1a40 #7a2c5e #a8487e #d884ac; glow cyan #08303a .. #e8ffff.

<a id="starhaven:abyssal_helmet"></a>

### starhaven:abyssal_helmet

**Abyssal Diving Helmet** — Abyssal diving gear family armour piece. Direction: diving helmet with a big round porthole.

| Field | Value |
|---|---|
| Item id | `starhaven:abyssal_helmet` |
| Model | `assets/starhaven/models/item/abyssal_helmet.json`, parent `minecraft:item/generated` |
| Stats | slot head; defense 2; toughness 1.0; durability 264 (11 x 24) |
| Worn layer | `assets/starhaven/textures/models/armor/abyssal_layer_1.png` (64 x 32, see the family's `starhaven:abyssal` section) |
| Trims | yes: in `minecraft:trimmable_armor`; sealable with the Suit Seal Kit (`starhaven:sealable_armor`) |
| Current texture | `assets/starhaven/textures/item/abyssal_helmet.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `abyssal_helmet/abyssal_helmet.png` (16 x 16 RGBA). Family palette: abyss #061a22 #0f3b48 #1b6170 #2f8d98 #6cc7c4; coral #1f0a1c #4d1a40 #7a2c5e #a8487e #d884ac; glow cyan #08303a .. #e8ffff.

<a id="starhaven:abyssal_chestplate"></a>

### starhaven:abyssal_chestplate

**Abyssal Chestplate** — Abyssal diving gear family armour piece. Direction: scaled chest, two air cylinders on the back.

| Field | Value |
|---|---|
| Item id | `starhaven:abyssal_chestplate` |
| Model | `assets/starhaven/models/item/abyssal_chestplate.json`, parent `minecraft:item/generated` |
| Stats | slot chest; defense 5; toughness 1.0; durability 384 (16 x 24) |
| Worn layer | `assets/starhaven/textures/models/armor/abyssal_layer_1.png` (64 x 32, see the family's `starhaven:abyssal` section) |
| Trims | yes: in `minecraft:trimmable_armor`; sealable with the Suit Seal Kit (`starhaven:sealable_armor`) |
| Current texture | `assets/starhaven/textures/item/abyssal_chestplate.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `abyssal_chestplate/abyssal_chestplate.png` (16 x 16 RGBA). Family palette: abyss #061a22 #0f3b48 #1b6170 #2f8d98 #6cc7c4; coral #1f0a1c #4d1a40 #7a2c5e #a8487e #d884ac; glow cyan #08303a .. #e8ffff.

<a id="starhaven:abyssal_leggings"></a>

### starhaven:abyssal_leggings

**Abyssal Leggings** — Abyssal diving gear family armour piece. Direction: scaled shell legs, coral bands.

| Field | Value |
|---|---|
| Item id | `starhaven:abyssal_leggings` |
| Model | `assets/starhaven/models/item/abyssal_leggings.json`, parent `minecraft:item/generated` |
| Stats | slot legs; defense 4; toughness 1.0; durability 360 (15 x 24) |
| Worn layer | `assets/starhaven/textures/models/armor/abyssal_layer_2.png` (64 x 32, see the family's `starhaven:abyssal` section) |
| Trims | yes: in `minecraft:trimmable_armor`; sealable with the Suit Seal Kit (`starhaven:sealable_armor`) |
| Current texture | `assets/starhaven/textures/item/abyssal_leggings.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `abyssal_leggings/abyssal_leggings.png` (16 x 16 RGBA). Family palette: abyss #061a22 #0f3b48 #1b6170 #2f8d98 #6cc7c4; coral #1f0a1c #4d1a40 #7a2c5e #a8487e #d884ac; glow cyan #08303a .. #e8ffff.

<a id="starhaven:abyssal_boots"></a>

### starhaven:abyssal_boots

**Abyssal Fin Boots** — Abyssal diving gear family armour piece. Direction: boots with swim fins.

| Field | Value |
|---|---|
| Item id | `starhaven:abyssal_boots` |
| Model | `assets/starhaven/models/item/abyssal_boots.json`, parent `minecraft:item/generated` |
| Stats | slot feet; defense 2; toughness 1.0; durability 312 (13 x 24) |
| Worn layer | `assets/starhaven/textures/models/armor/abyssal_layer_1.png` (64 x 32, see the family's `starhaven:abyssal` section) |
| Trims | yes: in `minecraft:trimmable_armor`; sealable with the Suit Seal Kit (`starhaven:sealable_armor`) |
| Current texture | `assets/starhaven/textures/item/abyssal_boots.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `abyssal_boots/abyssal_boots.png` (16 x 16 RGBA). Family palette: abyss #061a22 #0f3b48 #1b6170 #2f8d98 #6cc7c4; coral #1f0a1c #4d1a40 #7a2c5e #a8487e #d884ac; glow cyan #08303a .. #e8ffff.

## Cryo-crystal gear — `cryo_crystal` (Glacius)

**Purpose.** cold-world combat (the sword slows and hurts heat-born creatures more) and freezing protection.

<a id="starhaven:cryo"></a>

### starhaven:cryo

**Cryo-crystal gear armour layers** (armour material `starhaven:cryo`, material `cryo_crystal` (Glacius)) — cold-world combat (the sword slows and hurts heat-born creatures more) and freezing protection.

| Field | Value |
|---|---|
| Defense helmet/chest/legs/boots | 2 / 6 / 5 / 2; toughness 1.5; knockback resistance 0.0 a piece; enchantability 14 |
| Textures | `assets/starhaven/textures/models/armor/cryo_layer_1.png` and `assets/starhaven/textures/models/armor/cryo_layer_2.png`, 64 x 32, generated by `tools/art/generate_stage7_equipment.py` |
| Pieces | `cryo_helmet`, `cryo_chestplate`, `cryo_leggings`, `cryo_boots` |
| Trims | all pieces trimmable (vanilla trims drawn over the layers automatically) |
| Priority / status | high / needs_improvement |

**Look.** pale translucent-looking crystal facets; a wide faceted blade with a bright ridge and crystal-shard guard; a crown of crystal points, a crystal heart in a faceted cuirass, shoulder spikes. Palette: ice #16324d #4f86b5 #8fc2e6 #cfeaf8 #ffffff; frost #0e2239 #2a5d8f #4b95cc #86c9ee #d8f4ff; titanium grip.

**Deliver** (`armor_layers`): `cryo/cryo_layer_1.png`, `cryo/cryo_layer_2.png` (64 x 32 RGBA, vanilla humanoid layout in Conventions). Paint 3D features (brims, portholes, cylinders, fins, crystal points) onto the fixed boxes; optional 3D attachments as a separate `bbmodel_entity` with named groups.

<a id="starhaven:cryo_sword"></a>

### starhaven:cryo_sword

**Rimeglass Sword** — Cryo-crystal gear family tool. Direction: wide faceted blade with a bright ridge and a crystal-shard guard; attack +3, speed -2.2.

| Field | Value |
|---|---|
| Item id | `starhaven:cryo_sword` |
| Model | `assets/starhaven/models/item/cryo_sword.json`, parent `minecraft:item/handheld` (held diagonally: head top-right, handle bottom-left) |
| Stats | durability 900, mining speed 6.0, tier attack bonus 3.0, mines like iron |
| Current texture | `assets/starhaven/textures/item/cryo_sword.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `cryo_sword/cryo_sword.png` (16 x 16 RGBA). Family palette: ice #16324d #4f86b5 #8fc2e6 #cfeaf8 #ffffff; frost #0e2239 #2a5d8f #4b95cc #86c9ee #d8f4ff; titanium grip.

<a id="starhaven:cryo_helmet"></a>

### starhaven:cryo_helmet

**Cryo-Crystal Helmet** — Cryo-crystal gear family armour piece. Direction: a crown of crystal points.

| Field | Value |
|---|---|
| Item id | `starhaven:cryo_helmet` |
| Model | `assets/starhaven/models/item/cryo_helmet.json`, parent `minecraft:item/generated` |
| Stats | slot head; defense 2; toughness 1.5; durability 198 (11 x 18) |
| Worn layer | `assets/starhaven/textures/models/armor/cryo_layer_1.png` (64 x 32, see the family's `starhaven:cryo` section) |
| Trims | yes: in `minecraft:trimmable_armor`; sealable with the Suit Seal Kit (`starhaven:sealable_armor`) |
| Current texture | `assets/starhaven/textures/item/cryo_helmet.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `cryo_helmet/cryo_helmet.png` (16 x 16 RGBA). Family palette: ice #16324d #4f86b5 #8fc2e6 #cfeaf8 #ffffff; frost #0e2239 #2a5d8f #4b95cc #86c9ee #d8f4ff; titanium grip.

<a id="starhaven:cryo_chestplate"></a>

### starhaven:cryo_chestplate

**Cryo-Crystal Chestplate** — Cryo-crystal gear family armour piece. Direction: a crystal heart in a faceted cuirass, shoulder spikes.

| Field | Value |
|---|---|
| Item id | `starhaven:cryo_chestplate` |
| Model | `assets/starhaven/models/item/cryo_chestplate.json`, parent `minecraft:item/generated` |
| Stats | slot chest; defense 6; toughness 1.5; durability 288 (16 x 18) |
| Worn layer | `assets/starhaven/textures/models/armor/cryo_layer_1.png` (64 x 32, see the family's `starhaven:cryo` section) |
| Trims | yes: in `minecraft:trimmable_armor`; sealable with the Suit Seal Kit (`starhaven:sealable_armor`) |
| Current texture | `assets/starhaven/textures/item/cryo_chestplate.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `cryo_chestplate/cryo_chestplate.png` (16 x 16 RGBA). Family palette: ice #16324d #4f86b5 #8fc2e6 #cfeaf8 #ffffff; frost #0e2239 #2a5d8f #4b95cc #86c9ee #d8f4ff; titanium grip.

<a id="starhaven:cryo_leggings"></a>

### starhaven:cryo_leggings

**Cryo-Crystal Leggings** — Cryo-crystal gear family armour piece. Direction: faceted crystal legs.

| Field | Value |
|---|---|
| Item id | `starhaven:cryo_leggings` |
| Model | `assets/starhaven/models/item/cryo_leggings.json`, parent `minecraft:item/generated` |
| Stats | slot legs; defense 5; toughness 1.5; durability 270 (15 x 18) |
| Worn layer | `assets/starhaven/textures/models/armor/cryo_layer_2.png` (64 x 32, see the family's `starhaven:cryo` section) |
| Trims | yes: in `minecraft:trimmable_armor`; sealable with the Suit Seal Kit (`starhaven:sealable_armor`) |
| Current texture | `assets/starhaven/textures/item/cryo_leggings.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `cryo_leggings/cryo_leggings.png` (16 x 16 RGBA). Family palette: ice #16324d #4f86b5 #8fc2e6 #cfeaf8 #ffffff; frost #0e2239 #2a5d8f #4b95cc #86c9ee #d8f4ff; titanium grip.

<a id="starhaven:cryo_boots"></a>

### starhaven:cryo_boots

**Cryo-Crystal Boots** — Cryo-crystal gear family armour piece. Direction: faceted crystal boots.

| Field | Value |
|---|---|
| Item id | `starhaven:cryo_boots` |
| Model | `assets/starhaven/models/item/cryo_boots.json`, parent `minecraft:item/generated` |
| Stats | slot feet; defense 2; toughness 1.5; durability 234 (13 x 18) |
| Worn layer | `assets/starhaven/textures/models/armor/cryo_layer_1.png` (64 x 32, see the family's `starhaven:cryo` section) |
| Trims | yes: in `minecraft:trimmable_armor`; sealable with the Suit Seal Kit (`starhaven:sealable_armor`) |
| Current texture | `assets/starhaven/textures/item/cryo_boots.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `cryo_boots/cryo_boots.png` (16 x 16 RGBA). Family palette: ice #16324d #4f86b5 #8fc2e6 #cfeaf8 #ffffff; frost #0e2239 #2a5d8f #4b95cc #86c9ee #d8f4ff; titanium grip.

## Verdant gardening gear — `vitalis_root` (Aurora)

**Purpose.** farming: the hoe harvests ripe crops and replants, tills 3x3; the boots never trample farmland and ignore berry bushes.

<a id="starhaven:verdant"></a>

### starhaven:verdant

**Verdant gardening gear armour layers** (armour material `starhaven:verdant`, material `vitalis_root` (Aurora)) — farming: the hoe harvests ripe crops and replants, tills 3x3; the boots never trample farmland and ignore berry bushes.

| Field | Value |
|---|---|
| Defense helmet/chest/legs/boots | 1 / 3 / 2 / 1; toughness 0.0; knockback resistance 0.0 a piece; enchantability 16 |
| Textures | `assets/starhaven/textures/models/armor/verdant_layer_1.png` only (boots: there is no leggings piece), 64 x 32, generated by `tools/art/generate_stage7_equipment.py` |
| Pieces | `verdant_boots` |
| Trims | all pieces trimmable (vanilla trims drawn over the layers automatically) |
| Priority / status | high / needs_improvement |

**Look.** green vitalis bio-wood, gold buds, blue-violet glowwood handle wrapped in vine; a leaf-shaped blade; vine-wrapped boots with leaf cuffs. Palette: leaf #0d2410 #1f5a24 #358a37 #5cb852 #a8e88a; gold #3a2a06 #8a6512 #c9a02a #ecd05a #fff3b0; glowwood bark #1a1020 .. #9277b0.

**Deliver** (`armor_layers`): `verdant/verdant_layer_1.png` (64 x 32 RGBA, vanilla humanoid layout in Conventions). Paint 3D features (brims, portholes, cylinders, fins, crystal points) onto the fixed boxes; optional 3D attachments as a separate `bbmodel_entity` with named groups.

<a id="starhaven:verdant_hoe"></a>

### starhaven:verdant_hoe

**Verdant Hoe** — Verdant gardening gear family tool. Direction: leaf-shaped blade on a vine-wrapped glowwood handle, gold buds.

| Field | Value |
|---|---|
| Item id | `starhaven:verdant_hoe` |
| Model | `assets/starhaven/models/item/verdant_hoe.json`, parent `minecraft:item/handheld` (held diagonally: head top-right, handle bottom-left) |
| Stats | durability 640, mining speed 6.0, tier attack bonus 1.0, mines like iron |
| Current texture | `assets/starhaven/textures/item/verdant_hoe.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `verdant_hoe/verdant_hoe.png` (16 x 16 RGBA). Family palette: leaf #0d2410 #1f5a24 #358a37 #5cb852 #a8e88a; gold #3a2a06 #8a6512 #c9a02a #ecd05a #fff3b0; glowwood bark #1a1020 .. #9277b0.

<a id="starhaven:verdant_boots"></a>

### starhaven:verdant_boots

**Verdant Garden Boots** — Verdant gardening gear family armour piece. Direction: vine-wrapped boots with leaf cuffs.

| Field | Value |
|---|---|
| Item id | `starhaven:verdant_boots` |
| Model | `assets/starhaven/models/item/verdant_boots.json`, parent `minecraft:item/generated` |
| Stats | slot feet; defense 1; toughness 0.0; durability 156 (13 x 12) |
| Worn layer | `assets/starhaven/textures/models/armor/verdant_layer_1.png` (64 x 32, see the family's `starhaven:verdant` section) |
| Trims | yes: in `minecraft:trimmable_armor`; sealable with the Suit Seal Kit (`starhaven:sealable_armor`) |
| Current texture | `assets/starhaven/textures/item/verdant_boots.png`, 16 x 16, generated by `tools/art/generate_stage7_equipment.py` |
| Priority / status | medium / needs_improvement |

**Deliver** (`item_flat`): `verdant_boots/verdant_boots.png` (16 x 16 RGBA). Family palette: leaf #0d2410 #1f5a24 #358a37 #5cb852 #a8e88a; gold #3a2a06 #8a6512 #c9a02a #ecd05a #fff3b0; glowwood bark #1a1020 .. #9277b0.


## Suit Seal Kit and the unique rewards

<a id="starhaven:suit_seal_kit"></a>

### starhaven:suit_seal_kit

**Suit Seal Kit** — a smithing template (Fabricator: 1 titanium ingot, 1 copper ingot, 2 wool): at a Smithing Table it fuses a piece of family armour (tag `starhaven:sealable_armor`) with the matching spacesuit piece (used up); the armour keeps its stats, enchantments, trims and abilities and becomes vacuum-sealed (component `starhaven:suit_sealed`).

| Field | Value |
|---|---|
| Item id | `starhaven:suit_seal_kit` (`SmithingTemplateItem`) |
| Model | `assets/starhaven/models/item/suit_seal_kit.json`, parent `minecraft:item/generated`; texture `assets/starhaven/textures/item/suit_seal_kit.png` 16 x 16 by `tools/art/generate_stage7_equipment.py` |
| Smithing screen icons | vanilla template slot icons are used today (no custom empty-slot icons) |
| Sealed armour look | none today (only the tooltip says sealed) |
| Priority / status | medium / needs_improvement |

**Direction.** A smithing-template-shaped card in the suit style: white with a teal titanium seal ring and gaskets. Optional: a small "sealed" badge overlay (8 x 8 corner mark) that Claude can draw on sealed armour icons, and empty-slot silhouettes for the smithing screen (16 x 16, white on transparent: an armour piece outline, a suit piece outline).

**Deliver** (`item_flat`): `suit_seal_kit/suit_seal_kit.png`; optional `suit_seal_kit/sealed_badge.png`, `suit_seal_kit/slot_armour.png`, `suit_seal_kit/slot_suit.png`.

<a id="starhaven:engine_hammer"></a>

### starhaven:engine_hammer

**Engine Hammer** — unique reward of the first great guardian (the Bastion Engine, Mars): a heavy axe of ancient alloy, 1800 uses, attack 10 / speed 0.9, mines like diamond; a critical (falling) blow sends a quake (5 damage + knockback to other creatures within 3 blocks, not players; 30-tick cooldown). Epic rarity, fire-resistant, mended with Ancient Alloy Ingots.

| Field | Value |
|---|---|
| Item id | `starhaven:engine_hammer` (`RelicItems.EngineHammer`, an `AxeItem`) |
| Model | `assets/starhaven/models/item/engine_hammer.json`, parent `minecraft:item/handheld`; texture `assets/starhaven/textures/item/engine_hammer.png` 16 x 16 by `tools/art/generate_textures_stage7_ruins.py` |
| Priority / status | high / needs_improvement (a unique reward should look special in hand) |

**Direction.** A massive two-handed hammer-axe in the Bastion's language: ancient alloy (#141a17 .. #8aa08c) and stone (#3a3443 .. #d6d2df) head with a glowing glyph-cyan core (#27a5b6 .. #d8fcff) like the guardian's chest, amber eye-slit detail. Optional: a 3D held model (`java_block_model` item model with `display` for the hands, about 16 x 32 px tall, handle 2 x 2 px).

**Deliver**: `engine_hammer/engine_hammer.png` (`item_flat`, 16 x 16; 32 x 32 accepted if the item is rendered handheld-large); optional `engine_hammer/engine_hammer.json` + texture (`java_block_model`).

<a id="starhaven:hollowmaw_carapace"></a>

### starhaven:hollowmaw_carapace

**Hollowmaw Carapace** — unique reward of the second great guardian (the Hollowmaw, Viridia): a chestplate "grown, not forged": defense 8, toughness 3, knockback resistance 0.1, durability 640 (16 x 40), +20 % block-break speed, -50 % burning time. Epic, fire-resistant, mended with Ancient Alloy Ingots. Sealable (`starhaven:sealable_armor`) but NOT trimmable (not in `minecraft:trimmable_armor`).

| Field | Value |
|---|---|
| Item id | `starhaven:hollowmaw_carapace` (`RelicItems.Carapace`) |
| Icon | `assets/starhaven/models/item/hollowmaw_carapace.json` (`item/generated`), `assets/starhaven/textures/item/hollowmaw_carapace.png` 16 x 16 by `tools/art/generate_textures_stage7_ruins.py` |
| Worn layer | `assets/starhaven/textures/models/armor/hollowmaw_carapace_layer_1.png` 64 x 32 (chest: body + arms areas only) |
| Priority / status | high / needs_improvement |

**Direction.** Dark-green chitin plates (#090c08 #141c12 #22301e #35482c #557046) with lime seams, a ridged spine down the back, mandible-like shoulder plates; organic, overlapping, clearly the Hollowmaw's shell. Worn layer follows the vanilla humanoid layout (body 16-40 x 16-32, arms 40-56 x 16-32).

**Deliver**: `hollowmaw_carapace/hollowmaw_carapace.png` (`item_flat`), `hollowmaw_carapace/hollowmaw_carapace_layer_1.png` (`armor_layers`, 64 x 32).

<a id="starhaven:gyre_bow"></a>

### starhaven:gyre_bow

**Gyre Bow** — unique reward of the third great guardian (the Gyre Warden, Jupiter orbit): 900 uses; arrows fly 1.35x as fast with a quarter of the spread. Epic, fire-resistant, mended with Ancient Alloy Ingots.

| Field | Value |
|---|---|
| Item id | `starhaven:gyre_bow` (`RelicItems.GyreBow`, a `BowItem`) |
| Model | `assets/starhaven/models/item/gyre_bow.json`, parent `minecraft:item/bow` (vanilla bow hand transforms); overrides on `pulling` = 1 with `pull` 0 / 0.65 / 0.9 -> `gyre_bow_pulling_0/1/2` |
| Textures | `assets/starhaven/textures/item/gyre_bow.png`, `gyre_bow_pulling_0.png`, `gyre_bow_pulling_1.png`, `gyre_bow_pulling_2.png` (16 x 16 each) by `tools/art/generate_textures_stage7_ruins.py` |
| Predicates | vanilla-style `pull` (draw progress 0..1 over 20 ticks) and `pulling` registered in `client/ancient/AncientClient.java` |
| Priority / status | high / needs_improvement |

**Direction.** A bow built from the Gyre Warden: stone limbs with violet seams, a small ring motif at the grip, a violet-white glowing string/core; the three pulling frames show the string drawn back progressively (follow vanilla bow frame proportions so the arrow lines up).

**Deliver** (`item_flat`, 4 x 16 x 16): `gyre_bow/gyre_bow.png`, `gyre_bow/gyre_bow_pulling_0.png`, `gyre_bow/gyre_bow_pulling_1.png`, `gyre_bow/gyre_bow_pulling_2.png`.
