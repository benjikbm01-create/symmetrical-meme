package com.starhaven.automation;

import com.starhaven.Starhaven;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

/** Stage 7G block tags (data in data/starhaven/tags/block, written by tools/data/generate_stage7_automation_data.py). */
public final class AutomationTags {

    /**
     * Natural ground the Excavator may dig: stone, deepslate, dirt, sand, gravel, clay, the ores and every Starhaven
     * world's natural rock. Never cobblestone, bricks, planks or anything else people usually build with.
     */
    public static final TagKey<Block> EXCAVATABLE = tag("excavatable");
    /** Natural ground cover the Excavator clears on its way (grass, ferns, flowers, snow layers); drops are kept. */
    public static final TagKey<Block> EXCAVATOR_CLEARS = tag("excavator_clears");
    /** Extra crops with an "age" property the Crop Harvester picks at full age and replants (nether wart, cocoa, …). */
    public static final TagKey<Block> HARVESTABLE_AGED = tag("harvestable_aged");
    /** Fruit grown by a stem next to it (melon, pumpkin): harvested only when an attached stem points at it. */
    public static final TagKey<Block> HARVESTABLE_FRUIT = tag("harvestable_fruit");
    /** Plants that grow as a column (sugar cane, cactus, bamboo): everything above the bottom block is harvested. */
    public static final TagKey<Block> HARVESTABLE_COLUMN = tag("harvestable_column");

    private AutomationTags() {}

    private static TagKey<Block> tag(String name) {
        return TagKey.create(Registries.BLOCK, Starhaven.id(name));
    }
}
