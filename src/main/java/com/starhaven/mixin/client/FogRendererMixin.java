package com.starhaven.mixin.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.starhaven.mars.ClientWeatherView;
import com.starhaven.world.Planets;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.material.FogType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mars haze: only the most distant terrain fades into the dusty horizon; in a dust storm visibility closes in to ~20 blocks at the
 * peak (and opens again as it clears).
 */
@Mixin(FogRenderer.class)
public abstract class FogRendererMixin {

    @Inject(method = "setupFog", at = @At("TAIL"))
    private static void starhaven$marsFog(Camera camera, FogRenderer.FogMode mode, float far, boolean thick, float partialTick, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mode != FogRenderer.FogMode.FOG_TERRAIN || camera.getFluidInCamera() != FogType.NONE) return;
        // Stage 4: Venus' thick amber overcast and Titan's orange haze close the view in
        if (mc.level.dimension().equals(Planets.VENUS_KEY)) {
            RenderSystem.setShaderFogStart(Math.min(far, 8f));
            RenderSystem.setShaderFogEnd(Math.min(far, 72f));
            return;
        }
        if (mc.level.dimension().equals(Planets.TITAN_KEY)) {
            RenderSystem.setShaderFogStart(Math.min(far, 16f));
            RenderSystem.setShaderFogEnd(Math.min(far, 120f));
            return;
        }
        if (com.starhaven.client.obsidian.ObsidianClient.fog(far)) return;   // Stage 6F: Tempest's storms, Infernum's smoke
        if (!mc.level.dimension().equals(Planets.MARS_KEY)) return;
        float storm = ClientWeatherView.intensity();
        // clear weather: only a light haze in the last quarter of the view distance; a storm closes in to ~22 blocks
        float end = Mth.lerp(storm, far, Math.min(far, 22f));
        float start = Mth.lerp(storm, far * 0.75f, 3f);
        RenderSystem.setShaderFogStart(start);
        RenderSystem.setShaderFogEnd(end);
    }
}
