package com.starhaven.destination;

import com.starhaven.machine.ProcessMachine;
import com.starhaven.machine.ProcessMenu;
import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModBlockEntities;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModItems;
import com.starhaven.registry.ModMenus;
import com.starhaven.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Asteroid Drill: placed on a metallic asteroid, it bores into the metal around and below it (4 blocks sideways,
 * 6 down) and brings up Raw Iridium where iridium ore is in reach — otherwise raw iron from the nickel-iron. Needs
 * 30 E/t; output waits in its slot (up to a stack). Like every machine it stops when its chunk is unloaded, and the
 * asteroid is never used up: build next to good ore.
 */
public class AsteroidDrillBlockEntity extends ProcessMachine {

    public static final int POWER_PER_TICK = 30;
    public static final int TICKS = 400;
    public static final String[] STATUSES = {"idle", "working", "no_ore", "no_power", "full"};

    private int iridium = -1, metal;

    public AsteroidDrillBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ASTEROID_DRILL, pos, state, 1);
    }

    @Override public String[] statuses() { return STATUSES; }
    @Override protected int total() { return TICKS; }
    @Override protected int extra() { return iridium < 0 ? 0 : iridium; }
    @Override protected MenuType<ProcessMenu> menuType() { return ModMenus.ASTEROID_DRILL; }
    @Override protected boolean acceptsInput(ItemStack stack) { return false; }
    @Override protected String key() { return "asteroid_drill"; }
    @Override public boolean canPlaceItem(int slot, ItemStack stack) { return false; }

    private void survey(ServerLevel level, BlockPos pos) {
        iridium = 0;
        metal = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-4, -6, -4), pos.offset(4, 0, 4))) {
            BlockState s = level.getBlockState(p);
            if (s.is(ModBlocks.IRIDIUM_ORE)) iridium++;
            else if (s.is(ModBlocks.METALLIC_ASTEROID)) metal++;
        }
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        record(grid);
        if (iridium < 0 || (level.getGameTime() + pos.asLong()) % 200 == 0) survey(level, pos);
        Item product = iridium > 0 ? ModItems.RAW_IRIDIUM : Items.RAW_IRON;
        ItemStack out = items.get(0);
        if (iridium == 0 && metal < 8) {
            status = "no_ore";
        } else if (!out.isEmpty() && (!out.is(product) || out.getCount() >= out.getMaxStackSize())) {
            status = "full";
        } else if (!grid.canDraw(POWER_PER_TICK)) {
            status = "no_power";
        } else {
            grid.draw(POWER_PER_TICK);
            status = "working";
            progress += iridium >= 6 ? 2 : 1;   // a rich iridium seam drills twice as fast
            if (progress >= TICKS) {
                progress = 0;
                if (out.isEmpty()) items.set(0, new ItemStack(product));
                else out.grow(1);
            }
            if (level.getGameTime() % 40 == 0) ModSounds.play(level, pos, ModSounds.ASTEROID_DRILL, 0.35f, 1f);   // Stage 7 mix: was 0.5
            setChanged();
        }
        if ((level.getGameTime() + pos.asLong()) % 10 == 0) setLit(working());
    }
}
