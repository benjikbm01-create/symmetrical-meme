package com.starhaven.client.automation;

import com.starhaven.automation.AutoMenu;
import com.starhaven.automation.CropHarvesterBlockEntity;
import com.starhaven.client.ui.Flex;
import com.starhaven.client.ui.Frame;
import com.starhaven.client.ui.Paint;
import com.starhaven.client.ui.Seam;
import com.starhaven.client.ui.SlotGrid;
import com.starhaven.client.ui.Text;
import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiButton;
import com.starhaven.client.ui.UiColors;
import com.starhaven.client.ui.UiColors.Tone;
import com.starhaven.client.ui.UiNode;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * Crop Harvester: the field it watches (9 × 9, the row being checked lit, the machine at the near edge) → its produce
 * slots; power, plants picked, the status sentence, the inventory. "Show area" draws the field's outline in the world.
 */
public class CropHarvesterScreen extends AutoScreen {

    public CropHarvesterScreen(AutoMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "crop_harvester", CropHarvesterBlockEntity.STATUSES);
    }

    private boolean preview() {
        return menu.more(1) == 1;
    }

    @Override
    protected UiNode build(Ui ui) {
        boolean compact = height < 300;
        UiNode title = title(
            new UiButton(() -> Component.translatable(preview() ? K + "hide_area" : K + "show_area"), () -> button(1))
                .kind(UiButton.Kind.LIGHT).icon("here").id("preview"),
            onOff("start", "stop"));
        UiNode field = Flex.col(2,
            Text.of(Component.translatable(K + "harvester.field")).tone(Tone.DIM).center(),
            new Paint(60, 52, this::paintField).says(() -> Component.translatable(K + "harvester.field_says", progress() + 1, total()))
                .grow(1).max(9999, 90));
        // short windows: the produce grid without its caption (the arrow from the field says what it is)
        UiNode out = compact ? new SlotGrid(machineSlots(0, CropHarvesterBlockEntity.SLOTS), 6, 0)
            : Flex.col(2,
                Text.of(Component.translatable(K + "harvester.produce")).tone(Tone.DIM).center(),
                new SlotGrid(machineSlots(0, CropHarvesterBlockEntity.SLOTS), 6, 0).align(Flex.Align.CENTER));
        UiNode process = new Frame(Frame.Style.GRID, Flex.row(6,
            field.grow(2).min(60, 0),
            new Paint(24, 10, (u, g, x, y, w, h, mx, my, pt) -> arrow(g, x, y, w, h, status().startsWith("working"), pt)).grow(1).min(14, 0),
            out.align(Flex.Align.CENTER))).pad(6, 4).grow(1).min(0, 64);

        int lw = labelW(ui, "power", "harvester.picked");
        UiNode power = powerRow(lw);
        UiNode picked = Flex.row(4, com.starhaven.client.ui.Icon.of("check", UiColors.GO).align(Flex.Align.CENTER),
            Text.of(Component.translatable(K + "harvester.picked")).width(lw),
            Text.of(() -> Component.translatable(K + "harvester.picked_value", n(menu.more(0)), menu.more(2))).grow(1));
        UiNode gauges = width - 40 >= 480 ? Flex.row(10, power.grow(1), picked.grow(1)) : Flex.col(3, power, picked);
        return new Frame(Frame.Style.PANEL, Flex.col(compact ? 3 : 5, title, process, gauges, statusLine(), new Seam(), inventory()));
    }

    /** The 9 × 9 field from above: the machine at the bottom edge, the column being checked lit. */
    private void paintField(Ui ui, GuiGraphics g, int x, int y, int w, int h, int mx, int my, float pt) {
        int side = 2 * CropHarvesterBlockEntity.RADIUS + 1;
        int cell = Math.max(3, Math.min((w - 2) / side, (h - 8) / side));
        int gw = cell * side;
        int ox = x + (w - gw) / 2, oy = y + Math.max(0, (h - gw - 6) / 2);
        boolean running = status().startsWith("working");
        int cur = progress();
        for (int i = 0; i < side * side; i++) {
            // index 0 is the far-left corner seen from the machine's back; draw rows away from the machine upwards
            int cx = i % side, cz = i / side;
            int px = ox + cx * cell, py = oy + (side - 1 - cz) * cell;
            int c = (cx + cz) % 2 == 0 ? 0xFF3B5A2A : 0xFF33502A;
            if (running && i == cur) c = status().equals("working_harvest") ? 0xFFE8C860 : UiColors.TEAL;
            g.fill(px, py, px + cell - 1, py + cell - 1, c);
            if (cell >= 5 && (cx * 7 + cz * 3) % 4 == 0) g.fill(px + cell / 2 - 1, py + 1, px + cell / 2, py + cell - 2, 0xFF8BC34A);
        }
        // the machine below the near edge
        int mx0 = ox + gw / 2 - 3;
        g.fill(mx0, oy + gw + 1, mx0 + 7, oy + gw + 6, 0xFFE3E8EB);
        g.fill(mx0 + 2, oy + gw + 2, mx0 + 5, oy + gw + 4, on() ? UiColors.GO : 0xFF4A5863);
    }
}
