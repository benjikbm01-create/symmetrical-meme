package com.starboundfrontier.test;

import com.starboundfrontier.StarboundFrontier;
import com.starboundfrontier.block.ShipyardConsoleBlockEntity;
import com.starboundfrontier.client.NavigationScreen;
import com.starboundfrontier.client.ShipyardScreen;
import com.starboundfrontier.network.SBNetwork;
import com.starboundfrontier.registry.SBBlocks;
import com.starboundfrontier.registry.SBItems;
import earth.terrarium.adastra.common.entities.vehicles.Rocket;
import earth.terrarium.adastra.common.registry.ModBlocks;
import earth.terrarium.adastra.common.registry.ModItems;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * Drives the real client (dev only, {@code -Dstarbound.clientshot=true}): joins the self-test world, stages a scene and
 * captures screenshots of the world, the navigation computer and the shipyard console into {@code screenshots/}.
 */
public final class ClientShots implements ClientModInitializer {

    private static final BlockPos SITE = new BlockPos(24, 200, 8);
    private final Deque<Step> steps = new ArrayDeque<>();
    private int wait;

    private record Step(BooleanSupplier ready, Runnable action, int delay) {}

    @Override
    public void onInitializeClient() {
        if (!Boolean.getBoolean("starbound.clientshot")) return;
        plan();
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void then(int delay, BooleanSupplier ready, Runnable action) {
        steps.add(new Step(ready, action, delay));
    }

    private void tick(Minecraft mc) {
        // Worlds with Ad Astra's datapack dimensions trigger Minecraft's standard "experimental settings" prompt.
        if (mc.screen != null && mc.level == null) {
            String skip = net.minecraft.network.chat.Component.translatable("selectWorld.backupJoinSkipButton").getString();
            for (var child : mc.screen.children()) {
                if (child instanceof net.minecraft.client.gui.components.Button button && button.getMessage().getString().equals(skip)) {
                    button.onPress();
                    return;
                }
            }
        }
        // Headless windows lose focus; never let the pause menu pause the integrated server.
        mc.options.pauseOnLostFocus = false;
        if (mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen) mc.setScreen(null);
        if (steps.isEmpty()) return;
        Step step = steps.peek();
        if (!step.ready().getAsBoolean()) return;
        if (wait++ < step.delay()) return;
        wait = 0;
        steps.poll();
        try {
            step.action().run();
        } catch (Throwable t) {
            StarboundFrontier.LOG.error("[clientshot] step failed", t);
        }
    }

    private static void onServer(java.util.function.Consumer<ServerPlayer> action) {
        Minecraft mc = Minecraft.getInstance();
        var server = mc.getSingleplayerServer();
        server.execute(() -> action.accept(server.getPlayerList().getPlayers().getFirst()));
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(),
            msg -> StarboundFrontier.LOG.info("[clientshot] {} -> {}", name, msg.getString()));
    }

    private static Rocket rocket() {
        Minecraft mc = Minecraft.getInstance();
        List<Rocket> rockets = mc.level.getEntitiesOfClass(Rocket.class, new AABB(SITE).inflate(6));
        return rockets.isEmpty() ? null : rockets.getFirst();
    }

