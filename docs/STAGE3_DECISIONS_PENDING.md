# Integrator decisions on the Stage 3 plan critique (binding)

B1 Chemical Reactor: `bosch_graphite` additionally consumes 1 `#c:nuggets/iron` (catalyst) per operation; sabatier has no item
   input. Recipe selection: a recipe whose item inputs are present wins over one without items; GameTest asserts Sabatier does
   not run while Bosch has its catalyst, and vice versa.
B2 By-products: `TankSpec` gets `boolean byproduct`. When a by-product output tank is full the machine keeps running and
   discards the excess by-product (status VENTING, amber, aux shows which fluid). No toggle. Primary outputs never vent.
B3a Side config: truncate/pad the saved `SideConfig` ListTag BEFORE `super.loadAdditional`; implement the real abstract
   `getDefaultConfig()`.
B3b Industrial Fluid Tank extends `ContainerMachineBlockEntity` directly (no energy, no battery slot), menu extends
   `BaseConfigurableContainerMenu`.
B3c Ice melting is an instant per-item conversion in the Electrolyzer's input container slot (ice 1000 mB, packed_ice
   1000 mB, blue_ice 1000 mB, snow_block 500 mB, ice_shard 250 mB water), done only when the water tank has room; no
   progress lane.
B3d Use real CSL types: `ResourceStack<FluidResource>`, `SizedFluidIngredient` (or our own small records) — no invented types.
B3e Machine menus are registered with Resourceful Lib `MenuContentHelper.create(XMenu::new, PositionContent.SERIALIZER)`.
H1 Ad Astra unit bug: NO JSON overrides of Ad Astra recipes. Instead a name-only (`remap=false`) MixinExtras
   `@ModifyReturnValue` on the record accessors `RefiningRecipe.input()`, `RefiningRecipe.result()`,
   `CryoFreezingRecipe.result()`: if the amount is below 81 platform units (i.e. a raw mB value), multiply by
   `FluidAmounts.toPlatformAmount(1)`. Idempotent and independent of data-pack order; covers matches(), craft() and the tank
   filters. Any NEW `ad_astra:refining`/`cryo_freezing` recipe we ship uses platform amounts >= 81 (written as mB×81).
H2 Rate tests measure from the first produced output over >= 70 ticks, asserting mB per tick.
H3 Water: accept that an Ad Astra Water Pump gives unlimited water inside a sealed base. Remove all water-scarcity claims;
   ice melting/regolith ice are the early-game path before desh pipes and pumps.
H4 Geothermal: lava counts only where the planet-wide heat factor H >= 2.0 (Venus, Mercury) — elsewhere status
   NO_HEAT_SOURCE ("too cold for geothermal"). Thermal vents are DEFERRED to Stage 3.1 (no worldgen in this release).
   Mars gets power from the **Combustion Turbine (now MVP)** burning its own methane (and hydrogen, fuel); prove no
   free-energy loop (electrolysis+Sabatier+turbine must be net negative).
H5 Electrolyzer: 10 mB water -> 10 mB H2 + 5 mB O2 at 80 E/t (the hydrogen machine; Ad Astra Oxygen Loader stays the cheap
   O2 source). Cryogenic Liquefier makes cryo fuel only from 20 mB H2 + 10 mB O2 -> 10 mB cryo_fuel (cold factor applies);
   no ice/water -> cryo recipe. Ad Astra Cryo Freezer (Mars/ostrum tier) keeps ice -> cryo at its corrected rate.
H6 Accept: Moon-made cryo fuel extends range (that is the point of industry). Update the Stage 1/2 balance claims and the
   `travelModelLimitsRange` expectation accordingly (assert the cryo trip is feasible, the standard-fuel one not).
M1 Ostrum doubling threshold 576 so Mars orbit qualifies; Moon orbit's role = lunar fuel staging (documented).
M2 Recurring demand: Deep Core Drill consumes a `drill_head` (durability 512 blocks; ostrum + diamond + graphite);
   new recipe: polymer_sheet + etched_circuit_board + steel plates -> 6 Spare Parts Kits (old cheap 2-kit recipe stays);
   regolith processing energy cut so a desh nugget costs <= ~25,000 E.
M3 Every fluid machine has a fill/drain container slot pair (input container -> tank; empty container <- output tank),
   provided by the shared base class.
M4 No Bio-Reactor this release (documented); renewable fuels are methane and cryo.
M5 Thermal vents deferred (see H4).
M6 Scope cuts accepted: hand-written gate-ingredient table test instead of generic closure; one "Planets" chapter instead of
   7; ~12 advancements mostly inventory_changed; WorldSelfTest covers Moon, Mars, Venus, Earth orbit (Mercury/Glacio by
   pure-function tests); defer heliostat recipe in the VDC; Solar Furnace controller recipe without superconductor.
M7 Guidance Computer recipe uses an etched circuit board (optional component, no circularity); parked crewed-ship solar
   charging scales with the planet's `solar_power / 16` (integrator implements in SpacecraftEntity).
Nits: fix all 12 LOW items (recipe keys, criterion fields, thresholds, ZERO_GRAVITY_THRESHOLD, pure roll test, drill test
   batch, document graphite-as-coal, Oxygen Loader water tag issue -> handled in code by matching fluid id where we can and
   documented otherwise, extractor gas purge on dimension change = tanks keep contents, GRAVITY_FIELD scaled int, drill
   excludes `#c:ores/netherite_scrap` and `#c:ores/quartz`).
