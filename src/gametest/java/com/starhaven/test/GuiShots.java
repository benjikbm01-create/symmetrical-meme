package com.starhaven.test;

import com.mojang.blaze3d.platform.NativeImage;
import com.starhaven.Starhaven;
import com.starhaven.client.galaxy.GalaxyMapScreen;
import com.starhaven.client.screen.FabricatorScreen;
import com.starhaven.client.screen.NavigationScreen;
import com.starhaven.client.screen.OxygenGeneratorScreen;
import com.starhaven.client.screen.PdaScreen;
import com.starhaven.client.ui.PseudoLocale;
import com.starhaven.client.ui.TextAudit;
import com.starhaven.client.ui.UiButton;
import com.starhaven.client.ui.UiMenuScreen;
import com.starhaven.client.ui.UiNode;
import com.starhaven.client.ui.UiScreen;
import com.starhaven.fabricator.FabricatorRecipe;
import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.machine.DockingPortBlockEntity;
import com.starhaven.machine.OxygenGeneratorBlockEntity;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModEntities;
import com.starhaven.registry.ModItems;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.space.Panels;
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
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Stage 7 GUI pilot: real-client screenshots and the automated text check ({@code -Dstarhaven.guishot=true}, a
 * {@code gui-shots} marker in the run directory, world {@code saves/gui}; {@code ./gradlew runGuiShots} under
 * {@code xvfb-run -a -s "-screen 0 2560x1440x24"}).
 *
 * <ol>
 * <li>Builds a stage on the Moon on the integrated server with the real code paths: a running Oxygen Generator (ice in
 * its water slot, a battery, a storage tank, a tank filling), a Fabricator with materials in the inventory, a Kestrel
 * with the player in the pilot seat, a docking port, a shipyard console, every block whose block entity opens a menu,
 * the Fusion Reactor / Hub / Project consoles, a rover.</li>
 * <li>Pilot screenshots (Oxygen Generator, Fabricator, Navigation Sol/Galaxy/Plan) at 1280x720 and 1920x1080, GUI scales
 * 1-4, plus hover, pressed and keyboard-focus states.</li>
 * <li>The text check: every Starhaven screen at every valid GUI scale of 854x480, 1280x720, 1920x1080 and 2560x1440, in
 * English and in the +40 % pseudo-locale; each frame's text draws are checked by {@link TextAudit#analyse} against the
 * rendered pixels (overflow, clipped glyphs, overlap, contrast below AA, scaled-down text) and every interactive
 * framework widget must have narration. Results: {@code gui-audit-report.txt}; screenshots under
 * {@code screenshots/audit/}.</li>
 * </ol>
 */
public final class GuiShots implements ClientModInitializer {

    private static final int[][] SIZES = {{854, 480}, {1280, 720}, {1920, 1080}, {2560, 1440}};
    private static final String TAG = "[guishot]";

    private static volatile BlockPos BASE = BlockPos.ZERO, GEN = BlockPos.ZERO, FAB = BlockPos.ZERO, DOCK = BlockPos.ZERO,
        CONSOLE = BlockPos.ZERO, FUSION = BlockPos.ZERO, HUB = BlockPos.ZERO, PROJECT = BlockPos.ZERO,
        ROOM_CONTROLLER = BlockPos.ZERO, SCIENCE_DESK = BlockPos.ZERO;
    private static volatile int KESTREL = -1, ROVER = -1;
    /** One block per menu type that opens a container screen (filled on the server). */
    private static final Map<String, BlockPos> MENU_BLOCKS = new java.util.concurrent.ConcurrentHashMap<>();

    private record Step(BooleanSupplier ready, Runnable action, int delay) {}

    private final Deque<Step> steps = new ArrayDeque<>();
    private int wait, stuck, total;

