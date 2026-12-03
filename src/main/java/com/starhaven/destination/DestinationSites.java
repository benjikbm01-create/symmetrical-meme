package com.starhaven.destination;

import com.starhaven.Starhaven;
import com.starhaven.block.InteractiveBlocks.DataTerminal;
import com.starhaven.block.InteractiveBlocks.SiteKind;
import com.starhaven.registry.ModBlocks;
import com.starhaven.world.Planets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import org.jetbrains.annotations.Nullable;

/**
 * One kind of abandoned site per Stage 4 destination, each with a data terminal holding that place's research sample:
 * Mercury's Helios survey bunker, a crashed Venus lander, an asteroid prospector's camp, a derelict Jupiter
 * magnetosphere station, a flooded abyssal lab on Europa's sea floor, a Saturn ring survey buoy, a Titan methane rig and
 * an Enceladus plume observatory. One site per 320-block cell (the orbits: one per 512-block cell), always one near
 * the origin, so a site is never far from where a ship comes in.
 */
public final class DestinationSites {

    public static final int CELL = 320, ORBIT_CELL = 512;

    public record Site(int x, int z, Direction facing) {}

    private DestinationSites() {}

    public static void init() {
        Registry.register(BuiltInRegistries.FEATURE, Starhaven.id("destination_site"), new SiteFeature());
    }

    @Nullable
    public static SiteKind kindOf(ResourceKey<Level> dimension) {
        if (dimension.equals(Planets.MERCURY_KEY)) return SiteKind.HELIOS;
        if (dimension.equals(Planets.VENUS_KEY)) return SiteKind.VENERA;
        if (dimension.equals(Planets.ASTEROID_BELT_KEY)) return SiteKind.PROSPECTOR;
        if (dimension.equals(Planets.JUPITER_ORBIT_KEY)) return SiteKind.MAGNETOSPHERE;
        if (dimension.equals(Planets.EUROPA_KEY)) return SiteKind.ABYSSAL;
        if (dimension.equals(Planets.SATURN_ORBIT_KEY)) return SiteKind.RING_BUOY;
        if (dimension.equals(Planets.TITAN_KEY)) return SiteKind.METHANE_RIG;
        if (dimension.equals(Planets.ENCELADUS_KEY)) return SiteKind.PLUME;
        return null;
    }

    static boolean orbit(SiteKind kind) {
        return kind == SiteKind.MAGNETOSPHERE || kind == SiteKind.RING_BUOY;
    }

