package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.deepspace.DeepSpaceBlocks;
import com.starhaven.deepspace.DeepSpacePlaces;
import com.starhaven.deepspace.DeepSpaceSites;
import com.starhaven.deepspace.Emitter;
import com.starhaven.deepspace.SitePlan;
import com.starhaven.deepspace.TidalZone;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Stage 6H real-client screenshots of the deep-space places ({@code deepspace-shots} marker in the client run directory;
 * dev only, {@code -Dstarhaven.clientshot=true}; run {@code ./gradlew runDeepspaceClientshots} under Xvfb on a copy of the
 * world left by runDeepSpaceCheck in build/deepspaceclient/saves/deepspace). The camera is a spectator placed from the
 * sites' own plans (the real generated world), each scene waits for its chunks and saves
 * {@code screenshots/deepspace_<scene>.png}. Interior scenes give the camera Night Vision, as the Helmet Lamp gives a
 * player in the dark; exterior and sky scenes do not. Anomaly and hazard scenes wait for the block's active phase.
 * Resumable: a scene whose screenshot exists is skipped.
 */
public final class DeepSpaceShots implements ClientModInitializer {

    private record Step(BooleanSupplier ready, Runnable action, int delay) {}

    private final Deque<Step> steps = new ArrayDeque<>();
    private int wait, stuck, total;
    private static volatile Vec3 target;
    private static volatile ResourceKey<Level> targetDim;

    public static boolean active() {
        return Boolean.getBoolean("starhaven.clientshot") && Files.exists(Path.of("deepspace-shots"));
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
        if (++total > 20 * 60 * 30) {
            Starhaven.LOG.error("[dsshot] giving up after 30 minutes");
            mc.stop();
        }
        if (steps.isEmpty()) return;
        Step step = steps.peek();
        if (!step.ready().getAsBoolean()) {
            if (++stuck > 1500) {
                Starhaven.LOG.error("[dsshot] step never became ready; skipped");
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
            Starhaven.LOG.error("[dsshot] step failed", t);
        }
    }

    private static void onServer(Consumer<ServerPlayer> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, "deepspace_" + name + ".png", mc.getMainRenderTarget(),
            msg -> Starhaven.LOG.info("[dsshot] {} -> {}", name, msg.getString()));
    }

