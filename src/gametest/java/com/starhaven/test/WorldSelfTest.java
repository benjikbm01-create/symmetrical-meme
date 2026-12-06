package com.starhaven.test;

import com.mojang.authlib.GameProfile;
import com.starhaven.Starhaven;
import com.starhaven.discovery.Discoveries;
import com.starhaven.fabricator.Fabrication;
import com.starhaven.habitat.HabitatBuilder;
import com.starhaven.habitat.HabitatManager;
import com.starhaven.habitat.HabitatModule;
import com.starhaven.habitat.ModuleLayout;
import com.starhaven.habitat.ModuleType;
import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.machine.FuelRefineryBlockEntity;
import com.starhaven.machine.OxygenGeneratorBlockEntity;
import com.starhaven.network.ModNetwork;
import com.starhaven.registry.ModAttachments;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModDataComponents;
import com.starhaven.registry.ModItems;
import com.starhaven.ship.CockpitMenu;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.survival.Breathing;
import com.starhaven.survival.Oxygen;
import com.starhaven.survival.PlayerData;
import com.starhaven.world.Planets;
import io.netty.channel.embedded.EmbeddedChannel;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;

/**
 * The Stage 1 acceptance loop on a real dedicated server, played by a survival-mode player (a server-side player
 * without a client). Phase 1 plays the whole loop; phase 2 restarts the server on the same world and checks that
 * everything survived the save.
 *
 * <p>What the harness does on the player's behalf: it hands over the vanilla materials a player would mine (after
 * demonstrating mining with a real pickaxe), moves the player where they would walk, and presses the same buttons the
 * client screens would press (fabricator recipe, cockpit slots, launch). Everything after that is the mod's real
 * server code: item use, block placement, menus, power grids, machines, flight, landing, breathing, habitats.
 *
 * <p>Run: {@code ./gradlew runSelftest1} then {@code ./gradlew runSelftest2}; reports in {@code build/selftest}.
 */
public final class WorldSelfTest implements ModInitializer {

    private static final UUID PILOT_ID = UUID.fromString("5a7a7e00-0000-4000-8000-00000000c0de");
    static final BlockPos EARTH_BASE = new BlockPos(1000, 200, 1000);
    static final Path EXPECT = Path.of("selftest-expect.properties");

    private record Step(String name, BooleanSupplier until, Runnable action, int timeout) {}

    private final Deque<Step> steps = new ArrayDeque<>();
    private final List<String> report = new ArrayList<>();
    final Set<Long> forcedEarth = new HashSet<>(), forcedMoon = new HashSet<>(), forcedOrbit = new HashSet<>();
    private String phase = "";
    private final Stage2Loop stage2 = new Stage2Loop(this);
    private final Stage3Loop stage3 = new Stage3Loop(this);
    private final Stage4Loop stage4 = new Stage4Loop(this);
    private final Stage5Loop stage5 = new Stage5Loop(this);
    private final Stage6Loop stage6 = new Stage6Loop(this);
    MinecraftServer server;
    int waited, failures;
    boolean loopComplete;

    // Phase-1 state shared between steps.
    ServerPlayer pilot;
    private SkylarkEntity ship;
    private BlockPos fabricator, earthRefinery, pad, moonGround, batteryPos, generatorPos, moonRefinery, earthGenerator, distributorPos, refillPos;
    private HabitatModule room, airlock;
    private int oxygenBefore;

    @Override
    public void onInitialize() {
        phase = System.getProperty("starhaven.selftest", "");
        if (phase.isEmpty()) return;
        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            server = s;
            report.add("Starhaven world self-test " + phase);
            if (phase.equals("phase1")) planPhase1();
            else if (phase.equals("phase2")) planPhase2();
            else if (phase.equals("phase3")) stage2.planPhase3();
            else if (phase.equals("phase5")) stage3.planPhase5();
            else if (phase.equals("phase6")) stage3.planPhase6();
            else if (phase.equals("phase7h")) stage5.planHalcyonOnly();
            else if (phase.equals("phase8")) stage6.planPhase8();      // Stage 6: the Odyssey expedition loop
            else if (phase.equals("phase8b")) stage6.planPhase8b();
            else if (phase.equals("migr6")) new MigrationCheck(this).plan();             // Stage 6J: a copy of a 0.5.x world
            else if (phase.equals("flight")) new FlightLoop(this).plan();              // Stage 7K: pad trips, repositioning
            else if (phase.equals("flightb")) new FlightLoop(this).planAfterRestart();  // ... after a restart mid-crossing
            else if (phase.equals("phase7")) {
                stage4.planPhase7();
                stage5.planHalcyon();   // Stage 5: the road to Halcyon after the solar-system tour
            }
            else stage2.planPhase4();
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(s -> {
            if (phase.equals("phase1") && loopComplete) writeExpectations();
            if (phase.equals("phase3") && loopComplete) stage2.writeExpectations();
            if (phase.equals("phase5") && loopComplete) stage3.writeExpectations();
        });
        ServerTickEvents.END_SERVER_TICK.register(s -> tick());
    }

    // ------------------------------------------------------------------ step machinery

    void run(String name, Runnable action) {
        steps.add(new Step(name, () -> true, action, 0));
    }

    void await(String name, BooleanSupplier until, int timeout, Runnable then) {
        steps.add(new Step(name, until, then, timeout));
    }

