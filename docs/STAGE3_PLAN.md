# Stage 3 plan: planetary industry

Status: 🛠 **design, not implemented**, with two exceptions that already shipped ahead of WP0 (commit `f5ec2fb`):
✅ the Fabric fluid-unit fix for Ad Astra's Fuel Refinery and Cryo Freezer (`RefiningRecipeMixin`,
`CryoFreezingRecipeMixin`, `util/FluidUnits`, GameTests `refineryRateIsCorrectedOnFabric` and
`cryoFreezerRateIsCorrectedOnFabric`), and ✅ parked crewed-ship solar scaled by the planet's sunlight
(`SpacecraftEntity`, `solar_power / 16`). Everything else in this file is a build contract, not a claim. When a section
ships, move it to the regular docs with ✅ and record test results honestly in `docs/TESTING.md`.

Inputs: the six Stage 3 audits (planets, machines, materials, infrastructure, our code, design space), the adversarial
critique of the first draft, and the integrator's binding answers to it (§14). Every Ad Astra, Common Storage Lib (CSL)
and Resourceful Lib name in §12.1 was re-checked with `javap` against the remapped jars
(`.gradle/loom-cache/remapped_mods/remapped/maven/modrinth/ad-astra-8f637a66/R1Zh2VaO/…`, `common-storage-lib-8f637a66`,
`resourceful-lib-8f637a66`, CSL 0.0.10 resources/data/lookup jars) and the Ad Astra source.

Units used everywhere: **E** = Ad Astra energy (a `long`, equal to one Team Reborn energy unit; no new unit).
**mB** = millibucket; on Fabric 1 mB = 81 droplets (`FluidAmounts.toPlatformAmount(1)`). **t** = game tick (20 t = 1 s).
"Planet-wide" values come from `PlanetApi`/`GravityApi.getGravity(level)`/`TemperatureApi.getTemperature(level)`;
"local" values from the `(level, pos)` overloads, which an Oxygen Distributor or Gravity Normalizer can change.

---

## 0. Decisions in one page

