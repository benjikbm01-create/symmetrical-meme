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

    private static Block register(String name, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK, StarboundFrontier.id(name), block);
    }

    private SBBlocks() {}

    public static void init() {}
}
