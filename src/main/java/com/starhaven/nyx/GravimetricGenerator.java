package com.starhaven.nyx;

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
 * Gravimetric Generator (Stage 6G): Umbra's power answer, where the dim star gives solar panels little and there is no
 * air for wind. Inside a gravity well's zone (see {@link GravityWells}) its proof masses swing in the well's tidal flux:
 * a steady {@value #OUTPUT} E/t, the closer to the core the steadier (−{@value #FALLOFF} E/t per block of height above
 * the core, never below {@value #MIN_OUTPUT}). Outside a well, or off Umbra, it produces nothing and says why. Like
 * every environment generator it produces nothing while its chunk is unloaded.
 */
public class GravimetricGenerator extends PoweredBlockEntity {

    public static final int OUTPUT = 45, FALLOFF = 1, MIN_OUTPUT = 20;

    private long output;
    private String status = "starting";
    private int detail;

    public GravimetricGenerator(BlockPos pos, BlockState state) {
        super(NyxContent.GRAVIMETRIC_GENERATOR_BE, pos, state);
    }

    /** Output for a generator {@code height} blocks above the core of the well it stands in. */
    public static long outputAt(int height) {
        return Math.max(MIN_OUTPUT, OUTPUT - FALLOFF * Math.max(0, height));
    }

    public long output() {
        return output;
    }

    public String status() {
        return status;
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        if ((level.getGameTime() + pos.asLong()) % 20 == 0) {
            if (!GravityWells.active(level.dimension())) {
                set(0, "grav_inert", 0);
            } else {
                BlockPos core = GravityWells.wellAt(level, pos.getCenter());
                if (core == null) {
                    set(0, "grav_none", 0);
                } else {
                    int h = pos.getY() - core.getY() - 1;
                    set(outputAt(h), "grav_on", h);
                }
            }
            setLit(output > 0);
        }
    }

    private void set(long out, String status, int detail) {
        this.output = out;
        this.status = status;
        this.detail = detail;
    }

    @Override
    public long generate() {
        return output;
    }

    @Override
    public Component statusLine() {
        Component line = Component.translatable("status.starhaven.env_gen." + status, output, detail)
            .withStyle(output > 0 ? ChatFormatting.GREEN : ChatFormatting.GOLD);
        return Component.empty().append(line).append("  ").append(gridLine(grid()));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        com.starhaven.data.DataVersions.write(tag);
    }
}