1. **Machines extend Ad Astra's machine framework.** Energy machines: `SBMachineBlockEntity extends
   EnergyContainerMachineBlockEntity`; the Industrial Fluid Tank (no energy) extends `ContainerMachineBlockEntity`
   directly. Blocks extend `MachineBlock` and override `entity(BlockState)`. We get the four redstone modes, per-face
   side config, Ad Astra's side-config/redstone packets, `MachineMenu`/`BaseConfigurableContainerMenu`/`MachineScreen`,
   the battery slot and NBT persistence of `energy`/`fluids`. Menus are registered with Resourceful Lib
   `MenuContentHelper.create(XMenu::new, PositionContent.SERIALIZER)` because `MachineBlock` opens them through
   `ContentMenuProvider.openMenu`. We do **not** use `RecipeMachineBlockEntity` (it drops progress on a brownout) or Ad
   Astra's fluid push/pull helpers (inverted, and 81× too slow on Fabric). We write our own progress loop, fluid I/O,
   restricted storage views, container-slot transfers, by-product venting and status states. Saved side-config lists
   are truncated **before** `super.loadAdditional` and padded after (§12.1).
2. **One recipe record, seven recipe types.** All new processing machines read `ProcessRecipe` JSON (one codec; fluid
   amounts in **millibuckets** through CSL's `SizedFluidIngredient.NESTED_MB_CODEC` and our `FluidOutput`). Each
   machine has its own `RecipeType` + `RecipeSerializer` pair (`ProcessKind`). A recipe whose item inputs are present
   wins over one without items (deterministic selection).
3. **One upgrade system:** two upgrade slots on every processing machine, two cards (Speed, Efficiency).
4. **Ad Astra's Fabric fluid-unit bug is fixed in code, not data** ✅: name-only (`remap = false`) MixinExtras
   `@ModifyReturnValue` on `RefiningRecipe.input()`/`result()` and `CryoFreezingRecipe.result()`, idempotent (only
   amounts below 81 platform units are scaled). **No JSON overrides of Ad Astra recipes.** Any new `ad_astra:refining`
   or `ad_astra:cryo_freezing` recipe we ship writes platform amounts (mB × 81).
5. **Four new fluids** (nitrogen, carbon dioxide, methane, sulfuric acid), **six new materials**, **one consumable
   (drill head)**, **two upgrade cards**, **two structural blocks**. Hydrogen, oxygen, oil, fuel and cryo fuel are Ad
   Astra's.
6. **One new rocket fuel, methane (grade 1.2)**. `FuelGrade` becomes data-driven. Renewable fuels in this release are
   methane and cryo fuel (no Bio-Reactor).
7. **13 new MVP machines + 5 expanded Ad Astra machines.** Two multiblocks (Deep Core Drill, Solar Furnace), one
   orbit-exclusive process (Zero-G Crystallizer), one fuel-burning generator (Combustion Turbine). Deferred to 🛠 3.1:
   Bio-Reactor, Mars thermal vents (worldgen).
8. **By-products never stall a machine.** A full by-product tank vents the excess (status `VENTING`, amber); primary
   outputs never vent.
9. **Every fluid machine has fluid-container slots** (drain a filled container into an input tank, fill an empty one
   from an output tank), provided by the base class, so Earth-era machines work without desh pipes.
10. **Stage 1–2 recipes change in seven places** (Fuel Depot, Ablative Heat Shield, Radiation Shielding, Orbital
    Cryotank, Guidance Computer rewired; Spare Parts Kit gets a bulk industrial recipe; the drill consumes heads), each
    proven non-circular in §8.
11. **No unloaded simulation:** machines only progress on ticks they actually receive. No catch-up, no forced chunks,
    no neighbour lookups into unloaded chunks. **No free energy:** every fuel → turbine loop is net negative even with
    two Efficiency cards on every machine (§5.3).
12. **Water is unlimited once you have desh** (an Ad Astra Water Pump on one placed source block inside a sealed base).
    Accepted; no water-scarcity claims. Ice melting and regolith ice are the early path before pumps.

---

## 1. Audit summary

### 1.1 What Ad Astra already provides, and what Stage 3 does with it

| Category | Ad Astra provides | Stage 3 |
|---|---|---|
| Planets | Earth, Moon, Mars, Venus, Mercury, Glacio + 6 orbits (`data/ad_astra/planets/*.json`); gravity, temperature, oxygen, solar power, tier | Reuse as-is. Every gate reads these through Ad Astra's API. Add `atmosphere_gases` to **our** `celestial_bodies/*.json`. |
| Ores | desh (Moon), ostrum (Mars), calorite (Venus), ice shard (Moon/Mars/Glacio), cheese (Moon), planet iron/coal/gold/diamond/copper/lapis; deepslate desh/ostrum/calorite/ice-shard ore blocks never generate | Reuse. Deep Core Drill mines the real deposits (consuming drill heads). Regolith Processor adds a slow renewable trickle of nuggets and ice. |
| Metals | iron/steel/desh/ostrum/calorite ingots, plates, rods (steel, iron), nuggets, blocks; **etrium** ingot/plate/nugget/rod/block family registered with no recipe | Reuse. **Etrium gets a source** (Solar Furnace on Mercury) and uses (capacitors, Efficiency Upgrade). |
| Machines | Coal Generator, Compressor, Etrionic Blast Furnace, NASA Workbench, Fuel Refinery, Oxygen Loader, Solar Panel, Water Pump, Oxygen Distributor, Gravity Normalizer, Energizer, Cryo Freezer, Oxygen Sensor, Launch Pad | Reuse all. ✅ Refinery and freezer rates fixed (mixins). Oxygen Loader input narrowed to water (mixin). Add recipes to Compressor and EBF (data). No new machine duplicates one of these (the Electrolyzer is the hydrogen machine; the Oxygen Loader stays the cheap O₂ source). |
| Components | fan, vent, engine_frame, steel/desh/ostrum/calorite engines and tanks, gas_tank, large_gas_tank, oxygen_gear, wheel, radio, etrionic_capacitor, photovoltaic_etrium_cell, rocket_fin, rocket_nose_cone; etrionic_core and photovoltaic_vesnium_cell have no recipe | Reuse as machine ingredients. Bulk PV cells via Vacuum Deposition. Capacitors get an etrium recipe. Etrionic core and vesnium cell stay unused in Stage 3 (🛠 Stage 4). |
| Building materials | planet stones/cobblestones/sands, permafrost, conglomerate, sky_stone, glacian/aeronos/strophar wood (structure-only), plating/pillar/factory blocks | Reuse as process inputs: moon_sand, mars_sand, venus_sand, permafrost; planet cobblestone as drill backfill. |
| Fuel | `ad_astra:oil` (finite oil wells in Earth oceans), `ad_astra:fuel` (refinery), `ad_astra:cryo_fuel` (freezer, needs ostrum), `ad_astra:hydrogen` (nothing makes it) | ✅ Rates fixed. Cryo fuel at the Moon stage via H₂+O₂ liquefaction. First hydrogen source (Electrolyzer). Methane as a third fuel. |
| Energy | Coal Generator 20 E/t, Solar Panel = planet `solar_power` E/t by day, Energizer 2,000,000 E, etrionic capacitor 250,000 E; cables steel 150, desh 500, duct 250 E/t | Reuse cables. Add Combustion Turbine (fuel/methane/hydrogen), Geothermal Generator (Venus/Mercury only), Accumulator (Earth-tier battery). |
| Suits / oxygen | space suits, netherite (heat) and jet suits; Oxygen Loader, Distributor; `ad_astra:oxygen` | Reuse. Oxygen also comes from the Electrolyzer (by-product) and the Atmospheric Extractor. |
| Spacecraft parts | tier 1–4 rockets (NASA Workbench), rover, launch pad, stations (`ad_astra:space_station_recipe`) | Unchanged. Our Stage 1–2 components get rewired through planetary intermediates (§7). |
| Pipes / transport | desh pipe 150, ostrum pipe 500, duct 250 mB/t; no item pipes, no tank blocks | Reuse pipes. Add one any-fluid tank (Industrial Fluid Tank). No item pipes (vanilla hoppers + Ad Astra side push/pull). Container slots on every fluid machine for the pre-pipe era. |
| Recipes | compressing, alloying, refining, oxygen_loading, cryo_freezing, nasa_workbench, space_station_recipe; vanilla blasting in the EBF | Add new recipes (our namespace) to compressing and blasting. No Ad Astra recipe JSON is overridden. |

### 1.2 Audit findings that shape the design

| # | Finding | Consequence |
|---|---|---|
| A1 | Refinery and Cryo Freezer recipe amounts are raw platform units, so 81× too small on Fabric (refinery 5 droplets/t; ice shard = 25 droplets cryo). The Oxygen Loader converts correctly. Water Pump, Distributor and pipes are correct. | ✅ Fixed by `RefiningRecipeMixin`/`CryoFreezingRecipeMixin` (accessor return values, idempotent below 81 units; covers `matches()`, `craft()` and the tank filters, independent of data-pack order). Measured: refinery 17 mB → 1,000 mB of fuel per ~200 t; ice shard → 25 mB cryo. Our own recipes use mB codecs. |
| A2 | `#minecraft:water` contains `ad_astra:fuel`, `oil`, `cryo_fuel` (and flowing forms). | Never accept `#minecraft:water`/`FluidTags.WATER`. Our water inputs match the fluid **id** `minecraft:water`. Ad Astra's Oxygen Loader (`oxygen_from_oxygen_loading_water.json` uses the tag) gets a name-only `@ModifyReturnValue` on `OxygenLoadingRecipe.input()` that narrows that ingredient to `minecraft:water`; if it cannot apply, the quirk is documented in the handbook (§3.17 E5). |
| A3 | Cryo Freezer needs ostrum (Mars), but our Moon-tier Cryogenic Engine needs cryo fuel. Docs claimed Moon cryo. | Cryogenic Liquefier (desh tier) makes cryo at the Moon stage from H₂ + O₂ only. `PLANET_SPECIALIZATION.md` and `TECHNOLOGY_PROGRESSION.md` corrected. |
| A4 | Glacio is −20 °C; the Moon is −173, Mars −65, orbits −270. Glacio has no trees (glacian logs only in Moon structures), no lava, no natural water. | Glacio is the *breathable colony*, not the cold world. Cold processes are best on the Moon and in orbit. Docs corrected. |
| A5 | Lava exists naturally only in surface deltas on Venus (`infernal_venus_barrens`) and Mercury (`mercury_deltas`), mostly one block deep. `spring_lava` targets overworld stone and never fires there. | Geothermal works only where the planet-wide heat factor H ≥ 2.0 (Venus, Mercury). Mars gets the Combustion Turbine instead; thermal vents deferred to 🛠 3.1. |
| A6 | No machine makes hydrogen; there is no nitrogen, CO₂ or methane fluid. | Electrolyzer (H₂), Atmospheric Extractor (N₂, CO₂, acid), Chemical Reactor (CH₄). |
| A7 | Ad Astra's fluid side push/pull is inverted and converts units twice; pipe source detection reads only tank 0 and queries the far face. | Our own `FluidIO`; output tanks first; storage views identical on all six faces. |
| A8 | Ad Astra cables treat any extractable, charged storage as a *source* (never a consumer) in NORMAL mode. | Consumers expose insert-only energy, generators extract-only. Batteries need the wrench (documented in the handbook). |
| A9 | Exposed storages that do not implement `UpdateManager` break Fabric transaction rollback. | All our views implement `UpdateManager` and delegate snapshots. |
| A10 | Solar works half the day everywhere, orbits included (`dayTime % 24000 ≤ 12000` and sky). | Solar numbers in this plan are daytime values; averages are half. |
| A11 | Gravity Normalizer and Oxygen Distributor fake *local* gravity/oxygen/22 °C. | Temperature gates read planet-wide values. Vacuum and microgravity gates require *both* planet-wide and local values. The turbine's oxidiser rule reads planet-wide oxygen. |
| A12 | GameTest server has only the overworld. | All environment logic is a pure function of an `EnvironmentSnapshot` record, unit-tested in GameTests; per-dimension behaviour is tested in `WorldSelfTest` (Moon, Mars, Venus, Earth orbit). |
| A13 | Fuel Depot and Docking Clamp quietly need desh (via `ad_astra:fluid_pipe_duct`). | Depot rewired to Earth tier (§7). The clamp stays Moon tier, now documented. |
| A14 | An Ad Astra Water Pump on one water source inside a sealed base (22 °C) gives 50 mB/t at 20 E/t on every body. | Accepted (§0.12). No scarcity claims; water costs only energy and desh. |
| A15 | `MachineMenu.addMenuSlots()` always adds `BatterySlot(entity, 0)`; `EnergyContainerMachineBlockEntity` always runs the slot-0 charge logic; `ConfigurationEntry.load` indexes `defaultConfig.get(i)`. | Energy-less tank extends `ContainerMachineBlockEntity` + `BaseConfigurableContainerMenu`. Side-config list truncated before load, padded after. |

### 1.3 Audit conflicts and how they were resolved

| Topic | Conflict | Resolution (verified) |
|---|---|---|
| Venus/Mercury lava springs | design-space audit lists "lava springs" | Planets audit is right: `spring_lava` never places on venus/mercury stone. Lava = deltas only. |
| Glacio wood | design-space audit lists glacian wood and leaves on Glacio | Glacio biome features are geode, ice spike/patch, ores, glow lichen, freeze layer only. No trees. |
| Oxygen Loader rate | design-space audit says 81× too slow | `craft()` converts with `toPlatformAmount`. Treat as correct; a GameTest measures it (§11). |
| Subclass Ad Astra bases or copy them | infrastructure audit: copy; machines audit: subclass | Subclass (packets and screens require `ContainerMachineBlockEntity`/`BaseContainerMenu`), and override every piece that is buggy. Risk noted in §13. |
| Unit fix by data or code | first draft: JSON override + fallback mixin | Code only (§14 H1): data-pack order is not guaranteed and override + mixin would scale 81². ✅ shipped. |

---

## 2. Planetary specialization

Each body gets: an identity, renewable resources, at least one process with an exact environmental gate, an energy
opportunity, downstream demand, and a reason to keep a base there. Environment values are Ad Astra's.

### Earth (overworld) — industrial cradle and biosphere
- **Environment:** 1.0 g, 15 °C, oxygen, atmosphere 1.0 (N₂ 0.78 / O₂ 0.21), solar 16. Ascent 9 km/s (most expensive).
- **Renewable/consistent resources:** water, air (N₂/O₂ via Atmospheric Extractor), farms, wood, mob drops, coal. Oil
  wells are large but finite.
- **Unique or best processes:**
  - Fuel Refinery on oil (✅ fixed: 5 mB/t, 6 E/mB) → standard fuel. Oil only exists on Earth.
  - Atmospheric Extractor at the best N₂ rate in Sol: gate `atmosphere > 0` + sky + not pressurised.
  - Building everything early: no suits, no sealed base, the only source of **redstone**, netherite, wool, quartz,
    ender pearls (each still needed by later machines and upgrades).
- **Energy opportunity:** Coal Generator 20 E/t; **Combustion Turbine on refinery fuel, 80 E/t** (the oil-to-power
  route; finite like coal). Geothermal does not work here (H = 1.0 < 2.0).
- **Downstream demand:** redstone for every Speed Upgrade, capacitor and machine; copper and lapis/amethyst for
  zero-g crystals and superconductors (also on Glacio); oil fuel; N₂ for polymer and superconductors.
- **Why a permanent base:** the only place that makes redstone-bearing parts and oil fuel, and the cheapest place to
  build large machines. The deep gravity well makes an **Earth-orbit depot** fed from the Moon worthwhile.

### Moon — cold vacuum fuel exporter
- **Environment:** 0.165 g, −173 °C, vacuum (atmosphere 0), solar 24. Ascent 1.8 km/s (cheapest).
- **Renewable/consistent resources:** `ad_astra:moon_sand` regolith (surface everywhere) → ice shards (250 mB water
  each), iron and desh nuggets; ice-shard and desh ore deposits (finite, drilled); the cold.
- **Unique or best processes:**
  - **Cryogenic Liquefier at the lowest cost in the game:** energy ×0.25 when planet-wide temperature ≤ −123.75 °C
    (the Moon and all orbits). First cryo fuel without ostrum: 21,000 E per 1,000 mB including electrolysis.
  - **Vacuum Deposition Chamber:** gate *vacuum* = planet has no oxygen **and** our atmosphere = 0 **and** the machine
    position is not oxygenated. The Moon is the first vacuum body you reach. Makes PV cells at 3× the crafting yield.
  - Superconductor annealing (cold gate ≤ −20 °C).
  - Low-gravity drilling (once you have drill heads from Mars): Deep Core Drill energy × (0.5 + 0.5 g) → ×0.58.
- **Energy opportunity:** solar 24 (1.5× Earth), cheap PV cells made locally; Combustion Turbine on shipped fuel or
  hydrogen, with Electrolyzer by-product oxygen as its oxidiser.
- **Downstream demand:** desh plates for every pipe, desh cable, solar panel, station and the CRL/VDC/ZGC; cryo fuel
  for every orbital depot.
- **Why a permanent base:** the cheapest cryo fuel and the cheapest launch: the natural exporter of fuel and desh to
  orbit. **Moon orbit's role is lunar fuel staging:** cryo made on the surface is lifted 1.8 km/s into a Moon-orbit
  depot, and departures from there skip every ascent leg.

### Mars — carbon chemistry and heavy metal
- **Environment:** 0.379 g, −65 °C, no oxygen, atmosphere 0.1 (CO₂ 0.95 / N₂ 0.03), solar 12 (poor). No coal, no lava.
- **Renewable/consistent resources:** CO₂ from the thin air (slow: 3.79 mB per extractor cycle); `ad_astra:mars_sand`
  → ice shards, iron and ostrum nuggets; polar ice and snow; ostrum and diamond deposits.
- **Unique or best processes:**
  - Atmospheric Extractor → **carbon dioxide** (only Mars and Venus have CO₂).
  - Chemical Reactor: Sabatier (CO₂ + H₂ → methane + water), Bosch (CO₂ + H₂ + an iron-nugget catalyst →
    **graphite** + water), polymer synthesis (methane + N₂ → **polymer sheet**). Graphite makes steel without coal;
    polymer is the new radiation shielding.
  - **Drill heads** (ostrum + diamond + graphite): the first place the Deep Core Drill's consumable can be made.
  - Cryogenic Liquefier at ×0.57 (cold), cheaper than Earth.
  - **Mars orbit:** Solar Furnace ostrum doubling (24 mirrors × 24 = 576 = the threshold).
- **Energy opportunity:** poor by design. Solar 12 (Mars orbit 24). The **Combustion Turbine** burns locally made
  methane or hydrogen (a way to store daytime solar for the night, net negative) or imported refinery fuel (a real
  source). Geothermal does not work (H = 0.47).
- **Downstream demand:** ostrum (T3 rockets, energizer, stations, heat shield, Solar Furnace, drill heads), polymer
  (radiation shielding, orbital cryotank, industrial spare parts), graphite (off-world steel, etrium, drill heads).
- **Why a permanent base:** the first world where you build a chemical plant; Mercury's radiation shielding, every
  orbital cryotank and every drill head depend on Martian polymer and graphite.

### Venus — atmospheric chemistry and geothermal power
- **Environment:** 0.904 g, 464 °C, no oxygen, atmosphere 3.0 (CO₂ 0.90 / sulfuric acid 0.06 / water 0.04), acid rain,
  solar 8 (worst). Ascent 11 km/s (worst).
- **Renewable/consistent resources:** the thick atmosphere (CO₂, acid, water vapour — the richest extractor site),
  surface lava deltas, `ad_astra:venus_sand`, coal and gold deposits, calorite deposits.
- **Unique or best processes:**
  - Atmospheric Extractor: the only **sulfuric acid** source; CO₂ at 28× the Mars rate.
  - Chemical Reactor acid etching → **etched circuit boards**; Regolith Processor acid leaching of venus_sand → gold and
    calorite nuggets.
  - Methane is the **only fuel you can make on Venus** (CRL is refused above 70 °C).
- **Energy opportunity:** **Geothermal ×3.99**: up to 199 E/t per generator with 5 adjacent lava sources; the natural
  one-block-deep deltas usually give 3–4 sources (120–160 E/t). Solar is nearly useless.
- **Downstream demand:** circuit boards (Efficiency Upgrade, etrium capacitors, Guidance Computer, industrial Spare
  Parts Kits), calorite (T4, Glacio station, jet suit), acid.
- **Why a permanent base:** circuits and acid only come from here, and leaving Venus is so expensive that you must
  make your own methane to get home.

### Mercury — the solar foundry
- **Environment:** 0.377 g, 167 °C, vacuum, solar 64 (Mercury orbit 72, the best). Only iron ore; magma cubes.
- **Renewable/consistent resources:** sunlight; surface delta lava; iron.
- **Unique or best processes:**
  - **Solar Furnace etrium alloying, heat ≥ 1,280:** only Mercury (24 mirrors × 64 = 1,536) and Mercury orbit (1,728)
    reach it. Etrium exists nowhere else.
  - Solar Furnace calorite doubling (heat ≥ 1,024: Mercury, Mercury orbit, Venus orbit).
  - Vacuum Deposition (vacuum). CRL refused (too hot) → fuel is imported or made in Mercury orbit.
- **Energy opportunity:** Ad Astra Solar Panels at 64 E/t (4× Earth); Geothermal ×2.01 on delta lava (100 E/t with 5).
- **Downstream demand:** etrium for every Efficiency Upgrade and for cheap etrionic capacitors (accumulators, energizers,
  battery banks, gravity normalizers).
- **Why a permanent base:** etrium is the end-game metal and its heat threshold can only be reached in Mercury's sun.
  Deliberately import-dependent for fuel.

### Glacio — the breathable colony beyond Sol
- **Environment:** 0.379 g, −20 °C (the mildest of the cold bodies), **breathable**, atmosphere 0.8
  (N₂ 0.78 / O₂ 0.21), solar 14. Another star system: you cannot easily resupply from Sol.
- **Renewable/consistent resources:** air (N₂ + O₂), `ad_astra:permafrost` (Glacio-only surface block), snow, ice,
  powder snow, huge coal and copper veins, lapis, amethyst geodes, ice-shard veins of 17, glacian rams (fur, milk).
- **Unique or best processes:**
  - **Clathrate extraction:** Regolith Processor on permafrost → 100 mB methane + ice. Permafrost only generates here.
  - The only off-Earth world where the **whole zero-g-crystal and superconductor chain is local** (amethyst, lapis,
    copper, nitrogen, ambient exactly −20 °C passes the ≤ −20 °C annealing gate; crystals grown in Glacio orbit).
  - Cryogenic Liquefier at ×0.81.
- **Energy opportunity:** native coal (Coal Generator without imports), solar 14, Glacio orbit solar 36; the
  Combustion Turbine burns clathrate methane **without an oxidiser** (breathable planet).
- **Downstream demand:** return-trip fuel (methane and cryo), superconductors, coal-fed steel, copper.
- **Why a permanent base:** the interstellar return leg needs fuel made at Proxima; Glacio is the only place outside
  Earth where a base can run without suits and without imports.

### Orbits and stations (all six) — zero-g, vacuum, sunlight
- **Environment:** 0 g, −270 °C, vacuum, no atmosphere, void (everything must be shipped up). Solar: Earth 32,
  Moon 32, Mars 24, Venus 48, Mercury 72, Glacio 36. Stations come from Ad Astra recipes (Earth/Moon orbit need desh).
- **Renewable/consistent resources:** sunlight and cold; nothing material.
- **Unique or best processes:**
  - **Zero-G Crystallizer (orbit-exclusive):** gate `PlanetApi.API.isSpace(level)` **and** planet-wide and local
    gravity `<= PlanetConstants.ZERO_GRAVITY_THRESHOLD` (0.05; outside any Gravity Normalizer field).
  - Cryogenic Liquefier at ×0.25 (−270 °C) → orbital depots make their own cryo from shipped H₂/O₂ or water.
  - Solar Furnace ore doubling: desh ≥ 512 (every orbit), ostrum ≥ 576 (every orbit; Mars orbit needs all 24
    mirrors), calorite ≥ 1,024 (Venus/Mercury orbit), etrium ≥ 1,280 (Mercury orbit).
  - Vacuum Deposition; the Stage 2 orbital shipyard (unchanged).
- **Energy opportunity:** the best solar per site (Mercury orbit 72, Venus orbit 48); turbine needs shipped oxidiser.
- **Downstream demand:** zero-g crystals for every Speed Upgrade and every superconductor.
- **Why a permanent base:** no ascent leg (cheapest departures), crystals only grow here, orbital ore doubling, and
  (Moon orbit) lunar fuel staging.

### 2.1 Environment gate matrix (✓ = allowed, value = multiplier or limit)

| Gate / process | Earth | Moon | Mars | Venus | Mercury | Glacio | Orbits |
|---|---|---|---|---|---|---|---|
| ATX `atmosphere > 0`, sky, unpressurised | ✓ N₂/O₂ | ✗ | ✓ CO₂/N₂ | ✓ CO₂/acid/water | ✗ | ✓ N₂/O₂ | ✗ |
| CRL cold factor m(T), refused > 70 °C | 1.00 | 0.25 | 0.57 | ✗ too hot | ✗ too hot | 0.81 | 0.25 |
| Superconductor annealing (ambient ≤ −20 °C) | ✗ | ✓ | ✓ | ✗ | ✗ | ✓ | ✓ |
| VDC vacuum | ✗ | ✓ | ✗ (0.1 atm) | ✗ | ✓ | ✗ | ✓ |
| ZGC orbit + planet and local g ≤ 0.05 | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ | ✓ |
| Geothermal heat factor H(T), usable only if H ≥ 2.0 | ✗ 1.00 | ✗ 0.25 | ✗ 0.47 | ✓ 3.99 | ✓ 2.01 | ✗ 0.77 | ✗ 0.25 |
| Combustion Turbine oxidiser (planet has no oxygen) | not needed | needed | needed | needed | needed | not needed | needed |
| Solar Furnace max heat, 24 mirrors | 384 | 576 | 288 | 192 | 1,536 | 336 | 768 / 768 / 576 / 1,152 / 1,728 / 864 |
| Drill energy factor 0.5 + 0.5 g | 1.00 | 0.58 | 0.69 | 0.95 | 0.69 | 0.69 | n/a (no ground) |

Orbit order in the solar row: Earth / Moon / Mars / Venus / Mercury / Glacio orbit. The Nether uses Ad Astra's
non-planet default (15 °C, H = 1.0) and is refused for geothermal like Earth.

---

## 3. Machine list

### 3.0 Shared rules for every machine

**Tiers** (our constants in `MachineSpec`, not Ad Astra's config, so tests are deterministic):

| Spec | Energy capacity | Max I/O (battery slot, own push/pull) | Used by |
|---|---|---|---|
| `STEEL` | 20,000 E | 150 E/t | Electrolyzer, ATX, Chemical Reactor, Regolith Processor, Solar Furnace, Combustion Turbine |
| `DESH` | 50,000 E | 250 E/t | CRL, VDC, ZGC, Deep Core Drill |
| geothermal | 50,000 E | 250 E/t push | Geothermal Generator (199 E/t must fit) |
| accumulator | 400,000 E | 500 E/t | Accumulator |
| none | – | – | Industrial Fluid Tank |

Every tank of one machine has the same capacity (`MachineSpec.tankCapacityMb`, listed per machine).

**Slots.** Energy machines: slot 0 battery (Ad Astra `BatterySlot`; charge type `POWER_MACHINE` for consumers,
`POWER_ITEM` for generators and the Accumulator). Processing machines: slots 1–2 upgrades, machine slots from 3.
Generators and the Accumulator: machine slots from 1. The tank has no battery: its slots start at 0.

**Fluid-container slots (every fluid machine).** The base class runs two optional pairs, given per machine as
`FluidSlots(drainIn, drainOut, fillIn, fillOut)`:
- *drain*: one filled container in `drainIn` is emptied **completely** into the first input tank that accepts its
  fluid (all-or-nothing, so a bucket is never half-emptied); the emptied container goes to `drainOut`;
- *fill*: one empty container in `fillIn` is filled from the first non-empty output tank (primary before by-product);
  the filled container goes to `fillOut`.
- One transfer per pair per 10 t (melt-table items in the Electrolyzer's drain slot excepted: `consumeDrainSlotItem`
  runs every tick, one item per tick), committed immediately (`UpdateManager.batch`). Works with buckets, Ad Astra gas
  tanks and any CSL `FluidApi.ITEM` container. Machines with only output tanks have only the fill pair, machines with
  only input tanks only the drain pair.

**Upgrade system (the only one).** Items `starbound_frontier:speed_upgrade` and `starbound_frontier:efficiency_upgrade`,
tag `#starbound_frontier:machine_upgrades`, max stack 1 per slot, two slots.
- Speed card: process time ×0.7, energy per tick ×1.5 (so energy per operation ×1.05). For the ATX it shortens the
  intake cycle; for the drill, the time per block. For per-tick recipes (`time: 1`) it raises operations per tick
  through a carried fraction (1 Speed = 1.43 op/t, 2 Speed = 2.04 op/t).
- Efficiency card: energy per tick ×0.8.
- Cards multiply: 2× Speed = time ×0.49, E/t ×2.25; Speed + Efficiency = time ×0.7, E/t ×1.2; 2× Efficiency = E/t ×0.64
  (the best case used in the §5.3 proof).
- Cards never change yields, chances or fluid amounts (no duplication path), never change heat, and do not change
  drill-head wear. Applied by `UpgradeModifiers.of(ItemStack, ItemStack)`.

**Redstone.** All machines use Ad Astra's `RedstoneControl` (ALWAYS_ON, ON_WHEN_POWERED, ON_WHEN_NOT_POWERED,
NEVER_ON) from the options bar. When disabled: no progress, no auto-I/O, no generation, status `REDSTONE_DISABLED`,
progress kept.

**Automation sides.** Ad Astra side config, relative to `FACING`, modes NONE/PUSH/PULL/PUSH_PULL. Each machine's list
below is **frozen**: entries may only be appended in a later release. On load, the saved `SideConfig` list is truncated
to the current length *before* `super.loadAdditional` (Ad Astra's `ConfigurationEntry.load` indexes the default list)
and padded with default entries after. All defaults are NONE (Ad Astra convention); cables and pipes connect without
side config. Every exposed storage is the same non-null view on all six faces:
- energy: insert-only for consumers, extract-only for generators, insert+extract for the Accumulator;
- fluids: `MachineFluidView` — extract only from output tanks, insert only into input tanks (filtered), output tanks
  first (index 0) so Ad Astra pipes classify the machine as a source only when it has output;
- items (`WorldlyContainer`): `getSlotsForFace` = input + output machine slots incl. container slots (never battery or
  upgrades); `canPlaceItemThroughFace` only valid inputs into input slots; `canTakeItemThroughFace` only output slots.
  Input slots are re-validated every 20 t because Ad Astra's `ItemUtils.push` ignores `canPlace*`.

**Progress.** Inputs are consumed when an operation completes. Missing energy, a full primary output or a failed gate
*pauses* with progress kept (never reset). Changing the input to a different recipe resets progress. Fluid-per-tick
recipes (`time: 1`) consume and produce every tick.

**Recipe selection (deterministic).** Candidates are all recipes of the machine's `ProcessKind` whose item inputs are
present (full counts) and whose fluid inputs are present **by fluid type, any amount**. Recipes with **more item inputs
win**; ties break by recipe id. If the winner's fluid amounts are still short the machine reports `MISSING_INPUT` and
waits — it never falls through to another recipe. A recipe with an unmet
`environment` requirement still wins the selection and reports its gate status (it does not fall through to another
recipe). The current recipe is kept while it still matches; selection reruns when an input slot or tank changes and
every 20 t.

**By-products (no stall).** `TankSpec.byproduct` marks output tanks whose fluid is a side product (Electrolyzer O₂,
Chemical Reactor water, every ATX gas). When a by-product tank cannot take a recipe's full output, the machine keeps
running, inserts what fits, **discards the rest** and shows `VENTING` (amber; aux A = the vented fluid's raw registry
id). No toggle. Primary outputs never vent: a full primary tank is `TANK_FULL`.

**Status / error states.** `MachineStatus` enum, synced as its ordinal in `ContainerData` slot 2, shown as one line on
the screen in `UiTheme` colours (GO green, WAIT amber, STOP red, neutral grey). Ordinals are append-only:

| # | Status | Tone | Shown text (en_us, `status.starbound_frontier.<name>`) | aux |
|---|---|---|---|---|
| 0 | `IDLE` | neutral | Idle | |
| 1 | `RUNNING` | GO | Running | |
| 2 | `NO_RECIPE` | WAIT | No valid recipe | |
| 3 | `MISSING_INPUT` | WAIT | Waiting for input | |
| 4 | `NO_ENERGY` | STOP | Not enough energy | |
| 5 | `OUTPUT_FULL` | WAIT | Output slots full | |
| 6 | `TANK_FULL` | WAIT | Output tank full | |
| 7 | `REDSTONE_DISABLED` | neutral | Disabled by redstone | |
| 8 | `NOT_IN_ORBIT` | STOP | Must be in orbit | |
| 9 | `GRAVITY_FIELD` | STOP | Gravity too high (%s g) | A = gravity × 1,000 (milli-g) |
| 10 | `PRESSURISED` | STOP | Inside a pressurised area | |
| 11 | `NO_VACUUM` | STOP | Needs vacuum | |
| 12 | `TOO_HOT` | STOP | Too hot (%s °C) | A = °C |
| 13 | `TOO_WARM_FOR_RECIPE` | STOP | Needs ambient ≤ %s °C | A = limit °C |
| 14 | `NO_ATMOSPHERE` | STOP | No atmosphere to extract | |
| 15 | `NO_SKY` | STOP | Needs open sky above | |
| 16 | `NIGHT` | WAIT | No sunlight | |
| 17 | `NO_HEAT_SOURCE` | STOP | No lava source adjacent / Too cold for geothermal (heat factor %s) | A = 0 no lava, 1 too cold; B = H × 100 |
| 18 | `STRUCTURE_INCOMPLETE` | STOP | Structure incomplete | |
| 19 | `INSUFFICIENT_HEAT` | STOP | Heat %s / %s | A = heat, B = needed |
| 20 | `DEPOSIT_EXHAUSTED` | STOP | Deposit exhausted | |
| 21 | `AREA_NOT_LOADED` | WAIT | Work area not loaded | |
| 22 | `NO_OXIDIZER` | STOP | Needs oxygen (no air here) | |
| 23 | `VENTING` | WAIT | Running, venting %s (tank full) | A = fluid raw id |
| 24 | `NO_DRILL_HEAD` | STOP | Insert a drill head | |

`ContainerData` layout (6 values; vanilla syncs data slots as shorts, so every value is clamped to ≤ 32,767):
0 progress, 1 total, 2 status ordinal, 3 aux A, 4 aux B, 5 energy used last tick (E/t, or generated E/t for
generators).

**Comparator.** Processing machines: Ad Astra default (container fill). Tank and Accumulator: fill fraction × 15.
Drill: 15 when exhausted, else 0. Solar Furnace: heat / 128, capped at 15.

**Break/place.** Items drop (Ad Astra `MachineBlock.onRemove`). Energy and fluids are kept on the dropped item via the
`ad_astra:energy`/`ad_astra:fluids` components (`collectImplicitComponents`/`applyImplicitComponents` + loot table
`minecraft:copy_components`), the Fuel Depot pattern. Progress is lost on break. Storages re-read their attachments in
`sbf$afterLoad`.

**Loading.** Every neighbour lookup (fluid/energy/item push-pull, container checks, multiblock checks, drill targets,
heat sources) first checks `level.isLoaded(pos)`. Heavy work is staggered by Ad Astra's per-block tick offset
(`time = gameTime − pos.hashCode()`), e.g. `time % 20 == 0`.

### 3.1 Summary table

| # | Id (`starbound_frontier:`) | Category | Built from (era) | MVP | Multiblock |
|---|---|---|---|---|---|
| 1 | `electrolyzer` | fluids | Earth | ✓ | – |
| 2 | `atmospheric_extractor` | fluids | Earth | ✓ | – |
| 3 | `chemical_reactor` | chemistry | Earth | ✓ | – |
| 4 | `cryogenic_liquefier` | cryogenics | Moon (desh) | ✓ | – |
| 5 | `regolith_processor` | materials | Earth | ✓ | – |
| 6 | `vacuum_deposition_chamber` | materials | Moon (desh) | ✓ | – |
| 7 | `zero_g_crystallizer` | materials (orbit only) | Moon (desh) | ✓ | – |
| 8 | `deep_core_drill` (+ `drill_head`) | mining | Earth (heads: Mars) | ✓ | ✓ (3×3 ring) |
| 9 | `solar_furnace` (+ `heliostat_mirror`) | metallurgy | Mars (ostrum) | ✓ | ✓ (mirror field) |
| 10 | `combustion_turbine` | energy | Earth | ✓ | – |
| 11 | `geothermal_generator` | energy (Venus/Mercury) | Earth | ✓ | – |
| 12 | `accumulator` | energy storage | Earth | ✓ | – |
| 13 | `industrial_fluid_tank` | fluid storage | Earth | ✓ | – |
| 14 | `bio_reactor` | biology | Earth | 🛠 3.1 | – |
| E1 | `ad_astra:fuel_refinery` | expanded (✅ rate fix, mixin) | Ad Astra | ✅ | – |
| E2 | `ad_astra:cryo_freezer` | expanded (✅ rate fix, mixin) | Ad Astra | ✅ | – |
| E3 | `ad_astra:compressor` | expanded (etrium plates) | Ad Astra | ✓ | – |
| E4 | `ad_astra:etrionic_blast_furnace` | expanded (tile blasting, graphite steel) | Ad Astra | ✓ | – |
| E5 | `ad_astra:oxygen_loader` | expanded (water-only input, mixin) | Ad Astra | ✓ | – |

Recipes below use `D` = `#ad_astra:desh_plates`, `S` = `#ad_astra:steel_plates`, `I` = `#ad_astra:iron_plates`,
`O` = `#ad_astra:ostrum_plates`, `M` = `starbound_frontier:machine_casing` unless a recipe's key says otherwise. All
crafting recipes are `minecraft:crafting_shaped` and live in `data/starbound_frontier/recipe/machine/<id>.json`.

### 3.2 Electrolyzer — `electrolyzer` (MVP)
- **Function:** splits water into hydrogen (primary) and oxygen (by-product); melts ice items into water. The hydrogen
  machine of the game. (Ad Astra's Oxygen Loader stays the cheap dedicated O₂ source.)
- **Crafting:** `GCG / SMS / CRC` → G `ad_astra:gas_tank` ×2, C `#c:ingots/copper` ×3, S ×2, M, R `minecraft:redstone` ×1.
- **Spec:** STEEL; tank capacity 5,000; tanks `[0] hydrogen out (primary)`, `[1] oxygen out (by-product)`,
  `[2] water in` (filter: fluid id `minecraft:water` only).
- **Recipe** `starbound_frontier:electrolysis/water`: 10 mB water → 10 mB `ad_astra:hydrogen` + 5 mB `ad_astra:oxygen`,
  time 1, **80 E/t** (8 E per mB H₂; 10 mB/t H₂).
- **Ice melting (instant, no progress lane, no energy):** an item in the drain slot that is in the melt table is
  converted into water in tank 2, one item per tick, only when the tank has room for the whole yield:
  `minecraft:ice` 1,000 mB, `minecraft:packed_ice` 1,000, `minecraft:blue_ice` 1,000, `minecraft:snow_block` 500,
  `ad_astra:ice_shard` 250. (Packed and blue ice are deliberately lossy so ice compression is not a water multiplier.)
  The item is consumed; nothing goes to the drain-out slot.
- **Slots (size 7):** 3 drain-in (water container or meltable item) → 4 drain-out; 5 fill-in → 6 fill-out (H₂, then O₂).
- **Side config (frozen):** `[0] SLOT input (3,5)`, `[1] SLOT output (4,6)`, `[2] ENERGY`, `[3] FLUID input (2)`,
  `[4] FLUID output (0,1: pushes H₂ then O₂)`.
- **Gate:** none. **Upgrades:** yes. **Redstone:** 4 modes.

### 3.3 Atmospheric Extractor — `atmospheric_extractor` (MVP)
- **Function:** pulls the local atmosphere's gases into tanks. Composition comes from the body's `atmosphere_gases`
  (§4.3); orbits and airless bodies refuse.
- **Crafting:** `FVF / SMS / GRG` → F `ad_astra:fan` ×2, V `ad_astra:vent` ×1, S ×2, M, G `ad_astra:gas_tank` ×2,
  R `minecraft:redstone` ×1.
- **Spec:** STEEL; tank capacity 5,000; tanks `[0] [1] [2]` out, all by-product, tank *i* takes gas *i* of the current
  body's gas list.
- **Process:** one intake cycle = 20 t at 20 E/t (400 E). Per cycle, gas *g* gains
  `floor(40 mB × atmosphere × fraction(g) × 81)` droplets. A full tank vents its gas (`VENTING`, others continue); if
  every tank that has a gas is full, `TANK_FULL` (the machine stops instead of venting everything).

  | Site | atmosphere | Output per cycle (= per second) |
  |---|---|---|
  | Earth | 1.0 | nitrogen 31.2 mB, oxygen 8.4 mB |
  | Glacio | 0.8 | nitrogen 24.96 mB, oxygen 6.72 mB |
  | Mars | 0.1 | carbon_dioxide 3.79 mB, nitrogen 0.11 mB |
  | Venus | 3.0 | carbon_dioxide 108 mB, sulfuric_acid 7.2 mB, water 4.8 mB |
  | Moon, Mercury, all orbits | 0 | refused: `NO_ATMOSPHERE` |
- **Moved to another body:** tanks keep their contents (it travels as an item with the `ad_astra:fluids` component). A
  tank holding a fluid that is not its gas on the new body stays extractable but takes no new gas; that gas is vented
  (`VENTING`) until the player empties the tank.
- **Gate (machine level), checked every cycle:** atmosphere > 0 (`NO_ATMOSPHERE`); `level.canSeeSky(pos.above())`
  (`NO_SKY`); if the planet has no oxygen but `OxygenApi.API.hasOxygen(level, pos)` is true, `PRESSURISED`.
- **Slots (size 5):** 3 fill-in → 4 fill-out (from the first non-empty tank).
- **Side config (frozen):** `[0] SLOT input (3)`, `[1] SLOT output (4)`, `[2] ENERGY`, `[3] FLUID output (0,1,2)`.
- **Upgrades:** yes (Speed shortens the cycle). **Redstone:** 4 modes.

### 3.4 Chemical Reactor — `chemical_reactor` (MVP)
- **Function:** two fluids (+ up to two items) → up to two fluids and two items.
- **Crafting:** `SGS / CMC / SBS` → S ×4, G `#c:glass_blocks/colorless` ×1, C `ad_astra:gas_tank` ×2, M,
  B `minecraft:brewing_stand` ×1.
- **Spec:** STEEL; tank capacity 5,000; tanks `[0] out A (primary)`, `[1] out B (by-product)`, `[2] in A`, `[3] in B`.
  Input filters = union of each recipe's first/second fluid input (rebuilt on `/reload`): in A = CO₂, methane, acid;
  in B = hydrogen, nitrogen.
- **Recipes** (`starbound_frontier:chemical_reaction/<name>`; fluid outputs name their tank):

  | Name | Fluid in (A + B) | Item in | Fluid out | Item out | Time | E/t |
  |---|---|---|---|---|---|---|
  | `sabatier` | 50 `starbound_frontier:carbon_dioxide` + 200 `ad_astra:hydrogen` | – | 100 `starbound_frontier:methane` (tank 0) + 100 `minecraft:water` (tank 1, by-product) | – | 20 | 60 |
  | `bosch_graphite` | 100 carbon_dioxide + 200 hydrogen | 1 `#c:nuggets/iron` (catalyst, consumed) | 100 water (tank 1, by-product) | 1 `starbound_frontier:graphite` | 100 | 40 |
  | `polymer` | 100 methane + 25 `starbound_frontier:nitrogen` | – | – | 2 `starbound_frontier:polymer_sheet` | 100 | 30 |
  | `circuit_etching` | 50 `starbound_frontier:sulfuric_acid` | 1 `#c:ingots/copper` + 2 `#c:nuggets/gold` | – | 2 `starbound_frontier:etched_circuit_board` | 200 | 50 |

  Steering: with an iron nugget in slot 3, Bosch wins (it has an item input) and Sabatier does not run — even while
  CO₂ is still below Bosch's 100 mB (status `MISSING_INPUT`); without a nugget, Sabatier runs. GameTests assert both
  directions, including nugget + 60 mB CO₂ + 200 mB H₂ → methane stays 0, status `MISSING_INPUT`.
- **Slots (size 11):** 3–4 item inputs; 5–6 item outputs; 7 drain-in → 8; 9 fill-in → 10.
- **Side config (frozen):** `[0] SLOT input (3,4,7,9)`, `[1] SLOT output (5,6,8,10)`, `[2] ENERGY`,
  `[3] FLUID input (2,3)`, `[4] FLUID output (0,1)`.
- **Gate:** none (inputs carry the planetary identity). **Upgrades:** yes. **Redstone:** 4 modes.

### 3.5 Cryogenic Liquefier — `cryogenic_liquefier` (MVP)
- **Function:** liquefies hydrogen + oxygen into Ad Astra cryo fuel; cold-anneals superconductors. Energy scales with
  the planet-wide ambient temperature. There is **no ice/water → cryo recipe** here (that stays the Ad Astra Cryo
  Freezer's job).
- **Crafting:** `DLD / FMF / DID` → D ×4, L `ad_astra:large_gas_tank` ×1, F `ad_astra:fan` ×2, M,
  I `ad_astra:ice_shard` ×1.
- **Spec:** DESH; tank capacity 10,000; tanks `[0] cryo_fuel out (primary)`, `[1] in A`, `[2] in B`.
- **Cold factor:** `m(T) = max(0.25, 1 + (T − 15) / 185)` with `T = TemperatureApi.API.getTemperature(level)`;
  refused when `T > 70` (`TOO_HOT`; m is at most 1.30 below that). The floor is reached at −123.75 °C.
  Earth 1.00, Glacio 0.81, Mars 0.57, Moon/orbits 0.25. Recipes with `"energy_scaling": "cold"` use
  `energy_per_tick × m(T)`.
- **Recipes** (`starbound_frontier:cryogenic_liquefaction/<name>`, both `"energy_scaling": "cold"`):

  | Name | Fluid in | Item in | Out | Time | E/t (× m) | Recipe gate |
  |---|---|---|---|---|---|---|
  | `cryo_fuel` | 20 hydrogen (A) + 10 oxygen (B) | – | 10 mB `ad_astra:cryo_fuel` | 1 | 200 | – |
  | `superconductor_wire` | 250 nitrogen (A) | 4 `#c:ingots/copper` + 1 `starbound_frontier:zero_g_crystal` | 8 `starbound_frontier:superconductor_wire` | 400 | 80 | `max_ambient_temperature: -20` |
- **Cost of 1,000 mB cryo fuel:** 2,000 mB H₂ + 1,000 mB O₂ = exactly one Electrolyzer's output from 2,000 mB water
  (16,000 E), plus liquefaction 100 operations × 200 E × m:

  | Site | Liquefaction | Total incl. electrolysis | E per mB |
  |---|---|---|---|
  | Earth | 20,000 | 36,000 | 36 |
  | Glacio | 16,216 | 32,216 | 32 |
  | Mars | 11,351 | 27,351 | 27 |
  | Moon / orbits | 5,000 | 21,000 | 21 |
  | Venus / Mercury | refused | – | – |
  | Ad Astra Cryo Freezer (Mars tier) | – | 96,000 + 40 ice shards | 96 |
- **Slots (size 10):** 3–4 item inputs; 5 item output; 6 drain-in → 7; 8 fill-in → 9 (from tank 0).
- **Side config (frozen):** `[0] SLOT input (3,4,6,8)`, `[1] SLOT output (5,7,9)`, `[2] ENERGY`,
  `[3] FLUID input (1,2)`, `[4] FLUID output (0)`.
- **Upgrades:** yes. **Redstone:** 4 modes.

### 3.6 Regolith Processor — `regolith_processor` (MVP)
- **Function:** sifts and leaches planetary surface material into chance outputs and fluids: a slow, renewable trickle
  of each world's metals and its ice.
- **Crafting:** `SHS / BMB / SGS` → S ×4, H `minecraft:hopper` ×1, B `minecraft:iron_bars` ×2, M,
  G `minecraft:grindstone` ×1.
- **Spec:** STEEL; tank capacity 5,000; tanks `[0] out (primary)`, `[1] in`.
- **Recipes** (`starbound_frontier:regolith_processing/<name>`; outputs rolled independently per operation):

  | Name | Input | Fluid | Outputs | Time | E/t | E per operation |
  |---|---|---|---|---|---|---|
  | `lunar_regolith` | 1 `ad_astra:moon_sand` | – | `ad_astra:ice_shard` 10 %, `minecraft:iron_nugget` 15 %, `ad_astra:desh_nugget` 3 % | 50 | 15 | 750 |
  | `martian_regolith` | 1 `ad_astra:mars_sand` | – | ice_shard 6 %, iron_nugget 15 %, `ad_astra:ostrum_nugget` 3 % | 50 | 15 | 750 |
  | `venusian_leaching` | 1 `ad_astra:venus_sand` | in: 50 sulfuric_acid | `minecraft:gold_nugget` 10 %, `ad_astra:calorite_nugget` 3 % | 50 | 15 | 750 |
  | `clathrate` | 1 `ad_astra:permafrost` | out: 100 methane | `minecraft:ice` 25 % | 100 | 30 | 3,000 (30 E/mB methane) |

  Balance: a desh/ostrum/calorite nugget costs 750 / 0.03 = **25,000 E** on average (an ingot 225,000 E, ~300 sand)
  — a trickle, not a replacement for drilling. Each moon_sand averages 25 mB of water through ice shards.
- **Slots (size 12):** 3 input; 4–7 outputs; 8 drain-in → 9; 10 fill-in → 11.
- **Side config (frozen):** `[0] SLOT input (3,8,10)`, `[1] SLOT output (4–7,9,11)`, `[2] ENERGY`,
  `[3] FLUID input (1)`, `[4] FLUID output (0)`.
- **Gate:** none. **Upgrades:** yes. **Redstone:** 4 modes.

### 3.7 Vacuum Deposition Chamber — `vacuum_deposition_chamber` (MVP)
- **Function:** thin-film processes that need hard vacuum.
- **Crafting:** `DGD / SMS / DCD` → D ×4, G `#c:glass_blocks/colorless` ×1, S ×2, M, C `ad_astra:gas_tank` ×1.
- **Spec:** DESH; no tanks.
- **Gate (machine level):** if the planet has no oxygen but the position is oxygenated → `PRESSURISED`; else
  `!OxygenApi.API.hasOxygen(level)` **and** our body atmosphere == 0 (orbits count as 0) **and**
  `!OxygenApi.API.hasOxygen(level, pos)`, otherwise `NO_VACUUM`. Passes on the Moon, Mercury and every orbit; fails
  on Earth, Mars (0.1), Venus, Glacio.
- **Recipe** (`starbound_frontier:vacuum_deposition/photovoltaic_etrium_cell`): 2 `#ad_astra:desh_plates` + 1
  `#c:gems/diamond` + 3 `#c:glass_blocks/colorless` → 3 `ad_astra:photovoltaic_etrium_cell`, time 200, 60 E/t.
  (The heliostat-mirror deposition recipe is deferred to 🛠 3.1; mirrors are crafted.)
- **Slots (size 7):** 3–5 inputs (one ingredient per slot, counts as listed); 6 output.
- **Side config (frozen):** `[0] SLOT input (3–5)`, `[1] SLOT output (6)`, `[2] ENERGY`.
- **Upgrades:** yes. **Redstone:** 4 modes.

### 3.8 Zero-G Crystallizer — `zero_g_crystallizer` (MVP, **orbit-exclusive**)
- **Function:** grows flawless crystals in free fall.
- **Crafting:** `DAD / GMG / DFD` → D ×4, A `minecraft:amethyst_block` ×1, G `#c:glass_blocks/colorless` ×2, M,
  F `ad_astra:fan` ×1.
- **Spec:** DESH; tank capacity 3,000; tank `[0] hydrogen in`.
- **Gate (machine level):** `PlanetApi.API.isSpace(level)` else `NOT_IN_ORBIT`; planet-wide **and** local gravity
  (`GravityApi.API.getGravity(level)`, `getGravity(level, pos)`) `<= PlanetConstants.ZERO_GRAVITY_THRESHOLD` (0.05)
  else `GRAVITY_FIELD` (aux A = local g × 1,000; place it outside the station's Gravity Normalizer area). Not fakeable
  on a planet: `isSpace` is false everywhere but orbits.
- **Recipe** `starbound_frontier:zero_g_crystallization/zero_g_crystal`: 4 `#c:gems/amethyst` + 1 `#c:gems/lapis` +
  50 mB hydrogen → 1 `starbound_frontier:zero_g_crystal`, time 600, 80 E/t (48,000 E).
- **Slots (size 8):** 3–4 inputs; 5 output; 6 drain-in → 7.
- **Side config (frozen):** `[0] SLOT input (3,4,6)`, `[1] SLOT output (5,7)`, `[2] ENERGY`, `[3] FLUID input (0)`.
- **Upgrades:** yes. **Redstone:** 4 modes.

### 3.9 Deep Core Drill — `deep_core_drill` + `drill_head` (MVP, multiblock)
- **Function:** automated mining of **real deposits** below the rig. Finite: when the column is mined out, move it.
  Recurring demand: every mined block wears the drill head.
- **Structure:** controller in the centre of a 3×3 horizontal ring of 8 `starbound_frontier:machine_casing` at the same
  y. Validated on demand (placement, controller `neighborChanged`, casing place/break via `MultiblockHooks.notify`,
  menu open) plus a staggered recheck every 400 t. Never per tick. Missing casing → `STRUCTURE_INCOMPLETE`.
- **Crafting:** drill `SFS / PMP / SKS` → S ×4, F `ad_astra:fan` ×1, P `minecraft:piston` ×2, M,
  K `minecraft:diamond_pickaxe` ×1. Drill head `ODO / OGO` → O ×4, D `#c:gems/diamond` ×1,
  G `starbound_frontier:graphite` ×1 → 1 `drill_head` (Mars era: ostrum and graphite).
- **Drill head:** item with max damage 512 (one damage per mined block), stack size 1, not enchantable, not repairable.
  It sits in slot 3 and breaks (is removed) at 512. No head → `NO_DRILL_HEAD`. Upgrades never change wear.
- **Spec:** DESH energy; no tanks.
- **Process:**
  - Work area: 7×7 columns centred on the controller, from y−1 down to `level.getMinBuildHeight()`.
  - A persisted scan cursor (`ScanIndex`, NBT) walks the area top-down, at most 128 positions per tick, looking for
    blocks in `#starbound_frontier:drill_targets` and not in `#starbound_frontier:drill_blacklist`.
  - Mining one block: 40 t at `120 × (0.5 + 0.5 × g) E/t`, `g = GravityApi.API.getGravity(level)` (Moon 70, Mars 83,
    Earth 120). Drops = `Block.getDrops(state, level, pos, be, null, new ItemStack(Items.DIAMOND_PICKAXE))` (no
    Fortune). The drops are simulated into the output first; if they do not fit → `OUTPUT_FULL` (block untouched, no
    wear). Then the block is replaced with the dimension's backfill block, the drops inserted and the head damaged by
    1, in the same tick.
  - Backfill (`data/starbound_frontier/industry/drill_backfill.json`): overworld `minecraft:cobblestone`, moon
    `ad_astra:moon_cobblestone`, mars `ad_astra:mars_cobblestone`, venus `ad_astra:venus_cobblestone`, mercury
    `ad_astra:mercury_cobblestone`, glacio `ad_astra:glacio_cobblestone`, default `minecraft:cobblestone`.
  - Any chunk touched by the area not loaded → `AREA_NOT_LOADED` (pause; never loads chunks).
  - Cursor reaches the bottom with no target → `DEPOSIT_EXHAUSTED`; reforming the structure resets the cursor.
- **Tags:** `drill_targets` = `#c:ores`, `ad_astra:moon_cheese_ore`, `#ad_astra:ice_shard_ores`. `drill_blacklist` =
  `minecraft:bedrock`, `minecraft:reinforced_deepslate`, `minecraft:budding_amethyst`, `minecraft:spawner`,
  `minecraft:trial_spawner`, `minecraft:vault`, `#c:ores/netherite_scrap`, `#c:ores/quartz` (no automated ancient
  debris or Nether quartz).
- **Slots (size 13):** 3 drill head; 4–12 outputs (9).
- **Side config (frozen):** `[0] SLOT input (3)`, `[1] SLOT output (4–12)`, `[2] ENERGY`.
- **Upgrades:** yes. **Redstone:** 4 modes.

### 3.10 Solar Furnace — `solar_furnace` + `heliostat_mirror` (MVP, multiblock)
- **Function:** concentrated sunlight smelting. *Heat* = valid mirrors × planet `solar_power`, only while it is day.
- **Structure:** controller plus up to 24 `starbound_frontier:heliostat_mirror` blocks within a box of horizontal
  radius 6 and y −2…+4 of the controller. A mirror counts if `canSeeSky(mirror.above())`. Mirrors call
  `MultiblockHooks.notify(level, pos, 6, 4)` on place/remove (one box scan, loaded positions only); the controller
  recounts on that, on menu open, and every 400 t; sky checks of counted mirrors run every 100 t. Day =
  `dayTime % 24000 ≤ 12000` (Ad Astra's rule) and the controller can see the sky. Night → `NIGHT`.
- **Crafting:** controller `TOT / OMO / TOT` → T `starbound_frontier:sintered_regolith_tile` ×4, O ×4, M (no
  superconductor). Mirror `GGG / IRI` → G `#c:glass_panes` ×3, I `minecraft:iron_ingot` ×2, R `#ad_astra:steel_rods` ×1
  → 2 mirrors.
- **Spec:** STEEL energy, 10 E/t tracking drive while running; slots 3–5 inputs, 6–7 outputs (size 8).
- **Recipes** (`starbound_frontier:solar_smelting/<name>`, `min_heat` in heat units; mirrors needed in brackets):

  | Name | Inputs | Output | Min heat | Time | Reached at (mirrors needed) |
  |---|---|---|---|---|---|
  | `iron_doubling` / `gold_doubling` / `copper_doubling` | 1 `#c:raw_materials/iron` / `gold` / `copper` | 2 ingots | 256 | 100 | Earth (16), Moon (11), Mars (22), Mercury (4), Glacio (19), every orbit (≤ 11); not Venus surface |
  | `desh_doubling` | 1 `#ad_astra:raw_desh` | 2 `ad_astra:desh_ingot` | 512 | 100 | Moon (22), Mercury (8), Earth/Moon orbit (16), Mars orbit (22), Venus orbit (11), Mercury orbit (8), Glacio orbit (15) |
  | `ostrum_doubling` | 1 `#ad_astra:raw_ostrum` | 2 `ad_astra:ostrum_ingot` | **576** | 100 | Moon (24), Mercury (9), Earth/Moon orbit (18), **Mars orbit (24)**, Venus orbit (12), Mercury orbit (8), Glacio orbit (16) |
  | `calorite_doubling` | 1 `#ad_astra:raw_calorite` | 2 `ad_astra:calorite_ingot` | 1,024 | 100 | Mercury (16), Venus orbit (22), Mercury orbit (15) |
  | `etrium` | 1 `#ad_astra:desh_ingots` + 1 `#ad_astra:ostrum_ingots` + 1 `starbound_frontier:graphite` | 2 `ad_astra:etrium_ingot` | 1,280 | 200 | **Mercury (20), Mercury orbit (18) only** |

  Below `min_heat` → `INSUFFICIENT_HEAT` (aux A = heat, aux B = needed).
- **Side config (frozen):** `[0] SLOT input (3–5)`, `[1] SLOT output (6,7)`, `[2] ENERGY`.
- **Upgrades:** yes (time and drive energy only; heat is not changed). **Redstone:** 4 modes.

### 3.11 Combustion Turbine — `combustion_turbine` (MVP)
- **Function:** burns fluid fuels for power. The oil-to-power route on Earth, the energy carrier on Mars, the methane
  burner on Glacio and Venus.
- **Crafting:** `SFS / GMG / SES` → S ×4, F `ad_astra:fan` ×1, G `ad_astra:gas_tank` ×2, M, E `ad_astra:steel_engine` ×1.
- **Spec:** STEEL buffer (20,000 E, pushes 150 E/t); extract-only energy view; charge type `POWER_ITEM`; tank capacity
  5,000; tanks `[0] fuel in` (filter: fluids listed in `combustion_fuels`), `[1] oxidiser in` (filter: `ad_astra:oxygen`).
- **Fuels** (`data/starbound_frontier/industry/combustion_fuels/*.json`
  `{ "fluid": id, "energy_per_mb": int, "mb_per_tick": int }`):

  | Fluid | E per mB | mB/t | Output | Oxidiser when the planet has no oxygen |
  |---|---|---|---|---|
  | `ad_astra:fuel` | 40 | 2 | 80 E/t | 1 mB/t O₂ |
  | `starbound_frontier:methane` | 15 | 4 | 60 E/t | 2 mB/t O₂ |
  | `ad_astra:hydrogen` | 4 | 10 | 40 E/t | 5 mB/t O₂ (exactly one Electrolyzer's by-product) |

  Not accepted: `ad_astra:cryo_fuel`, `ad_astra:oil`, anything else (filter). Oxidiser rule: 1 mB `ad_astra:oxygen`
  per 2 mB of fuel burned when `OxygenApi.API.hasOxygen(level)` is false (planet-wide, not fakeable by a distributor);
  missing → `NO_OXIDIZER`. Fuel missing → `MISSING_INPUT`. Buffer full → `IDLE` (no fuel burned).
- **Slots (size 3):** 0 battery (charges items); 1 drain-in → 2 drain-out (fuel or oxygen containers).
- **Side config (frozen):** `[0] SLOT input (1)`, `[1] SLOT output (2)`, `[2] ENERGY (push)`, `[3] FLUID input (0,1)`.
- **Upgrades:** no. **Redstone:** 4 modes (gates burning and push).

### 3.12 Geothermal Generator — `geothermal_generator` (MVP, Venus and Mercury)
- **Function:** steady power from adjacent lava. Sources are not consumed. Built on Earth, useful only on hot worlds.
- **Crafting:** `SOS / CMC / SOS` → S ×4, O `minecraft:obsidian` ×2, C `#c:ingots/copper` ×2, M.
- **Spec:** geothermal (50,000 E buffer, pushes 250 E/t); extract-only energy view; charge type `POWER_ITEM`.
- **Output:** checked on `neighborChanged` and every 100 t over the 6 neighbours, at most 5 sources counted: each lava
  **source** block (`FluidState.isSource()` and `#minecraft:lava`) gives `10 × H(T)` E/t (total floored),
  `H(T) = clamp(1 + (T − 15) / 150, 0.25, 4)` with planet-wide T. **Lava counts only where H ≥ 2.0** (Venus 3.99,
  Mercury 2.01); elsewhere the status is `NO_HEAT_SOURCE` with aux A = 1 ("Too cold for geothermal") and output 0.

  | Site | 5 lava sources | Notes |
  |---|---|---|
  | Venus | 199 E/t | natural deltas are mostly one block deep: 3–4 sources typical (120–160 E/t) |
  | Mercury | 100 E/t | delta lava is natural |
  | Earth, Nether, Glacio, Mars, Moon, orbits | 0 (`NO_HEAT_SOURCE`, too cold) | H < 2.0 |
- No lava adjacent (on Venus/Mercury) → `NO_HEAT_SOURCE` with aux A = 0.
- **Slots (size 1):** 0 battery. **Side config (frozen):** `[0] ENERGY (push)`. **Upgrades:** no. **Redstone:** 4 modes
  (gates generation and push).

### 3.13 Accumulator — `accumulator` (MVP)
- **Function:** Earth-tier battery block before the Energizer (Mars). Keeps its charge when broken.
- **Crafting:** `SRS / EME / SRS` → S ×4, R `minecraft:redstone_block` ×2, E `ad_astra:etrionic_capacitor` ×2, M.
- **Spec:** accumulator (400,000 E, I/O 500 E/t); insert+extract view; slot 0 charges an item.
- Ad Astra cables treat a charged battery as a source: the handbook tells players to wrench the charging cable side to
  INSERT and the discharge side to EXTRACT. Side-config PUSH faces push directly into adjacent machines.
- **Slots (size 1):** 0 battery. **Side config (frozen):** `[0] ENERGY`. **Upgrades:** no. **Redstone:** gates its own
  push only.

### 3.14 Industrial Fluid Tank — `industrial_fluid_tank` (MVP)
- **Function:** one any-fluid tank (Ad Astra has none; the Fuel Depot only takes `#ad_astra:fuel`). Players carry
  gases between bases by breaking it: the fluid stays on the item (`ad_astra:fluids` component), the only
  interplanetary logistics method, and always personal.
- **Class:** extends `ContainerMachineBlockEntity` directly (no energy, no battery slot, not an `EnergyProvider`, so
  cables never connect); menu extends `BaseConfigurableContainerMenu` (Ad Astra's `MachineScreen` checks
  `instanceof MachineMenu` before touching a battery slot).
- **Crafting:** `SGS / GTG / SGS` → S ×4, G `#c:glass_blocks/colorless` ×4, T `ad_astra:steel_tank` ×1.
- **Spec:** single tank 32,000 mB, any one fluid; raw `SimpleFluidStorage` exposed (single tank, depot pattern, all
  external changes committed).
- **Slots (size 4):** 0 drain-in → 1 drain-out; 2 fill-in → 3 fill-out.
- **Side config (frozen):** `[0] SLOT input (0,2)`, `[1] SLOT output (1,3)`, `[2] FLUID (PUSH/PULL, 1,000 mB/t)`.
- **Upgrades:** no. **Redstone:** gates push/pull. Comparator = fill.

### 3.15 Deferred to 🛠 Stage 3.1
- **Bio-Reactor** (`bio_reactor`): biomass + water → `ad_astra:oil`. Not in this release; the renewable fuels of
  Stage 3 are methane and cryo fuel. Its design (biomass tags, 40 t at 15 E/t per item) is recorded in `NEXT_STEPS.md` (🛠 Stage 3.1).
- **Mars thermal vents** (`thermal_vent` worldgen block + geothermal bonus). Deferred: a `minecraft:ore` feature centred
  on the surface rarely places anything, the block would be destructible, and vents would only appear in new chunks.
  If revived: a `simple_block` feature with a `block_predicate_filter`, an unbreakable or self-restoring block, and at
  most 2 vents (20 E/t each) per generator.
- VDC heliostat-mirror recipe.

### 3.16 Expanded Ad Astra machines
- **E1 Fuel Refinery** ✅: `RefiningRecipeMixin` scales `input()`/`result()` (5 → 405 droplets = 5 mB). 5 mB/t at
  30 E/t = 6 E per mB; 1,000 mB of oil refines in ~200 t (was 17 mB in 300 t).
- **E2 Cryo Freezer** ✅: `CryoFreezingRecipeMixin` scales `result()`. Ice 1 mB, packed ice 2, blue ice 10, ice shard
  25 mB of cryo fuel (60 t at 40 E/t: 96 E/mB). Its crafting recipe stays ostrum (Mars): the compact, no-gas-chain
  ice → cryo machine; the CRL is the scalable H₂/O₂ one.
- **E3 Compressor:** `data/starbound_frontier/recipe/compressing/etrium_plate_from_compressing_etrium_ingot.json`
  (`ad_astra:etrium_ingot` → 1 `ad_astra:etrium_plate`, 100 t, 20 E/t) and `..._etrium_block.json`
  (`ad_astra:etrium_block` → 9 plates, 800 t, 20 E/t). New recipes in our namespace, not overrides.
- **E4 Etrionic Blast Furnace:** blasting `data/starbound_frontier/recipe/blasting/sintered_regolith_tile.json`
  (`#starbound_frontier:regolith` = moon_sand, mars_sand → `sintered_regolith_tile`, 100 t, xp 0.1; also works in a
  vanilla blast furnace; no conflict, vanilla glass is a *smelting* recipe). Steel without coal: `graphite` joins
  `#minecraft:coals`, which Ad Astra's alloying recipe already accepts. Side effect (documented): graphite also crafts
  torches and campfires; it is **not** a furnace fuel.
- **E5 Oxygen Loader:** `OxygenLoadingRecipeMixin` (name-only, `remap = false`) `@ModifyReturnValue` on
  `OxygenLoadingRecipe.input()`: an ingredient that accepts both `minecraft:water` and `ad_astra:fuel` is replaced by
  a cached `SizedFluidIngredient(FluidIngredient.of(FluidResource.of(Fluids.WATER)), amount)`. This covers the
  loader's tank filter and `matches()`. If it cannot apply, the handbook warns that the loader eats fuel, oil and cryo
  fuel as "water".
- Not changed: Water Pump, Oxygen Distributor, Gravity Normalizer, Energizer, Solar Panel, Coal Generator, NASA
  Workbench.

---

## 4. New resources, items and fluids

### 4.1 Fluids (4 new; reused: `ad_astra:hydrogen`, `oxygen`, `oil`, `fuel`, `cryo_fuel`, `minecraft:water`)

Each has still + flowing fluid, a `LiquidBlock`, a bucket item (`<name>_bucket`), our own still/flow textures,
fluid tags `#c:<name>` and `#starbound_frontier:<name>`. None joins `#minecraft:water`.

| Id | Made by | Uses (≥ 2) |
|---|---|---|
| `starbound_frontier:nitrogen` | ATX (Earth, Glacio; trace on Mars) | polymer synthesis; superconductor annealing |
| `starbound_frontier:carbon_dioxide` | ATX (Mars, Venus) | Sabatier → methane; Bosch → graphite |
| `starbound_frontier:methane` | Sabatier (Mars, Venus), clathrate (Glacio) | rocket fuel grade 1.2 (`#ad_astra:fuel`); polymer; Combustion Turbine |
| `starbound_frontier:sulfuric_acid` | ATX (Venus only) | circuit etching; venus_sand leaching |

Hydrogen (Ad Astra, previously unused): cryo fuel, Sabatier, Bosch, zero-g crystals, turbine. Oxygen: cryo fuel,
suits, distributors, clamps, turbine oxidiser.

### 4.2 Items and blocks

| Id | Kind | Made by | Uses (≥ 2) |
|---|---|---|---|
| `graphite` | item, tag `#minecraft:coals` | CHR Bosch (Mars/Venus CO₂, iron catalyst) | steel alloying without coal (EBF); etrium (Solar Furnace); drill heads |
| `polymer_sheet` | item | CHR polymer (methane + N₂) | Radiation Shielding; Orbital Cryotank; industrial Spare Parts Kits |
| `etched_circuit_board` | item | CHR acid etching (Venus) | Efficiency Upgrade; etrium capacitor recipe; Guidance Computer; industrial Spare Parts Kits |
| `zero_g_crystal` | item | ZGC (orbit) | Speed Upgrade; superconductor wire |
| `superconductor_wire` | item | CRL annealing (≤ −20 °C) | Efficiency Upgrade; 🛠 Stage 4 interstellar drive (one MVP use, accepted in §14 M6) |
| `sintered_regolith_tile` | item | blasting moon_sand/mars_sand | Ablative Heat Shield; Solar Furnace |
| `drill_head` | item, max damage 512 | crafting `ODO / OGO` (ostrum plates ×4, diamond, graphite) | Deep Core Drill consumable |
| `speed_upgrade` | item | crafting `RGR / SZS / RGR` (R redstone ×4, G gold ingot ×2, S ×2, Z zero_g_crystal ×1) | every processing machine |
| `efficiency_upgrade` | item | crafting `WCW / ESE` (W superconductor_wire ×2, C etched_circuit_board ×1, E `ad_astra:etrium_plate` ×2, S ×1) | every processing machine |
| `machine_casing` | block | crafting `ISI / SRS / ISI` (I ×4, S ×4, R `#ad_astra:steel_rods` ×1) → 2 | every new machine; drill ring |
| `heliostat_mirror` | block | crafting `GGG / IRI` → 2 | Solar Furnace field |

Ad Astra items that gain a source or a use (no assets copied; only recipes):

| Ad Astra id | New source | New use |
|---|---|---|
| `ad_astra:etrium_ingot`, `etrium_plate`, `etrium_nugget`, `etrium_block` | Solar Furnace (Mercury); compressor plates; 9↔1 nugget/ingot/block crafting | Efficiency Upgrade; capacitor recipe |
| `ad_astra:etrionic_capacitor` | new recipe `starbound_frontier:etrionic_capacitor_from_etrium`: `ECE / RDR / ECE` (E etrium_plate ×4, C etched_circuit_board ×2, R redstone ×2, D diamond ×1) → 3 | (existing) |
| `ad_astra:photovoltaic_etrium_cell` | VDC ×3 yield | (existing) |
| `ad_astra:desh_nugget`, `ostrum_nugget`, `calorite_nugget`, `ice_shard` | Regolith Processor | ice shard: Electrolyzer melting (250 mB) |
| `ad_astra:hydrogen` | Electrolyzer | CRL, CHR, ZGC, turbine |

Not given a source in Stage 3 (🛠 Stage 4 foundations): `ad_astra:etrionic_core`, `photovoltaic_vesnium_cell`,
`etrium_rod`, Helium-3.

### 4.3 Data formats introduced

**`atmosphere_gases`** — new optional field on `data/starbound_frontier/starbound/celestial_bodies/*.json`
(`CelestialBody.atmosphereGases`, `List<GasFraction>`, default empty):
```json
"atmosphere_gases": [
  { "fluid": "starbound_frontier:carbon_dioxide", "fraction": 0.90 },
  { "fluid": "starbound_frontier:sulfuric_acid",  "fraction": 0.06 },
  { "fluid": "minecraft:water",                   "fraction": 0.04 }
]
```
Values: earth N₂ 0.78 / O₂ 0.21; mars CO₂ 0.95 / N₂ 0.03; venus as above; glacio N₂ 0.78 / O₂ 0.21; moon, mercury
none. Default for bodies without the field (addon planets): breathable → N₂ 0.78 / O₂ 0.21, else none. Orbits use
atmosphere 0. At most 3 gases (ATX tank count).

**`fuel_grades`** — `data/starbound_frontier/starbound/fuel_grades/<name>.json`, highest `priority` wins:
```json
{ "fluid": "starbound_frontier:methane", "density": 1.2, "priority": 80 }
{ "tag": "ad_astra:efficient_fuel", "density": 1.6, "priority": 100 }
{ "fluid": "ad_astra:fuel", "density": 1.0, "priority": 90 }
```
Anything unmatched = `FuelGrade.FOREIGN` (0.85). Blank = 1.0. If the data is missing the hard-coded Stage 2 order
plus methane 1.2 is used, so Stage 1–2 numbers in `TESTING.md` stay valid.

**`combustion_fuels`** — `data/starbound_frontier/industry/combustion_fuels/<name>.json`
`{ "fluid": "<fluid id>", "energy_per_mb": int, "mb_per_tick": int }` (§3.11).

**`ProcessRecipe`** — used by every new recipe type (`electrolysis`, `chemical_reaction`, `cryogenic_liquefaction`,
`regolith_processing`, `vacuum_deposition`, `zero_g_crystallization`, `solar_smelting`). Fluid amounts are written in
**millibuckets** (`"millibuckets"`, CSL's own mB codecs) and stored in platform units.
```json
{
  "type": "starbound_frontier:chemical_reaction",
  "time": 20,
  "energy_per_tick": 60,
  "energy_scaling": "none",                          // "none" | "cold" (CRL m(T))
  "min_heat": 0,                                     // solar_smelting only
  "item_inputs":  [ ],                               // [{ "ingredient": <vanilla Ingredient>, "count": 1 }]
  "fluid_inputs": [ { "ingredient": { "fluid": "starbound_frontier:carbon_dioxide" }, "millibuckets": 50 },
                    { "ingredient": { "fluid": "ad_astra:hydrogen" },                "millibuckets": 200 } ],
  "item_outputs": [ ],                               // [{ "item": { "id": "...", "count": 2 }, "chance": 1.0 }]
  "fluid_outputs":[ { "id": "starbound_frontier:methane", "millibuckets": 100 },
                    { "id": "minecraft:water", "millibuckets": 100, "tank": 1 } ],
  "environment":  { }                                // optional EnvironmentRequirement
}
```
`fluid_inputs[i].ingredient` is CSL's `FluidIngredient` (`{"fluid": id}` or `{"tag": id}`; never `#minecraft:water`).
Order: `item_inputs[i]` → the machine's input slot *i*, `fluid_inputs[i]` → its input tank *i*; `fluid_outputs[k]` →
output tank `tank` if given, else *k*; item outputs go to the first output slot that fits.

**`EnvironmentRequirement`** (all fields optional; also used in code for machine-level gates):
```json
{ "in_orbit": true, "microgravity": true, "vacuum": true, "requires_sky": true,
  "min_atmosphere": 0.01, "max_planet_gravity": 0.2,
  "min_ambient_temperature": -300, "max_ambient_temperature": -20, "requires_planet_oxygen": false }
```

**Other data:** `industry/drill_backfill.json` `{ "<dimension id>": "<block id>", "default": "minecraft:cobblestone" }`;
block tags `drill_targets`, `drill_blacklist`, item tag `regolith`, `machine_upgrades`.

---

## 5. Energy progression

### 5.1 Generators by era (Ad Astra E, no new unit)

| Era | Source | Output | Where it is best |
|---|---|---|---|
| Industrial | Ad Astra Coal Generator | 20 E/t, 1,600 t per coal (32,000 E) | Earth, Venus, Glacio (coal deposits); graphite does **not** burn |
| Industrial | Combustion Turbine on refinery fuel | 80 E/t (40 E per mB, refining costs 6) | Earth (oil); anywhere fuel is shipped (+ oxidiser off Earth/Glacio) |
| Industrial | Accumulator | 400,000 E buffer | everywhere (solar nights) |
| Early space | Ad Astra Solar Panel (desh) | `solar_power` E/t by day; cheap PV cells from the VDC | Mercury orbit 72, Mercury 64, Venus orbit 48, Glacio orbit 36, Earth/Moon orbit 32, Moon 24 |
| Early space | Combustion Turbine on hydrogen | 40 E/t (energy storage, ~50 % round trip) | Moon (O₂ oxidiser from the same Electrolyzer) |
| Interplanetary | Combustion Turbine on methane | 60 E/t | Glacio (no oxidiser), Venus, Mars |
| Interplanetary | Geothermal Generator on lava | 10 × H(T) E/t per source, ≤ 5, only if H ≥ 2.0 | Venus 199 (typ. 120–160), Mercury 100 |
| Interplanetary | Ad Astra Energizer (ostrum) | 2,000,000 E; cheaper capacitors from etrium later | – |
| 🛠 3.1 | Thermal vents (Mars) | – | – |
| 🛠 Stage 4 | Fusion (Moon He-3 + superconductors); fission would need a new ore (none in Ad Astra) | – | – |

### 5.2 Per-site energy summary (daytime solar; averages are half)

| Site | Solar panel | Geothermal (5 lava) | Turbine fuel made locally | Coal | Character |
|---|---|---|---|---|---|
| Earth | 16 | ✗ | refinery fuel (80 E/t, a real source while oil lasts) | ✓ | balanced; oil power |
| Moon | 24 | ✗ | hydrogen (storage only) | ✗ | solar + accumulators |
| Mars | 12 (orbit 24) | ✗ | methane, hydrogen (storage only); imported fuel is the only extra source | ✗ | energy-poor by design |
| Venus | 8 | 199 (typ. 120–160) | methane | ✓ | geothermal world |
| Mercury | 64 | 100 | – | ✗ | solar and geothermal |
| Glacio | 14 | ✗ | clathrate methane, no oxidiser (storage only) | ✓ | coal colony |
| Orbits | 24–72 | ✗ | – (imported, + oxidiser) | ✗ | solar stations |

### 5.3 No free-energy loops (proof)

Assumptions: water is free (Water Pump, §0.12); every machine carries **two Efficiency cards** (energy ×0.64, the
cheapest possible case); by-product oxygen used as oxidiser is counted as free; CO₂ is charged its full ATX cost on
Venus (400 E per cycle for 108 mB, all charged to CO₂: 3.70 E/mB, best case 2.37 E/mB).

| Loop | Cost to make 1 mB (best case, ×0.64) | Turbine recovers | Ratio | Result |
|---|---|---|---|---|
| Hydrogen (Electrolyzer, 8 E/mB) | 5.12 E/mB | 4 E/mB | 0.78 | loss |
| Electrolysis + Sabatier + turbine on Venus: per 100 mB methane = 200 mB H₂ (1,024) + reaction 20 t × 60 E (768) + 50 mB CO₂ (118); the 100 mB water returned is worth nothing (water is free) | 19.1 E/mB | 15 E/mB | 0.79 | loss |
| Same on Mars (CO₂ 105.5 E/mB, best case 67.5) | 51.7 E/mB | 15 E/mB | 0.29 | loss |
| Methane via clathrate (Glacio, 30 E/mB) | 19.2 E/mB | 15 E/mB | 0.78 | loss |
| Hydrogen burned with its own by-product O₂ (one Electrolyzer feeds one turbine) | 80 E/t (51.2 best case) | 40 E/t | 0.78 | loss |
| Cryo fuel | 21–36 E/mB | not burnable | – | – |
| Graphite (Bosch) | 4,000 E + 200 mB H₂ + an iron nugget | not a furnace fuel | – | – |
| Refinery fuel from oil wells | 6 E/mB (Ad Astra machine, no upgrade slots) | 40 E/mB | 6.7 | gain, but oil is finite (like coal) |
| Geothermal | 0 | 100–199 E/t | – | intended renewable; Venus/Mercury only, ≤ 5 sources per generator |

Without upgrades every loop loses at least 50 % (hydrogen 8 → 4, Venus methane 29.9 → 15, clathrate 30 → 15). The
GameTest `noFreeEnergyLoops` recomputes this table from the loaded recipe and `combustion_fuels` data and fails if any
non-oil loop's best-case ratio reaches 0.9.

---

## 6. Fuel progression (FuelGrade)

| Step | Where | Chain | Fuel (grade) | Engine compatibility |
|---|---|---|---|---|
| 1 | Earth | oil well → Fuel Refinery (✅ fixed, 6 E/mB) | `ad_astra:fuel` (1.0) | all except Cryogenic Engine |
| 2 | Moon, then every orbit | water (Earth water shipped in an Industrial Fluid Tank, Moon ice/regolith ice melted in the Electrolyzer, later a Water Pump) → Electrolyzer → CRL (21,000 E per 1,000 mB) | `ad_astra:cryo_fuel` (1.6) | all; required by Cryogenic Engine |
| 2b | Mars onward | ice → Ad Astra Cryo Freezer (✅ fixed, 25 mB per ice shard) | cryo_fuel (1.6) | all |
| 3 | Venus (only option), Mars, Glacio | CO₂ + H₂ → Sabatier; permafrost → clathrate | `starbound_frontier:methane` (1.2) | all except Cryogenic Engine |
| 4 | Mercury | none on the surface (CRL too hot); Mercury orbit CRL from imported H₂/O₂ | import / orbital cryo | – |
| 5 | Glacio | permafrost → methane (30 E/mB); ice/snow → ELX → CRL ×0.81 | methane 1.2 / cryo 1.6 | – |

Justification for adding methane: it has production chains (Mars, Venus, Glacio), it is the only locally makeable
fuel on Venus, and it is compatible with every Ad Astra rocket tier through `#ad_astra:fuel`. Hydrogen is **not** a
rocket fuel (hydrogen + oxygen is already cryo fuel); it only burns in the turbine.

**Stage 1–2 balance shift (accepted, §14 H6).** Moon-made cryo fuel extends range — that is the point of industry. The
travel model is linear in 1/density, so a stock Tier 2 (6,000 mB) on Earth → Mars → Earth needs:

| Fuel | Earth → Mars | Mars → Earth | Round trip | Fits 6,000 mB? |
|---|---|---|---|---|
| standard 1.0 | 4,319 | 2,961 | 7,280 | ✗ (unchanged Stage 2 claim) |
| methane 1.2 | ≈ 3,600 | ≈ 2,468 | ≈ 6,068 | ✗ (just over; not asserted, within rounding) |
| cryo 1.6 | ≈ 2,700 | ≈ 1,851 | ≈ 4,551 | ✓ |

`travelModelLimitsRange` keeps asserting that the standard-fuel round trip does **not** fit and adds an assertion that
the cryo round trip **does**. `SPACECRAFT_DESIGN.md`, `PLANET_SPECIALIZATION.md` and `TECHNOLOGY_PROGRESSION.md` say
"on standard fuel" where they state the Mars limit.

Implementation:
- `data/ad_astra/tags/fluid/fuel.json`: `{"replace": false, "values": ["starbound_frontier:methane",
  "starbound_frontier:flowing_methane"]}` (a tag addition, not a recipe override). Not added to `efficient_fuel` (the
  Cryogenic Engine keeps refusing it).
- `travel/FuelGrade.density(FluidResource)` delegates to a new `travel/FuelGrades` reload listener (`fuel_grades`
  data, §4.3) and falls back to the Stage 2 order. Constants `STANDARD`, `CRYOGENIC`, `FOREIGN` stay; add
  `METHANE = 1.2`.
- Effect on range at equal tank: methane +20 % Δv over standard fuel; cryo +60 %.

---

## 7. Spacecraft integration (Stage 1–2 recipe changes)

Recipe ids stay the same, so `everyStageOneItemHasASurvivalRecipe` / `everyStageTwoItemHasASurvivalRecipe` still find
them; only ingredients change.

| Recipe (`data/starbound_frontier/recipe/…`) | Before | After | Earliest body before → after | Why |
|---|---|---|---|---|
| `fuel_depot.json` | 4 steel_plate, 3 steel_tank, bucket, **fluid_pipe_duct** | 4 steel_plate, 3 steel_tank, bucket, **minecraft:hopper** | Moon → **Earth** | removes the hidden desh gate; an Earth depot fuels the first flight |
| `ablative_heat_shield.json` | 4 ostrum_plate, **4 obsidian**, coal_block | 4 ostrum_plate, **4 sintered_regolith_tile**, coal_block | Mars → Mars | ceramic ablator from Moon/Mars regolith |
| `radiation_shielding.json` | **4 iron_block**, 4 desh_plate, 1 ostrum_plate | **4 polymer_sheet**, 4 desh_plate, 1 ostrum_plate | Mars → Mars (chemical plant) | hydrogen-rich polymer is real radiation shielding |
| `orbital_cryotank.json` | 4 calorite_plate, **2 ice_shard**, 2 ostrum_tank, calorite_tank | 4 calorite_plate, **2 polymer_sheet**, 2 ostrum_tank, calorite_tank | Venus → Venus | insulation |
| `guidance_computer.json` | `PGP / RXR / PAP`, A = **gold_ingot** | `PGP / RXR / PCP`, C = **etched_circuit_board** | Earth → **Venus** | real avionics; optional component (no hull requires it), so no circularity |
| new `spare_parts_kit_industrial.json` (shapeless) | – | 2 `ad_astra:steel_plate`, 1 polymer_sheet, 1 etched_circuit_board → **6** kits | – (Mars + Venus) | bulk maintenance for Stage 2 wear; the cheap 2-kit Earth recipe stays |

Unchanged on purpose (and why):
- Engines (`vacuum_engine`, `cryogenic_engine`, `heavy_lift_engine`), `auxiliary_fuel_tank`, `lattice_truss_frame`,
  `landing_gear`, `cargo_module`: keep Stage 2 balance; they already use planetary metals.
- `life_support_module`, `battery_bank`, `emergency_beacon`, `fuel_canister`, `field_guide`, `shipyard_console`,
  `spare_parts_kit` (2-kit): Earth-tier on purpose (crewed flight and recovery must not depend on industry).
- `solar_array`: recipe unchanged; its PV cells now come 3× cheaper from the VDC. ✅ Its parked charging now scales
  with the planet's sunlight (`solar_power / 16`: Mercury ×4, Venus ×0.5), implemented in `SpacecraftEntity`.
- `docking_clamp`: stays Moon tier via `fluid_pipe_duct` (crewed hulls need desh anyway). Documented.
- NASA Workbench hulls: unchanged.

Industrial acquisition paths for everything the spacecraft needs:

| Spacecraft need | Stage 3 source |
|---|---|
| standard fuel | ✅ fixed Refinery (oil) |
| cryo fuel | CRL (Moon/orbits cheapest), ✅ fixed Cryo Freezer |
| methane | Sabatier, clathrate |
| oxygen (life support, clamp) | Electrolyzer (by-product), ATX (Earth/Glacio), Oxygen Loader |
| energy (clamp, console) | turbine, geothermal, solar, Accumulator |
| spare parts kits | industrial 6-kit recipe (polymer + circuit board) |
| Guidance Computer | circuit board (Venus) |
| engines, Life Support Module | unchanged Stage 2 recipes (their metals come from drill/doubling) |
| desh/ostrum/calorite | Deep Core Drill, Solar Furnace doubling, regolith trickle |
| steel off Earth | graphite (Bosch) + EBF |

---

## 8. Dependency graph and reachability

### 8.1 Graph

```mermaid
flowchart LR
  subgraph EARTH[Earth - T0]
    oil[oil wells] --> fuel[fuel 1.0]
    fuel --> TURB[Combustion Turbine]
    water[water] --> ELX[Electrolyzer] --> H2[hydrogen] & O2[oxygen]
    air[air] --> ATXe[ATX] --> N2[nitrogen]
    redstone[redstone, gold, copper, amethyst, lapis]
    steel[steel, iron] --> T1[T1 rocket]
    fuel --> T1
  end
  T1 --> MOON & EORB
  subgraph MOON[Moon - T1]
    desh[desh] --> T2[T2 rocket]
    desh --> CRL[Cryogenic Liquefier]
    H2 --> CRL
    O2 --> CRL
    CRL --> cryo[cryo fuel 1.6]
    msand[moon_sand] --> tile[sintered tile]
    desh --> VDC[Vacuum Deposition] --> pv[PV cells]
  end
  subgraph EORB[Earth/Moon orbit - T1 + desh station]
    desh --> station[station]
    station --> ZGC[Zero-G Crystallizer]
    redstone --> ZGC
    H2 --> ZGC
    ZGC --> zgc[zero_g_crystal]
    cryo --> stage[lunar fuel staging depot]
  end
  zgc --> speed[Speed Upgrade]
  redstone --> speed
  zgc --> sc[superconductor wire]
  N2 --> sc
  CRL --> sc
  T2 --> MARS
  cryo --> MARS
  subgraph MARS[Mars - T2]
    ostrum[ostrum] --> T3[T3 rocket]
    ATXm[ATX] --> CO2[carbon dioxide]
    CO2 --> CHR[Chemical Reactor]
    H2 --> CHR
    CHR --> CH4[methane 1.2] & graphite[graphite]
    CH4 --> poly[polymer sheet]
    N2 --> poly
    ostrum --> head[drill head]
    graphite --> head
    head --> DRILL[Deep Core Drill]
  end
  ostrum --> hs[Ablative Heat Shield]
  tile --> hs
  poly --> rs[Radiation Shielding]
  desh --> rs
  ostrum --> rs
  ostrum --> SLF[Solar Furnace]
  tile --> SLF
  T3 --> VENUS & MERC
  hs --> VENUS
  rs --> MERC
  subgraph VENUS[Venus - T3 + heat shield]
    calorite[calorite] --> T4[T4 rocket]
    acid[sulfuric acid] --> circ[etched circuit board]
    lava[delta lava] --> GEO[Geothermal]
  end
  circ --> gc[Guidance Computer]
  circ --> kits[industrial spare kits]
  poly --> kits
  subgraph MERC[Mercury - T3 + radiation shielding]
    SLF --> etrium[etrium]
    graphite --> etrium
  end
  circ --> eff[Efficiency Upgrade]
  etrium --> eff
  sc --> eff
  T4 --> GLACIO
  cryo --> GLACIO
  subgraph GLACIO[Glacio - T4 + vacuum engine + orbit departure]
    perma[permafrost] --> CH4g[methane]
  end
```

### 8.2 Reachability table

A body is reachable when its rocket tier, landing requirement and the fuel to get there can be produced from bodies
already reached. "✓ from" lists the earliest body that supplies each mandatory input.

| Era | Newly reachable | Mandatory inputs to get there | ✓ from (all earlier) |
|---|---|---|---|
| I Industrial | Earth | – | – |
| II Early space | Moon, Earth orbit, Moon orbit | T1 rocket: steel, iron, copper (lightning rod), standard fuel (2,070 mB Earth→Moon) | Earth (oil, iron, coal, copper) |
| II | orbital stations (Earth/Moon orbit) | 64 iron plate, 32 steel ingot, 32 desh ingot, 32 desh plate | Earth + Moon |
| III Interplanetary | Mars, Mars orbit | T2 rocket: 69 desh + steel parts; fuel: standard (Earth; a round trip needs a refuel) or cryo (CRL on the Moon from Earth/Moon water; a T2 round trip fits) | Earth, Moon |
| III | Venus, Venus orbit | T3 rocket: ostrum + desh + steel; **Ablative Heat Shield** = ostrum + sintered tile (moon/mars sand) + coal block; fuel: standard/cryo | Earth, Moon, Mars |
| III | Mercury, Mercury orbit | T3 rocket; **Radiation Shielding** = polymer (methane from Mars CO₂ + H₂ from water; N₂ from Earth or Mars) + desh + ostrum; Mercury-orbit station also needs calorite (Venus) | Earth, Moon, Mars (+ Venus for the station only) |
| IV Interstellar | Glacio, Glacio orbit | T4 rocket: calorite + ostrum + desh; Vacuum Engine (ostrum, ice shard); cryo fuel (Moon CRL); departure from an orbital station (desh); optional Orbital Cryotank (calorite + polymer) | Earth, Moon, Mars, Venus |

Proof of no circularity, item by item (every Stage 3 input that sits on a path to a new body, plus every changed
Stage 1–2 recipe):

| Input | Earliest source | First mandatory use | Reached before that use? |
|---|---|---|---|
| hydrogen, oxygen | Earth (ELX, Earth tier) | CRL cryo fuel (optional for Mars, needed for the Cryogenic Engine and the Glacio route) | ✓ |
| cryo fuel via CRL | Moon (CRL needs desh) | Glacio route | ✓ (Moon ≪ Glacio) |
| sintered_regolith_tile | Moon or Mars sand | Heat Shield (Venus) | ✓ (Mars ≪ Venus) |
| carbon dioxide | Mars or Venus ATX | polymer → Radiation Shielding (Mercury) | ✓ via Mars |
| nitrogen | Earth ATX (or Mars trace) | polymer | ✓ |
| methane | Mars Sabatier | polymer | ✓ |
| polymer_sheet | Mars | Radiation Shielding (Mercury), Orbital Cryotank (optional, T3+) | ✓ |
| zero_g_crystal | Earth orbit (after the Moon) | Speed Upgrade, superconductor — neither is on any travel path | ✓ (optional) |
| superconductor_wire | Moon/Mars/orbit cold + Earth copper | Efficiency Upgrade only | ✓ (optional) |
| graphite | Mars/Venus (iron nugget from Earth) | steel off Earth, etrium, drill heads — not on any travel path | ✓ (optional) |
| drill_head | Mars (ostrum + graphite) | Deep Core Drill — not on any travel path (ores are also hand-mined) | ✓ (optional) |
| etched_circuit_board, sulfuric acid | Venus | Efficiency Upgrade, capacitor alt, Guidance Computer (optional component), industrial kits | ✓ (all optional) |
| etrium | Mercury | Efficiency Upgrade, capacitor alt — optional | ✓ |
| Fuel Depot (rewired) | Earth | none mandatory | ✓ (earlier than Stage 2) |
| Combustion Turbine, Accumulator, Industrial Fluid Tank | Earth | none mandatory | ✓ |

No **Stage 3 product** made on Glacio, Mercury or Venus is required to reach any body (Venus calorite ore for the Tier 4
rocket and the Venus/Mercury/Glacio-orbit stations is Ad Astra's own gate, unchanged). Nothing produced on Mars is required to
reach Mars. Nothing produced in orbit is required to reach any body. The GameTest `stage3GateIngredients` enforces
this with a hand-written table of gate items and their ingredients (§11).

---

## 9. Technology eras

| Era | Bodies | Key unlocks | Exit gate |
|---|---|---|---|
| **I Industrial** | Earth | steel/plates (Ad Astra), Coal Generator, ✅ fixed Refinery, **Combustion Turbine on oil fuel**, Electrolyzer (+ ice melting), ATX (N₂/O₂), Chemical Reactor (idle until CO₂), Regolith Processor, Accumulator, Industrial Fluid Tank, Fuel Depot. Deep Core Drill and Geothermal Generator are craftable but idle (no heads; too cold) | T1 rocket + fuel |
| **II Early space** | Moon, Earth/Moon orbit | desh; moon_sand trickle; **CRL cryo fuel ×0.25**; VDC PV cells; first station; lunar fuel staging in Moon orbit; **Zero-G Crystallizer**; Speed Upgrade; superconductors | T2 rocket |
| **III Interplanetary** | Mars, Venus, Mercury + orbits | CO₂ chemistry (methane, graphite with iron catalyst, polymer), **drill heads → Deep Core Drill** (×0.58 energy on the Moon), sintered tiles → heat shield, polymer → radiation shielding, Solar Furnace (ostrum doubling from 576, Mars orbit included), sulfuric acid → circuits → Guidance Computer and industrial spare kits, **Geothermal on Venus/Mercury**, **etrium on Mercury**, Efficiency Upgrade, etrium capacitors | T3 → T4 rocket, vacuum engine, cryo, station departure |
| **IV Interstellar complete** | Glacio + orbit | breathable colony: permafrost methane, turbine without oxidiser, local coal steel, local zero-g/superconductor chain, return-trip fuel | – |
| **V Advanced engineering foundations** | all | every machine upgraded (speed + efficiency), etrium energy storage, 🛠 3.1 Bio-Reactor and Mars thermal vents, 🛠 Stage 4 hooks: interstellar drive (superconductor + etrium + zero-g crystal), etrionic core, vesnium cells, He-3/fusion | – |

---

## 10. Handbook chapters and advancements

### 10.1 Field Guide chapters (append to `assets/starbound_frontier/guide/chapters.json`, files in `guide/chapters/`)

Eight chapters: `industry_basics` (side config, wrench, redstone modes, status lines incl. venting, upgrades, container
slots, chunk loading rule), `power` (per-site table §5.2, turbine fuels and oxidiser, geothermal only on Venus/Mercury,
accumulator wrench rule), `fluids_and_gases` (tanks, output-first rule, never `#minecraft:water`, water is unlimited
with a pump, the Industrial Fluid Tank as personal cargo, Oxygen Loader note), `fuel_production` (§6 tables and
FuelGrade, the Mars round trip on cryo), `mining` (drill, drill heads, backfill, exhaustion, regolith), `multiblocks`
(drill ring, mirror field, heat table), `industry_planets` (one chapter, one section per world and one for orbits, §2
in words), `progression_map` (§8.2 in words). Update the existing `planets` chapter and the
`role.starbound_frontier.<body>.1-3` lang lines (remove "Future:"). Icons: the machine block of each chapter.

### 10.2 Advancements (`data/starbound_frontier/advancement/industry/*.json`, own tab, non-mandatory)

Twelve advancements, ten of them plain `minecraft:inventory_changed`. One custom criterion
`starbound_frontier:industry_event` with fields `event` (string, required: `completed` | `multiblock_formed`),
optional `machine` (block id) and optional `dimension` (dimension id); fired for players within 24 blocks, at most once
per machine per 100 t.

| Id | Parent | Title idea | Criterion |
|---|---|---|---|
| `root` | – | Planetary Industry | `inventory_changed` `starbound_frontier:machine_casing` (background: our own texture) |
| `split_water` | root | Splitting Water | `inventory_changed` `starbound_frontier:electrolyzer` |
| `lunar_cryo` | split_water | Cold Comfort | `industry_event` `event: completed`, `machine: starbound_frontier:cryogenic_liquefier`, `dimension: ad_astra:moon` |
| `thin_air` | split_water | Thin Air | `inventory_changed` `starbound_frontier:carbon_dioxide_bucket` (CO₂ exists only on Mars and Venus) |
| `sabatier` | thin_air | Red Planet Chemistry | `inventory_changed` `starbound_frontier:methane_bucket` |
| `off_world_steel` | sabatier | Steel Without Coal | `inventory_changed` `starbound_frontier:graphite` |
| `shielded` | sabatier | Plastic Armour | `inventory_changed` `starbound_frontier:polymer_sheet` |
| `circuitry` | thin_air | Etched | `inventory_changed` `starbound_frontier:etched_circuit_board` |
| `weightless` | root | Grown in Free Fall | `inventory_changed` `starbound_frontier:zero_g_crystal` |
| `tuned` | weightless | Tuned Up | `inventory_changed` with two requirement groups OR-ed: `speed_upgrade` or `efficiency_upgrade` |
| `deep_core` | root | Deep Core | `industry_event` `event: multiblock_formed`, `machine: starbound_frontier:deep_core_drill` |
| `sunforged` | root | Sunforged | `inventory_changed` `ad_astra:etrium_ingot` |

---

## 11. Test plan

GameTests run in the overworld only; planet behaviour goes through pure functions or `WorldSelfTest`. **Rate tests**
(our machines and Ad Astra's) start measuring at the first produced output and measure over a window of at least
70 t, asserting mB per tick (Ad Astra re-resolves recipes only every 50 t).

### 11.1 GameTests (`src/gametest/java/com/starboundfrontier/test/stage3/*`)

| Test | Owner | Checks |
|---|---|---|
| ✅ `refineryRateIsCorrectedOnFabric`, ✅ `cryoFreezerRateIsCorrectedOnFabric` | done (`Stage2GameTests`) | 1,000 mB oil → 950–1,000 mB fuel in 320 t; 25 mB cryo per ice shard |
| `oxygenLoaderRateMeasured` | WP6 | from the first output, over ≥ 70 t: records mB/t of O₂; fails if < 3 mB/t |
| `oxygenLoaderRejectsFuel` | WP6 | `ad_astra:fuel` cannot enter the loader's water tank (E5); skipped with a logged note if the mixin is not applied |
| `travelModelLimitsRange` (edit, `StarboundGameTests`) | WP6 | standard-fuel T2 Mars round trip does not fit (unchanged); cryo round trip fits (H6) |
| `methaneFuelGrade` | WP6 | `FuelGrade.density(methane)` = 1.2; cryo 1.6; fuel 1.0; foreign 0.85; Cryogenic Engine refuses methane |
| `electrolyzerSplitsWater` | WP2 | from first output over 100 t: +1,000 mB H₂, +500 mB O₂ (10/5 mB/t) at 80 E/t; refuses `ad_astra:fuel` in the water tank (A2) |
| `electrolyzerMeltsIceInstantly` | WP2 | 4 ice in the drain slot → +4,000 mB within 4 t, no energy used; with 500 mB free, a 1,000 mB ice block waits |
| `electrolyzerVentsOxygen` | WP2 | O₂ tank full → H₂ keeps rising, status `VENTING`, aux A = oxygen id; H₂ tank full → `TANK_FULL`, no progress |
| `atmosphereEarth` | WP2 | ATX in open air, measured over 80 t from first output: +124.8 mB N₂ / +33.6 mB O₂ (±2 mB); roof above → `NO_SKY` |
| `extractorForeignGasPure` | WP2 | gas-to-tank assignment for a tank holding a foreign fluid: kept, extractable, gas vented |
| `chemicalReactorSabatier` / `Polymer` / `Etching` | WP2 | exact in/out amounts and times, outputs in their tanks |
| `chemicalReactorBoschSteering` | WP2 | with an iron nugget Bosch runs and Sabatier does not (methane stays 0); without, Sabatier runs and no graphite appears |
| `chemicalReactorVentsWater` | WP2 | water tank full → Sabatier keeps making methane (`VENTING`) |
| `liquefierEarthRate` | WP2 | 2,000 mB H₂ + 1,000 mB O₂ → 1,000 mB cryo at 200 E/t on Earth, 10 mB/t measured over ≥ 70 t from first output |
| `fluidContainerSlots` | WP2 | water bucket in ELX drain slot → +1,000 mB, empty bucket out; empty Ad Astra gas tank in the fill slot → filled with H₂; a bucket is never half-drained |
| `zeroGRefusesOverworld`, `vdcRefusesOverworld` | WP3 | `NOT_IN_ORBIT` / `NO_VACUUM`, no progress |
| `regolithLunarCycle` | WP3 | one operation = 50 t at 15 E/t; outputs only from the chance table |
| `drillMinesRealOre` | WP4 (own batch `stage3_drill`) | ring + controller + head over a placed 3-ore column: mines exactly 3, backfills cobblestone, head damage 3, then `DEPOSIT_EXHAUSTED`; break one casing → `STRUCTURE_INCOMPLETE`; remove head → `NO_DRILL_HEAD` |
| `drillOutputFullPausesWithoutLoss` | WP4 (batch `stage3_drill`) | full output → ore stays in the world, no wear, nothing lost or duplicated |
| `drillBlacklistPure` | WP4 | `ancient_debris`, `nether_quartz_ore`, bedrock, spawner are not targets; `moon_desh_ore` is |
| `solarFurnaceHeat` | WP4 | 16 mirrors on Earth by day = heat 256: raw iron doubles; at night → `NIGHT`, progress kept; remove a mirror → `INSUFFICIENT_HEAT` |
| `solarThresholdsPure` | WP4 | heat per site × recipe `min_heat`: Mars orbit (576) doubles ostrum, Venus orbit (1,152) does not make etrium |
| `turbineBurnsFuel` | WP5 | on Earth: fuel 2 mB/t → 80 E/t, methane 60 E/t, hydrogen 40 E/t, no oxygen used; cryo fuel and oil refused by the filter |
| `turbineOxidiserPure` | WP5 | oxygen demand per fuel when `planetOxygen` is false; `NO_OXIDIZER` without O₂ |
| `geothermalRefusesEarth` | WP5 | real generator next to 5 lava sources on Earth → `NO_HEAT_SOURCE` (too cold), 0 E/t |
| `accumulatorKeepsCharge` | WP5 | break + place keeps exactly the stored energy; no copy left behind |
| `tankKeepsFluidOnce` | WP5 | Industrial Fluid Tank break/place round trip keeps 32,000 mB; dropped item count 1; cables do not connect |
| `liquefierColdFactorPure` | WP0 | `ColdScaling.factor(T)` for 15, −20, −65, −123.75, −173, −270, 70 → 1.00, 0.81, 0.57, 0.25, 0.25, 0.25, 1.30; 71 refused |
| `geothermalScalingPure` | WP0 | H(T): Venus 3.99, Mercury 2.01 usable; Earth/Nether 1.00, Glacio 0.77, Mars 0.47 refused |
| `environmentChecksPure` | WP0 | `EnvironmentSnapshot` gates over synthetic snapshots for all 12 sites (Mercury and Glacio included) return the §2.1 matrix |
| `upgradeModifiers` | WP0 | 2× speed: time ×0.49, E/t ×2.25; per-tick carry 2.04 op/t; yields unchanged |
| `regolithRollPure` | WP0 | `ChanceOutput.roll` with a fixed seed over 100,000 draws within ±1 % of each chance (no machine ticks) |
| `sideConfigLengthGuard` | WP0 | loading NBT with a shorter and a longer `SideConfig` list does not crash and yields the current length |
| `viewsRestrictExternalAccess` | WP0 | `FluidApi.BLOCK.find` on any face cannot extract input tanks or insert into outputs; `EnergyApi` on a consumer cannot extract |
| `transactionAbortRollsBack` | WP0 | Fabric `Transaction` insert into the `FluidStorage.SIDED` view, abort → unchanged |
| `hopperRules` | WP0 | hopper cannot pull inputs or push into outputs/battery/upgrade slots |
| `fluidPushDirection` | WP0 | output side PUSH moves fluid out at ≥ 100 mB/t into an adjacent Fuel Depot / tank (A7 regression) |
| `brownoutKeepsProgress` | WP0 | cut power mid-operation → progress unchanged; restore → completes |
| `redstoneModes` | WP0 | each of the 4 modes gates progress and auto-I/O |
| `saveLoadRoundTrip` | WP9 | every MVP machine mid-operation: progress, items, tanks, energy, side config, redstone mode survive `saveWithFullMetadata`/`loadWithComponents` (incl. `sbf$afterLoad`) |
| `noFreeEnergyLoops` | WP9 | §5.3 recomputed from loaded data with 2× Efficiency; every non-oil ratio < 0.9 |
| `stage3RecipesExist` | WP9 | every new item/block has a survival recipe |
| `stage3GateIngredients` | WP9 | hand-written table: each gate item (tier rockets via NASA Workbench, ablative_heat_shield, radiation_shielding, vacuum_engine, CRL, station recipes) → its ingredients → the era each ingredient becomes available; asserts no ingredient is from a later era than the gate. Replaces the generic closure test |

### 11.2 WorldSelfTest (phase 1 build, phase 2 restart)

Phase 1 (force-load one site per dimension, then un-force when done). Mercury and Glacio are covered by the pure tests.
1. **Moon:** ELX + CRL fed by API with water; from first output over ≥ 70 t: 10 mB/t cryo at 50 E/t (×0.25);
   ATX → `NO_ATMOSPHERE`; VDC makes 3 PV cells; drill with a head mines placed `ad_astra:moon_desh_ore` at 70 E/t;
   geothermal → `NO_HEAT_SOURCE`.
2. **Mars:** ATX yields 15.16 mB CO₂ per 80 t (from first output); CHR Sabatier makes methane; polymer; turbine on methane → `NO_OXIDIZER`
   without O₂, 60 E/t with it; CRL factor 0.57.
3. **Venus:** ATX acid and water; Geothermal with 5 placed lava sources = 199 E/t; CRL → `TOO_HOT`.
4. **Earth orbit:** ZGC makes a crystal; with a Gravity Normalizer field over it → `GRAVITY_FIELD`; CRL ×0.25; Solar
   Furnace with 18 mirrors by day doubles raw ostrum (heat 576).
5. **Unloaded pause:** record progress of a running machine, release the forced chunk, advance 400 t, re-load: progress
   identical (± the ticks before unload completed), outputs identical.
6. **Methane flight:** fill a Tier 3 rocket with methane in a Fuel Depot on Venus; the navigation estimate uses
   density 1.2.
7. Write all states to `build/selftest/selftest-industry.txt`.

Phase 2: every machine's progress, items, tanks, energy, multiblock status, drill cursor and drill-head damage match
the file; no item or fluid counts increased.

### 11.3 ClientShots

After `14_field_guide`: `15_electrolyzer`, `16_atmospheric_extractor_status`, `17_chemical_reactor`,
`18_cryogenic_liquefier`, `19_deep_core_drill`, `20_solar_furnace_field`, `21_industry_guide`.

---

## 12. Implementation work breakdown

### 12.1 Shared interfaces (owned by WP0; everyone codes against these)

Package root `com.starboundfrontier.industry`. Names and signatures of external types below were verified with
`javap`/source (Ad Astra 1.16.26, CSL 0.0.10, Resourceful Lib for 1.21.1, Minecraft 1.21.1 Mojang names).

**External API used (verified):**

| Library | Type / member | Note |
|---|---|---|
| Ad Astra | `common.blocks.base.MachineBlock` (`FACING`, `POWERED`, `LIT`; `entity(BlockState)` public, from `BasicEntityBlock`; `protected MapCodec<? extends BaseEntityBlock> codec()`; `useWithoutItem` → `ContentMenuProvider.openMenu`) | ticker: `time = gameTime − pos.hashCode()`, calls `serverTick` then `internalServerTick` |
| Ad Astra | `common.blockentities.base.ContainerMachineBlockEntity(BlockPos, BlockState, int containerSize)` | abstract `getDefaultConfig()` (from `SideConfigurable`), `getSideConfig()`, `tickSideInteractions(BlockPos, Predicate<Direction>, List<ConfigurationEntry>)`, `canFunction()`, `createMenu(int, Inventory, Player)`, `getSlotsForFace`, `loadAdditional`/`saveAdditional`; implements `ContentMenuProvider<PositionContent>`, `WorldlyContainer`, `BasicContainer` |
| Ad Astra | `common.blockentities.base.EnergyContainerMachineBlockEntity` | `getChargeSlotType()` → `ChargeSlotType {NONE, POWER_MACHINE, POWER_ITEM}`; `maxInsertExtract()`; `getEnergyStorage()` = `getEnergy(null)` |
| Ad Astra | `MachineBlockEntity.saveAdditional/loadAdditional` | persists `energy` only if `getEnergy(null) instanceof SimpleValueStorage`, `fluids` only if `getFluids(null) instanceof SimpleFluidStorage` |
| Ad Astra | `common.blockentities.base.sideconfig.{ConfigurationEntry(ConfigurationType, Configuration, Component), ConfigurationType {SLOT, ENERGY, FLUID}, Configuration {NONE, PUSH, PULL, PUSH_PULL}}` | NBT key `"SideConfig"` (ListTag of compounds) |
| Ad Astra | `common.menus.base.MachineMenu<T extends BlockEntity & SideConfigurable & Container>(MenuType<?>, int, Inventory, T)`; `BaseConfigurableContainerMenu<T extends BlockEntity & SideConfigurable>`; `BaseContainerMenu<T>` | abstract: `getContainerInputEnd()`, `getInventoryStart()`, `getPlayerInvYOffset()`, `addMenuSlots()`, `addConfigSlots()`; `MachineMenu.addMenuSlots()` adds `BatterySlot(entity, 0)` |
| Ad Astra | `common.menus.configuration.{SlotConfiguration(int index, int x, int y), EnergyConfiguration(int, int, int, ValueStorage), FluidConfiguration(int, int, int, CommonStorage<FluidResource>, int tank)}` | `index` = side-config entry |
| Ad Astra | `common.menus.content.PositionContent` (`SERIALIZER`, `getOrNull(Optional<PositionContent>, Level, Class<T>)`); `common.menus.slots.CustomSlot.noPlace(Container, int, int, int)` | |
| Ad Astra | `client.screens.base.MachineScreen<M extends BaseContainerMenu<E>, E extends ContainerMachineBlockEntity>(M, Inventory, Component, ResourceLocation texture, ResourceLocation slotTexture, int width, int height)` | `renderLabels` overridable; battery widget only if `menu instanceof MachineMenu` |
| Ad Astra | `common.registry.ModDataManagers.{VALUE_CONTENT, FLUID_CONTENTS}`; `common.utils.TransferUtils.{push,pull}{Energy,Items}Nearby(ContainerMachineBlockEntity, BlockPos, …, ConfigurationEntry, Predicate<Direction>)`; `common.utils.ModUtils.relative(BlockEntity, Direction)`; `common.constants.PlanetConstants.ZERO_GRAVITY_THRESHOLD` (0.05f) | |
| Ad Astra | `api.planets.PlanetApi.API.{isSpace(Level), getSolarPower(Level)}`; `api.systems.GravityApi.API.getGravity(Level[, BlockPos])`; `TemperatureApi.API.getTemperature(Level)` (`short`); `OxygenApi.API.hasOxygen(Level[, BlockPos])` | |
| Ad Astra | `common.recipes.machines.{RefiningRecipe, CryoFreezingRecipe, OxygenLoadingRecipe}` records: `input()` (`SizedFluidIngredient` / `Ingredient`), `result()` (`ResourceStack<FluidResource>`) | mixin targets, name-only |
| CSL | `energy.impl.SimpleValueStorage(Object, DataManager<Long>, long)`; `fluid.impl.SimpleFluidStorage(Object, DataManager<FluidStorageData>, int size, long limit)` + `filter(int, Predicate<FluidResource>)` | both `UpdateManager`; persist on `update()` |
| CSL | `storage.base.{CommonStorage<T> (size, get(int) → StorageSlot<T>, insert/extract(T, long, boolean)), StorageSlot<T> (getLimit(T), getResource, getAmount, isResourceValid, insert/extract), ValueStorage, UpdateManager<T> (createSnapshot, readSnapshot, update, static batch(Object...))}` | |
| CSL | `fluid.util.{FluidProvider.BlockEntity (getFluids(Direction)), FluidStorageData}`; `energy.EnergyProvider.BlockEntity (getEnergy(Direction))`; `fluid.FluidApi.{BLOCK, ITEM}`; `energy.EnergyApi.BLOCK`; `context.impl.IsolatedSlotContext(ItemStack)`; `storage.util.TransferUtil.move(StorageIO, StorageIO, T, long, boolean)` | |
| CSL | `resources.ResourceStack<T>(T resource, long amount)` (`FLUID_MB_CODEC`, `FLUID_STREAM_CODEC`, `withCount`); `resources.fluid.FluidResource` (`MAP_CODEC` field `"id"`, `of(Fluid)`, `isOf`, `BLANK`); `resources.fluid.ingredient.SizedFluidIngredient(FluidIngredient, long)` (`NESTED_MB_CODEC` fields `"ingredient"`/`"millibuckets"`, `STREAM_CODEC`, `test(ResourceStack)`, `getAmount()`); `FluidIngredient.of(FluidResource...)`; `resources.fluid.util.FluidAmounts.{toPlatformAmount, toMillibuckets}` | no `FluidResourceAmount` type exists |
| Resourceful Lib | `common.menu.MenuContentHelper.create(MenuFactory<T, C>, MenuContentSerializer<C>) → MenuType<T>`; `MenuFactory<T, C>.create(int id, Inventory inv, Optional<C> content)` | Ad Astra's `ModMenus` pattern |
| Minecraft | `RecipeType` has no `simple(...)` in 1.21.1 (anonymous instance); `RecipeSerializer<T> {MapCodec<T> codec(); StreamCodec<RegistryFriendlyByteBuf, T> streamCodec();}`; `Recipe<I extends RecipeInput>`; `ContainerData`; `StreamCodec.composite` takes at most 6 fields | |

**Contract** (bodies abbreviated; every public/protected signature is binding):

```java
// ======================================================================== industry/core
package com.starboundfrontier.industry.core;

public enum MachineRole { CONSUMER, GENERATOR, STORAGE }

/** One tank. Output tanks first (index 0..n), then inputs. Same capacity for every tank of a machine. */
public record TankSpec(boolean output, boolean byproduct, @Nullable Predicate<FluidResource> filter) {
    public static TankSpec primaryOutput() { return new TankSpec(true, false, null); }
    public static TankSpec byproductOutput() { return new TankSpec(true, true, null); }
    public static TankSpec input(Predicate<FluidResource> filter) { return new TankSpec(false, false, filter); }
}

