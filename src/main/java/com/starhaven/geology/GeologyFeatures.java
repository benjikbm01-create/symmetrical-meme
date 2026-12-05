package com.starhaven.geology;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.starhaven.Starhaven;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.material.Fluids;

import java.util.ArrayList;
import java.util.List;

/**
 * Stage 7C geology: five small, cheap, data-configured world features that give the plainer worlds landforms worth
 * walking to (each world's blocks and frequencies are data, written by {@code tools/data/generate_stage7_geology.py};
 * which biomes carry them is {@link GeologyWorldgen}). Every feature stays inside the 3×3 chunks around its origin, reads
 * the surface only through the world-generation heightmaps, and only ever replaces the world's own rock, ice or soil
 * (listed per feature), so existing ore veins are never cut or added to. Features run only in newly generated chunks:
 * existing terrain is never changed.
 * <ul>
 *   <li>{@code mineral_chamber} — an underground chamber (lava tube, sea pocket, crystal cavern): a lumpy ellipsoid
 *       hollow with a lined shell, crystals on its walls, mineral in its shell, an optional pool and an optional skylight
 *       shaft to the surface (how a player finds it).</li>
 *   <li>{@code spire_cluster} — pinnacles on the surface (penitentes, hoodoos with caprock, basalt columns, chaos blocks):
 *       a cluster of tapering columns of varied heights, many small and few tall, some leaning.</li>
 *   <li>{@code natural_arch} — a rock or ice arch standing on two legs.</li>
 *   <li>{@code fissure} — a geothermal fissure: a winding crack with a fluid floor, mineral in its walls, crust round the rim.</li>
 *   <li>{@code mineral_deposit} — a massive deposit body; an outcrop variant breaks the surface as a low mound.</li>
 * </ul>
 */
public final class GeologyFeatures {

    /** Writes must stay within this many blocks of the chunk-centred origin (3×3 chunks around the feature's chunk). */
    static final int REACH = 15;

    /** A list of block ids (must come before the features: their codecs use it). */
    static final Codec<List<Block>> BLOCKS = BuiltInRegistries.BLOCK.byNameCodec().listOf();

    public static final Feature<ChamberConfig> MINERAL_CHAMBER = new Chamber();
    public static final Feature<SpireConfig> SPIRE_CLUSTER = new Spires();
    public static final Feature<ArchConfig> NATURAL_ARCH = new Arch();
    public static final Feature<FissureConfig> FISSURE = new Fissure();
    public static final Feature<DepositConfig> MINERAL_DEPOSIT = new Deposit();

    private GeologyFeatures() {}

    public static void init() {
        Registry.register(BuiltInRegistries.FEATURE, Starhaven.id("mineral_chamber"), MINERAL_CHAMBER);
        Registry.register(BuiltInRegistries.FEATURE, Starhaven.id("spire_cluster"), SPIRE_CLUSTER);
        Registry.register(BuiltInRegistries.FEATURE, Starhaven.id("natural_arch"), NATURAL_ARCH);
        Registry.register(BuiltInRegistries.FEATURE, Starhaven.id("fissure"), FISSURE);
        Registry.register(BuiltInRegistries.FEATURE, Starhaven.id("mineral_deposit"), MINERAL_DEPOSIT);
        Registry.register(BuiltInRegistries.FEATURE, Starhaven.id("plume_frost"), PlumeFrost.FEATURE);
    }

    // ------------------------------------------------------------------ shared helpers

    static boolean in(BlockState s, List<Block> blocks) {
        for (Block b : blocks) if (s.is(b)) return true;
        return false;
    }

    static boolean none(BlockState s) {
        return s.isAir();
    }

    /** A block state turned to face {@code dir} when it has a facing (crystal clusters), as it is otherwise. */
    static BlockState facing(BlockState s, Direction dir) {
        if (s.hasProperty(BlockStateProperties.FACING)) s = s.setValue(BlockStateProperties.FACING, dir);
        if (s.hasProperty(BlockStateProperties.WATERLOGGED)) s = s.setValue(BlockStateProperties.WATERLOGGED, false);
        return s;
    }

    static void set(WorldGenLevel level, BlockPos p, BlockState s) {
        level.setBlock(p, s, 2);
        if (!s.getFluidState().isEmpty()) level.scheduleTick(p, s.getFluidState().getType(), 0);
    }

    static int surface(WorldGenLevel level, int x, int z) {
        return level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
    }

    /** Keeps a coordinate within {@link #REACH} of the centre of the origin's chunk. */
    static int clampX(BlockPos origin, int x) {
        int c = (origin.getX() & ~15) + 8;
        return Mth.clamp(x, c - REACH + 2, c + REACH - 2);
    }

