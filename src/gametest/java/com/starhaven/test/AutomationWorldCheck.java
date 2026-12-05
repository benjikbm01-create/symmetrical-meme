package com.starhaven.test;

import com.mojang.authlib.GameProfile;
import com.starhaven.Starhaven;
import com.starhaven.automation.AutomationBlocks;
import com.starhaven.automation.CropHarvesterBlockEntity;
import com.starhaven.automation.ExcavatorBlockEntity;
import com.starhaven.automation.InductionFurnaceBlockEntity;
import com.starhaven.automation.PlacedBlocks;
import com.starhaven.automation.SortingHubBlockEntity;
import com.starhaven.automation.StorageVaultBlockEntity;
import com.starhaven.automation.TransferNodeBlock;
import com.starhaven.automation.TransferNodeBlockEntity;
import com.starhaven.block.MachineBlock;
import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.registry.ModBlocks;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Stage 7G real-world check on a dedicated server ({@code ./gradlew runAutomationCheck}, fresh world in
 * build/automationcheck, port 25761). In the Overworld, on real terrain, it builds and runs together:
 * <ul>
 *   <li>a farm: a 9 × 9 field of farmland round a water source, planted with ripe and young wheat and carrots, and a
 *       Crop Harvester with a chest on top;</li>
 *   <li>a quarry: a 9 × 9 Excavator digging the real ground (a block placed by a real {@code BlockItem} placement
 *       inside its area must survive), pushing into a Storage Vault on top of it;</li>
 *   <li>a sorting line: a Transfer Node from the vault into a Sorting Hub (cobblestone-like stone / ores / the rest
 *       into three chests);</li>
 *   <li>an auto-smelter: a Transfer Node from the ore chest into an Induction Furnace, a hopper under it into a chest.</li>
 * </ul>
 * Everything is powered by Battery Banks (no generators), so the energy used is exactly what left the banks. It runs
 * for {@value #RUN_MINUTES} minutes and reports items per minute and power, then moves the only player away and
 * releases the chunks: while they are unloaded nothing may change, and after they load again every counter must
 * continue from where it stopped (no catching up). Writes automation-report.txt and stops (exit code 0 only if every
 * check passed).
 */
public final class AutomationWorldCheck implements ModInitializer {

    static final int RUN_MINUTES = Integer.getInteger("starhaven.automationcheck.minutes", 5);
    private static final int UNLOADED_TICKS = 2400;
    private static final int SUPPLY = 64;

    private final List<String> report = new ArrayList<>();
    private boolean ok = true;
    private MinecraftServer server;
    private ServerLevel level;
    private ServerPlayer player;
    private int phase = -1;
    private long phaseStart, t0;
    private BlockPos farm, harvester, harvestChest, excavator, vault, node1, hub, chestStone, chestOres, chestRest, node2, furnace, ingotChest,
        placedInPit;
    private final List<BlockPos> banks = new ArrayList<>();
    private final List<ChunkPos> chunks = new ArrayList<>();
    private long energy0, energyAtStop;
    private final Map<String, Long> lastSeen = new TreeMap<>(), atRunEnd = new TreeMap<>();
    private long lastSeenTick;
    private boolean sawUnloaded;
    private net.minecraft.world.level.chunk.LevelChunk pitChunk;

    @Override
    public void onInitialize() {
        if (!Boolean.getBoolean("starhaven.automationcheck")) return;
        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            server = s;
            t0 = System.currentTimeMillis();
            try {
                level = s.overworld();
                CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "automation-tester"), false);
                player = new ServerPlayer(s, level, cookie.gameProfile(), ClientInformation.createDefault());
                Connection connection = new Connection(PacketFlow.SERVERBOUND);
                new EmbeddedChannel(connection);
                s.getPlayerList().placeNewPlayer(connection, player, cookie);
                player.setGameMode(GameType.CREATIVE);
                build();
                phase = 0;
                phaseStart = level.getGameTime();
            } catch (Throwable t) {
                Starhaven.LOG.error("[automation-check] setup crashed", t);
                check(false, "setup without an exception: " + t);
                finish();
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (player == null || phase < 0 || phase == 99) return;
            player.serverLevel().getChunkSource().move(player);    // a fake player's chunk ticket follows it only when told
            player.getAbilities().flying = true;
            player.setDeltaMovement(0, 0, 0);
            try {
                step();
            } catch (Throwable t) {
                Starhaven.LOG.error("[automation-check] crashed in phase " + phase, t);
                check(false, "phase " + phase + " without an exception: " + t);
                finish();
            }
        });
    }

    private void check(boolean c, String what) {
        report.add((c ? "PASS " : "FAIL ") + what);
        if (!c) ok = false;
    }

    // ------------------------------------------------------------------ the site

    private BlockPos ground(int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        return new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
    }

    private BatteryBlockEntity bank(BlockPos p) {
        level.setBlockAndUpdate(p, ModBlocks.BATTERY_BANK.defaultBlockState());
        BatteryBlockEntity b = (BatteryBlockEntity) be(p);
        b.setStored(b.capacity());
        banks.add(p.immutable());
        return b;
    }

    private void set(BlockPos p, BlockState s) {
        level.setBlockAndUpdate(p, s);
    }

    private BlockState facing(net.minecraft.world.level.block.Block b, Direction d) {
        return b.defaultBlockState().setValue(MachineBlock.FACING, d);
    }

    private BlockState node(Direction d) {
        return AutomationBlocks.TRANSFER_NODE.defaultBlockState().setValue(TransferNodeBlock.FACING, d);
    }

    private void build() {
        int cx = Integer.getInteger("starhaven.automationcheck.x", 3200), cz = Integer.getInteger("starhaven.automationcheck.z", 3200);
        for (int dx = -2; dx <= 3; dx++) for (int dz = -2; dz <= 2; dz++) {
            ChunkPos cp = new ChunkPos((cx >> 4) + dx, (cz >> 4) + dz);
            level.setChunkForced(cp.x, cp.z, true);
            chunks.add(cp);
        }
        player.teleportTo(level, cx + 8, ground(cx, cz).getY() + 12, cz - 6, 0, 30);
        // ---- the quarry: an Excavator on the ground, its 9 x 9 pit to the south, a Storage Vault on top
        BlockPos g = ground(cx, cz);
        excavator = g;
        set(excavator, facing(AutomationBlocks.EXCAVATOR, Direction.NORTH));
        ExcavatorBlockEntity ex = (ExcavatorBlockEntity) be(excavator);
        ex.setSizeIndex(3);
        vault = excavator.above();
        set(vault, facing(AutomationBlocks.STORAGE_VAULT, Direction.NORTH));
        for (int i = 1; i <= 4; i++) bank(excavator.west(i));
        // a block placed by a real placement (the BlockItem mixin records it) inside the pit, a few layers down
        int[] a = ExcavatorBlockEntity.area(excavator, level.getBlockState(excavator), 9);
        BlockPos inPit = new BlockPos(a[0] + 4, excavator.getY() - 5, a[1] + 4);
        set(inPit, Blocks.AIR.defaultBlockState());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE));
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(inPit.below()), Direction.UP, inPit.below(), false);
        player.getItemInHand(InteractionHand.MAIN_HAND).useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        placedInPit = inPit;
        check(level.getBlockState(inPit).is(Blocks.STONE) && PlacedBlocks.isPlaced(level, inPit),
            "a block placed by hand inside the pit is recorded as placed (" + inPit.toShortString() + ")");
        // ---- the sorting line: vault -> node -> hub -> stone / ores / the rest
        node1 = vault.east();
        set(node1, node(Direction.EAST));
        hub = node1.east();
        set(hub, AutomationBlocks.SORTING_HUB.defaultBlockState());
        chestStone = hub.north();
        chestOres = hub.south();
        chestRest = hub.above();
        set(chestStone, Blocks.BARREL.defaultBlockState());
        set(chestOres, Blocks.BARREL.defaultBlockState());
        set(chestRest, Blocks.BARREL.defaultBlockState());
        SortingHubBlockEntity h = (SortingHubBlockEntity) be(hub);
        h.setMode(Direction.NORTH, SortingHubBlockEntity.FILTER);
        h.setFilter(Direction.NORTH, new ItemStack(Items.COBBLESTONE), new ItemStack(Items.COBBLED_DEEPSLATE), new ItemStack(Items.DIRT),
            new ItemStack(Items.GRAVEL));
        h.setMode(Direction.SOUTH, SortingHubBlockEntity.FILTER);
        h.setFilter(Direction.SOUTH, new ItemStack(Items.RAW_IRON), new ItemStack(Items.RAW_COPPER), new ItemStack(Items.COAL),
            new ItemStack(Items.RAW_GOLD));
        h.setMode(Direction.UP, SortingHubBlockEntity.REST);
        // ---- the auto-smelter: ore barrel -> node -> Induction Furnace -> hopper -> chest
        node2 = chestOres.east();
        set(node2, node(Direction.EAST));
        furnace = node2.east();
        set(furnace, facing(AutomationBlocks.INDUCTION_FURNACE, Direction.SOUTH));
        set(furnace.below(), Blocks.HOPPER.defaultBlockState());
        ingotChest = furnace.below(2);
        set(ingotChest, Blocks.CHEST.defaultBlockState());
        bank(furnace.east());
        bank(furnace.east().above());
        bank(furnace.east().below());
        // the first ground of a pit rarely holds ore: the ore barrel starts with a player's stock of raw iron
        ((Container) be(chestOres)).setItem(26, new ItemStack(Items.RAW_IRON, SUPPLY));
        // ---- the farm: 9 x 9 farmland round a water source, 30 blocks east, the harvester at its north edge
        BlockPos fg = ground(cx + 30, cz);
        int fy = fg.getY();
        farm = new BlockPos(cx + 30, fy, cz + 6);
        for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) {
            for (int y = fy; y <= fy + 4; y++) set(farm.offset(dx, y - fy, dz), Blocks.AIR.defaultBlockState());
            set(farm.offset(dx, -1, dz), Blocks.DIRT.defaultBlockState());
        }
        int planted = 0;
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
            BlockPos soil = farm.offset(dx, -1, dz);
            if (dx == 0 && dz == 0) {
                set(soil, Blocks.WATER.defaultBlockState());
                continue;
            }
            set(soil, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
            CropBlock crop = (CropBlock) ((dx + dz) % 3 == 0 ? Blocks.CARROTS : Blocks.WHEAT);
            int age = (dx * 7 + dz * 3 & 3) == 0 ? 2 : crop.getMaxAge();   // a quarter young, the rest ripe
            set(farm.offset(dx, 0, dz), crop.getStateForAge(age));
            planted++;
        }
        harvester = farm.north(5);
        set(harvester, facing(AutomationBlocks.CROP_HARVESTER, Direction.NORTH));   // the field lies south of it
        harvestChest = harvester.above();
        set(harvestChest, Blocks.CHEST.defaultBlockState());
        bank(harvester.west());
        report.add(String.format("site: quarry at %s (ground y %d), farm at %s (%d plants), %d Battery Banks, chunks forced: %d",
            excavator.toShortString(), g.getY(), farm.toShortString(), planted, banks.size(), chunks.size()));
        ex.setOn(true);
        energy0 = energy();
    }

    /**
     * The block entity at {@code p} if its chunk is loaded, without loading it or adding a ticket ({@code getBlockEntity}
     * asks the chunk source for the chunk, and doing that every tick would keep the site loaded for ever).
     */
    private net.minecraft.world.level.block.entity.BlockEntity be(BlockPos p) {
        var chunk = level.getChunkSource().getChunkNow(p.getX() >> 4, p.getZ() >> 4);
        return chunk == null ? null : chunk.getBlockEntity(p);
    }

    private long energy() {
        long e = 0;
        for (BlockPos p : banks) if (be(p) instanceof BatteryBlockEntity b) e += b.stored();
        return e;
    }

    private static int count(Container c, java.util.function.Predicate<Item> which) {
        int n = 0;
        for (int i = 0; i < c.getContainerSize(); i++) if (which.test(c.getItem(i).getItem())) n += c.getItem(i).getCount();
        return n;
    }

    private static int total(Container c) {
        return count(c, i -> true);
    }

    private Map<String, Long> counters() {
        Map<String, Long> m = new TreeMap<>();
        if (be(harvester) instanceof CropHarvesterBlockEntity h) m.put("harvested", (long) h.harvested());
        if (be(excavator) instanceof ExcavatorBlockEntity e) {
            m.put("mined", (long) e.mined());
            m.put("excavator_E", e.energyUsed());
        }
        if (be(furnace) instanceof InductionFurnaceBlockEntity f) m.put("smelted", (long) f.smelted());
        if (be(hub) instanceof SortingHubBlockEntity s) m.put("sorted", s.sorted());
        if (be(node1) instanceof TransferNodeBlockEntity n) m.put("node1_moved", n.moved());
        if (be(node2) instanceof TransferNodeBlockEntity n) m.put("node2_moved", n.moved());
        return m;
    }

    private boolean siteLoaded() {
        return be(excavator) != null && be(harvester) != null && be(furnace) != null;
    }

    // ------------------------------------------------------------------ the run

    private void step() {
        long now = level.getGameTime();
        long in = now - phaseStart;
        switch (phase) {
            case 0 -> {      // run for RUN_MINUTES, recording counters every minute
                if (in % 1200 == 0 && in > 0) {
                    Map<String, Long> c = counters();
                    report.add(String.format("minute %d: %s, energy used %,d E", in / 1200, c, energy0 - energy()));
                }
                if (in >= RUN_MINUTES * 1200L) {
                    results();
                    // release: the chunks are no longer forced and the only player leaves for far away
                    atRunEnd.putAll(counters());
                    for (ChunkPos cp : chunks) level.setChunkForced(cp.x, cp.z, false);
                    player.teleportTo(level, excavator.getX() + 20_000, 200, excavator.getZ() + 20_000, 0, 0);
                    phase = 1;
                    phaseStart = now;
                }
            }
            case 1 -> {      // wait for the site to unload, remembering the last state it had while ticking
                if (siteLoaded()) {
                    lastSeen.clear();
                    lastSeen.putAll(counters());
                    energyAtStop = energy();
                    pitChunk = level.getChunkSource().getChunkNow(placedInPit.getX() >> 4, placedInPit.getZ() >> 4);
                    lastSeenTick = now;
                    if (in > 6000) {
                        check(false, "the site unloaded within 5 minutes of the player leaving");
                        finish();
                    }
                } else {
                    sawUnloaded = true;
                    report.add(String.format("site unloaded %d ticks after the player left; last state while loaded: %s", now - phaseStart, lastSeen));
                    phase = 2;
                    phaseStart = now;
                }
            }
            case 2 -> {      // stay away for UNLOADED_TICKS, checking it stays unloaded
                if (siteLoaded()) {
                    check(false, "the site stayed unloaded while nobody was there (it loaded again after " + in + " ticks)");
                }
                if (in >= UNLOADED_TICKS) {
                    player.teleportTo(level, excavator.getX() + 8, excavator.getY() + 12, excavator.getZ() - 6, 0, 30);
                    for (ChunkPos cp : chunks) level.setChunkForced(cp.x, cp.z, true);
                    phase = 3;
                    phaseStart = now;
                }
            }
            case 3 -> {      // the first tick it is back: everything exactly as it was left
                if (!siteLoaded()) return;
                // (the chunk may already have ticked once this tick: at most one tick of work is allowed for)
                Map<String, Long> back = counters();
                long worst = 0;
                for (var e : lastSeen.entrySet()) {
                    if (e.getKey().endsWith("_E")) continue;
                    worst = Math.max(worst, Math.abs(back.getOrDefault(e.getKey(), -99L) - e.getValue()));
                }
                report.add("first tick back: " + back + " (before unloading: " + lastSeen + ")");
                check(sawUnloaded && worst <= 1 && back.keySet().equals(lastSeen.keySet()), "after " + UNLOADED_TICKS / 20
                    + " s unloaded every counter continues from where it stopped (largest difference " + worst
                    + ": nothing produced while unloaded, nothing caught up)");
                long de = energyAtStop - energy();
                check(de >= 0 && de <= 400, String.format("no energy used while unloaded (%,d E then, %,d E now: one tick at most)", energyAtStop, energy()));
                var nowChunk = level.getChunkSource().getChunkNow(placedInPit.getX() >> 4, placedInPit.getZ() >> 4);
                report.add("the pit's chunk was " + (nowChunk != pitChunk ? "dropped from memory and read back from disk (a new chunk object)"
                    : "kept in memory (same chunk object)"));
                check(PlacedBlocks.isPlaced(level, placedInPit), "the placement record survived the chunk being unloaded and loaded");
                phase = 4;
                phaseStart = now;
            }
            case 4 -> {      // one more minute: the machines go on at their normal rate (no burst)
                if (in >= 1200) {
                    Map<String, Long> c = counters();
                    long dm = c.getOrDefault("mined", 0L) - lastSeen.getOrDefault("mined", 0L);
                    long runRate = atRunEnd.getOrDefault("mined", 0L) / Math.max(1, RUN_MINUTES);
                    report.add(String.format("minute after reload: %s (mined %d; average while running %d / min)", c, dm, runRate));
                    check(dm <= Math.max(runRate * 2, 130), "no burst after the reload: " + dm + " blocks in the minute after (normal " + runRate + ")");
                    check(level.getBlockState(placedInPit).is(Blocks.STONE), "the placed block in the pit was never dug");
                    finish();
                }
            }
            default -> {}
        }
    }

    private void results() {
        Map<String, Long> c = counters();
        long used = energy0 - energy();
        double min = RUN_MINUTES;
        ExcavatorBlockEntity ex = (ExcavatorBlockEntity) be(excavator);
        StorageVaultBlockEntity v = (StorageVaultBlockEntity) be(vault);
        Container stone = (Container) be(chestStone), ores = (Container) be(chestOres),
            rest = (Container) be(chestRest), ingots = (Container) be(ingotChest),
            harvest = (Container) be(harvestChest);
        CropHarvesterBlockEntity hv = (CropHarvesterBlockEntity) be(harvester);
        InductionFurnaceBlockEntity f = (InductionFurnaceBlockEntity) be(furnace);
        report.add(String.format("RUN %d min: energy used %,d E (%,.0f E/min, %.1f E/t average) from %d Battery Banks, nothing generated",
            RUN_MINUTES, used, used / min, used / (min * 1200), banks.size()));
        report.add(String.format("quarry: %d blocks dug (%.1f / min), layer y %d, %,d E by the Excavator (%.0f E per block); left: %d built/not natural, %d by fluids, %d protected",
            ex.mined(), ex.mined() / min, ex.layer(), ex.energyUsed(), ex.energyUsed() / (double) Math.max(1, ex.mined()), ex.leftBuilt(), ex.leftFluid(), ex.leftProtected()));
        report.add(String.format("sorting: node moved %d items out of the vault, hub sorted %d (%.1f / min): stone %d, ores %d, rest %d; vault still holds %d in %d slots",
            ((TransferNodeBlockEntity) be(node1)).moved(), c.get("sorted"), c.get("sorted") / min, total(stone), total(ores),
            total(rest), total(v), v.used()));
        report.add(String.format("smelter: %d smelted (%.1f / min), %d ingots in its chest, %.1f XP kept", f.smelted(), f.smelted() / min,
            total(ingots), f.experience()));
        report.add(String.format("farm: %d plants picked (%.1f / min); chest: %d wheat, %d seeds, %d carrots; harvester holds %d",
            hv.harvested(), hv.harvested() / min, count(harvest, i -> i == Items.WHEAT), count(harvest, i -> i == Items.WHEAT_SEEDS),
            count(harvest, i -> i == Items.CARROT), total(hv)));
        Map<String, Integer> kinds = new TreeMap<>();
        for (Container box : new Container[]{v, stone, ores, rest, ex}) {
            for (int i = 0; i < box.getContainerSize(); i++) {
                ItemStack s = box.getItem(i);
                if (!s.isEmpty()) kinds.merge(BuiltInRegistries.ITEM.getKey(s.getItem()).getPath(), s.getCount(), Integer::sum);
            }
        }
        report.add("what the quarry gave (vault, barrels, excavator): " + kinds);
        check(ex.mined() > 0 && hv.harvested() > 0 && f.smelted() > 0 && c.get("sorted") > 0, "all four lines produced something");
        check(used > 0 && used >= ex.energyUsed(), "energy came only out of the banks (used " + used + " >= excavator " + ex.energyUsed() + ")");
        check(level.getBlockState(placedInPit).is(Blocks.STONE), "the placed block in the pit is still there after the run");
        // conservation in the sorting line: what the hub has sent is in the barrels (or moved on to the smelter)
        long inBarrels = total(stone) + total(ores) + total(rest) + c.getOrDefault("node2_moved", 0L);
        check(inBarrels == c.get("sorted") + SUPPLY, "every item the hub sorted (plus the " + SUPPLY + " raw iron stocked) is in a barrel or went "
            + "to the smelter: " + inBarrels + " vs " + c.get("sorted") + " + " + SUPPLY);
        long smeltIn = c.getOrDefault("node2_moved", 0L);
        long smeltOut = f.smelted() + f.getItem(0).getCount();
        check(smeltOut == smeltIn, "the smelter got " + smeltIn + " items: " + f.smelted() + " smelted + " + f.getItem(0).getCount() + " waiting");
    }

    private void finish() {
        phase = 99;
        report.add(String.format("total %.1f s", (System.currentTimeMillis() - t0) / 1000.0));
        report.add(ok ? "RESULT: ALL PASSED" : "RESULT: FAILURES");
        try {
            Files.write(Path.of("automation-report.txt"), report);
        } catch (Exception e) {
            Starhaven.LOG.error("[automation-check] could not write the report", e);
        }
        report.forEach(l -> Starhaven.LOG.info("[automation-check] {}", l));
        int code = ok ? 0 : 1;
        Thread watchdog = new Thread(() -> {
            try { Thread.sleep(60_000); } catch (InterruptedException ignored) {}
            Runtime.getRuntime().halt(code);
        }, "automation-check-watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
        server.getPlayerList().remove(player);
        player = null;
        server.halt(false);
    }
}
