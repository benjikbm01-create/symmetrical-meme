package com.starhaven.client.sky.celestial;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.starhaven.Starhaven;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BiFunction;

/**
 * Stage 7: the light of celestial bodies as small lookup tables (textures built in memory on first use), so the
 * day/night terminator and the atmosphere's glow are evaluated per pixel by a texture lookup instead of being
 * interpolated (or, under shader packs, flattened) vertex colours. Texture coordinates are always interpolated per
 * pixel, in every pipeline; Complementary's {@code gbuffers_skytextured} reads the vertex colour as a {@code flat}
 * varying and ignores the vertex alpha, which is what broke the terminator into a sawtooth of triangles.
 *
 * <ul>
 *   <li>{@link #SHADE}: u = n·sun (−1 … 1 → 0 … 1), v = the body's ambient light (0 … 1); white, alpha = how dark
 *       that point is: {@code (1 − ambient) × (1 − smoothstep(−0.14, 0.24, n·sun))}, the rule the per-vertex light
 *       used before.</li>
 *   <li>{@link #HAZE}: u = n·sun, v = fresnel (0 facing the camera, 1 at the limb); grey level of the lit haze of an
 *       atmosphere, thickest at the limb.</li>
 *   <li>{@link #RIM}: u = fresnel; the sunset-coloured ring an atmosphere shows with the sun behind its planet.</li>
 * </ul>
 * Linear filtering and clamped edges; nothing is drawn from files, so there is nothing to regenerate.
 */
final class SkyLight {

    static final ResourceLocation SHADE = ResourceLocation.fromNamespaceAndPath(Starhaven.MOD_ID, "sky_light/shade");
    static final ResourceLocation HAZE = ResourceLocation.fromNamespaceAndPath(Starhaven.MOD_ID, "sky_light/haze");
    static final ResourceLocation RIM = ResourceLocation.fromNamespaceAndPath(Starhaven.MOD_ID, "sky_light/rim");

    private static final int AMBIENT_ROWS = 32;
    private static final Map<ResourceLocation, DynamicTexture> TABLES = new HashMap<>();

    private SkyLight() {}

    /** Darkness of the night side at an n·sun for a body with this ambient light (0 … 1). */
    static float shade(float nDotSun, float ambient) {
        return (1 - ambient) * (1 - CelestialRenderer.smooth(-0.14f, 0.24f, nDotSun));
    }

    /** The lit haze of an atmosphere at an n·sun and fresnel. */
    static float haze(float nDotSun, float fresnel) {
        float l = CelestialRenderer.smooth(-0.14f, 0.24f, nDotSun);
        float rim = fresnel * fresnel * fresnel;
        return rim * (0.15f + 0.85f * l) * 0.95f + 0.07f * l;
    }

    /** The back-lit ring of an atmosphere at a fresnel. */
    static float rim(float fresnel) {
        return 1.6f * (float) Math.pow(fresnel, 5);
    }

    /** Texture v of the {@link #SHADE} row for an ambient light. */
    static float ambientV(float ambient) {
        return (Mth.clamp(ambient, 0, 1) * (AMBIENT_ROWS - 1) + 0.5f) / AMBIENT_ROWS;
    }

    /**
     * Selects a shader with this table bound (built on first use): position-texture-colour ({@code withColour}) or
     * position-texture, whose vanilla fragment shader keeps alpha below 0.1 (position-texture-colour discards it).
     */
    static void bind(ResourceLocation table, boolean withColour) {
        DynamicTexture t = table(table);
        if (withColour) RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        else RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, t.getId());
    }

    private static DynamicTexture table(ResourceLocation id) {
        DynamicTexture t = TABLES.get(id);
        var manager = Minecraft.getInstance().getTextureManager();
        if (t != null && manager.getTexture(id, null) == t) return t;
        if (id.equals(SHADE)) t = build(512, AMBIENT_ROWS, (x, y) -> {
            float nDotSun = -1 + 2 * (x + 0.5f) / 512;
            float ambient = y / (float) (AMBIENT_ROWS - 1);
            return new float[]{1, shade(nDotSun, ambient)};
        });
        else if (id.equals(HAZE)) t = build(256, 64, (x, y) -> new float[]{haze(-1 + 2 * (x + 0.5f) / 256, y / 63f), 1});
        else t = build(256, 2, (x, y) -> new float[]{rim(x / 255f), 1});
        manager.register(id, t);
        RenderSystem.bindTexture(t.getId());
        t.setFilter(true, false);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GlStateManager._texParameter(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        TABLES.put(id, t);
        return t;
    }

    /** A table: {grey, alpha} per texel, each 0 … 1. */
    private static DynamicTexture build(int w, int h, BiFunction<Integer, Integer, float[]> f) {
        NativeImage img = new NativeImage(NativeImage.Format.RGBA, w, h, false);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                float[] ga = f.apply(x, y);
                int g = Math.round(Mth.clamp(ga[0], 0, 1) * 255), a = Math.round(Mth.clamp(ga[1], 0, 1) * 255);
                img.setPixelRGBA(x, y, a << 24 | g << 16 | g << 8 | g);   // ABGR
            }
        }
        return new DynamicTexture(img);   // uploaded by the constructor
    }
}
