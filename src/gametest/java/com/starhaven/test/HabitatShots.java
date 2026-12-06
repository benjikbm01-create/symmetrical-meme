package com.starhaven.test;

import com.mojang.blaze3d.platform.NativeImage;
import com.starhaven.Starhaven;
import com.starhaven.block.MachineBlock;
import com.starhaven.client.habitat.HabitatScreen;
import com.starhaven.client.ui.PseudoLocale;
import com.starhaven.client.ui.TextAudit;
import com.starhaven.client.ui.UiNode;
import com.starhaven.construction.AtmosphereControllerBlockEntity;
import com.starhaven.construction.ConstructionBlocks;
import com.starhaven.construction.DisplayCaseBlock;
import com.starhaven.construction.HabitatPanels;
import com.starhaven.environment.EnvironmentEvents;
import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.oxygen.OxygenStorageBlockEntity;
import com.starhaven.registry.ModBlocks;
import com.starhaven.world.Planets;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.InputType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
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

/**
 * Stage 7H real-client screenshots and text check ({@code habitat-shots} marker in build/habitatshots; dev only,
 * {@code -Dstarhaven.clientshot=true}; {@code ./gradlew runHabitatShots} under Xvfb with a 2560x1440 screen, on any
 * save copied to build/habitatshots/saves/habitat). On the Moon it builds a small hand-built base: an L-shaped room of
 * Hull, Floor and Ceiling Panels with a wall of Pressure Windows, Structural Frame pillars, a glass-roofed greenhouse
 * wing, an airlock of two hatches, quarters and a laboratory (bunk, chair, Storage Cabinets, Science Desk, Research
 * Station, a Display Case) and real life support (a distributor fed through the hull). It shoots it outside and inside,
 * by day and night, the leak trail of an opened wall, a real solar flare's HUD banner (warning and active) and a meteor
 * strike, and the room screen (controller and desk) at 1280x720 GUI 2 and 3; then runs the Stage 7 text check
 * ({@link TextAudit}) on both screens at 854x480 … 2560x1440, every GUI scale, English and the +40 % pseudo-locale.
 * Writes screenshots/stage7_habitats/*.png and habitat-audit-report.txt.
 */
public final class HabitatShots implements ClientModInitializer {

    private static final String TAG = "[habitatshot]";
    private record Step(BooleanSupplier ready, Runnable action, int delay) {}

    private final Deque<Step> steps = new ArrayDeque<>();
    private int wait, stuck, total;
    private static volatile Vec3 target;

    /** The base's corner on the Moon: a platform floating high above the ground (clear views, nothing in the way). */
    static final int X = 0, Y = 160, Z = 0;
    static final BlockPos CONTROLLER = new BlockPos(X + 3, Y + 2, Z + 14);
    static final BlockPos DESK = new BlockPos(X + 7, Y + 1, Z + 6);
    static final BlockPos LEAK = new BlockPos(X + 9, Y + 4, Z + 4);
    static final int[][] SIZES = {{854, 480}, {1280, 720}, {1920, 1080}, {2560, 1440}};

    private final Map<String, Map<String, List<String>>> found = new TreeMap<>();
    private final Map<String, Integer> checks = new TreeMap<>();
    private final List<String> skipped = new ArrayList<>();

    public static boolean active() {
        return Boolean.getBoolean("starhaven.clientshot") && Files.exists(Path.of("habitat-shots"));
    }

