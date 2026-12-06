package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModEntities;
import com.starhaven.registry.ModItems;
import com.starhaven.ship.CockpitVehicle;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.vehicle.ExosuitEntity;
import com.starhaven.vehicle.RoverEntity;
import com.starhaven.vehicle.SubmersibleEntity;
import com.starhaven.vehicle.VehicleEntity;
import com.starhaven.vehicle.VehicleSeats;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Stage 7A vehicle seats and cameras in a real client ({@code vehicle-shots} marker in build/vehicleshots, any world
 * as saves/vehicles; dev only, {@code -Dstarhaven.clientshot=true}; {@code ./gradlew runVehicleShots} under Xvfb). It
 * builds its own test ground at 7000, 7000 in the Overworld: a rover lane (a 1-block step, a staircase, a wall), an
 * exosuit lane, a pool for the Selkie with a wall at its far end, two chairs and a Skylark. Each vehicle is shot from
 * outside with a stand-in driver, in first person (ahead, head turned both ways, down, behind) and third person (back,
 * head turned, front), while really driving over the steps and into the wall (movement keys held), and on getting out.
 * While driving, every frame compares the camera with the eye of the seat as the cab is drawn that frame (logged as
 * {@code [vehicleshot] glue}): how far the first-person eye drifts in the cab, and how far it would be without the
 * Stage 7 rider tilt.
 */
public final class VehicleShots implements ClientModInitializer {

    private record Step(BooleanSupplier ready, Runnable action, int delay) {}

    private final Deque<Step> steps = new ArrayDeque<>();
    private int wait, stuck, total;
    private static final int X = 7000, Z = 7000;
    private static int y0;
    private static volatile boolean built;

    public static boolean active() {
        return Boolean.getBoolean("starhaven.clientshot") && Files.exists(Path.of("vehicle-shots"));
    }

    @Override
    public void onInitializeClient() {
        if (!active()) return;
        plan();
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        WorldRenderEvents.LAST.register(ctx -> Glue.frame(ctx.camera().getPosition(), ctx.tickCounter().getGameTimeDeltaPartialTick(true)));
    }

    private void then(int delay, BooleanSupplier ready, Runnable action) {
        steps.add(new Step(ready, action, delay));
    }

    private void then(int delay, Runnable action) {
        then(delay, VehicleShots::inWorld, action);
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
        if (mc.screen != null && mc.level != null && !(mc.screen instanceof net.minecraft.client.gui.screens.ReceivingLevelScreen)) mc.setScreen(null);
        if (++total > 20 * 60 * 20) {
            Starhaven.LOG.error("[vehicleshot] giving up after 20 minutes");
            mc.stop();
        }
        if (steps.isEmpty()) return;
        Step step = steps.peek();
        if (!step.ready().getAsBoolean()) {
            if (++stuck % 200 == 0) Starhaven.LOG.warn("[vehicleshot] waiting {} ticks; screen {}, level {}", stuck,
                mc.screen == null ? "none" : mc.screen.getClass().getName(), mc.level == null ? "none" : mc.level.dimension().location());
            if (stuck > 900) {
                Starhaven.LOG.error("[vehicleshot] step never became ready; skipped");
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
            Starhaven.LOG.error("[vehicleshot] step failed", t);
        }
    }

    // ------------------------------------------------------------------ helpers

    private static boolean inWorld() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.level != null && mc.getSingleplayerServer() != null;
    }

