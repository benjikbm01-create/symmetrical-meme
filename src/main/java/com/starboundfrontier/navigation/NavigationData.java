package com.starboundfrontier.navigation;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;

/**
 * Everything the navigation computer screen displays, computed on the server and sent to the client in one packet.
 * The client never calculates fuel itself, so what it shows is always what the server will enforce.
 */
public record NavigationData(
    int rocketId,
    String shipName,
    int tier,
    String originKey,
    String originLabelKey,
    boolean originOrbit,
    double dryMass,
    double cargoMass,
    long fuelMb,
    long capacityMb,
    String fuelFluid,
    double fuelDensity,
    String engineName,
    String selectedKey,
    List<Entry> entries
) {

    /**
     * One selectable destination.
     *
     * @param key           {@link com.starboundfrontier.travel.Destination#key()}
     * @param bodyKey       translation key of the body name
     * @param type          SURFACE / ORBIT / STATION
     * @param stationName   station name for STATION entries
     * @param system        solar system id
     * @param orbitRadius   for the system map (planet AU, or parent's AU for moons)
     * @param mapColor      RGB
     * @param tierRequired  Ad Astra tier the destination requires
     * @param ascent        delta-v legs (km/s)
     * @param fuelCost      mB to get there with current loadout/cargo/fuel grade
     * @param returnCost    mB to fly back to the current origin site afterwards
     * @param knownDepots   number of known fuel depots at the destination
     * @param knownFuel     last known fuel stock at the destination (mB)
     * @param gravity       Ad Astra gravity (m/s^2)
     * @param temperature   Ad Astra temperature (C)
     * @param oxygen        breathable atmosphere
     * @param roles         translation keys for the body's industrial roles
     */
    public record Entry(String key, String bodyKey, String type, String stationName, String system,
                        double orbitRadius, boolean moon, int mapColor, int tierRequired, boolean disabled,
                        double ascent, double transfer, double descent, double docking, boolean interstellar,
                        long fuelCost, long returnCost, int knownDepots, long knownFuel,
                        float gravity, int temperature, boolean oxygen, List<String> roles) {

        public boolean tierOk(int rocketTier) {
            return !disabled && rocketTier >= tierRequired;
        }

        public CompoundTag toTag() {
            CompoundTag t = new CompoundTag();
            t.putString("Key", key);
            t.putString("Body", bodyKey);
            t.putString("Type", type);
            t.putString("Station", stationName);
            t.putString("System", system);
            t.putDouble("Radius", orbitRadius);
            t.putBoolean("Moon", moon);
            t.putInt("Color", mapColor);
            t.putInt("Tier", tierRequired);
            t.putBoolean("Disabled", disabled);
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
            ListTag r = new ListTag();
            roles.forEach(s -> r.add(StringTag.valueOf(s)));
            t.put("Roles", r);
            return t;
        }

        public static Entry fromTag(CompoundTag t) {
            List<String> roles = new ArrayList<>();
            for (Tag tag : t.getList("Roles", Tag.TAG_STRING)) roles.add(tag.getAsString());
            return new Entry(t.getString("Key"), t.getString("Body"), t.getString("Type"), t.getString("Station"),
                t.getString("System"), t.getDouble("Radius"), t.getBoolean("Moon"), t.getInt("Color"), t.getInt("Tier"), t.getBoolean("Disabled"),
                t.getDouble("Ascent"), t.getDouble("Transfer"), t.getDouble("Descent"), t.getDouble("Docking"),
                t.getBoolean("Interstellar"), t.getLong("Fuel"), t.getLong("Return"), t.getInt("Depots"),
                t.getLong("KnownFuel"), t.getFloat("Gravity"), t.getInt("Temp"), t.getBoolean("Oxygen"), roles);
        }
    }

    public CompoundTag toTag() {
        CompoundTag t = new CompoundTag();
        t.putInt("Rocket", rocketId);
        t.putString("Name", shipName);
        t.putInt("Tier", tier);
        t.putString("Origin", originKey);
        t.putString("OriginLabel", originLabelKey);
        t.putBoolean("OriginOrbit", originOrbit);
        t.putDouble("Dry", dryMass);
        t.putDouble("Cargo", cargoMass);
        t.putLong("Fuel", fuelMb);
        t.putLong("Capacity", capacityMb);
        t.putString("Fluid", fuelFluid);
        t.putDouble("Density", fuelDensity);
        t.putString("Engine", engineName);
        t.putString("Selected", selectedKey);
        ListTag list = new ListTag();
        entries.forEach(e -> list.add(e.toTag()));
        t.put("Entries", list);
        return t;
    }

    public static NavigationData fromTag(CompoundTag t) {
        List<Entry> entries = new ArrayList<>();
        for (Tag tag : t.getList("Entries", Tag.TAG_COMPOUND)) entries.add(Entry.fromTag((CompoundTag) tag));
        return new NavigationData(t.getInt("Rocket"), t.getString("Name"), t.getInt("Tier"), t.getString("Origin"),
            t.getString("OriginLabel"), t.getBoolean("OriginOrbit"), t.getDouble("Dry"), t.getDouble("Cargo"),
            t.getLong("Fuel"), t.getLong("Capacity"), t.getString("Fluid"), t.getDouble("Density"),
            t.getString("Engine"), t.getString("Selected"), entries);
    }
}
