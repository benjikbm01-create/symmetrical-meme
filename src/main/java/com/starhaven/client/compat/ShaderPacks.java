package com.starhaven.client.compat;

import java.lang.reflect.Method;

/**
 * Stage 7: what Iris is doing, read through its public API by reflection (Iris is optional and never a dependency).
 * <p>
 * Only shader packs other than Starhaven's own are "foreign": Starhaven Shaders was written for the mod's skies and
 * gets exactly the input it always had. For a foreign pack (Complementary Reimagined/Unbound and other packs that treat
 * every unknown dimension as the Overworld) a few things are reported the way such packs expect, see
 * {@code docs/COMPLEMENTARY.md}: a sky colour that matches Starhaven's sky, and a cloud layer far out of sight in
 * dimensions that never have clouds.
 */
public final class ShaderPacks {

    /**
     * Cloud height reported to foreign packs where a dimension has no clouds. Packs read Iris' {@code cloudHeight}
     * uniform and draw their own volumetric clouds there (Complementary falls back to y=192 when there are none):
     * ten million blocks up their cloud layer is outside their cloud distance in every direction but a sub-pixel
     * point at the zenith.
     */
    public static final float CLOUDLESS_HEIGHT = 1.0e7f;

    private static boolean looked;
    private static Object api;
    private static Method inUse, packName;
    private static long checkedAt;
    private static boolean foreign;

    private ShaderPacks() {}

    /** True while a shader pack other than Starhaven Shaders is in use (cached for half a second). */
    public static boolean foreign() {
        long now = System.nanoTime();
        if (now - checkedAt < 500_000_000L && checkedAt != 0) return foreign;
        checkedAt = now;
        foreign = lookUp();
        return foreign;
    }

    /** Cloud height for a cloudless Starhaven dimension: NaN (vanilla: none) unless a foreign pack would invent clouds. */
    public static float cloudHeight() {
        return foreign() ? CLOUDLESS_HEIGHT : Float.NaN;
    }

    private static boolean lookUp() {
        try {
            if (!looked) {
                looked = true;
                Class<?> c = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                api = c.getMethod("getInstance").invoke(null);
                inUse = c.getMethod("isShaderPackInUse");
                try {
                    packName = Class.forName("net.irisshaders.iris.Iris").getMethod("getCurrentPackName");
                } catch (ReflectiveOperationException ignored) {
                    packName = null;   // unknown Iris internals: treat every pack as foreign
                }
            }
            if (api == null || !(boolean) inUse.invoke(api)) return false;
            if (packName == null) return true;
            Object name = packName.invoke(null);
            return name == null || !name.toString().toLowerCase(java.util.Locale.ROOT).contains("starhaven");
        } catch (Throwable t) {
            api = null;   // no Iris (or an incompatible one): never foreign
            return false;
        }
    }
}
