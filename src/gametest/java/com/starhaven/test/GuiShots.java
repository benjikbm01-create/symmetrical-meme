package com.starhaven.test;

import com.mojang.blaze3d.platform.NativeImage;
import com.starhaven.Starhaven;
import com.starhaven.client.ClientState;
import com.starhaven.client.galaxy.GalaxyScreen;
import com.starhaven.client.odyssey.OdysseyScreen;
import com.starhaven.client.screen.FabricatorScreen;
import com.starhaven.client.screen.NavigationScreen;
import com.starhaven.client.screen.OxygenGeneratorScreen;
import com.starhaven.client.screen.PdaScreen;
import com.starhaven.client.screen.ShipyardScreen;
import com.starhaven.client.settings.ClientSettings;
import com.starhaven.client.settings.HudEditorScreen;
import com.starhaven.client.settings.SettingsScreen;
import com.starhaven.client.ui.PseudoLocale;
import com.starhaven.client.ui.TextAudit;
import com.starhaven.client.ui.UiMenuScreen;
import com.starhaven.client.ui.UiNode;
import com.starhaven.client.ui.UiScreen;
import com.starhaven.fabricator.FabricatorRecipe;
import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.machine.DockingPortBlockEntity;
import com.starhaven.machine.OxygenGeneratorBlockEntity;
import com.starhaven.odyssey.OdysseyPanels;
import com.starhaven.odyssey.Odysseys;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModEntities;
import com.starhaven.registry.ModItems;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.space.Panels;
import com.starhaven.space.SpaceData;
import com.starhaven.space.VesselRecord;
import com.starhaven.space.Vessels;
import com.starhaven.world.Planets;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.InputType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Stage 7 GUI: real-client screenshots and the automated text check of every Starhaven screen
 * ({@code -Dstarhaven.guishot=true}, a {@code gui-shots} marker in the run directory, world {@code saves/gui};
 * {@code ./gradlew runGuiShots} under {@code xvfb-run -a -s "-screen 0 2560x1440x24"}; {@code -PguiOnly=shots|audit|pilot|modes}).
 *
 * <ol>
 * <li>Builds a stage on the Moon on the integrated server with the real code paths: a running Oxygen Generator, a
 * Fabricator with materials in the inventory, a Kestrel, a docking port with a docked Wayfarer (Vessels.create), a
 * shipyard console, every block whose block entity opens a menu, the 6I consoles, a rover, the player in a spacesuit,
 * and a commissioned Odyssey in Earth orbit (Odysseys.create, the ticked interior build).</li>
 * <li>Review screenshots of every screen at 1920x1080 GUI 3 and 1280x720 GUI 2, interaction states, the HUD and the
 * accessibility modes (larger text, high contrast, colour-blind palette).</li>
 * <li>The text check: every Starhaven screen (and the HUD) at every valid GUI scale of 854x480, 1280x720, 1920x1080
 * and 2560x1440, in English and in the +40 % pseudo-locale, then with each accessibility mode on at a few sizes; each
 * frame's text draws are checked by {@link TextAudit#analyse} against the rendered pixels and every interactive
 * framework widget must have narration. Results: {@code gui-audit-report.txt}; screenshots under {@code screenshots/audit/}.</li>
 * </ol>
 */
public final class GuiShots implements ClientModInitializer {

    private static final int[][] SIZES = {{854, 480}, {1280, 720}, {1920, 1080}, {2560, 1440}};
    private static final String TAG = "[guishot]";

    private static volatile BlockPos BASE = BlockPos.ZERO, GEN = BlockPos.ZERO, FAB = BlockPos.ZERO, DOCK = BlockPos.ZERO,
        CONSOLE = BlockPos.ZERO, FUSION = BlockPos.ZERO, HUB = BlockPos.ZERO, PROJECT = BlockPos.ZERO,
        ROOM_CONTROLLER = BlockPos.ZERO, SCIENCE_DESK = BlockPos.ZERO;
    private static volatile int KESTREL = -1, ROVER = -1, WAYFARER = -1, ODYSSEY = -1;
    /** One block per menu type that opens a container screen (filled on the server). */
    private static final Map<String, BlockPos> MENU_BLOCKS = new java.util.concurrent.ConcurrentHashMap<>();

    private record Step(BooleanSupplier ready, Runnable action, int delay) {}

    private final Deque<Step> steps = new ArrayDeque<>();
    private int wait, stuck, total;

    /** One screen of the check: how to open it and how to tell it is open ({@code null} screen: the HUD). */
    private record Case(String name, boolean pilot, Runnable open, Predicate<Screen> isOpen) {}

    /** An accessibility mode the check also runs in. */
    private enum Mode { NORMAL, LARGER, CONTRAST, COLOURBLIND }

    /** Violations per screen: "kind text" -> where it happened. */
    private final Map<String, Map<String, List<String>>> found = new TreeMap<>();
    private final Map<String, Integer> checks = new TreeMap<>();
    private final List<String> skipped = new ArrayList<>();

