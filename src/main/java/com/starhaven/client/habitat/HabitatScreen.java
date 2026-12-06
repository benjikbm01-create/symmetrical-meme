package com.starhaven.client.habitat;

import com.starhaven.client.screen.PanelView;
import com.starhaven.client.ui.Bar;
import com.starhaven.client.ui.Chip;
import com.starhaven.client.ui.Flex;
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
import com.starhaven.client.ui.UiScreen;
import com.starhaven.construction.HabitatPanels;
import com.starhaven.network.ModNetwork;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;

/**
 * Stage 7H: the Habitat Overview (Atmosphere Controller, Science Desk). Built with the Stage 7 UI framework: a title
 * strip with the air's status chip; the room (air gauge, size, how many rooms are joined, where it leaks with a
 * "show me" button); what the room is for (a ✓/✗ checklist of purposes, each with what it needs and gives); how
 * ready it is for this world's dangers; the station services in reach. Two columns on wide windows, one scrolling
 * column on narrow ones. Asks the server for fresh figures once a second.
 */
public class HabitatScreen extends UiScreen implements PanelView {

    private static final String K = "screen.starhaven.habitat.";
    private CompoundTag data;
    private int clock;

    public HabitatScreen(CompoundTag data) {
        super(Component.translatable(K + "title"));
        this.data = data;
    }

    @Override
    public String kind() {
        return HabitatPanels.KIND;
    }

    @Override
    public CompoundTag ref() {
        return data.getCompound("ref");
    }

    @Override
    public void update(CompoundTag data) {
        this.data = data;
        rebuildWidgets();
    }

    private void act(String action) {
        ClientPlayNetworking.send(new ModNetwork.PanelAction(HabitatPanels.KIND, ref(), action, ""));
    }

    @Override
    public void tick() {
        super.tick();
        if (++clock % 20 == 0) act("refresh");
    }

    private Component text(String json) {
        if (json == null || json.isEmpty() || Minecraft.getInstance().level == null) return Component.empty();
        try {
            Component c = Component.Serializer.fromJson(json, Minecraft.getInstance().level.registryAccess());
            return c == null ? Component.empty() : c;
        } catch (Exception e) {
            return Component.literal(json);
        }
    }

    private static Tone tone(int t) {
        return switch (t) {
            case HabitatPanels.GOOD -> Tone.GOOD;
            case HabitatPanels.WARN -> Tone.WARN;
            case HabitatPanels.BAD -> Tone.BAD;
            default -> Tone.NORMAL;
        };
    }

    private static String icon(int t) {
        return switch (t) {
            case HabitatPanels.GOOD -> "check";
            case HabitatPanels.WARN, HabitatPanels.BAD -> "warning";
            default -> "info";
        };
    }

    private static int iconColour(int t) {
        return switch (t) {
            case HabitatPanels.GOOD -> UiColors.GO;
            case HabitatPanels.WARN -> UiColors.ORANGE;
            case HabitatPanels.BAD -> UiColors.NO_GO;
            default -> UiColors.CYAN;
        };
    }

    @Override
    protected UiNode build(Ui ui) {
        int chipTone = data.getInt("chipTone");
        UiNode title = Parts.titleBar(Component.translatable(K + "title"), () -> text(data.getString("sub")),
            new Chip(() -> text(data.getString("chip")), () -> icon(chipTone), () -> tone(chipTone)));
        boolean wide = width >= 440;
        // Each scrolled child is one small card (the air, one purpose, one line), never a whole section: a scroll box
        // shows whole children only, so a section taller than the box would not fit at large GUI scales.
        UiNode body;
        if (wide) {
            ScrollBox left = new ScrollBox(4).add(room());
            section(left, "protect", data.getList("protect", Tag.TAG_COMPOUND));
            ScrollBox right = new ScrollBox(4);
            purposes(right);
            section(right, "services", data.getList("services", Tag.TAG_COMPOUND));
            body = Flex.row(6, left.grow(1), right.grow(1)).grow(1);
        } else {
            ScrollBox all = new ScrollBox(4).add(room());
            purposes(all);
            section(all, "protect", data.getList("protect", Tag.TAG_COMPOUND));
            section(all, "services", data.getList("services", Tag.TAG_COMPOUND));
            body = all.grow(1);
        }
        return new Frame(Frame.Style.PANEL, Flex.col(5, title, body));
    }

    /** The air: gauge, facts, the leak button. */
    private UiNode room() {
        Flex col = Flex.col(3);
        Component label = Component.translatable(K + "air_label");
        col.add(Parts.gaugeRow("o2", UiColors.CYAN, label, Minecraft.getInstance().font.width(label) + 2,
            new Bar(() -> (double) data.getFloat("air"), () -> data.getFloat("air") < 0.5f ? UiColors.ORANGE : UiColors.CYAN)
                .says(() -> text(data.getString("airText"))),
            () -> text(data.getString("airText")), "9,999,999 / 9,999,999 O₂ (100 %)"));
        for (Tag t : data.getList("facts", Tag.TAG_COMPOUND)) {
            CompoundTag l = (CompoundTag) t;
            col.add(Text.of(text(l.getString("t"))).wrap().tone(tone(l.getInt("tone"))));
        }
        if (data.getBoolean("leak")) {
            col.add(UiButton.of(Component.translatable(K + "show_leak"), () -> act("leak")).icon("warning").id("habitat_leak"));
        }
        return new Frame(Frame.Style.DISPLAY, col).pad(5);
    }

    /** What the room is for: ✓/✗, the purpose, what it needs, what it gives. */
    private void purposes(ScrollBox box) {
        box.add(Text.of(Component.translatable(K + "purposes")).tone(Tone.ACCENT));
        for (Tag t : data.getList("purposes", Tag.TAG_COMPOUND)) {
            CompoundTag l = (CompoundTag) t;
            boolean ok = l.getBoolean("ok");
            Component line = Component.translatable(K + "purpose_line", text(l.getString("name")), text(l.getString("need")));
            box.add(new Frame(Frame.Style.INSET, Flex.col(2,
                Parts.check(() -> ok, () -> line),
                Text.of(text(l.getString("gives"))).wrap().tone(Tone.DIM))).pad(4));
        }
    }

    /** A heading, then each line as its own card. */
    private void section(ScrollBox box, String key, ListTag lines) {
        box.add(Text.of(Component.translatable(K + key)).tone(Tone.ACCENT));
        for (Tag t : lines) {
            CompoundTag l = (CompoundTag) t;
            int tone = l.getInt("tone");
            box.add(new Frame(Frame.Style.INSET, Flex.row(3,
                Icon.of(icon(tone), iconColour(tone)).says(() -> Component.translatable(tone == HabitatPanels.GOOD ? "narration.starhaven.ui.ok"
                    : tone == HabitatPanels.NEUTRAL ? "narration.starhaven.ui.info" : "narration.starhaven.ui.missing")).align(Flex.Align.START),
                Text.of(text(l.getString("t"))).wrap().tone(tone == HabitatPanels.NEUTRAL ? Tone.NORMAL : tone(tone)).grow(1))).pad(4));
        }
    }
}