    private void tick() {
        if (server == null || steps.isEmpty()) return;
        // The player has no client sending movement packets; keep chunk tracking up to date as those packets would.
        // After a dimension change the client confirms its arrival; until then vanilla keeps the player invulnerable.
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            p.serverLevel().getChunkSource().move(p);
            if (p.isChangingDimension()) p.hasChangedDimension();
        }
        Step step = steps.peek();
        try {
            if (!step.until().getAsBoolean()) {
                if (++waited > step.timeout()) {
                    fail(step.name(), "timed out after " + step.timeout() + " ticks");
                    steps.clear();
                    finish();
                }
                return;
            }
            steps.poll();
            int took = waited;
            waited = 0;
            step.action().run();
            pass(step.name() + (took > 0 ? " (" + took + " ticks)" : ""));
        } catch (Throwable t) {
            if (steps.peek() == step) steps.poll();
            waited = 0;
            fail(step.name(), t.toString());
            Starhaven.LOG.error("[selftest] step failed", t);
            if (step.name().startsWith("!")) steps.clear();
        }
        if (steps.isEmpty()) finish();
    }

    private void pass(String what) {
        report.add("PASS  " + what);
        Starhaven.LOG.info("[selftest] PASS {}", what);
    }

    private void fail(String what, String why) {
        failures++;
        report.add("FAIL  " + what + " -- " + why);
        Starhaven.LOG.error("[selftest] FAIL {} -- {}", what, why);
    }

    void note(String text) {
        report.add("      " + text);
        Starhaven.LOG.info("[selftest] {}", text);
    }

    static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private void finish() {
        report.add(failures == 0 ? "RESULT: ALL PASSED" : "RESULT: " + failures + " FAILURE(S)");
        try {
            Files.write(Path.of("report-" + phase + ".txt"), report);
        } catch (IOException e) {
            Starhaven.LOG.error("Could not write self-test report", e);
        }
        // Leave no forced chunks behind: phase 2 must load everything from disk like a normal session.
        release(level(Level.OVERWORLD), forcedEarth);
        if (server.getLevel(Planets.MOON_KEY) != null) release(server.getLevel(Planets.MOON_KEY), forcedMoon);
        if (server.getLevel(Planets.EARTH_ORBIT_KEY) != null) release(server.getLevel(Planets.EARTH_ORBIT_KEY), forcedOrbit);
        // ... in every dimension (the Stage 3/4 loops force Mars, orbits and destinations too): forced chunks left in a
        // world keep tickets alive through shutdown, and the server could spin in its final unload loop without saving
        for (ServerLevel l : server.getAllLevels()) {
            for (long c : l.getForcedChunks().toLongArray()) l.setChunkForced(ChunkPos.getX(c), ChunkPos.getZ(c), false);
        }
        int code = failures == 0 ? 0 : 3;
        Thread watchdog = new Thread(() -> {
            try { Thread.sleep(15_000); } catch (InterruptedException ignored) {}
            // still here after 15 s: report what the shutdown's unload loop is waiting for (diagnostic only)
            for (ServerLevel l : server.getAllLevels()) {
                try {
                    var cm = l.getChunkSource().chunkMap;
                    var f = net.minecraft.server.level.ChunkMap.class.getDeclaredField("pendingUnloads");
                    f.setAccessible(true);
                    var pending = (it.unimi.dsi.fastutil.longs.Long2ObjectMap<?>) f.get(cm);
                    if (pending.isEmpty()) continue;
                    StringBuilder b = new StringBuilder();
                    for (long k : pending.keySet()) {
                        var h = (net.minecraft.server.level.ChunkHolder) pending.get(k);
                        b.append(new ChunkPos(k)).append(" status=").append(h.getLatestStatus()).append(" level=").append(h.getTicketLevel()).append("; ");
                    }
                    Starhaven.LOG.error("[selftest] shutdown stuck in {}: {} pending unloads: {}", l.dimension().location(), pending.size(), b);
                } catch (Throwable t) {
                    Starhaven.LOG.error("[selftest] shutdown diagnostics failed", t);
                }
            }
            try { Thread.sleep(105_000); } catch (InterruptedException ignored) {}
            Runtime.getRuntime().halt(code);
        }, "selftest-watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
        server.halt(false);
    }

    // ------------------------------------------------------------------ helpers

    ServerLevel level(ResourceKey<Level> key) {
        ServerLevel level = server.getLevel(key);
        check(level != null, "dimension " + key.location() + " missing");
        return level;
    }

    ServerLevel moon() {
        return level(Planets.MOON_KEY);
    }

    ServerPlayer joinPilot(ServerLevel level) {
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(new GameProfile(PILOT_ID, "starhaven-pilot"), false);
        ServerPlayer player = new ServerPlayer(server, level, cookie.gameProfile(), ClientInformation.createDefault());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        server.getPlayerList().placeNewPlayer(connection, player, cookie);
        return player;
    }

    /** Test-harness chunk loading (stands in for the player's view distance while the harness teleports them). */
    static void force(ServerLevel level, BlockPos center, int chunkRadius, Set<Long> into) {
        ChunkPos c = new ChunkPos(center);
        for (int dx = -chunkRadius; dx <= chunkRadius; dx++) {
            for (int dz = -chunkRadius; dz <= chunkRadius; dz++) {
                level.setChunkForced(c.x + dx, c.z + dz, true);
                into.add(ChunkPos.asLong(c.x + dx, c.z + dz));
            }
        }
    }

    static void release(ServerLevel level, Set<Long> chunks) {
        for (long l : chunks) level.setChunkForced(ChunkPos.getX(l), ChunkPos.getZ(l), false);
        chunks.clear();
    }

    void moveTo(ServerPlayer p, ServerLevel level, double x, double y, double z, float yaw) {
        p.teleportTo(level, x, y, z, yaw, 0);
        level.getChunkSource().move(p);
    }

    static void give(ServerPlayer p, Item item, int count) {
        while (count > 0) {
            int n = Math.min(count, item.getDefaultMaxStackSize());
            ItemStack stack = new ItemStack(item, n);
            // a full inventory would drop the gift on the ground and the step would silently go without it: stow a
            // plain vanilla stack (raw materials the harness hands out again when a later step needs them) instead
            if (p.getInventory().getSlotWithRemainingSpace(stack) < 0 && p.getInventory().getFreeSlot() < 0) stow(p, item);
            p.getInventory().placeItemBackInInventory(stack);
            RECENT.remove(item);
            RECENT.addFirst(item);
            while (RECENT.size() > 12) RECENT.removeLast();
            count -= n;
        }
    }

    /** Items handed out most recently (they are about to be used: never stowed). */
    private static final java.util.Deque<Item> RECENT = new java.util.ArrayDeque<>();

    /** Frees one inventory slot by taking out the last plain vanilla stack that is not {@code keep} or recently given. */
    static void stow(ServerPlayer p, Item keep) {
        var inv = p.getInventory();
        for (int i = inv.items.size() - 1; i >= 0; i--) {
            ItemStack s = inv.items.get(i);
            if (i == inv.selected || s.isEmpty() || s.is(keep) || RECENT.contains(s.getItem())) continue;
            if (!net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().equals("minecraft")) continue;
            com.starhaven.Starhaven.LOG.info("[selftest] inventory full: stowed {} x{} to make room", s.getItem(), s.getCount());
            inv.items.set(i, ItemStack.EMPTY);
            return;
        }
        throw new AssertionError("inventory full and nothing plain to stow (giving " + keep + ")");
    }

    static int count(ServerPlayer p, Item item) {
        return p.getInventory().countItem(item);
    }

    static void take(ServerPlayer p, Item item, int n) {
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.items.size() && n > 0; i++) {
            ItemStack s = inv.items.get(i);
            if (s.is(item)) {
                int t = Math.min(n, s.getCount());
                s.shrink(t);
                n -= t;
            }
        }
        check(n == 0, "player lacks " + n + " " + item);
    }

    /** Selects the hotbar slot holding {@code item} (swapping it into the hotbar if needed). */
    static ItemStack hold(ServerPlayer p, Item item) {
        Inventory inv = p.getInventory();
        int slot = -1;
        for (int i = 0; i < inv.items.size(); i++) {
            if (inv.items.get(i).is(item)) { slot = i; break; }
        }
        check(slot >= 0, "player has no " + item);
        if (slot >= 9) {
            ItemStack a = inv.items.get(0);
            inv.items.set(0, inv.items.get(slot));
            inv.items.set(slot, a);
            slot = 0;
        }
        inv.selected = slot;
        return inv.getSelected();
    }

    /** Right-click with the held item on a block face, exactly as the client's use packet would. */
    static InteractionResult useOn(ServerPlayer p, Item item, BlockPos pos, Direction face) {
        ItemStack stack = hold(p, item);
        Vec3 hitAt = Vec3.atCenterOf(pos).add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
        return stack.useOn(new UseOnContext(p, InteractionHand.MAIN_HAND, new BlockHitResult(hitAt, face, pos, false)));
    }

    /** Places a block item on top of {@code ground} (survival placement: consumes the item). */
    static void placeOn(ServerPlayer p, Item item, BlockPos ground, Block expected) {
        int before = count(p, item);
        InteractionResult result = useOn(p, item, ground, Direction.UP);
        check(result.consumesAction(), "placing " + item + " on " + ground + " -> " + result);
        check(p.serverLevel().getBlockState(ground.above()).is(expected), "placed " + expected + " at " + ground.above());
        check(count(p, item) == before - 1, "placing consumed one " + item);
    }

    /** Mines a block with whatever the player holds; collects the drops into the inventory. Returns the drops. */
    static List<ItemStack> mine(ServerPlayer p, BlockPos pos) {
        ServerLevel level = p.serverLevel();
        check(p.gameMode.destroyBlock(pos), "mining " + level.getBlockState(pos) + " at " + pos);
        List<ItemStack> drops = new ArrayList<>();
        for (ItemEntity e : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(1.5))) {
            drops.add(e.getItem().copy());
            p.getInventory().placeItemBackInInventory(e.getItem().copy());
            e.discard();
        }
        return drops;
    }

    /** Aims at a block and holds right-click with the scanner until the scan completes (the scanner's server logic). */
    static void scan(ServerPlayer p, BlockPos target) {
        p.lookAt(EntityAnchorArgument.Anchor.EYES, Vec3.atCenterOf(target));
        ItemStack scanner = hold(p, ModItems.SCANNER);
        scanner.use(p.serverLevel(), p, InteractionHand.MAIN_HAND);
        int duration = scanner.getUseDuration(p);
        for (int used = 0; used <= com.starhaven.item.ScannerItem.SCAN_TICKS; used++) {
            scanner.onUseTick(p.serverLevel(), p, duration - used);
        }
    }

    static PlayerData data(ServerPlayer p) {
        return p.getAttachedOrCreate(ModAttachments.PLAYER);
    }

    void craft(String recipe, int times) {
        for (int i = 0; i < times; i++) Fabrication.craft(pilot, fabricator, recipe);
    }

    /** Puts a stack into a menu slot by clicking with it on the cursor, as a player does. Returns what stays on the cursor. */
    static ItemStack clickInto(ServerPlayer p, int slot, ItemStack stack) {
        p.containerMenu.setCarried(stack);
        p.containerMenu.clicked(slot, 0, ClickType.PICKUP, p);
        ItemStack left = p.containerMenu.getCarried();
        p.containerMenu.setCarried(ItemStack.EMPTY);
        return left;
    }

    static ItemStack takeAll(ServerPlayer p, Item item) {
        int n = count(p, item);
        take(p, item, n);
        return new ItemStack(item, n);
    }

    private static boolean isLunarGround(BlockState s) {
        return s.is(ModBlocks.LUNAR_REGOLITH) || s.is(ModBlocks.LUNAR_BASALT) || s.is(ModBlocks.LUNAR_ROCK)
            || s.is(ModBlocks.ILMENITE_ORE) || s.is(ModBlocks.LUNAR_ICE);
    }

    private static boolean gravityModified(ServerPlayer p) {
        return p.getAttributeValue(Attributes.GRAVITY) < 0.05;
    }

    // ------------------------------------------------------------------ phase 1: the whole loop

    private void planPhase1() {
        run("!environment: Earth, the Moon dimension, a day-lit start", () -> {
            ServerLevel earth = level(Level.OVERWORLD);
            ServerLevel moon = moon();
            check(Planets.of(moon.dimension()).orElseThrow() == Planets.MOON, "Moon is a known planet");
            // Deterministic conditions for the harness: daylight for solar power, clear weather.
            server.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, server);
            server.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, server);
            server.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, server);
            earth.setDayTime(3000);
            earth.setWeatherParameters(1_000_000, 0, false, false);
            note("Moon dimension present: " + moon.dimension().location() + ", gravity " + Planets.MOON.gravity());
        });

        run("!new survival player joins on Earth and is welcomed with a PDA", () -> {
            ServerLevel earth = level(Level.OVERWORLD);
            force(earth, EARTH_BASE, 2, forcedEarth);
            for (int dx = -10; dx <= 10; dx++) for (int dz = -10; dz <= 10; dz++) {
                earth.setBlockAndUpdate(EARTH_BASE.offset(dx, -1, dz), Blocks.SMOOTH_STONE.defaultBlockState());
                for (int dy = 0; dy < 30; dy++) earth.setBlockAndUpdate(EARTH_BASE.offset(dx, dy, dz), Blocks.AIR.defaultBlockState());
            }
            pilot = joinPilot(earth);
            pilot.setGameMode(GameType.SURVIVAL);
            moveTo(pilot, earth, EARTH_BASE.getX() + 0.5, EARTH_BASE.getY(), EARTH_BASE.getZ() + 0.5, 180);
            check(!pilot.isCreative(), "survival mode");
            check(count(pilot, ModItems.PDA) == 1, "welcome PDA in the inventory: " + count(pilot, ModItems.PDA));
            check(data(pilot).hasSeenHint("welcome"), "welcome hint shown");
            check(Breathing.air(pilot) == Breathing.Air.ATMOSPHERE, "Earth air is breathable");
        });

        await("  ... the base chunks are live (entities tick there)", () -> level(Level.OVERWORLD).isPositionEntityTicking(EARTH_BASE), 1200, () -> {});
        run("resources: mining real ore with a pickaxe drops resources", () -> {
            ServerLevel earth = pilot.serverLevel();
            give(pilot, Items.IRON_PICKAXE, 1);
            hold(pilot, Items.IRON_PICKAXE);
            BlockPos iron = EARTH_BASE.offset(2, 0, 0), coal = EARTH_BASE.offset(3, 0, 0);
            earth.setBlockAndUpdate(iron, Blocks.IRON_ORE.defaultBlockState());
            earth.setBlockAndUpdate(coal, Blocks.COAL_ORE.defaultBlockState());
            List<ItemStack> a = mine(pilot, iron), b = mine(pilot, coal);
            check(a.stream().anyMatch(s -> s.is(Items.RAW_IRON)), "iron ore dropped raw iron: " + a);
            check(b.stream().anyMatch(s -> s.is(Items.COAL)), "coal ore dropped coal: " + b);
            take(pilot, Items.RAW_IRON, count(pilot, Items.RAW_IRON));
            take(pilot, Items.COAL, count(pilot, Items.COAL));
            // The rest of the vanilla gathering is condensed: exactly the bill of materials for this whole session.
            give(pilot, Items.IRON_INGOT, 119);
            give(pilot, Items.COPPER_INGOT, 58);
            give(pilot, Items.GLASS, 33);
            give(pilot, Items.REDSTONE, 31);
            give(pilot, Items.GLASS_PANE, 3);
            give(pilot, Items.WHITE_WOOL, 10);
            give(pilot, Items.GOLD_NUGGET, 8);
            give(pilot, Items.FURNACE, 3);
            give(pilot, Items.BUCKET, 3);
            give(pilot, Items.PISTON, 2);
            give(pilot, Items.CRAFTING_TABLE, 1);
            give(pilot, Items.COAL, 12);
            note("bill of materials handed over: 119 iron, 58 copper, 33 glass, 31 redstone, 3 panes, 10 wool, 8 gold nuggets, 3 furnaces, 3 buckets, 2 pistons, 1 crafting table, 12 coal");
        });

        run("!fabricator: crafted in a vanilla crafting table and placed", () -> {
            ServerLevel earth = pilot.serverLevel();
            ItemStack I = new ItemStack(Items.IRON_INGOT), C = new ItemStack(Items.COPPER_INGOT), G = new ItemStack(Items.GLASS),
                T = new ItemStack(Items.CRAFTING_TABLE), R = new ItemStack(Items.REDSTONE);
            CraftingInput grid = CraftingInput.of(3, 3, List.of(I, C, I, G, T, G, I, R, I));
            var recipe = server.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, earth);
            check(recipe.isPresent(), "a crafting recipe matches ICI/GTG/IRI");
            ItemStack result = recipe.get().value().assemble(grid, earth.registryAccess());
            check(result.is(ModItems.FABRICATOR), "the recipe makes the Fabricator: " + result);
            take(pilot, Items.IRON_INGOT, 4); take(pilot, Items.COPPER_INGOT, 1); take(pilot, Items.GLASS, 2);
            take(pilot, Items.CRAFTING_TABLE, 1); take(pilot, Items.REDSTONE, 1);
            pilot.getInventory().placeItemBackInInventory(result);
            fabricator = EARTH_BASE.offset(0, 0, -3);
            placeOn(pilot, ModItems.FABRICATOR, fabricator.below(), ModBlocks.FABRICATOR);
        });

        run("!fabricator: every Stage 1 item crafted from the inventory", () -> {
            int ironBefore = count(pilot, Items.IRON_INGOT);
            craft("scanner", 1);
            check(count(pilot, ModItems.SCANNER) == 1, "scanner crafted");
            check(count(pilot, Items.IRON_INGOT) == ironBefore - 2, "scanner took exactly 2 iron");
            Fabrication.craft(pilot, fabricator, "high_capacity_oxygen_tank");
            check(count(pilot, ModItems.HIGH_CAPACITY_OXYGEN_TANK) == 0, "high-capacity tank stays locked until ilmenite is scanned");
            craft("habitat_builder", 1);
            craft("spacesuit_helmet", 1); craft("spacesuit_chestplate", 1); craft("spacesuit_leggings", 1); craft("spacesuit_boots", 1);
            craft("oxygen_tank", 1);
            craft("circuit_board", 8);
            craft("solar_panel", 6);
            craft("battery", 2);
            craft("fuel_refinery", 2);
            craft("oxygen_generator", 1);
            craft("oxygen_distributor", 1);
            craft("oxygen_refill_station", 1);
            craft("structural_panel", 12);
            craft("rocket_engine", 1); craft("fuel_tank", 1); craft("cockpit_module", 1); craft("landing_gear", 2);
            craft("skylark_kit", 1);
            Map<Item, Integer> want = new LinkedHashMap<>();
            want.put(ModItems.HABITAT_BUILDER, 1); want.put(ModItems.SPACESUIT_HELMET, 1); want.put(ModItems.SPACESUIT_CHESTPLATE, 1);
            want.put(ModItems.SPACESUIT_LEGGINGS, 1); want.put(ModItems.SPACESUIT_BOOTS, 1); want.put(ModItems.OXYGEN_TANK, 1);
            want.put(ModItems.SOLAR_PANEL, 6); want.put(ModItems.BATTERY, 2); want.put(ModItems.FUEL_REFINERY, 2);
            want.put(ModItems.OXYGEN_GENERATOR, 1); want.put(ModItems.OXYGEN_DISTRIBUTOR, 1); want.put(ModItems.OXYGEN_REFILL_STATION, 1);
            want.put(ModItems.STRUCTURAL_PANEL, 16); want.put(ModItems.SKYLARK_KIT, 1);
            want.put(ModItems.CIRCUIT_BOARD, 0); want.put(ModItems.ROCKET_ENGINE, 0); want.put(ModItems.LANDING_GEAR, 0);
            want.forEach((item, n) -> check(count(pilot, item) == n, item + ": have " + count(pilot, item) + ", want " + n));
            // Exactly the habitat's glass and copper are left over: no recipe took more or less than it shows.
            check(count(pilot, Items.IRON_INGOT) == 0 && count(pilot, Items.REDSTONE) == 0 && count(pilot, Items.WHITE_WOOL) == 0
                && count(pilot, Items.GOLD_NUGGET) == 0 && count(pilot, Items.FURNACE) == 0 && count(pilot, Items.BUCKET) == 0,
                "bill of materials used up exactly");
            check(count(pilot, Items.GLASS) == 6 && count(pilot, Items.COPPER_INGOT) == 4,
                "6 glass + 4 copper left for the habitat: " + count(pilot, Items.GLASS) + "/" + count(pilot, Items.COPPER_INGOT));
            ItemStack tank = pilot.getInventory().items.stream().filter(st -> st.is(ModItems.OXYGEN_TANK)).findFirst().orElseThrow();
            check(Oxygen.stored(tank) == 0, "the tank comes empty (oxygen only comes from a generator)");
        });

        run("scanner: scanning iron ore records a discovery", () -> {
            BlockPos ore = EARTH_BASE.offset(-2, 0, 0);
            pilot.serverLevel().setBlockAndUpdate(ore, Blocks.IRON_ORE.defaultBlockState());
            scan(pilot, ore);
            check(data(pilot).hasDiscovered(Discoveries.IRON.id()), "iron deposit in the databank: " + data(pilot).discoveries());
        });

        run("spacesuit: equipped, suit + tank oxygen", () -> {
            for (Item piece : List.of(ModItems.SPACESUIT_HELMET, ModItems.SPACESUIT_CHESTPLATE, ModItems.SPACESUIT_LEGGINGS, ModItems.SPACESUIT_BOOTS)) {
                ItemStack stack = hold(pilot, piece);
                stack.use(pilot.serverLevel(), pilot, InteractionHand.MAIN_HAND); // right-click equips armour
            }
            check(Oxygen.wearsFullSuit(pilot), "full suit worn: " + pilot.getItemBySlot(EquipmentSlot.HEAD) + " " + pilot.getItemBySlot(EquipmentSlot.CHEST));
            check(Oxygen.totalCapacity(pilot) == 600, "suit 5 min + tank 5 min: " + Oxygen.totalCapacity(pilot));
            check(Oxygen.total(pilot) == 300, "the suit's factory charge, the tank still empty: " + Oxygen.total(pilot));
            note("oxygen " + Oxygen.time(Oxygen.total(pilot)) + " of " + Oxygen.time(Oxygen.totalCapacity(pilot)));
        });

        run("!power + fuel: solar panels, battery and refinery placed in a row", () -> {
            BlockPos row = EARTH_BASE.offset(0, -1, -6);
            placeOn(pilot, ModItems.SOLAR_PANEL, row.offset(-2, 0, 0), ModBlocks.SOLAR_PANEL);
            placeOn(pilot, ModItems.SOLAR_PANEL, row.offset(-1, 0, 0), ModBlocks.SOLAR_PANEL);
            placeOn(pilot, ModItems.SOLAR_PANEL, row.offset(0, 0, 0), ModBlocks.SOLAR_PANEL);
            placeOn(pilot, ModItems.BATTERY, row.offset(1, 0, 0), ModBlocks.BATTERY);
            placeOn(pilot, ModItems.FUEL_REFINERY, row.offset(2, 0, 0), ModBlocks.FUEL_REFINERY);
            earthRefinery = row.offset(2, 1, 0);
            FuelRefineryBlockEntity refinery = (FuelRefineryBlockEntity) pilot.serverLevel().getBlockEntity(earthRefinery);
            refinery.setItem(FuelRefineryBlockEntity.INPUT, takeAll(pilot, Items.COAL));
        });

        run("!oxygen: generator on the Earth grid fills the tank from the air (no water on Earth)", () -> {
            BlockPos row = EARTH_BASE.offset(0, -1, -6);
            placeOn(pilot, ModItems.OXYGEN_GENERATOR, row.offset(1, 0, 1), ModBlocks.OXYGEN_GENERATOR);
            earthGenerator = row.offset(1, 1, 1);
            OxygenGeneratorBlockEntity gen = (OxygenGeneratorBlockEntity) pilot.serverLevel().getBlockEntity(earthGenerator);
            check(gen.airIntake(), "Earth: air intake");
            gen.setItem(OxygenGeneratorBlockEntity.SLOT_TANK, takeAll(pilot, ModItems.OXYGEN_TANK));
        });

        await("oxygen: the tank fills in the generator", () -> {
            OxygenGeneratorBlockEntity gen = (OxygenGeneratorBlockEntity) level(Level.OVERWORLD).getBlockEntity(earthGenerator);
            ItemStack t = gen.getItem(OxygenGeneratorBlockEntity.SLOT_TANK);
            return Oxygen.stored(t) >= Oxygen.capacity(t);
        }, 900, () -> {
            ServerLevel earth = level(Level.OVERWORLD);
            OxygenGeneratorBlockEntity gen = (OxygenGeneratorBlockEntity) earth.getBlockEntity(earthGenerator);
            note("generator: " + gen.statusLine().getString() + ", buffer " + gen.o2Stored());
            pilot.getInventory().placeItemBackInInventory(gen.removeItemNoUpdate(OxygenGeneratorBlockEntity.SLOT_TANK));
            check(Oxygen.total(pilot) == 600, "suit + full tank: " + Oxygen.total(pilot));
            // pick the generator up again for the Moon (what it had made but not handed out is lost with the buffer)
            earth.removeBlock(earthGenerator, false);
            give(pilot, ModItems.OXYGEN_GENERATOR, 1);
        });

        await("refinery: 12 coal -> 6 fuel canisters on solar power", () -> {
            FuelRefineryBlockEntity r = (FuelRefineryBlockEntity) level(Level.OVERWORLD).getBlockEntity(earthRefinery);
            return r.getItem(FuelRefineryBlockEntity.OUTPUT).getCount() >= 6;
        }, 1600, () -> {
            FuelRefineryBlockEntity r = (FuelRefineryBlockEntity) level(Level.OVERWORLD).getBlockEntity(earthRefinery);
            ItemStack out = r.getItem(FuelRefineryBlockEntity.OUTPUT).copy();
            r.setItem(FuelRefineryBlockEntity.OUTPUT, ItemStack.EMPTY);
            pilot.getInventory().placeItemBackInInventory(out);
            note("status line: " + r.statusLine().getString());
            check(count(pilot, ModItems.FUEL_CANISTER) == 6, "6 canisters collected");
        });

        run("!spacecraft: Skylark kit assembled on the pad", () -> {
            ServerLevel earth = pilot.serverLevel();
            pad = EARTH_BASE.offset(0, 0, 6);
            moveTo(pilot, earth, pad.getX() + 0.5, pad.getY(), pad.getZ() - 4.5, 0);
            InteractionResult result = useOn(pilot, ModItems.SKYLARK_KIT, pad.below(), Direction.UP);
            check(result.consumesAction(), "kit used: " + result);
            List<SkylarkEntity> ships = earth.getEntitiesOfClass(SkylarkEntity.class, new AABB(pad).inflate(3));
            check(ships.size() == 1, "one shuttle assembled: " + ships.size());
            ship = ships.get(0);
            check(count(pilot, ModItems.SKYLARK_KIT) == 0, "kit consumed");
            check(ship.state() == SkylarkEntity.State.LANDED && ship.fuel() == 0, "landed, empty tank");
            check(ship.oxygen() == 0 && ship.oxygenCapacity() == 3600, "a new Skylark's cabin air is empty (60 min capacity): " + ship.oxygen());
        });

        run("!cockpit: board, pour 6 canisters, load habitat kit into the cargo hold", () -> {
            check(ship.interact(pilot, InteractionHand.MAIN_HAND).consumesAction(), "boarding accepted");
            check(pilot.getVehicle() == ship, "pilot seated");
            check(pilot.containerMenu instanceof CockpitMenu, "cockpit screen open: " + pilot.containerMenu);
            check(Breathing.air(pilot) == Breathing.Air.ATMOSPHERE, "on Earth with an empty cabin reservoir: Earth air");
            pilot.stopRiding();
            ItemStack poured = pilot.getInventory().items.stream().filter(st -> st.is(ModItems.OXYGEN_TANK)).findFirst().orElseThrow();
            hold(pilot, ModItems.OXYGEN_TANK);
            check(ship.interact(pilot, InteractionHand.MAIN_HAND).consumesAction(), "tank poured into the ship");
            check(ship.oxygen() == 300 && Oxygen.stored(poured) == 0, "300 O2 moved from tank to cabin: " + ship.oxygen() + " / tank " + Oxygen.stored(poured));
            hold(pilot, ModItems.PDA);
            check(ship.interact(pilot, InteractionHand.MAIN_HAND).consumesAction(), "boarding again");
            check(Breathing.air(pilot) == Breathing.Air.COCKPIT, "sealed cockpit air from the reservoir");
            ItemStack left = clickInto(pilot, CockpitMenu.FUEL_SLOT, takeAll(pilot, ModItems.FUEL_CANISTER));
            check(left.isEmpty(), "all canisters accepted");
            check(ship.fuel() == 600, "fuel 600: " + ship.fuel());
            check(pilot.containerMenu.getSlot(CockpitMenu.FUEL_SLOT).getItem().isEmpty(), "canisters poured (slot empty)");
            // Cargo slots are menu slots 1..18.
            Item[] cargo = {ModItems.STRUCTURAL_PANEL, Items.GLASS, Items.COPPER_INGOT, ModItems.SOLAR_PANEL, ModItems.BATTERY,
                ModItems.FUEL_REFINERY, ModItems.OXYGEN_GENERATOR, ModItems.OXYGEN_DISTRIBUTOR, ModItems.OXYGEN_REFILL_STATION};
            for (int i = 0; i < cargo.length; i++) {
                check(clickInto(pilot, 1 + i, takeAll(pilot, cargo[i])).isEmpty(), cargo[i] + " stowed");
            }
            check(ship.cargo().getItem(0).is(ModItems.STRUCTURAL_PANEL) && ship.cargo().getItem(0).getCount() == 16, "panels in hold slot 0");
            check(ship.launchProblem(Planets.MOON) == null, "ready to launch: " + ship.launchProblem(Planets.MOON));
        });

        run("!launch to the Moon (the cockpit's launch button)", () -> {
            ModNetwork.launch(pilot, ship.getId(), Planets.MOON.id());
            check(ship.departing(), "launching: " + ship.state());
            check(ship.fuel() == 0, "600 fuel burned: " + ship.fuel());
            check(!(pilot.containerMenu instanceof CockpitMenu), "cockpit closed at launch");
        });

        await("flight: ascent, transit, descent and landing on the Moon",
            () -> {
                if (waited % 100 == 99) note("  t+" + waited + ": pilot in " + pilot.level().dimension().location() + " vehicle " + pilot.getVehicle()
                    + (pilot.getVehicle() instanceof SkylarkEntity s ? " state " + s.state() + " ticks " + s.stateTicks() : "")
                    + " ticking=" + pilot.serverLevel().isPositionEntityTicking(pilot.blockPosition())
                    + " at " + pilot.blockPosition() + " chunk " + pilot.serverLevel().getChunkSource().getChunkDebugData(pilot.chunkPosition()));
                return pilot.level().dimension() == Planets.MOON_KEY && pilot.getVehicle() instanceof SkylarkEntity s
                    && s.state() == SkylarkEntity.State.LANDED;
            }, 900, () -> {
                ship = (SkylarkEntity) pilot.getVehicle();
                BlockPos at = ship.blockPosition();
                BlockState ground = moon().getBlockState(at.below());
                note("landed at " + at + " on " + ground.getBlock().getName().getString());
                check(isLunarGround(ground), "landed on lunar ground: " + ground);
                check(data(pilot).hasSeenHint("landed_moon"), "Moon landing hint shown");
                check(moon().getEntitiesOfClass(SkylarkEntity.class, new AABB(at).inflate(200)).size() == 1, "exactly one shuttle on the Moon");
                check(level(Level.OVERWORLD).getEntitiesOfClass(SkylarkEntity.class, new AABB(pad).inflate(50)).isEmpty(), "no copy left on Earth");
            });

        await("Moon gravity applies to the pilot", () -> gravityModified(pilot), 40, () ->
            note(String.format("gravity attribute %.4f (Earth 0.08)", pilot.getAttributeValue(Attributes.GRAVITY))));
        run("Moon falls: a jump's fall does no damage, a 30-block fall still hurts", () -> {
            // apex of an ordinary jump under this gravity: v0^2 / (2 g), with vanilla's 0.42 take-off speed
            double apex = 0.42 * 0.42 / (2 * pilot.getAttributeValue(Attributes.GRAVITY));
            float before = pilot.getHealth();
            boolean invulnerable = pilot.getAbilities().invulnerable;
            pilot.getAbilities().invulnerable = false;
            pilot.invulnerableTime = 0;
            pilot.causeFallDamage((float) apex + 1.0F, 1.0F, pilot.damageSources().fall());
            check(pilot.getHealth() == before, "jump apex " + String.format("%.1f", apex) + " blocks (+1): health " + before + " -> " + pilot.getHealth());
            pilot.invulnerableTime = 0;
            pilot.causeFallDamage(30.0F, 1.0F, pilot.damageSources().fall());
            check(pilot.getHealth() < before, "a 30-block fall hurts: " + pilot.getHealth());
            note(String.format("safe fall %.1f blocks; 30-block fall cost %.1f health", pilot.getAttributeValue(Attributes.SAFE_FALL_DISTANCE), before - pilot.getHealth()));
            pilot.setHealth(before);
            pilot.getAbilities().invulnerable = invulnerable;
        });

        run("!step out: vacuum, the suit supplies air", () -> {
            force(moon(), ship.blockPosition(), 3, forcedMoon);
            pilot.stopRiding();
            check(!pilot.isPassenger(), "out of the cockpit");
            check(Breathing.air(pilot) == Breathing.Air.VACUUM, "Moon surface is vacuum: " + Breathing.air(pilot));
            oxygenBefore = Oxygen.total(pilot);
            moonGround = ship.blockPosition().below();
        });

        await("oxygen drains in vacuum (3 s), no damage with a suit", () -> waited >= 60, 80, () -> {
            int used = oxygenBefore - Oxygen.total(pilot);
            note("oxygen used in 3 s: " + used + " O2, left " + Oxygen.time(Oxygen.total(pilot)));
            check(used >= 2 && used <= 4, "one O2 unit per second: " + used);
            check(pilot.getHealth() == pilot.getMaxHealth(), "no vacuum damage with oxygen: " + pilot.getHealth());
            check(data(pilot).hasSeenHint("vacuum"), "vacuum hint shown");
        });

        run("vacuum without a suit hurts (second player)", () -> {
            ServerPlayer visitor = new ServerPlayer(server, moon(), new GameProfile(UUID.randomUUID(), "visitor"), ClientInformation.createDefault());
            Connection c = new Connection(PacketFlow.SERVERBOUND);
            new EmbeddedChannel(c);
            server.getPlayerList().placeNewPlayer(c, visitor, CommonListenerCookie.createInitial(visitor.getGameProfile(), false));
            visitor.setGameMode(GameType.SURVIVAL);
            moveTo(visitor, moon(), ship.getX() - 3, ship.getY(), ship.getZ(), 0);
            visitorRef = visitor;
        });
        await("  ... the visitor takes vacuum damage", () -> visitorRef.getHealth() < visitorRef.getMaxHealth(), 140, () -> {
            note("visitor health " + visitorRef.getHealth() + " (vanilla spawn protection lasts 3 s after joining)");
            server.getPlayerList().remove(visitorRef);
        });

        run("unload the cargo hold on the Moon", () -> {
            Item[] cargo = {ModItems.STRUCTURAL_PANEL, Items.GLASS, Items.COPPER_INGOT, ModItems.SOLAR_PANEL, ModItems.BATTERY,
                ModItems.FUEL_REFINERY, ModItems.OXYGEN_GENERATOR, ModItems.OXYGEN_DISTRIBUTOR, ModItems.OXYGEN_REFILL_STATION};
            for (int i = 0; i < cargo.length; i++) {
                ItemStack s = ship.cargo().removeItemNoUpdate(i);
                check(s.is(cargo[i]), "hold slot " + i + " kept " + cargo[i] + ": " + s);
                pilot.getInventory().placeItemBackInInventory(s);
            }
        });

        run("lunar resources: natural ilmenite and ice near the landing site", () -> {
            ServerLevel moon = moon();
            BlockPos c = ship.blockPosition();
            int ilmenite = 0, ice = 0;
            nearestIce = null;
            for (int dx = -40; dx <= 40; dx++) for (int dz = -40; dz <= 40; dz++) for (int dy = -40; dy <= 8; dy++) {
                BlockPos p = c.offset(dx, dy, dz);
                BlockState s = moon.getBlockState(p);
                if (s.is(ModBlocks.ILMENITE_ORE)) ilmenite++;
                else if (s.is(ModBlocks.LUNAR_ICE)) {
                    ice++;
                    if (nearestIce == null || p.distSqr(c) < nearestIce.distSqr(c)) nearestIce = p;
                }
            }
            note("within 40 blocks: " + ilmenite + " ilmenite ore, " + ice + " lunar ice blocks (nearest ice " + nearestIce + ")");
            check(ilmenite > 0, "ilmenite generates");
        });

        run("scanning: regolith, ilmenite and lunar ice", () -> {
            ServerLevel moon = moon();
            BlockPos feet = pilot.blockPosition();
            scan(pilot, moonGround);
            BlockPos ilm = feet.offset(0, 0, 3), ice = feet.offset(1, 0, 3);
            moon.setBlockAndUpdate(ilm, ModBlocks.ILMENITE_ORE.defaultBlockState());
            moon.setBlockAndUpdate(ice, ModBlocks.LUNAR_ICE.defaultBlockState());
            scan(pilot, ilm);
            scan(pilot, ice);
            PlayerData d = data(pilot);
            note("databank: " + d.discoveries());
            check(d.hasDiscovered(Discoveries.ILMENITE.id()) && d.hasDiscovered(Discoveries.LUNAR_ICE.id()), "ilmenite + ice discovered");
            check(d.discoveries().size() >= 4, "regolith/basalt/rock discovery too: " + d.discoveries());
            moon.setBlockAndUpdate(ilm, Blocks.AIR.defaultBlockState());
            moon.setBlockAndUpdate(ice, Blocks.AIR.defaultBlockState());
        });

        run("mining lunar ice yields ice crystals", () -> {
            ServerLevel moon = moon();
            hold(pilot, Items.IRON_PICKAXE);
            int mined = 0, natural = 0;
            List<BlockPos> targets = new ArrayList<>();
            if (nearestIce != null) {
                BlockPos c = nearestIce;
                for (BlockPos p : BlockPos.betweenClosed(c.offset(-4, -4, -4), c.offset(4, 4, 4))) {
                    if (moon.getBlockState(p).is(ModBlocks.LUNAR_ICE) && targets.size() < 16) targets.add(p.immutable());
                }
            }
            natural = targets.size();
            BlockPos extra = pilot.blockPosition().offset(-2, 0, 0);
            for (int i = targets.size(); i < 16; i++) {
                BlockPos p = extra.offset(0, 0, i - 4);
                moon.setBlockAndUpdate(p, ModBlocks.LUNAR_ICE.defaultBlockState());
                targets.add(p);
            }
            for (BlockPos p : targets) {
                if (count(pilot, ModItems.LUNAR_ICE_CRYSTAL) >= 12) break;
                mine(pilot, p);
                mined++;
            }
            note("mined " + mined + " ice blocks (" + natural + " natural ones available) -> "
                + count(pilot, ModItems.LUNAR_ICE_CRYSTAL) + " ice crystals");
            check(count(pilot, ModItems.LUNAR_ICE_CRYSTAL) >= 12, "enough ice for 300 fuel and the oxygen generator");
            // A few regolith samples to bring home.
            BlockPos dig = moonGround.offset(-3, 0, -3);
            for (int i = 0; i < 4; i++) {
                moon.setBlockAndUpdate(dig.offset(i, 0, 0), ModBlocks.LUNAR_REGOLITH.defaultBlockState());
                mine(pilot, dig.offset(i, 0, 0));
            }
            check(count(pilot, ModItems.LUNAR_REGOLITH) >= 4, "regolith samples: " + count(pilot, ModItems.LUNAR_REGOLITH));
        });

        run("!habitat: room built with the Habitat Builder (survival costs)", () -> {
            ServerLevel moon = moon();
            BlockPos s = ship.blockPosition();
            int g = s.getY() - 1;
            force(moon, s.offset(17, 0, 0), 2, forcedMoon);
            // Pick a level patch beside the shuttle (players do the same with a shovel).
            for (int x = s.getX() + 6; x <= s.getX() + 28; x++) for (int z = s.getZ() - 14; z <= s.getZ() + 16; z++) {
                moon.setBlockAndUpdate(new BlockPos(x, g - 1, z), ModBlocks.LUNAR_ROCK.defaultBlockState());
                moon.setBlockAndUpdate(new BlockPos(x, g, z), ModBlocks.LUNAR_REGOLITH.defaultBlockState());
                for (int y = g + 1; y <= g + 12; y++) moon.setBlockAndUpdate(new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
            }
            moveTo(pilot, moon, s.getX() + 17.5, g + 1, s.getZ() + 14.5, 180); // facing north, towards the site
            int panels = count(pilot, ModItems.STRUCTURAL_PANEL);
            ItemStack builder = hold(pilot, ModItems.HABITAT_BUILDER);
            builder.set(ModDataComponents.SELECTED_MODULE, ModuleType.ROOM.id());
            HabitatManager manager = HabitatManager.get(moon);
            int before = manager.modules().size();
            InteractionResult r = useOn(pilot, ModItems.HABITAT_BUILDER, new BlockPos(s.getX() + 17, g, s.getZ()), Direction.UP);
            check(r.consumesAction(), "room accepted: " + r);
            check(manager.modules().size() == before + 1, "module registered");
            room = manager.modules().stream().filter(m -> m.type == ModuleType.ROOM).reduce((a, b) -> b).orElseThrow();
            check(count(pilot, ModItems.STRUCTURAL_PANEL) == panels - 10, "room cost 10 panels");
            check(HabitatBuilder.isHull(moon.getBlockState(room.min)), "hull placed");
            note("room " + room.id + " at " + room.min + " rotation " + room.rotation);
        });

        run("!habitat: airlock snapped onto the room's south port", () -> {
            ServerLevel moon = moon();
            int port = -1;
            for (int i = 0; i < room.type.ports.size(); i++) {
                if (ModuleLayout.rotate(room.type.ports.get(i).side(), room.rotation) == Direction.SOUTH) port = i;
            }
            check(port >= 0, "room has a south port");
            BlockPos portBlock = ModuleLayout.portCenter(room.type, room.rotation, room.min, port);
            pilot.getMainHandItem().set(ModDataComponents.SELECTED_MODULE, ModuleType.AIRLOCK.id());
            InteractionResult r = useOn(pilot, ModItems.HABITAT_BUILDER, portBlock, Direction.SOUTH);
            check(r.consumesAction(), "airlock accepted: " + r);
            HabitatManager manager = HabitatManager.get(moon);
            airlock = manager.module(room.link(port));
            check(airlock != null && airlock.type == ModuleType.AIRLOCK, "linked to an airlock");
            check(moon.getBlockState(portBlock).isAir(), "the port opened into a passage");
            check(count(pilot, ModItems.STRUCTURAL_PANEL) == 0 && count(pilot, Items.GLASS) == 0 && count(pilot, Items.COPPER_INGOT) == 0,
                "room + airlock used exactly the carried materials");
            check(manager.status(moon, room) == HabitatManager.Status.NO_OXYGEN, "no oxygen yet: " + manager.status(moon, room));
        });

        run("!habitat: solar outside, battery, oxygen generator and refinery inside", () -> {
            ServerLevel moon = moon();
            // Solar panels on the ground against the west wall (the hull conducts power).
            for (int i = 0; i < 3; i++) {
                BlockPos ground = room.min.offset(-1, 0, 2 + i);
                placeOn(pilot, ModItems.SOLAR_PANEL, ground, ModBlocks.SOLAR_PANEL);
            }
            // Inside: stand in the room and place the machines on the floor.
            BlockPos center = ModuleLayout.toWorld(room.type, room.rotation, room.min, 4, 1, 4);
            moveTo(pilot, moon, center.getX() + 0.5, center.getY(), center.getZ() + 0.5, 0);
            batteryPos = ModuleLayout.toWorld(room.type, room.rotation, room.min, 2, 1, 2);
            generatorPos = ModuleLayout.toWorld(room.type, room.rotation, room.min, 3, 1, 2);
            moonRefinery = ModuleLayout.toWorld(room.type, room.rotation, room.min, 5, 1, 2);
            placeOn(pilot, ModItems.BATTERY, batteryPos.below(), ModBlocks.BATTERY);
            placeOn(pilot, ModItems.OXYGEN_GENERATOR, generatorPos.below(), ModBlocks.OXYGEN_GENERATOR);
            distributorPos = ModuleLayout.toWorld(room.type, room.rotation, room.min, 4, 1, 2);
            refillPos = ModuleLayout.toWorld(room.type, room.rotation, room.min, 6, 1, 2);
            placeOn(pilot, ModItems.FUEL_REFINERY, moonRefinery.below(), ModBlocks.FUEL_REFINERY);
            placeOn(pilot, ModItems.OXYGEN_DISTRIBUTOR, distributorPos.below(), ModBlocks.OXYGEN_DISTRIBUTOR);
            placeOn(pilot, ModItems.OXYGEN_REFILL_STATION, refillPos.below(), ModBlocks.OXYGEN_REFILL_STATION);
            // Half the ice is water for the oxygen generator (2 water units a crystal), half feeds the fuel refinery.
            OxygenGeneratorBlockEntity gen = (OxygenGeneratorBlockEntity) moon.getBlockEntity(generatorPos);
            check(!gen.airIntake(), "no air to compress on the Moon: the generator needs water");
            ItemStack ice = takeAll(pilot, ModItems.LUNAR_ICE_CRYSTAL);
            gen.setItem(OxygenGeneratorBlockEntity.SLOT_WATER, ice.split(6));
            FuelRefineryBlockEntity refinery = (FuelRefineryBlockEntity) moon.getBlockEntity(moonRefinery);
            refinery.setItem(FuelRefineryBlockEntity.INPUT, ice);
            oxygenBefore = Oxygen.total(pilot);
            // Wait outside the habitat while it fills.
            BlockPos out = ModuleLayout.toWorld(airlock.type, airlock.rotation, airlock.min, 2, 1, 4).relative(
                ModuleLayout.rotate(Direction.SOUTH, airlock.rotation), 2);
            moveTo(pilot, moon, out.getX() + 0.5, out.getY(), out.getZ() + 0.5, 180);
        });

        await("habitat pressurises: generator splits ice water, the distributor lets the air in", () -> {
            HabitatManager m = HabitatManager.get(moon());
            return HabitatManager.breathable(m.status(moon(), room));
        }, 2400, () -> {
            OxygenGeneratorBlockEntity gen = (OxygenGeneratorBlockEntity) moon().getBlockEntity(generatorPos);
            var dist = (com.starhaven.oxygen.OxygenDistributorBlockEntity) moon().getBlockEntity(distributorPos);
            note("generator: " + gen.statusLine().getString() + " · distributor: " + dist.statusLine().getString());
            check(gen.status() == OxygenGeneratorBlockEntity.Status.RUNNING, "generator running: " + gen.status());
            check(dist.status() == com.starhaven.oxygen.OxygenDistributorBlockEntity.Status.FILLING, "distributor filling: " + dist.status());
        });

        run("airlock: open the outer door from outside", () -> {
            useDoor(airlockDoor(HabitatManagerAccess.OUTER));
            check(HabitatManager.get(moon()).status(moon(), airlock) == HabitatManager.Status.AIRLOCK_OPEN, "airlock open to vacuum");
            check(HabitatManager.get(moon()).isBreathable(moon(), roomCenter()), "room stays pressurised behind the inner door");
            BlockPos inside = ModuleLayout.toWorld(airlock.type, airlock.rotation, airlock.min, 2, 1, 2);
            moveTo(pilot, moon(), inside.getX() + 0.5, inside.getY(), inside.getZ() + 0.5, 0);
            useDoor(airlockDoor(HabitatManagerAccess.OUTER)); // close behind
            check(HabitatManager.get(moon()).status(moon(), airlock) == HabitatManager.Status.CYCLING, "cycling: "
                + HabitatManager.get(moon()).status(moon(), airlock));
            check(Breathing.air(pilot) == Breathing.Air.VACUUM, "no air while the airlock cycles");
        });

        await("airlock cycles and pressurises", () -> HabitatManager.breathable(HabitatManager.get(moon()).status(moon(), airlock)),
            200, () -> check(Breathing.air(pilot) == Breathing.Air.HABITAT, "breathing in the airlock: " + Breathing.air(pilot)));

        run("walk into the room through the inner door", () -> {
            useDoor(airlockDoor(HabitatManagerAccess.INNER));
            BlockPos c = roomCenter();
            moveTo(pilot, moon(), c.getX() + 0.5, c.getY() - 1, c.getZ() + 0.5, 0);
            useDoor(airlockDoor(HabitatManagerAccess.INNER));
            check(Breathing.air(pilot) == Breathing.Air.HABITAT, "habitat air: " + Breathing.air(pilot));
            oxygenBefore = Oxygen.total(pilot);
        });

        await("habitat air does not refill the suit by itself (finite oxygen)", () -> waited >= 60, 80, () -> {
            check(Oxygen.total(pilot) == oxygenBefore, "suit unchanged after 3 s in habitat air: " + oxygenBefore + " -> " + Oxygen.total(pilot));
            check(data(pilot).hasSeenHint("habitat_air"), "habitat hint shown");
        });

        await("the habitat fills up, then the network keeps the rest for the refill station", () -> {
            var grid = com.starhaven.oxygen.OxygenGrids.of(moon()).gridAt(moon(), refillPos);
            return grid.stored() >= Oxygen.totalCapacity(pilot) - Oxygen.total(pilot);
        }, 4000, () -> {
            HabitatManager m = HabitatManager.get(moon());
            note("habitat air " + m.oxygen(m.habitat(room)) + " / " + m.airCapacity(m.habitat(room)));
        });

        run("!suit refill station: exactly what fills the suit leaves the network", () -> {
            var grid = com.starhaven.oxygen.OxygenGrids.of(moon()).gridAt(moon(), refillPos);
            int network = grid.stored(), carried = Oxygen.total(pilot);
            var station = (com.starhaven.oxygen.OxygenRefillStationBlockEntity) moon().getBlockEntity(refillPos);
            note(station.refill(moon(), pilot).getString());
            int gained = Oxygen.total(pilot) - carried, spent = network - grid.stored();
            check(Oxygen.total(pilot) == Oxygen.totalCapacity(pilot), "suit and tank full: " + Oxygen.total(pilot));
            check(gained == spent && gained > 0, "conserved: +" + gained + " carried, -" + spent + " network");
            check(pilot.getHealth() == pilot.getMaxHealth(), "never hurt on the Moon: " + pilot.getHealth());
        });

        await("refinery turns ice into fuel canisters on the Moon", () -> {
            FuelRefineryBlockEntity r = (FuelRefineryBlockEntity) moon().getBlockEntity(moonRefinery);
            return r.getItem(FuelRefineryBlockEntity.OUTPUT).getCount() >= 3;
        }, 1200, () -> {
            FuelRefineryBlockEntity r = (FuelRefineryBlockEntity) moon().getBlockEntity(moonRefinery);
            pilot.getInventory().placeItemBackInInventory(r.removeItemNoUpdate(FuelRefineryBlockEntity.OUTPUT));
            BatteryBlockEntity battery = (BatteryBlockEntity) moon().getBlockEntity(batteryPos);
            note("canisters " + count(pilot, ModItems.FUEL_CANISTER) + ", battery " + battery.stored() + " E");
        });

        run("expand: a corridor is refused without materials and explains why", () -> {
            HabitatModule corridorHost = room;
            int port = -1;
            for (int i = 0; i < room.type.ports.size(); i++) {
                if (ModuleLayout.rotate(room.type.ports.get(i).side(), room.rotation) == Direction.NORTH) port = i;
            }
            BlockPos portBlock = ModuleLayout.portCenter(corridorHost.type, corridorHost.rotation, corridorHost.min, port);
            moveTo(pilot, moon(), roomCenter().getX() + 0.5, roomCenter().getY() - 1, roomCenter().getZ() + 0.5, 0);
            hold(pilot, ModItems.HABITAT_BUILDER).set(ModDataComponents.SELECTED_MODULE, ModuleType.CORRIDOR.id());
            var plan = com.starhaven.habitat.HabitatBuilder.plan(moon(), pilot,
                new BlockHitResult(Vec3.atCenterOf(portBlock), Direction.UP, portBlock, false), ModuleType.CORRIDOR,
                HabitatManager.get(moon()).modules());
            check(!plan.valid(), "cannot build without panels");
            note("builder says: " + plan.problem().getString());
        });

        run("!board the shuttle on the Moon and refuel with 3 canisters", () -> {
            useDoor(airlockDoor(HabitatManagerAccess.INNER));
            useDoor(airlockDoor(HabitatManagerAccess.INNER));
            moveTo(pilot, moon(), ship.getX() + 3, ship.getY(), ship.getZ(), 90);
            check(ship.interact(pilot, InteractionHand.MAIN_HAND).consumesAction(), "boarded");
            check(clickInto(pilot, CockpitMenu.FUEL_SLOT, takeAll(pilot, ModItems.FUEL_CANISTER)).isEmpty(), "canisters accepted");
            check(ship.fuel() >= 300, "fuel for the trip home: " + ship.fuel());
            check(clickInto(pilot, 1, takeAll(pilot, ModItems.LUNAR_REGOLITH)).isEmpty(), "samples stowed");
            check(ship.launchProblem(Planets.EARTH) == null, "ready: " + ship.launchProblem(Planets.EARTH));
            ModNetwork.launch(pilot, ship.getId(), Planets.EARTH.id());
            check(ship.departing(), "launching home");
        });

        await("return flight lands on the Earth pad", () -> pilot.level().dimension() == Level.OVERWORLD
            && pilot.getVehicle() instanceof SkylarkEntity s && s.state() == SkylarkEntity.State.LANDED, 900, () -> {
            ship = (SkylarkEntity) pilot.getVehicle();
            note("landed at " + ship.blockPosition() + " (pad " + pad + "), fuel " + ship.fuel());
            check(ship.blockPosition().equals(pad), "back on the same pad");
            check(moon().getEntitiesOfClass(SkylarkEntity.class, new AABB(moonGround).inflate(200)).isEmpty(), "no copy left on the Moon");
            pilot.stopRiding();
            check(Breathing.air(pilot) == Breathing.Air.ATMOSPHERE, "home air");
        });

        await("Earth gravity restored", () -> !gravityModified(pilot), 40, () -> {
            note("hints seen: " + data(pilot).hints());
            loopComplete = true;
        });
    }

    private ServerPlayer visitorRef;
    private BlockPos nearestIce;

    /** Local positions of the airlock's doors (mirrors HabitatManager's constants). */
    private static final class HabitatManagerAccess {
        static final int[] OUTER = {2, 1, 4};
        static final int[] INNER = {2, 1, 0};
    }

    private BlockPos airlockDoor(int[] local) {
        return ModuleLayout.toWorld(airlock.type, airlock.rotation, airlock.min, local[0], local[1], local[2]);
    }

    private BlockPos roomCenter() {
        return ModuleLayout.toWorld(room.type, room.rotation, room.min, 4, 2, 4);
    }

    /** Right-clicks a door by hand. */
    private void useDoor(BlockPos pos) {
        ServerLevel level = pilot.serverLevel();
        BlockState state = level.getBlockState(pos);
        check(state.is(ModBlocks.AIRLOCK_DOOR), "airlock door at " + pos + ": " + state);
        hold(pilot, ModItems.PDA); // any non-block item in hand
        InteractionResult r = state.useWithoutItem(level, pilot, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
        check(r.consumesAction(), "door used: " + r);
    }

    void writeExpectations() {
        Properties p = new Properties();
        ServerLevel moon = moon();
        HabitatManager manager = HabitatManager.get(moon);
        p.setProperty("pad", pad.toShortString());
        p.setProperty("shipFuel", Integer.toString(ship.fuel()));
        p.setProperty("shipCondition", Integer.toString(ship.condition()));
        p.setProperty("cargo0", ship.cargo().getItem(0).getItem().toString() + "x" + ship.cargo().getItem(0).getCount());
        p.setProperty("modules", Integer.toString(manager.modules().size()));
        p.setProperty("room", Integer.toString(room.id));
        p.setProperty("airlock", Integer.toString(airlock.id));
        p.setProperty("roomMin", room.min.toShortString());
        p.setProperty("habitatOxygen", Integer.toString(manager.oxygen(manager.habitat(room))));
        p.setProperty("battery", batteryPos.toShortString());
        BatteryBlockEntity battery = (BatteryBlockEntity) moon.getBlockEntity(batteryPos);
        p.setProperty("batteryStored", Long.toString(battery == null ? -1 : battery.stored()));
        p.setProperty("discoveries", String.join(",", data(pilot).discoveries()));
        p.setProperty("oxygen", Integer.toString(Oxygen.total(pilot)));
        try (Writer w = Files.newBufferedWriter(EXPECT)) {
            p.store(w, "Starhaven self-test phase 1 state at save time");
        } catch (IOException e) {
            Starhaven.LOG.error("Could not write expectations", e);
        }
    }

    // ------------------------------------------------------------------ phase 2: after a restart

    Properties expect;

    static BlockPos parse(String s) {
        String[] a = s.split(",\\s*");
        return new BlockPos(Integer.parseInt(a[0].trim()), Integer.parseInt(a[1].trim()), Integer.parseInt(a[2].trim()));
    }

    private void planPhase2() {
        run("!phase 1 left its expectations", () -> {
            check(Files.exists(EXPECT), "run phase 1 first");
            expect = new Properties();
            try (Reader r = Files.newBufferedReader(EXPECT)) {
                expect.load(r);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });

        run("!the pilot rejoins with their progress", () -> {
            ServerLevel earth = level(Level.OVERWORLD);
            pilot = joinPilot(earth);
            check(pilot.level().dimension() == Level.OVERWORLD, "saved on Earth: " + pilot.level().dimension());
            PlayerData d = data(pilot);
            check(String.join(",", d.discoveries()).equals(expect.getProperty("discoveries")), "discoveries kept: " + d.discoveries());
            check(d.welcomed() && count(pilot, ModItems.PDA) == 1, "not welcomed twice: PDAs " + count(pilot, ModItems.PDA));
            check(Oxygen.wearsFullSuit(pilot), "still wearing the suit");
            check(Oxygen.total(pilot) == Integer.parseInt(expect.getProperty("oxygen")), "oxygen kept: " + Oxygen.total(pilot));
            check(count(pilot, ModItems.SCANNER) == 1 && count(pilot, ModItems.HABITAT_BUILDER) == 1, "tools kept");
        });

        run("load the launch pad", () -> force(level(Level.OVERWORLD), parse(expect.getProperty("pad")), 1, forcedEarth));
        await("the shuttle is on the pad with its fuel and cargo", () -> !level(Level.OVERWORLD)
            .getEntitiesOfClass(SkylarkEntity.class, new AABB(parse(expect.getProperty("pad"))).inflate(3)).isEmpty(), 400, () -> {
            List<SkylarkEntity> ships = level(Level.OVERWORLD).getEntitiesOfClass(SkylarkEntity.class,
                new AABB(parse(expect.getProperty("pad"))).inflate(3));
            check(ships.size() == 1, "exactly one shuttle: " + ships.size());
            SkylarkEntity s = ships.get(0);
            check(s.state() == SkylarkEntity.State.LANDED, "landed: " + s.state());
            check(s.fuel() == Integer.parseInt(expect.getProperty("shipFuel")), "fuel kept: " + s.fuel());
            String cargo = s.cargo().getItem(0).getItem().toString() + "x" + s.cargo().getItem(0).getCount();
            check(cargo.equals(expect.getProperty("cargo0")), "cargo kept: " + cargo);
            check(s.blockPosition().equals(parse(expect.getProperty("pad"))), "on the pad");
        });

        run("load the Moon base", () -> force(moon(), parse(expect.getProperty("roomMin")), 2, forcedMoon));
        await("the habitat, its air and its battery survived the restart",
            () -> moon().getBlockEntity(parse(expect.getProperty("battery"))) instanceof BatteryBlockEntity, 200, () -> {
                ServerLevel moon = moon();
                HabitatManager manager = HabitatManager.get(moon);
                check(manager.modules().size() == Integer.parseInt(expect.getProperty("modules")), "module count");
                HabitatModule r = manager.module(Integer.parseInt(expect.getProperty("room")));
                HabitatModule a = manager.module(Integer.parseInt(expect.getProperty("airlock")));
                check(r != null && r.type == ModuleType.ROOM && a != null && a.type == ModuleType.AIRLOCK, "modules kept");
                check(manager.habitat(r).contains(a), "still connected");
                int oxygen = manager.oxygen(manager.habitat(r));
                int saved = Integer.parseInt(expect.getProperty("habitatOxygen"));
                check(Math.abs(oxygen - saved) <= 10, "habitat oxygen kept: " + oxygen + " vs " + saved);
                check(HabitatManager.breathable(manager.status(moon, r)), "pressurised: " + manager.status(moon, r));
                long stored = ((BatteryBlockEntity) moon.getBlockEntity(parse(expect.getProperty("battery")))).stored();
                long savedCharge = Long.parseLong(expect.getProperty("batteryStored"));
                check(Math.abs(stored - savedCharge) <= 200, "battery charge kept: " + stored + " vs " + savedCharge);
                check(HabitatBuilder.isHull(moon.getBlockState(r.min)), "hull blocks kept");
                room = r;
                airlock = a;
            });

        run("the habitat is breathable again for the returning pilot", () -> {
            BlockPos c = roomCenter();
            moveTo(pilot, moon(), c.getX() + 0.5, c.getY() - 1, c.getZ() + 0.5, 0);
            check(Breathing.air(pilot) == Breathing.Air.HABITAT, "habitat air: " + Breathing.air(pilot));
        });

        run("a retired Emergency Recovery Beacon no longer teleports: it salvages into its parts", () -> {
            give(pilot, ModItems.EMERGENCY_BEACON, 1);
            int iron = count(pilot, Items.IRON_INGOT), pearls = count(pilot, Items.ENDER_PEARL);
            ItemStack beacon = hold(pilot, ModItems.EMERGENCY_BEACON);
            beacon.use(pilot.serverLevel(), pilot, InteractionHand.MAIN_HAND);
            check(pilot.level().dimension() == Planets.MOON_KEY, "still on the Moon: " + pilot.level().dimension());
            check(count(pilot, ModItems.EMERGENCY_BEACON) == 0, "beacon salvaged");
            check(count(pilot, Items.IRON_INGOT) == iron + 4 && count(pilot, Items.ENDER_PEARL) == pearls + 1, "its parts returned");
            check(com.starhaven.fabricator.FabricatorRecipes.byId("emergency_beacon").isEmpty(), "no recipe any more");
            // the salvage is the harness's own detour: take it back, so the later phases see the inventory they expect
            pilot.getInventory().clearOrCountMatchingItems(s -> s.is(Items.ENDER_PEARL), 1, pilot.inventoryMenu.getCraftSlots());
            pilot.getInventory().clearOrCountMatchingItems(s -> s.is(Items.IRON_INGOT), 4, pilot.inventoryMenu.getCraftSlots());
            pilot.getInventory().clearOrCountMatchingItems(s -> s.is(Items.REDSTONE), 2, pilot.inventoryMenu.getCraftSlots());
            // the harness brings the pilot home (phase 3 starts on Earth; the shuttle flight home was tested in phase 1)
            moveTo(pilot, level(Level.OVERWORLD), EARTH_BASE.getX() + 0.5, EARTH_BASE.getY(), EARTH_BASE.getZ() + 0.5, 0);
            check(!level(Level.OVERWORLD).getEntitiesOfClass(SkylarkEntity.class, new AABB(parse(expect.getProperty("pad"))).inflate(3)).isEmpty(),
                "the shuttle stays where it was");
        });
    }
}
