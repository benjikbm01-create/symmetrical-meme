# Stage 4 content contract

Status: 🛠 being implemented. Entries move to ✅ in `PROGRESS.md` as they are registered and tested.

Exact identifiers (namespace `starhaven`) shared by code, art, sky and audio. Same conventions as `STAGE2_CONTENT.md` /
`STAGE3_CONTENT.md`: shapes are in model pixels for the `facing=north` variant; machine `_on` fronts are emissive;
block items use the block model. Every place must read as its own world: ordered pixel patterns, consistent top-left
light, no noise textures, no recolours of existing blocks.

## Finite oxygen (4B) — ✅ registered
| id | kind | notes |
|---|---|---|
| oxygen_pipe | block (pipe, 6 sides) | joins oxygen blocks |
| oxygen_storage_tank / large_oxygen_storage_tank | block, `level` 0–4 | 4,000 / 16,000 O₂, keeps contents when broken (`starhaven:o2`) |
| oxygen_distributor | machine (facing, lit) | network → habitat air |
| oxygen_refill_station | machine (facing, lit) | network → suit, tanks, shelter packs |
| oxygen_candle | item | 90 O₂ emergency, one use |
| suit_life_support | suit module | advanced suit, 20 min |
| upgrade_oxygen_tanks | ship upgrade | +50 % cabin air |

O₂ unit = one second of breathing for one person. Components: `starhaven:o2` (units); `starhaven:oxygen` (old ticks,
read only for migration).

## Ship upgrades (4H)
| id | name | needed for |
|---|---|---|
| upgrade_thermal_shielding | Thermal Shielding | approaching Mercury and Venus |
| upgrade_radiation_shielding | Radiation Shielding | retired (DECISIONS 111): fits no ship, no recipe, salvages on use |
| upgrade_pressure_hull | Pressure Hull | landing on Venus |
| upgrade_deep_space_drive | Deep-Space Drive | Jupiter and Saturn; −25 % fuel between planets |

Look: the existing upgrade family (`upgrade_fuel_pod`, `upgrade_heat_shield`…): thermal = white-gold reflective tiles;
radiation = lead-grey slab with a yellow trefoil-free hazard chevron and a water jacket blue line; pressure hull =
thick riveted dark titanium ring; drive = compact ion engine with a violet-blue exhaust glow.

## Destinations
Dimensions (`starhaven:<id>`): `mercury`, `venus`, `asteroid_belt`, `jupiter_orbit`, `europa`, `saturn_orbit`, `titan`,
`enceladus`. Sky profiles `assets/starhaven/skies/<id>.json` (same names).

