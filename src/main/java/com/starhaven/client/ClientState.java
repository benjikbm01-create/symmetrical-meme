package com.starhaven.client;

import com.starhaven.habitat.HabitatModule;
import com.starhaven.survival.Breathing;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Client-side copies of server state the HUD and screens need. */
public final class ClientState {

    public static Breathing.Air air = Breathing.Air.ATMOSPHERE;
    public static final Deque<String> hints = new ArrayDeque<>();
    public static String currentHint;
    public static long hintShownAt;

    public static String transitPlanet;
    public static long transitStart;
    public static int transitTicks;

    public static List<HabitatModule> habitats = new ArrayList<>();

    /** Environment flags from the server (see SurvivalTicker.FLAG_*) and the radiation dose. */
    public static int envFlags;
    public static int radiation;
    /** O₂ in the air supply around the player (habitat, ship, vehicle, vessel, shelter) and its capacity; -1 if none. */
    public static int supply = -1;
    public static int supplyCapacity;
    /** 0 outside a habitat, else 1 + HabitatManager.Status ordinal of the habitat around the player. */
    public static int habitatStatus;
    /** Status of the vessel the player is aboard (null when not aboard). */
    public static net.minecraft.nbt.CompoundTag vessel;
    public static long vesselSeen;

    private ClientState() {}

    public static boolean inTransit(long gameTime) {
        return transitPlanet != null && gameTime - transitStart < transitTicks;
    }
}
