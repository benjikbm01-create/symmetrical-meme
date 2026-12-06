package com.starhaven.ancient;

import com.starhaven.Starhaven;
import com.starhaven.ancient.block.CofferBlock;
import com.starhaven.ancient.block.DecorBlocks;
import com.starhaven.ancient.block.GuardianCoreBlock;
import com.starhaven.ancient.block.MechanismBlock;
import com.starhaven.ancient.block.PuzzleBlocks;
import com.starhaven.ancient.block.ReliquaryBlock;
import com.starhaven.ancient.block.TrapBlocks;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.WaterloggedTransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * Stage 7E blocks (ids are a contract: docs/STAGE7_EXPLORATION.md). The ancient building set is ordinary building
 * material once mined (every piece drops itself or what it is made of); the mechanisms of the ruins (seals, dials,
 * sockets, sequence tiles, the puzzle mechanism, guardian cores, reliquaries, vents, crumbling tiles) exist only in
 * ruins and have no item.
 */
public final class AncientBlocks {

    private static BlockBehaviour.Properties stone() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE).instrument(NoteBlockInstrument.BASEDRUM)
            .requiresCorrectToolForDrops().strength(3.0f, 9.0f).sound(SoundType.DEEPSLATE_BRICKS);
    }

    private static BlockBehaviour.Properties alloy() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).requiresCorrectToolForDrops().strength(5.0f, 12.0f)
            .sound(SoundType.COPPER);
    }

    // ------------------------------------------------------------------ the ancient building set (with items)
    public static final Block ANCIENT_STONE = reg("ancient_stone", new Block(stone()));
    public static final Block ANCIENT_BRICKS = reg("ancient_bricks", new Block(stone()));
    public static final Block CRACKED_ANCIENT_BRICKS = reg("cracked_ancient_bricks", new Block(stone().strength(2.0f, 6.0f)));
    public static final Block ANCIENT_TILES = reg("ancient_tiles", new Block(stone()));
    public static final Block ANCIENT_GLYPH_STONE = reg("ancient_glyph_stone", new DecorBlocks.GlyphStone(stone()));
    public static final Block ANCIENT_PILLAR = reg("ancient_pillar", new RotatedPillarBlock(stone()));
    public static final Block ANCIENT_BRICK_STAIRS = reg("ancient_brick_stairs", new StairBlock(ANCIENT_BRICKS.defaultBlockState(), stone()));
    public static final Block ANCIENT_BRICK_SLAB = reg("ancient_brick_slab", new SlabBlock(stone()));
    public static final Block ANCIENT_BRICK_WALL = reg("ancient_brick_wall", new WallBlock(stone().forceSolidOn()));
    public static final Block ANCIENT_STONE_STAIRS = reg("ancient_stone_stairs", new StairBlock(ANCIENT_STONE.defaultBlockState(), stone()));
    public static final Block ANCIENT_STONE_SLAB = reg("ancient_stone_slab", new SlabBlock(stone()));
    public static final Block ANCIENT_ALLOY_BLOCK = reg("ancient_alloy_block", new Block(alloy()));
    public static final Block ANCIENT_ALLOY_GRATE = reg("ancient_alloy_grate", new WaterloggedTransparentBlock(alloy().noOcclusion()
        .isValidSpawn((s, l, p, t) -> false).isRedstoneConductor((s, l, p) -> false).isSuffocating((s, l, p) -> false)
        .isViewBlocking((s, l, p) -> false)));
    public static final Block ANCIENT_LAMP = reg("ancient_lamp", new DecorBlocks.Lamp(stone().lightLevel(s -> s.getValue(DecorBlocks.Lamp.LIT) ? 13 : 0)));
    public static final Block ANCIENT_CONDUIT = reg("ancient_conduit", new DecorBlocks.Conduit(stone().lightLevel(s -> s.getValue(DecorBlocks.Conduit.POWERED) ? 6 : 0)));
    public static final Block ANCIENT_MARKER = reg("ancient_marker", new DecorBlocks.Marker(stone()));
    public static final Block ANCIENT_COFFER = reg("ancient_coffer", new CofferBlock(stone().strength(2.5f, 9.0f)));

    // ------------------------------------------------------------------ the mechanisms of the ruins (no items)
    public static final Block ANCIENT_SEAL = reg("ancient_seal", new PuzzleBlocks.Seal(BlockBehaviour.Properties.of()
        .mapColor(MapColor.COLOR_CYAN).strength(-1.0f, 3600000.0f).noLootTable().sound(SoundType.DEEPSLATE_BRICKS)
        .lightLevel(s -> 4).pushReaction(PushReaction.BLOCK).isValidSpawn((s, l, p, t) -> false)));
    public static final Block GLYPH_DIAL = reg("glyph_dial", new PuzzleBlocks.Dial(alloy().pushReaction(PushReaction.BLOCK)
        .lightLevel(s -> 3)));
    public static final Block POWER_SOCKET = reg("power_socket", new PuzzleBlocks.Socket(alloy().pushReaction(PushReaction.BLOCK)
        .lightLevel(s -> s.getValue(PuzzleBlocks.Socket.CHARGED) ? 10 : 1)));
    public static final Block SEQUENCE_TILE = reg("sequence_tile", new PuzzleBlocks.Tile(stone().pushReaction(PushReaction.BLOCK)
        .lightLevel(s -> s.getValue(PuzzleBlocks.Tile.LIT) ? 11 : 2)));
    public static final Block ANCIENT_MECHANISM = reg("ancient_mechanism", new MechanismBlock(alloy().strength(5.0f, 1200.0f)
        .pushReaction(PushReaction.BLOCK).lightLevel(s -> s.getValue(MechanismBlock.SOLVED) ? 12 : 3)));
    public static final Block GUARDIAN_CORE = reg("guardian_core", new GuardianCoreBlock(alloy().strength(5.0f, 1200.0f)
        .pushReaction(PushReaction.BLOCK).lightLevel(s -> 4 + 4 * s.getValue(GuardianCoreBlock.STATE))));
    public static final Block ANCIENT_RELIQUARY = reg("ancient_reliquary", new ReliquaryBlock(alloy().strength(5.0f, 1200.0f)
        .pushReaction(PushReaction.BLOCK).lightLevel(s -> s.getValue(ReliquaryBlock.OPEN) ? 10 : 2)));
    public static final Block VENT_TRAP = reg("vent_trap", new TrapBlocks.Vent(stone().pushReaction(PushReaction.BLOCK)
        .lightLevel(s -> s.getValue(TrapBlocks.Vent.PHASE) == 2 ? 9 : 0)));
    public static final Block CRUMBLING_TILES = reg("crumbling_tiles", new TrapBlocks.Crumbling(stone().strength(1.0f, 3.0f)
        .noLootTable().pushReaction(PushReaction.BLOCK).dynamicShape().noOcclusion()));

    private AncientBlocks() {}

    static void init() {}

    private static Block reg(String name, Block b) {
        return Registry.register(BuiltInRegistries.BLOCK, Starhaven.id(name), b);
    }
}
