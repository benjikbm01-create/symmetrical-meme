package com.starhaven.creature;

import com.starhaven.creature.Species.Trait;
import com.starhaven.survival.Suits;
import com.starhaven.vehicle.SubmersibleEntity;
import com.starhaven.vehicle.VehicleEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;

/**
 * The shared behaviour library. Every goal works on a {@link Wildlife} and reads its {@link Species}: traits decide
 * which goals an animal gets, and all neighbour queries are bounded boxes around the animal (a few blocks, a handful
 * of entities), run every few ticks, never a world-wide search.
 *
 * <p>Priorities (lower runs first): territory warning 0, flee 1, back to habitat band 2, hunt 3, lights / vents 4,
 * school 5, wander 6.
 */
public final class CreatureGoals {

    private CreatureGoals() {}

    public static void addTo(Wildlife w, net.minecraft.world.entity.ai.goal.GoalSelector goals) {
        Species sp = w.species();
        if (sp.has(Trait.TERRITORIAL)) goals.addGoal(0, new TerritoryGoal(w));
        goals.addGoal(1, new FleeGoal(w));
        goals.addGoal(2, new BandGoal(w));
        if (sp.has(Trait.HUNTER)) goals.addGoal(3, new HuntGoal(w));
        if (sp.has(Trait.CURIOUS) || sp.has(Trait.LIGHT_ATTRACTED)) goals.addGoal(4, new LightGoal(w));
        if (sp.has(Trait.VENT_DWELLER)) goals.addGoal(4, new VentGoal(w));
        if (sp.has(Trait.SCHOOLING)) goals.addGoal(5, new SchoolGoal(w));
        goals.addGoal(6, new WanderGoal(w));
    }

    // ------------------------------------------------------------------ helpers

    /** A light the animal can see: a submersible with its lights on, a suit helmet lamp, a lit block item in hand. */
    static boolean isLight(Entity e) {
        if (e instanceof VehicleEntity v) return v.headlights() && v.energy() > 0;
        if (e instanceof Player p && !p.isSpectator()) {
            if (Suits.has(p, Suits.HELMET_LAMP)) return true;
            return emitsLight(p.getMainHandItem()) || emitsLight(p.getOffhandItem());
        }
        return false;
    }

    private static boolean emitsLight(ItemStack stack) {
        return stack.getItem() instanceof BlockItem b && b.getBlock().defaultBlockState().getLightEmission() > 0;
    }

    @Nullable
    static <E extends Entity> E nearest(Mob self, Class<E> type, double r, java.util.function.Predicate<E> filter) {
        List<E> list = self.level().getEntitiesOfClass(type, self.getBoundingBox().inflate(r), filter);
        E best = null;
        double bd = Double.MAX_VALUE;
        for (E e : list) {
            double d = e.distanceToSqr(self);
            if (d < bd && d <= r * r) {
                bd = d;
                best = e;
            }
        }
        return best;
    }

    static boolean watchablePlayer(Player p) {
        return p.isAlive() && !p.isSpectator() && EntitySelector.NO_CREATIVE_OR_SPECTATOR.test(p);
    }

    /** Moves away from a point: a spot {@code dist} blocks directly away, or failing that any spot in the far half. */
    @Nullable
    static Vec3 awayFrom(Wildlife w, Vec3 from, double dist) {
        Vec3 pos = w.self().position();
        Vec3 dir = pos.subtract(from);
        if (dir.lengthSqr() < 1e-4) dir = new Vec3(w.self().getRandom().nextGaussian(), 0, w.self().getRandom().nextGaussian());
        dir = dir.normalize();
        for (int i = 0; i < 4; i++) {
            Vec3 jitter = new Vec3(w.self().getRandom().nextGaussian() * 0.4, w.self().getRandom().nextGaussian() * 0.25,
                w.self().getRandom().nextGaussian() * 0.4);
            Vec3 t = pos.add(dir.add(jitter).normalize().scale(dist));
            if (w.canGo(t)) return t;
        }
        return w.randomSpot((int) dist, 3, pos.add(dir.scale(dist * 0.6)));
    }

    // ------------------------------------------------------------------ goals

    abstract static class Base extends Goal {
        final Wildlife w;
        final PathfinderMob mob;
        final Species sp;

        Base(Wildlife w) {
            this.w = w;
            this.mob = w.self();
            this.sp = w.species();
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }
    }

    /**
     * Skittish animals flee players, moving vehicles and predators that come close; every animal flees what just hurt
     * it. Light-shy ones back away from lamps.
     */
    static final class FleeGoal extends Base {
        private int check, time;
        @Nullable private Entity threat;

        FleeGoal(Wildlife w) {
            super(w);
        }

        @Override
        public boolean canUse() {
            if (--check > 0) return false;
            check = 5;
            threat = findThreat();
            return threat != null;
        }

