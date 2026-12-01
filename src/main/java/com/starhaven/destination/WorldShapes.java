package com.starhaven.destination;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.starhaven.Starhaven;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;

/**
 * Terrain of the Stage 4 worlds. One height function with a {@code shape} per world (each a few named landforms built
 * from seeded noises and hashed layouts, like Mars), plus Europa's ice shell over its ocean and the asteroid belt's
 * drifting rocks. All of it is data-wired in {@code worldgen/noise_settings/<world>.json} (written by
 * {@code tools/data/generate_stage4_worlds.py}); a GameTest samples every shape for sane heights.
 */
public final class WorldShapes {

    public enum Shape { MERCURY, VENUS, EUROPA, TITAN, ENCELADUS }

    /** Methane "sea level" on Titan and lava level on Venus (blocks); Europa's ocean surface under the ice. */
    public static final int TITAN_LAKES = 62, VENUS_LAVA = 58, EUROPA_SEA = 46;

    private WorldShapes() {}

    public static void init() {
        Registry.register(BuiltInRegistries.DENSITY_FUNCTION_TYPE, Starhaven.id("world_height"), Height.CODEC.codec());
        Registry.register(BuiltInRegistries.DENSITY_FUNCTION_TYPE, Starhaven.id("europa_shell"), EuropaShell.CODEC.codec());
        Registry.register(BuiltInRegistries.DENSITY_FUNCTION_TYPE, Starhaven.id("asteroid_field"), AsteroidField.CODEC.codec());
    }

    // ------------------------------------------------------------------ helpers

    static long hash(long x, long z, long salt) {
        long h = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL ^ salt * 0x165667B19E3779F9L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return h;
    }

    static long hash3(long x, long y, long z, long salt) {
        return hash(hash(x, y, salt), z, salt + 7);
    }

    static double unit(long h, int shift) {
        return ((h >>> shift) & 0xFFFF) / 65535.0;
    }

    /** Salt for a layout cell: a hash of the cell, the layer and the world's own constant (see {@link #worldSalt}). */
    static long salt(long world, int cx, int cz, long layer) {
        return hash(cx, cz, world + layer * 31);
    }

    /** A per-world constant read once from a seeded noise, so crater and volcano layouts differ between worlds. */
    static long worldSalt(DensityFunction seed) {
        return (long) (seed.compute(new DensityFunction.SinglePointContext(7919, 0, 7907)) * 1_000_000_000L);
    }

