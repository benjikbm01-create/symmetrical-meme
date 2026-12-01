package com.starhaven.habitat;

import com.starhaven.registry.ModBlocks;
import com.starhaven.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * Elevator Pads (Stage 5): stand on one and jump to ride up to the next pad in the same column, or sneak to ride down,
 * up to {@link #RANGE} blocks. Built for the Vertical Connector and multi-storey bases; no power, no setup — place two
 * pads above each other with standing room over each. The client only asks; the server checks everything.
 */
public final class Elevators {

    public static final int RANGE = 32, COOLDOWN = 8;
    private static final Map<UUID, Long> LAST = new WeakHashMap<>();

    private Elevators() {}

    /** The pad a player stands on, or null. */
    @Nullable
    public static BlockPos padUnder(ServerPlayer player) {
        BlockPos below = BlockPos.containing(player.getX(), player.getY() - 0.2, player.getZ());
        return player.level().getBlockState(below).is(ModBlocks.HABITAT_ELEVATOR) ? below : null;
    }

    /** The next pad above/below {@code from} with standing room on it, or null. */
    @Nullable
    public static BlockPos next(ServerLevel level, BlockPos from, boolean up, ServerPlayer player) {
        for (int d = 1; d <= RANGE; d++) {
            BlockPos p = from.relative(up ? net.minecraft.core.Direction.UP : net.minecraft.core.Direction.DOWN, d);
            if (!level.isInWorldBounds(p)) return null;
            if (!level.getBlockState(p).is(ModBlocks.HABITAT_ELEVATOR)) continue;
            AABB box = player.getDimensions(net.minecraft.world.entity.Pose.STANDING).makeBoundingBox(net.minecraft.world.phys.Vec3.atBottomCenterOf(p.above()));
            if (level.noCollision(player, box)) return p;
        }
        return null;
    }

    public static void ride(ServerPlayer player, boolean up) {
        if (player.isPassenger() || player.isSpectator()) return;
        long now = player.serverLevel().getGameTime();
        Long last = LAST.get(player.getUUID());
        if (last != null && now - last < COOLDOWN) return;
        BlockPos pad = padUnder(player);
        if (pad == null) return;
        LAST.put(player.getUUID(), now);
        BlockPos to = next(player.serverLevel(), pad, up, player);
        if (to == null) {
            player.displayClientMessage(Component.translatable(up ? "message.starhaven.elevator_none_up" : "message.starhaven.elevator_none_down")
                .withStyle(ChatFormatting.GOLD), true);
            return;
        }
        player.teleportTo(to.getX() + 0.5, to.getY() + 1, to.getZ() + 0.5);
        player.resetFallDistance();
        player.serverLevel().playSound(null, to.above(), ModSounds.HATCH, SoundSource.BLOCKS, 0.5f, up ? 1.6f : 1.2f);
        com.starhaven.guide.Hints.show(player, "elevator");
    }
}
