package com.starhaven.automation;

import com.starhaven.Starhaven;
import com.starhaven.block.MachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;

/**
 * Stage 7G blocks (ids are a contract, docs/STAGE7_AUTOMATION.md): {@code crop_harvester}, {@code excavator},
 * {@code transfer_node}, {@code sorting_hub}, {@code storage_vault}, {@code induction_furnace}, {@code auto_fabricator}.
 */
public final class AutomationBlocks {

    private static BlockBehaviour.Properties machine() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(2.5f, 6f).requiresCorrectToolForDrops()
            .sound(SoundType.METAL).noOcclusion().lightLevel(s -> s.hasProperty(MachineBlock.LIT) && s.getValue(MachineBlock.LIT) ? 6 : 0);
    }

    public static final Block CROP_HARVESTER = register("crop_harvester",
        new MachineBlock(machine(), CropHarvesterBlockEntity::new, () -> AutomationContent.CROP_HARVESTER_BE));

    public static final Block EXCAVATOR = register("excavator",
        new MachineBlock(machine(), ExcavatorBlockEntity::new, () -> AutomationContent.EXCAVATOR_BE));

    public static final Block TRANSFER_NODE = register("transfer_node", new TransferNodeBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.METAL).strength(1.5f, 6f).requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion()
        .lightLevel(s -> s.getValue(TransferNodeBlock.LIT) ? 3 : 0)));

    public static final Block SORTING_HUB = register("sorting_hub",
        new MachineBlock(machine(), SortingHubBlockEntity::new, () -> AutomationContent.SORTING_HUB_BE));

    /** The vault gives a comparator signal like a chest. */
    public static final Block STORAGE_VAULT = register("storage_vault",
        new MachineBlock(machine().lightLevel(s -> 0), StorageVaultBlockEntity::new, () -> AutomationContent.STORAGE_VAULT_BE) {
            @Override
            protected boolean hasAnalogOutputSignal(BlockState state) {
                return true;
            }

            @Override
            protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
                return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
            }
        });

    /** Broken, it drops the experience it was keeping (as a furnace). */
    public static final Block INDUCTION_FURNACE = register("induction_furnace",
        new MachineBlock(machine(), InductionFurnaceBlockEntity::new, () -> AutomationContent.INDUCTION_FURNACE_BE) {
            @Override
            protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
                if (!state.is(newState.getBlock()) && level instanceof ServerLevel sl
                    && level.getBlockEntity(pos) instanceof InductionFurnaceBlockEntity f) {
                    f.drop(sl, pos.getCenter());
                }
                super.onRemove(state, level, pos, newState, moved);
            }
        });

    public static final Block AUTO_FABRICATOR = register("auto_fabricator",
        new MachineBlock(machine(), AutoFabricatorBlockEntity::new, () -> AutomationContent.AUTO_FABRICATOR_BE));

    private AutomationBlocks() {}

    static void init() {}

    private static Block register(String name, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK, Starhaven.id(name), block);
    }
}