    static int clampZ(BlockPos origin, int z) {
        int c = (origin.getZ() & ~15) + 8;
        return Mth.clamp(z, c - REACH + 2, c + REACH - 2);
    }

    // ================================================================== mineral chamber

    /**
     * @param replace    what the chamber may carve or line (the world's own rock, ice and soil)
     * @param lining     the shell's block (most of the shell)
     * @param crystal    grows from the shell into the chamber (a crystal cluster faces away from its wall); air = none
     * @param ore        mineral set into the shell; air = none
     * @param fluid      the pool on the chamber's floor (water, lava, liquid methane); air = dry
     * @param elongation length ÷ width of the chamber (1 = round; a lava tube is long)
     * @param skylight   chance of a shaft up to the surface
     */
    public record ChamberConfig(List<Block> replace, BlockState lining, BlockState crystal, BlockState ore, BlockState fluid,
                                int minRadius, int maxRadius, int minY, int maxY, float elongation, float skylight,
                                float crystalChance, float oreChance) implements FeatureConfiguration {
        public static final Codec<ChamberConfig> CODEC = RecordCodecBuilder.create(i -> i.group(
            BLOCKS.fieldOf("replace").forGetter(ChamberConfig::replace),
            BlockState.CODEC.fieldOf("lining").forGetter(ChamberConfig::lining),
            BlockState.CODEC.fieldOf("crystal").forGetter(ChamberConfig::crystal),
            BlockState.CODEC.fieldOf("ore").forGetter(ChamberConfig::ore),
            BlockState.CODEC.fieldOf("fluid").forGetter(ChamberConfig::fluid),
            Codec.intRange(3, 12).fieldOf("min_radius").forGetter(ChamberConfig::minRadius),
            Codec.intRange(3, 12).fieldOf("max_radius").forGetter(ChamberConfig::maxRadius),
            Codec.INT.fieldOf("min_y").forGetter(ChamberConfig::minY),
            Codec.INT.fieldOf("max_y").forGetter(ChamberConfig::maxY),
            Codec.floatRange(1f, 2.5f).fieldOf("elongation").forGetter(ChamberConfig::elongation),
            Codec.floatRange(0f, 1f).fieldOf("skylight").forGetter(ChamberConfig::skylight),
            Codec.floatRange(0f, 1f).fieldOf("crystal_chance").forGetter(ChamberConfig::crystalChance),
            Codec.floatRange(0f, 1f).fieldOf("ore_chance").forGetter(ChamberConfig::oreChance)
        ).apply(i, ChamberConfig::new));
    }

    static final class Chamber extends Feature<ChamberConfig> {
        Chamber() {
            super(ChamberConfig.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<ChamberConfig> ctx) {
            long t0 = System.nanoTime();
            boolean ok = chamber(ctx.level(), ctx.random(), ctx.origin(), ctx.config());
            GeologyStats.record(ctx.config(), ctx.origin(), System.nanoTime() - t0, ok);
            return ok;
        }
    }

    /** One lobe of a chamber: an ellipsoid. */
    private record Lobe(double x, double y, double z, double rx, double ry, double rz) {
        double d(double px, double py, double pz) {
            double dx = (px - x) / rx, dy = (py - y) / ry, dz = (pz - z) / rz;
            return dx * dx + dy * dy + dz * dz;
        }
    }

