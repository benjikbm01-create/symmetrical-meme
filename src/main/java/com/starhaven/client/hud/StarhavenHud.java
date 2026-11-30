package com.starhaven.client.hud;

import com.starhaven.client.ClientState;
import com.starhaven.client.UiTheme;
import com.starhaven.discovery.Discovery;
import com.starhaven.item.ScannerItem;
import com.starhaven.registry.ModAttachments;
import com.starhaven.registry.ModItems;
import com.starhaven.survival.Breathing;
import com.starhaven.survival.Oxygen;
import com.starhaven.world.Planets;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.Optional;

/** Everything Starhaven draws over the game: oxygen, hints, scanning, transit and building guidance. */
public final class StarhavenHud {

    private static final int HINT_TICKS = 220;

    private StarhavenHud() {}

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.options.hideGui) return;
        long time = mc.level.getGameTime();
        if (ClientState.inTransit(time)) {
            transit(g, mc, time, delta.getGameTimeDeltaPartialTick(true));
            return;
        }
        oxygen(g, mc, player, time);
        scanner(g, mc, player);
        BuilderHud.render(g, mc, player);
        hint(g, mc, time);
    }

    // ------------------------------------------------------------------ oxygen

    private static void oxygen(GuiGraphics g, Minecraft mc, LocalPlayer player, long time) {
        boolean suit = Oxygen.wearsFullSuit(player);
        Breathing.Air air = ClientState.air;
        int total = Oxygen.total(player);
        int capacity = Oxygen.totalCapacity(player);
        boolean show = air != Breathing.Air.ATMOSPHERE || (capacity > 0 && total < capacity) || !Planets.breathable(player.level());
        if (!show || player.isCreative() || player.isSpectator()) return;
        Font font = mc.font;
        int w = 96;
        int x = g.guiWidth() / 2 + 98;
        int y = g.guiHeight() - 22;
        if (x + w > g.guiWidth() - 2) x = g.guiWidth() - w - 2;

        Component label;
        int labelColor;
        switch (air) {
            case HABITAT -> { label = Component.translatable("hud.starhaven.air.habitat"); labelColor = UiTheme.GO; }
            case COCKPIT -> { label = Component.translatable("hud.starhaven.air.cockpit"); labelColor = UiTheme.GO; }
            case ATMOSPHERE -> { label = Component.translatable("hud.starhaven.air.atmosphere"); labelColor = UiTheme.GO; }
            default -> { label = Component.translatable("hud.starhaven.air.vacuum"); labelColor = UiTheme.ORANGE; }
        }
        g.drawString(font, label, x, y - 11, labelColor, true);

        if (!suit && air == Breathing.Air.VACUUM) {
            boolean blink = (time / 10) % 2 == 0;
            g.fill(x - 2, y - 2, x + w + 2, y + 11, 0xC0300808);
            g.drawString(font, Component.translatable("hud.starhaven.no_suit"), x + 2, y + 1, blink ? UiTheme.NO_GO : 0xFFFFFFFF, false);
            return;
        }
        double fill = capacity == 0 ? 0 : total / (double) capacity;
        int seconds = (total + 19) / 20;
        int color = seconds > 30 ? 0xFF5BC8F5 : seconds > 10 ? UiTheme.ORANGE : ((time / 6) % 2 == 0 ? UiTheme.NO_GO : 0xFF7A1C14);
        g.fill(x - 2, y - 2, x + w + 2, y + 11, 0xA0081420);
        UiTheme.bar(g, x, y, w, 9, fill, color);
        Component text = Component.translatable("hud.starhaven.oxygen", seconds);
        g.drawString(font, text, x + (w - font.width(text)) / 2, y + 1, 0xFFFFFFFF, true);
    }

    // ------------------------------------------------------------------ scanner

    private static void scanner(GuiGraphics g, Minecraft mc, LocalPlayer player) {
        if (!player.isUsingItem() || !player.getUseItem().is(ModItems.SCANNER)) return;
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 2;
        Optional<Discovery> target = ScannerItem.target(player);
        Font font = mc.font;
        if (target.isEmpty()) {
            Component c = Component.translatable("hud.starhaven.scan_nothing");
            g.drawString(font, c, cx - font.width(c) / 2, cy + 14, UiTheme.TEXT_DIM, true);
            return;
        }
        Discovery d = target.get();
        boolean known = player.getAttachedOrCreate(ModAttachments.PLAYER).hasDiscovered(d.id());
        int used = player.getTicksUsingItem();
        double progress = Mth.clamp(used / (double) ScannerItem.SCAN_TICKS, 0, 1);
        int w = 80;
        UiTheme.bar(g, cx - w / 2, cy + 12, w, 6, progress, known ? UiTheme.TEAL_DIM : UiTheme.CYAN);
        Component c = known ? Component.translatable("hud.starhaven.scan_known", d.title())
            : Component.translatable("hud.starhaven.scanning", d.title(), (int) (progress * 100));
        g.drawString(font, c, cx - font.width(c) / 2, cy + 22, known ? UiTheme.TEXT_DIM : UiTheme.CYAN, true);
    }

    // ------------------------------------------------------------------ hints

    private static void hint(GuiGraphics g, Minecraft mc, long time) {
        if (ClientState.currentHint == null || time - ClientState.hintShownAt > HINT_TICKS || time < ClientState.hintShownAt) {
            ClientState.currentHint = ClientState.hints.poll();
            ClientState.hintShownAt = time;
            if (ClientState.currentHint == null) return;
        }
        Font font = mc.font;
        String id = ClientState.currentHint;
        int w = 190;
        int x = g.guiWidth() - w - 6;
        int y = 6;
        Component title = Component.translatable("hint.starhaven." + id + ".title");
        Component text = Component.translatable("hint.starhaven." + id + ".text");
        int lines = font.split(text, w - 12).size();
        int h = 22 + lines * 10;
        long age = time - ClientState.hintShownAt;
        int slide = age < 6 ? (int) ((6 - age) * 30) : age > HINT_TICKS - 6 ? (int) ((age - (HINT_TICKS - 6)) * 30) : 0;
        x += slide;
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFFFFFFFF);
        g.fill(x, y, x + w, y + h, 0xE6102030);
        g.fill(x, y, x + 3, y + h, UiTheme.TEAL);
        g.drawString(font, title, x + 8, y + 5, UiTheme.CYAN, false);
        UiTheme.paragraph(g, font, text, x + 8, y + 17, w - 12, UiTheme.TEXT);
    }

    // ------------------------------------------------------------------ transit

    private static void transit(GuiGraphics g, Minecraft mc, long time, float partial) {
        int w = g.guiWidth(), h = g.guiHeight();
        double t = (time - ClientState.transitStart + partial);
        double fadeIn = Mth.clamp(t / 20.0, 0, 1);
        double fadeOut = Mth.clamp((ClientState.transitTicks - t) / 20.0, 0, 1);
        int alpha = (int) (255 * Math.min(fadeIn, fadeOut));
        g.fill(0, 0, w, h, (alpha << 24) | 0x02040A);
        if (alpha < 40) return;
        // Streaking stars.
        for (int i = 0; i < 140; i++) {
            long seed = i * 7919L;
            double sx = ((seed * 31) % 1000) / 1000.0;
            double sy = ((seed * 17 + 311) % 1000) / 1000.0;
            double speed = 0.3 + ((seed * 13) % 100) / 100.0;
            double px = (sx * w + t * speed * 6) % w;
            int py = (int) (sy * h);
            int len = (int) (2 + speed * 6);
            int a = (int) (alpha * (0.4 + 0.6 * speed / 1.3));
            g.fill((int) px, py, (int) px + len, py + 1, (a << 24) | 0xCFE8FF);
        }
        Font font = mc.font;
        Component dest = Component.translatable("planet.starhaven." + ClientState.transitPlanet);
        Component line = Component.translatable("hud.starhaven.transit", dest);
        g.drawCenteredString(font, line, w / 2, h / 2 - 20, (alpha << 24) | 0xE9F3F6);
        double progress = Mth.clamp(t / ClientState.transitTicks, 0, 1);
        int bw = 160;
        g.fill(w / 2 - bw / 2 - 1, h / 2 - 3, w / 2 + bw / 2 + 1, h / 2 + 4, (alpha << 24) | 0x2A3A4A);
        g.fill(w / 2 - bw / 2, h / 2 - 2, w / 2 - bw / 2 + (int) (bw * progress), h / 2 + 3, (alpha << 24) | 0x2FC4B6);
        Component sub = Component.translatable("hud.starhaven.transit_sub");
        g.drawCenteredString(font, sub, w / 2, h / 2 + 12, (alpha << 24) | 0x92A9B8);
    }
}
