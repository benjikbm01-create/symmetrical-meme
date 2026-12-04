package com.starhaven.block;

import com.starhaven.furniture.Furniture;
import com.starhaven.science.Observatory;
import com.starhaven.science.Sites;
import com.starhaven.space.Panels;
import com.starhaven.space.Vessels;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Small interactive blocks: furniture, consoles and the abandoned-site terminal. Each delegates to its system. */
public final class InteractiveBlocks {

    private InteractiveBlocks() {}

    /** Server-side action for a right-click; returns true if handled. */
    @FunctionalInterface
    public interface Use {
        void use(ServerPlayer player, BlockPos pos, BlockState state);
    }

    /** A facing block whose right-click runs {@code use} on the server. */
    public static class UsableFacing extends FacingBlock {
        private final Use use;

        public UsableFacing(Properties properties, VoxelShape north, Use use) {
            super(properties, north);
            this.use = use;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level.isClientSide()) return InteractionResult.SUCCESS;
            if (player instanceof ServerPlayer sp) use.use(sp, pos, state);
            return InteractionResult.CONSUME;
        }
    }

    /** Mounted on a wall: faces away from the wall it was placed against. */
    public static class WallMounted extends UsableFacing {
        public WallMounted(Properties properties, VoxelShape north, Use use) {
            super(properties, north, use);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            Direction face = context.getClickedFace();
            return defaultBlockState().setValue(FACING, face.getAxis().isHorizontal() ? face : context.getHorizontalDirection().getOpposite());
        }
    }

    public static Block wallLamp(Block.Properties p) {
        return new WallMounted(p, Block.box(4, 4, 12, 12, 12, 16), (pl, pos, s) -> {});
    }

    public static Block statusDisplay(Block.Properties p) {
        return new WallMounted(p, Block.box(1, 2, 14, 15, 14, 16), Furniture::status);
    }

    public static Block chair(Block.Properties p) {
        VoxelShape seat = Shapes.or(Block.box(2, 0, 2, 14, 8, 14), Block.box(2, 8, 12, 14, 16, 14));
        return new UsableFacing(p, seat, (pl, pos, s) -> Furniture.sit(pl, pos, 0.5));      // cushion top 8 px
    }

    public static Block bunk(Block.Properties p) {
        return new UsableFacing(p, Block.box(0, 0, 0, 16, 9, 16), Furniture::rest);
    }

    public static Block telescope(Block.Properties p) {
        return new UsableFacing(p, Block.box(1, 0, 1, 15, 16, 15), Observatory::observe);
    }

    public static Block helm(Block.Properties p) {
        return new UsableFacing(p, Block.box(0, 0, 0, 16, 14, 16), (pl, pos, s) -> Panels.openHelm(pl));
    }

    public static Block engineering(Block.Properties p) {
        return new UsableFacing(p, Shapes.block(), (pl, pos, s) -> Panels.openEngineering(pl));
    }

    public static Block hatch(Block.Properties p) {
        return new UsableFacing(p, Shapes.block(), (pl, pos, s) -> Vessels.exit(pl));
    }

    /** A table: a pedestal with a full-width top. */
    public static class Table extends Block {
        private static final VoxelShape SHAPE = Shapes.or(box(0, 13, 0, 16, 16, 16), box(5, 0, 5, 11, 13, 11));

        public Table(Properties properties) {
            super(properties);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }
    }

    /** What an abandoned site's terminal holds. */
    public enum SiteKind implements StringRepresentable {
        PROBE, ROVER, OUTPOST, SURVEY, MINING, CARGO, SHELTER, LAB,
        // Stage 4: one site per destination
        HELIOS, VENERA, PROSPECTOR, MAGNETOSPHERE, ABYSSAL, RING_BUOY, METHANE_RIG, PLUME;

        @Override
        public String getSerializedName() {
            return name().toLowerCase();
        }
    }

    /** Abandoned console at a lunar site: right-click once to recover its data. */
    public static class DataTerminal extends UsableFacing {
        public static final BooleanProperty LOOTED = BooleanProperty.create("looted");
        public static final EnumProperty<SiteKind> KIND = EnumProperty.create("kind", SiteKind.class);

        public DataTerminal(Properties properties) {
            super(properties, Block.box(0, 0, 0, 16, 14, 16), Sites::loot);
            registerDefaultState(defaultBlockState().setValue(LOOTED, false).setValue(KIND, SiteKind.PROBE));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, LOOTED, KIND);
        }
    }
}
