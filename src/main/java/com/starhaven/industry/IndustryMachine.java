package com.starhaven.industry;

import com.starhaven.machine.ProcessMachine;
import com.starhaven.machine.ProcessMenu;
import com.starhaven.oxygen.OxygenGrids;
import com.starhaven.oxygen.OxygenNode;
import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModBlockEntities;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModItems;
import com.starhaven.registry.ModMenus;
import com.starhaven.registry.ModSounds;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;

/**
 * Stage 5 planetary industry: four machines whose best home follows from the environment, not from an arbitrary
 * "only on planet X" rule.
 * <ul>
 * <li><b>Arc Furnace</b> — works anywhere, but draws 160 E/t: a few panels under Mercury's 4.5× sunlight feed it,
 *     elsewhere it eats a power network. Iridium Ingot → 3 Conductive Alloy; 2 Impact Glass (Mercury) → Photovoltaic
 *     Wafer.</li>
 * <li><b>Regolith Processor</b> — lunar regolith + 40 E/t → 60 O₂ into its oxygen network (oxygen bound in the rock,
 *     no water needed) and, every 8th load, a Raw Ilmenite. A Moon base breathes without importing water.</li>
 * <li><b>Atmospheric Collector</b> — needs open sky in a dense atmosphere (Venus, Titan) + 30 E/t: Advanced Polymer.
 *     Venus's acid chemistry adds a Sulfur every other cycle.</li>
 * <li><b>Cryo Condenser</b> — needs a frozen world (Europa, Enceladus, Titan, the Moon's cold); 2 Conductive Alloy +
 *     80 E/t → Superconductor. Twice as fast beside an Enceladus geyser vent (cryogenic plume).</li>
 * </ul>
 * Like every machine they pause when their chunk is unloaded.
 */
public class IndustryMachine extends ProcessMachine implements OxygenNode {

    public enum Kind { ARC_FURNACE, REGOLITH_PROCESSOR, ATMOSPHERIC_COLLECTOR, CRYO_CONDENSER }

    public static final String[] STATUSES = {"idle", "working", "no_power", "full", "no_input", "wrong_place", "no_sky", "no_network"};

    public static final int ARC_POWER = 160, ARC_TICKS = 600;
    public static final int REGOLITH_POWER = 40, REGOLITH_TICKS = 200, REGOLITH_O2 = 60, O2_BUFFER = 600;
    public static final int COLLECTOR_POWER = 30, COLLECTOR_TICKS = 600;
    public static final int CRYO_POWER = 80, CRYO_TICKS = 400;

    /** input → (input count, output, output count) */
    public record Recipe(int in, Item out, int count) {}

    public static Map<Item, Recipe> arcRecipes() {
        return Map.of(ModItems.IRIDIUM_INGOT, new Recipe(1, ModItems.CONDUCTIVE_ALLOY, 3),
            ModItems.IMPACT_GLASS, new Recipe(2, ModItems.PHOTOVOLTAIC_WAFER, 1));
    }

    private final Kind kind;
    private int buffer;      // regolith processor: O₂ waiting for the network
    private int loads;       // regolith processor: loads processed (ilmenite every 8th); collector: cycles (sulfur)

    public IndustryMachine(BlockEntityType<?> type, BlockPos pos, BlockState state, Kind kind) {
        super(type, pos, state, kind == Kind.ATMOSPHERIC_COLLECTOR ? 1 : 2);
        this.kind = kind;
    }

    public static IndustryMachine arcFurnace(BlockPos pos, BlockState state) {
        return new IndustryMachine(ModBlockEntities.ARC_FURNACE, pos, state, Kind.ARC_FURNACE);
    }

    public static IndustryMachine regolithProcessor(BlockPos pos, BlockState state) {
        return new IndustryMachine(ModBlockEntities.REGOLITH_PROCESSOR, pos, state, Kind.REGOLITH_PROCESSOR);
    }

    public static IndustryMachine atmosphericCollector(BlockPos pos, BlockState state) {
        return new IndustryMachine(ModBlockEntities.ATMOSPHERIC_COLLECTOR, pos, state, Kind.ATMOSPHERIC_COLLECTOR);
    }

    public static IndustryMachine cryoCondenser(BlockPos pos, BlockState state) {
        return new IndustryMachine(ModBlockEntities.CRYO_CONDENSER, pos, state, Kind.CRYO_CONDENSER);
    }

    public Kind kind() {
        return kind;
    }

