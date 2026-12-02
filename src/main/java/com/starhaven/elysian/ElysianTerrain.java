package com.starhaven.elysian;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.starhaven.Starhaven;
import com.starhaven.destination.WorldShapes;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Terrain of the Elysian worlds, data-wired in {@code worldgen/noise_settings/<world>.json} (written by
 * {@code tools/data/generate_stage6_elysian_worlds.py}) like the Halcyon worlds:
 * <ul>
 *   <li>Aurora and Pelagia: a column height ({@code starhaven:elysian_height}), solid below it via
 *       {@code starhaven:mars_solid}; water fills everything below sea level;</li>
 *   <li>Zephyria: three levels in one 3D density ({@code starhaven:zephyria_layers}): a ground of ridges and deep
 *       canyons (lakes at their bottoms), small islets in the middle air and great floating landmasses above, all
 *       bored by wind caves. Waterfalls from the landmasses' rims are a decoration feature.</li>
 * </ul>
 * Every shape is a handful of arithmetic per column (or per block, with bounding-box rejection first); GameTests
 * (ElysianGameTests) sample them for sane heights and cost.
 */
public final class ElysianTerrain {

    public enum Shape { AURORA, PELAGIA }

    public static final int AURORA_SEA = 58, PELAGIA_SEA = 64, ZEPHYRIA_SEA = 34;
    /** Pelagia: one island group (an atoll or a high island, or open sea) per cell. */
    public static final int PELAGIA_CELL = 112;
    /** Zephyria: one great landmass per cell, and up to two islets below it. */
    public static final int ZEPHYRIA_CELL = 176;
    /** Zephyria's levels: ground below {@link #GROUND_MAX}, islets 86..114, landmasses 100..175. */
    public static final int GROUND_MAX = 96;

    private ElysianTerrain() {}

    public static void init() {
        Registry.register(BuiltInRegistries.DENSITY_FUNCTION_TYPE, Starhaven.id("elysian_height"), Height.CODEC.codec());
        Registry.register(BuiltInRegistries.DENSITY_FUNCTION_TYPE, Starhaven.id("zephyria_layers"), Layers.CODEC.codec());
    }

    // ------------------------------------------------------------------ helpers (same mixing as HalcyonTerrain)

    static long hash(long x, long z, long salt) {
        long h = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL ^ salt * 0x165667B19E3779F9L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return h;
    }

    static double unit(long h, int shift) {
        return ((h >>> shift) & 0xFFFF) / 65535.0;
    }

