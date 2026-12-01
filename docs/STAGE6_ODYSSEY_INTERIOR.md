# The Odyssey — interior, decor and exterior (Stage 6, workstream O-art)

✅ = built and tested. Workstream O-art's design, merged with O-sys's systems (see "After the merge" at the end).
Everything below is generated from one design (`tools/art/generate_odyssey.py`); the numbers are what is built.

## Dimensions and coordinates ✅
| | |
|---|---|
| Bounding box | **63 across (x) × 19 high (y) × 120 along (z)** blocks (`OdysseyLayout.W/H/L`) |
| Cell | one cell of `starhaven:vessel_interiors`: origin `(cell × 128, 64, 0)` (`VesselRecord.cellOrigin()`) |
| Axes | x across (0 = the starboard wall), z along (0 = the bow), y up from the lower deck floor |
| Lower deck | floor blocks at y 0, rooms y 1–6 (6 high) |
| Upper deck | floor (the protected deck between the decks) at y 7, rooms y 8–13 (6 high), roof y 14 |
| Taller spaces | bridge to y 16 (8 high), observation dome to y 18 (stepped glass vault), hangar and engineering open through both decks (13 high) |
| Hull outline | a stepped bow in four terraces (19 → 31 → 43 → 55 blocks wide over z 0–23), straight midship 63 wide, engine section 57 wide (z 112–119) |
| Build | 120 z-slices, one per server tick (about 6 s), ~1,200 blocks each; 151 distinct block states |

## Rooms ✅ (28 `ROOMS` entries, 26 room ids; hangar and engineering are listed once per deck)
Upper deck — command and living (forward/up):
| Room id | Bounds (x, z) | What it is |
|---|---|---|
| `bridge` | 11–51, 1–16 | Stepped panoramic forward windows to the roof, skylights; flight pit with the **HELM** anchor (31, 8, 4) and pilot seat, navigation/status console positions either side, a one-step command dais with the **Captain's Chair**, two rows of passenger stations (14 seats with consoles), status displays, deck map |
| `navigation` | 5–21, 18–28 | Round dais with a lit guide ring and four seats round the **NAV_TABLE** anchor (13, 8, 23); chart consoles along the walls, star-chart status displays, ceiling light ring, hull windows |
| `forward_hall` | 23–39, 18–28 | Vertical hub: railed stairwell down to the central hall, lift, sofas, deck map, signs |
| `comms` | 41–57, 18–28 | Two rows of operator stations, antenna conduit rack, signal display wall, **COMMS** anchor (49, 8, 23) |
| `lab` | 1–27, 30–44 | Glass-walled clean room (research stations, lab benches, sample tanks, lockers), two long island benches with seats, two more research stations, **LAB** anchor (18, 8, 37); glass wall onto the corridor |
| `corridor_upper` | 29–33, 30–44 | Main corridor with the cyan guide line, glass walls into lab and medical |
| `medical` | 35–61, 30–44 | Bright clinical tiles; glass-walled ward of five beds with partitions, consoles and lamps; treatment area with nurses' station and an examination bed under a light ring; refill stations, supply lockers, a waiting corner; **MEDICAL** anchor (44, 8, 37); the upper deck's power and oxygen taps |
| `observation` | 1–61, 46–57 | The heart of the ship: full-height panoramas on both hulls, a stepped glass dome to y 18, a glass wall looking down into the hangar, sofa groups facing the windows, telescopes, planters |
| `quarters_starboard` / `quarters_port` | 1–8 / 54–61, 59–88 | Six berths each (12 total), see Berths |
| `gallery_starboard` / `gallery_port` | 10–13 / 49–52, 59–90 | Corridors along the hangar with windows down into it; the berth doors; lifts at their aft ends |
| `galley` | 1–61, 92–101 | Common room: kitchen along the port forward wall (counters, a smoker, cold lockers, an island with stools), six dining tables under warm lights, planters, a window bar, a carpeted lounge corner; glass wall onto engineering |

