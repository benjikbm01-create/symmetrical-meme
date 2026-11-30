# Stage 3 plan: planetary industry

Status: 🛠 **design, not implemented.** Nothing in this file exists in code yet. It is the build contract for Stage 3.
When a section ships, move it to the regular docs with ✅ and record test results honestly in `docs/TESTING.md`.

Inputs: the six Stage 3 audits (planets, machines, materials, infrastructure, our code, design space). Every Ad Astra id
used here was re-checked against the Ad Astra 1.16.26 source and the remapped jar
(`.gradle/loom-cache/remapped_mods/remapped/maven/modrinth/ad-astra-8f637a66/R1Zh2VaO/ad-astra-8f637a66-R1Zh2VaO.jar`).
Where two audits disagreed, the resolution is written next to the claim (see §1.3).

Units used everywhere: **E** = Ad Astra energy (a `long`, equal to one Team Reborn energy unit; no new unit).
**mB** = millibucket; on Fabric 1 mB = 81 droplets (`FluidAmounts.toPlatformAmount`). **t** = game tick (20 t = 1 s).
"Planet-wide" values come from `PlanetApi`/`GravityApi.getGravity(level)`/`TemperatureApi.getTemperature(level)`;
"local" values from the `(level, pos)` overloads, which an Oxygen Distributor or Gravity Normalizer can change.

---

## 0. Decisions in one page

