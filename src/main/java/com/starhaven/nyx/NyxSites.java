package com.starhaven.nyx;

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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jetbrains.annotations.Nullable;

/**
 * The Deep Survey stations of the Nyx system: automated science outposts that Earth's long-range survey sent ahead and
 * that went quiet. No story and nobody inside; each is a small place to explore with its instruments still standing
 * and a sealed sample cache (a barrel) holding that world's research sample and supplies:
 * <ul>
 * <li>Noctis: a <b>bioluminescence observatory</b> — a cracked glass dome over a lab floor, overgrown with duskferns,
 *     a telescope aimed at the canopy, specimen lights (sample: Noctis Specimen);</li>
 * <li>Glacius: an <b>ice-core drill station</b> — a derrick over a shaft drilled into the ice, a hut, a rack of ice
 *     cores (sample: Ice Core Sample);</li>
 * <li>Umbra: a <b>gravimetric array</b> — six instrument pylons in a ring around a gravity well, and the instrument
 *     hut (sample: Gravimetric Log);</li>
 * <li>Nyx orbit: a <b>relay buoy</b> adrift, solar wings out (one of the three samples).</li>
 * </ul>
 * One station per 320-block cell, always one 96-160 blocks from where ships land (in orbit 512 / 230).
 */
public final class NyxSites {

    public static final int CELL = 320, ORBIT_CELL = 512;

    public enum World { NOCTIS, GLACIUS, UMBRA, ORBIT }

    public record Site(int x, int z, Direction facing) {}

    private NyxSites() {}

    @Nullable
    public static World worldOf(ResourceKey<Level> dim) {
        if (dim.equals(Planets.NOCTIS_KEY)) return World.NOCTIS;
        if (dim.equals(Planets.GLACIUS_KEY)) return World.GLACIUS;
        if (dim.equals(Planets.UMBRA_KEY)) return World.UMBRA;
        if (dim.equals(Planets.NYX_ORBIT_KEY)) return World.ORBIT;
        return null;
    }

    public static int cell(World w) {
        return w == World.ORBIT ? ORBIT_CELL : CELL;
    }

