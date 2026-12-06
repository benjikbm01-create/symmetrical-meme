package com.starhaven.geology;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.starhaven.deepspace.DeepSpaceBlocks;
import com.starhaven.space.SpaceData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Stage 7C: a small derelict satellite drifting in a staging orbit — a few blocks of hull, a broken solar wing, a dim
 * beacon light and one barrel of salvage (a loot table per orbit). Rare (about one per 48 chunks), never within reach of
 * the station slots, at station height ± 50 so a spacewalker can reach it. Stage 7K: once sighted it is a destination
 * in that orbit (ship.Derelicts: a short timed hop parks the ship beside it). Orbits stay ore-free: this is salvage, not
 * a vein. Only in newly generated chunks.
 */
public final class OrbitalWreck extends Feature<OrbitalWreck.Config> {

    public record Config(ResourceKey<LootTable> lootTable, BlockState accent) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceKey.codec(Registries.LOOT_TABLE).fieldOf("loot_table").forGetter(Config::lootTable),
            BlockState.CODEC.fieldOf("accent").forGetter(Config::accent)
        ).apply(i, Config::new));
    }

    /** Stations sit at x = slot × spacing, z = 0: no wreck within this many blocks of that line of slots. */
    static final int CLEAR = 96;

    public static final OrbitalWreck FEATURE = new OrbitalWreck();

    private OrbitalWreck() {
        super(Config.CODEC);
    }

    /** Whether a wreck may lie at this column (away from every station slot). */
    public static boolean clearOfStations(int x, int z) {
        int dx = Math.floorMod(x, SpaceData.STATION_SPACING);
        dx = Math.min(dx, SpaceData.STATION_SPACING - dx);
        return Math.abs(z) > CLEAR || dx > CLEAR;
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        long t0 = System.nanoTime();
        boolean ok = body(ctx);
        GeologyStats.record(ctx.config(), ctx.origin(), System.nanoTime() - t0, ok);
        return ok;
    }

    private boolean body(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        Config c = ctx.config();
        int x0 = (ctx.origin().getX() & ~15) + 8, z0 = (ctx.origin().getZ() & ~15) + 8;
        if (!clearOfStations(x0, z0)) return false;
        BlockPos o = new BlockPos(x0, SpaceData.STATION_Y - 50 + r.nextInt(101), z0);
        Direction axis = r.nextBoolean() ? Direction.EAST : Direction.SOUTH;
        Direction side = axis.getClockWise();
        BlockState hull = DeepSpaceBlocks.DERELICT_HULL.defaultBlockState();
        BlockState wing = DeepSpaceBlocks.RUSTED_GRATING.defaultBlockState();
        // the bus: a 3×3×3 box, one face blown open, the barrel inside
        for (int a = -1; a <= 1; a++)
            for (int y = -1; y <= 1; y++)
                for (int b = -1; b <= 1; b++) {
                    BlockPos p = o.relative(axis, a).relative(side, b).above(y);
                    boolean edge = Math.abs(a) + Math.abs(y) + Math.abs(b) >= 2;
                    boolean open = b == 1 && Math.abs(a) <= 0 && y <= 0;   // the blown hatch
                    if (a == 0 && y == 0 && b == 0) continue;
                    if (open) continue;
                    level.setBlock(p, edge ? c.accent() : hull, 2);
                }
        Direction hatch = side;
        level.setBlock(o, Blocks.BARREL.defaultBlockState().setValue(net.minecraft.world.level.block.BarrelBlock.FACING, hatch), 2);
        if (level.getBlockEntity(o) instanceof RandomizableContainerBlockEntity be) be.setLootTable(c.lootTable(), r.nextLong());
        // a dim beacon on top, a dead console at the back
        level.setBlock(o.above(2), DeepSpaceBlocks.EMERGENCY_LIGHT.defaultBlockState(), 2);
        BlockState console = DeepSpaceBlocks.DEAD_CONSOLE.defaultBlockState();
        if (console.hasProperty(HorizontalDirectionalBlock.FACING)) console = console.setValue(HorizontalDirectionalBlock.FACING, hatch);
        level.setBlock(o.relative(side, -2), console, 2);
        // solar wings along the axis: one whole, one snapped short and bent down
        int whole = 3 + r.nextInt(3), snapped = 1 + r.nextInt(2);
        for (int k = 2; k < 2 + whole; k++)
            for (int w = 0; w <= 1; w++) level.setBlock(o.relative(axis, k).above(w), wing, 2);
        for (int k = 2; k < 2 + snapped; k++) {
            level.setBlock(o.relative(axis, -k).below(k - 2), wing, 2);
            level.setBlock(o.relative(axis, -k).below(k - 1), wing, 2);
        }
        // a little drifting debris nearby
        for (int i = 0; i < 2 + r.nextInt(3); i++) {
            BlockPos p = o.offset(r.nextInt(11) - 5, r.nextInt(7) - 3, r.nextInt(11) - 5);
            if (level.isEmptyBlock(p)) level.setBlock(p, r.nextBoolean() ? c.accent() : wing, 2);
        }
        return true;
    }
}
