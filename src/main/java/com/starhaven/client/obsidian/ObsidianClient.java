package com.starhaven.client.obsidian;

import com.mojang.blaze3d.systems.RenderSystem;
import com.starhaven.client.creature.CreatureGeometry;
import com.starhaven.client.creature.CreatureRenderers;
import com.starhaven.client.screen.ProcessScreen;
import com.starhaven.client.sky.MoonSky;
import com.starhaven.client.sky.celestial.CelestialRenderer;
import com.starhaven.obsidian.DeepDrill;
import com.starhaven.obsidian.ObsidianBlocks;
import com.starhaven.obsidian.ObsidianContent;
import com.starhaven.obsidian.ObsidianPlanets;
import com.starhaven.obsidian.ObsidianSpecies;
import com.starhaven.obsidian.TempestStorms;
import com.starhaven.world.Planet;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.DimensionRenderingRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Client side of the Obsidian system (Stage 6F). The skies are data profiles ({@code assets/starhaven/skies/<id>.json})
 * drawn by the shared CelestialRenderer; Tempest passes its storm (from the same deterministic schedule as the server,
 * {@link TempestStorms}) so the deck darkens and the profile's lightning flashes. Also: the plants' cutout layer, the six
 * creatures' renderers, the Deep Drill's screen, the storm's suit-HUD interference and the storm's closing fog.
 */
public final class ObsidianClient {

    private ObsidianClient() {}

