package com.starhaven.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.starhaven.Starhaven;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.DensityFunction;

import java.util.stream.Stream;

/**
 * Mars: one terrain model shared by the shape of the land and the choice of region, so a canyon region is always where
 * the canyon is and a basin is always low.
 *
 * <p>Five seeded noises (datapack {@code worldgen/noise/mars_*}) drive everything and are wired into the noise router
 * as the climate parameters, so {@link Regions} (the biome source) reads exactly the values {@link Height} used:
 * <ul>
 *   <li>{@code continents}: highlands (+) and low basins (-)</li>
 *   <li>{@code erosion}: how rugged — mountain ranges where high</li>
 *   <li>{@code ridges}: the canyon network — canyons run where it crosses zero</li>
 *   <li>{@code temperature}: latitude — polar caps where very low</li>
 *   <li>{@code vegetation}: volcanism — volcanic provinces where high</li>
 * </ul>
 * plus a small {@code detail} noise for texture and to seed the crater and volcano layout.
 */
public final class MarsTerrain {

    public static final double BASE = 70;

    /** Region thresholds (shared by terrain and biome source; climate values are noise values). */
    /** Tuned from 2,304 seeded samples (Stage3GameTests): plains ~41 %, highlands ~27 %, volcanic ~9 %, polar ~8 %,
     *  basins ~8 %, canyons ~7 %. */
    static final double POLAR = -0.40, VOLCANIC = 0.30, BASIN = -0.18, HIGHLAND = 0.32, RUGGED = 0.33, CANYON = 0.065;

    private MarsTerrain() {}

    public static void init() {
        Registry.register(BuiltInRegistries.DENSITY_FUNCTION_TYPE, Starhaven.id("mars_height"), Height.CODEC.codec());
        Registry.register(BuiltInRegistries.DENSITY_FUNCTION_TYPE, Starhaven.id("mars_solid"), Solid.CODEC.codec());
        Registry.register(BuiltInRegistries.BIOME_SOURCE, Starhaven.id("mars"), Regions.CODEC);
    }

    // ------------------------------------------------------------------ shape

