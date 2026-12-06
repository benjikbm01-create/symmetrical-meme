package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.ancient.AncientContent;
import com.starhaven.ancient.entity.AncientGuardian;
import com.starhaven.ancient.entity.BastionEngine;
import com.starhaven.ancient.entity.GyreWarden;
import com.starhaven.ancient.entity.Hollowmaw;
import com.starhaven.ancient.entity.Sentinel;
import com.starhaven.ancient.ruin.RuinPlan;
import com.starhaven.ancient.ruin.RuinPlans;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Stage 7E real-client screenshots of the ruins ({@code ruins-shots} marker in the client run directory; dev only,
 * {@code -Dstarhaven.clientshot=true}; {@code ./gradlew runRuinsShots} under Xvfb on a copy of build/ruinscheck/world in
 * build/ruinsshots/saves/ruins with build/ruinscheck/ruins-positions.txt beside the marker). Every scene goes to a ruin
 * the world check really generated. Public shots ({@code ruin_*.png}) show ruin exteriors only; everything inside, the
 * great sites and the guardians are spoiler shots ({@code spoiler_*.png}, filed under docs/screenshots/spoilers/ruins).
 * Interiors give the spectator camera Night Vision (they are dark: said so in TESTING.md). Guardians are shown posed
 * (an unbound guardian placed by the harness in its arena, holding an attack's wind-up), not in a fight.
 */
public final class RuinsShots implements ClientModInitializer {

    private record Step(BooleanSupplier ready, Runnable action, int delay) {}

    private record Cam(Vec3 pos, float yaw, float pitch) {}

    private record Ruin(String world, String tier, String design, BlockPos origin, Rotation rot, long seed) {
        RuinPlan plan() {
            return RuinPlans.build(design, world, origin, rot, seed);
        }
    }

    private final Deque<Step> steps = new ArrayDeque<>();
    private final List<Ruin> ruins = new ArrayList<>();
    private int wait, stuck, total;
    private static volatile Vec3 target;

    public static boolean active() {
        return Boolean.getBoolean("starhaven.clientshot") && Files.exists(Path.of("ruins-shots"));
    }

    @Override
    public void onInitializeClient() {
        if (!active()) return;
        try {
            for (String line : Files.readAllLines(Path.of("ruins-positions.txt"))) {
                String[] f = line.trim().split(" ");
                if (f.length < 8) continue;
                ruins.add(new Ruin(f[0], f[1], f[2], new BlockPos(Integer.parseInt(f[3]), Integer.parseInt(f[4]), Integer.parseInt(f[5])),
                    Rotation.values()[Integer.parseInt(f[6])], Long.parseLong(f[7])));
            }
        } catch (Exception e) {
            Starhaven.LOG.error("[ruinshot] no ruins-positions.txt beside the marker", e);
        }
        plan();
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private Ruin find(String design, String world) {
        for (Ruin r : ruins) if (r.design().equals(design) && (world == null || r.world().equals(world))) return r;
        return world == null ? null : find(design, null);     // the preferred world had none: any world will do
    }

    private void plan() {
        then(100, RuinsShots::inWorld, () -> onServer(p -> {
            p.setGameMode(GameType.SPECTATOR);
            p.server.getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_DAYLIGHT).set(false, p.server);
        }));
        // ---- public: exteriors of ordinary ruins on several worlds
        exterior("ruin_shrine", find("shrine", "mars"), 11, 5, 35);
        exterior("ruin_tower", find("tower", null), 14, 5, 200);
        exterior("ruin_dome", find("dome", null), 11, 4, 120);
        exterior("ruin_monoliths", find("monoliths", null), 14, 6, 300);
        exterior("ruin_engine", find("engine", null), 12, 5, 60);
        for (String w : List.of("viridia", "glacius", "noctis", "moon", "tempest", "aurora", "vulkar", "europa")) {
            Ruin r = ruins.stream().filter(x -> x.world().equals(w) && x.tier().equals("small")).findFirst().orElse(null);
            exterior("ruin_small_" + w, r, 12, 5, 140);
        }
        exterior("ruin_complex_entrance", find("complex", null), 18, 8, 225);
        exterior("ruin_facility_entrance", find("facility", null), 18, 8, 45);
        exterior("ruin_vault_entrance", find("vault", null), 22, 10, 210);
        exterior("ruin_sunken", find("sunken", null), 15, 6, 150);
        exterior("ruin_orbital_fragment", find("fragment", null), 17, 6, 250);
        // ---- spoilers: inside, the great sites, the guardians
        interior("spoiler_complex_hall", find("complex", null), "hall");
        interior("spoiler_complex_puzzle", find("complex", null), "puzzle");
        interior("spoiler_vault_puzzle", find("vault", null), "puzzle_a");
        interior("spoiler_sunken_hall", find("sunken", null), "puzzle");
        exterior("spoiler_bastion", find("bastion", null), 34, 14, 200);
        exterior("spoiler_temple", find("hollow_temple", null), 40, 16, 250);
        exterior("spoiler_citadel", find("citadel", null), 70, 22, 210);
        guardian("spoiler_bastion_engine", find("bastion", null), AncientContent.BASTION_ENGINE, BastionEngine.SLAM, 9);
        guardian("spoiler_hollowmaw", find("hollow_temple", null), AncientContent.HOLLOWMAW, Hollowmaw.SPIT, 7);
        guardian("spoiler_gyre_warden", find("citadel", null), AncientContent.GYRE_WARDEN, GyreWarden.VOLLEY, 8);
        interior("spoiler_bastion_arena", find("bastion", null), "arena");
        interior("spoiler_temple_nest", find("hollow_temple", null), "arena");
        interior("spoiler_citadel_sphere", find("citadel", null), "arena");
        sentinel("spoiler_sentinel_in_ruin", find("complex", null));   // its background can show a ruin's clues
        then(20, RuinsShots::inWorld, () -> {
            Starhaven.LOG.info("[ruinshot] done");
            Minecraft.getInstance().stop();
        });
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
        mc.options.hideGui = true;
        if (mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen) mc.setScreen(null);
        if (++total > 20 * 60 * 30) {
            Starhaven.LOG.error("[ruinshot] giving up after 30 minutes");
            mc.stop();
        }
        if (steps.isEmpty()) return;
        Step step = steps.peek();
        if (!step.ready().getAsBoolean()) {
            if (++stuck > 3000) {
                Starhaven.LOG.error("[ruinshot] step never became ready; skipped");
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
            Starhaven.LOG.error("[ruinshot] step failed", t);
        }
    }

    private static void onServer(Consumer<ServerPlayer> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
            msg -> Starhaven.LOG.info("[ruinshot] {} -> {}", name, msg.getString()));
    }

    private static boolean inWorld() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.level != null && mc.getSingleplayerServer() != null;
    }

    private static boolean arrived() {
        var pl = Minecraft.getInstance().player;
        Vec3 t = target;
        return pl != null && t != null && Math.abs(pl.getX() - t.x) < 4 && Math.abs(pl.getZ() - t.z) < 4;
    }

    private static boolean chunksAround() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null) return false;
        int cx = mc.player.blockPosition().getX() >> 4, cz = mc.player.blockPosition().getZ() >> 4;
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            if (!mc.level.getChunkSource().hasChunk(cx + dx, cz + dz)) return false;
        }
        return mc.levelRenderer.countRenderedSections() > 20 || mc.levelRenderer.hasRenderedAllSections();
    }

    private static ResourceKey<Level> dim(String id) {
        return ResourceKey.create(Registries.DIMENSION, Starhaven.id(id));
    }

    /** A camera {@code dist} from a point on a bearing, {@code up} higher, looking at the point. */
    private static Cam lookAt(Vec3 at, double dist, double up, double bearing) {
        double a = Math.toRadians(bearing);
        Vec3 eye = new Vec3(at.x + dist * Math.cos(a), at.y + up, at.z + dist * Math.sin(a));
        Vec3 d = at.subtract(eye.add(0, 1.62, 0));
        return new Cam(eye, (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z))));
    }

    private void go(String name, Ruin r, java.util.function.Function<ServerLevel, Cam> where, boolean dark, Consumer<ServerLevel> setup) {
        if (Files.exists(Path.of("screenshots", name + ".png"))) return;     // resumable
        if (r == null) {
            Starhaven.LOG.error("[ruinshot] {}: no such ruin was recorded", name);
            return;
        }
        Cam[] cam = new Cam[1];
        then(5, RuinsShots::inWorld, () -> onServer(p -> {
            ServerLevel l = p.server.getLevel(dim(r.world()));
            p.server.overworld().setDayTime(6000);
            l.setDayTime(6000);
            BoundingBox b = r.plan().box();
            for (int cx = (b.minX() >> 4) - 1; cx <= (b.maxX() >> 4) + 1; cx++)
                for (int cz = (b.minZ() >> 4) - 1; cz <= (b.maxZ() >> 4) + 1; cz++) l.getChunk(cx, cz);
            Cam c = where.apply(l);
            cam[0] = c;
            target = c.pos();
            p.removeAllEffects();
            if (dark) p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 120, 0, false, false));
            p.teleportTo(l, c.pos().x, c.pos().y, c.pos().z, c.yaw(), c.pitch());
            if (setup != null) setup.accept(l);
            Starhaven.LOG.info("[ruinshot] {} ({} {} at {}) camera {} yaw {} pitch {}", name, r.world(), r.design(), r.origin(), c.pos(), c.yaw(), c.pitch());
        }));
        then(200, () -> arrived() && chunksAround(), () -> {
            var pl = Minecraft.getInstance().player;
            pl.setYRot(cam[0].yaw());
            pl.setXRot(cam[0].pitch());
        });
        // under water the view clears only after the eyes have been under for a while (water vision ramps up)
        then(r.design().equals("sunken") ? 640 : 50, RuinsShots::inWorld, () -> shot(name));
    }

    /** A ruin seen from outside: the camera on a bearing, lifted out of the ground if it would stand in rock. */
    private void exterior(String name, Ruin r, double dist, double up, double bearing) {
        go(name, r, l -> {
            BoundingBox b = r.plan().box();
            Vec3 mid = new Vec3(r.origin().getX() + 0.5, r.origin().getY() + Math.min(6, (b.maxY() - r.origin().getY()) * 0.4), r.origin().getZ() + 0.5);
            if (r.tier().equals("great") && r.design().equals("citadel")) mid = Vec3.atCenterOf(r.origin());
            Cam c = lookAt(mid, dist, up, bearing);
            BlockPos at = BlockPos.containing(c.pos());
            int lift = 0;
            while (lift < 40 && (!l.getBlockState(at).isAir() || !l.getBlockState(at.above()).isAir())) {
                at = at.above();
                lift++;
            }
            return lift == 0 ? c : lookAt(mid, dist, up + lift, bearing);
        }, r.design().equals("sunken"), null);
    }

    /** Inside a room of a ruin: from near its door end, looking along it to its controller. */
    private void interior(String name, Ruin r, String room) {
        go(name, r, l -> {
            RuinPlan plan = r.plan();
            RuinPlan.Room rm = plan.rooms().stream().filter(x -> x.id().equals(room)).findFirst().orElse(null);
            if (rm == null) {
                // the hall has no room: the middle of the plan's lowest wide floor near the stair's foot
                return lookAt(Vec3.atCenterOf(plan.world(0, -10, 24)), 7, 1, 270 - r.rot().ordinal() * 90);
            }
            BoundingBox b = rm.box();
            Vec3 c = Vec3.atCenterOf(rm.controller());
            Vec3 centre = new Vec3((b.minX() + b.maxX()) / 2.0 + 0.5, b.minY() + 1.2, (b.minZ() + b.maxZ()) / 2.0 + 0.5);
            Vec3 dir = c.subtract(centre).multiply(1, 0, 1);
            if (dir.lengthSqr() < 1) dir = new Vec3(1, 0, 0);
            dir = dir.normalize();
            Vec3 eye = centre.subtract(dir.scale(Math.max(3, Math.min(9, Math.max(b.getXSpan(), b.getZSpan()) * 0.35))));
            eye = new Vec3(eye.x, b.minY() + 1.4, eye.z);
            Vec3 d = c.add(0, 0.5, 0).subtract(eye.add(0, 1.62, 0));
            return new Cam(eye, (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z))));
        }, true, null);
    }

    /** A great guardian posed in its arena, holding an attack's wind-up. */
    private void guardian(String name, Ruin r, EntityType<? extends AncientGuardian> type, int attack, double dist) {
        BlockPos[] spawn = new BlockPos[1];
        go(name, r, l -> {
            RuinPlan plan = r.plan();
            RuinPlan.Room rm = plan.rooms().stream().filter(x -> x.kind() == RuinPlan.Kind.ARENA).findFirst().orElseThrow();
            var tag = plan.setupAt(rm.controller());
            spawn[0] = BlockPos.of(tag.getLong("spawn"));
            Vec3 at = Vec3.atBottomCenterOf(spawn[0]).add(0, type == AncientContent.GYRE_WARDEN ? 4.5 : 1.8, 0);
            Vec3 core = Vec3.atCenterOf(rm.controller());
            double bearing = Math.toDegrees(Math.atan2(core.z - at.z, core.x - at.x)) + 180 + 25;
            return lookAt(at, dist, 1.5, bearing);
        }, true, l -> {
            for (var e : l.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(spawn[0]).inflate(20), m -> m instanceof AncientGuardian)) e.discard();
            AncientGuardian g = type.create(l);
            double y = spawn[0].getY() + (type == AncientContent.GYRE_WARDEN ? 4 : 0);
            g.moveTo(spawn[0].getX() + 0.5, y, spawn[0].getZ() + 0.5, 200, 0);
            g.setNoAi(true);
            l.addFreshEntity(g);
            g.forceAttack(attack);
        });
    }

    private void sentinel(String name, Ruin r) {
        go(name, r, l -> lookAt(Vec3.atCenterOf(r.origin().above(2)), 4, 0.5, 30), false, l -> {
            Sentinel s = AncientContent.SENTINEL.create(l);
            s.moveTo(r.origin().getX() + 0.5, r.origin().getY() + 1, r.origin().getZ() + 0.5, 200, 0);
            s.setNoAi(true);
            l.addFreshEntity(s);
        });
    }
}
