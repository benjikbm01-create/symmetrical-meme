package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.odyssey.OdysseyInterior;
import com.starhaven.world.Planets;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Stage 6 (workstream O-art) client screenshots of the Odyssey ({@code odyssey-shots} marker in the client run
 * directory, {@code -Dstarhaven.clientshot=true}): builds the interior with {@link OdysseyInterior#buildAt} in a cell
 * of {@code starhaven:vessel_interiors} of whatever world the client opens, then visits every room of both decks, the
 * corridors, the hangar and engineering, opens the deck map, and (when a test renderer is installed for it) shows the
 * exterior model. Screenshots land in {@code build/clientrun/screenshots/odyssey_*.png}.
 */
public final class OdysseyShots implements ClientModInitializer {

    static final int CELL = 7;
    static final BlockPos ORIGIN = new BlockPos(CELL * 128, 64, 0);

    private record Step(BooleanSupplier ready, Runnable action, int delay) {}

    private final Deque<Step> steps = new ArrayDeque<>();
    private int wait, stuck, total;

    static boolean active() {
        return Boolean.getBoolean("starhaven.clientshot") && Files.exists(Path.of("odyssey-shots"));
    }

    @Override
    public void onInitializeClient() {
        if (!active()) return;
        OdysseyExteriorPreview.install();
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
        if (++total > 20 * 60 * 15) {
            Starhaven.LOG.error("[odysseyshot] giving up after 15 minutes");
            mc.stop();
        }
        if (steps.isEmpty()) return;
        Step step = steps.peek();
        if (!step.ready().getAsBoolean()) {
            if (++stuck > 1200) {
                Starhaven.LOG.error("[odysseyshot] step never became ready; skipped");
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
            Starhaven.LOG.error("[odysseyshot] step failed", t);
        }
    }

    private static void onServer(Consumer<ServerPlayer> action) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, "odyssey_" + name + ".png", mc.getMainRenderTarget(),
            msg -> Starhaven.LOG.info("[odysseyshot] {} -> {}", name, msg.getString()));
    }

    /** A view: feet position local to the interior origin, yaw (0 = towards the stern, 180 = towards the bow), pitch. */
    private void view(String name, double x, double y, double z, float yaw, float pitch) {
        then(5, () -> true, () -> onServer(p -> {
            ServerLevel level = p.server.getLevel(Planets.INTERIORS_KEY);
            p.teleportTo(level, ORIGIN.getX() + x, ORIGIN.getY() + y, ORIGIN.getZ() + z, yaw, pitch);
        }));
        then(45, () -> Minecraft.getInstance().level != null && Minecraft.getInstance().screen == null
            && Minecraft.getInstance().level.dimension() == Planets.INTERIORS_KEY, () -> shot(name));
    }

    private void plan() {
        BooleanSupplier inWorld = () -> Minecraft.getInstance().player != null && Minecraft.getInstance().level != null
            && Minecraft.getInstance().getSingleplayerServer() != null;
        then(60, inWorld, () -> onServer(p -> {
            p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying = true;
            p.getAbilities().invulnerable = true;
            p.onUpdateAbilities();
            p.getInventory().clearContent();
            ServerLevel level = p.server.getLevel(Planets.INTERIORS_KEY);
            long t = System.currentTimeMillis();
            OdysseyInterior.buildAt(level, ORIGIN);
            Starhaven.LOG.info("[odysseyshot] interior built at {} in {} ms", ORIGIN, System.currentTimeMillis() - t);
        }));
        then(5, () -> true, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.options.hideGui = true;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.fov().set(80);
        });
        // upper deck: command and living
        view("bridge", 31.5, 9.0, 15.5, 180, 4);
        view("bridge_helm", 24.5, 8.0, 12.5, 160, 8);
        view("navigation", 20.5, 8.0, 27.5, 135, 12);
        view("comms", 42.5, 8.0, 27.5, -135, 12);
        view("forward_hall", 37.5, 8.0, 27.5, 155, 18);
        view("corridor_upper", 31.5, 8.0, 30.5, 0, 6);
        view("lab", 26.5, 8.0, 43.5, 130, 14);
        view("medical", 36.5, 8.0, 43.5, -130, 14);
        view("medical_ward", 53.5, 8.0, 43.5, -150, 10);
        view("observation", 31.5, 8.0, 47.5, 0, 0);
        view("observation_side", 46.5, 8.0, 52.5, -100, -12);
        view("observation_dome", 31.5, 8.0, 50.5, 180, -40);
        view("gallery", 11.5, 8.0, 60.5, 0, 6);
        view("berth", 7.5, 8.0, 62.5, 120, 14);
        view("galley", 22.5, 8.0, 101.5, -140, 12);
        view("galley_kitchen", 40.5, 8.0, 99.5, -150, 12);
        // the hangar from the gallery and the floor, engineering, the reactor
        view("hangar", 31.5, 11.0, 60.5, 0, 28);
        view("hangar_floor", 31.5, 1.0, 88.5, 180, 4);
        view("engineering", 31.5, 8.0, 103.5, 0, 8);
        view("engineering_side", 5.5, 8.0, 104.5, -72, 12);
        view("engineering_floor", 23.5, 1.0, 105.5, -25, -12);
        view("reactor", 21.5, 1.0, 93.5, -60, 6);
        // lower deck: embarkation to the stern
        view("embarkation", 31.5, 1.0, 16.5, 180, 4);
        view("central_hall", 37.5, 1.0, 27.5, 155, 8);
        view("cargo", 21.5, 1.0, 27.5, 130, 10);
        view("workshop", 41.5, 1.0, 27.5, -130, 10);
        view("corridor_lower", 31.5, 1.0, 30.5, 0, 4);
        view("hydroponics", 26.5, 1.0, 44.5, 130, 12);
        view("life_support", 38.5, 1.0, 42.5, -140, 8);
        view("vehicle_bay", 31.5, 1.0, 57.5, 180, 6);
        view("fuel", 11.5, 1.0, 47.5, 0, 6);
        view("hangar_prep", 51.5, 1.0, 47.5, 0, 6);
        // the deck map, opened as a terminal would
        then(5, () -> true, () -> onServer(p -> p.teleportTo(p.server.getLevel(Planets.INTERIORS_KEY),
            ORIGIN.getX() + 31.5, ORIGIN.getY() + 8, ORIGIN.getZ() + 50.5, 180, 0)));
        then(40, () -> true, () -> {
            Minecraft.getInstance().options.hideGui = false;
            Minecraft.getInstance().setScreen(new com.starhaven.client.odyssey.DeckMapScreen());
        });
        then(20, () -> true, () -> shot("deck_map"));
        then(5, () -> true, () -> Minecraft.getInstance().setScreen(null));
        OdysseyExteriorPreview.plan(this::then, OdysseyShots::shot, OdysseyShots::onServer);
        then(40, () -> true, () -> {
            Starhaven.LOG.info("[odysseyshot] done");
            Minecraft.getInstance().stop();
        });
    }

    @FunctionalInterface
    interface Then {
        void then(int delay, BooleanSupplier ready, Runnable action);
    }
}