/** Fluid-container slot pairs (M3). -1 = pair absent. */
public record FluidSlots(int drainIn, int drainOut, int fillIn, int fillOut) {
    public static final FluidSlots NONE = new FluidSlots(-1, -1, -1, -1);
}

public record MachineSpec(long energyCapacity, long maxIo, MachineRole role, boolean upgrades,
                          int tankCapacityMb, List<TankSpec> tanks, FluidSlots fluidSlots) {
    public static final long STEEL_CAP = 20_000, STEEL_IO = 150, DESH_CAP = 50_000, DESH_IO = 250;
    public int firstMachineSlot() { return upgrades ? 3 : 1; }
    public int[] outputTanks();   // indices with output == true, ascending (primary before by-product by construction)
    public int[] inputTanks();
}

/** Status line; ordinals are append-only (§3.0). */
public enum MachineStatus {
    IDLE, RUNNING, NO_RECIPE, MISSING_INPUT, NO_ENERGY, OUTPUT_FULL, TANK_FULL, REDSTONE_DISABLED, NOT_IN_ORBIT,
    GRAVITY_FIELD, PRESSURISED, NO_VACUUM, TOO_HOT, TOO_WARM_FOR_RECIPE, NO_ATMOSPHERE, NO_SKY, NIGHT, NO_HEAT_SOURCE,
    STRUCTURE_INCOMPLETE, INSUFFICIENT_HEAT, DEPOSIT_EXHAUSTED, AREA_NOT_LOADED, NO_OXIDIZER, VENTING, NO_DRILL_HEAD;
    public enum Tone { GO, WAIT, STOP, NEUTRAL }
    public Tone tone();                              // per §3.0 table
    public String translationKey();                  // "status.starbound_frontier." + lower-case name
    public static MachineStatus byOrdinal(int ordinal);   // out of range -> IDLE
}

