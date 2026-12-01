package com.starhaven.elysian;

import com.starhaven.Starhaven;
import com.starhaven.registry.ModBlocks;
import com.starhaven.world.Planets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jetbrains.annotations.Nullable;

/**
 * The Pathfinder sites: Earth's automated research stations, set down in the Elysian system by an uncrewed lander
 * long before anyone could follow, now quiet and overgrown. No aliens, no story: each world's station studied what
 * makes that world special and kept its results in a sealed sample cache (a barrel) — the research sample for the
 * world (Zephyrian Aerology, Aurora Biology, Pelagic Ecology) and supplies useful there.
 * <ul>
 *   <li>Zephyria: an aerostat mooring station — an instrument hut, a lattice mast with an anemometer and a weather
 *       balloon still straining at its chain;</li>
 *   <li>Aurora: a biosurvey greenhouse — a glass dome over hydroponic trays where the crops have run wild, ferns and
 *       glowcaps creeping in;</li>
 *   <li>Pelagia: a reef monitoring platform on stilts over the shallows, its solar mast still turning, a sampling cage
 *       on the sea floor below;</li>
 *   <li>Elysian orbit: the Pathfinder relay itself, adrift.</li>
 * </ul>
 * One site per 320-block cell (512 in orbit), always one 96-160 blocks from the origin (where ships come in).
 */
public final class ElysianSites {

    public static final int CELL = 320, ORBIT_CELL = 512;

    public enum World { ZEPHYRIA, AURORA, PELAGIA, ORBIT }

    public record Site(int x, int z, Direction facing) {}

    private ElysianSites() {}

    @Nullable
    public static World worldOf(ResourceKey<Level> dim) {
        if (dim.equals(Planets.ZEPHYRIA_KEY)) return World.ZEPHYRIA;
        if (dim.equals(Planets.AURORA_KEY)) return World.AURORA;
        if (dim.equals(Planets.PELAGIA_KEY)) return World.PELAGIA;
        if (dim.equals(Planets.ELYSIAN_ORBIT_KEY)) return World.ORBIT;
        return null;
    }

    public static int cell(World w) {
        return w == World.ORBIT ? ORBIT_CELL : CELL;
    }

    /** The cache's loot table: {@code starhaven:chests/elysian_site_<world>}. */
    public static ResourceKey<LootTable> loot(World w) {
        return ResourceKey.create(Registries.LOOT_TABLE, Starhaven.id("chests/elysian_site_" + w.name().toLowerCase(java.util.Locale.ROOT)));
    }

    private static long mix(long seed, int cx, int cz, long salt) {
        long h = seed ^ (cx * 0x9E3779B97F4A7C15L) ^ (cz * 0xC2B2AE3D27D4EB4FL) ^ salt;
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        h *= 0xC4CEB9FE1A85EC53L;
        h ^= h >>> 33;
        return h;
    }

    public static Site siteOf(long seed, World w, int cellX, int cellZ) {
        int cell = cell(w);
        long h = mix(seed, cellX, cellZ, 0xE1751A0L + w.ordinal() * 0x53L);
        int chunks = cell / 16;
        int x = (cellX * chunks + 2 + (int) Math.floorMod(h, chunks - 4)) * 16 + 8;
        int z = (cellZ * chunks + 2 + (int) Math.floorMod(h >>> 16, chunks - 4)) * 16 + 8;
        if (cellX == 0 && cellZ == 0) {
            double ang = Math.floorMod(h >>> 32, 360) * Math.PI / 180;
            int r = w == World.ORBIT ? 230 : 96 + (int) Math.floorMod(h >>> 40, 64);
            x = (int) Math.round(Math.cos(ang) * r) & ~15 | 8;
            z = (int) Math.round(Math.sin(ang) * r) & ~15 | 8;
        }
        return new Site(x, z, Direction.from2DDataValue((int) Math.floorMod(h >>> 48, 4)));
    }