        @Nullable
        private Entity findThreat() {
            LivingEntity attacker = mob.getLastHurtByMob();
            if (attacker != null && mob.tickCount - mob.getLastHurtByMobTimestamp() < 80) return attacker;
            if (sp.has(Trait.SKITTISH)) {
                double r = sp.width() < 0.8 ? 5 : 7;
                Player p = nearest(mob, Player.class, r, CreatureGoals::watchablePlayer);
                if (p != null && p.getVehicle() == null) return p;
                VehicleEntity v = nearest(mob, VehicleEntity.class, r + 2, e -> e.getDeltaMovement().lengthSqr() > 0.002);
                if (v != null) return v;
                Mob predator = nearest(mob, Mob.class, 8, m -> m instanceof Wildlife o && o.species().has(Trait.HUNTER)
                    && o.species().feedsOn().contains(sp.id()));
                if (predator != null) return predator;
            }
            if (sp.has(Trait.LIGHT_REPELLED)) {
                Entity light = nearest(mob, Entity.class, 6, CreatureGoals::isLight);
                if (light != null) return light;
            }
            return null;
        }

        @Override
        public void start() {
            time = 30 + mob.getRandom().nextInt(25);
            go();
            if (sp.has(Trait.SCHOOLING)) CreatureSounds.play(mob, sp.signal());
        }

        private void go() {
            if (threat == null) return;
            Vec3 t = awayFrom(w, threat.position(), sp.has(Trait.LIGHT_REPELLED) && !(threat instanceof LivingEntity) ? 5 : 9);
            if (t != null) w.steer(t, sp.has(Trait.LIGHT_REPELLED) ? 1.4 : 2.3);
        }

        @Override
        public boolean canContinueToUse() {
            return time > 0 && threat != null && threat.isAlive();
        }

        @Override
        public void tick() {
            time--;
            if (time % 12 == 0 || w.arrived()) go();
        }

        @Override
        public void stop() {
            threat = null;
        }
    }

    /** Back into the habitat band (depth under the ice / above the floor) and, for territorial species, home. */
    static final class BandGoal extends Base {
        private int check, time;

        BandGoal(Wildlife w) {
            super(w);
        }

        @Override
        public boolean canUse() {
            if (--check > 0) return false;
            check = 40 + mob.getRandom().nextInt(20);
            if (!mob.isInWater()) return false;
            Vec3 fix = null;
            if (sp.has(Trait.TERRITORIAL) && mob.blockPosition().distSqr(w.home()) > 16 * 16) fix = Vec3.atCenterOf(w.home());
            else if (!w.inBand()) fix = w.bandFix();
            if (fix == null) return false;
            w.steer(fix, 1.0);
            time = 100;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return --time > 0 && !w.arrived();
        }
    }

    /**
     * Territory (Ribbonjaw): a player who comes within 6 blocks is watched and warned with flashing chevrons and a
     * ringing call, harder the longer they stay. Only someone who lingers about 3.5 seconds within 4.5 blocks, outside
     * a vehicle, is nipped once (the species' attack, 1 heart); the animal then backs off for 10 seconds. It never
     * chases beyond its territory or for more than 1.5 seconds. Backing away always ends it.
     */
    static final class TerritoryGoal extends Base {
        static final double WATCH = 6, STRIKE = 4.5;
        static final int LINGER_TICKS = 70, STRIKE_TICKS = 30, COOLDOWN = 200;
        @Nullable private Player intruder;
        private int linger, strike, cooldown, check;

        TerritoryGoal(Wildlife w) {
            super(w);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (cooldown > 0) {
                cooldown -= 1;
                return false;
            }
            if (--check > 0) return false;
            check = 10;
            if (mob.blockPosition().distSqr(w.home()) > 14 * 14) return false;
            intruder = nearest(mob, Player.class, WATCH, CreatureGoals::watchablePlayer);
            return intruder != null;
        }

