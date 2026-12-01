package com.starhaven.obsidian;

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
 * Terrain of the Obsidian worlds, data-wired in {@code worldgen/noise_settings/<world>.json} (written by
 * {@code tools/data/generate_stage6_obsidian_worlds.py}) like the Halcyon worlds: a column height per world from seeded
 * noises ({@code starhaven:obsidian_height}, solid below it via {@code starhaven:mars_solid}); the deep caverns of
 * Ferrus and Infernum are plain JSON density combinators (an interpolated 3D noise, bounded in height) on top. Cheap:
 * one cached 2D height per column plus one interpolated noise.
 * <ul>
 * <li><b>Ferrus</b> — dark rocky plains around y 70, rust dunes where {@code c} is high, and massive ridged metal
 *     mountains (to ~y 190) where {@code b} is high.</li>
 * <li><b>Tempest</b> — open plains around y 72, terraced storm highlands (+26..34) where {@code b} is high, and deep
 *     sheltered valleys cut to y {@value #TEMPEST_VALLEY_FLOOR} along the zero line of {@code c}.</li>
 * <li><b>Infernum</b> — basalt lowlands around y 62, ash basins where {@code a} is low, immense ridged volcanic massifs
 *     (to ~y 210) where {@code b} is high, crowned by hashed volcanic cones with calderas.</li>
 * </ul>
 * The origin of every world is flat dry ground (a landing ship searches around it).
 */
public final class ObsidianTerrain {

    public enum Shape { FERRUS, TEMPEST, INFERNUM }

    public static final int TEMPEST_VALLEY_FLOOR = 44;
    /** Infernum's magma: the deep caverns flood with lava below this level. */
    public static final int INFERNUM_MAGMA = -24;

    private ObsidianTerrain() {}

    public static void init() {
        Registry.register(BuiltInRegistries.DENSITY_FUNCTION_TYPE, Starhaven.id("obsidian_height"), Height.CODEC.codec());
    }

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

    public static double height(Shape shape, double a, double b, double c, double detail, double x, double z, long seed) {
        return switch (shape) {
            case FERRUS -> ferrus(a, b, c, detail, x, z);
            case TEMPEST -> tempest(a, b, c, detail, x, z);
            case INFERNUM -> infernum(a, b, c, detail, x, z, seed);
        };
    }

    static double home(double x, double z, double h, double level, double radius) {
        double k = smooth(1 - Math.max(0, Math.sqrt(x * x + z * z) - 20) / radius);   // flat within 20 blocks, then easing out
        return Mth.lerp(k, h, level);
    }

    /** Ferrus: plains, dunes (c high) and massive ridged mountains (b high). */
    static double ferrus(double a, double b, double c, double detail, double x, double z) {
        double h = 70 + a * 8 + detail * 3;
        double dunes = smooth((c - 0.05) / 0.25) * (1 - smooth((b - 0.1) / 0.2));
        if (dunes > 0) {
            double wave = 1 - Math.abs(Math.sin(x * 0.045 + z * 0.018 + c * 7));
            h += dunes * (2 + 7 * wave * wave);
        }
        double m = smooth((b - 0.15) / 0.45);
        if (m > 0) {
            double ridge = 1 - Math.abs(a);
            h += m * (30 + 75 * ridge * ridge + 12 * detail);
        }
        return Math.max(home(x, z, h, 70, 44), 30);
    }

    /** Tempest: plains, terraced highlands (b high) and deep valleys along c = 0. */
    static double tempest(double a, double b, double c, double detail, double x, double z) {
        double h = 72 + a * 6 + detail * 2;
        double m = smooth((b - 0.2) / 0.3);
        if (m > 0) {
            double raised = h + 26 + 8 * detail;
            double terraced = Math.floor(raised / 5) * 5 + 1.5 * detail;
            h = Mth.lerp(m, h, Mth.lerp(0.3, raised, terraced));
        }
        double r = Math.abs(c), w = 0.035;
        if (r < w * 2.2) {
            double k = r < w ? 1 : smooth(1 - (r - w) / (w * 1.2));
            h = Mth.lerp(k, h, Math.min(h, TEMPEST_VALLEY_FLOOR + 2 * Math.abs(detail)));
        }
        return home(x, z, h, 72, 40);
    }

    /** Infernum: lowlands, ash basins (a low), ridged massifs (b high) and hashed volcanic cones. */
    static double infernum(double a, double b, double c, double detail, double x, double z, long seed) {
        double h = 62 + a * 7 + detail * 3;
        double basin = smooth((-a - 0.25) / 0.3);
        h = Mth.lerp(basin, h, 54 + detail * 2);
        double m = smooth((b - 0.1) / 0.5);
        if (m > 0) {
            double ridge = 1 - Math.abs(c);
            h += m * (38 + 85 * ridge * ridge + 12 * detail);
        }
        h += volcanoes(x, z, seed);
        return Math.max(home(x, z, h, 64, 44), 28);
    }

    static double volcanoes(double x, double z, long seed) {
        int cell = 400;
        int cx = Mth.floor(x / cell), cz = Mth.floor(z / cell);
        double best = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                long h = hash(cx + dx, cz + dz, seed + 61);
                if (unit(h, 0) > 0.45 || (cx + dx == 0 && cz + dz == 0)) continue;
                double r = 70 + 60 * unit(h, 16);
                double px = (cx + dx + 0.2 + 0.6 * unit(h, 32)) * cell;
                double pz = (cz + dz + 0.2 + 0.6 * unit(h, 48)) * cell;
                double d2 = (x - px) * (x - px) + (z - pz) * (z - pz);
                if (d2 >= r * r) continue;
                double t = Math.sqrt(d2) / r;
                double height = 60 + 60 * unit(h, 24);
                double cone = height * Math.pow(1 - t, 1.7);
                double caldera = t < 0.1 ? height * 0.3 * (1 - t / 0.1) : 0;
                best = Math.max(best, cone - caldera);
            }
        }
        return best;
    }

    /** Surface height of a column (2D), cached per worker thread like HalcyonTerrain.Height. */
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
            double v = height(kind, a.compute(ctx), b.compute(ctx), c.compute(ctx), detail.compute(ctx), x, z, salt());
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
