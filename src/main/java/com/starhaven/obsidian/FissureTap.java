package com.starhaven.obsidian;

import com.starhaven.machine.PoweredBlockEntity;
import com.starhaven.power.PowerGrid;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Fissure Tap (Stage 6F, Infernum): strong, location-dependent geothermal power. Standing on a magma fissure, or right
 * beside one, it draws on the heat welling up through the crack: {@link #PER_FISSURE} E/t per fissure block in reach
 * (the 3×3 below it and the four sides at its own level), up to {@link #MAX_FISSURES}. That beats any Geothermal
 * Generator (at most 105 E/t on a hot world) — but only Infernum has fissures, and only on a fissure does it work.
 * Produces nothing while its chunk is unloaded.
 */
public class FissureTap extends PoweredBlockEntity {

    public static final int PER_FISSURE = 90, MAX_FISSURES = 2;

    private long output;
    private int fissures = -1;

    public FissureTap(BlockPos pos, BlockState state) {
        super(ObsidianContent.FISSURE_TAP_BE, pos, state);
    }

    public long output() {
        return output;
    }

    /** Fissure blocks in reach: the 3×3 under it (one and two below) and the four blocks beside it. */
    public static int countFissures(ServerLevel level, BlockPos pos) {
        int n = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-1, -2, -1), pos.offset(1, -1, 1))) {
            if (level.getBlockState(p).is(ObsidianBlocks.MAGMA_FISSURE)) n++;
        }
        for (var d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            if (level.getBlockState(pos.relative(d)).is(ObsidianBlocks.MAGMA_FISSURE)) n++;
        }
        return n;
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        if (fissures < 0 || (level.getGameTime() + pos.asLong()) % 20 == 0) {
            fissures = countFissures(level, pos);
            output = (long) PER_FISSURE * Math.min(MAX_FISSURES, fissures);
            setLit(output > 0);
            if (output > 0) ObsidianContent.awardNear(level, pos, "obsidian_fissure_tap");
        }
    }

    @Override
    public long generate() {
        return output;
    }

    @Override
    public Component statusLine() {
        String key = fissures <= 0 ? "none" : fissures >= MAX_FISSURES ? "max" : "on";
        return Component.translatable("status.starhaven.fissure_tap." + key, output, Math.max(0, fissures))
            .withStyle(output > 0 ? ChatFormatting.GREEN : ChatFormatting.GOLD).append("  ").append(gridLine(grid()));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        com.starhaven.data.DataVersions.write(tag);
    }
}
