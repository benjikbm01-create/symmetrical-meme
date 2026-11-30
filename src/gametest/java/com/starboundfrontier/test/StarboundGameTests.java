package com.starboundfrontier.test;

import com.starboundfrontier.StarboundFrontier;
import com.starboundfrontier.block.FuelDepotBlockEntity;
import com.starboundfrontier.block.ShipyardConsoleBlockEntity;
import com.starboundfrontier.menu.ShipyardMenu;
import com.starboundfrontier.navigation.NavigationData;
import com.starboundfrontier.navigation.NavigationService;
import com.starboundfrontier.registry.SBBlocks;
import com.starboundfrontier.registry.SBDataComponents;
import com.starboundfrontier.registry.SBItems;
import com.starboundfrontier.space.CelestialBodies;
import com.starboundfrontier.space.CelestialBody;
import com.starboundfrontier.spacecraft.ShipyardRules;
import com.starboundfrontier.spacecraft.SpacecraftHolder;
import com.starboundfrontier.spacecraft.SpacecraftLoadout;
import com.starboundfrontier.spacecraft.SpacecraftStats;
import com.starboundfrontier.travel.Destination;
import com.starboundfrontier.travel.FlightController;
import com.starboundfrontier.travel.FlightPlan;
import com.starboundfrontier.travel.FuelDepotRegistry;
import com.starboundfrontier.travel.FuelGrade;
import com.starboundfrontier.travel.TravelCalculator;
import com.starboundfrontier.travel.TravelEstimate;
import earth.terrarium.adastra.api.planets.Planet;
import earth.terrarium.adastra.api.systems.GravityApi;
import earth.terrarium.adastra.api.systems.OxygenApi;
import earth.terrarium.adastra.api.systems.TemperatureApi;
import earth.terrarium.adastra.common.entities.vehicles.Lander;
import earth.terrarium.adastra.common.entities.vehicles.Rocket;
import earth.terrarium.adastra.common.handlers.SpaceStationHandler;
import earth.terrarium.adastra.common.planets.AdAstraData;
import earth.terrarium.adastra.common.registry.ModBlocks;
import earth.terrarium.adastra.common.registry.ModDataManagers;
import earth.terrarium.adastra.common.registry.ModEntityTypes;
import earth.terrarium.adastra.common.registry.ModFluids;
import earth.terrarium.adastra.common.registry.ModItems;
import earth.terrarium.common_storage_lib.context.impl.ModifyOnlyContext;
import earth.terrarium.common_storage_lib.energy.EnergyApi;
import earth.terrarium.common_storage_lib.fluid.FluidApi;
import earth.terrarium.common_storage_lib.resources.fluid.FluidResource;
import earth.terrarium.common_storage_lib.resources.fluid.util.FluidAmounts;
import earth.terrarium.common_storage_lib.storage.base.CommonStorage;
import earth.terrarium.common_storage_lib.storage.base.ValueStorage;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Stage 1 verification suite. Runs on a real dedicated server with Ad Astra 1.16.26 and its libraries loaded
 * ({@code ./gradlew runGametest}). Numbers are logged so the test report doubles as a balance sheet.
 */
public class StarboundGameTests implements FabricGameTest {

    private static final ResourceLocation EARTH = ResourceLocation.withDefaultNamespace("overworld");
    private static final ResourceLocation MOON = ResourceLocation.fromNamespaceAndPath("ad_astra", "moon");
    private static final ResourceLocation MARS = ResourceLocation.fromNamespaceAndPath("ad_astra", "mars");
    private static final ResourceLocation VENUS = ResourceLocation.fromNamespaceAndPath("ad_astra", "venus");
    private static final ResourceLocation GLACIO = ResourceLocation.fromNamespaceAndPath("ad_astra", "glacio");

    // ------------------------------------------------------------------ helpers

    private static CelestialBody body(GameTestHelper h, ResourceLocation id) {
        CelestialBody body = CelestialBodies.INSTANCE.get(id);
        if (body == null) throw new net.minecraft.gametest.framework.GameTestAssertException("Missing celestial body " + id);
        return body;
    }

    private static long cost(GameTestHelper h, int tier, SpacecraftLoadout loadout, ResourceLocation from, boolean fromOrbit,
                             ResourceLocation to, Destination.Type type, double density) {
        SpacecraftStats stats = SpacecraftStats.compute(tier, loadout, 0);
        TravelEstimate est = TravelCalculator.estimate(body(h, from), fromOrbit, body(h, to), type, stats, density);
        return est.fuel();
    }

