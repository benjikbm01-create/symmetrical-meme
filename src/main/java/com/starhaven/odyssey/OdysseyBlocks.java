package com.starhaven.odyssey;

import com.starhaven.Starhaven;
import com.starhaven.block.InteractiveBlocks;
import com.starhaven.block.MachineBlock;
import com.starhaven.block.PanelMachineBlock;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.Shapes;

/**
 * Stage 6 functional blocks of the Odyssey (workstream O-sys). The Flagship Yard is an ordinary machine you craft and
 * place in orbit; the ship's system blocks are placed by the ship itself at its interior anchors (like the Wayfarer's
 * helm) and, as essential systems, cannot be broken in survival. The helm and engineering console are the existing
 * vessel blocks; hangar bays are ordinary Docking Ports registered as the ship's bays.
 */
public final class OdysseyBlocks {

    public static final Block FLAGSHIP_YARD = register("flagship_yard", new PanelMachineBlock(
        BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(3.5f, 9f).requiresCorrectToolForDrops().sound(SoundType.METAL)
            .lightLevel(s -> s.getValue(MachineBlock.LIT) ? 10 : 4),
        FlagshipYardBlockEntity::new, () -> OdysseyBlocks.FLAGSHIP_YARD_BE, (p, pos, st) -> OdysseyPanels.openYard(p, pos)) {
        @Override
        protected void onRemove(net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.Level level,
                                net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState newState, boolean moved) {
            if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof FlagshipYardBlockEntity yard) yard.dropDeliveries();
            super.onRemove(state, level, pos, newState, moved);
        }

        @Override
        public void setPlacedBy(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state,
                                @org.jetbrains.annotations.Nullable net.minecraft.world.entity.LivingEntity placer, net.minecraft.world.item.ItemStack stack) {
            super.setPlacedBy(level, pos, state, placer, stack);
            if (placer instanceof net.minecraft.server.level.ServerPlayer p) {
                com.starhaven.advancement.Milestones.award(p, "odyssey_yard");
                com.starhaven.guide.Hints.show(p, "odyssey_yard");
            }
        }
    });

    /**
     * The reactor: burns fuel into the ship's battery (status and switch on its panel). Stage 7J: {@code lit} says
     * whether it is running (switched on with fuel; set once a second while anyone is aboard, see
     * {@link Odysseys#syncReactor}), for its glow and the plasma animation; it used to glow at full light always.
     * Old saves load with the default (off) and are corrected the first second someone is aboard.
     */
    public static final Block REACTOR = register("odyssey_reactor", new InteractiveBlocks.UsableFacing(
        system(MapColor.COLOR_ORANGE).lightLevel(s -> s.hasProperty(BlockStateProperties.LIT) && s.getValue(BlockStateProperties.LIT) ? 9 : 4),
        Shapes.block(), (p, pos, st) -> OdysseyPanels.open(p, OdysseyPanels.REACTOR)) {
        {
            registerDefaultState(defaultBlockState().setValue(BlockStateProperties.LIT, false));
        }

        @Override
        protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block,
                net.minecraft.world.level.block.state.BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(BlockStateProperties.LIT);
        }
    });
    /** The life-support core: air, water, the electrolyser and how long the air lasts at the current occupancy. */
    public static final Block LIFE_SUPPORT_CORE = register("life_support_core", new InteractiveBlocks.UsableFacing(
        system(MapColor.COLOR_CYAN).lightLevel(s -> 7), Shapes.block(), (p, pos, st) -> OdysseyPanels.open(p, OdysseyPanels.LIFE)));
    /** The navigation table on the bridge: destinations, the departure check and the journey. */
    public static final Block NAV_TABLE = register("nav_table", new InteractiveBlocks.UsableFacing(
        system(MapColor.COLOR_BLUE).noOcclusion().lightLevel(s -> 8), Block.box(0, 0, 0, 16, 13, 16),
        (p, pos, st) -> OdysseyPanels.open(p, OdysseyPanels.BRIDGE)));
    /** The comms console: who is aboard, roles, invitations and boarding. */
    public static final Block COMMS_CONSOLE = register("comms_console", new InteractiveBlocks.UsableFacing(
        system(MapColor.COLOR_BLUE).noOcclusion().lightLevel(s -> 6), Block.box(0, 0, 0, 16, 14, 16),
        (p, pos, st) -> OdysseyPanels.open(p, OdysseyPanels.ROLES)));
    /** The medical station: heals with the ship's power. */
    public static final Block MEDICAL_STATION = register("medical_station", new InteractiveBlocks.UsableFacing(
        system(MapColor.SNOW).noOcclusion().lightLevel(s -> 6), Block.box(0, 0, 0, 16, 12, 16), Odysseys::medical));
    /** A berth's name plaque: right-click to claim the berth (and its locker), again to see whose it is. */
    public static final Block BERTH_PLAQUE = register("berth_plaque", new InteractiveBlocks.UsableFacing(
        system(MapColor.SNOW).noOcclusion().lightLevel(s -> 3), Block.box(3, 4, 14, 13, 12, 16), Odysseys::plaque));
    /** Power tap: the ship's battery on the interior power grid (both ways, at a limited rate). */
    public static final Block POWER_TAP = register("ship_power_tap", new MachineBlock(system(MapColor.COLOR_YELLOW).lightLevel(s -> s.getValue(MachineBlock.LIT) ? 7 : 2),
        PowerTapBlockEntity::new, () -> OdysseyBlocks.POWER_TAP_BE));
    /** Oxygen tap: the ship's air reservoir on the interior oxygen network (both ways, at a limited rate). */
    public static final Block OXYGEN_TAP = register("ship_oxygen_tap", new MachineBlock(system(MapColor.COLOR_LIGHT_BLUE).lightLevel(s -> s.getValue(MachineBlock.LIT) ? 7 : 2),
        OxygenTapBlockEntity::new, () -> OdysseyBlocks.OXYGEN_TAP_BE) {
        @Override
        protected net.minecraft.world.InteractionResult useWithoutItem(net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.level.Level level,
                                                                       net.minecraft.core.BlockPos pos, net.minecraft.world.entity.player.Player player,
                                                                       net.minecraft.world.phys.BlockHitResult hit) {
            if (level.isClientSide()) return net.minecraft.world.InteractionResult.SUCCESS;
            if (level.getBlockEntity(pos) instanceof OxygenTapBlockEntity tap && player instanceof net.minecraft.server.level.ServerPlayer sp) tap.use(sp);
            return net.minecraft.world.InteractionResult.CONSUME;
        }
    });

    public static final BlockEntityType<FlagshipYardBlockEntity> FLAGSHIP_YARD_BE = type("flagship_yard", FlagshipYardBlockEntity::new, FLAGSHIP_YARD);
    public static final BlockEntityType<PowerTapBlockEntity> POWER_TAP_BE = type("ship_power_tap", PowerTapBlockEntity::new, POWER_TAP);
    public static final BlockEntityType<OxygenTapBlockEntity> OXYGEN_TAP_BE = type("ship_oxygen_tap", OxygenTapBlockEntity::new, OXYGEN_TAP);

    private OdysseyBlocks() {}

    /** Essential ship systems: as permanent as the ship (unbreakable in survival, no drops). */
    static BlockBehaviour.Properties system(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(-1.0f, 3_600_000f).sound(SoundType.METAL)
            .pushReaction(PushReaction.BLOCK).noLootTable();
    }

    private static Block register(String name, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK, Starhaven.id(name), block);
    }

    private static <T extends net.minecraft.world.level.block.entity.BlockEntity> BlockEntityType<T> type(String name,
            BlockEntityType.BlockEntitySupplier<T> factory, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, Starhaven.id(name), BlockEntityType.Builder.of(factory, block).build(null));
    }

    /** Is this one of the ship's protected system blocks (never broken in survival, not even by its crew)? */
    public static boolean isSystem(net.minecraft.world.level.block.state.BlockState state) {
        Block b = state.getBlock();
        return b == REACTOR || b == LIFE_SUPPORT_CORE || b == NAV_TABLE || b == COMMS_CONSOLE || b == MEDICAL_STATION || b == BERTH_PLAQUE
            || b == POWER_TAP || b == OXYGEN_TAP || b == com.starhaven.registry.ModBlocks.HELM_CONSOLE
            || b == com.starhaven.registry.ModBlocks.ENGINEERING_CONSOLE || b == com.starhaven.registry.ModBlocks.VESSEL_HATCH;
    }

    public static void init() {}
}
