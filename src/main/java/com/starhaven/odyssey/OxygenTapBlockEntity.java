package com.starhaven.odyssey;

import com.starhaven.block.MachineBlock;
import com.starhaven.oxygen.OxygenGrid;
import com.starhaven.oxygen.OxygenGrids;
import com.starhaven.oxygen.OxygenNode;
import com.starhaven.space.SpaceData;
import com.starhaven.space.VesselRecord;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Ship oxygen tap: the Odyssey's breathing-air reservoir as a storage tank on the interior oxygen network it touches.
 * Oxygen generators on that network (fed water and power) push their output into the ship's air; refill stations,
 * distributors and docking ports on it draw from the ship's air. With "fill tanks" switched on (right-click), it also
 * moves ship air into the network's ordinary storage tanks. Every unit is moved, never made: at most {@link #RATE}
 * O₂ a second either way.
 */
public class OxygenTapBlockEntity extends BlockEntity implements OxygenNode, MachineBlock.TickingMachine {

    public static final int RATE = 200;

    private boolean fillTanks;
    private long second = Long.MIN_VALUE;
    private int movedIn, movedOut, lastIn, lastOut;

    public OxygenTapBlockEntity(BlockPos pos, BlockState state) {
        super(OdysseyBlocks.OXYGEN_TAP_BE, pos, state);
    }

    @Nullable
    private VesselRecord ship() {
        return level instanceof ServerLevel s ? Odysseys.at(s, worldPosition) : null;
    }

    private void roll() {
        long now = level == null ? 0 : level.getGameTime() / 20;
        if (now != second) {
            lastIn = movedIn;
            lastOut = movedOut;
            movedIn = movedOut = 0;
            second = now;
        }
    }

    @Override
    public int o2Stored() {
        VesselRecord v = ship();
        return v == null ? 0 : v.oxygen;
    }

    @Override
    public int o2Capacity() {
        VesselRecord v = ship();
        return v == null ? 0 : v.oxygenCapacity();
    }

    @Override
    public int o2Take(int amount) {
        VesselRecord v = ship();
        if (v == null || amount <= 0) return 0;
        roll();
        int t = outOf(v, amount, RATE - movedOut);
        movedOut += t;
        return t;
    }

    @Override
    public int o2Put(int amount) {
        VesselRecord v = ship();
        if (v == null || amount <= 0) return 0;
        roll();
        int a = into(v, amount, RATE - movedIn);
        movedIn += a;
        return a;
    }

    /** Network oxygen into the ship's air: at most {@code allowance} and the reservoir's room. Returns what moved. */
    public static int into(VesselRecord v, int amount, int allowance) {
        int a = Math.max(0, Math.min(Math.min(amount, v.oxygenCapacity() - v.oxygen), allowance));
        v.oxygen += a;
        return a;
    }

    /** The ship's air out to the network: at most {@code allowance} and what there is. Returns what moved. */
    public static int outOf(VesselRecord v, int amount, int allowance) {
        int t = Math.max(0, Math.min(Math.min(amount, v.oxygen), allowance));
        v.oxygen -= t;
        return t;
    }

    @Override
    public void serverTick(ServerLevel level, BlockPos pos, BlockState state) {
        if ((level.getGameTime() + pos.asLong()) % 20 != 0) return;
        roll();
        OxygenGrid grid = OxygenGrids.of(level).gridAt(level, pos);
        grid.beginTick(level.getGameTime());
        VesselRecord v = ship();
        if (fillTanks && v != null) {
            // ship air into the network's ordinary tanks (not into producers, not back into a tap)
            for (BlockPos p : grid.nodes()) {
                if (p.equals(pos) || !(level.getBlockEntity(p) instanceof OxygenNode tank) || tank instanceof OxygenTapBlockEntity
                    || tank.o2Producer() || tank.o2Capacity() <= 0) continue;
                int room = tank.o2Capacity() - tank.o2Stored();
                if (room <= 0) continue;
                int taken = o2Take(room);
                if (taken <= 0) break;
                int accepted = tank.o2Put(taken);
                if (accepted < taken) o2Put(taken - accepted);   // what did not fit goes straight back
            }
        }
        boolean lit = lastIn + lastOut > 0;
        if (state.getValue(MachineBlock.LIT) != lit) level.setBlock(pos, state.setValue(MachineBlock.LIT, lit), 3);
        if (lastIn + lastOut > 0 && v != null) SpaceData.get(level.getServer()).touch();
    }

    /** Right-click: switch "fill tanks" and show the tap's status. */
    public void use(ServerPlayer player) {
        VesselRecord v = ship();
        if (v != null && player.isSecondaryUseActive()) {
            if (!Odysseys.role(v, player.getUUID()).canModify()) {
                player.displayClientMessage(Component.translatable("odyssey.starhaven.crew_only").withStyle(ChatFormatting.GOLD), true);
                return;
            }
            fillTanks = !fillTanks;
            setChanged();
            // Stage 7J: watching clients see the valve wheel turn
            if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
            player.displayClientMessage(Component.translatable(fillTanks ? "status.starhaven.oxygen_tap_fill_on" : "status.starhaven.oxygen_tap_fill_off")
                .withStyle(ChatFormatting.AQUA), false);
        }
        player.displayClientMessage(statusLine(), false);
    }

    public boolean fillTanks() {
        return fillTanks;
    }

    /** What moved out of / into the ship in the last complete tick (power) or second (oxygen). */
    public int lastOut() {
        return lastOut;
    }

    public int lastIn() {
        return lastIn;
    }

    @Override
    public Component statusLine() {
        VesselRecord v = ship();
        if (v == null) return Component.translatable("status.starhaven.tap_no_ship").withStyle(ChatFormatting.GOLD);
        return Component.translatable("status.starhaven.oxygen_tap", String.format("%,d", v.oxygen), String.format("%,d", v.oxygenCapacity()),
            lastOut, lastIn, RATE, Component.translatable(fillTanks ? "status.starhaven.on" : "status.starhaven.off")).withStyle(ChatFormatting.AQUA);
    }

    /** Stage 7J: the "fill tanks" switch goes to clients (the valve wheel); sent when it is switched. */
    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("FillTanks", fillTanks);
        return tag;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("FillTanks", fillTanks);
        com.starhaven.data.DataVersions.write(tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        fillTanks = tag.getBoolean("FillTanks");
    }
}