    static boolean chamber(WorldGenLevel level, RandomSource r, BlockPos origin, ChamberConfig c) {
        int radius = Mth.nextInt(r, c.minRadius(), Math.max(c.minRadius(), c.maxRadius()));
        double len = radius * c.elongation(), wid = radius / Math.sqrt(c.elongation());
        boolean alongX = r.nextBoolean();
        double rx = alongX ? len : wid, rz = alongX ? wid : len;
        double ry = radius * (0.55 + 0.2 * r.nextDouble());
        // keep the whole chamber (and its shell) inside the 3×3 chunks
        rx = Math.min(rx, REACH - 3);
        rz = Math.min(rz, REACH - 3);
        int cx = (origin.getX() & ~15) + 8, cz = (origin.getZ() & ~15) + 8;
        int top = surface(level, cx, cz);
        int cy = Mth.nextInt(r, c.minY(), Math.max(c.minY(), c.maxY()));
        cy = Math.min(cy, top - (int) Math.ceil(ry) - 5);   // a roof at least 4 blocks thick
        if (cy < c.minY() || cy - ry < level.getMinBuildHeight() + 6) return false;
        List<Lobe> lobes = new ArrayList<>();
        lobes.add(new Lobe(cx + 0.5, cy + 0.5, cz + 0.5, rx, ry, rz));
        int extra = 2 + r.nextInt(3);
        for (int i = 0; i < extra; i++) {   // side lobes make it lumpy and cave-like, not a ball
            double ox = (r.nextDouble() * 2 - 1) * rx * 0.7, oz = (r.nextDouble() * 2 - 1) * rz * 0.7;
            double s = 0.4 + 0.3 * r.nextDouble();
            lobes.add(new Lobe(cx + 0.5 + ox, cy + 0.5 + (r.nextDouble() - 0.5) * ry * 0.6, cz + 0.5 + oz,
                Math.max(2, rx * s), Math.max(2, ry * (0.6 + 0.4 * r.nextDouble())), Math.max(2, rz * s)));
        }
        int bx = (int) Math.ceil(rx) + 2, by = (int) Math.ceil(ry) + 2, bz = (int) Math.ceil(rz) + 2;
        double pool = c.fluid().isAir() ? Double.NEGATIVE_INFINITY : cy - ry * (0.15 + 0.25 * r.nextDouble());
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        // The chamber is carved after the ores: every ore block (anything not the world's own rock) inside it stays, and
        // keeps a coat of rock one block thick, so veins stand out of the chamber as knobs and pillars instead of being
        // cut (the vanilla-resource ore counts do not change) or left floating.
        java.util.Set<Long> keep = new java.util.HashSet<>();
        for (int x = -bx; x <= bx; x++)
            for (int z = -bz; z <= bz; z++)
                for (int y = -by; y <= by; y++) {
                    double px = cx + x + 0.5, py = cy + y + 0.5, pz = cz + z + 0.5;
                    double d = Double.MAX_VALUE;
                    for (Lobe l : lobes) d = Math.min(d, l.d(px, py, pz));
                    if (d > 1.0) continue;
                    m.set(cx + x, cy + y, cz + z);
                    BlockState s = level.getBlockState(m);
                    if (s.isAir() || in(s, c.replace())) continue;
                    for (int ox = -1; ox <= 1; ox++)
                        for (int oy = -1; oy <= 1; oy++)
                            for (int oz = -1; oz <= 1; oz++) keep.add(BlockPos.asLong(cx + x + ox, cy + y + oy, cz + z + oz));
                }
        List<BlockPos> shell = new ArrayList<>();
        for (int x = -bx; x <= bx; x++) {
            for (int z = -bz; z <= bz; z++) {
                for (int y = -by; y <= by; y++) {
                    double px = cx + x + 0.5, py = cy + y + 0.5, pz = cz + z + 0.5;
                    double d = Double.MAX_VALUE;
                    for (Lobe l : lobes) d = Math.min(d, l.d(px, py, pz));
                    if (d > 1.7) continue;
                    m.set(cx + x, cy + y, cz + z);
                    BlockState s = level.getBlockState(m);
                    if (!in(s, c.replace())) continue;   // never cuts ore veins or anything not the world's own rock
                    if (d <= 1.0 && keep.contains(m.asLong())) d = 1.2;   // the rock coat round a vein becomes shell
                    if (d <= 1.0) {
                        set(level, m, py <= pool ? c.fluid() : Blocks.CAVE_AIR.defaultBlockState());
                    } else {
                        boolean ore = !c.ore().isAir() && r.nextFloat() < c.oreChance();
                        set(level, m, ore ? c.ore() : c.lining());
                        shell.add(m.immutable());
                    }
                }
            }
        }
        // crystals grow from the shell into the open chamber (above the pool)
        if (!c.crystal().isAir() && c.crystalChance() > 0) {
            for (BlockPos p : shell) {
                if (r.nextFloat() >= c.crystalChance()) continue;
                for (Direction d : Direction.values()) {
                    BlockPos q = p.relative(d);
                    if (!level.getBlockState(q).is(Blocks.CAVE_AIR)) continue;
                    BlockState cs = facing(c.crystal(), d);
                    set(level, q, cs);
                    // a crystal block that is not a cluster grows as a short spike
                    if (!cs.hasProperty(BlockStateProperties.FACING)) {
                        int n = r.nextInt(3);
                        for (int k = 1; k <= n && level.getBlockState(q.relative(d, k)).is(Blocks.CAVE_AIR); k++) set(level, q.relative(d, k), cs);
                    }
                    break;
                }
            }
        }
        if (r.nextFloat() < c.skylight()) skylight(level, r, origin, c, cx, (int) Math.round(cy + ry * 0.6), cz);
        return true;
    }

