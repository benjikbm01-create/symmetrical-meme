package com.starhaven.test;

import net.minecraft.world.item.Item;
import com.mojang.blaze3d.platform.NativeImage;
import com.starhaven.Starhaven;
import com.starhaven.automation.AutoFabricatorBlockEntity;
import com.starhaven.automation.AutomationBlocks;
import com.starhaven.automation.CropHarvesterBlockEntity;
import com.starhaven.automation.ExcavatorBlockEntity;
import com.starhaven.automation.InductionFurnaceBlockEntity;
import com.starhaven.automation.SortingHubBlockEntity;
import com.starhaven.automation.StorageVaultBlockEntity;
import com.starhaven.automation.TransferNodeBlock;
import com.starhaven.automation.TransferNodeBlockEntity;
import com.starhaven.block.MachineBlock;
import com.starhaven.client.automation.AutoScreen;
import com.starhaven.client.ui.PseudoLocale;
import com.starhaven.client.ui.TextAudit;
import com.starhaven.client.ui.UiMenuScreen;
import com.starhaven.client.ui.UiNode;
import com.starhaven.fabricator.FabricatorRecipes;
import com.starhaven.machine.BatteryBlockEntity;
import com.starhaven.registry.ModAttachments;
import com.starhaven.registry.ModBlocks;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.InputType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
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
 * Stage 7G real-client screenshots and text check ({@code automation-shots} marker in build/automationshots; dev only,
 * {@code -Dstarhaven.clientshot=true}; {@code ./gradlew runAutomationShots} under Xvfb with a 2560x1440 screen, on any
 * Overworld save copied to build/automationshots/saves/automation). It builds a yard in the sky with every automation
 * machine twice — idle (unpowered or empty) and working for real (charged banks, crops, ore, ingredients) — shoots
 * them in daylight and from the dark, shows the Excavator's area outline, then opens every machine screen (the
 * Auto-Fabricator on both tabs) at 1280x720 GUI 2 and 3 for review, and runs the Stage 7 text check
 * ({@link TextAudit}) on each of them at 854x480, 1280x720, 1920x1080 and 2560x1440 at every GUI scale, in English and
 * in the +40 % pseudo-locale. Writes screenshots/stage7_automation/*.png and automation-audit-report.txt.
 */
public final class AutomationShots implements ClientModInitializer {

    private static final String TAG = "[automationshot]";
    private record Step(BooleanSupplier ready, Runnable action, int delay) {}

    private final Deque<Step> steps = new ArrayDeque<>();
    private int wait, stuck, total;
    private static volatile Vec3 target;

    static final int Y = 210;
    /** Idle machines on the row z = 0, working ones on z = 8; one bay every 14 blocks along x. */
    static final String[] MACHINES = {"crop_harvester", "excavator", "transfer_node", "sorting_hub", "storage_vault", "induction_furnace",
        "auto_fabricator"};
    static final int[][] SIZES = {{854, 480}, {1280, 720}, {1920, 1080}, {2560, 1440}};

    private final Map<String, Map<String, List<String>>> found = new TreeMap<>();
    private final Map<String, Integer> checks = new TreeMap<>();
    private final List<String> skipped = new ArrayList<>();