/** Result of a gate check (machine level or recipe environment). */
public record Gate(MachineStatus status, int auxA, int auxB) {
    public static final Gate PASS = new Gate(MachineStatus.RUNNING, 0, 0);
    public boolean passed() { return status == MachineStatus.RUNNING; }
}

/** ContainerData, 6 shorts. Server reads fields; client menu writes into the client block entity's copy. */
public final class MachineData implements ContainerData {
    public static final int PROGRESS = 0, TOTAL = 1, STATUS = 2, AUX_A = 3, AUX_B = 4, ENERGY_PER_TICK = 5, COUNT = 6;
    public int get(int index); public void set(int index, int value); public int getCount();   // values clamped to short
    public void set(MachineStatus status, int auxA, int auxB);
    public void progress(int progress, int total); public void energyPerTick(long e);
}

public record UpgradeModifiers(double time, double energy) {
    public static final UpgradeModifiers NONE = new UpgradeModifiers(1.0, 1.0);
    public static final double SPEED_TIME = 0.7, SPEED_ENERGY = 1.5, EFFICIENCY_ENERGY = 0.8;
    public static UpgradeModifiers of(ItemStack a, ItemStack b);   // tags/items from IndustryItems
    public int ticks(int recipeTime) { return Math.max(1, (int) Math.round(recipeTime * time)); }
    public long energyPerTick(long base) { return Math.max(1, (long) Math.ceil(base * energy)); }
    public double operationsPerTick() { return 1.0 / time; }        // time-1 recipes: carried fraction
}

