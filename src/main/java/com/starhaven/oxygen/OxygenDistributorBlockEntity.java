package com.starhaven.oxygen;

import com.starhaven.config.StarhavenConfig;
import com.starhaven.habitat.HabitatManager;
import com.starhaven.habitat.HabitatModule;
import com.starhaven.machine.PoweredBlockEntity;
import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModBlockEntities;
import com.starhaven.survival.Oxygen;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Oxygen Distributor: the only way air gets into a habitat. Placed inside (or in the wall of) a habitat on an oxygen
 * network, it releases up to 40 O₂ a second from the network into the habitat's air until the habitat is full. A
 * sealed room alone holds no air: without a distributor (and something feeding it) a new habitat stays a vacuum.
 * Valves close while the habitat is breached or venting, so the network is not emptied into space. Needs 4 E/t while it
 * serves a habitat (none outside one).
 */
public class OxygenDistributorBlockEntity extends PoweredBlockEntity implements OxygenNode {

    public static final int POWER_PER_TICK = 4;

    public enum Status { FILLING, STABLE, NO_SUPPLY, NO_POWER, SEALED_BREACH, NOT_IN_HABITAT }

    private Status status = Status.NOT_IN_HABITAT;
    private int air, airCapacity, occupants, network, lastRelease;
    // client-side fan state (OxygenDistributorRenderer integrates the angle from the synced lit state; never read on the
    // server, never saved)
    public float fanAngle, fanSpeed;
    public double fanTime = -1;

    public OxygenDistributorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.OXYGEN_DISTRIBUTOR, pos, state);
    }

    @Nullable
    public static HabitatModule habitatFor(HabitatManager habitats, BlockPos pos) {
        HabitatModule m = habitats.interiorAt(pos);
        if (m != null) return m;
        for (Direction d : Direction.values()) {
            m = habitats.interiorAt(pos.relative(d));
            if (m != null) return m;
        }
        return null;
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        OxygenGrid o2 = OxygenGrids.of(level).gridAt(level, pos);
        o2.beginTick(level.getGameTime());
        boolean powered = grid.canDraw(POWER_PER_TICK);
        // no habitat to serve (last second): the valves are closed and the fans off, so nothing is drawn
        if (powered && status != Status.NOT_IN_HABITAT) grid.draw(POWER_PER_TICK);
        if ((level.getGameTime() + pos.asLong()) % 20 != 0) return;
        HabitatManager habitats = HabitatManager.get(level);
        HabitatModule module = habitatFor(habitats, pos);
        network = o2.stored();
        lastRelease = 0;
        if (module == null) {
            status = Status.NOT_IN_HABITAT;
            air = airCapacity = occupants = 0;
        } else {
            List<HabitatModule> habitat = habitats.habitat(module);
            air = habitats.oxygen(habitat);
            airCapacity = habitats.airCapacity(habitat);
            occupants = habitats.occupants(level, habitat);
            HabitatManager.Status hs = habitats.status(level, module);
            if (hs == HabitatManager.Status.BREACH || hs == HabitatManager.Status.VENTING || hs == HabitatManager.Status.UNSEALED) {
                status = Status.SEALED_BREACH;
            } else if (!powered) {
                status = Status.NO_POWER;
            } else if (air >= airCapacity) {
                status = Status.STABLE;
            } else {
                int want = Math.min(StarhavenConfig.DISTRIBUTOR_RATE.get(), airCapacity - air);
                int taken = o2.draw(want);
                int accepted = taken > 0 ? habitats.addOxygen(habitat, taken) : 0;
                if (accepted < taken) o2.give(taken - accepted);
                lastRelease = accepted;
                air += accepted;
                status = accepted > 0 ? Status.FILLING : Status.NO_SUPPLY;
            }
        }
        setLit(status == Status.FILLING || status == Status.STABLE);
        if (status == Status.FILLING || status == Status.STABLE) com.starhaven.advancement.Milestones.lifeSupport(level, pos, "ls_distributor");
    }

    public Status status() {
        return status;
    }

    @Override public int o2Stored() { return 0; }
    @Override public int o2Capacity() { return 0; }
    @Override public int o2Take(int amount) { return 0; }
    @Override public int o2Put(int amount) { return 0; }

    /** Two lines: what the distributor is doing, then the habitat's air budget. */
    @Override
    public Component statusLine() {
        ChatFormatting colour = status == Status.FILLING || status == Status.STABLE ? ChatFormatting.GREEN : ChatFormatting.GOLD;
        MutableComponent line = Component.translatable("status.starhaven.distributor." + status.name().toLowerCase(), lastRelease).withStyle(colour);
        if (airCapacity > 0) {
            int pct = (int) Math.round(100.0 * air / airCapacity);
            // how long the air lasts for the people inside, counting what the network can still send
            String lasts = occupants == 0 ? "-" : Oxygen.time((air + network) / Math.max(1, occupants));
            line.append(Component.literal("  ")).append(Component.translatable("status.starhaven.distributor.air",
                String.format("%,d", air), String.format("%,d", airCapacity), pct, occupants, String.format("%,d", network), lasts)
                .withStyle(ChatFormatting.AQUA));
        }
        return line;
    }
}
