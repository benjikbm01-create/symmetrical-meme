package com.starboundfrontier.registry;

import com.starboundfrontier.StarboundFrontier;
import com.starboundfrontier.block.FuelDepotBlock;
import com.starboundfrontier.block.ShipyardConsoleBlock;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public final class SBBlocks {

    public static final Block FUEL_DEPOT = register("fuel_depot", new FuelDepotBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.COLOR_ORANGE).strength(5.0f, 6.0f).sound(SoundType.NETHERITE_BLOCK)
        .requiresCorrectToolForDrops().noOcclusion().pushReaction(PushReaction.BLOCK)));

    public static final Block SHIPYARD_CONSOLE = register("shipyard_console", new ShipyardConsoleBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.METAL).strength(5.0f, 6.0f).sound(SoundType.NETHERITE_BLOCK)
        .requiresCorrectToolForDrops().noOcclusion().lightLevel(s -> 6).pushReaction(PushReaction.BLOCK)));

    public static final Block DOCKING_CLAMP = register("docking_clamp", new com.starboundfrontier.dock.DockingClampBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.COLOR_YELLOW).strength(5.0f, 6.0f).sound(SoundType.NETHERITE_BLOCK).requiresCorrectToolForDrops()
        .noOcclusion().lightLevel(s -> 4).pushReaction(PushReaction.BLOCK)));

    // Spacecraft interior fixtures: generated aboard ships, unbreakable, not craftable.
    public static final Block HULL_PLATING = register("hull_plating", new Block(hull()));
    public static final Block DECK_PLATING = register("deck_plating", new Block(hull()));
    public static final Block HULL_WINDOW = register("hull_window", new net.minecraft.world.level.block.TransparentBlock(hull().noOcclusion()
        .isViewBlocking((st, l, p) -> false).isSuffocating((st, l, p) -> false).isRedstoneConductor((st, l, p) -> false).sound(SoundType.GLASS)));
    public static final Block HULL_LIGHT = register("hull_light", new Block(hull().lightLevel(s -> 15)));
    public static final Block NAVIGATION_CONSOLE = register("navigation_console", new com.starboundfrontier.interior.ShipFixtureBlock(
        com.starboundfrontier.interior.ShipFixtureBlock.Kind.NAVIGATION, hull().noOcclusion().lightLevel(s -> 7)));
    public static final Block SHIP_TERMINAL = register("ship_terminal", new com.starboundfrontier.interior.ShipFixtureBlock(
        com.starboundfrontier.interior.ShipFixtureBlock.Kind.TERMINAL, hull().lightLevel(s -> 5)));
    public static final Block LIFE_SUPPORT_UNIT = register("life_support_unit", new com.starboundfrontier.interior.ShipFixtureBlock(
        com.starboundfrontier.interior.ShipFixtureBlock.Kind.LIFE_SUPPORT, hull().lightLevel(s -> 4)));
    public static final Block AIRLOCK_HATCH = register("airlock_hatch", new com.starboundfrontier.interior.ShipFixtureBlock(
        com.starboundfrontier.interior.ShipFixtureBlock.Kind.AIRLOCK, hull()));

    private static BlockBehaviour.Properties hull() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(-1.0f, 3_600_000f).sound(SoundType.NETHERITE_BLOCK)
            .noLootTable().pushReaction(PushReaction.BLOCK).isValidSpawn((st, l, p, e) -> false);
    }

    private static Block register(String name, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK, StarboundFrontier.id(name), block);
    }

    private SBBlocks() {}

    public static void init() {}
}
