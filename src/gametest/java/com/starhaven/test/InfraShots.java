package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.block.MachineBlock;
import com.starhaven.infra.InfraBlocks;
import com.starhaven.infra.InfraData;
import com.starhaven.infra.InfraPanels;
import com.starhaven.world.Planets;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Stage 6I real-client screenshots ({@code infra-shots} marker in build/infrashots; dev only,
 * {@code -Dstarhaven.clientshot=true}; {@code ./gradlew runInfraShots} under Xvfb on a copy of the world left by
 * runInfraCheck in build/infrashots/saves/infra). Scenes found from the real world's records: the station's fusion
 * facility, the hub with the Odyssey moored alongside (from outside and from the deck), and the three screens (Fusion
 * Reactor, Hub Console, the finished Gravitational Observatory on Mercury, and a new Project Console's project list).
 * Saves {@code screenshots/infra_<scene>.png}.
 */
public final class InfraShots implements ClientModInitializer {

    private record Step(BooleanSupplier ready, Runnable action, int delay) {}

    private final Deque<Step> steps = new ArrayDeque<>();
    private int wait, stuck, total;
    private static volatile Vec3 target;
    private static volatile ResourceKey<Level> targetDim;

    public static boolean active() {
        return Boolean.getBoolean("starhaven.clientshot") && Files.exists(Path.of("infra-shots"));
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
        if (++total > 20 * 60 * 20) {
            Starhaven.LOG.error("[infrashot] giving up after 20 minutes");
            mc.stop();
        }
        if (steps.isEmpty()) return;
        Step step = steps.peek();
        if (!step.ready().getAsBoolean()) {
            if (++stuck > 3000) {
                Starhaven.LOG.error("[infrashot] step never became ready; skipped");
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
            Starhaven.LOG.error("[infrashot] step failed", t);
        }
    }

    private static void onServer(Consumer<ServerPlayer> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, "infra_" + name + ".png", mc.getMainRenderTarget(),
            msg -> Starhaven.LOG.info("[infrashot] {} -> {}", name, msg.getString()));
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
        if (mc.player == null || mc.level == null) return false;
        int cx = mc.player.blockPosition().getX() >> 4, cz = mc.player.blockPosition().getZ() >> 4;
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) {
            if (!mc.level.getChunkSource().hasChunk(cx + dx, cz + dz)) return false;
        }
        return true;
    }

    private record Cam(Vec3 pos, float yaw, float pitch) {}

    /** A camera at {@code eye} looking at {@code at}. */
    private static Cam look(Vec3 eye, Vec3 at) {
        Vec3 d = at.subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
        return new Cam(eye, yaw, pitch);
    }

    private static InfraData.Hub hub(ServerPlayer p) {
        return InfraData.get(p.server).hubs().iterator().next();
    }

    /**
     * One scene: the server finds the camera from the world's records, teleports the spectator there and optionally
     * opens a panel; the client waits for the chunks, turns the camera, and saves the shot.
     */
    private void scene(String name, ResourceKey<Level> dim, Function<ServerPlayer, Cam> where, Consumer<ServerPlayer> after, boolean screen) {
        if (Files.exists(Path.of("screenshots", "infra_" + name + ".png"))) return;
        Cam[] cam = new Cam[1];
        then(5, InfraShots::inWorld, () -> {
            target = null;
            targetDim = dim;
            Minecraft.getInstance().setScreen(null);
        });
        then(5, InfraShots::inWorld, () -> onServer(p -> {
            ServerLevel l = p.server.getLevel(dim);
            p.server.overworld().setDayTime(6000);
            Cam c;
            try {
                c = where.apply(p);
            } catch (Throwable t) {
                Starhaven.LOG.error("[infrashot] {}: no spot", name, t);
                c = new Cam(new Vec3(0.5, 120, 0.5), 0, 0);
            }
            cam[0] = c;
            target = c.pos();
            p.teleportTo(l, c.pos().x, c.pos().y, c.pos().z, c.yaw(), c.pitch());
            Starhaven.LOG.info("[infrashot] {} at {} yaw {} pitch {}", name, c.pos(), c.yaw(), c.pitch());
        }));
        then(160, () -> arrived() && chunksAround(), () -> {
            var pl = Minecraft.getInstance().player;
            pl.setYRot(cam[0].yaw());
            pl.setXRot(cam[0].pitch());
            if (after != null) onServer(after);
        });
        then(screen ? 50 : 30, InfraShots::inWorld, () -> shot(name));
    }

    private void plan() {
        then(80, InfraShots::inWorld, () -> onServer(p -> {
            p.setGameMode(GameType.SPECTATOR);
            p.getInventory().clearContent();
        }));
        then(20, InfraShots::inWorld, () -> Minecraft.getInstance().options.hideGui = true);
        var EO = Planets.EARTH_ORBIT_KEY;
        // the fusion facility on the station deck: reactor (ice on three faces), battery banks, the hub console
        scene("fusion_facility", EO, p -> {
            BlockPos r = hub(p).pos.east(2);
            return look(Vec3.atCenterOf(r).add(3.5, 2.6, 6.5), Vec3.atCenterOf(r).add(-1.0, -0.2, 0));
        }, InfraShots::drainBanks, true);
        // the hub from outside: the station deck and the Odyssey moored alongside, 40 blocks out
        scene("hub_moored_wide", EO, p -> {
            InfraData.Hub h = hub(p);
            Vec3 ship = h.mooring();
            Vec3 mid = Vec3.atCenterOf(h.pos).add(ship).scale(0.5);
            return look(mid.add(-95, 40, -10), mid.add(0, 4, 0));
        }, null, false);
        scene("hub_moored_deck", EO, p -> {
            InfraData.Hub h = hub(p);
            return look(Vec3.atCenterOf(h.pos).add(-6, 3.5, -6), h.mooring().add(-20, 8, 0));
        }, null, false);
        // the screens (opened on the server for the spectator standing at the block, as a right-click would)
        scene("fusion_panel", EO, p -> {
            BlockPos r = hub(p).pos.east(2);
            return look(Vec3.atCenterOf(r).add(0, 1, 3), Vec3.atCenterOf(r));
        }, p -> {
            drainBanks(p);
            InfraPanels.open(p, hub(p).pos.east(2), InfraPanels.FUSION);
        }, true);
        scene("hub_panel", EO, p -> look(Vec3.atCenterOf(hub(p).pos).add(0, 1, 3), Vec3.atCenterOf(hub(p).pos)),
            p -> InfraPanels.open(p, hub(p).pos, InfraPanels.HUB), true);
        // a new Project Console on the station deck: the list of projects (none belongs in Earth orbit)
        scene("project_list", EO, p -> look(Vec3.atCenterOf(hub(p).pos.west(4)).add(0, 1, 3), Vec3.atCenterOf(hub(p).pos.west(4))), p -> {
            ServerLevel l = p.server.getLevel(EO);
            BlockPos at = hub(p).pos.west(4);
            l.setBlockAndUpdate(at, InfraBlocks.PROJECT_CONSOLE.defaultBlockState().setValue(MachineBlock.FACING, Direction.SOUTH));
            InfraPanels.open(p, at, InfraPanels.PROJECT);
        }, true);
        // the finished Gravitational Observatory on Mercury
        scene("project_observatory", Planets.MERCURY_KEY, p -> {
            BlockPos c = projectConsole(p);
            return look(Vec3.atCenterOf(c).add(0, 1, -3), Vec3.atCenterOf(c));
        }, p -> InfraPanels.open(p, projectConsole(p), InfraPanels.PROJECT), true);
        scene("project_console_mercury", Planets.MERCURY_KEY, p -> {
            BlockPos c = projectConsole(p);
            return look(Vec3.atCenterOf(c).add(1.6, 1.4, -2.6), Vec3.atCenterOf(c));
        }, null, false);
        then(10, InfraShots::inWorld, () -> Minecraft.getInstance().stop());
    }

    /**
     * Empties the station's two battery banks beside the reactor: the reactor then has a load to follow and runs (lit) for
     * the photo. The energy is not moved anywhere: a staged scene, the conservation is tested by runInfraCheck.
     */
    private static void drainBanks(ServerPlayer p) {
        ServerLevel l = p.server.getLevel(Planets.EARTH_ORBIT_KEY);
        BlockPos h = hub(p).pos;
        for (BlockPos b : new BlockPos[]{h.west(), h.east()}) {
            if (l.getBlockEntity(b) instanceof com.starhaven.machine.BatteryBlockEntity bank) bank.setStored(0);
        }
    }

    /** The project console runInfraCheck placed on Mercury (x 40, z 40, on the surface). */
    private static BlockPos projectConsole(ServerPlayer p) {
        ServerLevel l = p.server.getLevel(Planets.MERCURY_KEY);
        l.getChunk(2, 2);
        for (int y = l.getMaxBuildHeight() - 1; y > l.getMinBuildHeight(); y--) {
            BlockPos b = new BlockPos(40, y, 40);
            if (l.getBlockState(b).is(InfraBlocks.PROJECT_CONSOLE)) return b;
        }
        return new BlockPos(40, 100, 40);
    }
}