1. **Machines extend Ad Astra's machine framework.** Our base `SBMachineBlockEntity extends
   earth.terrarium.adastra.common.blockentities.base.EnergyContainerMachineBlockEntity`, and our blocks extend
   `MachineBlock` and override `entity(BlockState)`. This gives us the four redstone modes, per-face side config, the
   wrench, Ad Astra's side-config/redstone/clear-tank packets, `MachineMenu`/`MachineScreen`, the battery slot and NBT
   persistence of `energy`/`fluids` for free. We do **not** use `RecipeMachineBlockEntity` (it throws progress away on a
   brownout) or Ad Astra's fluid push/pull helpers (they are inverted and 81× too slow on Fabric). We write our own
   progress loop, fluid I/O, restricted storage views and status/error states.
2. **One recipe record, many recipe types.** All new processing machines read `ProcessRecipe` JSON (one codec, amounts
   in **millibuckets**), each machine with its own `RecipeType` id.
3. **One upgrade system:** two upgrade slots on every processing machine, two cards (Speed, Efficiency).
4. **Fix Ad Astra's Fabric fluid-unit bug by data** (refining and cryo-freezing recipes overridden at the same ids,
   ×81), guarded by a rate-measuring GameTest, with a name-only mixin as the fallback.
5. **Four new fluids** (nitrogen, carbon dioxide, methane, sulfuric acid), **six new materials**, **two upgrade cards**,
   **three structural blocks**. Hydrogen, oxygen, oil, fuel and cryo fuel are Ad Astra's.
6. **One new rocket fuel, methane (grade 1.2)**, the fuel of hot and far worlds. `FuelGrade` becomes data-driven.
7. **14 new machines + 4 expanded Ad Astra machines = 18 machine types**; 12 new machines are MVP, 2 are deferred.
   Two multiblocks (Deep Core Drill, Solar Furnace). One orbit-exclusive process (Zero-G Crystallizer).
8. **Stage 1–2 component recipes are rewired in four places** (Fuel Depot, Ablative Heat Shield, Radiation Shielding,
   Orbital Cryotank); every change is proven non-circular in §8.
9. **No unloaded simulation:** machines only progress on ticks they actually receive. No catch-up, no forced chunks,
   no neighbour lookups into unloaded chunks.

---

## 1. Audit summary

### 1.1 What Ad Astra already provides, and what Stage 3 does with it

| Category | Ad Astra provides | Stage 3 |
|---|---|---|
| Planets | Earth, Moon, Mars, Venus, Mercury, Glacio + 6 orbits (`data/ad_astra/planets/*.json`); gravity, temperature, oxygen, solar power, tier | Reuse as-is. Every gate reads these through Ad Astra's API. Add `atmosphere_gases` to **our** `celestial_bodies/*.json`. |
| Ores | desh (Moon), ostrum (Mars), calorite (Venus), ice shard (Moon/Mars/Glacio), cheese (Moon), planet iron/coal/gold/diamond/copper/lapis; deepslate desh/ostrum/calorite/ice-shard ore blocks never generate | Reuse. Deep Core Drill mines the real deposits. Regolith Processor adds a slow renewable trickle of nuggets and ice. Don't generate the dead deepslate ores (they stay unused). |
| Metals | iron/steel/desh/ostrum/calorite ingots, plates, rods (steel, iron), nuggets, blocks; **etrium** ingot/plate/nugget/rod/block family registered with no recipe | Reuse. **Etrium gets a source** (Solar Furnace on Mercury) and uses (capacitors, efficiency upgrade). |
| Machines | Coal Generator, Compressor, Etrionic Blast Furnace, NASA Workbench, Fuel Refinery, Oxygen Loader, Solar Panel, Water Pump, Oxygen Distributor, Gravity Normalizer, Energizer, Cryo Freezer, Oxygen Sensor, Launch Pad | Reuse all. Fix refinery and freezer rates (data). Add recipes to Compressor and EBF (data). No new machine duplicates one of these. |
| Components | fan, vent, engine_frame, steel/desh/ostrum/calorite engines and tanks, gas_tank, large_gas_tank, oxygen_gear, wheel, radio, etrionic_capacitor, photovoltaic_etrium_cell, rocket_fin, rocket_nose_cone; etrionic_core and photovoltaic_vesnium_cell have no recipe | Reuse as machine ingredients. Bulk PV cells via Vacuum Deposition. Capacitors get an etrium recipe. Etrionic core and vesnium cell stay unused in Stage 3 (🛠 Stage 4). |
| Building materials | planet stones/cobblestones/sands, permafrost, conglomerate, sky_stone, glacian/aeronos/strophar wood (structure-only), plating/pillar/factory blocks | Reuse as process inputs: moon_sand, mars_sand, venus_sand, permafrost; planet cobblestone as drill backfill. |
| Fuel | `ad_astra:oil` (finite oil wells in Earth oceans), `ad_astra:fuel` (refinery), `ad_astra:cryo_fuel` (freezer, needs ostrum), `ad_astra:hydrogen` (nothing makes it) | Fix rates. Cryo fuel at the Moon stage via H₂+O₂ liquefaction. First hydrogen source (Electrolyzer). Methane as a third fuel. |
| Energy | Coal Generator 20 E/t, Solar Panel = planet `solar_power` E/t by day, Energizer 2,000,000 E, etrionic capacitor 250,000 E; cables steel 150, desh 500, duct 250 E/t | Reuse cables. Add Geothermal Generator, Accumulator (Earth-tier battery); 🛠 Combustion Turbine. |
| Suits / oxygen | space suits, netherite (heat) and jet suits; Oxygen Loader, Distributor; `ad_astra:oxygen` | Reuse. Oxygen now comes from the Electrolyzer and the Atmospheric Extractor. |
| Spacecraft parts | tier 1–4 rockets (NASA Workbench), rover, launch pad, stations (`ad_astra:space_station_recipe`) | Unchanged. Our Stage 1–2 components get rewired through planetary intermediates (§7). |
| Pipes / transport | desh pipe 150, ostrum pipe 500, duct 250 mB/t; no item pipes, no tank blocks | Reuse pipes. Add one any-fluid tank (Industrial Fluid Tank). No item pipes (vanilla hoppers + Ad Astra side push/pull). |
| Recipes | compressing, alloying, refining, oxygen_loading, cryo_freezing, nasa_workbench, space_station_recipe; vanilla blasting in the EBF | Add data recipes to compressing and blasting; override refining and cryo_freezing for the unit fix. |

### 1.2 Audit findings that shape the design

| # | Finding | Consequence |
|---|---|---|
| A1 | Refinery and Cryo Freezer recipe amounts are raw platform units, so 81× too small on Fabric (refinery 5 droplets/t; ice shard = 25 droplets cryo). The Oxygen Loader converts correctly. Water Pump, Distributor and pipes are correct. | Override `data/ad_astra/recipe/refining/fuel_from_refining_oil.json` and the four `cryo_freezing/*.json` with amounts ×81. Add rate GameTests. Fallback mixin. Our own recipes use mB. |
| A2 | `#minecraft:water` contains `ad_astra:fuel`, `oil`, `cryo_fuel` (and flowing forms). | Never accept `#minecraft:water`/`FluidTags.WATER`. Our water inputs match the fluid **id** `minecraft:water` (`Fluids.WATER`, `Fluids.FLOWING_WATER`). |
| A3 | Cryo Freezer needs ostrum (Mars), but our Moon-tier Cryogenic Engine needs cryo fuel. Docs claim Moon cryo. | Cryogenic Liquefier (desh tier) makes cryo at the Moon stage. Correct `PLANET_SPECIALIZATION.md` and `TECHNOLOGY_PROGRESSION.md`. |
| A4 | Glacio is −20 °C; the Moon is −173, Mars −65, orbits −270. Glacio has no trees (glacian logs only in Moon structures), no lava, no natural water. | Glacio is the *breathable colony*, not the cold world. Cold processes are best on the Moon and in orbit. |
| A5 | Lava exists naturally only in surface deltas on Venus (`infernal_venus_barrens`) and Mercury (`mercury_deltas`). `spring_lava` is listed in their biomes but targets overworld stone and never fires. | Geothermal is a Venus/Mercury advantage; Mars gets its own heat deposit (thermal vents, §3.12). |
| A6 | No machine makes hydrogen; there is no nitrogen, CO₂ or methane fluid. | Electrolyzer (H₂), Atmospheric Extractor (N₂, CO₂, acid), Chemical Reactor (CH₄). |
| A7 | Ad Astra's fluid side push/pull is inverted and converts units twice; pipe source detection reads only tank 0 and queries the far face. | Our own fluid I/O; output tanks first; storage views identical on all six faces. |
| A8 | Ad Astra cables treat any extractable, charged storage as a *source* (never a consumer) in NORMAL mode. | Consumers expose insert-only energy, generators extract-only. Batteries need the wrench (documented in the handbook). |
| A9 | Exposed storages that do not implement `UpdateManager` break Fabric transaction rollback. | All our views implement `UpdateManager` and delegate snapshots. |
| A10 | Solar works half the day everywhere, orbits included (`dayTime % 24000 ≤ 12000` and sky). | Solar numbers in this plan are daytime values; averages are half. |
| A11 | Gravity Normalizer and Oxygen Distributor fake *local* gravity/oxygen/22 °C. | Temperature gates read planet-wide values (cannot be faked). Vacuum and microgravity gates require *both* planet-wide and local values (a machine inside a sealed or normalised area is refused, so they cannot be faked on Earth either). |
| A12 | GameTest server has only the overworld. | All environment logic is a pure function of an `EnvironmentSnapshot` record, unit-tested in GameTests; per-dimension behaviour is tested in `WorldSelfTest`. |
| A13 | Fuel Depot and Docking Clamp quietly need desh (via `ad_astra:fluid_pipe_duct`). | Depot rewired to Earth tier (§7). The clamp stays Moon tier (crewed ships already need desh), now documented. |

### 1.3 Audit conflicts and how they were resolved

| Topic | Conflict | Resolution (verified) |
|---|---|---|
| Venus/Mercury lava springs | design-space audit lists "lava springs" | Planets audit is right: `spring_lava` is the overworld feature and never places on venus/mercury stone. Lava = deltas only. |
| Glacio wood | design-space audit lists glacian wood and leaves on Glacio | Glacio biome features are geode, ice spike/patch, ores, glow lichen, freeze layer only. No trees. |
| Oxygen Loader rate | design-space audit says 81× too slow | Machines and materials audits (bytecode) say `craft()` converts with `toPlatformAmount`. Treat as correct; a GameTest measures it (§11). Not overridden. |
| Subclass Ad Astra bases or copy them | infrastructure audit: copy; machines audit: subclass | Subclass `EnergyContainerMachineBlockEntity` (packets and screens require `ContainerMachineBlockEntity`/`BaseContainerMenu`), and override every piece that is buggy. Risk noted in §13. |

---

## 2. Planetary specialization

Each body gets: an identity, renewable resources, at least one process with an exact environmental gate, an energy
opportunity, downstream demand, and a reason to keep a base there. Environment values are Ad Astra's.

### Earth (overworld) — industrial cradle and biosphere
- **Environment:** 1.0 g, 15 °C, oxygen, atmosphere 1.0 (N₂ 0.78 / O₂ 0.21), solar 16. Ascent 9 km/s (most expensive).
- **Renewable/consistent resources:** natural water (Water Pump on any water block), air (N₂/O₂ via Atmospheric
  Extractor), farms, wood, mob drops, lava (Nether and overworld). Oil wells are large but finite.
- **Unique or best processes:**
  - Fuel Refinery on oil (fixed rate) → standard fuel. Oil only exists on Earth.
  - Atmospheric Extractor at the best N₂ rate in Sol: gate `atmosphere > 0` + sky + not pressurised.
  - Building everything early: no suits, no sealed base, the only source of **redstone**, netherite, wool, quartz,
    ender pearls (each still needed by later machines and upgrades).
  - 🛠 Bio-Reactor: renewable oil from crops (Stage 3.1).
- **Energy opportunity:** coal (Coal Generator), Geothermal Generator ×1.0 on placed lava (50 E/t with five sources).
- **Downstream demand:** redstone for every Speed Upgrade, capacitor and machine; copper and lapis/amethyst for
  zero-g crystals and superconductors (also on Glacio); oil fuel.
- **Why a permanent base:** the only place that makes redstone-bearing parts and oil fuel, and the cheapest place to
  build large machines. The deep gravity well makes an **Earth-orbit depot** fed from the Moon worthwhile.

### Moon — cold vacuum fuel exporter
- **Environment:** 0.165 g, −173 °C, vacuum (atmosphere 0), solar 24. Ascent 1.8 km/s (cheapest).
- **Renewable/consistent resources:** `ad_astra:moon_sand` regolith (surface everywhere) → ice shards, iron and desh
  nuggets; ice-shard and desh ore deposits (finite, drilled); the cold.
- **Unique or best processes:**
  - **Cryogenic Liquefier at the lowest cost in the game:** energy ×0.25 when planet-wide temperature ≤ −126 °C
    (§3.4; the Moon and all orbits). First cryo fuel without ostrum.
  - **Vacuum Deposition Chamber:** gate *vacuum* = planet has no oxygen **and** our atmosphere = 0 **and** the machine
    position is not oxygenated. The Moon is the first vacuum body you reach. Makes PV cells at 3× the crafting yield.
  - **Low-gravity drilling:** Deep Core Drill energy × (0.5 + 0.5 × g) → ×0.58 on the Moon.
  - Superconductor annealing (cold gate ≤ −20 °C).
- **Energy opportunity:** solar 24 (1.5× Earth), cheap PV cells made locally.
- **Downstream demand:** desh plates for every pipe, desh cable, solar panel, station and the CRL/VDC/ZGC; cryo fuel
  for every orbital depot.
- **Why a permanent base:** the cheapest cryo fuel and the cheapest launch: it is the natural exporter of fuel and
  desh to Earth orbit, forever.

### Mars — carbon chemistry and heavy metal
- **Environment:** 0.379 g, −65 °C, no oxygen, atmosphere 0.1 (CO₂ 0.95 / N₂ 0.03), solar 12 (poor). No coal, no lava.
- **Renewable/consistent resources:** CO₂ from the thin air; `ad_astra:mars_sand` → ice shards, iron and ostrum
  nuggets; polar ice and snow; ostrum and diamond deposits; **thermal vents** (new, §3.12).
- **Unique or best processes:**
  - Atmospheric Extractor → **carbon dioxide** (only Mars and Venus have CO₂).
  - Chemical Reactor: Sabatier (CO₂ + H₂ → methane + water), Bosch (CO₂ + H₂ → **graphite** + water), polymer synthesis
    (methane + N₂ → **polymer sheet**). Graphite makes steel without coal; polymer is the new radiation shielding.
  - Cryogenic Liquefier at ×0.57 (cold), cheaper than Earth.
- **Energy opportunity:** **thermal vents** — a Geothermal Generator next to a vent gets a flat 40 E/t per vent with no
  ambient penalty. Mars orbit solar 24 (2× the surface).
- **Downstream demand:** ostrum (T3 rockets, energizer, stations, heat shield, SLF), polymer (radiation shielding,
  orbital cryotank, spare parts), graphite (off-world steel, etrium).
- **Why a permanent base:** the first world where you build a chemical plant; Mercury's radiation shielding and every
  orbital cryotank depend on Martian polymer.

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
- **Energy opportunity:** **Geothermal ×4.0** (up to 199 E/t per generator on delta lava). Solar is nearly useless.
- **Downstream demand:** circuit boards (Efficiency Upgrade, etrium capacitors), calorite (T4, Glacio station, jet suit),
  acid.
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
- **Energy opportunity:** Ad Astra Solar Panels at 64 E/t (4× Earth); Geothermal ×2.0 on delta lava.
- **Downstream demand:** etrium for every Efficiency Upgrade and for cheap etrionic capacitors (accumulators, energizers,
  battery banks, gravity normalizers).
- **Why a permanent base:** etrium is the end-game metal and its heat threshold can only be reached in Mercury's sun.
  Deliberately import-dependent for fuel.

### Glacio — the self-sufficient colony beyond Sol
- **Environment:** 0.379 g, −20 °C (water stays liquid: freezing is *below* −20), **breathable**, atmosphere 0.8
  (N₂ 0.78 / O₂ 0.21), solar 14. Another star system: you cannot easily resupply from Sol.
- **Renewable/consistent resources:** air (N₂ + O₂), `ad_astra:permafrost` (Glacio-only surface block), snow, ice,
  powder snow, huge coal and copper veins, lapis, amethyst geodes, ice-shard veins of 17, glacian rams (fur, milk).
- **Unique or best processes:**
  - **Clathrate extraction:** Regolith Processor on permafrost → 100 mB methane + ice. Permafrost only generates here.
  - The only off-Earth world where the **whole zero-g-crystal and superconductor chain is local** (amethyst, lapis,
    copper, nitrogen, cold ≤ −20 °C; crystals grown in Glacio orbit).
  - Cryogenic Liquefier at ×0.81 with liquid water; Water Pump works outdoors on placed water.
  - 🛠 Bio-Reactor works here (breathable, farmable).
- **Energy opportunity:** native coal (Coal Generator without imports), solar 14, Glacio orbit solar 36.
- **Downstream demand:** return-trip fuel (methane and cryo), superconductors, coal-fed steel, copper.
- **Why a permanent base:** the interstellar return leg needs fuel made at Proxima; Glacio is the only place outside
  Earth where a base can run without suits and without imports.

### Orbits and stations (all six) — zero-g, vacuum, sunlight
- **Environment:** 0 g, −270 °C, vacuum, no atmosphere, void (everything must be shipped up). Solar: Earth 32,
  Moon 32, Mars 24, Venus 48, Mercury 72, Glacio 36. Stations come from Ad Astra recipes (Earth/Moon orbit need desh).
- **Renewable/consistent resources:** sunlight and cold; nothing material.
- **Unique or best processes:**
  - **Zero-G Crystallizer (orbit-exclusive):** gate `PlanetApi.API.isSpace(level)` **and** local
    `GravityApi.API.getGravity(level, pos) < 0.05` (outside any Gravity Normalizer field). Makes `zero_g_crystal`.
  - Cryogenic Liquefier at ×0.25 (−270 °C) → orbital depots make their own cryo from shipped water.
  - Solar Furnace ore doubling: desh ≥ 512 (every orbit), ostrum ≥ 768 (Earth/Moon/Venus/Mercury/Glacio orbit),
    calorite ≥ 1,024 (Venus/Mercury orbit), etrium ≥ 1,280 (Mercury orbit).
  - Vacuum Deposition; the Stage 2 orbital shipyard (unchanged).
- **Energy opportunity:** the best solar per site (Mercury orbit 72, Venus orbit 48).
- **Downstream demand:** zero-g crystals for every Speed Upgrade and every superconductor.
- **Why a permanent base:** no ascent leg (cheapest departures), crystals only grow here, and orbital ore doubling.

### 2.1 Environment gate matrix (✓ = allowed, value = multiplier or limit)

| Gate / process | Earth | Moon | Mars | Venus | Mercury | Glacio | Orbits |
|---|---|---|---|---|---|---|---|
| ATX `atmosphere > 0`, sky, unpressurised | ✓ N₂/O₂ | ✗ | ✓ CO₂/N₂ | ✓ CO₂/acid/water | ✗ | ✓ N₂/O₂ | ✗ |
| CRL cold factor m(T), refused > 70 °C | 1.00 | 0.25 | 0.57 | ✗ too hot | ✗ too hot | 0.81 | 0.25 |
| Superconductor annealing (ambient ≤ −20 °C) | ✗ | ✓ | ✓ | ✗ | ✗ | ✓ | ✓ |
| VDC vacuum | ✗ | ✓ | ✗ (0.1 atm) | ✗ | ✓ | ✗ | ✓ |
| ZGC orbit + local g < 0.05 | ✗ | ✗ | ✗ | ✗ | ✗ | ✗ | ✓ |
| Geothermal lava factor H(T) | 1.00 | 0.25 | 0.47 | 3.99 | 2.01 | 0.77 | 0.25 |
| Thermal vents (40 E/t each) | – | – | ✓ (natural) | – | – | – | – |
| Solar Furnace max heat, 24 mirrors | 384 | 576 | 288 | 192 | 1,536 | 336 | 768 / 768 / 576 / 1,152 / 1,728 / 864 |
| Drill energy factor 0.5 + 0.5 g | 1.00 | 0.58 | 0.69 | 0.95 | 0.69 | 0.69 | n/a (no ground) |

---

## 3. Machine list

### 3.0 Shared rules for every machine

**Tiers** (our constants in `MachineSpec`, not Ad Astra's config, so tests are deterministic):

| Spec tier | Energy capacity | Max I/O (battery slot, own push) | Default tank |
|---|---|---|---|
| `STEEL` | 20,000 E | 150 E/t | 5,000 mB |
| `DESH` | 50,000 E | 250 E/t | 5,000 mB (cryo output 10,000) |

**Slots.** Processing machines: slot 0 battery (Ad Astra `BatterySlot`, charge type `POWER_MACHINE`), slots 1–2
upgrades, machine slots from 3. Generators, the Accumulator and the tank have no upgrade slots (machine slots from 1;
the tank has no battery slot either).

**Upgrade system (the only one).** Items `starbound_frontier:speed_upgrade` and `starbound_frontier:efficiency_upgrade`,
tag `#starbound_frontier:machine_upgrades`, max stack 1 per slot, two slots.
- Speed card: process time ×0.7, energy per tick ×1.5 (so energy per operation ×1.05). For the ATX it shortens the
  intake cycle; for the drill, the time per block.
- Efficiency card: energy per tick ×0.8.
- Cards multiply: 2× Speed = time ×0.49, E/t ×2.25; Speed + Efficiency = time ×0.7, E/t ×1.2.
- Cards never change yields, chances or fluid amounts (no duplication path). Applied by
  `UpgradeModifiers.of(ItemStack, ItemStack)` → `record UpgradeModifiers(double time, double energy)`.

**Redstone.** All machines use Ad Astra's `RedstoneControl` (ALWAYS_ON, ON_WHEN_POWERED, ON_WHEN_NOT_POWERED,
NEVER_ON) from the options bar. When disabled: no progress, no auto-I/O, status `REDSTONE_DISABLED`, progress kept.

**Automation sides.** Ad Astra side config, relative to `FACING`, modes NONE/PUSH/PULL/PUSH_PULL. Each machine's list
below is **frozen**: entries may only be appended in a later release, and `SBMachineBlockEntity.loadAdditional` pads or
truncates the saved list to the current length (Ad Astra would otherwise crash with an index error). All defaults are
NONE (Ad Astra convention); cables and pipes connect without side config. Every exposed storage is the same non-null
view on all six faces:
- energy: insert-only for consumers, extract-only for generators, insert+extract for the Accumulator;
- fluids: `MachineFluidView` — extract only from output tanks, insert only into input tanks (filtered), output tanks
  first (index 0) so Ad Astra pipes classify the machine as a source only when it has output;
- items (`WorldlyContainer`): `getSlotsForFace` = input + output machine slots (never battery/upgrades);
  `canPlaceItemThroughFace` only valid inputs into input slots; `canTakeItemThroughFace` only output slots. Input slots
  are re-validated every 20 t because Ad Astra's `ItemUtils.push` ignores `canPlace*`.

**Progress.** Inputs are consumed when an operation completes. Missing energy, a full output or a failed gate *pauses*
with progress kept (never reset). Changing the input to a different recipe resets progress. Fluid-per-tick recipes
(`time: 1`) consume and produce every tick.

**Status / error states.** `MachineStatus` enum, synced as its ordinal in `ContainerData` slot 2, shown as one line on
the screen (GO green when running, AMBER for waiting, NO_GO red for blocked). Ordinals are append-only:

| # | Status | Shown text (en_us, `status.starbound_frontier.<name>`) |
|---|---|---|
| 0 | `IDLE` | Idle |
| 1 | `RUNNING` | Running |
| 2 | `NO_RECIPE` | No valid recipe |
| 3 | `MISSING_INPUT` | Waiting for input |
| 4 | `NO_ENERGY` | Not enough energy |
| 5 | `OUTPUT_FULL` | Output slots full |
| 6 | `TANK_FULL` | Output tank full |
| 7 | `REDSTONE_DISABLED` | Disabled by redstone |
| 8 | `NOT_IN_ORBIT` | Must be in orbit |
| 9 | `GRAVITY_FIELD` | Gravity too high (%s g) |
| 10 | `PRESSURISED` | Inside a pressurised area |
| 11 | `NO_VACUUM` | Needs vacuum |
| 12 | `TOO_HOT` | Too hot (%s °C) |
| 13 | `TOO_WARM_FOR_RECIPE` | Needs ambient ≤ %s °C |
| 14 | `NO_ATMOSPHERE` | No atmosphere to extract |
| 15 | `NO_SKY` | Needs open sky above |
| 16 | `NIGHT` | No sunlight |
| 17 | `NO_HEAT_SOURCE` | No lava or vent adjacent |
| 18 | `STRUCTURE_INCOMPLETE` | Structure incomplete |
| 19 | `INSUFFICIENT_HEAT` | Heat %s / %s |
| 20 | `DEPOSIT_EXHAUSTED` | Deposit exhausted |
| 21 | `AREA_NOT_LOADED` | Work area not loaded |
| 22 | `NO_OXIDIZER` | Needs oxygen (vacuum) |
| 23 | `VENTING` | Running, venting %s (tank full) |

`ContainerData` layout (6 values, all ≤ 32,767): 0 progress, 1 total, 2 status, 3 aux A, 4 aux B, 5 energy per tick
used last tick.

**Comparator.** Processing machines: Ad Astra default (container fill). Tank and Accumulator: fill fraction × 15.
Drill: 15 when exhausted, else 0. Solar Furnace: heat / 128, capped at 15.

**Break/place.** Items drop (Ad Astra `MachineBlock.onRemove`). Energy and fluids are kept on the dropped item via
`ad_astra:energy`/`ad_astra:fluids` components (`collectImplicitComponents`/`applyImplicitComponents` + loot table
`minecraft:copy_components`), the Fuel Depot pattern. Progress is lost on break.

**Loading.** Every neighbour lookup (fluid/energy/item push-pull, multiblock checks, drill targets, heat sources) first
checks `level.isLoaded(pos)`. Heavy work is staggered by `(gameTime + pos.asLong()) % N`.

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
| 8 | `deep_core_drill` | mining | Earth | ✓ | ✓ (3×3) |
| 9 | `solar_furnace` (+ `heliostat_mirror`) | metallurgy | Mars (ostrum) | ✓ | ✓ (mirror field) |
| 10 | `geothermal_generator` | energy | Earth | ✓ | – |
| 11 | `accumulator` | energy storage | Earth | ✓ | – |
| 12 | `industrial_fluid_tank` | fluid storage | Earth | ✓ | – |
| 13 | `combustion_turbine` | energy | Earth | 🛠 3.1 | – |
| 14 | `bio_reactor` | biology | Earth | 🛠 3.1 | – |
| E1 | `ad_astra:fuel_refinery` | expanded (rate fix) | Ad Astra | ✓ | – |
| E2 | `ad_astra:cryo_freezer` | expanded (rate fix) | Ad Astra | ✓ | – |
| E3 | `ad_astra:compressor` | expanded (etrium plates) | Ad Astra | ✓ | – |
| E4 | `ad_astra:etrionic_blast_furnace` | expanded (tile blasting, graphite steel) | Ad Astra | ✓ | – |

Recipes below use `D` = `#ad_astra:desh_plates`, `S` = `#ad_astra:steel_plates`, `I` = `#ad_astra:iron_plates`,
`O` = `#ad_astra:ostrum_plates`, `M` = `starbound_frontier:machine_casing`. All crafting recipes are
`minecraft:crafting_shaped` and live in `data/starbound_frontier/recipe/machine/<id>.json`.

### 3.2 Electrolyzer — `electrolyzer` (MVP)
- **Function:** splits water into hydrogen and oxygen; melts ice items into water. The first hydrogen in the game and
  the main oxygen supply for Distributors, Docking Clamps and Oxygen Loaders.
- **Crafting:** `GCG / SMS / CRC` → G `ad_astra:gas_tank` ×2, C `#c:ingots/copper` ×3, S ×2, M, R `minecraft:redstone`.
- **Spec:** STEEL; tanks `[0] hydrogen out 5,000`, `[1] oxygen out 5,000`, `[2] water in 5,000` (filter: fluid id
  `minecraft:water` only).
- **Recipes:**
  - `starbound_frontier:electrolysis/water`: 10 mB water → 10 mB `ad_astra:hydrogen` + 5 mB `ad_astra:oxygen`, time 1,
    40 E/t (4 E per mB H₂).
  - `starbound_frontier:ice_melting/*` (slot 3, into tank 2; time 20, 10 E/t): `minecraft:ice` 1,000 mB,
    `minecraft:packed_ice` 1,000, `minecraft:blue_ice` 1,000, `minecraft:snow_block` 500, `ad_astra:ice_shard` 100,
    `minecraft:snowball` 125. (Packed and blue ice are deliberately lossy so ice compression is not a water multiplier.)
- **Slots:** 3 ice input; 4 empty fluid container in → 5 filled container out (fills from tank 0, else tank 1).
- **Side config (frozen):** `[0] SLOT input (3,4)`, `[1] SLOT output (5)`, `[2] ENERGY`, `[3] FLUID input (tank 2)`,
  `[4] FLUID output (tanks 0,1: pushes H₂ then O₂)`.
- **Gate:** none. **Upgrades:** yes. **Redstone:** 4 modes.

### 3.3 Atmospheric Extractor — `atmospheric_extractor` (MVP)
- **Function:** pulls the local atmosphere's gases into tanks. Composition comes from the body's `atmosphere_gases`
  (§4.3); orbits and airless bodies refuse.
- **Crafting:** `FVF / SMS / GRG` → F `ad_astra:fan` ×2, V `ad_astra:vent`, S ×2, M, G `ad_astra:gas_tank` ×2,
  R `minecraft:redstone`.
- **Spec:** STEEL; tanks `[0] [1] [2]` out, 5,000 mB each, assigned in order of the body's gas list.
- **Process:** one intake cycle = 20 t at 20 E/t (400 E). Per cycle, gas *g* gains
  `floor(40 mB × atmosphere × fraction(g) × 81)` droplets. If one tank is full that gas is vented (status `VENTING`,
  others continue); if all are full, `TANK_FULL`.

  | Site | atmosphere | Output per cycle (per second) |
  |---|---|---|
  | Earth | 1.0 | nitrogen 31.2 mB, oxygen 8.4 mB |
  | Glacio | 0.8 | nitrogen 24.96 mB, oxygen 6.72 mB |
  | Mars | 0.1 | carbon_dioxide 3.8 mB, nitrogen 0.12 mB |
  | Venus | 3.0 | carbon_dioxide 108 mB, sulfuric_acid 7.2 mB, water 4.8 mB |
  | Moon, Mercury, all orbits | 0 | refused: `NO_ATMOSPHERE` |
- **Gate (machine level), checked every cycle:** atmosphere > 0 (`NO_ATMOSPHERE`); `level.canSeeSky(pos.above())`
  (`NO_SKY`); if the planet has no oxygen but `OxygenApi.API.hasOxygen(level, pos)` is true, `PRESSURISED`.
- **Slots:** 3 empty container → 4 filled (from the first non-empty tank).
- **Side config (frozen):** `[0] SLOT input (3)`, `[1] SLOT output (4)`, `[2] ENERGY`, `[3] FLUID output (0,1,2)`.
- **Upgrades:** yes (Speed shortens the cycle). **Redstone:** 4 modes.

### 3.4 Chemical Reactor — `chemical_reactor` (MVP)
- **Function:** two fluids (+ up to two items) → up to two fluids and two items.
- **Crafting:** `SGS / CMC / SBS` → S ×4, G `#c:glass_blocks/colorless`, C `ad_astra:gas_tank` ×2, M,
  B `minecraft:brewing_stand`.
- **Spec:** STEEL; tanks `[0] out A 5,000`, `[1] out B 5,000`, `[2] in A 5,000`, `[3] in B 5,000`. Input filters =
  union of each recipe's first/second fluid input (rebuilt on `/reload`).
- **Recipes** (`starbound_frontier:chemical_reaction/<name>`):

  | Name | Fluid in | Item in | Fluid out | Item out | Time | E/t |
  |---|---|---|---|---|---|---|
  | `sabatier` | 50 `starbound_frontier:carbon_dioxide` + 200 `ad_astra:hydrogen` | – | 100 `starbound_frontier:methane` + 100 `minecraft:water` | – | 20 | 60 |
  | `bosch_graphite` | 100 carbon_dioxide + 200 hydrogen | – | 100 water | 1 `starbound_frontier:graphite` | 100 | 40 |
  | `polymer` | 100 methane + 25 `starbound_frontier:nitrogen` | – | – | 2 `starbound_frontier:polymer_sheet` | 100 | 30 |
  | `circuit_etching` | 50 `starbound_frontier:sulfuric_acid` | 1 `#c:ingots/copper` + 2 `#c:nuggets/gold` | – | 2 `starbound_frontier:etched_circuit_board` | 200 | 50 |
- **Slots:** 3–4 item inputs; 5–6 item outputs.
- **Side config (frozen):** `[0] SLOT input (3,4)`, `[1] SLOT output (5,6)`, `[2] ENERGY`, `[3] FLUID input (2,3)`,
  `[4] FLUID output (0,1)`.
- **Gate:** none (inputs carry the planetary identity). **Upgrades:** yes. **Redstone:** 4 modes.

### 3.5 Cryogenic Liquefier — `cryogenic_liquefier` (MVP)
- **Function:** liquefies hydrogen + oxygen into Ad Astra cryo fuel; cold-anneals superconductors. Energy scales with
  the planet-wide ambient temperature.
- **Crafting:** `DLD / FMF / DID` → D ×4, L `ad_astra:large_gas_tank`, F `ad_astra:fan` ×2, M, I `ad_astra:ice_shard`.
- **Spec:** DESH; tanks `[0] cryo_fuel out 10,000`, `[1] in A 5,000`, `[2] in B 5,000`.
- **Cold factor:** `m(T) = clamp(1 + (T − 15) / 185, 0.25, 1.5)` with `T = TemperatureApi.API.getTemperature(level)`;
  refused when `T > 70` (`TOO_HOT`). Earth 1.00, Glacio 0.81, Mars 0.57, Moon/orbits 0.25 (floor reached at −126 °C).
  Recipes with `"energy_scaling": "cold"` use `energy_per_tick × m(T)`.
- **Recipes** (`starbound_frontier:cryogenic_liquefaction/<name>`):

  | Name | Fluid in | Item in | Out | Time | E/t (× m) | Recipe gate |
  |---|---|---|---|---|---|---|
  | `cryo_fuel` | 10 hydrogen (A) + 5 oxygen (B) | – | 5 mB `ad_astra:cryo_fuel` | 1 | 200 | – |
  | `superconductor_wire` | 250 nitrogen (A) | 4 `#c:ingots/copper` + 1 `zero_g_crystal` | 8 `starbound_frontier:superconductor_wire` | 400 | 80 | `max_ambient_temperature: -20` |
- **Cost of 1,000 mB cryo fuel (electrolysis 8,000 E included):** Earth 48,000 E, Glacio 40,400, Mars 30,700,
  Moon/orbits 18,000. Fixed Ad Astra Cryo Freezer: 40 ice shards and 96,000 E. Venus/Mercury surface: impossible.
- **Slots:** 3–4 item inputs; 5 item output; 6 empty container → 7 filled (from tank 0).
- **Side config (frozen):** `[0] SLOT input (3,4,6)`, `[1] SLOT output (5,7)`, `[2] ENERGY`, `[3] FLUID input (1,2)`,
  `[4] FLUID output (0)`.
- **Upgrades:** yes. **Redstone:** 4 modes.

### 3.6 Regolith Processor — `regolith_processor` (MVP)
- **Function:** sifts and leaches planetary surface material into chance outputs and fluids: a slow, renewable,
  balanced trickle of each world's metals and its ice.
- **Crafting:** `SHS / BMB / SGS` → S ×4, H `minecraft:hopper`, B `minecraft:iron_bars` ×2, M, G `minecraft:grindstone`.
- **Spec:** STEEL; tanks `[0] out 5,000`, `[1] in 5,000`.
- **Recipes** (`starbound_frontier:regolith_processing/<name>`; outputs rolled independently per operation):

  | Name | Input | Fluid | Outputs | Time | E/t |
  |---|---|---|---|---|---|
  | `lunar_regolith` | 1 `ad_astra:moon_sand` | – | `ad_astra:ice_shard` 10 %, `minecraft:iron_nugget` 15 %, `ad_astra:desh_nugget` 3 % | 100 | 30 |
  | `martian_regolith` | 1 `ad_astra:mars_sand` | – | ice_shard 6 %, iron_nugget 15 %, `ad_astra:ostrum_nugget` 3 % | 100 | 30 |
  | `venusian_leaching` | 1 `ad_astra:venus_sand` | in: 50 sulfuric_acid | `minecraft:gold_nugget` 10 %, `ad_astra:calorite_nugget` 3 % | 100 | 40 |
  | `clathrate` | 1 `ad_astra:permafrost` | out: 100 methane | `minecraft:ice` 25 % | 100 | 30 |

  Balance: one desh ingot per ~300 moon_sand (≈ 900,000 E) — a trickle, not a replacement for drilling.
- **Slots:** 3 input; 4–7 outputs.
- **Side config (frozen):** `[0] SLOT input (3)`, `[1] SLOT output (4–7)`, `[2] ENERGY`, `[3] FLUID input (1)`,
  `[4] FLUID output (0)`.
- **Gate:** none. **Upgrades:** yes. **Redstone:** 4 modes.

### 3.7 Vacuum Deposition Chamber — `vacuum_deposition_chamber` (MVP)
- **Function:** thin-film processes that need hard vacuum.
- **Crafting:** `DGD / SMS / DCD` → D ×4, G `#c:glass_blocks/colorless`, S ×2, M, C `ad_astra:gas_tank`.
- **Spec:** DESH; no tanks.
- **Gate (machine level, `NO_VACUUM`):** `!OxygenApi.API.hasOxygen(level)` **and** our body atmosphere == 0 (orbits
  count as 0) **and** `!OxygenApi.API.hasOxygen(level, pos)` (a sealed base reports `PRESSURISED`). Passes on the Moon,
  Mercury and every orbit; fails on Earth, Mars (0.1), Venus, Glacio.
- **Recipes** (`starbound_frontier:vacuum_deposition/<name>`):

  | Name | Inputs | Output | Time | E/t |
  |---|---|---|---|---|
  | `photovoltaic_etrium_cell` | 2 `#ad_astra:desh_plates` + 1 `#c:gems/diamond` + 3 `#c:glass_blocks/colorless` | 3 `ad_astra:photovoltaic_etrium_cell` | 200 | 60 |
  | `heliostat_mirror` | 4 `#c:glass_blocks/colorless` + 1 `#c:ingots/iron` | 8 `starbound_frontier:heliostat_mirror` | 100 | 40 |
- **Slots:** 3–5 inputs (one ingredient per slot, counts as listed); 6 output.
- **Side config (frozen):** `[0] SLOT input (3–5)`, `[1] SLOT output (6)`, `[2] ENERGY`.
- **Upgrades:** yes. **Redstone:** 4 modes.

### 3.8 Zero-G Crystallizer — `zero_g_crystallizer` (MVP, **orbit-exclusive**)
- **Function:** grows flawless crystals in free fall.
- **Crafting:** `DAD / GMG / DFD` → D ×4, A `minecraft:amethyst_block`, G `#c:glass_blocks/colorless` ×2, M,
  F `ad_astra:fan`.
- **Spec:** DESH; tank `[0] in 3,000` (hydrogen).
- **Gate (machine level):** `PlanetApi.API.isSpace(level)` else `NOT_IN_ORBIT`; `GravityApi.API.getGravity(level, pos)
  < 0.05` (Ad Astra `PlanetConstants.ZERO_GRAVITY_THRESHOLD`) else `GRAVITY_FIELD` (place it outside the station's
  Gravity Normalizer area). Not fakeable on a planet: `isSpace` is false everywhere but orbits.
- **Recipe** `starbound_frontier:zero_g_crystallization/zero_g_crystal`: 4 `#c:gems/amethyst` + 1 `#c:gems/lapis` +
  50 mB hydrogen → 1 `starbound_frontier:zero_g_crystal`, time 600, 80 E/t (48,000 E).
- **Slots:** 3–4 inputs; 5 output. **Side config (frozen):** `[0] SLOT input (3,4)`, `[1] SLOT output (5)`,
  `[2] ENERGY`, `[3] FLUID input (0)`.
- **Upgrades:** yes. **Redstone:** 4 modes.

### 3.9 Deep Core Drill — `deep_core_drill` (MVP, multiblock)
- **Function:** automated mining of **real deposits** below the rig. Finite: when the column is mined out, move it.
- **Structure:** controller in the centre of a 3×3 horizontal ring of 8 `starbound_frontier:machine_casing` at the same
  y. Validated on demand (placement, controller `neighborChanged`, casing place/break via `MultiblockHooks.notify`,
  menu open) plus a staggered recheck every 400 t. Never per tick. Missing casing → `STRUCTURE_INCOMPLETE`.
- **Crafting:** `SFS / PMP / SKS` → S ×4, F `ad_astra:fan`, P `minecraft:piston` ×2, M, K `minecraft:diamond_pickaxe`.
- **Spec:** DESH energy; no tanks; output slots 3–11 (9).
- **Process:**
  - Work area: 7×7 columns centred on the controller, from y−1 down to `level.getMinBuildHeight()`.
  - A persisted scan cursor (`ScanIndex`, NBT) walks the area top-down, at most 128 positions per tick, looking for
    blocks in `#starbound_frontier:drill_targets` and not in `#starbound_frontier:drill_blacklist`.
  - Mining one block: 40 t at `120 × (0.5 + 0.5 × g) E/t`, `g = GravityApi.API.getGravity(level)` (Moon 70, Mars 83,
    Earth 120). Drops = `Block.getDrops(state, level, pos, be, null, new ItemStack(Items.DIAMOND_PICKAXE))` (no
    Fortune). The drops are simulated into the output first; if they do not fit → `OUTPUT_FULL` (block untouched).
    Then the block is replaced with the dimension's backfill block and the drops inserted, in the same tick.
  - Backfill (`data/starbound_frontier/industry/drill_backfill.json`): overworld `minecraft:cobblestone`, moon
    `ad_astra:moon_cobblestone`, mars `ad_astra:mars_cobblestone`, venus `ad_astra:venus_cobblestone`, mercury
    `ad_astra:mercury_cobblestone`, glacio `ad_astra:glacio_cobblestone`, default `minecraft:cobblestone`.
  - Any chunk touched by the area not loaded → `AREA_NOT_LOADED` (pause; never loads chunks).
  - Cursor reaches the bottom with no target → `DEPOSIT_EXHAUSTED`; reforming the structure resets the cursor.
- **Tags:** `drill_targets` = `#c:ores`, `ad_astra:moon_cheese_ore`, `#ad_astra:ice_shard_ores`. `drill_blacklist` =
  `minecraft:bedrock`, `minecraft:reinforced_deepslate`, `minecraft:budding_amethyst`, `minecraft:spawner`,
  `minecraft:trial_spawner`, `minecraft:vault`.
- **Side config (frozen):** `[0] SLOT output (3–11)`, `[1] ENERGY`. **Upgrades:** yes. **Redstone:** 4 modes.

### 3.10 Solar Furnace — `solar_furnace` + `heliostat_mirror` (MVP, multiblock)
- **Function:** concentrated sunlight smelting. *Heat* = valid mirrors × planet `solar_power`, only while it is day.
- **Structure:** controller plus up to 24 `starbound_frontier:heliostat_mirror` blocks within a box of horizontal
  radius 6 and y −2…+4 of the controller. A mirror counts if `canSeeSky(mirror.above())`. Mirrors call
  `MultiblockHooks.notify(level, pos, 7)` on place/remove (one box scan, loaded positions only); the controller
  recounts on that, on menu open, and every 400 t; sky checks of counted mirrors run every 100 t. Day =
  `dayTime % 24000 ≤ 12000` (Ad Astra's rule) and the controller can see the sky. Night → `NIGHT`.
- **Crafting:** controller `TST / OMO / TST` → T `starbound_frontier:sintered_regolith_tile` ×4,
  S `starbound_frontier:superconductor_wire` ×2, O ×2, M. Mirror `GGG / IRI` → G `#c:glass_panes` ×3,
  I `minecraft:iron_ingot` ×2, R `#ad_astra:steel_rods` → 2 mirrors (or 8 from the VDC).
- **Spec:** STEEL energy, 10 E/t tracking drive while running; slots 3–5 inputs, 6–7 outputs.
- **Recipes** (`starbound_frontier:solar_smelting/<name>`, `min_heat` in heat units; mirrors needed in brackets):

  | Name | Inputs | Output | Min heat | Time | Reached at (24 mirrors) |
  |---|---|---|---|---|---|
  | `iron_doubling` / `gold_doubling` / `copper_doubling` | 1 `#c:raw_materials/iron` / `gold` / `copper` | 2 ingots | 256 | 100 | everywhere but Venus surface |
  | `desh_doubling` | 1 `#ad_astra:raw_desh` | 2 `ad_astra:desh_ingot` | 512 | 100 | Moon (22), all orbits, Mercury |
  | `ostrum_doubling` | 1 `#ad_astra:raw_ostrum` | 2 `ad_astra:ostrum_ingot` | 768 | 100 | Earth/Moon orbit (24), Venus orbit (16), Mercury (12), Mercury orbit (11), Glacio orbit (22) |
  | `calorite_doubling` | 1 `#ad_astra:raw_calorite` | 2 `ad_astra:calorite_ingot` | 1,024 | 100 | Venus orbit (22), Mercury (16), Mercury orbit (15) |
  | `etrium` | 1 `#ad_astra:desh_ingots` + 1 `#ad_astra:ostrum_ingots` + 1 `starbound_frontier:graphite` | 2 `ad_astra:etrium_ingot` | 1,280 | 200 | **Mercury (20), Mercury orbit (18) only** |

  Below `min_heat` → `INSUFFICIENT_HEAT` (aux A = heat, aux B = needed).
- **Side config (frozen):** `[0] SLOT input (3–5)`, `[1] SLOT output (6,7)`, `[2] ENERGY`.
- **Upgrades:** yes (time and drive energy only; heat is not changed). **Redstone:** 4 modes.

### 3.11 Geothermal Generator — `geothermal_generator` (MVP)
- **Function:** steady power from adjacent heat sources. Sources are not consumed.
- **Crafting:** `SOS / CMC / SOS` → S ×4, O `minecraft:obsidian` ×2, C `#c:ingots/copper` ×2, M.
- **Spec:** STEEL buffer 20,000 E, pushes 150 E/t; extract-only energy view; charge type `POWER_ITEM`.
- **Output:** checked on `neighborChanged` and every 100 t over the 6 neighbours, at most 5 sources counted:
  - each lava **source** block (`FluidState.isSource()` and `#minecraft:lava`): `10 × H(T)` E/t,
    `H(T) = clamp(1 + (T − 15) / 150, 0.25, 4)` with planet-wide T;
  - each `starbound_frontier:thermal_vent`: 40 E/t flat.

  | Site | 5 lava sources | Notes |
  |---|---|---|
  | Venus | 199 E/t | delta lava is natural |
  | Mercury | 100 E/t | delta lava is natural |
  | Earth | 50 E/t | lava from buckets |
  | Glacio | 38 E/t | imported lava |
  | Mars | 23 E/t lava, or 40 E/t per vent | vents are natural, immovable |
  | Moon / orbits | 12 E/t | |
- No heat source → `NO_HEAT_SOURCE`.
- **Side config (frozen):** `[0] ENERGY (PUSH)`. **Upgrades:** no. **Redstone:** 4 modes (gates generation and push).

### 3.12 Thermal vent — `thermal_vent` (MVP, worldgen block, not a machine)
- Natural fumarole in `ad_astra:martian_wastelands` and `ad_astra:martian_canyon_creek` (not polar caps).
- Configured feature `starbound_frontier:thermal_vent` = `minecraft:ore`, size 3, target tag
  `#starbound_frontier:thermal_vent_replaceable` (`ad_astra:mars_stone`, `ad_astra:mars_sand`), discard 0. Placed
  feature: `rarity_filter` 1/6, `in_square`, `heightmap WORLD_SURFACE_WG`, `biome`. Added with Fabric
  `BiomeModifications.addFeature(..., GenerationStep.Decoration.LOCAL_MODIFICATIONS, ...)`. New chunks only.
- Block: hardness 3, light 4, smoke particles client-side, loot table drops `ad_astra:mars_stone` (the vent cannot be
  moved). Tag `#starbound_frontier:geothermal_sources`.

### 3.13 Accumulator — `accumulator` (MVP)
- **Function:** Earth-tier battery block before the Energizer (Mars). Keeps its charge when broken.
- **Crafting:** `SRS / EME / SRS` → S ×4, R `minecraft:redstone_block` ×2, E `ad_astra:etrionic_capacitor` ×2, M.
- **Spec:** 400,000 E, I/O 500 E/t; insert+extract view; slot 0 charges an item.
- Ad Astra cables treat a charged battery as a source: the handbook tells players to wrench the charging cable side to
  INSERT and the discharge side to EXTRACT. Side-config PUSH faces push directly into adjacent machines.
- **Side config (frozen):** `[0] ENERGY`. **Upgrades:** no. **Redstone:** gates its own push only.

### 3.14 Industrial Fluid Tank — `industrial_fluid_tank` (MVP)
- **Function:** one any-fluid tank (Ad Astra has none; the Fuel Depot only takes `#ad_astra:fuel`). Players carry
  gases between bases by breaking it: the fluid stays on the item (`ad_astra:fluids` component), the only interplanetary
  logistics method, and always personal.
- **Crafting:** `SGS / GTG / SGS` → S ×4, G `#c:glass_blocks/colorless` ×4, T `ad_astra:steel_tank`.
- **Spec:** single tank 32,000 mB, any one fluid; raw `SimpleFluidStorage` exposed (single tank, depot pattern); slots
  0 container in → 1 container out (fill or empty, by container contents).
- **Side config (frozen):** `[0] SLOT input (0)`, `[1] SLOT output (1)`, `[2] FLUID (PUSH/PULL, 1,000 mB/t)`.
- **Upgrades:** no. **Redstone:** gates push/pull. Comparator = fill.

### 3.15 🛠 Combustion Turbine — `combustion_turbine` (Stage 3.1)
- Burns fluids for power: `ad_astra:fuel` 50 E per mB, `starbound_frontier:methane` 15 E per mB, 2 mB/t → 100 E/t
  (fuel) or 30 E/t (methane). Cryo fuel and hydrogen are not accepted (no free-energy loops, §5.3).
- Oxidiser: if the planet has no oxygen, consumes 1 mB `ad_astra:oxygen` per 2 mB fuel (`NO_OXIDIZER`).
- Data: `data/starbound_frontier/industry/combustion_fuels/*.json` `{ "fluid": id | "tag": id, "energy_per_mb": int }`.
- Crafting: `SFS / GMG / SES` → F `ad_astra:fan` ×2, G `ad_astra:gas_tank`, E `ad_astra:steel_engine`.

### 3.16 🛠 Bio-Reactor — `bio_reactor` (Stage 3.1)
- Digests `#starbound_frontier:biomass/*` with 10 mB water per item into `ad_astra:oil`: `low` (leaves, saplings,
  seeds, kelp, short grass) 4 mB, `standard` (wheat, carrot, potato, beetroot, sugar cane, melon slice, cactus, bamboo,
  sweet berries) 10 mB, `rich` (hay block 90, dried kelp block 40, pumpkin 25, melon 25). 40 t at 15 E/t per item.
  Renewable standard fuel on Earth and Glacio. Recipe type `starbound_frontier:bio_digestion`.

### 3.17 Expanded Ad Astra machines (data only)
- **E1 Fuel Refinery:** override `data/ad_astra/recipe/refining/fuel_from_refining_oil.json` with `amount: 405` in and
  out (5 mB/t, 30 E/t, i.e. 6 E per mB). A 3,000 mB tank refines in 30 s instead of 40 min.
- **E2 Cryo Freezer:** override `data/ad_astra/recipe/cryo_freezing/cryo_fuel_from_cryo_freezing_{ice,packed_ice,
  blue_ice,ice_shard}.json` with result amounts 81, 162, 810, 2,025 (1, 2, 10, 25 mB). Its crafting recipe stays
  ostrum (Mars): it is the compact, no-infrastructure ice → cryo machine; the CRL is the scalable, cold-advantaged one.
- **E3 Compressor:** `data/starbound_frontier/recipe/compressing/etrium_plate_from_compressing_etrium_ingot.json`
  (`ad_astra:etrium_ingot` → 1 `ad_astra:etrium_plate`, 100 t, 20 E/t) and `..._etrium_block.json`
  (`ad_astra:etrium_block` → 9 plates, 800 t, 20 E/t).
- **E4 Etrionic Blast Furnace:** blasting `data/starbound_frontier/recipe/blasting/sintered_regolith_tile.json`
  (`#starbound_frontier:regolith` → `sintered_regolith_tile`, 100 t, xp 0.1; also works in a vanilla blast furnace;
  no conflict, vanilla glass is a *smelting* recipe). Steel without coal: `graphite` joins `#minecraft:coals`, which
  Ad Astra's alloying recipe already accepts.
- Not changed: Oxygen Loader (already correct in mB), Water Pump, Oxygen Distributor, Gravity Normalizer, Energizer,
  Solar Panel, Coal Generator, NASA Workbench.

---

## 4. New resources, items and fluids

### 4.1 Fluids (4 new; reused: `ad_astra:hydrogen`, `oxygen`, `oil`, `fuel`, `cryo_fuel`, `minecraft:water`)

Each has still + flowing fluid, a `LiquidBlock`, a bucket item (`<name>_bucket`), our own still/flow textures,
fluid tags `#c:<name>` and `#starbound_frontier:<name>`. None joins `#minecraft:water`.

| Id | Made by | Uses (≥ 2) |
|---|---|---|
| `starbound_frontier:nitrogen` | ATX (Earth, Glacio; trace on Mars) | polymer synthesis; superconductor annealing |
| `starbound_frontier:carbon_dioxide` | ATX (Mars, Venus) | Sabatier → methane; Bosch → graphite |
| `starbound_frontier:methane` | Sabatier (Mars, Venus), clathrate (Glacio) | rocket fuel grade 1.2 (`#ad_astra:fuel`); polymer; 🛠 turbine |
| `starbound_frontier:sulfuric_acid` | ATX (Venus only) | circuit etching; venus_sand leaching |

Hydrogen (Ad Astra, previously unused): cryo fuel, Sabatier, Bosch, zero-g crystals. Oxygen: cryo fuel, suits,
distributors, clamps, 🛠 turbine oxidiser.

### 4.2 Items and blocks

| Id | Kind | Made by | Uses (≥ 2) |
|---|---|---|---|
| `graphite` | item, tag `#minecraft:coals` | CHR Bosch (Mars/Venus CO₂) | steel alloying without coal (EBF); etrium (Solar Furnace) |
| `polymer_sheet` | item | CHR polymer (Mars methane + N₂) | Radiation Shielding; Orbital Cryotank; bulk Spare Parts Kits |
| `etched_circuit_board` | item | CHR acid etching (Venus) | Efficiency Upgrade; etrium capacitor recipe |
| `zero_g_crystal` | item | ZGC (orbit) | Speed Upgrade; superconductor wire |
| `superconductor_wire` | item | CRL annealing (≤ −20 °C) | Efficiency Upgrade; Solar Furnace |
| `sintered_regolith_tile` | item | blasting moon_sand/mars_sand | Ablative Heat Shield; Solar Furnace |
| `speed_upgrade` | item | crafting `RGR / SZS / RGR` (R redstone ×4, G gold ingot ×2, S ×2, Z zero_g_crystal) | every processing machine |
| `efficiency_upgrade` | item | crafting `WCW / ESE` (W superconductor_wire ×2, C etched_circuit_board, E `ad_astra:etrium_plate` ×2, S ×1) | every processing machine |
| `machine_casing` | block | crafting `IPI / PRP / IPI` (I ×4, P ×4, R `#ad_astra:steel_rods`) → 2 | every new machine; drill frame |
| `heliostat_mirror` | block | crafting (→2) or VDC (→8) | Solar Furnace field |
| `thermal_vent` | block (worldgen) | Mars worldgen | Geothermal on Mars |

Ad Astra items that gain a source or a use (no assets copied; only recipes):

| Ad Astra id | New source | New use |
|---|---|---|
| `ad_astra:etrium_ingot`, `etrium_plate`, `etrium_nugget`, `etrium_block` | Solar Furnace (Mercury); compressor plates; 9↔1 nugget/block crafting | Efficiency Upgrade; capacitor recipe |
| `ad_astra:etrionic_capacitor` | new recipe `starbound_frontier:etrionic_capacitor_from_etrium`: `ECE / RDR / ECE` (E etrium_plate ×4, C etched_circuit_board, R redstone ×2, D diamond) → 3 | (existing) |
| `ad_astra:photovoltaic_etrium_cell` | VDC ×3 yield | (existing) |
| `ad_astra:desh_nugget`, `ostrum_nugget`, `calorite_nugget`, `ice_shard` | Regolith Processor | (existing) |
| `ad_astra:hydrogen` | Electrolyzer | CRL, CHR, ZGC |

Not given a source in Stage 3 (🛠 Stage 4 foundations): `ad_astra:etrionic_core`, `photovoltaic_vesnium_cell`,
`etrium_rod`, Helium-3.

### 4.3 Data formats introduced

**`atmosphere_gases`** — new optional field on `data/starbound_frontier/starbound/celestial_bodies/*.json`:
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

**`ProcessRecipe`** — used by every new recipe type (`electrolysis`, `ice_melting`, `chemical_reaction`,
`cryogenic_liquefaction`, `regolith_processing`, `vacuum_deposition`, `zero_g_crystallization`, `solar_smelting`,
🛠 `bio_digestion`). Amounts are mB, converted with `FluidAmounts.toPlatformAmount`.
```json
{
  "type": "starbound_frontier:chemical_reaction",
  "time": 200,
  "energy_per_tick": 50,
  "energy_scaling": "none",            // "none" | "cold" (CRL m(T)) | "gravity" (drill)
  "min_heat": 0,                       // solar_smelting only
  "item_inputs":  [ { "ingredient": { "tag": "c:ingots/copper" }, "count": 1 },
                    { "ingredient": { "tag": "c:nuggets/gold" },  "count": 2 } ],
  "fluid_inputs": [ { "fluid": "starbound_frontier:sulfuric_acid", "amount": 50 } ],   // or "tag"
  "item_outputs": [ { "id": "starbound_frontier:etched_circuit_board", "count": 2, "chance": 1.0 } ],
  "fluid_outputs":[ ],
  "environment":  { }                  // optional EnvironmentRequirement
}
```
Order matters: `item_inputs[i]` → machine input slot *i*, `fluid_inputs[i]` → input tank *i*, same for outputs.

**`EnvironmentRequirement`** (all fields optional; also used in code for machine-level gates):
```json
{ "in_orbit": true, "microgravity": true, "vacuum": true, "requires_sky": true,
  "min_atmosphere": 0.01, "max_planet_gravity": 0.2,
  "min_ambient_temperature": -300, "max_ambient_temperature": -20, "requires_planet_oxygen": false }
```

**Other data:** `industry/drill_backfill.json` `{ "<dimension id>": "<block id>", "default": "minecraft:cobblestone" }`;
`tags/block/geothermal_sources.json`; 🛠 `industry/combustion_fuels/*.json`.

---

## 5. Energy progression

### 5.1 Generators by era (Ad Astra E, no new unit)

| Era | Source | Output | Where it is best |
|---|---|---|---|
| Industrial | Ad Astra Coal Generator | 20 E/t, 1,600 t per coal (32,000 E) | Earth, Venus, Glacio (coal deposits); graphite does **not** burn |
| Industrial | Geothermal Generator on lava | 10 × H(T) E/t per source, ≤ 5 | Venus 199, Mercury 100, Earth 50 |
| Industrial | Accumulator | 400,000 E buffer | everywhere (solar nights) |
| Early space | Ad Astra Solar Panel (desh) | `solar_power` E/t by day; cheap PV cells from the VDC | Mercury orbit 72, Mercury 64, Venus orbit 48, Glacio orbit 36, Earth/Moon orbit 32, Moon 24 |
| Interplanetary | Geothermal on Mars thermal vents | 40 E/t per vent | Mars only |
| Interplanetary | Ad Astra Energizer (ostrum) | 2,000,000 E; cheaper capacitors from etrium later | – |
| 🛠 3.1 | Combustion Turbine | 100 E/t on fuel, 30 E/t on methane | where oil fuel is cheap (Earth) |
| 🛠 Stage 4 | Fusion (Moon He-3 + superconductors); fission would need a new ore (none in Ad Astra) | – | – |

### 5.2 Per-site energy summary (daytime solar; averages are half)

| Site | Solar panel | Geothermal (5 lava) | Native fuel | Character |
|---|---|---|---|---|
| Earth | 16 | 50 | coal, oil | balanced |
| Moon | 24 | 12 | none | solar + accumulators |
| Mars | 12 | 23 (lava) / 40 per vent | none | vents or nothing: energy-poor by design |
| Venus | 8 | 199 | coal | geothermal world |
| Mercury | 64 | 100 | none | solar and geothermal |
| Glacio | 14 | 38 | coal | coal colony |
| Orbits | 24–72 | 12 | none | solar stations |

### 5.3 No free-energy loops (checked)

| Loop | Cost to make 1 mB / 1 item | Energy recovered | Result |
|---|---|---|---|
| Methane via Sabatier (Venus, cheapest CO₂) | ≥ 21.9 E/mB (ELX 8 + CHR 12 + ATX 1.9) | turbine 15 E/mB | loss |
| Methane via clathrate (Glacio) | 30 E/mB | 15 E/mB | loss |
| Hydrogen | 4 E/mB | not burnable | – |
| Cryo fuel | 18–48 E/mB | not burnable | – |
| Graphite (Bosch) | 4,000 E + 200 mB H₂ | not a furnace fuel | – |
| Bio oil → fuel (3.1) | 60 + 6 = 66 E/mB | turbine 50 E/mB | loss |
| Oil-well fuel → turbine | 6 E/mB | 50 E/mB | gain, but oil is finite (like coal) |
| Geothermal | 0 | 12–199 E/t | intended renewable; capped at 5 sources per generator, one crafted generator per 5 sources |

---

## 6. Fuel progression (FuelGrade)

| Step | Where | Chain | Fuel (grade) | Engine compatibility |
|---|---|---|---|---|
| 1 | Earth | oil well → Fuel Refinery (fixed, 6 E/mB) | `ad_astra:fuel` (1.0) | all except Cryogenic Engine |
| 2 | Moon, then every orbit | water/ice → Electrolyzer → CRL (18,000 E per 1,000 mB) | `ad_astra:cryo_fuel` (1.6) | all; required by Cryogenic Engine |
| 2b | Mars onward | ice → Ad Astra Cryo Freezer (fixed) | cryo_fuel (1.6) | all |
| 3 | Venus (only option), Mars | ATX CO₂ + ELX H₂ → Sabatier | `starbound_frontier:methane` (1.2) | all except Cryogenic Engine |
| 4 | Mercury | none on the surface (CRL too hot); Mercury orbit CRL from imported water | import / orbital cryo | – |
| 5 | Glacio | permafrost → methane (30 E/mB); ice/snow → ELX → CRL ×0.81 | methane 1.2 / cryo 1.6 | – |

Justification for adding methane: it has production chains (Mars, Venus, Glacio), it is the only locally makeable
fuel on Venus, and it is compatible with every Ad Astra rocket tier through `#ad_astra:fuel`. Hydrogen is **not** a
fuel (hydrogen + oxygen is already cryo fuel).

Implementation:
- `data/ad_astra/tags/fluid/fuel.json`: `{"replace": false, "values": ["starbound_frontier:methane",
  "starbound_frontier:flowing_methane"]}`. Not added to `efficient_fuel` (the Cryogenic Engine keeps refusing it).
- `travel/FuelGrade.density(FluidResource)` delegates to a new `travel/FuelGrades` reload listener (`fuel_grades`
  data, §4.3) and falls back to the Stage 2 order. Constants `STANDARD`, `CRYOGENIC`, `FOREIGN` stay; add
  `METHANE = 1.2`.
- Effect on range at equal tank: methane gives 1.2/1.0 = +20 % Δv over standard fuel; cryo +60 %.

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
| new `spare_parts_kit_from_polymer.json` (shapeless) | – | 2 steel_plate, 1 polymer_sheet, 1 iron_rod, 1 redstone → **4** kits | – | industrial maintenance path (the 2-kit Earth recipe stays) |

Unchanged on purpose (and why):
- Engines (`vacuum_engine`, `cryogenic_engine`, `heavy_lift_engine`), `auxiliary_fuel_tank`, `lattice_truss_frame`,
  `landing_gear`, `cargo_module`: keep Stage 2 balance; they already use planetary metals.
- `guidance_computer`, `life_support_module`, `battery_bank`, `emergency_beacon`, `fuel_canister`, `field_guide`,
  `shipyard_console`: Earth-tier on purpose (crewed flight and recovery must not depend on industry).
- `solar_array`: unchanged; its PV cells now come 3× cheaper from the VDC.
- `docking_clamp`: stays Moon tier via `fluid_pipe_duct` (crewed hulls need desh anyway). Documented.
- NASA Workbench hulls: unchanged.

Industrial acquisition paths for every consumable the spacecraft needs:

| Spacecraft need | Stage 3 source |
|---|---|
| standard fuel | fixed Refinery (oil), 🛠 Bio-Reactor |
| cryo fuel | CRL (Moon/orbits cheapest), fixed Cryo Freezer |
| methane | Sabatier, clathrate |
| oxygen (life support, clamp) | Electrolyzer, ATX (Earth/Glacio) |
| energy (clamp, console) | Geothermal, solar, Accumulator |
| spare parts kits | polymer bulk recipe |
| desh/ostrum/calorite | Deep Core Drill, Solar Furnace doubling, regolith trickle |
| steel off Earth | graphite (Bosch) + EBF |

---

## 8. Dependency graph and reachability

### 8.1 Graph

```mermaid
flowchart LR
  subgraph EARTH[Earth - T0]
    oil[oil wells] --> fuel[fuel 1.0]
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
  subgraph EORB[Earth orbit - T1 + desh station]
    desh --> station[station]
    station --> ZGC[Zero-G Crystallizer]
    redstone --> ZGC
    H2 --> ZGC
    ZGC --> zgc[zero_g_crystal]
  end
  zgc --> speed[Speed Upgrade]
  redstone --> speed
  zgc --> sc[superconductor wire]
  N2 --> sc
  CRL --> sc
  T2 --> MARS
  subgraph MARS[Mars - T2]
    ostrum[ostrum] --> T3[T3 rocket]
    ATXm[ATX] --> CO2[carbon dioxide]
    CO2 --> CHR[Chemical Reactor]
    H2 --> CHR
    CHR --> CH4[methane 1.2] & graphite[graphite]
    CH4 --> poly[polymer sheet]
    N2 --> poly
    vents[thermal vents] --> GEO[Geothermal]
  end
  ostrum --> hs[Ablative Heat Shield]
  tile --> hs
  poly --> rs[Radiation Shielding]
  desh --> rs
  ostrum --> rs
  ostrum --> SLF[Solar Furnace]
  tile --> SLF
  sc --> SLF
  T3 --> VENUS & MERC
  hs --> VENUS
  rs --> MERC
  subgraph VENUS[Venus - T3 + heat shield]
    calorite[calorite] --> T4[T4 rocket]
    acid[sulfuric acid] --> circ[etched circuit board]
  end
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
| III Interplanetary | Mars, Mars orbit | T2 rocket: 69 desh + steel parts; fuel: standard (Earth) or cryo (CRL on the Moon: desh + Earth H₂/O₂ or Moon ice) | Earth, Moon |
| III | Venus, Venus orbit | T3 rocket: ostrum + desh + steel; **Ablative Heat Shield** = ostrum + sintered tile (moon/mars sand) + coal block; fuel: standard/cryo | Earth, Moon, Mars |
| III | Mercury, Mercury orbit | T3 rocket; **Radiation Shielding** = polymer (methane from Mars CO₂ + H₂ from water; N₂ from Earth or Mars) + desh + ostrum; Mercury-orbit station also needs calorite (Venus) | Earth, Moon, Mars (+ Venus for the station only) |
| IV Interstellar | Glacio, Glacio orbit | T4 rocket: calorite + ostrum + desh; Vacuum Engine (ostrum, ice shard); cryo fuel (Moon CRL); departure from an orbital station (desh); optional Orbital Cryotank (calorite + polymer) | Earth, Moon, Mars, Venus |

Proof of no circularity, item by item (every Stage 3 input that sits on a path to a new body):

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
| superconductor_wire | Moon/Mars/orbit cold + Earth copper | Solar Furnace (production only) | ✓ (optional) |
| graphite | Mars/Venus | steel off Earth, etrium — not on any travel path | ✓ (optional) |
| etched_circuit_board, sulfuric acid | Venus | Efficiency Upgrade, capacitor alt — optional | ✓ |
| etrium | Mercury | Efficiency Upgrade, capacitor alt — optional | ✓ |
| Fuel Depot (rewired) | Earth | none mandatory | ✓ (earlier than Stage 2) |

Nothing produced on Glacio, Mercury or Venus is required to reach any body. Nothing produced on Mars is required to
reach Mars. Nothing produced in orbit is required to reach any body. A GameTest enforces this from the recipe data
(§11).

---

## 9. Technology eras

| Era | Bodies | Key unlocks | Exit gate |
|---|---|---|---|
| **I Industrial** | Earth | steel/plates (Ad Astra), Coal Generator, fixed Refinery, Electrolyzer, ATX (N₂/O₂), Chemical Reactor (idle until CO₂), Regolith Processor, Deep Core Drill (vanilla ores), Geothermal ×1, Accumulator, Industrial Fluid Tank, Fuel Depot | T1 rocket + fuel |
| **II Early space** | Moon, Earth/Moon orbit | desh; drill desh at ×0.58 energy; moon_sand trickle; **CRL cryo fuel ×0.25**; VDC PV cells and mirrors; first station; **Zero-G Crystallizer**; Speed Upgrade; superconductors | T2 rocket |
| **III Interplanetary** | Mars, Venus, Mercury + orbits | CO₂ chemistry (methane, graphite, polymer), thermal vents, sintered tiles → heat shield, polymer → radiation shielding, Solar Furnace (ore doubling in orbit), sulfuric acid → circuits, Geothermal ×4 on Venus, **etrium on Mercury**, Efficiency Upgrade, etrium capacitors | T3 → T4 rocket, vacuum engine, cryo, station departure |
| **IV Interstellar complete** | Glacio + orbit | breathable colony: permafrost methane, local coal steel, local zero-g/superconductor chain, return-trip fuel | – |
| **V Advanced engineering foundations** | all | every machine upgraded (speed + efficiency), etrium energy storage, 🛠 Stage 4 hooks: interstellar drive (superconductor + etrium + zero-g crystal), etrionic core, vesnium cells, He-3/fusion, Combustion Turbine, Bio-Reactor | – |

---

## 10. Handbook chapters and advancements

### 10.1 Field Guide chapters (append to `assets/starbound_frontier/guide/chapters.json`)

`industry_basics` (side config, wrench, redstone modes, status lines, upgrades, chunk loading rule), `power`
(per-site table §5.2, accumulator wrench rule), `fluids_and_gases` (tanks, output-first rule, never `#minecraft:water`,
the Industrial Fluid Tank as personal cargo), `fuel_production` (§6 table and FuelGrade), `mining` (drill, backfill,
exhaustion, regolith), `industry_earth`, `industry_moon`, `industry_mars`, `industry_venus`, `industry_mercury`,
`industry_glacio`, `industry_orbit`, `multiblocks` (drill ring, mirror field, heat table), `progression_map` (§8.2 in
words). Update the existing `planets` chapter and the `role.starbound_frontier.<body>.1-3` lang lines (remove "Future:").
Icons: the machine block of each chapter.

### 10.2 Advancements (`data/starbound_frontier/advancement/industry/*.json`, own tab, non-mandatory)

Custom criterion `starbound_frontier:industry_event` with fields `event` (string) and optional `machine`/`dimension`;
fired for players within 24 blocks, at most once per machine per 100 t.

| Id | Parent | Title idea | Criterion |
|---|---|---|---|
| `root` | – | Planetary Industry | `inventory_changed` machine_casing (background: our own texture) |
| `split_water` | root | Splitting Water | event `completed`, machine electrolyzer |
| `thin_air` | split_water | Thin Air | event `completed`, machine atmospheric_extractor, any dimension ≠ overworld |
| `lunar_cryo` | split_water | Cold Comfort | event `completed`, machine cryogenic_liquefier, dimension `ad_astra:moon` |
| `deep_core` | root | Deep Core | event `multiblock_formed`, machine deep_core_drill |
| `mined_out` | deep_core | Mined Out | event `deposit_exhausted` |
| `sabatier` | thin_air | Red Planet Chemistry | `inventory_changed` methane_bucket **or** event `completed` recipe sabatier |
| `off_world_steel` | sabatier | Steel Without Coal | `inventory_changed` graphite |
| `vent_power` | root | Breath of Mars | event `generating`, machine geothermal_generator, dimension `ad_astra:mars` |
| `acid_rain_harvest` | thin_air | Harvesting Venus | `inventory_changed` sulfuric_acid_bucket |
| `circuitry` | acid_rain_harvest | Etched | `inventory_changed` etched_circuit_board |
| `weightless` | root | Grown in Free Fall | `inventory_changed` zero_g_crystal |
| `cold_conductor` | weightless | Zero Resistance | `inventory_changed` superconductor_wire |
| `heliostat` | cold_conductor | A Thousand Suns | event `multiblock_formed`, machine solar_furnace |
| `sunforged` | heliostat | Sunforged | `inventory_changed` `ad_astra:etrium_ingot` |
| `shielded` | off_world_steel | Plastic Armour | `inventory_changed` polymer_sheet |
| `tuned` | root | Tuned Up | `inventory_changed` speed_upgrade |
| `fully_tuned` | tuned | Fully Tuned | `inventory_changed` efficiency_upgrade |
| `colony` | root | Self-Sufficient | event `completed`, recipe clathrate, dimension `ad_astra:glacio` |

---

## 11. Test plan

GameTests run in the overworld only; planet behaviour goes through pure functions or `WorldSelfTest`.

### 11.1 GameTests (`src/gametest/java/com/starboundfrontier/test/stage3/*`)

| Test | Checks |
|---|---|
| `refineryRateFixed` | Ad Astra Fuel Refinery with 1,000 mB oil + full energy makes ≥ 90 mB fuel in 20 t (fails today: ~0.1 mB). Proves the data override won. |
| `cryoFreezerRateFixed` | one ice shard → 25 mB ± 0 cryo fuel. |
| `oxygenLoaderRateMeasured` | records the Oxygen Loader's mB/t; fails if < 3 mB/t (would trigger an override). |
| `electrolyzerSplitsWater` | 1,000 mB water → 1,000 mB H₂ + 500 mB O₂ in 100 t at 40 E/t; refuses `ad_astra:fuel` in the water tank (A2). |
| `electrolyzerMeltsIce` | ice → +1,000 mB water. |
| `atmosphereEarth` | ATX in open air: +31 mB N₂ and +8 mB O₂ per 20 t (±1 mB); roof above → `NO_SKY`. |
| `chemicalReactorSabatier` / `Bosch` / `Polymer` / `Etching` | exact in/out amounts and times, outputs first in tank order. |
| `liquefierColdFactorPure` | `ColdScaling.factor(T)` for 15, −20, −65, −173, −270, 100 → 1.00, 0.81, 0.57, 0.25, 0.25, refused. |
| `liquefierEarthRate` | 1,000 mB H₂ + 500 mB O₂ → 500 mB cryo at 200 E/t on Earth. |
| `environmentChecksPure` | `EnvironmentCheck` over synthetic snapshots for all 12 sites returns the §2.1 matrix. |
| `zeroGRefusesOverworld` | ZGC on Earth with full inputs → `NOT_IN_ORBIT`, no progress. |
| `vdcRefusesOverworld` | VDC on Earth → `NO_VACUUM`. |
| `regolithChancesExpected` | 1,000 moon_sand → ice shards 100 ± 30, desh nuggets 30 ± 17 (fixed seed). |
| `drillMinesRealOre` | build ring + controller over a placed 3-ore column: mines exactly 3, backfills cobblestone, then `DEPOSIT_EXHAUSTED`; break one casing → `STRUCTURE_INCOMPLETE`. |
| `drillOutputFullPausesWithoutLoss` | full output → ore stays in the world, nothing lost or duplicated. |
| `solarFurnaceHeat` | 16 mirrors on Earth by day = heat 256: raw iron doubles; at night → `NIGHT`, progress kept; remove a mirror → `INSUFFICIENT_HEAT`. |
| `geothermalCounts` | 0/3/6 lava sources → 0/30/50 E/t on Earth; flowing lava not counted. |
| `accumulatorKeepsCharge` | break + place keeps exactly the stored energy; no copy left behind. |
| `tankKeepsFluidOnce` | Industrial Fluid Tank break/place round trip keeps 32,000 mB; dropped item count 1. |
| `viewsRestrictExternalAccess` | `FluidApi.BLOCK.find` on any face cannot extract input tanks or insert into outputs; `EnergyApi` on a consumer cannot extract. |
| `transactionAbortRollsBack` | Fabric `Transaction` insert into `FluidStorage.SIDED` view, abort → unchanged. |
| `hopperRules` | hopper cannot pull inputs or push into outputs/battery/upgrade slots. |
| `fluidPushDirection` | output side PUSH moves fluid out at ≥ 100 mB/t into an adjacent Fuel Depot / tank (A7 regression). |
| `brownoutKeepsProgress` | cut power mid-operation → progress unchanged; restore → completes. |
| `redstoneModes` | each of the 4 modes gates progress and auto-I/O. |
| `upgradeModifiers` | 2× speed: time ×0.49, E/t ×2.25; yields unchanged. |
| `saveLoadRoundTrip` | every MVP machine mid-operation: progress, items, tanks, energy, side config, redstone mode survive `saveWithFullMetadata`/`loadWithComponents` (incl. `sbf$afterLoad`). |
| `sideConfigLengthGuard` | loading NBT with a shorter/longer side-config list does not crash. |
| `methaneFuelGrade` | `FuelGrade.density(methane)` = 1.2; cryo 1.6; fuel 1.0; diesel-like 0.85; Cryogenic Engine refuses methane. |
| `stage3RecipesExist` | every new item/block has a survival recipe or worldgen source. |
| `stage3ProgressionHasNoCycles` | reads all recipes (crafting, Ad Astra types, blasting, `ProcessRecipe` types with environment) and `src/gametest/resources/data/starbound_frontier/test/eras.json` (base resources → era, gate items → era); computes the closure era by era; fails if a gate item (tier_N_rocket, ablative_heat_shield, radiation_shielding, vacuum_engine, cryo_fuel source, station recipes) needs a later era, or if an unlisted base resource appears. |

### 11.2 WorldSelfTest (phase 1 build, phase 2 restart)

Phase 1 (force-load one site per dimension, then un-force when done):
1. **Moon:** ELX + CRL fed by API with water; measure ≥ 400 mB cryo in 100 t and energy per mB ≈ 50 E/t ÷ 5 mB;
   ATX → `NO_ATMOSPHERE`; VDC makes 3 PV cells; drill mines placed `ad_astra:moon_desh_ore` at 70 E/t.
2. **Mars:** ATX yields 3.8 mB CO₂ / 20 t; CHR Sabatier makes methane; polymer; Geothermal next to a placed
   `thermal_vent` = 40 E/t; CRL factor 0.57.
3. **Venus:** ATX acid and water; Geothermal with 5 lava = 199 E/t; CRL → `TOO_HOT`.
4. **Mercury:** Solar Furnace with 20 mirrors makes etrium by day (heat 1,280); CRL `TOO_HOT`.
5. **Earth orbit:** ZGC makes a crystal; with a Gravity Normalizer field over it → `GRAVITY_FIELD`; CRL ×0.25.
6. **Glacio:** clathrate methane; superconductor annealing passes (−20 °C).
7. **Unloaded pause:** record progress of a running machine, release the forced chunk, advance 400 t, re-load: progress
   identical (± the ticks before unload completed), outputs identical.
8. **Methane flight:** fill a Tier 3 rocket with methane in a Fuel Depot on Venus; the navigation estimate uses
   density 1.2.
9. Write all states to `build/selftest/selftest-industry.txt`.

Phase 2: every machine's progress, items, tanks, energy, multiblock status and drill cursor match the file; no item or
fluid counts increased.

### 11.3 ClientShots

After `14_field_guide`: `15_electrolyzer`, `16_atmospheric_extractor_status`, `17_chemical_reactor`,
`18_cryogenic_liquefier`, `19_deep_core_drill`, `20_solar_furnace_field`, `21_industry_guide`.

---

## 12. Implementation work breakdown

### 12.1 Shared interfaces (owned by WP0; everyone codes against these)

Package root `com.starboundfrontier.industry`.

```java
// core
public abstract class SBMachineBlock extends earth.terrarium.adastra.common.blocks.base.MachineBlock {
    protected SBMachineBlock(Properties p);
    @Override public abstract BlockEntityType<?> entity(BlockState state);   // returns our IndustryBlockEntities.X
    @Override protected abstract MapCodec<? extends BaseEntityBlock> codec();
}
public enum MachineRole { CONSUMER, GENERATOR, STORAGE }
public record TankSpec(int capacityMb, boolean output, @Nullable Predicate<FluidResource> filter) {}
public record MachineSpec(long energyCapacity, long maxIo, MachineRole role, boolean upgrades, List<TankSpec> tanks) {
    public static final long STEEL_CAP = 20_000, STEEL_IO = 150, DESH_CAP = 50_000, DESH_IO = 250;
}
public abstract class SBMachineBlockEntity extends EnergyContainerMachineBlockEntity
        implements FluidProvider.BlockEntity, com.starboundfrontier.block.AttachmentBacked {
    public static final int SLOT_BATTERY = 0, SLOT_UPGRADE_A = 1, SLOT_UPGRADE_B = 2;
    protected SBMachineBlockEntity(BlockPos pos, BlockState state, int containerSize, MachineSpec spec);
    protected final SimpleValueStorage energy;            // VALUE_CONTENT
    protected final @Nullable SimpleFluidStorage tanks;   // FLUID_CONTENTS, outputs first
    public final ContainerData data();                    // 6 values (§3.0)
    public MachineStatus status(); protected void setStatus(MachineStatus s, int auxA, int auxB);
    public int firstMachineSlot();                        // 3 with upgrades, 1 without
    public UpgradeModifiers upgrades();
    protected abstract void machineTick(ServerLevel level, long time, BlockState state, BlockPos pos); // only if canFunction()
    protected abstract List<ConfigurationEntry> createSideConfig();      // FROZEN per machine
    protected abstract int[] inputSlots(); protected abstract int[] outputSlots();
    // provided: getEnergy(dir)/getFluids(dir) role views (raw for null), tickSideInteractions using FluidIO + Ad Astra
    // TransferUtils energy/item helpers, WorldlyContainer face rules, stale/resync (sbf$afterLoad), side-config pad,
    // component copy for drops, comparator default, IndustryTrigger firing helper.
}
public abstract class ProcessingMachineBlockEntity extends SBMachineBlockEntity {
    protected ProcessingMachineBlockEntity(BlockPos, BlockState, int size, MachineSpec, Supplier<RecipeType<ProcessRecipe>> type);
    protected MachineStatus machineGate(ServerLevel level, BlockPos pos);        // default IDLE-free pass (RUNNING)
    protected long energyPerTick(ProcessRecipe r, EnvironmentSnapshot env);     // applies scaling + upgrades
    protected int heat();                                                        // default 0; Solar Furnace overrides
}
public enum MachineStatus { /* §3.0 order, append-only */ }
public record UpgradeModifiers(double time, double energy) { static UpgradeModifiers of(ItemStack a, ItemStack b); }
public final class EnergyViews { static ValueStorage insertOnly(SimpleValueStorage, BlockEntity); static ValueStorage extractOnly(...); } // both UpdateManager<Long>
public final class MachineFluidView implements CommonStorage<FluidResource>, UpdateManager<FluidStorageData> { ... }
public final class FluidIO { static long push(ServerLevel, BlockPos, Direction, CommonStorage<FluidResource> from, int[] tanks, long mbPerTick);
                             static long pull(ServerLevel, BlockPos, Direction, CommonStorage<FluidResource> into, long mbPerTick); } // isLoaded-checked, platform units
