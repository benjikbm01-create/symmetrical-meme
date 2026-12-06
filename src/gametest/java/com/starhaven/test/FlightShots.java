package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.client.screen.NavigationScreen;
import com.starhaven.machine.DockingPortBlockEntity;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModEntities;
import com.starhaven.registry.ModItems;
import com.starhaven.ship.LocalTrips;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.space.Destination;
import com.starhaven.space.Dock;
import com.starhaven.space.Panels;
import com.starhaven.world.Planets;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Stage 7K flight in a real client ({@code flight-shots} marker in build/flightshots, any Overworld save as
 * saves/flight; dev only, {@code -Dstarhaven.clientshot=true}; {@code ./gradlew runFlightShots} under Xvfb). It builds its
 * own field at 7400, 7400 with two Docking Port pads and two Kestrels, then:
 * <ol>
 *   <li>from the pilot seat: the Navigation Surface tab (pads, the region map, a region chosen), ground maneuvering
 *       (HUD, first and third person), a countdown aborted with G, then a pad trip (countdown, ignition, lift-off, the
 *       lane, the descent burn, docked);</li>
 *   <li>from the ground beside the field, a second Kestrel flown by a stand-in pilot (a real server player without a
 *       client): maneuvering, the countdown with the igniters, ignition on the clamps, the lift-off and pitch-over,
 *       then its descent burn and touchdown on the other pad;</li>
 *   <li>in the lunar orbit: a real Stage 7C wreck sighted, the Surface tab listing it, the hop and the ship keeping
 *       station beside it.</li>
 * </ol>
 * Files land in screenshots/ as {@code f7_*.png}; the phase (SkylarkEntity.FlightPhase) is logged with each shot.
 */
public final class FlightShots implements ClientModInitializer {

    private record Step(BooleanSupplier ready, Runnable action, int delay) {}

    private final Deque<Step> steps = new ArrayDeque<>();
    private int wait, stuck, total;
    private static final int X = 7400, Z = 7400;
    private static volatile int y0;
    private static volatile boolean built;
    private static volatile UUID mine, orbitShip;
    private static volatile String regionCode = "", padCode = "", wreckCode = "";
    private static volatile BlockPos wreck;

    public static boolean active() {
        return Boolean.getBoolean("starhaven.clientshot") && Files.exists(Path.of("flight-shots"));
    }

