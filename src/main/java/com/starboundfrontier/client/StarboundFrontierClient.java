package com.starboundfrontier.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.starboundfrontier.navigation.NavigationData;
import com.starboundfrontier.network.SBNetwork;
import com.starboundfrontier.registry.SBBlocks;
import com.starboundfrontier.registry.SBDataComponents;
import com.starboundfrontier.registry.SBMenus;
import com.starboundfrontier.spacecraft.SpacecraftComponents;
import com.starboundfrontier.spacecraft.SpacecraftLoadout;
import com.starboundfrontier.spacecraft.SpacecraftStats;
import earth.terrarium.adastra.client.screens.vehicles.RocketScreen;
import earth.terrarium.adastra.common.entities.vehicles.Rocket;
import earth.terrarium.adastra.common.items.vehicles.RocketItem;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;
import org.lwjgl.glfw.GLFW;

public final class StarboundFrontierClient implements ClientModInitializer {

    public static final KeyMapping NAVIGATION_KEY = new KeyMapping("key.starbound_frontier.navigation",
        InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_N, "key.categories.starbound_frontier");

    @Override
    public void onInitializeClient() {
        KeyBindingHelper.registerKeyBinding(NAVIGATION_KEY);
        MenuScreens.register(SBMenus.SHIPYARD, ShipyardScreen::new);
        MenuScreens.register(SBMenus.SHIP_PANEL, ShipPanelScreen::new);
        // Placeholder until the spacecraft models land (Stage 2G): exteriors are interactable but not yet drawn.
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(com.starboundfrontier.registry.SBEntities.EXPLORATION_SHUTTLE, net.minecraft.client.renderer.entity.NoopRenderer::new);
        net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry.register(com.starboundfrontier.registry.SBEntities.INDUSTRIAL_FREIGHTER, net.minecraft.client.renderer.entity.NoopRenderer::new);
        BlockRenderLayerMap.INSTANCE.putBlock(SBBlocks.SHIPYARD_CONSOLE, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(SBBlocks.FUEL_DEPOT, RenderType.cutout());

        ClientPlayNetworking.registerGlobalReceiver(SBNetwork.NavigationPayload.TYPE, (payload, context) -> {
            NavigationData data = NavigationData.fromTag(payload.data());
            Minecraft mc = context.client();
            if (mc.screen instanceof NavigationScreen open && open.shipKey().equals(data.shipKey())) open.update(data);
            else mc.setScreen(new NavigationScreen(data));
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (NAVIGATION_KEY.consumeClick()) {
                if (mc.player == null) return;
                Rocket rocket = mc.player.getVehicle() instanceof Rocket r ? r : lookedAtRocket(mc);
                if (rocket != null) ClientPlayNetworking.send(new SBNetwork.RequestNavigation(rocket.getId()));
                else mc.player.displayClientMessage(Component.translatable("message.starbound_frontier.nav_no_rocket").withStyle(ChatFormatting.GRAY), true);
            }
        });

        // A "Navigation" button on Ad Astra's own rocket inventory screen.
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof RocketScreen rocketScreen)) return;
            Rocket rocket = rocketScreen.getMenu().getEntity();
            int x = (width - 177) / 2 + 177 + 4;
            int y = (height - 244) / 2 + 4;
            Screens.getButtons(screen).add(Button.builder(Component.translatable("screen.starbound_frontier.open_navigation"),
                b -> ClientPlayNetworking.send(new SBNetwork.RequestNavigation(rocket.getId()))).bounds(x, y, 70, 18).build());
        });

        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            if (!(stack.getItem() instanceof RocketItem rocketItem)) return;
            var props = Rocket.ROCKET_TO_PROPERTIES.get(rocketItem.type());
            if (props == null) return;
            SpacecraftLoadout loadout = stack.getOrDefault(SBDataComponents.LOADOUT, SpacecraftLoadout.EMPTY);
            SpacecraftStats stats = SpacecraftStats.compute(props.tier(), loadout, 0);
            lines.add(Component.translatable("tooltip.starbound_frontier.rocket.stats",
                String.format("%.1f", stats.dryMass()), String.format("%,d", stats.fuelCapacity())).withStyle(ChatFormatting.AQUA));
            Item engine = stats.engineItem();
            lines.add(Component.translatable("tooltip.starbound_frontier.rocket.engine",
                engine == Items.AIR ? Component.translatable("item.starbound_frontier.stock_engine") : engine.getDescription()).withStyle(ChatFormatting.GRAY));
            int slots = stats.hull().moduleSlots();
            for (int i = 0; i < slots; i++) {
                Item module = loadout.modules().get(i);
                lines.add(Component.literal("  ▫ ").append(SpacecraftComponents.stats(module) == null
                    ? Component.translatable("tooltip.starbound_frontier.rocket.empty_bay") : module.getDescription()).withStyle(ChatFormatting.DARK_GRAY));
            }
        });
    }

    private static Rocket lookedAtRocket(Minecraft mc) {
        if (mc.hitResult instanceof EntityHitResult hit) {
            Entity entity = hit.getEntity();
            if (entity instanceof Rocket r) return r;
            if (entity.getVehicle() instanceof Rocket r) return r;
        }
        if (mc.crosshairPickEntity instanceof Rocket r) return r;
        return null;
    }
}