    public String statusKey() {
        return status;
    }

    @Override public String[] statuses() { return STATUSES; }

    @Override
    protected int total() {
        return switch (kind) {
            case ARC_FURNACE -> ARC_TICKS;
            case REGOLITH_PROCESSOR -> REGOLITH_TICKS;
            case ATMOSPHERIC_COLLECTOR -> COLLECTOR_TICKS;
            case CRYO_CONDENSER -> CRYO_TICKS;
        };
    }

    public int power() {
        return switch (kind) {
            case ARC_FURNACE -> ARC_POWER;
            case REGOLITH_PROCESSOR -> REGOLITH_POWER;
            case ATMOSPHERIC_COLLECTOR -> COLLECTOR_POWER;
            case CRYO_CONDENSER -> CRYO_POWER;
        };
    }

    @Override protected int extra() { return kind == Kind.REGOLITH_PROCESSOR ? buffer : power(); }

    @Override
    protected MenuType<ProcessMenu> menuType() {
        return switch (kind) {
            case ARC_FURNACE -> ModMenus.ARC_FURNACE;
            case REGOLITH_PROCESSOR -> ModMenus.REGOLITH_PROCESSOR;
            case ATMOSPHERIC_COLLECTOR -> ModMenus.ATMOSPHERIC_COLLECTOR;
            case CRYO_CONDENSER -> ModMenus.CRYO_CONDENSER;
        };
    }

    @Override
    protected boolean acceptsInput(ItemStack stack) {
        return accepts(kind, stack);
    }

    public static boolean accepts(Kind kind, ItemStack stack) {
        return switch (kind) {
            case ARC_FURNACE -> arcRecipes().containsKey(stack.getItem());
            case REGOLITH_PROCESSOR -> stack.is(ModItems.LUNAR_REGOLITH);
            case ATMOSPHERIC_COLLECTOR -> false;
            case CRYO_CONDENSER -> stack.is(ModItems.CONDUCTIVE_ALLOY);
        };
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return kind != Kind.ATMOSPHERIC_COLLECTOR && slot == 0 && acceptsInput(stack);
    }

    @Override
    protected String key() {
        return switch (kind) {
            case ARC_FURNACE -> "arc_furnace";
            case REGOLITH_PROCESSOR -> "regolith_processor";
            case ATMOSPHERIC_COLLECTOR -> "atmospheric_collector";
            case CRYO_CONDENSER -> "cryo_condenser";
        };
    }

    // ------------------------------------------------------------------ environment

    /** Whether this world's atmosphere is dense enough to collect from (Venus, Titan). */
    public static boolean denseAtmosphere(ServerLevel level) {
        return level.dimension().equals(Planets.VENUS_KEY) || level.dimension().equals(Planets.TITAN_KEY);
    }

    /** Whether this world is frozen enough for the condenser (the planet's cold hazard). */
    public static boolean frozen(ServerLevel level) {
        return Planets.of(level.dimension()).map(p -> p.has(Planet.Hazard.COLD)).orElse(false);
    }

