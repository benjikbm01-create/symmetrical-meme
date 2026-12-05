# Planetary purposes — what every destination is for (Stage 7C audit)

Workstream **7C — planetary purposes** (Stage 7 §21–25, §49–52), on top of the Stage 6I audit. One row per destination,
listing only what is **implemented** (read from the code on 2026-12-05, branch from `claude/bold-maxwell-qebtye` 65755e1).
The brief speaks of "46 places"; the game has **36** (`Planets.ALL`: 31 planets, moons and orbits in five star systems, and
5 deep-space places) — every one is below. ✅ = in the game; **7C** marks what this workstream added; ⚠ marks a purpose
that is still thin. Material ids and their uses: `STAGE7_MATERIALS.md`. Rounds are the progression audit's
(`ProgressionGameTests`: the earliest "round" of crafting/travel in which a place is reachable, Earth = −1).

Sources: `world/Planets`, `obsidian/ObsidianPlanets`, `deepspace/DeepSpacePlaces`, `industry/*`, `machine/*`,
`destination/*`, `obsidian/*`, `nyx/*`, `elysian/*`, `halcyon/*`, `infra/*`, `science/Research`, `creature/*`,
`tools/data/vanilla_ores.py`, the Stage 2–6 content contracts, and the 7C additions (`planetary/*`, `geology/*`,
`tools/data/generate_stage7_geology.py`).

**What 7C added everywhere** (details per row):
- **Orbital Collector** (`orbital_collector`, blueprint after Orbital Construction): every orbit has its own catch, from
  its own environment, 40 E/t, open space above, only while loaded, one stack kept. Earth orbit debris → Salvaged
  Components (2 min) · lunar orbit solar wind → **Helium-3** (2 min) · Mars orbit Phobos/Deimos dust → Coal (1 min) ·
  Jupiter orbit Io's torus → Sulfur (1.5 min) · Saturn orbit ring particles → Lunar Ice Crystal (1 min) · Halcyon orbit
  stronger stellar wind → Helium-3 (1 min) · Elysian orbit comet ice → Lunar Ice Crystal (1 min) · Obsidian orbit Ferrus'
  debris ring → Raw Ferrite (2 min) · Nyx orbit ice frozen out of the Veil → Cryo Crystal (3 min) · Outer Belt Graveyard
  wreck debris → Salvaged Components (1 min). No ore floats in any orbit (GameTest `geologyIsWiredIntoItsBiomesAndOrbitsStayOreFree`).
- **Geology** on ten worlds (23 new landform features, only in newly generated land; counts per 100 chunks in TESTING.md).
- **Small derelict satellites** drift in the six staging orbits: salvage for whoever flies out to them (design, frequency
  and loot only in `docs/spoilers/STAGE7_SPOILERS.md`).
- **Materials with recurring uses** (Helium-3, plume crystals, sulfur concrete, gunpowder, fertiliser, red ochre).

## The Sun's system