        @Override
        public void start() {
            linger = 0;
            strike = 0;
            if (intruder instanceof ServerPlayer sp && intruder.getVehicle() == null) {
                sp.displayClientMessage(Component.translatable("message.starhaven.creature.ribbonjaw_warning")
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return intruder != null && intruder.isAlive() && watchablePlayer(intruder) && mob.distanceTo(intruder) < 10
                && mob.blockPosition().distSqr(w.home()) < 18 * 18;
        }

        @Override
        public void tick() {
            if (intruder == null) return;
            double d = mob.distanceTo(intruder);
            if (strike > 0) {
                strike--;
                w.steer(intruder.position().add(0, intruder.getBbHeight() * 0.5, 0), 2.6);
                if (mob.getBoundingBox().inflate(0.5).intersects(intruder.getBoundingBox())) {
                    if (intruder.getVehicle() == null) {
                        mob.doHurtTarget(intruder);
                        CreatureSounds.play(mob, sp.bite());
                    }
                    end(COOLDOWN);
                } else if (strike == 0) {
                    end(COOLDOWN / 2);
                }
                return;
            }
            // hold station a few blocks off, broadside-on, facing the intruder
            Vec3 dir = mob.position().subtract(intruder.position());
            Vec3 hold = intruder.position().add(dir.lengthSqr() < 1e-3 ? new Vec3(3, 0, 0) : dir.normalize().scale(3.5));
            if (w.canGo(hold)) w.steer(hold, 0.6);
            linger = d < WATCH ? linger + 1 : Math.max(0, linger - 3);
            w.setDisplay(40 + Math.min(60, linger * 60 / LINGER_TICKS));
            if (mob.tickCount % 20 == 0) CreatureSounds.play(mob, sp.signal());
            if (linger >= LINGER_TICKS && d < STRIKE && intruder.getVehicle() == null) strike = STRIKE_TICKS;
        }

        private void end(int cool) {
            cooldown = cool;
            w.setDisplay(0);
            Vec3 away = awayFrom(w, intruder.position(), 8);
            if (away != null) w.steer(away, 1.4);
            intruder = null;
        }

        @Override
        public void stop() {
            w.setDisplay(0);
            if (intruder != null) cooldown = Math.max(cooldown, 40);
            intruder = null;
            strike = 0;
        }
    }

    /** Hunters chase a prey species for a few seconds; a catch feeds them for a minute. Prey that sees it coming flees. */
    static final class HuntGoal extends Base {
        @Nullable private Mob prey;
        private int hunger = 400, time, check;

        HuntGoal(Wildlife w) {
            super(w);
        }

        @Override
        public boolean canUse() {
            if (hunger > 0) {
                hunger--;
                return false;
            }
            if (--check > 0) return false;
            check = 40;
            prey = nearest(mob, Mob.class, 12, m -> m instanceof Wildlife o && sp.feedsOn().contains(o.species().id()) && m.isAlive());
            return prey != null;
        }

        @Override
        public void start() {
            time = 100;
        }

        @Override
        public boolean canContinueToUse() {
            return prey != null && prey.isAlive() && time > 0 && mob.distanceTo(prey) < 16;
        }

        @Override
        public void tick() {
            time--;
            w.steer(prey.position(), 2.0);
            if (mob.getBoundingBox().inflate(0.3).intersects(prey.getBoundingBox())) {
                prey.hurt(mob.damageSources().mobAttack(mob), 50);
                CreatureSounds.play(mob, sp.bite());
                hunger = 1200 + mob.getRandom().nextInt(600);
                prey = null;
            }
        }

        @Override
        public void stop() {
            if (prey != null) hunger = 300;    // it got away
            prey = null;
        }
    }

    /**
     * Curious animals come to look at lights and vehicles (and keep their distance); light-attracted drifters drift
     * toward lamps. Interest fades after a while and returns later.
     */
    static final class LightGoal extends Base {
        @Nullable private Entity light;
        private int time, bored, check;
        private final double keep;

        LightGoal(Wildlife w) {
            super(w);
            this.keep = sp.has(Trait.LIGHT_ATTRACTED) ? 2.5 : 4 + sp.width() * 1.5;
        }

        @Override
        public boolean canUse() {
            if (bored > 0) {
                bored--;
                return false;
            }
            if (--check > 0) return false;
            check = 20;
            double r = sp.width() > 2 ? 24 : 14;
            light = nearest(mob, Entity.class, r, e -> e != mob && (isLight(e) || (sp.has(Trait.CURIOUS) && e instanceof SubmersibleEntity)));
            return light != null;
        }

        @Override
        public void start() {
            time = 160 + mob.getRandom().nextInt(200);
        }

        @Override
        public boolean canContinueToUse() {
            return light != null && light.isAlive() && time > 0 && mob.distanceTo(light) < 30;
        }

        @Override
        public void tick() {
            time--;
            if (mob.tickCount % 10 != 0) return;
            Vec3 c = light.position().add(0, light.getBbHeight() * 0.5, 0);
            Vec3 dir = mob.position().subtract(c);
            if (dir.lengthSqr() < 1e-3) dir = new Vec3(1, 0, 0);
            // circle slowly around the light at the keeping distance
            double a = Math.atan2(dir.z, dir.x) + 0.35;
            Vec3 t = c.add(Math.cos(a) * keep, Math.max(-1.5, Math.min(1.5, dir.y)), Math.sin(a) * keep);
            if (w.canGo(t)) w.steer(t, sp.has(Trait.DRIFTER) ? 1.0 : 0.8);
        }

        @Override
        public void stop() {
            light = null;
            bored = 300 + mob.getRandom().nextInt(500);
        }
    }

    /** Vent dwellers walk to a vent, graze beside it for a while, then wander to another spot on the vent field. */
    static final class VentGoal extends Base {
        @Nullable private BlockPos vent;
        private int time, check, graze;

        VentGoal(Wildlife w) {
            super(w);
        }

        @Override
        public boolean canUse() {
            if (--check > 0) return false;
            check = 60 + mob.getRandom().nextInt(60);
            if (vent == null || !mob.level().getBlockState(vent).is(com.starhaven.registry.ModBlocks.HYDROTHERMAL_VENT)
                || vent.distSqr(mob.blockPosition()) > 20 * 20) {
                vent = CreatureSpawning.nearestVent(mob.level(), mob.blockPosition(), 10, 5);
            }
            return vent != null;
        }

        @Override
        public void start() {
            time = 200 + mob.getRandom().nextInt(200);
            graze = 0;
            pickSpot();
        }

        private void pickSpot() {
            Vec3 spot = w.randomSpot(3, 2, Vec3.atCenterOf(vent));
            if (spot != null) w.steer(spot, 0.8);
        }

        @Override
        public boolean canContinueToUse() {
            return vent != null && --time > 0;
        }

        @Override
        public void tick() {
            if (w.arrived()) {
                if (graze++ > 60 + mob.getRandom().nextInt(80)) {
                    graze = 0;
                    pickSpot();
                }
            }
        }
    }

    /**
     * Schools: the member with the lowest id nearby leads (it wanders); the others hold a loose formation slot behind
     * and beside it, refreshed every few ticks from a bounded query of at most a dozen neighbours.
     */
    static final class SchoolGoal extends Base {
        @Nullable private Mob leader;
        private int check;

        SchoolGoal(Wildlife w) {
            super(w);
        }

        @Override
        public boolean canUse() {
            if (--check > 0) return false;
            check = 10;
            leader = findLeader();
            return leader != null;
        }

        @Nullable
        private Mob findLeader() {
            List<Mob> mates = mob.level().getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(8),
                m -> m != mob && m instanceof Wildlife o && o.species() == sp && m.isAlive());
            Mob best = null;
            int n = 0;
            for (Mob m : mates) {
                if (++n > 12) break;
                if (m.getId() < mob.getId() && (best == null || m.getId() < best.getId())) best = m;
            }
            return best;
        }

        @Override
        public boolean canContinueToUse() {
            return leader != null && leader.isAlive() && mob.distanceToSqr(leader) < 14 * 14;
        }

        @Override
        public void tick() {
            if (mob.tickCount % 4 != (mob.getId() & 3)) return;
            int slot = Math.floorMod(mob.getId() * 31, 7);
            double side = (slot % 2 == 0 ? 1 : -1) * (0.8 + (slot / 2) * 0.7);
            double back = 1.2 + (slot / 2) * 0.6;
            double up = ((slot * 13) % 5 - 2) * 0.25;
            Vec3 fwd = Vec3.directionFromRotation(0, leader.getYRot());
            Vec3 right = new Vec3(-fwd.z, 0, fwd.x);
            Vec3 t = leader.position().add(fwd.scale(-back)).add(right.scale(side)).add(0, up, 0);
            double d = mob.position().distanceTo(t);
            w.steer(t, d > 3 ? 1.6 : 1.0);
        }

        @Override
        public void stop() {
            leader = null;
        }
    }

