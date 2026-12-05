package com.starhaven.client.automation;

import com.starhaven.automation.AutoMenu;
import com.starhaven.automation.StorageVaultBlockEntity;
import com.starhaven.client.ui.Flex;
import com.starhaven.client.ui.Frame;
import com.starhaven.client.ui.Seam;
import com.starhaven.client.ui.SlotGrid;
import com.starhaven.client.ui.Text;
import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiButton;
import com.starhaven.client.ui.UiColors.Tone;
import com.starhaven.client.ui.UiNode;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;
import java.util.function.Predicate;

/**
 * Storage Vault: a search box (by name or id; only matching stacks are shown), the 108 slots in a grid that scrolls by
 * whole rows, Sort (merges and orders, needs power), the automation filter (9 examples, Allow / Block, Clear) and the
 * inventory. Shift-click moves stacks in and out as in a chest.
 */
public class StorageVaultScreen extends AutoScreen {

    private String query = "";
    private ScrollSlots grid;

    public StorageVaultScreen(AutoMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "storage_vault", StorageVaultBlockEntity.STATUSES);
    }

    private boolean deny() { return menu.more(1) == 1; }
    private boolean filterSet() { return menu.more(2) == 1; }
    private boolean canSort() { return menu.more(3) == 1; }

    private Predicate<Slot> shown() {
        if (query.isBlank()) return s -> true;
        String q = query.toLowerCase(Locale.ROOT).trim();
        return s -> {
            ItemStack st = s.getItem();
            if (st.isEmpty()) return false;
            return st.getHoverName().getString().toLowerCase(Locale.ROOT).contains(q)
                || BuiltInRegistries.ITEM.getKey(st.getItem()).toString().contains(q);
        };
    }

    @Override
    protected UiNode build(Ui ui) {
        boolean wide = width - 40 >= 400;
        UiNode title = title(
            new UiButton(() -> Component.translatable(K + "vault.sort"), () -> button(1)).icon("arrow")
                .enabledWhen(this::canSort).id("sort").tooltip(() -> canSort() ? Component.translatable(K + "vault.sort_tip")
                    : Component.translatable(K + "vault.sort_no_power")));
        SearchField search = new SearchField(Component.translatable(K + "vault.search"), v -> query = v);
        search.set(query);
        search.id("search");
        grid = new ScrollSlots(machineSlots(0, StorageVaultBlockEntity.SLOTS), 9, this::shown, () -> leftPos, () -> topPos);
        grid.id("grid");
        UiNode count = Text.of(() -> query.isBlank()
            ? Component.translatable(K + "vault.used", menu.more(0), StorageVaultBlockEntity.SLOTS)
            : Component.translatable(K + "vault.found", grid.shownCount())).tone(Tone.ACCENT);
        UiNode left = Flex.col(3, Flex.row(5, search.grow(1), count.align(Flex.Align.CENTER)), grid.grow(1).min(0, 36));
        UiNode filter = Flex.col(3,
            Text.of(Component.translatable(K + "vault.filter")).tone(Tone.DIM),
            Flex.row(4, new SlotGrid(slots(menu.filterStart(), menu.playerStart()), 3, 0).align(Flex.Align.START),
                Flex.col(2,
                    new UiButton(() -> Component.translatable(deny() ? K + "filter.deny" : K + "filter.allow"), () -> button(2))
                        .kind(UiButton.Kind.LIGHT).id("mode").tooltip(() -> Component.translatable(K + "vault.filter_tip")),
                    new UiButton(() -> Component.translatable(K + "filter.clear"), () -> button(3)).kind(UiButton.Kind.LIGHT)
                        .icon("cross").id("clear"))),
            wide ? Text.of(() -> Component.translatable(filterSet() ? K + "vault.filter_on" : K + "vault.filter_off")).wrap().tone(Tone.DIM)
                : new com.starhaven.client.ui.Spacer(0));      // narrow: the mode button's tooltip says the same
        UiNode body;
        if (wide) {
            body = Flex.row(8, left.grow(1), Flex.col(4, new Frame(Frame.Style.INSET, filter).pad(4, 3), statusLine(), new Seam(), inventory()));
        } else {
            body = Flex.row(8, Flex.col(3, left.grow(1), statusLine()).grow(1),
                Flex.col(4, new Frame(Frame.Style.INSET, filter).pad(4, 3), inventoryStacked()));
        }
        return new Frame(Frame.Style.PANEL, Flex.col(4, title, body.grow(1)));
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        // typing into the search box must not close the screen with the inventory key
        if (getFocused() instanceof SearchField f && f.keyPressed(key, scan, modifiers)) return true;
        return super.keyPressed(key, scan, modifiers);
    }
}
