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

    private final int multiplier;

    public SolarPanelBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.SOLAR_PANEL, pos, state, 1);
    }

    protected SolarPanelBlockEntity(net.minecraft.world.level.block.entity.BlockEntityType<?> type, BlockPos pos, BlockState state, int multiplier) {
        super(type, pos, state);
        this.multiplier = multiplier;
    }

    /** Advanced Solar Panel: photonic-crystal cells, twice the output. */
    public static SolarPanelBlockEntity advanced(BlockPos pos, BlockState state) {
        return new SolarPanelBlockEntity(ModBlockEntities.ADVANCED_SOLAR_PANEL, pos, state, 2);
    }

    @Override
    protected void tick(ServerLevel level, BlockPos pos, BlockState state, PowerGrid grid) {
        if ((level.getGameTime() + pos.asLong()) % 20 == 0) {
            boolean sun = Planets.sunlit(level) && level.canSeeSky(pos.above());
            // Mars: 65 % of Earth's sunlight, and a dust storm takes up to four fifths of what is left.
            output = sun ? (long) (EARTH_OUTPUT * multiplier * Planets.sunlight(level) / 100.0 * com.starhaven.mars.MarsWeather.solarFactor(level)
                * com.starhaven.environment.EnvironmentEvents.solarFactor(level)) : 0;   // 7H: a solar flare trips the arrays
        }
    }

    @Override
    public long generate() {
        return output;
    }

    @Override
    public Component statusLine() {
        Component state = output > 0 ? Component.translatable("status.starhaven.solar.on", output).withStyle(ChatFormatting.GREEN)
            : Component.translatable(Planets.sunlit(level) ? "status.starhaven.solar.shaded" : "status.starhaven.solar.night").withStyle(ChatFormatting.GOLD);
        return Component.empty().append(state).append("  ").append(gridLine(grid()));
    }
}
