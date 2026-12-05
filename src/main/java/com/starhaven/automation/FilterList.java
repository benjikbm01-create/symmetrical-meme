package com.starhaven.automation;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

/**
 * A filter: up to {@code size} example items ("ghost" items — copies of one, never real items: setting one takes nothing
 * from the player, clearing it gives nothing back) and whether the list allows or blocks what it shows. An empty allow
 * list lets everything through. Items match by kind (a damaged pickaxe matches a pickaxe).
 */
public final class FilterList extends SimpleContainer {

    private boolean deny;
    private final Runnable changed;

    public FilterList(int size, Runnable changed) {
        super(size);
        this.changed = changed;
    }

    public boolean deny() {
        return deny;
    }

    public void setDeny(boolean deny) {
        this.deny = deny;
        changed.run();
    }

    public boolean empty() {
        for (int i = 0; i < getContainerSize(); i++) if (!getItem(i).isEmpty()) return false;
        return true;
    }

    /** Whether something listed has the same kind as {@code stack}. */
    public boolean lists(ItemStack stack) {
        for (int i = 0; i < getContainerSize(); i++) {
            ItemStack f = getItem(i);
            if (!f.isEmpty() && f.is(stack.getItem())) return true;
        }
        return false;
    }

    /** Whether {@code stack} passes: an empty filter passes everything; otherwise listed (allow) or not listed (deny). */
    public boolean test(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (empty()) return true;
        return lists(stack) != deny;
    }

    /** Sets slot {@code i} to a ghost copy of {@code example} (one item, no count), or clears it. */
    public void setGhost(int i, ItemStack example) {
        setItem(i, example.isEmpty() ? ItemStack.EMPTY : example.copyWithCount(1));
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (changed != null) changed.run();
    }

    public void save(CompoundTag tag, String key, HolderLookup.Provider registries) {
        CompoundTag t = new CompoundTag();
        ListTag list = new ListTag();
        for (int i = 0; i < getContainerSize(); i++) {
            ItemStack s = getItem(i);
            if (s.isEmpty()) continue;
            CompoundTag e = new CompoundTag();
            e.putInt("Slot", i);
            e.put("Item", s.save(registries));
            list.add(e);
        }
        t.put("Items", list);
        t.putBoolean("Deny", deny);
        tag.put(key, t);
    }

    public void load(CompoundTag tag, String key, HolderLookup.Provider registries) {
        for (int i = 0; i < getContainerSize(); i++) super.setItem(i, ItemStack.EMPTY);
        deny = false;
        if (!tag.contains(key)) return;
        CompoundTag t = tag.getCompound(key);
        deny = t.getBoolean("Deny");
        ListTag list = t.getList("Items", Tag.TAG_COMPOUND);
        for (int k = 0; k < list.size(); k++) {
            CompoundTag e = list.getCompound(k);
            int i = e.getInt("Slot");
            if (i >= 0 && i < getContainerSize()) super.setItem(i, ItemStack.parseOptional(registries, e.getCompound("Item")).copyWithCount(1));
        }
    }
}
