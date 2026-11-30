package com.starboundfrontier.navigation;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;

/**
 * Everything the navigation computer displays, computed on the server and sent in one packet; the client never
 * calculates fuel or reachability itself. Explanations ({@code blockers}, {@code warnings}, {@code route}) are serialized
 * {@link net.minecraft.network.chat.Component} JSON so they are localised on the client.
 */
public record NavigationData(
    String shipKey,
    boolean crewed,
    String shipName,
    String hullKey,
    int rating,
    String originLabelKey,
    boolean originOrbit,
    double dryMass,
    double cargoMass,
    long fuelMb,
    long capacityMb,
    String fuelFluid,
    double fuelDensity,
    String engineName,
    long energy,
    long energyCapacity,
    String selectedKey,
    List<String> shipWarnings,
    List<Entry> entries
) {

    /**
     * One destination.
     *
     * @param label        extra label (station or dock name)
     * @param blockers     reasons the course cannot be flown with this spacecraft (component JSON); empty = compatible
     * @param warnings     non-blocking notes (component JSON)
     * @param route        multi-stop suggestion when the tank alone is not enough (component JSON, or empty)
     * @param durationTicks travel-state duration
     * @param distance     human-readable distance
     */
    public record Entry(String key, String bodyKey, String type, String label, String system,
                        double orbitRadius, boolean moon, int mapColor, int tierRequired,
                        double ascent, double transfer, double descent, double docking, boolean interstellar,
                        long fuelCost, long returnCost, int knownDepots, long knownFuel,
                        float gravity, int temperature, boolean oxygen, List<String> roles,
                        List<String> blockers, List<String> warnings, String route, int durationTicks, String distance) {

        public boolean compatible() {
            return blockers.isEmpty();
        }

        /** Stage 1 compatibility helper. */
        public boolean tierOk(int rating) {
            return compatible() && rating >= tierRequired;
        }

        public CompoundTag toTag() {
            CompoundTag t = new CompoundTag();
            t.putString("Key", key);
            t.putString("Body", bodyKey);
            t.putString("Type", type);
            t.putString("Label", label);
            t.putString("System", system);
            t.putDouble("Radius", orbitRadius);
            t.putBoolean("Moon", moon);
            t.putInt("Color", mapColor);
            t.putInt("Tier", tierRequired);
            t.putDouble("Ascent", ascent);
            t.putDouble("Transfer", transfer);
            t.putDouble("Descent", descent);
            t.putDouble("Docking", docking);
            t.putBoolean("Interstellar", interstellar);
            t.putLong("Fuel", fuelCost);
            t.putLong("Return", returnCost);
            t.putInt("Depots", knownDepots);
            t.putLong("KnownFuel", knownFuel);
            t.putFloat("Gravity", gravity);
            t.putInt("Temp", temperature);
            t.putBoolean("Oxygen", oxygen);
            t.put("Roles", strings(roles));
            t.put("Blockers", strings(blockers));
            t.put("Warnings", strings(warnings));
            t.putString("Route", route);
            t.putInt("Duration", durationTicks);
            t.putString("Distance", distance);
            return t;
        }

        public static Entry fromTag(CompoundTag t) {
            return new Entry(t.getString("Key"), t.getString("Body"), t.getString("Type"), t.getString("Label"),
                t.getString("System"), t.getDouble("Radius"), t.getBoolean("Moon"), t.getInt("Color"), t.getInt("Tier"),
                t.getDouble("Ascent"), t.getDouble("Transfer"), t.getDouble("Descent"), t.getDouble("Docking"),
                t.getBoolean("Interstellar"), t.getLong("Fuel"), t.getLong("Return"), t.getInt("Depots"),
                t.getLong("KnownFuel"), t.getFloat("Gravity"), t.getInt("Temp"), t.getBoolean("Oxygen"),
                strings(t, "Roles"), strings(t, "Blockers"), strings(t, "Warnings"), t.getString("Route"),
                t.getInt("Duration"), t.getString("Distance"));
        }
    }

    static ListTag strings(List<String> values) {
        ListTag list = new ListTag();
        values.forEach(v -> list.add(StringTag.valueOf(v)));
        return list;
    }

    static List<String> strings(CompoundTag t, String key) {
        List<String> out = new ArrayList<>();
        for (Tag tag : t.getList(key, Tag.TAG_STRING)) out.add(tag.getAsString());
        return out;
    }

    public CompoundTag toTag() {
        CompoundTag t = new CompoundTag();
        t.putString("Ship", shipKey);
        t.putBoolean("Crewed", crewed);
        t.putString("Name", shipName);
        t.putString("Hull", hullKey);
        t.putInt("Rating", rating);
        t.putString("OriginLabel", originLabelKey);
        t.putBoolean("OriginOrbit", originOrbit);
        t.putDouble("Dry", dryMass);
        t.putDouble("Cargo", cargoMass);
        t.putLong("Fuel", fuelMb);
        t.putLong("Capacity", capacityMb);
        t.putString("Fluid", fuelFluid);
        t.putDouble("Density", fuelDensity);
        t.putString("Engine", engineName);
        t.putLong("Energy", energy);
        t.putLong("EnergyCap", energyCapacity);
        t.putString("Selected", selectedKey);
        t.put("ShipWarnings", strings(shipWarnings));
        ListTag list = new ListTag();
        entries.forEach(e -> list.add(e.toTag()));
        t.put("Entries", list);
        return t;
    }

    public static NavigationData fromTag(CompoundTag t) {
        List<Entry> entries = new ArrayList<>();
        for (Tag tag : t.getList("Entries", Tag.TAG_COMPOUND)) entries.add(Entry.fromTag((CompoundTag) tag));
        return new NavigationData(t.getString("Ship"), t.getBoolean("Crewed"), t.getString("Name"), t.getString("Hull"),
            t.getInt("Rating"), t.getString("OriginLabel"), t.getBoolean("OriginOrbit"), t.getDouble("Dry"),
            t.getDouble("Cargo"), t.getLong("Fuel"), t.getLong("Capacity"), t.getString("Fluid"), t.getDouble("Density"),
            t.getString("Engine"), t.getLong("Energy"), t.getLong("EnergyCap"), t.getString("Selected"),
            strings(t, "ShipWarnings"), entries);
    }
}