| destination | resources (how) | environment · hazards | life · science · gate | machinery · power | permanent base / reasons to return | 7C |
|---|---|---|---|---|---|---|
| **Earth** | every vanilla resource; breathable air | home | — · — · start (round −1) | every early machine; solar 10 E/t, wind, tidal | supplies, food, the Fuel Refinery (coal/ice → fuel) | — ✅ strong |
| **Earth orbit** | none underfoot | vacuum, always sunlit (×1.4) | — · Survey Scanner · Skylark (round 4) | stations, Orbital Crystallizer (zero-g), Shipyard, Flagship Yard, Observatory, hubs | the first station; ships and the Odyssey are built here | Collector: debris → Salvaged Components ✅ |
| **Moon** | lunar regolith (O₂ via Regolith Processor), ilmenite → titanium, lunar ice, anorthosite, iron, copper | vacuum, low gravity | — · Lunar Geology, Orbital Construction, Life Support, Rover Systems · round 2 | Regolith Processor; solar ×1.5 | titanium all game; helium-3 in fusion pellets (raw ilmenite) | **lava tubes** (1 in 12 chunks, a skylight pit in 6 of 10: ilmenite and lunar ice in the walls; below y 64 the crater-shadow cold applies — Thermal Lining) and **ilmenite outcrops** (1 in 9) ✅ |
| **Lunar orbit** | none underfoot | vacuum, sunlit ×1.5 | — · Survey Scanner maps the Moon · round 4 | stations, any orbit machine, hubs | **7C**: Helium-3 from the solar wind (fusion pellets without ilmenite; Cryogenic Cores) | Collector: Helium-3 ✅; derelict satellites (worlds created from 0.7 on, see below) ✅ |
| **Mars** | hematite (iron, red dye), ferric clay → ceramic composite, ice, copper, redstone | thin cold air, dust storms (×1.5 breathing), Mars radiation ½/s | — · 5 topics, survey beacons · round 6 (Deep-Space Navigation, Heat Shield) | Atmospheric Processor (fuel), Water Extractor; solar ×0.65, wind | the inner system's refuelling base (water + CO₂ → fuel) | **hoodoos** (banded sediment pillars under basalt caprock, 1 in 5 chunks of plains/basins/canyons), **arches** (1 in 16), **hematite beds** (1 in 8), **glacier caves** under the polar cap (1 in 6 polar chunks) ✅ |
| **Mars orbit** | none underfoot | vacuum, sunlit ×0.9 | — · Survey Scanner · round 6 | stations, hubs | **7C**: a station that makes its own fuel: Collector coal → Fuel Refinery (50 fuel per coal) for the way home | Collector: Coal ✅; derelict satellites (new worlds) ✅ |
| **Mercury** | impact glass (Photovoltaic Wafers), hollows crust, gold, iron, polar ice | HEAT (×2 breathing without Thermal Lining), RADIATION | — · Extreme Environments · round 8 (Thermal Shielding) | Arc Furnace on a few panels; solar ×4.5, geothermal | cheapest big power; the Gravitational Observatory is built here | **impact-melt sheets** (glass fields, 1 in 6) and **hollows caverns** (bright volatile rock + impact glass out of the sun, 1 in 12) ✅ |
| **Venus** | sulfur, basalt, tessera, gold, redstone | HEAT, PRESSURE, CORROSION, DARK | — · Pressure Engineering · round 10 (Heat + Thermal + Pressure Hull) | Atmospheric Collector (polymer + sulfur); geothermal | sulfur and pressure ceramic for projects | **sulfur fumaroles** (lava-floored cracks crusted with sulfur, 1 in 5) and **lava tubes** with live lava pools (1 in 14: the suit's Pressure Layer and Thermal Lining matter); sulfur now also makes **Sulfur Concrete** and gunpowder ✅ |
| **Asteroid belt** | iridium (Asteroid Drill), diamond, gold, asteroid ice | near-zero gravity, little sun (×0.14) | — · Asteroid Mining, Deep-Space Propulsion · round 6 | Asteroid Drill | the only iridium | — ✅ strong (real mineable bodies, unchanged) |
| **Jupiter orbit** | none underfoot (radiation belts) | RADIATION ×4, almost no sun (×0.04) | — · Jovian Radiation · round 8 (Radiation Shielding + DSD) | Deep-Space Communication Array project | **7C**: sulfur from Io's torus without landing on Venus | Collector: Sulfur ✅ · ⚠ still thin once the Array is built |
| **Europa** | vent minerals, ice, ocean silt, lapis, copper | COLD, RADIATION; the ocean | 5 species (Frostglint, Ventshell, Lantern Bell, Ribbonjaw, Veilwhale) · Oceanography · round 8 | Vent Generator (35 E/t per vent), Cryo Condenser; Selkie submarine | submarine bases; the Bio-Genome Archive is built here | **penitente fields** (1 in 4) and **chaos rafts** (tilted stained-ice blocks, 1 in 6) on the shell; vent minerals → fertiliser ✅ |
| **Saturn orbit** | ring ice (2 ice crystals each) | vacuum, ×0.02 sun | — · Ring Dynamics; Deep-Space Relay (once per server) · round 8 | — | ring ice → fusion pellets | Collector: ice crystals without mining the ring ✅ |
| **Titan** | liquid methane, tholin sand, coal, ice | COLD, DARK, thick air | — · Hydrocarbon Chemistry · round 8 (Fuel Pod + Heat + DSD) | Methane Harvester (fuel), Atmospheric Collector, Cryo Condenser; wind ×1.5 | fuel; the Advanced Propulsion Lab is built here | **methane caves** (karst caverns with an underground methane lake, 1 in 10), **ice spires** (1 in 8), **ice arches** (1 in 18) ✅ |
| **Enceladus** | geyser vents, Enceladus ice, emerald; **7C**: plume crystals, liquid water | COLD | — · Cryogenics · round 8 | Geyser Tap (~30 E/t per vent), Cryo Condenser ×2 beside a geyser | **7C**: plume crystals (break the clusters by hand) for suit life support and Cryogenic Cores; sea pockets of liquid water under the ice (water for an Oxygen Generator without melting ice) | **sea pockets** (1 in 7: liquid water, plume crystals on the walls, a skylight shaft in 45 %), **plume frost** round every geyser vent, **penitente fields** (1 in 3), **ice arches** (1 in 12) ✅ (was ⚠ moderate) |

## Halcyon (40 ly)

| destination | resources (how) | environment · hazards | life · science · gate | machinery · power | permanent base / reasons to return | 7C |
|---|---|---|---|---|---|---|
| **Halcyon orbit** | none underfoot | vacuum, ×1.3 sun | — · Survey Scanner · round 12 (Interstellar Drive + charted route) | stations, hubs, the probe site | **7C**: Helium-3 at twice the lunar rate | Collector: Helium-3 (1 min) ✅; derelict satellites ✅ |
| **Viridia** | sunpods, threadleaf, sporewood, coal, emerald | breathable | Mossback, Spore Crawler, Parasol Glider, Glowmoth · Halcyon Survey · round 11 | solar ×0.95, wind | crops outdoors; genome samples | **parasol trees** reworked: young/mature/giant (3–16 tall), curving stems, giants fork into side caps, lobed domed caps with a partial droop, trees in groves with clearings ✅ |
| **Neridia** | abyssal nodules, methane seeps, lapis, copper | — | Reefdart, Lantern Slug, Deepwing, Seep Crab · Halcyon Survey | tidal up to 48 E/t; Methane Harvester on seeps | fuel stop; nodules in drives | — ✅ |
| **Aetheris** | aether crystals, skystone, diamond | COLD, floating islands, strong wind | Cloudbell, Shardwing · Halcyon Survey | wind ×2.2 | aether crystals (drives, Comms Array, solar panels) | — ✅ moderate |
| **Vulkar** | rhenium, basalt, gold, redstone | HEAT, lava rivers | Cinder Skink, Ash Delver · Halcyon Survey | geothermal | rhenium (drives, Radiant Heat Shield) | **basalt column fields** (1 in 4) and **lava rifts** with rhenium in the walls (1 in 8) ✅ |

## Elysian (Stage 6E)

| destination | resources (how) | environment · hazards | life · science · gate | machinery · power | permanent base / reasons to return | 7C |
|---|---|---|---|---|---|---|
| **Elysian orbit** | none underfoot | vacuum, ×1.4 sun | — · relay cache · round 12 | stations, Pathfinder relay, hubs | **7C**: comet ice → fuel (Refinery) for the 28-minute way home | Collector: Lunar Ice Crystal ✅; derelict satellites ✅ |
| **Zephyria** | aerolith, windglass, gossamer, coal, copper | layered sky world | Windray, Puffkin, Plumehorn · Zephyrian Aerology | Updraft Turbine up to 60 E/t | structural panels, windglass engines, glider | — ✅ |
| **Aurora** | vitalis, sweetglow, biolume, glowwood, emerald, lapis | breathable | Shimmerhorn, Glimmerkit, Nightwisp, Thornmaw · Aurora Biology | solar ×0.75, wind | crops outdoors; medicine | — ✅ |
| **Pelagia** | seagrape, brightkelp, coralstone, copper, gold | ocean islands | Pearlback, Sunskipper, Shore Strider · Pelagic Ecology | Wave Generator ~40 E/t | marine farming; reef tonic | — ✅ |

## Obsidian (Stage 6F)

| destination | resources (how) | environment · hazards | life · science · gate | machinery · power | permanent base / reasons to return | 7C |
|---|---|---|---|---|---|---|
| **Obsidian orbit** | none underfoot | vacuum, ×1.5 sun | — · — · round 12 | stations, hubs | **7C**: ferrite from Ferrus' debris ring without landing | Collector: Raw Ferrite ✅; derelict satellites ✅ |
| **Ferrus** | ferrite, lodes, the richest iron, copper, gold | COLD, gravity 1.35 | Ore Grazer, Ferrowing · Ferrus Metallurgy | Deep Drill on a lode | ferrite plating, structural panels | — ✅ |
| **Tempest** | fulgurite, storm cells, redstone, copper | DARK, lightning (6 dmg) | Storm Skimmer, Coil Snail · Storm Electrics | Lightning Harvester (+100,000 E a strike) | Storm Capacitors | — ✅ |
| **Infernum** | infernite, gold, diamond, redstone | HEAT, radiant heat by lava | Slag Beetle, Ember Ray · Thermal Engineering (unlocks fusion) | Fissure Tap (90 E/t per fissure) | infernite, thermal nozzles | — ✅ |

## Nyx (Stage 6G)

| destination | resources (how) | environment · hazards | life · science · gate | machinery · power | permanent base / reasons to return | 7C |
|---|---|---|---|---|---|---|
| **Nyx orbit** | none underfoot | vacuum, ×0.4 sun | — · buoy cache · round 12 | stations, hubs | **7C**: a slow trickle of cryo crystals (cryo fusion pellets) | Collector: Cryo Crystal (3 min) ✅; derelict satellites ✅ |
| **Noctis** | lumicap gel, photophores, gloomwood, coal, lapis | DARK | Lumenfly, Duskhorn, Gloomstalker, Nocturne · Noctis Ecology | wind | biolenses, lanterns | — ✅ |
| **Glacius** | cryo crystals, deep/glacial ice, iron, emerald | COLD; the deep cold below y 40 under ice | Rimeback, Icewisp · Glacial Cryogeology | Deep Cryo Plant (needs y ≤ 40 and deep/glacial ice round it); geothermal pools | cryogenic cores, cryo fusion pellets, reactor coolant | **crystal caverns** lined with deep ice and rime crystals (1 in 12, y −30..40): ready-made Deep Cryo Plant sites — and deep cold without Thermal Lining ✅ |
| **Umbra** | graviton crystals, gravity wells, diamond, redstone | DARK, tidal zones | Voidskate · Umbra Gravimetry | Gravimetric Generator (≤ 45 E/t) | graviton lattice | **graviton vaults** (sealed chambers deep in the dark stone, no skylight: find them with a detector, 1 in 16) ✅ |

## Deep space (Stage 6H; listed once surveyed)

| destination | resources (how) | environment · hazards | science · gate | machinery | permanent base / reasons to return | 7C |
|---|---|---|---|---|---|---|
| **Outer Belt Graveyard** (`derelict_field`) | salvage, flight recorders | DARK, wrecks | Derelict Salvage · round 11 | — | salvage (circuit boards, recycling) | Collector: Salvaged Components (1 min) ✅ |
| **Threshold Station** (`abandoned_station`) | station archive, salvage | RADIATION, hull breaches, arcs | Station Archives · round 12 | — | ⚠ one-time science | — |
| **Seed ark Amaranth** (`elysian_derelict`) | ark seed core, salvage | cryo pods | Ark Genetics · round 13 | — | ⚠ one-time science | — |
| **Ember Nebula** | nebular gas | glowing gas | Nebular Chemistry · round 13 | Nebula Gas Collector (only here) | nebular gas: drives, energy cells, plasma superconductors | — ✅ |
| **Erebus** | singularity dataset | RADIATION, lethal tidal zone | Singularity Physics · round 14 | Horizon Array | ⚠ one long observation | — |

## Permanent bases (§25): what a base gives that an expedition does not
A base is never required — every destination can be done as an expedition with full tanks — but each gives a lasting
advantage where it stands:

| kind | where (examples) |
|---|---|
| extraction | Moon (titanium, regolith O₂), belt (iridium drill), Ferrus (Deep Drill), Titan/Neridia (methane), Enceladus (plume crystals; geyser-boosted condenser), Mars (water) |
| local energy | Mercury solar ×4.5, Europa vents, Enceladus geysers, Tempest lightning, Infernum fissures, Umbra gravimetric, Zephyria updrafts, Pelagia waves, Neridia tides |
| processing | Arc Furnace on Mercury, Cryo Condenser on cold worlds (×2 at an Enceladus geyser), Deep Cryo Plant on Glacius, projects bound to their world |
| renewables | Viridia/Aurora crops outdoors, Pelagia marine farming, Europa vent minerals → fertiliser |
| protection | **7C**: Sulfur Concrete (blast resistance 9) from any world's regolith; caves are building sites out of the wind and storms (Tempest lightning and Europa's radiation storms already spare anyone under a roof — 6F/5 rules; 7C did not add new shelter rules) |
| staging / refuelling | **7C**: every staging orbit's Collector — Mars orbit coal and Elysian/Saturn ice for a Fuel Refinery, Helium-3 in lunar and Halcyon orbit; hubs in every orbit (6I) |