    /** A narrow, slightly winding shaft from the chamber's roof to the surface (a pit a player can find and climb down). */
    private static void skylight(WorldGenLevel level, RandomSource r, BlockPos origin, ChamberConfig c, int x0, int y0, int z0) {
        double x = x0 + 0.5, z = z0 + 0.5;
        double rad = 1.2 + r.nextDouble() * 1.2;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int surf = surface(level, x0, z0);
        for (int y = y0; y <= surf + 1; y++) {
            x = clampX(origin, (int) Math.round(x + (r.nextDouble() - 0.5) * 0.6)) + 0.5;
            z = clampZ(origin, (int) Math.round(z + (r.nextDouble() - 0.5) * 0.6)) + 0.5;
            double rr = rad + (y > surf - 3 ? 0.8 : 0);   // a flared rim
            int ir = (int) Math.ceil(rr);
            for (int dx = -ir; dx <= ir; dx++) {
                for (int dz = -ir; dz <= ir; dz++) {
                    if (dx * dx + dz * dz > rr * rr) continue;
                    m.set((int) Math.floor(x) + dx, y, (int) Math.floor(z) + dz);
                    BlockState s = level.getBlockState(m);
                    if (in(s, c.replace())) set(level, m, Blocks.CAVE_AIR.defaultBlockState());
                }
            }
        }
    }

    // ================================================================== spire cluster

    /**
     * @param ground     what a spire may stand on
     * @param body       the column
     * @param band       a layer every {@code bandEvery} blocks (hoodoo strata); = body for none
     * @param cap        the top (a hoodoo's harder caprock, a penitent's frost); = body for none
     * @param capRadius  extra width of the caprock (0 = flush)
     * @param taper      0 = straight column, 1 = sharp cone
     * @param baseRadius radius at the foot of a mid-height spire
     */
    public record SpireConfig(List<Block> ground, BlockState body, BlockState band, BlockState cap, int minHeight, int maxHeight,
                              int count, int spread, float taper, float baseRadius, int bandEvery, int capRadius, float lean)
        implements FeatureConfiguration {
        public static final Codec<SpireConfig> CODEC = RecordCodecBuilder.create(i -> i.group(
            BLOCKS.fieldOf("ground").forGetter(SpireConfig::ground),
            BlockState.CODEC.fieldOf("body").forGetter(SpireConfig::body),
            BlockState.CODEC.fieldOf("band").forGetter(SpireConfig::band),
            BlockState.CODEC.fieldOf("cap").forGetter(SpireConfig::cap),
            Codec.intRange(1, 32).fieldOf("min_height").forGetter(SpireConfig::minHeight),
            Codec.intRange(1, 40).fieldOf("max_height").forGetter(SpireConfig::maxHeight),
            Codec.intRange(1, 40).fieldOf("count").forGetter(SpireConfig::count),
            Codec.intRange(0, 12).fieldOf("spread").forGetter(SpireConfig::spread),
            Codec.floatRange(0f, 1f).fieldOf("taper").forGetter(SpireConfig::taper),
            Codec.floatRange(0.3f, 4f).fieldOf("base_radius").forGetter(SpireConfig::baseRadius),
            Codec.intRange(0, 16).fieldOf("band_every").forGetter(SpireConfig::bandEvery),
            Codec.intRange(0, 3).fieldOf("cap_radius").forGetter(SpireConfig::capRadius),
            Codec.floatRange(0f, 1f).fieldOf("lean").forGetter(SpireConfig::lean)
        ).apply(i, SpireConfig::new));
    }

    static final class Spires extends Feature<SpireConfig> {
        Spires() {
            super(SpireConfig.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<SpireConfig> ctx) {
            long t0 = System.nanoTime();
            boolean ok = body(ctx);
            GeologyStats.record(ctx.config(), ctx.origin(), System.nanoTime() - t0, ok);
            return ok;
        }

        private boolean body(FeaturePlaceContext<SpireConfig> ctx) {
            WorldGenLevel level = ctx.level();
            RandomSource r = ctx.random();
            SpireConfig c = ctx.config();
            BlockPos o = ctx.origin();
            int n = Math.max(1, (int) Math.round(c.count() * (0.5 + r.nextDouble())));
            int placed = 0;
            for (int i = 0; i < n; i++) {
                int x = clampX(o, o.getX() + (int) Math.round(r.nextGaussian() * c.spread()));
                int z = clampZ(o, o.getZ() + (int) Math.round(r.nextGaussian() * c.spread()));
                int y = surface(level, x, z);
                if (!in(level.getBlockState(new BlockPos(x, y - 1, z)), c.ground())) continue;
                // many small, few tall: the height is skewed toward the minimum
                double u = Math.pow(r.nextDouble(), 1.7);
                int h = c.minHeight() + (int) Math.round(u * (c.maxHeight() - c.minHeight()));
                spire(level, r, o, c, x, y, z, h);
                placed++;
            }
            return placed > 0;
        }
    }

