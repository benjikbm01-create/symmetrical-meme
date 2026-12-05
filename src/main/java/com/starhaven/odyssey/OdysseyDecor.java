package com.starhaven.odyssey;

import com.starhaven.Starhaven;
import com.starhaven.block.FacingBlock;
import com.starhaven.block.InteractiveBlocks;
import com.starhaven.fabricator.FabricatorRecipe;
import com.starhaven.fabricator.FabricatorRecipe.Category;
import com.starhaven.fabricator.FabricatorRecipe.Part;
import com.starhaven.furniture.Furniture;
import com.starhaven.item.HintBlockItem;
import com.starhaven.power.PowerGrids;
import com.starhaven.registry.ModItems;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Stage 6 (workstream O-art): the Odyssey's decor and structure blocks. Textures and models come from
 * {@code tools/art/generate_odyssey_decor.py}, text and loot tables from {@code tools/data/generate_odyssey_decor_data.py}.
 *
 * <p>Protected structure (unbreakable in survival, not obtainable, like the Wayfarer's hull): {@link #HULL} (outer walls
 * and roof, several looks), {@link #DECK} (deck floors; they carry the ship's power and air, so any machine standing on a
 * deck joins the ship's grids, as habitat floors do) and {@link #HANGAR_FIELD} (the membrane over the hangar bays: craft
 * pass, people on foot do not). Everything else is ordinary furniture made in the Fabricator, so crews can extend and
 * redecorate the ship. Ids are a contract: never rename or remove them.
 */
public final class OdysseyDecor {

    /** Looks of the protected hull. */
    public enum HullStyle implements StringRepresentable {
        PANEL, TRIM, RIB, DARK, VENT, CEILING, WINDOW_FRAME, LIGHT;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** Looks of the protected deck (top face; the underside is a ceiling panel, or a light panel for the LIGHT styles, whose
     *  top matches the floor of the room above so lower-deck ceiling lights never show upstairs). */
    public enum DeckStyle implements StringRepresentable {
        PLATING, TILE, CARPET, GRATE, HAZARD, GUIDE, PAD, LIGHT, LIGHT_TILE, LIGHT_CARPET;

