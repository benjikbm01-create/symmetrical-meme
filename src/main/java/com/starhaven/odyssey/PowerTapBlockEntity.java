package com.starhaven.odyssey;

import com.starhaven.machine.PoweredBlockEntity;
import com.starhaven.power.PowerGrid;
import com.starhaven.space.SpaceData;
import com.starhaven.space.VesselRecord;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Ship power tap: the Odyssey's battery as a battery on the interior power grid it touches. Machines on that grid draw
 * the ship's energy when the grid's own generation runs short, and whatever the grid's generators make beyond its use
 * charges the ship. Nothing is made here: every unit taken from the record goes into the grid and every unit put into
 * the record came out of the grid's pool. At most {@link #RATE} E/t either way per tap.
 */
public class PowerTapBlockEntity extends PoweredBlockEntity {

    public static final int RATE = 400;

    private long tick = Long.MIN_VALUE;
    private long movedIn, movedOut, lastIn, lastOut;

    public PowerTapBlockEntity(BlockPos pos, BlockState state) {
        super(OdysseyBlocks.POWER_TAP_BE, pos, state);
    }

    @Nullable
    private VesselRecord ship() {
        return level instanceof ServerLevel s ? Odysseys.at(s, worldPosition) : null;
    }

    private void roll() {
        long now = level == null ? 0 : level.getGameTime();
        if (now != tick) {
            lastIn = movedIn;
            lastOut = movedOut;
            movedIn = movedOut = 0;
            tick = now;
        }
    }

    @Override
    public long stored() {
        VesselRecord v = ship();
        return v == null ? 0 : v.energy;
    }

    @Override
    public long capacity() {
        VesselRecord v = ship();
        return v == null ? 0 : v.stats().energyCapacity();
    }

    @Override
    public long charge(long amount) {
        VesselRecord v = ship();
        if (v == null || amount <= 0) return 0;
        roll();
        long put = into(v, amount, RATE - movedIn);
        movedIn += put;
        return put;
    }

    @Override
    public long discharge(long amount) {
        VesselRecord v = ship();
        if (v == null || amount <= 0) return 0;
        roll();
        long take = outOf(v, amount, RATE - movedOut);
        movedOut += take;
        return take;
    }

    /** Grid surplus into the ship's battery: at most {@code allowance} and the battery's room. Returns what moved. */
    public static long into(VesselRecord v, long amount, long allowance) {
        long room = v.stats().energyCapacity() - (long) v.energy;
        long put = Math.max(0, Math.min(Math.min(amount, room), allowance));
        v.energy += (int) put;
        return put;
    }

    /** The ship's battery out to the grid: at most {@code allowance} and what is stored. Returns what moved. */
    public static long outOf(VesselRecord v, long amount, long allowance) {
        long take = Math.max(0, Math.min(Math.min(amount, v.energy), allowance));
        v.energy -= (int) take;
        return take;
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        roll();
        if ((level.getGameTime() + pos.asLong()) % 20 == 0) {
            setLit(lastIn + lastOut > 0);
            if (lastIn + lastOut > 0) SpaceData.get(level.getServer()).touch();
        }
    }

    /** What moved out of / into the ship in the last complete tick (power) or second (oxygen). */
    public long lastOut() {
        return lastOut;
    }

    public long lastIn() {
        return lastIn;
    }

    @Override
    public Component statusLine() {
        VesselRecord v = ship();
        if (v == null) return Component.translatable("status.starhaven.tap_no_ship").withStyle(ChatFormatting.GOLD);
        return Component.translatable("status.starhaven.power_tap", String.format("%,d", v.energy), String.format("%,d", v.stats().energyCapacity()),
            lastOut, lastIn, RATE).withStyle(ChatFormatting.AQUA);
    }
}
