package com.starhaven.planetary;

import com.starhaven.Starhaven;
import com.starhaven.block.MachineBlock;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * Stage 7C blocks (ids are a contract, docs/STAGE7_MATERIALS.md):
 * <ul>
 *   <li>{@code orbital_collector} — the orbit's own catch ({@link OrbitalCollector});</li>
 *   <li>{@code plume_crystal_cluster} — frozen-out plume spray on Enceladus (round geyser vents and in the sea pockets
 *       under the ice): breaks into a Plume Crystal (silk touch keeps the cluster);</li>
 *   <li>{@code sulfur_concrete} — a building block cast from sulfur and any world's regolith: no water, no kiln, and
 *       tougher than stone (blast resistance 9) — what a permanent base on an airless world is built from.</li>
 * </ul>
 */
public final class PlanetaryBlocks {

    public static final Block ORBITAL_COLLECTOR = register("orbital_collector", new MachineBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.SNOW).strength(2.5f, 6f).requiresCorrectToolForDrops().sound(SoundType.METAL)
        .lightLevel(s -> s.getValue(MachineBlock.LIT) ? 8 : 0), OrbitalCollector::new, () -> PlanetaryContent.ORBITAL_COLLECTOR_BE));

    public static final Block PLUME_CRYSTAL_CLUSTER = register("plume_crystal_cluster", new AmethystClusterBlock(7.0f, 3.0f,
        BlockBehaviour.Properties.of().mapColor(MapColor.ICE).forceSolidOn().noOcclusion().strength(0.8f)
            .sound(SoundType.AMETHYST_CLUSTER).lightLevel(s -> 6).pushReaction(PushReaction.DESTROY)));

    public static final Block SULFUR_CONCRETE = register("sulfur_concrete", new Block(BlockBehaviour.Properties.of()
        .mapColor(MapColor.TERRACOTTA_YELLOW).strength(2.0f, 9f).requiresCorrectToolForDrops().sound(SoundType.STONE)));

    private PlanetaryBlocks() {}

    static void init() {}

    private static Block register(String name, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK, Starhaven.id(name), block);
    }
}
