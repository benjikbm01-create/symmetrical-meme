package com.starhaven.client.audio;

import com.starhaven.client.UiTheme;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Starhaven audio settings (opened from the PDA): one slider per group, the vacuum filter strength, and the music
 * options. Every row explains itself at the bottom when hovered. Changes apply at once and are saved on close.
 */
public class AudioSettingsScreen extends Screen {

    private static final int W = 300, ROW = 15;

    private record Row(String key, Supplier<Float> get, Consumer<Float> set, boolean toggle) {}

    private final Screen parent;
    private final List<Row> rows;
    private int left, top, h;
    private int dragging = -1;

    public AudioSettingsScreen(Screen parent) {
        super(Component.translatable("screen.starhaven.audio.title"));
        this.parent = parent;
        this.rows = List.of(
            slider("music", AudioSettings.Group.MUSIC),
            slider("breathing", AudioSettings.Group.BREATHING),
            slider("ambience", AudioSettings.Group.AMBIENCE),
            slider("machinery", AudioSettings.Group.MACHINERY),
            slider("vehicles", AudioSettings.Group.VEHICLES),
            slider("creatures", AudioSettings.Group.CREATURES),
            slider("warnings", AudioSettings.Group.WARNINGS),
            new Row("vacuum_filter", AudioSettings::vacuumFilter, AudioSettings::setVacuumFilter, false),
            new Row("director", () -> AudioSettings.musicDirector() ? 1f : 0f, v -> AudioSettings.setMusicDirector(v > 0.5f), true),
            new Row("earth_music", () -> AudioSettings.earthMusic() ? 1f : 0f, v -> AudioSettings.setEarthMusic(v > 0.5f), true),
            new Row("silence_gaps", () -> AudioSettings.silenceGaps() ? 1f : 0f, v -> AudioSettings.setSilenceGaps(v > 0.5f), true));
    }

    private static Row slider(String key, AudioSettings.Group g) {
        return new Row(key, () -> AudioSettings.volume(g), v -> AudioSettings.setVolume(g, v), false);
    }

    @Override
    protected void init() {
        h = 24 + rows.size() * ROW + 52;
        left = (width - W) / 2;
        top = Math.max(4, (height - h) / 2);
        addRenderableWidget(new ThemedButton(left + W - 66, top + h - 20, 60, 14, Component.translatable("gui.done"), this::onClose));
    }

    private int rowY(int i) {
        return top + 22 + i * ROW;
    }

    private int barX() {
        return left + 140;
    }

    private int barW() {
        return W - 140 - 46;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        UiTheme.frame(g, left, top, W, h);
        UiTheme.title(g, font, left, top, W, title);
        UiTheme.display(g, left + 6, top + 19, W - 12, rows.size() * ROW + 6);
        int hovered = -1;
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            int y = rowY(i);
            if (mouseX >= left + 6 && mouseX < left + W - 6 && mouseY >= y && mouseY < y + ROW) hovered = i;
            if (i == 8) g.fill(left + 10, y - 2, left + W - 10, y - 1, UiTheme.TEAL_DIM);       // music options below
            g.drawString(font, Component.translatable("audio.starhaven." + r.key()), left + 12, y + 3,
                hovered == i ? UiTheme.CYAN : UiTheme.TEXT, false);
            float v = r.get().get();
            if (r.toggle()) {
                boolean on = v > 0.5f;
                int cx = barX();
                g.fill(cx, y + 2, cx + 34, y + 12, on ? UiTheme.TEAL : UiTheme.FRAME_DARK);
                Component t = Component.translatable(on ? "options.on" : "options.off");
                g.drawString(font, t, cx + 17 - font.width(t) / 2, y + 3, 0xFFFFFFFF, false);
            } else {
                UiTheme.bar(g, barX(), y + 3, barW(), 8, v, r.key().equals("vacuum_filter") ? UiTheme.CYAN : UiTheme.TEAL);
                g.drawString(font, Math.round(v * 100) + "%", barX() + barW() + 6, y + 3, UiTheme.TEXT_DIM, false);
            }
        }
        int ty = top + 22 + rows.size() * ROW + 6;
        Component help = Component.translatable(hovered < 0 ? "audio.starhaven.help" : "audio.starhaven." + rows.get(hovered).key() + ".desc");
        UiTheme.paragraph(g, font, help, left + 8, ty, W - 80, UiTheme.TEXT_DARK);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            int y = rowY(i);
            if (my < y || my >= y + ROW) continue;
            if (r.toggle() && mx >= barX() && mx < barX() + 34) {
                r.set().accept(r.get().get() > 0.5f ? 0f : 1f);
                return true;
            }
            if (!r.toggle() && mx >= barX() - 2 && mx <= barX() + barW() + 2) {
                dragging = i;
                setFrom(r, mx);
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging >= 0) {
            setFrom(rows.get(dragging), mx);
            return true;
        }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = -1;
        return super.mouseReleased(mx, my, button);
    }

    private void setFrom(Row r, double mx) {
        float v = (float) Mth.clamp((mx - barX()) / barW(), 0, 1);
        r.set().accept(Math.round(v * 20) / 20f);                                   // 5 % steps
    }

    @Override
    public void onClose() {
        AudioSettings.save();
        AudioLog.log("settings saved");
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** A small button in the Starhaven look (white frame, teal when hovered). */
    public static class ThemedButton extends AbstractButton {
        private final Runnable action;

        public ThemedButton(int x, int y, int w, int h, Component label, Runnable action) {
            super(x, y, w, h, label);
            this.action = action;
        }

        @Override
        public void onPress() {
            action.run();
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            g.fill(getX(), getY(), getX() + width, getY() + height, UiTheme.FRAME_DARK);
            g.fill(getX(), getY(), getX() + width - 1, getY() + height - 1, isHoveredOrFocused() ? UiTheme.TEAL : UiTheme.FRAME_SHADE);
            var font = net.minecraft.client.Minecraft.getInstance().font;
            g.drawString(font, getMessage(), getX() + (width - font.width(getMessage())) / 2, getY() + (height - 8) / 2,
                isHoveredOrFocused() ? 0xFFFFFFFF : UiTheme.TEXT_DARK, false);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) {
            out.add(NarratedElementType.TITLE, getMessage());
        }
    }
}