// env
public record EnvironmentSnapshot(ResourceKey<Level> dim, boolean isSpace, boolean planetOxygen, boolean localOxygen,
        float planetGravity, float localGravity, short ambientTemperature, double atmosphere,
        List<GasFraction> gases, long solarPower, boolean sky, boolean day) {
    static EnvironmentSnapshot of(ServerLevel level, BlockPos pos);   // the only place that calls Ad Astra APIs
}
public record EnvironmentRequirement(/* §4.3 fields as Optional */) { MapCodec<...> CODEC; MachineStatus test(EnvironmentSnapshot s); }
public final class ColdScaling { static double factor(short t); static boolean refused(short t); }      // m(T)
public final class GeothermalScaling { static double factor(short t); }                                 // H(T)
public final class GravityScaling { static double factor(float g); }                                    // 0.5 + 0.5 g
public record GasFraction(Fluid fluid, double fraction) {}
// recipe
public record ProcessRecipe(RecipeType<ProcessRecipe> type, int time, int energyPerTick, EnergyScaling scaling, int minHeat,
        List<SizedInput> itemInputs, List<FluidInputMb> fluidInputs, List<ChanceOutput> itemOutputs,
        List<FluidOutputMb> fluidOutputs, EnvironmentRequirement environment) implements Recipe<MachineRecipeInput> {}