    public static void init() {
        for (Planet p : ObsidianPlanets.ALL) {
            DimensionRenderingRegistry.registerDimensionEffects(p.dimension().location(),
                p.orbit() ? new MoonSky.Effects() : new StormHaze(p.id(), p == ObsidianPlanets.TEMPEST));
            boolean tempest = p == ObsidianPlanets.TEMPEST;
            DimensionRenderingRegistry.registerSkyRenderer(p.dimension(), c -> CelestialRenderer.render(p.id(), c,
                tempest ? new CelestialRenderer.Conditions(stormNow()) : CelestialRenderer.Conditions.CLEAR));
            DimensionRenderingRegistry.registerCloudRenderer(p.dimension(), c -> {});
            DimensionRenderingRegistry.registerWeatherRenderer(p.dimension(), c -> {});
        }
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), ObsidianBlocks.METAL_LICHEN, ObsidianBlocks.RUSTCAP,
            ObsidianBlocks.WIREWEED, ObsidianBlocks.STORM_GRASS, ObsidianBlocks.STATIC_BLOOM, ObsidianBlocks.ION_REED,
            ObsidianBlocks.PYRE_CAP, ObsidianBlocks.GLASS_THORN, ObsidianBlocks.THERMAL_BLOOM);
        BlockRenderLayerMap.INSTANCE.putBlock(ObsidianBlocks.FULGURITE, RenderType.translucent());

        MenuScreens.register(ObsidianContent.DEEP_DRILL_MENU, ProcessScreen::new);
        ProcessScreen.KEYS.put(ObsidianContent.DEEP_DRILL_MENU, "deep_drill");
        ProcessScreen.STATUS_LISTS.put(ObsidianContent.DEEP_DRILL_MENU, DeepDrill.STATUSES);

        CreatureRenderers.register(ObsidianSpecies.ORE_GRAZER, CreatureGeometry::oreGrazer, ObsidianAnimations.OreGrazer::new,
            CreatureGeometry.ORE_GRAZER_CENTER, 0f, 0.1f, 0.7f, false, List.of());
        CreatureRenderers.register(new CreatureRenderers.Spec(ObsidianSpecies.FERROWING, CreatureRenderers.layer(ObsidianSpecies.FERROWING),
            ObsidianAnimations.Ferrowing::new, CreatureGeometry.FERROWING_CENTER, 0.6f, 0.12f, 0.2f, false, List.of(), 0, 0, 0),
            CreatureGeometry::ferrowing);
        CreatureRenderers.register(ObsidianSpecies.STORM_SKIMMER, CreatureGeometry::stormSkimmer, ObsidianAnimations.StormSkimmer::new,
            CreatureGeometry.STORM_SKIMMER_CENTER, 0.7f, 0.12f, 0.3f, false, List.of());
        CreatureRenderers.register(ObsidianSpecies.COIL_SNAIL, CreatureGeometry::coilSnail, ObsidianAnimations.CoilSnail::new,
            CreatureGeometry.COIL_SNAIL_CENTER, 0f, 0.12f, 0.45f, false, List.of());
        CreatureRenderers.register(ObsidianSpecies.SLAG_BEETLE, CreatureGeometry::slagBeetle, ObsidianAnimations.SlagBeetle::new,
            CreatureGeometry.SLAG_BEETLE_CENTER, 0f, 0.12f, 0.4f, false, List.of());
        CreatureRenderers.register(ObsidianSpecies.EMBER_RAY, CreatureGeometry::emberRay, ObsidianAnimations.EmberRay::new,
            CreatureGeometry.EMBER_RAY_CENTER, 0.6f, 0.08f, 0.6f, false, List.of());

        HudRenderCallback.EVENT.register(ObsidianClient::interference);
    }

    /** Tempest's storm strength right now (0 elsewhere). */
    static float stormNow() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !mc.level.dimension().equals(ObsidianPlanets.TEMPEST_KEY)) return 0;
        return TempestStorms.intensity(mc.level.getGameTime());
    }

    /** Fog of the Obsidian worlds (called by FogRendererMixin). Returns false when it does not apply. */
    public static boolean fog(float far) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return false;
        var dim = mc.level.dimension();
        if (dim.equals(ObsidianPlanets.TEMPEST_KEY)) {
            float storm = stormNow();
            RenderSystem.setShaderFogStart(Mth.lerp(storm, far * 0.7f, 6f));
            RenderSystem.setShaderFogEnd(Mth.lerp(storm, far, Math.min(far, 64f)));
            return true;
        }
        if (dim.equals(ObsidianPlanets.INFERNUM_KEY)) {                  // smoke and heat shimmer
            RenderSystem.setShaderFogStart(Math.min(far, 24f));
            RenderSystem.setShaderFogEnd(Math.min(far, 150f));
            return true;
        }
        return false;
    }

    /**
     * Storm interference on Tempest: while a storm rages and you stand outside (open sky, not in a vehicle), the suit
     * HUD picks up static — thin flickering bands and a label. It never hides the readings themselves.
     */
    static void interference(GuiGraphics g, net.minecraft.client.DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        if (mc.screen instanceof com.starhaven.client.settings.HudEditorScreen) return;   // the HUD is not laid out then
        float storm = stormNow();
        if (storm < 0.05f || mc.player.getVehicle() != null || !mc.level.canSeeSky(mc.player.blockPosition().above())) return;
        long t = mc.level.getGameTime();
        int w = g.guiWidth(), h = g.guiHeight();
        // the label goes under Starhaven's top-centre HUD stack (compass, banners, hint card), never over it
        int top = com.starhaven.client.hud.HudSlots.takeTop(14) + 1;
        if (com.starhaven.client.settings.ClientSettings.reducedMotion()) {
            // Stage 7 accessibility: no flickering static, a steady label on a plate
            Component label = Component.translatable("hud.starhaven.storm_interference");
            int lw = mc.font.width(label);
            g.fill((w - lw) / 2 - 4, top, (w + lw) / 2 + 4, top + 11, 0xE6101C28);
            g.drawString(mc.font, label, (w - lw) / 2, top + 2, 0xFF9FC8FF, false);
            return;
        }
        java.util.Random r = new java.util.Random(t * 31 + 7);
        int bands = 2 + (int) (storm * 6);
        for (int i = 0; i < bands; i++) {
            int y = r.nextInt(h);
            int x0 = r.nextInt(w / 2), x1 = x0 + w / 4 + r.nextInt(w / 2);
            int a = (int) (storm * (25 + r.nextInt(40)));
            g.fill(x0, y, Math.min(w, x1), y + 1, (a << 24) | 0xC8DCFF);
        }
        if ((t / 6) % 5 != 0) {
            Component label = Component.translatable("hud.starhaven.storm_interference");
            int x = (w - mc.font.width(label)) / 2;
            g.drawString(mc.font, label, x, top + 1, 0x9FC8FF | ((int) (140 + 115 * storm) << 24), true);
        }
    }

    /** A thick atmosphere whose fog takes the profile's horizon colour; Tempest's darkens with the storm. */
    static final class StormHaze extends DimensionSpecialEffects {
        private final String profile;
        private final boolean storms;

        StormHaze(String profile, boolean storms) {
            super(Float.NaN, true, SkyType.NORMAL, false, false);
            this.profile = profile;
            this.storms = storms;
        }

        /** No pack clouds either: a foreign shader pack would otherwise draw Overworld clouds here (Stage 7). */
        @Override
        public float getCloudHeight() {
            return com.starhaven.client.compat.ShaderPacks.cloudHeight();
        }

        @Override
        public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
            Minecraft mc = Minecraft.getInstance();
            float tod = mc.level == null ? 0 : mc.level.getTimeOfDay(1f);
            long day = mc.level == null ? 0 : mc.level.getDayTime() / 24000L;
            float[] hz = CelestialRenderer.horizon(profile, tod, day, storms ? stormNow() : 0);
            return new Vec3(hz[0], hz[1], hz[2]);
        }

        @Override
        public boolean isFoggyAt(int x, int y) {
            return false;
        }

        @Override
        public float[] getSunriseColor(float timeOfDay, float partialTicks) {
            return null;
        }
    }
}
