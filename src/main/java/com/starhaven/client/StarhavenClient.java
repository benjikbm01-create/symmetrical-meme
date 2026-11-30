package com.starhaven.client;

import com.starhaven.block.FabricatorBlock;
import com.starhaven.client.hud.StarhavenHud;
import com.starhaven.client.screen.CockpitScreen;
import com.starhaven.client.screen.FabricatorScreen;
import com.starhaven.client.screen.ModulePickerScreen;
import com.starhaven.client.screen.OxygenGeneratorScreen;
import com.starhaven.client.screen.PdaScreen;
import com.starhaven.client.screen.RefineryScreen;
import com.starhaven.client.ship.ShipRenderers;
import com.starhaven.client.sky.MoonSky;
import com.starhaven.item.HabitatBuilderItem;
import com.starhaven.item.PdaItem;
import com.starhaven.network.ModNetwork;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModMenus;
import com.starhaven.ship.SkylarkEntity;
import com.starhaven.survival.Breathing;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.RenderType;

import java.util.ArrayList;

public final class StarhavenClient implements ClientModInitializer {

    private static boolean jumpWasDown;

    @Override
    public void onInitializeClient() {
        FabricatorBlock.openScreen = pos -> Minecraft.getInstance().setScreen(new FabricatorScreen(pos));
        PdaItem.openScreen = () -> Minecraft.getInstance().setScreen(new PdaScreen());
        HabitatBuilderItem.openPicker = () -> Minecraft.getInstance().setScreen(new ModulePickerScreen());

        MenuScreens.register(ModMenus.REFINERY, RefineryScreen::new);
        MenuScreens.register(ModMenus.OXYGEN_GENERATOR, OxygenGeneratorScreen::new);
        MenuScreens.register(ModMenus.COCKPIT, CockpitScreen::new);

        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.HABITAT_GLASS, RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.AIRLOCK_DOOR, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.SOLAR_PANEL, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.POWER_CABLE, RenderType.cutout());

        ShipRenderers.init();
        MoonSky.init();
        HudRenderCallback.EVENT.register(StarhavenHud::render);
        WorldRenderEvents.AFTER_TRANSLUCENT.register(BuilderPreview::render);

        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.Environment.TYPE, (p, ctx) ->
            ClientState.air = Breathing.Air.values()[Math.max(0, Math.min(3, p.air()))]);
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.Hint.TYPE, (p, ctx) -> ClientState.hints.add(p.id()));
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.Transit.TYPE, (p, ctx) -> {
            ClientState.transitPlanet = p.planet();
            ClientState.transitTicks = p.ticks();
            ClientState.transitStart = ctx.client().level.getGameTime();
        });
        ClientPlayNetworking.registerGlobalReceiver(ModNetwork.Habitats.TYPE, (p, ctx) -> {
            var list = new ArrayList<com.starhaven.habitat.HabitatModule>();
            for (var m : p.modules()) list.add(m.toModule());
            ClientState.habitats = list;
        });

        // Seated in the shuttle: press jump to reopen the cockpit (sneak still climbs out, as with any vehicle).
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (mc.player == null) return;
            boolean jump = mc.options.keyJump.isDown();
            if (jump && !jumpWasDown && mc.screen == null && mc.player.getVehicle() instanceof SkylarkEntity) {
                ClientPlayNetworking.send(new ModNetwork.OpenCockpit());
            }
            jumpWasDown = jump;
            // The transit clock runs on level time; a new level (after the dimension change) restarts it.
            if (ClientState.transitPlanet != null && mc.level != null && mc.level.getGameTime() < ClientState.transitStart) {
                ClientState.transitStart = mc.level.getGameTime();
            }
        });
    }
}
