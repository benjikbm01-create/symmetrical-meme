package com.starhaven.propulsion;

import com.starhaven.Starhaven;
import com.starhaven.item.UpgradeItem;
import com.starhaven.registry.ModItems;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

/**
 * Stage 6D (propulsion): the two new engine modules and the route planner's network round trip. Item ids are a
 * contract (docs/STAGE6_PROPULSION.md): never rename. Called once from {@link Starhaven#onInitialize()}.
 */
public final class PropulsionContent {

    /** Fusion Drive: fastest cruise between planets, for ignition fuel and a containment charge. */
    public static final Item UPGRADE_FUSION_DRIVE = Registry.register(BuiltInRegistries.ITEM, Starhaven.id("upgrade_fusion_drive"),
        new UpgradeItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));
    /** Fold Drive Mk II (the advanced interstellar drive): faster, cheaper crossings between stars for a fold charge. */
    public static final Item UPGRADE_FOLD_DRIVE = Registry.register(BuiltInRegistries.ITEM, Starhaven.id("upgrade_fold_drive"),
        new UpgradeItem(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)));

    private PropulsionContent() {}

    public static void init() {
        PlanNet.init();
        PropulsionEvents.init();
        ResourceKey<CreativeModeTab> tab = ResourceKey.create(Registries.CREATIVE_MODE_TAB, Starhaven.id("main"));
        ItemGroupEvents.modifyEntriesEvent(tab).register(entries -> {
            entries.addAfter(ModItems.UPGRADE_ION_DRIVE, UPGRADE_FUSION_DRIVE);
            entries.addAfter(ModItems.UPGRADE_INTERSTELLAR_DRIVE, UPGRADE_FOLD_DRIVE);
        });
        Starhaven.LOG.info("Propulsion ready: {} engines, route plans up to {} legs", Propulsion.Engine.values().length, RoutePlan.MAX_LEGS);
    }
}