## Where to find the new land
Geology is placed only while land is generated: **chunks generated before 0.7 keep their old shape** (nothing existing is
changed, no migration). On a world you have explored, go further out than you have been (rover, exosuit or local
flight; a few hundred blocks past the explored area). Lava tubes, hollows caverns, methane caves and sea pockets show a
skylight pit in 35–60 % of cases; graviton vaults never do (find them with a resource detector or by digging).
**Lunar and Mars orbit wrecks** need worlds created with 0.7 or later: those two orbits used a flat void generator,
whose settings an existing world keeps in its `level.dat`; from 0.7 they use the staging orbits' void noise generator
(the same as Halcyon, Elysian, Obsidian and Nyx orbit), which decorates. Every other 7C feature also appears in old
worlds' new chunks (the biome API adds them to the biomes, which old worlds read from the mod).

## Findings — what is still thin (honest)
1. **Jupiter orbit**: the Comms Array project and now sulfur; still little reason to return after both.
2. **Threshold Station, the seed ark, Erebus**: one-time science; their long-term role belongs to later workstreams
   (stations 7H, ruins 7E).
3. **Neridia, Aetheris, Zephyria, Aurora, Pelagia, Ferrus, Tempest, Infernum, Noctis, Asteroid belt**: unchanged by 7C
   (each already had its own resource, power source and project use); no new geology there.
4. The collector catches existing materials: Helium-3 is the only new material (and it has three uses).