        public boolean lit() {
            return this == LIGHT || this == LIGHT_TILE || this == LIGHT_CARPET;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** Room symbols for signs (each names a room in the deck map, {@code odyssey.starhaven.sign.<id>}). */
    public enum Pictogram implements StringRepresentable {
        BRIDGE, NAVIGATION, COMMS, LAB, MEDICAL, QUARTERS, GALLEY, OBSERVATION, ENGINEERING, REACTOR, LIFE_SUPPORT, FUEL,
        CARGO, WORKSHOP, HYDROPONICS, HANGAR, AIRLOCK, ELEVATOR;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        public Component label() {
            return Component.translatable("odyssey.starhaven.sign." + getSerializedName());
        }
    }

    public enum Arrow implements StringRepresentable {
        UP, RIGHT, DOWN, LEFT;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final EnumProperty<HullStyle> HULL_STYLE = EnumProperty.create("style", HullStyle.class);
    public static final EnumProperty<DeckStyle> DECK_STYLE = EnumProperty.create("style", DeckStyle.class);
    public static final EnumProperty<Pictogram> ROOM = EnumProperty.create("room", Pictogram.class);
    public static final EnumProperty<Arrow> ARROW = EnumProperty.create("arrow", Arrow.class);

    /** Set by the client entrypoint: opens the deck map (static layout data, no network needed). */
    public static Consumer<BlockPos> openDeckMap = pos -> {};

    private static final List<Item> ITEMS = new ArrayList<>();

    // ---------------------------------------------------------------- protected structure
    public static final Block HULL = register("odyssey_hull", new HullBlock(protectedStructure(MapColor.SNOW)
        .lightLevel(s -> s.getValue(HULL_STYLE) == HullStyle.LIGHT ? 15 : 0)), false);
    public static final Block DECK = register("odyssey_deck", new DeckBlock(protectedStructure(MapColor.COLOR_GRAY)
        .lightLevel(s -> s.getValue(DECK_STYLE).lit() ? 15 : s.getValue(DECK_STYLE) == DeckStyle.GUIDE ? 4 : 0)), false);
    public static final Block HANGAR_FIELD = register("odyssey_hangar_field", new HangarFieldBlock(protectedStructure(MapColor.COLOR_LIGHT_BLUE)
        .noOcclusion().dynamicShape().lightLevel(s -> 10).sound(SoundType.AMETHYST)
        .isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false).isRedstoneConductor((s, l, p) -> false)
        .isValidSpawn((s, l, p, e) -> false)), false);

    /** Viewport glass: nearly clear, frameless panes for the hull's big windows (shows the sky of the ship's place). */
    public static final Block VIEWPORT = register("odyssey_viewport", new com.starhaven.block.HabitatGlassBlock(protectedStructure(MapColor.NONE)
        .noOcclusion().isViewBlocking((s, l, p) -> false).isSuffocating((s, l, p) -> false).sound(SoundType.GLASS)), false);

    // ---------------------------------------------------------------- obtainable decor
    public static final Block WALL_PANEL = register("odyssey_wall_panel", new Block(decor(MapColor.SNOW)), true);
    public static final Block WALL_PANEL_DARK = register("odyssey_wall_panel_dark", new Block(decor(MapColor.COLOR_GRAY)), true);
    public static final Block WAINSCOT = register("odyssey_wainscot", new Block(decor(MapColor.SNOW)), true);
    public static final Block FLOOR_TILE = register("odyssey_floor_tile", new Block(decor(MapColor.SAND)), true);
    public static final Block FLOOR_GRATE = register("odyssey_floor_grate", new Block(decor(MapColor.COLOR_GRAY)), true);
    public static final Block CARPET = register("odyssey_carpet", new Block(decor(MapColor.COLOR_BLUE).sound(SoundType.WOOL)), true);
    public static final Block VENT = register("odyssey_vent", new Block(decor(MapColor.SNOW)), true);
    public static final Block FRAME = register("odyssey_frame", new Block(decor(MapColor.SNOW)), true);
    public static final Block CEILING_LIGHT = register("odyssey_ceiling_light", new Block(decor(MapColor.SNOW).lightLevel(s -> 15)), true);
    public static final Block LIGHT_STRIP = register("odyssey_light_strip", new InteractiveBlocks.WallMounted(decor(MapColor.SNOW)
        .noOcclusion().lightLevel(s -> 13), Block.box(1, 6, 15, 15, 10, 16), (pl, pos, s) -> {}), true);
    public static final Block TANK = register("odyssey_tank", new Block(decor(MapColor.SNOW)), true);
    public static final Block BEAM = register("odyssey_beam", new RotatedPillarBlock(decor(MapColor.COLOR_GRAY)), true);
    public static final Block CONDUIT = register("odyssey_conduit", new ConduitBlock(decor(MapColor.COLOR_ORANGE)), true);
    public static final Block COUNTER = register("odyssey_counter", new FacingBlock(decor(MapColor.SNOW), Block.box(0, 0, 0, 16, 15, 16)), true);
    public static final Block CONSOLE = register("odyssey_console", new InteractiveBlocks.UsableFacing(decor(MapColor.SNOW)
        .noOcclusion().lightLevel(s -> 5), Block.box(0, 0, 3, 16, 13, 16), OdysseyDecor::consoleInfo), true);
    public static final Block SOFA = register("odyssey_sofa", new InteractiveBlocks.UsableFacing(decor(MapColor.COLOR_BLUE)
        .noOcclusion().sound(SoundType.WOOL), Shapes.or(Block.box(0, 0, 1, 16, 8, 16), Block.box(0, 8, 13, 16, 16, 16)),
        (pl, pos, s) -> Furniture.sit(pl, pos, 0.5)), true);
    public static final Block CAPTAIN_CHAIR = register("odyssey_captain_chair", new InteractiveBlocks.UsableFacing(decor(MapColor.COLOR_BLUE)
        .noOcclusion(), Shapes.or(Block.box(1, 0, 1, 15, 9, 14), Block.box(1, 9, 12, 15, 16, 15)),
        (pl, pos, s) -> Furniture.sit(pl, pos, 0.5625)), true);   // cushion top 9 px
    public static final Block RAILING = register("odyssey_railing", new RailingBlock(decor(MapColor.COLOR_YELLOW).noOcclusion()), true);
    public static final Block SIGN = register("odyssey_sign", new SignBlock(decor(MapColor.COLOR_BLUE).noOcclusion().noCollission()), true);
    public static final Block ARROW_SIGN = register("odyssey_arrow_sign", new ArrowSignBlock(decor(MapColor.COLOR_BLUE).noOcclusion().noCollission()), true);
    public static final Block DECK_MAP_TERMINAL = register("deck_map_terminal", new DeckMapTerminalBlock(decor(MapColor.COLOR_CYAN)
        .noOcclusion().lightLevel(s -> 7)), true);

    private OdysseyDecor() {}

    public static void init() {
        ItemGroupEvents.modifyEntriesEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB, Starhaven.id("main")))
            .register(entries -> ITEMS.forEach(entries::accept));
        OdysseyInterior.init();
    }

