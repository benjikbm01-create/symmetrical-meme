package com.starhaven.client.audio;

import com.starhaven.registry.ModSounds;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.vehicle.ExosuitEntity;
import com.starhaven.vehicle.RoverEntity;
import com.starhaven.vehicle.SubmersibleEntity;
import com.starhaven.vehicle.VehicleEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Engines and drives of nearby craft as continuous loops that follow the entity and glide in volume and pitch with
 * what the craft does; never restarted per tick, released when the craft is gone, out of range, on a dimension change
 * or on death. At most six craft (the nearest within 48 blocks) are voiced.
 * <ul>
 *   <li>Spacecraft (Skylark/Kestrel): engine start when a pilot sits in, idle while crewed on the ground, thrust in the
 *   automatic launch/descent and whenever the craft moves fast (manual flight: speed sets throttle), hover when it
 *   hangs in the air slowly, landing gear late in the descent, shutdown when the pilot leaves, a low-fuel alarm for the
 *   pilot (at most every 30 s). The server's periodic engine roar is dropped while a thrust loop plays.</li>
 *   <li>Rover: wheel/gravel loop with speed and suspension knocks on bumps (the driver's motor loop is Stage 3's).</li>
 *   <li>Exosuit: joint whirrs when it starts, stops or turns; the drill loop while its pilot mines.</li>
 *   <li>Submersible: the driver hears the thruster hum and water rushing past, with speed.</li>
 * </ul>
 * Reads only client-visible state (synced flight state and ticks, fuel, battery, position deltas), so it degrades
 * gracefully for any new flight mode: it follows velocity.
 */
public final class VehicleSounds {

    private static final double RANGE = 48;
    private static final int MAX = 6;
    private static final RandomSource RNG = RandomSource.create();
    private static final Map<Entity, Craft> crafts = new HashMap<>();
    private static int ticks;

    private VehicleSounds() {}

    private static final class Craft {
        final Entity e;
        final Map<String, LoopSound> loops = new HashMap<>();
        boolean crewed;
        int lastState = -1;
        boolean gearPlayed;
        long fuelWarnedAt = -10_000;
        double lastVy, speed;
        float lastYaw;
        boolean moving;
        int jointCooldown, bumpCooldown;

        Craft(Entity e) {
            this.e = e;
            this.lastYaw = e.getYRot();
        }

        /** Ticks each loop has wanted silence; a loop is released only after 3 s of it (no restart on brief dips). */
        final Map<String, int[]> quiet = new HashMap<>();

        LoopSound loop(Minecraft mc, String name, net.minecraft.sounds.SoundEvent ev, float vol, float pitch, boolean relative) {
            LoopSound s = loops.get(name);
            if (vol <= 0.005f) {
                if (s != null) {
                    s.target(0f, pitch);
                    int[] q = quiet.computeIfAbsent(name, k -> new int[1]);
                    if (++q[0] > 60) {
                        s.release();
                        loops.remove(name);
                        quiet.remove(name);
                    }
                }
                return null;
            }
            int[] q = quiet.get(name);
            if (q != null) q[0] = 0;
            if (s == null) {
                s = new LoopSound(name + " #" + e.getId(), ev, SoundSource.NEUTRAL, relative ? null : e, relative, 12);
                loops.put(name, s);
                mc.getSoundManager().play(s);
                AudioLog.log("loop {} start ({})", s.tag, e.getType().toShortString());
            }
            s.target(vol, pitch);
            return s;
        }

        void releaseAll() {
            for (LoopSound s : loops.values()) s.release();
            loops.clear();
        }

