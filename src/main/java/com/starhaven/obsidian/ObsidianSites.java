package com.starhaven.obsidian;

import com.starhaven.Starhaven;
import com.starhaven.registry.ModBlocks;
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
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jetbrains.annotations.Nullable;

/**
 * Salvage sites of the Obsidian system: the remains of an earlier, uncrewed industrial survey that came to exploit
 * these worlds and lost its machines to them. No story and no people — each site is something to explore: wrecked
 * equipment, a supply cache (a barrel) and a sealed recorder (a second barrel) whose log is the world's research
 * sample. One per 320-block cell, always one 110–150 blocks from the origin; in orbit one per 512-block cell.
 * <ul>
 * <li><b>Ferrus</b> — a wrecked mining rig: a toppled drill derrick over a bore hole into a lode (where a Deep Drill
 *     can stand), a crew hut with a fallen-in roof, a spill of raw ore.</li>
 * <li><b>Tempest</b> — a weather station on a rise: a scorched mast with its lightning rod still up, a fallen second mast,
 *     fulgurite fused around the foot, the instrument hut.</li>
 * <li><b>Infernum</b> — a thermal research outpost beside a fissure: a heat-shielded lab cracked open, a half-melted
 *     probe, obsidian where the shielding burned through.</li>
 * <li><b>Orbit</b> — a section of an ore freighter adrift, its cargo hold torn open.</li>
 * </ul>
 */
public final class ObsidianSites {

    public static final int CELL = 320, ORBIT_CELL = 512;

    public enum World { FERRUS, TEMPEST, INFERNUM, ORBIT }

    public record Site(int x, int z, Direction facing) {}

    /** The two containers of a built site. */
    public record Built(BlockPos cache, BlockPos recorder) {}

    private ObsidianSites() {}

    @Nullable
    public static World worldOf(ResourceKey<Level> dim) {
        if (dim.equals(ObsidianPlanets.FERRUS_KEY)) return World.FERRUS;
        if (dim.equals(ObsidianPlanets.TEMPEST_KEY)) return World.TEMPEST;
        if (dim.equals(ObsidianPlanets.INFERNUM_KEY)) return World.INFERNUM;
        if (dim.equals(ObsidianPlanets.OBSIDIAN_ORBIT_KEY)) return World.ORBIT;
        return null;
    }

    public static int cell(World w) {
        return w == World.ORBIT ? ORBIT_CELL : CELL;
    }

    static String name(World w) {
        return w.name().toLowerCase(java.util.Locale.ROOT);
    }

    /** Supplies: {@code starhaven:chests/obsidian_site_<world>}. */
    public static ResourceKey<LootTable> loot(World w) {
        return ResourceKey.create(Registries.LOOT_TABLE, Starhaven.id("chests/obsidian_site_" + name(w)));
    }

    /** The recorder: {@code starhaven:chests/obsidian_recorder_<world>} (the research sample). */
    public static ResourceKey<LootTable> recorderLoot(World w) {
        return ResourceKey.create(Registries.LOOT_TABLE, Starhaven.id("chests/obsidian_recorder_" + name(w)));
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
        long h = mix(seed, cellX, cellZ, 0x0B51D + w.ordinal() * 0x53L);
        int chunks = cell / 16;
        int x = (cellX * chunks + 2 + (int) Math.floorMod(h, chunks - 4)) * 16 + 8;
        int z = (cellZ * chunks + 2 + (int) Math.floorMod(h >>> 16, chunks - 4)) * 16 + 8;
        if (cellX == 0 && cellZ == 0) {
            double ang = Math.floorMod(h >>> 32, 360) * Math.PI / 180;
            int r = w == World.ORBIT ? 220 : 120;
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
            Built b = build(level, w, site, context.random());
            Starhaven.LOG.info("[sites] Obsidian salvage site ({}) placed: cache {}, recorder {}", w, b.cache(), b.recorder());
            return true;
        }
    }

    static boolean inChunk(Site site, BlockPos origin) {
        return Math.floorDiv(site.x(), 16) == Math.floorDiv(origin.getX(), 16) && Math.floorDiv(site.z(), 16) == Math.floorDiv(origin.getZ(), 16);
    }

