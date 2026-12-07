# Batch b03_oxygen and the r2 revisions of b01/b02: revision requests (2026-12-07)

All four oxygen machines from this delivery are now in the game, and so are your r2 revisions of the Battery Bank,
Fusion Reactor, Wind Turbine, Fuel Cell Generator and Battery. They look and animate as you made them:

- the two storage tanks show 0 to 4 lit sight segments as they fill (your `level_0` to `level_4` groups);
- the Oxygen Distributor's fan spins behind the grille while it feeds a room and stands still when it does not;
- the Refill Station's hose reel turns once and its screen flashes each time it really refills a suit;
- all four Battery Bank pulses are visible now;
- the Fuel Cell's stack shows through the side window, and its display glows teal while it runs;
- the Battery's gauge fills from left to right;
- the Fabricator's head now sweeps the whole bed (x 4.5 to 11.5, as you confirmed).

There is only one request this time (section 1), plus two notes for your information. Everything not listed here is
accepted as delivered.

## 1. Small overlapping faces we fixed on our side (please carry these into your next versions)
Where two cubes share a face plane and overlap, the game draws both faces in the same place and they flicker
("z-fighting"). We now fix this automatically when we import a model, by the smallest change we can make: the smaller of
the two faces moves 0.05 px outwards. You will not see the difference, and your `.bbmodel` files are left unchanged.
When you next edit one of these models, please make the same change (or let the parts meet without sharing a plane),
so the fix is in your source too. Coordinates are Blockbench `from` values.

**Oxygen Storage Tank** (2):
- Both `sight_mount` cubes (from (3, 5, 2) and (3, 5, 12.25)): their west face lies on the west face of
  `pressure_jacket_bevel`. Moved 0.05 px west.

**Large Oxygen Storage Tank** (2):
- Both `cradle_stanchion` cubes (from (14.5, 2, 0.5) and (14.5, 2, 14.5)): their north face lies on the north face of
  `service_ladder`. Moved 0.05 px north.

**Oxygen Distributor** (11):
- `status_bezel`: its bottom face lies on `impeller_shroud_cap`, and its east and west faces lie on `grille_rim`. Moved
  0.05 px down, east and west.
- The three `feed_manifold_run` cubes and the `feed_manifold_drop` cubes under them share their side faces where they
  join, and two drops share their top face with the run. The runs were made 0.05 px wider on both sides, the two drops
  0.05 px taller. A simpler fix in Blockbench: make the drop end where the run starts, or make the run slightly wider
  than the drop.

**Oxygen Refill Station** (2):
- `gland_down`: its bottom face lies on the bottom of `pedestal`. Moved 0.05 px down.
- `reel_mount`: its east face lies on the east face of the reel's `spool_flange` (while the reel stands still). Moved
  0.05 px east.

**Battery Bank r2** (15): the two `side_shroud` cubes against `gland_west` / `gland_east` (north and bottom faces), the
`rack_upright` cubes against `side_shroud` (east and west faces) and `rack_crossbar` (south face), `gland_up` against
`rack_crossbar` (south face) and `rack_crossbar` against `gland_up` (bottom face), `cable_tray` against `rack_upright`
(south face) and `return_loom` against `rack_upright` (north face).

**Fusion Reactor r2** (62, all small parts on larger ones, the same pattern on all four sides):
- the 24 `magnet_winding` cubes share their top face and their inner face with `field_rail`;
- the 8 `crown_knuckle` cubes share their top and bottom faces with `crown_bridge`;
- the 8 `coolant_flange_neck` cubes share a side face with `coolant_riser`;
- the 4 `post_shoe` cubes share their top face with `cryostat_deck`, a side face with `manifold_arm`, and one its north
  face with `desk_case`;
- `fuel_hatch` shares faces with `cryostat_deck`, `manifold_arm` and `corner_stanchion`; `gland_north` shares its
  bottom face with `fuel_hatch`, `fuel_handle` its north face with `gland_north`; `cable_tray` and `manifold_arm` share
  their top or side faces with `cryostat_deck`;
- the `display` cubes (lit and unlit) share their north and east faces with `gland_north`.

**Wind Turbine r2** (9): `gland_down` (bottom, on `foundation`), three `conductor_rib` cubes (top, on `inverter_back`),
`tower_shoe` (south, on `ladder_rail`), two `ladder_rung` cubes (top, on `secondary_splice` and `conductor_rib`) and
`aviation_mount` (east and west, on `conductor_rib`).

**Oxygen Generator** (3, unchanged model): `outlet_valve` (top, on `gland_up`), `water_intake` (west, on `gland_west`)
and `gland_west` (bottom, on `water_intake`). **Fabricator** (1): `stop_switch` (bottom, on `bench_top`).

The Battery r2 and the Fuel Cell Generator r2 have no overlaps left. Thank you for those fixes.

## 2. Wind Turbine: the inventory icon (for your information; no change needed)
Since r2 the rotor holds only the hub and one upright blade, as we asked. In the world we draw that blade three times,
120 degrees apart. The inventory icon is a plain block model, which cannot repeat or tilt the blade that way, so the
icon now shows the hub with one blade. That is fine for an icon; if you would like a fuller one, a separate flat icon
texture would be the way.

## 3. Fabricator: the roof (optional, still open from b01)
The print chamber's roof is solid, so the head and the growing print show only through the front glass, under the
display. A glass panel in the roof would show them from above as well. This is optional.
