package com.starhaven.client.sky;

import com.starhaven.client.sky.celestial.CelestialRenderer;
import net.fabricmc.fabric.api.client.rendering.v1.DimensionRenderingRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;

/**
 * Stage 5: the Overworld sky, drawn from the {@code overworld} sky profile — a lit Moon showing vanilla's real phase,
 * a faint Milky Way and nebulae on clear nights, Mars and Jupiter as wandering lights, and a soft sunset glow. Vanilla
 * clouds and rain stay; rain and thunder grey the dome out. Off with {@code client.overworld_sky=0}; when a shader pack
 * draws its own sky it simply paints over this.
 */
public final class OverworldSky {

    private OverworldSky() {}

    public static void init() {
        if (com.starhaven.config.StarhavenConfig.OVERWORLD_SKY.get() == 0) return;
        DimensionRenderingRegistry.registerSkyRenderer(Level.OVERWORLD, ctx -> {
            var level = Minecraft.getInstance().level;
            float partial = ctx.tickCounter().getGameTimeDeltaPartialTick(true);
            float storm = level == null ? 0 : Math.min(1, level.getRainLevel(partial) * 0.75f + level.getThunderLevel(partial) * 0.25f);
            CelestialRenderer.render("overworld", ctx, new CelestialRenderer.Conditions(storm));
        });
    }
}
