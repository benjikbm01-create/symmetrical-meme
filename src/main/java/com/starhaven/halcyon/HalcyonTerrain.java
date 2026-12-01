package com.starhaven.halcyon;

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
 * Terrain of the Halcyon worlds, data-wired in {@code worldgen/noise_settings/<world>.json} (written by
 * {@code tools/data/generate_stage5_worlds.py}) exactly like the Stage 4 worlds: a column height per world from seeded
 * noises and hashed layouts (Viridia, Neridia, Vulkar; solid below it via {@code starhaven:mars_solid}, the sea or lava
 * fills everything below sea level), and Aetheris' floating islands as a 3D density over nothing at all.
 * GameTests (HalcyonGameTests) sample every shape for sane heights and cost.
 */
public final class HalcyonTerrain {

    public enum Shape { VIRIDIA, NERIDIA, VULKAR }

    /** Sea level of Viridia's rivers and seas, Neridia's ocean, and Vulkar's lava. */
    public static final int VIRIDIA_SEA = 62, NERIDIA_SEA = 64, VULKAR_LAVA = 54;
    /** Neridia's islands: one per cell, so land is never far (a landing ship searches 64 blocks around). */
    public static final int ISLAND_CELL = 72;
    /** Aetheris' islands: one large island per cell (and sometimes a small one), the home island at the origin. */
    public static final int SKY_CELL = 72;

    private HalcyonTerrain() {}

    public static void init() {
        Registry.register(BuiltInRegistries.DENSITY_FUNCTION_TYPE, Starhaven.id("halcyon_height"), Height.CODEC.codec());
        Registry.register(BuiltInRegistries.DENSITY_FUNCTION_TYPE, Starhaven.id("aetheris_islands"), Islands.CODEC.codec());
    }

    // ------------------------------------------------------------------ helpers (same mixing as WorldShapes)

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

    // ------------------------------------------------------------------ heights

    static double height(Shape shape, double a, double b, double c, double detail, double x, double z, long seed) {
        return switch (shape) {
            case VIRIDIA -> viridia(a, b, c, detail, x, z);
            case NERIDIA -> neridia(a, b, detail, x, z, seed);
            case VULKAR -> vulkar(a, b, c, detail, x, z, seed);
        };
    }

    /**
     * Viridia: rolling jungle lowlands, teal highlands, winding rivers down to the sea level along the zero line of
     * {@code c}, and shallow seas where {@code a} is low. The origin is always dry land.
     */
    static double viridia(double a, double b, double c, double detail, double x, double z) {
        double h = 70 + a * 12 + detail * 3;
        double hills = smooth((b - 0.15) / 0.45);
        h += hills * (14 + 14 * Math.abs(detail));
        double sea = smooth((-a - 0.4) / 0.25);
        h = Mth.lerp(sea, h, 52 + detail * 3);
        // rivers: a channel 6–10 blocks wide cut to 3 blocks below the water line, with soft banks
        double r = Math.abs(c);
        double w = 0.028 + 0.01 * hills;
        if (r < w * 2.2) {
            double bed = VIRIDIA_SEA - 3 + Math.abs(detail);
            double k = r < w ? 1 : smooth(1 - (r - w) / (w * 1.2));
            h = Mth.lerp(k, h, Math.min(h, bed + (r < w ? 0 : 3)));
        }
        double home = smooth(1 - Math.sqrt(x * x + z * z) / 48);
        return Math.max(h, Mth.lerp(home, h, 68));
    }

    /**
     * Neridia: a warm ocean 20–45 blocks deep, long trenches 70 blocks deep along the zero line of {@code b} (vents and
     * abyssal nodules lie there: Selkie country), and an island in every 72-block cell (volcanic peaks with beaches and
     * reef shallows), so a ship is never far from land.
     */
    static double neridia(double a, double b, double detail, double x, double z, long seed) {
        double floor = 30 + a * 10 + detail * 2;
        double tr = 1 - Math.abs(b) / 0.035;
        if (tr > 0) floor -= 50 * smooth(tr * 1.4);
        return Math.max(floor, islands(x, z, detail, seed));
    }

