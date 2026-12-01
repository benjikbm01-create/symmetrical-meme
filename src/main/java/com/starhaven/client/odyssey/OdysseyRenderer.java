package com.starhaven.client.odyssey;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.starhaven.Starhaven;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

import java.util.function.ToIntFunction;

/**
 * Draws the Odyssey's exterior (Stage 6, workstream O-art) for any entity: the generated box model
 * ({@link OdysseyGeometry}, about 120 blocks long) in four passes: albedo, then three additive emissive passes with
 * {@link RenderType#eyes}: lights (windows, the hangar field, navigation lights), the anti-collision strobe and the drive
 * glow, which is bright while {@link #STATE} says the ship is travelling and a faint idle glow otherwise.
 *
 * <p>The faces are baked once into float arrays when the class loads; rendering only streams them into the buffers. The
 * model's nose (-z) is turned to the entity's yaw. It is drawn from far away (up to {@link #MAX_DISTANCE} blocks, frustum
 * permitting): how far the entity itself is sent to clients is the entity type's tracking range.
 */
public class OdysseyRenderer<T extends Entity> extends EntityRenderer<T> {

    /** Synced ship state for the drives: 0 = parked (idle glow), anything else = travelling (drives lit). Set by O-sys. */
    public static ToIntFunction<Entity> STATE = e -> 0;

    public static final double MAX_DISTANCE = 1024;
    private static final ResourceLocation TEX = Starhaven.id("textures/entity/odyssey.png");
    private static final ResourceLocation LIGHTS = Starhaven.id("textures/entity/odyssey_lights.png");
    private static final ResourceLocation STROBE = Starhaven.id("textures/entity/odyssey_strobe.png");
    private static final ResourceLocation THRUST = Starhaven.id("textures/entity/odyssey_thrust.png");
    private static final int STROBE_PERIOD = 40;
    /** Half extents of the culling box (blocks): the hull, the radiators and the drives with room to spare. */
    private static final double CULL_XZ = 80, CULL_DOWN = 6, CULL_UP = 36;

    // baked quads: per quad 4 x (x, y, z, u, v) then the normal (nx, ny, nz) = 23 floats
    private static final int STRIDE = 23;
    private static final float[] ALL, LIT, STROBED, THRUSTED;

    static {
        int[] f = OdysseyGeometry.faces();
        int n = f.length / 10;
        float[][] layers = new float[4][];
        int[] counts = new int[4];
        for (int i = 0; i < n; i++) {
            int flags = f[i * 10 + 9];
            counts[0]++;
            for (int k = 0; k < 3; k++) if ((flags & (1 << k)) != 0) counts[k + 1]++;
        }
        for (int k = 0; k < 4; k++) layers[k] = new float[counts[k] * STRIDE];
        int[] at = new int[4];
        float[] q = new float[STRIDE];
        for (int i = 0; i < n; i++) {
            bake(f, i * 10, q);
            int flags = f[i * 10 + 9];
            System.arraycopy(q, 0, layers[0], at[0], STRIDE);
            at[0] += STRIDE;
            for (int k = 0; k < 3; k++) {
                if ((flags & (1 << k)) != 0) {
                    System.arraycopy(q, 0, layers[k + 1], at[k + 1], STRIDE);
                    at[k + 1] += STRIDE;
                }
            }
        }
        ALL = layers[0];
        LIT = layers[1];
        STROBED = layers[2];
        THRUSTED = layers[3];
    }

