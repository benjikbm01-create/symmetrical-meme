package com.starhaven.construction;

import com.starhaven.block.MachineBlock;
import com.starhaven.habitat.HabitatManager;
import com.starhaven.habitat.HabitatModule;
import com.starhaven.habitat.RoomScan;
import com.starhaven.habitat.Rooms;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

import java.util.List;

/**
 * Atmosphere Controller (Stage 7H): mounted in the wall of a hand-built room, facing in. It keeps the room's shape
 * ({@link Rooms}): it looks again every {@value #PERIOD} ticks, and at once when a hull block, window or hatch of the
 * room changes. Its lamp is lit while the room is closed. It makes no air: an Oxygen Distributor fills the room as it
 * fills any habitat. It works only while loaded, like every machine (the room keeps its last shape meanwhile).
 */
public class AtmosphereControllerBlockEntity extends BlockEntity implements MachineBlock.TickingMachine {

    public static final int PERIOD = 40;

    private int module = -1;
    private boolean poke = true;
    private int clock;
    private Rooms.Check last;

    public AtmosphereControllerBlockEntity(BlockPos pos, BlockState state) {
        super(ConstructionContent.ATMOSPHERE_CONTROLLER_BE, pos, state);
    }

    /** Look again on the next tick (a wall, window or hatch of the room changed). */
    public void poke() {
        poke = true;
    }

    public int module() {
        return module;
    }

    public Rooms.Check last() {
        return last;
    }

    @Override
    public void serverTick(ServerLevel level, BlockPos pos, BlockState state) {
        if (!poke && ++clock % PERIOD != 0) return;
        poke = false;
        check(level);
    }

    /** Checks the room now (also used by the screen and the tests). */
    public Rooms.Check check(ServerLevel level) {
        BlockState state = getBlockState();
        last = Rooms.check(level, worldPosition, state.getValue(MachineBlock.FACING), module);
        if (last.module() != module) {
            module = last.module();
            setChanged();
        }
        boolean lit = last.kind() == RoomScan.Kind.SEALED;
        if (state.getValue(MachineBlock.LIT) != lit) level.setBlock(worldPosition, state.setValue(MachineBlock.LIT, lit), 3);
        return last;
    }

    /** The room this controller keeps, or null. */
    public HabitatModule room(ServerLevel level) {
        return Rooms.of(level, module, worldPosition);
    }

    /** Shows one player the way the air escapes: a trail of orange motes to the gap, and a puff at the gap. */
    public void showLeak(ServerPlayer player) {
        if (last == null || last.path().isEmpty()) return;
        ServerLevel level = player.serverLevel();
        DustParticleOptions dust = new DustParticleOptions(new Vector3f(1.0f, 0.55f, 0.15f), 1.2f);
        List<BlockPos> path = last.path();
        for (BlockPos p : path) level.sendParticles(player, dust, true, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 2, 0.1, 0.1, 0.1, 0);
        BlockPos leak = last.leak();
        if (leak != null) {
            level.sendParticles(player, ParticleTypes.CLOUD, true, leak.getX() + 0.5, leak.getY() + 0.5, leak.getZ() + 0.5, 12, 0.2, 0.2, 0.2, 0.02);
        }
    }

    @Override
    public Component statusLine() {
        if (last == null) return Component.translatable("status.starhaven.room.checking").withStyle(ChatFormatting.GRAY);
        return switch (last.kind()) {
            case SEALED -> {
                if (!(level instanceof ServerLevel server)) yield Component.empty();
                HabitatModule m = room(server);
                if (m == null) yield Component.translatable("status.starhaven.room.checking");
                HabitatManager manager = HabitatManager.get(server);
                if (m.room().problem() != null) {
                    yield Component.translatable("status.starhaven.room." + m.room().problem()).withStyle(ChatFormatting.GOLD);
                }
                var habitat = manager.habitat(m);
                yield Component.translatable("status.starhaven.room.sealed", m.room().volume(),
                    String.format("%,d", manager.oxygen(habitat)), String.format("%,d", manager.airCapacity(habitat)),
                    Component.translatable("habitat.starhaven.status." + manager.status(server, m).name().toLowerCase()))
                    .withStyle(ChatFormatting.GREEN);
            }
            case OPEN -> last.leak() == null ? Component.translatable("status.starhaven.room.open_far").withStyle(ChatFormatting.GOLD)
                : Component.translatable("status.starhaven.room.open", last.leak().getX(), last.leak().getY(), last.leak().getZ())
                .withStyle(ChatFormatting.GOLD);
            case TOO_SMALL -> Component.translatable("status.starhaven.room.too_small").withStyle(ChatFormatting.GOLD);
            case BLOCKED -> Component.translatable("status.starhaven.room.blocked").withStyle(ChatFormatting.GOLD);
            case UNLOADED -> Component.translatable("status.starhaven.room.unloaded").withStyle(ChatFormatting.GRAY);
            case VESSEL -> Component.translatable("status.starhaven.room.vessel").withStyle(ChatFormatting.GRAY);
        };
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Room", module);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        module = tag.contains("Room") ? tag.getInt("Room") : -1;
    }
}
