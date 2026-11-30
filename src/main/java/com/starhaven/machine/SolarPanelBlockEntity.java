package com.starhaven.machine;

import com.starhaven.power.PowerGrid;
import com.starhaven.registry.ModBlockEntities;
import com.starhaven.world.Planets;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** 10 E/t in full sunlight on Earth, 15 E/t on the Moon (no air in the way); nothing at night or under a roof. */
public class SolarPanelBlockEntity extends PoweredBlockEntity {

    public static final int EARTH_OUTPUT = 10;
    private long output;

    public SolarPanelBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SOLAR_PANEL, pos, state);
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        if ((level.getGameTime() + pos.asLong()) % 20 == 0) {
            boolean sun = level.isDay() && level.canSeeSky(pos.above());
            output = sun ? (long) EARTH_OUTPUT * Planets.sunlight(level) / 100 : 0;
        }
    }

    @Override
    public long generate() {
        return output;
    }

    @Override
    public Component statusLine() {
        Component state = output > 0 ? Component.translatable("status.starhaven.solar.on", output).withStyle(ChatFormatting.GREEN)
            : Component.translatable(level.isDay() ? "status.starhaven.solar.shaded" : "status.starhaven.solar.night").withStyle(ChatFormatting.GOLD);
        return Component.empty().append(state).append("  ").append(gridLine(grid()));
    }
}
