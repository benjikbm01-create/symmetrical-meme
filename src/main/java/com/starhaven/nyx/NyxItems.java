package com.starhaven.nyx;

import com.starhaven.Starhaven;
import com.starhaven.item.HintBlockItem;
import com.starhaven.item.HintItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

/** Items of the Nyx system: block items, the worlds' materials, their research samples and the Gravimeter. */
public final class NyxItems {

    /** Creative tab order (the "Starhaven: Nyx" tab). */
    static final List<Item> TAB = new ArrayList<>();

    // Noctis
    public static final Item NOCTIS_MOSS = block(NyxBlocks.NOCTIS_MOSS);
    public static final Item NOCTIS_SOIL = block(NyxBlocks.NOCTIS_SOIL);
    public static final Item NOCTIS_STONE = block(NyxBlocks.NOCTIS_STONE);
    public static final Item GLOOMWOOD_LOG = block(NyxBlocks.GLOOMWOOD_LOG);
    public static final Item GLOOMWOOD_PLANKS = block(NyxBlocks.GLOOMWOOD_PLANKS);
    public static final Item GLOOMWOOD_CANOPY = block(NyxBlocks.GLOOMWOOD_CANOPY);
    public static final Item LUMICAP = block(NyxBlocks.LUMICAP);
    public static final Item LUMICAP_STEM = block(NyxBlocks.LUMICAP_STEM);
    public static final Item DUSKFERN = block(NyxBlocks.DUSKFERN);
    public static final Item SHADEBLOOM = block(NyxBlocks.SHADEBLOOM);
    public static final Item GLIMMERSHROOM = block(NyxBlocks.GLIMMERSHROOM);
    public static final Item VEILGRASS = block(NyxBlocks.VEILGRASS);
    public static final Item LANTERN_POD = block(NyxBlocks.LANTERN_POD);
    public static final Item STARWORT = block(NyxBlocks.STARWORT);
    public static final Item LUMICAP_LANTERN = block(NyxBlocks.LUMICAP_LANTERN);
    public static final Item LUMICAP_GEL = simple("lumicap_gel", new Item.Properties());
    public static final Item PHOTOPHORE_EXTRACT = simple("photophore_extract", new Item.Properties());
    public static final Item BIOLENS = simple("biolens", new Item.Properties().rarity(Rarity.UNCOMMON));
    /** Research sample (Noctis Ecology), from the bioluminescence observatories. */
    public static final Item NOCTIS_SPECIMEN = simple("noctis_specimen", new Item.Properties().rarity(Rarity.UNCOMMON));

    // Glacius
    public static final Item RIME_SNOW = block(NyxBlocks.RIME_SNOW);
    public static final Item GLACIAL_ICE = block(NyxBlocks.GLACIAL_ICE);
    public static final Item DEEP_ICE = block(NyxBlocks.DEEP_ICE);
    public static final Item GLACIUS_ROCK = block(NyxBlocks.GLACIUS_ROCK);
    public static final Item RIME_CRYSTAL = block(NyxBlocks.RIME_CRYSTAL);
    public static final Item GEOTHERMAL_ROCK = block(NyxBlocks.GEOTHERMAL_ROCK);
    public static final Item FROSTBLOOM = block(NyxBlocks.FROSTBLOOM);
    public static final Item RIME_LICHEN = block(NyxBlocks.RIME_LICHEN);
    public static final Item THERMAL_MOSS = block(NyxBlocks.THERMAL_MOSS);
    public static final Item DEEP_CRYO_PLANT = block(NyxBlocks.DEEP_CRYO_PLANT);
    public static final Item CRYO_CRYSTAL = simple("cryo_crystal", new Item.Properties());
    public static final Item CRYOGENIC_CORE = simple("cryogenic_core", new Item.Properties().rarity(Rarity.UNCOMMON));
    /** Research sample (Glacial Cryogeology), from the ice-core drill stations. */
    public static final Item ICE_CORE_SAMPLE = simple("ice_core_sample", new Item.Properties().rarity(Rarity.UNCOMMON));

    // Umbra
    public static final Item UMBRA_REGOLITH = block(NyxBlocks.UMBRA_REGOLITH);
    public static final Item UMBRA_STONE = block(NyxBlocks.UMBRA_STONE);
    public static final Item GRAVITON_CRYSTAL = block(NyxBlocks.GRAVITON_CRYSTAL);
    public static final Item GRAVITY_WELL_CORE = block(NyxBlocks.GRAVITY_WELL_CORE);
    public static final Item VOIDBLOOM = block(NyxBlocks.VOIDBLOOM);
    public static final Item UMBRAL_THISTLE = block(NyxBlocks.UMBRAL_THISTLE);
    public static final Item DRIFT_MOSS = block(NyxBlocks.DRIFT_MOSS);
    public static final Item GRAVIMETRIC_GENERATOR = block(NyxBlocks.GRAVIMETRIC_GENERATOR);
    public static final Item GRAVITON_SHARD = simple("graviton_shard", new Item.Properties().rarity(Rarity.UNCOMMON));
    public static final Item GRAVITON_LATTICE = simple("graviton_lattice", new Item.Properties().rarity(Rarity.RARE));
    public static final Item GRAVIMETER = register("gravimeter", new GravityWells.Gravimeter(new Item.Properties().stacksTo(1)));
    /** Research sample (Umbra Gravimetry), from the gravimetric arrays. */
    public static final Item GRAVIMETRIC_LOG = simple("gravimetric_log", new Item.Properties().rarity(Rarity.UNCOMMON));

    private NyxItems() {}

    static void init() {}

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
}
