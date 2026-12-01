# Stage 5 texture spec (checkpoint 5A: planetary power and industry)

All 16×16 pixel art in the Starhaven language (see `tools/art/pixelkit.py` header and `docs/art/contact_sheet*.png`):
clean white/enamel panels, graphite mechanics, teal/orange accents, cyan displays; light from top-left; 5-step ramps;
no noise, no recolours. Paths: `src/main/resources/assets/starhaven/textures/block/<name>.png` and
`.../textures/item/<name>.png`. Machine blocks use `minecraft:block/orientable` (front, side, top) with a lit variant
`<name>_front_on` (displays/indicators lit) — exactly like `asteroid_drill_*`.

## Generators (environment-powered)
| block | look |
|---|---|
| `vent_generator` | Europa sea-floor generator: dark graphite/teal pressure housing; front: a round heat-exchanger port with a mesh, small cyan gauge; `_front_on`: the gauge and a ring around the port glow warm orange; top: intake grille with heat-shimmer orange slots; side: ribbed pressure casing with bolted bands |
| `geothermal_generator` | Venus lava-tap generator: heavy heat-resistant ceramic casing (pale tan/grey ceramic tiles) with dark iron frame; front: a turbine window and a temperature bar; `_on`: window glows orange-red, bar lit; top: exhaust vents; side: heat fins |
| `wind_turbine` | a wind turbine head: front = a 3-blade rotor (white blades, graphite hub) on a teal nacelle; `_front_on`: same with a small lit status light (the blades do not animate); side: nacelle side with a vent and a tail; top: nacelle top with a beacon light |
| `geyser_tap` | Enceladus geyser tap: white enamel cylinder-ish box with blue cryo accents; front: a pressure dial and a valve wheel; `_on`: dial needle in the green and frost-blue glow; top: a wide funnel intake (dark centre ring); side: pipe bundle and frost |

## Industry machines
| block | look |
|---|---|
| `arc_furnace` | power-hungry smelter: graphite body with copper bus bars, white enamel top frame; front: a crucible window between two electrodes; `_on`: electric violet-white arc between the electrodes and an orange melt; top: two thick copper terminals; side: heavy cable conduits and a warning stripe |
| `regolith_processor` | Moon oxygen-from-rock plant: white enamel body with grey regolith hopper; front: a hopper mouth with crushed grey regolith and a small O₂ display; `_on`: display cyan, a teal oxygen indicator; top: hopper grille; side: oxygen line (teal pipe) and a vent |
| `atmospheric_collector` | dense-atmosphere chemistry collector (Venus/Titan): tall-looking intake box, amber/brown accents (it works in hazes); front: a filter cartridge grid; `_on`: cartridge lit amber, small display; top: large circular intake fan; side: condensation tank with amber liquid level |
| `cryo_condenser` | cold-world superconductor maker: frosted white-blue casing with dark coils; front: a frosted window showing coiled wire; `_on`: window glows icy cyan; top: radiator fins with frost; side: coolant pipes with frost crystals |

## Items (materials)
| item | look |
|---|---|
| `conductive_alloy` | a stack of two bright copper-silver alloy bars with a faint violet sheen (iridium in it) |
| `photovoltaic_wafer` | a thin dark-blue square solar wafer with a fine silver grid and a cut corner |
| `advanced_polymer` | a rolled sheet of translucent amber polymer with a curl |
| `superconductor` | a coil of silver wire around a frosted blue core, tiny frost sparkles |
| `energy_cell` | a compact high-capacity cell: white enamel cylinder with a cyan charge window and copper terminals |

## Later (5B, will be sent separately)
Landing pad blocks (controller, platform, lights, approach marker, beacon), orbital survey scanner, dropship entity
model and texture, ion drive upgrade item.