    private static long capacity(int tier, SpacecraftLoadout loadout) {
        return SpacecraftStats.compute(tier, loadout, 0).fuelCapacity();
    }

    private static void check(GameTestHelper h, boolean condition, String message) {
        if (!condition) throw new net.minecraft.gametest.framework.GameTestAssertException(message);
    }

    private static Rocket spawnRocket(GameTestHelper h, EntityType<Rocket> type, BlockPos rel) {
        Rocket rocket = h.spawn(type, rel);
        rocket.setNoGravity(true);
        return rocket;
    }

    private static long insertFuel(Rocket rocket, net.minecraft.world.level.material.Fluid fluid, long mb) {
        long inserted = rocket.fluidContainer().insert(FluidResource.of(fluid), FluidAmounts.toPlatformAmount(mb), false);
        return FluidAmounts.toMillibuckets(inserted);
    }

    // ------------------------------------------------------------------ E. fuel & range model

    @GameTest(template = EMPTY_STRUCTURE)
    public void travelModelLimitsRange(GameTestHelper h) {
        SpacecraftLoadout stock = SpacecraftLoadout.EMPTY;
        double std = FuelGrade.STANDARD;

        long t1Cap = capacity(1, stock);
        long t1EarthMoon = cost(h, 1, stock, EARTH, false, MOON, Destination.Type.SURFACE, std);
        long t1MoonEarth = cost(h, 1, stock, MOON, false, EARTH, Destination.Type.SURFACE, std);
        StarboundFrontier.LOG.info("[balance] T1 cap {} | Earth->Moon {} | Moon->Earth {}", t1Cap, t1EarthMoon, t1MoonEarth);
        check(h, t1EarthMoon <= t1Cap, "A stock Tier 1 rocket must reach the Moon on a full tank");
        check(h, t1EarthMoon + t1MoonEarth <= t1Cap, "An empty-hold Tier 1 round trip to the Moon should fit one tank (early game safety)");

        // With a full cargo hold (8 stacks = 3.2 t) the round trip no longer fits: you refuel on the Moon or travel light.
        SpacecraftStats loaded = SpacecraftStats.compute(1, stock, 8 * SpacecraftStats.TONNES_PER_STACK);
        long loadedRound = TravelCalculator.estimate(body(h, EARTH), false, body(h, MOON), Destination.Type.SURFACE, loaded, std).fuel()
            + TravelCalculator.estimate(body(h, MOON), false, body(h, EARTH), Destination.Type.SURFACE, loaded, std).fuel();
        StarboundFrontier.LOG.info("[balance] T1 loaded round trip {}", loadedRound);
        check(h, loadedRound > t1Cap, "A fully loaded Tier 1 must not round-trip the Moon on one tank");

        long t2Cap = capacity(2, stock);
        long t2EarthMars = cost(h, 2, stock, EARTH, false, MARS, Destination.Type.SURFACE, std);
        long t2MarsEarth = cost(h, 2, stock, MARS, false, EARTH, Destination.Type.SURFACE, std);
        long t2OrbitMars = cost(h, 2, stock, EARTH, true, MARS, Destination.Type.SURFACE, std);
        StarboundFrontier.LOG.info("[balance] T2 cap {} | Earth->Mars {} | Mars->Earth {} | EarthOrbit->Mars {}", t2Cap, t2EarthMars, t2MarsEarth, t2OrbitMars);
        check(h, t2EarthMars <= t2Cap, "Tier 2 must reach Mars one-way");
        check(h, t2EarthMars + t2MarsEarth > t2Cap, "Tier 2 must NOT be able to go to Mars and back without refuelling");
        check(h, t2OrbitMars < t2EarthMars * 0.6, "Departing from an Earth-orbit station must be much cheaper than from the surface");

        long t4Cap = capacity(4, stock);
        long t4EarthGlacio = cost(h, 4, stock, EARTH, false, GLACIO, Destination.Type.SURFACE, std);
        SpacecraftLoadout vac = SpacecraftLoadout.EMPTY.with(0, SBItems.VACUUM_ENGINE);
        long t4OrbitGlacioVacCryo = cost(h, 4, vac, EARTH, true, GLACIO, Destination.Type.SURFACE, FuelGrade.CRYOGENIC);
        StarboundFrontier.LOG.info("[balance] T4 cap {} | Earth->Glacio {} | EarthOrbit->Glacio (vac+cryo) {}", t4Cap, t4EarthGlacio, t4OrbitGlacioVacCryo);
        check(h, t4EarthGlacio > t4Cap, "Interstellar flight straight from Earth's surface must be impossible");
        check(h, t4OrbitGlacioVacCryo <= t4Cap, "Interstellar flight must be possible from orbit with a vacuum engine and cryo fuel");

        SpacecraftLoadout heavy = SpacecraftLoadout.EMPTY.with(0, SBItems.HEAVY_LIFT_ENGINE);
        long venusStock = cost(h, 3, stock, VENUS, false, VENUS, Destination.Type.ORBIT, std);
        long venusHeavy = cost(h, 3, heavy, VENUS, false, VENUS, Destination.Type.ORBIT, std);
        long transferStock = cost(h, 3, stock, VENUS, true, MARS, Destination.Type.ORBIT, std);
        long transferHeavy = cost(h, 3, heavy, VENUS, true, MARS, Destination.Type.ORBIT, std);
        StarboundFrontier.LOG.info("[balance] T3 Venus ascent stock {} heavy {} | Venus->Mars orbit transfer stock {} heavy {}", venusStock, venusHeavy, transferStock, transferHeavy);
        check(h, venusHeavy < venusStock, "Heavy-lift booster must make the Venus ascent cheaper");
        check(h, transferHeavy > transferStock, "Heavy-lift booster must be worse than stock in vacuum (a trade-off, not an upgrade)");
        h.succeed();
    }