    /** Swims (or walks, for bottom dwellers) to random reachable spots in its band, pausing in between. */
    static final class WanderGoal extends Base {
        private int pause, time;

        WanderGoal(Wildlife w) {
            super(w);
        }

        @Override
        public boolean canUse() {
            if (--pause > 0) return false;
            pause = pauseTicks();
            if (!mob.isInWater()) return false;
            int h = sp.width() > 2 ? 24 : sp.has(Trait.BOTTOM_DWELLER) ? 6 : 8;
            int v = sp.width() > 2 ? 4 : sp.has(Trait.BOTTOM_DWELLER) ? 2 : 4;
            Vec3 around = sp.has(Trait.TERRITORIAL) ? Vec3.atCenterOf(w.home()) : null;
            Vec3 t = w.randomSpot(h, v, around);
            if (t == null) return false;
            w.steer(t, 1.0);
            time = 200;
            return true;
        }

        private int pauseTicks() {
            var r = mob.getRandom();
            if (sp.width() > 2) return 20 + r.nextInt(40);
            if (sp.has(Trait.DRIFTER)) return 60 + r.nextInt(100);
            if (sp.has(Trait.BOTTOM_DWELLER)) return 80 + r.nextInt(160);
            if (sp.has(Trait.NOCTURNAL) && mob.level().isDay()) return 200 + r.nextInt(200);
            return 15 + r.nextInt(50);
        }

        @Override
        public boolean canContinueToUse() {
            return --time > 0 && !w.arrived();
        }
    }
}