    /** Fabricator blueprints for the decor (category Habitat; no research needed: furniture for everyone). */
    public static void recipes(List<FabricatorRecipe> out) {
        Part wool1 = Part.tag(ItemTags.WOOL, 1, Component.translatable("fabricator.starhaven.any_wool"));
        Part wool3 = Part.tag(ItemTags.WOOL, 3, Component.translatable("fabricator.starhaven.any_wool"));
        Item panel = ModItems.STRUCTURAL_PANEL;
        add(out, "odyssey_wall_panel", WALL_PANEL, 8, p(panel, 1), p(Items.IRON_INGOT, 2), p(Items.WHITE_DYE, 1));
        add(out, "odyssey_wall_panel_dark", WALL_PANEL_DARK, 8, p(panel, 1), p(Items.IRON_INGOT, 2), p(Items.BLACK_DYE, 1));
        add(out, "odyssey_wainscot", WAINSCOT, 8, p(panel, 1), p(Items.IRON_INGOT, 2), p(Items.BLUE_DYE, 1));
        add(out, "odyssey_floor_tile", FLOOR_TILE, 8, p(panel, 1), p(Items.CLAY_BALL, 2));
        add(out, "odyssey_floor_grate", FLOOR_GRATE, 8, p(Items.IRON_INGOT, 4));
        add(out, "odyssey_carpet", CARPET, 4, wool1, p(Items.BLUE_DYE, 1), p(Items.CYAN_DYE, 1));
        add(out, "odyssey_vent", VENT, 4, p(panel, 1), p(Items.IRON_INGOT, 2));
        add(out, "odyssey_frame", FRAME, 4, p(panel, 1), p(Items.IRON_INGOT, 1), p(Items.CYAN_DYE, 1));
        add(out, "odyssey_ceiling_light", CEILING_LIGHT, 4, p(Items.GLOWSTONE_DUST, 2), p(Items.GLASS, 1), p(Items.IRON_INGOT, 1));
        add(out, "odyssey_light_strip", LIGHT_STRIP, 4, p(Items.GLOWSTONE_DUST, 1), p(Items.GLASS_PANE, 1), p(Items.IRON_INGOT, 1));
        add(out, "odyssey_tank", TANK, 1, p(Items.IRON_INGOT, 4), p(Items.GLASS, 2));
        add(out, "odyssey_beam", BEAM, 4, p(Items.IRON_INGOT, 4));
        add(out, "odyssey_conduit", CONDUIT, 4, p(Items.COPPER_INGOT, 3), p(Items.IRON_INGOT, 1));
        add(out, "odyssey_counter", COUNTER, 1, p(panel, 1), p(Items.IRON_INGOT, 3));
        add(out, "odyssey_console", CONSOLE, 1, p(Items.IRON_INGOT, 2), p(Items.GLASS_PANE, 1), p(ModItems.CIRCUIT_BOARD, 1),
            p(Items.REDSTONE, 1));
        add(out, "odyssey_sofa", SOFA, 1, p(Items.IRON_INGOT, 1), wool3);
        add(out, "odyssey_captain_chair", CAPTAIN_CHAIR, 1, p(Items.IRON_INGOT, 4), wool3, p(ModItems.CIRCUIT_BOARD, 1));
        add(out, "odyssey_railing", RAILING, 6, p(Items.IRON_INGOT, 3), p(Items.YELLOW_DYE, 1));
        add(out, "odyssey_sign", SIGN, 4, p(Items.IRON_INGOT, 1), p(Items.WHITE_DYE, 1), p(Items.BLUE_DYE, 1));
        add(out, "odyssey_arrow_sign", ARROW_SIGN, 4, p(Items.IRON_INGOT, 1), p(Items.WHITE_DYE, 1), p(Items.BLUE_DYE, 1));
        add(out, "deck_map_terminal", DECK_MAP_TERMINAL, 1, p(Items.IRON_INGOT, 2), p(Items.GLASS_PANE, 1), p(ModItems.CIRCUIT_BOARD, 1));
    }