    // ------------------------------------------------------------------ H. components change capacity

    @GameTest(template = EMPTY_STRUCTURE)
    public void rocketCapacityFollowsComponents(GameTestHelper h) {
        Rocket rocket = spawnRocket(h, ModEntityTypes.TIER_1_ROCKET.get(), new BlockPos(2, 1, 2));
        long limit = FluidAmounts.toMillibuckets(rocket.fluidContainer().getLimit(0, FluidResource.BLANK));
        check(h, limit == 4_000, "Stock Tier 1 tank should be 4,000 mB, was " + limit);

        SpacecraftHolder.of(rocket).sbf$setLoadout(SpacecraftLoadout.EMPTY.with(1, SBItems.AUXILIARY_FUEL_TANK));
        limit = FluidAmounts.toMillibuckets(rocket.fluidContainer().getLimit(0, FluidResource.BLANK));
        check(h, limit == 6_500, "Tier 1 with auxiliary tank should be 6,500 mB, was " + limit);
        long inserted = insertFuel(rocket, ModFluids.FUEL.get(), 10_000);
        check(h, inserted == 6_500, "Only 6,500 mB should fit, inserted " + inserted);

        // A Tier 1 hull has one module bay; a second tank in bay 2 must be ignored.
        SpacecraftHolder.of(rocket).sbf$setLoadout(SpacecraftLoadout.EMPTY.with(1, SBItems.AUXILIARY_FUEL_TANK).with(2, SBItems.AUXILIARY_FUEL_TANK));
        check(h, SpacecraftHolder.of(rocket).sbf$getFuelCapacity() == 6_500, "Bays beyond the hull's slot count must not count");
        rocket.discard();
        h.succeed();
    }

