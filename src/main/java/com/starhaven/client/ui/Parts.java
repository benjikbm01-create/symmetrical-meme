package com.starhaven.client.ui;

import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/** Ready-made groups every Stage 7 screen uses: the title strip, a gauge row, a checklist line. */
public final class Parts {

    private Parts() {}

    /** The title strip: teal tab, the title, an optional subtitle (ship name…), then whatever goes on the right. */
    public static UiNode titleBar(Component title, @Nullable Supplier<Component> subtitle, UiNode... right) {
        Flex row = Flex.row(6);
        row.add(Text.of(title).tone(UiColors.Tone.TITLE).grow(subtitle == null ? 1 : 0));
        if (subtitle != null) row.add(Text.of(subtitle).tone(UiColors.Tone.DIM).grow(1));
        for (UiNode r : right) row.add(r.align(Flex.Align.CENTER));
        return new Frame(Frame.Style.TITLE, row).pad(7, 2).min(0, 18);
    }

    /** "⚡ Power  [▮▮▮▮▮▯▯]  40 E/t": icon, label (fixed width so the bars line up), bar, value. */
    public static Flex gaugeRow(String icon, int iconColour, Component label, int labelWidth, Bar bar, Supplier<Component> value, String reserve) {
        return Flex.row(4,
            Icon.of(icon, iconColour).align(Flex.Align.CENTER),
            Text.of(label).width(labelWidth),
            bar.grow(1).align(Flex.Align.CENTER),
            Text.of(value).reserve(reserve).end());
    }

    /** A checklist line: ✓ or ✗ (with the word in the narration) and the text, wrapping. */
    public static Flex check(Supplier<Boolean> ok, Supplier<Component> text) {
        return Flex.row(3,
            new Icon(() -> ok.get() ? "check" : "cross", () -> ok.get() ? UiColors.good() : UiColors.warn())
                .says(() -> Component.translatable(ok.get() ? "narration.starhaven.ui.ok" : "narration.starhaven.ui.missing"))
                .align(Flex.Align.START),
            Text.of(text).wrap().tone(() -> ok.get() ? UiColors.Tone.NORMAL : UiColors.Tone.WARN).grow(1));
    }

    /** Widest of several labels (so rows of labels line up). */
    public static int widest(Ui ui, Component... labels) {
        int w = 0;
        for (Component c : labels) w = Math.max(w, ui.font.width(c));
        return w + 1;
    }
}