    static double smooth(double t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /**
     * Impact craters of one size class: bowl, raised rim, ejecta apron, central peak for big ones. {@code depth} is
     * the bowl depth as a fraction of the radius (fresh airless craters ~0.4, softened icy ones ~0.2).
     */
    static double craters(double x, double z, int cell, double chance, double minR, double maxR, double depth, long layer, long seed) {
        int cx = Mth.floor(x / cell), cz = Mth.floor(z / cell);
        double total = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                long h = hash(cx + dx, cz + dz, salt(seed, cx + dx, cz + dz, layer));
                if (unit(h, 0) > chance) continue;
                double px = (cx + dx + 0.15 + 0.7 * unit(h, 32)) * cell;
                double pz = (cz + dz + 0.15 + 0.7 * unit(h, 48)) * cell;
                double d2 = (x - px) * (x - px) + (z - pz) * (z - pz);
                if (d2 >= maxR * maxR * 2.56) continue;   // beyond any crater's ejecta: skip the costly part
                double r = minR + (maxR - minR) * Math.pow(unit(h, 16), 1.6);
                double d = Math.sqrt(d2);
                if (d < r) {
                    double t = d / r;
                    total -= r * depth * (1 - t * t);
                    total += r * 0.12 * Math.max(0, t * t * t - 0.35);
                    if (r > 26 && t < 0.2) total += r * depth * 0.55 * (1 - t / 0.2);
                } else if (d < r * 1.6) {
                    double t = (d - r) / (r * 0.6);
                    total += r * 0.11 * (1 - t) * (1 - t);
                }
            }
        }
        return total;
    }

    /** Shield volcanoes with a summit caldera (Venus). */
    static double volcanoes(double x, double z, long seed) {
        int cell = 220;
        int cx = Mth.floor(x / cell), cz = Mth.floor(z / cell);
        double best = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                long h = hash(cx + dx, cz + dz, salt(seed, cx + dx, cz + dz, 41));
                if (unit(h, 0) > 0.55) continue;
                double r = 45 + 55 * unit(h, 16);
                double px = (cx + dx + 0.2 + 0.6 * unit(h, 32)) * cell;
                double pz = (cz + dz + 0.2 + 0.6 * unit(h, 48)) * cell;
                double d2 = (x - px) * (x - px) + (z - pz) * (z - pz);
                if (d2 >= r * r) continue;
                double d = Math.sqrt(d2);
                double height = 22 + 30 * unit(h, 24);
                double t = d / r;
                double cone = height * Math.pow(1 - t, 1.35);
                double caldera = t < 0.14 ? height * 0.45 * (1 - t / 0.14) : 0;
                best = Math.max(best, cone - caldera);
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ heights per world

    static double height(Shape shape, double a, double b, double c, double detail, double x, double z, long seed) {
        return switch (shape) {
            case MERCURY -> mercury(a, b, c, detail, x, z, seed);
            case VENUS -> venus(a, b, c, detail, x, z, seed);
            case EUROPA -> europa(a, b, c, detail);
            case TITAN -> titan(a, b, c, detail, x, z);
            case ENCELADUS -> enceladus(a, b, c, detail, x, z, seed);
        };
    }

    /**
     * Mercury: rolling, crater-saturated plains (craters on craters, all sizes, fresh and deep); smooth lava-flooded
     * basins; long lobate scarps — cliffs hundreds of blocks long where the shrinking planet's crust thrust over itself
     * — and deep shadowed valleys where ice survives.
     */
    static double mercury(double a, double b, double c, double detail, double x, double z, long seed) {
        double h = 70 + a * 9 + detail * 2.2;
        // lobate scarps: a winding cliff along the zero line of b, ~12 blocks high, sharp on one side
        h += 12 * smooth((b + 0.01) / 0.03);
        // shadowed valleys along the zero line of c
        double v = 1 - Math.abs(c) / 0.045;
        if (v > 0) h -= 22 * v * v;
        // smooth plains in a few broad lowlands: fewer craters there
        double flood = smooth((-a - 0.25) / 0.2);
        double cr = craters(x, z, 36, 0.75, 3, 8, 0.42, 1, seed) + craters(x, z, 96, 0.6, 9, 24, 0.40, 2, seed)
            + craters(x, z, 300, 0.55, 28, 64, 0.32, 3, seed);
        return Math.max(h + cr * (1 - 0.7 * flood), 22);
    }

    /**
     * Venus: smooth volcanic plains; folded tessera highlands with parallel ridges; great shield volcanoes; and long
     * fissures (rift valleys) that drop below the lava level and glow.
     */
    static double venus(double a, double b, double c, double detail, double x, double z, long seed) {
        double h = 66 + a * 7 + detail * 1.6;
        double tessera = smooth((a - 0.25) / 0.2);
        if (tessera > 0) {
            double ang = a * 3.0;
            double u = (x * Math.cos(ang) + z * Math.sin(ang)) / 7.0 + detail * 2.5;
            double fold = Math.pow(Math.abs(Math.sin(u)), 0.6);
            h += tessera * (10 + 9 * fold);
        }
        h += volcanoes(x, z, seed) * smooth((b + 0.1) / 0.4);
        double rift = 1 - Math.abs(c) / 0.022;
        if (rift > 0) h -= 20 * smooth(rift * 1.6);
        h += craters(x, z, 400, 0.25, 12, 30, 0.25, 5, seed);   // few, young craters: the surface is renewed
        return Math.max(h, 30);
    }

    /** Europa's ice surface: smooth plains crossed by double ridges, and blocky chaos terrain. */
    static double europa(double a, double b, double c, double detail) {
        double h = 80 + a * 16 + detail * 1.5;
        double rb = Math.abs(b);
        if (rb < 0.06) {
            // double ridge: two crests either side of a central trough, a few hundred metres apart in miniature
            double t = rb / 0.06;
            h += 10 * Math.sin(t * Math.PI) - 4 * smooth(1 - t * 3);
        }
        double chaos = smooth((c - 0.25) / 0.15);
        if (chaos > 0) h += chaos * (Math.floor((detail + 1) * 3) * 3 - 4);
        return h;
    }

    /** Titan: dark dune seas (long parallel dunes), plains of ice pebbles, and methane lakes in the lowlands. */
    static double titan(double a, double b, double c, double detail, double x, double z) {
        double h = 68 + a * 6 + detail * 1.4;
        double dunefield = smooth((a + 0.15) / 0.25) * smooth((0.55 - c) / 0.2);
        double d = Math.sin((x * 0.92 + z * 0.39) / 8.5 + b * 5);
        h += dunefield * 6 * Math.max(0, d) * Math.max(0, d);
        // lowlands hold the methane lakes (below the methane level, 62)
        double lake = smooth((-a - 0.08) / 0.18);
        h -= lake * 11;
        return h;
    }

    /** Enceladus: bright, gently cratered plains broken by the tiger stripes — deep, raised-flank fissures. */
    static double enceladus(double a, double b, double c, double detail, double x, double z, long seed) {
        double h = 75 + a * 14 + detail * 1.5;
        double rb = Math.abs(b);
        if (rb < 0.05) {
            double t = rb / 0.05;
            h += 3.5 * Math.sin(t * Math.PI);                 // raised flanks
            if (t < 0.35) h -= 16 * smooth(1 - t / 0.35);     // the fissure itself
        }
        h += craters(x, z, 120, 0.5, 6, 18, 0.2, 7, seed) * smooth((c + 0.2) / 0.3);   // the old north is cratered
        return h;
    }

    // ------------------------------------------------------------------ density functions

    /** Surface height of a column (2D; wrap it in {@code minecraft:cache_2d}). */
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
        /** The world's layout salt: computed once (the noises are seeded when the world loads, via mapAll). */
        private volatile long salt;
        private volatile boolean salted;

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

        Shape kind() {
            return kind;
        }

        private long salt() {
            if (!salted) {
                salt = worldSalt(detail);
                salted = true;
            }
            return salt;
        }

        /**
         * Terrain is sampled block by block and vanilla's {@code cache_2d} keeps only the last column, so each worker
         * thread keeps a small direct-mapped cache of recent columns (the height is a pure function of x and z).
         */
        private final ThreadLocal<ColumnCache> columns = ThreadLocal.withInitial(ColumnCache::new);

        @Override
        public double compute(FunctionContext ctx) {
            int x = ctx.blockX(), z = ctx.blockZ();
            ColumnCache cache = columns.get();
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

        @Override public double minValue() { return 0; }
        @Override public double maxValue() { return 320; }
        @Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return CODEC; }
    }

    /** A direct-mapped cache of 1,024 recent terrain columns (x, z → height), one per worker thread. */
    public static final class ColumnCache {
        public final long[] keys = new long[1024];
        public final double[] values = new double[1024];
        public final boolean[] filled = new boolean[1024];
        private Object owner;

        private static final ThreadLocal<ColumnCache> SHARED = ThreadLocal.withInitial(ColumnCache::new);

        /** This thread's cache for one height function (emptied when another function, e.g. another world, uses it). */
        public static ColumnCache forOwner(Object owner) {
            ColumnCache c = SHARED.get();
            if (c.owner != owner) {
                java.util.Arrays.fill(c.filled, false);
                c.owner = owner;
            }
            return c;
        }
    }

    /**
     * Europa: rock sea floor, a dark ocean (water below {@link #EUROPA_SEA}), and an ice shell 35–50 blocks thick on
     * top. Three ways down: open cracks (leads) that cut the whole shell along narrow lines, ice caves that wander down
     * through it and sometimes break into the ocean, and digging.
     */
    public record EuropaShell(DensityFunction surface, DensityFunction cracks, DensityFunction caves, DensityFunction seabed)
        implements DensityFunction {

        public static final KeyDispatchDataCodec<EuropaShell> CODEC = KeyDispatchDataCodec.of(RecordCodecBuilder.mapCodec(i -> i.group(
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("surface").forGetter(EuropaShell::surface),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("cracks").forGetter(EuropaShell::cracks),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("caves").forGetter(EuropaShell::caves),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("seabed").forGetter(EuropaShell::seabed)
        ).apply(i, EuropaShell::new)));

        /** Bottom of the ice shell (always under the ocean surface, so the ocean touches the ice). */
        public static double iceBottom(double seabedNoise) {
            return 38 + seabedNoise * 5;
        }

        public static double seabed(double seabedNoise) {
            return -12 + seabedNoise * 14;
        }

        @Override
        public double compute(FunctionContext ctx) {
            double y = ctx.blockY();
            double sb = seabed.compute(ctx);
            double floor = seabed(sb);
            if (y < floor) return 1;
            double top = surface.compute(ctx);
            double bottom = iceBottom(sb);
            if (y < bottom || y >= top) return -1;
            // a lead: the whole shell is open along narrow lines (2–4 blocks wide)
            if (Math.abs(cracks.compute(ctx)) < 0.011) return -1;
            // ice caves inside the shell (not breaking the top 3 blocks)
            if (y < top - 3 && caves.compute(ctx) > 0.58) return -1;
            return 1;
        }

        @Override
        public void fillArray(double[] values, ContextProvider provider) {
            provider.fillAllDirectly(values, this);
        }

        @Override
        public DensityFunction mapAll(Visitor visitor) {
            return visitor.apply(new EuropaShell(surface.mapAll(visitor), cracks.mapAll(visitor), caves.mapAll(visitor), seabed.mapAll(visitor)));
        }

        @Override public double minValue() { return -1; }
        @Override public double maxValue() { return 1; }
        @Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return CODEC; }
    }

    /**
     * The asteroid belt: rocks of 4–16 blocks radius (a few giants up to 28) scattered through a 3D grid, lumpy from a
     * 3D noise, between y 16 and 220. A large asteroid always sits at the origin so arriving ships find ground.
     */
    public record AsteroidField(DensityFunction lumps, DensityFunction seed) implements DensityFunction {

        public static final KeyDispatchDataCodec<AsteroidField> CODEC = KeyDispatchDataCodec.of(RecordCodecBuilder.mapCodec(i -> i.group(
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("lumps").forGetter(AsteroidField::lumps),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("seed").forGetter(AsteroidField::seed)
        ).apply(i, AsteroidField::new)));

        static final int CELL = 44;

        /** The noises are seeded once per world (mapAll makes a new instance), so the salt is cached per instance. */
        private static final java.util.Map<DensityFunction, Long> SALTS = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

        long fieldSalt() {
            Long cached = SALTS.get(seed);
            if (cached != null) return cached;
            long v = (long) (seed.compute(new SinglePointContext(0, 0, 0)) * 1_000_000);
            SALTS.put(seed, v);
            return v;
        }

        @Override
        public double compute(FunctionContext ctx) {
            int x = ctx.blockX(), y = ctx.blockY(), z = ctx.blockZ();
            if (y < 8 || y > 232) return -1;
            double lump = lumps.compute(ctx) * 0.22;
            double best = -1;
            // the home asteroid at the origin (ships moor here first)
            double home = 1 - Math.sqrt(x * (double) x + (y - 90.0) * (y - 90.0) * 1.6 + z * (double) z) / (26 * (1 + lump));
            best = Math.max(best, home);
            int cx = Math.floorDiv(x, CELL), cy = Math.floorDiv(y, CELL), cz = Math.floorDiv(z, CELL);
            long s = fieldSalt();
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        long h = hash3(cx + dx, cy + dy, cz + dz, s);
                        if (unit(h, 0) > 0.42) continue;
                        double r = 4 + 12 * Math.pow(unit(h, 16), 1.8);
                        if (unit(h, 40) < 0.04) r = 18 + 10 * unit(h, 24);
                        double px = (cx + dx + 0.2 + 0.6 * unit(h, 32)) * CELL;
                        double py = (cy + dy + 0.2 + 0.6 * unit(h, 48)) * CELL;
                        double pz = (cz + dz + 0.2 + 0.6 * unit(h, 8)) * CELL;
                        double sq = 0.7 + 0.6 * unit(h, 28);   // squashed or stretched
                        double d = Math.sqrt((x - px) * (x - px) + (y - py) * (y - py) * sq * sq + (z - pz) * (z - pz));
                        best = Math.max(best, 1 - d / (r * (1 + lump)));
                    }
                }
            }
            return Mth.clamp(best * 4, -1, 1);
        }

        @Override
        public void fillArray(double[] values, ContextProvider provider) {
            provider.fillAllDirectly(values, this);
        }

        @Override
        public DensityFunction mapAll(Visitor visitor) {
            return visitor.apply(new AsteroidField(lumps.mapAll(visitor), seed.mapAll(visitor)));
        }

        @Override public double minValue() { return -1; }
        @Override public double maxValue() { return 1; }
        @Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return CODEC; }
    }
}
