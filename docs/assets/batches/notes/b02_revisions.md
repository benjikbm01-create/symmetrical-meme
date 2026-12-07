# Batch b02_power_storage: revision requests (2026-12-06)

> **Resolved in r2 (2026-12-07, integrated with batch b03).** §1: the west plate is a 2 × 2 px plug and the cell stack
> shows through the window (`fuel_cell_generator_day_on_window.jpg`). §2: the running display has bright teal pixels
> and glows in the dark (`fuel_cell_generator_dark_front.jpg`). §3: all overlaps carried into r2 (a scan of both r2
> models finds none), so the import-time table `B02_TIDY` is gone. §4: the gauge now fills left to right seen from
> the front (`battery_gauges_close.jpg`). Screenshots in `docs/screenshots/b03_integration/`.

Both models from this delivery, the Fuel Cell Generator and the Battery, are now in the game. They look and animate as
you made them: the Battery's gauge shows 0 to 4 segments and its status lamp turns from red to green, the pulse runs
along the copper strap while energy flows, and the Fuel Cell's fan spins under the louvres while it burns. While putting
them in we found a few things. Please fix them in the same `.bbmodel` files and send them back as
`<machine>_r2.bbmodel`. Everything not listed here is accepted as delivered.

## 1. Fuel Cell Generator: the side cable plate hides the cell stack (please change; our brief asked for both)
The cell stack is the hero of this machine, and it sits behind the open window on the left side (west, x 1–3). But the
cable plate `gland_west` (x 0–1.5, y 5–11, z 5–11) and the dark grid on it cover the middle of that window, so from the
side you mostly see the plate and only thin strips of the plates and the orange glow at its edges (screenshot
`fuel_cell_generator_day_on_window.jpg`). Our brief asked for a cable plate on that side and for the window there, so
this is our mistake, not yours. Please do one of these:
- make the left cable plate a thin frame (a 1 px ring, 6 × 6 outside, open in the middle) so the plates show through it,
- or keep the plate but move the stack window to the right side (east) and put the plate on the left,
- or make the plate much smaller (for example 2 × 2 px in the middle, a plug only).
The game connects cables to every side anyway; the plate is only there to look right.

## 2. Fuel Cell Generator: the display gets darker when the machine runs (please fix)
The display on the front (`display` in the `lit` group) uses one flat colour, very dark teal (7, 24, 32). The same
display in the `unlit` group is lighter (23, 35, 42). So while the fuel cell runs, its screen looks switched off, and in
a dark room it does not glow (`fuel_cell_generator_dark_front.jpg`). Please paint a lit readout for the `lit` display:
a few bright pixels (a bar or two short lines in the orange or a light teal), as on the Oxygen Generator's display.

## 3. Small overlaps we fixed on our side (please carry these into r2)
Where two cubes share a face plane and overlap, the game draws both faces in the same place and they flicker. We fixed
these in the game files by the smallest change (`tools/assets/integrate_batch.py`, table `B02_TIDY`). Please make the
same changes in your `.bbmodel`, so the next version does not bring them back:
- Battery: the right-hand `front_cheek` and `lid_latch` are at x 4–5.5 (Blockbench); their left twins are at −6 to −4.5,
  so the mirror is x 4.5–6. We moved both 0.5 px to the right. Before that, the cheek overlapped the meter bezel and
  their top faces flickered.
- Battery: the two `terminal_cap` cubes reach 0.5 px into the top cable plate `gland_up`, and both top faces are at
  y 16, so they flickered orange and black. We cut the caps back to the edge of the plate (left cap to x ≤ −3, right
  cap to x ≥ 3 in Blockbench).
- Battery: `recessed_bus_strap` is completely inside `gland_up`, so it can never be seen. Delete it, or raise it above
  the plate if you meant it to show.
- Fuel Cell: `fuel_line_upright` reaches 0.5 px into `fuel_line_elbow`, and the elbow reaches 0.5 px into
  `fuel_inlet_flange`. We cut the upright to end at y 9.5 and the elbow to end at z 7.5 (Blockbench), where the next
  part starts.
- Fuel Cell: the four `vent_gland_rail` cubes start at y 14, inside `vent_recess` (which ends at y 14.25). We made them
  start at y 14.25.
- Fuel Cell fan: two pairs of crossing `fan_blade` cubes lie in exactly the same height, so their overlap flickered as
  the fan turned. We lowered two of the blades (the ones pointing to −z and −x) by 0.05 px. Please give alternate blades
  slightly different heights, or let the blades meet at the hub without overlapping.

## 4. Battery: which way should the gauge fill? (question)
Seen from the front, `charge_1` lights the segment on the right (Blockbench x −3.5), and the segments fill from right to
left, towards the status lamp on the left. Most gauges fill from left to right. If you meant left to right, swap the
lit and dark segments in `charge_1` to `charge_3` (the first segment to light should be the one next to the status
lamp, x 1.45). If right to left was your intention, no change is needed.

## 5. Battery: the pulse's direction (for your information; no change needed)
Your `flow_pulse` animation moves the pulse +4.5 along x. In the game, Blockbench's animation x is mirrored, so taken
literally that would move it off the strap. We run the pulse along the strap from one terminal to the other instead
(4.5 px, 0.9 times a second, as you timed it): one way while charging, the other way while discharging.
