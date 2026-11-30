package com.starhaven.mars;

import com.starhaven.Starhaven;
import com.starhaven.block.InteractiveBlocks.DataTerminal;
import com.starhaven.block.InteractiveBlocks.SiteKind;
import com.starhaven.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Abandoned places on Mars, each telling a small story through what was left behind. One site per 256-block cell,
 * anchored at a chunk centre (so it never reaches more than 12 blocks out of its chunk). Every 2×2 block of cells holds
 * one of each of the first four kinds, so a survey station, a mining rig, a cargo lander and an unfinished habitat are
 * never more than a few hundred blocks away; half of the habitat cells hold a buried lab instead.
 *
 * <ul>
 *   <li>Geological Survey Station: two rooms, lab benches, sample tanks, a breached wall and dust drifting in.
 *       Terminal: Survey Records.</li>
 *   <li>Abandoned Mining Rig: a drill derrick over an open pit (ore and ice exposed in the walls), a toppled exosuit
 *       frame and the control shed. Terminal: Exosuit Actuator Data.</li>
 *   <li>Crashed Cargo Lander: a half-buried hull with a torn cargo bay, a debris trail behind it. Terminal: Vehicle Bay
 *       Schematics; the bay still holds supplies (fuel canisters among them).</li>
 *   <li>Unfinished Habitat: a deck and a half-built room frame, crates of supplies, the builder's log.
 *       Terminal: an Emergency Shelter Pack.</li>
 *   <li>Buried Research Lab: an entry hut over a ladder shaft into a dark lab below the dust. Terminal: atmospheric
 *       samples.</li>
 * </ul>
 */
public final class MarsSites {

    public static final int CELL = 256;
    public static final ResourceKey<LootTable> SURVEY_LOOT = loot("survey_station");
    public static final ResourceKey<LootTable> MINING_LOOT = loot("mining_rig");
    public static final ResourceKey<LootTable> CARGO_LOOT = loot("cargo_lander");
    public static final ResourceKey<LootTable> HABITAT_LOOT = loot("unfinished_habitat");
    public static final ResourceKey<LootTable> LAB_LOOT = loot("buried_lab");

    public enum Kind { SURVEY, MINING, CARGO, SHELTER, LAB }

    public record Site(int x, int z, Kind kind, int variant) {}

    private MarsSites() {}

    private static ResourceKey<LootTable> loot(String name) {
        return ResourceKey.create(Registries.LOOT_TABLE, Starhaven.id("chests/" + name));
    }

    private static long mix(long seed, int cx, int cz) {
        long h = seed ^ (cx * 0x9E3779B97F4A7C15L) ^ (cz * 0xC2B2AE3D27D4EB4FL) ^ 0x6D617273L;
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        h *= 0xC4CEB9FE1A85EC53L;
        h ^= h >>> 33;
        return h;
    }

    public static Site siteOf(long seed, int cellX, int cellZ) {
        long h = mix(seed, cellX, cellZ);
        int chunksPerCell = CELL / 16;
        int chunkX = cellX * chunksPerCell + 2 + (int) Math.floorMod(h, chunksPerCell - 4);
        int chunkZ = cellZ * chunksPerCell + 2 + (int) Math.floorMod(h >>> 16, chunksPerCell - 4);
        Kind kind = Kind.values()[(cellX & 1) << 1 | (cellZ & 1)];
        if (kind == Kind.SHELTER && ((h >>> 40) & 1) == 0) kind = Kind.LAB;
        return new Site(chunkX * 16 + 8, chunkZ * 16 + 8, kind, (int) Math.floorMod(h >>> 48, 4));
    }

    public static SiteKind terminalKind(Kind kind) {
        return switch (kind) {
            case SURVEY -> SiteKind.SURVEY;
            case MINING -> SiteKind.MINING;
            case CARGO -> SiteKind.CARGO;
            case SHELTER -> SiteKind.SHELTER;
            case LAB -> SiteKind.LAB;
        };
    }

    // ------------------------------------------------------------------ world generation

    public static final class SiteFeature extends Feature<NoneFeatureConfiguration> {