    private boolean besideGeyser(ServerLevel level, BlockPos pos) {
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-4, -3, -4), pos.offset(4, 1, 4))) {
            if (level.getBlockState(p).is(ModBlocks.GEYSER_VENT)) return true;
        }
        return false;
    }

    private boolean geyserCached;
    private long geyserChecked = -1000;

    // ------------------------------------------------------------------ ticking

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        record(grid);
        if (kind == Kind.REGOLITH_PROCESSOR) pushOxygen(level, pos);
        String why = blocker(level, pos);
        if (why != null) {
            status = why;
        } else if (!grid.canDraw(power())) {
            status = "no_power";
        } else {
            grid.draw(power());
            status = "working";
            int step = 1;
            if (kind == Kind.CRYO_CONDENSER) {
                if (level.getGameTime() - geyserChecked > 200) {
                    geyserCached = besideGeyser(level, pos);
                    geyserChecked = level.getGameTime();
                }
                if (geyserCached) step = 2;
            }
            progress += step;
            if (progress >= total()) {
                progress = 0;
                finish(level, pos);
            }
            if (level.getGameTime() % 60 == 0) ModSounds.play(level, pos, ModSounds.MACHINE_HUM, 0.35f, kind == Kind.ARC_FURNACE ? 0.7f : 1.1f);
            setChanged();
        }
        if ((level.getGameTime() + pos.asLong()) % 10 == 0) setLit(working());
    }

    /** Why the machine cannot run right now (a status key), or null. */
    private String blocker(ServerLevel level, BlockPos pos) {
        ItemStack in = items.get(0);
        switch (kind) {
            case ARC_FURNACE -> {
                Recipe r = arcRecipes().get(in.getItem());
                if (r == null || in.getCount() < r.in()) return "no_input";
                if (!fits(1, r.out(), r.count())) return "full";
            }
            case REGOLITH_PROCESSOR -> {
                if (!in.is(ModItems.LUNAR_REGOLITH)) return "no_input";
                if (buffer + REGOLITH_O2 > O2_BUFFER) return "full";
                if (!fits(1, ModItems.RAW_ILMENITE, 1)) return "full";
            }
            case ATMOSPHERIC_COLLECTOR -> {
                if (!denseAtmosphere(level)) return "wrong_place";
                if (!level.canSeeSky(pos.above())) return "no_sky";
                ItemStack out = items.get(0);
                Item next = sulfurNext(level) ? ModItems.SULFUR : ModItems.ADVANCED_POLYMER;
                if (!out.isEmpty() && (!out.is(next) || out.getCount() >= out.getMaxStackSize())) {
                    // a different product is waiting: hold until it is taken out
                    if (!out.is(next)) return "full";
                    return "full";
                }
            }
            case CRYO_CONDENSER -> {
                if (!frozen(level)) return "wrong_place";
                if (!in.is(ModItems.CONDUCTIVE_ALLOY) || in.getCount() < 2) return "no_input";
                if (!fits(1, ModItems.SUPERCONDUCTOR, 1)) return "full";
            }
        }
        return null;
    }

    /** Venus: every other collector cycle yields Sulfur instead of polymer. */
    private boolean sulfurNext(ServerLevel level) {
        return level.dimension().equals(Planets.VENUS_KEY) && loads % 2 == 1;
    }

    private boolean fits(int slot, Item item, int count) {
        ItemStack out = items.get(slot);
        return out.isEmpty() || (out.is(item) && out.getCount() + count <= out.getMaxStackSize());
    }

    private void put(int slot, Item item, int count) {
        ItemStack out = items.get(slot);
        if (out.isEmpty()) items.set(slot, new ItemStack(item, count));
        else out.grow(count);
    }

    private void finish(ServerLevel level, BlockPos pos) {
        ItemStack in = items.get(0);
        switch (kind) {
            case ARC_FURNACE -> {
                Recipe r = arcRecipes().get(in.getItem());
                in.shrink(r.in());
                put(1, r.out(), r.count());
            }
            case REGOLITH_PROCESSOR -> {
                in.shrink(1);
                buffer += REGOLITH_O2;
                if (++loads % 8 == 0) put(1, ModItems.RAW_ILMENITE, 1);
            }
            case ATMOSPHERIC_COLLECTOR -> {
                Item next = sulfurNext(level) ? ModItems.SULFUR : ModItems.ADVANCED_POLYMER;
                put(0, next, 1);
                loads++;
            }
            case CRYO_CONDENSER -> {
                in.shrink(2);
                put(1, ModItems.SUPERCONDUCTOR, 1);
            }
        }
    }

    /** Regolith processor: hands its oxygen to the network it touches (storage tanks, a distributor's habitat...). */
    private void pushOxygen(ServerLevel level, BlockPos pos) {
        var grid = OxygenGrids.of(level).gridAt(level, pos);
        grid.beginTick(level.getGameTime());
    }

    // ------------------------------------------------------------------ oxygen node (regolith processor only)

    @Override public int o2Stored() { return kind == Kind.REGOLITH_PROCESSOR ? buffer : 0; }
    @Override public int o2Capacity() { return kind == Kind.REGOLITH_PROCESSOR ? O2_BUFFER : 0; }
    @Override public boolean o2Producer() { return kind == Kind.REGOLITH_PROCESSOR; }

    @Override
    public int o2Take(int amount) {
        int t = Math.max(0, Math.min(amount, buffer));
        buffer -= t;
        if (t > 0) setChanged();
        return t;
    }

    @Override
    public int o2Put(int amount) {
        return 0;
    }

    // ------------------------------------------------------------------ save

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        com.starhaven.data.DataVersions.write(tag);
        tag.putInt("O2", buffer);
        tag.putInt("Loads", loads);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        buffer = tag.getInt("O2");
        loads = tag.getInt("Loads");
    }
}
