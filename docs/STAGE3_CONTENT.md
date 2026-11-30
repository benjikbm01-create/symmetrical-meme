# Stage 3 content contract

Status: ✅ everything below is implemented and registered except where marked 🛠.

Exact identifiers (namespace `starhaven`) shared by code, art and audio. Same conventions as `STAGE2_CONTENT.md`:
shapes are in model pixels (0–16) for the `facing=north` variant, other facings rotate around Y (`y: 90/180/270` for
east/south/west); "front" faces north in the model. Machine `_on` fronts are emissive (bright pixels). Item models for
blocks use the block model (`parent: starhaven:block/<id>`).

## Mars terrain blocks (all full cubes, mined with a pickaxe unless noted)
Mars must read as a planet of its own, not recoloured sand: warm butterscotch/rust/ochre dust, darker basalt, cold
grey-blue ice, banded sediment. Ordered pixel patterns only (no noise), consistent light from the top-left.

| id | look | drops |
|---|---|---|
| mars_regolith | rust-red soil with small darker pebbles and a fine lighter dust rim on the top face; top/side/bottom textures (top dustier) | itself (shovel) |
| mars_dust | very fine pale ochre-pink dust drifts (falls like sand); soft ripple marks on top | itself (shovel) |
| mars_rock | the bedrock of Mars: dusky red-brown stone with angular cracks | itself |
| layered_sediment | canyon walls: horizontal bands (cream, ochre, rust, maroon) of different thickness on the sides, plain ochre top | itself |
| mars_basalt | dark grey-brown volcanic basalt, columnar hints on the sides | itself |
| volcanic_cinder | black-red porous cinder (volcanic regions), tiny orange glints | itself (shovel) |
| polar_ice | white-blue polar cap ice with dusty layers (water ice + dust) | 2× ice crystal |
| subsurface_ice | buried ice deposit: rust rock with clear pale-blue ice lenses | 2× ice crystal |
| hematite_ore | mars_rock with dark steel-grey/purple hematite nodules ("blueberries") | raw_hematite (+25% hematite_concretion) |
| ferric_clay | smooth brick-red clay with faint lighter layering | itself (shovel); smelts to ceramic_composite |

`ice_crystal`: the Stage 1 item `lunar_ice_crystal` keeps its id and is renamed "Ice Crystal" (Moon and Mars ice).

## Machines, infrastructure and furniture
| id | states | shape / model | notes |
|---|---|---|---|
| water_extractor | facing, lit | full cube orientable: white housing, drill column down the middle of the front, blue water gauge; `_on` front lit | pulls water from ice nearby/below |
| atmospheric_processor | facing, lit | full cube orientable: white housing, intake grille on top, two small tanks on the front (blue water, orange fuel); `_on` lit | Mars only: water + CO₂ + power → fuel |
| fuel_cell_generator | facing, lit | full cube orientable: graphite casing, orange fuel port, white heat-sink fins; `_on` glow | burns fuel canisters for backup power |
| battery_bank | none | full cube: tall white cabinet with three stacked cell modules and a green/amber charge bar | 120,000 E |
| vehicle_charging_pad | lit | (0,0,0)-(16,2,16): graphite pad with yellow-black edge, a teal plug socket marker in the middle; `_on` socket glows | charges a parked rover/exosuit |
| garage_console | facing, lit | wall panel (1,2,14)-(15,14,16) like status_display, with a rover icon on the screen; `_on` emissive | vehicle status, charging, upgrades, packing |
| survey_beacon | none | (5,0,5)-(11,14,11): slim post on a tripod base, a lamp head on top (lamp part uses `tintindex: 0` so code can colour it) | named, coloured waypoint |
| lab_bench | facing | full width bench top at 13–16 px, drawer cabinet on the left, microscope + sample tubes on top | furniture |
| equipment_rack | facing | full cube: open shelf rack (white frame) with tool silhouettes and a helmet | 18-slot storage |
| shelter_wall | none | translucent cube (like habitat_glass): taut pale-orange membrane with white seams | emergency shelter only, no item |
| shelter_core | none | (3,0,3)-(13,12,13): compact white unit with an oxygen gauge and a warm lamp on top (emissive) | emergency shelter only, no item |

Blocks without items: shelter_wall, shelter_core.

