package com.starhaven.deepspace;

import com.mojang.serialization.MapCodec;
import com.starhaven.Starhaven;
import com.starhaven.block.MachineBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * Every block of the deep-space places (Stage 6H). Ids are a contract (docs/STAGE6_DEEPSPACE.md): never rename.
 * <ul>
 *   <li>Wreck and station materials (mined from the derelicts, so obtainable): derelict hull, scorched hull, livery hull,
 *       rusted grating, cracked viewport, emergency light, dead console, broken machinery, cryo pod, weathered station
 *       panel and floor, ember rock (the nebula's drifting rock);</li>
 *   <li>Fixtures of the sites that have no item (they belong where they were found): ship's log terminals, the three
 *       station hazards ({@link Hazards}), the four anomalies ({@link Anomalies}), the tidal warning buoys;</li>
 *   <li>Machines: the Nebula Gas Collector ({@link NebulaCollector}) and the Horizon Array ({@link HorizonArray}).</li>
 * </ul>
 */
public final class DeepSpaceBlocks {

    // ---------------------------------------------------------------- wreck materials
    public static final Block DERELICT_HULL = register("derelict_hull", new Block(hull(MapColor.COLOR_GRAY)));
    public static final Block SCORCHED_HULL = register("scorched_hull", new Block(hull(MapColor.COLOR_BLACK)));
    /** Hull plating with a faded orange livery stripe (the freighter line's colours). */
    public static final Block LIVERY_HULL = register("livery_hull", new Block(hull(MapColor.COLOR_ORANGE)));
    public static final Block RUSTED_GRATING = register("rusted_grating", new Block(hull(MapColor.TERRACOTTA_BROWN).strength(2.0f, 6f)));
    public static final Block CRACKED_VIEWPORT = register("cracked_viewport", new TransparentBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.NONE).strength(0.6f).sound(SoundType.GLASS).noOcclusion().isValidSpawn((s, l, p, e) -> false)
        .isRedstoneConductor((s, l, p) -> false).isSuffocating((s, l, p) -> false).isViewBlocking((s, l, p) -> false)));
    /** A dim red battery-backed light still burning in the dark (light 6). */
    public static final Block EMERGENCY_LIGHT = register("emergency_light", new Block(BlockBehaviour.Properties.of()
        .mapColor(MapColor.COLOR_RED).strength(0.8f).sound(SoundType.METAL).lightLevel(s -> 6)));
    public static final Block DEAD_CONSOLE = register("dead_console", new Facing(hull(MapColor.COLOR_BLACK).strength(2.0f, 6f)));
    public static final Block BROKEN_MACHINERY = register("broken_machinery", new Block(hull(MapColor.METAL)));
    public static final Block CRYO_POD = register("cryo_pod", new Facing(hull(MapColor.SNOW).strength(2.0f, 6f).lightLevel(s -> 3)));
    /** Station panels gone grey with age (Threshold Station). */
    public static final Block WEATHERED_PANEL = register("weathered_panel", new Block(hull(MapColor.COLOR_LIGHT_GRAY)));
    public static final Block WEATHERED_FLOOR = register("weathered_floor", new Block(hull(MapColor.COLOR_GRAY)));
    /** Dark rock of the Ember Nebula's drifting bodies, veined with faintly glowing mineral (light 3). */
    public static final Block EMBER_ROCK = register("ember_rock", new Block(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_BLACK)
        .strength(1.6f, 6f).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE).lightLevel(s -> 3)));

    // ---------------------------------------------------------------- fixtures (no item)
    /** A ship's or station's log terminal: right-click to read its record (see {@link ShipLog}). */
    public static final Block SHIP_LOG = register("ship_log", new ShipLog(fixture(MapColor.COLOR_BLACK).lightLevel(s -> 4)));
    /** A red warning buoy on the edge of Erebus' tidal zone (light 12). */
    public static final Block TIDAL_BUOY = register("tidal_buoy", new Block(fixture(MapColor.COLOR_RED).lightLevel(s -> 12)));
    public static final Block HULL_BREACH = register("hull_breach", new Hazards.BreachBlock(fixture(MapColor.COLOR_BLACK)));
    public static final Block LEAKING_REACTOR_CORE = register("leaking_reactor_core", new Hazards.ReactorBlock(fixture(MapColor.COLOR_LIGHT_GREEN)
        .lightLevel(s -> 10)));
    /** A broken power conduit that arcs: a pickaxe takes it apart safely between discharges (drops salvage). */
    public static final Block ARC_CONDUIT = register("arc_conduit", new Hazards.ArcBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE)
        .strength(3.0f, 6f).requiresCorrectToolForDrops().sound(SoundType.METAL).lightLevel(s -> s.getValue(Emitter.ACTIVE) ? 12 : 4)));
    public static final Block GRAVITY_EDDY = register("gravity_eddy", new Anomalies.AnomalyBlock(fixture(MapColor.COLOR_PURPLE)
        .lightLevel(s -> s.getValue(Emitter.ACTIVE) ? 9 : 5)));
    public static final Block PLASMA_LATTICE = register("plasma_lattice", new Anomalies.AnomalyBlock(fixture(MapColor.COLOR_ORANGE)
        .lightLevel(s -> s.getValue(Emitter.ACTIVE) ? 15 : 5)));
    public static final Block SIGNAL_SOURCE = register("signal_source", new Anomalies.AnomalyBlock(fixture(MapColor.COLOR_CYAN)
        .lightLevel(s -> s.getValue(Emitter.ACTIVE) ? 11 : 3)));
    public static final Block STRANGE_OBJECT = register("strange_object", new Anomalies.AnomalyBlock(fixture(MapColor.COLOR_BLACK)
        .lightLevel(s -> s.getValue(Emitter.ACTIVE) ? 7 : 2)));

    // ---------------------------------------------------------------- machines
    public static final Block NEBULA_GAS_COLLECTOR = register("nebula_gas_collector", new MachineBlock(machine()
        .lightLevel(s -> s.getValue(MachineBlock.LIT) ? 9 : 0), NebulaCollector::new, () -> DeepSpaceContent.NEBULA_GAS_COLLECTOR_BE));
    public static final Block HORIZON_ARRAY = register("horizon_array", new MachineBlock(machine()
        .lightLevel(s -> s.getValue(MachineBlock.LIT) ? 9 : 0), HorizonArray::new, () -> DeepSpaceContent.HORIZON_ARRAY_BE));

    private DeepSpaceBlocks() {}

    static void init() {}

    private static Block register(String name, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK, Starhaven.id(name), block);
    }

    private static BlockBehaviour.Properties hull(MapColor c) {
        return BlockBehaviour.Properties.of().mapColor(c).strength(3.0f, 8f).requiresCorrectToolForDrops().sound(SoundType.METAL);
    }

    /** Fixtures of a site: unbreakable in survival (like the station cores they stand for), never pushed. */
    private static BlockBehaviour.Properties fixture(MapColor c) {
        return BlockBehaviour.Properties.of().mapColor(c).strength(-1.0f, 3_600_000f).sound(SoundType.METAL).noLootTable()
            .pushReaction(PushReaction.BLOCK).isValidSpawn((s, l, p, e) -> false);
    }

    private static BlockBehaviour.Properties machine() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(2.5f, 6f).requiresCorrectToolForDrops().sound(SoundType.METAL);
    }

    /** A decorative block that faces the player who placed it. */
    public static class Facing extends HorizontalDirectionalBlock {
        public static final MapCodec<Facing> CODEC = simpleCodec(Facing::new);

        public Facing(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
            return CODEC;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (state.is(CRYO_POD) && random.nextInt(6) == 0) {
                level.addParticle(ParticleTypes.SNOWFLAKE, pos.getX() + random.nextDouble(), pos.getY() + 1.0, pos.getZ() + random.nextDouble(), 0, 0.01, 0);
            }
        }

        public static DirectionProperty facing() {
            return FACING;
        }
    }
}
