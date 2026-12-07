# Batch b01_pilot_machines: revision requests (2026-12-06)

> **Resolved in r2 (2026-12-07, integrated with batch b03).** §1: the two faceless `coolant_flange_neck` cubes are
> gone (`fusion_reactor_r2.bbmodel`; the validator no longer warns). §2: the rotor is the hub and one upright blade
> (`wind_turbine_r2.bbmodel`; the game still draws the blade three times). §3: the top gland sits behind the bus bar
> and all four pulses show (`docs/screenshots/b03_integration/battery_bank_dark_top*.jpg`). §4: the head centre runs
> x 4.5–11.5, the full bed (`fabricator/CHANGES_r2.md`; `FabricatorBlock.headX`; shots `fabricator_day_on_bed_*`).
> The optional glass roof was not made. New small requests: `b03_revisions.md`.

All five models from your first delivery are now in the game, and they look and animate as you made them. While
putting them in we found a few small problems. Please fix them in the same `.bbmodel` files and send them back as
`<machine>_r2.bbmodel`. The texture pages can stay as they are unless a fix needs new pixels. Everything not listed
here is accepted as delivered.

## 1. Fusion Reactor: two invisible cubes (please fix)
Two cubes named `coolant_flange_neck` have no texture on any face: the one at Blockbench position (-1, 7, -7)–(1, 9, -3)
and the one at (15, 7, -7)–(17, 9, -3) (in-game pixels: x 7–9 and 23–25, y 7–9, z 1–5). A cube with no textured face is
invisible. Minecraft also refuses the whole model file that contains it, so the reactor showed up as a missing-texture
cube. We leave those two cubes out for now. Please texture their faces like the other 22 flange necks, or delete them
if they were not meant to be there.

## 2. Wind Turbine: one straight blade is enough (please simplify)
Minecraft block models can only tilt a cube by up to 45 degrees, in 22.5-degree steps, so blades 2 and 3, which you
built at 120 and 240 degrees out of stair-stepped boxes, cannot be shown as you drew them. In the game we draw your hub
plus your first blade (the upright `blade_0_*` cubes) three times, 120 degrees apart, and spin all of it around your
pivot (8, 41, 1). That works well. The stair-stepped copies now appear only in the inventory icon, where they look
jagged. Please keep only the hub and the one upright blade in the `rotor` group (pivot unchanged) and delete the
stair-stepped copies.

## 3. Battery Bank: the top cover hides two of the four charge pulses (please adjust)
The cable gland on top (`gland_up`, x 5–11, y 14–16, z 5–11) sits right over the two middle copper straps. The pulses on
those straps (x 6.5 and 9.75, y 13.5–14) slide underneath it and can't be seen; only the two outer pulses show. Please
do one of these: make the gland narrower (for example x 7.25–8.75, between the straps), or raise it with an open gap
under it, or move it to the back edge (z 11–13), past the bus bar.

## 4. Fabricator: please confirm the tool head's travel (question)
Your notes say the head travels x 4.5–9.5. Your `tool_head` animation moves it from -3.5 to +1.5. Blockbench mirrors x
in animations, so in game that is x 11.5 to 6.5. Neither range covers the whole bed (x 3.5–12.5; for a 2 px wide head,
the head's centre would go from 4.5 to 11.5). We used your notes (4.5–9.5), with your timings (4.4 s along z, 1.5 s
along x). Please tell us which range you meant. If it is the full bed, write "4.5–11.5" in the notes. The model itself
does not need to change.

(Optional) The print chamber's roof is solid white. From above, the growing print can't be seen; it shows only through
the front glass. A glass panel in the roof, like the front one, would show it from above as well.
