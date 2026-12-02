package com.starhaven.deepspace;

import com.starhaven.Starhaven;
import com.starhaven.deepspace.DeepSpacePlaces.Place;
import com.starhaven.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Where the sites of each deep-space place stand, and the feature that builds them ({@code starhaven:deep_space_site},
 * listed by every deep-space biome). Each place has its sites at fixed positions around the spot where the first
 * outpost station is founded (0, 100, 0) and where an Odyssey parks ({@link #ARRIVAL}), all within reach of a spacewalk
 * (the sites count as tether anchors: {@link DeepSpaceContent#anchored}). Plans are built once per world and placed
 * chunk by chunk; between the sites drifts the place's scenery (rubble, ice, ember rock, the tidal buoys).
 */
public final class DeepSpaceSites {

    /** One site: a design at an origin, turned by a rotation (local north is the bow). */
    public record Site(String id, Place place, BlockPos origin, Rotation rotation, Consumer<SitePlan> design) {}

    /** Where an Odyssey parks at every deep-space place (well above the sites, inside the spacewalk band). */
    public static final BlockPos ARRIVAL = new BlockPos(0, 140, 60);

    public static final List<Site> ALL = List.of(
        // the Outer Belt Graveyard: two wrecks the eddy gathered, the eddy between them
        new Site("brightwater", Place.DERELICT_FIELD, new BlockPos(-24, 94, -120), Rotation.CLOCKWISE_90, Designs::brightwater),
        new Site("lantern", Place.DERELICT_FIELD, new BlockPos(86, 104, 20), Rotation.COUNTERCLOCKWISE_90, Designs::lantern),
        new Site("gravity_eddy", Place.DERELICT_FIELD, new BlockPos(36, 112, -56), Rotation.NONE, Designs::eddy),
        // Threshold Station
        new Site("threshold", Place.ABANDONED_STATION, new BlockPos(0, 96, -96), Rotation.NONE, Designs::threshold),
        // the seed ark Amaranth and the strange object near it
        new Site("amaranth", Place.ELYSIAN_DERELICT, new BlockPos(-48, 98, -70), Rotation.NONE, Designs::amaranth),
        new Site("strange_object", Place.ELYSIAN_DERELICT, new BlockPos(30, 112, -64), Rotation.NONE, Designs::strangeObject),
        // the Ember Nebula: the Cinder Rig and the plasma lattice
        new Site("cinder_rig", Place.EMBER_NEBULA, new BlockPos(56, 98, -72), Rotation.NONE, Designs::cinderRig),
        new Site("plasma_lattice", Place.EMBER_NEBULA, new BlockPos(-54, 110, -60), Rotation.NONE, Designs::lattice),
        // Erebus Watch, its dome and platform facing the hole (+X)
        new Site("erebus_watch", Place.EREBUS, new BlockPos(120, 100, 0), Rotation.CLOCKWISE_90, Designs::erebusWatch));

    private DeepSpaceSites() {}

    public static List<Site> of(Place place) {
        return ALL.stream().filter(s -> s.place() == place).toList();
    }

    public static Site byId(String id) {
        return ALL.stream().filter(s -> s.id().equals(id)).findFirst().orElseThrow();
    }

    /** {@code starhaven:chests/deep_space/<name>}. */
    public static ResourceKey<LootTable> loot(String name) {
        return ResourceKey.create(Registries.LOOT_TABLE, Starhaven.id("chests/deep_space/" + name));
    }

    /** Every loot table the sites use (tests check they exist and roll). */
    public static final List<String> LOOT = List.of("derelict_bridge", "derelict_crew", "derelict_cargo", "derelict_engineering",
        "derelict_science", "ark_seed_vault", "ark_stores", "station_archive", "station_reactor", "station_engineering",
        "station_stores", "erebus_watch", "nebula_rig");

    // ------------------------------------------------------------------ plans (cached per world seed)

    private static final Map<String, SitePlan> CACHE = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, SitePlan> e) {
            return size() > 12;
        }
    };

    /** The plan of a site in a world with this seed (built on first use; the same everywhere for the same seed). */
    public static SitePlan plan(Site site, long seed) {
        String key = site.id() + "@" + seed;
        synchronized (CACHE) {
            SitePlan p = CACHE.get(key);
            if (p != null) return p;
        }
        SitePlan p = new SitePlan(site.origin(), site.rotation(), seed ^ site.id().hashCode() * 0x5DEECE66DL);
        site.design().accept(p);
        p.box();
        synchronized (CACHE) {
            CACHE.put(key, p);
        }
        return p;
    }

    /** Whether a position lies within (or within {@code margin} of) any site of this place. */
    public static boolean nearSite(Place place, long seed, BlockPos pos, int margin) {
        for (Site s : of(place)) {
            BoundingBox b = plan(s, seed).box();
            if (b.inflatedBy(margin).isInside(pos)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ world generation

    public static final class SiteFeature extends Feature<NoneFeatureConfiguration> {
        public SiteFeature() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
            WorldGenLevel level = context.level();
            Place place = Place.of(level.getLevel().dimension());
            if (place == null) return false;
            ChunkPos chunk = new ChunkPos(context.origin());
            long seed = level.getSeed();
            int placed = 0;
            for (Site s : of(place)) {
                SitePlan plan = plan(s, seed);
                BoundingBox b = plan.box();
                if (b.maxX() < chunk.getMinBlockX() || b.minX() > chunk.getMaxBlockX() || b.maxZ() < chunk.getMinBlockZ() || b.minZ() > chunk.getMaxBlockZ()) continue;
                int n = plan.placeIn(level, chunk, seed);
                if (n > 0 && chunk.equals(new ChunkPos(s.origin()))) Starhaven.LOG.info("[deepspace] site {} placed at {} ({} blocks in plan)", s.id(), s.origin(), plan.size());
                placed += n;
            }
            placed += scenery(level, place, chunk, seed);
            return placed > 0;
        }
    }

    private static long mix(long seed, int cx, int cz, long salt) {
        long h = seed ^ (cx * 0x9E3779B97F4A7C15L) ^ (cz * 0xC2B2AE3D27D4EB4FL) ^ salt;
        h ^= h >>> 33;
        h *= 0xFF51AFD7ED558CCDL;
        h ^= h >>> 33;
        return h;
    }

    /**
     * What drifts between the sites: a small body in some chunks within 512 blocks of the origin (none near the sites, the
     * outpost spot or the Odyssey's parking point), and at Erebus the line of tidal buoys at x = {@value TidalZone#ZONE_X}.
     * Each body stays inside its own chunk and the direct neighbours (the feature's region).
     */
    static int scenery(WorldGenLevel level, Place place, ChunkPos chunk, long seed) {
        int n = 0;
        if (place == Place.EREBUS) n += buoys(level, chunk);
        if (Math.abs(chunk.x) > 32 || Math.abs(chunk.z) > 32) return n;
        long h = mix(seed, chunk.x, chunk.z, place.ordinal() * 0x2545F4914F6CDD1DL);
        int every = switch (place) { case DERELICT_FIELD -> 5; case EMBER_NEBULA -> 4; case ELYSIAN_DERELICT -> 7; case ABANDONED_STATION -> 9; case EREBUS -> 12; };
        if (Math.floorMod(h, every) != 0) return n;
        int x = chunk.getMinBlockX() + 3 + (int) Math.floorMod(h >>> 8, 10), z = chunk.getMinBlockZ() + 3 + (int) Math.floorMod(h >>> 16, 10);
        int y = 70 + (int) Math.floorMod(h >>> 24, 70);
        BlockPos c = new BlockPos(x, y, z);
        if (Math.abs(x) < 40 && Math.abs(z) < 40 && Math.abs(y - 100) < 30) return n;          // the outpost spot
        if (c.distSqr(ARRIVAL) < 70 * 70) return n;                                            // the Odyssey's berth
        if (nearSite(place, seed, c, 14)) return n;
        if (place == Place.EREBUS && x > TidalZone.WARN_X - 20) return n;
        RandomSource r = RandomSource.create(h);
        double radius = switch (place) { case EMBER_NEBULA -> 2.5 + r.nextDouble() * 4.0; case DERELICT_FIELD -> 1.5 + r.nextDouble() * 3.0; default -> 1.2 + r.nextDouble() * 2.2; };
        int ri = (int) Math.ceil(radius);
        for (int dx = -ri; dx <= ri; dx++) for (int dy = -ri; dy <= ri; dy++) for (int dz = -ri; dz <= ri; dz++) {
            double d = Math.sqrt(dx * dx + dy * dy * 1.3 + dz * dz) + (r.nextDouble() - 0.5) * 0.9;
            if (d > radius) continue;
            BlockState s = body(place, r, d / radius);
            level.setBlock(c.offset(dx, dy, dz), s, Block.UPDATE_CLIENTS);
            n++;
        }
        return n;
    }

    private static BlockState body(Place place, RandomSource r, double depth) {
        return switch (place) {
            case EMBER_NEBULA -> (r.nextInt(5) == 0 ? ModBlocks.ASTEROID_ROCK : DeepSpaceBlocks.EMBER_ROCK).defaultBlockState();
            case DERELICT_FIELD -> (r.nextInt(3) == 0 ? ModBlocks.ASTEROID_ICE : r.nextInt(6) == 0 ? ModBlocks.SALVAGE_DEBRIS : ModBlocks.ASTEROID_ROCK).defaultBlockState();
            case ELYSIAN_DERELICT -> (r.nextInt(4) == 0 ? Blocks.PACKED_ICE : ModBlocks.ASTEROID_ICE).defaultBlockState();
            default -> (r.nextInt(2) == 0 ? ModBlocks.SALVAGE_DEBRIS : DeepSpaceBlocks.DERELICT_HULL).defaultBlockState();
        };
    }

    /** Erebus: a red buoy every 32 blocks along the zone line (z within ±512), at three heights. */
    private static int buoys(WorldGenLevel level, ChunkPos chunk) {
        int x = TidalZone.ZONE_X;
        if (x < chunk.getMinBlockX() || x > chunk.getMaxBlockX()) return 0;
        int n = 0;
        for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
            if (Math.floorMod(z, 32) != 0 || Math.abs(z) > 512) continue;
            for (int y : new int[]{64, 100, 136}) {
                level.setBlock(new BlockPos(x, y, z), DeepSpaceBlocks.TIDAL_BUOY.defaultBlockState(), Block.UPDATE_CLIENTS);
                level.setBlock(new BlockPos(x, y + 1, z), Blocks.LIGHTNING_ROD.defaultBlockState(), Block.UPDATE_CLIENTS);
                n += 2;
            }
        }
        return n;
    }

    /** The site of a place nearest a position, or null. */
    @Nullable
    public static Site nearest(Place place, BlockPos pos) {
        Site best = null;
        double bd = Double.MAX_VALUE;
        for (Site s : of(place)) {
            double d = s.origin().distSqr(pos);
            if (d < bd) {
                bd = d;
                best = s;
            }
        }
        return best;
    }
}
