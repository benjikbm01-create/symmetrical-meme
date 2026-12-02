package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.client.sky.celestial.JourneyView;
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
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Stage 6 journey sky: real-client screenshots ({@code -Dstarhaven.journeyshot=true} and a {@code journey-sky-shots}
 * marker file in the run directory, {@code ./gradlew runJourneyshots}) of the sky during timed journeys: the place left
 * receding, the destination approaching. Each journey is set up on the integrated server the way a save resumes one
 * (a shuttle loaded mid-crossing in the transit lane; a Wayfarer record in TRANSIT with the crew in its cabin), and
 * its progress is set by the harness to 10 %, 50 % and 90 % (the server then runs it on from there). Screenshots land
 * in {@code build/journeyshots/screenshots/}.
 */
public final class JourneyShots implements ClientModInitializer {

    private record Step(BooleanSupplier ready, Runnable action, int delay) {}

    private final Deque<Step> steps = new ArrayDeque<>();
    private int wait, stuck, total;
    private static volatile SkylarkEntity ship;
    private static volatile VesselRecord vessel;

    @Override
    public void onInitializeClient() {
        if (!Boolean.getBoolean("starhaven.journeyshot") || !java.nio.file.Files.exists(java.nio.file.Path.of("journey-sky-shots"))) return;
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
        if (mc.screen instanceof net.minecraft.client.gui.screens.DeathScreen && mc.player != null) {
            mc.player.respawn();
            mc.setScreen(null);
        }
        if (++total > 20 * 60 * 15) {
            Starhaven.LOG.error("[journeyshot] giving up after 15 minutes");
            mc.stop();
        }
        if (steps.isEmpty()) return;
        Step step = steps.peek();
        if (!step.ready().getAsBoolean()) {
            if (++stuck > 1200) {
                Starhaven.LOG.error("[journeyshot] step never became ready; skipped");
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
            Starhaven.LOG.error("[journeyshot] step failed", t);
        }
    }

    private static void onServer(Consumer<ServerPlayer> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Starhaven.LOG.info("[journeyshot] {}: {}", name, JourneyView.describe());
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
            msg -> Starhaven.LOG.info("[journeyshot] {} -> {}", name, msg.getString()));
    }

