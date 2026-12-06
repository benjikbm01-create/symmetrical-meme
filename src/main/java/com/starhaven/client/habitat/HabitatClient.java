package com.starhaven.client.habitat;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.starhaven.construction.ConstructionBlocks;
import com.starhaven.construction.ConstructionContent;
import com.starhaven.construction.DisplayCaseBlock;
import com.starhaven.environment.EnvironmentEvents;
import com.starhaven.odyssey.OdysseyDecor;
import com.starhaven.odyssey.OdysseyLook;
import com.starhaven.world.Planets;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.minecraft.core.BlockPos;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Stage 7H client side: render layers of the glass blocks, the Display Case's turning item, and the environmental
 * event banner (solar flare / meteor shower: a countdown during the warning, a red strip while it lasts).
 */
public final class HabitatClient {

    /** The banner the server last sent: event key ("" = none), phase (1 warning, 2 active), seconds left then. */
    static String bannerKind = "";
    static int bannerPhase, bannerSeconds;
    static long bannerAt;
    /** The Odyssey the player is aboard: its cell and look (-1 = not aboard an Odyssey); read by the chunk builders. */
    static volatile int lookCell = Integer.MIN_VALUE, look;

    private HabitatClient() {}

    public static void init() {
        BlockRenderLayerMap.INSTANCE.putBlock(ConstructionBlocks.PRESSURE_WINDOW, RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(ConstructionBlocks.AIRLOCK_HATCH, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ConstructionBlocks.DISPLAY_CASE, RenderType.translucent());
        BlockRenderLayerMap.INSTANCE.putBlock(ConstructionBlocks.SCIENCE_DESK, RenderType.cutout());
        BlockRenderLayerMap.INSTANCE.putBlock(ConstructionBlocks.ATMOSPHERE_CONTROLLER, RenderType.cutout());
        BlockEntityRenderers.register(ConstructionContent.DISPLAY_CASE_BE, CaseRenderer::new);
        ClientPlayNetworking.registerGlobalReceiver(EnvironmentEvents.Banner.TYPE, (payload, context) -> context.client().execute(() -> {
            bannerKind = payload.kind();
            bannerPhase = payload.phase();
            bannerSeconds = payload.seconds();
            bannerAt = System.currentTimeMillis();
        }));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> bannerKind = "");
        // Stage 7H §75: the Odyssey's light colours by zone (the owner's choice, synced with the vessel status)
        ColorProviderRegistry.BLOCK.register((state, world, pos, tint) -> {
            if (pos == null || lookCell == Integer.MIN_VALUE || Math.floorDiv(pos.getX(), 128) != lookCell) return 0xFFFFFF;
            BlockPos l = com.starhaven.client.audio.AudioHooks.local(pos);
            return OdysseyLook.tint(look, l.getX(), l.getY(), l.getZ());
        }, OdysseyDecor.CEILING_LIGHT, OdysseyDecor.LIGHT_STRIP);
        ClientTickEvents.END_CLIENT_TICK.register(HabitatClient::watchLook);
    }

    /** Re-lights the chunks when the look of the Odyssey the player is aboard changes (or they board or leave one). */
    private static void watchLook(Minecraft mc) {
        var v = com.starhaven.client.ClientState.vessel;
        boolean aboard = v != null && "odyssey".equals(v.getString("class")) && mc.level != null && Planets.isInterior(mc.level);
        int cell = aboard ? v.getInt("cell") : Integer.MIN_VALUE, l = aboard ? v.getInt("look") : 0;
        if (cell == lookCell && l == look) return;
        boolean visible = l != 0 || look != 0;
        lookCell = cell;
        look = l;
        if (visible && mc.levelRenderer != null) mc.levelRenderer.allChanged();
    }

    /** Whether the event banner is on screen (the hint card then moves down on narrow screens). */
    public static boolean bannerShown() {
        return !bannerKind.isEmpty() && bannerPhase != 0;
    }

    /** Stage 7B: the banner's phase (1 warning, 2 active; 0 none), for the HUD's event element. */
    public static int bannerPhase() {
        return bannerShown() ? bannerPhase : 0;
    }

    /** Stage 7B: the banner's line with its countdown (the HUD's event element draws it), or a sample for the editor. */
    public static Component bannerText(boolean sample) {
        if (sample && !bannerShown()) return Component.translatable("hud.starhaven.event.solar_flare.warning", 45);
        int seconds = Math.max(0, bannerSeconds - (int) ((System.currentTimeMillis() - bannerAt) / 1000));
        return Component.translatable("hud.starhaven.event." + bannerKind + (bannerPhase == 1 ? ".warning" : ".active"), seconds);
    }

    /**
     * The event banner: in the Mars storm banner's place under the compass, or just under it while a storm banner shows.
     * The hint card leaves room for both (see StarhavenHud#hint). Stage 7B: no longer called — the banner is the HUD's
     * {@code EVENT} element ({@code client.hud.Hud}), which the HUD editor can move, scale and hide.
     */
    public static void hud(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!bannerShown() || mc.player == null || mc.options.hideGui) return;
        int seconds = Math.max(0, bannerSeconds - (int) ((System.currentTimeMillis() - bannerAt) / 1000));
        Font font = mc.font;
        Component text = Component.translatable("hud.starhaven.event." + bannerKind + (bannerPhase == 1 ? ".warning" : ".active"), seconds);
        int w = g.guiWidth();
        int tw = Math.min(w - 8, font.width(text) + 12);
        int x = (w - tw) / 2, y = com.starhaven.mars.ClientWeatherView.phase() == 0 ? 30 : 45;
        int colour = bannerPhase == 1 ? 0xDDB8650F : 0xDD9A2A1E;
        g.fill(x, y, x + tw, y + 13, colour);
        g.fill(x, y + 12, x + tw, y + 13, 0xFFFFD27A);
        g.drawString(font, text, x + 6, y + 3, 0xFFFFFFFF, false);
    }

    /** The case's item, turning slowly in the middle of the glass. */
    static final class CaseRenderer implements BlockEntityRenderer<DisplayCaseBlock.Entity> {
        CaseRenderer(BlockEntityRendererProvider.Context context) {}

        @Override
        public void render(DisplayCaseBlock.Entity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
            ItemStack item = be.item();
            if (item.isEmpty() || be.getLevel() == null) return;
            float t = (be.getLevel().getGameTime() + partialTick) * 1.5f;
            pose.pushPose();
            pose.translate(0.5, 0.55 + Math.sin(t / 20.0) * 0.02, 0.5);
            pose.mulPose(Axis.YP.rotationDegrees(t % 360));
            pose.scale(0.55f, 0.55f, 0.55f);
            Minecraft.getInstance().getItemRenderer().renderStatic(item, ItemDisplayContext.FIXED, 0xF000F0, overlay, pose, buffers,
                be.getLevel(), (int) be.getBlockPos().asLong());
            pose.popPose();
        }
    }
}
