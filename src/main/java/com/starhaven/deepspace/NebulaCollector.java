package com.starhaven.deepspace;

import com.starhaven.advancement.Milestones;
import com.starhaven.machine.ProcessMachine;
import com.starhaven.machine.ProcessMenu;
import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModItems;
import com.starhaven.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Nebula Gas Collector (Stage 6H): skims the Ember Nebula's ionised gas into an empty Sample Canister. It works only in
 * the Ember Nebula, under open space (nothing above it), and only with power: {@value #POWER} E/t for {@value #TICKS}
 * ticks per canister (1 Sample Canister → 1 Nebular Gas). Nothing is made from nothing — the gas is there, the power and
 * the canister are yours — and like every machine it pauses while its chunk is unloaded.
 */
public class NebulaCollector extends ProcessMachine {

    public static final String[] STATUSES = {"idle", "working", "no_power", "full", "no_input", "wrong_place", "no_sky"};
    public static final int POWER = 140, TICKS = 600;

    /** GameTests run in the Overworld: a test registers its collector here to stand in for the nebula (value: open sky). */
    public static final Map<BlockPos, Boolean> TEST_SITES = new ConcurrentHashMap<>();

    public NebulaCollector(BlockPos pos, BlockState state) {
        super(DeepSpaceContent.NEBULA_GAS_COLLECTOR_BE, pos, state, 2);
    }

    public static boolean accepts(ItemStack stack) {
        return stack.is(ModItems.SAMPLE_CANISTER);
    }

    @Override public String[] statuses() { return STATUSES; }
    @Override protected int total() { return TICKS; }
    @Override protected int extra() { return POWER; }
    @Override protected MenuType<ProcessMenu> menuType() { return DeepSpaceContent.NEBULA_GAS_COLLECTOR_MENU; }
    @Override protected boolean acceptsInput(ItemStack stack) { return accepts(stack); }
    @Override protected String key() { return "nebula_gas_collector"; }

    public String status() {
        return status;
    }

    /** Why the collector cannot work here ("wrong_place", "no_sky"), or null. */
    @Nullable
    public static String siteProblem(Level level, BlockPos pos) {
        Boolean test = TEST_SITES.get(pos);
        ResourceKey<Level> dim = level.dimension();
        if (test == null && !dim.equals(DeepSpacePlaces.EMBER_NEBULA_KEY)) return "wrong_place";
        boolean sky = test != null ? test : level.canSeeSky(pos.above());
        return sky ? null : "no_sky";
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        record(grid);
        String why = siteProblem(level, pos);
        ItemStack in = items.get(0);
        ItemStack out = items.get(1);
        if (why != null) {
            status = why;
        } else if (!accepts(in)) {
            status = "no_input";
        } else if (!out.isEmpty() && (!out.is(DeepSpaceItems.NEBULAR_GAS) || out.getCount() >= out.getMaxStackSize())) {
            status = "full";
        } else if (!grid.canDraw(POWER)) {
            status = "no_power";
        } else {
            grid.draw(POWER);
            status = "working";
            if (++progress >= TICKS) {
                progress = 0;
                in.shrink(1);
                if (out.isEmpty()) items.set(1, new ItemStack(DeepSpaceItems.NEBULAR_GAS));
                else out.grow(1);
                for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, new AABB(pos).inflate(16))) Milestones.award(p, "deep_space_gas");
            }
            if (level.getGameTime() % 60 == 0) ModSounds.play(level, pos, ModSounds.MACHINE_HUM, 0.35f, 0.8f);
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