    static double smooth(double t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    static long worldSalt(DensityFunction seed) {
        return (long) (seed.compute(new DensityFunction.SinglePointContext(7919, 0, 7907)) * 1_000_000_000L);
    }

    // ------------------------------------------------------------------ Aurora

    /**
     * Aurora: rolling forested hills and teal uplands, cut by wide misty vales (U-shaped valleys 20-30 blocks deep along
     * the zero line of {@code c}) with a river winding along each floor, and lakes in the lowlands where {@code a} is
     * low. The origin is dry, level ground.
     */
    public static double aurora(double a, double b, double c, double detail, double x, double z) {
        double h = 74 + a * 10 + detail * 3;
        double hills = smooth((b - 0.05) / 0.5);
        h += hills * (20 + 10 * Math.abs(detail));
        // misty vales: steep-sided, flat-floored valleys
        double r = Math.abs(c);
        double w = 0.11;
        if (r < w) {
            double k = smooth((w - r) / (w * 0.55));
            double floor = AURORA_SEA + 3 + detail * 1.5;
            h = Mth.lerp(k, h, Math.min(h, floor));
            // the river along the floor: 5-8 blocks wide, 3-4 deep
            if (r < 0.022) {
                double kr = smooth((0.022 - r) / 0.01);
                h = Mth.lerp(kr, h, Math.min(h, AURORA_SEA - 3 + Math.abs(detail)));
            }
        }
        double lake = smooth((-a - 0.45) / 0.2);
        h = Mth.lerp(lake, h, AURORA_SEA - 6 + detail * 2);
        double home = smooth(1 - Math.sqrt(x * x + z * z) / 40);
        return Mth.lerp(home, h, 76);
    }

    // ------------------------------------------------------------------ Pelagia

    /**
     * Pelagia: a warm ocean 30-45 blocks deep. In every 112-block cell an atoll (a ring of low sandy land around a
     * shallow lagoon, cut by channels), a high volcanic island with beaches, or open sea. Both stand on reef shelves
     * 2-10 blocks deep that end in steep underwater cliffs. A high island always stands at the origin.
     */
    public static double pelagia(double a, double detail, double x, double z, long seed) {
        double floor = 24 + a * 8 + detail * 2;
        double best = floor;
        int cx = Mth.floor(x / PELAGIA_CELL), cz = Mth.floor(z / PELAGIA_CELL);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                best = Math.max(best, group(cx + dx, cz + dz, x, z, detail, floor, seed));
            }
        }
        return best;
    }

    /** 0 = open sea, 1 = atoll, 2 = high island. */
    public static int groupKind(int cx, int cz, long seed) {
        if (cx == 0 && cz == 0) return 2;
        double u = unit(hash(cx, cz, seed + 23), 0);
        return u < 0.42 ? 1 : u < 0.8 ? 2 : 0;
    }

    static double group(int cx, int cz, double x, double z, double detail, double floor, long seed) {
        int kind = groupKind(cx, cz, seed);
        if (kind == 0) return -999;
        long h = hash(cx, cz, seed + 23);
        double px = (cx + 0.3 + 0.4 * unit(h, 32)) * PELAGIA_CELL;
        double pz = (cz + 0.3 + 0.4 * unit(h, 48)) * PELAGIA_CELL;
        double r = kind == 1 ? 22 + 16 * unit(h, 16) : 14 + 14 * unit(h, 16);
        if (cx == 0 && cz == 0) { px = 0; pz = 0; r = 24; }
        double dxp = x - px, dzp = z - pz;
        double d2 = dxp * dxp + dzp * dzp;
        if (d2 > r * r * 2.7) return -999;
        double t = Math.sqrt(d2) / (r * (1 + 0.1 * detail));
        int sea = PELAGIA_SEA;
        if (t > 1.6) return -999;
        if (t > 1.45) return Mth.lerp(smooth((t - 1.45) / 0.15), sea - 11.0, floor);          // the underwater cliff
        if (t > 1.0) return sea - 2 - 9 * smooth((t - 1.0) / 0.45);                         // the reef shelf
        if (kind == 2) {
            double peak = 8 + 24 * Math.pow(unit(h, 24), 1.3);
            if (cx == 0 && cz == 0) peak = 22;
            return sea + 1 + peak * Math.pow(1 - t, 1.5) + detail * 1.5;                    // a high island
        }
        // atoll: a ring of land with channels, a shallow lagoon inside
        if (t > 0.7) {
            double ang = Math.atan2(dzp, dxp);
            double gaps = Math.cos(ang * (2 + (int) (unit(h, 8) * 3)) + unit(h, 40) * 6.28);
            double ring = Math.sin((t - 0.7) / 0.3 * Math.PI);
            if (gaps > 0.93) return sea - 2 - 2 * ring;                                      // a channel into the lagoon
            return sea + ring * (1.5 + detail) - 0.4;
        }
        return sea - 3 - 3 * smooth(1 - t / 0.7) + detail;                                    // the lagoon
    }

    // ------------------------------------------------------------------ Zephyria

    /** The ground level: ridges and terraces, cut by deep canyons whose floors hold lakes (sea level 34). */
    public static double zephyriaGround(double a, double b, double c, double detail) {
        double h = 50 + a * 12 + detail * 3;
        double ridge = smooth((b - 0.05) / 0.5);
        h += ridge * (26 + 8 * Math.abs(detail));
        double r = Math.abs(c);
        double w = 0.075;
        if (r < w) {
            double k = smooth((w - r) / (w * 0.45));
            h = Mth.lerp(k, h, Math.min(h, ZEPHYRIA_SEA - 4 + detail * 2));
        }
        return Math.min(h, GROUND_MAX - 4);
    }

    /** One floating mass: centre x, top y, centre z, radius, depth of its underside below the top. */
    public record Isle(double x, double y, double z, double r, double depth, boolean big) {}

    public static Isle isle(long s, int cx, int cz, int which) {
        long h = hash(cx * 3L + which, cz, s);
        if (which == 0) {
            if (cx == 0 && cz == 0) return new Isle(0, 132, 0, 54, 40, true);
            double r = 36 + 34 * unit(h, 16);
            double px = (cx + 0.3 + 0.4 * unit(h, 32)) * ZEPHYRIA_CELL;
            double pz = (cz + 0.3 + 0.4 * unit(h, 48)) * ZEPHYRIA_CELL;
            double top = 118 + 40 * unit(h, 24);
            return new Isle(px, top, pz, r, r * (0.55 + 0.35 * unit(h, 8)), true);
        }
        if (unit(h, 0) > 0.6) return null;
        double r = 8 + 11 * unit(h, 16);
        double px = (cx + 0.1 + 0.8 * unit(h, 32)) * ZEPHYRIA_CELL;
        double pz = (cz + 0.1 + 0.8 * unit(h, 48)) * ZEPHYRIA_CELL;
        double top = 90 + 22 * unit(h, 24);
        return new Isle(px, top, pz, r, r * (0.8 + 0.5 * unit(h, 8)), false);
    }

    /** Density of one isle: positive inside. Rejects by bounding box first. */
    static double isleDensity(Isle i, double x, double y, double z, double lump) {
        if (i == null) return -1;
        double dx = x - i.x, dz = z - i.z;
        double reach = i.r * 1.3;
        if (Math.abs(dx) > reach || Math.abs(dz) > reach || y > i.y + 9 || y < i.y - i.depth - 4) return -1;
        double t = Math.sqrt(dx * dx + dz * dz) / (i.r * (1 + lump));
        if (t >= 1) return -1;
        // a gently domed meadow with a lip at the rim; below, a bulging rock underside tapering to a keel
        double top = i.y + 4 * (1 - t * t) + lump * 7;
        double bottom = i.y - i.depth * Math.pow(1 - t, 0.6);
        if (y > top) return -1;
        if (y < bottom) return -1;
        return 1;
    }

    /**
     * Zephyria's three levels as one density. Below {@link #GROUND_MAX} the ground (cached per column); above it the
     * islets and landmasses of the 3x3 cells around (rejected by bounding box). Wind caves (thin 3D noise sheets) bore
     * through the landmasses and the ground's ridges, never through a surface.
     */
    public record Layers(DensityFunction a, DensityFunction b, DensityFunction c, DensityFunction detail, DensityFunction lumps,
                         DensityFunction caves, DensityFunction caves2) implements DensityFunction {

        public static final KeyDispatchDataCodec<Layers> CODEC = KeyDispatchDataCodec.of(RecordCodecBuilder.mapCodec(i -> i.group(
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("a").forGetter(Layers::a),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("b").forGetter(Layers::b),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("c").forGetter(Layers::c),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("detail").forGetter(Layers::detail),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("lumps").forGetter(Layers::lumps),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("caves").forGetter(Layers::caves),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("caves2").forGetter(Layers::caves2)
        ).apply(i, Layers::new)));

        /** A wind cave: where two independent noise sheets cross, a winding tunnel 3-6 blocks across. */
        boolean tunnel(FunctionContext ctx, double width) {
            return Math.abs(caves.compute(ctx)) < width && Math.abs(caves2.compute(ctx)) < width;
        }

        private static final java.util.Map<DensityFunction, Long> SALTS = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

        long salt() {
            Long cached = SALTS.get(detail);
            if (cached != null) return cached;
            long v = worldSalt(detail);
            SALTS.put(detail, v);
            return v;
        }

        public double ground(FunctionContext ctx) {
            int x = ctx.blockX(), z = ctx.blockZ();
            WorldShapes.ColumnCache cache = WorldShapes.ColumnCache.forOwner(this);
            int slot = ((x & 31) << 5) | (z & 31);
            long key = ((long) x << 32) | (z & 0xFFFFFFFFL);
            if (cache.filled[slot] && cache.keys[slot] == key) return cache.values[slot];
            double v = zephyriaGround(a.compute(ctx), b.compute(ctx), c.compute(ctx), detail.compute(ctx));
            cache.keys[slot] = key;
            cache.values[slot] = v;
            cache.filled[slot] = true;
            return v;
        }

        @Override
        public double compute(FunctionContext ctx) {
            int x = ctx.blockX(), y = ctx.blockY(), z = ctx.blockZ();
            if (y > 180) return -1;
            if (y < GROUND_MAX) {
                double g = ground(ctx);
                if (y <= g) {
                    // wind caves in the ridges: above the lakes' level (so they stay dry), never within 6 of the surface
                    if (y > ZEPHYRIA_SEA + 2 && y < g - 6 && tunnel(ctx, 0.09)) return -1;
                    return 1;
                }
                if (y < 84) return -1;
            }
            double lump = lumps.compute(ctx) * 0.28;
            long s = salt();
            int cx = Math.floorDiv(x, ZEPHYRIA_CELL), cz = Math.floorDiv(z, ZEPHYRIA_CELL);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    for (int which = 0; which < 3; which++) {
                        Isle i = isle(s, cx + dx, cz + dz, which);
                        if (isleDensity(i, x, y, z, lump) > 0) {
                            if (i.big() && y < i.y() - 7 && y > i.y() - i.depth() * 0.8 && tunnel(ctx, 0.1)) return -1;
                            return 1;
                        }
                    }
                }
            }
            return -1;
        }

        @Override
        public void fillArray(double[] values, ContextProvider provider) {
            provider.fillAllDirectly(values, this);
        }

        @Override
        public DensityFunction mapAll(Visitor visitor) {
            return visitor.apply(new Layers(a.mapAll(visitor), b.mapAll(visitor), c.mapAll(visitor), detail.mapAll(visitor),
                lumps.mapAll(visitor), caves.mapAll(visitor), caves2.mapAll(visitor)));
        }

        @Override public double minValue() { return -1; }
        @Override public double maxValue() { return 1; }
        @Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return CODEC; }
    }

    // ------------------------------------------------------------------ the column height function

    /** Surface height of a column (2D) for Aurora and Pelagia. Cached per worker thread like HalcyonTerrain.Height. */
    public static final class Height implements DensityFunction {

        public static final KeyDispatchDataCodec<Height> CODEC = KeyDispatchDataCodec.of(RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.fieldOf("shape").forGetter(Height::shape),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("a").forGetter(Height::a),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("b").forGetter(Height::b),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("c").forGetter(Height::c),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("detail").forGetter(Height::detail)
        ).apply(i, Height::new)));

        private final String shape;
        private final Shape kind;
        private final DensityFunction a, b, c, detail;
        private volatile long salt;
        private volatile boolean salted;
        private final ThreadLocal<WorldShapes.ColumnCache> columns = ThreadLocal.withInitial(WorldShapes.ColumnCache::new);

        public Height(String shape, DensityFunction a, DensityFunction b, DensityFunction c, DensityFunction detail) {
            this.shape = shape;
            this.kind = Shape.valueOf(shape.toUpperCase(java.util.Locale.ROOT));
            this.a = a;
            this.b = b;
            this.c = c;
            this.detail = detail;
        }

        public String shape() { return shape; }
        public DensityFunction a() { return a; }
        public DensityFunction b() { return b; }
        public DensityFunction c() { return c; }
        public DensityFunction detail() { return detail; }

        private long salt() {
            if (!salted) {
                salt = worldSalt(detail);
                salted = true;
            }
            return salt;
        }

        @Override
        public double compute(FunctionContext ctx) {
            int x = ctx.blockX(), z = ctx.blockZ();
            WorldShapes.ColumnCache cache = columns.get();
            int slot = ((x & 31) << 5) | (z & 31);
            long key = ((long) x << 32) | (z & 0xFFFFFFFFL);
            if (cache.filled[slot] && cache.keys[slot] == key) return cache.values[slot];
            double v = switch (kind) {
                case AURORA -> aurora(a.compute(ctx), b.compute(ctx), c.compute(ctx), detail.compute(ctx), x, z);
                case PELAGIA -> pelagia(a.compute(ctx), detail.compute(ctx), x, z, salt());
            };
            cache.keys[slot] = key;
            cache.values[slot] = v;
            cache.filled[slot] = true;
            return v;
        }

        @Override
        public void fillArray(double[] values, ContextProvider provider) {
            provider.fillAllDirectly(values, this);
        }

        @Override
        public DensityFunction mapAll(Visitor visitor) {
            return visitor.apply(new Height(shape, a.mapAll(visitor), b.mapAll(visitor), c.mapAll(visitor), detail.mapAll(visitor)));
        }

        @Override public double minValue() { return -64; }
        @Override public double maxValue() { return 320; }
        @Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return CODEC; }
    }
}
