package com.starboundfrontier.ship;

import com.starboundfrontier.spacecraft.HullType;
import com.starboundfrontier.spacecraft.ShipTarget;
import com.starboundfrontier.spacecraft.SpacecraftLoadout;
import com.starboundfrontier.spacecraft.SpacecraftStats;
import com.starboundfrontier.travel.FlightPlan;
import earth.terrarium.common_storage_lib.resources.fluid.FluidResource;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

/**
 * Authoritative state of one crewed spacecraft. Exactly one record exists per ship; the exterior entity and any items
 * only reference it by {@link #id()}, so nothing a player can do to the exterior duplicates fuel, cargo or components.
 * Every mutator marks the registry dirty.
 */
public final class SpacecraftRecord implements ShipTarget {

    private final SpacecraftRegistry registry;
    private final UUID id;
    private UUID owner;
    private String name;
    private HullType hull;
    private SpacecraftLoadout loadout = SpacecraftLoadout.EMPTY;
    private FluidResource fuel = FluidResource.BLANK;
    private long fuelMb;
    private long energy;
    private long oxygen;
    private final CargoHold cargo;
    private int interiorIndex = -1;
    private boolean interiorBuilt;
    private ShipLocation location;
    @Nullable private UUID exteriorId;
    @Nullable private FlightPlan plan;
    @Nullable private Transit transit;
    private final RecordTank tank;

    /** Travel state of a ship in flight. Persisted, so it resumes after a restart. */
    public record Transit(FlightPlan plan, int elapsed, int total, ShipLocation from) {
        public Transit tick() { return new Transit(plan, elapsed + 1, total, from); }

        CompoundTag toTag() {
            CompoundTag t = new CompoundTag();
            t.put("Plan", plan.toTag());
            t.putInt("Elapsed", elapsed);
            t.putInt("Total", total);
            t.put("From", from.toTag());
            return t;
        }

        @Nullable
        static Transit fromTag(CompoundTag t) {
            return FlightPlan.fromTag(t.getCompound("Plan"))
                .map(p -> new Transit(p, t.getInt("Elapsed"), t.getInt("Total"), ShipLocation.fromTag(t.getCompound("From"))))
                .orElse(null);
        }
    }

    SpacecraftRecord(SpacecraftRegistry registry, UUID id, UUID owner, String name, HullType hull, ShipLocation location) {
        this.registry = registry;
        this.id = id;
        this.owner = owner;
        this.name = name;
        this.hull = hull;
        this.location = location;
        this.cargo = new CargoHold(this::markDirty);
        this.tank = new RecordTank(this);
    }

    public void markDirty() {
        registry.setDirty();
    }

    // ------------------------------------------------------------------ identity

    public UUID id() { return id; }
    public UUID owner() { return owner; }
    public String name() { return name; }
    public void setName(String name) { this.name = name; markDirty(); }
    @Override public HullType hull() { return hull; }

    @Override
    public Component displayName() {
        return Component.literal(name);
    }

    // ------------------------------------------------------------------ engineering

    @Override public SpacecraftLoadout loadout() { return loadout; }

    @Override
    public void setLoadout(SpacecraftLoadout loadout) {
        this.loadout = loadout;
        // Batteries and life support may shrink: clamp stored energy/oxygen (fuel/cargo removal is refused by the rules).
        SpacecraftStats stats = stats();
        energy = Math.min(energy, stats.batteryCapacity());
        oxygen = Math.min(oxygen, stats.oxygenCapacity());
        markDirty();
    }

    public SpacecraftStats stats() {
        return SpacecraftStats.compute(hull, loadout, cargo.mass());
    }

    // ------------------------------------------------------------------ consumables

    public FluidResource fuel() { return fuel; }
    @Override public long fuelMb() { return fuelMb; }
    public long fuelCapacity() { return stats().fuelCapacity(); }

    void setFuel(FluidResource resource, long mb) {
        this.fuelMb = Math.max(0, mb);
        // An empty tank remembers its last fuel type (e.g. for a refund after a diverted landing); the tank view still
        // reports BLANK when empty, and any fuel type may be filled into an empty tank.
        if (!resource.isBlank()) this.fuel = resource;
        markDirty();
    }

    public RecordTank tank() { return tank; }