    static void spire(WorldGenLevel level, RandomSource r, BlockPos o, SpireConfig c, int x0, int y0, int z0, int h) {
        double scale = 0.75 + 0.5 * (h - c.minHeight()) / (double) Math.max(1, c.maxHeight() - c.minHeight());
        double base = c.baseRadius() * scale;
        double ang = r.nextDouble() * Math.PI * 2, lean = c.lean() * r.nextDouble() * h * 0.35;
        double lx = Math.cos(ang) * lean, lz = Math.sin(ang) * lean;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        // a foot sunk into the ground so slopes do not leave it hanging
        for (int y = -3; y < h; y++) {
            double t = Math.max(0, y) / (double) h;
            double rad = base * (1 - c.taper() * t) + 0.35;
            if (y < 0) rad += 0.3;
            double cxp = x0 + 0.5 + lx * t, czp = z0 + 0.5 + lz * t;
            int ir = (int) Math.ceil(rad);
            BlockState s = c.bandEvery() > 0 && y >= 0 && (y / Math.max(1, c.bandEvery())) % 2 == 1 ? c.band() : c.body();
            for (int dx = -ir; dx <= ir; dx++) {
                for (int dz = -ir; dz <= ir; dz++) {
                    double px = Math.floor(cxp) + dx + 0.5 - cxp, pz = Math.floor(czp) + dz + 0.5 - czp;
                    if (px * px + pz * pz > rad * rad) continue;
                    m.set(clampX(o, (int) Math.floor(cxp) + dx), y0 + y, clampZ(o, (int) Math.floor(czp) + dz));
                    BlockState here = level.getBlockState(m);
                    if (y < 0 ? (here.isAir() || in(here, c.ground())) : (here.isAir() || here.canBeReplaced())) set(level, m, s);
                }
            }
        }
        // the cap (caprock overhang, or a frost tip)
        double tx = x0 + 0.5 + lx, tz = z0 + 0.5 + lz;
        double capR = base * (1 - c.taper()) + 0.35 + c.capRadius();
        int ir = (int) Math.ceil(capR);
        for (int dy = 0; dy < (c.capRadius() > 0 ? 2 : 1); dy++) {
            for (int dx = -ir; dx <= ir; dx++) {
                for (int dz = -ir; dz <= ir; dz++) {
                    double px = Math.floor(tx) + dx + 0.5 - tx, pz = Math.floor(tz) + dz + 0.5 - tz;
                    double rr = dy == 1 ? capR - 0.9 : capR;
                    if (px * px + pz * pz > rr * rr) continue;
                    m.set(clampX(o, (int) Math.floor(tx) + dx), y0 + h + dy, clampZ(o, (int) Math.floor(tz) + dz));
                    if (level.getBlockState(m).isAir()) set(level, m, c.cap());
                }
            }
        }
    }

    // ================================================================== natural arch

    public record ArchConfig(List<Block> ground, BlockState body, BlockState band, int minSpan, int maxSpan, float thickness)
        implements FeatureConfiguration {
        public static final Codec<ArchConfig> CODEC = RecordCodecBuilder.create(i -> i.group(
            BLOCKS.fieldOf("ground").forGetter(ArchConfig::ground),
            BlockState.CODEC.fieldOf("body").forGetter(ArchConfig::body),
            BlockState.CODEC.fieldOf("band").forGetter(ArchConfig::band),
            Codec.intRange(6, 22).fieldOf("min_span").forGetter(ArchConfig::minSpan),
            Codec.intRange(6, 22).fieldOf("max_span").forGetter(ArchConfig::maxSpan),
            Codec.floatRange(1f, 3f).fieldOf("thickness").forGetter(ArchConfig::thickness)
        ).apply(i, ArchConfig::new));
    }