    public static int cell(SiteKind kind) {
        return orbit(kind) ? ORBIT_CELL : CELL;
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

    /** The site of a cell. Orbital derelicts keep clear of the first 160 blocks around the origin (stations). */
    public static Site siteOf(long seed, SiteKind kind, int cellX, int cellZ) {
        int cell = cell(kind);
        long h = mix(seed, cellX, cellZ, kind.ordinal() * 0x51L);
        int chunks = cell / 16;
        int chunkX = cellX * chunks + 2 + (int) Math.floorMod(h, chunks - 4);
        int chunkZ = cellZ * chunks + 2 + (int) Math.floorMod(h >>> 16, chunks - 4);
        int x = chunkX * 16 + 8, z = chunkZ * 16 + 8;
        if (cellX == 0 && cellZ == 0) {
            // the origin cell's site sits 96–160 blocks out (orbits: 200–260), so it is close but not in the way
            double ang = Math.floorMod(h >>> 32, 360) * Math.PI / 180;
            int r = orbit(kind) ? 230 : 128;
            x = (int) Math.round(Math.cos(ang) * r) & ~15 | 8;
            z = (int) Math.round(Math.sin(ang) * r) & ~15 | 8;
        }
        return new Site(x, z, Direction.from2DDataValue((int) Math.floorMod(h >>> 48, 4)));
    }

    static boolean inChunk(Site site, int chunkX, int chunkZ) {
        return Math.floorDiv(site.x(), 16) == chunkX && Math.floorDiv(site.z(), 16) == chunkZ;
    }

    /**
     * The site to build in this chunk, if any. The origin cell's site lies 128 (orbits 230) blocks out in any direction,
     * so at negative x or z it sits inside a neighbouring cell's area: it is checked first, by itself, then the chunk's own
     * cell (never cell 0,0, whose site has moved). A cell's own site is never moved, so it stays inside its cell. (Stage 4
     * looked up only the chunk's own cell, so the origin site was built in about one world in four; fixed in Stage 5.
     * Chunks generated before stay as they are.)
     */
    @Nullable
    public static Site siteIn(long seed, SiteKind kind, int chunkX, int chunkZ) {
        Site site = siteOf(seed, kind, 0, 0);
        if (inChunk(site, chunkX, chunkZ)) return site;
        int chunks = cell(kind) / 16;
        int cx = Math.floorDiv(chunkX, chunks), cz = Math.floorDiv(chunkZ, chunks);
        if (cx == 0 && cz == 0) return null;
        site = siteOf(seed, kind, cx, cz);
        return inChunk(site, chunkX, chunkZ) ? site : null;
    }

    /** The site nearest to a position (for the PDA and the telescope), within 3 cells. */
    public static Site nearest(long seed, SiteKind kind, int x, int z) {
        int cell = cell(kind);
        int cx = Math.floorDiv(x, cell), cz = Math.floorDiv(z, cell);
        Site best = null;
        double bestD = Double.MAX_VALUE;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                Site s = siteOf(seed, kind, cx + dx, cz + dz);
                double d = (s.x() - x) * (double) (s.x() - x) + (s.z() - z) * (double) (s.z() - z);
                if (d < bestD) {
                    bestD = d;
                    best = s;
                }
            }
        }
        return best;
    }

    /** Discovery id remembering that a player emptied the terminal of the site in this chunk. */
    public static String visitedId(Level level, int x, int z) {
        return "site_" + level.dimension().location().getPath() + "_" + x + "_" + z;
    }

    // ------------------------------------------------------------------ world generation

    public static final class SiteFeature extends Feature<NoneFeatureConfiguration> {

        public SiteFeature() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
            WorldGenLevel level = context.level();
            ServerLevel server = level.getLevel();
            SiteKind kind = kindOf(server.dimension());
            if (kind == null) return false;
            BlockPos origin = context.origin();
            Site site = siteIn(level.getSeed(), kind, Math.floorDiv(origin.getX(), 16), Math.floorDiv(origin.getZ(), 16));
            if (site == null) return false;
            int y;
            if (orbit(kind)) {
                y = 96 + Math.floorMod(site.x() * 7 + site.z() * 3, 40);
            } else if (kind == SiteKind.ABYSSAL) {
                // the sea floor under the ice: down through the ice shell to the water, then through the water
                BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos(site.x(), WorldShapes.EUROPA_SEA - 1, site.z());
                while (p.getY() > level.getMinBuildHeight() + 4 && level.getFluidState(p).isEmpty()) p.move(0, -1, 0);
                while (p.getY() > level.getMinBuildHeight() + 4 && !level.getFluidState(p).isEmpty()) p.move(0, -1, 0);
                if (p.getY() <= level.getMinBuildHeight() + 4) return false;
                y = p.getY() + 1;
            } else {
                y = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, site.x(), site.z());
                if (y <= level.getMinBuildHeight() + 2) {
                    if (kind != SiteKind.PROSPECTOR) return false;
                    // no asteroid under this spot: the prospectors anchored their camp to a small rock of their own
                    y = 110;
                    BlockState rock = ModBlocks.ASTEROID_ROCK.defaultBlockState(), metal = ModBlocks.METALLIC_ASTEROID.defaultBlockState();
                    for (int dx = -7; dx <= 7; dx++) for (int dy = -7; dy <= 0; dy++) for (int dz = -7; dz <= 7; dz++) {
                        if (dx * dx + dy * dy * 1.6 + dz * dz <= 49) {
                            level.setBlock(new BlockPos(site.x() + dx, y - 1 + dy, site.z() + dz),
                                (dx + dz + dy) % 4 == 0 ? metal : rock, 2);
                        }
                    }
                }
            }
            B b = new B(level, new BlockPos(site.x(), y, site.z()), site.facing(), context.random());
            switch (kind) {
                case HELIOS -> helios(b);
                case VENERA -> venera(b);
                case PROSPECTOR -> prospector(b);
                case MAGNETOSPHERE -> magnetosphere(b);
                case ABYSSAL -> abyssal(b);
                case RING_BUOY -> ringBuoy(b);
                case METHANE_RIG -> methaneRig(b);
                case PLUME -> plume(b);
                default -> { return false; }
            }
            Starhaven.LOG.info("[sites] {} placed at {}", kind, b.o);
            return true;
        }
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

        /** Hollow box: walls of {@code wall}, inside cleared to {@code inside}. */
        void room(int x0, int y0, int z0, int x1, int y1, int z1, BlockState wall, BlockState inside) {
            fill(x0, y0, z0, x1, y1, z1, wall);
            fill(x0 + 1, y0 + 1, z0 + 1, x1 - 1, y1 - 1, z1 - 1, inside);
        }

        void foundation(int x0, int z0, int x1, int z1, BlockState s) {
            for (int x = x0; x <= x1; x++)
                for (int z = z0; z <= z1; z++)
                    for (int y = -1; y >= -10; y--) {
                        BlockPos p = at(x, y, z);
                        BlockState here = level.getBlockState(p);
                        if (!here.isAir() && !here.canBeReplaced() && here.getFluidState().isEmpty()) break;
                        level.setBlock(p, s, 2);
                    }
        }

        void terminal(int x, int y, int z, Direction local, SiteKind kind) {
            set(x, y, z, ModBlocks.DATA_TERMINAL.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, turn(local))
                .setValue(DataTerminal.LOOTED, false).setValue(DataTerminal.KIND, kind));
        }

        /** Scattered wreckage on the ground around the site. */
        void scatter(int radius, int count, BlockState s) {
            for (int i = 0; i < count; i++) {
                int x = random.nextInt(radius * 2 + 1) - radius, z = random.nextInt(radius * 2 + 1) - radius;
                BlockPos top = level.getHeightmapPos(Heightmap.Types.WORLD_SURFACE_WG, at(x, 0, z));
                if (top.getY() > level.getMinBuildHeight() + 2 && Math.abs(top.getY() - o.getY()) < 6) level.setBlock(top, s, 2);
            }
        }
    }

    private static final BlockState HULL = ModBlocks.WEATHERED_HULL.defaultBlockState();
    private static final BlockState DEBRIS = ModBlocks.SALVAGE_DEBRIS.defaultBlockState();
    private static final BlockState DECK = ModBlocks.DECK_PLATING.defaultBlockState();
    private static final BlockState GLASS = ModBlocks.HABITAT_GLASS.defaultBlockState();
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();
    private static final BlockState BARS = Blocks.IRON_BARS.defaultBlockState();
    private static final BlockState CHAIN = Blocks.CHAIN.defaultBlockState();
    private static final BlockState LAMP = ModBlocks.WALL_LAMP.defaultBlockState();

    /** Mercury: a half-buried bunker under a field of scorched heliostat mirrors. */
    static void helios(B b) {
        BlockState rock = ModBlocks.MERCURY_ROCK.defaultBlockState();
        b.foundation(-4, -3, 4, 3, rock);
        b.room(-4, -2, -3, 4, 2, 3, HULL, AIR);
        b.fill(-4, 1, -3, 4, 2, 3, ModBlocks.MERCURY_REGOLITH.defaultBlockState());   // regolith banked over the roof
        b.fill(-3, 1, -2, 3, 1, 2, AIR);
        b.set(0, -1, -3, AIR);
        b.set(0, 0, -3, AIR);                                                             // the doorway
        b.fill(-1, 0, -4, 1, 0, -4, AIR);
        b.terminal(0, -1, 2, Direction.NORTH, SiteKind.HELIOS);
        b.set(-3, -1, 2, DEBRIS);
        b.set(3, -1, -2, ModBlocks.BATTERY.defaultBlockState());
        // heliostats: mirror posts in rows, some toppled
        for (int i = 0; i < 6; i++) {
            int x = -9 + (i % 3) * 9, z = 6 + (i / 3) * 5;
            b.foundation(x, z, x, z, rock);
            b.set(x, 0, z, BARS);
            if (b.random.nextInt(3) > 0) b.set(x, 1, z, ModBlocks.SOLAR_PANEL.defaultBlockState());
            else b.set(x + 1, 0, z, DEBRIS);
        }
        b.scatter(10, 6, ModBlocks.IMPACT_GLASS.defaultBlockState());
    }

    /** Venus: a squat crashed lander with its landing ring, petals torn open and a scorched parachute. */
    static void venera(B b) {
        BlockState basalt = ModBlocks.VENUS_BASALT.defaultBlockState();
        b.foundation(-3, -3, 3, 3, basalt);
        b.fill(-3, 0, -3, 3, 0, 3, DECK);                  // landing ring
        b.fill(-2, 1, -2, 2, 4, 2, HULL);                  // pressure sphere body
        b.fill(-1, 1, -1, 1, 3, 1, AIR);
        b.set(0, 5, 0, BARS);
        b.set(0, 6, 0, BARS);
        b.set(0, 1, -2, AIR);
        b.set(0, 2, -2, AIR);
        b.terminal(0, 1, 1, Direction.NORTH, SiteKind.VENERA);
        // petals bent outward on the ground
        b.fill(-6, 0, -1, -4, 0, 1, DEBRIS);
        b.fill(4, 0, -1, 6, 0, 1, DEBRIS);
        b.fill(-1, 0, 4, 1, 0, 6, DEBRIS);
        // the parachute, scorched orange cloth draped downwind
        b.fill(-2, 0, -9, 2, 0, -6, Blocks.ORANGE_CARPET.defaultBlockState());
        b.scatter(9, 8, ModBlocks.SULFUR_CRUST.defaultBlockState());
    }

    /** Asteroid belt: a prospector's platform clamped to the rock, a drill derrick, a hab box with a terminal. */
    static void prospector(B b) {
        BlockState rock = ModBlocks.ASTEROID_ROCK.defaultBlockState();
        b.foundation(-5, -4, 5, 4, rock);
        b.fill(-5, 0, -4, 5, 0, 4, DECK);
        b.room(-5, 1, -4, 0, 4, 0, HULL, AIR);
        b.fill(-4, 2, -4, -1, 3, -4, GLASS);
        b.set(-2, 1, 0, AIR);
        b.set(-2, 2, 0, AIR);
        b.terminal(-4, 1, -2, Direction.EAST, SiteKind.PROSPECTOR);
        b.set(-1, 1, -3, LAMP);
        // derrick
        for (int y = 1; y <= 7; y++) {
            b.set(2, y, 2, BARS);
            b.set(4, y, 2, BARS);
        }
        b.fill(2, 8, 2, 4, 8, 2, DECK);
        b.set(3, 7, 2, CHAIN);
        b.set(3, 6, 2, CHAIN);
        b.set(3, 1, 2, ModBlocks.METALLIC_ASTEROID.defaultBlockState());
        b.set(4, 1, -2, Blocks.BARREL.defaultBlockState());
        b.set(4, 1, -3, DEBRIS);
    }

    /** Jupiter orbit: a derelict magnetosphere station adrift — a hull cylinder, solar wings, a long boom. */
    static void magnetosphere(B b) {
        b.room(-3, -2, -6, 3, 2, 6, HULL, AIR);
        b.fill(-2, -1, -6, 2, 1, -6, GLASS);
        b.fill(-1, -1, 6, 1, 1, 6, AIR);                   // the open hatch
        b.fill(-2, -2, -5, 2, -2, 5, DECK);
        b.terminal(0, -1, -4, Direction.SOUTH, SiteKind.MAGNETOSPHERE);
        b.set(2, -1, 0, LAMP);
        for (int x = 4; x <= 11; x++) {
            b.fill(x, 0, -2, x, 0, 2, ModBlocks.SOLAR_PANEL.defaultBlockState());
            if (x < 9 || b.random.nextBoolean()) b.fill(-x, 0, -2, -x, 0, 2, ModBlocks.SOLAR_PANEL.defaultBlockState());
        }
        for (int y = 3; y <= 14; y++) b.set(0, y, 0, BARS);     // magnetometer boom
        b.set(0, 15, 0, ModBlocks.WALL_LAMP.defaultBlockState());
        b.set(5, -3, 3, DEBRIS);
        b.set(-6, 2, -4, DEBRIS);
    }

    /** Europa: a flooded abyssal lab on the sea floor, its glass dome cracked, beside a vent field. */
    static void abyssal(B b) {
        BlockState silt = ModBlocks.EUROPA_SILT.defaultBlockState();
        BlockState water = Blocks.WATER.defaultBlockState();
        b.foundation(-5, -5, 5, 5, silt);
        b.fill(-5, 0, -5, 5, 0, 5, DECK);
        b.fill(-5, 1, -5, 5, 2, 5, HULL);
        b.fill(-4, 1, -4, 4, 2, 4, water);
        b.fill(-4, 3, -4, 4, 4, 4, GLASS);
        b.fill(-3, 3, -3, 3, 4, 3, water);
        b.fill(-3, 5, -3, 3, 5, 3, GLASS);
        b.set(1, 5, 2, water);                              // the crack that flooded it
        b.set(0, 1, -5, water);
        b.set(0, 2, -5, water);
        b.terminal(0, 1, 3, Direction.NORTH, SiteKind.ABYSSAL);
        b.set(-3, 1, -3, LAMP);
        b.set(3, 1, 3, DEBRIS);
        // the vent field it was built to study
        for (int i = 0; i < 4; i++) {
            int x = 8 + b.random.nextInt(5), z = -4 + i * 3;
            b.foundation(x, z, x, z, ModBlocks.VENT_ROCK.defaultBlockState());
            b.set(x, 0, z, ModBlocks.VENT_ROCK.defaultBlockState());
            b.set(x, 1, z, ModBlocks.HYDROTHERMAL_VENT.defaultBlockState());
        }
    }

    /** Saturn orbit: a ring survey buoy among floating ice. */
    static void ringBuoy(B b) {
        b.fill(-1, -1, -1, 1, 1, 1, HULL);
        b.set(0, 0, 0, AIR);
        b.terminal(0, 0, -1, Direction.NORTH, SiteKind.RING_BUOY);
        b.set(0, 0, -2, DECK);
        for (int y = 2; y <= 6; y++) b.set(0, y, 0, BARS);
        b.set(0, 7, 0, ModBlocks.WALL_LAMP.defaultBlockState());
        b.fill(2, 0, -1, 5, 0, 1, ModBlocks.SOLAR_PANEL.defaultBlockState());
        b.fill(-5, 0, -1, -2, 0, 1, ModBlocks.SOLAR_PANEL.defaultBlockState());
        BlockState ice = ModBlocks.RING_ICE.defaultBlockState();
        for (int i = 0; i < 14; i++) {
            int x = b.random.nextInt(25) - 12, y = b.random.nextInt(13) - 6, z = b.random.nextInt(25) - 12;
            if (Math.abs(x) < 6 && Math.abs(z) < 3 && Math.abs(y) < 3) continue;
            int s = b.random.nextInt(3);
            b.fill(x, y, z, x + s, y + (s > 0 ? 1 : 0), z + s, ice);
        }
    }

    /** Titan: a methane drilling rig on a lake shore — derrick, storage tank, a crew shack with the terminal. */
    static void methaneRig(B b) {
        BlockState ice = ModBlocks.TITAN_BEDROCK_ICE.defaultBlockState();
        b.foundation(-6, -4, 6, 4, ice);
        b.fill(-6, 0, -4, 6, 0, 4, DECK);
        b.room(-6, 1, -4, -2, 4, 0, HULL, AIR);
        b.set(-4, 1, 0, AIR);
        b.set(-4, 2, 0, AIR);
        b.fill(-5, 2, -4, -3, 3, -4, GLASS);
        b.terminal(-5, 1, -2, Direction.EAST, SiteKind.METHANE_RIG);
        b.set(-3, 1, -3, LAMP);
        for (int y = 1; y <= 9; y++) {
            b.set(2, y, 1, BARS);
            b.set(5, y, 1, BARS);
            b.set(2, y, 3, BARS);
            b.set(5, y, 3, BARS);
        }
        b.fill(2, 10, 1, 5, 10, 3, DECK);
        b.fill(3, 1, -3, 4, 3, -2, ModBlocks.FUEL_STORAGE_TANK.defaultBlockState());
        b.scatter(9, 5, ModBlocks.TITAN_PEBBLES.defaultBlockState());
    }

    /** Enceladus: a small plume observatory on the lip of a tiger stripe — a glass dome and a telescope. */
    static void plume(B b) {
        BlockState ice = ModBlocks.ENCELADUS_ICE.defaultBlockState();
        b.foundation(-4, -4, 4, 4, ice);
        b.fill(-4, 0, -4, 4, 0, 4, DECK);
        b.room(-4, 1, -4, 4, 4, 4, HULL, AIR);
        b.fill(-3, 4, -3, 3, 4, 3, GLASS);
        b.fill(-4, 2, -2, -4, 3, 2, GLASS);
        b.fill(4, 2, -2, 4, 3, 2, GLASS);
        b.set(0, 1, -4, AIR);
        b.set(0, 2, -4, AIR);
        b.set(0, 1, 0, ModBlocks.TELESCOPE.defaultBlockState());
        b.terminal(2, 1, 3, Direction.NORTH, SiteKind.PLUME);
        b.set(-3, 1, 3, LAMP);
        b.set(-2, 1, -3, DEBRIS);
        // a geyser vent just outside the door: the plume they came to watch
        b.foundation(0, -8, 0, -8, ModBlocks.TIGER_STRIPE_ICE.defaultBlockState());
        b.set(0, -1, -8, ModBlocks.TIGER_STRIPE_ICE.defaultBlockState());
        b.set(0, 0, -8, ModBlocks.GEYSER_VENT.defaultBlockState());
    }
}