    /** One screen of the check: how to open it and how to tell it is open. */
    private record Case(String name, boolean pilot, Runnable open, Predicate<Screen> isOpen) {}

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
        if (++total > 20 * 60 * 75) {
            Starhaven.LOG.error("{} giving up after 75 minutes", TAG);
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

    private static void close() {
        Minecraft mc = mc();
        if (mc.player != null && mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) mc.player.closeContainer();
        else mc.setScreen(null);
    }

    private static void shot(String name) {
        Minecraft mc = mc();
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> Starhaven.LOG.info("{} {}", TAG, name));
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
        mouseAt(n.x + n.w / 2.0, n.y + n.h / 2.0);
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

    // ------------------------------------------------------------------ the stage

    private void stage() {
        then(80, GuiShots::playing, () -> onServer(p -> {
            ServerLevel moon = p.server.getLevel(Planets.MOON_KEY);
            int x = 4000, z = 4000, y = 190;
            BASE = new BlockPos(x, y, z);
            moon.getChunk(x >> 4, z >> 4);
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
            // a docking port and a shipyard console; a Kestrel on the pad with fuel
            DOCK = new BlockPos(x, y, z + 8);
            moon.setBlockAndUpdate(DOCK, ModBlocks.DOCKING_PORT.defaultBlockState().setValue(com.starhaven.block.MachineBlock.FACING, Direction.SOUTH));
            if (moon.getBlockEntity(DOCK) instanceof DockingPortBlockEntity d) d.ensureRegistered("Tranquility Pad");
            CONSOLE = new BlockPos(x - 4, y, z + 8);
            moon.setBlockAndUpdate(CONSOLE, ModBlocks.SHIPYARD_CONSOLE.defaultBlockState());
            SkylarkEntity k = ModEntities.KESTREL.create(moon);
            k.moveTo(x + 0.5, y, z + 14.5, 180, 0);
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
            p.teleportTo(moon, x + 3.5, y, z + 0.5, 180, 20);
            Starhaven.LOG.info("{} stage on the Moon at {}; menus {}", TAG, BASE, MENU_BLOCKS.keySet());
        }));
        then(60, GuiShots::onMoon, () -> mc().options.hideGui = false);
    }

    /** Puts the player (on foot) beside a block, so the server's distance checks pass. */
    private static void near(ServerPlayer p, BlockPos at) {
        if (p.getVehicle() != null) p.stopRiding();
        p.teleportTo(p.serverLevel(), at.getX() + 0.5, at.getY(), at.getZ() + 2.5, 180, 20);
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

    // ------------------------------------------------------------------ 1. pilot screenshots for review

    private void pilotShots() {
        String dir = "stage7_gui/";
        then(5, GuiShots::onMoon, () -> {
            try {
                Files.createDirectories(mc().gameDirectory.toPath().resolve("screenshots/stage7_gui"));
                Files.createDirectories(mc().gameDirectory.toPath().resolve("screenshots/audit"));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        });
        for (int[] size : new int[][]{{1280, 720}, {1920, 1080}}) {
            int ww = size[0], wh = size[1];
            then(5, GuiShots::onMoon, () -> window(ww, wh));
            for (int scale = 1; scale <= 4; scale++) {
                int sc = scale;
                String sfx = ww + "x" + wh + "_gui" + sc;
                then(15, () -> windowIs(ww, wh), () -> guiScale(sc));
                then(5, GuiShots::onMoon, () -> {
                    if (actualScale() != sc) Starhaven.LOG.info("{} {}x{} cannot use GUI scale {} (vanilla allows up to {})", TAG, ww, wh, sc, actualScale());
                });
                // Oxygen Generator
                then(5, () -> windowIs(ww, wh), GuiShots::openGenerator);
                then(20, () -> isGenerator(mc().screen), GuiShots::mouseAway);
                then(4, GuiShots::onMoon, () -> {
                    if (actualScale() == sc) shot(dir + "oxygen_generator_" + sfx);
                });
                then(2, GuiShots::onMoon, GuiShots::close);
                // Fabricator
                then(5, GuiShots::onMoon, GuiShots::openFabricator);
                then(10, () -> mc().screen instanceof FabricatorScreen, GuiShots::mouseAway);
                then(4, GuiShots::onMoon, () -> {
                    if (actualScale() == sc) shot(dir + "fabricator_" + sfx);
                });
                then(2, GuiShots::onMoon, GuiShots::close);
                // Navigation: Sol, Galaxy, Plan
                for (NavigationScreen.Tab t : NavigationScreen.Tab.values()) {
                    then(5, GuiShots::onMoon, () -> openNav(t));
                    then(15, () -> isNav(mc().screen), () -> {
                        applyTab();
                        mouseAway();
                    });
                    then(t == NavigationScreen.Tab.SOL ? 4 : 30, () -> isNav(mc().screen), () -> {
                        if (actualScale() == sc) shot(dir + "navigation_" + t.name().toLowerCase() + "_" + sfx);
                    });
                }
                then(2, GuiShots::onMoon, GuiShots::close);
            }
        }
        // interaction states at 1920x1080, GUI scale 3 (and 1280x720 scale 2)
        for (int[] st : new int[][]{{1920, 1080, 3}, {1280, 720, 2}}) {
            int ww = st[0], wh = st[1], sc = st[2];
            String sfx = ww + "x" + wh + "_gui" + sc;
            then(5, GuiShots::onMoon, () -> window(ww, wh));
            then(15, () -> windowIs(ww, wh), () -> guiScale(sc));
            then(5, GuiShots::onMoon, GuiShots::openGenerator);
            then(20, () -> isGenerator(mc().screen), () -> hover("toggle"));
            then(4, GuiShots::onMoon, () -> shot(dir + "state_oxygen_generator_hover_switch_" + sfx));
            then(2, () -> isGenerator(mc().screen), () -> tabs(1));
            then(4, GuiShots::onMoon, () -> shot(dir + "state_oxygen_generator_keyboard_focus_" + sfx));
            then(2, GuiShots::onMoon, GuiShots::close);
            then(5, GuiShots::onMoon, GuiShots::openFabricator);
            then(10, () -> mc().screen instanceof FabricatorScreen, () -> hover("craft"));
            then(4, GuiShots::onMoon, () -> shot(dir + "state_fabricator_hover_fabricate_" + sfx));
            then(2, () -> mc().screen instanceof FabricatorScreen, () -> {
                UiButton b = node("craft");
                if (b != null) b.showPressed(40);
            });
            then(1, GuiShots::onMoon, () -> shot(dir + "state_fabricator_pressed_fabricate_" + sfx));
            then(2, () -> mc().screen instanceof FabricatorScreen, () -> tabs(3));
            then(4, GuiShots::onMoon, () -> shot(dir + "state_fabricator_keyboard_focus_" + sfx));
            then(2, () -> mc().screen instanceof FabricatorScreen, () -> hover("cat_SPACECRAFT"));
            then(4, GuiShots::onMoon, () -> shot(dir + "state_fabricator_tooltip_category_" + sfx));
            then(2, GuiShots::onMoon, GuiShots::close);
            then(5, GuiShots::onMoon, () -> openNav(NavigationScreen.Tab.SOL));
            then(15, () -> isNav(mc().screen), () -> hover("launch"));
            then(4, GuiShots::onMoon, () -> shot(dir + "state_navigation_hover_launch_" + sfx));
            then(2, () -> isNav(mc().screen), () -> {
                UiNode map = node("map");
                if (map != null) {
                    mc().setLastInputType(InputType.MOUSE);
                    mouseAt(map.x + map.w * 0.33, map.y + map.h * 0.62);
                }
            });
            then(4, GuiShots::onMoon, () -> shot(dir + "state_navigation_hover_map_" + sfx));
            then(2, () -> isNav(mc().screen), () -> tabs(5));
            then(4, GuiShots::onMoon, () -> shot(dir + "state_navigation_keyboard_focus_" + sfx));
            then(2, GuiShots::onMoon, GuiShots::close);
        }
    }

    // ------------------------------------------------------------------ 2. the text check

    private List<Case> cases() {
        List<Case> out = new ArrayList<>();
        out.add(new Case("oxygen_generator", true, GuiShots::openGenerator, GuiShots::isGenerator));
        out.add(new Case("fabricator", true, GuiShots::openFabricator, s -> s instanceof FabricatorScreen));
        for (NavigationScreen.Tab t : NavigationScreen.Tab.values()) {
            out.add(new Case("navigation_" + t.name().toLowerCase(), true, () -> openNav(t), s -> s instanceof NavigationScreen));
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
            if (p.serverLevel().getEntity(KESTREL) instanceof SkylarkEntity k) {
                if (!k.hasPassenger(p)) p.startRiding(k, true);
                p.openMenu(k);
            }
        }), s -> s instanceof com.starhaven.client.screen.CockpitScreen));
        out.add(new Case("vehicle_rover", false, () -> onServer(p -> {
            if (p.getVehicle() != null) p.stopRiding();
            near(p, BASE.offset(-10, 0, 13));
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
            if (s instanceof com.starhaven.client.screen.DockScreen d && d.panelData() != null) mc().setScreen(new com.starhaven.client.screen.PadScreen(d.panelData()));
            return s instanceof com.starhaven.client.screen.PadScreen;
        }));
        out.add(new Case("shipyard", false, () -> onServer(p -> {
            near(p, CONSOLE);
            Panels.openShipyard(p, CONSOLE);
        }), s -> s instanceof com.starhaven.client.screen.ShipyardScreen));
        out.add(new Case("crew", false, () -> net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(new com.starhaven.network.ModNetwork.PanelAction(
            Panels.CREW, new net.minecraft.nbt.CompoundTag(), "open", "")), s -> s instanceof com.starhaven.client.screen.CrewScreen));
        out.add(new Case("infra_fusion", false, () -> onServer(p -> {
            near(p, FUSION);
            com.starhaven.infra.InfraPanels.open(p, FUSION, com.starhaven.infra.InfraPanels.FUSION);
        }),
            s -> s instanceof com.starhaven.client.infra.InfraScreen));
        out.add(new Case("infra_hub", false, () -> onServer(p -> {
            near(p, HUB);
            com.starhaven.infra.InfraPanels.open(p, HUB, com.starhaven.infra.InfraPanels.HUB);
        }),
            s -> s instanceof com.starhaven.client.infra.InfraScreen));
        out.add(new Case("infra_project", false, () -> onServer(p -> {
            near(p, PROJECT);
            com.starhaven.infra.InfraPanels.open(p, PROJECT, com.starhaven.infra.InfraPanels.PROJECT);
        }),
            s -> s instanceof com.starhaven.client.infra.InfraScreen));
        out.add(new Case("habitat_controller", false, () -> onServer(p -> {
            near(p, ROOM_CONTROLLER);
            com.starhaven.construction.HabitatPanels.open(p, ROOM_CONTROLLER);
        }), s -> s instanceof com.starhaven.client.habitat.HabitatScreen));
        out.add(new Case("habitat_desk", false, () -> onServer(p -> {
            near(p, SCIENCE_DESK);
            com.starhaven.construction.HabitatPanels.openDesk(p, SCIENCE_DESK, p.serverLevel().getBlockState(SCIENCE_DESK));
        }), s -> s instanceof com.starhaven.client.habitat.HabitatScreen));
        out.add(new Case("pda", false, () -> mc().setScreen(new PdaScreen()), s -> s instanceof PdaScreen));
        out.add(new Case("pda_map", false, () -> mc().setScreen(PdaScreen.map()), s -> s instanceof PdaScreen));
        out.add(new Case("module_picker", false, () -> mc().setScreen(new com.starhaven.client.screen.ModulePickerScreen()),
            s -> s instanceof com.starhaven.client.screen.ModulePickerScreen));
        out.add(new Case("audio_settings", false, () -> mc().setScreen(new com.starhaven.client.audio.AudioSettingsScreen(null)),
            s -> s instanceof com.starhaven.client.audio.AudioSettingsScreen));
        out.add(new Case("galaxy_map", false, () -> mc().setScreen(new GalaxyMapScreen(null)), s -> s instanceof GalaxyMapScreen));
        out.add(new Case("beacon", false, () -> mc().setScreen(new com.starhaven.client.stage3.BeaconScreen(BASE, "Survey Beacon", 0)),
            s -> s instanceof com.starhaven.client.stage3.BeaconScreen));
        out.add(new Case("deck_map", false, () -> mc().setScreen(new com.starhaven.client.odyssey.DeckMapScreen()),
            s -> s instanceof com.starhaven.client.odyssey.DeckMapScreen));
        // Stage 7F: the Discovery Log, every category, plain and completionist (the Galley is "menu_galley" above)
        for (com.starhaven.wildlife.DiscoveryLog.Category cat : com.starhaven.wildlife.DiscoveryLog.Category.values()) {
            for (boolean all : new boolean[]{false, true}) {
                out.add(new Case("discovery_log_" + cat.name().toLowerCase() + (all ? "_all" : ""), false, () -> {
                    onServer(p -> {
                        for (String id : List.of("creature_mossback", "creature_scorchback", "seen_thornmaw", "seen_gloomstalker",
                            "found_sunpod_seeds", "found_skyblossom", "found_gloomwood_sapling", "landform_mars_hoodoos", "lunar_regolith")) {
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

    private void audit(boolean pilotOnly) {
        audit(c -> !pilotOnly || c.pilot());
    }

    /** Stage 7F: {@code -PguiOnly=wildlife} checks only the Galley and the Discovery Log. */
    private void audit(Predicate<Case> which) {
        // warm-up: the first menu opened after the stage is built can take longer than a step waits
        then(20, GuiShots::onMoon, GuiShots::openGenerator);
        then(40, () -> isGenerator(mc().screen), GuiShots::close);
        for (boolean pseudo : new boolean[]{false, true}) {
            then(5, GuiShots::onMoon, () -> {
                PseudoLocale.enable(pseudo);
                Starhaven.LOG.info("{} locale: {}", TAG, pseudo ? "pseudo (+40 %)" : "en_us");
            });
            for (int[] size : SIZES) {
                int ww = size[0], wh = size[1];
                then(5, GuiShots::onMoon, () -> window(ww, wh));
                for (int scale = 1; scale <= maxScale(ww, wh) && scale <= 4; scale++) {
                    int sc = scale;
                    String combo = ww + "x" + wh + "_gui" + sc + (pseudo ? "_pseudo" : "");
                    then(15, () -> windowIs(ww, wh), () -> guiScale(sc));
                    // every case is added lazily: the menu blocks are known once the stage exists
                    then(3, GuiShots::onMoon, () -> {
                        List<Step> more = new ArrayList<>();
                        for (Case c : cases()) {
                            if (!which.test(c)) continue;
                            more.add(new Step(GuiShots::onMoon, () -> {
                                close();
                                c.open().run();
                            }, 3));
                            more.add(new Step(() -> mc().screen != null && c.isOpen().test(mc().screen), () -> {
                                applyTab();
                                mc().getToasts().clear();   // advancement toasts are not part of the screen
                                mouseAway();
                            }, 8));
                            // opening a screen re-centres the cursor (a GLFW event that arrives a frame later): move it away again
                            more.add(new Step(() -> true, GuiShots::mouseAway, 3));
                            more.add(new Step(() -> true, () -> capture(c, combo, sc, pseudo), c.name().startsWith("navigation_g") || c.name().startsWith("navigation_p") ? 25 : 4));
                        }
                        more.add(new Step(() -> true, GuiShots::close, 2));
                        List<Step> rest = new ArrayList<>(steps);
                        steps.clear();
                        steps.addAll(more);
                        steps.addAll(rest);
                    });
                }
            }
        }
        then(5, () -> true, () -> {
            PseudoLocale.enable(false);
            writeReport();
            Starhaven.LOG.info("{} done", TAG);
            mc().stop();
        });
    }

    /** Checks the last rendered frame of the open screen and saves its screenshot. */
    private void capture(Case c, String combo, int scale, boolean pseudo) {
        Minecraft mc = mc();
        if (mc.screen == null || !c.isOpen().test(mc.screen)) {
            skipped.add(c.name() + " @ " + combo + " (did not open)");
            return;
        }
        if (actualScale() != scale) return;
        if (mc.screen instanceof NavigationScreen nav && nav.tab() != pendingTab) {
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
            checks.merge(c.name(), 1, Integer::sum);
            for (TextAudit.Violation x : v) {
                found.computeIfAbsent(c.name(), k -> new TreeMap<>()).computeIfAbsent(x.kind() + " \"" + x.text() + "\"", k -> new ArrayList<>())
                    .add(combo + ": " + x.detail());
            }
            Starhaven.LOG.info("{} {} @ {}: {} text draws, {} violations", TAG, c.name(), combo, draws.size(), v.size());
            if (c.pilot()) for (TextAudit.Violation x : v) Starhaven.LOG.info("{}   {}", TAG, x);
            if (c.pilot() || !pseudo) {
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
        sb.append("Window sizes: 854x480, 1280x720, 1920x1080, 2560x1440; GUI scales 1-4 where vanilla allows them; en_us + pseudo-locale (+40 %).\n");
        sb.append("Rules: OVERFLOW (ink outside its box), CLIPPED (glyphs cut by a clip area), OVERLAP (text on text), CONTRAST (< 4.5:1 measured on the pixels),\n");
        sb.append("SMALL (below the vanilla font size), CUT_NO_TOOLTIP (shortened, no tooltip), NARRATION (interactive widget without narration).\n\n");
        int pilotViolations = 0;
        for (var e : checks.entrySet()) {
            Map<String, List<String>> v = found.getOrDefault(e.getKey(), Map.of());
            int n = v.values().stream().mapToInt(List::size).sum();
            boolean pilot = e.getKey().startsWith("oxygen_generator") || e.getKey().startsWith("fabricator") || e.getKey().startsWith("navigation_");
            if (pilot) pilotViolations += n;
            sb.append(String.format("%-34s %s  checks %3d  violations %4d  (distinct %d)%n", e.getKey(), pilot ? "PILOT " : "legacy", e.getValue(), n, v.size()));
        }
        sb.append("\nPILOT TOTAL VIOLATIONS: ").append(pilotViolations).append("\n\n");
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
        Starhaven.LOG.info("{} report written: {} screens, pilot violations {}", TAG, checks.size(), pilotViolations);
    }

    private void plan() {
        stage();
        String only = System.getProperty("starhaven.guishot.only", "all");
        if (only.equals("all") || only.equals("shots")) pilotShots();
        if (only.equals("wildlife")) audit(c -> c.name().equals("menu_galley") || c.name().startsWith("discovery_log"));
        else if (only.equals("flight")) audit(c -> c.name().equals("pad") || c.name().equals("dock") || c.name().startsWith("navigation_"));
        else if (!only.equals("shots")) audit(only.equals("pilot"));
        else then(5, () -> true, () -> mc().stop());
    }
}