    static final class Arch extends Feature<ArchConfig> {
        Arch() {
            super(ArchConfig.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<ArchConfig> ctx) {
            long t0 = System.nanoTime();
            boolean ok = body(ctx);
            GeologyStats.record(ctx.config(), ctx.origin(), System.nanoTime() - t0, ok);
            return ok;
        }

        private boolean body(FeaturePlaceContext<ArchConfig> ctx) {
            WorldGenLevel level = ctx.level();
            RandomSource r = ctx.random();
            ArchConfig c = ctx.config();
            BlockPos o = ctx.origin();
            int cx = (o.getX() & ~15) + 8, cz = (o.getZ() & ~15) + 8;
            int span = Mth.nextInt(r, c.minSpan(), Math.max(c.minSpan(), c.maxSpan()));
            double ang = r.nextDouble() * Math.PI;
            double dx = Math.cos(ang), dz = Math.sin(ang);
            int ax = (int) Math.round(cx - dx * span / 2.0), az = (int) Math.round(cz - dz * span / 2.0);
            int bx = (int) Math.round(cx + dx * span / 2.0), bz = (int) Math.round(cz + dz * span / 2.0);
            int ya = surface(level, ax, az), yb = surface(level, bx, bz);
            if (!in(level.getBlockState(new BlockPos(ax, ya - 1, az)), c.ground())
                || !in(level.getBlockState(new BlockPos(bx, yb - 1, bz)), c.ground())) return false;
            if (Math.abs(ya - yb) > span / 2) return false;   // not across a cliff
            int base = Math.min(ya, yb);
            double rise = span * (0.45 + 0.3 * r.nextDouble()) + Math.abs(ya - yb);
            double thick = c.thickness() * (0.85 + 0.3 * r.nextDouble());
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (double t = 0; t <= Math.PI; t += Math.PI / (span * 3.0)) {
                double s = -Math.cos(t) * span / 2.0;
                double px = cx + dx * s, pz = cz + dz * s;
                double py = base + Math.pow(Math.sin(t), 0.7) * rise;
                double th = thick * (1 + 0.6 * Math.pow(Math.cos(t), 2));   // thicker legs, slimmer crown
                int ir = (int) Math.ceil(th);
                for (int ox = -ir; ox <= ir; ox++)
                    for (int oy = -ir; oy <= ir; oy++)
                        for (int oz = -ir; oz <= ir; oz++) {
                            if (ox * ox + oy * oy * 1.6 + oz * oz > th * th) continue;
                            int x = clampX(o, (int) Math.floor(px) + ox), y = (int) Math.floor(py) + oy, z = clampZ(o, (int) Math.floor(pz) + oz);
                            m.set(x, y, z);
                            BlockState here = level.getBlockState(m);
                            if (!(here.isAir() || here.canBeReplaced())) continue;
                            boolean band = !c.band().equals(c.body()) && Math.floorMod(y, 5) < 2;
                            set(level, m, band ? c.band() : c.body());
                        }
            }
            // legs down to solid ground
            for (int[] leg : new int[][]{{ax, az}, {bx, bz}}) {
                for (int ox = -1; ox <= 1; ox++)
                    for (int oz = -1; oz <= 1; oz++) {
                        int x = clampX(o, leg[0] + ox), z = clampZ(o, leg[1] + oz);
                        for (int y = base; y > base - 8; y--) {
                            m.set(x, y, z);
                            BlockState here = level.getBlockState(m);
                            if (!(here.isAir() || here.canBeReplaced())) break;
                            set(level, m, c.body());
                        }
                    }
            }
            return true;
        }
    }

    // ================================================================== fissure

    public record FissureConfig(List<Block> ground, BlockState wall, BlockState crust, BlockState fluid, BlockState mineral,
                                int minLength, int maxLength, int depth, float mineralChance, float crustChance)
        implements FeatureConfiguration {
        public static final Codec<FissureConfig> CODEC = RecordCodecBuilder.create(i -> i.group(
            BLOCKS.fieldOf("ground").forGetter(FissureConfig::ground),
            BlockState.CODEC.fieldOf("wall").forGetter(FissureConfig::wall),
            BlockState.CODEC.fieldOf("crust").forGetter(FissureConfig::crust),
            BlockState.CODEC.fieldOf("fluid").forGetter(FissureConfig::fluid),
            BlockState.CODEC.fieldOf("mineral").forGetter(FissureConfig::mineral),
            Codec.intRange(6, 26).fieldOf("min_length").forGetter(FissureConfig::minLength),
            Codec.intRange(6, 26).fieldOf("max_length").forGetter(FissureConfig::maxLength),
            Codec.intRange(3, 20).fieldOf("depth").forGetter(FissureConfig::depth),
            Codec.floatRange(0f, 1f).fieldOf("mineral_chance").forGetter(FissureConfig::mineralChance),
            Codec.floatRange(0f, 1f).fieldOf("crust_chance").forGetter(FissureConfig::crustChance)
        ).apply(i, FissureConfig::new));
    }

