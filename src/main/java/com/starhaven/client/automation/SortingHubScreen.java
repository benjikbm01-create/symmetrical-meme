package com.starhaven.client.automation;

import com.starhaven.automation.AutoMenu;
import com.starhaven.automation.SortingHubBlockEntity;
import com.starhaven.client.ui.Flex;
import com.starhaven.client.ui.Frame;
import com.starhaven.client.ui.Icon;
import com.starhaven.client.ui.Seam;
import com.starhaven.client.ui.SlotGrid;
import com.starhaven.client.ui.Spacer;
import com.starhaven.client.ui.Text;
import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiButton;
import com.starhaven.client.ui.UiColors;
import com.starhaven.client.ui.UiColors.Tone;
import com.starhaven.client.ui.UiNode;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Sorting Hub: the 9-slot buffer, then one row per face (down, up, north, south, west, east): whether an inventory is
 * there (✓/✗ with a word for the narrator), its mode (Off / Filter / The rest — click to change) and its four filter
 * examples; sorted count, power, the status sentence and the inventory.
 */
public class SortingHubScreen extends AutoScreen {

    private static final String[] MODES = {"off", "filter", "rest"};

    public SortingHubScreen(AutoMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "sorting_hub", SortingHubBlockEntity.STATUSES);
    }

    private int mode(int face) {
        return Math.floorMod(menu.more(face), 3);
    }

    private boolean connected(int face) {
        return (menu.more(7) >> face & 1) == 1;
    }

    @Override
    protected UiNode build(Ui ui) {
        boolean compact = height < 300;
        UiNode title = title(onOff("start", "stop"));
        UiNode buffer = Flex.row(6, Text.of(Component.translatable(K + "hub.buffer")).tone(Tone.DIM).align(Flex.Align.CENTER),
            new SlotGrid(machineSlots(0, SortingHubBlockEntity.BUFFER), 9, 0).align(Flex.Align.CENTER),
            Text.of(() -> Component.translatable(K + "hub.sorted", n(menu.more(6)), menu.more(8))).tone(Tone.ACCENT).grow(1).align(Flex.Align.CENTER));
        int lw = 0;
        for (Direction d : SortingHubBlockEntity.FACES) lw = Math.max(lw, ui.font.width(Component.translatable(K + "face." + d.getSerializedName())));
        lw = Math.min(lw + 1, 46);
        int bw = 0;
        for (String m : MODES) bw = Math.max(bw, ui.font.width(Component.translatable(K + "hub.mode." + m)) + 18);
        int cellW = 9 + 3 + lw + 3 + bw + 3 + 4 * 18;
        boolean twoCols = width - 40 >= 2 * cellW + 30;
        // too narrow for two columns and too short for six rows over the inventory: faces and inventory side by side
        boolean sideBySide = compact && !twoCols;
        Flex faces = Flex.col(2);
        Flex row = null;
        for (Direction d : SortingHubBlockEntity.FACES) {
            int f = d.ordinal();
            UiNode cell = Flex.row(3,
                new Icon(() -> connected(f) ? "check" : "cross", () -> connected(f) ? UiColors.GO : UiColors.PANEL_DK)
                    .says(() -> Component.translatable(connected(f) ? K + "hub.connected" : K + "hub.nothing")).align(Flex.Align.CENTER),
                Text.of(Component.translatable(K + "face." + d.getSerializedName())).width(lw).align(Flex.Align.CENTER),
                new UiButton(() -> Component.translatable(K + "hub.mode." + MODES[mode(f)]), () -> button(10 + f))
                    .kind(UiButton.Kind.LIGHT).width(bw).id("mode_" + f)
                    .tooltip(() -> Component.translatable(K + "hub.mode_tip." + MODES[mode(f)])),
                new SlotGrid(slots(menu.filterStart() + f * SortingHubBlockEntity.PER_FACE,
                    menu.filterStart() + (f + 1) * SortingHubBlockEntity.PER_FACE), 4, 0).align(Flex.Align.CENTER));
            if (twoCols) {
                if (row == null) {
                    row = Flex.row(10, cell);
                } else {
                    row.add(cell);
                    faces.add(Flex.row(0, Spacer.fill(), row, Spacer.fill()));
                    row = null;
                }
            } else {
                faces.add(Flex.row(0, Spacer.fill(), cell, Spacer.fill()));
            }
        }
        UiNode facesFrame = new Frame(Frame.Style.INSET, faces).pad(4, 3);
        UiNode power = powerRow(labelW(ui, "power"));
        if (sideBySide) {
            return new Frame(Frame.Style.PANEL, Flex.col(3, title, buffer,
                Flex.row(8, facesFrame.grow(1), inventoryStacked().align(Flex.Align.START)), statusLine()));
        }
        return new Frame(Frame.Style.PANEL, Flex.col(compact ? 3 : 5, title, buffer, facesFrame,
            compact ? statusLine() : Flex.col(3, power, statusLine()), new Seam(), inventory()));
    }
}
