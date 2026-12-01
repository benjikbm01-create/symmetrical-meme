package com.starhaven.client.stage3;

import com.starhaven.client.UiTheme;
import com.starhaven.explore.Jetpack;
import com.starhaven.explore.ResourceDetectorItem;
import com.starhaven.mars.ClientWeatherView;
import com.starhaven.registry.ModItems;
import com.starhaven.vehicle.VehicleEntity;
import com.starhaven.vehicle.VehicleUpgrade;
import com.starhaven.world.Planets;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/**
 * Stage 3 HUD, kept small and contextual: a vehicle panel only while driving, a storm banner only when a storm is coming
 * or blowing, a compass strip only on other worlds or while using navigation gear, a detector readout for a few
 * seconds after a pulse, and a jetpack gauge only while it is worn and not full.
 */
public final class Stage3Hud {

    private static final String[] PHASES = {"calm", "warning", "storm", "clearing"};

    private Stage3Hud() {}

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui || mc.level == null) return;
        Font font = mc.font;
        int w = g.guiWidth(), h = g.guiHeight();
        if (player.getVehicle() instanceof VehicleEntity v) vehiclePanel(g, font, v, w, h);
        storm(g, font, w);
        compass(g, font, mc, player, w);
        detector(g, font, mc, player, w, h);
        jetpack(g, font, player, w, h);
    }

    private static void vehiclePanel(GuiGraphics g, Font font, VehicleEntity v, int w, int h) {
        int pw = com.starhaven.client.hud.HudSlots.LEFT_W - 2, x = com.starhaven.client.hud.HudSlots.leftX();
        Component keys = Component.translatable(v.kind() == 0 ? "hud.starhaven.rover_keys" : v.kind() == 2 ? "hud.starhaven.submersible_keys"
            : v.has(VehicleUpgrade.JUMP_JETS)
            ? "hud.starhaven.exosuit_keys_jets" : "hud.starhaven.exosuit_keys");
        var lines = font.split(keys, pw);
        int y = com.starhaven.client.hud.HudSlots.takeLeft(36 + 2 + lines.size() * 10) + lines.size() * 10 + 2;
        UiTheme.display(g, x, y, pw, 34);
        g.drawString(font, UiTheme.fit(font, v.getDisplayName().getString(), pw - 10), x + 5, y + 4, UiTheme.CYAN, false);
        double fill = v.energy() / (double) Math.max(1, v.capacity());
        UiTheme.bar(g, x + 5, y + 15, pw - 10, 5, fill, fill < 0.1 ? UiTheme.NO_GO : 0xFF5BC8F5);
        Component line = v.charging() ? Component.translatable("hud.starhaven.vehicle_charging", (int) (fill * 100))
            : v.energy() == 0 ? Component.translatable("hud.starhaven.vehicle_flat")
            : Component.translatable("hud.starhaven.vehicle_battery", (int) (fill * 100));
        g.drawString(font, line, x + 5, y + 23, v.charging() ? UiTheme.GO : v.energy() == 0 ? UiTheme.NO_GO : UiTheme.TEXT, false);
        // controls reminder just above the panel
        for (int i = 0; i < lines.size(); i++) {
            g.drawString(font, lines.get(i), x, y - 2 - 10 * (lines.size() - i), UiTheme.TEXT_DIM, true);
        }
    }

    private static void storm(GuiGraphics g, Font font, int w) {
        int phase = ClientWeatherView.phase();
        if (phase == 0) return;
        int seconds = Stage3Client.weatherLeft / 20;
        Component text = Component.translatable("hud.starhaven.storm_" + PHASES[Math.min(3, phase)], seconds);
        int tw = font.width(text) + 12;
        int x = (w - tw) / 2, y = 30;
        int colour = phase == 1 ? 0xCCF2922E : phase == 2 ? 0xCCB04A2A : 0xCC2F7F78;
        g.fill(x, y, x + tw, y + 13, colour);
        g.drawString(font, text, x + 6, y + 3, 0xFFFFFFFF, false);
    }

    /** Compass strip: N/E/S/W and coloured ticks for beacons, vehicles, ships, habitats, docks and explored sites. */
    private static void compass(GuiGraphics g, Font font, Minecraft mc, Player player, int w) {
        boolean otherWorld = !mc.level.dimension().equals(net.minecraft.world.level.Level.OVERWORLD) && !Planets.isInterior(mc.level);
        boolean holding = player.getMainHandItem().is(ModItems.SURVEY_BEACON) || player.getMainHandItem().getItem() instanceof ResourceDetectorItem
            || player.getMainHandItem().is(ModItems.PDA) || player.getVehicle() instanceof VehicleEntity;
        if (!otherWorld && !holding || Planets.isOrbit(mc.level) && !holding) return;
        int cw = 200, x0 = (w - cw) / 2, y = 4;
        g.fill(x0, y, x0 + cw, y + 11, 0x88101820);
        float yaw = Mth.wrapDegrees(player.getYRot());
        String[] names = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
        for (int i = 0; i < 8; i++) {
            float bearing = i * 45f;          // Minecraft yaw: 0 = south, 90 = west
            float d = Mth.wrapDegrees(bearing - yaw);
            if (Math.abs(d) > 90) continue;
            int px = x0 + cw / 2 + (int) (d / 90f * (cw / 2 - 6));
            g.drawCenteredString(font, names[i], px, y + 2, names[i].length() == 1 ? 0xFFFFFFFF : 0xFF9AAAB6);
        }
        String nearest = null;
        double nearestD = 0;
        for (Tag t : Stage3Client.waypoints.getList("points", Tag.TAG_COMPOUND)) {
            CompoundTag p = (CompoundTag) t;
            double dx = p.getInt("x") + 0.5 - player.getX(), dz = p.getInt("z") + 0.5 - player.getZ();
            double dist = Math.sqrt(dx * dx + dz * dz);
            if (dist > 2000 || dist < 3) continue;
            float bearing = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f;
            float d = Mth.wrapDegrees(bearing - yaw);
            if (Math.abs(d) > 90) continue;
            int px = x0 + cw / 2 + (int) (d / 90f * (cw / 2 - 6));
            g.fill(px - 1, y + 10, px + 2, y + 14, 0xFF000000 | p.getInt("c"));
            if (Math.abs(d) < 6 && (nearest == null || dist < nearestD)) {
                String name = p.getString("n");
                nearest = (name.isEmpty() ? Component.translatable("waypoint.starhaven." + p.getInt("k")).getString() : name) + " · " + (int) dist + " m";
                nearestD = dist;
            }
        }
        g.fill(x0 + cw / 2, y, x0 + cw / 2 + 1, y + 11, 0xFFF2922E);
        if (nearest != null) g.drawCenteredString(font, nearest, x0 + cw / 2, y + 16, 0xFFE9F3F6);
    }

    private static void detector(GuiGraphics g, Font font, Minecraft mc, Player player, int w, int h) {
        long age = mc.level.getGameTime() - Stage3Client.detectAt;
        if (age > 160 || age < 0) return;
        int y = h / 2 + 18;
        Component text;
        if (Stage3Client.detectPos == null) {
            text = Component.translatable("hud.starhaven.detector_none", Stage3Client.detectRange);
        } else {
            BlockPos p = Stage3Client.detectPos;
            double dx = p.getX() + 0.5 - player.getX(), dz = p.getZ() + 0.5 - player.getZ();
            int dist = (int) Math.sqrt(dx * dx + dz * dz + Math.pow(p.getY() - player.getY(), 2));
            float bearing = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90f;
            float d = Mth.wrapDegrees(bearing - player.getYRot());
            String arrow = Math.abs(d) < 22.5 ? "↑" : Math.abs(d) > 157.5 ? "↓" : d > 0 ? (d < 67.5 ? "↗" : d < 112.5 ? "→" : "↘") : (d > -67.5 ? "↖" : d > -112.5 ? "←" : "↙");
            int dy = p.getY() - (int) player.getY();
            String name = BuiltInRegistries.BLOCK.get(ResourceLocation.parse(Stage3Client.detectTarget)).getName().getString();
            text = Component.translatable("hud.starhaven.detector_found", name, arrow, dist, dy > 2 ? "▲" + dy : dy < -2 ? "▼" + -dy : "");
        }
        g.drawCenteredString(font, text, w / 2, y, Stage3Client.detectPos == null ? 0xFF92A9B8 : 0xFF7FE6F2);
    }

    private static void jetpack(GuiGraphics g, Font font, Player player, int w, int h) {
        if (!Jetpack.worn(player)) return;
        int fuel = Jetpack.fuel(player);
        if (fuel >= Jetpack.CAPACITY || player.onGround() && fuel > 0) return;
        int x = com.starhaven.client.hud.HudSlots.rightX(), y = com.starhaven.client.hud.HudSlots.takeRight(17) + 11;
        UiTheme.bar(g, x, y, 60, 4, fuel / (double) Jetpack.CAPACITY, fuel < 100 ? UiTheme.NO_GO : UiTheme.ORANGE);
        g.drawString(font, Component.translatable("hud.starhaven.jetpack", fuel / 20), x, y - 10, UiTheme.TEXT, true);
    }
}