    static final class Fissure extends Feature<FissureConfig> {
        Fissure() {
            super(FissureConfig.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<FissureConfig> ctx) {
            long t0 = System.nanoTime();
            boolean ok = body(ctx);
            GeologyStats.record(ctx.config(), ctx.origin(), System.nanoTime() - t0, ok);
            return ok;
        }

        private boolean body(FeaturePlaceContext<FissureConfig> ctx) {
            WorldGenLevel level = ctx.level();
            RandomSource r = ctx.random();
            FissureConfig c = ctx.config();
            BlockPos o = ctx.origin();
            int len = Mth.nextInt(r, c.minLength(), Math.max(c.minLength(), c.maxLength()));
            double ang = r.nextDouble() * Math.PI * 2;
            double x = (o.getX() & ~15) + 8 - Math.cos(ang) * len / 2.0, z = (o.getZ() & ~15) + 8 - Math.sin(ang) * len / 2.0;
            if (!in(level.getBlockState(new BlockPos((int) x, surface(level, (int) x, (int) z) - 1, (int) z)), c.ground())) return false;
            // one floor for the whole crack, so the fluid lies level; the ends rise to the surface
            int floor = surface(level, (int) Math.floor(x + Math.cos(ang) * len / 2.0), (int) Math.floor(z + Math.sin(ang) * len / 2.0)) - c.depth();
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int i = 0; i <= len; i++) {
                double t = i / (double) len;
                ang += (r.nextDouble() - 0.5) * 0.5;
                x += Math.cos(ang);
                z += Math.sin(ang);
                int ix = clampX(o, (int) Math.floor(x)), iz = clampZ(o, (int) Math.floor(z));
                double width = 0.8 + 1.6 * Math.sin(t * Math.PI);
                int localFloor = floor + (int) Math.round((1 - Math.sin(t * Math.PI)) * c.depth() * 0.8);
                boolean wet = localFloor <= floor + 1 && !c.fluid().isAir();
                int iw = (int) Math.ceil(width) + 3;
                for (int dx = -iw; dx <= iw; dx++) {
                    for (int dz = -iw; dz <= iw; dz++) {
                        double d = Math.sqrt(dx * dx + dz * dz);
                        int px = clampX(o, ix + dx), pz = clampZ(o, iz + dz);
                        int top = surface(level, px, pz);
                        if (d <= width) {
                            // the crack: open to the sky, the fluid lying level on its floor
                            for (int y = top; y >= localFloor; y--) {
                                m.set(px, y, pz);
                                BlockState here = level.getBlockState(m);
                                if (!in(here, c.ground()) && !here.isAir() && !here.is(c.wall().getBlock()) && !here.is(c.crust().getBlock())) continue;
                                set(level, m, wet && y <= floor + 1 ? c.fluid() : Blocks.AIR.defaultBlockState());
                            }
                            m.set(px, localFloor - 1, pz);
                            if (in(level.getBlockState(m), c.ground())) set(level, m, c.wall());
                        } else if (d <= width + 1.5) {
                            // the walls: mineral-veined rock down the sides, a crust round the rim
                            for (int y = top - 1; y >= localFloor - 1; y--) {
                                m.set(px, y, pz);
                                if (!in(level.getBlockState(m), c.ground())) continue;
                                set(level, m, r.nextFloat() < c.mineralChance() ? c.mineral() : c.wall());
                            }
                            m.set(px, top - 1, pz);
                            BlockState rim = level.getBlockState(m);
                            if (r.nextFloat() < c.crustChance() && (in(rim, c.ground()) || rim.is(c.wall().getBlock()))) set(level, m, c.crust());
                        } else if (r.nextFloat() < c.crustChance() * 0.4 * (iw - d) / 3.0) {
                            m.set(px, top - 1, pz);
                            if (in(level.getBlockState(m), c.ground())) set(level, m, c.crust());
                        }
                    }
                }
            }
            return true;
        }
    }

    // ================================================================== mineral deposit

