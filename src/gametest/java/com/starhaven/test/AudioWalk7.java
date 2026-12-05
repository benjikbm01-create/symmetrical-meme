package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.registry.ModEntities;
import com.starhaven.registry.ModItems;
import com.starhaven.survival.Oxygen;
import com.starhaven.world.Planets;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Stage 7 audio walk ({@code audio7-walk} marker in the client run directory; {@code runClientshots} under Xvfb on a copy
 * of a self-test world in build/clientrun/saves/selftest): proves that no breathing sound starts anywhere and that the
 * oxygen warnings still do. With the audio log on, every Starhaven sound the client tries to start is logged
 * ({@code [audio] sound starhaven:...}, loops marked {@code [loop]}) and every vetoed one too. The walk:
 * <ol>
 *   <li>full suit, two filled tanks, on the Moon far from any habitat (sealed in vacuum);</li>
 *   <li>a scripted walk (forward key held), a sprint and jumps: the movement that used to drive breathing;</li>
 *   <li>a rover: seated, driving forward; then a Skylark: seated, then out again;</li>
 *   <li>a server {@code /playsound starhaven:breath.gasp} and {@code breath.inhale}: must be vetoed on the client;</li>
 *   <li>tanks emptied and the suit drained to 65 then 23 O₂ (harness): oxygen_low and oxygen_critical must play;</li>
 *   <li>a dimension change to Earth and back.</li>
 * </ol>
 * The sandbox has no audio device: the log shows what the client starts, not what is heard.
 */
public final class AudioWalk7 implements ClientModInitializer {

    private record Step(BooleanSupplier ready, Runnable action, int delay) {}

    private final Deque<Step> steps = new ArrayDeque<>();
    private int wait, stuck, total;

    public static boolean active() {
        return Boolean.getBoolean("starhaven.clientshot") && Files.exists(Path.of("audio7-walk"));
    }

