package com.starboundfrontier.registry;

import com.starboundfrontier.StarboundFrontier;
import com.starboundfrontier.block.FuelDepotBlockEntity;
import com.starboundfrontier.block.ShipyardConsoleBlockEntity;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class SBBlockEntities {

    public static final BlockEntityType<FuelDepotBlockEntity> FUEL_DEPOT = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE, StarboundFrontier.id("fuel_depot"),
        BlockEntityType.Builder.of(FuelDepotBlockEntity::new, SBBlocks.FUEL_DEPOT).build(null));

    public static final BlockEntityType<ShipyardConsoleBlockEntity> SHIPYARD_CONSOLE = Registry.register(
        BuiltInRegistries.BLOCK_ENTITY_TYPE, StarboundFrontier.id("shipyard_console"),
        BlockEntityType.Builder.of(ShipyardConsoleBlockEntity::new, SBBlocks.SHIPYARD_CONSOLE).build(null));

    private SBBlockEntities() {}

    public static void init() {}
}
