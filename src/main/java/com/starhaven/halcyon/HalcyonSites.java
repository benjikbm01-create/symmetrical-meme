package com.starhaven.halcyon;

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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jetbrains.annotations.Nullable;

/**
 * The wrecks of Earth's uncrewed survey probes, sent to Halcyon decades before anyone could follow. No aliens, no
 * story: each is a probe bus with a dish and a solar wing, broken where it came down, and a sealed sample cache (a
 * barrel) holding its survey log (research: Halcyon Survey) and supplies useful on that world. One wreck per 320-block
 * cell, always one 96–160 blocks from the origin; in Halcyon orbit one per 512-block cell, adrift.
 */
public final class HalcyonSites {

    public static final int CELL = 320, ORBIT_CELL = 512;

    public enum World { VIRIDIA, NERIDIA, AETHERIS, VULKAR, ORBIT }

    public record Site(int x, int z, Direction facing) {}

    private HalcyonSites() {}

    @Nullable
    public static World worldOf(ResourceKey<Level> dim) {
        if (dim.equals(Planets.VIRIDIA_KEY)) return World.VIRIDIA;
        if (dim.equals(Planets.NERIDIA_KEY)) return World.NERIDIA;
        if (dim.equals(Planets.AETHERIS_KEY)) return World.AETHERIS;
        if (dim.equals(Planets.VULKAR_KEY)) return World.VULKAR;
        if (dim.equals(Planets.HALCYON_ORBIT_KEY)) return World.ORBIT;
        return null;
    }

    public static int cell(World w) {
        return w == World.ORBIT ? ORBIT_CELL : CELL;
    }

