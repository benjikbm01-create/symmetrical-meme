package com.starboundfrontier.client.guide;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * One chapter of the Frontier Field Guide, loaded from {@code assets/<namespace>/guide/chapters/<id>.json}.
 *
 * @param id    chapter id (namespace = the resource namespace the file lives in)
 * @param title plain-English chapter title
 * @param icon  item shown next to the chapter in the contents list
 * @param pages the chapter's sections, in reading order; see {@link GuideBook} for the inline markup
 */
public record GuideChapter(ResourceLocation id, String title, ItemStack icon, List<String> pages) {

    public GuideChapter {
        pages = List.copyOf(pages);
        icon = icon.copy();
    }

    /** Resolves an item id for an icon, falling back to a book for unknown or missing ids (e.g. an absent addon). */
    static ItemStack iconFor(String itemId) {
        ResourceLocation key = itemId == null ? null : ResourceLocation.tryParse(itemId);
        Item item = key == null ? Items.BOOK : BuiltInRegistries.ITEM.getOptional(key).orElse(Items.BOOK);
        return new ItemStack(item == Items.AIR ? Items.BOOK : item);
    }
}
