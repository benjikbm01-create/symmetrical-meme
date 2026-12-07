package com.starhaven.client.machine;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.List;

/**
 * Draws a baked block model into a vertex consumer for the machine renderers without allocating: the quads' packed
 * vertex data is transformed into reused vectors and written vertex by vertex, and the pose is changed in place and
 * restored from saved copies (no push/pop). Render thread only.
 */
final class ModelDraw {

    private static final RandomSource RANDOM = RandomSource.create(42L);
    private static final Direction[] SIDES = {Direction.DOWN, Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, null};
    private static final Vector3f POS = new Vector3f(), NORMAL = new Vector3f();
    /** {@code glowLight} value that leaves the emissive quads out. */
    static final int SKIP_GLOW = Integer.MIN_VALUE;

    private ModelDraw() {}

    static BakedModel model(ResourceLocation id) {
        return Minecraft.getInstance().getModelManager().getModel(id);
    }

    /** All quads of {@code model} with colour multiplier (r, g, b, a in 0..1), the given light and overlay. */
    static void draw(PoseStack.Pose pose, VertexConsumer vc, BakedModel model, float r, float g, float b, float a, int light, int overlay) {
        draw(pose, vc, model, r, g, b, a, light, overlay, light);
    }

    /**
     * As {@link #draw(PoseStack.Pose, VertexConsumer, BakedModel, float, float, float, float, int, int)}, but the quads
     * the model marks emissive (tint index 9 or 10, the render hints of {@link MachineRenderModel}) take
     * {@code glowLight} — {@code LightTexture.FULL_BRIGHT} to make them glow, or {@link #SKIP_GLOW} to leave them out
     * (a lamp that is off).
     */
    static void draw(PoseStack.Pose pose, VertexConsumer vc, BakedModel model, float r, float g, float b, float a, int light,
                     int overlay, int glowLight) {
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();
        for (Direction side : SIDES) {
            List<BakedQuad> quads = model.getQuads(null, side, RANDOM);
            for (int i = 0, size = quads.size(); i < size; i++) {
                BakedQuad q = quads.get(i);
                int tint = q.getTintIndex();
                boolean glow = tint == 9 || tint == 10;
                if (glow && glowLight == SKIP_GLOW) continue;
                int ql = glow ? glowLight : light;
                int[] v = q.getVertices();
                var dir = q.getDirection().getNormal();
                n.transform(dir.getX(), dir.getY(), dir.getZ(), NORMAL);
                for (int k = 0; k < 4; k++) {
                    int o = k * 8;
                    m.transformPosition(Float.intBitsToFloat(v[o]), Float.intBitsToFloat(v[o + 1]), Float.intBitsToFloat(v[o + 2]), POS);
                    int c = v[o + 3];   // ABGR in the baked data
                    float cr = (c & 0xFF) / 255f * r, cg = ((c >> 8) & 0xFF) / 255f * g, cb = ((c >> 16) & 0xFF) / 255f * b;
                    int argb = ((int) (a * 255) << 24) | ((int) (cr * 255) << 16) | ((int) (cg * 255) << 8) | (int) (cb * 255);
                    vc.addVertex(POS.x, POS.y, POS.z, argb, Float.intBitsToFloat(v[o + 4]), Float.intBitsToFloat(v[o + 5]),
                        overlay, ql, NORMAL.x, NORMAL.y, NORMAL.z);
                }
            }
        }
    }

    /** Saved copy of a pose, restored after drawing (instead of push/pop, which allocates in this version). */
    static final class Saved {
        private final Matrix4f pose = new Matrix4f();
        private final Matrix3f normal = new Matrix3f();

        void save(PoseStack.Pose p) {
            pose.set(p.pose());
            normal.set(p.normal());
        }

        void restore(PoseStack.Pose p) {
            p.pose().set(pose);
            p.normal().set(normal);
        }
    }

    /** Turns the pose about the block's vertical centre line to a horizontal facing (as the blockstate does). */
    static void face(PoseStack.Pose p, Direction facing) {
        float deg = switch (facing) {
            case EAST -> 90;
            case SOUTH -> 180;
            case WEST -> 270;
            default -> 0;
        };
        if (deg == 0) return;
        float rad = (float) Math.toRadians(-deg);
        p.pose().translate(0.5f, 0, 0.5f).rotateY(rad).translate(-0.5f, 0, -0.5f);
        p.normal().rotateY(rad);
    }

    static void translate(PoseStack.Pose p, float x, float y, float z) {
        p.pose().translate(x, y, z);
    }

    static void rotateZ(PoseStack.Pose p, float rad) {
        p.pose().rotateZ(rad);
        p.normal().rotateZ(rad);
    }

    static void rotateY(PoseStack.Pose p, float rad) {
        p.pose().rotateY(rad);
        p.normal().rotateY(rad);
    }

    /** Batch b03: the Suit Refill Station's hose reel turns about x. */
    static void rotateX(PoseStack.Pose p, float rad) {
        p.pose().rotateX(rad);
        p.normal().rotateX(rad);
    }
}
