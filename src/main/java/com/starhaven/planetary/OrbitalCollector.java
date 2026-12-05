package com.starhaven.planetary;

import com.starhaven.advancement.Milestones;
import com.starhaven.machine.ProcessMachine;
import com.starhaven.machine.ProcessMenu;
import com.starhaven.nyx.NyxItems;
import com.starhaven.obsidian.ObsidianItems;
import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModItems;
import com.starhaven.registry.ModSounds;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Orbital Collector (Stage 7C): a scoop and sail array that catches what genuinely drifts through an orbit — the reason
 * to keep a station in an orbit that has no surface below it worth a base. Each orbit has its own catch, from its own
 * environment (no ore floats in orbit; nothing is made from nothing: the drift is there, the power is yours):
 * <ul>
 *   <li>Earth orbit — old debris → Salvaged Components (2 min)</li>
 *   <li>lunar orbit — the solar wind, unshielded by any magnetosphere → Helium-3 Cell (2 min)</li>
 *   <li>Mars orbit — carbon-rich dust shed by Phobos and Deimos → Coal (1 min): fuel for the way home, made in orbit</li>
 *   <li>Jupiter orbit — Io's plasma torus → Sulfur (1.5 min)</li>
 *   <li>Saturn orbit — ring particles → Lunar Ice Crystal (1 min)</li>
 *   <li>Halcyon orbit — the young star's strong wind → Helium-3 Cell (1 min, twice the lunar rate)</li>
 *   <li>Elysian orbit — comet ice in the bright inner system → Lunar Ice Crystal (1 min)</li>
 *   <li>Obsidian orbit — Ferrus' metallic debris ring → Raw Ferrite (2 min)</li>
 *   <li>Nyx orbit — ice frozen out of the Veil in the dim cold → Cryo Crystal (3 min)</li>
 *   <li>the Outer Belt Graveyard — wreck debris → Salvaged Components (1 min)</li>
 * </ul>
 * It needs open space above it and {@value #POWER} E/t while it works, keeps one stack of catch, and like every machine
 * it pauses while its chunk is unloaded (finite, loaded-only rates).
 */
public class OrbitalCollector extends ProcessMachine {

    public static final int POWER = 40;

    /** What an orbit gives: the item, ticks per catch and the status word shown while collecting. */
    public record Catch(String place, Supplier<Item> item, int ticks, String kind) {}

    public static final List<Catch> CATCHES = List.of(
        new Catch("earth_orbit", () -> ModItems.SALVAGED_COMPONENTS, 2400, "debris"),
        new Catch("lunar_orbit", () -> PlanetaryItems.HELIUM3_CELL, 2400, "helium"),
        new Catch("mars_orbit", () -> Items.COAL, 1200, "carbon"),
        new Catch("jupiter_orbit", () -> ModItems.SULFUR, 1800, "sulfur"),
        new Catch("saturn_orbit", () -> ModItems.LUNAR_ICE_CRYSTAL, 1200, "ice"),
        new Catch("halcyon_orbit", () -> PlanetaryItems.HELIUM3_CELL, 1200, "helium"),
        new Catch("elysian_orbit", () -> ModItems.LUNAR_ICE_CRYSTAL, 1200, "ice"),
        new Catch("obsidian_orbit", () -> ObsidianItems.RAW_FERRITE, 2400, "ferrite"),
        new Catch("nyx_orbit", () -> NyxItems.CRYO_CRYSTAL, 3600, "cryo"),
        new Catch("derelict_field", () -> ModItems.SALVAGED_COMPONENTS, 1200, "debris"));

    public static final String[] STATUSES = {"idle", "working_debris", "working_helium", "working_carbon", "working_sulfur",
        "working_ice", "working_ferrite", "working_cryo", "no_power", "full", "wrong_place", "no_sky"};

    /** GameTests run in the Overworld: a test registers its collector here with the orbit it stands in for. */
    public static final Map<BlockPos, String> TEST_SITES = new ConcurrentHashMap<>();

    public OrbitalCollector(BlockPos pos, BlockState state) {
        super(PlanetaryContent.ORBITAL_COLLECTOR_BE, pos, state, 1);
    }

    /** The catch of a place, or null where nothing worth catching drifts by. */
    @Nullable
    public static Catch catchOf(String place) {
        for (Catch c : CATCHES) if (c.place().equals(place)) return c;
        return null;
    }

    @Nullable
    static Catch catchAt(Level level, BlockPos pos) {
        String test = TEST_SITES.get(pos);
        if (test != null) return catchOf(test);
        return Planets.of(level.dimension()).filter(Planet::orbit).map(p -> catchOf(p.id())).orElse(null);
    }

    @Override public String[] statuses() { return STATUSES; }
    @Override protected int total() { Catch c = level == null ? null : catchAt(level, worldPosition); return c == null ? 1 : c.ticks(); }
    @Override protected int extra() { return POWER; }
    @Override protected MenuType<ProcessMenu> menuType() { return PlanetaryContent.ORBITAL_COLLECTOR_MENU; }
    @Override protected boolean acceptsInput(ItemStack stack) { return false; }
    @Override protected String key() { return "orbital_collector"; }
    @Override protected boolean working() { return status.startsWith("working"); }

    public String status() {
        return status;
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        record(grid);
        Catch c = catchAt(level, pos);
        ItemStack out = items.get(0);
        boolean sky = TEST_SITES.containsKey(pos) || level.canSeeSky(pos.above());
        if (c == null) {
            status = "wrong_place";
        } else if (!sky) {
            status = "no_sky";
        } else if (!out.isEmpty() && (!out.is(c.item().get()) || out.getCount() >= out.getMaxStackSize())) {
            status = "full";
        } else if (!grid.canDraw(POWER)) {
            status = "no_power";
        } else {
            grid.draw(POWER);
            status = "working_" + c.kind();
            if (++progress >= c.ticks()) {
                progress = 0;
                if (out.isEmpty()) items.set(0, new ItemStack(c.item().get()));
                else out.grow(1);
                for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, new AABB(pos).inflate(16))) Milestones.award(p, "orbital_catch");
            }
            if (level.getGameTime() % 80 == 0) ModSounds.play(level, pos, ModSounds.MACHINE_HUM, 0.3f, 1.2f);
            setChanged();
        }
        if ((level.getGameTime() + pos.asLong()) % 10 == 0) setLit(working());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        com.starhaven.data.DataVersions.write(tag);
    }
}