    @Override
    public void onInitializeClient() {
        if (!Boolean.getBoolean("starhaven.guishot") || !Files.exists(Path.of("gui-shots"))) return;
        TextAudit.enabled = true;
        plan();
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void then(int delay, BooleanSupplier ready, Runnable action) {
        steps.add(new Step(ready, action, delay));
    }

    private void tick(Minecraft mc) {
        if (mc.screen != null && mc.level == null) {
            String skip = net.minecraft.network.chat.Component.translatable("selectWorld.backupJoinSkipButton").getString();
            for (var child : mc.screen.children()) {
                if (child instanceof net.minecraft.client.gui.components.Button b && b.getMessage().getString().equals(skip)) {
                    b.onPress();
                    return;
                }
            }
        }
        mc.options.pauseOnLostFocus = false;
        if (mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen) mc.setScreen(null);
        if (++total > 20 * 60 * 150) {
            Starhaven.LOG.error("{} giving up after 150 minutes", TAG);
            writeReport();
            mc.stop();
        }
        if (steps.isEmpty()) return;
        Step step = steps.peek();
        if (!step.ready().getAsBoolean()) {
            if (++stuck > 400) {
                Starhaven.LOG.error("{} step never became ready; skipped", TAG);
                steps.poll();
                stuck = 0;
            }
            return;
        }
        stuck = 0;
        if (wait++ < step.delay()) return;
        wait = 0;
        steps.poll();
        try {
            step.action().run();
        } catch (Throwable t) {
            Starhaven.LOG.error("{} step failed", TAG, t);
        }
    }

    // ------------------------------------------------------------------ helpers

    private static Minecraft mc() {
        return Minecraft.getInstance();
    }

    private static void onServer(Consumer<ServerPlayer> action) {
        var server = mc().getSingleplayerServer();
        server.execute(() -> {
            try {
                action.accept(server.getPlayerList().getPlayers().getFirst());
            } catch (Throwable t) {
                Starhaven.LOG.error("{} server step failed", TAG, t);
            }
        });
    }

    private static boolean playing() {
        Minecraft mc = mc();
        return mc.player != null && mc.level != null && mc.getSingleplayerServer() != null;
    }

    private static boolean onMoon() {
        return playing() && mc().level.dimension().equals(Planets.MOON_KEY);
    }

    private static void window(int w, int h) {
        GLFW.glfwSetWindowSize(mc().getWindow().getWindow(), w, h);
    }

    private static boolean windowIs(int w, int h) {
        return mc().getWindow().getWidth() == w && mc().getWindow().getHeight() == h;
    }

    private static void guiScale(int scale) {
        mc().options.guiScale().set(scale);
        mc().resizeDisplay();
    }

    private static int actualScale() {
        return (int) mc().getWindow().getGuiScale();
    }

    /** The largest GUI scale vanilla allows for a window (320x240 GUI pixels at least). */
    private static int maxScale(int w, int h) {
        int s = 1;
        while (w / (s + 1) >= 320 && h / (s + 1) >= 240) s++;
        return s;
    }

    private static void mouseAt(double guiX, double guiY) {
        Minecraft mc = mc();
        double s = mc.getWindow().getGuiScale();
        try {
            var xf = net.minecraft.client.MouseHandler.class.getDeclaredField("xpos");
            var yf = net.minecraft.client.MouseHandler.class.getDeclaredField("ypos");
            xf.setAccessible(true);
            yf.setAccessible(true);
            xf.setDouble(mc.mouseHandler, guiX * s);
            yf.setDouble(mc.mouseHandler, guiY * s);
        } catch (ReflectiveOperationException e) {
            Starhaven.LOG.error("{} cannot move the mouse", TAG, e);
        }
    }

    private static void mouseAway() {
        mc().getToasts().clear();
        mc().setLastInputType(InputType.MOUSE);
        mouseAt(mc().getWindow().getGuiScaledWidth() - 1, mc().getWindow().getGuiScaledHeight() - 1);
    }

    private static volatile boolean bossBar;

    /** A vanilla boss bar for the player (the /bossbar command's kind), or none: the top-centre HUD must start below it. */
    private static void bossBar(boolean on) {
        if (bossBar == on) return;
        bossBar = on;
        onServer(p -> {
            var bars = p.server.getCustomBossEvents();
            var id = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("starhaven", "guishot");
            var bar = bars.get(id);
            if (on) {
                if (bar == null) bar = bars.create(id, net.minecraft.network.chat.Component.literal("A boss bar (test)"));
                bar.addPlayer(p);
            } else if (bar != null) {
                bar.removeAllPlayers();
                bars.remove(bar);
            }
        });
    }

    private static void close() {
        Minecraft mc = mc();
        bossBar(false);
        if (mc.player != null && mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) mc.player.closeContainer();
        else mc.setScreen(null);
    }

    private static void shot(String name) {
        Minecraft mc = mc();
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> Starhaven.LOG.info("{} {}", TAG, name));
    }

    /** Larger text: a node's GUI position is its position in the screen's own pixels times the screen's scale. */
    private static float screenScale() {
        Screen s = mc().screen;
        if (s == null) return 1f;
        return mc().getWindow().getGuiScaledWidth() / (float) Math.max(1, s.width);
    }

    @SuppressWarnings("unchecked")
    private static <T extends UiNode> T node(String id) {
        Screen s = mc().screen;
        var ui = s instanceof UiScreen u ? u.ui() : s instanceof UiMenuScreen<?> m ? m.ui() : null;
        return ui == null ? null : (T) ui.find(id);
    }

    private static void hover(String id) {
        UiNode n = node(id);
        if (n == null) {
            Starhaven.LOG.warn("{} no node {}", TAG, id);
            return;
        }
        mc().setLastInputType(InputType.MOUSE);
        float k = screenScale();
        mouseAt((n.x + n.w / 2.0) * k, (n.y + n.h / 2.0) * k);
    }

    /** Presses Tab (keyboard focus) the given number of times, as a player would. */
    private static void tabs(int n) {
        Screen s = mc().screen;
        if (s == null) return;
        mouseAway();
        mc().setLastInputType(InputType.KEYBOARD_TAB);
        for (int i = 0; i < n; i++) s.keyPressed(GLFW.GLFW_KEY_TAB, 0, 0);
        mc().setLastInputType(InputType.KEYBOARD_TAB);
    }

    private static boolean isGenerator(Screen s) {
        return s instanceof OxygenGeneratorScreen;
    }

    private static boolean isNav(Screen s) {
        return s instanceof NavigationScreen;
    }

    private static void mode(Mode m) {
        ClientSettings.setTextSteps(m == Mode.LARGER ? 1 : 0);
        ClientSettings.setHighContrast(m == Mode.CONTRAST);
        ClientSettings.setColourBlind(m == Mode.COLOURBLIND);
        ClientSettings.setReducedMotion(false);
    }

    // ------------------------------------------------------------------ the stage