### Mercury — scorched, cratered, a huge Sun
| block | look |
|---|---|
| mercury_regolith | charcoal-grey fine dust with tiny brown-grey grains; top darker, sides show a lighter compacted layer |
| mercury_rock | dark grey-brown crystalline crust, sharp angular facets, a few glinting metallic flecks |
| mercury_hollows | bright pale blue-white flaky crust (Mercury's "hollows"), slightly iridescent edge pixels |
| impact_glass | black-green glassy impact melt with small rounded beads (shiny highlight pixels) |
Polar/shadowed-crater ice reuses `polar_ice`.

### Venus — volcanic, sulfurous, under an amber overcast
| block | look |
|---|---|
| venus_regolith | dark rust-brown baked soil with ochre flecks |
| venus_basalt | dark grey-black basalt with thin glowing orange cracks (cracks emissive only in the `_glow` overlay? no: plain texture, lava is vanilla) |
| sulfur_crust | bright sulfur-yellow crystalline crust with ochre shading | drops `sulfur` |
| venus_tessera | folded, ridged highland rock: tan/grey parallel ridges on the sides |

### Asteroid belt — rock, metal and ice drifting in near-zero gravity
| block | look |
|---|---|
| asteroid_rock | carbonaceous near-black rock with tiny lighter chondrules (round grains) |
| metallic_asteroid | iron-nickel: grey-silver metal with Widmanstätten-like crosshatch lines |
| iridium_ore | metallic_asteroid with bright silver-white iridium nuggets with a faint violet sheen | drops `raw_iridium` |
| asteroid_ice | dirty grey-blue ice with dark dust layers | drops 2× `lunar_ice_crystal` |

### Europa — ice shell over a dark ocean
| block | look |
|---|---|
| europa_ice | white-cream ice with faint tan streaks |
| europa_chaos_ice | reddish-brown streaked ice (the "chaos terrain" lineae), streaks run in parallel bands |
| europa_frost | very fine bright white frost/snow, soft (shovel) |
| europa_silt | ocean floor: dark grey-blue silt with pale specks |
| vent_rock | black porous rock with orange-yellow mineral crust around small holes |
| hydrothermal_vent | vent_rock chimney top with a glowing orange core (emissive centre, light 8) |
| vent_sulfide_ore | vent_rock with metallic gold/copper-coloured sulfide grains | drops `vent_minerals` |

### Saturn orbit — the rings below
| block | look |
|---|---|
| ring_ice | very clean white-blue ice chunk with crisp facet lines | drops 2× `lunar_ice_crystal` |

### Titan — amber haze, dark dunes, methane lakes
| block | look |
|---|---|
| tholin_sand | dark orange-brown organic sand, ripple marks on top (falls like sand) |
| titan_bedrock_ice | water-ice "bedrock": dark grey-blue, hard, glassy |
| titan_pebbles | rounded ice pebbles (like Huygens' landing site) on dark brown matrix |
| liquid_methane | still, dark amber-black translucent liquid surface (block, not a fluid); top texture glossy with faint ripples |

### Enceladus — blinding white ice and blue fissures
| block | look |
|---|---|
| enceladus_snow | the brightest white in the mod, soft powder with faint blue shading (shovel) |
| enceladus_ice | white-blue glassy ice, hard |
| tiger_stripe_ice | deep blue fissure ice with darker blue streaks (the "tiger stripes") |
| geyser_vent | tiger_stripe_ice with a dark round vent in the top centre, rimmed with fresh white frost |

## Items
| id | name | look |
|---|---|---|
| raw_iridium | Raw Iridium | silver-white metal lumps with a violet sheen |
| iridium_ingot | Iridium Ingot | bright silver ingot, violet-tinted highlight |
| sulfur | Sulfur | bright yellow crystal shards |
| pressure_ceramic | Pressure Ceramic | thick dark-cream ceramic disc with a black rim |
| vent_minerals | Vent Minerals | gold/copper sulfide chimney fragment |
| thermal_survey_data | Thermal Survey Data | data slate, white-hot chart (Mercury site) |
| probe_telemetry | Probe Telemetry | scorched probe data cassette, amber (Venus site) |
| mining_survey_log | Mining Survey Log | grey data slate with a pickaxe/asteroid icon (belt site) |
| magnetosphere_data | Magnetosphere Data | data core with a violet field-line icon (Jupiter orbit site) |
| ocean_samples | Ocean Samples | sealed sample tube with dark blue water and a glowing speck (Europa site) |
| ring_particle_data | Ring Particle Data | data slate with a ring arc (Saturn orbit site) |
| hydrocarbon_samples | Hydrocarbon Samples | amber sample tube (Titan site) |
| plume_crystal | Plume Crystal | delicate pale blue ice crystal cluster (Enceladus geyser site) |
| suit_pressure_layer | Suit Module: Pressure Layer | suit-module family; dark ceramic plates and a gauge |
| habitat_insulation | Habitat Insulation Panel | gold foil panel with a white frame |
| habitat_radiation_lining | Habitat Radiation Lining | grey lead-like slab with a blue water channel — retired (DECISIONS 111): no recipe, salvages on use |
| habitat_pressure_plating | Habitat Pressure Plating | thick dark ceramic plate with bolts |

## Machines
| id | states | look / role |
|---|---|---|
| asteroid_drill | facing, lit | full cube orientable: yellow-black framed housing with a drill bit down the front; `_on` drill lit — on metallic/iridium asteroids makes raw iridium and iron |
| methane_harvester | facing, lit | full cube orientable: white housing, amber sight glass, intake hose on the side; `_on` lit — next to liquid methane on Titan fills methane canisters (fuel) |

## Research (sample → unlocks)
| id | sample | unlocks |
|---|---|---|
| research_extreme_environments | thermal_survey_data | suit_pressure_layer, upgrade_pressure_hull, habitat_insulation |
| research_pressure_engineering | probe_telemetry | pressure_ceramic, habitat_pressure_plating, submarine kit |
| research_asteroid_mining | mining_survey_log | asteroid_drill |
| research_deep_space_propulsion | raw_iridium ×2 | upgrade_deep_space_drive (upgrade_radiation_shielding until it was retired) |
| research_jovian_radiation | magnetosphere_data | energy_cell_jovian (shown as "Jovian Magnetosphere"; it unlocked habitat_radiation_lining until that was retired) |
| research_oceanography | ocean_samples | submarine upgrades |
| research_ring_dynamics | ring_particle_data | upgrade_oxygen_tanks (moved), large_oxygen_storage_tank alternative recipe |
| research_hydrocarbon_chemistry | hydrocarbon_samples | methane_harvester |
| research_cryogenics | plume_crystal | suit_life_support |

## Music (one identity per place)
`music.mercury`, `music.venus`, `music.asteroid_belt`, `music.jupiter`, `music.europa`, `music.europa_ocean`,
`music.saturn`, `music.titan`, `music.enceladus`. Effects: `oxygen.refill`, `oxygen.hiss_leak`, `geyser.burst`,
`drill.asteroid`, `submarine.motor`, `submarine.sonar`, `venus.wind`, `europa.ice_creak`.