    /** Builds the site and returns its two containers. Public for the GameTest. */
    public static Built build(WorldGenLevel level, World w, Site site, RandomSource random) {
        int y = w == World.ORBIT ? 100 + Math.floorMod(site.x() * 7 + site.z() * 3, 40)
            : level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, site.x(), site.z());
        return build(level, w, new BlockPos(site.x(), y, site.z()), site.facing(), random);
    }

    public static Built build(WorldGenLevel level, World w, BlockPos at, Direction facing, RandomSource random) {
        B b = new B(level, at, facing, random);
        Built built = switch (w) {
            case FERRUS -> ferrus(b);
            case TEMPEST -> tempest(b);
            case INFERNUM -> infernum(b);
            case ORBIT -> orbit(b);
        };
        if (level.getBlockEntity(built.cache()) instanceof RandomizableContainer c) c.setLootTable(loot(w), random.nextLong());
        if (level.getBlockEntity(built.recorder()) instanceof RandomizableContainer c) c.setLootTable(recorderLoot(w), random.nextLong());
        return built;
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

        /** Levels the ground: fills under the footprint down to solid ground and clears what is above it. */
        void pad(int x0, int z0, int x1, int z1, BlockState floor, int clear) {
            for (int x = x0; x <= x1; x++)
                for (int z = z0; z <= z1; z++) {
                    for (int y = 1; y <= clear; y++) set(x, y - 1 + 0, z, Blocks.AIR.defaultBlockState());
                    for (int y = -1; y >= -10; y--) {
                        BlockPos p = at(x, y, z);
                        BlockState here = level.getBlockState(p);
                        if (!here.isAir() && !here.canBeReplaced() && here.getFluidState().isEmpty()) break;
                        level.setBlock(p, floor, 2);
                    }
                }
        }

        BlockPos barrel(int x, int y, int z) {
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
    private static final BlockState BARS = Blocks.IRON_BARS.defaultBlockState();
    private static final BlockState CHAIN = Blocks.CHAIN.defaultBlockState();
    private static final BlockState ROD = Blocks.LIGHTNING_ROD.defaultBlockState();
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState LAMP = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);

    /** A small hut of weathered hull plates (5 wide, 4 deep, 3 high), door opening at the front; returns nothing. */
    private static void hut(B b, int x0, int z0, boolean roofFallen) {
        b.fill(x0, 0, z0, x0 + 4, 2, z0 + 3, HULL);
        b.fill(x0 + 1, 0, z0 + 1, x0 + 3, 1, z0 + 2, AIR);
        b.set(x0 + 2, 0, z0, AIR);
        b.set(x0 + 2, 1, z0, AIR);
        if (roofFallen) {
            b.fill(x0 + 2, 2, z0 + 1, x0 + 4, 2, z0 + 2, AIR);
            b.set(x0 + 3, 0, z0 + 1, DEBRIS);
        } else {
            b.set(x0 + 2, 1, z0 + 2, LAMP);
        }
    }

    /** Ferrus: a wrecked mining rig over a lode. */
    private static Built ferrus(B b) {
        b.pad(-6, -4, 7, 6, ObsidianBlocks.FERRUS_ROCK.defaultBlockState(), 6);
        // the bore hole into a lode (a working spot for a Deep Drill)
        b.fill(-1, -4, -1, 1, -1, 1, ObsidianBlocks.FERRUS_LODE.defaultBlockState());
        b.set(0, -1, 0, AIR);
        // derrick: two standing legs, the rest of the lattice toppled over the ground
        for (int y = 0; y < 7; y++) {
            b.set(-2, y, -2, BARS);
            b.set(2, y, -2, BARS);
        }
        b.fill(-2, 7, -2, 2, 7, -2, ObsidianBlocks.FERRITE_PLATING.defaultBlockState());
        b.set(0, 6, -2, CHAIN);
        b.set(0, 5, -2, CHAIN);
        for (int x = 3; x <= 9; x++) {
            b.set(x, 0, 2, BARS);
            if (x % 2 == 1) b.set(x, 1, 2, BARS);
        }
        b.set(-2, 0, 2, ModBlocks.SALVAGE_DEBRIS.defaultBlockState());
        // the drill head, snapped off
        b.fill(3, 0, -3, 4, 1, -3, Blocks.POLISHED_BLACKSTONE.defaultBlockState());
        b.set(5, 0, -3, Blocks.POINTED_DRIPSTONE.defaultBlockState());
        // crew hut with the cache; the recorder lies by the derrick
        hut(b, -6, 2, true);
        BlockPos cache = b.barrel(-5, 0, 4);
        BlockPos recorder = b.barrel(1, 0, -3);
        // ore spill from an overturned cart
        b.set(6, 0, 4, Blocks.RAW_IRON_BLOCK.defaultBlockState());
        b.set(7, 0, 5, ObsidianBlocks.FERRITE_ORE.defaultBlockState());
        b.set(5, 0, 5, Blocks.RAW_COPPER_BLOCK.defaultBlockState());
        b.scatter(8, 5, DEBRIS);
        return new Built(cache, recorder);
    }

    /** Tempest: a storm-recording station on a rise. */
    private static Built tempest(B b) {
        b.pad(-5, -4, 6, 5, ObsidianBlocks.TEMPEST_STONE.defaultBlockState(), 6);
        // scorched foot of the mast: fulgurite fused into the ground
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            if (Math.abs(x) + Math.abs(z) <= 3 && b.random.nextInt(3) != 0) b.set(x, -1, z, ObsidianBlocks.FULGURITE.defaultBlockState());
        }
        // the mast: iron lattice with a lightning rod; cross-arms for the instruments
        for (int y = 0; y < 13; y++) b.set(0, y, 0, BARS);
        b.set(0, 13, 0, ROD);
        b.fill(-2, 9, 0, 2, 9, 0, BARS);
        b.fill(0, 11, -1, 0, 11, 1, BARS);
        b.set(-2, 8, 0, CHAIN);
        // a fallen second mast
        for (int z = 2; z <= 9; z++) b.set(-3, 0, z, BARS);
        b.set(-3, 0, 10, ROD);
        // the instrument hut with both containers
        hut(b, 2, 1, false);
        BlockPos cache = b.barrel(3, 0, 3);
        BlockPos recorder = b.barrel(5, 0, 3);
        b.set(4, 0, 3, Blocks.LECTERN.defaultBlockState());
        b.scatter(7, 4, DEBRIS);
        return new Built(cache, recorder);
    }

    /** Infernum: a thermal research outpost beside a fissure. */
    private static Built infernum(B b) {
        b.pad(-6, -5, 6, 5, ObsidianBlocks.INFERNUM_BASALT.defaultBlockState(), 7);
        // the fissure it came to study (glowing, two deep), three blocks from the lab
        for (int x = -5; x <= 5; x++) {
            int z = -4 + (x % 3 == 0 ? 1 : 0);
            b.set(x, -1, z, ObsidianBlocks.MAGMA_FISSURE.defaultBlockState());
            b.set(x, -2, z, ObsidianBlocks.MAGMA_FISSURE.defaultBlockState());
        }
        // the lab: heat-shielded walls (hull and ferrite... the shielding burned through into obsidian)
        b.fill(-3, 0, 0, 3, 3, 4, HULL);
        b.fill(-2, 0, 1, 2, 2, 3, AIR);
        b.fill(-3, 0, 0, -1, 2, 0, Blocks.OBSIDIAN.defaultBlockState());
        b.fill(0, 0, 0, 0, 1, 0, AIR);                 // the door
        b.fill(1, 3, 1, 3, 3, 3, AIR);                 // cracked roof
        b.set(2, 0, 3, Blocks.MAGMA_BLOCK.defaultBlockState());
        b.set(-2, 2, 2, LAMP);
        BlockPos cache = b.barrel(-2, 0, 3);
        BlockPos recorder = b.barrel(-2, 0, 1);
        // the probe on its arm over the fissure, half melted
        b.fill(4, 0, -2, 4, 3, -2, BARS);
        b.set(4, 4, -2, Blocks.CAULDRON.defaultBlockState());
        b.set(5, 0, -1, Blocks.OBSIDIAN.defaultBlockState());
        b.scatter(7, 4, DEBRIS);
        return new Built(cache, recorder);
    }

    /** Obsidian orbit: a torn-open freighter section adrift. */
    private static Built orbit(B b) {
        b.fill(-3, 0, -3, 3, 4, 3, HULL);
        b.fill(-2, 1, -2, 2, 3, 2, AIR);
        b.fill(3, 1, -1, 3, 3, 1, AIR);               // torn open
        b.fill(-2, 1, -2, -2, 1, 0, Blocks.RAW_IRON_BLOCK.defaultBlockState());
        b.set(-1, 1, -2, Blocks.RAW_COPPER_BLOCK.defaultBlockState());
        for (int z = -3; z <= 3; z += 2) b.fill(4, 0, z, 6, 0, z, BARS);
        BlockPos cache = b.barrel(1, 1, 2);
        BlockPos recorder = b.barrel(-1, 1, 2);
        b.set(0, 3, 0, LAMP);
        return new Built(cache, recorder);
    }
}