/** Role views; each implements ValueStorage and UpdateManager<Long> delegating to the raw storage (A9). */
public final class EnergyViews {
    public static ValueStorage forRole(SimpleValueStorage raw, MachineRole role); // CONSUMER insert-only, GENERATOR extract-only, STORAGE both
}

/** What pipes, hoppers-of-fluid and FluidApi see on every face (EXTERNAL), or what the GUI bars read (MENU). */
public final class MachineFluidView implements CommonStorage<FluidResource>, UpdateManager<FluidStorageData> {
    public enum Mode { EXTERNAL, MENU }
    public MachineFluidView(SimpleFluidStorage tanks, List<TankSpec> specs, Mode mode);
    @Override public int size();
    @Override public StorageSlot<FluidResource> get(int tank);   // EXTERNAL: input slots insert-only (filtered), output slots extract-only
    @Override public long insert(FluidResource resource, long amount, boolean simulate);  // EXTERNAL: first input tank whose filter accepts
    @Override public long extract(FluidResource resource, long amount, boolean simulate); // EXTERNAL: output tanks, index order
    @Override public FluidStorageData createSnapshot(); @Override public void readSnapshot(FluidStorageData d); @Override public void update();
}

/** Neighbour fluid transfer in platform units; every neighbour first checked with level.isLoaded. */
public final class FluidIO {
    public static long push(ServerLevel level, BlockPos pos, Direction side, CommonStorage<FluidResource> internal,
                            int[] fromTanks, long mbPerTick);
    public static long pull(ServerLevel level, BlockPos pos, Direction side, CommonStorage<FluidResource> internal,
                            int[] intoTanks, long mbPerTick);
}

