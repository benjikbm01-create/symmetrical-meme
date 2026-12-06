package com.starhaven.ancient.ruin;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.starhaven.Starhaven;
import com.starhaven.ancient.AncientContent;
import com.starhaven.space.SpaceData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

import java.util.List;
import java.util.Optional;

/**
 * Stage 7E: an ancient ruin ({@code starhaven:ancient_ruin}): one design ({@link RuinDesigns}) in one world's palette
 * ({@link Palette}). Where it stands is decided by the design's mode — on firm dry ground (a surface ruin or the entrance
 * of a buried complex), on the sea floor, or adrift in an orbit away from the station slots — and the ruin keeps clear of
 * the larger ruins of its world ({@code avoid}: their structure sets, checked by placement arithmetic only). Like every
 * vanilla structure it is only ever started in a newly generated chunk and only placed into chunks that are still being
 * generated, so it never touches land a player has already seen.
 */
public final class RuinStructure extends Structure {

    public static final MapCodec<RuinStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        settingsCodec(i),
        Codec.STRING.listOf().fieldOf("designs").forGetter(s -> s.designs),
        Codec.STRING.fieldOf("palette").forGetter(s -> s.palette),
        ResourceLocation.CODEC.listOf().optionalFieldOf("avoid", List.of()).forGetter(s -> s.avoid),
        Codec.INT.optionalFieldOf("avoid_chunks", 4).forGetter(s -> s.avoidChunks)
    ).apply(i, RuinStructure::new));

    public static final StructureType<RuinStructure> TYPE = () -> CODEC;

    /** World checks only: counts of candidates rejected, by reason ({@code -Dstarhaven.ruinstats=true}). */
    public static final boolean STATS = Boolean.getBoolean("starhaven.ruinstats");
    public static final java.util.concurrent.ConcurrentHashMap<String, java.util.concurrent.atomic.AtomicInteger> REJECTED =
        new java.util.concurrent.ConcurrentHashMap<>();

    final List<String> designs;
    final String palette;
    final List<ResourceLocation> avoid;
    final int avoidChunks;

    public RuinStructure(StructureSettings settings, List<String> designs, String palette, List<ResourceLocation> avoid, int avoidChunks) {
        super(settings);
        this.designs = designs;
        this.palette = palette;
        this.avoid = avoid;
        this.avoidChunks = avoidChunks;
    }

    public List<String> designs() {
        return designs;
    }

    public String palette() {
        return palette;
    }

    @Override
    public StructureType<?> type() {
        return AncientContent.RUIN_STRUCTURE;
    }

    private static Optional<GenerationStub> reject(String why) {
        if (STATS) REJECTED.computeIfAbsent(why, k -> new java.util.concurrent.atomic.AtomicInteger()).incrementAndGet();
        return Optional.empty();
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        if ("off".equals(System.getProperty("starhaven.ruins"))) return Optional.empty();
        ChunkPos cp = ctx.chunkPos();
        WorldgenRandom r = ctx.random();
        String design = designs.get(r.nextInt(designs.size()));
        RuinDesigns.Design d = RuinDesigns.get(design);
        if (nearLarger(ctx, cp)) return reject(design + ": near a larger ruin");
        int x = cp.getMiddleBlockX() + r.nextInt(5) - 2, z = cp.getMiddleBlockZ() + r.nextInt(5) - 2;
        Rotation rot = Rotation.getRandom(r);
        int y;
        switch (d.mode()) {
            case ORBITAL -> {
                int clear = 96 + d.radius();
                int dx = Math.floorMod(x, SpaceData.STATION_SPACING);
                dx = Math.min(dx, SpaceData.STATION_SPACING - dx);
                if (Math.abs(z) <= clear && dx <= clear) return reject(design + ": station slots");
                y = SpaceData.STATION_Y - 30 + r.nextInt(61);
            }
            case UNDERWATER -> {
                int[] floor = sample(ctx, x, z, d.radius(), Heightmap.Types.OCEAN_FLOOR_WG);
                int[] surf = sample(ctx, x, z, d.radius(), Heightmap.Types.WORLD_SURFACE_WG);
                int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
                for (int i = 0; i < floor.length; i++) {
                    if (surf[i] - floor[i] < d.minDepth()) return reject(design + ": water too shallow");
                    min = Math.min(min, floor[i]);
                    max = Math.max(max, floor[i]);
                }
                if (max - min > d.maxSlope()) return reject(design + ": sea floor too steep");
                y = min + d.yOffset();
            }
            default -> {
                int[] floor = sample(ctx, x, z, d.radius(), Heightmap.Types.OCEAN_FLOOR_WG);
                int[] surf = sample(ctx, x, z, d.radius(), Heightmap.Types.WORLD_SURFACE_WG);
                int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
                int bottom = ctx.heightAccessor().getMinBuildHeight() + 12;
                for (int i = 0; i < floor.length; i++) {
                    if (surf[i] != floor[i]) return reject(design + ": liquid on the site");
                    if (floor[i] <= bottom) return reject(design + ": no ground (void)");
                    min = Math.min(min, floor[i]);
                    max = Math.max(max, floor[i]);
                }
                if (max - min > d.maxSlope()) return reject(design + ": ground too steep");
                // the ground the ruin sinks into: a little under the lowest corner, the middle at most this much higher
                y = min + d.yOffset();
                if (d.mode() == RuinDesigns.Mode.BURIED && y - d.depth() <= bottom) return reject(design + ": bedrock too close");
            }
        }
        BlockPos origin = new BlockPos(x, y, z);
        long seed = ctx.seed() ^ cp.toLong() * 0x9E3779B97F4A7C15L ^ design.hashCode() * 0x2545F4914F6CDD1DL;
        RuinPlan plan = RuinPlans.plan(design, palette, origin, rot, seed);
        return Optional.of(new GenerationStub(origin, builder -> builder.addPiece(new RuinPiece(design, palette, origin, rot, seed, plan))));
    }

    /** The ground height at the centre, the four corners and the four edge middles of the footprint. */
    private static int[] sample(GenerationContext ctx, int x, int z, int r, Heightmap.Types type) {
        int[][] at = {{0, 0}, {-r, -r}, {r, -r}, {-r, r}, {r, r}, {0, -r}, {0, r}, {-r, 0}, {r, 0}};
        int[] out = new int[at.length];
        for (int i = 0; i < at.length; i++) {
            out[i] = ctx.chunkGenerator().getBaseHeight(x + at[i][0], z + at[i][1], type, ctx.heightAccessor(), ctx.randomState());
        }
        return out;
    }

    /**
     * Whether a larger ruin of this world could start within {@code avoidChunks} of this chunk: the potential chunk of
     * every region of each avoided set around here (the same arithmetic the game uses for its exclusion zones).
     */
    private boolean nearLarger(GenerationContext ctx, ChunkPos cp) {
        if (avoid.isEmpty()) return false;
        var sets = ctx.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
        for (ResourceLocation id : avoid) {
            StructureSet set = sets.get(ResourceKey.create(Registries.STRUCTURE_SET, id));
            if (set == null || !(set.placement() instanceof RandomSpreadStructurePlacement spread)) {
                if (set == null) Starhaven.LOG.warn("[ruins] {} avoids unknown structure set {}", designs, id);
                continue;
            }
            int spacing = spread.spacing();
            int rx0 = Math.floorDiv(cp.x - avoidChunks, spacing), rx1 = Math.floorDiv(cp.x + avoidChunks, spacing);
            int rz0 = Math.floorDiv(cp.z - avoidChunks, spacing), rz1 = Math.floorDiv(cp.z + avoidChunks, spacing);
            for (int rx = rx0; rx <= rx1; rx++)
                for (int rz = rz0; rz <= rz1; rz++) {
                    ChunkPos p = spread.getPotentialStructureChunk(ctx.seed(), rx * spacing, rz * spacing);
                    if (Math.abs(p.x - cp.x) <= avoidChunks && Math.abs(p.z - cp.z) <= avoidChunks) return true;
                }
        }
        return false;
    }
}
