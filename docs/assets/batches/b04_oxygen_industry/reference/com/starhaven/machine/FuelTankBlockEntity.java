package com.starhaven.machine;

import com.starhaven.block.FuelTankBlock;
import com.starhaven.registry.ModBlockEntities;
import com.starhaven.registry.ModDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** A Fuel Storage Tank: stores rocket fuel for docking ports (and keeps it on the item when broken). */
public class FuelTankBlockEntity extends BlockEntity {

    public static final int CAPACITY = 4_000;

    private int fuel;

    public FuelTankBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FUEL_TANK, pos, state);
    }

    public int fuel() {
        return fuel;
    }

    public int room() {
        return CAPACITY - fuel;
    }

    /** Adds up to {@code amount}; returns what was accepted. */
    public int add(int amount) {
        int a = Math.max(0, Math.min(amount, room()));
        if (a > 0) set(fuel + a);
        return a;
    }

    /** Removes up to {@code amount}; returns what was removed. */
    public int take(int amount) {
        int t = Math.max(0, Math.min(amount, fuel));
        if (t > 0) set(fuel - t);
        return t;
    }

    private void set(int value) {
        fuel = value;
        setChanged();
        if (level != null && !level.isClientSide()) {
            BlockState state = getBlockState();
            int lvl = fuel == 0 ? 0 : Math.max(1, Math.min(4, (fuel * 4 + CAPACITY - 1) / CAPACITY));
            if (state.hasProperty(FuelTankBlock.LEVEL) && state.getValue(FuelTankBlock.LEVEL) != lvl) {
                level.setBlock(worldPosition, state.setValue(FuelTankBlock.LEVEL, lvl), 3);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Fuel", fuel);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        fuel = Math.max(0, Math.min(CAPACITY, tag.getInt("Fuel")));
    }

    @Override
    protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        if (fuel > 0) builder.set(ModDataComponents.FUEL, fuel);
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        Integer value = input.get(ModDataComponents.FUEL);
        if (value != null) fuel = Math.max(0, Math.min(CAPACITY, value));
    }
}
