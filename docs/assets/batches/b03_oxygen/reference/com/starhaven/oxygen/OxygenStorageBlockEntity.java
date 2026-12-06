package com.starhaven.oxygen;

import com.starhaven.config.StarhavenConfig;
import com.starhaven.registry.ModBlockEntities;
import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Oxygen Storage Tank: holds O₂ for the network; the oxygen stays in the item when the tank is broken. */
public class OxygenStorageBlockEntity extends BlockEntity implements OxygenNode {

    private int oxygen;

    public OxygenStorageBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.OXYGEN_STORAGE, pos, state);
    }

    public static int capacityOf(BlockState state) {
        return state.is(ModBlocks.LARGE_OXYGEN_STORAGE_TANK) ? StarhavenConfig.STORAGE_TANK_LARGE.get() : StarhavenConfig.STORAGE_TANK.get();
    }

    @Override public int o2Stored() { return oxygen; }
    @Override public int o2Capacity() { return capacityOf(getBlockState()); }

    @Override
    public int o2Take(int amount) {
        int t = Math.max(0, Math.min(amount, oxygen));
        if (t > 0) set(oxygen - t);
        return t;
    }

    @Override
    public int o2Put(int amount) {
        int a = Math.max(0, Math.min(amount, o2Capacity() - oxygen));
        if (a > 0) set(oxygen + a);
        return a;
    }

    private void set(int value) {
        oxygen = value;
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState state = getBlockState();
            int cap = o2Capacity();
            int lvl = oxygen == 0 ? 0 : Math.max(1, Math.min(4, (int) ((oxygen * 4L + cap - 1) / cap)));
            if (state.hasProperty(OxygenStorageBlock.LEVEL) && state.getValue(OxygenStorageBlock.LEVEL) != lvl) {
                level.setBlock(worldPosition, state.setValue(OxygenStorageBlock.LEVEL, lvl), 3);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Oxygen", oxygen);
        com.starhaven.data.DataVersions.write(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        oxygen = Math.max(0, tag.getInt("Oxygen"));   // above a lowered capacity is kept until used
    }

    @Override
    protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (oxygen > 0) builder.set(ModDataComponents.O2, oxygen);
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        Integer value = input.get(ModDataComponents.O2);
        if (value != null) oxygen = Math.max(0, value);
    }
}