    public static boolean active() {
        return Boolean.getBoolean("starhaven.clientshot") && Files.exists(Path.of("automation-shots"));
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
            mc.player.getAbilities().flying = true;            // hover where the camera was put, never drift or fall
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
            if (inWorld() && ++stuck > 2400) {     // loading the world does not count; a busy server may lag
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

    private static boolean arrived() {
        var pl = mc().player;
        Vec3 t = target;
        return pl != null && t != null && pl.position().distanceTo(t) < 0.6;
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
        Minecraft mc = mc();
        if (mc.player != null && mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) mc.player.closeContainer();
        else mc.setScreen(null);
    }

    private static void shot(String name) {
        Minecraft mc = mc();
        Screenshot.grab(mc.gameDirectory, "stage7_automation/" + name + ".png", mc.getMainRenderTarget(), msg -> Starhaven.LOG.info("{} {}", TAG, name));
    }

    private record Cam(Vec3 eye, float yaw, float pitch) {}

    private static Cam look(Vec3 eye, Vec3 at) {
        Vec3 d = at.subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
        return new Cam(eye, yaw, pitch);
    }

    // ------------------------------------------------------------------ the yard

    static BlockPos bay(int i, boolean on) {
        return new BlockPos(i * 14, Y, on ? 10 : 0);
    }

    private static void set(ServerLevel l, BlockPos p, BlockState s) {
        l.setBlockAndUpdate(p, s);
    }

    private static BlockState facing(Block b, Direction d) {
        return b.defaultBlockState().setValue(MachineBlock.FACING, d);
    }

    private static void bank(ServerLevel l, BlockPos p, boolean charged) {
        set(l, p, ModBlocks.BATTERY_BANK.defaultBlockState());
        if (l.getBlockEntity(p) instanceof BatteryBlockEntity b) b.setStored(charged ? b.capacity() : 0);
    }

    /** Machines face north (towards the camera at negative z); their work areas lie south. */
    private static void build(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        // deck: white concrete with a smooth-stone frame, 3 thick (the Excavator digs the stone under its bays)
        for (int x = -6; x <= MACHINES.length * 14 + 4; x++) for (int z = -8; z <= 26; z++) {
            for (int y = Y - 4; y < Y; y++) set(l, new BlockPos(x, y, z), (y == Y - 1 ? Blocks.WHITE_CONCRETE : Blocks.SMOOTH_STONE).defaultBlockState());
            for (int y = Y; y < Y + 8; y++) set(l, new BlockPos(x, y, z), Blocks.AIR.defaultBlockState());
        }
        for (int i = 0; i < MACHINES.length; i++) {
            for (boolean on : new boolean[]{false, true}) {
                BlockPos at = bay(i, on);
                String m = MACHINES[i];
                switch (m) {
                    case "crop_harvester" -> {
                        set(l, at, facing(AutomationBlocks.CROP_HARVESTER, Direction.NORTH));
                        bank(l, at.west(), on);
                        set(l, at.above(), Blocks.CHEST.defaultBlockState());
                        if (on) {
                            BlockPos c = CropHarvesterBlockEntity.fieldCentre(at, l.getBlockState(at));
                            for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
                                BlockPos soil = c.offset(dx, -1, dz);
                                if (dx == 0 && dz == 0) { set(l, soil, Blocks.WATER.defaultBlockState()); continue; }
                                set(l, soil, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
                                CropBlock crop = (CropBlock) ((dx + dz & 1) == 0 ? Blocks.WHEAT : Blocks.CARROTS);
                                set(l, c.offset(dx, 0, dz), crop.getStateForAge((dx * 3 + dz) % 4 == 0 ? 3 : crop.getMaxAge()));
                            }
                        }
                    }
                    case "excavator" -> {
                        set(l, at, facing(AutomationBlocks.EXCAVATOR, Direction.NORTH));
                        bank(l, at.west(), on);
                        set(l, at.above(), facing(AutomationBlocks.STORAGE_VAULT, Direction.NORTH));
                        // natural stone under the bay to dig (placed by the server: no player placed it)
                        for (int dx = -2; dx <= 2; dx++) for (int dz = 1; dz <= 6; dz++) for (int dy = 1; dy <= 4; dy++) {
                            set(l, at.offset(dx, -dy, dz), (dy == 1 ? Blocks.GRASS_BLOCK : dy == 4 ? Blocks.IRON_ORE : Blocks.STONE).defaultBlockState());
                        }
                        if (l.getBlockEntity(at) instanceof ExcavatorBlockEntity ex) {
                            ex.setSizeIndex(1);
                            ex.setFloor(Y - 4);
                            ex.setOn(on);
                        }
                    }
                    case "transfer_node" -> {
                        set(l, at.west(), Blocks.CHEST.defaultBlockState());
                        set(l, at, AutomationBlocks.TRANSFER_NODE.defaultBlockState().setValue(TransferNodeBlock.FACING, Direction.EAST));
                        set(l, at.east(), Blocks.BARREL.defaultBlockState());
                        bank(l, at.above(), on);
                        if (l.getBlockEntity(at.west()) instanceof ChestBlockEntity c) {
                            c.setItem(0, new ItemStack(Items.COBBLESTONE, 64));
                            c.setItem(1, new ItemStack(Items.RAW_IRON, 64));
                        }
                        if (l.getBlockEntity(at) instanceof TransferNodeBlockEntity n) n.filter().setGhost(0, new ItemStack(Items.RAW_IRON));
                    }
                    case "sorting_hub" -> {
                        set(l, at, AutomationBlocks.SORTING_HUB.defaultBlockState());
                        set(l, at.west(), Blocks.CHEST.defaultBlockState());
                        set(l, at.east(), Blocks.CHEST.defaultBlockState());
                        set(l, at.above(), Blocks.BARREL.defaultBlockState());
                        bank(l, at.south(), on);
                        if (l.getBlockEntity(at) instanceof SortingHubBlockEntity h) {
                            h.setMode(Direction.WEST, SortingHubBlockEntity.FILTER);
                            h.setFilter(Direction.WEST, new ItemStack(Items.RAW_IRON), new ItemStack(Items.RAW_COPPER));
                            h.setMode(Direction.EAST, SortingHubBlockEntity.FILTER);
                            h.setFilter(Direction.EAST, new ItemStack(Items.COBBLESTONE));
                            h.setMode(Direction.UP, SortingHubBlockEntity.REST);
                            if (on) {
                                h.setItem(0, new ItemStack(Items.RAW_IRON, 64));
                                h.setItem(1, new ItemStack(Items.COBBLESTONE, 64));
                                h.setItem(2, new ItemStack(Items.DIRT, 32));
                                h.setItem(3, new ItemStack(Items.RAW_COPPER, 40));
                            }
                        }
                    }
                    case "storage_vault" -> {
                        set(l, at, facing(AutomationBlocks.STORAGE_VAULT, Direction.NORTH));
                        bank(l, at.east(), on);
                        if (l.getBlockEntity(at) instanceof StorageVaultBlockEntity v) {
                            Item[] kinds = {Items.COBBLESTONE, Items.RAW_IRON, Items.WHEAT, Items.CARROT, Items.COAL, Items.IRON_INGOT,
                                Items.OAK_LOG, Items.REDSTONE, Items.WHEAT_SEEDS, Items.DIRT, Items.GRAVEL, Items.RAW_COPPER};
                            for (int s = 0; s < 70; s++) v.setItem(s, new ItemStack(kinds[s % kinds.length], 8 + (s * 13) % 57));
                            v.filter().setGhost(0, new ItemStack(Items.COBBLESTONE));
                            v.filter().setGhost(1, new ItemStack(Items.RAW_IRON));
                        }
                    }
                    case "induction_furnace" -> {
                        set(l, at, facing(AutomationBlocks.INDUCTION_FURNACE, Direction.NORTH));
                        bank(l, at.east(), on);
                        if (l.getBlockEntity(at) instanceof InductionFurnaceBlockEntity f) {
                            f.setItem(InductionFurnaceBlockEntity.INPUT, new ItemStack(Items.RAW_IRON, on ? 64 : 0));
                            if (on) f.setItem(InductionFurnaceBlockEntity.OUTPUT, new ItemStack(Items.IRON_INGOT, 5));
                        }
                    }
                    case "auto_fabricator" -> {
                        set(l, at, facing(AutomationBlocks.AUTO_FABRICATOR, Direction.NORTH));
                        bank(l, at.west(), on);
                        set(l, at.south(), Blocks.CHEST.defaultBlockState());
                        if (on && l.getBlockEntity(at.south()) instanceof ChestBlockEntity c) {
                            c.setItem(0, new ItemStack(Items.COPPER_INGOT, 64));
                            c.setItem(1, new ItemStack(Items.REDSTONE, 64));
                            c.setItem(2, new ItemStack(Items.GOLD_NUGGET, 32));
                        }
                        if (on && l.getBlockEntity(at) instanceof AutoFabricatorBlockEntity af) {
                            af.choose(p, FabricatorRecipes.byId("circuit_board").orElseThrow());
                            af.setItem(0, new ItemStack(Items.COPPER_INGOT, 16));
                        }
                    }
                    default -> {}
                }
            }
        }
    }

    private static Vec3 centre(int i, boolean on) {
        return Vec3.atLowerCornerOf(bay(i, on)).add(0.5, 0.5, 0.5);
    }

    private void scene(String name, Vec3 eye, Vec3 at, int settle) {
        if (Files.exists(Path.of("screenshots", "stage7_automation", name + ".png"))) return;
        Cam c = look(eye, at);
        then(5, AutomationShots::inWorld, () -> onServer(p -> {
            Vec3 feet = c.eye().subtract(0, p.getEyeHeight(), 0);
            target = feet;
            if (!p.isCreative()) p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.teleportTo(p.serverLevel(), feet.x, feet.y, feet.z, c.yaw(), c.pitch());
        }));
        then(settle, AutomationShots::arrived, () -> {
            var pl = mc().player;
            pl.setYRot(c.yaw());
            pl.setXRot(c.pitch());
        });
        then(10, AutomationShots::inWorld, () -> shot(name));
    }

    // ------------------------------------------------------------------ screens

    private static void open(int i, boolean on) {
        onServer(p -> {
            BlockPos at = bay(i, on);
            p.teleportTo(p.serverLevel(), at.getX() + 0.5, at.getY(), at.getZ() - 2.5, 0, 20);
            if (p.serverLevel().getBlockEntity(at) instanceof MenuProvider mp) p.openMenu(mp);
        });
    }

    private static boolean screenOpen() {
        return mc().screen instanceof AutoScreen;
    }

    /** The Auto-Fabricator's Blueprints tab (clicks the tab button the way a player does). */
    private static void blueprintsTab() {
        if (mc().screen instanceof UiMenuScreen<?> s) {
            for (UiNode n : s.ui().nodes()) {
                if ("tab_blueprints".equals(n.id())) n.mouseClicked(n.x + 2, n.y + 2, 0);
            }
        }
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
            if (mc.screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> cs) {
                v.addAll(slotLayout(cs, draws, mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight()));
            }
            if (mc.screen instanceof UiMenuScreen<?> m) {
                for (UiNode n : m.ui().nodes()) {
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
            Path out = mc.gameDirectory.toPath().resolve("screenshots/automation_audit/" + name + "_" + combo + ".png");
            Files.createDirectories(out.getParent());
            image.writeToFile(out);
        } catch (Exception e) {
            Starhaven.LOG.error("{} capture failed for {}", TAG, name, e);
        } finally {
            image.close();
        }
    }

    /** Every shown slot inside the window, on no other slot and under no text (a layout too tall or too narrow shows here). */
    private static List<TextAudit.Violation> slotLayout(net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> cs,
                                                        List<TextAudit.Draw> draws, int gw, int gh) {
        List<TextAudit.Violation> out = new ArrayList<>();
        int lx, ty;
        try {
            var lf = net.minecraft.client.gui.screens.inventory.AbstractContainerScreen.class.getDeclaredField("leftPos");
            var tf = net.minecraft.client.gui.screens.inventory.AbstractContainerScreen.class.getDeclaredField("topPos");
            lf.setAccessible(true);
            tf.setAccessible(true);
            lx = lf.getInt(cs);
            ty = tf.getInt(cs);
        } catch (ReflectiveOperationException e) {
            return out;
        }
        List<int[]> seen = new ArrayList<>();
        for (var s : cs.getMenu().slots) {
            if (!s.isActive() || s.x < -500 || s.y < -500) continue;
            int x = lx + s.x, y = ty + s.y;
            if (x < 0 || y < 0 || x + 16 > gw || y + 16 > gh) {
                out.add(new TextAudit.Violation("SLOT", "slot " + s.index, "outside the window at " + x + "," + y));
                continue;
            }
            for (int[] r : seen) {
                if (Math.abs(r[0] - x) < 16 && Math.abs(r[1] - y) < 16) {
                    out.add(new TextAudit.Violation("SLOT", "slot " + s.index, "overlaps slot " + r[2] + " at " + x + "," + y));
                    break;
                }
            }
            for (TextAudit.Draw d : draws) {
                boolean ownCount = d.x() >= x - 1 && d.x() + d.w() <= x + 18 && d.y() >= y - 1 && d.y() + d.h() <= y + 18;
                if (!ownCount && d.x() < x + 16 && x < d.x() + d.w() && d.y() < y + 16 && y < d.y() + d.h()) {
                    out.add(new TextAudit.Violation("SLOT", "slot " + s.index, "under the text \"" + d.text() + "\" at " + x + "," + y));
                    break;
                }
            }
            seen.add(new int[]{x, y, s.index});
        }
        return out;
    }

    private void writeReport() {
        StringBuilder sb = new StringBuilder();
        sb.append("Stage 7G automation screens — TextAudit (real client), ").append(java.time.LocalDateTime.now()).append('\n');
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
            Files.writeString(mc().gameDirectory.toPath().resolve("automation-audit-report.txt"), sb.toString());
        } catch (IOException e) {
            Starhaven.LOG.error("{} cannot write the report", TAG, e);
        }
        Starhaven.LOG.info("{} report written: {} screens, {} violations", TAG, checks.size(), all);
    }

    // ------------------------------------------------------------------ the plan

    private void plan() {
        String only = System.getProperty("starhaven.automationshot.only", "all");
        then(80, AutomationShots::inWorld, () -> {
            try {
                Files.createDirectories(mc().gameDirectory.toPath().resolve("screenshots/stage7_automation"));
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            onServer(p -> {
                p.setGameMode(GameType.CREATIVE);
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
                p.getInventory().clearContent();
                // the screens list only what this player has unlocked: give the research the yard's blueprints need
                var d = p.getAttachedOrCreate(ModAttachments.PLAYER);
                for (String r : new String[]{"ilmenite", "research_lunar_geology", "research_orbital_construction"}) d = d.withDiscovery(r);
                p.setAttached(ModAttachments.PLAYER, d);
                p.serverLevel().setDayTime(5000);
                p.serverLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT).set(false, p.server);
                p.serverLevel().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_WEATHER_CYCLE).set(false, p.server);
                p.serverLevel().setWeatherParameters(6000, 0, false, false);
                build(p);
                target = new Vec3(40, Y + 8, -14);
                p.teleportTo(p.serverLevel(), 40, Y + 8, -14, 0, 30);
            });
        });
        then(30, AutomationShots::inWorld, () -> {
            mc().options.hideGui = true;
            mc().options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            mc().options.fov().set(70);
        });
        if (!only.equals("audit")) {
            then(300, AutomationShots::arrived, () -> {});      // let the machines work a while (crops picked, pit started)
            Vec3 mid = new Vec3(MACHINES.length * 7, Y + 0.5, 5);
            scene("yard_overview", mid.add(-8, 10, -22), mid, 40);
            for (int i = 0; i < MACHINES.length; i++) {
                String m = MACHINES[i];
                Vec3 off = centre(i, false), on = centre(i, true);
                scene(m + "_idle", off.add(-1.4, 1.1, -2.4), off, 30);
                scene(m + "_working", on.add(-1.4, 1.1, -2.4), on, 30);
                scene(m + "_working_back", on.add(1.8, 1.6, 2.6), on, 30);
            }
            // the work areas: the harvester's field and the excavator's pit outline from above
            scene("crop_harvester_field", centre(0, true).add(-3, 7, -4), centre(0, true).add(0, -0.5, 5), 30);
            scene("excavator_area_outline", centre(1, true).add(-3.5, 6, -3.5), centre(1, true).add(0, -2, 3), 30);
            scene("excavator_area_idle_preview", centre(1, false).add(-3.5, 6, -3.5), centre(1, false).add(0, -2, 3), 30);
            // the same yard at night (lamps and displays)
            then(5, AutomationShots::inWorld, () -> onServer(p -> p.serverLevel().setDayTime(18000)));
            scene("yard_night", mid.add(-8, 6, -14), mid, 60);
            then(5, AutomationShots::inWorld, () -> onServer(p -> p.serverLevel().setDayTime(5000)));
            // the screens for review: 1280x720 at GUI 2 and 3
            then(5, AutomationShots::inWorld, () -> mc().options.hideGui = false);
            for (int sc : new int[]{2, 3}) {
                then(10, AutomationShots::inWorld, () -> window(1280, 720));
                then(15, () -> windowIs(1280, 720), () -> guiScale(sc));
                for (int i = 0; i < MACHINES.length; i++) {
                    int idx = i;
                    String m = MACHINES[i];
                    for (boolean on : new boolean[]{true, false}) {
                        if (!on && sc == 3) continue;          // idle screens once (GUI 2)
                        then(5, AutomationShots::inWorld, () -> open(idx, on));
                        then(20, AutomationShots::screenOpen, AutomationShots::mouseAway);
                        then(4, AutomationShots::screenOpen, () -> shot("screen_" + m + (on ? "_working" : "_idle") + "_gui" + sc));
                        if (m.equals("auto_fabricator") && on) {
                            then(2, AutomationShots::screenOpen, AutomationShots::blueprintsTab);
                            then(8, AutomationShots::screenOpen, AutomationShots::mouseAway);
                            then(4, AutomationShots::screenOpen, () -> shot("screen_auto_fabricator_blueprints_gui" + sc));
                        }
                        then(2, AutomationShots::inWorld, AutomationShots::close);
                    }
                }
            }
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
        then(5, AutomationShots::inWorld, () -> mc().options.hideGui = false);
        for (boolean pseudo : new boolean[]{false, true}) {
            then(5, AutomationShots::inWorld, () -> PseudoLocale.enable(pseudo));
            for (int[] size : SIZES) {
                int ww = size[0], wh = size[1];
                then(5, AutomationShots::inWorld, () -> window(ww, wh));
                for (int scale = 1; scale <= maxScale(ww, wh) && scale <= 4; scale++) {
                    int sc = scale;
                    String combo = ww + "x" + wh + "_gui" + sc + (pseudo ? "_pseudo" : "");
                    then(15, () -> windowIs(ww, wh), () -> guiScale(sc));
                    for (int i = 0; i < MACHINES.length; i++) {
                        int idx = i;
                        String m = MACHINES[i];
                        then(3, AutomationShots::inWorld, () -> {
                            close();
                            open(idx, true);
                        });
                        then(10, AutomationShots::screenOpen, AutomationShots::mouseAway);
                        then(3, () -> true, AutomationShots::mouseAway);
                        then(4, () -> true, () -> capture(m, combo, sc));
                        if (m.equals("auto_fabricator")) {
                            then(2, AutomationShots::screenOpen, AutomationShots::blueprintsTab);
                            then(6, AutomationShots::screenOpen, AutomationShots::mouseAway);
                            then(4, () -> true, () -> capture("auto_fabricator_blueprints", combo, sc));
                        }
                    }
                    then(2, () -> true, AutomationShots::close);
                }
            }
        }
    }
}