    private static void onServer(Consumer<ServerPlayer> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, "v7_" + name + ".png", mc.getMainRenderTarget(),
            msg -> Starhaven.LOG.info("[vehicleshot] {} -> {}", name, msg.getString()));
        var p = mc.player;
        if (p != null && p.getVehicle() != null) {
            Entity v = p.getVehicle();
            Starhaven.LOG.info("[vehicleshot] {}: rider rel {} bodyYaw {} vehicleYaw {} headYaw {}", name,
                p.position().subtract(v.position()), p.yBodyRot, v.getYRot(), p.getYHeadRot());
        }
    }

    private static void camera(CameraType type) {
        Minecraft.getInstance().options.setCameraType(type);
    }

    private static void gui(boolean visible) {
        Minecraft.getInstance().options.hideGui = !visible;
    }

    /** Turns the camera player's head relative to its vehicle (positive = to the right). */
    private static void look(float yawOffset, float pitch) {
        var pl = Minecraft.getInstance().player;
        if (pl == null) return;
        float base = pl.getVehicle() != null ? pl.getVehicle().getYRot() : pl.getYRot();
        pl.setYRot(base + yawOffset);
        pl.setYHeadRot(base + yawOffset);
        pl.setXRot(pitch);
        pl.yRotO = pl.getYRot();
        pl.xRotO = pl.getXRot();
        if (pl.getVehicle() != null) pl.getVehicle().onPassengerTurned(pl);
    }

    private static void key(KeyMapping k, boolean down) {
        k.setDown(down);
    }

    private static void releaseKeys() {
        var o = Minecraft.getInstance().options;
        key(o.keyUp, false);
        key(o.keyDown, false);
        key(o.keyLeft, false);
        key(o.keyRight, false);
        key(o.keyJump, false);
        key(o.keyShift, false);
    }

    private static <T extends Entity> T client(Class<T> type) {
        var mc = Minecraft.getInstance();
        for (Entity e : mc.level.entitiesForRendering()) if (type.isInstance(e)) return type.cast(e);
        return null;
    }

    /** Puts the flying camera player at a point (relative to the test ground) and aims it at another. */
    private static void viewFrom(ServerPlayer p, double x, double y, double z, double tx, double ty, double tz) {
        double dx = tx - x, dy = ty - y, dz = tz - z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        p.stopRiding();
        p.teleportTo(p.serverLevel(), X + x, y0 + y, Z + z, yaw, pitch);
    }

    private static final java.util.List<RemotePlayer> STAND_INS = new java.util.ArrayList<>();

    /** A suited stand-in driver (client only), seated by the vehicle's own passenger code. */
    private static void standIn(Entity vehicle) {
        var mc = Minecraft.getInstance();
        clearStandIns();
        var r = new RemotePlayer(mc.level, new com.mojang.authlib.GameProfile(java.util.UUID.nameUUIDFromBytes(
            ("starhaven-driver-" + vehicle.getType()).getBytes()), "Driver"));
        r.setId(-5200 - STAND_INS.size());
        r.moveTo(vehicle.getX(), vehicle.getY(), vehicle.getZ(), vehicle.getYRot(), 0);
        r.setYHeadRot(vehicle.getYRot() + 25);
        r.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SPACESUIT_HELMET));
        r.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SPACESUIT_CHESTPLATE));
        r.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
        r.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
        mc.level.addEntity(r);
        r.startRiding(vehicle, true);
        STAND_INS.add(r);
    }

    private static void clearStandIns() {
        var mc = Minecraft.getInstance();
        for (var r : STAND_INS) {
            r.stopRiding();
            mc.level.removeEntity(r.getId(), Entity.RemovalReason.DISCARDED);
        }
        STAND_INS.clear();
    }

    private static void fill(ServerLevel l, int x0, int y0r, int z0, int x1, int y1r, int z1, Block b) {
        for (int x = x0; x <= x1; x++) for (int y = y0r; y <= y1r; y++) for (int z = z0; z <= z1; z++) {
            l.setBlock(new BlockPos(X + x, y0 + y, Z + z), b.defaultBlockState(), 2);
        }
    }

    // ------------------------------------------------------------------ the test ground

    private static void build(ServerPlayer p) {
        ServerLevel l = p.server.overworld();
        l.setDayTime(5000);
        l.setWeatherParameters(20000, 0, false, false);
        for (int cx = -3; cx <= 4; cx++) for (int cz = -3; cz <= 5; cz++) l.getChunk((X >> 4) + cx, (Z >> 4) + cz);
        y0 = l.getHeight(Heightmap.Types.MOTION_BLOCKING, X, Z) + 1;
        fill(l, -24, -9, -10, 40, -1, 44, Blocks.SMOOTH_STONE);
        fill(l, -24, 0, -10, 40, 22, 44, Blocks.AIR);
        for (int x = -24; x <= 40; x += 8) fill(l, x, -1, -10, x, -1, 44, Blocks.POLISHED_ANDESITE);
        // rover lane (x -3..3, driving +z): a 1-block step at z 8, then a staircase (2 at z 15, 3 at z 16), a wall at z 24
        fill(l, -3, 0, 8, 3, 0, 23, Blocks.STONE_BRICKS);
        fill(l, -3, 1, 15, 3, 1, 23, Blocks.STONE_BRICKS);
        fill(l, -3, 2, 16, 3, 2, 23, Blocks.STONE_BRICKS);
        fill(l, -4, 0, 24, 4, 6, 25, Blocks.POLISHED_DEEPSLATE);
        // a slope beside it (half slabs then full steps, 1 rise per 2 blocks) for the roll
        // exosuit lane (x 9..13, driving +z): a 1-block step at z 6, a second at z 10, a wall at z 16
        fill(l, 9, 0, 6, 13, 0, 15, Blocks.STONE_BRICKS);
        fill(l, 9, 1, 10, 13, 1, 15, Blocks.STONE_BRICKS);
        fill(l, 8, 0, 16, 14, 7, 17, Blocks.POLISHED_DEEPSLATE);
        // the Selkie's pool (x -20..-10, z 0..24, water 7 deep), its far wall at z 25
        fill(l, -20, -8, 0, -10, -1, 24, Blocks.WATER);
        fill(l, -21, -9, -1, -21, -1, 25, Blocks.SMOOTH_STONE);
        fill(l, -9, -9, -1, -9, -1, 25, Blocks.SMOOTH_STONE);
        fill(l, -20, -9, 25, -10, 2, 25, Blocks.PRISMARINE_BRICKS);
        fill(l, -20, -9, -1, -10, -1, -1, Blocks.SMOOTH_STONE);
        // chairs: a cabin chair (the Wayfarer's bridge and cabin) and the Odyssey's captain's chair, facing north (-z)
        l.setBlock(new BlockPos(X + 22, y0, Z + 2), ModBlocks.CHAIR.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), 2);
        l.setBlock(new BlockPos(X + 26, y0, Z + 2), com.starhaven.odyssey.OdysseyDecor.CAPTAIN_CHAIR.defaultBlockState()
            .setValue(HorizontalDirectionalBlock.FACING, Direction.NORTH), 2);
        p.setGameMode(GameType.CREATIVE);
        p.getAbilities().flying = true;
        p.getAbilities().invulnerable = true;
        p.onUpdateAbilities();
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SPACESUIT_HELMET));
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SPACESUIT_CHESTPLATE));
        p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
        RoverEntity rover = ModEntities.ROVER.create(l);
        rover.moveTo(X + 0.5, y0, Z + 1.5, 0, 0);
        place(l, rover);
        ExosuitEntity exo = ModEntities.EXOSUIT.create(l);
        exo.moveTo(X + 11.5, y0, Z + 1.5, 0, 0);
        place(l, exo);
        SubmersibleEntity sub = ModEntities.SUBMERSIBLE.create(l);
        sub.moveTo(X - 15, y0 - 6, Z + 5.5, 0, 0);
        place(l, sub);
        SkylarkEntity sky = ModEntities.SKYLARK.create(l);
        sky.moveTo(X + 34.5, y0, Z + 6.5, 0, 0);
        l.addFreshEntity(sky);
        sky.setFuel(1000);
        sky.putOxygen(sky.oxygenCapacity());
        p.teleportTo(l, X + 6.5, y0 + 4, Z - 6.5, 0, 20);
        built = true;
    }

    private static void place(ServerLevel l, VehicleEntity v) {
        l.addFreshEntity(v);
        v.setEnergy(v.capacity());
        v.putOxygen(v.oxygenCapacity());
    }

    private static boolean ready() {
        var mc = Minecraft.getInstance();
        if (!built || mc.player == null || mc.level == null) return false;
        int cx = (X >> 4), cz = (Z >> 4);
        for (int dx = -2; dx <= 3; dx++) for (int dz = -1; dz <= 3; dz++) if (!mc.level.getChunkSource().hasChunk(cx + dx, cz + dz)) return false;
        return client(RoverEntity.class) != null && client(ExosuitEntity.class) != null && client(SubmersibleEntity.class) != null;
    }

    private static void ride(Class<? extends Entity> type) {
        onServer(p -> {
            Entity v = p.serverLevel().getEntitiesOfClass(type, p.getBoundingBox().inflate(80)).stream().findFirst().orElse(null);
            if (v != null) p.startRiding(v, true);
        });
    }

    private static boolean riding(Class<? extends Entity> type) {
        var pl = Minecraft.getInstance().player;
        return pl != null && type.isInstance(pl.getVehicle());
    }

    // ------------------------------------------------------------------ the plan

    private void plan() {
        then(60, () -> onServer(VehicleShots::build));
        then(60, VehicleShots::ready, () -> { gui(false); camera(CameraType.FIRST_PERSON); });
        vehicle("rover", RoverEntity.class, new double[]{0.5, 1.4, 2.4}, new double[][]{{3.4, 2.7, 5.2}, {3.9, 1.9, 2.3}, {0.5, 3.7, 4.6}, {-3.0, 2.4, -1.0}});
        drive("rover", RoverEntity.class, 0, new double[]{6.9, 13.9, 14.9}, new String[]{"first_step", "stairs_1", "stairs_2"}, 24 - 2.4);
        exit("rover", RoverEntity.class);
        vehicle("exosuit", ExosuitEntity.class, new double[]{11.5, 2.0, 1.6}, new double[][]{{13.6, 2.9, 3.9}, {14.2, 2.2, 1.6}, {11.5, 3.8, 3.6}, {9.0, 2.6, 4.0}});
        drive("exosuit", ExosuitEntity.class, 11.5, new double[]{5.3, 9.3}, new String[]{"first_step", "second_step"}, 16 - 1.3);
        exit("exosuit", ExosuitEntity.class);
        vehicle("selkie", SubmersibleEntity.class, new double[]{-15, -5.0, 6.75}, new double[][]{{-12.6, -4.0, 9.6}, {-12.3, -4.8, 6.75}, {-15, -2.8, 9.2}, {-17.6, -4.4, 2.0}});
        drive("selkie", SubmersibleEntity.class, -15, new double[]{12.0}, new String[]{"cruising"}, 25 - 2.7);
        exit("selkie", SubmersibleEntity.class);
        chairs();
        skylark();
        then(20, () -> {
            Glue.report();
            Minecraft.getInstance().stop();
        });
    }

    /** Outside with a stand-in driver, then seated: first person all round and third person. */
    private void vehicle(String n, Class<? extends Entity> type, double[] cab, double[][] views) {
        then(5, () -> standIn(client(type)));
        for (int i = 0; i < views.length; i++) {
            double[] v = views[i];
            int k = i;
            then(5, () -> onServer(p -> viewFrom(p, v[0], v[1], v[2], cab[0], cab[1], cab[2])));
            then(40, () -> shot(n + "_outside_driver_" + (k + 1)));
        }
        then(5, () -> { clearStandIns(); ride(type); });
        then(30, () -> riding(type), () -> { camera(CameraType.FIRST_PERSON); look(0, 5); });
        then(20, () -> shot(n + "_fp_ahead"));
        then(5, () -> { gui(true); look(0, 5); });
        then(15, () -> shot(n + "_fp_ahead_hud"));
        then(5, () -> { gui(false); look(-75, 5); });
        then(15, () -> shot(n + "_fp_head_left"));
        then(5, () -> look(75, 5));
        then(15, () -> shot(n + "_fp_head_right"));
        then(5, () -> look(0, 45));
        then(15, () -> shot(n + "_fp_down"));
        then(5, () -> look(150, 10));
        then(15, () -> shot(n + "_fp_behind"));
        then(5, () -> { camera(CameraType.THIRD_PERSON_BACK); look(0, 15); });
        then(20, () -> shot(n + "_3p_back"));
        then(5, () -> look(80, 15));
        then(20, () -> shot(n + "_3p_head_turned"));
        then(5, () -> { camera(CameraType.THIRD_PERSON_FRONT); look(-20, 10); });
        then(20, () -> shot(n + "_3p_front"));
        then(5, () -> { camera(CameraType.FIRST_PERSON); look(0, 5); });
    }

    /** Hold W and shoot (first and third person) as the vehicle crosses each mark, then again against the wall. */
    private void drive(String n, Class<? extends Entity> type, double x, double[] marks, String[] names, double wallStop) {
        then(5, () -> {
            // head straight down the lane first: the exosuit and the Selkie steer toward the view, and the head-turn
            // shots before this swung them round
            Entity v = client(type);
            if (v != null) {
                v.setYRot(0);
                v.yRotO = 0;
            }
            camera(CameraType.FIRST_PERSON);
            look(0, 8);
        });
        then(10, () -> { look(0, 8); Glue.start(n); key(Minecraft.getInstance().options.keyUp, true); });
        for (int i = 0; i < marks.length; i++) {
            double m = marks[i];
            String name = names[i];
            then(0, () -> { var v = client(type); return v != null && v.getZ() >= Z + m; }, () -> {
                camera(i2(name) ? CameraType.THIRD_PERSON_BACK : CameraType.FIRST_PERSON);
            });
            then(1, () -> shot(n + "_drive_" + name + (i2(name) ? "_3p" : "_fp")));
        }
        // against the wall: held there by the hull probe (its nose must not be in the wall)
        then(60, () -> { var v = client(type); return v != null && v.getDeltaMovement().horizontalDistanceSqr() < 1e-4 && v.getZ() > Z + wallStop - 4; },
            () -> camera(CameraType.FIRST_PERSON));
        then(10, () -> shot(n + "_wall_fp"));
        then(5, () -> { camera(CameraType.THIRD_PERSON_BACK); look(-50, 20); });
        then(20, () -> {
            shot(n + "_wall_3p");
            var v = client(type);
            if (v instanceof VehicleEntity ve) {
                double[] h = hullOf(ve);
                Starhaven.LOG.info("[vehicleshot] {} stopped at the wall: centre z {} (wall face z {}), nose at {} -> {} blocks from the wall",
                    n, String.format("%.3f", v.getZ() - Z), wallStop + (n.equals("rover") ? 2.4 : n.equals("selkie") ? 2.7 : 1.3),
                    String.format("%.3f", v.getZ() - Z + h[0]), String.format("%.3f", wallStop + (n.equals("rover") ? 2.4 : n.equals("selkie") ? 2.7 : 1.3) - (v.getZ() - Z + h[0])));
            }
        });
        then(5, () -> { key(Minecraft.getInstance().options.keyUp, false); Glue.stop(); camera(CameraType.FIRST_PERSON); });
    }

    private static boolean i2(String name) {
        return name.endsWith("_2") || name.equals("second_step");
    }

    private static double[] hullOf(VehicleEntity v) {
        if (v instanceof RoverEntity) return new double[]{VehicleSeats.ROVER_NOSE};
        if (v instanceof ExosuitEntity) return new double[]{VehicleSeats.EXOSUIT_NOSE};
        return new double[]{VehicleSeats.SUBMARINE_NOSE};
    }

    /** Sneak to get out (the real dismount), then look at where you stand. */
    private void exit(String n, Class<? extends Entity> type) {
        then(5, () -> { releaseKeys(); key(Minecraft.getInstance().options.keyShift, true); });
        then(10, () -> !riding(type), () -> key(Minecraft.getInstance().options.keyShift, false));
        then(10, () -> {
            var pl = Minecraft.getInstance().player;
            var v = client(type);
            var box = pl.getBoundingBox();
            boolean free = pl.level().noCollision(pl, box.deflate(1e-3)) && (v == null || !box.intersects(v.getBoundingBox()));
            boolean wet = pl.isEyeInFluid(net.minecraft.tags.FluidTags.WATER);
            Starhaven.LOG.info("[vehicleshot] {} exit: at {} rel {}, free={}, head under water={}, air {}", n, pl.position(),
                v == null ? "?" : pl.position().subtract(v.position()), free, wet, pl.getAirSupply());
            if (v != null) {
                double dx = v.getX() - pl.getX(), dz = v.getZ() - pl.getZ();
                pl.setYRot((float) Math.toDegrees(Math.atan2(-dx, dz)));
                pl.setXRot(20);
            }
            camera(CameraType.FIRST_PERSON);
        });
        then(15, () -> shot(n + "_exit_fp"));
        then(5, () -> camera(CameraType.THIRD_PERSON_BACK));
        then(20, () -> shot(n + "_exit_3p"));
        then(5, () -> camera(CameraType.FIRST_PERSON));
    }

    private void chairs() {
        then(5, () -> onServer(p -> {
            viewFrom(p, 24, 2, -3, 24, 1, 2);
            com.starhaven.furniture.Furniture.sit(p, new BlockPos(X + 22, y0, Z + 2), 0.5);
        }));
        then(30, () -> { camera(CameraType.THIRD_PERSON_FRONT); look(-30, 15); });
        then(20, () -> shot("chair_3p_front"));
        then(5, () -> { camera(CameraType.THIRD_PERSON_BACK); look(110, 20); });
        then(20, () -> shot("chair_3p_head_turned"));
        then(5, () -> { camera(CameraType.FIRST_PERSON); look(0, 30); });
        then(15, () -> shot("chair_fp_down"));
        then(5, () -> onServer(p -> {
            p.stopRiding();
            com.starhaven.furniture.Furniture.sit(p, new BlockPos(X + 26, y0, Z + 2), 0.5625);
        }));
        then(30, () -> { camera(CameraType.THIRD_PERSON_FRONT); look(-30, 15); });
        then(20, () -> shot("captain_chair_3p_front"));
        then(5, () -> { camera(CameraType.THIRD_PERSON_BACK); look(-100, 20); });
        then(20, () -> shot("captain_chair_3p_side"));
        then(5, () -> { camera(CameraType.FIRST_PERSON); key(Minecraft.getInstance().options.keyShift, true); });
        then(10, () -> key(Minecraft.getInstance().options.keyShift, false));
        then(10, () -> {
            var pl = Minecraft.getInstance().player;
            Starhaven.LOG.info("[vehicleshot] captain chair exit: rel {} free={}", pl.position().subtract(X + 26.5, y0, Z + 2.5),
                pl.level().noCollision(pl, pl.getBoundingBox().deflate(1e-3)));
            pl.setYRot(180);
            pl.setXRot(25);
        });
        then(15, () -> shot("captain_chair_exit_fp"));
    }

    /** The Skylark's climb-out: the pilot pitches with the cockpit (first and third person). */
    private void skylark() {
        then(5, () -> onServer(p -> {
            viewFrom(p, 30.5, 2, 6.5, 34.5, 1.5, 6.5);
            p.setGameMode(GameType.SURVIVAL);
            p.getAbilities().invulnerable = true;
            p.onUpdateAbilities();
        }));
        then(20, () -> ride(SkylarkEntity.class));
        then(30, () -> riding(SkylarkEntity.class), () -> { camera(CameraType.FIRST_PERSON); look(0, 5); });
        then(15, () -> shot("skylark_landed_fp"));
        then(5, () -> { camera(CameraType.THIRD_PERSON_BACK); look(70, 12); });
        then(20, () -> shot("skylark_landed_3p_head_turned"));
        then(5, () -> onServer(p -> {
            if (p.getVehicle() instanceof SkylarkEntity s) s.launch(com.starhaven.space.Destination.surface(com.starhaven.world.Planets.MOON));
        }));
        then(0, () -> Minecraft.getInstance().player.getVehicle() instanceof SkylarkEntity s && s.state() == SkylarkEntity.State.LAUNCHING
            && s.stateTicks() >= 72 + SkylarkEntity.HOLD_TICKS, () -> { Minecraft.getInstance().setScreen(null); camera(CameraType.THIRD_PERSON_BACK); look(80, 10); });
        then(2, () -> shot("skylark_climbout_3p_side"));
        then(1, () -> { camera(CameraType.FIRST_PERSON); look(0, 5); });
        then(2, () -> shot("skylark_climbout_fp"));
    }

    // ------------------------------------------------------------------ is the eye glued to the cab?

    /**
     * Per frame while driving: the camera against the eye of the generated seat in the cab exactly as drawn this frame
     * (vehicle position, yaw, tilt and bob interpolated with the frame's partial tick). {@code drift} is how far the
     * camera is from it (the cab moving around the eye); {@code old} is how far the Stage 6 camera (upright seat, untilted
     * eye) would have been from it in the same frame.
     */
    static final class Glue {
        static String name;
        static double drift, driftSum, old;
        static int frames;
        static final java.util.List<String> lines = new java.util.ArrayList<>();

        static void start(String n) {
            name = n;
            drift = driftSum = old = 0;
            frames = 0;
        }

        static void stop() {
            if (name == null) return;
            String line = String.format("%s: %d frames, eye drift in the cab max %.3f px, mean %.3f px; Stage 6 camera would be up to %.2f px off",
                name, frames, drift * 16, frames == 0 ? 0 : driftSum / frames * 16, old * 16);
            lines.add(line);
            Starhaven.LOG.info("[vehicleshot] glue {}", line);
            name = null;
        }

        static void report() {
            for (String l : lines) Starhaven.LOG.info("[vehicleshot] glue summary {}", l);
        }

        static void frame(Vec3 cam, float partial) {
            var mc = Minecraft.getInstance();
            if (name == null || mc.player == null || !mc.options.getCameraType().isFirstPerson()) return;
            if (!(mc.player.getVehicle() instanceof VehicleEntity v)) return;
            double up, fwd;
            if (v instanceof RoverEntity) { up = VehicleSeats.ROVER_UP; fwd = VehicleSeats.ROVER_FORWARD; }
            else if (v instanceof ExosuitEntity) { up = VehicleSeats.EXOSUIT_UP; fwd = VehicleSeats.EXOSUIT_FORWARD; }
            else { up = VehicleSeats.SUBMARINE_UP; fwd = VehicleSeats.SUBMARINE_FORWARD; }
            double eyeAboveSeat = mc.player.getEyeHeight() - 0.6;
            Vec3 base = new Vec3(Mth.lerp(partial, v.xo, v.getX()), Mth.lerp(partial, v.yo, v.getY()), Mth.lerp(partial, v.zo, v.getZ()));
            float frame = (180.0F - Mth.rotLerp(partial, v.yRotO, v.getYRot())) * Mth.DEG_TO_RAD;
            CockpitVehicle cv = v;
            Quaternionf tilt = new Quaternionf().rotateX(cv.riderPitch(partial) * Mth.DEG_TO_RAD).rotateZ(cv.riderRoll(partial) * Mth.DEG_TO_RAD);
            Vector3f eye = tilt.transform(new Vector3f(0, (float) (up + eyeAboveSeat), (float) -fwd)).add(0, v.riderLift(partial), 0).rotateY(frame);
            Vec3 want = base.add(eye.x, eye.y, eye.z);
            Vector3f flat = new Vector3f(0, (float) (up + eyeAboveSeat), (float) -fwd).rotateY(frame);
            double d = cam.distanceTo(want), o = base.add(flat.x, flat.y, flat.z).distanceTo(want);
            drift = Math.max(drift, d);
            driftSum += d;
            old = Math.max(old, o);
            frames++;
        }
    }
}
