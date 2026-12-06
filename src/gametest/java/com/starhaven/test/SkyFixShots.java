package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.client.sky.celestial.JourneyView;
import com.starhaven.client.sky.celestial.SkyProfile;
import com.starhaven.client.sky.celestial.SkyProfiles;
import com.starhaven.registry.ModEntities;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.space.Destination;
import com.starhaven.space.Interiors;
import com.starhaven.space.ShipClass;
import com.starhaven.space.SpaceData;
import com.starhaven.space.Travel;
import com.starhaven.space.VesselRecord;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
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
 * Stage 7A sky fixes: real-client screenshots of (1) the day/night terminator of every kind of lit body, zoomed in,
 * and (2) journey timelines (Earth → Moon, Moon → Earth, Earth orbit → Mars orbit, Saturn orbit → Halcyon orbit).
 * Runs when the run directory holds a {@code skyfix-shots} marker file; works in the dev client (registered in the
 * test mod) and, remapped into its own small JAR ({@code skyfixJar}), in a production client with Iris and a shader
 * pack ({@code prodClientSkyfix}). Screenshot names start with {@code -Dstarhaven.skyfixtag} (e.g. {@code before_plain}).
 *
 * <p>Each terminator scene teleports the player (creative, flying, GUI hidden) into the dimension, picks the time of
 * day at which the sun stands at the wanted angle to the body (sun · body direction, from the sky profile and the
 * renderer's sky rotation), and looks straight at the body.
 */
public final class SkyFixShots implements ClientModInitializer {

    private record Step(BooleanSupplier ready, Runnable action, int delay) {}

    private final Deque<Step> steps = new ArrayDeque<>();
    private int wait, stuck, total;
    /** Frames rendered, and the count when the last step ran: a step waits for 3 new frames (slow shader frames
     * can take longer than its tick delay, and a screenshot would then show the view before the last change). */
    private static volatile int frames;
    private int framesAtStep;
    private static String tag = "shot";
    private static volatile SkylarkEntity ship;
    private static volatile VesselRecord vessel;
    private static volatile boolean teleported;
    private static float lookYaw, lookPitch;
    private static long sceneTime;

    public static boolean active() {
        return Files.exists(Path.of("skyfix-shots"));
    }

    @Override
    public void onInitializeClient() {
        if (!active()) return;
        tag = System.getProperty("starhaven.skyfixtag", "shot");
        plan();
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        WorldRenderEvents.END.register(ctx -> frames++);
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
        if (mc.screen instanceof net.minecraft.client.gui.screens.DeathScreen && mc.player != null) {
            mc.player.respawn();
            mc.setScreen(null);
        }
        if (++total > 20 * 60 * 40) {
            Starhaven.LOG.error("[skyfix] giving up after 40 minutes");
            mc.stop();
        }
        if (steps.isEmpty()) return;
        Step step = steps.peek();
        if (!step.ready().getAsBoolean()) {
            if (++stuck > 1800) {
                Starhaven.LOG.error("[skyfix] step never became ready; skipped");
                steps.poll();
                stuck = 0;
            }
            return;
        }
        stuck = 0;
        if (wait++ < step.delay() || frames - framesAtStep < 3) return;
        wait = 0;
        framesAtStep = frames;
        steps.poll();
        try {
            step.action().run();
        } catch (Throwable t) {
            Starhaven.LOG.error("[skyfix] step failed", t);
        }
    }

    private static void onServer(Consumer<ServerPlayer> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        String file = tag + "_" + name + ".png";
        Starhaven.LOG.info("[skyfix] {}: {}", file, JourneyView.update(0) ? JourneyView.describe() : "");
        Screenshot.grab(mc.gameDirectory, file, mc.getMainRenderTarget(), msg -> Starhaven.LOG.info("[skyfix] {} -> {}", file, msg.getString()));
    }

    private static boolean inWorld() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.level != null && mc.getSingleplayerServer() != null && mc.screen == null;
    }

    private static boolean chunksAround() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return false;
        int cx = mc.player.blockPosition().getX() >> 4, cz = mc.player.blockPosition().getZ() >> 4;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            if (!mc.level.getChunkSource().hasChunk(cx + dx, cz + dz)) return false;
        }
        return true;
    }

    /** Head direction relative to the seat (or absolute when not riding). */
    private static void look(float yawOffset, float pitch) {
        var pl = Minecraft.getInstance().player;
        if (pl == null) return;
        float base = pl.getVehicle() != null ? pl.getVehicle().getYRot() : 0;
        pl.setYRot(base + yawOffset);
        pl.setYHeadRot(base + yawOffset);
        pl.setXRot(pitch);
        pl.yRotO = pl.getYRot();
        pl.xRotO = pl.getXRot();
        pl.yHeadRotO = pl.getYHeadRot();
    }

    private static void camera(CameraType type) {
        Minecraft.getInstance().options.setCameraType(type);
    }

    private static void fov(int f) {
        Minecraft.getInstance().options.fov().set(f);
    }

    // ------------------------------------------------------------------ the plan

    private void plan() {
        then(200, SkyFixShots::inWorld, () -> onServer(p -> {
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().invulnerable = true;
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            p.server.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false, p.server);
            p.server.getGameRules().getRule(GameRules.RULE_WEATHER_CYCLE).set(false, p.server);
            p.server.overworld().setWeatherParameters(6000, 0, false, false);
            Minecraft mc = Minecraft.getInstance();
            mc.options.hideGui = true;
            mc.options.bobView().set(false);
        }));
        if (Boolean.getBoolean("starhaven.skyfix.matrix")) {
            // the shader matrix (Stage 7A): the same journeys with no shaders, Complementary, Complementary + Distant
            // Horizons and Starhaven Shaders: a Skylark cockpit, a Wayfarer and the Odyssey's windows, Earth to the Moon
            shuttle("j_earth_moon", ModEntities.SKYLARK, Planets.EARTH, Planets.MOON, new float[]{0.02f, 0.10f, 0.50f, 0.90f});
            wayfarer("j_wayfarer_earthorbit_lunarorbit", Planets.EARTH_ORBIT, Planets.LUNAR_ORBIT, new float[]{0.10f, 0.50f});
            odyssey("j_odyssey_earthorbit_lunarorbit", Planets.EARTH_ORBIT, Planets.LUNAR_ORBIT, new float[]{0.10f, 0.50f});
            then(20, () -> true, () -> Minecraft.getInstance().stop());
            return;
        }
        if (Boolean.getBoolean("starhaven.skyfix.reported")) {
            // the reported views only (Stage 7A sky fixes, shader matrix): Earth from the Moon, the bodies below in orbit
            scene("moon_earth_half", "moon", "earth", 0f, 30, 0, 200);
            scene("moon_earth_crescent", "moon", "earth", 0.55f, 30, 0, 200);
            scene("moon_earth_wide", "moon", "earth", 0.1f, 70, 0, 200);
            scene("earth_orbit_earth_below", "earth_orbit", "earth", 0f, 70, 0, 200);
            scene("lunar_orbit_moon_below", "lunar_orbit", "moon", 0f, 70, 0, 200);
            then(20, () -> true, () -> Minecraft.getInstance().stop());
            return;
        }
        boolean terminators = !Boolean.getBoolean("starhaven.skyfix.journeysOnly");
        boolean journeys = !Boolean.getBoolean("starhaven.skyfix.terminatorsOnly");
        if (terminators) {
            // the reported view: Earth from the Moon, zoomed, as a half, a crescent and a gibbous phase
            scene("moon_earth_half", "moon", "earth", 0f, 30, 0, 200);
            scene("moon_earth_gibbous", "moon", "earth", -0.6f, 30, 0, 200);   // sun opposite: the lit face
            scene("moon_earth_crescent", "moon", "earth", 0.55f, 30, 0, 200);   // sun beside it: the night side
            scene("moon_earth_wide", "moon", "earth", 0.1f, 70, 0, 200);
            sunScene("moon_sun", "moon", 30);
            scene("lunar_orbit_earth", "lunar_orbit", "earth", 0f, 30, 0, 200);
            scene("lunar_orbit_moon_below", "lunar_orbit", "moon", 0f, 70, 0, 200);
            scene("earth_orbit_earth_below", "earth_orbit", "earth", 0f, 70, 0, 200);
            scene("earth_orbit_moon", "earth_orbit", "moon", 0f, 30, 0, 200);
            scene("mars_orbit_mars_below", "mars_orbit", "mars", 0f, 70, 0, 200);
            scene("jupiter_orbit_jupiter_below", "jupiter_orbit", "jupiter", 0f, 70, 0, 200);
            scene("saturn_orbit_saturn_below", "saturn_orbit", "saturn", 0f, 70, 0, 200);
            scene("enceladus_saturn", "enceladus", "saturn", 0f, 50, 0, 200);
            scene("europa_jupiter", "europa", "jupiter", -0.2f, 50, 0, 200);
            scene("halcyon_orbit_viridia_below", "halcyon_orbit", "viridia", 0f, 70, 0, 200);
            scene("nyx_orbit_noctis_below", "nyx_orbit", "noctis", 0f, 70, 0, 200);
            scene("obsidian_orbit_ferrus_below", "obsidian_orbit", "ferrus", 0f, 70, 0, 200);
            scene("obsidian_orbit_tempest", "obsidian_orbit", "tempest", 0f, 30, 0, 200);
            scene("elysian_orbit_aurora_below", "elysian_orbit", "aurora", 0f, 70, 0, 200);
            scene("viridia_neridia_day", "viridia", "neridia", 0f, 30, 0, 200);
            scene("overworld_moon", "overworld", "moon", 0f, 30, 2, 200);
        }
        if (journeys) {
            float[] at = {0.02f, 0.10f, 0.50f, 0.90f};
            shuttle("j_earth_moon", ModEntities.SKYLARK, Planets.EARTH, Planets.MOON, at);
            shuttle("j_moon_earth", ModEntities.SKYLARK, Planets.MOON, Planets.EARTH, at);
            shuttle("j_earthorbit_marsorbit", ModEntities.SKYLARK, Planets.EARTH_ORBIT, Planets.MARS_ORBIT, at);
            if (Boolean.getBoolean("starhaven.skyfix.otherShips")) {
                shuttle("j_kestrel_earthorbit_lunarorbit", ModEntities.KESTREL, Planets.EARTH_ORBIT, Planets.LUNAR_ORBIT, at);
                shuttle("j_condor_moon_earth", ModEntities.CONDOR, Planets.MOON, Planets.EARTH, new float[]{0.10f, 0.50f});
            }
            wayfarer("j_saturn_halcyon", Planets.SATURN_ORBIT, Planets.HALCYON_ORBIT, new float[]{0.02f, 0.10f, 0.50f, 0.90f});
        }
        then(20, () -> true, () -> Minecraft.getInstance().stop());
    }

    // ------------------------------------------------------------------ terminator scenes

    private static ResourceKey<Level> dimension(String path) {
        return path.equals("overworld") ? Level.OVERWORLD
            : ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath(Starhaven.MOD_ID, path));
    }

    /** Teleports into the dimension, hovering. */
    private void enter(String dim, int y) {
        then(5, SkyFixShots::inWorld, () -> {
            teleported = false;
            onServer(p -> {
                if (p.getVehicle() != null) p.stopRiding();
                ServerLevel level = p.server.getLevel(dimension(dim));
                if (level == null) {
                    Starhaven.LOG.error("[skyfix] no dimension {}", dim);
                    teleported = true;
                    return;
                }
                p.setGameMode(GameType.CREATIVE);
                p.teleportTo(level, 0.5, y, 0.5, 0, 0);
                p.getAbilities().flying = true;
                p.onUpdateAbilities();
                teleported = true;
            });
        });
        then(40, () -> inWorld() && teleported && Minecraft.getInstance().level.dimension().equals(dimension(dim)) && chunksAround(), () -> { });
    }

    /**
     * A body seen at the time when sun · (direction of the body) = {@code sunDot} (0: half lit, below 0: gibbous (the sun behind the viewer),
     * above 0: a crescent), looked at straight on with the given field of view.
     */
    private void scene(String name, String dim, String bodyName, float sunDot, int fov, int day, int y) {
        enter(dim, y);
        then(5, SkyFixShots::inWorld, () -> {
            SkyProfile p = SkyProfiles.get(dim);
            SkyProfile.Body body = null;
            if (p != null) for (SkyProfile.Body b : p.bodies()) if (b.name().equals(bodyName)) body = b;
            if (body == null) {
                Starhaven.LOG.error("[skyfix] {}: no body {} in sky {}", name, bodyName, dim);
                sceneTime = -1;
                return;
            }
            var type = Minecraft.getInstance().level.dimensionType();
            long best = 6000;
            float bestScore = Float.MAX_VALUE;
            Vector3f sun = new Vector3f(), d = new Vector3f();
            for (long t = 0; t < 24000; t += 10) {
                long dayTime = day * 24000L + t;
                directions(p, body, type.timeOfDay(dayTime), day, sun, d);
                // with air, prefer daylight; in space, prefer the body high in view
                float prefer = dim.equals("overworld") ? -1 : p.gradient() != null ? 1 : 0;   // the Overworld moon by night
                float score = Math.abs(sun.dot(d) - sunDot) * 10 - prefer * sun.y * 0.3f;
                if (score < bestScore) {
                    bestScore = score;
                    best = dayTime;
                }
            }
            directions(p, body, type.timeOfDay(best), day, sun, d);
            sceneTime = best;
            lookYaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
            lookPitch = (float) -Math.toDegrees(Math.asin(d.y));
            Starhaven.LOG.info("[skyfix] {}: day time {}, sun·body {}, body direction ({}, {}, {}), sun ({}, {}, {})", name, best,
                String.format("%.2f", sun.dot(d)), d.x, d.y, d.z, sun.x, sun.y, sun.z);
        });
        then(2, SkyFixShots::inWorld, () -> onServer(p -> {
            if (sceneTime >= 0) p.server.overworld().setDayTime(sceneTime);
        }));
        then(60, () -> inWorld() && (sceneTime < 0 || Minecraft.getInstance().level.getDayTime() == sceneTime), () -> {
            camera(CameraType.FIRST_PERSON);
            fov(fov);
            look(lookYaw, lookPitch);
        });
        then(30, SkyFixShots::inWorld, () -> {
            look(lookYaw, lookPitch);
            if (sceneTime >= 0) shot(name);
        });
    }

    /** The sun itself, mid-morning, zoomed. */
    private void sunScene(String name, String dim, int fov) {
        enter(dim, 200);
        then(2, SkyFixShots::inWorld, () -> onServer(p -> p.server.overworld().setDayTime(3000)));
        then(40, () -> inWorld() && Minecraft.getInstance().level.getDayTime() == 3000, () -> {
            SkyProfile p = SkyProfiles.get(dim);
            Vector3f sun = new Vector3f(), d = new Vector3f();
            directions(p, null, Minecraft.getInstance().level.dimensionType().timeOfDay(3000), 0, sun, d);
            lookYaw = (float) Math.toDegrees(Math.atan2(-sun.x, sun.z));
            lookPitch = (float) -Math.toDegrees(Math.asin(sun.y));
            camera(CameraType.FIRST_PERSON);
            fov(fov);
            look(lookYaw, lookPitch);
        });
        then(30, SkyFixShots::inWorld, () -> {
            look(lookYaw, lookPitch);
            shot(name);
        });
    }

    /** The renderer's sky rotation, sun and body direction for a time of day (CelestialRenderer.skyRotation). */
    private static void directions(SkyProfile p, SkyProfile.Body b, float tod, int day, Vector3f sun, Vector3f out) {
        Quaternionf rot = new Quaternionf();
        if (p.seasonTilt() != 0) rot.rotateX((float) Math.toRadians(p.seasonTilt() * Math.sin(day * Math.PI * 2 / 16.0)));
        rot.rotateY((float) Math.toRadians(-90)).rotateX((float) Math.toRadians(tod * 360));
        sun.set(0, 1, 0);
        rot.transform(sun);
        if (b == null) return;
        switch (b.anchor()) {
            case "sky" -> {
                azEl(b.azimuth(), b.elevation(), out);
                rot.transform(out);
            }
            case "lunar" -> {
                int phase = (int) (day % 8);
                new Quaternionf().rotateX((float) Math.toRadians(180 + phase * 45 + b.phase())).transform(out.set(0, 1, 0));
                rot.transform(out);
            }
            default -> azEl(b.azimuth(), b.elevation(), out);
        }
    }

    private static void azEl(float azDeg, float elDeg, Vector3f out) {
        double az = Math.toRadians(azDeg), el = Math.toRadians(elDeg);
        out.set((float) (Math.sin(az) * Math.cos(el)), (float) Math.sin(el), (float) (-Math.cos(az) * Math.cos(el)));
    }

    // ------------------------------------------------------------------ journeys

    @SuppressWarnings("unchecked")
    private static void setStateTicks(SkylarkEntity s, int ticks) {
        try {
            var f = SkylarkEntity.class.getDeclaredField("STATE_TICKS");
            f.setAccessible(true);
            s.getEntityData().set((EntityDataAccessor<Integer>) f.get(null), ticks);
        } catch (ReflectiveOperationException e) {
            Starhaven.LOG.error("[skyfix] cannot set the shuttle's progress", e);
        }
    }

    private static boolean onJourney(float progress) {
        return inWorld() && JourneyView.update(0) && Math.abs(JourneyView.progress - progress) < 0.012f;
    }

    private static boolean journeySeen() {
        return inWorld() && JourneyView.update(0);
    }

    /** A Skylark loaded mid-crossing in the lane (as after a restart), the camera player in its seat. */
    private void shuttle(String name, net.minecraft.world.entity.EntityType<SkylarkEntity> type, Planet from, Planet to, float[] at) {
        then(10, SkyFixShots::inWorld, () -> onServer(p -> {
            if (p.getVehicle() != null) p.stopRiding();
            if (ship != null) ship.discard();
            p.setGameMode(GameType.SURVIVAL);
            p.getAbilities().invulnerable = true;
            p.onUpdateAbilities();
            p.server.overworld().setDayTime(6000);
            ServerLevel lane = p.server.getLevel(Planets.INTERIORS_KEY);
            SkylarkEntity s = type.create(lane);
            Vec3 pos = SkylarkEntity.lanePosition(s.getUUID());
            s.moveTo(pos.x, pos.y, pos.z, 0, 0);   // nose to the south
            // stretched to 20 minutes: the sky depends only on the progress, and the shots need time between steps
            int length = Math.max(24000, Travel.ticks(from, to, null));
            CompoundTag tag = s.saveWithoutId(new CompoundTag());
            tag.putInt("State", SkylarkEntity.State.TRANSIT.ordinal());
            tag.putString("TransitFrom", from.id());
            tag.putInt("TransitTicks", length);
            tag.putInt("StateTicks", (int) (length * at[0]));
            tag.putString("Destination", Destination.surface(to).encode());
            tag.putInt("Fuel", 1000);
            tag.putInt("Oxygen", 4000);
            s.load(tag);
            lane.getChunk(BlockPos.containing(pos));
            lane.addFreshEntity(s);
            p.teleportTo(lane, pos.x, pos.y, pos.z, 0, 0);
            p.startRiding(s, true);
            ship = s;
            Starhaven.LOG.info("[skyfix] {}: shuttle {} -> {} ({} ticks) at {}", name, from.id(), to.id(), length, pos);
        }));
        for (float f : at) {
            String pct = String.format("%02d", Math.round(f * 100));
            then(10, SkyFixShots::journeySeen, () -> onServer(p -> {
                if (ship != null) setStateTicks(ship, (int) (ship.journeyTicks() * f));
            }));
            then(40, () -> onJourney(f) && chunksAround(), () -> {
                camera(CameraType.FIRST_PERSON);
                fov(70);
                look(0, 4);
            });
            then(6, SkyFixShots::inWorld, () -> shot(name + "_" + pct + "_a_forward"));
            then(2, SkyFixShots::inWorld, () -> look(0, 50));
            then(6, SkyFixShots::inWorld, () -> shot(name + "_" + pct + "_b_down"));
            then(2, SkyFixShots::inWorld, () -> {
                camera(CameraType.THIRD_PERSON_FRONT);   // the camera faces aft, towards the place left
                look(-30, -2);
            });
            then(8, SkyFixShots::inWorld, () -> shot(name + "_" + pct + "_c_back"));
            then(2, SkyFixShots::inWorld, () -> camera(CameraType.FIRST_PERSON));
        }
    }

    /** A Wayfarer in TRANSIT (as after a restart), the camera player in its cabin looking out of the windows. */
    private void wayfarer(String name, Planet from, Planet to, float[] at) {
        then(10, SkyFixShots::inWorld, () -> onServer(p -> {
            if (p.getVehicle() != null) p.stopRiding();
            if (ship != null) ship.discard();
            ship = null;
            SpaceData data = SpaceData.get(p.server);
            VesselRecord v = data.createVessel("Long Reach", ShipClass.WAYFARER);
            v.owner = p.getUUID();
            v.dimension = to.dimension();
            v.ground = new Vec3(0.5, 120, 0.5);
            v.energy = v.stats().energyCapacity();
            v.oxygen = v.stats().oxygenCapacity();
            v.destination = Destination.surface(to);
            v.transitFrom = from.id();
            v.transitTicks = Math.max(24000, Travel.ticks(from, to, v.stats()));
            v.stateTicks = (int) (v.transitTicks * at[0]);
            v.state = VesselRecord.State.TRANSIT;
            ServerLevel interiors = p.server.getLevel(Planets.INTERIORS_KEY);
            Interiors.ensure(interiors, v);
            data.touch();
            vessel = v;
            BlockPos o = v.cellOrigin();
            p.teleportTo(interiors, o.getX() + 5.5, o.getY() + 1, o.getZ() + 3.5, 180, 0);
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            Starhaven.LOG.info("[skyfix] {}: Wayfarer {} -> {} ({} ticks), cell {}", name, from.id(), to.id(), v.transitTicks, o);
        }));
        for (float f : at) {
            String pct = String.format("%02d", Math.round(f * 100));
            then(5, SkyFixShots::inWorld, () -> onServer(p -> {
                VesselRecord v = vessel;
                if (v == null) return;
                v.stateTicks = (int) (v.transitTicks * f);
                BlockPos o = v.cellOrigin();
                p.teleportTo(p.serverLevel(), o.getX() + 5.5, o.getY() + 1, o.getZ() + 4.5, 180, -6);   // the bridge, facing the bow
            }));
            then(60, () -> onJourney(f) && chunksAround(), () -> {
                fov(70);
                look(180, -6);
            });
            then(4, SkyFixShots::inWorld, () -> shot(name + "_" + pct + "_a_bridge"));
            // at a starboard window (the cell's east wall), eye at window height, looking aft along the hull
            then(2, SkyFixShots::inWorld, () -> onServer(p -> {
                BlockPos o = vessel.cellOrigin();
                p.teleportTo(p.serverLevel(), o.getX() + 9.55, o.getY() + 1.95, o.getZ() + 6.2, -35, -4);
            }));
            then(12, SkyFixShots::inWorld, () -> {
                look(-35, -4);
                shot(name + "_" + pct + "_b_starboard_aft");
            });
            // the Stage 6 harness's view from that window (aft and up)
            then(2, SkyFixShots::inWorld, () -> onServer(p -> {
                BlockPos o = vessel.cellOrigin();
                p.teleportTo(p.serverLevel(), o.getX() + 8.8, o.getY() + 1.2, o.getZ() + 7.0, -55, -20);
            }));
            then(12, SkyFixShots::inWorld, () -> {
                look(-55, -20);
                shot(name + "_" + pct + "_c_starboard_up");
            });
        }
    }
    /** An Odyssey mid-crossing (interior built at once), the camera player aboard at its bridge, observation deck and lounge. */
    private void odyssey(String name, Planet from, Planet to, float[] at) {
        then(10, SkyFixShots::inWorld, () -> onServer(p -> {
            if (p.getVehicle() != null) p.stopRiding();
            if (ship != null) ship.discard();
            ship = null;
            SpaceData data = SpaceData.get(p.server);
            VesselRecord v = data.createVessel("Far Horizon", ShipClass.ODYSSEY);
            v.owner = p.getUUID();
            v.names.put(p.getUUID(), p.getGameProfile().getName());
            v.dimension = to.dimension();
            v.ground = com.starhaven.odyssey.Odysseys.arrivalPoint(v);
            v.energy = v.stats().energyCapacity();
            v.oxygen = v.stats().oxygenCapacity();
            v.destination = Destination.surface(to);
            v.transitFrom = from.id();
            v.transitTicks = Math.max(24000, Travel.ticks(from, to, v.stats()));
            v.stateTicks = (int) (v.transitTicks * at[0]);
            ServerLevel interiors = p.server.getLevel(Planets.INTERIORS_KEY);
            com.starhaven.odyssey.OdysseyInterior.buildAt(interiors, v.cellOrigin());
            v.interiorBuilt = true;
            v.state = VesselRecord.State.TRANSIT;
            data.touch();
            vessel = v;
            BlockPos o = v.cellOrigin();
            p.teleportTo(interiors, o.getX() + 24.5, o.getY() + 9, o.getZ() + 14.5, 180, 0);
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            Starhaven.LOG.info("[skyfix] {}: Odyssey {} -> {} ({} ticks), cell {}", name, from.id(), to.id(), v.transitTicks, o);
        }));
        for (float f : at) {
            String pct = String.format("%02d", Math.round(f * 100));
            then(5, SkyFixShots::inWorld, () -> onServer(p -> {
                if (vessel != null) vessel.stateTicks = (int) (vessel.transitTicks * f);
            }));
            aboard(name + "_" + pct + "_a_bridge", f, 24.5, 9, 14.5, 33.5, 11, 1);
            aboard(name + "_" + pct + "_b_observation", f, 31.5, 8, 51.5, 0, 11, 51.5);
            aboard(name + "_" + pct + "_c_lounge", f, 52.5, 8, 47.5, 20, 9, 56.5);
            // the observation deck's starboard windows, looking aft and down (where the place left falls back)
            aboard(name + "_" + pct + "_d_starboard_aft", f, 61.2, 8, 50.5, 64, 9.3, 62);
        }
    }

    /** Stands aboard the vessel's cell at a local position looking at another (the Odyssey harness's views). */
    private void aboard(String shotName, float f, double x, double y, double z, double tx, double ty, double tz) {
        double dx = tx - x, dy = ty - (y + 1.62), dz = tz - z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        then(2, SkyFixShots::inWorld, () -> onServer(p -> {
            BlockPos o = vessel.cellOrigin();
            p.teleportTo(p.serverLevel(), o.getX() + x, o.getY() + y, o.getZ() + z, yaw, pitch);
        }));
        then(40, () -> onJourney(f) && chunksAround(), () -> {
            fov(70);
            look(yaw, pitch);
        });
        then(4, SkyFixShots::inWorld, () -> shot(shotName));
    }
}