    public long energy() { return energy; }

    public void setEnergy(long energy) {
        this.energy = Math.max(0, Math.min(energy, stats().batteryCapacity()));
        markDirty();
    }

    @Override public long oxygenMb() { return oxygen; }

    public void setOxygen(long mb) {
        this.oxygen = Math.max(0, Math.min(mb, stats().oxygenCapacity()));
        markDirty();
    }

    public CargoHold cargo() { return cargo; }

    @Override
    public boolean holdEmptyFrom(int slots) {
        return cargo.emptyFrom(slots);
    }

    // ------------------------------------------------------------------ interior

    public int interiorIndex() { return interiorIndex; }
    public boolean interiorBuilt() { return interiorBuilt; }

    void assignInterior(int index) { this.interiorIndex = index; markDirty(); }

    public void markInteriorBuilt() { this.interiorBuilt = true; markDirty(); }

    // ------------------------------------------------------------------ location & travel

    public ShipLocation location() { return location; }

    public void setLocation(ShipLocation location) { this.location = location; markDirty(); }

    @Nullable public UUID exteriorId() { return exteriorId; }

    public void setExteriorId(@Nullable UUID id) { this.exteriorId = id; markDirty(); }

    @Nullable public FlightPlan plan() { return plan; }

    public void setPlan(@Nullable FlightPlan plan) { this.plan = plan; markDirty(); }

    @Nullable public Transit transit() { return transit; }

    public void setTransit(@Nullable Transit transit) {
        this.transit = transit;
        registry.transitChanged(this);
        markDirty();
    }

    @Override
    public void clearCourse() {
        setPlan(null);
    }

    @Override
    public boolean serviceable() {
        return location.parked() && transit == null;
    }

    // ------------------------------------------------------------------ persistence

    CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag t = new CompoundTag();
        t.putUUID("Id", id);
        t.putUUID("Owner", owner);
        t.putString("Name", name);
        t.putString("Hull", hull.id());
        t.put("Loadout", loadout.toTag());
        t.putString("Fuel", BuiltInRegistries.FLUID.getKey(fuel.getType()).toString());
        t.putLong("FuelMb", fuelMb);
        t.putLong("Energy", energy);
        t.putLong("Oxygen", oxygen);
        t.put("Cargo", cargo.save(registries));
        t.putInt("Interior", interiorIndex);
        t.putBoolean("InteriorBuilt", interiorBuilt);
        t.put("Location", location.toTag());
        if (exteriorId != null) t.putUUID("Exterior", exteriorId);
        if (plan != null) t.put("Plan", plan.toTag());
        if (transit != null) t.put("Transit", transit.toTag());
        t.putInt("Version", 1);
        return t;
    }

    static SpacecraftRecord load(SpacecraftRegistry registry, CompoundTag t, HolderLookup.Provider registries) {
        HullType hull = HullType.byId(t.getString("Hull")).orElse(HullType.SHUTTLE);
        SpacecraftRecord r = new SpacecraftRecord(registry, t.getUUID("Id"), t.getUUID("Owner"), t.getString("Name"), hull,
            ShipLocation.fromTag(t.getCompound("Location")));
        r.loadout = SpacecraftLoadout.fromTag(t.getCompound("Loadout"));
        ResourceLocation fluid = ResourceLocation.tryParse(t.getString("Fuel"));
        r.fuelMb = t.getLong("FuelMb");
        r.fuel = r.fuelMb <= 0 || fluid == null ? FluidResource.BLANK
            : FluidResource.of(BuiltInRegistries.FLUID.getOptional(fluid).orElse(Fluids.EMPTY));
        r.energy = t.getLong("Energy");
        r.oxygen = t.getLong("Oxygen");
        r.cargo.load(t.getCompound("Cargo"), registries);
        r.interiorIndex = t.getInt("Interior");
        r.interiorBuilt = t.getBoolean("InteriorBuilt");
        r.exteriorId = t.hasUUID("Exterior") ? t.getUUID("Exterior") : null;
        r.plan = t.contains("Plan") ? FlightPlan.fromTag(t.getCompound("Plan")).orElse(null) : null;
        r.transit = t.contains("Transit") ? Transit.fromTag(t.getCompound("Transit")) : null;
        return r;
    }
}