    private static Part p(net.minecraft.world.level.ItemLike item, int count) {
        return Part.of(item.asItem(), count);
    }

    private static void add(List<FabricatorRecipe> out, String id, Block result, int count, Part... parts) {
        out.add(new FabricatorRecipe(id, Category.HABITAT, result.asItem(), count, List.of(parts), null));
    }

    private static void consoleInfo(ServerPlayer player, BlockPos pos, BlockState state) {
        player.displayClientMessage(Component.translatable("message.starhaven.odyssey_console").withStyle(ChatFormatting.AQUA), true);
    }

    // ---------------------------------------------------------------- block classes

    /** Outer hull: unbreakable, several looks chosen by the interior builder. */
    public static class HullBlock extends Block {
        public HullBlock(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(HULL_STYLE, HullStyle.PANEL));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(HULL_STYLE);
        }
    }

    /** Deck floor: unbreakable; joins power and oxygen grids (tags power_conductors / oxygen_conductors). */
    public static class DeckBlock extends Block {
        public DeckBlock(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(DECK_STYLE, DeckStyle.PLATING));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(DECK_STYLE);
        }

        @Override
        protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
            super.onPlace(state, level, pos, old, moved);
            if (!old.is(this)) PowerGrids.invalidate(level);
        }

        @Override
        protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
            if (!state.is(now.getBlock())) PowerGrids.invalidate(level);
            super.onRemove(state, level, pos, now, moved);
        }
    }

    /** Conduit bundle: a decorative pillar that also carries power and oxygen (link decks, run lines along walls). */
    public static class ConduitBlock extends RotatedPillarBlock {
        public ConduitBlock(Properties p) {
            super(p);
        }

        @Override
        protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
            super.onPlace(state, level, pos, old, moved);
            if (!old.is(this)) PowerGrids.invalidate(level);
        }

        @Override
        protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState now, boolean moved) {
            if (!state.is(now.getBlock())) PowerGrids.invalidate(level);
            super.onRemove(state, level, pos, now, moved);
        }
    }

    /**
     * The hangar field: a translucent membrane over the bays. Spacecraft (and anything that is not a person on foot) pass
     * straight through, so the ordinary ascent and descent work; a person on foot (or on a jetpack) meets it as a solid
     * surface and cannot drift out into space.
     */
    public static class HangarFieldBlock extends HalfTransparentBlock {
        public HangarFieldBlock(Properties p) {
            super(p);
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            if (context instanceof EntityCollisionContext ec && ec.getEntity() instanceof Player player && !player.isPassenger()) {
                return Shapes.block();
            }
            return Shapes.empty();
        }

        @Override
        protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return Shapes.empty();
        }

        @Override
        protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
            return 1.0F;
        }

        @Override
        protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
            return true;
        }
    }

    /** A railing along the far edge of its block: chest-high collision so nobody walks off a catwalk. */
    public static class RailingBlock extends FacingBlock {
        private static final VoxelShape NORTH = Block.box(0, 0, 13, 16, 16, 16);
        private static final java.util.Map<Direction, VoxelShape> COLLIDE = new java.util.EnumMap<>(Direction.class);

        static {
            for (Direction d : Direction.Plane.HORIZONTAL) COLLIDE.put(d, FacingBlock.rotate(Block.box(0, 0, 13, 16, 24, 16), d));
        }

        public RailingBlock(Properties p) {
            super(p, NORTH);
        }

        @Override
        protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return COLLIDE.get(state.getValue(FACING));
        }
    }

    /** Room sign: right-click to read the room's name, sneak + right-click to change the symbol. */
    public static class SignBlock extends InteractiveBlocks.WallMounted {
        public SignBlock(Properties p) {
            super(p, Block.box(1, 1, 15, 15, 15, 16), SignBlock::use);
            registerDefaultState(defaultBlockState().setValue(ROOM, Pictogram.BRIDGE));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(ROOM);
        }

        private static void use(ServerPlayer player, BlockPos pos, BlockState state) {
            if (player.isShiftKeyDown()) {
                Pictogram next = Pictogram.values()[(state.getValue(ROOM).ordinal() + 1) % Pictogram.values().length];
                player.level().setBlock(pos, state.setValue(ROOM, next), Block.UPDATE_ALL);
                player.level().playSound(null, pos, SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.BLOCKS, 0.6f, 1.2f);
                player.displayClientMessage(Component.translatable("message.starhaven.odyssey_sign_changed", next.label())
                    .withStyle(ChatFormatting.AQUA), true);
            } else {
                player.displayClientMessage(Component.translatable("message.starhaven.odyssey_sign", state.getValue(ROOM).label())
                    .withStyle(ChatFormatting.AQUA), true);
            }
        }
    }

    /** Direction sign: sneak + right-click to turn the arrow. */
    public static class ArrowSignBlock extends InteractiveBlocks.WallMounted {
        public ArrowSignBlock(Properties p) {
            super(p, Block.box(1, 1, 15, 15, 15, 16), ArrowSignBlock::use);
            registerDefaultState(defaultBlockState().setValue(ARROW, Arrow.RIGHT));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(ARROW);
        }

        private static void use(ServerPlayer player, BlockPos pos, BlockState state) {
            if (player.isShiftKeyDown()) {
                Arrow next = Arrow.values()[(state.getValue(ARROW).ordinal() + 1) % Arrow.values().length];
                player.level().setBlock(pos, state.setValue(ARROW, next), Block.UPDATE_ALL);
                player.level().playSound(null, pos, SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.BLOCKS, 0.6f, 1.2f);
            } else {
                player.displayClientMessage(Component.translatable("message.starhaven.odyssey_arrow_sign").withStyle(ChatFormatting.GRAY), true);
            }
        }
    }

    /** Deck-map terminal: right-click opens the ship's deck map with a "you are here" marker. */
    public static class DeckMapTerminalBlock extends InteractiveBlocks.WallMounted {
        public DeckMapTerminalBlock(Properties p) {
            super(p, Block.box(1, 0, 14, 15, 16, 16), (pl, pos, s) -> {});
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level.isClientSide()) openDeckMap.accept(pos);
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
    }

    // ---------------------------------------------------------------- registration helpers

    /** Like the Wayfarer's hull: as permanent as the vessel itself. */
    private static BlockBehaviour.Properties protectedStructure(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(-1.0f, 3_600_000f).sound(SoundType.METAL)
            .pushReaction(PushReaction.BLOCK).noLootTable();
    }

    private static BlockBehaviour.Properties decor(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(1.5f, 6f).sound(SoundType.METAL);
    }

    private static Block register(String name, Block block, boolean hint) {
        Block b = Registry.register(BuiltInRegistries.BLOCK, Starhaven.id(name), block);
        Item item = Registry.register(BuiltInRegistries.ITEM, Starhaven.id(name), new HintBlockItem(b, name, new Item.Properties()));
        ITEMS.add(item);
        return b;
    }
}
