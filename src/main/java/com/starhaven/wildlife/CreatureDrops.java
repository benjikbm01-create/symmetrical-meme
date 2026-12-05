package com.starhaven.wildlife;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Stage 7F: what each species drops, as data (the loot tables {@code data/starhaven/loot_table/entities/<id>.json} are
 * generated from the same table by {@code tools/data/generate_stage7_wildlife_data.py}; the GameTest
 * {@code everySpeciesDropsWhatItsTableSays} rolls them and compares). Meat cooks if the animal dies burning, Looting adds
 * one per level, like vanilla. The rare giants (Veilwhale, Deepwing, Nocturne) drop nothing: nothing important ever
 * depends on killing rare wildlife, and every brewing ingredient here comes from a common species or a plant.
 */
public final class CreatureDrops {

    /** {@code item} (namespaced id): {@code min..max} of it, each roll kept with {@code chance}. */
    public record Drop(String item, int min, int max, float chance) {}

    private static final Map<String, List<Drop>> TABLE = new LinkedHashMap<>();

    private static Drop d(String item, int min, int max) {
        return new Drop(item.contains(":") ? item : "starhaven:" + item, min, max, 1f);
    }

    private static Drop c(String item, float chance) {
        return new Drop(item.contains(":") ? item : "starhaven:" + item, 1, 1, chance);
    }

    private static void put(String species, Drop... drops) {
        TABLE.put(species, List.of(drops));
    }

    static {
        // Europa
        put("frostglint", d("raw_alien_fillet", 0, 1), c("shimmer_scale", 0.15f));
        put("ventshell", d("raw_shellmeat", 1, 2));
        put("lantern_bell", d("buoyant_gel", 0, 1), d("minecraft:glow_ink_sac", 0, 1));
        put("ribbonjaw", d("raw_alien_fillet", 1, 2), d("predator_fang", 1, 1));
        put("veilwhale");
        // Halcyon
        put("mossback", d("raw_grazer_meat", 1, 3), d("minecraft:leather", 0, 2));
        put("spore_crawler");
        put("parasol_glider");
        put("glowmoth", d("minecraft:glowstone_dust", 0, 1));
        put("reefdart", d("raw_alien_fillet", 0, 1), c("shimmer_scale", 0.2f));
        put("lantern_slug", d("minecraft:glow_ink_sac", 0, 1));
        put("deepwing");
        put("seep_crab", d("raw_shellmeat", 1, 1));
        put("cloudbell", d("buoyant_gel", 1, 2));
        put("shardwing");
        put("cinder_skink", c("ember_gland", 0.35f));
        put("ash_delver", d("delver_claw", 1, 1));
        // Obsidian
        put("ore_grazer", d("raw_grazer_meat", 1, 2), d("minecraft:iron_nugget", 1, 3));
        put("ferrowing", d("minecraft:iron_nugget", 0, 2));
        put("storm_skimmer");
        put("coil_snail", d("raw_shellmeat", 1, 1));
        put("slag_beetle", c("ember_gland", 0.5f));
        put("ember_ray", d("ember_gland", 1, 1));
        // Elysian
        put("windray");
        put("puffkin", d("buoyant_gel", 0, 1));
        put("plumehorn", d("raw_grazer_meat", 1, 2), d("minecraft:feather", 0, 2));
        put("shimmerhorn", d("raw_grazer_meat", 1, 3), d("minecraft:leather", 0, 2));
        put("glimmerkit");
        put("nightwisp", d("minecraft:glowstone_dust", 0, 1));
        put("thornmaw", d("predator_fang", 1, 2));
        put("pearlback", d("raw_shellmeat", 1, 2));
        put("sunskipper", d("raw_alien_fillet", 0, 1), c("shimmer_scale", 0.25f));
        put("shore_strider", d("minecraft:feather", 0, 2));
        // Nyx
        put("lumenfly", d("minecraft:glowstone_dust", 0, 1));
        put("duskhorn", d("raw_grazer_meat", 1, 2), d("minecraft:leather", 0, 1));
        put("gloomstalker", d("predator_fang", 1, 1));
        put("nocturne");
        put("rimeback", d("raw_grazer_meat", 1, 3), d("minecraft:white_wool", 0, 2));
        put("icewisp");
        put("voidskate");
        // Stage 7F hunters
        put("scorchback", d("predator_fang", 1, 1), c("ember_gland", 0.5f));
        put("riftcrawler", d("predator_fang", 1, 1));
    }

    private CreatureDrops() {}

    public static List<Drop> of(String species) {
        return TABLE.getOrDefault(species, List.of());
    }

    public static Map<String, List<Drop>> all() {
        return TABLE;
    }
}
