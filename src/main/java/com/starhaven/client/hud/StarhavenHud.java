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
            // a long journey only shows a compact panel: the rest of the HUD (air, supply) stays visible
            if (!transit(g, mc, time, delta.getGameTimeDeltaPartialTick(true))) return;
        }
        flight(g, mc, player);
        oxygen(g, mc, player, time);
        hazards(g, mc, player, time);
        vessel(g, mc);
        waypoint(g, mc, player);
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
        int x = HudSlots.rightX();
        int y = HudSlots.takeRight(26) + 13;          // label line, then the bar

        Component label;
        int labelColor;
        switch (air) {
            case HABITAT -> { label = Component.translatable("hud.starhaven.air.habitat"); labelColor = UiTheme.GO; }
            case COCKPIT -> { label = Component.translatable("hud.starhaven.air.cockpit"); labelColor = UiTheme.GO; }
            case VESSEL -> { label = Component.translatable("hud.starhaven.air.vessel"); labelColor = UiTheme.GO; }
            case ATMOSPHERE -> { label = Component.translatable("hud.starhaven.air.atmosphere"); labelColor = UiTheme.GO; }
            case VEHICLE -> { label = Component.translatable("hud.starhaven.air.vehicle"); labelColor = UiTheme.GO; }
            case SHELTER -> { label = Component.translatable("hud.starhaven.air.shelter"); labelColor = UiTheme.GO; }
            default -> {
                var dim = player.level().dimension();
                label = Component.translatable(com.starhaven.world.Planets.isMars(player.level()) && !com.starhaven.world.Planets.isOrbit(player.level())
                    ? "hud.starhaven.air.mars" : dim.equals(com.starhaven.world.Planets.VENUS_KEY) ? "hud.starhaven.air.venus"
                    : dim.equals(com.starhaven.world.Planets.TITAN_KEY) ? "hud.starhaven.air.titan" : "hud.starhaven.air.vacuum");
                labelColor = UiTheme.ORANGE;
            }
        }
        // inside a habitat that is not breathable (yet): say why, with its air level
        if (air != Breathing.Air.HABITAT && air != Breathing.Air.ATMOSPHERE && ClientState.habitatStatus > 0) {
            var st = com.starhaven.habitat.HabitatManager.Status.values()[Math.min(ClientState.habitatStatus - 1,
                com.starhaven.habitat.HabitatManager.Status.values().length - 1)];
            label = Component.translatable("hud.starhaven.air.habitat_state",
                Component.translatable("habitat.starhaven.status." + st.name().toLowerCase(java.util.Locale.ROOT)));
            labelColor = st == com.starhaven.habitat.HabitatManager.Status.PRESSURISING ? UiTheme.CYAN : UiTheme.ORANGE;
        }
        // the air supply you are breathing from (habitat, ship, vehicle, vessel, shelter): how much is left
        boolean habitatAir = air == Breathing.Air.HABITAT || ClientState.habitatStatus > 0;
        boolean hasSupply = ClientState.supply >= 0 && ClientState.supplyCapacity > 0 && air != Breathing.Air.ATMOSPHERE;
        if (hasSupply) {
            double sf = ClientState.supply / (double) ClientState.supplyCapacity;
            String amount = habitatAir ? Math.round(sf * 100) + "%" : Oxygen.time(ClientState.supply);
            label = label.copy().append(Component.literal(" · " + amount).withStyle(s -> s.withColor(sf < 0.1 ? UiTheme.ORANGE : UiTheme.CYAN)));
        }
        g.drawString(font, label, x, y - 11, labelColor, true);
        if (hasSupply) {
            double sf = ClientState.supply / (double) ClientState.supplyCapacity;
            g.fill(x, y - 3, x + w, y - 1, 0x80081420);
            g.fill(x, y - 3, x + (int) Math.round(w * Math.min(1, sf)), y - 1, sf < 0.1 ? UiTheme.ORANGE : 0xFF2FC4B6);
        }

        if (!suit && air == Breathing.Air.VACUUM) {
            boolean blink = (time / 10) % 2 == 0;
            g.fill(x - 2, y - 2, x + w + 2, y + 11, 0xC0300808);
            g.drawString(font, Component.translatable("hud.starhaven.no_suit"), x + 2, y + 1, blink ? UiTheme.NO_GO : 0xFFFFFFFF, false);
            return;
        }
        double fill = capacity == 0 ? 0 : total / (double) capacity;
        int color = total > 60 ? 0xFF5BC8F5 : total > 20 ? UiTheme.ORANGE : ((time / 6) % 2 == 0 ? UiTheme.NO_GO : 0xFF7A1C14);
        g.fill(x - 2, y - 1, x + w + 2, y + 11, 0xA0081420);
        UiTheme.bar(g, x, y, w, 9, fill, color);
        Component text = Component.translatable("hud.starhaven.oxygen", Oxygen.time(total));
        g.drawString(font, text, x + (w - font.width(text)) / 2, y + 1, 0xFFFFFFFF, true);
    }

    // ------------------------------------------------------------------ hazards, vessel, waypoint

    /** Contextual lines above the oxygen bar: crater cold, radiation, spacewalk controls, helmet lamp. */
    private static void hazards(GuiGraphics g, Minecraft mc, LocalPlayer player, long time) {
        if (player.isCreative() || player.isSpectator()) return;
        Font font = mc.font;
        int x = HudSlots.rightX();
        int f = ClientState.envFlags;
        int maxW = Math.max(HudSlots.RIGHT_W, g.guiWidth() - x - 3);
        // each line takes its own slot above the oxygen block, so nothing overlaps
        if ((f & 1) != 0) {
            g.drawString(font, UiTheme.fit(font, Component.translatable("hud.starhaven.cold").getString(), maxW), x, HudSlots.takeRight(10), 0xFF8FD3FF, true);
        }
        if ((f & 2) != 0 || ClientState.radiation > 0) {
            int dose = ClientState.radiation;
            int color = dose >= 300 ? ((time / 8) % 2 == 0 ? UiTheme.NO_GO : 0xFFFFFFFF) : dose >= 150 ? UiTheme.ORANGE : 0xFFE6E05A;
            g.drawString(font, UiTheme.fit(font, Component.translatable("hud.starhaven.radiation", dose * 100 / 300).getString(), maxW),
                x, HudSlots.takeRight(10), color, true);
        }
        if ((f & 4) != 0) {
            g.drawString(font, UiTheme.fit(font, Component.translatable("hud.starhaven.eva").getString(), maxW), x, HudSlots.takeRight(10), UiTheme.CYAN, true);
        }
        if ((f & 8) != 0) {
            g.drawString(font, UiTheme.fit(font, Component.translatable("hud.starhaven.lamp").getString(), maxW), x, HudSlots.takeRight(10), 0xFFFFF1C8, true);
        }
    }

    /** Aboard a vessel: where it is, its state, fuel, battery and hull. */
    private static void vessel(GuiGraphics g, Minecraft mc) {
        var v = ClientState.vessel;
        if (v == null) return;
        Font font = mc.font;
        int w = 150, x = 6, y = 6;
        g.fill(x - 1, y - 1, x + w + 1, y + 47, 0xFFFFFFFF);
        g.fill(x, y, x + w, y + 46, 0xE6102030);
        g.drawString(font, UiTheme.fit(font, v.getString("name"), w - 8), x + 4, y + 4, UiTheme.CYAN, false);
        String where = v.getString("dock").isEmpty() ? Component.translatable("planet.starhaven." + v.getString("planet")).getString() : v.getString("dock");
        Component state = Component.translatable("engineering.starhaven.state." + v.getString("state").toLowerCase());
        g.drawString(font, UiTheme.fit(font, where + " · " + state.getString(), w - 8), x + 4, y + 14, UiTheme.TEXT_DIM, false);
        int fuel = v.getInt("fuel"), cap = Math.max(1, v.getInt("capacity"));
        int e = v.getInt("energy"), ec = Math.max(1, v.getInt("energyCapacity"));
        UiTheme.bar(g, x + 4, y + 25, w - 8, 4, fuel / (double) cap, UiTheme.ORANGE);
        UiTheme.bar(g, x + 4, y + 31, w - 8, 4, e / (double) ec, 0xFF5BC8F5);
        UiTheme.bar(g, x + 4, y + 37, w - 8, 4, v.getInt("condition") / 100.0, v.getInt("condition") < 40 ? UiTheme.ORANGE : UiTheme.GO);
    }

    /** The telescope's target: distance and direction (on the Moon). */
    private static void waypoint(GuiGraphics g, Minecraft mc, LocalPlayer player) {
        net.minecraft.core.BlockPos wp = player.getAttached(ModAttachments.WAYPOINT);
        if (wp == null || !player.level().dimension().equals(Planets.MOON_KEY)) return;
        double dx = wp.getX() + 0.5 - player.getX(), dz = wp.getZ() + 0.5 - player.getZ();
        int dist = (int) Math.sqrt(dx * dx + dz * dz);
        if (dist < 12) return;
        double target = Math.toDegrees(Math.atan2(-dx, dz));
        double rel = Mth.wrapDegrees(target - player.getYRot());
        String arrow = Math.abs(rel) < 22.5 ? "↑" : Math.abs(rel) > 157.5 ? "↓" : rel > 0 ? (rel < 67.5 ? "↗" : rel < 112.5 ? "→" : "↘") : (rel > -67.5 ? "↖" : rel > -112.5 ? "←" : "↙");
        Component c = Component.translatable("hud.starhaven.waypoint", arrow, dist);
        g.drawString(mc.font, c, (g.guiWidth() - mc.font.width(c)) / 2, 4, UiTheme.CYAN, true);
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
            : Component.translatable("hud.starhaven.scanning", d.scanTitle(false), (int) (progress * 100));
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
        // top left: vanilla's toasts (advancements, recipes) stack on the right, the compass and storm banner sit in
        // the middle; on narrow screens the card goes below them
        int w = Math.min(190, g.guiWidth() / 2 - 104);
        int x = 6;
        int y = ClientState.vessel != null ? 58 : 6;
        if (w < 120) {
            w = Math.min(190, g.guiWidth() - 12);
            y += 44;
            // Stage 7H: a storm banner and an environmental-event banner together reach lower
            if (com.starhaven.client.habitat.HabitatClient.bannerShown() && com.starhaven.mars.ClientWeatherView.phase() != 0) y += 15;
        }
        Component title = Component.translatable("hint.starhaven." + id + ".title");
        Component text = Component.translatable("hint.starhaven." + id + ".text");
        int lines = font.split(text, w - 12).size();
        int h = 22 + lines * 10;
        long age = time - ClientState.hintShownAt;
        int slide = age < 6 ? (int) ((6 - age) * 30) : age > HINT_TICKS - 6 ? (int) ((age - (HINT_TICKS - 6)) * 30) : 0;
        x -= slide;                                           // slides in from the left edge
        g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFFFFFFFF);
        g.fill(x, y, x + w, y + h, 0xE6102030);
        g.fill(x, y, x + 3, y + h, UiTheme.TEAL);
        g.drawString(font, title, x + 8, y + 5, UiTheme.CYAN, false);
        UiTheme.paragraph(g, font, text, x + 8, y + 17, w - 12, UiTheme.TEXT);
    }

    // ------------------------------------------------------------------ transit

    /**
     * The pilot's ship panel (Stage 7K): "G: ground maneuver" when landed; the launch countdown with its abort key,
     * ignition and lift-off; while ground maneuvering the height, the area used, the fuel, the keys and why the last
     * move was refused; "setting down" during a set-down.
     */
    private static void flight(GuiGraphics g, Minecraft mc, LocalPlayer player) {
        if (!(player.getVehicle() instanceof com.starhaven.ship.SkylarkEntity ship) || ship.getFirstPassenger() != player) return;
        if (mc.screen != null) return;
        var st = ship.state();
        Font font = mc.font;
        int x = 6, y = g.guiHeight() / 2 - 30;
        Component key = com.starhaven.client.StarhavenClient.TAKEOFF.getTranslatedKeyMessage();
        int t = ship.stateTicks();
        java.util.List<Component> lines = new java.util.ArrayList<>();
        int head = UiTheme.CYAN;
        switch (st) {
            case LANDED -> lines.add(Component.translatable("hud.starhaven.flight_ready", key));
            case COUNTDOWN -> {
                int left = Math.max(0, (com.starhaven.ship.SkylarkEntity.COUNTDOWN_TICKS - t + 19) / 20);
                lines.add(Component.translatable("hud.starhaven.countdown", left));
                lines.add(Component.translatable("hud.starhaven.countdown_abort", key));
                head = UiTheme.ORANGE;
            }
            case LAUNCHING -> {
                if (t > com.starhaven.ship.SkylarkEntity.HOLD_TICKS + 60) return;
                lines.add(Component.translatable(t < com.starhaven.ship.SkylarkEntity.HOLD_TICKS ? "hud.starhaven.ignition" : "hud.starhaven.liftoff"));
                head = UiTheme.ORANGE;
            }
            case DESCENDING -> lines.add(Component.translatable("hud.starhaven.flight_descending"));
            case MANEUVER -> {
                double ground = com.starhaven.ship.Maneuvering.groundBelow(mc.level, ship.getX(), ship.getZ(), ship.getY() + 0.5);
                String height = Double.isFinite(ground) ? String.format(java.util.Locale.ROOT, "%.1f", Math.max(0, ship.getY() - ground)) : "-";
                var anchor = ship.maneuverAnchor();
                double dx = ship.getX() - (anchor.getX() + 0.5), dz = ship.getZ() - (anchor.getZ() + 0.5);
                int used = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
                int cap = Math.max(1, ship.stats().fuelCapacity());
                lines.add(Component.translatable("hud.starhaven.maneuver"));
                lines.add(Component.translatable("hud.starhaven.maneuver_stats", height, used, com.starhaven.ship.Maneuvering.RADIUS, ship.fuel(), cap));
                lines.add(Component.translatable("hud.starhaven.maneuver_keys", mc.options.keyUp.getTranslatedKeyMessage(),
                    mc.options.keyDown.getTranslatedKeyMessage(), mc.options.keyLeft.getTranslatedKeyMessage(),
                    mc.options.keyRight.getTranslatedKeyMessage(), mc.options.keySprint.getTranslatedKeyMessage()));
                lines.add(Component.translatable("hud.starhaven.maneuver_setdown", key));
                var limit = ship.maneuverLimit();
                if (limit != com.starhaven.ship.Maneuvering.Limit.NONE) {
                    lines.add(Component.translatable("hud.starhaven.maneuver_limit." + limit.name().toLowerCase(java.util.Locale.ROOT)));
                }
            }
            default -> { }
        }
        if (lines.isEmpty()) return;
        int w = 0;
        for (Component c : lines) w = Math.max(w, font.width(c));
        int h = lines.size() * 11;
        g.fill(x - 2, y - 2, x + w + 4, y + h, 0x90081420);
        g.fill(x - 2, y - 2, x, y + h, st == com.starhaven.ship.SkylarkEntity.State.LANDED ? UiTheme.TEAL : head);
        int cap = Math.max(1, ship.stats().fuelCapacity());
        for (int i = 0; i < lines.size(); i++) {
            int colour = i == 0 ? head : UiTheme.TEXT;
            if (st == com.starhaven.ship.SkylarkEntity.State.MANEUVER && i == 1 && ship.fuel() < cap / 10) colour = UiTheme.ORANGE;
            if (st == com.starhaven.ship.SkylarkEntity.State.MANEUVER && i == 4) colour = UiTheme.ORANGE;
            g.drawString(font, lines.get(i), x + 2, y + i * 11, colour, false);
        }
    }

    /** Returns true when only the compact journey panel was drawn (the rest of the HUD may draw too). */
    private static boolean transit(GuiGraphics g, Minecraft mc, long time, float partial) {
        int w = g.guiWidth(), h = g.guiHeight();
        double t = (time - ClientState.transitStart + partial);
        if (ClientState.transitTicks > 200 && t > 30) {
            // Stage 5: a long journey is spent aboard, looking out at space: only a compact panel shows the progress.
            double progress = Mth.clamp(t / ClientState.transitTicks, 0, 1);
            int left = (int) Math.max(0, Math.round((ClientState.transitTicks - t) / 20.0));
            String eta = left >= 60 ? (left / 60) + " min " + (left % 60) + " s" : left + " s";
            Component dest = Component.translatable("hud.starhaven.transit", Component.translatable("planet.starhaven." + ClientState.transitPlanet));
            Component line = Component.translatable("hud.starhaven.transit_eta", dest, eta);
            Font font = mc.font;
            int pw = Math.max(170, font.width(line) + 16), px = w / 2 - pw / 2, py = 4;
            g.fill(px, py, px + pw, py + 22, 0xC0081420);
            g.fill(px, py, px + 2, py + 22, UiTheme.TEAL);
            g.drawCenteredString(font, line, w / 2, py + 3, 0xFFE9F3F6);
            g.fill(px + 8, py + 15, px + pw - 8, py + 18, 0xFF2A3A4A);
            g.fill(px + 8, py + 15, px + 8 + (int) ((pw - 16) * progress), py + 18, 0xFF2FC4B6);
            return true;
        }
        double fadeIn = Mth.clamp(t / 20.0, 0, 1);
        double fadeOut = Mth.clamp((ClientState.transitTicks - t) / 20.0, 0, 1);
        int alpha = (int) (255 * Math.min(fadeIn, fadeOut));
        g.fill(0, 0, w, h, (alpha << 24) | 0x02040A);
        if (alpha < 40) return false;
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
        return false;
    }
}
