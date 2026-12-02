package com.starhaven.infra;

import com.starhaven.Starhaven;
import com.starhaven.item.HintBlockItem;
import com.starhaven.item.HintItem;
import com.starhaven.item.UpgradeItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

/** Stage 6I items: the three machines' block items, fusion fuel, the Gene-Therapy Kit and the Fuel Recycler upgrade. */
public final class InfraItems {

    /** Creative order (added to the main tab after the Odyssey's Flagship Yard). */
    static final List<Item> TAB = new ArrayList<>();

    public static final Item FUSION_REACTOR = block(InfraBlocks.FUSION_REACTOR);
    public static final Item HUB_CONSOLE = block(InfraBlocks.HUB_CONSOLE);
    public static final Item PROJECT_CONSOLE = block(InfraBlocks.PROJECT_CONSOLE);
    /** Deuterium from ice and helium-3 from lunar ilmenite, sealed in a pellet: 4,000,000 E in a Fusion Reactor. */
    public static final Item FUSION_FUEL_PELLET = simple("fusion_fuel_pellet", new Item.Properties());
    /** Glacius cryo crystals hold deuterium-rich ancient ice: 10,000,000 E per pellet. */
    public static final Item CRYO_FUSION_PELLET = simple("cryo_fusion_pellet", new Item.Properties().rarity(Rarity.UNCOMMON));
    /** The Bio-Genome Archive's blueprint: heals, regenerates, and clears every harmful effect and radiation dose. */
    public static final Item GENE_THERAPY_KIT = register("gene_therapy_kit", new GeneTherapyKit(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
    /** The Advanced Propulsion Lab's blueprint: journeys take 15 % less fuel (any craft). */
    public static final Item UPGRADE_FUEL_RECYCLER = register("upgrade_fuel_recycler", new UpgradeItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    private InfraItems() {}

    private static Item simple(String name, Item.Properties p) {
        return register(name, new HintItem(name, p));
    }

    private static Item block(Block block) {
        String name = BuiltInRegistries.BLOCK.getKey(block).getPath();
        return register(name, new HintBlockItem(block, name, new Item.Properties()));
    }

    private static Item register(String name, Item item) {
        Item registered = Registry.register(BuiltInRegistries.ITEM, Starhaven.id(name), item);
        TAB.add(registered);
        return registered;
    }

    static void init() {}
}
