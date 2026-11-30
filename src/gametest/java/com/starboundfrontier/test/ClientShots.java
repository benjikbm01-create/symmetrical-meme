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
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(null));
        planStage2(inWorld);
        then(20, inWorld, () -> Minecraft.getInstance().stop());
    }

    // ------------------------------------------------------------------ Stage 2: crewed spacecraft

    /** Where the self-test docked the Exploration Shuttle "Odyssey" (see WorldSelfTest.CREW). */
    private static final BlockPos CREW = new BlockPos(56, 200, 8);
    private volatile java.util.UUID shipId;

    private static com.starboundfrontier.ship.SpacecraftRecord odyssey(ServerPlayer player) {
        return com.starboundfrontier.ship.SpacecraftRegistry.get(player.server).all().stream()
            .filter(r -> r.name().equals("Odyssey")).findFirst().orElse(null);
    }

    private void planStage2(BooleanSupplier inWorld) {
        then(5, inWorld, () -> onServer(player -> {
            ServerLevel level = player.serverLevel();
            level.setDayTime(6000);
            var record = odyssey(player);
            if (record == null) { StarboundFrontier.LOG.error("[clientshot] Odyssey missing: run the self-test first"); return; }
            shipId = record.id();
            // A freighter beside the shuttle for a fleet view, placed the way a player does.
            ItemStack freighter = new ItemStack(SBItems.INDUSTRIAL_FREIGHTER);
            freighter.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Mule II"));
            player.setGameMode(GameType.CREATIVE);
            player.teleportTo(level, CREW.getX() - 7.5, CREW.getY(), CREW.getZ() + 6.5, 180, 0);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, freighter);
            BlockPos ground = CREW.offset(-7, -1, 0);
            freighter.useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(ground), Direction.UP, ground, false)));
            player.setGameMode(GameType.SURVIVAL);
            player.getInventory().clearContent();
            player.teleportTo(level, CREW.getX() + 4.5, CREW.getY() + 1, CREW.getZ() + 9.5, 150, 8);
        }));
        then(160, inWorld, () -> Minecraft.getInstance().options.hideGui = true);
        then(10, inWorld, () -> shot("06_shuttle_exterior"));
        then(5, inWorld, () -> onServer(player -> player.teleportTo(player.serverLevel(), CREW.getX() - 3.5, CREW.getY(), CREW.getZ() + 8.5, 180, 6)));
        then(60, inWorld, () -> shot("07_fleet_shuttle_and_freighter"));
        then(5, inWorld, () -> onServer(player -> player.serverLevel().setDayTime(18000)));
        then(60, inWorld, () -> shot("08_fleet_at_night"));
        then(5, inWorld, () -> onServer(player -> {
            player.serverLevel().setDayTime(6000);
            var record = odyssey(player);
            if (record != null) com.starboundfrontier.interior.Interiors.board(player, record);
        }));
        then(120, inWorld, () -> shot("09_interior_from_airlock"));
        then(5, inWorld, () -> onServer(player -> {
            BlockPos origin = com.starboundfrontier.interior.Interiors.origin(odyssey(player).interiorIndex());
            player.teleportTo(player.serverLevel(), origin.getX() + 3.5, origin.getY() + 1, origin.getZ() + 3.5, 0, 15);
        }));
        then(60, inWorld, () -> shot("10_interior_aft_view"));
        then(5, inWorld, () -> onServer(player -> {
            BlockPos origin = com.starboundfrontier.interior.Interiors.origin(odyssey(player).interiorIndex());
            player.teleportTo(player.serverLevel(), origin.getX() + 3.5, origin.getY() + 1, origin.getZ() + 6.5, 180, 10);
        }));
        then(60, inWorld, () -> shot("11_interior_cockpit_view"));
        then(5, inWorld, () -> Minecraft.getInstance().options.hideGui = false);
        then(10, () -> inWorld.getAsBoolean() && shipId != null,
            () -> ClientPlayNetworking.send(new SBNetwork.RequestNavigation("ship:" + shipId)));
        then(40, () -> Minecraft.getInstance().screen instanceof NavigationScreen, () -> shot("12_cockpit_navigation"));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(null));
        then(10, inWorld, () -> onServer(player -> com.starboundfrontier.ship.ShipMenus.openHatch(player, odyssey(player))));
        then(40, () -> Minecraft.getInstance().screen instanceof com.starboundfrontier.client.ShipPanelScreen, () -> shot("13_ship_panel"));
        then(5, inWorld, () -> Minecraft.getInstance().player.closeContainer());
        then(10, inWorld, () -> Minecraft.getInstance().setScreen(new com.starboundfrontier.client.guide.GuideScreen()));
        then(40, () -> Minecraft.getInstance().screen instanceof com.starboundfrontier.client.guide.GuideScreen, () -> shot("14_field_guide"));
        then(5, inWorld, () -> Minecraft.getInstance().setScreen(null));
        then(10, inWorld, () -> onServer(player -> {
            var record = odyssey(player);
            com.starboundfrontier.interior.Interiors.exit(player, record);
        }));
        then(80, inWorld, () -> onServer(player -> {
            ShipyardConsoleBlockEntity console = (ShipyardConsoleBlockEntity) player.serverLevel().getBlockEntity(CREW.west(5));
            if (console == null) { StarboundFrontier.LOG.error("[clientshot] no console at the crewed site"); return; }
            var serviced = console.findTarget();
            if (serviced == null) { StarboundFrontier.LOG.error("[clientshot] console sees no ship"); return; }
            console.prepareOpen(serviced);
            player.openMenu(console);
            console.prepareOpen(null);
        }));
        then(40, () -> Minecraft.getInstance().screen instanceof ShipyardScreen, () -> shot("15_shipyard_crewed"));
        then(5, inWorld, () -> Minecraft.getInstance().player.closeContainer());
    }
}
