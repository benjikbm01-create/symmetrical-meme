package com.starhaven.space;

import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The single authoritative state of a large vessel (Wayfarer). The exterior is a lightweight "shell" entity that
 * mirrors this record; the walkable interior is a fixed cell in the interiors dimension. Travel is driven from here,
 * so the vessel can fly while everyone aboard is inside and the exterior is unloaded.
 */
public final class VesselRecord {

    public enum State { LANDED, LAUNCHING, TRANSIT, ARRIVING }

    public static final int ASCENT_TICKS = 100;
    public static final int DESCENT_TICKS = 140;
    public static final double ARRIVAL_HEIGHT = 80;

    public final int id;
    public String name;
    public final ShipClass shipClass;
    /** Interior cell index (cell origin: x = index * 128). */
    public final int cell;
    public UUID owner;

    public ResourceKey<Level> dimension = Level.OVERWORLD;
    /** Where the shell stands when landed (bottom centre). */
    public Vec3 ground = Vec3.ZERO;
    public float yaw;
    public State state = State.LANDED;
    public int stateTicks;
    public int transitTicks;
    /** Stage 6 (journey sky): the place left on the current journey ("" when unknown, e.g. a record from before). */
    public String transitFrom = "";
    public Destination destination;
    /** Dock the vessel is parked at, or -1. */
    public int dockedAt = -1;

    public int fuel;
    public int energy;
    /** Breathing air aboard (O₂ units). Filled at docks on an oxygen network, or made aboard from water and energy. */
    public int oxygen;
    /** Water loaded for the onboard electrolyser (units, as in a Water Canister). */
    public int water;
    /** O₂ still to be split from the water unit already taken (not saved: at most one unit of water is lost). */
    public int waterLeft;
    public int condition = 100;
    public final SimpleContainer upgrades;
    /** UUID of the shell entity that currently represents the vessel; any other shell is stale and removes itself. */
    public UUID shell;
    public final Map<String, BlockPos> landingSites = new HashMap<>();
    /** The interior cell has been furnished (done once, ever). */
    public boolean interiorBuilt;

    public VesselRecord(int id, String name, ShipClass shipClass, int cell) {
        this.id = id;
        this.name = name;
        this.shipClass = shipClass;
        this.cell = cell;
        this.upgrades = new SimpleContainer(shipClass.upgradeSlots);
    }

    public ShipStats stats() {
        return ShipStats.of(shipClass, upgrades);
    }

    public Planet planet() {
        return Planets.of(dimension).orElse(Planets.EARTH);
    }

    public static final int WATER_TANK = 64;

    /** Air is breathable aboard while the fans have power and there is oxygen left. */
    public boolean lifeSupportOnline() {
        return energy > 0 && oxygen > 0;
    }

    public int oxygenCapacity() {
        return stats().oxygenCapacity();
    }

    /** The vessel as an oxygen reservoir (docks fill it, the crew breathes from it). */
    public com.starhaven.oxygen.OxygenReservoir reservoir() {
        VesselRecord v = this;
        return new com.starhaven.oxygen.OxygenReservoir() {
            @Override public int oxygen() { return v.oxygen; }
            @Override public int oxygenCapacity() { return v.oxygenCapacity(); }
            @Override public int takeOxygen(int amount) {
                int t = Math.max(0, Math.min(amount, v.oxygen));
                v.oxygen -= t;
                return t;
            }
            @Override public int putOxygen(int amount) {
                int a = Math.max(0, Math.min(amount, v.oxygenCapacity() - v.oxygen));
                v.oxygen += a;
                return a;
            }
        };
    }

    /** Where you stand after boarding through the hatch. */
    public net.minecraft.world.phys.Vec3 boardingPoint() {
        BlockPos o = cellOrigin();
        return new net.minecraft.world.phys.Vec3(o.getX() + 8.5, o.getY() + 1, o.getZ() + 11.5);
    }

    public static int cellOf(BlockPos interiorPos) {
        return Math.floorDiv(interiorPos.getX(), 128);
    }

