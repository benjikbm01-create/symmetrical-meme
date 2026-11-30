package com.starboundfrontier.test;

import com.starboundfrontier.registry.SBItems;
import com.starboundfrontier.ship.ShipLocation;
import com.starboundfrontier.ship.SpacecraftRecord;
import com.starboundfrontier.ship.SpacecraftRegistry;
import com.starboundfrontier.spacecraft.HullType;
import com.starboundfrontier.spacecraft.ShipyardRules;
import com.starboundfrontier.spacecraft.SpacecraftLoadout;
import com.starboundfrontier.spacecraft.SpacecraftStats;
import com.starboundfrontier.travel.Destination;
import com.starboundfrontier.travel.FlightPlan;
import earth.terrarium.adastra.common.registry.ModFluids;
import earth.terrarium.common_storage_lib.resources.fluid.FluidResource;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Stage 2 rules: typed bays, structural mass, lift vs gravity, wear, and record persistence. */
public final class Stage2GameTests implements FabricGameTest {

    private static final long ENERGY = 100_000;

    private static void check(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private static Optional<Component> install(Item item, int slot, HullType hull, boolean orbit, SpacecraftLoadout current) {
        return ShipyardRules.canInstall(new ItemStack(item), slot, hull, orbit, ENERGY, current);
    }

    private static String key(Optional<Component> refusal) {
        return refusal.map(c -> c.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t ? t.getKey() : c.getString())
            .orElse("<allowed>");
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void typedBaysEnforceCompatibility(GameTestHelper h) {
        SpacecraftLoadout empty = SpacecraftLoadout.EMPTY;
        // Shuttle bays: ENGINE, TANK, TANK, CARGO, POWER, SYSTEMS, SYSTEMS, SHIELDING, STRUCTURE
        check(install(SBItems.CRYOGENIC_ENGINE, 0, HullType.SHUTTLE, false, empty).isEmpty(), "cryogenic engine fits the shuttle mount on the ground");
        check(install(SBItems.CARGO_MODULE, 3, HullType.SHUTTLE, false, empty).isEmpty(), "cargo module fits a CARGO bay");
        check(key(install(SBItems.CARGO_MODULE, 1, HullType.SHUTTLE, false, empty)).equals("shipyard.starbound_frontier.wrong_bay"),
            "cargo module refused in a TANK bay");
        check(key(install(SBItems.BATTERY_BANK, 0, HullType.SHUTTLE, false, empty)).equals("shipyard.starbound_frontier.wrong_bay"),
            "battery refused on the engine mount");
        check(install(SBItems.LANDING_GEAR, 8, HullType.SHUTTLE, false, empty).isEmpty(), "landing gear fits the STRUCTURE bay");
        // Crewed-only parts never fit basic rockets' universal bays.
        check(key(install(SBItems.CARGO_MODULE, 1, HullType.BASIC_3, false, empty)).equals("shipyard.starbound_frontier.crewed_only"),
            "cargo module refused on a basic rocket");
        check(install(SBItems.AUXILIARY_FUEL_TANK, 1, HullType.BASIC_3, false, empty).isEmpty(), "Stage 1 tank still fits a basic rocket");
        // Orbital-class parts need an orbital console; tier-gated parts need a rated hull.
        check(key(install(SBItems.VACUUM_ENGINE, 0, HullType.SHUTTLE, false, empty)).equals("shipyard.starbound_frontier.needs_orbit"),
            "vacuum engine needs orbit");
        check(install(SBItems.VACUUM_ENGINE, 0, HullType.SHUTTLE, true, empty).isEmpty(), "vacuum engine installs in orbit");
        check(key(install(SBItems.RADIATION_SHIELDING, 1, HullType.BASIC_1, false, empty)).equals("shipyard.starbound_frontier.tier_low"),
            "radiation shielding needs a Tier 2 hull");
        check(key(install(SBItems.AUXILIARY_FUEL_TANK, 5, HullType.BASIC_1, false, empty)).equals("shipyard.starbound_frontier.slot_locked"),
            "missing bays are locked");
        // Energy is required for every operation.
        check(key(ShipyardRules.canInstall(new ItemStack(SBItems.CARGO_MODULE), 3, HullType.SHUTTLE, false, 0, empty))
            .equals("shipyard.starbound_frontier.no_energy"), "no energy, no install");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void massLiftAndStructureLimits(GameTestHelper h) {
        SpacecraftLoadout shuttle = SpacecraftLoadout.EMPTY
            .with(0, SBItems.CRYOGENIC_ENGINE)
            .with(3, SBItems.CARGO_MODULE)
            .with(4, SBItems.BATTERY_BANK)
            .with(5, SBItems.LIFE_SUPPORT_MODULE)
            .with(8, SBItems.LANDING_GEAR);
        SpacecraftStats s = SpacecraftStats.compute(HullType.SHUTTLE, shuttle, 0);
        check(Math.abs(s.dryMass() - (10 + 1.5 + 1.5 + 0.8 + 1.2 + 0.8)) < 1e-6, "shuttle dry mass sums hull + components: " + s.dryMass());
        check(s.cargoSlots() == 9 + 12, "cargo slots: " + s.cargoSlots());
        check(s.batteryCapacity() == 12_000 + 30_000, "battery: " + s.batteryCapacity());
        check(s.oxygenCapacity() == 12_000, "oxygen: " + s.oxygenCapacity());
        check(s.landingGear(), "landing gear");
        check(s.requiredFuel() != null, "cryogenic engine requires cryo fuel");
        check(s.liftAt(9.807) >= s.totalMass(), "cryogenic shuttle lifts off Earth");
        // A fully fitted, radiation-shielded shuttle with a full hold exceeds its structural limit (cargo mass counts).
        SpacecraftLoadout full = shuttle.with(1, SBItems.AUXILIARY_FUEL_TANK).with(2, SBItems.AUXILIARY_FUEL_TANK)
            .with(6, SBItems.GUIDANCE_COMPUTER).with(7, SBItems.RADIATION_SHIELDING);
        SpacecraftStats loaded = SpacecraftStats.compute(HullType.SHUTTLE, full, 21 * SpacecraftStats.TONNES_PER_STACK);
        check(loaded.totalMass() > HullType.SHUTTLE.maxMass(), "full shuttle exceeds 26 t: " + loaded.totalMass());

        // The freighter cannot leave Earth on a cryogenic engine, but can with heavy lift; vacuum engine only from orbit/low g.
        SpacecraftLoadout freighter = SpacecraftLoadout.EMPTY.with(0, SBItems.CRYOGENIC_ENGINE)
            .with(3, SBItems.CARGO_MODULE).with(4, SBItems.CARGO_MODULE).with(5, SBItems.CARGO_MODULE);
        SpacecraftStats f = SpacecraftStats.compute(HullType.FREIGHTER, freighter, 40 * SpacecraftStats.TONNES_PER_STACK);
        check(f.totalMass() > f.liftAt(9.807), "loaded freighter too heavy for a cryogenic engine on Earth: " + f.totalMass());
        SpacecraftStats heavy = SpacecraftStats.compute(HullType.FREIGHTER, freighter.with(0, SBItems.HEAVY_LIFT_ENGINE), 40 * SpacecraftStats.TONNES_PER_STACK);
        check(heavy.totalMass() <= heavy.liftAt(9.807), "heavy-lift freighter lifts off Earth");
        check(heavy.liftAt(1.62) > heavy.liftAt(9.807) * 5, "Moon gravity multiplies lift");

        // Structural limit at install time.
        SpacecraftLoadout basic = SpacecraftLoadout.EMPTY.with(0, SBItems.HEAVY_LIFT_ENGINE);
        check(install(SBItems.RADIATION_SHIELDING, 1, HullType.BASIC_2, false, basic).isEmpty(), "9+2.5+2.5 t fits a 20 t Tier 2 hull");
        // Crewed hull without an engine cannot fly; basic hulls keep a stock engine.
        check(!SpacecraftStats.compute(HullType.SHUTTLE, SpacecraftLoadout.EMPTY, 0).hasEngine(), "unfitted shuttle has no engine");
        check(SpacecraftStats.compute(HullType.BASIC_1, SpacecraftLoadout.EMPTY, 0).hasEngine(), "basic rocket has its stock engine");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void wearDegradesAndFailsComponents(GameTestHelper h) {
        SpacecraftLoadout l = SpacecraftLoadout.EMPTY.with(0, SBItems.CRYOGENIC_ENGINE).with(7, SBItems.ABLATIVE_HEAT_SHIELD);
        SpacecraftLoadout worn = l.worn(HullType.SHUTTLE, true, true);
        check(worn.conditionOf(0) == 1000 - 35, "engine launch wear: " + worn.conditionOf(0));
        check(worn.conditionOf(7) == 1000 - 60, "heat shield landing wear: " + worn.conditionOf(7));
        check(SpacecraftStats.conditionFactor(500) == 1.0 && SpacecraftStats.conditionFactor(0) == 0.8, "condition factor curve");
        SpacecraftStats healthy = SpacecraftStats.compute(HullType.SHUTTLE, l, 0);
        SpacecraftStats tired = SpacecraftStats.compute(HullType.SHUTTLE, l.withCondition(0, 250), 0);
        check(tired.vacuumEfficiency() < healthy.vacuumEfficiency(), "worn engine loses efficiency");
        SpacecraftStats failed = SpacecraftStats.compute(HullType.SHUTTLE, l.withCondition(0, 0).withCondition(7, 0), 0);
        check(!failed.hasEngine(), "engine at 0 % fails");
        check(failed.heatProtection() == 0, "failed heat shield protects nothing");
        check(l.with(0, SBItems.CRYOGENIC_ENGINE).conditionOf(0) == 1000, "replacing a component restores condition");
        // Basic rockets: the stock engine wears too.
        check(SpacecraftLoadout.EMPTY.worn(HullType.BASIC_1, true, false).conditionOf(0) == 1000 - 30, "stock engine wears");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void loadoutCodecIsLenientAndBackwardCompatible(GameTestHelper h) {
        // Stage 1 save: 4 modules, no condition list, one unknown id.
        CompoundTag stage1 = new CompoundTag();
        stage1.putString("engine", "starbound_frontier:vacuum_engine");
        net.minecraft.nbt.ListTag modules = new net.minecraft.nbt.ListTag();
        for (String id : List.of("starbound_frontier:auxiliary_fuel_tank", "some_removed_mod:thing", "minecraft:air", "minecraft:air")) {
            modules.add(net.minecraft.nbt.StringTag.valueOf(id));
        }
        stage1.put("modules", modules);
        SpacecraftLoadout l = SpacecraftLoadout.fromTag(stage1);
        check(l.engine() == SBItems.VACUUM_ENGINE, "engine survives");
        check(l.get(1) == SBItems.AUXILIARY_FUEL_TANK, "module survives");
        check(l.get(2) == Items.AIR, "unknown component becomes an empty bay");
        check(l.modules().size() == SpacecraftLoadout.MODULES && l.condition().size() == SpacecraftLoadout.CONDITION_ENTRIES, "normalised sizes");
        check(l.conditionOf(0) == 1000, "missing condition = full");
        SpacecraftLoadout round = SpacecraftLoadout.fromTag(l.withCondition(1, 420).toTag());
        check(round.equals(l.withCondition(1, 420)), "round trip");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void spacecraftRecordPersistsEverything(GameTestHelper h) {
        var server = h.getLevel().getServer();
        SpacecraftRegistry registry = new SpacecraftRegistry();
        UUID owner = UUID.randomUUID();
        ShipLocation at = new ShipLocation(ShipLocation.Status.DOCKED, Level.OVERWORLD, new BlockPos(10, 70, -4), 90, new BlockPos(10, 69, -4));
        SpacecraftRecord a = registry.create(owner, "Persephone", HullType.SHUTTLE, at);
        SpacecraftRecord b = registry.create(owner, "Mule", HullType.FREIGHTER, at);
        check(a.interiorIndex() != b.interiorIndex(), "unique interior plots");
        check(!a.id().equals(b.id()), "unique ids");
        a.setLoadout(SpacecraftLoadout.EMPTY.with(0, SBItems.CRYOGENIC_ENGINE).with(4, SBItems.BATTERY_BANK)
            .with(5, SBItems.LIFE_SUPPORT_MODULE).withCondition(0, 640));
        a.tank().insert(FluidResource.of(ModFluids.CRYO_FUEL.get()), earth.terrarium.common_storage_lib.resources.fluid.util.FluidAmounts.toPlatformAmount(3_000), false);
        a.setEnergy(20_000);
        a.setOxygen(5_000);
        a.cargo().setItem(0, new ItemStack(Items.IRON_INGOT, 64));
        a.setPlan(new FlightPlan(Destination.surface(ResourceLocation.parse("ad_astra:moon")), 1_234, 0));

        CompoundTag saved = registry.save(new CompoundTag(), server.registryAccess());
        SpacecraftRegistry loaded = SpacecraftRegistry.load(saved, server.registryAccess());
        SpacecraftRecord r = loaded.get(a.id());
        check(r != null, "record reloads");
        check(r.name().equals("Persephone") && r.owner().equals(owner) && r.hull() == HullType.SHUTTLE, "identity");
        check(r.loadout().equals(a.loadout()), "components + condition");
        check(r.fuelMb() == 3_000 && r.fuel().getType() == ModFluids.CRYO_FUEL.get(), "fuel " + r.fuelMb());
        check(r.energy() == 20_000 && r.oxygenMb() == 5_000, "power and oxygen");
        check(r.cargo().getItem(0).is(Items.IRON_INGOT) && r.cargo().getItem(0).getCount() == 64, "cargo");
        check(Math.abs(r.cargo().mass() - SpacecraftStats.TONNES_PER_STACK) < 1e-6, "cargo mass cached: " + r.cargo().mass());
        check(r.location().equals(at), "docking location");
        check(r.plan() != null && r.plan().plannedFuel() == 1_234, "destination");
        check(r.interiorIndex() == a.interiorIndex() && loaded.byInterior(a.interiorIndex()) == r, "interior id");
        SpacecraftRecord c = loaded.create(owner, "Third", HullType.SHUTTLE, at);
        check(c.interiorIndex() > Math.max(a.interiorIndex(), b.interiorIndex()), "no interior plot reuse after reload");
        // Energy/oxygen clamp to capacity when components change (no free storage).
        r.setLoadout(r.loadout().with(4, Items.AIR));
        check(r.energy() <= r.stats().batteryCapacity(), "energy clamped to the smaller battery");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void everyStageTwoItemHasASurvivalRecipe(GameTestHelper h) {
        var recipes = h.getLevel().getRecipeManager();
        var ids = new java.util.ArrayList<>(List.of("docking_clamp", "cryogenic_engine", "cargo_module", "battery_bank", "solar_array",
            "guidance_computer", "life_support_module", "ablative_heat_shield", "radiation_shielding", "landing_gear", "spare_parts_kit",
            "fuel_canister", "field_guide"));
        ids.add("nasa_workbench/exploration_shuttle_from_nasa_workbench");
        ids.add("nasa_workbench/industrial_freighter_from_nasa_workbench");
        for (String id : ids) {
            var holder = recipes.byKey(com.starboundfrontier.StarboundFrontier.id(id));
            check(holder.isPresent(), "Missing recipe " + id);
            var recipe = holder.get().value();
            List<net.minecraft.world.item.crafting.Ingredient> parts = recipe instanceof earth.terrarium.adastra.common.recipes.machines.NasaWorkbenchRecipe nasa
                ? nasa.ingredients() : recipe.getIngredients();
            check(!parts.isEmpty(), "Recipe " + id + " has no ingredients");
            for (net.minecraft.world.item.crafting.Ingredient ingredient : parts) {
                check(ingredient.isEmpty() || ingredient.getItems().length > 0, "Recipe " + id + " has an unresolvable ingredient");
            }
            String expected = id.contains("/") ? id.substring(id.indexOf('/') + 1, id.indexOf("_from_")) : id;
            var result = recipe instanceof earth.terrarium.adastra.common.recipes.machines.NasaWorkbenchRecipe nasa
                ? nasa.result() : recipe.getResultItem(h.getLevel().registryAccess());
            check(result.getItem() == net.minecraft.core.registries.BuiltInRegistries.ITEM.get(com.starboundfrontier.StarboundFrontier.id(expected)),
                "Recipe " + id + " output " + result);
        }
        // Hulls are built at Ad Astra's NASA Workbench, like its own rockets.
        var shuttle = recipes.byKey(com.starboundfrontier.StarboundFrontier.id("nasa_workbench/exploration_shuttle_from_nasa_workbench")).orElseThrow();
        check(shuttle.value().getType() == earth.terrarium.adastra.common.registry.ModRecipeTypes.NASA_WORKBENCH.get(), "shuttle is a NASA Workbench recipe");
        check(((earth.terrarium.adastra.common.recipes.machines.NasaWorkbenchRecipe) shuttle.value()).ingredients().size() == 14,
            "NASA Workbench recipes take 14 parts");
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void wornPartsKeepTheirWearAndSwapsPayTwice(GameTestHelper h) {
        BlockPos consolePos = new BlockPos(1, 1, 1);
        h.setBlock(consolePos, com.starboundfrontier.registry.SBBlocks.SHIPYARD_CONSOLE);
        var console = (com.starboundfrontier.block.ShipyardConsoleBlockEntity) h.getBlockEntity(consolePos);
        console.getEnergy(null).insert(100_000, false);
        var rocket = h.spawn(earth.terrarium.adastra.common.registry.ModEntityTypes.TIER_2_ROCKET.get(), new BlockPos(4, 1, 1));
        rocket.setNoGravity(true);
        var holder = com.starboundfrontier.spacecraft.SpacecraftHolder.of(rocket);
        // Stock engine worn to 60 %, then a Heavy-Lift engine at 30 % installed over it.
        holder.sbf$setLoadout(SpacecraftLoadout.EMPTY.withCondition(0, 600));
        var player = h.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var target = new com.starboundfrontier.spacecraft.RocketTarget(rocket);
        var menu = com.starboundfrontier.menu.ShipyardMenu.server(0, player.getInventory(), console, target, rocket);
        ItemStack worn = new ItemStack(SBItems.HEAVY_LIFT_ENGINE);
        worn.set(com.starboundfrontier.registry.SBDataComponents.CONDITION, 300);
        menu.slots.get(0).set(worn);
        check(holder.sbf$getLoadout().conditionOf(0) == 300, "installed part brings its wear: " + holder.sbf$getLoadout().conditionOf(0));
        check(holder.sbf$getLoadout().conditionOf(SpacecraftLoadout.STOCK_ENGINE) == 600, "stock engine wear remembered");
        // Taking it out yields an item that still carries 30 %; refitting does not repair it.
        ItemStack out = menu.slots.get(0).getItem().copy();
        check(out.getOrDefault(com.starboundfrontier.registry.SBDataComponents.CONDITION, 1000) == 300, "removed part carries its wear");
        menu.slots.get(0).set(ItemStack.EMPTY);
        check(holder.sbf$getLoadout().conditionOf(0) == 600, "stock engine resumes at its own wear, not 100 %");
        menu.slots.get(0).set(out);
        check(holder.sbf$getLoadout().conditionOf(0) == 300, "refitting a worn part does not repair it");
        // A swap needs energy for both the removal and the installation.
        long before = console.energy().getStoredAmount();
        console.energy().extract(before - (ShipyardRules.GROUND_OPERATION_ENERGY + 1_000), false);
        check(!menu.slots.get(0).mayPlace(new ItemStack(SBItems.CRYOGENIC_ENGINE)), "swap refused without energy for two operations");
        menu.removed(player);
        rocket.discard();
        h.succeed();
    }

    /**
     * Ad Astra's Fuel Refinery on Fabric made 5 droplets per tick (17 mB in 300 ticks, measured before the fix). With
     * {@code RefiningRecipeMixin} it refines 5 mB per tick: 1,000 mB of oil becomes 1,000 mB of fuel in ~200 ticks.
     */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void refineryRateIsCorrectedOnFabric(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2);
        h.setBlock(pos, earth.terrarium.adastra.common.registry.ModBlocks.FUEL_REFINERY.get().defaultBlockState());
        BlockPos abs = h.absolutePos(pos);
        var fluids = earth.terrarium.common_storage_lib.fluid.FluidApi.BLOCK.find(h.getLevel(), abs, null);
        var energy = earth.terrarium.common_storage_lib.energy.EnergyApi.BLOCK.find(h.getLevel(), abs, null);
        fluids.insert(FluidResource.of(earth.terrarium.adastra.common.registry.ModFluids.OIL.get()),
            earth.terrarium.common_storage_lib.resources.fluid.util.FluidAmounts.toPlatformAmount(1_000), false);
        energy.insert(energy.getCapacity(), false);
        h.runAtTickTime(150, () -> energy.insert(energy.getCapacity(), false));
        h.runAtTickTime(320, () -> {
            long fuel = 0;
            for (int i = 0; i < fluids.size(); i++) {
                if (fluids.getResource(i).isOf(earth.terrarium.adastra.common.registry.ModFluids.FUEL.get())) fuel += fluids.getAmount(i);
            }
            long mb = earth.terrarium.common_storage_lib.resources.fluid.util.FluidAmounts.toMillibuckets(fuel);
            com.starboundfrontier.StarboundFrontier.LOG.info("[rate] refinery: {} mB fuel after 320 ticks", mb);
            check(mb >= 950 && mb <= 1_000, "1,000 mB oil should be refined in ~200 ticks (no fuel created), got " + mb + " mB");
            h.succeed();
        });
    }

    /** Cryo Freezer on Fabric: an ice shard now freezes into 25 mB of cryo fuel (was 25 droplets = 0.3 mB). */
    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void cryoFreezerRateIsCorrectedOnFabric(GameTestHelper h) {
        BlockPos pos = new BlockPos(2, 1, 2);
        h.setBlock(pos, earth.terrarium.adastra.common.registry.ModBlocks.CRYO_FREEZER.get().defaultBlockState());
        BlockPos abs = h.absolutePos(pos);
        var freezer = (net.minecraft.world.Container) h.getBlockEntity(pos);
        freezer.setItem(1, new ItemStack(earth.terrarium.adastra.common.registry.ModItems.ICE_SHARD.get(), 4));
        var fluids = earth.terrarium.common_storage_lib.fluid.FluidApi.BLOCK.find(h.getLevel(), abs, null);
        var energy = earth.terrarium.common_storage_lib.energy.EnergyApi.BLOCK.find(h.getLevel(), abs, null);
        energy.insert(energy.getCapacity(), false);
        h.runAtTickTime(360, () -> {
            long mb = earth.terrarium.common_storage_lib.resources.fluid.util.FluidAmounts.toMillibuckets(fluids.getAmount(0));
            int shardsLeft = freezer.getItem(1).getCount();
            com.starboundfrontier.StarboundFrontier.LOG.info("[rate] cryo freezer: {} mB cryo, {} shards left", mb, shardsLeft);
            check(mb == (4 - shardsLeft) * 25L && mb >= 50, "each ice shard should freeze into 25 mB, got " + mb + " mB from " + (4 - shardsLeft));
            h.succeed();
        });
    }
}