/** All-or-nothing container transfers (we do not use Ad Astra's FluidUtils: it can half-drain and never commits). */
public final class FluidContainerSlots {
    public static boolean drain(Container c, int in, int out, CommonStorage<FluidResource> internal, int[] inputTanks);
    public static boolean fill(Container c, int in, int out, CommonStorage<FluidResource> internal, int[] outputTanks);
    // implemented with IsolatedSlotContext + FluidApi.ITEM; caller commits
}

/** B3a: SideConfig list length guard around Ad Astra's ConfigurationEntry.load. */
public final class SideConfigs {
    public static void truncate(CompoundTag tag, int length);   // BEFORE super.loadAdditional (load indexes defaultConfig.get(i))
    public static void pad(List<ConfigurationEntry> live, List<ConfigurationEntry> defaults); // AFTER: append defaults.get(i).copy()
    public static ConfigurationEntry slots(Component title);  public static ConfigurationEntry energy(Component title);
    public static ConfigurationEntry fluid(Component title);  // all default Configuration.NONE
}

/** Neighbour-aware machines (geothermal, drill controller). Called by SBMachineBlock.neighborChanged. */
public interface NeighbourAware { void onNeighbourChanged(BlockPos neighbour); }

/** Custom comparator output (tank, accumulator, drill, solar furnace). */
public interface ComparatorSource { int comparatorSignal(); }

