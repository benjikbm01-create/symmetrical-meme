package com.starhaven.client.hud;

import com.starhaven.client.ClientState;
import com.starhaven.client.settings.ClientSettings;
import com.starhaven.client.stage3.Stage3Client;
import com.starhaven.client.ui.TextAudit;
import com.starhaven.discovery.Discovery;
import com.starhaven.habitat.HabitatBuilder;
import com.starhaven.habitat.ModuleType;
import com.starhaven.item.HabitatBuilderItem;
import com.starhaven.item.ScannerItem;
import com.starhaven.mars.ClientWeatherView;
import com.starhaven.registry.ModAttachments;
import com.starhaven.registry.ModItems;
import com.starhaven.survival.Breathing;
import com.starhaven.explore.Jetpack;
import com.starhaven.survival.Oxygen;
import com.starhaven.explore.ResourceDetectorItem;
import com.starhaven.vehicle.VehicleEntity;
import com.starhaven.vehicle.VehicleUpgrade;
import com.starhaven.world.Planets;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Stage 7 HUD: every Starhaven read-out as one element on a dark plate (readable over any world, icon + word, numbers
 * written beside their gauges), placed on "auto" by {@link HudSlots} or where the player pinned it in the HUD editor,
 * at the size they chose, or hidden. The oxygen element shows the real time left at the rate you breathe now (the
 * rate the server's warnings use). With "reduced motion" warnings stop blinking, the hint card does not slide, and the
 * journey overlay's stars do not streak.
 */
public final class Hud {

    private static final int HINT_TICKS = 220;
    private static final String K = "screen.starhaven.ui.hud.";

    /** One frame's facts. */
    public record Ctx(Minecraft mc, LocalPlayer player, Font font, long time, float partial, int width, int height) {}

    public record Size(int w, int h) {}

    /** An element: its size now (null: nothing to show), and how it draws at (0, 0). */
    public interface Part {
        @Nullable
        Size size(Ctx c, boolean preview);

        void draw(GuiGraphics g, Ctx c, int w, int h, boolean preview);
    }

    private Hud() {}

    private static boolean reduced() {
        return ClientSettings.reducedMotion();
    }

    private static boolean blink(long time, int period) {
        return reduced() || (time / period) % 2 == 0;
    }

    // ------------------------------------------------------------------ the frame

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.options.hideGui) return;
        if (mc.screen instanceof com.starhaven.client.settings.HudEditorScreen) return;   // the editor draws its own preview
        boolean audit = TextAudit.enabled && mc.screen == null;
        if (audit) TextAudit.beginFrame();
        try {
            Ctx c = new Ctx(mc, player, mc.font, mc.level.getGameTime(), delta.getGameTimeDeltaPartialTick(true), g.guiWidth(), g.guiHeight());
            HudSlots.begin(c.width(), c.height(), bossBarsBottom(mc, c.height()));
            if (ClientState.inTransit(c.time()) && transitOverlay(g, c)) return;
            for (HudElement e : HudElement.values()) place(g, c, e, false);
        } finally {
            if (audit) TextAudit.endFrame();
        }
    }

    /** Below the vanilla boss bars (12 px down, 19 px each, no further than a third of the screen), or 0 without any. */
    static int bossBarsBottom(Minecraft mc, int guiHeight) {
        int n = ((com.starhaven.mixin.client.BossHealthOverlayAccessor) mc.gui.getBossOverlay()).starhaven$events().size();
        if (n == 0) return 0;
        int y = 12, shown = 0;
        while (shown < n) {
            shown++;
            y += 19;
            if (y >= guiHeight / 3) break;
        }
        return y - 5;
    }

    /** Where an element goes this frame (x, y, scale), or null when it shows nothing / is hidden. */
    @Nullable
    public static int[] place(GuiGraphics g, Ctx c, HudElement e, boolean preview) {
        ClientSettings.HudPlace pl = ClientSettings.hud(e.id());
        if (!pl.visible() && !preview) return null;
        Part part = part(e);
        Size s = part.size(c, preview);
        if (s == null) return null;
        float scale = pl.scale();
        int sw = Math.round(s.w() * scale), sh = Math.round(s.h() * scale);
        int x, y;
        if (pl.custom()) {
            x = Math.round(pl.fx() * Math.max(0, c.width() - sw));
            y = Math.round(pl.fy() * Math.max(0, c.height() - sh));
        } else {
            switch (e.zone) {
                case RIGHT -> {
                    x = Math.min(HudSlots.rightX(), c.width() - sw - 2);
                    y = HudSlots.takeRight(sh + 3);
                }
                case LEFT -> {
                    x = HudSlots.leftX();
                    y = HudSlots.takeLeft(sh + 3);
                }
                case TOP_LEFT -> {
                    x = 4;
                    y = HudSlots.takeTopLeft(sh + 4);
                }
                case MID_LEFT -> {
                    x = 4;
                    y = c.height() / 2 - sh / 2;
                }
                case TOP -> {
                    x = (c.width() - sw) / 2;
                    y = HudSlots.takeTop(sh + 3);
                }
                default -> {
                    x = (c.width() - sw) / 2;
                    y = HudSlots.takeCenter(sh + 3);
                }
            }
        }
        // the hint card no longer slides in: in the top centre a moving card would cross the compass and banners
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1);
        part.draw(g, c, s.w(), s.h(), preview);
        g.pose().popPose();
        return new int[]{x, y, sw, sh};
    }

    public static Part part(HudElement e) {
        return switch (e) {
            case OXYGEN -> OXYGEN;
            case HAZARDS -> HAZARDS;
            case JETPACK -> JETPACK;
            case VEHICLE -> VEHICLE;
            case VESSEL -> VESSEL;
            case HINTS -> HINTS;
            case FLIGHT -> FLIGHT;
            case COMPASS -> COMPASS;
            case TRANSIT -> TRANSIT;
            case STORM -> STORM;
            case EVENT -> EVENT;
            case WAYPOINT -> WAYPOINT;
            case BUILDER -> BUILDER;
            case SCANNER -> SCANNER;
            case DETECTOR -> DETECTOR;
        };
    }

    // ------------------------------------------------------------------ oxygen

    private static final int OXY_W = 116;

    private record Air(Component label, int colour, boolean hasSupply, double supply, String supplyText) {}

    private static Air air(Ctx c) {
        LocalPlayer player = c.player();
        Breathing.Air air = ClientState.air;
        Component label;
        int colour = HudDraw.good();
        switch (air) {
            case HABITAT -> label = Component.translatable("hud.starhaven.air.habitat");
            case COCKPIT -> label = Component.translatable("hud.starhaven.air.cockpit");
            case VESSEL -> label = Component.translatable("hud.starhaven.air.vessel");
            case ATMOSPHERE -> label = Component.translatable("hud.starhaven.air.atmosphere");
            case VEHICLE -> label = Component.translatable("hud.starhaven.air.vehicle");
            case SHELTER -> label = Component.translatable("hud.starhaven.air.shelter");
            default -> {
                var dim = player.level().dimension();
                label = Component.translatable(Planets.isMars(player.level()) && !Planets.isOrbit(player.level()) ? "hud.starhaven.air.mars"
                    : dim.equals(Planets.VENUS_KEY) ? "hud.starhaven.air.venus" : dim.equals(Planets.TITAN_KEY) ? "hud.starhaven.air.titan"
                    : "hud.starhaven.air.vacuum");
                colour = HudDraw.warn();
            }
        }
        if (air != Breathing.Air.HABITAT && air != Breathing.Air.ATMOSPHERE && ClientState.habitatStatus > 0) {
            var st = com.starhaven.habitat.HabitatManager.Status.values()[Math.min(ClientState.habitatStatus - 1,
                com.starhaven.habitat.HabitatManager.Status.values().length - 1)];
            label = Component.translatable("hud.starhaven.air.habitat_state",
                Component.translatable("habitat.starhaven.status." + st.name().toLowerCase(Locale.ROOT)));
            colour = st == com.starhaven.habitat.HabitatManager.Status.PRESSURISING ? HudDraw.accent() : HudDraw.warn();
        }
        boolean habitatAir = air == Breathing.Air.HABITAT || ClientState.habitatStatus > 0;
        boolean hasSupply = ClientState.supply >= 0 && ClientState.supplyCapacity > 0 && air != Breathing.Air.ATMOSPHERE;
        double sf = hasSupply ? ClientState.supply / (double) ClientState.supplyCapacity : 0;
        String amount = !hasSupply ? "" : habitatAir ? Math.round(sf * 100) + "%" : Oxygen.time(ClientState.supply);
        return new Air(label, colour, hasSupply, sf, amount);
    }

    private static boolean oxygenShown(Ctx c) {
        LocalPlayer p = c.player();
        if (p.isCreative() || p.isSpectator()) return false;
        int total = Oxygen.total(p), cap = Oxygen.totalCapacity(p);
        return ClientState.air != Breathing.Air.ATMOSPHERE || (cap > 0 && total < cap) || !Planets.breathable(p.level());
    }

    private static final Part OXYGEN = new Part() {
        @Override
        public Size size(Ctx c, boolean preview) {
            if (!preview && !oxygenShown(c)) return null;
            Air a = air(c);
            int lines = HudDraw.lines(c.font(), a.label(), OXY_W - 16);
            int h = 4 + lines * HudDraw.LINE + 12 + (a.hasSupply() ? 7 : 0) + (ClientState.breathingRate > 1.01 ? HudDraw.LINE : 0) + 2;
            return new Size(OXY_W, h);
        }

        @Override
        public void draw(GuiGraphics g, Ctx c, int w, int h, boolean preview) {
            LocalPlayer p = c.player();
            Air a = air(c);
            int total = Oxygen.total(p), cap = Oxygen.totalCapacity(p);
            int left = ClientState.secondsLeft(total);
            boolean noSuit = !Oxygen.wearsFullSuit(p) && ClientState.air == Breathing.Air.VACUUM && !preview;
            int barColour = left > 60 ? 0xFF5BC8F5 : left > 20 ? com.starhaven.client.ui.UiColors.warn()
                : blink(c.time(), 6) ? com.starhaven.client.ui.UiColors.bad() : 0xFF7A1C14;
            HudDraw.plate(g, 0, 0, w, h, noSuit ? com.starhaven.client.ui.UiColors.bad() : barColour);
            HudDraw.icon(g, "air", 5, 4, a.colour());
            int y = 3 + HudDraw.para(g, c.font(), a.label(), 15, 3, w - 18, a.colour());
            if (a.hasSupply()) {
                HudDraw.bar(g, 15, y + 1, w - 18 - c.font().width(a.supplyText()) - 4, 4, a.supply(), a.supply() < 0.1 ? com.starhaven.client.ui.UiColors.warn()
                    : com.starhaven.client.ui.UiColors.TEAL);
                HudDraw.line(g, c.font(), Component.literal(a.supplyText()), w - 3 - c.font().width(a.supplyText()), y - 2, c.font().width(a.supplyText()),
                    HudDraw.accent());
                y += 7;
            }
            y += 1;
            if (noSuit) {
                HudDraw.icon(g, "warning", 5, y + 1, HudDraw.bad());
                HudDraw.line(g, c.font(), Component.translatable("hud.starhaven.no_suit"), 15, y, w - 18, blink(c.time(), 10) ? HudDraw.bad() : HudDraw.text());
                return;
            }
            String time = Oxygen.time(left);
            int tw = c.font().width(time);
            HudDraw.icon(g, "o2", 5, y + 1, 0xFF5BC8F5);
            HudDraw.bar(g, 15, y + 1, w - 18 - tw - 4, 8, cap == 0 ? 0 : total / (double) cap, barColour);
            HudDraw.line(g, c.font(), Component.literal(time), w - 3 - tw, y, tw, left > 20 ? HudDraw.text() : HudDraw.bad());
            y += 12;
            if (ClientState.breathingRate > 1.01) {
                HudDraw.line(g, c.font(), Component.translatable(K + "rate", String.format(Locale.ROOT, "%.1f", ClientState.breathingRate)), 15, y - 1,
                    w - 18, HudDraw.warn());
            }
        }
    };

    // ------------------------------------------------------------------ hazards

    private static List<Object[]> hazardLines(Ctx c, boolean preview) {
        List<Object[]> out = new ArrayList<>();
        LocalPlayer p = c.player();
        if (p.isCreative() || p.isSpectator()) return out;
        int f = ClientState.envFlags;
        if ((f & 1) != 0 || preview) out.add(new Object[]{"snow", Component.translatable("hud.starhaven.cold"), 0xFF8FD3FF});
        if ((f & 2) != 0 || ClientState.radiation > 0 || preview) {
            int dose = ClientState.radiation;
            int colour = dose >= 300 ? (blink(c.time(), 8) ? HudDraw.bad() : HudDraw.text()) : dose >= 150 ? HudDraw.warn() : 0xFFE6E05A;
            out.add(new Object[]{"warning", Component.translatable("hud.starhaven.radiation", dose * 100 / 300), colour});
        }
        if ((f & 4) != 0) out.add(new Object[]{"person", Component.translatable("hud.starhaven.eva"), HudDraw.accent()});
        if ((f & 8) != 0) out.add(new Object[]{"sun", Component.translatable("hud.starhaven.lamp"), 0xFFFFF1C8});
        return out;
    }

    private static final Part HAZARDS = new Part() {
        @Override
        public Size size(Ctx c, boolean preview) {
            List<Object[]> lines = hazardLines(c, preview);
            if (lines.isEmpty()) return null;
            int n = 0;
            for (Object[] l : lines) n += HudDraw.lines(c.font(), (Component) l[1], OXY_W - 18);
            return new Size(OXY_W, n * HudDraw.LINE + 6);
        }

        @Override
        public void draw(GuiGraphics g, Ctx c, int w, int h, boolean preview) {
            HudDraw.plate(g, 0, 0, w, h, com.starhaven.client.ui.UiColors.warn());
            int y = 3;
            for (Object[] l : hazardLines(c, preview)) {
                HudDraw.icon(g, (String) l[0], 5, y + 1, (Integer) l[2]);
                y += HudDraw.para(g, c.font(), (Component) l[1], 15, y, w - 18, (Integer) l[2]);
            }
        }
    };

    // ------------------------------------------------------------------ jetpack

    private static final Part JETPACK = new Part() {
        @Override
        public Size size(Ctx c, boolean preview) {
            if (!preview) {
                if (!Jetpack.worn(c.player())) return null;
                int fuel = Jetpack.fuel(c.player());
                if (fuel >= Jetpack.CAPACITY || c.player().onGround() && fuel > 0) return null;
            }
            return new Size(OXY_W, 26);
        }

        @Override
        public void draw(GuiGraphics g, Ctx c, int w, int h, boolean preview) {
            int fuel = preview ? Jetpack.CAPACITY / 2 : Jetpack.fuel(c.player());
            HudDraw.plate(g, 0, 0, w, h, com.starhaven.client.ui.UiColors.ORANGE);
            HudDraw.icon(g, "flame", 5, 4, com.starhaven.client.ui.UiColors.ORANGE);
            HudDraw.line(g, c.font(), Component.translatable("hud.starhaven.jetpack", fuel / 20), 15, 3, w - 18, HudDraw.text());
            HudDraw.bar(g, 15, 16, w - 18, 6, fuel / (double) Jetpack.CAPACITY, fuel < 100 ? com.starhaven.client.ui.UiColors.bad()
                : com.starhaven.client.ui.UiColors.ORANGE);
        }
    };

    // ------------------------------------------------------------------ vehicle (rover / exosuit / submersible)

    private static final Part VEHICLE = new Part() {
        @Nullable
        private VehicleEntity vehicle(Ctx c) {
            return c.player().getVehicle() instanceof VehicleEntity v ? v : null;
        }

        private Component keys(VehicleEntity v) {
            return Component.translatable(v.kind() == 0 ? "hud.starhaven.rover_keys" : v.kind() == 2 ? "hud.starhaven.submersible_keys"
                : v.has(VehicleUpgrade.JUMP_JETS) ? "hud.starhaven.exosuit_keys_jets" : "hud.starhaven.exosuit_keys");
        }

        @Override
        public Size size(Ctx c, boolean preview) {
            VehicleEntity v = vehicle(c);
            if (v == null && !preview) return null;
            int w = HudSlots.LEFT_W;
            int lines = HudDraw.lines(c.font(), v == null ? Component.translatable("hud.starhaven.rover_keys") : keys(v), w - 10);
            return new Size(w, 36 + lines * HudDraw.LINE + 2);
        }

        @Override
        public void draw(GuiGraphics g, Ctx c, int w, int h, boolean preview) {
            VehicleEntity v = vehicle(c);
            double fill = v == null ? 0.7 : v.energy() / (double) Math.max(1, v.capacity());
            boolean charging = v != null && v.charging();
            HudDraw.plate(g, 0, 0, w, h, 0xFF5BC8F5);
            Component name = v == null ? Component.translatable(K + "element.vehicle") : v.getDisplayName();
            HudDraw.line(g, c.font(), name, 6, 3, w - 9, HudDraw.accent());
            HudDraw.icon(g, "battery", 6, 15, 0xFF5BC8F5);
            HudDraw.bar(g, 16, 15, w - 20, 7, fill, fill < 0.1 ? com.starhaven.client.ui.UiColors.bad() : 0xFF5BC8F5);
            Component line = charging ? Component.translatable("hud.starhaven.vehicle_charging", (int) (fill * 100))
                : v != null && v.energy() == 0 ? Component.translatable("hud.starhaven.vehicle_flat")
                : Component.translatable("hud.starhaven.vehicle_battery", (int) (fill * 100));
            HudDraw.line(g, c.font(), line, 6, 24, w - 9, charging ? HudDraw.good() : v != null && v.energy() == 0 ? HudDraw.bad() : HudDraw.text());
            Component keys = v == null ? Component.translatable("hud.starhaven.rover_keys") : keys(v);
            HudDraw.para(g, c.font(), keys, 6, 36, w - 10, HudDraw.dim());
        }
    };

    // ------------------------------------------------------------------ vessel (aboard a Wayfarer / Odyssey)

    private static final Part VESSEL = new Part() {
        @Override
        public Size size(Ctx c, boolean preview) {
            if (ClientState.vessel == null && !preview) return null;
            return new Size(160, 56);
        }

        @Override
        public void draw(GuiGraphics g, Ctx c, int w, int h, boolean preview) {
            CompoundTag v = ClientState.vessel != null ? ClientState.vessel : sampleVessel();
            HudDraw.plate(g, 0, 0, w, h, com.starhaven.client.ui.UiColors.TEAL);
            HudDraw.line(g, c.font(), Component.literal(v.getString("name").isEmpty() ? "—" : v.getString("name")), 6, 3, w - 9, HudDraw.accent());
            String where = v.getString("dock").isEmpty() ? Component.translatable("planet.starhaven." + v.getString("planet")).getString() : v.getString("dock");
            Component state = Component.translatable("engineering.starhaven.state." + v.getString("state").toLowerCase(Locale.ROOT));
            Component sub = Component.literal(where + " · ").append(state);
            if (c.font().width(sub) > w - 9) sub = state;
            HudDraw.line(g, c.font(), sub, 6, 13, w - 9, HudDraw.dim());
            int fuel = v.getInt("fuel"), cap = Math.max(1, v.getInt("capacity"));
            int e = v.getInt("energy"), ec = Math.max(1, v.getInt("energyCapacity"));
            int cond = v.getInt("condition");
            gaugeLine(g, "fuel", 25, w, fuel / (double) cap, com.starhaven.client.ui.UiColors.ORANGE);
            gaugeLine(g, "battery", 35, w, e / (double) ec, 0xFF5BC8F5);
            gaugeLine(g, "hull", 45, w, cond / 100.0, cond < 40 ? com.starhaven.client.ui.UiColors.warn() : com.starhaven.client.ui.UiColors.good());
        }

        private CompoundTag sampleVessel() {
            CompoundTag t = new CompoundTag();
            t.putString("name", Component.translatable(K + "element.vessel").getString());
            t.putString("planet", "moon");
            t.putString("state", "landed");
            t.putInt("fuel", 2);
            t.putInt("capacity", 3);
            t.putInt("energy", 1);
            t.putInt("energyCapacity", 2);
            t.putInt("condition", 90);
            return t;
        }

        private void gaugeLine(GuiGraphics g, String icon, int y, int w, double fill, int colour) {
            HudDraw.icon(g, icon, 6, y, colour);
            HudDraw.bar(g, 17, y + 1, w - 21, 6, fill, colour);
        }
    };

    // ------------------------------------------------------------------ hints

    /** The hint card in the top centre: at most 220 wide (its text wraps inside), never wider than the screen allows. */
    private static int hintWidth(Ctx c) {
        return Math.max(120, Math.min(220, Math.min(c.width() - 16, c.width() / 2)));
    }

    private static final Part HINTS = new Part() {
        @Override
        public Size size(Ctx c, boolean preview) {
            long time = c.time();
            if (!preview && (ClientState.currentHint == null || time - ClientState.hintShownAt > HINT_TICKS || time < ClientState.hintShownAt)) {
                ClientState.currentHint = ClientState.hints.poll();
                ClientState.hintShownAt = time;
                if (ClientState.currentHint == null) return null;
            }
            String id = preview && ClientState.currentHint == null ? "vacuum" : ClientState.currentHint;
            int w = hintWidth(c);
            int lines = HudDraw.lines(c.font(), Component.translatable("hint.starhaven." + id + ".title"), w - 20)
                + HudDraw.lines(c.font(), Component.translatable("hint.starhaven." + id + ".text"), w - 12);
            return new Size(w, 8 + lines * HudDraw.LINE + 2);
        }

        @Override
        public void draw(GuiGraphics g, Ctx c, int w, int h, boolean preview) {
            String id = preview && ClientState.currentHint == null ? "vacuum" : ClientState.currentHint;
            HudDraw.plate(g, 0, 0, w, h, com.starhaven.client.ui.UiColors.TEAL);
            HudDraw.icon(g, "info", w - 11, 4, HudDraw.accent());
            int y = 4 + HudDraw.para(g, c.font(), Component.translatable("hint.starhaven." + id + ".title"), 7, 4, w - 20, HudDraw.accent());
            HudDraw.para(g, c.font(), Component.translatable("hint.starhaven." + id + ".text"), 7, y + 2, w - 12, HudDraw.text());
        }
    };

    // ------------------------------------------------------------------ the pilot's ship panel (Stage 7K)

    private static final Part FLIGHT = new Part() {
        @Nullable
        private Component[] lines(Ctx c, boolean preview) {
            if (!(c.player().getVehicle() instanceof com.starhaven.ship.SkylarkEntity ship) || ship.getFirstPassenger() != c.player()) {
                return preview ? new Component[]{Component.translatable("hud.starhaven.maneuver"),
                    Component.translatable("hud.starhaven.maneuver_stats", "2.5", 12, com.starhaven.ship.Maneuvering.RADIUS, 900, 1200),
                    Component.translatable("hud.starhaven.maneuver_setdown", com.starhaven.client.StarhavenClient.TAKEOFF.getTranslatedKeyMessage())} : null;
            }
            if (c.mc().screen != null && !preview) return null;
            // Stage 7K: "G: ground maneuver" when landed; the countdown with its abort key, ignition and lift-off; while
            // maneuvering the height, the area used, the fuel, the keys and why the last move was refused; setting down
            var st = ship.state();
            Component key = com.starhaven.client.StarhavenClient.TAKEOFF.getTranslatedKeyMessage();
            int t = ship.stateTicks();
            java.util.List<Component> lines = new java.util.ArrayList<>();
            switch (st) {
                case LANDED -> lines.add(Component.translatable("hud.starhaven.flight_ready", key));
                case COUNTDOWN -> {
                    int left = Math.max(0, (com.starhaven.ship.SkylarkEntity.COUNTDOWN_TICKS - t + 19) / 20);
                    lines.add(Component.translatable("hud.starhaven.countdown", left).withStyle(net.minecraft.ChatFormatting.GOLD));
                    lines.add(Component.translatable("hud.starhaven.countdown_abort", key));
                }
                case LAUNCHING -> {
                    if (t > com.starhaven.ship.SkylarkEntity.HOLD_TICKS + 60) return null;
                    lines.add(Component.translatable(t < com.starhaven.ship.SkylarkEntity.HOLD_TICKS ? "hud.starhaven.ignition" : "hud.starhaven.liftoff")
                        .withStyle(net.minecraft.ChatFormatting.GOLD));
                }
                case DESCENDING -> lines.add(Component.translatable("hud.starhaven.flight_descending"));
                case MANEUVER -> {
                    double ground = com.starhaven.ship.Maneuvering.groundBelow(c.mc().level, ship.getX(), ship.getZ(), ship.getY() + 0.5);
                    String height = Double.isFinite(ground) ? String.format(java.util.Locale.ROOT, "%.1f", Math.max(0, ship.getY() - ground)) : "-";
                    var anchor = ship.maneuverAnchor();
                    double dx = ship.getX() - (anchor.getX() + 0.5), dz = ship.getZ() - (anchor.getZ() + 0.5);
                    int used = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
                    int cap = Math.max(1, ship.stats().fuelCapacity());
                    var opts = c.mc().options;
                    lines.add(Component.translatable("hud.starhaven.maneuver"));
                    Component stats = Component.translatable("hud.starhaven.maneuver_stats", height, used, com.starhaven.ship.Maneuvering.RADIUS, ship.fuel(), cap);
                    lines.add(ship.fuel() < cap / 10 ? stats.copy().withStyle(net.minecraft.ChatFormatting.GOLD) : stats);
                    lines.add(Component.translatable("hud.starhaven.maneuver_keys", opts.keyUp.getTranslatedKeyMessage(), opts.keyDown.getTranslatedKeyMessage(),
                        opts.keyLeft.getTranslatedKeyMessage(), opts.keyRight.getTranslatedKeyMessage(), opts.keySprint.getTranslatedKeyMessage()));
                    lines.add(Component.translatable("hud.starhaven.maneuver_setdown", key));
                    var limit = ship.maneuverLimit();
                    if (limit != com.starhaven.ship.Maneuvering.Limit.NONE) {
                        lines.add(Component.translatable("hud.starhaven.maneuver_limit." + limit.name().toLowerCase(java.util.Locale.ROOT))
                            .withStyle(net.minecraft.ChatFormatting.GOLD));
                    }
                }
                default -> { }
            }
            return lines.isEmpty() ? null : lines.toArray(new Component[0]);
        }

        @Override
        public Size size(Ctx c, boolean preview) {
            Component[] lines = lines(c, preview);
            if (lines == null) return null;
            int w = 0;
            for (Component l : lines) w = Math.max(w, c.font().width(l));
            w = Math.min(w, Math.max(120, c.width() / 3));
            int n = 0;
            for (Component l : lines) n += HudDraw.lines(c.font(), l, w);
            return new Size(w + 10, n * HudDraw.LINE + 6);
        }

        @Override
        public void draw(GuiGraphics g, Ctx c, int w, int h, boolean preview) {
            Component[] lines = lines(c, preview);
            if (lines == null) return;
            HudDraw.plate(g, 0, 0, w, h, com.starhaven.client.ui.UiColors.TEAL);
            int y = 3;
            for (int i = 0; i < lines.length; i++) y += HudDraw.para(g, c.font(), lines[i], 6, y, w - 9, i == 0 ? HudDraw.accent() : HudDraw.text());
        }
    };

    // ------------------------------------------------------------------ compass

    private static boolean compassShown(Ctx c) {
        Minecraft mc = c.mc();
        LocalPlayer player = c.player();
        boolean otherWorld = !mc.level.dimension().equals(net.minecraft.world.level.Level.OVERWORLD) && !Planets.isInterior(mc.level);
        boolean holding = player.getMainHandItem().is(ModItems.SURVEY_BEACON) || player.getMainHandItem().getItem() instanceof ResourceDetectorItem
            || player.getMainHandItem().is(ModItems.PDA) || player.getVehicle() instanceof VehicleEntity;
        return !(!otherWorld && !holding || Planets.isOrbit(mc.level) && !holding);
    }

    @Nullable
    private static String nearest(Ctx c, float yaw) {
        String nearest = null;
        double nearestD = 0;
        for (Tag t : Stage3Client.waypoints.getList("points", Tag.TAG_COMPOUND)) {
            CompoundTag p = (CompoundTag) t;
            double dx = p.getInt("x") + 0.5 - c.player().getX(), dz = p.getInt("z") + 0.5 - c.player().getZ();
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (dist > 2000 || dist < 3) continue;
            float d = Mth.wrapDegrees((float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f - yaw);
            if (Math.abs(d) < 6 && (nearest == null || dist < nearestD)) {
                String name = p.getString("n");
                nearest = (name.isEmpty() ? Component.translatable("waypoint.starhaven." + p.getInt("k")).getString() : name) + " · " + (int) dist + " m";
                nearestD = dist;
            }
        }
        return nearest;
    }

    private static final Part COMPASS = new Part() {
        @Override
        public Size size(Ctx c, boolean preview) {
            if (!preview && !compassShown(c)) return null;
            String n = nearest(c, Mth.wrapDegrees(c.player().getYRot()));
            return new Size(200, n == null ? 14 : 26);
        }

        @Override
        public void draw(GuiGraphics g, Ctx c, int w, int h, boolean preview) {
            HudDraw.plate(g, 0, 0, w, 14, 0xFFF2922E);
            float yaw = Mth.wrapDegrees(c.player().getYRot());
            String[] names = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
            for (int i = 0; i < 8; i++) {
                float d = Mth.wrapDegrees(i * 45f - yaw);   // Minecraft yaw: 0 = south, 90 = west
                if (Math.abs(d) > 90) continue;
                int px = w / 2 + (int) (d / 90f * (w / 2 - 10));
                Component label = Component.literal(names[i]);
                int lw = c.font().width(label);
                HudDraw.line(g, c.font(), label, px - lw / 2, 2, lw, names[i].length() == 1 ? HudDraw.text() : HudDraw.dim());
            }
            for (Tag t : Stage3Client.waypoints.getList("points", Tag.TAG_COMPOUND)) {
                CompoundTag p = (CompoundTag) t;
                double dx = p.getInt("x") + 0.5 - c.player().getX(), dz = p.getInt("z") + 0.5 - c.player().getZ();
                double dist = Math.sqrt(dx * dx + dz * dz);
                if (dist > 2000 || dist < 3) continue;
                float d = Mth.wrapDegrees((float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f - yaw);
                if (Math.abs(d) > 90) continue;
                int px = w / 2 + (int) (d / 90f * (w / 2 - 10));
                g.fill(px - 1, 11, px + 2, 14, 0xFF000000 | p.getInt("c"));
            }
            g.fill(w / 2, 0, w / 2 + 1, 14, 0xFFF2922E);
            String n = nearest(c, yaw);
            if (n != null) {
                Component label = Component.literal(n);
                int lw = Math.min(w - 10, c.font().width(label));
                HudDraw.plate(g, (w - lw) / 2 - 5, 15, lw + 10, 11, HudDraw.accent());
                HudDraw.line(g, c.font(), label, (w - lw) / 2, 15, lw, HudDraw.text());
            }
        }
    };

    // ------------------------------------------------------------------ journey (compact panel; the overlay is below)

    private static final Part TRANSIT = new Part() {
        @Override
        public Size size(Ctx c, boolean preview) {
            if (!preview && !(ClientState.inTransit(c.time()) && ClientState.transitTicks > 200)) return null;
            return new Size(Math.max(180, c.font().width(transitLine(c)) + 24), 26);
        }

        @Override
        public void draw(GuiGraphics g, Ctx c, int w, int h, boolean preview) {
            double t = c.time() - ClientState.transitStart + c.partial();
            double progress = preview ? 0.4 : Mth.clamp(t / Math.max(1, ClientState.transitTicks), 0, 1);
            HudDraw.plate(g, 0, 0, w, h, com.starhaven.client.ui.UiColors.TEAL);
            HudDraw.icon(g, "route", 6, 4, HudDraw.accent());
            HudDraw.line(g, c.font(), transitLine(c), 17, 3, w - 20, HudDraw.text());
            HudDraw.bar(g, 6, 16, w - 12, 6, progress, com.starhaven.client.ui.UiColors.TEAL);
        }
    };

    private static Component transitLine(Ctx c) {
        double t = c.time() - ClientState.transitStart + c.partial();
        int left = (int) Math.max(0, Math.round((ClientState.transitTicks - t) / 20.0));
        String eta = left >= 60 ? (left / 60) + " min " + (left % 60) + " s" : left + " s";
        String planet = ClientState.transitPlanet == null || ClientState.transitPlanet.isEmpty() ? "moon" : ClientState.transitPlanet;
        Component dest = Component.translatable("hud.starhaven.transit", Component.translatable("planet.starhaven." + planet));
        return Component.translatable("hud.starhaven.transit_eta", dest, eta);
    }

    /** A short journey fills the screen (fade, stars, the destination and a bar). True when nothing else should draw. */
    private static boolean transitOverlay(GuiGraphics g, Ctx c) {
        int w = c.width(), h = c.height();
        double t = c.time() - ClientState.transitStart + c.partial();
        if (ClientState.transitTicks > 200 && t > 30) return false;   // long journeys: the compact panel (an element)
        double fadeIn = Mth.clamp(t / 20.0, 0, 1);
        double fadeOut = Mth.clamp((ClientState.transitTicks - t) / 20.0, 0, 1);
        int alpha = (int) (255 * Math.min(fadeIn, fadeOut));
        g.fill(0, 0, w, h, (alpha << 24) | 0x02040A);
        if (alpha < 40) return false;
        boolean still = reduced();
        for (int i = 0; i < 140; i++) {
            long seed = i * 7919L;
            double sx = ((seed * 31) % 1000) / 1000.0;
            double sy = ((seed * 17 + 311) % 1000) / 1000.0;
            double speed = 0.3 + ((seed * 13) % 100) / 100.0;
            double px = still ? sx * w : (sx * w + t * speed * 6) % w;
            int py = (int) (sy * h);
            int len = still ? 1 : (int) (2 + speed * 6);
            int a = (int) (alpha * (0.4 + 0.6 * speed / 1.3));
            g.fill((int) px, py, (int) px + len, py + 1, (a << 24) | 0xCFE8FF);
        }
        if (alpha < 200) return true;
        Component dest = Component.translatable("planet.starhaven." + ClientState.transitPlanet);
        Component line = Component.translatable("hud.starhaven.transit", dest);
        Component sub = Component.translatable("hud.starhaven.transit_sub");
        int pw = Math.min(w - 20, Math.max(180, Math.max(c.font().width(line), c.font().width(sub)) + 20));
        int px = (w - pw) / 2, py = h / 2 - 26;
        int subLines = HudDraw.lines(c.font(), sub, pw - 12);
        HudDraw.plate(g, px, py, pw, 30 + subLines * HudDraw.LINE, com.starhaven.client.ui.UiColors.TEAL);
        int lw = Math.min(pw - 12, c.font().width(line));
        HudDraw.line(g, c.font(), line, px + (pw - lw) / 2, py + 4, lw, HudDraw.text());
        double progress = Mth.clamp(t / ClientState.transitTicks, 0, 1);
        HudDraw.bar(g, px + 8, py + 16, pw - 16, 6, progress, com.starhaven.client.ui.UiColors.TEAL);
        HudDraw.para(g, c.font(), sub, px + 6, py + 26, pw - 12, HudDraw.dim());
        return true;
    }

    // ------------------------------------------------------------------ storm

    private static final String[] PHASES = {"calm", "warning", "storm", "clearing"};

    private static final Part STORM = new Part() {
        @Override
        public Size size(Ctx c, boolean preview) {
            int phase = preview ? 1 : ClientWeatherView.phase();
            if (phase == 0) return null;
            Component text = Component.translatable("hud.starhaven.storm_" + PHASES[Math.min(3, phase)], Stage3Client.weatherLeft / 20);
            return new Size(Math.min(c.width() - 20, c.font().width(text) + 22), 14);
        }

        @Override
        public void draw(GuiGraphics g, Ctx c, int w, int h, boolean preview) {
            int phase = preview ? 1 : ClientWeatherView.phase();
            Component text = Component.translatable("hud.starhaven.storm_" + PHASES[Math.min(3, phase)], Stage3Client.weatherLeft / 20);
            int accent = phase == 1 ? com.starhaven.client.ui.UiColors.warn() : phase == 2 ? com.starhaven.client.ui.UiColors.bad()
                : com.starhaven.client.ui.UiColors.TEAL;
            HudDraw.plate(g, 0, 0, w, h, accent);
            HudDraw.icon(g, "storm", 5, 3, accent);
            HudDraw.line(g, c.font(), text, 16, 2, w - 19, phase == 3 ? HudDraw.text() : phase == 1 ? HudDraw.warn() : HudDraw.bad());
        }
    };

    // ------------------------------------------------------------------ environmental event (Stage 7H)

    private static final Part EVENT = new Part() {
        @Override
        public Size size(Ctx c, boolean preview) {
            if (!preview && com.starhaven.client.habitat.HabitatClient.bannerPhase() == 0) return null;
            Component text = com.starhaven.client.habitat.HabitatClient.bannerText(preview);
            return new Size(Math.min(c.width() - 20, c.font().width(text) + 22), 14);
        }

        @Override
        public void draw(GuiGraphics g, Ctx c, int w, int h, boolean preview) {
            int phase = com.starhaven.client.habitat.HabitatClient.bannerPhase();
            if (phase == 0) phase = 1;   // the editor's sample is a warning
            Component text = com.starhaven.client.habitat.HabitatClient.bannerText(preview);
            int accent = phase == 1 ? com.starhaven.client.ui.UiColors.warn() : com.starhaven.client.ui.UiColors.bad();
            HudDraw.plate(g, 0, 0, w, h, accent);
            HudDraw.icon(g, phase == 1 ? "warning" : "sun", 5, 3, accent);
            HudDraw.line(g, c.font(), text, 16, 2, w - 19, phase == 1 ? HudDraw.warn() : HudDraw.bad());
        }
    };

    // ------------------------------------------------------------------ telescope waypoint (on the Moon)

    @Nullable
    private static Component waypointLine(Ctx c) {
        BlockPos wp = c.player().getAttached(ModAttachments.WAYPOINT);
        if (wp == null || !c.player().level().dimension().equals(Planets.MOON_KEY)) return null;
        double dx = wp.getX() + 0.5 - c.player().getX(), dz = wp.getZ() + 0.5 - c.player().getZ();
        int dist = (int) Math.sqrt(dx * dx + dz * dz);
        if (dist < 12) return null;
        double rel = Mth.wrapDegrees(Math.toDegrees(Math.atan2(-dx, dz)) - c.player().getYRot());
        return Component.translatable("hud.starhaven.waypoint", arrow(rel), dist);
    }

    private static String arrow(double rel) {
        return Math.abs(rel) < 22.5 ? "↑" : Math.abs(rel) > 157.5 ? "↓" : rel > 0 ? (rel < 67.5 ? "↗" : rel < 112.5 ? "→" : "↘")
            : (rel > -67.5 ? "↖" : rel > -112.5 ? "←" : "↙");
    }

    private static final Part WAYPOINT = new Part() {
        @Override
        public Size size(Ctx c, boolean preview) {
            Component l = waypointLine(c);
            if (l == null && !preview) return null;
            if (l == null) l = Component.translatable("hud.starhaven.waypoint", "↑", 240);
            return new Size(Math.min(c.width() - 20, c.font().width(l) + 22), 14);
        }

        @Override
        public void draw(GuiGraphics g, Ctx c, int w, int h, boolean preview) {
            Component l = waypointLine(c);
            if (l == null) l = Component.translatable("hud.starhaven.waypoint", "↑", 240);
            HudDraw.plate(g, 0, 0, w, h, HudDraw.accent());
            HudDraw.icon(g, "pin", 5, 3, HudDraw.accent());
            HudDraw.line(g, c.font(), l, 16, 2, w - 19, HudDraw.accent());
        }
    };

    // ------------------------------------------------------------------ habitat builder

    private static final Part BUILDER = new Part() {
        @Override
        public Size size(Ctx c, boolean preview) {
            ItemStack stack = c.player().getMainHandItem();
            if (!(stack.getItem() instanceof HabitatBuilderItem) && !preview) return null;
            ModuleType type = stack.getItem() instanceof HabitatBuilderItem ? HabitatBuilderItem.selected(stack) : ModuleType.ROOM;
            int w = Math.min(c.width() - 20, 250);
            int n = HudDraw.lines(c.font(), status(c).getFirst(), w - 14) + HudDraw.lines(c.font(), Component.translatable("hud.starhaven.builder.controls"), w - 14);
            return new Size(w, 16 + type.costs.size() * 18 + n * HudDraw.LINE + 6);
        }

        private com.mojang.datafixers.util.Pair<Component, Integer> status(Ctx c) {
            HabitatBuilder.Plan plan = BuilderHud.plan(c.mc(), c.player());
            if (plan == null) return com.mojang.datafixers.util.Pair.of(Component.translatable("hud.starhaven.builder.aim"), HudDraw.dim());
            if (plan.valid()) return com.mojang.datafixers.util.Pair.of(Component.translatable(plan.snapModule() >= 0
                ? "hud.starhaven.builder.ok_connect" : "hud.starhaven.builder.ok"), HudDraw.good());
            return com.mojang.datafixers.util.Pair.of(plan.problem(), HudDraw.bad());
        }

        @Override
        public void draw(GuiGraphics g, Ctx c, int w, int h, boolean preview) {
            ItemStack stack = c.player().getMainHandItem();
            ModuleType type = stack.getItem() instanceof HabitatBuilderItem ? HabitatBuilderItem.selected(stack) : ModuleType.ROOM;
            HudDraw.plate(g, 0, 0, w, h, com.starhaven.client.ui.UiColors.TEAL);
            HudDraw.line(g, c.font(), Component.translatable("hud.starhaven.builder.module", type.displayName()), 7, 3, w - 10, HudDraw.accent());
            int y = 15;
            for (ModuleType.Cost cost : type.costs) {
                int have = c.player().getInventory().countItem(cost.item());
                boolean ok = c.player().getAbilities().instabuild || have >= cost.count();
                g.renderItem(new ItemStack(cost.item()), 7, y);
                HudDraw.icon(g, ok ? "check" : "cross", 26, y + 4, ok ? com.starhaven.client.ui.UiColors.good() : com.starhaven.client.ui.UiColors.warn());
                HudDraw.line(g, c.font(), Component.translatable("hud.starhaven.builder.cost", cost.item().getDescription(), Math.min(have, 999), cost.count()),
                    37, y + 3, w - 40, ok ? HudDraw.good() : HudDraw.bad());
                y += 18;
            }
            var st = status(c);
            y += HudDraw.para(g, c.font(), st.getFirst(), 7, y + 1, w - 14, st.getSecond()) + 1;
            HudDraw.para(g, c.font(), Component.translatable("hud.starhaven.builder.controls"), 7, y + 1, w - 14, HudDraw.dim());
        }
    };

    // ------------------------------------------------------------------ scanner

    private static final Part SCANNER = new Part() {
        @Nullable
        private Object[] state(Ctx c) {
            LocalPlayer player = c.player();
            if (!player.isUsingItem() || !player.getUseItem().is(ModItems.SCANNER)) return null;
            Optional<Discovery> target = ScannerItem.target(player);
            if (target.isEmpty()) return new Object[]{Component.translatable("hud.starhaven.scan_nothing"), -1.0, HudDraw.dim()};
            Discovery d = target.get();
            boolean known = player.getAttachedOrCreate(ModAttachments.PLAYER).hasDiscovered(d.id());
            double progress = Mth.clamp(player.getTicksUsingItem() / (double) ScannerItem.SCAN_TICKS, 0, 1);
            Component text = known ? Component.translatable("hud.starhaven.scan_known", d.title())
                : Component.translatable("hud.starhaven.scanning", d.scanTitle(false), (int) (progress * 100));
            return new Object[]{text, progress, known ? HudDraw.dim() : HudDraw.accent()};
        }

        @Override
        public Size size(Ctx c, boolean preview) {
            Object[] s = state(c);
            if (s == null && !preview) return null;
            Component t = s == null ? Component.translatable("hud.starhaven.scan_nothing") : (Component) s[0];
            return new Size(Math.max(90, Math.min(c.width() - 20, c.font().width(t) + 12)), 22);
        }

        @Override
        public void draw(GuiGraphics g, Ctx c, int w, int h, boolean preview) {
            Object[] s = state(c);
            Component t = s == null ? Component.translatable("hud.starhaven.scan_nothing") : (Component) s[0];
            double p = s == null ? 0.5 : (Double) s[1];
            HudDraw.plate(g, 0, 0, w, h, HudDraw.accent());
            if (p >= 0) HudDraw.bar(g, 6, 3, w - 12, 5, p, com.starhaven.client.ui.UiColors.CYAN);
            int lw = Math.min(w - 10, c.font().width(t));
            HudDraw.line(g, c.font(), t, (w - lw) / 2, 10, lw, s == null ? HudDraw.dim() : (Integer) s[2]);
        }
    };

    // ------------------------------------------------------------------ resource detector

    private static final Part DETECTOR = new Part() {
        @Nullable
        private Component text(Ctx c, boolean preview) {
            long age = c.time() - Stage3Client.detectAt;
            if (age > 160 || age < 0) return preview ? Component.translatable("hud.starhaven.detector_none", 32) : null;
            if (Stage3Client.detectPos == null) return Component.translatable("hud.starhaven.detector_none", Stage3Client.detectRange);
            BlockPos p = Stage3Client.detectPos;
            double dx = p.getX() + 0.5 - c.player().getX(), dz = p.getZ() + 0.5 - c.player().getZ();
            int dist = (int) Math.sqrt(dx * dx + dz * dz + Math.pow(p.getY() - c.player().getY(), 2));
            float d = Mth.wrapDegrees((float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f - c.player().getYRot());
            int dy = p.getY() - (int) c.player().getY();
            String name = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(Stage3Client.detectTarget)).getName().getString();
            return Component.translatable("hud.starhaven.detector_found", name, arrow(d), dist, dy > 2 ? "▲" + dy : dy < -2 ? "▼" + -dy : "");
        }

        @Override
        public Size size(Ctx c, boolean preview) {
            Component t = text(c, preview);
            if (t == null) return null;
            return new Size(Math.min(c.width() - 20, c.font().width(t) + 22), 14);
        }

        @Override
        public void draw(GuiGraphics g, Ctx c, int w, int h, boolean preview) {
            Component t = text(c, preview);
            if (t == null) return;
            boolean found = Stage3Client.detectPos != null;
            HudDraw.plate(g, 0, 0, w, h, found ? HudDraw.accent() : HudDraw.dim());
            HudDraw.icon(g, "search", 5, 3, found ? HudDraw.accent() : HudDraw.dim());
            HudDraw.line(g, c.font(), t, 16, 2, w - 19, found ? HudDraw.accent() : HudDraw.text());
        }
    };
}
