package com.starhaven.infra;

import com.starhaven.Starhaven;
import com.starhaven.block.MachineBlock;
import com.starhaven.block.PanelMachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import org.jetbrains.annotations.Nullable;

/**
 * Stage 6I blocks: the Fusion Reactor, the Hub Console and the Project Console. All three are ordinary machines you
 * make at the Fabricator and place; each opens a server-driven panel ({@link InfraPanels}). Ids are a contract
 * (docs/STAGE6_INFRA.md): never rename.
 */
public final class InfraBlocks {

    /** Stage 7: a 2 x 2 x 2 multi-block (this block is its controller); a reactor from an older save stays compact. */
    public static final Block FUSION_REACTOR = register("fusion_reactor", new com.starhaven.block.MultiblockMachineBlock(machine(MapColor.SNOW)
        .noOcclusion().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 13 : 3), FusionReactor::new, () -> InfraBlocks.FUSION_REACTOR_BE,
        com.starhaven.block.MachineForms.FUSION, (p, pos, st) -> InfraPanels.open(p, pos, InfraPanels.FUSION)) {
        @Override
        public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
            super.setPlacedBy(level, pos, state, placer, stack);
            if (placer instanceof ServerPlayer p) com.starhaven.guide.Hints.show(p, "fusion_reactor");
        }
    });

    /** Stage 7: the other seven cells of an assembled Fusion Reactor (no item, no data; see MachinePartBlock). */
    public static final Block FUSION_REACTOR_PART = register("fusion_reactor_part", new com.starhaven.block.MachinePartBlock(
        machine(MapColor.SNOW).noOcclusion(), () -> com.starhaven.block.MachineForms.FUSION));

    public static final Block HUB_CONSOLE = register("hub_console", new PanelMachineBlock(machine(MapColor.COLOR_LIGHT_BLUE)
        .lightLevel(s -> s.getValue(MachineBlock.LIT) ? 10 : 3), HubConsole::new, () -> InfraBlocks.HUB_CONSOLE_BE,
        (p, pos, st) -> InfraPanels.open(p, pos, InfraPanels.HUB)) {
        @Override
        public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
            super.setPlacedBy(level, pos, state, placer, stack);
            if (placer instanceof ServerPlayer p && level.getBlockEntity(pos) instanceof HubConsole hub) {
                hub.placedBy(p);
                com.starhaven.guide.Hints.show(p, "transport_hub");
            }
        }

        @Override
        protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
            if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof HubConsole hub) hub.removed();
            super.onRemove(state, level, pos, newState, moved);
        }
    });

    public static final Block PROJECT_CONSOLE = register("project_console", new PanelMachineBlock(machine(MapColor.SNOW)
        .lightLevel(s -> s.getValue(MachineBlock.LIT) ? 11 : 3), ProjectConsole::new, () -> InfraBlocks.PROJECT_CONSOLE_BE,
        (p, pos, st) -> InfraPanels.open(p, pos, InfraPanels.PROJECT)) {
        @Override
        protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(ProjectConsole.PROGRESS);        // Stage 7J: progress segments (default 0)
        }

        @Override
        protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
            if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ProjectConsole c) c.dropDeliveries();
            super.onRemove(state, level, pos, newState, moved);
        }

        @Override
        public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
            super.setPlacedBy(level, pos, state, placer, stack);
            if (placer instanceof ServerPlayer p) com.starhaven.guide.Hints.show(p, "science_project");
        }
    });

    public static final BlockEntityType<FusionReactor> FUSION_REACTOR_BE = type("fusion_reactor", FusionReactor::new, FUSION_REACTOR);
    public static final BlockEntityType<HubConsole> HUB_CONSOLE_BE = type("hub_console", HubConsole::new, HUB_CONSOLE);
    public static final BlockEntityType<ProjectConsole> PROJECT_CONSOLE_BE = type("project_console", ProjectConsole::new, PROJECT_CONSOLE);

    private InfraBlocks() {}

    private static BlockBehaviour.Properties machine(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(3.5f, 9f).requiresCorrectToolForDrops().sound(SoundType.METAL);
    }

    private static Block register(String name, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK, Starhaven.id(name), block);
    }

    private static <T extends BlockEntity> BlockEntityType<T> type(String name, BlockEntityType.BlockEntitySupplier<T> factory, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Starhaven.id(name), BlockEntityType.Builder.of(factory, block).build(null));
    }

    static void init() {}
}