        void killAll() {
            for (LoopSound s : loops.values()) s.kill();
            loops.clear();
        }
    }

    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) return;
        if (++ticks % 10 == 0) scan(mc, p);
        for (Craft c : crafts.values()) {
            try {
                if (c.e instanceof SkylarkEntity ship) ship(mc, p, c, ship);
                else if (c.e instanceof RoverEntity rover) rover(mc, p, c, rover);
                else if (c.e instanceof ExosuitEntity exo) exosuit(mc, p, c, exo);
                else if (c.e instanceof SubmersibleEntity sub) submarine(mc, p, c, sub);
            } catch (RuntimeException ex) {
                AudioLog.log("craft {} sound error {}", c.e.getId(), ex.toString());
            }
        }
    }

    private static void scan(Minecraft mc, LocalPlayer p) {
        AABB box = p.getBoundingBox().inflate(RANGE);
        List<Entity> near = new ArrayList<>();
        for (Entity e : mc.level.entitiesForRendering()) {
            if ((e instanceof SkylarkEntity || e instanceof VehicleEntity) && !e.isRemoved() && box.intersects(e.getBoundingBox())) near.add(e);
        }
        near.sort((a, b) -> Double.compare(a.distanceToSqr(p), b.distanceToSqr(p)));
        if (near.size() > MAX) near = near.subList(0, MAX);
        for (Iterator<Map.Entry<Entity, Craft>> it = crafts.entrySet().iterator(); it.hasNext(); ) {
            var en = it.next();
            if (!near.contains(en.getKey())) {
                AudioLog.log("craft {} out of range or gone: loops released", en.getKey().getId());
                en.getValue().releaseAll();
                it.remove();
            }
        }
        for (Entity e : near) crafts.computeIfAbsent(e, Craft::new);
    }

    private static double speed(Entity e) {
        return new Vec3(e.getX() - e.xo, e.getY() - e.yo, e.getZ() - e.zo).length();
    }

    private static void ship(Minecraft mc, LocalPlayer p, Craft c, SkylarkEntity ship) {
        Entity pilot = ship.getFirstPassenger();
        boolean crewed = pilot != null;
        boolean mine = pilot == p;
        SkylarkEntity.State st = ship.state();
        c.speed += (speed(ship) - c.speed) * 0.2;                           // smoothed: no flapping on jitter
        double v = c.speed;
        double vy = ship.getY() - ship.yo;
        boolean onGround = ship.onGround() || st == SkylarkEntity.State.LANDED && Math.abs(vy) < 0.01;
        boolean auto = st == SkylarkEntity.State.LAUNCHING || st == SkylarkEntity.State.ARRIVING;
        if (crewed && !c.crewed && st == SkylarkEntity.State.LANDED) {
            Sfx.play(Sfx.at(ModSounds.SHIP_ENGINE_START, SoundSource.NEUTRAL, mine ? 0.7f : 1.0f, 1f, ship.getX(), ship.getY() + 1, ship.getZ()));
        } else if (!crewed && c.crewed && st == SkylarkEntity.State.LANDED) {
            Sfx.play(Sfx.at(ModSounds.SHIP_SHUTDOWN, SoundSource.NEUTRAL, 0.9f, 1f, ship.getX(), ship.getY() + 1, ship.getZ()));
        }
        c.crewed = crewed;
        if (st.ordinal() != c.lastState) {
            AudioLog.log("ship {} state {}", ship.getId(), st);
            if (st == SkylarkEntity.State.LAUNCHING && mine) MusicDirector.onLaunch();
            if (st == SkylarkEntity.State.ARRIVING) c.gearPlayed = false;
            c.lastState = st.ordinal();
        }
        // throttle: the automatic sequence runs at full power; otherwise speed sets it (manual flight)
        float throttle = auto ? 1f : crewed && !onGround ? (float) Mth.clamp((v - 0.15) / 1.2, 0, 1) : 0f;   // engines need a pilot
        if (st == SkylarkEntity.State.ARRIVING) throttle = 0.75f;
        boolean hovering = !auto && !onGround && v < 0.3 && crewed;
        float idle = crewed && !auto ? 0.45f : 0f;
        float roomScale = mine ? 0.6f : 1f;                                   // inside the cabin it is quieter
        c.loop(mc, "idle", ModSounds.SHIP_ENGINE_IDLE, idle * roomScale * (1 - 0.7f * throttle), 0.9f + 0.2f * throttle, false);
        c.loop(mc, "thrust", ModSounds.SHIP_THRUST, (throttle > 0.02f ? 0.25f + 0.75f * throttle : 0f) * roomScale,
            0.8f + 0.35f * throttle, false);
        c.loop(mc, "hover", ModSounds.SHIP_HOVER, hovering ? 0.55f * roomScale : 0f, 0.95f + (float) Math.abs(vy), false);
        if (st == SkylarkEntity.State.ARRIVING && !c.gearPlayed && ship.stateTicks() >= SkylarkEntity.DESCENT_TICKS - 45) {
            c.gearPlayed = true;
            Sfx.play(Sfx.at(ModSounds.SHIP_LANDING_GEAR, SoundSource.NEUTRAL, 1f, 1f, ship.getX(), ship.getY(), ship.getZ()));
        }
        if (mine && st == SkylarkEntity.State.LANDED && mc.level.getGameTime() - c.fuelWarnedAt > 600) {
            int cap = ship.stats().fuelCapacity();
            if (cap > 0 && ship.fuel() < cap * 0.15) {
                c.fuelWarnedAt = mc.level.getGameTime();
                Sfx.play(Sfx.head(ModSounds.SHIP_FUEL_WARNING, SoundSource.NEUTRAL, 0.6f, 1f));
            }
        }
        c.lastVy = vy;
    }

    private static void rover(Minecraft mc, LocalPlayer p, Craft c, RoverEntity rover) {
        double v = new Vec3(rover.getX() - rover.xo, 0, rover.getZ() - rover.zo).length();
        float f = (float) Math.min(1, v / RoverEntity.TOP_SPEED);
        boolean ground = rover.onGround();
        c.loop(mc, "wheels", ModSounds.ROVER_WHEELS, ground && f > 0.03f ? 0.1f + 0.45f * f : 0f, 0.8f + 0.4f * f, false);   // Stage 7 mix: was 0.15 + 0.6 f
        double vy = rover.getY() - rover.yo;
        if (c.bumpCooldown > 0) c.bumpCooldown--;
        if (ground && f > 0.1f && Math.abs(vy - c.lastVy) > 0.12 && c.bumpCooldown == 0) {
            c.bumpCooldown = 8;
            Sfx.play(Sfx.at(ModSounds.ROVER_SUSPENSION, SoundSource.NEUTRAL, 0.5f + 0.5f * f, 0.9f + 0.2f * RNG.nextFloat(),
                rover.getX(), rover.getY(), rover.getZ()));
        }
        c.lastVy = vy;
    }

    private static void exosuit(Minecraft mc, LocalPlayer p, Craft c, ExosuitEntity exo) {
        double v = new Vec3(exo.getX() - exo.xo, 0, exo.getZ() - exo.zo).length();
        boolean moving = v > 0.03;
        float turn = Math.abs(Mth.wrapDegrees(exo.getYRot() - c.lastYaw));
        c.lastYaw = exo.getYRot();
        if (c.jointCooldown > 0) c.jointCooldown--;
        if ((moving != c.moving || turn > 6f) && c.jointCooldown == 0 && exo.getFirstPassenger() != null) {
            c.jointCooldown = 12;
            Sfx.play(Sfx.at(ModSounds.EXOSUIT_JOINT, SoundSource.NEUTRAL, 0.6f, 0.9f + 0.2f * RNG.nextFloat(), exo.getX(), exo.getY() + 1.5, exo.getZ()));
        }
        c.moving = moving;
        boolean drilling = exo.getFirstPassenger() == p && mc.gameMode != null && mc.gameMode.isDestroying();
        c.loop(mc, "drill", ModSounds.EXOSUIT_DRILL, drilling ? 0.55f : 0f, 1f, false);   // Stage 7 mix: was 0.7
    }

    private static void submarine(Minecraft mc, LocalPlayer p, Craft c, SubmersibleEntity sub) {
        boolean mine = sub.getFirstPassenger() == p;
        double v = speed(sub);
        float f = (float) Math.min(1, v / 0.35);
        boolean powered = sub.energy() > 0;
        c.loop(mc, "motor", ModSounds.SUBMARINE_MOTOR, mine && powered ? 0.2f + 0.5f * f : 0f, 0.85f + 0.3f * f, true);
        c.loop(mc, "water", ModSounds.SUBMARINE_WATER, mine && sub.isInWater() && f > 0.05f ? 0.1f + 0.6f * f : 0f, 0.9f + 0.2f * f, true);
    }

    /** True while a thrust loop plays for a ship near this point (the server's periodic roar is then redundant). */
    public static boolean thrustLoopNear(double x, double y, double z) {
        for (Craft c : crafts.values()) {
            LoopSound s = c.loops.get("thrust");
            if (s != null && !s.releasing() && s.targetVolume() > 0 && c.e.distanceToSqr(x, y, z) < 16 * 16) return true;
        }
        return false;
    }

    /** Stop everything at once (death, dimension change, leaving the world). */
    public static void stopAll() {
        for (Craft c : crafts.values()) c.killAll();
        crafts.clear();
    }
}