    @Override
    public void onInitializeClient() {
        if (!active()) return;
        TextAudit.enabled = true;
        plan();
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void then(int delay, BooleanSupplier ready, Runnable action) {
        steps.add(new Step(ready, action, delay));
    }

    private void tick(Minecraft mc) {
        if (mc.screen instanceof net.minecraft.client.gui.screens.AccessibilityOnboardingScreen s) {
            mc.options.onboardAccessibility = false;   // a fresh run dir: past the first-launch screen to quick play
            mc.options.save();
            s.onClose();
            return;
        }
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
        if (target != null && mc.player != null && mc.player.getAbilities().mayfly) {
            mc.player.getAbilities().flying = true;
            mc.player.setDeltaMovement(Vec3.ZERO);
        }
        if (++total > 20 * 60 * 40) {
            Starhaven.LOG.error("{} giving up after 40 minutes", TAG);
            writeReport();
            mc.stop();
        }
        if (steps.isEmpty()) return;
        Step step = steps.peek();
        if (!step.ready().getAsBoolean()) {
            if (inWorld() && ++stuck > 2400) {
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

    private static boolean inWorld() {
        Minecraft mc = mc();
        return mc.player != null && mc.level != null && mc.getSingleplayerServer() != null;
    }

    private static boolean onMoon() {
        return inWorld() && mc().level.dimension().equals(Planets.MOON_KEY);
    }

    private static boolean arrived() {
        var pl = mc().player;
        Vec3 t = target;
        return onMoon() && pl != null && t != null && pl.position().distanceTo(t) < 0.6;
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

    private static int maxScale(int w, int h) {
        int s = 1;
        while (w / (s + 1) >= 320 && h / (s + 1) >= 240) s++;
        return s;
    }

    private static void mouseAway() {
        Minecraft mc = mc();
        mc.getToasts().clear();
        mc.setLastInputType(InputType.MOUSE);
        double s = mc.getWindow().getGuiScale();
        try {
            var xf = net.minecraft.client.MouseHandler.class.getDeclaredField("xpos");
            var yf = net.minecraft.client.MouseHandler.class.getDeclaredField("ypos");
            xf.setAccessible(true);
            yf.setAccessible(true);
            xf.setDouble(mc.mouseHandler, (mc.getWindow().getGuiScaledWidth() - 1) * s);
            yf.setDouble(mc.mouseHandler, (mc.getWindow().getGuiScaledHeight() - 1) * s);
        } catch (ReflectiveOperationException e) {
            Starhaven.LOG.error("{} cannot move the mouse", TAG, e);
        }
    }

    private static void close() {
        mc().setScreen(null);
    }

    private static void shot(String name) {
        Minecraft mc = mc();
        mc.getToasts().clear();
        Screenshot.grab(mc.gameDirectory, "stage7_habitats/" + name + ".png", mc.getMainRenderTarget(), msg -> Starhaven.LOG.info("{} {}", TAG, name));
    }

    private record Cam(Vec3 eye, float yaw, float pitch) {}

    private static Cam look(Vec3 eye, Vec3 at) {
        Vec3 d = at.subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
        return new Cam(eye, yaw, pitch);
    }

    // ------------------------------------------------------------------ the base

    private static void set(ServerLevel l, BlockPos p, BlockState s) {
        l.setBlockAndUpdate(p, s);
    }

    private static void set(ServerLevel l, BlockPos p, Block b) {
        set(l, p, b.defaultBlockState());
    }

    private static BlockState facing(Block b, Direction d) {
        BlockState s = b.defaultBlockState();
        var f = net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
        return s.hasProperty(f) ? s.setValue(f, d) : s;
    }

    /** Window frames follow their neighbours: placed by code, each pane is told about the others afterwards. */
    private static void refreshWindows(ServerLevel l) {
        for (BlockPos p : BlockPos.betweenClosed(new BlockPos(X - 1, Y - 1, Z - 1), new BlockPos(X + 14, Y + 5, Z + 15))) {
            BlockState s = l.getBlockState(p);
            if (s.is(ConstructionBlocks.PRESSURE_WINDOW)) {
                BlockState n = Block.updateFromNeighbourShapes(s, l, p);
                if (n != s) l.setBlock(p, n, 2);
            }
        }
    }

    private static void hatch(ServerLevel l, BlockPos lower, Direction facing, boolean open) {
        BlockState s = ConstructionBlocks.AIRLOCK_HATCH.defaultBlockState().setValue(DoorBlock.FACING, facing).setValue(DoorBlock.OPEN, open);
        set(l, lower, s.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        set(l, lower.above(), s.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    /** One hull box: floor of Floor Panels, walls of Hull Panels, roof of Hull Panels with Ceiling Panels every 3 blocks. */
    private static void box(ServerLevel l, int x0, int z0, int x1, int z1, boolean glassRoof) {
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) for (int y = Y; y <= Y + 4; y++) {
            boolean wall = x == x0 || x == x1 || z == z0 || z == z1;
            BlockPos p = new BlockPos(x, y, z);
            if (y == Y) set(l, p, ConstructionBlocks.FLOOR_PANEL);
            else if (y == Y + 4) {
                boolean edge = wall;
                if (glassRoof && !edge) set(l, p, ConstructionBlocks.PRESSURE_WINDOW.defaultBlockState()
                    .setValue(com.starhaven.construction.PressureWindowBlock.AXIS, Direction.Axis.Y));
                else if (!edge && (x - x0) % 3 == 2 && (z - z0) % 3 == 2) set(l, p, ConstructionBlocks.CEILING_PANEL);
                else set(l, p, ConstructionBlocks.HULL_PANEL);
            } else if (wall) set(l, p, ConstructionBlocks.HULL_PANEL);
            else set(l, p, Blocks.AIR);
        }
        // Structural Frame pillars at the corners
        for (int[] c : new int[][]{{x0, z0}, {x1, z0}, {x0, z1}, {x1, z1}}) {
            for (int y = Y + 1; y <= Y + 3; y++) set(l, new BlockPos(c[0], y, c[1]), ConstructionBlocks.STRUCTURAL_FRAME.defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
        }
    }

    private static void build(ServerPlayer p) {
        ServerLevel l = p.server.getLevel(Planets.MOON_KEY);
        for (int cx = -2; cx <= 3; cx++) for (int cz = -2; cz <= 3; cz++) l.getChunk(cx, cz);
        // a regolith platform, cleared above
        for (int x = X - 8; x <= X + 26; x++) for (int z = Z - 12; z <= Z + 24; z++) {
            set(l, new BlockPos(x, Y - 1, z), ModBlocks.LUNAR_REGOLITH);
            for (int y = Y; y <= Y + 8; y++) set(l, new BlockPos(x, y, z), Blocks.AIR);
        }
        // the main room (quarters and laboratory) and the greenhouse wing to the north, joined by a doorway
        box(l, X, Z, X + 10, Z + 8, false);
        box(l, X, Z + 8, X + 6, Z + 14, true);
        for (int y = Y + 1; y <= Y + 3; y++) set(l, new BlockPos(X + 10, y, Z + 8), ConstructionBlocks.HULL_PANEL);
        for (int y = Y + 1; y <= Y + 2; y++) set(l, new BlockPos(X + 3, y, Z + 8), Blocks.AIR);
        // a wall of Pressure Windows to the south (they join into one pane)
        for (int x = X + 2; x <= X + 8; x++) for (int y = Y + 1; y <= Y + 3; y++) set(l, new BlockPos(x, y, Z),
            ConstructionBlocks.PRESSURE_WINDOW.defaultBlockState().setValue(com.starhaven.construction.PressureWindowBlock.AXIS, Direction.Axis.Z));
        // the Atmosphere Controller in the greenhouse's north wall, facing in
        set(l, CONTROLLER, ConstructionBlocks.ATMOSPHERE_CONTROLLER.defaultBlockState().setValue(MachineBlock.FACING, Direction.NORTH));
        // an airlock on the east: a small chamber between two hatches
        for (int x = X + 10; x <= X + 13; x++) for (int z = Z + 2; z <= Z + 5; z++) for (int y = Y; y <= Y + 4; y++) {
            boolean wall = x == X + 10 || x == X + 13 || z == Z + 2 || z == Z + 5 || y == Y || y == Y + 4;
            if (x == X + 10 && !(y == Y || y == Y + 4) && (z == Z + 3 || z == Z + 4) && y <= Y + 3) continue;   // (the room's wall)
            set(l, new BlockPos(x, y, z), wall ? (y == Y ? ConstructionBlocks.FLOOR_PANEL : ConstructionBlocks.HULL_PANEL).defaultBlockState()
                : Blocks.AIR.defaultBlockState());
        }
        hatch(l, new BlockPos(X + 10, Y + 1, Z + 3), Direction.EAST, false);
        hatch(l, new BlockPos(X + 13, Y + 1, Z + 3), Direction.EAST, true);
        set(l, new BlockPos(X + 10, Y + 1, Z + 4), ConstructionBlocks.HULL_PANEL);
        set(l, new BlockPos(X + 10, Y + 2, Z + 4), ConstructionBlocks.HULL_PANEL);
        set(l, new BlockPos(X + 10, Y + 3, Z + 3), ConstructionBlocks.HULL_PANEL);
        set(l, new BlockPos(X + 10, Y + 3, Z + 4), ConstructionBlocks.HULL_PANEL);
        // quarters: bunk, chair, cabinets; laboratory: Research Station, Science Desk, Display Case
        set(l, new BlockPos(X + 1, Y + 1, Z + 6), facing(ModBlocks.BUNK, Direction.EAST));
        set(l, new BlockPos(X + 1, Y + 1, Z + 4), facing(ConstructionBlocks.STORAGE_CABINET, Direction.EAST));
        set(l, new BlockPos(X + 1, Y + 1, Z + 3), facing(ConstructionBlocks.STORAGE_CABINET, Direction.EAST));
        set(l, new BlockPos(X + 3, Y + 1, Z + 5), facing(ModBlocks.CHAIR, Direction.SOUTH));
        set(l, new BlockPos(X + 8, Y + 1, Z + 7), facing(ModBlocks.RESEARCH_STATION, Direction.SOUTH));
        set(l, DESK, facing(ConstructionBlocks.SCIENCE_DESK, Direction.SOUTH));
        set(l, new BlockPos(X + 9, Y + 1, Z + 6), facing(ConstructionBlocks.STORAGE_CABINET, Direction.WEST));
        BlockPos showcase = new BlockPos(X + 5, Y + 1, Z + 7);
        set(l, showcase, ConstructionBlocks.DISPLAY_CASE);
        if (l.getBlockEntity(showcase) instanceof DisplayCaseBlock.Entity d) d.set(new ItemStack(Items.AMETHYST_CLUSTER));
        // greenhouse: Hydroponic Trays
        for (int x = X + 1; x <= X + 5; x += 2) for (int z = Z + 10; z <= Z + 12; z += 2) set(l, new BlockPos(x, Y + 1, z), ModBlocks.HYDROPONIC_TRAY);
        // life support: a distributor inside the west wall, a tank and a battery outside, linked through the hull
        set(l, new BlockPos(X + 1, Y + 1, Z + 2), ModBlocks.OXYGEN_DISTRIBUTOR);
        set(l, new BlockPos(X - 1, Y + 1, Z + 2), ModBlocks.OXYGEN_STORAGE_TANK);
        if (l.getBlockEntity(new BlockPos(X - 1, Y + 1, Z + 2)) instanceof OxygenStorageBlockEntity t) t.o2Put(100_000);
        set(l, new BlockPos(X - 1, Y + 1, Z + 3), ModBlocks.BATTERY_BANK);
        if (l.getBlockEntity(new BlockPos(X - 1, Y + 1, Z + 3)) instanceof BatteryBlockEntity b) b.setStored(b.capacity());
        for (int x = X + 15; x <= X + 19; x += 2) set(l, new BlockPos(x, Y, Z - 4), ModBlocks.SOLAR_PANEL);
        refreshWindows(l);
    }

    private void scene(String name, Vec3 eye, Vec3 at, int settle) {
        if (Files.exists(Path.of("screenshots", "stage7_habitats", name + ".png"))) return;
        Cam c = look(eye, at);
        then(5, HabitatShots::inWorld, () -> onServer(p -> {
            Vec3 feet = c.eye().subtract(0, p.getEyeHeight(), 0);
            target = feet;
            if (!p.isCreative()) p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.teleportTo(p.server.getLevel(Planets.MOON_KEY), feet.x, feet.y, feet.z, c.yaw(), c.pitch());
        }));
        then(settle, HabitatShots::arrived, () -> {
            var pl = mc().player;
            pl.setYRot(c.yaw());
            pl.setXRot(c.pitch());
        });
        then(10, HabitatShots::inWorld, () -> shot(name));
    }

    private static Vec3 v(double x, double y, double z) {
        return new Vec3(X + x, Y + y, Z + z);
    }

    // ------------------------------------------------------------------ screens

    private static void open(boolean desk) {
        onServer(p -> {
            ServerLevel l = p.server.getLevel(Planets.MOON_KEY);
            BlockPos at = desk ? DESK : CONTROLLER;
            Vec3 stand = desk ? v(7.5, 1, 4.5) : v(4.5, 1, 13.2);
            if (p.level() != l || p.position().distanceTo(stand) > 2) p.teleportTo(l, stand.x, stand.y, stand.z, desk ? 0 : 180, 10);
            if (desk) HabitatPanels.openDesk(p, at, l.getBlockState(at));
            else HabitatPanels.open(p, at);
        });
    }

    private static boolean screenOpen() {
        return mc().screen instanceof HabitatScreen;
    }

    private void capture(String name, String combo, int scale) {
        Minecraft mc = mc();
        if (!screenOpen()) {
            skipped.add(name + " @ " + combo + " (did not open)");
            return;
        }
        if (actualScale() != scale) return;
        List<TextAudit.Draw> draws = TextAudit.lastDraws();
        List<int[]> boxes = TextAudit.lastBoxes();
        NativeImage image = Screenshot.takeScreenshot(mc.getMainRenderTarget());
        if (image.getWidth() != mc.getWindow().getWidth() || image.getHeight() != mc.getWindow().getHeight()) {
            skipped.add(name + " @ " + combo + " (framebuffer still resizing)");
            image.close();
            return;
        }
        try {
            List<TextAudit.Violation> v = new ArrayList<>(TextAudit.analyse(draws, boxes, image, scale,
                mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight()));
            if (mc.screen instanceof HabitatScreen s) {
                for (UiNode n : s.ui().nodes()) {
                    if (n.interactive() && (n.narration() == null || n.narration().getString().isBlank())) {
                        v.add(new TextAudit.Violation("NARRATION", n.getClass().getSimpleName() + (n.id() == null ? "" : "#" + n.id()), "no narration"));
                    }
                }
            }
            checks.merge(name, 1, Integer::sum);
            for (TextAudit.Violation x : v) {
                found.computeIfAbsent(name, k -> new TreeMap<>()).computeIfAbsent(x.kind() + " \"" + x.text() + "\"", k -> new ArrayList<>())
                    .add(combo + ": " + x.detail());
            }
            Starhaven.LOG.info("{} {} @ {}: {} text draws, {} violations", TAG, name, combo, draws.size(), v.size());
            for (TextAudit.Violation x : v) Starhaven.LOG.info("{}   {}", TAG, x);
            Path out = mc.gameDirectory.toPath().resolve("screenshots/habitat_audit/" + name + "_" + combo + ".png");
            Files.createDirectories(out.getParent());
            image.writeToFile(out);
        } catch (Exception e) {
            Starhaven.LOG.error("{} capture failed for {}", TAG, name, e);
        } finally {
            image.close();
        }
    }

    private void writeReport() {
        StringBuilder sb = new StringBuilder();
        sb.append("Stage 7H room/station screen — TextAudit (real client), ").append(java.time.LocalDateTime.now()).append('\n');
        sb.append("Windows 854x480, 1280x720, 1920x1080, 2560x1440; every GUI scale vanilla allows (1-4); en_us + pseudo-locale (+40 %).\n\n");
        int all = 0;
        for (var e : checks.entrySet()) {
            Map<String, List<String>> v = found.getOrDefault(e.getKey(), Map.of());
            int n = v.values().stream().mapToInt(List::size).sum();
            all += n;
            sb.append(String.format("%-28s checks %3d  violations %4d  (distinct %d)%n", e.getKey(), e.getValue(), n, v.size()));
        }
        sb.append("\nTOTAL VIOLATIONS: ").append(all).append("\n\n");
        for (var e : found.entrySet()) {
            sb.append("== ").append(e.getKey()).append('\n');
            for (var v : e.getValue().entrySet()) {
                sb.append("  ").append(v.getKey()).append("  x").append(v.getValue().size()).append('\n');
                for (int i = 0; i < Math.min(4, v.getValue().size()); i++) sb.append("      ").append(v.getValue().get(i)).append('\n');
            }
        }
        if (!skipped.isEmpty()) {
            sb.append("\nNot captured:\n");
            for (String s : skipped) sb.append("  ").append(s).append('\n');
        }
        try {
            Files.writeString(mc().gameDirectory.toPath().resolve("habitat-audit-report.txt"), sb.toString());
        } catch (IOException e) {
            Starhaven.LOG.error("{} cannot write the report", TAG, e);
        }
        Starhaven.LOG.info("{} report written: {} screens, {} violations", TAG, checks.size(), all);
    }

    // ------------------------------------------------------------------ the plan

    private void plan() {
        String only = System.getProperty("starhaven.habitatshot.only", "all");
        then(80, HabitatShots::inWorld, () -> {
            try {
                Files.createDirectories(mc().gameDirectory.toPath().resolve("screenshots/stage7_habitats"));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            onServer(p -> {
                p.setGameMode(GameType.CREATIVE);
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
                p.getInventory().clearContent();
                p.server.overworld().setDayTime(4000);
                p.server.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, p.server);
                build(p);
                target = v(5, 6, -12);
                p.teleportTo(p.server.getLevel(Planets.MOON_KEY), target.x, target.y, target.z, 0, 20);
            });
        });
        then(40, HabitatShots::onMoon, () -> {
            mc().options.hideGui = true;
            mc().options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            mc().options.fov().set(70);
        });
        // let the controller seal the room and the distributor fill it
        then(200, HabitatShots::arrived, () -> onServer(p -> {
            ServerLevel l = p.server.getLevel(Planets.MOON_KEY);
            if (l.getBlockEntity(CONTROLLER) instanceof AtmosphereControllerBlockEntity c) {
                Starhaven.LOG.info("{} room: {}", TAG, c.statusLine().getString());
            }
        }));
        if (!only.equals("audit")) {
            scene("base_exterior", v(-7, 7, -11), v(6, 2, 6), 40);
            scene("base_exterior_windows", v(5, 3, -7), v(5, 2.5, 0), 30);
            scene("base_airlock", v(19, 4, 1), v(12, 2.5, 3.5), 30);
            scene("base_greenhouse_roof", v(3, 10, 18), v(3, 3, 10), 30);
            scene("interior_quarters", v(6.5, 2.6, 3.5), v(1.5, 1.6, 5), 30);
            scene("interior_laboratory", v(3.5, 2.6, 2.5), v(7.5, 1.6, 6.5), 30);
            scene("interior_windows", v(5.5, 2.6, 6.5), v(5.5, 2, 0), 30);
            scene("interior_greenhouse", v(3.5, 2.6, 6.8), v(3, 1.4, 12), 30);
            scene("interior_display_case", v(5.5, 2.4, 5.4), v(5.5, 1.5, 7.5), 30);
            // night: ceiling lights, lit controller, displays
            then(5, HabitatShots::inWorld, () -> onServer(p -> p.server.overworld().setDayTime(18000)));
            scene("interior_night", v(6.5, 2.6, 3.5), v(2, 1.6, 6.5), 40);
            scene("base_exterior_night", v(-7, 7, -11), v(6, 2, 6), 40);
            then(5, HabitatShots::inWorld, () -> onServer(p -> p.server.overworld().setDayTime(4000)));
            // a leak: the roof opened, the controller shows the way out
            then(5, HabitatShots::inWorld, () -> onServer(p -> p.server.getLevel(Planets.MOON_KEY).setBlockAndUpdate(LEAK, Blocks.AIR.defaultBlockState())));
            scene("leak_controller_open", v(3.5, 2.6, 11.5), v(3.5, 2.2, 14), 50);
            then(2, HabitatShots::onMoon, () -> onServer(p -> {
                ServerLevel l = p.server.getLevel(Planets.MOON_KEY);
                target = v(6.5, 1.0, 2.5);
                p.teleportTo(l, target.x, target.y, target.z, 0, 0);
            }));
            for (int i = 0; i < 6; i++) {
                then(4, HabitatShots::onMoon, () -> onServer(p -> {
                    if (p.server.getLevel(Planets.MOON_KEY).getBlockEntity(CONTROLLER) instanceof AtmosphereControllerBlockEntity c) c.showLeak(p);
                }));
            }
            then(3, HabitatShots::onMoon, () -> {
                Cam c = look(v(6.5, 2.6, 2.5), v(9, 3.8, 4));
                mc().player.setYRot(c.yaw());
                mc().player.setXRot(c.pitch());
            });
            then(4, HabitatShots::onMoon, () -> shot("leak_trail"));
            then(5, HabitatShots::inWorld, () -> onServer(p -> p.server.getLevel(Planets.MOON_KEY)
                .setBlockAndUpdate(LEAK, ConstructionBlocks.HULL_PANEL.defaultBlockState())));
            // the events: a real flare warning, then (a minute later) the flare itself, and a meteor strike
            then(60, HabitatShots::inWorld, () -> mc().options.hideGui = false);
            then(5, HabitatShots::inWorld, () -> onServer(p -> EnvironmentEvents.start(p.server.getLevel(Planets.MOON_KEY), EnvironmentEvents.Kind.SOLAR_FLARE)));
            scene("hud_flare_warning", v(5.5, 2.6, 6.5), v(5.5, 2.2, 0), 60);
            then(1240, HabitatShots::inWorld, () -> {});
            scene("hud_flare_active", v(5.5, 2.6, 6.5), v(5.5, 2.2, 0), 20);
            then(5, HabitatShots::inWorld, () -> onServer(p -> EnvironmentEvents.clear(p.server.getLevel(Planets.MOON_KEY))));
            then(5, HabitatShots::inWorld, () -> onServer(p -> EnvironmentEvents.start(p.server.getLevel(Planets.MOON_KEY), EnvironmentEvents.Kind.METEOR_SHOWER)));
            scene("hud_meteor_warning", v(18, 3, -8), v(14, 1, 0), 40);
            then(2, HabitatShots::onMoon, () -> onServer(p -> EnvironmentEvents.impact(p.server.getLevel(Planets.MOON_KEY), X + 16, Z - 1, null)));
            then(3, HabitatShots::onMoon, () -> shot("meteor_impact"));
            then(5, HabitatShots::inWorld, () -> onServer(p -> EnvironmentEvents.clear(p.server.getLevel(Planets.MOON_KEY))));
            // the room screen for review: 1280x720 at GUI 2 and 3
            for (int sc : new int[]{2, 3}) {
                then(10, HabitatShots::inWorld, () -> window(1280, 720));
                then(15, () -> windowIs(1280, 720), () -> guiScale(sc));
                for (boolean desk : new boolean[]{false, true}) {
                    then(5, HabitatShots::inWorld, () -> open(desk));
                    then(20, HabitatShots::screenOpen, HabitatShots::mouseAway);
                    then(4, HabitatShots::screenOpen, () -> shot("screen_" + (desk ? "science_desk" : "controller") + "_gui" + sc));
                    then(2, HabitatShots::inWorld, HabitatShots::close);
                }
            }
            // the controller's screen of an open room (the leak line and Show leak)
            then(5, HabitatShots::inWorld, () -> onServer(p -> p.server.getLevel(Planets.MOON_KEY).setBlockAndUpdate(LEAK, Blocks.AIR.defaultBlockState())));
            then(10, HabitatShots::inWorld, () -> guiScale(2));
            then(60, HabitatShots::inWorld, () -> open(false));
            then(20, HabitatShots::screenOpen, HabitatShots::mouseAway);
            then(4, HabitatShots::screenOpen, () -> shot("screen_controller_open_gui2"));
            then(2, HabitatShots::inWorld, HabitatShots::close);
            then(5, HabitatShots::inWorld, () -> onServer(p -> p.server.getLevel(Planets.MOON_KEY)
                .setBlockAndUpdate(LEAK, ConstructionBlocks.HULL_PANEL.defaultBlockState())));
        }
        if (!only.equals("shots")) audit();
        then(5, () -> true, () -> {
            PseudoLocale.enable(false);
            writeReport();
            Starhaven.LOG.info("{} done", TAG);
            mc().stop();
        });
    }

    private void audit() {
        then(5, HabitatShots::inWorld, () -> mc().options.hideGui = false);
        for (boolean pseudo : new boolean[]{false, true}) {
            then(5, HabitatShots::inWorld, () -> PseudoLocale.enable(pseudo));
            for (int[] size : SIZES) {
                int ww = size[0], wh = size[1];
                then(5, HabitatShots::inWorld, () -> window(ww, wh));
                for (int scale = 1; scale <= maxScale(ww, wh) && scale <= 4; scale++) {
                    int sc = scale;
                    String combo = ww + "x" + wh + "_gui" + sc + (pseudo ? "_pseudo" : "");
                    then(15, () -> windowIs(ww, wh), () -> guiScale(sc));
                    for (boolean desk : new boolean[]{false, true}) {
                        then(3, HabitatShots::inWorld, () -> {
                            close();
                            open(desk);
                        });
                        then(10, HabitatShots::screenOpen, HabitatShots::mouseAway);
                        then(3, () -> true, HabitatShots::mouseAway);
                        then(4, () -> true, () -> capture(desk ? "science_desk" : "controller", combo, sc));
                    }
                    then(2, () -> true, HabitatShots::close);
                }
            }
        }
    }
}