    private static boolean inWorld() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.level != null && mc.getSingleplayerServer() != null && mc.screen == null;
    }

    /** Head direction relative to the seat (or the body when standing), as the mouse would turn it. */
    private static void look(float yawOffset, float pitch) {
        var pl = Minecraft.getInstance().player;
        if (pl == null) return;
        float base = pl.getVehicle() != null ? pl.getVehicle().getYRot() : 0;
        pl.setYRot(base + yawOffset);
        pl.setYHeadRot(base + yawOffset);
        pl.setXRot(pitch);
        pl.yRotO = pl.getYRot();
        pl.xRotO = pl.getXRot();
    }

    private static void camera(CameraType type) {
        Minecraft.getInstance().options.setCameraType(type);
    }

    @SuppressWarnings("unchecked")
    private static void setStateTicks(SkylarkEntity s, int ticks) {
        try {
            var f = SkylarkEntity.class.getDeclaredField("STATE_TICKS");
            f.setAccessible(true);
            s.getEntityData().set((EntityDataAccessor<Integer>) f.get(null), ticks);
        } catch (ReflectiveOperationException e) {
            Starhaven.LOG.error("[journeyshot] cannot set the shuttle's progress", e);
        }
    }

    /** True once the client sees the shuttle crossing at about the wanted progress. */
    private static boolean onJourney(float progress) {
        return inWorld() && JourneyView.update(0) && Math.abs(JourneyView.progress - progress) < 0.04f;
    }

    /** The client holds the chunks around the camera (the cabin has streamed in). */
    private static boolean chunksAround() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return false;
        int cx = mc.player.blockPosition().getX() >> 4, cz = mc.player.blockPosition().getZ() >> 4;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            if (!mc.level.getChunkSource().hasChunk(cx + dx, cz + dz)) return false;
        }
        return true;
    }

    /** True once the client sees any journey (the lane or cabin has loaded and the state has arrived). */
    private static boolean journeySeen() {
        return inWorld() && JourneyView.update(0);
    }

    // ------------------------------------------------------------------ the plan

    private void plan() {
        then(200, JourneyShots::inWorld, () -> onServer(p -> {
            p.setGameMode(GameType.SURVIVAL);
            p.getAbilities().invulnerable = true;
            p.onUpdateAbilities();
            p.server.overworld().setDayTime(6000);
            Minecraft.getInstance().options.hideGui = true;
            Minecraft.getInstance().options.fov().set(70);
        }));
        then(1, JourneyShots::inWorld, () -> Starhaven.LOG.info("[journeyshot] looks: {}", JourneyView.lookReport()));
        // 1. Skylark, Earth to the Moon (surface to surface, within the Earth's system)
        shuttle("j1_earth_moon", Planets.EARTH, Planets.MOON, new float[]{0.1f, 0.5f, 0.9f}, true);
        // 2. Earth's surface to Earth orbit (the same body: the planet below shrinks)
        shuttle("j2_earth_orbit", Planets.EARTH, Planets.EARTH_ORBIT, new float[]{0.1f, 0.5f, 0.9f}, false);
        // 3. Earth orbit to Mars orbit (between planets: the Sun stays, the planets swap)
        shuttle("j3_earth_mars", Planets.EARTH_ORBIT, Planets.MARS_ORBIT, new float[]{0.1f, 0.5f, 0.9f}, true);
        // 4. the Wayfarer's jump from Saturn orbit to Halcyon orbit, from inside the cabin
        wayfarer("j4_saturn_halcyon", Planets.SATURN_ORBIT, Planets.HALCYON_ORBIT, new float[]{0.1f, 0.5f, 0.9f, 0.97f});
        then(10, () -> true, () -> Minecraft.getInstance().stop());
    }

    /** A shuttle loaded mid-crossing in the lane (as after a restart), the camera player in its seat. */
    private void shuttle(String name, Planet from, Planet to, float[] at, boolean backViews) {
        then(10, JourneyShots::inWorld, () -> onServer(p -> {
            if (p.getVehicle() != null) p.stopRiding();
            if (ship != null) ship.discard();
            ServerLevel lane = p.server.getLevel(Planets.INTERIORS_KEY);
            SkylarkEntity s = ModEntities.SKYLARK.create(lane);
            Vec3 pos = SkylarkEntity.lanePosition(s.getUUID());
            s.moveTo(pos.x, pos.y, pos.z, 0, 0);   // nose to the south
            // the real length, stretched to at least 2 minutes so the camera has time to settle (the sky depends
            // only on the progress)
            int length = Math.max(2400, Travel.ticks(from, to, null));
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
            Starhaven.LOG.info("[journeyshot] {}: shuttle {} -> {} ({} ticks) at {}", name, from.id(), to.id(), length, pos);
        }));
        for (float f : at) {
            int pct = Math.round(f * 100);
            then(10, JourneyShots::journeySeen, () -> onServer(p -> {
                if (ship != null) setStateTicks(ship, (int) (ship.journeyTicks() * f));
            }));
            then(40, () -> onJourney(f) && chunksAround(), () -> {
                camera(CameraType.FIRST_PERSON);
                look(0, 4);
            });
            then(6, JourneyShots::inWorld, () -> shot(name + "_" + pct + "_forward"));
            if (backViews) {
                then(2, JourneyShots::inWorld, () -> {
                    camera(CameraType.THIRD_PERSON_FRONT);   // the camera faces the opposite way, towards the place left
                    look(-40, 10);
                });
                then(8, JourneyShots::inWorld, () -> shot(name + "_" + pct + "_looking_back"));
                then(2, JourneyShots::inWorld, () -> {
                    camera(CameraType.THIRD_PERSON_BACK);
                    look(8, 6);
                });
                then(8, JourneyShots::inWorld, () -> shot(name + "_" + pct + "_chase"));
            }
            then(2, JourneyShots::inWorld, () -> camera(CameraType.FIRST_PERSON));
        }
    }

    /** A Wayfarer in TRANSIT (as after a restart), the camera player in its cabin looking out of the windows. */
    private void wayfarer(String name, Planet from, Planet to, float[] at) {
        then(10, JourneyShots::inWorld, () -> onServer(p -> {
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
            v.transitTicks = Travel.ticks(from, to, v.stats());
            v.stateTicks = (int) (v.transitTicks * at[0]);
            v.state = VesselRecord.State.TRANSIT;
            ServerLevel interiors = p.server.getLevel(Planets.INTERIORS_KEY);
            Interiors.ensure(interiors, v);
            data.touch();
            vessel = v;
            BlockPos o = v.cellOrigin();
            p.teleportTo(interiors, o.getX() + 5.5, o.getY() + 1, o.getZ() + 3.5, 180, 0);
            // hovering at window height (the cabin's side windows are one block above a standing eye)
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.onUpdateAbilities();
            Starhaven.LOG.info("[journeyshot] {}: Wayfarer {} -> {} ({} ticks), cell {}", name, from.id(), to.id(), v.transitTicks, o);
        }));
        for (float f : at) {
            int pct = Math.round(f * 100);
            then(5, JourneyShots::inWorld, () -> onServer(p -> {
                VesselRecord v = vessel;
                if (v == null) return;
                v.stateTicks = (int) (v.transitTicks * f);
                BlockPos o = v.cellOrigin();
                p.teleportTo(p.serverLevel(), o.getX() + 5.5, o.getY() + 1, o.getZ() + 4.5, 180, -6);   // the bridge, facing the bow
            }));
            then(60, () -> onJourney(f) && chunksAround(), () -> { });
            then(4, JourneyShots::inWorld, () -> shot(name + "_" + pct + "_bridge"));
            then(2, JourneyShots::inWorld, () -> onServer(p -> {
                BlockPos o = vessel.cellOrigin();
                p.teleportTo(p.serverLevel(), o.getX() + 8.8, o.getY() + 1.2, o.getZ() + 7.0, -55, -20);   // at a starboard window, looking aft
            }));
            then(12, JourneyShots::inWorld, () -> shot(name + "_" + pct + "_starboard_aft"));
        }
    }
}
