package com.starhaven.obsidian;

import com.starhaven.creature.CreatureSpawning;
import com.starhaven.guide.Hints;
import com.starhaven.habitat.HabitatManager;
import com.starhaven.survival.Suits;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Infernum's radiant heat (Stage 6F), the hazard beyond the planet-wide HEAT (which Thermal Lining answers): within
 * {@link #REACH} blocks of an open magma fissure or lava, the glare of the molten rock cooks an unprotected suit —
 * 2 damage a second and a warning. The <b>Radiant Heat Shield</b> suit module (a mirrored rhenium-ceramic over-layer)
 * reflects it completely. Inside a habitat or a vehicle nothing reaches you. The HUD warns once a second while it
 * hurts; the PDA explains it.
 */
public final class InfernumHeat {

    public static final String MODULE = "suit_radiant_shield";
    public static final int REACH = 4, REACH_UP = 3;

    private InfernumHeat() {}

    static boolean radiant(BlockState s) {
        return s.is(ObsidianBlocks.MAGMA_FISSURE) || s.getFluidState().is(FluidTags.LAVA);
    }

    /** Whether radiant heat reaches this spot (a fissure or lava within reach). */
    public static boolean radiantAt(ServerLevel level, BlockPos pos) {
        return CreatureSpawning.nearestBlock(level, pos, REACH, REACH_UP, InfernumHeat::radiant) != null;
    }

    public static boolean shielded(ServerPlayer p) {
        return Suits.has(p, MODULE);
    }

    /** Called once a second for each player on Infernum. Returns whether the heat hurt them. */
    static boolean tick(ServerLevel level, ServerPlayer p) {
        if (p.isCreative() || p.isSpectator() || p.getVehicle() != null) return false;
        BlockPos at = p.blockPosition();
        if (HabitatManager.get(level).interiorAt(at.above()) != null) return false;
        if (!radiantAt(level, at)) return false;
        if (shielded(p)) {
            Hints.show(p, "infernum_shielded");
            return false;
        }
        p.hurt(level.damageSources().inFire(), 2.0f);
        p.displayClientMessage(Component.translatable("message.starhaven.infernum_radiant").withStyle(ChatFormatting.RED), true);
        Hints.show(p, "infernum_radiant");
        return true;
    }
}
