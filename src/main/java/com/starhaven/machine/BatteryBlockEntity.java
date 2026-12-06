package com.starhaven.machine;

import com.starhaven.block.BatteryBlock;
import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** Stores 40,000 E for the night. Keeps its charge when broken (on the item). */
public class BatteryBlockEntity extends PoweredBlockEntity {

    public static final long CAPACITY = 40_000;
    /** Battery Bank: three times a Battery's cells plus titanium casing. */
    public static final long BANK_CAPACITY = 120_000;
    private final long capacity;
    private long stored;
    /** Stage 7J: energy moving in (+1), out (-1) or still (0) over the last second; sent to clients when it changes. */
    private int flow;
    private long lastStored = -1;

    public BatteryBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.BATTERY, pos, state, CAPACITY);
    }

    protected BatteryBlockEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type, BlockPos pos, BlockState state, long capacity) {
        super(type, pos, state);
        this.capacity = capacity;
    }

    public static BatteryBlockEntity bank(BlockPos pos, BlockState state) {
        return new BatteryBlockEntity(ModBlockEntities.BATTERY_BANK, pos, state, BANK_CAPACITY);
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        if ((level.getGameTime() + pos.asLong()) % 20 != 0) return;
        int charge = (int) Math.min(4, (stored * 4 + capacity / 2) / capacity);
        if (stored > 0 && charge == 0) charge = 1;
        if (state.getValue(BatteryBlock.CHARGE) != charge) level.setBlock(pos, state.setValue(BatteryBlock.CHARGE, charge), 3);
        int f = lastStored < 0 ? 0 : Long.compare(stored, lastStored);
        lastStored = stored;
        if (f != flow) {
            flow = f;
            level.sendBlockUpdated(pos, state, state, net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        }
    }

    /** +1 charging, -1 discharging, 0 still (over the last second; on clients from the update tag). */
    public int flow() {
        return flow;
    }

    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putLong("Stored", stored);
        tag.putInt("Flow", flow);
        return tag;
    }

    @Override public long stored() { return stored; }
    @Override public long capacity() { return capacity; }

    @Override
    public long charge(long amount) {
        long add = Math.min(amount, capacity - stored);
        if (add > 0) { stored += add; setChanged(); }
        return add;
    }

    @Override
    public long discharge(long amount) {
        long take = Math.min(amount, stored);
        if (take > 0) { stored -= take; setChanged(); }
        return take;
    }

    public void setStored(long value) {
        stored = Math.max(0, Math.min(capacity, value));
        setChanged();
    }

    @Override
    public Component statusLine() {
        return Component.translatable("status.starhaven.battery", String.format("%,d", stored), String.format("%,d", capacity))
            .withStyle(ChatFormatting.AQUA).append("  ").append(gridLine(grid()));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putLong("Stored", stored);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        stored = tag.getLong("Stored");
        flow = tag.getInt("Flow");           // only in update tags (never saved: a loaded battery starts still)
    }

    @Override
    protected void collectImplicitComponents(net.minecraft.core.component.DataComponentMap.Builder builder) {
        super.collectImplicitComponents(builder);
        builder.set(com.starhaven.registry.ModDataComponents.ENERGY, stored);
    }

    @Override
    protected void applyImplicitComponents(DataComponentInput input) {
        super.applyImplicitComponents(input);
        Long value = input.get(com.starhaven.registry.ModDataComponents.ENERGY);
        if (value != null) stored = value;
    }
}