public class SBMachineBlock extends earth.terrarium.adastra.common.blocks.base.MachineBlock {
    public SBMachineBlock(BlockBehaviour.Properties properties, Supplier<? extends BlockEntityType<?>> type);
    @Override public BlockEntityType<?> entity(BlockState state);                 // type.get()
    @Override protected MapCodec<? extends BaseEntityBlock> codec();              // simpleCodec(p -> new SBMachineBlock(p, type))
    @Override public void neighborChanged(BlockState s, Level l, BlockPos p, Block b, BlockPos from, boolean moved); // super + NeighbourAware
    @Override public int getAnalogOutputSignal(BlockState s, Level l, BlockPos p);  // ComparatorSource or super
}

public abstract class SBMachineBlockEntity
        extends earth.terrarium.adastra.common.blockentities.base.EnergyContainerMachineBlockEntity
        implements FluidProvider.BlockEntity, com.starboundfrontier.block.AttachmentBacked {

    public static final int SLOT_BATTERY = 0, SLOT_UPGRADE_A = 1, SLOT_UPGRADE_B = 2;

    protected final MachineSpec spec;
    protected final SimpleValueStorage energy;            // (this, ModDataManagers.VALUE_CONTENT, spec.energyCapacity())
    protected final @Nullable SimpleFluidStorage tanks;   // (this, ModDataManagers.FLUID_CONTENTS, n, toPlatformAmount(cap)) + input filters; null if no tanks
    protected final MachineData data;

    protected SBMachineBlockEntity(BlockPos pos, BlockState state, int containerSize, MachineSpec spec);

    // storage exposure: null = raw (Ad Astra save/load, battery slot); any face = restricted view
    @Override public final ValueStorage getEnergy(@Nullable Direction side);
    @Override public final @Nullable CommonStorage<FluidResource> getFluids(@Nullable Direction side);
    public final @Nullable CommonStorage<FluidResource> fluidsForMenu();   // MachineFluidView.Mode.MENU
    @Override public final long maxInsertExtract();                        // spec.maxIo()
    @Override public ChargeSlotType getChargeSlotType();                   // CONSUMER -> POWER_MACHINE, else POWER_ITEM

    public final ContainerData data();
    public final MachineStatus status();
    protected final void setStatus(MachineStatus status, int auxA, int auxB);
    protected final void setStatus(Gate gate);
    public final UpgradeModifiers upgrades();                              // NONE without upgrade slots
    public final EnvironmentSnapshot environment();                        // cached; refreshed every 20 t and on load

    // side config (frozen per machine): a static final List<ConfigurationEntry> returned by getDefaultConfig()
    @Override public abstract List<ConfigurationEntry> getDefaultConfig();
    @Override protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries); // SideConfigs.truncate -> super -> pad -> own keys "sbf:*"
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries);
    @Override public final void sbf$afterLoad();                           // energy/tanks readSnapshot from ModDataManagers

    // ticking: serverTick runs before Ad Astra's internalServerTick (battery slot, side interactions)
    @Override public final void serverTick(ServerLevel level, long time, BlockState state, BlockPos pos);
        // refresh environment (time % 20), consumeDrainSlotItem every tick, container drain/fill (time % 10),
        // then canFunction() ? machineTick : REDSTONE_DISABLED
    protected abstract void machineTick(ServerLevel level, long time, BlockState state, BlockPos pos);
    @Override public final void tickSideInteractions(BlockPos pos, Predicate<Direction> filter, List<ConfigurationEntry> cfg);
        // wraps filter with level.isLoaded(pos.relative(d)) and calls sideInteractions
    protected abstract void sideInteractions(SideIO io, List<ConfigurationEntry> cfg);

    // items
    protected abstract int[] inputSlots();                // machine + container input slots (hopper-visible)
    protected abstract int[] outputSlots();
    protected boolean isValidInput(int slot, ItemStack stack);
    @Override public final int[] getSlotsForFace(Direction side);
    @Override public final boolean canPlaceItemThroughFace(int slot, ItemStack stack, @Nullable Direction side);
    @Override public final boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction side);

    // fluids (platform units inside, mB at API boundaries)
    protected boolean consumeDrainSlotItem(ItemStack stack);   // hook before container drain; Electrolyzer melts ice here
    protected enum OutputResult { INSERTED, VENTED, BLOCKED }
    /** Primary tank: all-or-nothing (BLOCKED -> TANK_FULL). By-product tank: inserts what fits, discards the rest (VENTED). */
    protected final OutputResult insertOutput(int tank, ResourceStack<FluidResource> stack, boolean simulate);
    protected final void commit();                              // UpdateManager.batch(energy, tanks) + setChanged()

    // advancement helper (implementation in industry/advancement)
    protected final void fireEvent(String event);               // IndustryTrigger.fire(level, pos, event, block id)

    // break/place keeps energy and fluids (Fuel Depot pattern)
    @Override protected void collectImplicitComponents(DataComponentMap.Builder builder);
    @Override protected void applyImplicitComponents(BlockEntity.DataComponentInput input);
    @Override public void removeComponentsFromTag(CompoundTag tag);
}

/** Loaded-only neighbour I/O for one tick. */
public final class SideIO {
    public void pullItems(int[] slots, ConfigurationEntry e);  public void pushItems(int[] slots, ConfigurationEntry e); // TransferUtils
    public void pullEnergy(ConfigurationEntry e);              public void pushEnergy(ConfigurationEntry e);             // TransferUtils
    public void pullFluid(int[] tanks, ConfigurationEntry e, long mbPerTick);
    public void pushFluid(int[] tanks, ConfigurationEntry e, long mbPerTick);                                            // FluidIO
}

public abstract class ProcessingMachineBlockEntity extends SBMachineBlockEntity {
    protected ProcessingMachineBlockEntity(BlockPos pos, BlockState state, int containerSize, MachineSpec spec,
                                           com.starboundfrontier.industry.recipe.ProcessKind kind);
    protected abstract int[] itemInputSlots();    // recipe item_inputs[i] -> itemInputSlots()[i]
    protected abstract int[] itemOutputSlots();
    protected abstract int[] fluidInputTanks();   // recipe fluid_inputs[i] -> fluidInputTanks()[i]
    protected abstract int[] fluidOutputTanks();  // recipe fluid_outputs[k] -> fluidOutputTanks()[tank orElse k]
    protected Gate machineGate(EnvironmentSnapshot env) { return Gate.PASS; }
    protected int heat(EnvironmentSnapshot env) { return 0; }       // Solar Furnace
    protected long extraEnergyPerTick() { return 0; }              // Solar Furnace tracking drive
    protected void onOperation(ProcessRecipe recipe) {}            // after inputs consumed and outputs placed
    public final long energyPerTick(ProcessRecipe r, EnvironmentSnapshot env); // base × (COLD ? ColdScaling.factor(T) : 1) × upgrades
    public final @Nullable RecipeHolder<ProcessRecipe> currentRecipe();
    @Override protected final void machineTick(ServerLevel level, long time, BlockState state, BlockPos pos);
    // loop: select (RecipeSelector) -> machineGate -> recipe environment -> min_heat -> simulate outputs
    //       -> energy for this tick (else NO_ENERGY, progress kept) -> progress += 1 (or ops carry for time-1)
    //       -> on completion consume inputs, place outputs (insertOutput), roll chances, onOperation, commit
}

// ======================================================================== industry/core (menus) + client
public interface MachineDataMenu { ContainerData machineData(); }

public abstract class SBMachineMenu<T extends SBMachineBlockEntity>
        extends earth.terrarium.adastra.common.menus.base.MachineMenu<T> implements MachineDataMenu {
    protected SBMachineMenu(MenuType<?> type, int id, Inventory inventory, @Nullable T entity);
        // super(...); addDataSlots(entity != null ? entity.data() : new SimpleContainerData(MachineData.COUNT))
    @Override protected final void addMenuSlots();     // super (BatterySlot 0) + upgrade slots 1-2 + addMachineSlots()
    protected abstract void addMachineSlots();         // Slot / CustomSlot.noPlace for outputs
    @Override public int getPlayerInvYOffset() { return 119; }   // 184x201 background
    @Override public ContainerData machineData();
}
// Every concrete menu has the Ad Astra constructor pair:
//   public XMenu(int id, Inventory inv, XBlockEntity be)                { super(IndustryMenus.X, id, inv, be); }
//   public XMenu(int id, Inventory inv, Optional<PositionContent> c)    { this(id, inv, PositionContent.getOrNull(c, inv.player.level(), XBlockEntity.class)); }
// and the block entity: @Override public AbstractContainerMenu createMenu(int id, Inventory inv, Player p) { return new XMenu(id, inv, this); }

@Environment(EnvType.CLIENT)
public abstract class SBMachineScreen<M extends BaseContainerMenu<E> & MachineDataMenu, E extends ContainerMachineBlockEntity>
        extends earth.terrarium.adastra.client.screens.base.MachineScreen<M, E> {
    public static final int WIDTH = 184, HEIGHT = 201;
    public static final ResourceLocation SLOT = StarboundFrontier.id("textures/gui/machine/slot.png");
    protected SBMachineScreen(M menu, Inventory inventory, Component title, ResourceLocation background);
        // super(menu, inventory, title, background, SLOT, WIDTH, HEIGHT)
    @Override protected void renderLabels(GuiGraphics g, int mouseX, int mouseY);  // super + status line
    protected Component statusText(MachineStatus status, int auxA, int auxB);      // milli-g, °C, heat, fluid name by raw id
    protected void drawProgress(GuiGraphics g, int x, int y);                      // uses MachineData PROGRESS/TOTAL
}

// ======================================================================== industry/env
package com.starboundfrontier.industry.env;

public record GasFraction(Fluid fluid, double fraction) { public static final Codec<GasFraction> CODEC; }

public record EnvironmentSnapshot(ResourceKey<Level> dimension, boolean space, boolean planetOxygen, boolean localOxygen,
        float planetGravity, float localGravity, short planetTemperature, double atmosphere, List<GasFraction> gases,
        long solarPower, boolean sky, boolean day) {
    /** The only caller of Ad Astra environment APIs (see table above) and of CelestialBodies.INSTANCE.siteOf(dim). */
    public static EnvironmentSnapshot of(ServerLevel level, BlockPos pos);
    public boolean vacuum() { return !planetOxygen && atmosphere == 0 && !localOxygen; }
    public boolean pressurisedVacuumSite() { return !planetOxygen && localOxygen; }
    public boolean microgravity() { return space && planetGravity <= PlanetConstants.ZERO_GRAVITY_THRESHOLD
                                                 && localGravity <= PlanetConstants.ZERO_GRAVITY_THRESHOLD; }
}

public record EnvironmentRequirement(Optional<Boolean> inOrbit, Optional<Boolean> microgravity, Optional<Boolean> vacuum,
        Optional<Boolean> requiresSky, Optional<Double> minAtmosphere, Optional<Double> maxPlanetGravity,
        Optional<Integer> minAmbientTemperature, Optional<Integer> maxAmbientTemperature,
        Optional<Boolean> requiresPlanetOxygen) {
    public static final Codec<EnvironmentRequirement> CODEC;       // §4.3 field names
    public static final StreamCodec<ByteBuf, EnvironmentRequirement> STREAM_CODEC;
    public Gate test(EnvironmentSnapshot s);                       // first failing field -> its status + aux
}

public final class ColdScaling {        // m(T)
    public static final short MAX_TEMPERATURE = 70;
    public static double factor(short t) { return Math.max(0.25, 1 + (t - 15) / 185.0); }
    public static boolean refused(short t) { return t > MAX_TEMPERATURE; }
}
public final class GeothermalScaling {  // H(T)
    public static final double MIN_USABLE = 2.0; public static final int MAX_SOURCES = 5;
    public static double factor(short t) { return Math.clamp(1 + (t - 15) / 150.0, 0.25, 4.0); }
    public static boolean usable(short t) { return factor(t) >= MIN_USABLE; }
    public static long output(short t, int sources) { return usable(t) ? (long) Math.floor(10 * factor(t) * Math.min(sources, MAX_SOURCES)) : 0; }
}
public final class GravityScaling { public static double factor(float g) { return 0.5 + 0.5 * g; } }
public final class CombustionRules {    // turbine oxidiser
    public static long oxidiserMbPerTick(long fuelMbPerTick, boolean planetOxygen) { return planetOxygen ? 0 : (fuelMbPerTick + 1) / 2; }
}

// ======================================================================== industry/recipe
package com.starboundfrontier.industry.recipe;

public enum EnergyScaling implements StringRepresentable { NONE, COLD; public static final Codec<EnergyScaling> CODEC; }

public record SizedItemInput(Ingredient ingredient, int count) {
    public static final Codec<SizedItemInput> CODEC;          // {"ingredient": Ingredient.CODEC_NONEMPTY, "count": int = 1}
    public static final StreamCodec<RegistryFriendlyByteBuf, SizedItemInput> STREAM_CODEC;
    public boolean test(ItemStack stack) { return ingredient.test(stack) && stack.getCount() >= count; }
}
public record ChanceOutput(ItemStack stack, float chance) {
    public static final Codec<ChanceOutput> CODEC;            // {"item": ItemStack.CODEC, "chance": float = 1.0}
    public static final StreamCodec<RegistryFriendlyByteBuf, ChanceOutput> STREAM_CODEC;
    public ItemStack roll(RandomSource random);               // EMPTY or a copy; pure (regolithRollPure)
}
/** Fluid output in mB in JSON, platform units in memory. */
public record FluidOutput(ResourceStack<FluidResource> stack, Optional<Integer> tank) {
    public static final Codec<FluidOutput> CODEC;             // FluidResource.MAP_CODEC ("id") + "millibuckets" + optional "tank"
    public static final StreamCodec<RegistryFriendlyByteBuf, FluidOutput> STREAM_CODEC; // ResourceStack.FLUID_STREAM_CODEC + optional int
}
public record MachineRecipeInput(List<ItemStack> items, List<ResourceStack<FluidResource>> fluids) implements RecipeInput {
    @Override public ItemStack getItem(int index); @Override public int size();
    public ResourceStack<FluidResource> fluid(int index);     // EMPTY_FLUID when absent
}
public record ProcessRecipe(ProcessKind kind, int time, int energyPerTick, EnergyScaling scaling, int minHeat,
        List<SizedItemInput> itemInputs, List<SizedFluidIngredient> fluidInputs, List<ChanceOutput> itemOutputs,
        List<FluidOutput> fluidOutputs, Optional<EnvironmentRequirement> environment)
        implements Recipe<MachineRecipeInput> {
    public static MapCodec<ProcessRecipe> codec(ProcessKind kind);    // fluid_inputs: SizedFluidIngredient.NESTED_MB_CODEC.codec()
    public static StreamCodec<RegistryFriendlyByteBuf, ProcessRecipe> streamCodec(ProcessKind kind); // hand-written (> 6 fields)
    @Override public boolean matches(MachineRecipeInput input, Level level);   // positional items + SizedFluidIngredient.test
    @Override public ItemStack assemble(MachineRecipeInput input, HolderLookup.Provider registries); // first item output copy or EMPTY
    @Override public boolean canCraftInDimensions(int width, int height) { return true; }
    @Override public ItemStack getResultItem(HolderLookup.Provider registries);
    @Override public boolean isSpecial() { return true; }                      // no recipe-book entries
    @Override public RecipeSerializer<?> getSerializer() { return kind.serializer(); }
    @Override public RecipeType<?> getType() { return kind.type(); }
}
/** One RecipeType + RecipeSerializer pair. */
public final class ProcessKind {
    public ProcessKind(ResourceLocation id);   // type = new RecipeType<>() { toString() -> id }; serializer = Serializer(codec(this), streamCodec(this))
    public ResourceLocation id(); public RecipeType<ProcessRecipe> type(); public RecipeSerializer<ProcessRecipe> serializer();
}
public final class RecipeSelector {
    /** Candidates: item inputs present (full counts) and fluid inputs present by type (any amount); more item inputs first
     *  (B1), then by id. Never falls through when the winner's fluid amounts are short (caller reports MISSING_INPUT).
     *  Sorted list cached per RecipeManager. */
    public static Optional<RecipeHolder<ProcessRecipe>> select(Level level, ProcessKind kind, MachineRecipeInput input);
}

// ======================================================================== industry/multiblock
package com.starboundfrontier.industry.multiblock;
public interface MultiblockController { void markStructureDirty(); boolean isFormed(); }
public final class MultiblockHooks {
    /** Box scan around a changed casing/mirror (loaded positions only); marks every controller found dirty. */
    public static void notify(Level level, BlockPos changed, int horizontalRadius, int verticalRadius);
}

// ======================================================================== industry/data (reload listeners, registered by Industry.init)
public final class CombustionFuels { public static Optional<Entry> get(Fluid f); public record Entry(Fluid fluid, int energyPerMb, int mbPerTick) {} }
public final class DrillBackfill  { public static BlockState backfill(ResourceKey<Level> dimension); }

// ======================================================================== industry/advancement (WP0 implements fully)
public final class IndustryTrigger extends SimpleCriterionTrigger<IndustryTrigger.TriggerInstance> {
    public static final IndustryTrigger INSTANCE;   // registered in BuiltInRegistries.TRIGGER_TYPES as starbound_frontier:industry_event
    public static void fire(ServerLevel level, BlockPos pos, String event, ResourceLocation machine); // players within 24 blocks, once per pos per 100 t
    public record TriggerInstance(Optional<ContextAwarePredicate> player, String event,
            Optional<ResourceLocation> machine, Optional<ResourceKey<Level>> dimension) implements SimpleInstance {}
}

