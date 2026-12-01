package com.starhaven.galaxy;

import com.starhaven.Starhaven;
import com.starhaven.block.MachineBlock;
import com.starhaven.item.HintBlockItem;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;

/**
 * Stage 6D (galaxy): the Deep-Space Observatory and the galaxy map's network round trip. Ids are a contract
 * (docs/STAGE6_GALAXY.md): never rename. Called once from {@link Starhaven#onInitialize()}.
 */
public final class GalaxyContent {

    public static final Block DEEP_SPACE_OBSERVATORY = Registry.register(BuiltInRegistries.BLOCK, Starhaven.id("deep_space_observatory"),
        new MachineBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SNOW).strength(2.5f, 6f).requiresCorrectToolForDrops()
            .sound(SoundType.METAL).lightLevel(s -> s.getValue(MachineBlock.LIT) ? 9 : 2),
            DeepSpaceObservatory::new, () -> GalaxyContent.OBSERVATORY_BE));
    public static final Item DEEP_SPACE_OBSERVATORY_ITEM = Registry.register(BuiltInRegistries.ITEM, Starhaven.id("deep_space_observatory"),
        new HintBlockItem(DEEP_SPACE_OBSERVATORY, "deep_space_observatory", new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final BlockEntityType<DeepSpaceObservatory> OBSERVATORY_BE = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE,
        Starhaven.id("deep_space_observatory"), BlockEntityType.Builder.of(DeepSpaceObservatory::new, DEEP_SPACE_OBSERVATORY).build(null));
    public static final MenuType<ObservatoryMenu> OBSERVATORY_MENU = Registry.register(BuiltInRegistries.MENU, Starhaven.id("deep_space_observatory"),
        new MenuType<>(ObservatoryMenu::new, FeatureFlags.VANILLA_SET));

    private GalaxyContent() {}

    public static void init() {
        SurveyTargets.init();
        GalaxyNet.init();
        // in the main tab, right after the Interstellar Navigation Array (the other way stars are charted)
        ResourceKey<CreativeModeTab> tab = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Starhaven.id("main"));
        ItemGroupEvents.modifyEntriesEvent(tab).register(entries ->
            entries.addAfter(com.starhaven.registry.ModItems.INTERSTELLAR_NAV_ARRAY, DEEP_SPACE_OBSERVATORY_ITEM));
        Starhaven.LOG.info("Galaxy ready: Deep-Space Observatory, {} survey targets", SurveyTargets.all().size());
    }
}
