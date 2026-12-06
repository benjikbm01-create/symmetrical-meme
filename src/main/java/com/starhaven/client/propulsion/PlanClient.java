package com.starhaven.client.propulsion;

import com.starhaven.client.galaxy.GalaxyMapScreen;
import com.starhaven.propulsion.PlanNet;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Client side of the route planner (Stage 6D): asks the server for a ship's figures and plan, keeps the latest answer
 * for the galaxy map, and opens the map in planning mode from the Navigation computer or the Odyssey's bridge.
 */
public final class PlanClient {

    /** The last {@link PlanNet.Info} answer ({ok: false} or empty until one arrives). */
    public static CompoundTag info = new CompoundTag();
    /** Whether {@link #info} answers the latest request. */
    public static boolean fresh;

    private PlanClient() {}

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(PlanNet.Info.TYPE, (payload, ctx) -> {
            info = payload.data();
            fresh = true;
        });
    }

    /** Asks for the ship's figures; with {@code stops}, also replaces the plan with them. */
    public static void request(CompoundTag ref, @Nullable List<String> stops) {
        fresh = false;
        CompoundTag req = new CompoundTag();
        req.put("ref", ref.copy());
        if (stops != null) {
            req.putBoolean("set", true);
            ListTag list = new ListTag();
            for (String s : stops) list.add(StringTag.valueOf(s));
            req.put("stops", list);
        }
        if (ClientPlayNetworking.canSend(PlanNet.Request.TYPE)) ClientPlayNetworking.send(new PlanNet.Request(req));
    }

    /** Opens the galaxy map in planning mode for the ship of that screen reference; closing it returns to {@code parent}. */
    public static void openPlanner(Screen parent, CompoundTag ref, boolean odyssey) {
        Minecraft.getInstance().setScreen(new com.starhaven.client.galaxy.GalaxyScreen(parent, ref, odyssey));
    }
}