Lower deck — industry (aft/down):
| Room id | Bounds (x, z) | What it is |
|---|---|---|
| `embarkation` | 11–51, 1–16 | **BOARDING** (31, 1, 10) on a lit ring; two airlock vestibules with `vessel_hatch` hatches (10, 1, 14) and (52, 1, 14); suit racks, lockers, refill stations, benches, deck map |
| `cargo` | 5–21, 18–28 | Two aisles of lockers stacked two high, barrels and chests, labelled ends |
| `central_hall` | 23–39, 18–28 | Stairs up (x 23–25, z 19–25) and the forward lift |
| `workshop` | 41–57, 18–28 | Two Fabricators on a long bench, lab benches, parts lockers, a work table, battery banks |
| `hydroponics` | 1–27, 30–44 | Six rows of hydroponic trays with ripe wheat, carrots, potatoes and beetroot under grow lights, reservoirs, potting bench |
| `corridor_lower` | 29–33, 30–44 | Main corridor, glass walls into hydroponics and life support |
| `life_support` | 35–61, 30–44 | Four oxygen generators, an oxygen distributor, oxygen storage tanks and large tanks, a reservoir array of water tanks with conduits, pressure displays; **LIFE_SUPPORT** anchor (48, 1, 37); a power and an oxygen tap |
| `vehicle_bay` | 15–47, 46–57 | Three vehicle pads (rover, exosuit, submersible): charging pads on hazard aprons (`VEHICLE_PADS`), Garage Console, suit racks, refill stations; opens into the hangar |
| `fuel` | 1–13, 46–90 | Rows of Fuel Storage Tanks (the inboard rows are within reach of Bay 1's port), guide line, displays |
| `hangar_prep` | 49–61, 46–90 | Hangar stores: suit racks, lockers, refill stations, battery banks, a mess table; a power and an oxygen tap |
| `hangar` | 15–47, 59–90 | Two decks high under the **hangar field**; three bays (below); cargo access aft; deck map |
| `reactor` | 1–61, 92–101 | Glass reactor drum with a lit core on a hazard ring, battery banks, conduits, consoles; **REACTOR** anchor (31, 1, 92); a power tap; the aft lift |
| `engineering` | 4–58, 103–118 | Two decks high: the main drive (a white nacelle with glass inspection rings round a cyan core) and two smaller drives, manifolds facing a catwalk at the upper deck level (forward and both sides, railed), stairs from the floor, consoles and **ENGINEERING** anchor (31, 8, 104), conduits |

## Vertical access and routes ✅
- **Lifts** (`OdysseyLayout.LIFTS`, Elevator Pads standing on the deck at y 1 and y 8; jump to go up, sneak to go down):
  forward hall/central hall (36, 22), starboard gallery/fuel store (11, 90), port gallery/hangar stores (51, 90),
  galley/reactor (46, 94). The protected deck stays under every pad, so taking one up never opens a hole.
- **Stairs**: the forward stair (central hall → forward hall) and two engineering stairs (floor → side catwalks).
- **Loops**: upper deck — forward hall → corridor → observation → either gallery → galley → the other gallery;
  lower deck — corridor → vehicle bay → hangar → fuel store / hangar stores → reactor → engineering.
- **Signs**: room pictograms beside every door and at junctions, arrow signs, eight deck-map terminals (`DECK_MAPS`).

## Hangar bays ✅
| Bay | Port (anchor, facing) | Takes | Pad centre (widest class) |
|---|---|---|---|
| 1 | (15, 1, 70) east | width ≤ 7 (Condor) | (20, 1, 70) |
| 2 | (47, 1, 65) west | width ≤ 4 (Skylark, Kestrel) | (44, 1, 65) |
| 3 | (47, 1, 81) west | width ≤ 4 | (44, 1, 81) |

Ports are left as air for FITOUT (O-sys places the `docking_port`). Pads are protected deck (`pad`, hazard edges)
with landing lights standing at the corners (outside every footprint). Over the whole well (x 15–47, z 59–90) the roof
is `odyssey_hangar_field`; nothing is above it, so the ordinary ascent and descent are clear (the GameTest checks the
widest class's footprint, from the pad to 64 blocks up, with `Docks.park/footprint`). Four fuel tanks stand next to the
small bays' ports and the fuel store is behind Bay 1's wall (all within `Docks.TANK_RANGE`).

## Berths ✅ (12)
Six per side along the galleries, each 8 × 4 inside: bunk (anchor, `bunk` placed), locker (anchor, `locker` placed),
plaque anchor on the berth side of the door frame (left as **air** for FITOUT), a desk and chair under a 3 × 3
window, a reading lamp, a shelf with a light strip, a sofa seat, a plant, carpet and its own ceiling light; the rest
of the floor is left for the owner to decorate. A room sign marks each door on the gallery side.

## Power and air ✅
The protected deck (`odyssey_deck`) and `odyssey_conduit` are in `power_conductors` and `oxygen_conductors`: any
machine standing on a deck joins that deck's grid, as on habitat floors. Each deck is its own grid (lower 6,731
conductor blocks, upper 4,764; both under `PowerGrids.MAX_BLOCKS` = 12,000) with its own taps: `POWER_TAPS` (3 lower,
1 upper) and `OXYGEN_TAPS` (2 lower, 1 upper) are air anchors for O-sys. The GameTest puts a battery on every power tap
and checks that every powered machine the builder placed is on one of those grids.

## Build and FITOUT ✅
`OdysseyInterior.ensure(level, record)` queues the build (idempotent; does nothing once `interiorBuilt`), one slice per
server tick loading only that slice's chunks; when the last slice is placed it calls `OdysseyInterior.FITOUT` once and
sets `interiorBuilt`. A build cut short by a server stop starts again from the bow on the next `ensure` (it places the
same blocks; nothing is rebuilt once built, so player changes are never touched). `building(v)` / `progress(v)` report
progress; `buildAt(level, origin)` builds synchronously (tests, screenshots). Anchors that O-sys fills are air:
HELM, NAV_TABLE, COMMS, ENGINEERING, LIFE_SUPPORT, REACTOR, LAB, MEDICAL, POWER_TAPS, OXYGEN_TAPS, bay ports, berth
plaques. The builder itself places: AIRLOCKS (`vessel_hatch`, two high), DECK_MAPS (`deck_map_terminal`),
STATUS_DISPLAYS (`status_display`), VEHICLE_PADS (`vehicle_charging_pad`), berth bunks and lockers.

## Decor blocks ✅ (`odyssey.OdysseyDecor`)
Protected (unbreakable, no drops, not made in the Fabricator): `odyssey_hull` (styles panel, trim, rib, dark, vent,
ceiling, window_frame, light), `odyssey_deck` (plating, tile, carpet, grate, hazard, guide, pad, light, light_tile,
light_carpet — the light styles light the room below while their top matches the room above),
`odyssey_viewport` (frameless window glass), `odyssey_hangar_field` (translucent membrane; craft and everything that
is not a person on foot pass, a person on foot or jetpack meets a solid surface).
Fabricator, category Habitat, no research: `odyssey_wall_panel`, `odyssey_wall_panel_dark`, `odyssey_wainscot`,
`odyssey_floor_tile`, `odyssey_floor_grate`, `odyssey_carpet`, `odyssey_vent`, `odyssey_frame`,
`odyssey_ceiling_light`, `odyssey_light_strip`, `odyssey_tank`, `odyssey_beam`, `odyssey_conduit` (carries power
and oxygen), `odyssey_counter`, `odyssey_console`, `odyssey_sofa` (sit), `odyssey_captain_chair` (sit),
`odyssey_railing` (1.5-high collision), `odyssey_sign` (18 room pictograms; right-click reads the name, sneak +
right-click changes it), `odyssey_arrow_sign`, `deck_map_terminal` (opens the deck map on the client; static data, no
network). Partitions inside the ship are ordinary decor blocks, so crews can rebuild them.

## Deck map ✅
`client.odyssey.DeckMapScreen`: one deck at a time (bow up) from the generated plan textures
(`textures/gui/odyssey_deck_0/1.png`), the room list highlights a room, hovering names it and shows what it holds, a
blinking "you are here" marker when aboard. Opened through the `OdysseyDecor.openDeckMap` hook set by the client.

## Exterior ✅
`tools/art/generate_odyssey_exterior.py` → `client/odyssey/OdysseyGeometry.java` (216 boxes, 961 visible faces, in
quarter-block units) and `textures/entity/odyssey{,_lights,_strobe,_thrust}.png` (2048 × 1024). The ship is about
135 blocks long including the drives and 106 across the radiators: stepped bow with the bridge's forward windows and
skylights, dorsal spine with a comms dish and masts, the stepped observation dome, the hangar opening with its blue
field and hazard coamings, crew-gallery sponsons with lit windows, docking ports in airlock frames, radiator wings,
frame rings, ventral sensor module, engineering superstructure, three drive nacelles with bells, navigation lights
(red port, green starboard, white strobes), the navy-and-teal livery and the ODYSSEY name.
`client.odyssey.OdysseyRenderer(EntityRendererProvider.Context)` renders it for any entity: baked once, four passes
(albedo, lights, strobe, thrust), drives bright when `OdysseyRenderer.STATE` returns non-zero, drawn up to 1,024
blocks with a large frustum box. The `starhaven:odyssey` shell entity (O-sys) is drawn with it; its client tracking
range is 64 chunks (capped by the server's view distance), its synced state lights the drives in flight.

## Regenerate
```bash
python3 tools/art/generate_odyssey_decor.py        # decor textures/models/blockstates + docs/art/contact_sheet_odyssey.png
python3 tools/art/generate_odyssey.py              # interior.gz, OdysseyLayout.java, deck plans, deck-map textures (+ design checks)
python3 tools/art/generate_odyssey_exterior.py     # OdysseyGeometry.java, entity textures, docs/art/odyssey_exterior_preview.png
python3 tools/data/generate_odyssey_decor_data.py  # lang (merged into en_us.json), loot tables, tags
```
Deck plans: `docs/art/odyssey_deck_lower.png`, `docs/art/odyssey_deck_upper.png`. Screenshots:
`docs/screenshots/stage6_odyssey/` (`odyssey-shots` marker in `build/clientrun`, `runClientshots`).

## Tests ✅
`OdysseyGameTests` (2 tests, in `runGametest`): the built world matches the design block for block, every anchor is
air or its block, every room is reachable on foot from BOARDING (lifts as links), each bay fits its widest class with
64 blocks clear above under the field, 12 berths, every powered machine on a power tap's grid; the ticked build takes
one slice per tick, calls FITOUT once, sets `interiorBuilt` and never rebuilds over a player's change. The generator
runs the same reachability/bay/berth/anchor checks on the design and refuses to write on failure.

### Results (2026-12-01, this branch)
- `./gradlew build --max-workers=2`: successful. `python3 tools/check/check_lang.py`: 0 missing keys.
- `./gradlew runGametest`: run A 98/99 (the one failure was `creaturegametests.frostglintfleesaswimmer`, an existing
  creature-behaviour test this branch does not touch); run B, same code: **all 99 required tests passed**, including
  both Odyssey tests. Logged by the test: 28 room entries, 12 berths, 3 bays, 10,053 standing cells reachable from
  BOARDING, 113 powered machines all on the 4 power taps' grids; the ticked build placed 120 slices over 120 ticks and
  called FITOUT once.
- Real client (Xvfb, dev client, `runClientshots` with the `odyssey-shots` marker, the self-test world copied into
  `build/clientrun`): interior built with `buildAt` in cell 7 of `starhaven:vessel_interiors` (238 ms in one tick),
  37 screenshots of every room, both decks, corridors, hangar, engineering, the deck map and the exterior
  (`docs/screenshots/stage6_odyssey/`). The exterior shots use a vanilla item display whose renderer is replaced in the
  screenshot run only (the Odyssey entity belongs to O-sys). Windows in the interiors dimension show its default sky
  (no Odyssey record exists in this branch).
- Not tested here: O-sys's FITOUT blocks, the real `starhaven:odyssey` entity and its tracking range, a dedicated
  server run of the ticked build with a real vessel record, multiplayer (none of it exists in this branch).

## After the merge (O-art + O-sys) ✅
- `OdysseyFitout` fills exactly the functional anchors (HELM, NAV_TABLE, COMMS, ENGINEERING, LIFE_SUPPORT, REACTOR,
  LAB, MEDICAL, 4 POWER_TAPS, 3 OXYGEN_TAPS, 3 bay ports, 12 berth plaques); the build's own hatches, deck maps, status
  displays, charging pads, bunks and lockers are never placed twice. Anchor facing = the block's front: the HELM faces
  the pilot's seat (south), ENGINEERING the catwalk (north) — both changed in the generator at the merge.
- Bay ports do not refill a docked craft's air from the deck network by themselves (only switched bay service moves
  ship air); a shuttle's "unload" in a bay fills the ship's tanks before the Fuel Storage Tanks beside it. The decor
  Oxygen Distributor in Life Support no longer draws 4 E/t outside a habitat (no distributor does).
- Real numbers (dedicated server, phase 8 on a fresh world, a ship commissioned through the Flagship Yard): see
  `TESTING.md` "Odyssey merge" — build time, server tick time, the expedition loop, restart persistence and the
  live-client screenshots `docs/screenshots/stage6_odyssey/live_*`.