    @Override
    public void onInitializeClient() {
        if (!active()) return;
        com.starhaven.client.audio.AudioLog.ON = true;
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
        if (++total > 20 * 60 * 10) {
            Starhaven.LOG.error("[audio7] giving up after 10 minutes");
            mc.stop();
        }
        if (steps.isEmpty()) return;
        Step step = steps.peek();
        if (!step.ready().getAsBoolean()) {
            if (++stuck > 1500) {
                Starhaven.LOG.error("[audio7] step never became ready; skipped");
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
            Starhaven.LOG.error("[audio7] step failed", t);
        }
    }

    private static void onServer(Consumer<ServerPlayer> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static boolean inWorld() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.level != null && mc.getSingleplayerServer() != null;
    }

    private static boolean playing() {
        return inWorld() && Minecraft.getInstance().screen == null;
    }

    private static boolean onMoon() {
        return playing() && Minecraft.getInstance().level.dimension() == Planets.MOON_KEY;
    }

    private static void keys(boolean forward, boolean sprint, boolean jump) {
        var o = Minecraft.getInstance().options;
        o.keyUp.setDown(forward);
        o.keySprint.setDown(sprint);
        o.keyJump.setDown(jump);
    }

    private static void moon(ServerPlayer p, int x, int z) {
        ServerLevel moon = p.server.getLevel(Planets.MOON_KEY);
        moon.getChunk(x >> 4, z >> 4);
        int y = moon.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        p.teleportTo(moon, x + 0.5, y + 1, z + 0.5, 90, 10);
    }

    private static <T extends Entity> T spawn(ServerPlayer p, net.minecraft.world.entity.EntityType<T> type) {
        T e = type.create(p.serverLevel());
        e.moveTo(p.getX() + 3, p.getY(), p.getZ(), p.getYRot(), 0);
        p.serverLevel().addFreshEntity(e);
        return e;
    }

    private static void log(String step) {
        Starhaven.LOG.info("[audio7] {}", step);
    }

    private void plan() {
        then(80, AudioWalk7::inWorld, () -> onServer(p -> {
            log("1 kit out: full suit, two filled tanks, survival, invulnerable; to the Moon far from any habitat");
            p.setGameMode(GameType.SURVIVAL);
            p.getAbilities().invulnerable = true;
            p.onUpdateAbilities();
            p.getInventory().clearContent();
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.SPACESUIT_HELMET));
            p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.SPACESUIT_CHESTPLATE));
            p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.SPACESUIT_LEGGINGS));
            p.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.SPACESUIT_BOOTS));
            for (int i = 0; i < 2; i++) {
                ItemStack tank = new ItemStack(ModItems.OXYGEN_TANK);
                Oxygen.setStored(tank, Oxygen.capacity(tank));
                p.getInventory().add(tank);
            }
            moon(p, 3000, 3000);
        }));
        then(200, AudioWalk7::onMoon, () -> {
            log("2 walk forward in the sealed suit (forward key held 10 s)");
            keys(true, false, false);
        });
        then(200, AudioWalk7::onMoon, () -> {
            log("2b sprint and jump (6 s)");
            keys(true, true, true);
        });
        then(120, AudioWalk7::onMoon, () -> {
            log("2c stand still (5 s)");
            keys(false, false, false);
        });
        then(100, AudioWalk7::onMoon, () -> onServer(p -> {
            var rover = spawn(p, ModEntities.ROVER);
            rover.setEnergy(rover.capacity());
            p.startRiding(rover, true);
            log("3 seated in a rover " + rover.getId() + ", driving forward (10 s)");
        }));
        then(20, AudioWalk7::onMoon, () -> keys(true, false, false));
        then(200, AudioWalk7::onMoon, () -> {
            keys(false, false, false);
            onServer(p -> {
                Entity v = p.getVehicle();
                p.stopRiding();
                if (v != null) v.discard();
                log("3b out of the rover");
            });
        });
        then(60, AudioWalk7::onMoon, () -> onServer(p -> {
            var ship = spawn(p, ModEntities.SKYLARK);
            p.startRiding(ship, true);
            log("4 seated in a Skylark " + ship.getId() + " (10 s)");
        }));
        then(200, AudioWalk7::onMoon, () -> onServer(p -> {
            Entity v = p.getVehicle();
            p.stopRiding();
            if (v != null) v.discard();
            log("4b out of the Skylark");
        }));
        then(60, AudioWalk7::onMoon, () -> onServer(p -> {
            log("5 server plays breath.gasp and breath.inhale to the player (/playsound): the client must veto both");
            // the source stands where the player is (a /playsound from the world spawn is out of earshot on the Moon)
            var src = p.createCommandSourceStack().withPermission(4).withSuppressedOutput();
            // control: oxygen.refill takes the same path and must start
            for (String ev : new String[] {"breath.gasp", "breath.inhale", "breath.exhale_heavy", "oxygen.refill"}) {
                p.server.getCommands().performPrefixedCommand(src, "playsound starhaven:" + ev + " player @s ~ ~ ~ 1 1");
                log("5 sent /playsound starhaven:" + ev + " to the player at " + p.blockPosition().toShortString());
            }
        }));
        then(60, AudioWalk7::onMoon, () -> onServer(p -> {
            for (ItemStack t : Oxygen.tanks(p)) Oxygen.setStored(t, 0);
            Oxygen.consume(p, Math.max(0, Oxygen.suit(p) - 65));
            log("6 harness: tanks emptied, suit at " + Oxygen.suit(p) + " O2: oxygen_low expected within ~6 s");
        }));
        then(240, AudioWalk7::onMoon, () -> onServer(p -> {
            Oxygen.consume(p, Math.max(0, Oxygen.suit(p) - 23));
            log("6b harness: suit at " + Oxygen.suit(p) + " O2: oxygen_critical expected within ~4 s");
        }));
        then(200, AudioWalk7::onMoon, () -> onServer(p -> {
            log("7 to Earth (dimension change), then back to the Moon");
            ServerLevel earth = p.server.overworld();
            var spawn = earth.getSharedSpawnPos();
            p.teleportTo(earth, spawn.getX() + 0.5, earth.getHeight(Heightmap.Types.MOTION_BLOCKING, spawn.getX(), spawn.getZ()) + 1,
                spawn.getZ() + 0.5, 0, 10);
        }));
        then(200, AudioWalk7::playing, () -> onServer(p -> moon(p, 3100, 3000)));
        then(200, AudioWalk7::onMoon, () -> log("8 back on the Moon, standing (10 s)"));
        then(200, AudioWalk7::inWorld, () -> {
            log("done");
            Minecraft.getInstance().stop();
        });
    }
}
