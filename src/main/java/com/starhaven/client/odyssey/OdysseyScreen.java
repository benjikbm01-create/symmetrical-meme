package com.starhaven.client.odyssey;

import com.starhaven.client.ui.Bar;
import com.starhaven.client.ui.Flex;
import com.starhaven.client.ui.FlowRow;
import com.starhaven.client.ui.Frame;
import com.starhaven.client.ui.Icon;
import com.starhaven.client.ui.Parts;
import com.starhaven.client.ui.ScrollBox;
import com.starhaven.client.ui.Text;
import com.starhaven.client.ui.Ui;
import com.starhaven.client.ui.UiButton;
import com.starhaven.client.ui.UiColors;
import com.starhaven.client.ui.UiColors.Tone;
import com.starhaven.client.ui.UiNode;
import com.starhaven.client.ui.UiPanelScreen;
import com.starhaven.client.ui.UiTextField;
import com.starhaven.odyssey.OdysseyPanels;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

/**
 * The Odyssey's screens (bridge, people, engineering, life support, engines, Flagship Yard) and, through
 * {@link com.starhaven.client.infra.InfraScreen}, the 6I consoles — Stage 7 layout of the same server-driven page:
 * tabs, the page's lines (text, gauges and per-line buttons, colours made readable on the display), an optional name
 * box and the page's buttons. Everything shown and every button still comes from the server ({@link OdysseyPanels});
 * this class only lays it out and sends the pressed action back.
 */
public class OdysseyScreen extends UiPanelScreen {

    private String typed;

    public OdysseyScreen(CompoundTag data) {
        this(OdysseyPanels.KIND, data);
    }

    /** Stage 6I: the same screen under another panel kind (the infrastructure panels). */
    protected OdysseyScreen(String kind, CompoundTag data) {
        super(Component.empty(), kind, data);
    }

    @Override
    public Component getTitle() {
        return text(data.getString("title"));
    }

    private ListTag lines() {
        return data.getList("lines", Tag.TAG_COMPOUND);
    }

    /** The page's picture in the title strip: which part of the ship (or which console) this is. */
    protected String pageIcon() {
        String page = data.getString("page");
        return switch (page) {
            case OdysseyPanels.BRIDGE -> "route";
            case OdysseyPanels.ROLES -> "person";
            case OdysseyPanels.REACTOR -> "bolt";
            case OdysseyPanels.LIFE -> "air";
            case OdysseyPanels.ENGINES -> "flame";
            case OdysseyPanels.YARD -> "gear";
            default -> "ship";
        };
    }

    @Override
    protected UiNode build(Ui ui) {
        UiNode title = Parts.titleBar(getTitle(), null, Icon.of(pageIcon(), UiColors.TEAL_DK));
        // tabs
        FlowRow tabs = new FlowRow(3);
        for (Tag t : data.getList("tabs", Tag.TAG_COMPOUND)) {
            CompoundTag tab = (CompoundTag) t;
            String k = tab.getString("k");
            tabs.add(new UiButton(() -> text(tab.getString("l")), () -> act("page", k)).kind(UiButton.Kind.TAB)
                .selectedWhen(() -> k.equals(data.getString("page"))).id("tab_" + k));
        }
        // the page's lines
        ScrollBox list = new ScrollBox(2);
        for (Tag t : lines()) list.add(line((CompoundTag) t));
        if (lines().isEmpty()) list.add(Text.of(Component.translatable("screen.starhaven.ui.odyssey.empty")).tone(Tone.DIM));
        list.id("lines_" + data.getString("page"));
        Flex body = Flex.col(5, title);
        if (!tabs.kids().isEmpty()) body.add(tabs);
        body.add(new Frame(Frame.Style.DISPLAY, list).grow(1));
        // text input (yard: the new ship's name)
        UiTextField input = null;
        if (data.contains("input")) {
            CompoundTag in = data.getCompound("input");
            input = new UiTextField(ui, text(in.getString("l")), typed != null ? typed : in.getString("v"), 32).onChange(v -> typed = v)
                .hint(text(in.getString("l")));
            input.id("input");
            body.add(Flex.row(4, Text.of(text(in.getString("l"))).tone(Tone.DIM).align(Flex.Align.CENTER), input.grow(1)));
        }
        // bottom buttons
        FlowRow buttons = new FlowRow(4);
        UiTextField field = input;
        int n = 0;
        for (Tag t : data.getList("buttons", Tag.TAG_COMPOUND)) {
            CompoundTag b = (CompoundTag) t;
            boolean on = b.getBoolean("on");
            UiButton btn = new UiButton(() -> text(b.getString("l")), () -> {
                String arg = b.getString("g");
                if (arg.equals("$input")) arg = field == null ? "" : field.value();
                act(b.getString("a"), arg);
            }).kind(n == 0 ? UiButton.Kind.PRIMARY : UiButton.Kind.LIGHT).enabledWhen(() -> on).id("button_" + b.getString("a") + "_" + n);
            if (!on) btn.tooltip(() -> Component.translatable("screen.starhaven.ui.odyssey.unavailable"));
            buttons.add(btn);
            n++;
        }
        if (n > 0) body.add(buttons);
        return new Frame(Frame.Style.PANEL, body);
    }