    /** One face: corners from the box and the face's U/V axes (same tables as the generator), atlas UVs. */
    private static void bake(int[] f, int o, float[] q) {
        float x0 = f[o], y0 = f[o + 1], z0 = f[o + 2], x1 = f[o + 3], y1 = f[o + 4], z1 = f[o + 5];
        int face = f[o + 6];
        float u = f[o + 7], v = f[o + 8];
        float ox, oy, oz, ux, uy, uz, vx, vy, vz, nx, ny, nz, w, h;
        switch (face) {
            case 0 -> { ox = x0; oy = y1; oz = z1; ux = 1; uy = 0; uz = 0; vx = 0; vy = 0; vz = -1; nx = 0; ny = 1; nz = 0; w = x1 - x0; h = z1 - z0; }
            case 1 -> { ox = x0; oy = y0; oz = z0; ux = 1; uy = 0; uz = 0; vx = 0; vy = 0; vz = 1; nx = 0; ny = -1; nz = 0; w = x1 - x0; h = z1 - z0; }
            case 2 -> { ox = x1; oy = y1; oz = z0; ux = 0; uy = 0; uz = 1; vx = 0; vy = -1; vz = 0; nx = 1; ny = 0; nz = 0; w = z1 - z0; h = y1 - y0; }
            case 3 -> { ox = x0; oy = y1; oz = z1; ux = 0; uy = 0; uz = -1; vx = 0; vy = -1; vz = 0; nx = -1; ny = 0; nz = 0; w = z1 - z0; h = y1 - y0; }
            case 4 -> { ox = x1; oy = y1; oz = z1; ux = -1; uy = 0; uz = 0; vx = 0; vy = -1; vz = 0; nx = 0; ny = 0; nz = 1; w = x1 - x0; h = y1 - y0; }
            default -> { ox = x0; oy = y1; oz = z0; ux = 1; uy = 0; uz = 0; vx = 0; vy = -1; vz = 0; nx = 0; ny = 0; nz = -1; w = x1 - x0; h = y1 - y0; }
        }
        float tw = OdysseyGeometry.TEX_W, th = OdysseyGeometry.TEX_H;
        float[][] corners = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};   // counter-clockwise seen from outside (U x V = normal)
        for (int c = 0; c < 4; c++) {
            float a = corners[c][0], b = corners[c][1];
            int p = c * 5;
            q[p] = ox + ux * w * a + vx * h * b;
            q[p + 1] = oy + uy * w * a + vy * h * b;
            q[p + 2] = oz + uz * w * a + vz * h * b;
            q[p + 3] = (u + w * a) / tw;
            q[p + 4] = (v + h * b) / th;
        }
        q[20] = nx;
        q[21] = ny;
        q[22] = nz;
    }

    public OdysseyRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0;
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return TEX;
    }

    @Override
    public boolean shouldRender(T entity, Frustum frustum, double camX, double camY, double camZ) {
        if (entity.distanceToSqr(camX, camY, camZ) > MAX_DISTANCE * MAX_DISTANCE) return false;
        double x = entity.getX(), y = entity.getY(), z = entity.getZ();
        return frustum.isVisible(new AABB(x - CULL_XZ, y - CULL_DOWN, z - CULL_XZ, x + CULL_XZ, y + CULL_UP, z + CULL_XZ));
    }

    @Override
    public void render(T entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int packedLight) {
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entityYaw));
        float s = 1.0F / OdysseyGeometry.UNITS_PER_BLOCK;
        poseStack.scale(s, s, s);
        PoseStack.Pose pose = poseStack.last();
        int overlay = OverlayTexture.NO_OVERLAY;

        // hull floodlights: the ship is never darker than block light 11, so it reads against black space
        int lit = LightTexture.pack(Math.max(LightTexture.block(packedLight), 11), LightTexture.sky(packedLight));
        emit(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(TEX)), ALL, -1, lit, overlay);

        float daylight = entity.level() instanceof ClientLevel level ? level.getSkyDarken(partialTick) : 0.2F;
        float lights = Mth.clamp(1.3F - daylight, 0.5F, 1.0F);
        emit(pose, buffers.getBuffer(RenderType.eyes(LIGHTS)), LIT, grey(lights), LightTexture.FULL_BRIGHT, overlay);

        float time = entity.tickCount + partialTick + entity.getId() * 11.0F;
        float cycle = time % STROBE_PERIOD;
        if (cycle < 2.0F || (cycle >= 5.0F && cycle < 7.0F)) {
            emit(pose, buffers.getBuffer(RenderType.eyes(STROBE)), STROBED, -1, LightTexture.FULL_BRIGHT, overlay);
        }

        boolean travelling = STATE.applyAsInt(entity) != 0;
        float flicker = 0.92F + 0.05F * Mth.sin(time * 1.7F) + 0.03F * Mth.sin(time * 4.9F + 1.0F);
        float drive = travelling ? flicker : 0.18F;
        emit(pose, buffers.getBuffer(RenderType.eyes(THRUST)), THRUSTED, grey(drive), LightTexture.FULL_BRIGHT, overlay);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, buffers, packedLight);
    }

    private static void emit(PoseStack.Pose pose, VertexConsumer out, float[] quads, int colour, int light, int overlay) {
        for (int o = 0; o < quads.length; o += STRIDE) {
            float nx = quads[o + 20], ny = quads[o + 21], nz = quads[o + 22];
            for (int c = 0; c < 4; c++) {
                int p = o + c * 5;
                out.addVertex(pose, quads[p], quads[p + 1], quads[p + 2]).setColor(colour).setUv(quads[p + 3], quads[p + 4])
                    .setOverlay(overlay).setLight(light).setNormal(pose, nx, ny, nz);
            }
        }
    }

    private static int grey(float f) {
        int v = Mth.clamp((int) (f * 255), 0, 255);
        return 0xFF000000 | v << 16 | v << 8 | v;
    }
}
