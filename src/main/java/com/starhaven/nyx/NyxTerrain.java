package com.starhaven.nyx;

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
 * Terrain of the Nyx worlds (Stage 6G), data-wired in {@code worldgen/noise_settings/<world>.json} (written by
 * {@code tools/data/generate_stage6_nyx_worlds.py}): one density function, {@code starhaven:nyx_terrain}, that is solid
 * below a column height built from seeded 2D noises and hashed layouts, with cave tunnels and chambers cut from two
 * interpolated 3D noises below the surface. Cheap: the height is cached per column, the cave noises are interpolated
 * by the noise chunk (cell corners only).
 * <ul>
 * <li><b>Noctis</b>: dark forested hills around {@value #NOCTIS_BASE}, deep winding valleys cut down to luminous lakes
 *     (water level {@value #NOCTIS_SEA}), lake basins, needle-like rock spires, and caverns from y {@value #NOCTIS_CAVE_MIN}
 *     up to 8 below the surface (above the water line, so they stay dry).</li>
 * <li><b>Glacius</b>: frozen plains near y 78, massive ridged ice mountains up to ~200, low geothermal vales, and ice
 *     caves through the deep ice down to bedrock (no sea: nothing floods them).</li>
 * <li><b>Umbra</b>: dark plains warped into twisted ridges, and rift valleys 60 blocks deep; its floating rocks are
 *     placed by a feature (NyxFeatures). No caves.</li>
 * </ul>
 * The origin of every world is level, dry ground (a ship lands there). GameTests (NyxGameTests) sample every shape.
 */
public final class NyxTerrain {

    public enum Shape { NOCTIS, GLACIUS, UMBRA }

    public static final int NOCTIS_BASE = 92, NOCTIS_SEA = 46, NOCTIS_CAVE_MIN = 48, GLACIUS_BASE = 78, UMBRA_BASE = 84;
    public static final int SPIRE_CELL = 56;

    private NyxTerrain() {}

    public static void init() {
        Registry.register(BuiltInRegistries.DENSITY_FUNCTION_TYPE, Starhaven.id("nyx_terrain"), Terrain.CODEC.codec());
    }

    // ------------------------------------------------------------------ helpers (same mixing as the Halcyon terrain)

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

    public static double height(Shape shape, double a, double b, double c, double detail, double x, double z, long seed) {
        return switch (shape) {
            case NOCTIS -> noctis(a, b, c, detail, x, z, seed);
            case GLACIUS -> glacius(a, b, c, detail, x, z);
            case UMBRA -> umbra(a, b, c, detail, x, z);
        };
    }

    static double home(double h, double x, double z, double flat, double radius) {
        double k = smooth(1 - Math.max(0, Math.sqrt(x * x + z * z) - 20) / (radius - 20));   // flat within 20 blocks
        return Mth.lerp(k, h, flat);
    }

    /** Noctis: hills, valleys down to the luminous lakes, lake basins and rock spires. */
    static double noctis(double a, double b, double c, double detail, double x, double z, long seed) {
        double h = NOCTIS_BASE + a * 10 + detail * 3;
        double hills = smooth((b - 0.1) / 0.5);
        h += hills * (16 + 10 * Math.abs(detail));
        double basin = smooth((-a - 0.5) / 0.2);
        h = Mth.lerp(basin, h, NOCTIS_SEA - 4 + detail * 2);
        // valleys: steep-walled, a lake 2-6 deep along the floor
        double r = Math.abs(c), w = 0.032;
        if (r < w * 2.6) {
            double floor = NOCTIS_SEA - 5 + Math.abs(detail) * 3;
            double k = r < w ? 1 : Math.sqrt(smooth(1 - (r - w) / (w * 1.6)));
            h = Mth.lerp(k, h, Math.min(h, floor));
        }
        h = Math.max(h, spires(x, z, seed, h));
        return home(h, x, z, NOCTIS_BASE, 48);
    }

    /** The needle spires of Noctis: one in most 56-block cells, 18-44 blocks over the ground around it. */
    static double spires(double x, double z, long seed, double ground) {
        int cx = Mth.floor(x / SPIRE_CELL), cz = Mth.floor(z / SPIRE_CELL);
        double best = -999;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            long h = hash(cx + dx, cz + dz, seed + 61);
            if (unit(h, 0) > 0.55) continue;
            double px = (cx + dx + 0.2 + 0.6 * unit(h, 32)) * SPIRE_CELL, pz = (cz + dz + 0.2 + 0.6 * unit(h, 48)) * SPIRE_CELL;
            if (px * px + pz * pz < 60 * 60) continue;           // never on the landing ground
            double rad = 2.5 + 2.5 * unit(h, 16);
            double d = Math.sqrt((x - px) * (x - px) + (z - pz) * (z - pz));
            if (d > rad * 1.8) continue;
            double tall = 18 + 26 * unit(h, 24);
            double t = d / rad;
            double y = t < 1 ? ground + tall * (1 - Math.pow(t, 3)) : ground + 3 * (1.8 - t) / 0.8;   // a flared foot
            best = Math.max(best, y);
        }
        return best;
    }

    /** Glacius: frozen plains, ridged ice mountains along the zero line of c, geothermal vales where a is low. */
    static double glacius(double a, double b, double c, double detail, double x, double z) {
        double h = GLACIUS_BASE + a * 6 + detail * 2;
        double mount = smooth((b - 0.05) / 0.5);
        double ridge = Math.pow(Math.max(0, 1 - Math.abs(c) * 1.3), 1.5);
        h += mount * (30 + 125 * ridge + 6 * detail);
        double vale = smooth((-a - 0.22) / 0.2);
        h = Mth.lerp(vale, h, 63 + detail * 2);
        return home(h, x, z, GLACIUS_BASE, 48);
    }

    /** Umbra: dark plains folded into twisted ridges, rift valleys 60 blocks deep along the zero line of c. */
    static double umbra(double a, double b, double c, double detail, double x, double z) {
        double h = UMBRA_BASE + a * 8 + detail * 3;
        double warp = smooth((b + 0.1) / 0.6);
        double wx = x + 40 * a, wz = z - 40 * b;
        double fold = Math.abs(Math.sin(wx / 23.0) * Math.cos(wz / 19.0));
        h += warp * (6 + 18 * fold * fold);
        double r = Math.abs(c), w = 0.04;
        if (r < w * 2.2) {
            double floor = 24 + detail * 3;
            double k = r < w ? 1 : Math.sqrt(smooth(1 - (r - w) / (w * 1.2)));
            h = Mth.lerp(k, h, Math.min(h, floor));
        }
        return home(h, x, z, UMBRA_BASE, 44);
    }

    /** Whether a solid point below the surface is cut out as a cave (tunnels where both cave noises are near zero,
     *  chambers where the second is high and the first is calm). */
    public static boolean cave(Shape shape, double ca, double cb, int y, double surface) {
        if (shape == Shape.UMBRA) return false;
        int min = shape == Shape.NOCTIS ? NOCTIS_CAVE_MIN : -54;
        int roof = shape == Shape.NOCTIS ? 8 : 10;
        if (y < min || y > surface - roof) return false;
        double fade = Math.min(1, Math.min((y - min) / 6.0, (surface - roof - y) / 6.0));
        double tunnel = shape == Shape.NOCTIS ? 0.075 : 0.09;
        if (Math.max(Math.abs(ca), Math.abs(cb)) < tunnel * fade) return true;
        double chamber = shape == Shape.NOCTIS ? 0.62 : 0.55;
        return cb > chamber + 0.25 * (1 - fade) && Math.abs(ca) < 0.35;
    }

    // ------------------------------------------------------------------ the density function

    public static final class Terrain implements DensityFunction {

        public static final KeyDispatchDataCodec<Terrain> CODEC = KeyDispatchDataCodec.of(RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.fieldOf("shape").forGetter(Terrain::shape),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("a").forGetter(Terrain::a),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("b").forGetter(Terrain::b),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("c").forGetter(Terrain::c),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("detail").forGetter(Terrain::detail),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("cave_a").forGetter(Terrain::caveA),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("cave_b").forGetter(Terrain::caveB)
        ).apply(i, Terrain::new)));

        private final String shape;
        private final Shape kind;
        private final DensityFunction a, b, c, detail, caveA, caveB;
        private volatile long salt;
        private volatile boolean salted;
        private final ThreadLocal<WorldShapes.ColumnCache> columns = ThreadLocal.withInitial(WorldShapes.ColumnCache::new);

        public Terrain(String shape, DensityFunction a, DensityFunction b, DensityFunction c, DensityFunction detail,
                       DensityFunction caveA, DensityFunction caveB) {
            this.shape = shape;
            this.kind = Shape.valueOf(shape.toUpperCase(java.util.Locale.ROOT));
            this.a = a;
            this.b = b;
            this.c = c;
            this.detail = detail;
            this.caveA = caveA;
            this.caveB = caveB;
        }

        public String shape() { return shape; }
        public DensityFunction a() { return a; }
        public DensityFunction b() { return b; }
        public DensityFunction c() { return c; }
        public DensityFunction detail() { return detail; }
        public DensityFunction caveA() { return caveA; }
        public DensityFunction caveB() { return caveB; }

        private long salt() {
            if (!salted) {
                salt = worldSalt(detail);
                salted = true;
            }
            return salt;
        }

        /** The column's surface height (cached per worker thread). */
        public double surface(FunctionContext ctx) {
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
        public double compute(FunctionContext ctx) {
            double h = surface(ctx);
            int y = ctx.blockY();
            double d = Mth.clamp((h - y) / 3.0, -1.0, 1.0);
            if (d <= 0 || kind == Shape.UMBRA) return d;
            if (cave(kind, caveA.compute(ctx), caveB.compute(ctx), y, h)) return -0.5;
            return d;
        }

        @Override
        public void fillArray(double[] values, ContextProvider provider) {
            provider.fillAllDirectly(values, this);
        }

        @Override
        public DensityFunction mapAll(Visitor visitor) {
            return visitor.apply(new Terrain(shape, a.mapAll(visitor), b.mapAll(visitor), c.mapAll(visitor), detail.mapAll(visitor),
                caveA.mapAll(visitor), caveB.mapAll(visitor)));
        }

        @Override public double minValue() { return -1; }
        @Override public double maxValue() { return 1; }
        @Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return CODEC; }
    }
}