    /** One line: its text (wrapping), an optional gauge, and up to two buttons. */
    private UiNode line(CompoundTag l) {
        Component t = text(l.getString("t"));
        int colour = l.contains("c") ? l.getInt("c") : 0xE9F3F6;
        Flex row = Flex.row(4);
        if (l.contains("bar")) {
            float fill = l.getFloat("bar");
            int bc = l.getInt("bc");
            row.add(Text.of(t).tone(Tone.NORMAL).lines(2).max(260, 9999).grow(1).align(Flex.Align.CENTER));
            row.add(new Bar(() -> (double) fill, () -> 0xFF000000 | bc).says(() -> t).grow(1).min(30, 0).max(9999, 9).align(Flex.Align.CENTER));
        } else {
            row.add(new ColouredText(t, colour).grow(1).align(Flex.Align.CENTER));
        }
        for (String k : new String[]{"", "2"}) {
            if (!l.contains("a" + k)) continue;
            String action = l.getString("a" + k), arg = l.getString("g" + k);
            boolean on = l.getBoolean("on" + k);
            UiButton b = new UiButton(() -> text(l.getString("l" + k)), () -> act(action, arg)).kind(UiButton.Kind.LIGHT).enabledWhen(() -> on)
                .id("line_" + action + "_" + arg + k);
            if (!on) b.tooltip(() -> Component.translatable("screen.starhaven.ui.odyssey.unavailable"));
            row.add(b.align(Flex.Align.CENTER));
        }
        return row;
    }

    /** A wrapping line in the server's colour, made readable on the display (and in the colour-blind palette). */
    private static final class ColouredText extends Text {
        private final int colour;

        ColouredText(Component t, int colour) {
            super(() -> t);
            this.colour = colour;
            wrap();
        }

        @Override
        protected void draw(Ui ui, GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            Text.draw(ui, g, current(), x, y, w, h, UiColors.readable(colour, surface), surface == UiColors.Surface.DARK, Integer.MAX_VALUE,
                HAlign.START, hovered, mouseX, mouseY);
        }
    }

    /** A different page (opened from elsewhere, e.g. a console) starts at its top. */
    @Override
    public void update(CompoundTag data) {
        if (!data.getString("page").equals(this.data.getString("page"))) typed = null;
        super.update(data);
    }

    /** Stage 6D: the "Galaxy map" button opens the planner here; every other action goes to the server. */
    @Override
    protected void act(String action, String arg) {
        if (action.equals(OdysseyPanels.GALAXY_ACTION)) {
            com.starhaven.client.propulsion.PlanClient.openPlanner(this, data.getCompound("ref"), true);
            return;
        }
        super.act(action, arg);
    }

    /** Stage 6D: the galaxy map chose a destination: plot it on the bridge (the pilot still departs personally). */
    public void plot(String planetId) {
        super.act("plot", planetId);
    }
}
