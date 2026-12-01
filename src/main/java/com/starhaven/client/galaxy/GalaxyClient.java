package com.starhaven.client.galaxy;

import com.starhaven.galaxy.GalaxyContent;
import com.starhaven.galaxy.GalaxyNet;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;

/** Client side of the galaxy workstream (Stage 6D): the observatory screen, the galaxy map and its server facts. */
public final class GalaxyClient {

    /** The last {@link GalaxyNet.Info} (where the player is, stations, visible pads); empty until the first answer. */
    public static CompoundTag info = new CompoundTag();
    /** Whether {@link #info} answers the latest request (the map says "asking the server" until then). */
    public static boolean fresh;

    private GalaxyClient() {}

    public static void init() {
        MenuScreens.register(GalaxyContent.OBSERVATORY_MENU, ObservatoryScreen::new);
        ClientPlayNetworking.registerGlobalReceiver(GalaxyNet.Info.TYPE, (payload, ctx) -> {
            info = payload.data();
            fresh = true;
        });
    }

    /** Asks the server for the map's facts (answered within a tick or two). */
    public static void request() {
        fresh = false;
        if (ClientPlayNetworking.canSend(GalaxyNet.Request.TYPE)) ClientPlayNetworking.send(new GalaxyNet.Request());
    }

    /** Opens the galaxy map; closing it returns to {@code parent} (null: back to the game). */
    public static void open(@Nullable Screen parent) {
        Minecraft.getInstance().setScreen(new GalaxyMapScreen(parent));
    }
}
