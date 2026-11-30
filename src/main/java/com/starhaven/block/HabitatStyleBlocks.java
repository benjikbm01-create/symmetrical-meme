package com.starhaven.block;

import com.starhaven.habitat.ModuleLayout;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

import java.util.List;

/**
 * The Stage 3.5 hull variants: rounded edges, ribs, collars, panels, framed windows and dome glass. They are habitat
 * blocks like the Stage 1 hull (placed and removed only by the Habitat Builder, breach when destroyed, conduct power)
 * and differ only in looks. Their state is chosen by {@link ModuleLayout#style} when a module is built, so they never
 * react to neighbours and ordinary building against a habitat works exactly as before (every variant collides as a
 * full cube). No block entities.
 */
public final class HabitatStyleBlocks {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty CORNER = BooleanProperty.create("corner");

    private HabitatStyleBlocks() {}

    /**
     * An opaque hull variant. Shaped ones (rounded edges, protruding ribs) are registered with {@code noOcclusion} so
     * their neighbours keep drawing the faces behind the curves; they still block light like a wall, so a habitat
     * stays dark inside at night and lit by its own lamps.
     */
    public static class Hull extends HabitatBlock {
        public Hull(Properties properties) {
            super(properties);
        }

        @Override
        protected int getLightBlock(BlockState state, BlockGetter level, BlockPos pos) {
            return 15;
        }

        @Override
        protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
            return false;
        }
    }

    /** Rounded hull edge (wall corners, roof edges, roof corners), optionally carrying a rib or a light strip. */
    public static class Edge extends Hull {
        public static final EnumProperty<ModuleLayout.Edge> SHAPE = EnumProperty.create("shape", ModuleLayout.Edge.class);
        public static final EnumProperty<ModuleLayout.Trim> TRIM = EnumProperty.create("trim", ModuleLayout.Trim.class);

        public Edge(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SHAPE, ModuleLayout.Edge.VERTICAL)
                .setValue(TRIM, ModuleLayout.Trim.PLAIN));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, SHAPE, TRIM);
        }
    }

    /** A structural rib: up a wall (facing = outward) or across the roof (along the facing axis), or a roof crossing. */
    public static class Rib extends Hull {
        public static final EnumProperty<ModuleLayout.RibMount> MOUNT = EnumProperty.create("mount", ModuleLayout.RibMount.class);

        public Rib(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(MOUNT, ModuleLayout.RibMount.WALL));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, MOUNT);
        }
    }

    /** Wall panel (facing = outward): plain enamel, or in the band above the floor an accent stripe, air vent or service hatch. */
    public static class Panel extends Hull {
        public static final EnumProperty<ModuleLayout.Panel> KIND = EnumProperty.create("kind", ModuleLayout.Panel.class);

        public Panel(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(KIND, ModuleLayout.Panel.PLAIN));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, KIND);
        }
    }

    /** A piece of the raised collar around a port (part = its place around the opening, facing = outward). */
    public static class Collar extends Hull {
        public static final EnumProperty<ModuleLayout.Ring> PART = EnumProperty.create("part", ModuleLayout.Ring.class);

        public Collar(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, ModuleLayout.Ring.TOP));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, PART);
        }
    }

    /** A piece of the yellow-black frame around an airlock door; the top piece carries the amber lamp. */
    public static class Hazard extends Hull {
        public static final EnumProperty<ModuleLayout.Ring> PART = EnumProperty.create("part", ModuleLayout.Ring.class,
            List.of(ModuleLayout.Ring.TOP, ModuleLayout.Ring.WEST, ModuleLayout.Ring.EAST, ModuleLayout.Ring.TOP_WEST, ModuleLayout.Ring.TOP_EAST));

        public Hazard(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, ModuleLayout.Ring.TOP));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, PART);
        }
    }

    /** Dark plinth along the bottom of the walls; {@code leg} adds a support strut where the ground falls away. */
    public static class Base extends Hull {
        public static final BooleanProperty LEG = BooleanProperty.create("leg");

        public Base(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CORNER, false).setValue(LEG, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, CORNER, LEG);
        }
    }

    /** Floor plate with an edge trim on the side facing the wall (corner: also on the counter-clockwise side). */
    public static class FloorTrim extends Hull {
        public FloorTrim(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(CORNER, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, CORNER);
        }
    }

    /**
     * Habitat port cap (the Stage 1 block, same id): {@code part} 0-8 is its place in the big 3x3 hatch (row * 3 +
     * column, seen from outside); 9, the default, is the Stage 1 single-block hatch that older worlds still hold.
     */
    public static class Port extends Hull {
        public static final IntegerProperty PART = IntegerProperty.create("part", 0, 9);

        public Port(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(PART, 9));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, PART);
        }
    }

    /** Wall glass in a dark frame, the pane set into the middle of the wall; a frame on every side flagged true. */
    public static class Window extends HabitatGlassBlock {
        public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

        public Window(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(BlockStateProperties.NORTH, false)
                .setValue(BlockStateProperties.SOUTH, false).setValue(BlockStateProperties.EAST, false)
                .setValue(BlockStateProperties.WEST, false).setValue(BlockStateProperties.UP, false).setValue(BlockStateProperties.DOWN, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(AXIS, BlockStateProperties.NORTH, BlockStateProperties.SOUTH, BlockStateProperties.EAST,
                BlockStateProperties.WEST, BlockStateProperties.UP, BlockStateProperties.DOWN);
        }

        public static BooleanProperty side(Direction d) {
            return switch (d) {
                case NORTH -> BlockStateProperties.NORTH;
                case SOUTH -> BlockStateProperties.SOUTH;
                case EAST -> BlockStateProperties.EAST;
                case WEST -> BlockStateProperties.WEST;
                case UP -> BlockStateProperties.UP;
                case DOWN -> BlockStateProperties.DOWN;
            };
        }
    }

    /** Roof glass: flat panes with bars (greenhouse grid, the observation dome's radial ribs) and the dome's sloped edge. */
    public static class Dome extends HabitatGlassBlock {
        public static final EnumProperty<ModuleLayout.Dome> SHAPE = EnumProperty.create("shape", ModuleLayout.Dome.class);

        public Dome(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(SHAPE, ModuleLayout.Dome.FLAT));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING, SHAPE);
        }
    }
}