    private void plan() {
        BooleanSupplier inWorld = () -> Minecraft.getInstance().player != null && Minecraft.getInstance().level != null
            && Minecraft.getInstance().getSingleplayerServer() != null;

        // Stage a small launch site: 3x3 launch pad with the fitted rocket, a depot and a shipyard console.
        then(40, inWorld, () -> onServer(player -> {
            ServerLevel level = player.serverLevel();
            level.setDayTime(6000);
            player.setGameMode(GameType.SURVIVAL);
            for (int dx = -6; dx <= 6; dx++) {
                for (int dz = -6; dz <= 6; dz++) {
                    level.setBlockAndUpdate(SITE.offset(dx, -1, dz), Blocks.POLISHED_ANDESITE.defaultBlockState());
                }
            }
            BlockState pad = ModBlocks.LAUNCH_PAD.get().defaultBlockState();
            level.setBlockAndUpdate(SITE, pad);
            pad.getBlock().setPlacedBy(level, SITE, pad, player, ItemStack.EMPTY);
            level.setBlockAndUpdate(SITE.south(6), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(SITE.south(6).above(), Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(SITE.east(3).south(1), SBBlocks.FUEL_DEPOT.defaultBlockState());
            level.setBlockAndUpdate(SITE.east(3).north(1), SBBlocks.FUEL_DEPOT.defaultBlockState());
            level.setBlockAndUpdate(SITE.west(3), SBBlocks.SHIPYARD_CONSOLE.defaultBlockState()
                .setValue(com.starboundfrontier.block.ShipyardConsoleBlock.FACING, Direction.SOUTH));
            level.setBlockAndUpdate(SITE.west(3).north(), ModBlocks.FUEL_REFINERY.get().defaultBlockState());
            ((ShipyardConsoleBlockEntity) level.getBlockEntity(SITE.west(3))).getEnergy(null).insert(72_000, false);
            player.teleportTo(level, SITE.getX() + 5.5, SITE.getY(), SITE.getZ() + 5.5, 135, 12);
            player.getInventory().clearContent();
            for (var item : List.of(SBItems.VACUUM_ENGINE, SBItems.HEAVY_LIFT_ENGINE, SBItems.AUXILIARY_FUEL_TANK,
                SBItems.ORBITAL_CRYOTANK, SBItems.LATTICE_TRUSS_FRAME, SBItems.EMERGENCY_BEACON, SBItems.FUEL_DEPOT,
                SBItems.SHIPYARD_CONSOLE, ModItems.TIER_3_ROCKET.get())) {
                player.getInventory().add(new ItemStack(item));
            }
        }));
        // Let the (software-rendered) client and the integrated server catch up, then capture viewpoints.
        then(160, inWorld, () -> {});
        then(10, inWorld, () -> onServer(player -> {
            player.serverLevel().setDayTime(6000);
            player.teleportTo(player.serverLevel(), SITE.getX() - 4.5, SITE.getY(), SITE.getZ() + 4.5, 225, 20);
        }));
        then(60, inWorld, () -> Minecraft.getInstance().options.hideGui = true);
        then(5, inWorld, () -> shot("02_console_and_depot"));
        then(5, inWorld, () -> onServer(player -> player.teleportTo(player.serverLevel(), SITE.getX() + 5.5, SITE.getY(), SITE.getZ() + 5.5, 135, 12)));
        then(80, inWorld, () -> {});
        then(5, inWorld, () -> shot("01_launch_site"));
        then(5, inWorld, () -> Minecraft.getInstance().options.hideGui = false);
        // Navigation computer through the real request packet (the computer is only usable within 8 blocks).
        then(5, inWorld, () -> onServer(player -> player.teleportTo(player.serverLevel(), SITE.getX() + 2.5, SITE.getY(), SITE.getZ() + 3.5, 160, 10)));
        then(20, inWorld, () -> {});
        then(10, () -> inWorld.getAsBoolean() && rocket() != null,
            () -> ClientPlayNetworking.send(new SBNetwork.RequestNavigation(rocket().getId())));
        then(40, () -> Minecraft.getInstance().screen instanceof NavigationScreen, () -> shot("03_navigation_computer"));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(null));
        // Shipyard console menu opened the way a right-click does.
        then(10, inWorld, () -> onServer(player -> {
            ShipyardConsoleBlockEntity console = (ShipyardConsoleBlockEntity) player.serverLevel().getBlockEntity(SITE.west(3));
            Rocket rocket = console.findRocket();
            if (rocket == null) return;
            console.prepareOpen(new ShipyardConsoleBlockEntity.Serviced(new com.starboundfrontier.spacecraft.RocketTarget(rocket), rocket));
            player.openMenu(console);
            console.prepareOpen(null);
        }));
        then(40, () -> Minecraft.getInstance().screen instanceof ShipyardScreen, () -> shot("04_shipyard_console"));
        then(5, inWorld, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.player.closeContainer();
            mc.setScreen(new InventoryScreen(mc.player));
        });
        then(30, inWorld, () -> shot("05_inventory_items"));
        then(20, inWorld, () -> Minecraft.getInstance().stop());
    }
}