    public static Site nearest(long seed, World w, int x, int z) {
        int cell = cell(w);
        int cx = Math.floorDiv(x, cell), cz = Math.floorDiv(z, cell);
        Site best = null;
        double bestD = Double.MAX_VALUE;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                Site s = siteOf(seed, w, cx + dx, cz + dz);
                double d = (s.x() - x) * (double) (s.x() - x) + (s.z() - z) * (double) (s.z() - z);
                if (d < bestD) {
                    bestD = d;
                    best = s;
                }
            }
        }
        return best;
    }

    // ------------------------------------------------------------------ world generation

    public static final class SiteFeature extends Feature<NoneFeatureConfiguration> {

        public SiteFeature() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
            WorldGenLevel level = context.level();
            World w = worldOf(level.getLevel().dimension());
            if (w == null) return false;
            BlockPos origin = context.origin();
            int cell = cell(w);
            Site site = siteOf(level.getSeed(), w, 0, 0);
            if (!inChunk(site, origin)) {
                int cx = Math.floorDiv(origin.getX(), cell), cz = Math.floorDiv(origin.getZ(), cell);
                if (cx == 0 && cz == 0) return false;
                site = siteOf(level.getSeed(), w, cx, cz);
                if (!inChunk(site, origin)) return false;
            }
            BlockPos at = build(level, w, site, context.random());
            Starhaven.LOG.info("[sites] Elysian Pathfinder site ({}) placed at {}", w, at);
            return true;
        }
    }

    static boolean inChunk(Site site, BlockPos origin) {
        return Math.floorDiv(site.x(), 16) == Math.floorDiv(origin.getX(), 16) && Math.floorDiv(site.z(), 16) == Math.floorDiv(origin.getZ(), 16);
    }

    /** Builds the station of one site and returns the cache's position. Public for the GameTest. */
    public static BlockPos build(WorldGenLevel level, World w, Site site, RandomSource random) {
        int y;
        if (w == World.ORBIT) {
            y = 96 + Math.floorMod(site.x() * 7 + site.z() * 3, 40);
        } else if (w == World.PELAGIA) {
            y = Math.max(ElysianTerrain.PELAGIA_SEA + 1, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, site.x(), site.z()));
        } else {
            y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, site.x(), site.z());
            if (y <= level.getMinBuildHeight() + 2) y = 100;
        }
        return build(level, w, new BlockPos(site.x(), y, site.z()), site.facing(), random);
    }

    /** Builds a station with its base at {@code at}; returns the cache's position. */
    public static BlockPos build(WorldGenLevel level, World w, BlockPos at, Direction facing, RandomSource random) {
        B b = new B(level, at, facing, random);
        BlockPos cache = switch (w) {
            case ZEPHYRIA -> zephyria(b);
            case AURORA -> aurora(b);
            case PELAGIA -> pelagia(b);
            case ORBIT -> orbit(b);
        };
        if (level.getBlockEntity(cache) instanceof RandomizableContainer container) {
            container.setLootTable(loot(w), random.nextLong());
        }
        return cache;
    }

    /** Builder in site coordinates (x right, z back, y up), rotated by the site's facing. */
    static final class B {
        final WorldGenLevel level;
        final BlockPos o;
        final Direction facing;
        final RandomSource random;

        B(WorldGenLevel level, BlockPos o, Direction facing, RandomSource random) {
            this.level = level;
            this.o = o;
            this.facing = facing;
            this.random = random;
        }

        BlockPos at(int x, int y, int z) {
            int rx = x, rz = z;
            switch (facing) {
                case EAST -> { rx = -z; rz = x; }
                case SOUTH -> { rx = -x; rz = -z; }
                case WEST -> { rx = z; rz = -x; }
                default -> {}
            }
            return o.offset(rx, y, rz);
        }

        void set(int x, int y, int z, BlockState s) {
            level.setBlock(at(x, y, z), s, 2);
        }

        void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
            for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++)
                for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++)
                    for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) set(x, y, z, s);
        }

        /** Fills air and fluid below the footprint down to the ground (at most {@code depth}). */
        void foundation(int x0, int z0, int x1, int z1, BlockState s, int depth) {
            for (int x = x0; x <= x1; x++)
                for (int z = z0; z <= z1; z++)
                    for (int y = -1; y >= -depth; y--) {
                        BlockPos p = at(x, y, z);
                        BlockState here = level.getBlockState(p);
                        if (!here.isAir() && !here.canBeReplaced() && here.getFluidState().isEmpty()) break;
                        level.setBlock(p, s, 2);
                    }
        }

        /** Clears the space above the footprint (plants, leaves, cloud) up to {@code h}. */
        void clear(int x0, int z0, int x1, int z1, int h) {
            for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) for (int y = 0; y < h; y++) {
                BlockPos p = at(x, y, z);
                if (!level.getBlockState(p).isAir() && level.getFluidState(p).isEmpty()) level.setBlock(p, AIR, 2);
            }
        }

        BlockPos cache(int x, int y, int z) {
            BlockPos p = at(x, y, z);
            level.setBlock(p, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP), 2);
            return p;
        }

        void scatter(int radius, int count, BlockState s) {
            for (int i = 0; i < count; i++) {
                int x = random.nextInt(radius * 2 + 1) - radius, z = random.nextInt(radius * 2 + 1) - radius;
                BlockPos top = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG, at(x, 0, z));
                if (top.getY() > level.getMinBuildHeight() + 2 && Math.abs(top.getY() - o.getY()) < 5
                    && level.getBlockState(top).canBeReplaced() && level.getFluidState(top).isEmpty() && s.canSurvive(level, top)) {
                    level.setBlock(top, s, 2);
                }
            }
        }
    }

    private static final BlockState HULL = ModBlocks.WEATHERED_HULL.defaultBlockState();
    private static final BlockState DECK = ModBlocks.DECK_PLATING.defaultBlockState();
    private static final BlockState PANEL = ModBlocks.SOLAR_PANEL.defaultBlockState();
    private static final BlockState BARS = Blocks.IRON_BARS.defaultBlockState();
    private static final BlockState ROD = Blocks.LIGHTNING_ROD.defaultBlockState();
    private static final BlockState GLASS = Blocks.GLASS.defaultBlockState();
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    /** A dead terminal (decoration: its data went into the cache long ago). */
    private static final BlockState TERMINAL = ModBlocks.DATA_TERMINAL.defaultBlockState()
        .setValue(com.starhaven.block.InteractiveBlocks.DataTerminal.LOOTED, true);

    /**
     * Zephyria: the aerostat mooring station. A 5x5 instrument hut with a glazed front and an open hatch, the cache
     * inside; a lattice mast with an anemometer cross; a weather balloon floating on a chain above it all.
     */
    private static BlockPos zephyria(B b) {
        b.foundation(-3, -3, 3, 3, ElysianBlocks.ZEPHYR_STONE.defaultBlockState(), 10);
        b.clear(-3, -3, 3, 3, 20);
        b.fill(-2, -1, -2, 2, -1, 2, DECK);
        b.fill(-2, 0, -2, 2, 2, 2, HULL);
        b.fill(-1, 0, -1, 1, 1, 1, AIR);
        b.set(0, 0, -2, AIR);                                     // the hatch, open
        b.set(0, 1, -2, AIR);
        b.set(-1, 1, -2, GLASS);
        b.set(1, 1, -2, GLASS);
        BlockPos cache = b.cache(1, 0, 1);
        b.set(-1, 0, 1, TERMINAL);
        // the mast: lattice up from the roof, an anemometer cross and a rod on top
        for (int y = 3; y <= 9; y++) b.set(0, y, 0, BARS);
        b.fill(-2, 8, 0, 2, 8, 0, BARS);
        b.fill(0, 8, -2, 0, 8, 2, BARS);
        b.set(0, 10, 0, ROD);
        // the balloon, still straining at its chain
        BlockState chain = Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y);
        for (int y = 3; y <= 13; y++) b.set(3, y, 2, chain);
        BlockState wool = Blocks.WHITE_WOOL.defaultBlockState(), band = Blocks.LIGHT_BLUE_WOOL.defaultBlockState();
        for (int dx = -3; dx <= 3; dx++) for (int dy = -3; dy <= 3; dy++) for (int dz = -3; dz <= 3; dz++) {
            if (dx * dx + dy * dy + dz * dz > 10) continue;
            b.set(3 + dx, 17 + dy, 2 + dz, dy == 0 ? band : wool);
        }
        b.scatter(6, 4, ModBlocks.SALVAGE_DEBRIS.defaultBlockState());
        b.scatter(7, 6, ElysianBlocks.SKYBLOSSOM.defaultBlockState());
        return cache;
    }

    /**
     * Aurora: the biosurvey greenhouse. A glass dome (radius 4) on a deck ring with hull ribs; inside, four hydroponic
     * trays where vitalis and sweetglow have run wild, the cache at the centre; ferns and glowcaps creeping in.
     */
    private static BlockPos aurora(B b) {
        b.foundation(-5, -5, 5, 5, ElysianBlocks.AURORA_SOIL.defaultBlockState(), 8);
        b.clear(-5, -5, 5, 5, 7);
        b.fill(-4, -1, -4, 4, -1, 4, DECK);
        for (int dx = -4; dx <= 4; dx++) for (int dy = 0; dy <= 4; dy++) for (int dz = -4; dz <= 4; dz++) {
            double d = Math.sqrt(dx * dx + dy * dy * 1.3 + dz * dz);
            if (d > 4.6 || d < 3.6) continue;
            boolean rib = dx == 0 || dz == 0;
            b.set(dx, dy, dz, rib ? HULL : GLASS);
        }
        b.set(0, 0, -4, AIR);                                     // the door
        b.set(0, 1, -4, AIR);
        BlockState tray = ModBlocks.HYDROPONIC_TRAY.defaultBlockState();
        CropBlock vit = (CropBlock) ElysianBlocks.VITALIS_CROP, sweet = (CropBlock) ElysianBlocks.SWEETGLOW_CROP;
        int[][] trays = {{-2, -2}, {2, -2}, {-2, 2}, {2, 2}};
        for (int i = 0; i < trays.length; i++) {
            b.set(trays[i][0], 0, trays[i][1], tray);
            b.set(trays[i][0], 1, trays[i][1], (i % 2 == 0 ? vit : sweet).getStateForAge(b.random.nextInt(3) + 5));
        }
        BlockPos cache = b.cache(0, 0, 0);
        b.set(1, 0, 0, TERMINAL);
        b.set(-2, 0, 0, ElysianBlocks.GLOWCAP.defaultBlockState());
        b.scatter(7, 8, ElysianBlocks.LUMEN_FERN.defaultBlockState());
        b.scatter(7, 4, ElysianBlocks.PRISM_GRASS.defaultBlockState());
        b.scatter(6, 3, ModBlocks.SALVAGE_DEBRIS.defaultBlockState());
        // the dome is half-swallowed by a duskbloom's crown on one side
        for (int dx = 3; dx <= 5; dx++) for (int dz = 2; dz <= 4; dz++) {
            if ((dx + dz) % 2 == 1) continue;
            BlockPos p = b.at(dx, 4, dz);
            if (b.level.isEmptyBlock(p)) b.level.setBlock(p, ElysianBlocks.DUSKBLOOM_LEAVES.defaultBlockState(), 2);
        }
        return cache;
    }

    /**
     * Pelagia: the reef monitoring platform. A 5x5 deck on coralstone stilts a block above the sea, a solar mast with
     * a beacon rod, the cache on the deck; below, a sampling cage of bars on the sea floor. On land it stands on the
     * beach the same way.
     */
    private static BlockPos pelagia(B b) {
        BlockState stilt = ElysianBlocks.CORALSTONE_BRICKS.defaultBlockState();
        b.clear(-2, -2, 2, 2, 8);
        for (int[] c : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) {
            for (int y = -1; y >= -40; y--) {
                BlockPos p = b.at(c[0], y, c[1]);
                BlockState here = b.level.getBlockState(p);
                if (!here.isAir() && here.getFluidState().isEmpty() && !here.canBeReplaced()) break;
                b.level.setBlock(p, stilt, 2);
            }
        }
        b.fill(-2, 0, -2, 2, 0, 2, DECK);
        b.fill(-2, 1, 2, 2, 1, 2, BARS);                          // a railing on the back
        b.fill(-2, 1, -1, -2, 1, 1, BARS);
        b.fill(2, 1, -1, 2, 1, 1, BARS);
        BlockPos cache = b.cache(1, 1, 1);
        b.set(-1, 1, 1, TERMINAL);
        for (int y = 1; y <= 5; y++) b.set(0, y, 1, BARS);
        b.set(-1, 5, 1, PANEL);
        b.set(1, 5, 1, PANEL);
        b.set(0, 6, 1, ROD);
        // the sampling cage on the sea floor under the platform
        int floorY = b.level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, b.at(0, 0, -1).getX(), b.at(0, 0, -1).getZ());
        int rel = floorY - b.o.getY();
        if (rel < -2) {
            b.fill(-1, rel, -1, 1, rel + 1, 0, BARS);
            b.set(0, rel, -1, ElysianBlocks.SUNREEF_CORAL.defaultBlockState());
        }
        return cache;
    }

    /** Elysian orbit: the Pathfinder relay adrift — a hull drum, two long solar wings, a dish, the cache inside. */
    private static BlockPos orbit(B b) {
        b.fill(-1, 0, -1, 1, 2, 1, HULL);
        b.set(0, 1, 0, AIR);
        BlockPos cache = b.cache(0, 1, 0);
        b.set(0, 1, -1, AIR);
        for (int x = 2; x <= 7; x++) for (int z = -1; z <= 1; z++) b.set(x, 1, z, PANEL);
        for (int x = -7; x <= -2; x++) for (int z = -1; z <= 1; z++) b.set(x, 1, z, PANEL);
        b.set(0, 3, 0, BARS);
        b.fill(-1, 4, 0, 1, 4, 0, BARS);
        b.fill(0, 4, -1, 0, 4, 1, BARS);
        b.set(0, 5, 0, ROD);
        return cache;
    }
}