## Items
| id | name | look |
|---|---|---|
| raw_hematite | Raw Hematite | dark steel-grey lumps with a red-brown streak |
| ceramic_composite | Ceramic Composite | a cream/terracotta ceramic tile with a woven edge |
| hematite_concretion | Hematite Concretion | a small cluster of round dark-grey "blueberries" on rust rock |
| sample_canister | Sample Canister | small clear canister with white caps, empty |
| atmospheric_sample | Atmospheric Sample | same canister filled with hazy orange gas, label stripe |
| survey_records | Survey Records | a data slate with an orange geology chart |
| vehicle_bay_schematics | Vehicle Bay Schematics | a rolled blueprint (blue) with a rover silhouette |
| exosuit_actuator_data | Exosuit Actuator Data | a data core with a robotic-joint icon |
| water_canister | Water Canister | white canister with a blue band and water drop |
| pathfinder_rover_kit | Pathfinder Rover Kit | crate with a rover icon |
| strider_exosuit_kit | Strider Exosuit Kit | crate with an exosuit icon |
| packed_rover | Packed Pathfinder Rover | strapped transport crate, rover stencil, orange straps |
| packed_exosuit | Packed Strider Exosuit | strapped transport crate, exosuit stencil, teal straps |
| rover_battery_cell | Rover Battery Cell | rover upgrade: chunky cell, green bar |
| rover_cargo_rack | Cargo Rack | rover upgrade: roof rack with crate |
| torque_motors | Torque Motors | rover upgrade: hub motor with gear |
| rover_floodlights | Floodlights | rover upgrade: light bar |
| scanner_mast | Scanner Mast | rover upgrade: antenna mast with dish |
| drill_arm | Drill Arm | exosuit upgrade: drill bit arm |
| jump_jets | Jump Jets | exosuit upgrade: twin thruster pack |
| storage_pods | Storage Pods | exosuit upgrade: twin pods |
| thermal_plating | Thermal Plating | exosuit upgrade: ceramic armour plate |
| exosuit_battery | Exosuit Battery | exosuit upgrade: cell with teal bar |
| resource_detector | Resource Detector | handheld with a round screen and a probe |
| advanced_resource_detector | Advanced Resource Detector | same, larger screen, gold trim |
| emergency_shelter_pack | Emergency Shelter Pack | orange backpack-sized pack with a white valve |
| jetpack | Jetpack (suit module) | suit module card style like Stage 2 suit modules, twin nozzles |
| portable_power_cell | Portable Power Cell | handheld battery with a cable and plug |

Upgrade items follow the Stage 2 upgrade icon style (rounded card with a coloured corner: rover = orange, exosuit =
teal).

## Entities
| id | name | size (w × h) | model source |
|---|---|---|---|
| rover | Pathfinder Rover | 2.6 × 2.2 | `tools/art/generate_vehicle_models.py` → `VehicleGeometry.rover()` |
| exosuit | Strider Exosuit | 1.6 × 3.0 | `VehicleGeometry.exosuit()` |

Both are vehicles you sit inside and therefore follow the cockpit standard of `CockpitVehicle` (checked by
`check_cockpit` in `tools/art/generate_ship_textures.py`). Seats are generated into `VehicleSeats.java`.

Model groups (top-level parts the renderer animates):
- rover: `body`, `glass`, `wheel_fl`, `wheel_fr`, `wheel_rl`, `wheel_rr` (each a frame pivoted at its axle, rotated
  around X for rolling; the front two inside `steer_fl`/`steer_fr` frames rotated around Y for steering), `lights`
  (headlight lenses, emissive pass).
- exosuit: `torso` (cockpit pod with `glass` child group), `leg_l`, `leg_r` (hip frame → `knee_*` → `foot_*`, rotated
  around X for the walk cycle), `arm_l` (claw), `arm_r` (drill; a `drill_bit` child spun around its axis), `lights`.

## Mars sky and orbit art (`textures/environment/`)
| file | content |
|---|---|
| mars_orbit_view.png | Mars seen from low orbit (like `earth_orbit_view.png`): rust disc limb with Valles canyon scar, dark Syrtis, white polar cap, thin hazy atmosphere rim |
| phobos.png, deimos.png | the two small irregular moons (Phobos lumpy with a big crater, Deimos smaller and smoother), 32×32 and 16×16 |
| mars_sun.png | the Sun from Mars: smaller and paler than from Earth |
| earth_from_mars.png | a tiny blue-white star with a faint glow, 8×8 |
| ../gui/nav_mars.png | navigation map icon for Mars (like the Earth/Moon icons) |

## Habitat module (🛠 dropped, not registered)
`vehicle_bay` (Vehicle Bay) was planned as an open-fronted garage module. It was dropped (DECISIONS 31): a garage is a
`garage_console` plus `vehicle_charging_pad`s placed anywhere, indoors or out.

## Sounds (event ids; `sounds/` files, ogg/vorbis)
Effects: `rover.motor` (seamless ~2 s loop, electric whine with gravel crunch), `rover.start`, `rover.charge` (soft
electrical hum loop), `exosuit.step` (heavy servo footstep), `exosuit.servo`, `exosuit.jets` (short thruster burst),
`exosuit.drill` (loop), `storm.wind` (seamless ~8 s howling dust loop), `storm.warning` (two-tone alert chime),
`detector.ping` (short sonar ping), `shelter.deploy` (inflation hiss), `machine.extractor` (low pump hum),
`beacon.place`.
Music (continuous, original, ~2.5–4 min each): `music.mars` (vast, warm, lonely surface exploration),
`music.mars_storm` (tense, low drones, wind-like pads), `music.mars_habitat` (calm, warm, homely).
