# Stage 2 content contract

Exact identifiers (namespace `starhaven`) shared by code, art and audio. Shapes are in model pixels (0–16) for the
`facing=north` variant; other facings rotate around Y (`y: 90/180/270` for east/south/west, like the Stage 1 machines).
"Front" faces north in the model. Every model must stay inside its listed bounds (the Java collision shape uses them).

## Blocks
| id | states | shape / model | notes |
|---|---|---|---|
| docking_port | facing, lit | full cube, orientable (front/side/top), `_on` front lit | station/base docking clamp console; lit = a spacecraft is docked |
| fuel_storage_tank | level 0–4 | full cube; side shows a vertical gauge window filled 0–4 quarters; top with a filler cap | holds 4,000 fuel |
| shipyard_console | facing, lit | full cube orientable, `_on` | spacecraft construction + upgrades + major repairs |
| research_station | facing, lit | full cube orientable, `_on` | lab bench / sample analyser |
| orbital_crystallizer | facing, lit | full cube orientable, `_on` | microgravity furnace (works only in orbit) |
| telescope | facing | elements within (1,0,1)-(15,16,15): tripod/base + tube pointing up-north | observatory |
| advanced_solar_panel | none | same shape as `solar_panel` (0,0,0)-(16,6,16), distinct top (finer dark-blue/violet cells, gold busbars) | 2× output |
| hydroponic_tray | moisture 0–7 (ignore in model) | (0,0,0)-(16,15,16): white tray rim, dark substrate top with small water channels | crops grow on it |
| bunk | facing | (0,0,0)-(16,9,16): white frame, navy mattress, pillow at the south end | sets your respawn point |
| locker | facing | full cube: tall white cabinet, front door with vents and a small teal status light | 27-slot storage |
| chair | facing | within (2,0,2)-(14,16,14): seat at 8 px, backrest on the south side | sit on it |
| table | none | full width, top at y 13–16, central pedestal | decorative |
| wall_lamp | facing | (4,4,12)-(12,12,16) for facing=north (lamp on the wall to the south, shining north); emissive warm lens | light 14 |
| status_display | facing | (1,2,14)-(15,14,16) for facing=north (wall panel), screen with emissive cyan readouts | shows habitat/power status |
| anorthosite | none | full cube: pale, almost white lunar highland rock with faint plagioclase glints (ordered pattern, no noise) | crater rims |
| salvage_debris | none | full cube: twisted white hull panels, exposed graphite frame, a snapped cable | drops salvaged components |
| data_terminal | facing, looted | within (0,0,0)-(16,14,16): abandoned console; looted=false screen glows dim amber, looted=true dark | gives a data item once |
| weathered_hull | none | full cube: Stage 1 hull panel but dusty/scorched, grey-beige regolith dust at the bottom | abandoned sites |
| deck_plating | none | full cube: station deck — graphite grating with white edge trim and yellow-black hazard corners | foundation/landing deck |
| vessel_hull | none | full cube: interior wall of the Wayfarer — warm white padded panels with navy trim | unbreakable |
| vessel_floor | none | full cube: dark blue-grey deck with light grooves | unbreakable |
| vessel_window | none | glass (translucent render layer, like habitat_glass) with thick white frame | unbreakable |
| vessel_light | none | full cube, emissive warm ceiling light panel | light 15, unbreakable |
| helm_console | facing | within (0,0,0)-(16,14,16): slanted console with emissive navigation screen | navigation |
| engineering_console | facing | full cube orientable machine with gauges | vessel status, upgrades, charging |
| vessel_hatch | facing | full cube: round hatch with wheel, hazard frame | exit the vessel |

All machine `_on` fronts use an emissive look (bright pixels) like Stage 1. Item models for blocks use the block model
(`parent: starhaven:block/<id>`).

Blocks with no item (placed by code or world generation only): data_terminal, salvage_debris (drops salvaged
components), deck_plating (habitat module part), vessel_hull, vessel_floor, vessel_window, vessel_light, helm_console,
engineering_console, vessel_hatch. weathered_hull drops itself (decorative block item).

## Items (flat 16×16 icons)
station_kit · photonic_crystal · salvaged_components · probe_data_core · rover_drive_unit · outpost_research_log ·
upgrade_fuel_pod · upgrade_efficient_engine · upgrade_cargo_pod · upgrade_heat_shield · upgrade_battery_pack ·
repair_kit · suit_oxygen_reserve · suit_thermal_lining · suit_radiation_shielding (retired: no recipe, salvages on use — DECISIONS 111) · suit_maneuvering_unit ·
suit_helmet_lamp. (Ships are built at the Shipyard Console onto a docking port: no ship kit items.)

## Entities (ship pipeline: `tools/art/generate_ship_textures.py` → `ShipGeometry.kestrel()` / `ShipGeometry.wayfarer()`)
- **kestrel** — exploration shuttle. Hitbox 3.5 wide × 3 tall. Distinct silhouette from the Skylark: longer, lower,
  swept delta wings with wingtip lights, twin engines, a raised two-seat canopy, cargo pod under the belly, dorsal
  antenna. Registration "KS-02". Same livery family (white enamel, teal cheat line, orange pinstripe).
- **wayfarer** — deep-space exploration vessel (Cyclops-like). Hitbox 7 wide × 5 tall, model about 7 × 5 × 15 blocks.
  Long rounded hull, big panoramic bridge windows at the nose, a row of lit cabin windows along the sides, a docking
  airlock hatch on the port side (x+), engineering section with three large engines at the stern, radiator fins,
  landing struts, floodlights. Registration "WF-03".

## Environment textures
- `textures/environment/earth_orbit_view.png` (512×512): Earth seen from low orbit, filling the lower sky — oceans,
  cloud bands, continents in original shapes, atmosphere limb glow.
- `textures/environment/moon_orbit_view.png` (512×512): the Moon from low lunar orbit — craters, maria.
- `textures/gui/nav_earth.png`, `nav_moon.png`, `nav_station.png`, `nav_dock.png` (32×32 icons for the navigation map).

## Sounds (`assets/starhaven/sounds.json`, events `starhaven:<name>`)
Effects: airlock_cycle, airlock_door, machine_hum, launch_ignition, engine_roar, touchdown, docking_clamp,
oxygen_low, oxygen_critical, scanner_scan, scanner_complete, build_module, dismantle_module, refuel, charging,
research_complete, discovery, hatch, transit_whoosh.
Music (streamed): music.moon, music.orbit, music.vessel, music.transit (each event may hold 1–2 tracks).
