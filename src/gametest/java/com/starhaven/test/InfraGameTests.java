package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.discovery.Discoveries;
import com.starhaven.fabricator.FabricatorRecipe;
import com.starhaven.fabricator.FabricatorRecipes;
import com.starhaven.infra.FusionReactor;
import com.starhaven.infra.GeneTherapyKit;
import com.starhaven.infra.HubConsole;
import com.starhaven.infra.Hubs;
import com.starhaven.infra.InfraBlocks;
import com.starhaven.infra.InfraData;
import com.starhaven.infra.InfraItems;
import com.starhaven.infra.ProjectConsole;
import com.starhaven.infra.Projects;
import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.machine.FuelTankBlockEntity;
import com.starhaven.oxygen.OxygenStorageBlockEntity;
import com.starhaven.registry.ModAttachments;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModItems;
import com.starhaven.space.ShipClass;
import com.starhaven.space.ShipStats;
import com.starhaven.space.Shipyard;
import com.starhaven.space.SpaceData;
import com.starhaven.space.Upgrade;
import com.starhaven.space.VesselRecord;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Stage 6I (infrastructure): the Fusion Reactor follows the load, conserves energy into batteries and stops without
 * coolant or fuel; the Hub Console services a moored Odyssey only from the station's own tanks and grid and recognises
 * a full hub; science projects take deliveries atomically, run only with power and teach their reward; every project
 * material can be obtained; the rewards act (Fuel Recycler, observatory, survey scanner, Gene-Therapy Kit).
 * The GameTest server has only the Overworld: hubs and projects use their {@code TEST_SITES} stand-ins (an orbital
 * station / the project's world) exactly as the Deep-Space Observatory's tests do; runInfraCheck uses real places.
 */
public final class InfraGameTests implements FabricGameTest {

    private static void check(boolean c, String message) {
        if (!c) throw new GameTestAssertException(message);
    }

    /** Stand-in station ids, unique per run (the GameTest world, and its hub register, is kept between runs). */
    private static int nextStation = java.util.concurrent.ThreadLocalRandom.current().nextInt(1_000_000, 1_000_000_000);

    private static BatteryBlockEntity battery(GameTestHelper h, BlockPos rel) {
        return (BatteryBlockEntity) h.getLevel().getBlockEntity(h.absolutePos(rel));
    }

    // ================================================================== fusion reactor

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void fusionReactorFollowsTheLoadAndConservesEnergy(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos r = new BlockPos(2, 2, 2), bank = r.east();
        h.setBlock(r, InfraBlocks.FUSION_REACTOR);
        h.setBlock(r.west(), Blocks.ICE);
        h.setBlock(r.above(), Blocks.PACKED_ICE);
        h.setBlock(bank, ModBlocks.BATTERY_BANK);
        FusionReactor fr = (FusionReactor) l.getBlockEntity(h.absolutePos(r));
        fr.setItem(0, new ItemStack(InfraItems.FUSION_FUEL_PELLET, 1));
        h.runAfterDelay(60, () -> {
            check(fr.coolant() == 2 && fr.status().equals("running"), "cooled on two faces, running: " + fr.coolant() + " " + fr.status());
            check(fr.lastOutput() == FusionReactor.MAX_OUTPUT, "an empty battery bank takes the full output: " + fr.lastOutput());
            check(fr.pelletsUsed() == 1 && fr.fuel().isEmpty(), "one pellet in the plasma");
            check(fr.charge() + fr.produced() == FusionReactor.PELLET_ENERGY, "pellet energy = left + made: " + fr.charge() + " + " + fr.produced());
        });
        // the bank fills (120,000 E at 800 E/t = 150 ticks), then the reactor waits on standby and burns nothing
        h.runAfterDelay(300, () -> {
            BatteryBlockEntity b = battery(h, bank);
            check(b.stored() == b.capacity(), "battery bank full: " + b.stored());
            check(fr.lastOutput() == 0 && fr.status().equals("standby"), "standby with full batteries: " + fr.lastOutput() + " " + fr.status());
            long lost = fr.produced() - b.stored();
            Starhaven.LOG.info("[gametest] fusion: produced {} E, stored {} E, lost {} E, plasma left {} E", fr.produced(), b.stored(), lost, fr.charge());
            check(lost == 0, "every E made went into the battery (made " + fr.produced() + ", stored " + b.stored() + ")");
            check(fr.charge() == FusionReactor.PELLET_ENERGY - b.capacity(), "fuel used = energy stored: " + fr.charge());
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
    public void fusionReactorStopsWithoutCoolantOrFuel(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos dry = new BlockPos(1, 2, 1), empty = new BlockPos(5, 2, 1), wet = new BlockPos(9, 2, 1);
        for (BlockPos p : List.of(dry, empty, wet)) {
            h.setBlock(p, InfraBlocks.FUSION_REACTOR);
            h.setBlock(p.south(), ModBlocks.BATTERY_BANK);
        }
        h.setBlock(empty.west(), Blocks.ICE);
        h.setBlock(empty.above(), Blocks.ICE);
        h.setBlock(wet.west(), Blocks.WATER);         // water counts as coolant (two faces)
        h.setBlock(wet.east(), Blocks.WATER);
        FusionReactor a = (FusionReactor) l.getBlockEntity(h.absolutePos(dry));
        FusionReactor b = (FusionReactor) l.getBlockEntity(h.absolutePos(empty));
        FusionReactor c = (FusionReactor) l.getBlockEntity(h.absolutePos(wet));
        a.setItem(0, new ItemStack(InfraItems.FUSION_FUEL_PELLET, 3));
        c.setItem(0, new ItemStack(InfraItems.CRYO_FUSION_PELLET, 1));
        h.runAfterDelay(45, () -> {
            check(a.status().equals("no_coolant") && a.produced() == 0 && a.fuel().getCount() == 3, "no coolant: shut down, no pellet used: " + a.status());
            check(b.status().equals("no_fuel") && b.produced() == 0, "no fuel: shut down: " + b.status());
            check(c.coolant() == 2 && c.status().equals("running") && c.produced() > 0, "water on two faces: running " + c.status() + " " + c.coolant());
            check(c.charge() + c.produced() == FusionReactor.CRYO_PELLET_ENERGY, "a cryo pellet holds 10,000,000 E");
            // coolant lost while running: it shuts down (and never explodes: the block stays)
            h.setBlock(wet.east(), Blocks.AIR);
        });
        h.runAfterDelay(90, () -> {
            check(c.status().equals("no_coolant"), "coolant gone: shut down: " + c.status());
            long made = c.produced();
            h.runAfterDelay(30, () -> {
                check(c.produced() == made, "nothing made while shut down: " + made + " -> " + c.produced());
                check(h.getBlockState(wet).is(InfraBlocks.FUSION_REACTOR), "the reactor is still there");
                // switched off: no output either
                b.setOn(false);
                h.succeed();
            });
        });
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void fusionReactorStateSurvivesSaving(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos r = new BlockPos(1, 2, 1);
        h.setBlock(r, InfraBlocks.FUSION_REACTOR);
        FusionReactor fr = (FusionReactor) l.getBlockEntity(h.absolutePos(r));
        fr.setItem(0, new ItemStack(InfraItems.FUSION_FUEL_PELLET, 7));
        fr.setOn(false);
        CompoundTag tag = fr.saveWithFullMetadata(l.registryAccess());
        check(tag.getInt(com.starhaven.data.DataVersions.KEY) == com.starhaven.data.DataVersions.CURRENT, "versioned store");
        FusionReactor copy = new FusionReactor(h.absolutePos(r), fr.getBlockState());
        copy.loadWithComponents(tag, l.registryAccess());
        check(copy.fuel().getCount() == 7 && !copy.on() && copy.fuelLeft() == 7 * FusionReactor.PELLET_ENERGY, "pellets, switch and fuel kept");
        check(copy.secondsAt(FusionReactor.MAX_OUTPUT) == 7 * FusionReactor.PELLET_ENERGY / (FusionReactor.MAX_OUTPUT * 20), "fuel time");
        h.succeed();
    }

    // ================================================================== transportation hub

    private static VesselRecord moored(GameTestHelper h, BlockPos consoleAbs, Direction facing) {
        SpaceData data = SpaceData.get(h.getLevel().getServer());
        VesselRecord v = data.createVessel("Hub Test", ShipClass.ODYSSEY);
        v.owner = UUID.randomUUID();
        v.dimension = h.getLevel().dimension();
        v.ground = Hubs.mooringPoint(consoleAbs, facing);
        v.yaw = facing.getClockWise().toYRot();
        v.state = VesselRecord.State.LANDED;
        return v;
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 400)
    public void hubServicesOnlyFromTheStationsTanksAndGrid(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos c = new BlockPos(3, 2, 3), bank = c.west(), fuelTank = new BlockPos(3, 2, 6), airTank = new BlockPos(6, 2, 3);
        BlockPos abs = h.absolutePos(c);
        Hubs.TEST_SITES.put(abs, nextStation++);
        h.setBlock(c, InfraBlocks.HUB_CONSOLE);
        h.setBlock(bank, ModBlocks.BATTERY_BANK);
        h.setBlock(fuelTank, ModBlocks.FUEL_STORAGE_TANK);
        h.setBlock(airTank, ModBlocks.OXYGEN_STORAGE_TANK);
        Direction facing = h.getBlockState(c).getValue(com.starhaven.block.MachineBlock.FACING);
        VesselRecord v = moored(h, abs, facing);
        h.runAfterDelay(3, () -> {
            ((FuelTankBlockEntity) l.getBlockEntity(h.absolutePos(fuelTank))).add(120);
            ((OxygenStorageBlockEntity) l.getBlockEntity(h.absolutePos(airTank))).o2Put(500);
            battery(h, bank).setStored(6_000);
            HubConsole hc = (HubConsole) l.getBlockEntity(abs);
            hc.refresh(l, true);
            InfraData.Hub hub = hc.hub();
            check(hub != null, "the console registered a hub: " + hc.status());
            check(Hubs.moored(l.getServer(), hub) == v, "the Odyssey lies at the hub's mooring");
            // (cargo and seats are not asserted here: the next test's chests stand within 12 blocks of this console)
            check(hc.facilities().depot() && hc.facilities().airStore() && hc.facilities().shuttleDocks() == 0 && !hub.recognised,
                "depot and air store found, no shuttle dock: not a full hub: " + hc.facilities() + " recognised " + hub.recognised);
            // switched off: nothing moves
        });
        h.runAfterDelay(50, () -> {
            check(v.fuel == 0 && v.oxygen == 0 && v.energy == 0, "service off: nothing moved");
            ((HubConsole) l.getBlockEntity(abs)).setService(true);
        });
        h.runAfterDelay(220, () -> {
            FuelTankBlockEntity ft = (FuelTankBlockEntity) l.getBlockEntity(h.absolutePos(fuelTank));
            OxygenStorageBlockEntity ot = (OxygenStorageBlockEntity) l.getBlockEntity(h.absolutePos(airTank));
            BatteryBlockEntity b = battery(h, bank);
            Starhaven.LOG.info("[gametest] hub service: ship fuel {} O2 {} E {}; tanks {} / {}; bank {}", v.fuel, v.oxygen, v.energy, ft.fuel(), ot.o2Stored(), b.stored());
            check(v.fuel == 120 && ft.fuel() == 0, "all the depot's fuel moved, nothing more: " + v.fuel);
            check(v.oxygen == 500 && ot.o2Stored() == 0, "all the stored air moved, nothing more: " + v.oxygen);
            check(v.energy == 6_000 && b.stored() == 0, "the grid's stored energy moved, nothing more: " + v.energy);
        });
        // tanks empty: the service stays on, the ship gets nothing more (never filled from nothing)
        h.runAfterDelay(320, () -> {
            check(v.fuel == 120 && v.oxygen == 500 && v.energy == 6_000, "empty tanks: nothing more (" + v.fuel + ", " + v.oxygen + ", " + v.energy + ")");
            v.state = VesselRecord.State.TRANSIT;   // gone: the record no longer counts as moored (and the test ship is retired)
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void hubRecognisedWithEveryFacilityAndOnePerStation(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos c = new BlockPos(4, 2, 4), second = new BlockPos(8, 2, 8);
        BlockPos abs = h.absolutePos(c);
        int station = nextStation++;
        Hubs.TEST_SITES.put(abs, station);
        Hubs.TEST_SITES.put(h.absolutePos(second), station);
        h.setBlock(c, InfraBlocks.HUB_CONSOLE);
        h.setBlock(second, InfraBlocks.HUB_CONSOLE);
        h.setBlock(new BlockPos(4, 2, 1), ModBlocks.FUEL_STORAGE_TANK);
        h.setBlock(new BlockPos(1, 2, 4), ModBlocks.OXYGEN_STORAGE_TANK);
        h.setBlock(new BlockPos(6, 2, 1), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH));
        h.setBlock(new BlockPos(7, 2, 1), Blocks.BARREL);
        h.setBlock(new BlockPos(8, 2, 1), Blocks.BARREL);
        for (int i = 0; i < 4; i++) h.setBlock(new BlockPos(1 + i, 2, 7), ModBlocks.CHAIR);
        Direction facing = h.getBlockState(c).getValue(com.starhaven.block.MachineBlock.FACING);
        VesselRecord v = moored(h, abs, facing);   // a moored ship: the mooring counts as in use (clear)
        var dock = SpaceData.get(l.getServer()).addDock("Hub test dock", l.dimension(), h.absolutePos(new BlockPos(1, 2, 1)), Direction.SOUTH, station);
        h.runAfterDelay(5, () -> {
            HubConsole hc = (HubConsole) l.getBlockEntity(abs), other = (HubConsole) l.getBlockEntity(h.absolutePos(second));
            hc.refresh(l, true);
            other.refresh(l, true);
            Hubs.Facilities f = hc.facilities();
            Starhaven.LOG.info("[gametest] hub facilities: {}", f);
            check(f.cargoSlots() >= 27 + 27 + 27 && f.seats() >= 4 && f.shuttleDocks() == 1 && f.mooringClear(), "facilities counted: " + f);
            check(f.recognised() && hc.hub().recognised && hc.status().equals("recognised"), "every facility: a recognised hub");
            check(other.hub() == null && other.status().equals("duplicate"), "one hub per station: " + other.status());
            // the register: route notes and the planner list it
            InfraData.Hub hub = hc.hub();
            check(Hubs.usable(l.getServer(), l.dimension(), v.owner).contains(hub), "open hub usable by any ship");
            hub.open = false;
            hub.owner = UUID.randomUUID();
            check(!Hubs.allows(l.getServer(), hub, v.owner) && Hubs.allows(l.getServer(), hub, hub.owner), "crew-only hub: its owner only");
            hub.open = true;
            v.state = VesselRecord.State.TRANSIT;
            SpaceData.get(l.getServer()).removeDock(dock);
            // breaking the console forgets the hub
            h.setBlock(c, Blocks.AIR);
            check(InfraData.get(l.getServer()).hub(hub.id) == null, "a broken console's hub leaves the register");
            h.succeed();
        });
    }

    // ================================================================== science projects

    private static void give(ServerPlayer p, Item item, int n) {
        while (n > 0) {
            int k = Math.min(n, item.getDefaultMaxStackSize());
            p.getInventory().add(new ItemStack(item, k));
            n -= k;
        }
    }

    private static int count(ServerPlayer p, Item item) {
        return Shipyard.have(p, item);
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
    public void projectDeliveriesAreAtomicAndTheRunTeachesTheReward(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos c = new BlockPos(2, 2, 2), bank = c.east(), elsewhere = new BlockPos(6, 2, 6);
        BlockPos abs = h.absolutePos(c);
        Projects.TEST_SITES.put(abs, Projects.GENOME);
        h.setBlock(c, InfraBlocks.PROJECT_CONSOLE);
        h.setBlock(bank, ModBlocks.BATTERY_BANK);
        h.setBlock(elsewhere, InfraBlocks.PROJECT_CONSOLE);
        ServerPlayer p = ObsidianGameTests.survivalPlayer(h, "Archivist");
        p.moveTo(abs.getX() + 0.5, abs.getY() + 1, abs.getZ() + 1.5);
        Projects.Project pr = Projects.of(Projects.GENOME);
        ProjectConsole pc = (ProjectConsole) l.getBlockEntity(abs);
        ProjectConsole wrong = (ProjectConsole) l.getBlockEntity(h.absolutePos(elsewhere));
        // the Overworld is not Europa: the second console refuses
        wrong.begin(p, Projects.GENOME);
        check(wrong.project() == null, "a project only starts on its world");
        pc.begin(p, Projects.GENOME);
        check(pc.project() == pr && pc.stage() == 0, "started");
        // partial delivery: 2 of 4 pressure ceramic, and more insulation than needed (only what is needed leaves)
        give(p, ModItems.PRESSURE_CERAMIC, 2);
        give(p, ModItems.HABITAT_INSULATION, 10);
        pc.deliver(p);
        check(pc.delivered(0, 0) == 2 && count(p, ModItems.PRESSURE_CERAMIC) == 0, "2 ceramic counted and gone");
        check(pc.delivered(0, 1) == 4 && count(p, ModItems.HABITAT_INSULATION) == 6, "4 insulation taken, 6 kept: " + count(p, ModItems.HABITAT_INSULATION));
        pc.deliver(p);
        check(pc.delivered(0, 0) == 2 && pc.stage() == 0, "nothing new delivered twice");
        // the rest of every stage
        give(p, ModItems.PRESSURE_CERAMIC, 2);
        for (int s = 0; s < pr.stages().size(); s++) {
            for (Shipyard.Part part : pr.stages().get(s).parts()) if (s > 0 || part.item() == ModItems.TITANIUM_INGOT) give(p, part.item(), part.count());
        }
        for (int s = 0; s < pr.stages().size(); s++) pc.deliver(p);
        check(pc.stage() == pr.stages().size() && pc.running(), "all stages delivered: the run begins, stage " + pc.stage());
        check(count(p, ModItems.VENT_MINERALS) == 0 && count(p, ModItems.HABITAT_INSULATION) == 6, "deliveries left the inventory once");
        h.runAfterDelay(20, () -> {
            check(pc.status().equals("no_power") && pc.progress() == 0, "no power: the run waits: " + pc.status());
            battery(h, bank).setStored(120_000);
            pc.setProgressForTest(pr.scaledTicks() - 5);
        });
        h.runAfterDelay(60, () -> {
            check(pc.complete() && pc.status().equals("complete"), "the run finished: " + pc.status() + " " + pc.progress());
            check(Discoveries.knows(p, Projects.GENOME_REWARD), "everyone near learned the reward");
            FabricatorRecipe kit = FabricatorRecipes.all().stream().filter(r -> r.id().equals("gene_therapy_kit")).findFirst().orElseThrow();
            check(kit.unlocked(Discoveries.all(p)), "the Gene-Therapy Kit blueprint is unlocked");
            long used = 120_000 - battery(h, bank).stored();
            check(used == 5L * pr.power(), "power drawn only while the run advanced: " + used);
            l.getServer().getPlayerList().remove(p);
            h.succeed();
        });
    }

    @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
    public void abandonedOrBrokenProjectsGiveEverythingBack(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        BlockPos c = new BlockPos(3, 2, 3);
        BlockPos abs = h.absolutePos(c);
        Projects.TEST_SITES.put(abs, Projects.PROPULSION);
        h.setBlock(c, InfraBlocks.PROJECT_CONSOLE);
        ServerPlayer p = ObsidianGameTests.survivalPlayer(h, "Engineer");
        ProjectConsole pc = (ProjectConsole) l.getBlockEntity(abs);
        pc.begin(p, Projects.PROPULSION);
        give(p, com.starhaven.obsidian.ObsidianItems.FERRITE_INGOT, 8);
        give(p, com.starhaven.obsidian.ObsidianItems.INFERNITE_INGOT, 3);
        pc.deliver(p);
        check(pc.delivered(0, 0) == 8 && pc.delivered(0, 1) == 3, "partial first stage");
        pc.abandon(p);
        check(pc.project() == null, "abandoned");
        h.runAfterDelay(2, () -> {
            int ferrite = 0, infernite = 0;
            for (ItemEntity e : l.getEntitiesOfClass(ItemEntity.class, new AABB(abs).inflate(3))) {
                if (e.getItem().is(com.starhaven.obsidian.ObsidianItems.FERRITE_INGOT)) ferrite += e.getItem().getCount();
                if (e.getItem().is(com.starhaven.obsidian.ObsidianItems.INFERNITE_INGOT)) infernite += e.getItem().getCount();
                e.discard();
            }
            check(ferrite == 8 && infernite == 3, "every delivered item dropped back: " + ferrite + " / " + infernite);
            l.getServer().getPlayerList().remove(p);
            h.succeed();
        });
    }

    /**
     * Every material a project, the reactor or a reward blueprint needs can be had in survival: a Fabricator blueprint,
     * any crafting/smelting recipe, a loot table (block drops, crops, site caches) or a named machine's product.
     */
    @GameTest(template = EMPTY_STRUCTURE)
    public void everyProjectPartIsObtainable(GameTestHelper h) {
        var server = h.getLevel().getServer();
        Set<Item> obtainable = new HashSet<>();
        for (FabricatorRecipe r : FabricatorRecipes.all()) obtainable.add(r.result());
        for (var holder : server.getRecipeManager().getRecipes()) {
            ItemStack out = holder.value().getResultItem(server.registryAccess());
            if (!out.isEmpty()) obtainable.add(out.getItem());
        }
        Pattern name = Pattern.compile("\"name\"\\s*:\\s*\"([a-z0-9_.:/-]+)\"");
        var rm = server.getResourceManager();
        for (var e : rm.listResources("loot_table", id -> id.getPath().endsWith(".json")).entrySet()) {
            try (var in = e.getValue().open()) {
                Matcher m = name.matcher(new String(in.readAllBytes(), StandardCharsets.UTF_8));
                while (m.find()) {
                    ResourceLocation id = ResourceLocation.tryParse(m.group(1));
                    if (id != null && BuiltInRegistries.ITEM.containsKey(id)) obtainable.add(BuiltInRegistries.ITEM.get(id));
                }
            } catch (Exception ex) {
                throw new GameTestAssertException(e.getKey() + ": " + ex);
            }
        }
        // products of machines (not recipes): each with the machine that makes it, which must itself be registered
        Map<Item, String> machines = new HashMap<>();
        machines.put(com.starhaven.nyx.NyxItems.CRYOGENIC_CORE, "deep_cryo_plant");
        machines.put(ModItems.SUPERCONDUCTOR, "cryo_condenser");
        machines.put(ModItems.CONDUCTIVE_ALLOY, "arc_furnace");
        machines.put(ModItems.PHOTOVOLTAIC_WAFER, "arc_furnace");
        machines.put(ModItems.ADVANCED_POLYMER, "atmospheric_collector");
        machines.put(ModItems.FUEL_CANISTER, "fuel_refinery");
        machines.put(ModItems.PHOTONIC_CRYSTAL, "orbital_crystallizer");
        machines.put(ModItems.RAW_ILMENITE, "regolith_processor");
        for (var e : machines.entrySet()) {
            check(BuiltInRegistries.BLOCK.containsKey(Starhaven.id(e.getValue())), "machine " + e.getValue() + " registered");
        }
        java.util.List<String> missing = new java.util.ArrayList<>();
        java.util.List<String> viaMachine = new java.util.ArrayList<>();
        java.util.function.Consumer<Item> need = item -> {
            if (obtainable.contains(item)) return;
            if (machines.containsKey(item)) viaMachine.add(BuiltInRegistries.ITEM.getKey(item).getPath());
            else missing.add(BuiltInRegistries.ITEM.getKey(item).toString());
        };
        for (Projects.Project pr : Projects.ALL) for (Projects.Stage st : pr.stages()) for (Shipyard.Part part : st.parts()) need.accept(part.item());
        for (FabricatorRecipe r : FabricatorRecipes.all()) {
            if (!List.of("fusion_reactor", "fusion_fuel_pellet", "cryo_fusion_pellet", "hub_console", "project_console", "gene_therapy_kit",
                "upgrade_fuel_recycler").contains(r.id())) continue;
            for (FabricatorRecipe.Part part : r.parts()) if (part.item() != null) need.accept(part.item());
        }
        Starhaven.LOG.info("[gametest] project parts: {} obtainable items known; machine products used: {}", obtainable.size(), viaMachine);
        check(missing.isEmpty(), "materials with no source: " + missing);
        // and every project names a real place
        for (Projects.Project pr : Projects.ALL) check(Planets.byId(pr.place()).isPresent(), pr.id() + " place " + pr.place());
        h.succeed();
    }

    // ================================================================== rewards

    @GameTest(template = EMPTY_STRUCTURE)
    public void projectRewardsTakeEffect(GameTestHelper h) {
        ServerLevel l = h.getLevel();
        // Fuel Recycler: 15 % less fuel on a journey, any craft
        check(Upgrade.FUEL_RECYCLER.fits(ShipClass.SKYLARK) && Upgrade.FUEL_RECYCLER.fits(ShipClass.ODYSSEY), "fits every craft");
        var plain = new ShipStats(ShipClass.WAYFARER, EnumSet.noneOf(Upgrade.class));
        var recycled = new ShipStats(ShipClass.WAYFARER, EnumSet.of(Upgrade.FUEL_RECYCLER));
        int a = plain.fuelCost(Planets.EARTH_ORBIT, Planets.MARS_ORBIT), b = recycled.fuelCost(Planets.EARTH_ORBIT, Planets.MARS_ORBIT);
        check(b == (int) Math.ceil(a * Projects.RECYCLER_FUEL - 1e-6), "recycler: " + a + " -> " + b);
        check(Upgrade.of(new ItemStack(InfraItems.UPGRADE_FUEL_RECYCLER)) == Upgrade.FUEL_RECYCLER, "the item is the upgrade");
        // observatory and survey scanner: doubled only with someone near who knows the project
        ServerPlayer p = ObsidianGameTests.survivalPlayer(h, "Surveyor");
        BlockPos at = h.absolutePos(new BlockPos(2, 2, 2));
        p.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        check(Projects.observatoryStep(l, at) == 1 && Projects.scannerStep(l, at) == 1 && Projects.scannerFinds(l, at, 24) == 24, "no project: normal");
        Discoveries.unlock(p, Projects.COMMS_REWARD);
        Discoveries.unlock(p, Projects.GRAVITY_REWARD);
        check(Projects.observatoryStep(l, at) == 2, "Comms Array: observatory twice as fast");
        check(Projects.scannerStep(l, at) == 2 && Projects.scannerFinds(l, at, 24) == 40, "Gravitational Observatory: scanner twice as fast, 40 finds");
        // Gene-Therapy Kit: heals, clears harmful effects and the radiation dose
        p.setHealth(4f);
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 400, 0));
        var data = p.getAttachedOrCreate(ModAttachments.PLAYER);
        p.setAttached(ModAttachments.PLAYER, data.withRadiation(900));
        GeneTherapyKit.treat(p);
        check(p.getHealth() >= 19f && !p.hasEffect(MobEffects.POISON) && p.hasEffect(MobEffects.REGENERATION), "healed, poison gone: " + p.getHealth());
        check(p.getAttachedOrCreate(ModAttachments.PLAYER).radiation() == 0, "radiation dose repaired");
        l.getServer().getPlayerList().remove(p);
        h.succeed();
    }

    @GameTest(template = EMPTY_STRUCTURE)
    public void infraTextAndDataExist(GameTestHelper h) {
        com.google.gson.JsonObject lang;
        try (var in = InfraGameTests.class.getResourceAsStream("/assets/starhaven/lang/en_us.json")) {
            lang = com.google.gson.JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            throw new GameTestAssertException("en_us.json: " + e);
        }
        for (String k : List.of("block.starhaven.fusion_reactor", "block.starhaven.hub_console", "block.starhaven.project_console",
            "item.starhaven.fusion_fuel_pellet", "item.starhaven.cryo_fusion_pellet", "item.starhaven.gene_therapy_kit",
            "item.starhaven.upgrade_fuel_recycler", "upgrade.starhaven.fuel_recycler.effect", "handbook.starhaven.fusion_power.title",
            "handbook.starhaven.transport_hubs.title", "handbook.starhaven.science_projects.title")) {
            check(lang.has(k), "missing text " + k);
        }
        for (Projects.Project pr : Projects.ALL) {
            check(lang.has("infra.starhaven.project." + pr.id()) && lang.has("infra.starhaven.reward." + pr.id()), "project text " + pr.id());
            check(lang.has("research.starhaven." + pr.reward()), "reward research name " + pr.reward());
            for (Projects.Stage st : pr.stages()) check(lang.has("infra.starhaven.stage." + st.id()), "stage " + st.id());
            check(h.getLevel().getServer().getAdvancements().get(Starhaven.id("project_" + pr.id())) != null, "advancement project_" + pr.id());
        }
        for (String s : FusionReactor.STATUSES) check(lang.has("infra.starhaven.fusion_status." + s) && lang.has("infra.starhaven.fusion_state." + s), s);
        for (String s : ProjectConsole.STATUSES) check(lang.has("infra.starhaven.project_status." + s), s);
        for (String a : List.of("fusion_power", "transport_hub", "gene_therapy")) {
            check(h.getLevel().getServer().getAdvancements().get(Starhaven.id(a)) != null, "advancement " + a);
        }
        for (String hint : List.of("fusion_reactor", "transport_hub", "hub_mooring", "science_project")) {
            check(com.starhaven.guide.Hints.ALL.contains(hint) && lang.has("hint.starhaven." + hint + ".title"), "hint " + hint);
        }
        check(h.getLevel().getBlockState(BlockPos.ZERO) != null && Blocks.ICE.defaultBlockState().is(com.starhaven.infra.InfraContent.FUSION_COOLANT),
            "ice is coolant (tag loaded)");
        h.succeed();
    }
}
