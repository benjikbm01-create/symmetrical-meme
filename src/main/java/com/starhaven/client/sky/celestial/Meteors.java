package com.starhaven.client.sky.celestial;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Shooting stars: every few seconds of night a streak crosses the sky; on shower nights (every
 * {@code shower_every_days}) many more come from one radiant. Purely visual, client side, deterministic per second of
 * game time (so it needs no state saved and costs nothing when nothing is falling).
 */
final class Meteors {

    private static final ResourceLocation TEX = SkyProfile.tex("shooting_star");
    private static final Vector3f a = new Vector3f(), b = new Vector3f(), side = new Vector3f(), mid = new Vector3f();
    private static final RandomSource rnd = RandomSource.create();

    private Meteors() {}

    static void draw(SkyProfile.Meteors m, double ticks, long day, float night, Matrix4f view) {
        if (night < 0.1f) return;
        boolean shower = m.showerEvery() > 0 && day % m.showerEvery() == 0;
        float perSecond = m.perMinute() / 60f * (shower ? m.showerFactor() : 1);
        CelestialRenderer.prepare(TEX);
        CelestialRenderer.additive();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, TEX);
        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        int drawn = 0;
        long second = (long) (ticks / 20);
        // a meteor born in any of the last two seconds may still be visible
        for (long s = second - 2; s <= second; s++) {
            rnd.setSeed(s * 9_123_457L + day * 31L + 77);
            int born = 0;
            float chance = perSecond;
            while (chance > 0 && born < 6) {
                if (rnd.nextFloat() < Math.min(1, chance)) {
                    drawn += one(buf, m, s, ticks, shower, night, view) ? 1 : 0;
                    born++;
                }
                chance -= 1;
            }
        }
        if (drawn > 0) CelestialRenderer.draw(buf);
        else buf.build();
    }

    private static boolean one(BufferBuilder buf, SkyProfile.Meteors m, long second, double ticks, boolean shower, float night, Matrix4f view) {
        float start = second * 20 + rnd.nextFloat() * 20;
        float life = 12 + rnd.nextFloat() * 16;
        float age = (float) (ticks - start);
        float az = rnd.nextFloat() * 360, el = 25 + rnd.nextFloat() * 50;
        float heading = rnd.nextFloat() * Mth.TWO_PI, length = 18 + rnd.nextFloat() * 22;
        if (shower) {                       // from a common radiant high in the east
            az = 80 + rnd.nextFloat() * 30;
            el = 55 + rnd.nextFloat() * 15;
            heading = Mth.PI * 0.5f + (rnd.nextFloat() - 0.5f) * 1.2f;
        }
        if (age < 0 || age > life) return false;
        float t = age / life;
        float fade = Mth.sin(t * Mth.PI) * night;
        CelestialRenderer.azEl(az, el, a);
        // travel along the sky: tangent in the heading direction
        side.set(0, 1, 0).cross(a).normalize();                                  // eastward tangent
        mid.set(a).cross(side).normalize();                                        // southward tangent
        Vector3f dirT = new Vector3f(side).mul(Mth.cos(heading)).add(mid.x * Mth.sin(heading), mid.y * Mth.sin(heading), mid.z * Mth.sin(heading));
        float travel = (float) Math.toRadians(length);
        float headAng = travel * t, tailAng = Math.max(0, headAng - travel * 0.35f);
        b.set(a).mul(Mth.cos(headAng)).add(dirT.x * Mth.sin(headAng), dirT.y * Mth.sin(headAng), dirT.z * Mth.sin(headAng));
        Vector3f tail = new Vector3f(a).mul(Mth.cos(tailAng)).add(dirT.x * Mth.sin(tailAng), dirT.y * Mth.sin(tailAng), dirT.z * Mth.sin(tailAng));
        float w = 0.35f;
        side.set(b).sub(tail).cross(b).normalize().mul(w);
        float[] c = m.color();
        float d = 99;
        buf.addVertex(view, tail.x * d - side.x, tail.y * d - side.y, tail.z * d - side.z).setUv(0, 0).setColor(c[0], c[1], c[2], fade);
        buf.addVertex(view, tail.x * d + side.x, tail.y * d + side.y, tail.z * d + side.z).setUv(0, 1).setColor(c[0], c[1], c[2], fade);
        buf.addVertex(view, b.x * d + side.x, b.y * d + side.y, b.z * d + side.z).setUv(1, 1).setColor(c[0], c[1], c[2], fade);
        buf.addVertex(view, b.x * d - side.x, b.y * d - side.y, b.z * d - side.z).setUv(1, 0).setColor(c[0], c[1], c[2], fade);
        return true;
    }
}