        public SiteFeature() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
            WorldGenLevel level = context.level();
            BlockPos origin = context.origin();
            Site site = siteOf(level.getSeed(), Math.floorDiv(origin.getX(), CELL), Math.floorDiv(origin.getZ(), CELL));
            if (Math.floorDiv(site.x(), 16) != Math.floorDiv(origin.getX(), 16) || Math.floorDiv(site.z(), 16) != Math.floorDiv(origin.getZ(), 16)) {
                return false;
            }
            int y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, site.x(), site.z());
            Build b = new Build(level, new BlockPos(site.x(), y, site.z()), Direction.from2DDataValue(site.variant()), context.random());
            switch (site.kind()) {
                case SURVEY -> survey(b);
                case MINING -> mining(b);
                case CARGO -> cargo(b);
                case SHELTER -> shelter(b);
                case LAB -> lab(b);
            }
            return true;
        }
    }

    /** A small builder working in site coordinates (x right, z back, y up), rotated by the site's facing. */
    static final class Build {
        final WorldGenLevel level;
        final BlockPos o;
        final Direction facing;
        final RandomSource random;

        Build(WorldGenLevel level, BlockPos o, Direction facing, RandomSource random) {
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

        Direction turn(Direction local) {
            Direction d = local;
            for (int i = 0; i < facing.get2DDataValue(); i++) d = d.getClockWise();
            return d;
        }

        void set(int x, int y, int z, BlockState s) {
            level.setBlock(at(x, y, z), s, 2);
        }

        void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
            for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++)
                for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++)
                    for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) set(x, y, z, s);
        }

        /** Solid ground under a footprint (no floating floors over craters). */
        void foundation(int x0, int z0, int x1, int z1, BlockState s) {
            for (int x = x0; x <= x1; x++)
                for (int z = z0; z <= z1; z++)
                    for (int y = -1; y >= -8; y--) {
                        BlockPos p = at(x, y, z);
                        if (!level.getBlockState(p).isAir() && !level.getBlockState(p).canBeReplaced()) break;
                        level.setBlock(p, s, 2);
                    }
        }

        void terminal(int x, int y, int z, Direction localFacing, Kind kind) {
            set(x, y, z, ModBlocks.DATA_TERMINAL.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, turn(localFacing))
                .setValue(DataTerminal.LOOTED, false).setValue(DataTerminal.KIND, terminalKind(kind)));
        }

        void barrel(int x, int y, int z, ResourceKey<LootTable> table) {
            BlockPos p = at(x, y, z);
            level.setBlock(p, Blocks.BARREL.defaultBlockState(), 2);
            if (level.getBlockEntity(p) instanceof RandomizableContainerBlockEntity c) c.setLootTable(table, random.nextLong());
        }

        /** Dust drifted in: a few loose dust blocks on a floor. */
        void dust(int x0, int y, int z0, int x1, int z1, float chance) {
            for (int x = x0; x <= x1; x++)
                for (int z = z0; z <= z1; z++)
                    if (random.nextFloat() < chance && level.getBlockState(at(x, y, z)).isAir()) set(x, y, z, ModBlocks.MARS_DUST.defaultBlockState());
        }
    }

    private static final BlockState HULL = ModBlocks.WEATHERED_HULL.defaultBlockState();
    private static final BlockState DEBRIS = ModBlocks.SALVAGE_DEBRIS.defaultBlockState();
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    /** Geological Survey Station: two rooms with a doorway between, one wall breached by a storm. */
    static void survey(Build b) {
        b.foundation(-5, -4, 5, 4, ModBlocks.MARS_ROCK.defaultBlockState());
        b.fill(-5, 0, -4, 5, 0, 4, HULL);                       // floor
        b.fill(-5, 1, -4, 5, 4, -4, HULL);                      // walls
        b.fill(-5, 1, 4, 5, 4, 4, HULL);
        b.fill(-5, 1, -4, -5, 4, 4, HULL);
        b.fill(5, 1, -4, 5, 4, 4, HULL);
        b.fill(-5, 5, -4, 5, 5, 4, HULL);                       // roof
        b.fill(-4, 1, -3, 4, 4, 3, AIR);
        b.fill(0, 1, -3, 0, 4, 3, HULL);                        // partition with a doorway
        b.fill(0, 1, 0, 0, 2, 0, AIR);
        b.fill(-1, 1, -4, -2, 2, -4, AIR);                      // front door
        for (int x : new int[]{-3, 2}) b.fill(x, 3, 4, x + 1, 3, 4, Blocks.GLASS_PANE.defaultBlockState());
        // the storm took part of the east wall and some of the roof; dust drifted in
        b.fill(5, 2, 1, 5, 4, 3, AIR);
        b.fill(3, 5, 1, 4, 5, 3, AIR);
        b.dust(1, 1, 0, 4, 3, 0.45f);
        b.set(5, 1, 2, ModBlocks.MARS_DUST.defaultBlockState());
        // west room: the lab — benches, sample tanks, the survey terminal
        b.set(-4, 1, 3, ModBlocks.LAB_BENCH.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, b.turn(Direction.NORTH)));
        b.set(-3, 1, 3, ModBlocks.LAB_BENCH.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, b.turn(Direction.NORTH)));
        b.set(-4, 1, -2, Blocks.CAULDRON.defaultBlockState());
        b.set(-4, 1, -1, Blocks.CAULDRON.defaultBlockState());
        b.terminal(-2, 1, 3, Direction.NORTH, Kind.SURVEY);
        b.barrel(-1, 1, 3, SURVEY_LOOT);
        // east room: storage, a toppled rack
        b.set(4, 1, -3, ModBlocks.EQUIPMENT_RACK.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, b.turn(Direction.SOUTH)));
        b.set(3, 1, -3, DEBRIS);
        // antenna mast with a dish
        b.fill(-5, 6, -4, -5, 9, -4, Blocks.IRON_BARS.defaultBlockState());
        b.set(-5, 10, -4, Blocks.LIGHTNING_ROD.defaultBlockState());
    }

    /** Abandoned Mining Rig: derrick over a pit, exposed ore and ice, a toppled exosuit frame, the control shed. */
    static void mining(Build b) {
        // the pit, with hematite and ice showing in the walls
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++)
                for (int y = 0; y >= -7; y--) b.set(x, y, z, AIR);
        for (int y = -7; y <= -1; y++) {
            for (int i = -2; i <= 2; i++) {
                BlockState wall = (y + i) % 3 == 0 ? ModBlocks.HEMATITE_ORE.defaultBlockState()
                    : (y + i) % 4 == 0 ? ModBlocks.SUBSURFACE_ICE.defaultBlockState() : null;
                if (wall != null) {
                    b.set(i, y, -3, wall);
                    b.set(3, y, i, wall);
                }
            }
        }
        b.fill(-2, -8, -2, 2, -8, 2, ModBlocks.MARS_ROCK.defaultBlockState());
        b.set(0, -7, 0, ModBlocks.HEMATITE_ORE.defaultBlockState());
        // derrick: four legs and a crown, a drill string hanging into the pit
        for (int[] c : new int[][]{{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) b.fill(c[0], 0, c[1], c[0], 8, c[1], Blocks.IRON_BARS.defaultBlockState());
        b.fill(-3, 9, -3, 3, 9, 3, Blocks.IRON_BARS.defaultBlockState());
        b.fill(-2, 9, -2, 2, 9, 2, AIR);
        b.fill(0, 9, 0, 0, 9, 0, Blocks.IRON_BLOCK.defaultBlockState());
        b.fill(0, -4, 0, 0, 8, 0, Blocks.CHAIN.defaultBlockState());
        // a toppled exosuit frame lying beside the pit
        b.fill(5, 1, -1, 7, 1, -1, Blocks.IRON_BLOCK.defaultBlockState());
        b.set(6, 1, 0, DEBRIS);
        b.set(8, 1, -2, DEBRIS);
        b.set(8, 1, 0, Blocks.IRON_BARS.defaultBlockState());
        // control shed
        b.foundation(-9, -2, -5, 2, ModBlocks.MARS_ROCK.defaultBlockState());
        b.fill(-9, 0, -2, -5, 0, 2, HULL);
        b.fill(-9, 1, -2, -5, 3, 2, HULL);
        b.fill(-8, 1, -1, -6, 2, 1, AIR);
        b.fill(-5, 1, 0, -5, 2, 0, AIR);                       // door toward the pit
        b.set(-7, 2, -2, Blocks.GLASS_PANE.defaultBlockState());
        b.terminal(-8, 1, 0, Direction.EAST, Kind.MINING);
        b.barrel(-8, 1, 1, MINING_LOOT);
        b.dust(-8, 1, -1, -6, 1, 0.3f);
    }

    /** Crashed Cargo Lander: a half-buried hull with a torn-open cargo bay and a trail of debris. */
    static void cargo(Build b) {
        // hull sunk two blocks into the dust, nose down
        for (int z = -6; z <= 6; z++) {
            int sink = z < -3 ? -3 : -2;
            b.fill(-3, sink, z, 3, 3 - (z < -3 ? 1 : 0), z, HULL);
        }
        b.fill(-2, -1, -5, 2, 2, 5, AIR);                      // the cabin and cargo bay inside
        b.fill(-2, -2, -5, 2, -2, 5, HULL);                    // bay floor
        // torn side: a gash you can walk through
        b.fill(3, -1, 0, 3, 2, 3, AIR);
        b.fill(4, -1, 1, 4, 0, 2, DEBRIS);
        b.set(3, 3, 2, AIR);
        // cargo still strapped in the bay
        b.barrel(-2, -1, 4, CARGO_LOOT);
        b.barrel(-1, -1, 5, CARGO_LOOT);
        b.set(0, -1, 5, DEBRIS);
        b.terminal(0, -1, -5, Direction.SOUTH, Kind.CARGO);
        b.dust(-2, -1, -4, 2, 3, 0.25f);
        // engine bells at the stern and a debris trail behind the crash
        b.set(-2, 1, 7, Blocks.IRON_BLOCK.defaultBlockState());
        b.set(2, 1, 7, Blocks.IRON_BLOCK.defaultBlockState());
        for (int k = 0; k < 6; k++) {
            int z = 9 + k * 2 + b.random.nextInt(2);
            int x = b.random.nextInt(5) - 2;
            b.set(x, 0, z, DEBRIS);
        }
    }

    /** Unfinished Habitat: a deck, half-built frame, crates, and the builder's log in the terminal. */
    static void shelter(Build b) {
        b.foundation(-4, -4, 4, 4, ModBlocks.MARS_ROCK.defaultBlockState());
        b.fill(-4, 0, -4, 4, 0, 4, ModBlocks.WEATHERED_HULL.defaultBlockState());
        // corner posts and a few finished wall panels: construction stopped halfway
        for (int[] c : new int[][]{{-4, -4}, {4, -4}, {-4, 4}, {4, 4}}) b.fill(c[0], 1, c[1], c[0], 4, c[1], HULL);
        b.fill(-3, 1, 4, 3, 3, 4, HULL);
        b.fill(-4, 1, 1, -4, 3, 3, HULL);
        b.fill(-3, 4, 4, 0, 4, 4, HULL);
        // the materials that never got used, crates of supplies, the log terminal
        b.fill(2, 1, -2, 3, 1, -2, DEBRIS);
        b.set(3, 2, -2, DEBRIS);
        b.barrel(-2, 1, 3, HABITAT_LOOT);
        b.barrel(-3, 1, 3, HABITAT_LOOT);
        b.terminal(0, 1, 3, Direction.NORTH, Kind.SHELTER);
        b.dust(-3, 1, -3, 3, 2, 0.2f);
    }

    /** Buried Research Lab: an entry hut over a ladder shaft into a lab under the dust. */
    static void lab(Build b) {
        // entry hut
        b.foundation(-2, -2, 2, 2, ModBlocks.MARS_ROCK.defaultBlockState());
        b.fill(-2, 0, -2, 2, 3, 2, HULL);
        b.fill(-1, 1, -1, 1, 2, 1, AIR);
        b.fill(0, 1, -2, 0, 2, -2, AIR);                       // door
        b.set(2, 4, 2, Blocks.LIGHTNING_ROD.defaultBlockState());
        // shaft with a ladder down to the lab
        int depth = 9;
        b.fill(0, 0, 0, 0, -depth + 1, 0, AIR);
        for (int y = 0; y > -depth; y--) {
            b.set(0, y, 1, HULL);
            b.set(0, y, 0, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, b.turn(Direction.NORTH)));
        }
        b.set(0, 1, 0, Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN, true)
            .setValue(TrapDoorBlock.FACING, b.turn(Direction.NORTH)));
        // the lab: 9 x 4 x 7, dark, benches and sample tanks along the walls
        int fy = -depth - 1;
        b.fill(-4, fy, -3, 4, fy + 5, 3, HULL);
        b.fill(-3, fy + 1, -2, 3, fy + 4, 2, AIR);
        b.set(0, fy + 1, 0, AIR);
        b.fill(0, fy + 5, 0, 0, fy + 5, 0, AIR);
        for (int x = -3; x <= -1; x++) b.set(x, fy + 1, 2, ModBlocks.LAB_BENCH.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, b.turn(Direction.NORTH)));
        b.set(3, fy + 1, 2, Blocks.CAULDRON.defaultBlockState());
        b.set(3, fy + 1, 1, Blocks.CAULDRON.defaultBlockState());
        b.terminal(1, fy + 1, 2, Direction.NORTH, Kind.LAB);
        b.barrel(3, fy + 1, -2, LAB_LOOT);
        b.set(-3, fy + 4, 0, ModBlocks.WALL_LAMP.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, b.turn(Direction.EAST)));
        b.set(-2, fy + 1, -2, DEBRIS);
    }

    /** Nearest site of a kind (or any kind when null) around a position, searching ±radius cells. */
    public static Site nearest(long seed, int x, int z, int radius, Kind kind) {
        int pcx = Math.floorDiv(x, CELL), pcz = Math.floorDiv(z, CELL);
        Site best = null;
        double bestD = Double.MAX_VALUE;
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                Site s = siteOf(seed, pcx + dx, pcz + dz);
                if (kind != null && s.kind() != kind) continue;
                double d = Mth.square(s.x() - x) + Mth.square(s.z() - z);
                if (d < bestD) { bestD = d; best = s; }
            }
        }
        return best;
    }
}