    /** Interior cell origin (the interior's minimum corner). */
    public BlockPos cellOrigin() {
        return new BlockPos(cell * 128, 64, 0);
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag t = new CompoundTag();
        t.putInt("Id", id);
        t.putString("Name", name);
        t.putString("Class", shipClass.id());
        t.putInt("Cell", cell);
        if (owner != null) t.putUUID("Owner", owner);
        t.putString("Dimension", dimension.location().toString());
        t.putDouble("X", ground.x);
        t.putDouble("Y", ground.y);
        t.putDouble("Z", ground.z);
        t.putFloat("Yaw", yaw);
        t.putInt("State", state.ordinal());
        t.putInt("StateTicks", stateTicks);
        t.putInt("TransitTicks", transitTicks);
        if (!transitFrom.isEmpty()) t.putString("TransitFrom", transitFrom);
        if (destination != null) t.putString("Destination", destination.encode());
        t.putInt("DockedAt", dockedAt);
        t.putInt("Fuel", fuel);
        t.putInt("Energy", energy);
        t.putInt("Oxygen", oxygen);
        t.putInt("Water", water);
        com.starhaven.data.DataVersions.write(t);
        t.putInt("Condition", condition);
        ListTag ups = new ListTag();
        for (int i = 0; i < upgrades.getContainerSize(); i++) {
            ItemStack s = upgrades.getItem(i);
            if (s.isEmpty()) continue;
            CompoundTag item = (CompoundTag) s.save(registries, new CompoundTag());
            item.putByte("Slot", (byte) i);
            ups.add(item);
        }
        t.put("Upgrades", ups);
        if (shell != null) t.putUUID("Shell", shell);
        CompoundTag sites = new CompoundTag();
        landingSites.forEach((k, v) -> sites.put(k, NbtUtils.writeBlockPos(v)));
        t.put("LandingSites", sites);
        t.putBoolean("InteriorBuilt", interiorBuilt);
        return t;
    }

    public static VesselRecord load(CompoundTag t, HolderLookup.Provider registries) {
        VesselRecord v = new VesselRecord(t.getInt("Id"), t.getString("Name"), ShipClass.byId(t.getString("Class")), t.getInt("Cell"));
        if (t.hasUUID("Owner")) v.owner = t.getUUID("Owner");
        v.dimension = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(t.getString("Dimension")));
        v.ground = new Vec3(t.getDouble("X"), t.getDouble("Y"), t.getDouble("Z"));
        v.yaw = t.getFloat("Yaw");
        v.state = State.values()[Math.max(0, Math.min(3, t.getInt("State")))];
        v.stateTicks = t.getInt("StateTicks");
        v.transitTicks = t.getInt("TransitTicks");
        v.transitFrom = t.getString("TransitFrom");   // absent in older records: unknown (the sky then shows only the destination)
        v.destination = Destination.decode(t.getString("Destination"));
        v.dockedAt = t.contains("DockedAt") ? t.getInt("DockedAt") : -1;
        v.fuel = t.getInt("Fuel");
        v.energy = t.getInt("Energy");
        v.condition = t.contains("Condition") ? t.getInt("Condition") : 100;
        for (Tag tag : t.getList("Upgrades", Tag.TAG_COMPOUND)) {
            CompoundTag item = (CompoundTag) tag;
            int slot = item.getByte("Slot") & 255;
            if (slot < v.upgrades.getContainerSize()) v.upgrades.setItem(slot, ItemStack.parse(registries, item).orElse(ItemStack.EMPTY));
        }
        if (t.hasUUID("Shell")) v.shell = t.getUUID("Shell");
        CompoundTag sites = t.getCompound("LandingSites");
        for (String k : sites.getAllKeys()) NbtUtils.readBlockPos(sites, k).ifPresent(p -> v.landingSites.put(k, p));
        v.interiorBuilt = t.getBoolean("InteriorBuilt");
        v.water = Math.max(0, Math.min(WATER_TANK, t.getInt("Water")));
        if (com.starhaven.data.DataVersions.read(t) < com.starhaven.data.DataVersions.FINITE_OXYGEN) {
            v.oxygen = v.oxygenCapacity() / 2;   // vessels had endless air before Stage 4: start half full, once
            com.starhaven.data.DataVersions.log("vessel " + v.name, 0, "air reservoir initialised to " + v.oxygen + " O2");
        } else {
            v.oxygen = Math.max(0, t.getInt("Oxygen"));
        }
        return v;
    }
}
