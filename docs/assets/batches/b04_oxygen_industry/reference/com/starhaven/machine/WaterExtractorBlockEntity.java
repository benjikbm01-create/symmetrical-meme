package com.starhaven.machine;

import com.starhaven.item.WaterCanisterItem;
import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModBlockEntities;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModItems;
import com.starhaven.registry.ModMenus;
import com.starhaven.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Water Extractor: drills into the ice around and below it (Mars subsurface or polar ice, lunar ice) and melts it.
 * Needs ice within 4 blocks sideways and 8 down, and 20 E/t. Fills a Water Canister in its slot and feeds a touching
 * Atmospheric Processor directly. The deposit is never used up — a reason to build next to good ice.
 */
public class WaterExtractorBlockEntity extends ProcessMachine {

    public static final int POWER_PER_TICK = 20;
    public static final int TICKS_PER_UNIT = 60;
    public static final int TANK = 40;
    private int water;
    private int ice = -1;

    public WaterExtractorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WATER_EXTRACTOR, pos, state, 1);
    }

    public static boolean accepts(ItemStack stack) {
        return stack.is(ModItems.WATER_CANISTER);
    }

    public static final String[] STATUSES = {"idle", "working", "no_ice", "no_power", "full"};
    @Override public String[] statuses() { return STATUSES; }
    @Override protected int total() { return TICKS_PER_UNIT; }
    @Override protected int extra() { return water; }
    @Override protected MenuType<ProcessMenu> menuType() { return ModMenus.WATER_EXTRACTOR; }
    @Override protected boolean acceptsInput(ItemStack stack) { return accepts(stack); }
    @Override protected String key() { return "water_extractor"; }

    public int water() {
        return water;
    }

    /** Hands water to a neighbour (an Atmospheric Processor pulls from here). */
    public int take(int amount) {
        int t = Math.min(amount, water);
        water -= t;
        setChanged();
        return t;
    }

    private int countIce(ServerLevel level, BlockPos pos) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-4, -8, -4), pos.offset(4, 0, 4))) {
            BlockState s = level.getBlockState(p);
            if (s.is(ModBlocks.SUBSURFACE_ICE) || s.is(ModBlocks.POLAR_ICE) || s.is(ModBlocks.LUNAR_ICE)) n++;
        }
        return n;
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        record(grid);
        if (ice < 0 || (level.getGameTime() + pos.asLong()) % 200 == 0) ice = countIce(level, pos);
        // fill a canister in the slot
        ItemStack can = items.get(0);
        if (water > 0 && can.is(ModItems.WATER_CANISTER) && WaterCanisterItem.water(can) < WaterCanisterItem.CAPACITY && level.getGameTime() % 10 == 0) {
            WaterCanisterItem.setWater(can, WaterCanisterItem.water(can) + 1);
            water--;
            setChanged();
        }
        if (ice == 0) {
            status = "no_ice";
        } else if (water >= TANK) {
            status = "full";
        } else if (!grid.canDraw(POWER_PER_TICK)) {
            status = "no_power";
        } else {
            grid.draw(POWER_PER_TICK);
            status = "working";
            int step = ice >= 12 ? 2 : 1;           // rich deposits melt twice as fast
            progress += step;
            if (progress >= TICKS_PER_UNIT) {
                progress = 0;
                water++;
                if (level.getGameTime() % 4 == 0) ModSounds.play(level, pos, ModSounds.MACHINE_EXTRACTOR, 0.4f, 1f);
                for (net.minecraft.server.level.ServerPlayer p : level.getEntitiesOfClass(net.minecraft.server.level.ServerPlayer.class,
                        new net.minecraft.world.phys.AABB(pos).inflate(8))) {
                    com.starhaven.advancement.Milestones.award(p, "water");
                }
            }
            setChanged();
        }
        if ((level.getGameTime() + pos.asLong()) % 10 == 0) setLit(working());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Water", water);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        water = tag.getInt("Water");
    }

    @SuppressWarnings("unused")
    private static Direction[] sides() {
        return Direction.values();
    }
}