    /** The cache's loot table: {@code starhaven:chests/nyx_site_<world>}. */
    public static ResourceKey<LootTable> loot(World w) {
        return ResourceKey.create(Registries.LOOT_TABLE, Starhaven.id("chests/nyx_site_" + w.name().toLowerCase(java.util.Locale.ROOT)));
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
        long h = mix(seed, cellX, cellZ, 0x6E5A1L + w.ordinal() * 0x53L);
        int chunks = cell / 16;
        int x = (cellX * chunks + 2 + (int) Math.floorMod(h, chunks - 4)) * 16 + 8;
        int z = (cellZ * chunks + 2 + (int) Math.floorMod(h >>> 16, chunks - 4)) * 16 + 8;
        if (cellX == 0 && cellZ == 0) {
            double ang = Math.floorMod(h >>> 32, 360) * Math.PI / 180;
            int r = w == World.ORBIT ? 230 : 128;
            x = (int) Math.round(Math.cos(ang) * r) & ~15 | 8;
            z = (int) Math.round(Math.sin(ang) * r) & ~15 | 8;
        }
        return new Site(x, z, Direction.from2DDataValue((int) Math.floorMod(h >>> 48, 4)));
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
            Starhaven.LOG.info("[sites] Nyx station ({}) placed at {}", w, at);
            return true;
        }
    }

    static boolean inChunk(Site site, BlockPos origin) {
        return Math.floorDiv(site.x(), 16) == Math.floorDiv(origin.getX(), 16) && Math.floorDiv(site.z(), 16) == Math.floorDiv(origin.getZ(), 16);
    }

    /** Builds a station and returns its cache's position. Public for the GameTest. */
    public static BlockPos build(WorldGenLevel level, World w, Site site, RandomSource random) {
        int y = w == World.ORBIT ? 100 + Math.floorMod(site.x() * 7 + site.z() * 3, 40)
            : level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, site.x(), site.z());
        return build(level, w, new BlockPos(site.x(), y, site.z()), site.facing(), random);
    }

    public static BlockPos build(WorldGenLevel level, World w, BlockPos at, Direction facing, RandomSource random) {
        B b = new B(level, at, facing, random);
        BlockPos cache = switch (w) {
            case NOCTIS -> observatory(b);
            case GLACIUS -> drillStation(b);
            case UMBRA -> array(b);
            case ORBIT -> buoy(b);
        };
        if (level.getBlockEntity(cache) instanceof RandomizableContainer container) {
            container.setLootTable(loot(w), random.nextLong());
        }
        return cache;
    }

    /** Builder in site coordinates (x right, z back, y up), rotated by the facing. */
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

        /** Solid ground under a footprint (fills air and fluids down to 10 blocks), and clears 6 blocks above it. */
        void pad(int x0, int z0, int x1, int z1, BlockState s) {
            for (int x = x0; x <= x1; x++)
                for (int z = z0; z <= z1; z++) {
                    for (int y = -1; y >= -10; y--) {
                        BlockPos p = at(x, y, z);
                        BlockState here = level.getBlockState(p);
                        if (!here.isAir() && !here.canBeReplaced() && here.getFluidState().isEmpty()) break;
                        level.setBlock(p, s, 2);
                    }
                    for (int y = 0; y <= 6; y++) level.setBlock(at(x, y, z), AIR, 2);
                }
        }

        BlockPos cache(int x, int y, int z) {
            BlockPos p = at(x, y, z);
            level.setBlock(p, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP), 2);
            return p;
        }
    }

    private static final BlockState HULL = ModBlocks.WEATHERED_HULL.defaultBlockState();
    private static final BlockState DEBRIS = ModBlocks.SALVAGE_DEBRIS.defaultBlockState();
    private static final BlockState PANEL = ModBlocks.SOLAR_PANEL.defaultBlockState();
    private static final BlockState BARS = Blocks.IRON_BARS.defaultBlockState();
    private static final BlockState ROD = Blocks.LIGHTNING_ROD.defaultBlockState();
    private static final BlockState GLASS = Blocks.GLASS.defaultBlockState();
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    /** Noctis: a 9-wide glass dome over a hull floor, cracked open on one side, overgrown; telescope and specimen lights. */
    private static BlockPos observatory(B b) {
        b.pad(-5, -5, 5, 5, NyxBlocks.NOCTIS_STONE.defaultBlockState());
        b.fill(-4, -1, -4, 4, -1, 4, HULL);
        for (int x = -5; x <= 5; x++) for (int z = -5; z <= 5; z++) for (int y = 0; y <= 5; y++) {
            double d = Math.sqrt(x * x + z * z + (y * 1.1) * (y * 1.1));
            if (d > 4.6 && d <= 5.5) {
                boolean rib = x == 0 || z == 0 || y == 0;
                boolean cracked = x >= 2 && z <= -1 && y >= 1 && (x + y + z) % 3 != 0;     // a broken sector
                if (!cracked) b.set(x, y, z, rib ? HULL : GLASS);
            }
        }
        b.set(0, 0, 5, AIR);
        b.set(0, 1, 5, AIR);                                                // the doorway
        b.set(0, 0, 4, AIR);
        b.set(0, 1, 4, AIR);
        BlockPos cache = b.cache(-2, 0, -2);
        b.set(-3, 0, -2, ModBlocks.TELESCOPE.defaultBlockState());          // aimed at the canopy through the dome
        b.set(-2, 0, 2, NyxBlocks.LUMICAP_LANTERN.defaultBlockState());        // specimen lights, still glowing
        b.set(2, 0, 2, NyxBlocks.LUMICAP_LANTERN.defaultBlockState());
        b.set(-1, 0, -3, DEBRIS);
        for (int[] p : new int[][]{{1, 0, -1}, {3, 0, 0}, {-3, 0, 1}, {0, 0, 2}}) b.set(p[0], p[1], p[2], NyxBlocks.DUSKFERN.defaultBlockState());
        b.set(2, 0, -2, NyxBlocks.GLIMMERSHROOM.defaultBlockState());
        b.set(3, 0, -3, NyxBlocks.SHADEBLOOM.defaultBlockState());
        return cache;
    }

    /** Glacius: a derrick over a shaft in the ice, the drill chain hanging into it, a hut, a rack of ice cores. */
    private static BlockPos drillStation(B b) {
        b.pad(-5, -4, 5, 4, NyxBlocks.GLACIAL_ICE.defaultBlockState());
        // the hut (3x3 inside), door to the south
        b.fill(-5, -1, -3, -1, -1, 1, HULL);
        b.fill(-5, 0, -3, -1, 2, 1, HULL);
        b.fill(-4, 0, -2, -2, 1, 0, AIR);
        b.set(-3, 0, 1, AIR);
        b.set(-3, 1, 1, AIR);
        b.set(-5, 1, -1, GLASS);
        b.set(-1, 1, -1, GLASS);
        BlockPos cache = b.cache(-4, 0, -2);
        b.set(-2, 0, -2, DEBRIS);                                             // the drill console, dead
        // the derrick: four legs leaning in, a crown, the drill chain down the shaft
        for (int[] c : new int[][]{{1, -2}, {5, -2}, {1, 2}, {5, 2}}) {
            for (int y = 0; y <= 7; y++) {
                int lean = y >= 4 ? 1 : 0;
                b.set(c[0] + (c[0] < 3 ? lean : -lean), y, c[1] + (c[1] < 0 ? lean : -lean), BARS);
            }
        }
        b.fill(2, 8, -1, 4, 8, 1, HULL);
        b.set(3, 9, 0, ROD);
        for (int y = -12; y <= 7; y++) b.set(3, y, 0, y >= 0 ? Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y) : AIR);
        for (int y = -12; y < 0; y += 3) b.set(3, y, 0, Blocks.CHAIN.defaultBlockState());
        b.set(3, -13, 0, NyxBlocks.RIME_CRYSTAL.defaultBlockState());      // what the drill found
        // the core rack: ice cores laid out under iron bars
        b.fill(-4, 0, 3, -1, 0, 3, NyxBlocks.DEEP_ICE.defaultBlockState());
        b.fill(-4, 1, 3, -1, 1, 3, BARS);
        b.set(0, 0, -4, DEBRIS);
        b.set(4, 0, 3, NyxBlocks.FROSTBLOOM.defaultBlockState());
        // the warm pool that powered the station: a geothermal vent tapped beside the derrick (still steaming)
        BlockPos pool = b.at(9, 0, 0);
        NyxFeatures.lavaPool(b.level, NyxFeatures.top(b.level, pool.getX(), pool.getZ()).below(), b.random);
        return cache;
    }

    /** Umbra: six instrument pylons in a ring of radius 7 around a gravity well, the hut beside it. */
    private static BlockPos array(B b) {
        b.pad(-3, -3, 3, 3, NyxBlocks.UMBRA_STONE.defaultBlockState());
        // the well at the centre of the ring
        BlockPos core = b.at(0, -1, 0);
        NyxFeatures.well(b.level, core, b.random);
        for (int i = 0; i < 6; i++) {
            double a = i * Math.PI / 3;
            int x = (int) Math.round(Math.cos(a) * 7), z = (int) Math.round(Math.sin(a) * 7);
            BlockPos g = NyxFeatures.top(b.level, b.at(x, 0, z).getX(), b.at(x, 0, z).getZ());
            b.level.setBlock(g, HULL, 2);
            b.level.setBlock(g.above(), BARS, 2);
            b.level.setBlock(g.above(2), BARS, 2);
            b.level.setBlock(g.above(3), i % 2 == 0 ? ROD : Blocks.END_ROD.defaultBlockState(), 2);
            if (i == 4) b.level.setBlock(g.above(2), DEBRIS, 2);           // one pylon knocked askew
        }
        // the hut, outside the ring to the south
        BlockPos h0 = NyxFeatures.top(b.level, b.at(0, 0, 11).getX(), b.at(0, 0, 11).getZ());
        B hut = new B(b.level, h0, b.facing, b.random);
        hut.pad(-2, -2, 2, 2, NyxBlocks.UMBRA_STONE.defaultBlockState());
        hut.fill(-2, -1, -2, 2, -1, 2, HULL);
        hut.fill(-2, 0, -2, 2, 2, 2, HULL);
        hut.fill(-1, 0, -1, 1, 1, 1, AIR);
        hut.set(0, 0, -2, AIR);
        hut.set(0, 1, -2, AIR);
        hut.set(2, 1, 0, GLASS);
        BlockPos cache = hut.cache(1, 0, 1);
        hut.set(-1, 0, 1, NyxBlocks.GRAVITON_CRYSTAL.defaultBlockState());   // a sample on the bench
        return cache;
    }

    /** Nyx orbit: a relay buoy adrift, both solar wings out, the dish tilted. */
    private static BlockPos buoy(B b) {
        b.fill(-1, -1, -1, 1, 1, 1, HULL);
        b.set(0, 0, 0, AIR);
        b.set(0, 0, -1, AIR);
        BlockPos cache = b.cache(0, 0, 0);
        b.set(0, 2, 0, BARS);
        b.set(0, 3, 0, ROD);
        b.fill(-1, 3, 1, 1, 3, 1, BARS);
        for (int x = 2; x <= 6; x++) b.set(x, 0, 0, PANEL);
        for (int x = -6; x <= -2; x++) b.set(x, 0, 0, PANEL);
        b.set(0, -2, 0, NyxBlocks.LUMICAP_LANTERN.defaultBlockState());          // the beacon lamp, still lit
        return cache;
    }
}