    @Override
    public void onInitializeClient() {
        if (!active()) return;
        plan();
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void then(int delay, BooleanSupplier ready, Runnable action) {
        steps.add(new Step(ready, action, delay));
    }

    private void then(int delay, Runnable action) {
        then(delay, FlightShots::inWorld, action);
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
        if (++total > 20 * 60 * 20) {
            Starhaven.LOG.error("[flightshot] giving up after 20 minutes");
            mc.stop();
        }
        if (steps.isEmpty()) return;
        Step step = steps.peek();
        if (!step.ready().getAsBoolean()) {
            if (++stuck % 200 == 0) Starhaven.LOG.warn("[flightshot] waiting {} ticks; screen {}, level {}", stuck,
                mc.screen == null ? "none" : mc.screen.getClass().getName(), mc.level == null ? "none" : mc.level.dimension().location());
            if (stuck > 2400) {
                Starhaven.LOG.error("[flightshot] step never became ready; skipped");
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
            Starhaven.LOG.error("[flightshot] step failed", t);
        }
    }

    // ------------------------------------------------------------------ helpers

    private static boolean inWorld() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.level != null && mc.getSingleplayerServer() != null;
    }

    private static void onServer(Consumer<ServerPlayer> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> {
            try {
                action.accept(server.getPlayerList().getPlayer(Minecraft.getInstance().player.getUUID()));
            } catch (Throwable t) {
                Starhaven.LOG.error("[flightshot] server step failed", t);
            }
        });
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, "f7_" + name + ".png", mc.getMainRenderTarget(),
            msg -> Starhaven.LOG.info("[flightshot] {} -> {}", name, msg.getString()));
        SkylarkEntity s = clientShip(mine);
        if (s == null && mc.player != null && mc.player.getVehicle() instanceof SkylarkEntity v) s = v;
        Starhaven.LOG.info("[flightshot] {}: ship {} {} {}", name,
            s == null ? "-" : s.state(), s == null ? "-" : s.flightPhase(), s == null ? "-" : String.format("%.2f", s.phaseProgress(0)));
    }

    private static void camera(CameraType type) {
        Minecraft.getInstance().options.setCameraType(type);
    }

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

    private static SkylarkEntity clientShip(UUID id) {
        var mc = Minecraft.getInstance();
        if (id == null || mc.level == null) return null;
        for (Entity e : mc.level.entitiesForRendering()) if (e instanceof SkylarkEntity s && s.getUUID().equals(id)) return s;
        return null;
    }

    private static SkylarkEntity serverShip(UUID id) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        for (ServerLevel l : server.getAllLevels()) {
            Entity e = l.getEntity(id);
            if (e instanceof SkylarkEntity s) return s;
        }
        return null;
    }

    /** The ship the given player rides on the server (a new entity after each crossing). */
    private static SkylarkEntity riddenBy(ServerPlayer p) {
        return p != null && p.getVehicle() instanceof SkylarkEntity s ? s : null;
    }

    private static boolean phase(UUID id, SkylarkEntity.State state, int minTicks) {
        SkylarkEntity s = clientShip(id);
        return s != null && s.state() == state && s.stateTicks() >= minTicks;
    }

    private static void fill(ServerLevel l, int x0, int y0r, int z0, int x1, int y1r, int z1, Block b) {
        for (int x = x0; x <= x1; x++) for (int y = y0r; y <= y1r; y++) for (int z = z0; z <= z1; z++) {
            l.setBlock(new BlockPos(X + x, y0 + y, Z + z), b.defaultBlockState(), 2);
        }
    }

    private static CompoundTag ref(SkylarkEntity s) {
        CompoundTag r = new CompoundTag();
        r.putInt("ship", s.getId());
        return r;
    }

    private static void suit(ServerPlayer p) {
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SPACESUIT_HELMET));
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SPACESUIT_CHESTPLATE));
        p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
        com.starhaven.survival.Oxygen.fill(p, 100_000);
    }

    /** A Docking Port at (x, z) facing east (its pad 3+ blocks east), established for {@code who}. */
    private static Dock pad(ServerLevel l, int x, int z, String name, UUID who) {
        BlockPos port = new BlockPos(X + x, y0, Z + z);
        l.setBlockAndUpdate(port, ModBlocks.DOCKING_PORT.defaultBlockState().setValue(com.starhaven.block.MachineBlock.FACING, Direction.EAST));
        Dock d = ((DockingPortBlockEntity) l.getBlockEntity(port)).ensureRegistered(name);
        d.name = name;
        d.established.add(who);
        com.starhaven.space.SpaceData.get(l.getServer()).touch();
        return d;
    }

    private static SkylarkEntity kestrel(ServerLevel l, double x, double y, double z, float yaw) {
        SkylarkEntity k = ModEntities.KESTREL.create(l);
        k.moveTo(x, y, z, yaw, 0);
        l.addFreshEntity(k);
        k.setFuel(k.stats().fuelCapacity());
        k.putOxygen(k.oxygenCapacity());
        return k;
    }

    // ------------------------------------------------------------------ the field

    private static void build(ServerPlayer p) {
        ServerLevel l = p.server.overworld();
        l.setDayTime(6000);
        l.setWeatherParameters(20000, 0, false, false);
        l.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT).set(false, p.server);
        for (int cx = -5; cx <= 6; cx++) for (int cz = -6; cz <= 5; cz++) l.getChunk((X >> 4) + cx, (Z >> 4) + cz);
        y0 = l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, X, Z) + 1;
        fill(l, -30, -6, -60, 70, -1, 40, Blocks.SMOOTH_STONE);
        fill(l, -30, 0, -60, 70, 40, 40, Blocks.AIR);
        for (int x = -30; x <= 70; x += 10) fill(l, x, -1, -60, x, -1, 40, Blocks.POLISHED_ANDESITE);
        // a low bank of rock along the east side, a few crates by the pads
        fill(l, 62, 0, -60, 70, 2, 40, Blocks.STONE);
        fill(l, 63, 3, -50, 70, 5, 30, Blocks.ANDESITE);
        p.setGameMode(GameType.SURVIVAL);
        p.getAbilities().invulnerable = true;
        p.onUpdateAbilities();
        suit(p);
        // every hint already seen, so no first-time hint covers the HUD in the shots
        var pd = p.getAttachedOrCreate(com.starhaven.registry.ModAttachments.PLAYER);
        for (String id : com.starhaven.guide.Hints.ALL) pd = pd.withHint(id);
        p.setAttached(com.starhaven.registry.ModAttachments.PLAYER, pd);
        // mine: a Kestrel at the field's centre and a pad 60 blocks north
        SkylarkEntity k1 = kestrel(l, X + 0.5, y0, Z + 0.5, 180);
        mine = k1.getUUID();
        Dock north = pad(l, -3, -55, "North Pad", p.getUUID());
        // a second pad 40 blocks east, for the pad trip watched from outside
        pad(l, 37, -28, "East Pad", p.getUUID());
        p.teleportTo(l, X + 0.5, y0, Z + 3.5, 180, 0);
        p.startRiding(k1, true);
        // the codes the screens and launches use (worked out by the server, as Navigation would)
        regionCode = LocalTrips.regionTrip(k1, X + 0, Z - 1000).destination().encode();
        padCode = Destination.dock(north, Planets.EARTH).encode();
        built = true;
        Starhaven.LOG.info("[flightshot] field at {}, {} y {}; north pad {} region {}", X, Z, y0, padCode, regionCode);
    }

    // ------------------------------------------------------------------ the plan

    private void plan() {
        then(100, () -> {
            Minecraft.getInstance().options.hideGui = false;
            onServer(FlightShots::build);
        });
        then(80, () -> built && Minecraft.getInstance().player.getVehicle() instanceof SkylarkEntity, () -> {
            camera(CameraType.THIRD_PERSON_BACK);
            look(25, 18);
        });
        cockpit();
        outside();
        derelict();
        then(20, () -> {
            Starhaven.LOG.info("[flightshot] done");
            Minecraft.getInstance().stop();
        });
    }

    /** 1. From the pilot seat. */
    private void cockpit() {
        then(30, () -> shot("01_landed_hud_3p"));
        // Navigation, Surface tab: pads and the region map, then a region chosen
        then(5, () -> onServer(Panels::openShuttleNav));
        then(10, () -> Minecraft.getInstance().screen instanceof NavigationScreen, () -> ((NavigationScreen) Minecraft.getInstance().screen).showTab(NavigationScreen.Tab.SURFACE));
        then(25, () -> shot("02_nav_surface_pads"));
        then(5, () -> { if (Minecraft.getInstance().screen instanceof NavigationScreen n) n.chooseLocal(regionCode); });
        then(15, () -> shot("03_nav_surface_region"));
        then(5, () -> Minecraft.getInstance().setScreen(null));
        // ground maneuvering: G, then W held (the client sends the keys; the server moves the ship)
        then(10, () -> onServer(p -> riddenBy(p).command(p, "maneuver")));
        then(10, () -> phase(mine, SkylarkEntity.State.MANEUVER, 10), () -> Minecraft.getInstance().options.keyUp.setDown(true));
        then(40, () -> shot("04_maneuver_hud_3p"));
        then(1, () -> { Minecraft.getInstance().options.keyUp.setDown(false); Minecraft.getInstance().options.keyRight.setDown(true); });
        then(25, () -> { Minecraft.getInstance().options.keyRight.setDown(false); camera(CameraType.FIRST_PERSON); look(0, 12); });
        then(10, () -> shot("05_maneuver_hud_fp"));
        then(1, () -> { camera(CameraType.THIRD_PERSON_BACK); look(-30, 15); onServer(p -> riddenBy(p).command(p, "maneuver")); });
        then(8, () -> shot("06_setting_down_3p"));
        // a countdown, aborted with G
        then(10, () -> phase(mine, SkylarkEntity.State.LANDED, 30), () -> onServer(p -> Panels.act(p, Panels.NAV, ref(riddenBy(p)), "launch", padCode)));
        then(5, () -> phase(mine, SkylarkEntity.State.COUNTDOWN, 35), () -> shot("07_countdown_hud_3p"));
        then(1, () -> onServer(p -> riddenBy(p).command(p, "maneuver")));
        then(6, () -> phase(mine, SkylarkEntity.State.LANDED, 1), () -> shot("08_countdown_aborted_3p"));
        // the pad trip for real: countdown, ignition, lift-off, the lane, the descent burn, docked
        then(30, () -> onServer(p -> Panels.act(p, Panels.NAV, ref(riddenBy(p)), "launch", padCode)));
        then(0, () -> phase(mine, SkylarkEntity.State.COUNTDOWN, 60), () -> { camera(CameraType.FIRST_PERSON); look(0, 5); });
        then(2, () -> shot("09_countdown_hud_fp"));
        then(0, () -> phase(mine, SkylarkEntity.State.LAUNCHING, 12), () -> { camera(CameraType.THIRD_PERSON_BACK); look(60, 12); });
        then(2, () -> shot("10_ignition_hud_3p"));
        then(0, () -> phase(mine, SkylarkEntity.State.LAUNCHING, SkylarkEntity.HOLD_TICKS + 45), () -> look(75, 25));
        then(2, () -> shot("11_liftoff_hud_3p"));
        then(0, () -> Minecraft.getInstance().player.getVehicle() instanceof SkylarkEntity s
            && (s.state() == SkylarkEntity.State.TRANSIT || s.state() == SkylarkEntity.State.ARRIVING), () -> look(30, 8));
        then(1, () -> shot("12_cruise_lane_3p"));
        then(0, () -> phase(mine, SkylarkEntity.State.ARRIVING, 70), () -> look(40, 30));
        then(2, () -> shot("13_descent_burn_hud_3p"));
        then(0, () -> phase(mine, SkylarkEntity.State.LANDED, 3), () -> look(50, 20));
        then(2, () -> shot("14_docked_north_pad_3p"));
    }

    /** A client-only camera stand-in at a fixed point outside (the pilot stays seated; the view is from here). */
    private static net.minecraft.world.entity.decoration.ArmorStand cam;

    private static void cameraAt(double x, double y, double z) {
        var mc = Minecraft.getInstance();
        if (cam == null || cam.level() != mc.level) {
            cam = new net.minecraft.world.entity.decoration.ArmorStand(net.minecraft.world.entity.EntityType.ARMOR_STAND, mc.level);
            cam.setId(-6100);
            cam.setInvisible(true);
            cam.setNoGravity(true);
            mc.level.addEntity(cam);
        }
        cam.moveTo(X + x, y0 + y, Z + z, 0, 0);
        cam.xo = cam.getX(); cam.yo = cam.getY(); cam.zo = cam.getZ();
        mc.setCameraEntity(cam);
        camera(CameraType.FIRST_PERSON);
        Minecraft.getInstance().options.hideGui = true;
    }

    /** Points the outside camera at the pilot's ship ({@code up} blocks above its base). */
    private static void camAim(double up) {
        var mc = Minecraft.getInstance();
        if (cam == null || !(mc.player.getVehicle() instanceof SkylarkEntity s)) return;
        Vec3 eye = cam.getEyePosition();
        Vec3 at = s.position().add(0, up, 0);
        double dx = at.x - eye.x, dy = at.y - eye.y, dz = at.z - eye.z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        cam.setYRot(yaw); cam.yRotO = yaw; cam.setYHeadRot(yaw); cam.yHeadRotO = yaw; cam.yBodyRot = yaw; cam.yBodyRotO = yaw;
        cam.setXRot(pitch); cam.xRotO = pitch;
    }

    private static void insideAgain() {
        var mc = Minecraft.getInstance();
        mc.setCameraEntity(mc.player);
        mc.options.hideGui = false;
    }

    private static boolean myPhase(SkylarkEntity.State state, int minTicks) {
        return Minecraft.getInstance().player.getVehicle() instanceof SkylarkEntity s && s.state() == state && s.stateTicks() >= minTicks;
    }

    /** 2. From outside: the same pilot, the view from a fixed point beside the pads (GUI hidden). */
    private void outside() {
        // the Kestrel stands on North Pad (about 0, -55); the camera 18 blocks to its south-east
        then(10, () -> { cameraAt(9.5, 1.6, -43.5); camAim(1.5); });
        then(10, () -> { camAim(1.5); shot("20_outside_parked"); });
        // ground maneuvering: a low hover, nudged forward
        then(1, () -> onServer(p -> riddenBy(p).command(p, "maneuver")));
        then(0, () -> myPhase(SkylarkEntity.State.MANEUVER, 10), () -> camAim(1.5));
        for (int i = 0; i < 14; i++) then(3, () -> onServer(p -> { SkylarkEntity s = riddenBy(p); if (s != null) s.maneuverInput(p, 1, 0, 0); }));
        then(1, () -> camAim(1.5));
        then(2, () -> shot("21_outside_maneuver_hover"));
        then(5, () -> onServer(p -> { SkylarkEntity s = riddenBy(p); s.maneuverInput(p, 0, 0, 0); s.command(p, "maneuver"); }));
        // the launch: a pad trip to East Pad (about 40, -28), watched from the same place
        then(40, () -> myPhase(SkylarkEntity.State.LANDED, 30), () -> onServer(p -> {
            SkylarkEntity s = riddenBy(p);
            var trips = LocalTrips.pads(s, p);
            Starhaven.LOG.info("[flightshot] pads from here: {}", trips.stream().map(t -> t.name().getString() + (t.problem() == null ? "" : " (" + t.problem().getString() + ")")).toList());
            // a slower world while the sequence is watched: llvmpipe draws only a few frames a second, and the short
            // phases (the last seconds of the countdown, the hold-down) would fall between frames at 20 ticks a second
            p.server.tickRateManager().setTickRate(5f);
            for (var t : trips) if (t.problem() == null && t.name().getString().equals("East Pad")) { Panels.act(p, Panels.NAV, ref(s), "launch", t.destination().encode()); break; }
        }));
        then(0, () -> myPhase(SkylarkEntity.State.COUNTDOWN, 40), () -> camAim(1.5));
        then(1, () -> shot("22_outside_countdown"));
        then(0, () -> myPhase(SkylarkEntity.State.COUNTDOWN, SkylarkEntity.COUNTDOWN_TICKS - 14), () -> camAim(1.5));
        then(1, () -> shot("23_outside_countdown_igniters"));
        then(0, () -> myPhase(SkylarkEntity.State.LAUNCHING, 15), () -> camAim(1.5));
        then(1, () -> shot("24_outside_ignition_holddown"));
        then(0, () -> myPhase(SkylarkEntity.State.LAUNCHING, SkylarkEntity.HOLD_TICKS + 20), () -> camAim(1));
        then(1, () -> shot("25_outside_liftoff"));
        then(0, () -> myPhase(SkylarkEntity.State.LAUNCHING, SkylarkEntity.HOLD_TICKS + 55), () -> camAim(0));
        then(1, () -> shot("26_outside_climb"));
        then(0, () -> myPhase(SkylarkEntity.State.LAUNCHING, SkylarkEntity.HOLD_TICKS + 90), () -> camAim(0));
        then(1, () -> shot("27_outside_pitch_over"));
        // the landing on East Pad: the camera moves to watch it (the client entity is new after the lane)
        then(0, () -> myPhase(SkylarkEntity.State.ARRIVING, 1), () -> { cameraAt(26.5, 1.6, -14.5); camAim(0); });
        then(0, () -> myPhase(SkylarkEntity.State.ARRIVING, 45), () -> camAim(0));
        then(1, () -> shot("28_outside_descent_burn_high"));
        then(0, () -> myPhase(SkylarkEntity.State.ARRIVING, 120), () -> camAim(0.5));
        then(1, () -> shot("29_outside_descent_burn_low"));
        then(0, () -> myPhase(SkylarkEntity.State.LANDED, 2), () -> camAim(1));
        then(1, () -> shot("30_outside_touchdown"));
        then(1, () -> onServer(p -> p.server.tickRateManager().setTickRate(20f)));
        then(30, () -> { camAim(1); shot("31_outside_docked_east_pad"); });
        then(2, FlightShots::insideAgain);
    }

    /** 3. The lunar orbit: a wreck sighted, listed, and the ship keeping station beside it. */
    private void derelict() {
        then(10, () -> onServer(p -> {
            ServerLevel orbit = p.server.getLevel(Planets.LUNAR_ORBIT_KEY);
            int x = 9_600, z = 9_600;
            for (int cx = -2; cx <= 7; cx++) for (int cz = -2; cz <= 2; cz++) orbit.getChunk((x >> 4) + cx, (z >> 4) + cz);
            SkylarkEntity k = kestrel(orbit, x + 0.5, 100, z + 0.5, 270);
            orbitShip = k.getUUID();
            mine = orbitShip;
            p.stopRiding();
            p.teleportTo(orbit, x + 0.5, 100, z + 3.5, 0, 0);
            var feature = orbit.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.CONFIGURED_FEATURE)
                .get(Starhaven.id("wreck_lunar_orbit"));
            BlockPos origin = new BlockPos(x + 72, 100, z + 4);
            feature.place(orbit, orbit.getChunkSource().getGenerator(), net.minecraft.util.RandomSource.create(5), origin);
            for (var be : orbit.getChunkAt(origin).getBlockEntities().values()) {
                if (be instanceof net.minecraft.world.level.block.entity.BarrelBlockEntity && com.starhaven.ship.Derelicts.isWreck(orbit, be.getBlockPos())) wreck = be.getBlockPos();
            }
            Starhaven.LOG.info("[flightshot] lunar-orbit wreck at {}", wreck);
        }));
        then(60, () -> Minecraft.getInstance().level.dimension() == Planets.LUNAR_ORBIT_KEY, () -> onServer(p -> {
            SkylarkEntity k = serverShip(orbitShip);
            if (k != null) p.startRiding(k, true);
        }));
        then(20, () -> Minecraft.getInstance().player.getVehicle() instanceof SkylarkEntity, () -> { camera(CameraType.THIRD_PERSON_BACK); look(-90, 10); });
        then(60, () -> wreck != null && com.starhaven.space.SpaceData.get(Minecraft.getInstance().getSingleplayerServer()).wreckAt(Planets.LUNAR_ORBIT_KEY, wreck) != null,
            () -> shot("40_orbit_derelict_sighted_3p"));
        then(5, () -> onServer(Panels::openShuttleNav));
        then(10, () -> Minecraft.getInstance().screen instanceof NavigationScreen, () -> ((NavigationScreen) Minecraft.getInstance().screen).showTab(NavigationScreen.Tab.SURFACE));
        then(25, () -> shot("41_nav_surface_orbit_derelict"));
        then(5, () -> {
            Minecraft.getInstance().setScreen(null);
            onServer(p -> {
                SkylarkEntity k = riddenBy(p);
                var trips = com.starhaven.ship.Derelicts.trips(k, p);
                Starhaven.LOG.info("[flightshot] derelicts listed: {}", trips.stream().map(t -> t.name().getString() + " " + t.distance()
                    + (t.problem() == null ? "" : " (" + t.problem().getString() + ")")).toList());
                var known = com.starhaven.space.SpaceData.get(p.server).wreckAt(Planets.LUNAR_ORBIT_KEY, wreck);
                for (var trip : trips) {
                    if (known != null && trip.destination().wreck() == known.id) Panels.act(p, Panels.NAV, ref(k), "launch", trip.destination().encode());
                }
            });
        });
        then(0, () -> phase(mine, SkylarkEntity.State.COUNTDOWN, 50), () -> shot("42_orbit_countdown_3p"));
        then(0, () -> Minecraft.getInstance().player.getVehicle() instanceof SkylarkEntity s && s.state() == SkylarkEntity.State.LANDED
            && s.level().dimension() == Planets.LUNAR_ORBIT_KEY && s.stateTicks() > 30, () -> {
            mine = Minecraft.getInstance().player.getVehicle().getUUID();
            var pl = Minecraft.getInstance().player;
            Vec3 eye = pl.getEyePosition();
            double dx = wreck.getX() + 0.5 - eye.x, dz = wreck.getZ() + 0.5 - eye.z;
            float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
            float rel = yaw - pl.getVehicle().getYRot();
            camera(CameraType.THIRD_PERSON_BACK);
            look(rel, 12);
        });
        then(5, () -> shot("43_orbit_beside_derelict_3p"));
        then(2, () -> { camera(CameraType.FIRST_PERSON); });
        then(5, () -> shot("44_orbit_beside_derelict_fp"));
    }
}
