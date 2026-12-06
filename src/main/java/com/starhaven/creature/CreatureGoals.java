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
 * <p>Priorities (lower runs first): fight (provoked, group defence, hostile hunting) and territory warning 0, hide /
 * flee 1, back to habitat band 2, hunt 3, lights / feed spots 4, school / herd / flock and perch 5, wander 6.
 */
public final class CreatureGoals {

    private CreatureGoals() {}

    public static void addTo(Wildlife w, net.minecraft.world.entity.ai.goal.GoalSelector goals) {
        Species sp = w.species();
        if (sp.medium() == Species.Medium.LAND) goals.addGoal(0, new LeaveFluidGoal(w));
        if (sp.fights()) goals.addGoal(0, new FightGoal(w));      // Stage 7F: before the territory warning
        if (sp.has(Trait.TERRITORIAL)) goals.addGoal(0, new TerritoryGoal(w));
        if (sp.has(Trait.HIDES)) goals.addGoal(1, new HideGoal(w));      // before flee: same priority, checked first
        goals.addGoal(1, new FleeGoal(w));
        goals.addGoal(2, new BandGoal(w));
        if (sp.has(Trait.HUNTER)) goals.addGoal(3, new HuntGoal(w));
        if (sp.has(Trait.CURIOUS) || sp.has(Trait.LIGHT_ATTRACTED)) goals.addGoal(4, new LightGoal(w));
        if (sp.feed() != null) goals.addGoal(4, new FeedGoal(w));
        if (sp.has(Trait.SCHOOLING)) goals.addGoal(5, new SchoolGoal(w));
        if (sp.perch() != null && (sp.has(Trait.PERCHER) || sp.has(Trait.NOCTURNAL))) goals.addGoal(5, new PerchGoal(w));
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

    /** Stage 7F: a player under the Hushed Step effect, whom wildlife does not notice unless they hurt it. */
    public static boolean hushed(Entity e) {
        return e instanceof LivingEntity l && com.starhaven.wildlife.WildEffects.HUSHED != null
            && l.hasEffect(com.starhaven.wildlife.WildEffects.HUSHED);
    }

    /** A player wildlife reacts to on sight: watchable and not hushed. */
    static boolean noticedPlayer(Player p) {
        return watchablePlayer(p) && !hushed(p);
    }

    /** Whether anyone in this world may be fought (nothing fights on Peaceful). */
    static boolean fightsAllowed(Mob mob) {
        return mob.level().getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL;
    }

    /** A valid foe: alive, not a creative/spectator player, not another animal of the same species. */
    static boolean validFoe(Mob mob, @Nullable LivingEntity e) {
        if (e == null || !e.isAlive() || e == mob) return false;
        if (e instanceof Player p) return watchablePlayer(p);
        return !(e instanceof Wildlife o && o.species() == ((Wildlife) mob).species());
    }

    /**
     * Stage 7F: called when an animal is hurt. A neutral or territorial animal that was hurt by someone takes them as its
     * foe, and so do up to eight of its kind within 12 blocks (group defence: a herd turns on whoever attacked one of
     * them). Passive animals only flee (see {@link FleeGoal}); hostile ones are already fighting.
     */
    public static void provoked(Wildlife w, net.minecraft.world.damagesource.DamageSource source) {
        Mob mob = w.self();
        if (mob.level().isClientSide || !(source.getEntity() instanceof LivingEntity attacker)) return;
        Species sp = w.species();
        if (!sp.fights() || !validFoe(mob, attacker)) return;
        w.setFoe(attacker);
        if (sp.temperament() == Species.Temperament.HOSTILE) return;
        List<Mob> mates = mob.level().getEntitiesOfClass(Mob.class, mob.getBoundingBox().inflate(12),
            m -> m != mob && m instanceof Wildlife o && o.species() == sp && m.isAlive());
        int n = 0;
        for (Mob m : mates) {
            if (++n > 8) break;
            if (((Wildlife) m).foe() == null) ((Wildlife) m).setFoe(attacker);
        }
    }

    /** Healthy enough to keep fighting (neutral and territorial animals break off below 30 % health and flee). */
    static boolean healthy(Mob mob, Species sp) {
        return sp.temperament() == Species.Temperament.HOSTILE || mob.getHealth() > mob.getMaxHealth() * 0.3f;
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

    /** The school/herd/flock member it follows: the one with the lowest id within 8 blocks (≤ 12 looked at), or null. */
    @Nullable
    static Mob schoolLeader(Mob mob, Species sp) {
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
            if (attacker != null && mob.tickCount - mob.getLastHurtByMobTimestamp() < 80) {
                // Stage 7F: an animal that fights back stands its ground while it is healthy (the fight goal has it)
                if (sp.fights() && fightsAllowed(mob) && healthy(mob, sp) && validFoe(mob, attacker)) return null;
                return attacker;
            }
            if (sp.has(Trait.SKITTISH)) {
                double r = sp.width() < 0.8 ? 5 : 7;
                if (w.restState() == 2) return null;          // buried: it stays put
                if (sp.has(Trait.BURROWER) && (!mob.onGround() || sp.ground() == null
                    || sp.ground().test(mob.level().getBlockState(mob.blockPosition().below())))) return null;   // it digs in instead
                Player p = nearest(mob, Player.class, r, CreatureGoals::noticedPlayer);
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
            if (!w.inMedium() || w.restState() != 0) return false;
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
            if (w.foe() != null) return false;                    // provoked: the fight goal has it (Stage 7F)
            intruder = nearest(mob, Player.class, WATCH, CreatureGoals::noticedPlayer);
            // Stage 6G: a light-shy territorial animal (the Gloomstalker) does not challenge someone carrying a light
            if (intruder != null && sp.has(Trait.LIGHT_REPELLED) && isLight(intruder)) intruder = null;
            return intruder != null;
        }

        @Override
        public void start() {
            linger = 0;
            strike = 0;
            if (intruder instanceof ServerPlayer sp && intruder.getVehicle() == null) {
                sp.displayClientMessage(Component.translatable("message.starhaven.creature." + w.species().id() + "_warning")
                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return intruder != null && intruder.isAlive() && noticedPlayer(intruder) && mob.distanceTo(intruder) < 10
                && mob.blockPosition().distSqr(w.home()) < 18 * 18 && w.foe() == null;
        }

        @Override
        public void tick() {
            if (intruder == null) return;
            if (sp.has(Trait.LIGHT_REPELLED) && isLight(intruder)) {      // a lamp came out: it backs off at once
                end(COOLDOWN / 2);
                return;
            }
            double d = mob.distanceTo(intruder);
            if (strike > 0) {
                strike--;
                w.steer(intruder.position().add(0, intruder.getBbHeight() * 0.5, 0), 2.6);
                if (mob.getBoundingBox().inflate(0.5).intersects(intruder.getBoundingBox())) {
                    if (intruder.getVehicle() == null) {
                        if (mob.doHurtTarget(intruder) && sp.burnSeconds() > 0) intruder.igniteForSeconds(sp.burnSeconds());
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

    /**
     * Stage 7F — fighting, the same goal for every medium (it steers with {@link Wildlife#steer}, so swimmers, walkers
     * and fliers all use it):
     * <ul>
     *   <li>a provoked neutral or territorial animal (and its alerted group, see {@link #provoked}) goes for its foe and
     *       strikes with its attack when in reach, every 1.25 s, at most three hits; it gives up when the foe is 20 blocks
     *       away, leaves its home range, after 12 s, or when it is badly hurt (then it flees);</li>
     *   <li>a hostile animal also picks a person it can see within its aggro range (3 blocks for someone Hushed),
     *       on foot, never someone carrying a light if it is light-shy, and chases at most 15 s and never beyond its
     *       leash (home range + 10).</li>
     * </ul>
     * Nothing fights on Peaceful. Queries: one bounded box every 5 ticks.
     */
    static final class FightGoal extends Base {
        @Nullable private LivingEntity target;
        private int time, cooldown, check, hits, strikeIn;

        FightGoal(Wildlife w) {
            super(w);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean hostile() {
            return sp.temperament() == Species.Temperament.HOSTILE;
        }

        private int leash() {
            return Math.max(sp.roam(), 16) + 10;
        }

        private boolean nearHome(int slack) {
            return mob.blockPosition().distSqr(w.home()) < (double) (leash() + slack) * (leash() + slack);
        }

        @Override
        public boolean canUse() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            if (--check > 0) return false;
            check = 5;
            if (!fightsAllowed(mob)) {
                w.setFoe(null);
                return false;
            }
            target = pick();
            return target != null;
        }

        @Nullable
        private LivingEntity pick() {
            LivingEntity foe = w.foe();
            if (foe != null) {
                if (validFoe(mob, foe) && mob.distanceToSqr(foe) < 24 * 24 && healthy(mob, sp)) return foe;
                w.setFoe(null);
            }
            if (!hostile() || !nearHome(0) || w.restState() == 2) return null;
            Player p = nearest(mob, Player.class, sp.aggroRange(), pl -> watchablePlayer(pl) && pl.getVehicle() == null
                && (!hushed(pl) || pl.distanceToSqr(mob) < 9)
                && !(sp.has(Trait.LIGHT_REPELLED) && isLight(pl)) && mob.hasLineOfSight(pl));
            return p;
        }

        @Override
        public void start() {
            time = hostile() ? 300 : 240;
            hits = 0;
            strikeIn = 10;
            w.setRestState(0);
            w.setDisplay(100);
            CreatureSounds.play(mob, sp.signal());
            if (hostile() && target instanceof ServerPlayer p) {
                p.displayClientMessage(Component.translatable("message.starhaven.creature.hostile_" + sp.id())
                    .withStyle(ChatFormatting.RED), true);
            }
        }

        @Override
        public boolean canContinueToUse() {
            if (target == null || !validFoe(mob, target) || time <= 0 || !fightsAllowed(mob)) return false;
            if (mob.distanceToSqr(target) > 20 * 20 || !nearHome(6) || !healthy(mob, sp)) return false;
            if (hostile() && target.getVehicle() != null) return false;
            if (hostile() && sp.has(Trait.LIGHT_REPELLED) && isLight(target)) return false;
            return hits < (hostile() ? 6 : 3);
        }

        @Override
        public void tick() {
            time--;
            if (strikeIn > 0) strikeIn--;
            mob.getLookControl().setLookAt(target, 30, 30);
            if (mob.tickCount % 4 == 0 || w.arrived()) {
                double up = sp.medium() == Species.Medium.LAND ? 0 : target.getBbHeight() * 0.5;
                w.steer(target.position().add(0, up, 0), hostile() ? 1.9 : 1.7);
            }
            double reach = 0.5 + sp.width() * 0.2;
            if (strikeIn == 0 && mob.getBoundingBox().inflate(reach).intersects(target.getBoundingBox())) {
                if (mob.doHurtTarget(target)) {
                    hits++;
                    if (sp.burnSeconds() > 0) target.igniteForSeconds(sp.burnSeconds());
                    CreatureSounds.play(mob, sp.bite());
                }
                strikeIn = 25;
            }
        }

        @Override
        public void stop() {
            if (target != null && target == w.foe()) w.setFoe(null);
            target = null;
            w.setDisplay(0);
            w.stopSteering();
            cooldown = hostile() ? 100 : 40;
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
            Vec3 c = light.position().add(0, light.getBbHeight() * (sp.medium() == Species.Medium.AIR ? 0.9 : 0.5), 0);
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

    /**
     * Walkers never stay in lava (or, unless amphibious, in water): one that ends up there — shouldered off the edge by
     * its group, caught by a lava flow, knocked in — heads for the nearest standing spot on its own ground at once
     * (heat-proof species survive the moment; spawning and path finding never put them there).
     */
    static final class LeaveFluidGoal extends Base {
        private int time, repick;

        LeaveFluidGoal(Wildlife w) {
            super(w);                                  // MOVE only: vanilla's float goal keeps the JUMP flag and lifts it
        }

        private boolean stuck() {
            return mob.isInLava() || (mob.isInWater() && !sp.has(Trait.AMPHIBIOUS));
        }

        @Override
        public boolean canUse() {
            return stuck();
        }

        @Override
        public void start() {
            time = 200;
            repick = 0;
            w.setRestState(0);
        }

        @Override
        public boolean canContinueToUse() {
            return stuck() && --time > 0;
        }

        @Nullable private Vec3 out;

        @Override
        public void tick() {
            if (--repick <= 0 || out == null) {
                repick = 20;
                out = nearestShore();
            }
            Vec3 to = out != null ? out : Vec3.atBottomCenterOf(w.home());
            mob.getMoveControl().setWantedPosition(to.x, to.y, to.z, 1.8);
            // scramble: fluids slow walking to a crawl, so it paddles hard toward the shore (the float goal lifts it)
            Vec3 d = new Vec3(to.x - mob.getX(), 0, to.z - mob.getZ());
            if (d.lengthSqr() > 1e-3) mob.setDeltaMovement(mob.getDeltaMovement().add(d.normalize().scale(0.03)));
        }

        /** The nearest standing spot (own ground, nothing fluid) in rings up to 4 blocks out. */
        @Nullable
        private Vec3 nearestShore() {
            if (!(mob instanceof LandCreature land)) return w.randomSpot(4, 2, null);
            BlockPos at = mob.blockPosition();
            for (int r = 1; r <= 4; r++) {
                Vec3 best = null;
                double bd = Double.MAX_VALUE;
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                        BlockPos p = land.stand(at.getX() + dx, at.getY() + 2, at.getZ() + dz, 5);
                        if (p == null) continue;
                        Vec3 c = Vec3.atBottomCenterOf(p);
                        double dd = c.distanceToSqr(mob.position());
                        if (dd < bd) {
                            bd = dd;
                            best = c;
                        }
                    }
                }
                if (best != null) return best;
            }
            return null;
        }

        @Override
        public void stop() {
            w.stopSteering();
            out = null;
        }
    }

    /**
     * Grazers go to their feed (vents, lantern kelp, seeps, lava edges, crystals, glowfronds, moss), browse beside it
     * for a while at a few spots, then move on. The feed is found with a bounded, palette-first block search every
     * 3–6 seconds; while browsing the display value shows it (head down, gape) for species that use it.
     */
    static final class FeedGoal extends Base {
        @Nullable private BlockPos feed;
        private int time, check, graze;
        private final boolean shows;

        FeedGoal(Wildlife w) {
            super(w);
            this.shows = !sp.has(Trait.TERRITORIAL) && !sp.has(Trait.FILTER_FEEDER);
        }

        @Override
        public boolean canUse() {
            if (--check > 0) return false;
            check = 60 + mob.getRandom().nextInt(60);
            if (!w.inMedium() || w.restState() != 0) return false;
            if (sp.has(Trait.NOCTURNAL) && sp.medium() != Species.Medium.WATER && mob.level().isDay()) return false;
            if (sp.has(Trait.SCHOOLING) && schoolLeader(mob, sp) != null) return false;    // the leader leads them to it
            if (feed == null || !sp.feed().test(mob.level().getBlockState(feed)) || feed.distSqr(mob.blockPosition()) > 20 * 20) {
                feed = CreatureSpawning.nearestBlock(mob.level(), mob.blockPosition(), sp.feedH(), sp.feedV(), sp.feed());
            }
            return feed != null;
        }

        @Override
        public void start() {
            time = 200 + mob.getRandom().nextInt(200);
            graze = 0;
            pickSpot();
        }

        private void pickSpot() {
            Vec3 spot = w.randomSpot(3, 2, Vec3.atCenterOf(feed));
            if (spot != null) w.steer(spot, 0.8);
        }

        @Override
        public boolean canContinueToUse() {
            return feed != null && --time > 0 && w.restState() == 0;
        }

        @Override
        public void tick() {
            if (w.arrived()) {
                if (shows) w.setDisplay(100);
                if (graze++ > 60 + mob.getRandom().nextInt(80)) {
                    graze = 0;
                    if (shows) w.setDisplay(0);
                    pickSpot();
                }
            }
        }

        @Override
        public void stop() {
            if (shows) w.setDisplay(0);
        }
    }

    /**
     * Perching: a percher (the Parasol Glider) now and then flies to a spot under its perch block and hangs there for
     * 10–25 s; a nocturnal flier (the Glowmoth) settles on its perch for the whole day. The perch is found by probing at
     * most a dozen short columns around it; anything that threatens it (flee, priority 1) ends the rest.
     */
    static final class PerchGoal extends Base {
        @Nullable private Vec3 spot;
        private int time, check, cooldown, approach;
        private boolean settled;

        PerchGoal(Wildlife w) {
            super(w);
        }

        private boolean nocturnal() {
            return sp.has(Trait.NOCTURNAL);
        }

        @Override
        public boolean canUse() {
            if (cooldown > 0) {
                cooldown--;
                return false;
            }
            if (--check > 0) return false;
            check = 40;
            if (nocturnal() ? !mob.level().isDay() : mob.getRandom().nextInt(3) != 0) return false;
            spot = findPerch();
            return spot != null;
        }

        @Nullable
        private Vec3 findPerch() {
            var r = mob.getRandom();
            var level = mob.level();
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int i = 0; i < 12; i++) {
                int x = mob.getBlockX() + r.nextInt(17) - 8, z = mob.getBlockZ() + r.nextInt(17) - 8;
                int y0 = mob.getBlockY() + r.nextInt(7) - 3;
                if (sp.perchHang()) {
                    for (int k = 0; k <= 8; k++) {
                        m.set(x, y0 + k, z);
                        if (!level.isLoaded(m)) break;
                        var s = level.getBlockState(m);
                        if (s.isAir()) continue;
                        if (sp.perch().test(s)) {
                            Vec3 t = new Vec3(x + 0.5, m.getY() - sp.height() - 0.02, z + 0.5);
                            if (w.canGo(t)) return t;
                        }
                        break;
                    }
                } else {
                    for (int k = 0; k <= 8; k++) {
                        m.set(x, y0 + 3 - k, z);
                        if (!level.isLoaded(m)) break;
                        var s = level.getBlockState(m);
                        if (s.isAir()) continue;
                        if (sp.perch().test(s) && level.getBlockState(m.above()).isAir()) {
                            Vec3 t = new Vec3(x + 0.5, m.getY() + 1.02, z + 0.5);
                            if (w.canGo(t)) return t;
                        }
                        break;
                    }
                }
            }
            return null;
        }

        @Override
        public void start() {
            time = nocturnal() ? 1200 + mob.getRandom().nextInt(1200) : 200 + mob.getRandom().nextInt(300);
            approach = 200;
            settled = false;
            w.steer(spot, 0.8);
        }

        @Override
        public boolean canContinueToUse() {
            if (spot == null || time <= 0 || approach <= 0) return false;
            if (nocturnal() && !mob.level().isDay()) return false;
            return true;
        }

        @Override
        public void tick() {
            if (!settled) {
                approach--;
                if (mob.position().distanceToSqr(spot) < 0.6 * 0.6) {
                    settled = true;
                    w.stopSteering();
                    w.setRestState(1);
                } else if (w.arrived()) {
                    w.steer(spot, 0.6);
                }
                return;
            }
            time--;
            if (mob.tickCount % 20 == 0) {
                // the perch is gone (broken): fly off
                BlockPos at = BlockPos.containing(spot.x, sp.perchHang() ? spot.y + sp.height() + 0.5 : spot.y - 0.5, spot.z);
                if (!sp.perch().test(mob.level().getBlockState(at))) time = 0;
            }
        }

        @Override
        public void stop() {
            w.setRestState(0);
            if (settled) CreatureSounds.play(mob, sp.signal());     // taking off (the glider's whistle)
            spot = null;
            cooldown = 200 + mob.getRandom().nextInt(400);
        }
    }

    /**
     * Hiding instead of running: a hider (the Spore Crawler) curls up and puffs spores when a player or a moving
     * vehicle comes close, and uncurls a few seconds after it is gone; a burrower (the Ash Delver) sinks into its own
     * ground the same way, and also rests buried now and then on its own (it surfaces again after 15–40 s). Something
     * that hurts it ends the hiding (then it flees).
     */
    static final class HideGoal extends Base {
        private int time, check, surfaced;
        private boolean threatened;

        HideGoal(Wildlife w) {
            super(w);
            setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
        }

        private boolean burrower() {
            return sp.has(Trait.BURROWER);
        }

        private boolean recentlyHurt() {
            return mob.getLastHurtByMob() != null && mob.tickCount - mob.getLastHurtByMobTimestamp() < 80;
        }

        @Nullable
        private Entity threat() {
            double r = sp.width() < 0.8 ? 4.5 : 6;
            Player p = nearest(mob, Player.class, r, CreatureGoals::noticedPlayer);
            if (p != null) return p;
            return nearest(mob, VehicleEntity.class, r + 2, e -> e.getDeltaMovement().lengthSqr() > 0.002);
        }

        /** A burrower only digs into its own ground (the ash), standing on it. */
        private boolean onOwnGround() {
            if (!mob.onGround()) return false;
            return sp.ground() == null || sp.ground().test(mob.level().getBlockState(mob.blockPosition().below()));
        }

        @Override
        public boolean canUse() {
            surfaced++;
            if (--check > 0) return false;
            check = 10;
            if (recentlyHurt() || !w.inMedium()) return false;
            if (burrower() && !onOwnGround()) return false;
            threatened = threat() != null;
            if (threatened) return true;
            return burrower() && surfaced > 400 && mob.getRandom().nextInt(6) == 0;
        }

        @Override
        public void start() {
            w.stopSteering();
            w.setDisplay(0);
            w.setRestState(burrower() ? 2 : 1);
            time = threatened ? 60 + mob.getRandom().nextInt(60) : 300 + mob.getRandom().nextInt(500);
            effects();
            CreatureSounds.play(mob, sp.signal());
        }

        private void effects() {
            if (!(mob.level() instanceof net.minecraft.server.level.ServerLevel level)) return;
            if (burrower()) {
                var ground = level.getBlockState(mob.blockPosition().below());
                level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, ground),
                    mob.getX(), mob.getY() + 0.2, mob.getZ(), 24, sp.width() * 0.4, 0.15, sp.width() * 0.4, 0.05);
            } else {
                level.sendParticles(net.minecraft.core.particles.ParticleTypes.SPORE_BLOSSOM_AIR, mob.getX(), mob.getY() + sp.height() * 0.8,
                    mob.getZ(), 14, 0.35, 0.25, 0.35, 0.01);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return time > 0 && !recentlyHurt();
        }

        @Override
        public void tick() {
            time--;
            mob.getNavigation().stop();
            mob.setDeltaMovement(mob.getDeltaMovement().multiply(0, 1, 0));
            if (mob.tickCount % 10 == 0 && threat() != null) time = Math.max(time, 40);
        }

        @Override
        public void stop() {
            w.setRestState(0);
            surfaced = 0;
            effects();
            if (burrower()) CreatureSounds.play(mob, sp.ambient());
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
            return schoolLeader(mob, sp);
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
            double spread = Math.max(1, sp.width() * 1.6);        // herds of big animals keep more room
            Vec3 fwd = Vec3.directionFromRotation(0, leader.getYRot());
            Vec3 right = new Vec3(-fwd.z, 0, fwd.x);
            Vec3 t = leader.position().add(fwd.scale(-back * spread)).add(right.scale(side * spread))
                .add(0, sp.medium() == Species.Medium.LAND ? 0 : up, 0);
            if (!w.bandAllows(t)) {
                // Stage 7J: a slot outside the band (a flock leader at an island's edge puts the slots beside it over
                // the void) is never flown to: the other side, else close behind the leader, else wait where it is
                Vec3 mirror = leader.position().add(fwd.scale(-back * spread)).add(right.scale(-side * spread)).add(0, up, 0);
                Vec3 behind = leader.position().add(fwd.scale(-1.2 * spread));
                t = w.bandAllows(mirror) ? mirror : w.bandAllows(behind) ? behind : null;
                if (t == null) {
                    w.stopSteering();
                    return;
                }
            }
            double d = mob.position().distanceTo(t);
            if (sp.medium() != Species.Medium.LAND || d > 1.0) w.steer(t, d > 3 ? 1.6 : 1.0);
            // a herd grazes together: followers in their place drop their heads when the leader does
            if (sp.feed() != null && leader instanceof Wildlife lw) w.setDisplay(d < 1.8 && lw.display() > 50 ? 100 : 0);
        }

        @Override
        public void stop() {
            leader = null;
            if (sp.feed() != null) w.setDisplay(0);
        }
    }

    /** Swims, walks or flies to random reachable spots in its band, pausing in between. */
    static final class WanderGoal extends Base {
        private int pause, time;

        WanderGoal(Wildlife w) {
            super(w);
        }

        @Override
        public boolean canUse() {
            if (--pause > 0) return false;
            pause = pauseTicks();
            if (!w.inMedium() || w.restState() != 0) return false;
            int h, v;
            switch (sp.medium()) {
                case LAND -> {
                    h = sp.width() > 1 ? 10 : 6;
                    v = 3;
                }
                case AIR -> {
                    h = sp.width() > 1 ? 12 : 8;
                    v = sp.has(Trait.DRIFTER) ? 3 : 4;
                }
                default -> {
                    h = sp.width() > 2 ? 24 : sp.has(Trait.BOTTOM_DWELLER) ? 6 : 8;
                    v = sp.width() > 2 ? 4 : sp.has(Trait.BOTTOM_DWELLER) ? 2 : 4;
                }
            }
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
            if (sp.medium() == Species.Medium.LAND) return 60 + r.nextInt(120);
            return 15 + r.nextInt(50);
        }

        @Override
        public boolean canContinueToUse() {
            return --time > 0 && !w.arrived();
        }
    }
}
