package com.starhaven.client.odyssey;

import com.starhaven.client.UiTheme;
import com.starhaven.client.screen.PanelScreen;
import com.starhaven.odyssey.OdysseyPanels;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

/**
 * The Odyssey's screens (bridge, people, engineering, life support, Flagship Yard): one server-driven layout of tabs,
 * a scrolling list of lines (text, bars and per-line buttons) and a row of buttons. Everything it shows and every
 * button comes from the server ({@link OdysseyPanels}); this class only draws and sends the pressed action back.
 */
public class OdysseyScreen extends PanelScreen {

    private static final int W = 360, H = 250, LINE = 12, LIST_TOP = 40, LIST_BOTTOM_PAD = 32;
    private int scroll;
    private EditBox input;

    public OdysseyScreen(CompoundTag data) {
        this(OdysseyPanels.KIND, data);
    }

    /** Stage 6I: the same screen under another panel kind (the infrastructure panels). */
    protected OdysseyScreen(String kind, CompoundTag data) {
        super(Component.empty(), kind, data, W, H);
    }

    @Override
    public Component getTitle() {
        return text(data.getString("title"));
    }

    private ListTag lines() {
        return data.getList("lines", Tag.TAG_COMPOUND);
    }

    private int visible() {
        return (H - LIST_TOP - LIST_BOTTOM_PAD - (data.contains("input") ? 18 : 0)) / LINE;
    }

    @Override
    protected void init() {
        super.init();
        scroll = Math.max(0, Math.min(scroll, lines().size() - visible()));
        // tabs
        ListTag tabs = data.getList("tabs", Tag.TAG_COMPOUND);
        int tx = left + 6;
        for (Tag t : tabs) {
            CompoundTag tab = (CompoundTag) t;
            Component label = text(tab.getString("l"));
            int tw = Math.max(60, font.width(label) + 12);
            Button b = addRenderableWidget(Button.builder(label, x -> {
                scroll = 0;
                act("page", tab.getString("k"));
            }).bounds(tx, top + 18, tw, 16).build());
            b.active = !tab.getString("k").equals(data.getString("page"));
            tx += tw + 3;
        }
        // per-line buttons for the visible lines
        ListTag lines = lines();
        for (int i = 0; i < visible() && i + scroll < lines.size(); i++) {
            CompoundTag l = lines.getCompound(i + scroll);
            int y = top + LIST_TOP + i * LINE;
            int bx = left + W - 10;
            for (String k : new String[]{"2", ""}) {
                if (!l.contains("a" + k)) continue;
                Component label = text(l.getString("l" + k));
                int bw = Math.max(36, font.width(label) + 8);
                bx -= bw;
                String action = l.getString("a" + k), arg = l.getString("g" + k);
                Button b = addRenderableWidget(Button.builder(label, x -> act(action, arg)).bounds(bx, y - 1, bw, LINE).build());
                b.active = l.getBoolean("on" + k);
                bx -= 2;
            }
        }
        // text input (yard: the new ship's name)
        if (data.contains("input")) {
            CompoundTag in = data.getCompound("input");
            String keep = input == null ? in.getString("v") : input.getValue();
            input = addRenderableWidget(new EditBox(font, left + 10, top + H - LIST_BOTTOM_PAD - 16, 180, 14, text(in.getString("l"))));
            input.setMaxLength(32);
            input.setHint(text(in.getString("l")));
            input.setValue(keep);
        } else {
            input = null;
        }
        // bottom buttons
        ListTag buttons = data.getList("buttons", Tag.TAG_COMPOUND);
        int n = Math.max(1, buttons.size());
        int bw = Math.min(150, (W - 16 - (n - 1) * 4) / n), bx = left + 8;
        for (Tag t : buttons) {
            CompoundTag b = (CompoundTag) t;
            Component label = text(b.getString("l"));
            Button btn = addRenderableWidget(Button.builder(label, x -> {
                String arg = b.getString("g");
                if (arg.equals("$input")) arg = input == null ? "" : input.getValue();
                act(b.getString("a"), arg);
            }).bounds(bx, top + H - 24, bw, 18).build());
            btn.active = b.getBoolean("on");
            bx += bw + 4;
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double dx, double dy) {
        int max = Math.max(0, lines().size() - visible());
        int before = scroll;
        scroll = (int) Math.max(0, Math.min(max, scroll - Math.signum(dy) * 2));
        if (scroll != before) rebuildWidgets();
        return true;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        UiTheme.title(g, font, left, top, w, getTitle());
        int x = left + 6, y = top + LIST_TOP - 4, dw = W - 12, dh = visible() * LINE + 6;
        UiTheme.display(g, x, y, dw, dh);
        ListTag lines = lines();
        for (int i = 0; i < visible() && i + scroll < lines.size(); i++) {
            CompoundTag l = lines.getCompound(i + scroll);
            int ly = top + LIST_TOP + i * LINE;
            int room = dw - 10 - buttonsWidth(l);
            Component t = text(l.getString("t"));
            if (l.contains("bar")) {
                int tw = Math.min(room - 70, font.width(t));
                g.drawString(font, UiTheme.fit(font, t.getString(), room - 70), x + 4, ly, l.getInt("c"), false);
                UiTheme.bar(g, x + 8 + tw, ly + 2, Math.max(20, room - tw - 8), 5, l.getFloat("bar"), l.getInt("bc"));
            } else {
                g.drawString(font, UiTheme.fit(font, t.getString(), room), x + 4, ly, l.getInt("c"), false);
            }
        }
        if (lines.size() > visible()) {
            String more = (scroll + 1) + "–" + Math.min(lines.size(), scroll + visible()) + " / " + lines.size();
            g.drawString(font, more, x + dw - font.width(more) - 4, y + dh + 2, UiTheme.TEXT_DARK, false);
        }
    }

    /** A different page (opened from elsewhere, e.g. a console) starts at its top. */
    @Override
    public void update(CompoundTag data) {
        if (!data.getString("page").equals(this.data.getString("page"))) scroll = 0;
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

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        // a line shortened to fit shows in full under the mouse
        int x = left + 6, dw = W - 12;
        ListTag lines = lines();
        for (int i = 0; i < visible() && i + scroll < lines.size(); i++) {
            int ly = top + LIST_TOP + i * LINE;
            if (mouseY < ly - 1 || mouseY >= ly + LINE - 1 || mouseX < x || mouseX >= x + dw) continue;
            CompoundTag l = lines.getCompound(i + scroll);
            if (l.contains("bar")) return;
            int room = dw - 10 - buttonsWidth(l);
            if (mouseX >= x + 4 + room) return;
            Component t = text(l.getString("t"));
            if (font.width(t) > room) g.renderTooltip(font, font.split(t, 260), mouseX, mouseY);
            return;
        }
    }

    private int buttonsWidth(CompoundTag l) {
        int w = 0;
        for (String k : new String[]{"", "2"}) if (l.contains("a" + k)) w += Math.max(36, font.width(text(l.getString("l" + k))) + 8) + 2;
        return w;
    }
}