    private void stage() {
        then(80, GuiShots::playing, () -> onServer(p -> {
            ServerLevel moon = p.server.getLevel(Planets.MOON_KEY);
            int x = 4000, z = 4000, y = 190;
            BASE = new BlockPos(x, y, z);
            moon.getChunk(x >> 4, z >> 4);
            // test harness only: the stage's chunks stay loaded while the player visits the vessels, so the Kestrel and
            // the rover keep their entity ids (a reload would give them new ones)
            for (int cx = -2; cx <= 2; cx++) for (int cz = -2; cz <= 2; cz++) moon.setChunkForced((x >> 4) + cx, (z >> 4) + cz, true);
            for (int dx = -22; dx <= 22; dx++) for (int dz = -22; dz <= 22; dz++) {
                moon.setBlock(new BlockPos(x + dx, y - 1, z + dz), Blocks.SMOOTH_STONE.defaultBlockState(), 2);
                for (int dy = 0; dy < 12; dy++) moon.setBlock(new BlockPos(x + dx, y + dy, z + dz), Blocks.AIR.defaultBlockState(), 2);
            }
            // a running Oxygen Generator: ice in the water slot, a charged battery and a storage tank touching it, a tank filling
            GEN = new BlockPos(x + 3, y, z - 3);
            moon.setBlockAndUpdate(GEN, ModBlocks.OXYGEN_GENERATOR.defaultBlockState());
            moon.setBlockAndUpdate(GEN.east(), ModBlocks.BATTERY.defaultBlockState());
            moon.setBlockAndUpdate(GEN.west(), ModBlocks.OXYGEN_STORAGE_TANK.defaultBlockState());
            if (moon.getBlockEntity(GEN.east()) instanceof BatteryBlockEntity b) b.setStored(b.capacity());
            if (moon.getBlockEntity(GEN) instanceof OxygenGeneratorBlockEntity gen) {
                gen.setItem(OxygenGeneratorBlockEntity.SLOT_WATER, new ItemStack(Items.ICE, 12));
                gen.setItem(OxygenGeneratorBlockEntity.SLOT_TANK, new ItemStack(ModItems.OXYGEN_TANK));
            }
            FAB = new BlockPos(x - 3, y, z - 3);
            moon.setBlockAndUpdate(FAB, ModBlocks.FABRICATOR.defaultBlockState());
            // a docking port with a Wayfarer docked on it, a shipyard console; a Kestrel on the ground with fuel
            DOCK = new BlockPos(x, y, z + 8);
            moon.setBlockAndUpdate(DOCK, ModBlocks.DOCKING_PORT.defaultBlockState().setValue(com.starhaven.block.MachineBlock.FACING, Direction.SOUTH));
            CONSOLE = new BlockPos(x - 4, y, z + 8);
            moon.setBlockAndUpdate(CONSOLE, ModBlocks.SHIPYARD_CONSOLE.defaultBlockState());
            if (moon.getBlockEntity(DOCK) instanceof DockingPortBlockEntity d) {
                var dock = d.ensureRegistered("Tranquility Pad");
                try {
                    VesselRecord v = Vessels.create(p.server, moon, dock, "Meridian", p);
                    v.upgrades.setItem(0, new ItemStack(ModItems.UPGRADE_DEEP_SPACE_DRIVE));
                    v.upgrades.setItem(1, new ItemStack(ModItems.UPGRADE_FUEL_POD));
                    v.fuel = v.stats().fuelCapacity() * 2 / 3;
                    v.energy = v.stats().energyCapacity() / 2;
                    v.oxygen = v.stats().oxygenCapacity();
                    WAYFARER = v.id;
                } catch (Throwable t) {
                    Starhaven.LOG.error("{} no Wayfarer: {}", TAG, t.toString());
                }
            }
            SkylarkEntity k = ModEntities.KESTREL.create(moon);
            k.moveTo(x + 14.5, y, z + 14.5, 180, 0);
            k.setFuel(1800);
            moon.addFreshEntity(k);
            KESTREL = k.getId();
            // the 6I consoles
            FUSION = new BlockPos(x + 8, y, z + 2);
            HUB = new BlockPos(x + 10, y, z + 2);
            PROJECT = new BlockPos(x + 12, y, z + 2);
            moon.setBlockAndUpdate(FUSION, com.starhaven.infra.InfraBlocks.FUSION_REACTOR.defaultBlockState());
            moon.setBlockAndUpdate(HUB, com.starhaven.infra.InfraBlocks.HUB_CONSOLE.defaultBlockState());
            moon.setBlockAndUpdate(PROJECT, com.starhaven.infra.InfraBlocks.PROJECT_CONSOLE.defaultBlockState());
            // Stage 7H: an Atmosphere Controller (no room around it: the "open" state) and a Science Desk
            ROOM_CONTROLLER = new BlockPos(x + 14, y, z + 2);
            SCIENCE_DESK = new BlockPos(x + 16, y, z + 2);
            moon.setBlockAndUpdate(ROOM_CONTROLLER, com.starhaven.construction.ConstructionBlocks.ATMOSPHERE_CONTROLLER.defaultBlockState());
            moon.setBlockAndUpdate(SCIENCE_DESK, com.starhaven.construction.ConstructionBlocks.SCIENCE_DESK.defaultBlockState());
            // every other block that opens a menu, one per menu type
            int slot = 0;
            for (Block b : BuiltInRegistries.BLOCK) {
                var id = BuiltInRegistries.BLOCK.getKey(b);
                if (!id.getNamespace().equals(Starhaven.MOD_ID) || !(b instanceof EntityBlock) || b == ModBlocks.OXYGEN_GENERATOR) continue;
                BlockPos at = new BlockPos(x - 18 + (slot % 12) * 3, y, z - 14 - (slot / 12) * 3);
                try {
                    moon.setBlockAndUpdate(at, b.defaultBlockState());
                    if (moon.getBlockEntity(at) instanceof MenuProvider mp) {
                        AbstractContainerMenu m = mp.createMenu(9999, p.getInventory(), p);
                        MenuType<?> type = m == null ? null : m.getType();
                        String key = type == null ? null : BuiltInRegistries.MENU.getKey(type).getPath();
                        if (key != null && !MENU_BLOCKS.containsKey(key)) {
                            MENU_BLOCKS.put(key, at);
                            slot++;
                            continue;
                        }
                    }
                } catch (Throwable t) {
                    Starhaven.LOG.info("{} {} cannot be placed here: {}", TAG, id, t.toString());
                }
                moon.setBlockAndUpdate(at, Blocks.AIR.defaultBlockState());
            }
            var rover = ModEntities.ROVER.create(moon);
            rover.moveTo(x - 10.5, y, z + 10.5, 90, 0);
            moon.addFreshEntity(rover);
            ROVER = rover.getId();
            // a commissioned Odyssey in Earth orbit (its interior builds over the next ticks)
            try {
                ServerLevel orbit = p.server.getLevel(Planets.EARTH_ORBIT_KEY);
                VesselRecord o = Odysseys.create(p.server, orbit, new Vec3(x + 400.5, Odysseys.PARK_Y, z + 0.5), 0, "Odyssey Aurora",
                    p.getUUID(), p.getGameProfile().getName());
                o.fuel = 30_000;
                o.energy = o.stats().energyCapacity();
                o.oxygen = o.oxygenCapacity();
                ODYSSEY = o.id;
            } catch (Throwable t) {
                Starhaven.LOG.error("{} no Odyssey: {}", TAG, t.toString());
            }
            SpaceData.get(p.server).touch();
            p.setGameMode(GameType.SURVIVAL);
            p.getAbilities().mayfly = true;
            p.getAbilities().flying = true;
            p.getAbilities().invulnerable = true;
            p.onUpdateAbilities();
            p.getInventory().clearContent();
            p.getInventory().add(new ItemStack(Items.IRON_INGOT, 40));
            p.getInventory().add(new ItemStack(Items.COPPER_INGOT, 24));
            p.getInventory().add(new ItemStack(Items.REDSTONE, 20));
            p.getInventory().add(new ItemStack(Items.GLASS, 16));
            p.getInventory().add(new ItemStack(Items.GOLD_INGOT, 6));
            p.getInventory().add(new ItemStack(ModItems.CIRCUIT_BOARD, 6));
            p.getInventory().add(new ItemStack(ModItems.WATER_CANISTER));
            p.getInventory().add(new ItemStack(ModItems.OXYGEN_TANK));
            p.getInventory().add(new ItemStack(ModItems.UPGRADE_ION_DRIVE));
            p.getInventory().add(new ItemStack(ModItems.STRUCTURAL_PANEL, 12));
            // a full spacesuit, so the HUD shows the suit's air and its time left
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SPACESUIT_HELMET));
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SPACESUIT_CHESTPLATE));
            p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
            p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
            p.teleportTo(moon, x + 3.5, y, z + 0.5, 180, 20);
            Starhaven.LOG.info("{} stage on the Moon at {}; menus {}; Wayfarer {}, Odyssey {}", TAG, BASE, MENU_BLOCKS.keySet(), WAYFARER, ODYSSEY);
        }));
        then(60, GuiShots::onMoon, () -> mc().options.hideGui = false);
        // wait (up to ~2.5 minutes) for the Odyssey's interior to finish building
        int[] waited = {0};
        then(1, () -> {
            var server = mc().getSingleplayerServer();
            VesselRecord o = ODYSSEY < 0 || server == null ? null : SpaceData.get(server).vessel(ODYSSEY);
            return o == null || o.interiorBuilt || ++waited[0] > 3000;
        }, () -> Starhaven.LOG.info("{} Odyssey interior ready after {} ticks", TAG, waited[0]));
    }

    /** Puts the player (on foot, on the Moon) beside a block, so the server's distance checks pass. */
    private static void near(ServerPlayer p, BlockPos at) {
        if (p.getVehicle() != null) p.stopRiding();
        p.teleportTo(p.server.getLevel(Planets.MOON_KEY), at.getX() + 0.5, at.getY(), at.getZ() + 2.5, 180, 20);
    }

    private static boolean aboard(ServerPlayer p, int vesselId) {
        VesselRecord v = Vessels.of(p);
        return v != null && v.id == vesselId;
    }

    private static void board(ServerPlayer p, int vesselId, boolean odyssey) {
        if (vesselId < 0 || aboard(p, vesselId)) return;
        if (p.getVehicle() != null) p.stopRiding();
        VesselRecord v = SpaceData.get(p.server).vessel(vesselId);
        if (v == null) return;
        if (odyssey) Odysseys.board(p, v);
        else Vessels.board(p, v);
    }

    /** Opens the generator's real menu from the server. */
    private static void openGenerator() {
        onServer(p -> {
            near(p, GEN);
            if (p.serverLevel().getBlockEntity(GEN) instanceof MenuProvider mp) p.openMenu(mp);
        });
    }

    private static void openFabricator() {
        onServer(p -> near(p, FAB));
        mc().execute(() -> {
            FabricatorScreen s = new FabricatorScreen(FAB);
            s.show(FabricatorRecipe.Category.ELECTRONICS, "oxygen_generator");
            mc().setScreen(s);
        });
    }

    /** Navigation from the Kestrel's pilot seat (the real panel data). */
    private static void openNav(NavigationScreen.Tab tab) {
        onServer(p -> {
            near(p, BASE.offset(14, 0, 12));
            Entity e = p.serverLevel().getEntity(KESTREL);
            if (e instanceof SkylarkEntity k && !k.hasPassenger(p)) p.startRiding(k, true);
            Panels.openShuttleNav(p);
        });
        pendingTab = tab;
    }

    private static NavigationScreen.Tab pendingTab = NavigationScreen.Tab.SOL;

    private static void applyTab() {
        if (mc().screen instanceof NavigationScreen nav && nav.tab() != pendingTab) nav.showTab(pendingTab);
    }

    // ------------------------------------------------------------------ every screen

    /** The cases to run: all, or those whose names start with one of {@code -PguiCases=a,b} (a re-check of a few screens). */
    private List<Case> cases() {
        if (System.getProperty("starhaven.guishot.only", "all").equals("wildlife")) {
            return allCases().stream().filter(c -> c.name().equals("menu_galley") || c.name().startsWith("discovery_log")).toList();
        }
        // Stage 7K: -PguiOnly=flight checks only the dock, its Pad trips page and Navigation
        if (System.getProperty("starhaven.guishot.only", "all").equals("flight")) {
            return allCases().stream().filter(c -> c.name().equals("pad") || c.name().equals("dock") || c.name().startsWith("navigation_")).toList();
        }
        String only = System.getProperty("starhaven.guishot.cases", "").trim();
        if (only.isEmpty()) return allCases();
        List<String> prefixes = List.of(only.split(","));
        return allCases().stream().filter(c -> prefixes.stream().anyMatch(p -> c.name().startsWith(p.trim()))).toList();
    }

    private List<Case> allCases() {
        List<Case> out = new ArrayList<>();
        out.add(new Case("oxygen_generator", true, GuiShots::openGenerator, GuiShots::isGenerator));
        out.add(new Case("fabricator", true, GuiShots::openFabricator, s -> s instanceof FabricatorScreen));
        for (NavigationScreen.Tab t : NavigationScreen.Tab.values()) {
            out.add(new Case("navigation_" + t.name().toLowerCase(), true, () -> openNav(t), GuiShots::isNav));
        }
        // container screens of every other machine (opened through the server, real menus)
        for (Map.Entry<String, BlockPos> e : new TreeMap<>(MENU_BLOCKS).entrySet()) {
            BlockPos at = e.getValue();
            out.add(new Case("menu_" + e.getKey(), false, () -> onServer(p -> {
                near(p, at);
                if (p.serverLevel().getBlockEntity(at) instanceof MenuProvider mp) p.openMenu(mp);
            }), s -> s instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>));
        }
        out.add(new Case("cockpit", false, () -> onServer(p -> {
            near(p, BASE.offset(14, 0, 12));
            if (p.serverLevel().getEntity(KESTREL) instanceof SkylarkEntity k) {
                if (!k.hasPassenger(p)) p.startRiding(k, true);
                p.openMenu(k);
            }
        }), s -> s instanceof com.starhaven.client.screen.CockpitScreen));
        out.add(new Case("vehicle_rover", false, () -> onServer(p -> {
            near(p, BASE.offset(-10, 0, 8));
            if (p.serverLevel().getEntity(ROVER) instanceof MenuProvider r) p.openMenu(r);
        }), s -> s instanceof com.starhaven.client.stage3.VehicleScreen));
        out.add(new Case("dock", false, () -> onServer(p -> {
            near(p, DOCK);
            Panels.openDock(p, DOCK);
        }), s -> s instanceof com.starhaven.client.screen.DockScreen));
        // Stage 7K: the Docking Port's "Pad trips" page (opened from the dock screen the server sends)
        out.add(new Case("pad", false, () -> onServer(p -> {
            near(p, DOCK);
            Panels.openDock(p, DOCK);
        }), s -> {
            if (s instanceof com.starhaven.client.screen.DockScreen d && d.data() != null) mc().setScreen(new com.starhaven.client.screen.PadScreen(d.data()));
            return s instanceof com.starhaven.client.screen.PadScreen;
        }));
        for (String tab : new String[]{"build", "ship", "engines"}) {
            out.add(new Case("shipyard_" + tab, false, () -> {
                ShipyardScreen.showTab(tab);
                onServer(p -> {
                    near(p, CONSOLE);
                    Panels.openShipyard(p, CONSOLE);
                });
            }, s -> s instanceof ShipyardScreen));
        }
        out.add(new Case("crew", false, () -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.starhaven.network.ModNetwork.PanelAction(
            Panels.CREW, new net.minecraft.nbt.CompoundTag(), "open", "")), s -> s instanceof com.starhaven.client.screen.CrewScreen));
        for (String which : new String[]{"fusion", "hub", "project"}) {
            out.add(new Case("infra_" + which, false, () -> onServer(p -> {
                BlockPos at = which.equals("fusion") ? FUSION : which.equals("hub") ? HUB : PROJECT;
                near(p, at);
                com.starhaven.infra.InfraPanels.open(p, at, which.equals("fusion") ? com.starhaven.infra.InfraPanels.FUSION
                    : which.equals("hub") ? com.starhaven.infra.InfraPanels.HUB : com.starhaven.infra.InfraPanels.PROJECT);
            }), s -> s instanceof com.starhaven.client.infra.InfraScreen));
        }
        for (String tab : new String[]{"guide", "handbook", "database", "blueprints", "planets", "map", "status"}) {
            out.add(new Case("pda_" + tab, false, () -> mc().setScreen(PdaScreen.tab(tab)), s -> s instanceof PdaScreen));
        }
        out.add(new Case("pda_handbook_search", false, () -> mc().setScreen(PdaScreen.handbook("oxygen")), s -> s instanceof PdaScreen));
        out.add(new Case("habitat_controller", false, () -> onServer(p -> {
            near(p, ROOM_CONTROLLER);
            com.starhaven.construction.HabitatPanels.open(p, ROOM_CONTROLLER);
        }), s -> s instanceof com.starhaven.client.habitat.HabitatScreen));
        out.add(new Case("habitat_desk", false, () -> onServer(p -> {
            near(p, SCIENCE_DESK);
            com.starhaven.construction.HabitatPanels.openDesk(p, SCIENCE_DESK, p.serverLevel().getBlockState(SCIENCE_DESK));
        }), s -> s instanceof com.starhaven.client.habitat.HabitatScreen));
        out.add(new Case("module_picker", false, () -> mc().setScreen(new com.starhaven.client.screen.ModulePickerScreen()),
            s -> s instanceof com.starhaven.client.screen.ModulePickerScreen));
        for (SettingsScreen.Tab t : SettingsScreen.Tab.values()) {
            out.add(new Case("settings_" + t.name().toLowerCase(), false, () -> mc().setScreen(new SettingsScreen(null, t)),
                s -> s instanceof SettingsScreen ss && ss.tab() == t));
        }
        out.add(new Case("hud_editor", false, () -> {
            HudEditorScreen.solo = false;
            mc().setScreen(new HudEditorScreen(null));
        }, s -> s instanceof HudEditorScreen && !HudEditorScreen.solo));
        // every HUD element by itself (its sample content where it has nothing to show), in its automatic place
        for (com.starhaven.client.hud.HudElement el : com.starhaven.client.hud.HudElement.values()) {
            out.add(new Case("hud_element_" + el.id(), false, () -> {
                HudEditorScreen.solo = true;
                HudEditorScreen s = new HudEditorScreen(null);
                s.select(el);
                mc().setScreen(s);
            }, s -> s instanceof HudEditorScreen && HudEditorScreen.solo));
        }
        out.add(new Case("galaxy_map", false, () -> mc().setScreen(new GalaxyScreen(null)), s -> s instanceof GalaxyScreen));
        out.add(new Case("beacon", false, () -> mc().setScreen(new com.starhaven.client.stage3.BeaconScreen(BASE, "Survey Beacon", 0)),
            s -> s instanceof com.starhaven.client.stage3.BeaconScreen));
        out.add(new Case("deck_map", false, () -> mc().setScreen(new com.starhaven.client.odyssey.DeckMapScreen()),
            s -> s instanceof com.starhaven.client.odyssey.DeckMapScreen));
        // the HUD on the Moon in a spacesuit: oxygen (time left), compass, a hint card (no screen open)
        out.add(new Case("hud_moon", false, () -> {
            onServer(p -> near(p, BASE));
            mc().execute(() -> {
                ClientState.hints.clear();
                ClientState.currentHint = "vacuum";
                ClientState.hintShownAt = mc().level.getGameTime() - 20;
            });
        }, s -> s == null));
        // the same with a vanilla boss bar showing: compass and hint card move down below it (minimaps keep the top left)
        out.add(new Case("hud_moon_bossbar", false, () -> {
            onServer(p -> near(p, BASE));
            bossBar(true);
            mc().execute(() -> {
                ClientState.hints.clear();
                ClientState.currentHint = "vacuum";
                ClientState.hintShownAt = mc().level.getGameTime() - 20;
            });
        }, s -> s == null));
        // aboard a vessel (a Wayfarer docked on the Moon): its helm's Navigation and its engineering console
        out.add(new Case("vessel_navigation", false, () -> onServer(p -> {
            board(p, WAYFARER, false);
            Panels.openHelm(p);
        }), GuiShots::isNav));
        out.add(new Case("vessel_engineering", false, () -> onServer(p -> {
            board(p, WAYFARER, false);
            Panels.openEngineering(p);
        }), s -> s instanceof com.starhaven.client.screen.EngineeringScreen));
        // aboard the commissioned Odyssey: every page of its consoles, and the deck map with "you are here"
        for (String page : new String[]{OdysseyPanels.BRIDGE, OdysseyPanels.ROLES, OdysseyPanels.REACTOR, OdysseyPanels.LIFE, OdysseyPanels.ENGINES}) {
            out.add(new Case("odyssey_" + page, false, () -> onServer(p -> {
                board(p, ODYSSEY, true);
                OdysseyPanels.open(p, page);
            }), s -> s instanceof OdysseyScreen os && !(s instanceof com.starhaven.client.infra.InfraScreen) && page.equals(os.data().getString("page"))));
        }
        out.add(new Case("odyssey_deck_map", false, () -> {
            onServer(p -> board(p, ODYSSEY, true));
            mc().execute(() -> mc().setScreen(null));
        }, s -> s instanceof com.starhaven.client.odyssey.DeckMapScreen));
        // Stage 7F: the Discovery Log, every category, plain and completionist (the Galley is "menu_galley" above)
        for (com.starhaven.wildlife.DiscoveryLog.Category cat : com.starhaven.wildlife.DiscoveryLog.Category.values()) {
            for (boolean all : new boolean[]{false, true}) {
                out.add(new Case("discovery_log_" + cat.name().toLowerCase() + (all ? "_all" : ""), false, () -> {
                    onServer(p -> {
                        for (String id : List.of("creature_mossback", "creature_scorchback", "seen_thornmaw", "seen_gloomstalker",
                            "found_sunpod_seeds", "found_skyblossom", "found_gloomwood_sapling", "landform_mars_hoodoos", "lunar_regolith",
                            "ruin_small_moon", "ruin_small_mars", "ruin_orbital_lunar_orbit")) {   // 7I: the Ruins page
                            com.starhaven.discovery.Discoveries.unlock(p, id);
                        }
                    });
                    var screen = new com.starhaven.client.wildlife.DiscoveryLogScreen(null);
                    mc().setScreen(screen);
                    screen.show(cat, all, "mossback");
                }, s -> s instanceof com.starhaven.client.wildlife.DiscoveryLogScreen));
            }
        }
        return out;
    }

    /** The cases that change worlds wait a little longer before they are checked. */
    private static int openDelay(Case c) {
        return c.name().startsWith("vessel_") || c.name().startsWith("odyssey_") ? 40 : c.name().startsWith("hud_moon") ? 30 : 3;
    }

    private static boolean ready(Case c) {
        if (c.name().equals("odyssey_deck_map")) return playing() && mc().level.dimension().equals(Planets.INTERIORS_KEY);
        if (c.name().startsWith("hud_moon")) return onMoon() && mc().screen == null;
        return c.isOpen().test(mc().screen);
    }

    /** After the case is ready: the deck map aboard opens once the interior is loaded. */
    private static void afterOpen(Case c) {
        if (c.name().equals("odyssey_deck_map")) mc().setScreen(new com.starhaven.client.odyssey.DeckMapScreen());
    }

    // ------------------------------------------------------------------ 1. review screenshots

    private void reviewShots() {
        String dir = "stage7_gui/";
        then(5, GuiShots::playing, () -> {
            try {
                Files.createDirectories(mc().gameDirectory.toPath().resolve("screenshots/stage7_gui"));
                Files.createDirectories(mc().gameDirectory.toPath().resolve("screenshots/audit"));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });
        for (int[] st : new int[][]{{1920, 1080, 3}, {1280, 720, 2}}) {
            int ww = st[0], wh = st[1], sc = st[2];
            String sfx = ww + "x" + wh + "_gui" + sc;
            then(5, GuiShots::playing, () -> window(ww, wh));
            then(15, () -> windowIs(ww, wh), () -> guiScale(sc));
            then(3, GuiShots::playing, () -> {
                List<Step> more = new ArrayList<>();
                for (Case c : cases()) addShot(more, c, dir + c.name() + "_" + sfx);
                // interaction states
                more.add(new Step(GuiShots::playing, () -> {
                    close();
                    openGenerator();
                }, 3));
                more.add(new Step(() -> isGenerator(mc().screen), () -> hover("toggle"), 20));
                more.add(new Step(GuiShots::playing, () -> shot(dir + "state_oxygen_generator_hover_switch_" + sfx), 4));
                more.add(new Step(() -> isGenerator(mc().screen), () -> tabs(1), 2));
                more.add(new Step(GuiShots::playing, () -> shot(dir + "state_oxygen_generator_keyboard_focus_" + sfx), 4));
                more.add(new Step(GuiShots::playing, () -> {
                    close();
                    mc().setScreen(PdaScreen.handbook("oxygen"));
                }, 3));
                more.add(new Step(() -> mc().screen instanceof PdaScreen, () -> hover("section_basics"), 10));
                more.add(new Step(GuiShots::playing, () -> shot(dir + "state_pda_handbook_hover_section_" + sfx), 4));
                more.add(new Step(GuiShots::playing, () -> {
                    close();
                    mc().setScreen(new HudEditorScreen(null));
                }, 3));
                more.add(new Step(() -> mc().screen instanceof HudEditorScreen, () -> {
                    if (mc().screen instanceof HudEditorScreen e) e.select(com.starhaven.client.hud.HudElement.COMPASS);
                    mouseAway();
                }, 6));
                more.add(new Step(GuiShots::playing, () -> shot(dir + "state_hud_editor_compass_" + sfx), 4));
                // accessibility modes on a few screens
                for (Mode m : new Mode[]{Mode.LARGER, Mode.CONTRAST, Mode.COLOURBLIND}) {
                    for (String name : new String[]{"oxygen_generator", "menu_arc_furnace", "pda_handbook_search", "settings_accessibility", "dock", "hud_moon"}) {
                        Case c = cases().stream().filter(k -> k.name().equals(name)).findFirst().orElse(null);
                        if (c == null) continue;
                        more.add(new Step(() -> true, () -> mode(m), 1));
                        addShot(more, c, dir + "a11y_" + m.name().toLowerCase() + "_" + name + "_" + sfx);
                    }
                }
                more.add(new Step(() -> true, () -> {
                    mode(Mode.NORMAL);
                    close();
                }, 2));
                List<Step> rest = new ArrayList<>(steps);
                steps.clear();
                steps.addAll(more);
                steps.addAll(rest);
            });
        }
    }

    private void addShot(List<Step> more, Case c, String name) {
        more.add(new Step(GuiShots::playing, () -> {
            close();
            c.open().run();
        }, openDelay(c)));
        more.add(new Step(() -> ready(c), () -> {
            afterOpen(c);
            applyTab();
            mouseAway();
        }, 10));
        more.add(new Step(() -> true, GuiShots::mouseAway, 3));
        more.add(new Step(() -> true, () -> {
            if (c.isOpen().test(mc().screen)) shot(name);
            else Starhaven.LOG.warn("{} {} did not open for its screenshot", TAG, c.name());
        }, c.name().startsWith("navigation_g") || c.name().startsWith("navigation_p") || c.name().equals("galaxy_map") ? 25 : 6));
    }

    // ------------------------------------------------------------------ 2. the text check

    private void audit(boolean pilotOnly, boolean modesOnly) {
        // warm-up: the first menu opened after the stage is built can take longer than a step waits
        then(20, GuiShots::onMoon, GuiShots::openGenerator);
        then(40, () -> isGenerator(mc().screen), GuiShots::close);
        if (!modesOnly) {
            for (boolean pseudo : new boolean[]{false, true}) {
                for (int[] size : SIZES) {
                    for (int scale = 1; scale <= maxScale(size[0], size[1]) && scale <= 4; scale++) {
                        auditCombo(size[0], size[1], scale, pseudo, Mode.NORMAL, pilotOnly);
                    }
                }
            }
        }
        if (!pilotOnly) {
            // the accessibility modes at a few common sizes (larger text also at a big window, where it has room)
            auditCombo(1920, 1080, 2, false, Mode.LARGER, false);
            auditCombo(2560, 1440, 3, false, Mode.LARGER, false);
            auditCombo(1280, 720, 2, true, Mode.LARGER, false);
            auditCombo(1920, 1080, 3, false, Mode.CONTRAST, false);
            auditCombo(1280, 720, 2, false, Mode.CONTRAST, false);
            auditCombo(1920, 1080, 3, false, Mode.COLOURBLIND, false);
        }
        then(5, () -> true, () -> {
            mode(Mode.NORMAL);
            PseudoLocale.enable(false);
            writeReport();
            Starhaven.LOG.info("{} done", TAG);
            mc().stop();
        });
    }

    private void auditCombo(int ww, int wh, int sc, boolean pseudo, Mode mode, boolean pilotOnly) {
        String combo = ww + "x" + wh + "_gui" + sc + (pseudo ? "_pseudo" : "") + (mode == Mode.NORMAL ? "" : "_" + mode.name().toLowerCase());
        then(5, GuiShots::playing, () -> {
            window(ww, wh);
            mode(mode);
            PseudoLocale.enable(pseudo);
            Starhaven.LOG.info("{} combo {}", TAG, combo);
        });
        then(15, () -> windowIs(ww, wh), () -> guiScale(sc));
        // every case is added lazily: the menu blocks are known once the stage exists
        then(3, GuiShots::playing, () -> {
            List<Step> more = new ArrayList<>();
            for (Case c : cases()) {
                if (pilotOnly && !c.pilot()) continue;
                more.add(new Step(GuiShots::playing, () -> {
                    close();
                    c.open().run();
                }, openDelay(c)));
                more.add(new Step(() -> ready(c), () -> {
                    afterOpen(c);
                    applyTab();
                    mc().getToasts().clear();   // advancement toasts are not part of the screen
                    mouseAway();
                }, 8));
                // opening a screen re-centres the cursor (a GLFW event that arrives a frame later): move it away again
                more.add(new Step(() -> true, GuiShots::mouseAway, 3));
                more.add(new Step(() -> true, () -> capture(c, combo, sc, pseudo),
                    c.name().startsWith("navigation_g") || c.name().startsWith("navigation_p") || c.name().equals("galaxy_map") ? 25 : 4));
            }
            more.add(new Step(() -> true, GuiShots::close, 2));
            List<Step> rest = new ArrayList<>(steps);
            steps.clear();
            steps.addAll(more);
            steps.addAll(rest);
        });
    }

    /** Checks the last rendered frame of the open screen (or the HUD) and saves its screenshot. */
    private void capture(Case c, String combo, int scale, boolean pseudo) {
        Minecraft mc = mc();
        if (!c.isOpen().test(mc.screen)) {
            skipped.add(c.name() + " @ " + combo + " (did not open)");
            return;
        }
        if (actualScale() != scale) return;
        if (mc.screen instanceof NavigationScreen nav && c.name().startsWith("navigation_") && nav.tab() != pendingTab) {
            skipped.add(c.name() + " @ " + combo + " (tab not shown)");
            return;
        }
        List<TextAudit.Draw> draws = TextAudit.lastDraws();
        List<int[]> boxes = TextAudit.lastBoxes();
        NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());
        if (image.getWidth() != mc.getWindow().getWidth() || image.getHeight() != mc.getWindow().getHeight()) {
            skipped.add(c.name() + " @ " + combo + " (framebuffer still resizing)");
            image.close();
            return;
        }
        try {
            List<TextAudit.Violation> v = new ArrayList<>(TextAudit.analyse(draws, boxes, image, scale,
                mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight()));
            // every widget of a framework screen says something to the narrator
            var ui = mc.screen instanceof UiScreen u ? u.ui() : mc.screen instanceof UiMenuScreen<?> m ? m.ui() : null;
            if (ui != null) {
                for (UiNode n : ui.nodes()) {
                    if (n.interactive() && (n.narration() == null || n.narration().getString().isBlank())) {
                        v.add(new TextAudit.Violation("NARRATION", n.getClass().getSimpleName() + (n.id() == null ? "" : "#" + n.id()), "no narration"));
                    }
                }
            }
            if (ui == null && mc.screen != null && !mc.screen.getClass().getName().startsWith("net.minecraft")) v.add(new TextAudit.Violation("LEGACY", mc.screen.getClass().getSimpleName(), "not a framework screen"));
            if (mc.screen == null && draws.isEmpty()) v.add(new TextAudit.Violation("EMPTY", c.name(), "no HUD text recorded"));
            checks.merge(c.name(), 1, Integer::sum);
            for (TextAudit.Violation x : v) {
                found.computeIfAbsent(c.name(), k -> new TreeMap<>()).computeIfAbsent(x.kind() + " \"" + x.text() + "\"", k -> new ArrayList<>())
                    .add(combo + ": " + x.detail());
            }
            Starhaven.LOG.info("{} {} @ {}: {} text draws, {} violations", TAG, c.name(), combo, draws.size(), v.size());
            for (TextAudit.Violation x : v) Starhaven.LOG.info("{}   {}", TAG, x);
            if (!pseudo || combo.contains("854x480")) {
                Path out = mc.gameDirectory.toPath().resolve("screenshots/audit/" + c.name() + "_" + combo + ".png");
                Files.createDirectories(out.getParent());
                image.writeToFile(out);
            }
        } catch (Exception e) {
            Starhaven.LOG.error("{} capture failed for {}", TAG, c.name(), e);
        } finally {
            image.close();
        }
    }

    private void writeReport() {
        StringBuilder sb = new StringBuilder();
        sb.append("Stage 7 GUI text check (TextAudit) — real client, ").append(java.time.LocalDateTime.now()).append('\n');
        sb.append("Window sizes: 854x480, 1280x720, 1920x1080, 2560x1440; GUI scales 1-4 where vanilla allows them; en_us + pseudo-locale (+40 %);\n");
        sb.append("then larger text (1920x1080 GUI 2, 2560x1440 GUI 3, 1280x720 GUI 2 pseudo), high contrast (1920x1080 GUI 3, 1280x720 GUI 2) and\n");
        sb.append("the colour-blind palette (1920x1080 GUI 3).\n");
        sb.append("Rules: OVERFLOW (ink outside its box), CLIPPED (glyphs cut by a clip area), OVERLAP (text on text), CONTRAST (< 4.5:1 measured on the pixels),\n");
        sb.append("SMALL (below the vanilla font size), CUT_NO_TOOLTIP (shortened, no tooltip), NARRATION (interactive widget without narration),\n");
        sb.append("LEGACY (a screen not built with the framework), EMPTY (the HUD case recorded no text).\n\n");
        int all = 0, frames = 0;
        for (var e : checks.entrySet()) {
            Map<String, List<String>> v = found.getOrDefault(e.getKey(), Map.of());
            int n = v.values().stream().mapToInt(List::size).sum();
            all += n;
            frames += e.getValue();
            sb.append(String.format("%-34s checks %3d  violations %4d  (distinct %d)%n", e.getKey(), e.getValue(), n, v.size()));
        }
        sb.append("\nFRAMES CHECKED: ").append(frames).append("   TOTAL VIOLATIONS: ").append(all).append("\n\n");
        for (var e : found.entrySet()) {
            sb.append("== ").append(e.getKey()).append('\n');
            for (var v : e.getValue().entrySet()) {
                sb.append("  ").append(v.getKey()).append("  x").append(v.getValue().size()).append('\n');
                for (int i = 0; i < Math.min(3, v.getValue().size()); i++) sb.append("      ").append(v.getValue().get(i)).append('\n');
            }
        }
        if (!skipped.isEmpty()) {
            sb.append("\nNot opened:\n");
            for (String s : skipped) sb.append("  ").append(s).append('\n');
        }
        try {
            Files.writeString(mc().gameDirectory.toPath().resolve("gui-audit-report.txt"), sb.toString());
        } catch (IOException e) {
            Starhaven.LOG.error("{} cannot write the report", TAG, e);
        }
        Starhaven.LOG.info("{} report written: {} screens, {} frames, {} violations", TAG, checks.size(), frames, all);
    }

    private void plan() {
        stage();
        String only = System.getProperty("starhaven.guishot.only", "all");
        if (only.equals("all") || only.equals("shots")) reviewShots();
        if (only.equals("shots")) then(5, () -> true, () -> mc().stop());
        // Stage 7F: -PguiOnly=wildlife checks only the Galley and the Discovery Log (see cases())
        else audit(only.equals("pilot"), only.equals("modes"));
    }
}