    private static boolean inWorld() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.level != null && mc.getSingleplayerServer() != null;
    }

    private static boolean arrived() {
        var pl = Minecraft.getInstance().player;
        Vec3 t = target;
        return pl != null && t != null && Math.abs(pl.getX() - t.x) < 4 && Math.abs(pl.getZ() - t.z) < 4
            && (targetDim == null || pl.level().dimension().equals(targetDim));
    }

    private static boolean chunksAround() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null) return false;
        int cx = mc.player.blockPosition().getX() >> 4, cz = mc.player.blockPosition().getZ() >> 4;
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
            if (!mc.level.getChunkSource().hasChunk(cx + dx, cz + dz)) return false;
        }
        return true;
    }

    private record Cam(Vec3 pos, float yaw, float pitch) {}

    private interface Locator {
        Cam find(ServerLevel l);
    }

    private static Cam look(Vec3 eye, Vec3 at) {
        Vec3 d = at.subtract(eye);
        return new Cam(eye, (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z))));
    }

    /** A camera in a site's local frame (x across, y up, z bow to stern), looking at a local point. */
    private static Locator site(String id, double ex, double ey, double ez, double tx, double ty, double tz) {
        return l -> {
            SitePlan p = DeepSpaceSites.plan(DeepSpaceSites.byId(id), l.getSeed());
            return look(local(p, ex, ey, ez), local(p, tx, ty, tz));
        };
    }

    private static Vec3 local(SitePlan p, double x, double y, double z) {
        BlockPos a = p.world((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z));
        BlockPos o = p.world(0, 0, 0);
        BlockPos dx = p.world(1, 0, 0).subtract(o), dz = p.world(0, 0, 1).subtract(o);
        double fx = x - Math.floor(x), fz = z - Math.floor(z);
        return Vec3.atBottomCenterOf(a).add(dx.getX() * (fx - 0.5) + dz.getX() * (fz - 0.5), y - Math.floor(y),
            dx.getZ() * (fx - 0.5) + dz.getZ() * (fz - 0.5));
    }

    /** One scene; {@code dark}: Night Vision (the Helmet Lamp's view); {@code until}: wait for that block to be active. */
    private void scene(String name, ResourceKey<Level> dim, Locator where, boolean dark, java.util.function.Supplier<BlockPos[]> until) {
        scene(name, dim, where, dark, until, null);
    }

    private void scene(String name, ResourceKey<Level> dim, Locator where, boolean dark, java.util.function.Supplier<BlockPos[]> until,
                       Consumer<ServerLevel> setup) {
        if (Files.exists(Path.of("screenshots", "deepspace_" + name + ".png"))) return;
        Cam[] cam = new Cam[1];
        then(5, DeepSpaceShots::inWorld, () -> {
            target = null;
            targetDim = dim;
        });
        then(5, DeepSpaceShots::inWorld, () -> onServer(p -> {
            ServerLevel l = p.server.getLevel(dim);
            Cam c;
            try {
                c = where.find(l);
            } catch (Throwable t) {
                Starhaven.LOG.error("[dsshot] {}: no spot", name, t);
                c = new Cam(new Vec3(0.5, 110, 0.5), 0, 0);
            }
            cam[0] = c;
            target = c.pos();
            p.teleportTo(l, c.pos().x, c.pos().y, c.pos().z, c.yaw(), c.pitch());
            if (setup != null) setup.accept(l);
            if (dark) p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 20 * 60, 0, true, false, false));
            else p.removeEffect(MobEffects.NIGHT_VISION);
            Starhaven.LOG.info("[dsshot] {} at {} yaw {} pitch {}", name, c.pos(), c.yaw(), c.pitch());
        }));
        then(200, () -> arrived() && chunksAround(), () -> {
            var pl = Minecraft.getInstance().player;
            pl.setYRot(cam[0].yaw());
            pl.setXRot(cam[0].pitch());
        });
        if (until != null) {
            then(0, () -> {
                var lv = Minecraft.getInstance().level;
                if (lv == null) return false;
                for (BlockPos b : until.get()) {
                    var st = lv.getBlockState(b);
                    if (st.hasProperty(Emitter.ACTIVE) && st.getValue(Emitter.ACTIVE)) return true;
                }
                return false;
            }, () -> {});
            then(8, DeepSpaceShots::inWorld, () -> shot(name));
        } else {
            then(30, DeepSpaceShots::inWorld, () -> shot(name));
        }
    }

    /** Positions of a block in a site's plan (computed on the client from the integrated server's seed). */
    private static BlockPos[] blocks(String site, net.minecraft.world.level.block.Block block) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        long seed = server.getWorldData().worldGenOptions().seed();
        return DeepSpaceSites.plan(DeepSpaceSites.byId(site), seed).positions(block).toArray(new BlockPos[0]);
    }

    // ------------------------------------------------------------------ the plan

    private void plan() {
        then(80, DeepSpaceShots::inWorld, () -> onServer(p -> {
            p.setGameMode(GameType.SPECTATOR);
            p.getInventory().clearContent();
        }));
        then(20, DeepSpaceShots::inWorld, () -> Minecraft.getInstance().options.hideGui = true);
        var D = DeepSpacePlaces.DERELICT_FIELD_KEY;
        var S = DeepSpacePlaces.ABANDONED_STATION_KEY;
        var A = DeepSpacePlaces.ELYSIAN_DERELICT_KEY;
        var N = DeepSpacePlaces.EMBER_NEBULA_KEY;
        var B = DeepSpacePlaces.EREBUS_KEY;
        // ---- the outer belt: Brightwater, Lantern, the eddy
        scene("brightwater_exterior", D, site("brightwater", 34, 22, -8, 0, 5, 30), false, null);
        scene("brightwater_torn_hold", D, site("brightwater", 26, 9, 46, 6, 5, 38), false, null);
        scene("brightwater_bridge", D, site("brightwater", 0, 2.6, 8, 0, 2.2, 0), true, null);
        scene("brightwater_cargo_hold", D, site("brightwater", 6, 7.4, 20, -4, 3, 32), true, null);
        scene("brightwater_engineering", D, site("brightwater", 3, 3, 49.5, 0, 3.5, 55), true, null);
        scene("lantern_exterior", D, site("lantern", 15, 8, -6, 0, 2, 20), false, null);
        scene("lantern_sensor_dome", D, site("lantern", 2.5, 2.6, 15, 0, 4.5, 10), true, null);
        scene("lantern_labs", D, site("lantern", 0, 2.6, 17, 0, 2, 24.5), true, null);
        scene("gravity_eddy", D, site("gravity_eddy", 9, 3, 8, 0, 0, 0), false, null);
        scene("belt_sky", D, l -> new Cam(new Vec3(0.5, 112, 0.5), 180, 40), false, null);
        // ---- Threshold Station
        scene("station_exterior", S, site("threshold", 40, 24, 40, 0, 4, -4), false, null);
        scene("station_hub", S, site("threshold", 4, 4, 4, -5, 2, -5), true, null);
        scene("station_observatory", S, site("threshold", 3, 3, -19, 0, 6, -28), true, null);
        scene("station_reactor_leak", S, site("threshold", 17, 2.6, 0, 24, 3.5, 0), true, null);
        scene("station_power_arcs", S, site("threshold", -19, 3, 2.5, -27, 1.5, -5), true, () -> blocks("threshold", DeepSpaceBlocks.ARC_CONDUIT));
        scene("station_hull_breach", S, site("threshold", 0, 3, 19, 0, 3.5, 30), true, null);
        scene("station_signal_mast", S, site("threshold", 9, 21, 9, 0, 18, 0), false, () -> blocks("threshold", DeepSpaceBlocks.SIGNAL_SOURCE));
        // ---- the ark Amaranth
        scene("ark_exterior", A, site("amaranth", 38, 26, 22, 0, 4, 48), false, null);
        scene("ark_living_garden", A, site("amaranth", 6, 5, 64, 7, 2.5, 71), false, null);
        scene("ark_dead_garden", A, site("amaranth", 6, 5, 20, 7, 1, 28), false, null);
        scene("ark_sleeper_bay", A, site("amaranth", 0, 2.6, 16.5, 0, 2, 9), true, null);
        scene("ark_seed_vault", A, site("amaranth", 0, 3, 79.5, 0, 1.5, 85), true, null);
        scene("ark_strange_object", A, site("strange_object", 4, 1, 4, 0, 0, 0), false, () -> blocks("strange_object", DeepSpaceBlocks.STRANGE_OBJECT));
        // ---- the Ember Nebula
        scene("nebula_rig", N, site("cinder_rig", 24, 12, 20, 0, 0, 0), false, null);
        scene("nebula_collector", N, site("cinder_rig", 7, 3, 6, 5, 1.5, 2), false, null);
        // the harness brings what a player would: a charged battery bank beside the old collector and empty canisters
        scene("nebula_collector_working", N, site("cinder_rig", 6.5, 2.4, 4.5, 5, 1.2, 2), false, null, l -> {
            SitePlan rig = DeepSpaceSites.plan(DeepSpaceSites.byId("cinder_rig"), l.getSeed());
            BlockPos c = rig.world(5, 1, 2), bank = rig.world(6, 1, 2);
            l.setBlockAndUpdate(bank, com.starhaven.registry.ModBlocks.BATTERY_BANK.defaultBlockState());
            if (l.getBlockEntity(bank) instanceof com.starhaven.machine.BatteryBlockEntity b) b.setStored(100_000);
            if (l.getBlockEntity(c) instanceof com.starhaven.deepspace.NebulaCollector col) {
                col.setItem(0, new net.minecraft.world.item.ItemStack(com.starhaven.registry.ModItems.SAMPLE_CANISTER, 4));
                Starhaven.LOG.info("[dsshot] collector loaded, status {}", col.status());
            }
        });
        scene("nebula_sky", N, l -> new Cam(new Vec3(0.5, 110, 0.5), 30, -12), false, null);
        scene("nebula_sky_b", N, l -> new Cam(new Vec3(0.5, 110, 0.5), 200, -25), false, null);
        scene("nebula_plasma_lattice", N, site("plasma_lattice", 10, 3, 8, 0, 0, 0), false, () -> blocks("plasma_lattice", DeepSpaceBlocks.PLASMA_LATTICE));
        // ---- Erebus
        scene("erebus_from_platform", B, site("erebus_watch", 0, 1.6, -9, 0, 6, -60), false, null);
        scene("erebus_observation_dome", B, site("erebus_watch", 0, 2.4, 3, 0, 4, -20), true, null);
        scene("erebus_watch_exterior", B, site("erebus_watch", 14, 12, 42, 0, 6, -20), false, null);
        scene("erebus_horizon_array", B, site("erebus_watch", 3, 1.5, -10, 0, 0.5, -13), false, null);
        scene("erebus_tidal_buoys", B, l -> look(new Vec3(TidalZone.ZONE_X - 30.5, 104, 6.5), new Vec3(TidalZone.ZONE_X + 200, 118, 0)), false, null);
        then(10, DeepSpaceShots::inWorld, () -> Minecraft.getInstance().stop());
    }
}