    /** The highest island surface over (x, z), or -999. */
    static double islands(double x, double z, double detail, long seed) {
        int cx = Mth.floor(x / ISLAND_CELL), cz = Mth.floor(z / ISLAND_CELL);
        double best = -999;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                long h = hash(cx + dx, cz + dz, seed + 17);
                double px = (cx + dx + 0.3 + 0.4 * unit(h, 32)) * ISLAND_CELL;
                double pz = (cz + dz + 0.3 + 0.4 * unit(h, 48)) * ISLAND_CELL;
                if (cx + dx == 0 && cz + dz == 0) { px = 0; pz = 0; }   // the home island under the origin
                double r = 12 + 18 * unit(h, 0);
                double d2 = (x - px) * (x - px) + (z - pz) * (z - pz);
                if (d2 > r * r * 2.6) continue;
                double t = Math.sqrt(d2) / (r * (1 + 0.12 * detail));
                double peak = 4 + 26 * Math.pow(unit(h, 16), 1.6);
                double y;
                if (t < 1) {
                    y = NERIDIA_SEA + 2 + peak * Math.pow(1 - t, 1.5) + detail * 1.5;
                } else {
                    // beach and reef shelf: from just above the water down to the sea floor
                    double s = (t - 1) / 0.6;
                    y = NERIDIA_SEA + 2 - 14 * smooth(s) - 4 * s;
                }
                best = Math.max(best, y);
            }
        }
        return best;
    }

    /**
     * Vulkar: dark basalt plains, shield volcanoes, lava rivers along the zero line of {@code c} and lava lakes in the
     * lowlands (both below the lava level, 54). The origin is solid ground.
     */
    static double vulkar(double a, double b, double c, double detail, double x, double z, long seed) {
        double h = 68 + a * 9 + detail * 2.5;
        // stepped basalt terraces on the higher plains
        double up = smooth((b - 0.1) / 0.4);
        if (up > 0) h += up * (Math.floor((h - 60 + 6 * detail) / 4) * 4 - (h - 60)) + up * 8;
        h += volcanoes(x, z, seed);
        double lake = smooth((-a - 0.35) / 0.25);
        h = Mth.lerp(lake, h, VULKAR_LAVA - 5 + detail * 2);
        double r = Math.abs(c);
        if (r < 0.06) {
            double k = r < 0.025 ? 1 : smooth(1 - (r - 0.025) / 0.035);
            h = Mth.lerp(k, h, Math.min(h, VULKAR_LAVA - 3));
        }
        double home = smooth(1 - Math.sqrt(x * x + z * z) / 40);
        return Math.max(Math.max(h, Mth.lerp(home, h, 66)), 24);
    }

    static double volcanoes(double x, double z, long seed) {
        int cell = 240;
        int cx = Mth.floor(x / cell), cz = Mth.floor(z / cell);
        double best = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                long h = hash(cx + dx, cz + dz, seed + 41);
                if (unit(h, 0) > 0.6) continue;
                double r = 50 + 50 * unit(h, 16);
                double px = (cx + dx + 0.2 + 0.6 * unit(h, 32)) * cell;
                double pz = (cz + dz + 0.2 + 0.6 * unit(h, 48)) * cell;
                double d2 = (x - px) * (x - px) + (z - pz) * (z - pz);
                if (d2 >= r * r) continue;
                double t = Math.sqrt(d2) / r;
                double height = 28 + 34 * unit(h, 24);
                double cone = height * Math.pow(1 - t, 1.6);
                double caldera = t < 0.12 ? height * 0.35 * (1 - t / 0.12) : 0;
                best = Math.max(best, cone - caldera);
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ density functions

    /** Surface height of a column (2D). Cached per worker thread like WorldShapes.Height. */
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

    /**
     * Aetheris: floating islands — flat-topped, with an inverted rocky cone beneath — scattered between y 60 and 160
     * over an empty void (the luminous cloud sea is drawn in the sky below). One large island in every 72-block cell,
     * sometimes a satellite islet; a broad home island at the origin.
     */
    public record Islands(DensityFunction lumps, DensityFunction seed) implements DensityFunction {

        public static final KeyDispatchDataCodec<Islands> CODEC = KeyDispatchDataCodec.of(RecordCodecBuilder.mapCodec(i -> i.group(
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("lumps").forGetter(Islands::lumps),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("seed").forGetter(Islands::seed)
        ).apply(i, Islands::new)));

        private static final java.util.Map<DensityFunction, Long> SALTS = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

        long fieldSalt() {
            Long cached = SALTS.get(seed);
            if (cached != null) return cached;
            long v = (long) (seed.compute(new SinglePointContext(0, 0, 0)) * 1_000_000);
            SALTS.put(seed, v);
            return v;
        }

        /** One island: centre x, top y, centre z, radius, underside depth. */
        record Isle(double x, double y, double z, double r, double depth) {}

        static Isle isle(long s, int cx, int cz, int which) {
            long h = hash(cx * 2L + which, cz, s);
            if (which == 0 && cx == 0 && cz == 0) return new Isle(0, 100, 0, 38, 44);
            if (which == 1 && unit(h, 0) > 0.45) return null;
            double r = which == 0 ? 16 + 18 * unit(h, 16) : 6 + 7 * unit(h, 16);
            double px = (cx + 0.25 + 0.5 * unit(h, 32)) * SKY_CELL;
            double pz = (cz + 0.25 + 0.5 * unit(h, 48)) * SKY_CELL;
            double py = 72 + 80 * unit(h, 24);
            return new Isle(px, py, pz, r, r * (0.9 + 0.7 * unit(h, 8)));
        }

        /** Island density: positive inside an island. Cheap rejection by bounding box first. */
        static double density(Isle i, double x, double y, double z, double lump) {
            if (i == null) return -1;
            double dx = x - i.x, dz = z - i.z;
            double reach = i.r * 1.25;
            if (Math.abs(dx) > reach || Math.abs(dz) > reach || y > i.y + 8 || y < i.y - i.depth - 4) return -1;
            double t = Math.sqrt(dx * dx + dz * dz) / (i.r * (1 + lump));
            if (t >= 1) return -1;
            double top = i.y + 3 * (1 - t * t) + lump * 6;
            double bottom = i.y - i.depth * Math.pow(1 - t, 0.75);
            if (y > top) return (top - y) / 2;
            if (y < bottom) return (y - bottom) / 2;
            return Math.min(1, Math.min(top - y, y - bottom) / 2 + 0.2);
        }

        @Override
        public double compute(FunctionContext ctx) {
            int x = ctx.blockX(), y = ctx.blockY(), z = ctx.blockZ();
            if (y < 8 || y > 180) return -1;
            double lump = lumps.compute(ctx) * 0.25;
            long s = fieldSalt();
            int cx = Math.floorDiv(x, SKY_CELL), cz = Math.floorDiv(z, SKY_CELL);
            double best = -1;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    for (int which = 0; which < 2; which++) {
                        best = Math.max(best, density(isle(s, cx + dx, cz + dz, which), x, y, z, lump));
                    }
                }
            }
            return Mth.clamp(best, -1, 1);
        }

        @Override
        public void fillArray(double[] values, ContextProvider provider) {
            provider.fillAllDirectly(values, this);
        }

        @Override
        public DensityFunction mapAll(Visitor visitor) {
            return visitor.apply(new Islands(lumps.mapAll(visitor), seed.mapAll(visitor)));
        }

        @Override public double minValue() { return -1; }
        @Override public double maxValue() { return 1; }
        @Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return CODEC; }
    }
}
