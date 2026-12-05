package com.starhaven.client.automation;

import com.starhaven.automation.AutoMenu;
import com.starhaven.automation.TransferNodeBlockEntity;
import com.starhaven.client.ui.Flex;
import com.starhaven.client.ui.Frame;
import com.starhaven.client.ui.Paint;
import com.starhaven.client.ui.Seam;
import com.starhaven.client.ui.SlotGrid;
import com.starhaven.client.ui.Spacer;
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
 * Transfer Node: "behind → node → in front" with the flow animated while items move, the filter (9 example items,
 * Allow / Block, Clear), items moved and the rate, the status sentence and the inventory.
 */
public class TransferNodeScreen extends AutoScreen {

    public TransferNodeScreen(AutoMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "transfer_node", TransferNodeBlockEntity.STATUSES);
    }

    private boolean deny() {
        return menu.more(1) == 1;
    }

    @Override
    protected UiNode build(Ui ui) {
        boolean compact = height < 300;
        UiNode title = title(onOff("start", "stop"));
        boolean noSource = false;
        UiNode flow = new Frame(Frame.Style.GRID, Flex.row(6,
            Flex.col(2, com.starhaven.client.ui.Icon.of("tank", UiColors.CYAN).align(Flex.Align.CENTER),
                Text.of(Component.translatable(K + "node.from")).tone(Tone.DIM).center()).align(Flex.Align.CENTER).grow(1),
            new Paint(24, 10, (u, g, x, y, w, h, mx, my, pt) -> arrow(g, x, y, w, h, status().equals("working"), pt)).grow(2).min(14, 0),
            new Paint(30, 24, this::paintNode).says(() -> Component.translatable("status.starhaven.transfer_node." + status(), draw())).min(24, 20),
            new Paint(24, 10, (u, g, x, y, w, h, mx, my, pt) -> arrow(g, x, y, w, h, status().equals("working"), pt)).grow(2).min(14, 0),
            Flex.col(2, com.starhaven.client.ui.Icon.of("tank", UiColors.CYAN).align(Flex.Align.CENTER),
                Text.of(Component.translatable(K + "node.to")).tone(Tone.DIM).center()).align(Flex.Align.CENTER).grow(1)))
            .pad(6, 4).min(0, compact ? 30 : 40);
        UiNode filter = Flex.row(6,
            Text.of(Component.translatable(K + "filter")).tone(Tone.DIM).align(Flex.Align.CENTER),
            new SlotGrid(slots(menu.filterStart(), menu.playerStart()), 9, 0).align(Flex.Align.CENTER),
            filterButtons(compact).align(Flex.Align.CENTER));
        UiNode hint = Text.of(() -> Component.translatable(K + "filter.hint")).wrap().tone(Tone.DIM);
        int lw = labelW(ui, "power", "node.moved");
        UiNode moved = Flex.row(4, com.starhaven.client.ui.Icon.of("arrow", UiColors.TEAL).align(Flex.Align.CENTER),
            Text.of(Component.translatable(K + "node.moved")).width(lw),
            Text.of(() -> Component.translatable(K + "node.moved_value", n(menu.more(0)), menu.more(2))).grow(1));
        UiNode gauges = width - 40 >= 480 ? Flex.row(10, powerRow(lw).grow(1), moved.grow(1)) : Flex.col(3, powerRow(lw), moved);
        return new Frame(Frame.Style.PANEL, Flex.col(compact ? 3 : 5, title, flow,
            Flex.row(0, Spacer.fill(), filter, Spacer.fill()), compact ? new Spacer(0) : hint, gauges, statusLine(), new Seam(), inventory()));
    }

    /** Allow/Block and Clear: stacked, or side by side where the window is short. */
    private UiNode filterButtons(boolean compact) {
        UiNode mode = new UiButton(() -> Component.translatable(deny() ? K + "filter.deny" : K + "filter.allow"), () -> button(1))
            .kind(UiButton.Kind.LIGHT).id("mode").tooltip(() -> Component.translatable(K + "filter.mode_tip"));
        UiNode clear = new UiButton(() -> Component.translatable(K + "filter.clear"), () -> button(2)).kind(UiButton.Kind.LIGHT).icon("cross")
            .id("clear");
        return compact ? Flex.row(3, mode, clear) : Flex.col(2, mode, clear);
    }

    /** The node: a small housing with its nozzle; amber lamp while moving. */
    private void paintNode(Ui ui, GuiGraphics g, int x, int y, int w, int h, int mx, int my, float pt) {
        int cx = x + w / 2, cy = y + h / 2;
        g.fill(cx - 10, cy - 8, cx + 4, cy + 8, 0xFFE3E8EB);
        g.fill(cx - 12, cy - 10, cx - 9, cy + 10, 0xFF46505A);
        g.fill(cx + 4, cy - 5, cx + 10, cy + 5, 0xFF8A97A0);
        g.fill(cx - 4, cy - 3, cx, cy + 1, status().equals("working") ? 0xFFF5B661 : 0xFF4A5863);
    }
}
