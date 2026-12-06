package com.starhaven.construction;

import com.starhaven.Starhaven;
import com.starhaven.block.InteractiveBlocks;
import com.starhaven.block.MachineBlock;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.Shapes;

/**
 * Stage 7H blocks (ids are a contract, docs/STAGE7_HABITATS.md). Construction: {@code hull_panel}, {@code floor_panel},
 * {@code ceiling_panel}, {@code structural_frame}, {@code pressure_window}, {@code airlock_hatch},
 * {@code atmosphere_controller}. Furniture: {@code storage_cabinet}, {@code science_desk}, {@code display_case}.
 * The rest of a base's furnishing is already in the game (bunk, chair, table, locker, equipment rack, lab bench,
 * telescope, wall lamp, status display, and the Odyssey decor set: wall panels, floors, beams, lights, signs, sofa,
 * counter, railing), so 7H adds only what was missing.
 */
public final class ConstructionBlocks {

    private static BlockBehaviour.Properties hull(MapColor colour) {
        return BlockBehaviour.Properties.of().mapColor(colour).strength(3f, 9f).requiresCorrectToolForDrops().sound(SoundType.METAL)
            .instrument(NoteBlockInstrument.IRON_XYLOPHONE);
    }

    private static BlockBehaviour.Properties furniture(MapColor colour) {
        return BlockBehaviour.Properties.of().mapColor(colour).strength(1.5f, 6f).requiresCorrectToolForDrops().sound(SoundType.METAL).noOcclusion();
    }

    public static final Block HULL_PANEL = register("hull_panel", new ConductingBlock(hull(MapColor.SNOW)));
    public static final Block FLOOR_PANEL = register("floor_panel", new ConductingBlock(hull(MapColor.COLOR_LIGHT_GRAY)));
    public static final Block CEILING_PANEL = register("ceiling_panel", new CeilingPanelBlock(hull(MapColor.SNOW)
        .lightLevel(s -> s.getValue(CeilingPanelBlock.LIT) ? 15 : 0)));
    public static final Block STRUCTURAL_FRAME = register("structural_frame", new ConductingBlock.Pillar(hull(MapColor.COLOR_GRAY)));
    public static final Block PRESSURE_WINDOW = register("pressure_window", new PressureWindowBlock(BlockBehaviour.Properties.of()
        .mapColor(MapColor.NONE).strength(2f, 9f).requiresCorrectToolForDrops().sound(SoundType.GLASS).noOcclusion()
        .isValidSpawn((s, l, p, e) -> false).isRedstoneConductor((s, l, p) -> false).isSuffocating((s, l, p) -> false)
        .isViewBlocking((s, l, p) -> false)));
    public static final Block AIRLOCK_HATCH = register("airlock_hatch", new AirlockHatchBlock(hull(MapColor.SNOW).noOcclusion()
        .pushReaction(PushReaction.DESTROY)));
    public static final Block ATMOSPHERE_CONTROLLER = register("atmosphere_controller", new AtmosphereControllerBlock(hull(MapColor.SNOW)
        .noOcclusion().lightLevel(s -> s.getValue(MachineBlock.LIT) ? 5 : 0)));

    public static final Block STORAGE_CABINET = register("storage_cabinet", new CabinetBlock(furniture(MapColor.SNOW),
        Shapes.or(Block.box(0, 0, 1, 16, 14, 16), Block.box(0, 14, 0, 16, 16, 16)), (pos, state) -> new CabinetBlockEntity(pos, state)));
    public static final Block SCIENCE_DESK = register("science_desk", new InteractiveBlocks.UsableFacing(furniture(MapColor.SNOW)
        .lightLevel(s -> 4), Shapes.or(Block.box(0, 12, 0, 16, 15, 16), Block.box(1, 0, 9, 15, 12, 15), Block.box(2, 15, 11, 14, 24, 13)),
        HabitatPanels::openDesk));
    public static final Block DISPLAY_CASE = register("display_case", new DisplayCaseBlock(furniture(MapColor.NONE).sound(SoundType.GLASS)
        .lightLevel(s -> 6)));

    private ConstructionBlocks() {}

    static void init() {}

    private static Block register(String name, Block block) {
        return Registry.register(BuiltInRegistries.BLOCK, Starhaven.id(name), block);
    }
}