// ======================================================================== industry/registry
public final class IndustryRecipes {
    public static final ProcessKind ELECTROLYSIS, CHEMICAL_REACTION, CRYOGENIC_LIQUEFACTION, REGOLITH_PROCESSING,
                                    VACUUM_DEPOSITION, ZERO_G_CRYSTALLIZATION, SOLAR_SMELTING;
    // each: Registry.register(BuiltInRegistries.RECIPE_TYPE, id, kind.type()); Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, id, kind.serializer())
}
public final class IndustryMenus {
    public static final MenuType<ElectrolyzerMenu> ELECTROLYZER = register("electrolyzer", ElectrolyzerMenu::new); // …one per machine
    private static <T extends AbstractContainerMenu> MenuType<T> register(String path, MenuContentHelper.MenuFactory<T, PositionContent> f) {
        return Registry.register(BuiltInRegistries.MENU, StarboundFrontier.id(path), MenuContentHelper.create(f, PositionContent.SERIALIZER));
    }
}
// IndustryBlocks, IndustryItems, IndustryBlockEntities, IndustryFluids: every id of §3–§4 declared up front.
```

**Machine IDs and stub classes WP0 creates** (one package per machine under `industry/machine/`; each stub compiles,
registers, opens an empty menu and shows `IDLE`; the owning package replaces the bodies but must keep class names and
constructor signatures):

| Machine | Package | BE base | Classes (`…BlockEntity`, `…Menu`, `client/industry/screen/…Screen`) |
|---|---|---|---|
| electrolyzer | `electrolyzer` | Processing | `Electrolyzer*` |
| atmospheric_extractor | `extractor` | SBMachine | `AtmosphericExtractor*` |
| chemical_reactor | `reactor` | Processing | `ChemicalReactor*` |
| cryogenic_liquefier | `liquefier` | Processing | `CryogenicLiquefier*` |
| regolith_processor | `regolith` | Processing | `RegolithProcessor*` |
| vacuum_deposition_chamber | `deposition` | Processing | `VacuumDepositionChamber*` |
| zero_g_crystallizer | `crystallizer` | Processing | `ZeroGCrystallizer*` |
| deep_core_drill | `drill` | SBMachine + `MultiblockController`, `NeighbourAware` | `DeepCoreDrill*` |
| solar_furnace | `solar` | Processing + `MultiblockController` | `SolarFurnace*` |
| combustion_turbine | `turbine` | SBMachine (GENERATOR) | `CombustionTurbine*` |
| geothermal_generator | `geothermal` | SBMachine (GENERATOR) + `NeighbourAware` | `GeothermalGenerator*` |
| accumulator | `accumulator` | SBMachine (STORAGE) | `Accumulator*` |
| industrial_fluid_tank | `tank` | `ContainerMachineBlockEntity` + `FluidProvider.BlockEntity` + `AttachmentBacked` + `ComparatorSource`; menu `BaseConfigurableContainerMenu` + `MachineDataMenu` | `IndustrialFluidTank*` |

Other WP0 deliverables: `IndustryClient.init()` registers all 13 screens with `MenuScreens.register` and calls
`IndustryFluidRenderers.init()` (stub); `Industry.init()` called from `StarboundFrontier.onInitialize` after `SBMenus`
registers registries, reload listeners (`CombustionFuels`, `DrillBackfill`, `travel/FuelGrades` stub), the trigger,
and `FluidApi`/`EnergyApi` exposure where CSL's fallback does not already cover our block entities. GUI textures:
`starbound_frontier:textures/gui/machine/<id>.png`, 184×201, slot texture `textures/gui/machine/slot.png`.

Lang: packages never edit `en_us.json`; each writes `tools/lang/stage3/<wp>.json`; WP8 merges with
`tools/lang/merge_lang.py`. Prefixes: `block.`, `item.`, `fluid.`, `status.`, `container.`, `tooltip.`,
`advancement.`, `guide.` under `starbound_frontier`.

### 12.2 Packages (disjoint file ownership)

Paths are relative to `src/main/java/com/starboundfrontier/` (Java), `src/main/resources/` (data/assets) or
`src/gametest/` (tests). "Takes over" = a stub WP0 created; after hand-off only the named package edits it.

| WP | Scope | Owns (files/dirs) | Depends on | Size |
|---|---|---|---|---|
| **WP0 Framework** (built first by one builder; the integrator compiles it before anything else starts) | everything in §12.1; registries for every id; generic resource classes (fluids, buckets, liquid blocks, materials, `drill_head`, upgrade items, `machine_casing` and `heliostat_mirror` blocks with `MultiblockHooks`); stubs for 13 machines; loot tables for every Stage 3 block (`copy_components`); init hooks; `CelestialBody.atmosphereGases` + body JSON values; framework GameTests | `industry/{core,env,recipe,multiblock,data,advancement,registry,resource}/**`, `industry/Industry.java`, stub files in `industry/machine/**` and `client/industry/screen/**`, `client/industry/{SBMachineScreen,IndustryClient,IndustryFluidRenderers(stub)}.java`, `travel/FuelGrades.java` (stub), edits to `StarboundFrontier.java`, `client/StarboundFrontierClient.java`, `space/CelestialBody.java`, `data/starbound_frontier/starbound/celestial_bodies/*.json`, `data/starbound_frontier/loot_table/blocks/<stage3 ids>.json`, `data/minecraft/tags/block/{mineable/pickaxe,needs_iron_tool}.json`, `data/starbound_frontier/tags/block/spacecraft_prohibited.json`, `gametest/resources/fabric.mod.json`, empty classes `test/stage3/*GameTests.java` (taken over per row below), `test/stage3/FrameworkGameTests.java`, `tools/lang/stage3/wp0.json` | – | L |
| **WP1 Resource data & fluid rendering** | fluid/item tags, casing/upgrade crafting, tile blasting, coals tag, fluid renderers | takes over `client/industry/IndustryFluidRenderers.java`; `data/c/tags/fluid/{nitrogen,carbon_dioxide,methane,sulfuric_acid}.json`, `data/starbound_frontier/tags/{item,fluid}/**`, `data/minecraft/tags/item/coals.json`, `data/starbound_frontier/recipe/{machine_casing,speed_upgrade,efficiency_upgrade}.json`, `recipe/blasting/**`, `tools/lang/stage3/wp1.json` | WP0 | S |
| **WP2 Fluid machines** | Electrolyzer (+ ice melt table), ATX, Chemical Reactor, CRL | takes over `industry/machine/{electrolyzer,extractor,reactor,liquefier}/**`, `client/industry/screen/{Electrolyzer,AtmosphericExtractor,ChemicalReactor,CryogenicLiquefier}Screen.java`, `test/stage3/FluidMachineGameTests.java`; owns `recipe/{electrolysis,chemical_reaction,cryogenic_liquefaction}/**`, `recipe/machine/{electrolyzer,atmospheric_extractor,chemical_reactor,cryogenic_liquefier}.json`, `tools/lang/stage3/wp2.json` | WP0 | L |
| **WP3 Solid processing** | Regolith Processor, VDC, ZGC | takes over `industry/machine/{regolith,deposition,crystallizer}/**`, their screens, `test/stage3/SolidMachineGameTests.java`; owns `recipe/{regolith_processing,vacuum_deposition,zero_g_crystallization}/**`, `recipe/machine/{regolith_processor,vacuum_deposition_chamber,zero_g_crystallizer}.json`, `tools/lang/stage3/wp3.json` | WP0 | M |
| **WP4 Multiblocks & mining** | Deep Core Drill (+ head wear), Solar Furnace | takes over `industry/machine/{drill,solar}/**`, their screens, `test/stage3/MultiblockGameTests.java` (batch `stage3_drill`); owns `recipe/solar_smelting/**`, `recipe/machine/{deep_core_drill,solar_furnace,heliostat_mirror,drill_head}.json`, `data/starbound_frontier/industry/drill_backfill.json`, `tags/block/{drill_targets,drill_blacklist}.json`, `tools/lang/stage3/wp4.json` | WP0 | L |
| **WP5 Energy & storage** | Combustion Turbine, Geothermal, Accumulator, Industrial Fluid Tank | takes over `industry/machine/{turbine,geothermal,accumulator,tank}/**`, their screens, `test/stage3/EnergyGameTests.java`; owns `data/starbound_frontier/industry/combustion_fuels/*.json`, `recipe/machine/{combustion_turbine,geothermal_generator,accumulator,industrial_fluid_tank}.json`, `tools/lang/stage3/wp5.json` | WP0 | M |
| **WP6 Ad Astra & spacecraft integration** | compressor etrium, etrium conversions, capacitor recipe, methane fuel tag, data-driven FuelGrade, five rewires, industrial spare kits, Oxygen Loader mixin, H6 test edit | `data/ad_astra/tags/fluid/fuel.json`, `recipe/compressing/**`, `recipe/{etrium_nugget_from_ingot,etrium_ingot_from_nuggets,etrium_block,etrium_ingot_from_block,etrionic_capacitor_from_etrium,spare_parts_kit_industrial}.json`, edits to `recipe/{fuel_depot,ablative_heat_shield,radiation_shielding,orbital_cryotank,guidance_computer}.json`, `travel/FuelGrade.java`, takes over `travel/FuelGrades.java`, `data/starbound_frontier/starbound/fuel_grades/**`, `mixin/OxygenLoadingRecipeMixin.java` + its line in `starbound_frontier.mixins.json`, the `travelModelLimitsRange` edit in `test/StarboundGameTests.java`, takes over `test/stage3/IntegrationGameTests.java`, `tools/lang/stage3/wp6.json` | WP0 | M |
| **WP7 Art & models** | all textures (machines front/side/top, GUI backgrounds, items, fluids, mirror, casing, drill head, advancement background), blockstates, block/item models, contact sheet | `tools/art/industry_textures.py` (new; WP7 owns the one import edit in `generate_textures.py`), `assets/starbound_frontier/{blockstates,models,textures}/**` for Stage 3 ids, `docs/art/contact_sheet.png` | WP0 ids | L (parallel from WP0 hand-off) |
| **WP8 Handbook, advancements, lang** | 8 guide chapters, chapters.json, 12 advancement JSONs, lang merge, role lines | `assets/starbound_frontier/guide/**`, `data/starbound_frontier/advancement/industry/**`, `tools/lang/merge_lang.py`, `assets/starbound_frontier/lang/en_us.json` | WP0–WP6 texts | M |
| **WP9 Tests & docs** | progression/balance tests, save/load, WorldSelfTest phases, ClientShots, docs | `test/stage3/{ProgressionGameTests,PersistenceGameTests}.java`, `test/WorldSelfTest.java`, `test/ClientShots.java`, `docs/{TESTING,PROGRESS,CONTENT_REGISTRY,PLANET_SPECIALIZATION,TECHNOLOGY_PROGRESSION,ARCHITECTURE,DECISIONS,NEXT_STEPS,SPACECRAFT_DESIGN}.md` | all | M |

Order: **WP0 → integrator compile → (WP1, WP2, WP3, WP4, WP5, WP6, WP7 in parallel) → WP8 → WP9.** Machine packages
need only WP0 (crafting recipes reference ids WP0 registered; tags they use are `c:`/`ad_astra:` or created by WP1 with
the same ids). Each package ships its own GameTest class (entrypoint already registered by WP0) and must pass it
before hand-off. A package that needs a change in another package's file asks the integrator; it never edits it.

Definition of done per machine: recipe(s) + crafting + blockstate/model/textures + screen with status line and
progress + lang fragment + GameTests for rate (≥ 70 t from first output), gate, venting where applicable, view
restrictions + handbook paragraph. Loot tables and save/load plumbing come from WP0.

---

## 13. Open risks

1. **Subclassing Ad Astra's machine bases** ties us to their internals (`MachineScreen`, `MenuContentHelper`,
   `ModUtils.getMachineFromMenuPacket`, `ConfigurationEntry.load`). Pinned to `ad_astra >=1.16.26 <1.17`. If it breaks,
   the MIT code can be copied into `industry/core`.
2. **Ad Astra sprites at runtime.** `MachineScreen` draws Ad Astra's energy/fluid bars and options bar. That is use,
   not copying; backgrounds and slots are ours. If the look clashes with `UiTheme`, copy the MIT widget code with our
   sprites (WP7 + WP0).
3. **Cable/battery behaviour** (A8): accumulators need the wrench. Handbook-only mitigation.
4. **Recipe sync.** `ProcessRecipe` must stream to clients (vanilla sends every recipe); a broken hand-written
   `StreamCodec` disconnects clients. Covered by ClientShots joining a world.
5. **Oxygen Loader mixin (E5)** depends on Ad Astra calling `input()` for both the filter and `matches()`; if a future
   version caches the ingredient, the quirk returns. Documented fallback.
6. **CRL vs Cryo Freezer.** At scale the CRL (21–36 E/mB, 10 mB/t) beats the freezer (96 E/mB) on energy; the freezer
   stays the one-block, no-gas-chain option. Accepted (§14 H5); watch in playtests.
7. **Drill head makes the drill Mars-era** and the Guidance Computer Venus-era (both by decision, §14 M2/M7). Early
   ships lose the −12 % transfer option until Venus; existing Guidance Computers in Stage 2 worlds keep working.
8. **Stub hand-off.** WP0 stubs must already have the final class names and constructor signatures; a package that
   needs a different signature blocks on the integrator.
9. **ContainerData is synced as shorts:** keep every value ≤ 32,767 (heat max 1,728; progress ≤ 600 × 1.0;
   energy per tick ≤ 500).
10. **`FuelDepotRegistry` ignores fuel grade** when navigation reports known supply; methane depots will be counted as
    if standard. Document; fix in Stage 4.
11. **Balance numbers are starting values** derived from code, not playtesting. The rate and energy tables above are
    the contract for tests; tune constants in one place (`MachineSpec`, recipe/`combustion_fuels` JSON) and update
    `TESTING.md`.

---

## 14. Decisions log

The adversarial critique of the first draft (blocking B1–B3, high H1–H6, medium M1–M7, 12 nits) was answered by the
integrator with these binding decisions (formerly `docs/STAGE3_DECISIONS_PENDING.md`). Where each one is applied:

| # | Decision | Applied in |
|---|---|---|
| B1 | Chemical Reactor: `bosch_graphite` additionally consumes 1 `#c:nuggets/iron` (catalyst) per operation; Sabatier has no item input. Recipe selection: a recipe whose item inputs are present wins over one without items; a GameTest asserts Sabatier does not run while Bosch has its catalyst, and vice versa. | §3.0 recipe selection, §3.4, `RecipeSelector`, `chemicalReactorBoschSteering` |
| B2 | By-products: `TankSpec` gets `boolean byproduct`. When a by-product output tank is full the machine keeps running and discards the excess (status `VENTING`, amber, aux shows which fluid). No toggle. Primary outputs never vent. | §0.8, §3.0, §3.2–3.4, `insertOutput`, venting GameTests |
| B3a | Side config: truncate/pad the saved `SideConfig` ListTag BEFORE `super.loadAdditional`; implement the real abstract `getDefaultConfig()`. | §3.0, `SideConfigs`, `SBMachineBlockEntity.loadAdditional`, `sideConfigLengthGuard` |
| B3b | Industrial Fluid Tank extends `ContainerMachineBlockEntity` directly (no energy, no battery slot); menu extends `BaseConfigurableContainerMenu`. | §3.14, §12.1 stub table |
| B3c | Ice melting is an instant per-item conversion in the Electrolyzer's input container slot (ice 1,000 mB, packed_ice 1,000, blue_ice 1,000, snow_block 500, ice_shard 250 mB water), done only when the water tank has room; no progress lane. | §3.2, `consumeDrainSlotItem`, `electrolyzerMeltsIceInstantly` |
| B3d | Use real CSL types: `ResourceStack<FluidResource>`, `SizedFluidIngredient` (or our own small records); no invented types. | §4.3, §12.1 (`FluidOutput`, `MachineRecipeInput`) |
| B3e | Machine menus are registered with Resourceful Lib `MenuContentHelper.create(XMenu::new, PositionContent.SERIALIZER)`. | §0.1, §12.1 `IndustryMenus` |
| H1 | No JSON overrides of Ad Astra recipes. Name-only (`remap = false`) MixinExtras `@ModifyReturnValue` on `RefiningRecipe.input()`, `RefiningRecipe.result()`, `CryoFreezingRecipe.result()`: amounts below 81 platform units are multiplied by `FluidAmounts.toPlatformAmount(1)`. Idempotent, independent of data-pack order; covers `matches()`, `craft()` and the tank filters. New `ad_astra:refining`/`cryo_freezing` recipes we ship use platform amounts ≥ 81 (mB × 81). | ✅ implemented (`f5ec2fb`); §0.4, §1.2 A1, §3.16 |
| H2 | Rate tests measure from the first produced output over ≥ 70 ticks, asserting mB per tick. | §11 intro, rate tests |
| H3 | Accept that an Ad Astra Water Pump gives unlimited water inside a sealed base. Remove all water-scarcity claims; ice melting/regolith ice are the early-game path before desh pipes and pumps. | §0.12, §1.2 A14, §2, §6 |
| H4 | Geothermal: lava counts only where the planet-wide heat factor H ≥ 2.0 (Venus, Mercury); elsewhere `NO_HEAT_SOURCE` ("too cold for geothermal"). Thermal vents deferred to 3.1 (no worldgen in this release). Mars gets power from the Combustion Turbine (now MVP) burning its own methane (and hydrogen, fuel); prove no free-energy loop (electrolysis + Sabatier + turbine net negative). | §2 Mars, §2.1, §3.11, §3.12, §3.15, §5 |
| H5 | Electrolyzer: 10 mB water → 10 mB H₂ + 5 mB O₂ at 80 E/t (the hydrogen machine; the Oxygen Loader stays the cheap O₂ source). Cryogenic Liquefier makes cryo fuel only from 20 mB H₂ + 10 mB O₂ → 10 mB cryo (cold factor applies); no ice/water → cryo recipe. Ad Astra Cryo Freezer (Mars/ostrum tier) keeps ice → cryo at its corrected rate. | §3.2, §3.5, §3.16 E2, §13.6 |
| H6 | Accept: Moon-made cryo fuel extends range. Update the Stage 1/2 balance claims and the `travelModelLimitsRange` expectation (assert the cryo trip is feasible, the standard-fuel one not). | §6 balance table, §11 (WP6), corrected docs |
| M1 | Ostrum doubling threshold 576 so Mars orbit qualifies; Moon orbit's role = lunar fuel staging (documented). | §2 Moon/Orbits, §3.10 |
| M2 | Recurring demand: Deep Core Drill consumes a `drill_head` (durability 512 blocks; ostrum + diamond + graphite); new recipe polymer_sheet + etched_circuit_board + steel plates → 6 Spare Parts Kits (old cheap 2-kit recipe stays); regolith processing energy cut so a desh nugget costs ≤ ~25,000 E. | §3.6, §3.9, §4.2, §7 |
| M3 | Every fluid machine has a fill/drain container slot pair (input container → tank; empty container ← output tank), provided by the shared base class. | §0.9, §3.0, per-machine slots, `FluidContainerSlots` |
| M4 | No Bio-Reactor this release (documented); renewable fuels are methane and cryo. | §0.6, §3.15 |
| M5 | Thermal vents deferred (see H4). | §3.15 |
| M6 | Scope cuts: hand-written gate-ingredient table test instead of generic closure; one "Planets" chapter instead of 7; ~12 advancements mostly `inventory_changed`; WorldSelfTest covers Moon, Mars, Venus, Earth orbit (Mercury/Glacio by pure-function tests); defer the heliostat recipe in the VDC; Solar Furnace controller recipe without superconductor. | §3.7, §3.10, §10, §11 |
| M7 | Guidance Computer recipe uses an etched circuit board (optional component, no circularity); parked crewed-ship solar charging scales with the planet's `solar_power / 16` (integrator implements in `SpacecraftEntity`). | §7 (rewire); ✅ solar implemented (`f5ec2fb`) |
| Nits | Fix all 12 LOW items: recipe keys (casing `ISI / SRS / ISI`, capacitor C ×2), criterion fields (`event`/`machine`/`dimension` only; `thin_air` and `sabatier` now `inventory_changed`), thresholds (m(T) floor −123.75 °C, no unreachable upper clamp), `<= ZERO_GRAVITY_THRESHOLD`, pure roll test, drill test in its own batch, graphite-as-coal documented, Oxygen Loader water tag handled by a fluid-id mixin where possible and documented otherwise, extractor gas on a body change = tanks keep contents, `GRAVITY_FIELD` as a scaled int (milli-g), drill excludes `#c:ores/netherite_scrap` and `#c:ores/quartz`. | §3.0 status table, §3.3, §3.5, §3.8, §3.9, §3.16, §4.2, §10.2, §11 |