    /**
     * @param outcrop true: the body sits at the surface and breaks it as a low mound (found by eye); false: buried
     *                between minY and maxY (found with a resource detector)
     */
    public record DepositConfig(List<Block> replace, BlockState ore, BlockState accent, int minSize, int maxSize, int minY, int maxY,
                                boolean outcrop, float density) implements FeatureConfiguration {
        public static final Codec<DepositConfig> CODEC = RecordCodecBuilder.create(i -> i.group(
            BLOCKS.fieldOf("replace").forGetter(DepositConfig::replace),
            BlockState.CODEC.fieldOf("ore").forGetter(DepositConfig::ore),
            BlockState.CODEC.fieldOf("accent").forGetter(DepositConfig::accent),
            Codec.intRange(2, 8).fieldOf("min_size").forGetter(DepositConfig::minSize),
            Codec.intRange(2, 8).fieldOf("max_size").forGetter(DepositConfig::maxSize),
            Codec.INT.fieldOf("min_y").forGetter(DepositConfig::minY),
            Codec.INT.fieldOf("max_y").forGetter(DepositConfig::maxY),
            Codec.BOOL.fieldOf("outcrop").forGetter(DepositConfig::outcrop),
            Codec.floatRange(0.05f, 1f).fieldOf("density").forGetter(DepositConfig::density)
        ).apply(i, DepositConfig::new));
    }

    static final class Deposit extends Feature<DepositConfig> {
        Deposit() {
            super(DepositConfig.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<DepositConfig> ctx) {
            long t0 = System.nanoTime();
            boolean ok = body(ctx);
            GeologyStats.record(ctx.config(), ctx.origin(), System.nanoTime() - t0, ok);
            return ok;
        }

        private boolean body(FeaturePlaceContext<DepositConfig> ctx) {
            WorldGenLevel level = ctx.level();
            RandomSource r = ctx.random();
            DepositConfig c = ctx.config();
            BlockPos o = ctx.origin();
            int cx = (o.getX() & ~15) + 8, cz = (o.getZ() & ~15) + 8;
            int size = Mth.nextInt(r, c.minSize(), Math.max(c.minSize(), c.maxSize()));
            int surf = surface(level, cx, cz);
            int cy = c.outcrop() ? surf - Math.max(1, size / 3) : Mth.nextInt(r, c.minY(), Math.max(c.minY(), c.maxY()));
            if (c.outcrop() && !in(level.getBlockState(new BlockPos(cx, surf - 1, cz)), c.replace())) return false;
            List<Lobe> blobs = new ArrayList<>();
            int n = 3 + r.nextInt(3);
            for (int i = 0; i < n; i++) {
                double s = size * (0.5 + 0.5 * r.nextDouble());
                // an outcrop is a low, wide sheet that breaks the surface; a buried deposit is a rounder body
                double wide = c.outcrop() ? 1.3 : 1.0, tall = c.outcrop() ? 0.45 : 0.6;
                blobs.add(new Lobe(cx + 0.5 + (r.nextDouble() - 0.5) * size * 1.4, cy + 0.5 + (r.nextDouble() - 0.5) * size * 0.6,
                    cz + 0.5 + (r.nextDouble() - 0.5) * size * 1.4, s * wide, s * tall, s * wide));
            }
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            int b = size * 2;
            int count = 0;
            for (int x = -b; x <= b; x++)
                for (int z = -b; z <= b; z++) {
                    int top = c.outcrop() ? surface(level, cx + x, cz + z) : Integer.MAX_VALUE;
                    for (int y = -size; y <= size; y++) {
                        double px = cx + x + 0.5, py = cy + y + 0.5, pz = cz + z + 0.5;
                        double d = Double.MAX_VALUE;
                        for (Lobe l : blobs) d = Math.min(d, l.d(px, py, pz));
                        if (d > 1) continue;
                        int wy = cy + y;
                        m.set(clampX(o, cx + x), wy, clampZ(o, cz + z));
                        BlockState here = level.getBlockState(m);
                        if (c.outcrop() && wy >= top) {
                            // the mound: only the top of the body shows, a block or two above the ground
                            if (wy <= top + 1 && here.isAir() && d < 0.55 && r.nextFloat() < c.density()) {
                                BlockState below = level.getBlockState(m.below());
                                if (!below.isAir()) { set(level, m, c.ore()); count++; }
                            }
                            continue;
                        }
                        if (!in(here, c.replace())) continue;
                        if (r.nextFloat() < c.density()) { set(level, m, c.ore()); count++; }
                        else if (!c.accent().isAir()) set(level, m, c.accent());
                    }
                }
            return count > 0;
        }
    }

    /** Whether a fluid state is one this feature family may place (keeps the data honest in a GameTest). */
    static boolean placeableFluid(BlockState s) {
        return s.isAir() || s.getFluidState().is(Fluids.WATER) || s.getFluidState().is(Fluids.LAVA) || !s.getFluidState().isEmpty()
            || s.is(com.starhaven.registry.ModBlocks.LIQUID_METHANE);
    }
}