public record MachineRecipeInput(List<ItemStack> items, List<FluidResourceAmount> fluids) implements RecipeInput {}
public final class IndustryRecipes { /* RecipeType + serializer per id in §4.3, shared ProcessRecipe codec */ }
// multiblock
public interface MultiblockController { void invalidateStructure(); boolean isFormed(); }
public final class MultiblockHooks { static void notify(Level level, BlockPos changed, int radius); } // loaded only
// menus/screens
public abstract class SBMachineMenu<T extends SBMachineBlockEntity> extends earth.terrarium.adastra.common.menus.base.MachineMenu<T> { /* adds upgrade slots 1-2, addDataSlots(be.data()) */ }
@Environment(CLIENT) public abstract class SBMachineScreen<M extends SBMachineMenu<E>, E extends SBMachineBlockEntity>
        extends earth.terrarium.adastra.client.screens.base.MachineScreen<M, E> { /* our background, status line in UiTheme colours */ }
// advancement (WP0 stub, WP8 implements)
public final class IndustryTrigger { static void fire(ServerLevel, BlockPos, String event, @Nullable ResourceLocation machine); }
```

Registries (WP0 declares **every** id from §3–§4 up front with stub classes, so packages never edit them):
`industry/registry/IndustryBlocks`, `IndustryItems`, `IndustryBlockEntities`, `IndustryMenus`, `IndustryFluids`,
`IndustryRecipes`, entry `industry/Industry.init()` called from `StarboundFrontier.onInitialize` after `SBMenus`, and
`client/industry/IndustryClient.init()` from `StarboundFrontierClient`. GUI textures: `starbound_frontier:textures/gui/
machine/<id>.png`, 184×201, slot texture `textures/gui/machine/slot.png`.

Lang: packages never edit `en_us.json`; each writes `tools/lang/stage3/<wp>.json`; WP8 merges with
`tools/lang/merge_lang.py`. Prefixes: `block.`, `item.`, `fluid.`, `status.`, `container.`, `tooltip.`,
`advancement.` under `starbound_frontier`.

### 12.2 Packages (disjoint file ownership)

| WP | Scope | Owns (files/dirs) | Depends on | Size |
|---|---|---|---|---|
| **WP0 Framework** | base classes, views, status, upgrades logic, environment, recipe codec, multiblock hooks, registries + stubs, init hooks, shared tags, `CelestialBody` `atmosphere_gases` + body JSON values, gametest entrypoint list | `industry/core/**`, `industry/env/**`, `industry/recipe/**`, `industry/multiblock/**`, `industry/registry/**`, `industry/Industry.java`, `client/industry/SBMachineScreen.java`, `client/industry/IndustryClient.java`, edits to `StarboundFrontier.java`, `StarboundFrontierClient.java`, `space/CelestialBody.java`, `data/starbound_frontier/starbound/celestial_bodies/*.json`, `data/minecraft/tags/block/{mineable/pickaxe,needs_iron_tool}.json`, `data/starbound_frontier/tags/block/spacecraft_prohibited.json`, `src/gametest/resources/fabric.mod.json` | – | L (first, blocking) |
| **WP1 Resources** | 4 fluids (+blocks, buckets, fluid renderers), 6 materials, upgrades items, machine_casing block, tags (`c:`, `regolith`, `machine_upgrades`, `minecraft:coals` += graphite), crafting for casing/upgrades, tile blasting | `industry/resource/**`, `client/industry/IndustryFluidRenderers.java`, `data/c/tags/fluid/{nitrogen,carbon_dioxide,methane,sulfuric_acid}.json`, `data/starbound_frontier/tags/{item,fluid}/**` (except drill/geothermal tags), `data/minecraft/tags/item/coals.json`, `recipe/{machine_casing,speed_upgrade,efficiency_upgrade}.json`, `recipe/blasting/**`, loot `blocks/machine_casing.json` | WP0 | M |
| **WP2 Fluid machines** | Electrolyzer, ATX, Chemical Reactor, CRL (BE, block, menu, screen, recipes, crafting, loot) | `industry/machine/{electrolyzer,extractor,reactor,liquefier}/**`, `client/industry/screen/{Electrolyzer,AtmosphericExtractor,ChemicalReactor,CryogenicLiquefier}Screen.java`, `recipe/{electrolysis,ice_melting,chemical_reaction,cryogenic_liquefaction}/**`, `recipe/machine/{electrolyzer,atmospheric_extractor,chemical_reactor,cryogenic_liquefier}.json`, matching loot tables, `test/stage3/FluidMachineGameTests.java` | WP0, WP1 | L |
| **WP3 Solid processing** | Regolith Processor, VDC, ZGC | `industry/machine/{regolith,deposition,crystallizer}/**`, their screens, `recipe/{regolith_processing,vacuum_deposition,zero_g_crystallization}/**`, `recipe/machine/{regolith_processor,vacuum_deposition_chamber,zero_g_crystallizer}.json`, loot, `test/stage3/SolidMachineGameTests.java` | WP0, WP1 | M |
| **WP4 Multiblocks & mining** | Deep Core Drill, Solar Furnace, heliostat mirror, backfill data, drill tags | `industry/machine/{drill,solar}/**`, their screens, `recipe/solar_smelting/**`, `recipe/machine/{deep_core_drill,solar_furnace,heliostat_mirror}.json`, `industry/drill_backfill.json`, `tags/block/{drill_targets,drill_blacklist}.json`, loot, `test/stage3/MultiblockGameTests.java` | WP0, WP1 | L |
| **WP5 Energy, storage, worldgen** | Geothermal, Accumulator, Industrial Fluid Tank, thermal vent block + worldgen; 🛠 turbine, bio-reactor (3.1) | `industry/machine/{geothermal,accumulator,tank}/**`, `industry/world/ThermalVents.java`, screens, `data/starbound_frontier/worldgen/{configured_feature,placed_feature}/thermal_vent.json`, `tags/block/{geothermal_sources,thermal_vent_replaceable}.json`, recipes + loot for these | WP0, WP1 | M |
| **WP6 Ad Astra & spacecraft integration** | refining/cryo overrides, compressor etrium, etrium conversions, capacitor recipe, methane fuel tag, data-driven FuelGrade, the four rewires, spare-parts bulk recipe, fallback mixin if `refineryRateFixed` fails | `data/ad_astra/**`, `recipe/compressing/**`, `recipe/{etrium_*,etrionic_capacitor_from_etrium,spare_parts_kit_from_polymer}.json`, edits to `recipe/{fuel_depot,ablative_heat_shield,radiation_shielding,orbital_cryotank}.json`, `travel/FuelGrade.java`, new `travel/FuelGrades.java`, `data/starbound_frontier/starbound/fuel_grades/**`, `mixin/FuelRefinery*Mixin.java` + its line in `starbound_frontier.mixins.json`, `test/stage3/IntegrationGameTests.java` | WP0, WP1 | M |
| **WP7 Art & models** | all textures (machines front/side/top, gui backgrounds, items, fluids, mirror, vent, casing), blockstates, block/item models, contact sheet header "Stage 1–3", previews list | `tools/art/industry_textures.py` (new, imported by `generate_textures.py`; WP7 owns that one import edit), `assets/starbound_frontier/{blockstates,models,textures}/**` for Stage 3 ids, `docs/art/contact_sheet.png` | WP0 ids | L (parallel from day 1) |
| **WP8 Handbook, advancements, lang** | guide chapters, chapters.json, advancement JSONs + background, `IndustryTrigger` implementation, lang merge, role lines | `assets/starbound_frontier/guide/**`, `data/starbound_frontier/advancement/industry/**`, `industry/advancement/**`, `tools/lang/**`, `assets/starbound_frontier/lang/en_us.json` | WP0–WP6 text | M |
| **WP9 Tests & docs** | eras.json + progression test, rate tests, WorldSelfTest phases, ClientShots, docs | `test/stage3/{ProgressionGameTests,RateGameTests}.java`, `src/gametest/resources/data/starbound_frontier/test/eras.json`, `WorldSelfTest.java`, `ClientShots.java`, `docs/{TESTING,PROGRESS,CONTENT_REGISTRY,PLANET_SPECIALIZATION,TECHNOLOGY_PROGRESSION,ARCHITECTURE,DECISIONS,NEXT_STEPS}.md` | all | M |

Order: WP0 → (WP1, WP6-data, WP7 in parallel) → (WP2, WP3, WP4, WP5 in parallel) → WP8 → WP9. Each machine package
ships its own GameTest class (entrypoint already registered by WP0) and must pass it before hand-off.

Definition of done per machine: recipe(s) + crafting + loot + blockstate/model/textures + screen with status line +
lang fragment + GameTests for rate, gate, save/load, view restrictions + handbook paragraph.

---

## 13. Open risks

1. **Data override precedence.** Our `data/ad_astra/recipe/...` must win over Ad Astra's own copy. Fabric's mod
   data-pack order is not guaranteed by id. `refineryRateFixed` detects a loss; fallback is a name-only
   `@Mixin(value = FuelRefineryBlockEntity.class, remap = false)` / `CryoFreezerBlockEntity` on `craft` that scales
   the amounts by `FluidAmounts.toPlatformAmount(1)`.
2. **Subclassing Ad Astra's machine bases** ties us to their internals (`MachineScreen`, `MenuContentHelper`,
   `ModUtils.getMachineFromMenuPacket`). Pinned to `ad_astra >=1.16.26 <1.17`. If it breaks, the MIT code can be copied
   into `industry/core`.
3. **Ad Astra sprites at runtime.** `MachineScreen` draws Ad Astra's energy/fluid bars and options bar. That is use,
   not copying; backgrounds and slots are ours. If the look clashes with `UiTheme`, copy the MIT widget code with our
   sprites (WP7 + WP0).
4. **Cable/battery behaviour** (A8): accumulators need the wrench. Handbook-only mitigation.
5. **Thermal vents only in new chunks.** Existing Stage 2 worlds that explored Mars see vents only further out.
6. **Water is effectively infinite in sealed bases** (Ad Astra Water Pump on one source, temperature 22 °C inside a
   distributor). Hydrogen economies are therefore limited by energy and infrastructure, not water. Accepted.
7. **Cryo Freezer vs CRL overlap.** Both make cryo fuel; kept distinct (ice-item compact machine vs gas liquefaction
   with cold scaling). Watch in playtests.
8. **ContainerData is synced as shorts:** keep every value ≤ 32,767 (heat max 1,728; progress ≤ 1,200).
9. **`FuelDepotRegistry` ignores fuel grade** when navigation reports known supply; methane depots will be counted as
   if standard. Document; fix in Stage 4.
10. **Docs currently wrong** about Moon cryo fuel and Glacio cold (A3, A4): WP9 must correct
    `PLANET_SPECIALIZATION.md` and `TECHNOLOGY_PROGRESSION.md`.
11. **Balance numbers are starting values** derived from code, not playtesting. The rate and energy tables above are
    the contract for tests; tune constants in one place (`MachineSpec`, recipe JSON) and update `TESTING.md`.
