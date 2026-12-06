package com.starhaven.machine;

import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModBlockEntities;
import com.starhaven.registry.ModItems;
import com.starhaven.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Fuel Cell Generator: backup power for nights and dust storms. Burns a Fuel Canister over 10 s for 30 E/t (6,000 E —
 * less than the 8,000 E it takes to make that canister on Mars, so it is storage, never free energy). Starts only when
 * the grid needs it: when generation does not cover demand or the batteries are below 90 %.
 */
public class FuelCellBlockEntity extends ProcessMachine {

    public static final int OUTPUT = 30;
    public static final int TICKS = 200;
    private int burning;
    private long output;
    // client-side exhaust fan state (FuelCellRenderer integrates the angle from the synced lit state; never read on the
    // server, never saved)
    public float fanAngle, fanSpeed;
    public double fanTime = -1;

    public FuelCellBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FUEL_CELL_GENERATOR, pos, state, 1);
    }

    public static boolean accepts(ItemStack stack) {
        return stack.is(ModItems.FUEL_CANISTER);
    }

    public static final String[] STATUSES = {"idle", "working", "standby"};
    @Override public String[] statuses() { return STATUSES; }
    @Override protected int total() { return TICKS; }
    @Override protected int extra() { return OUTPUT; }
    @Override protected MenuType<ProcessMenu> menuType() { return ModMenus.FUEL_CELL; }
    @Override protected boolean acceptsInput(ItemStack stack) { return accepts(stack); }
    @Override protected String key() { return "fuel_cell_generator"; }

    @Override
    public long generate() {
        return output;
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        record(grid);
        boolean needed = grid.consumption() > grid.generation() - output || grid.capacity() > 0 && grid.stored() < grid.capacity() * 9 / 10;
        if (burning > 0) {
            burning--;
            progress = TICKS - burning;
            output = OUTPUT;
            status = "working";
        } else if (needed && accepts(items.get(0))) {
            items.get(0).shrink(1);
            burning = TICKS - 1;    // this tick plus 199 more: exactly TICKS ticks of output (6,000 E)
            output = OUTPUT;
            status = "working";
        } else {
            output = 0;
            progress = 0;
            status = accepts(items.get(0)) ? "standby" : "idle";
        }
        setChanged();
        if ((level.getGameTime() + pos.asLong()) % 10 == 0) setLit(working());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Burning", burning);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        burning = tag.getInt("Burning");
    }
}