    // ------------------------------------------------------------------ F. refuelling

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 200)
    public void fuelDepotRefuelsRocket(GameTestHelper h) {
        BlockPos depotPos = new BlockPos(1, 1, 1);
        h.setBlock(depotPos, SBBlocks.FUEL_DEPOT);
        ServerLevel level = h.getLevel();
        BlockPos abs = h.absolutePos(depotPos);
        // Fill through the generic CSL/Fabric lookup, exactly as an Ad Astra pipe or Fuel Refinery would.
        CommonStorage<FluidResource> tank = FluidApi.BLOCK.find(level, abs, Direction.UP);
        check(h, tank != null, "Fuel Depot must expose fluid storage to pipes");
        long filled = tank.insert(FluidResource.of(ModFluids.FUEL.get()), FluidAmounts.toPlatformAmount(10_000), false);
        check(h, FluidAmounts.toMillibuckets(filled) == 10_000, "Depot should accept 10,000 mB");
        long rejected = tank.insert(FluidResource.of(net.minecraft.world.level.material.Fluids.WATER), FluidAmounts.toPlatformAmount(1_000), false);
        check(h, rejected == 0, "Depot must reject non-fuel fluids");

        Rocket rocket = spawnRocket(h, ModEntityTypes.TIER_1_ROCKET.get(), new BlockPos(3, 1, 1));
        FuelDepotBlockEntity depot = (FuelDepotBlockEntity) h.getBlockEntity(depotPos);
        h.succeedWhen(() -> {
            long inRocket = FlightController.fuelMb(rocket);
            check(h, inRocket == 4_000, "Rocket should be topped up to 4,000 mB, has " + inRocket);
            check(h, depot.fuelMb() == 6_000, "Depot should hold 6,000 mB after the transfer, has " + depot.fuelMb());
            check(h, depot.deliveredMb() == 4_000, "Delivered counter mismatch " + depot.deliveredMb());
            depot.report();
            FuelDepotRegistry.Supply supply = FuelDepotRegistry.get(level.getServer()).supplyIn(Level.OVERWORLD);
            check(h, supply.depots() >= 1 && supply.fuelMb() >= 6_000, "Depot must be listed as a known supply");
            rocket.discard();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void fuelDepotKeepsContentsWhenBroken(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 1, 1);
        h.setBlock(pos, SBBlocks.FUEL_DEPOT);
        FuelDepotBlockEntity depot = (FuelDepotBlockEntity) h.getBlockEntity(pos);
        depot.tank().insert(FluidResource.of(ModFluids.CRYO_FUEL.get()), FluidAmounts.toPlatformAmount(5_000), false);
        List<ItemStack> drops = Block.getDrops(h.getBlockState(pos), h.getLevel(), h.absolutePos(pos), depot);
        check(h, drops.size() == 1 && drops.getFirst().is(SBItems.FUEL_DEPOT), "Depot should drop itself");
        var data = drops.getFirst().get(ModDataManagers.FLUID_CONTENTS.componentType());
        check(h, data != null && !data.stacks().isEmpty()
            && FluidAmounts.toMillibuckets(data.stacks().getFirst().amount()) == 5_000, "Dropped depot must keep its 5,000 mB");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void fuelDepotAndConsoleSurviveSaveLoad(GameTestHelper h) {
        BlockPos pos = new BlockPos(1, 1, 1);
        h.setBlock(pos, SBBlocks.FUEL_DEPOT);
        FuelDepotBlockEntity depot = (FuelDepotBlockEntity) h.getBlockEntity(pos);
        depot.tank().insert(FluidResource.of(ModFluids.FUEL.get()), FluidAmounts.toPlatformAmount(7_777), false);
        CompoundTag tag = depot.saveWithFullMetadata(h.getLevel().registryAccess());
        StarboundFrontier.LOG.info("[persist] depot nbt {}", tag);
        var loaded = net.minecraft.world.level.block.entity.BlockEntity.loadStatic(h.absolutePos(pos), h.getBlockState(pos), tag, h.getLevel().registryAccess());
        check(h, loaded instanceof FuelDepotBlockEntity d && d.fuelMb() == 7_777,
            "Depot must reload 7,777 mB, got " + (loaded instanceof FuelDepotBlockEntity d ? d.fuelMb() : -1));

        BlockPos cPos = new BlockPos(3, 1, 1);
        h.setBlock(cPos, SBBlocks.SHIPYARD_CONSOLE);
        ShipyardConsoleBlockEntity console = (ShipyardConsoleBlockEntity) h.getBlockEntity(cPos);
        console.getEnergy(null).insert(33_300, false);
        CompoundTag ctag = console.saveWithFullMetadata(h.getLevel().registryAccess());
        var cl = net.minecraft.world.level.block.entity.BlockEntity.loadStatic(h.absolutePos(cPos), h.getBlockState(cPos), ctag, h.getLevel().registryAccess());
        check(h, cl instanceof ShipyardConsoleBlockEntity c && c.energy().getStoredAmount() == 33_300, "Console must reload its energy");
        h.succeed();
    }

    // ------------------------------------------------------------------ flight plan, launch, arrival, persistence

    @GameTest(template = EMPTY_STRUCTURE)
    public void launchRequiresAndBurnsPlannedFuel(GameTestHelper h) {
        Rocket rocket = spawnRocket(h, ModEntityTypes.TIER_1_ROCKET.get(), new BlockPos(2, 1, 2));
        insertFuel(rocket, ModFluids.FUEL.get(), 4_000);
        check(h, !rocket.consumeFuel(true), "Without a flight plan an unpiloted/survival launch must be refused");

        ServerPlayer player = h.makeMockServerPlayerInLevel();
        player.setGameMode(GameType.SURVIVAL);
        player.moveTo(rocket.position());

        Component reply = NavigationService.setCourse(player, rocket, Destination.surface(MARS).key());
        check(h, SpacecraftHolder.of(rocket).sbf$getFlightPlan() == null, "Tier 1 must not accept a Mars course: " + reply.getString());

        NavigationService.setCourse(player, rocket, Destination.surface(MOON).key());
        FlightPlan plan = SpacecraftHolder.of(rocket).sbf$getFlightPlan();
        check(h, plan != null, "Moon course should be accepted");
        long expected = FlightController.estimate(rocket, plan.destination()).orElseThrow().fuel();
        check(h, rocket.consumeFuel(true), "Enough fuel for the Moon");
        check(h, rocket.consumeFuel(false), "Ignition should burn fuel");
        long left = FlightController.fuelMb(rocket);
        StarboundFrontier.LOG.info("[flight] Earth->Moon burned {} mB, {} mB left", expected, left);
        check(h, left == 4_000 - expected, "Exactly the planned cost must be burned (left " + left + ", expected " + (4_000 - expected) + ")");
        check(h, SpacecraftHolder.of(rocket).sbf$getFlightPlan().burnedFuel() == expected, "Burned fuel recorded on the plan");

        // A second ignition on the same course would need fuel we no longer have.
        check(h, !rocket.consumeFuel(true), "Cannot launch the same trip again without refuelling");
        rocket.discard();
        player.discard();
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void spacecraftStatePersistsThroughSave(GameTestHelper h) {
        Rocket rocket = spawnRocket(h, ModEntityTypes.TIER_3_ROCKET.get(), new BlockPos(2, 1, 2));
        SpacecraftLoadout loadout = SpacecraftLoadout.EMPTY.with(0, SBItems.HEAVY_LIFT_ENGINE).with(1, SBItems.AUXILIARY_FUEL_TANK).with(3, SBItems.ORBITAL_CRYOTANK);
        SpacecraftHolder.of(rocket).sbf$setLoadout(loadout);
        insertFuel(rocket, ModFluids.CRYO_FUEL.get(), 16_000);
        SpacecraftHolder.of(rocket).sbf$setFlightPlan(new FlightPlan(Destination.surface(VENUS), 1234, 0));

        CompoundTag saved = rocket.saveWithoutId(new CompoundTag());
        StarboundFrontier.LOG.info("[persist] saved keys {} attachments {}", saved.getAllKeys(), saved.get("fabric:attachments"));
        Rocket copy = ModEntityTypes.TIER_3_ROCKET.get().create(h.getLevel());
        copy.load(saved);
        check(h, SpacecraftHolder.of(copy).sbf$getLoadout().equals(loadout), "Loadout must survive save/load");
        check(h, SpacecraftHolder.of(copy).sbf$getFlightPlan() != null
            && SpacecraftHolder.of(copy).sbf$getFlightPlan().destination().equals(Destination.surface(VENUS)), "Flight plan must survive save/load");
        check(h, FlightController.fuelMb(copy) == 16_000, "Fuel must survive save/load (16,000 mB > stock tank), was " + FlightController.fuelMb(copy));
        check(h, SpacecraftHolder.of(copy).sbf$getFuelCapacity() == 8_000 + 2_500 + 6_000, "Capacity from components after load");

        // Breaking the rocket yields one item carrying everything; nothing is duplicated.
        ItemStack drop = copy.getDropStack();
        check(h, loadout.equals(drop.get(SBDataComponents.LOADOUT)), "Drop keeps loadout");
        long dropFuel = FluidAmounts.toMillibuckets(new ModifyOnlyContext(drop).find(FluidApi.ITEM).getAmount(0));
        check(h, dropFuel == 16_000, "Drop keeps all 16,000 mB, had " + dropFuel);
        check(h, FlightController.fuelMb(copy) == 0, "Fuel moved (not copied) into the item");
        rocket.discard();
        h.succeed();
    }

    // ------------------------------------------------------------------ G. shipyard rules (orbital half: WorldSelfTest)

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void shipyardEnforcesRulesPlanetside(GameTestHelper h) {
        // Planetside console
        BlockPos consolePos = new BlockPos(1, 1, 1);
        h.setBlock(consolePos, SBBlocks.SHIPYARD_CONSOLE);
        ShipyardConsoleBlockEntity console = (ShipyardConsoleBlockEntity) h.getBlockEntity(consolePos);
        ValueStorage external = EnergyApi.BLOCK.find(h.getLevel(), h.absolutePos(consolePos), Direction.NORTH);
        check(h, external != null, "Shipyard console must accept energy from cables");
        long accepted = external.insert(60_000, false);
        check(h, accepted == 60_000, "Console should accept energy, took " + accepted);
        check(h, external.extract(1_000, false) == 0, "Cables must not drain the console");

        Rocket rocket = spawnRocket(h, ModEntityTypes.TIER_2_ROCKET.get(), new BlockPos(4, 1, 1));
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        ShipyardMenu menu = ShipyardMenu.server(0, player.getInventory(), console, new com.starboundfrontier.spacecraft.RocketTarget(rocket), rocket);
        check(h, !menu.slots.get(0).mayPlace(new ItemStack(SBItems.VACUUM_ENGINE)), "Vacuum engine must be refused planetside");
        check(h, menu.slots.get(1).mayPlace(new ItemStack(SBItems.AUXILIARY_FUEL_TANK)), "Auxiliary tank installs planetside");
        check(h, !menu.slots.get(3).isActive(), "Tier 2 hull has only two module bays");
        menu.slots.get(1).set(new ItemStack(SBItems.AUXILIARY_FUEL_TANK));
        check(h, SpacecraftHolder.of(rocket).sbf$getLoadout().get(1) == SBItems.AUXILIARY_FUEL_TANK, "Install must be committed to the rocket");
        check(h, console.energy().getStoredAmount() == 60_000 - ShipyardRules.GROUND_OPERATION_ENERGY, "Install must cost energy");
        check(h, menu.slots.get(0).mayPlace(new ItemStack(SBItems.HEAVY_LIFT_ENGINE)), "Heavy-lift booster is ground-class");
        menu.removed(player);
        check(h, !ShipyardMenu.isBeingServiced(rocket), "Session released on close");

        // Removing a tank while carrying more fuel than the smaller tank can hold is refused.
        insertFuel(rocket, ModFluids.FUEL.get(), 8_000);
        ShipyardMenu menu2 = ShipyardMenu.server(0, player.getInventory(), console, new com.starboundfrontier.spacecraft.RocketTarget(rocket), rocket);
        check(h, !menu2.slots.get(1).mayPickup(player), "Cannot remove a tank holding fuel the hull cannot keep");
        menu2.removed(player);
        rocket.discard();

        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void adAstraFuelRefineryStillProducesFuel(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2);
        h.setBlock(pos, ModBlocks.FUEL_REFINERY.get().defaultBlockState());
        BlockPos abs = h.absolutePos(pos);
        CommonStorage<FluidResource> fluids = FluidApi.BLOCK.find(h.getLevel(), abs, null);
        ValueStorage energy = EnergyApi.BLOCK.find(h.getLevel(), abs, null);
        check(h, fluids != null && energy != null, "Refinery exposes fluids and energy");
        fluids.insert(FluidResource.of(ModFluids.OIL.get()), FluidAmounts.toPlatformAmount(1_000), false);
        energy.insert(energy.getCapacity(), false);
        h.succeedWhen(() -> {
            long fuel = 0;
            for (int i = 0; i < fluids.size(); i++) {
                if (fluids.getResource(i).isOf(ModFluids.FUEL.get())) fuel += FluidAmounts.toMillibuckets(fluids.getAmount(i));
            }
            check(h, fuel > 0, "Refinery should be turning oil into fuel, has " + fuel);
        });
    }

    // ------------------------------------------------------------------ I. survival recipes

    @GameTest(template = EMPTY_STRUCTURE)
    public void everyStageOneItemHasASurvivalRecipe(GameTestHelper h) {
        var recipes = h.getLevel().getRecipeManager();
        for (String id : List.of("fuel_depot", "shipyard_console", "auxiliary_fuel_tank", "emergency_beacon",
            "heavy_lift_engine", "vacuum_engine", "lattice_truss_frame", "orbital_cryotank")) {
            var holder = recipes.byKey(StarboundFrontier.id(id));
            check(h, holder.isPresent(), "Missing recipe " + id);
            var recipe = holder.get().value();
            for (Ingredient ingredient : recipe.getIngredients()) {
                check(h, ingredient.isEmpty() || ingredient.getItems().length > 0, "Recipe " + id + " has an unresolvable ingredient");
            }
            var result = recipe.getResultItem(h.getLevel().registryAccess());
            check(h, result.getItem() == net.minecraft.core.registries.BuiltInRegistries.ITEM.get(StarboundFrontier.id(id)), "Recipe " + id + " output");
        }
        h.succeed();
    }
}