    static double smooth(double t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    /** 0..1: how deep in a canyon (x, z) lies, from the ridges value; fades out over basins. */
    public static double canyonness(double ridges, double continents) {
        double c = smooth(1 - Math.abs(ridges) / CANYON);
        return c * smooth((continents - BASIN) / 0.18);
    }

    public static double height(double c, double e, double w, double t, double v, double detail, double x, double z,
                                DensityFunction seed) {
        double h = BASE + c * 16 + detail * 3.5;
        // basins: broad, smooth, dust-filled floors
        if (c < BASIN + 0.15) {
            double k = smooth((BASIN + 0.15 - c) / 0.3);
            h = Mth.lerp(k, h, BASE - 12 + detail * 1.2);
        }
        // mountain ranges in rugged highlands: ridged peaks
        double m = Math.max(0, e - 0.2) / 0.8;
        if (m > 0) {
            double ridge = 1 - Math.abs(detail);
            h += Math.pow(m, 1.4) * 44 * (0.55 + 0.45 * ridge) * smooth((c + 0.2) / 0.4);
        }
        // volcanic provinces: a broad shield rise studded with cones and calderas
        if (v > VOLCANIC - 0.1) {
            double k = smooth((v - VOLCANIC + 0.1) / 0.5);
            h += k * k * 22 + k * volcanoes(x, z, seed) + k * shieldVolcano(x, z, seed);
        }
        // mesas, buttes and needle spires: the landmarks of the highlands (and a few on the plains and canyon floors)
        double rugged = Mth.clamp(Math.max(m, smooth((c - HIGHLAND + 0.15) / 0.3)), 0, 1);
        h += mesas(x, z, seed, 0.12 + 0.35 * rugged);
        h += spires(x, z, seed, 0.06 + 0.3 * rugged + 0.25 * canyonness(w, c));
        // polar caps: a raised ice plateau of irregular layered steps
        if (t < POLAR + 0.1) {
            double k = smooth((POLAR + 0.1 - t) / 0.25);
            double cap = h + 8 * k + terrace(Math.max(0, h - 60), 3.5 + 2.5 * Math.abs(detail)) - Math.max(0, h - 60);
            h = Mth.lerp(k, h, cap);
        }
        // impact craters (fewer and gentler on the dusty basin floors)
        double craterScale = 0.75 * (1 - 0.6 * smooth((BASIN - c) / 0.2));
        h += craters(x, z, seed) * craterScale;
        // canyons: terraced walls stepping down to a floor (layered sediment shows on every step)
        double cy = canyonness(w, c);
        if (cy > 0) {
            // deep, wide canyons whose walls step down in ledges of uneven height (not a regular staircase)
            double depth = 48 * Math.pow(cy, 0.75);
            h -= terrace(depth, 4.5 + 4 * (0.5 + 0.5 * detail));
        }
        return Math.max(h, 20);
    }

    private static long hash(long x, long z, long salt) {
        long h = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL ^ salt * 0x165667B19E3779F9L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return h;
    }

    private static double unit(long h, int shift) {
        return ((h >>> shift) & 0xFFFF) / 65535.0;
    }

    /** A per-world salt for a cell, read from the seeded detail noise so layouts differ between worlds. */
    private static long salt(DensityFunction seed, int cx, int cz, long layer) {
        if (seed == null) return layer;
        double n = seed.compute(new DensityFunction.SinglePointContext(cx * 7919, 0, cz * 7907));
        return layer * 31 + (long) (n * 1_000_000);
    }

    static double craters(double x, double z, DensityFunction seed) {
        return craterLayer(x, z, 72, 0.4, 6, 18, 11, seed) + craterLayer(x, z, 240, 0.45, 24, 46, 12, seed) + giantCrater(x, z, seed);
    }

    /**
     * A terrace: mostly flat ledges joined by steep risers. Unlike floor(), the riser keeps a little slope, and the
     * step height can change from place to place.
     */
    static double terrace(double v, double step) {
        double k = v / step, f = k - Math.floor(k);
        return (Math.floor(k) + Math.pow(f, 3.0)) * step;
    }

    /** Rare giant impact basins (one in a few 1,024-block cells): terraced inner walls, a broad rim, a central massif. */
    static double giantCrater(double x, double z, DensityFunction seed) {
        int cell = 1024;
        int cx = Mth.floor(x / cell), cz = Mth.floor(z / cell);
        double total = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                long h = hash(cx + dx, cz + dz, salt(seed, cx + dx, cz + dz, 31));
                if (unit(h, 0) > 0.55) continue;
                double r = 90 + 70 * unit(h, 16);
                double px = (cx + dx + 0.25 + 0.5 * unit(h, 32)) * cell;
                double pz = (cz + dz + 0.25 + 0.5 * unit(h, 48)) * cell;
                double d = Math.sqrt((x - px) * (x - px) + (z - pz) * (z - pz));
                if (d > r * 1.7) continue;
                double t = d / r;
                if (t < 1) {
                    double bowl = r * 0.22 * (1 - Math.pow(t, 2.6));
                    total -= terrace(bowl, 6);                                         // stepped slump terraces
                    if (t < 0.16) total += r * 0.16 * Math.pow(1 - t / 0.16, 0.8);     // central massif
                    total += r * 0.10 * Math.pow(t, 6);                                // rising to the rim
                } else {
                    double u = (t - 1) / 0.7;
                    total += r * 0.10 * (1 - u) * (1 - u);                             // ejecta apron
                }
            }
        }
        return total;
    }

    /** Flat-topped mesas and buttes with steep sides and a ledge partway down. {@code density} 0..1. */
    static double mesas(double x, double z, DensityFunction seed, double density) {
        int cell = 150;
        int cx = Mth.floor(x / cell), cz = Mth.floor(z / cell);
        double best = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                long h = hash(cx + dx, cz + dz, salt(seed, cx + dx, cz + dz, 41));
                if (unit(h, 0) > density) continue;
                double r = 12 + 26 * unit(h, 16);
                double height = 14 + 22 * unit(h, 24);
                double px = (cx + dx + 0.2 + 0.6 * unit(h, 32)) * cell;
                double pz = (cz + dz + 0.2 + 0.6 * unit(h, 48)) * cell;
                // slightly lobed outline
                double ang = Math.atan2(z - pz, x - px);
                double rr = r * (1 + 0.18 * Math.sin(ang * 3 + unit(h, 8) * 6) + 0.08 * Math.sin(ang * 7));
                double d = Math.sqrt((x - px) * (x - px) + (z - pz) * (z - pz)) / rr;
                if (d >= 1.25) continue;
                double top = smooth((1.0 - d) / 0.12);                                 // cap
                double ledge = smooth((1.25 - d) / 0.1) * 0.35;                         // talus ledge
                best = Math.max(best, height * Math.max(top, ledge));
            }
        }
        return best;
    }

    /** Needle spires and rock towers, a few blocks wide and up to 40 tall. {@code density} 0..1. */
    static double spires(double x, double z, DensityFunction seed, double density) {
        int cell = 56;
        int cx = Mth.floor(x / cell), cz = Mth.floor(z / cell);
        double best = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                long h = hash(cx + dx, cz + dz, salt(seed, cx + dx, cz + dz, 51));
                if (unit(h, 0) > density) continue;
                double r = 3 + 5 * unit(h, 16);
                double height = 12 + 30 * unit(h, 24);
                double px = (cx + dx + 0.15 + 0.7 * unit(h, 32)) * cell;
                double pz = (cz + dz + 0.15 + 0.7 * unit(h, 48)) * cell;
                double d = Math.sqrt((x - px) * (x - px) + (z - pz) * (z - pz));
                if (d >= r * 2.2) continue;
                double t = d / r;
                double spire = t < 1 ? height * Math.pow(1 - t, 0.55) : 0;
                double base = height * 0.18 * Math.max(0, 1 - (t - 0.6) / 1.6);          // rubble skirt
                best = Math.max(best, Math.max(spire, base));
            }
        }
        return best;
    }

    /** One great shield volcano per ~900 blocks of volcanic ground: a vast gentle cone with a deep summit caldera. */
    static double shieldVolcano(double x, double z, DensityFunction seed) {
        int cell = 900;
        int cx = Mth.floor(x / cell), cz = Mth.floor(z / cell);
        double best = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                long h = hash(cx + dx, cz + dz, salt(seed, cx + dx, cz + dz, 61));
                if (unit(h, 0) > 0.8) continue;
                double r = 150 + 90 * unit(h, 16);
                double height = 55 + 30 * unit(h, 24);
                double px = (cx + dx + 0.3 + 0.4 * unit(h, 32)) * cell;
                double pz = (cz + dz + 0.3 + 0.4 * unit(h, 48)) * cell;
                double d = Math.sqrt((x - px) * (x - px) + (z - pz) * (z - pz));
                if (d >= r) continue;
                double t = d / r;
                double cone = height * Math.pow(1 - t, 1.35);
                double caldera = t < 0.12 ? height * 0.3 * terrace((1 - t / 0.12) * 10, 3.3) / 10 : 0;
                best = Math.max(best, cone - caldera);
            }
        }
        return best;
    }

    private static double craterLayer(double x, double z, int cell, double chance, double minR, double maxR, long layer,
                                      DensityFunction seed) {
        int cx = Mth.floor(x / cell), cz = Mth.floor(z / cell);
        double total = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                long h = hash(cx + dx, cz + dz, salt(seed, cx + dx, cz + dz, layer));
                if (unit(h, 0) > chance) continue;
                double r = minR + (maxR - minR) * Math.pow(unit(h, 16), 1.5);
                double px = (cx + dx + 0.15 + 0.7 * unit(h, 32)) * cell;
                double pz = (cz + dz + 0.15 + 0.7 * unit(h, 48)) * cell;
                double d = Math.sqrt((x - px) * (x - px) + (z - pz) * (z - pz));
                if (d < r) {
                    double t = d / r;
                    total -= r * 0.32 * (1 - t * t);              // bowl (shallower than the Moon's: eroded)
                    total += r * 0.09 * Math.max(0, t * t * t - 0.4);
                    if (r > 30 && t < 0.18) total += r * 0.18 * (1 - t / 0.18); // central peak in big craters
                } else if (d < r * 1.5) {
                    double t = (d - r) / (r * 0.5);
                    total += r * 0.1 * (1 - t) * (1 - t);
                }
            }
        }
        return total;
    }

    /** Volcanic cones with a summit caldera (only inside volcanic provinces; scaled by the caller). */
    static double volcanoes(double x, double z, DensityFunction seed) {
        int cell = 128;
        int cx = Mth.floor(x / cell), cz = Mth.floor(z / cell);
        double best = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                long h = hash(cx + dx, cz + dz, salt(seed, cx + dx, cz + dz, 21));
                if (unit(h, 0) > 0.7) continue;
                double r = 22 + 30 * unit(h, 16);
                double height = 14 + 26 * unit(h, 24);
                double px = (cx + dx + 0.2 + 0.6 * unit(h, 32)) * cell;
                double pz = (cz + dz + 0.2 + 0.6 * unit(h, 48)) * cell;
                double d = Math.sqrt((x - px) * (x - px) + (z - pz) * (z - pz));
                if (d >= r) continue;
                double t = d / r;
                double cone = height * Math.pow(1 - t, 1.6);
                double caldera = t < 0.18 ? height * 0.35 * (1 - t / 0.18) : 0;
                best = Math.max(best, cone - caldera);
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ density functions

    /** Surface height of a column (2D; wrap in {@code minecraft:cache_2d}). */
    public record Height(DensityFunction continents, DensityFunction erosion, DensityFunction ridges,
                         DensityFunction temperature, DensityFunction volcanism, DensityFunction detail)
        implements DensityFunction {

        public static final KeyDispatchDataCodec<Height> CODEC = KeyDispatchDataCodec.of(RecordCodecBuilder.mapCodec(i -> i.group(
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("continents").forGetter(Height::continents),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("erosion").forGetter(Height::erosion),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("ridges").forGetter(Height::ridges),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("temperature").forGetter(Height::temperature),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("volcanism").forGetter(Height::volcanism),
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("detail").forGetter(Height::detail)
        ).apply(i, Height::new)));

        @Override
        public double compute(FunctionContext ctx) {
            // sampled block by block, and vanilla's cache_2d keeps one column: a per-thread cache of recent columns
            int x = ctx.blockX(), z = ctx.blockZ();
            var cache = com.starhaven.destination.WorldShapes.ColumnCache.forOwner(this);
            int slot = ((x & 31) << 5) | (z & 31);
            long key = ((long) x << 32) | (z & 0xFFFFFFFFL);
            if (cache.filled[slot] && cache.keys[slot] == key) return cache.values[slot];
            double v = height(continents.compute(ctx), erosion.compute(ctx), ridges.compute(ctx), temperature.compute(ctx),
                volcanism.compute(ctx), detail.compute(ctx), x, z, detail);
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
            return visitor.apply(new Height(continents.mapAll(visitor), erosion.mapAll(visitor), ridges.mapAll(visitor),
                temperature.mapAll(visitor), volcanism.mapAll(visitor), detail.mapAll(visitor)));
        }

        @Override
        public double minValue() {
            return 0;
        }

        @Override
        public double maxValue() {
            return 320;
        }

        @Override
        public KeyDispatchDataCodec<? extends DensityFunction> codec() {
            return CODEC;
        }
    }

    /** Solid below the column height. */
    public record Solid(DensityFunction height) implements DensityFunction {

        public static final KeyDispatchDataCodec<Solid> CODEC = KeyDispatchDataCodec.of(RecordCodecBuilder.mapCodec(i -> i.group(
            DensityFunction.HOLDER_HELPER_CODEC.fieldOf("height").forGetter(Solid::height)
        ).apply(i, Solid::new)));

        @Override
        public double compute(FunctionContext ctx) {
            return Mth.clamp((height.compute(ctx) - ctx.blockY()) / 3.0, -1.0, 1.0);
        }

        @Override
        public void fillArray(double[] values, ContextProvider provider) {
            provider.fillAllDirectly(values, this);
        }

        @Override
        public DensityFunction mapAll(Visitor visitor) {
            return visitor.apply(new Solid(height.mapAll(visitor)));
        }

        @Override
        public double minValue() {
            return -1;
        }

        @Override
        public double maxValue() {
            return 1;
        }

        @Override
        public KeyDispatchDataCodec<? extends DensityFunction> codec() {
            return CODEC;
        }
    }

    // ------------------------------------------------------------------ regions

    public enum Region { PLAINS, CANYONS, HIGHLANDS, POLAR, VOLCANIC, BASIN }

    /** Which region the climate values (as noise values) describe. Order matters: canyons cut through everything. */
    public static Region region(double c, double e, double w, double t, double v) {
        if (t < POLAR) return Region.POLAR;
        if (canyonness(w, c) > 0.35) return Region.CANYONS;
        if (v > VOLCANIC) return Region.VOLCANIC;
        if (c < BASIN) return Region.BASIN;
        if (c > HIGHLAND || e > RUGGED) return Region.HIGHLANDS;
        return Region.PLAINS;
    }

    /** The Mars biome source: the region of the column, from the same noises the terrain uses. */
    public static final class Regions extends BiomeSource {

        public static final MapCodec<Regions> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Biome.CODEC.fieldOf("plains").forGetter(r -> r.plains),
            Biome.CODEC.fieldOf("canyons").forGetter(r -> r.canyons),
            Biome.CODEC.fieldOf("highlands").forGetter(r -> r.highlands),
            Biome.CODEC.fieldOf("polar").forGetter(r -> r.polar),
            Biome.CODEC.fieldOf("volcanic").forGetter(r -> r.volcanic),
            Biome.CODEC.fieldOf("basin").forGetter(r -> r.basin)
        ).apply(i, Regions::new));

        private final Holder<Biome> plains, canyons, highlands, polar, volcanic, basin;

        public Regions(Holder<Biome> plains, Holder<Biome> canyons, Holder<Biome> highlands, Holder<Biome> polar,
                       Holder<Biome> volcanic, Holder<Biome> basin) {
            this.plains = plains;
            this.canyons = canyons;
            this.highlands = highlands;
            this.polar = polar;
            this.volcanic = volcanic;
            this.basin = basin;
        }

        @Override
        protected MapCodec<? extends BiomeSource> codec() {
            return CODEC;
        }

        @Override
        protected Stream<Holder<Biome>> collectPossibleBiomes() {
            return Stream.of(plains, canyons, highlands, polar, volcanic, basin);
        }

        @Override
        public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
            Climate.TargetPoint p = sampler.sample(x, y, z);
            Region r = region(Climate.unquantizeCoord(p.continentalness()), Climate.unquantizeCoord(p.erosion()),
                Climate.unquantizeCoord(p.weirdness()), Climate.unquantizeCoord(p.temperature()),
                Climate.unquantizeCoord(p.humidity()));
            return switch (r) {
                case PLAINS -> plains;
                case CANYONS -> canyons;
                case HIGHLANDS -> highlands;
                case POLAR -> polar;
                case VOLCANIC -> volcanic;
                case BASIN -> basin;
            };
        }
    }
}