    /** The cache's loot table: {@code starhaven:chests/halcyon_probe_<world>}. */
    public static ResourceKey<LootTable> loot(World w) {
        return ResourceKey.create(Registries.LOOT_TABLE, Starhaven.id("chests/halcyon_probe_" + w.name().toLowerCase(java.util.Locale.ROOT)));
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
        long h = mix(seed, cellX, cellZ, 0x4A1C0 + w.ordinal() * 0x37L);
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
            // the origin cell's wreck lies 128 blocks out in any direction, often inside a neighbouring cell: check it
            // explicitly, then this cell's own (a cell's own site is never moved, so the two cannot coincide)
            Site site = siteOf(level.getSeed(), w, 0, 0);
            if (!inChunk(site, origin)) {
                int cx = Math.floorDiv(origin.getX(), cell), cz = Math.floorDiv(origin.getZ(), cell);
                if (cx == 0 && cz == 0) return false;
                site = siteOf(level.getSeed(), w, cx, cz);
                if (!inChunk(site, origin)) return false;
            }
            BlockPos at = build(level, w, site, context.random());
            Starhaven.LOG.info("[sites] Halcyon probe ({}) placed at {}", w, at);
            return true;
        }
    }

    static boolean inChunk(Site site, BlockPos origin) {
        return Math.floorDiv(site.x(), 16) == Math.floorDiv(origin.getX(), 16) && Math.floorDiv(site.z(), 16) == Math.floorDiv(origin.getZ(), 16);
    }

    /** Builds the wreck of one site and returns the cache's position. Public for the GameTest. */
    public static BlockPos build(WorldGenLevel level, World w, Site site, RandomSource random) {
        int y;
        if (w == World.ORBIT) {
            y = 96 + Math.floorMod(site.x() * 7 + site.z() * 3, 40);
        } else {
            y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, site.x(), site.z());
            if (w == World.AETHERIS && y <= level.getMinBuildHeight() + 2) {
                // no island here: the probe came to rest on a small rock it pulled with it into a stable float
                y = 112;
                for (int dx = -5; dx <= 5; dx++) for (int dy = -6; dy <= 0; dy++) for (int dz = -5; dz <= 5; dz++) {
                    if (dx * dx + dz * dz <= 25 + dy * 4) {
                        level.setBlock(new BlockPos(site.x() + dx, y - 1 + dy, site.z() + dz),
                            dy == 0 ? HalcyonBlocks.AETHER_TURF.defaultBlockState() : HalcyonBlocks.SKYSTONE.defaultBlockState(), 2);
                    }
                }
            }
        }
        return build(level, w, new BlockPos(site.x(), y, site.z()), site.facing(), random);
    }

    /** Builds a wreck with its base at {@code at}; returns the cache's position. */
    public static BlockPos build(WorldGenLevel level, World w, BlockPos at, Direction facing, RandomSource random) {
        B b = new B(level, at, facing, random);
        BlockPos cache = switch (w) {
            case VIRIDIA -> viridia(b);
            case NERIDIA -> neridia(b);
            case AETHERIS -> aetheris(b);
            case VULKAR -> vulkar(b);
            case ORBIT -> orbit(b);
        };
        if (level.getBlockEntity(cache) instanceof RandomizableContainer container) {
            container.setLootTable(loot(w), random.nextLong());
        }
        return cache;
    }

    /** Builder in site coordinates (x right, z back, y up), rotated by the site's facing (as DestinationSites). */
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

        void foundation(int x0, int z0, int x1, int z1, BlockState s) {
            for (int x = x0; x <= x1; x++)
                for (int z = z0; z <= z1; z++)
                    for (int y = -1; y >= -8; y--) {
                        BlockPos p = at(x, y, z);
                        BlockState here = level.getBlockState(p);
                        if (!here.isAir() && !here.canBeReplaced() && here.getFluidState().isEmpty()) break;
                        level.setBlock(p, s, 2);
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
                if (top.getY() > level.getMinBuildHeight() + 2 && Math.abs(top.getY() - o.getY()) < 6
                    && level.getBlockState(top).canBeReplaced() && level.getFluidState(top).isEmpty()) {
                    level.setBlock(top, s, 2);
                }
            }
        }
    }

    private static final BlockState HULL = ModBlocks.WEATHERED_HULL.defaultBlockState();
    private static final BlockState DEBRIS = ModBlocks.SALVAGE_DEBRIS.defaultBlockState();
    private static final BlockState PANEL = ModBlocks.SOLAR_PANEL.defaultBlockState();
    private static final BlockState BARS = Blocks.IRON_BARS.defaultBlockState();
    private static final BlockState ROD = Blocks.LIGHTNING_ROD.defaultBlockState();
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    /** The probe bus itself: a 3x2x3 hull box, its dish on a mast, one solar wing (one torn off), cache inside. */
    private static BlockPos bus(B b, int y, boolean wingTorn) {
        b.fill(-1, y, -1, 1, y + 1, 1, HULL);
        b.set(0, y + 1, 0, AIR);
        b.set(0, y + 1, -1, AIR);                                // the hatch blown open
        BlockPos cache = b.cache(0, y + 1, 0);
        b.set(0, y + 2, 0, BARS);
        b.set(0, y + 3, 0, ROD);                                 // the antenna mast
        b.fill(-1, y + 3, 1, 1, y + 3, 1, BARS);                 // the dish frame, bent
        b.set(1, y + 4, 1, BARS);
        for (int x = 2; x <= 5; x++) b.set(x, y + 1, 0, PANEL);
        if (!wingTorn) for (int x = -5; x <= -2; x++) b.set(x, y + 1, 0, PANEL);
        return cache;
    }

    /** Viridia: a lander half sunk in the soil, overgrown with glowfronds and moss, its torn wing in the undergrowth. */
    private static BlockPos viridia(B b) {
        b.foundation(-2, -2, 2, 2, HalcyonBlocks.VIRIDIA_LOAM.defaultBlockState());
        BlockPos cache = bus(b, -1, true);
        b.fill(-4, 0, 3, -3, 0, 3, PANEL);
        b.scatter(6, 5, HalcyonBlocks.GLOWFROND.defaultBlockState());
        b.scatter(7, 3, DEBRIS);
        return cache;
    }

    /** Neridia: splashed down by an island, floating on its float collar where the sea is, beached where it is not. */
    private static BlockPos neridia(B b) {
        boolean sea = !b.level.getFluidState(b.at(0, -1, 0)).isEmpty();
        if (sea) {
            b.fill(-2, -1, -2, 2, -1, 2, ModBlocks.DECK_PLATING.defaultBlockState());   // float collar
        } else {
            b.foundation(-2, -2, 2, 2, HalcyonBlocks.NERIDIA_SAND.defaultBlockState());
        }
        BlockPos cache = bus(b, 0, false);
        b.scatter(6, 3, DEBRIS);
        return cache;
    }

    /** Aetheris: snagged on an island's edge, the dish torn off by the wind, one wing hanging. */
    private static BlockPos aetheris(B b) {
        b.foundation(-2, -2, 2, 2, HalcyonBlocks.SKYSTONE.defaultBlockState());
        BlockPos cache = bus(b, 0, false);
        b.set(0, 3, 0, AIR);
        b.fill(-1, 3, 1, 1, 3, 1, AIR);
        b.set(1, 4, 1, AIR);
        b.scatter(5, 3, DEBRIS);
        return cache;
    }

    /** Vulkar: half-melted on a basalt flat, a glassy obsidian puddle where its heat shield burned through. */
    private static BlockPos vulkar(B b) {
        b.foundation(-3, -3, 3, 3, HalcyonBlocks.VULKAR_BASALT.defaultBlockState());
        b.fill(-3, -1, -3, 3, -1, 3, Blocks.OBSIDIAN.defaultBlockState());
        b.set(2, -1, -2, Blocks.MAGMA_BLOCK.defaultBlockState());
        BlockPos cache = bus(b, 0, true);
        b.set(-1, 1, 1, Blocks.MAGMA_BLOCK.defaultBlockState());
        b.scatter(6, 4, DEBRIS);
        return cache;
    }

    /** Halcyon orbit: a relay probe adrift, both wings still out, slowly tumbling (tilted dish). */
    private static BlockPos orbit(B b) {
        BlockPos cache = bus(b, 0, false);
        b.fill(-1, -1, -1, 1, -1, 1, HULL);
        return cache;
    }
}
