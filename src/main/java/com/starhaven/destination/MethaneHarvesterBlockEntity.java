package com.starhaven.destination;

import com.starhaven.machine.ProcessMachine;
import com.starhaven.machine.ProcessMenu;
import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModBlockEntities;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModItems;
import com.starhaven.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Methane Harvester: on the shore of a Titan methane lake (liquid methane within 3 blocks around or below), it pumps
 * and liquefies methane into rocket fuel — Titan is the fuel stop of the outer solar system. Beside a methane seep on
 * Neridia's shores (Stage 5D) it does the same: the fuel stop of the Halcyon system. Needs 15 E/t; one Fuel
 * Canister every 12 s, waiting in its slot. The lake is never used up.
 */
public class MethaneHarvesterBlockEntity extends ProcessMachine {

    public static final int POWER_PER_TICK = 15;   // 3,600 E per canister; a fuel cell gets 6,000 E back out of it
    public static final int TICKS = 240;
    public static final String[] STATUSES = {"idle", "working", "no_methane", "no_power", "full"};

    private int methane = -1;

    public MethaneHarvesterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.METHANE_HARVESTER, pos, state, 1);
    }

    @Override public String[] statuses() { return STATUSES; }
    @Override protected int total() { return TICKS; }
    @Override protected int extra() { return items.get(0).getCount(); }
    @Override protected MenuType<ProcessMenu> menuType() { return ModMenus.METHANE_HARVESTER; }
    @Override protected boolean acceptsInput(ItemStack stack) { return false; }
    @Override protected String key() { return "methane_harvester"; }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        record(grid);
        if (methane < 0 || (level.getGameTime() + pos.asLong()) % 200 == 0) {
            methane = 0;
            for (BlockPos p : BlockPos.betweenClosed(pos.offset(-3, -3, -3), pos.offset(3, 0, 3))) {
                BlockState s = level.getBlockState(p);
                // Titan's lakes, and (Stage 5D) Neridia's methane seeps: the fuel stop of the Halcyon system
                if (s.is(ModBlocks.LIQUID_METHANE) || s.is(com.starhaven.halcyon.HalcyonBlocks.METHANE_SEEP)) methane++;
            }
        }
        ItemStack out = items.get(0);
        if (methane == 0) {
            status = "no_methane";
        } else if (out.getCount() >= out.getMaxStackSize()) {
            status = "full";
        } else if (!grid.canDraw(POWER_PER_TICK)) {
            status = "no_power";
        } else {
            grid.draw(POWER_PER_TICK);
            status = "working";
            if (++progress >= TICKS) {
                progress = 0;
                if (out.isEmpty()) items.set(0, new ItemStack(ModItems.FUEL_CANISTER));
                else out.grow(1);
            }
            setChanged();
        }
        if ((level.getGameTime() + pos.asLong()) % 10 == 0) setLit(working());
    }
}
