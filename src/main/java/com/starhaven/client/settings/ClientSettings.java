package com.starhaven.client.settings;

import com.starhaven.Starhaven;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;

/**
 * Stage 7 client settings: accessibility (larger text, high contrast, colour-blind-safe palette, reduced motion and
 * flashes) and the HUD layout (each element's place, size and visibility). Kept in
 * {@code config/starhaven-client.properties} beside {@code sky_quality} and the {@code audio.*} keys; every other key in
 * the file is preserved. Edited in game from the Starhaven settings screen (PDA → Settings, or Mod Menu). Client only:
 * nothing here changes a server rule.
 */
public final class ClientSettings {

    /** Larger text: Starhaven screens drawn this many GUI-scale steps above the rest of the GUI (0 = same size). */
    private static int textSteps;
    private static boolean highContrast;
    private static boolean colourBlind;
    private static boolean reducedMotion;
    private static final Map<String, HudPlace> HUD = new LinkedHashMap<>();
    private static boolean loaded;

    /** One HUD element's placement: auto (Starhaven's own stacking) or a spot on screen (fractions 0..1 of the free space). */
    public record HudPlace(boolean visible, float scale, boolean custom, float fx, float fy) {
        public static final HudPlace AUTO = new HudPlace(true, 1f, false, 0, 0);

        public HudPlace withVisible(boolean v) {
            return new HudPlace(v, scale, custom, fx, fy);
        }

        public HudPlace withScale(float s) {
            return new HudPlace(visible, Math.max(0.5f, Math.min(2f, s)), custom, fx, fy);
        }

        public HudPlace at(float x, float y) {
            return new HudPlace(visible, scale, true, Math.max(0, Math.min(1, x)), Math.max(0, Math.min(1, y)));
        }

        public HudPlace auto() {
            return new HudPlace(visible, scale, false, 0, 0);
        }
    }

    private ClientSettings() {}

    public static int textSteps() {
        load();
        return textSteps;
    }

    public static void setTextSteps(int s) {
        load();
        textSteps = Math.max(0, Math.min(2, s));
    }

    public static boolean highContrast() {
        load();
        return highContrast;
    }

    public static void setHighContrast(boolean v) {
        load();
        highContrast = v;
    }

    public static boolean colourBlind() {
        load();
        return colourBlind;
    }

    public static void setColourBlind(boolean v) {
        load();
        colourBlind = v;
    }

    /** Reduced motion and flashes: lightning, storm static, warp/journey streaks, blinking warnings and slides toned down. */
    public static boolean reducedMotion() {
        load();
        return reducedMotion;
    }

    public static void setReducedMotion(boolean v) {
        load();
        reducedMotion = v;
    }

    public static HudPlace hud(String id) {
        load();
        return HUD.getOrDefault(id, HudPlace.AUTO);
    }

    public static void setHud(String id, HudPlace p) {
        load();
        HUD.put(id, p);
    }

    public static void resetHud() {
        load();
        HUD.clear();
    }

    // ------------------------------------------------------------------ file

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("starhaven-client.properties");
    }

    private static Properties read() {
        Properties p = new Properties();
        Path f = file();
        if (Files.exists(f)) {
            try (Reader r = Files.newBufferedReader(f)) {
                p.load(r);
            } catch (Exception e) {
                Starhaven.LOG.warn("Could not read {}: {}", f, e.toString());
            }
        }
        return p;
    }

    private static boolean bool(Properties p, String key) {
        return Boolean.parseBoolean(p.getProperty(key, "false").trim());
    }

    private static float num(String s, float def) {
        try {
            return Float.parseFloat(s.trim());
        } catch (Exception e) {
            return def;
        }
    }

    public static synchronized void load() {
        if (loaded) return;
        loaded = true;
        Properties p = read();
        try {
            textSteps = Math.max(0, Math.min(2, Integer.parseInt(p.getProperty("ui.larger_text", "0").trim())));
        } catch (NumberFormatException e) {
            textSteps = 0;
        }
        highContrast = bool(p, "ui.high_contrast");
        colourBlind = bool(p, "ui.colour_blind");
        reducedMotion = bool(p, "ui.reduced_motion");
        for (String key : p.stringPropertyNames()) {
            if (!key.startsWith("hud.") || !key.endsWith(".place")) continue;
            String id = key.substring(4, key.length() - 6);
            // "visible,scale,auto" or "visible,scale,x,y"
            String[] v = p.getProperty(key).split(",");
            if (v.length < 3) continue;
            boolean vis = Boolean.parseBoolean(v[0].trim());
            float scale = Math.max(0.5f, Math.min(2f, num(v[1], 1f)));
            HUD.put(id, v.length >= 4 ? new HudPlace(vis, scale, true, num(v[2], 0), num(v[3], 0)) : new HudPlace(vis, scale, false, 0, 0));
        }
    }

    /** Writes these keys, keeping every other key (sky_quality, audio.*, ...) of the file as it was. */
    public static synchronized void save() {
        load();
        Properties p = read();
        p.setProperty("ui.larger_text", Integer.toString(textSteps));
        p.setProperty("ui.high_contrast", Boolean.toString(highContrast));
        p.setProperty("ui.colour_blind", Boolean.toString(colourBlind));
        p.setProperty("ui.reduced_motion", Boolean.toString(reducedMotion));
        for (String key : p.stringPropertyNames()) if (key.startsWith("hud.") && key.endsWith(".place")) p.remove(key);
        for (var e : HUD.entrySet()) {
            HudPlace h = e.getValue();
            if (h.equals(HudPlace.AUTO)) continue;
            p.setProperty("hud." + e.getKey() + ".place", h.visible() + "," + fmt(h.scale())
                + (h.custom() ? "," + fmt(h.fx()) + "," + fmt(h.fy()) : ",auto"));
        }
        if (!p.containsKey("sky_quality")) p.setProperty("sky_quality", "high");
        try {
            Files.createDirectories(file().getParent());
            try (Writer w = Files.newBufferedWriter(file())) {
                p.store(w, "Starhaven client settings (Settings screen: PDA -> Settings). sky_quality: high, medium or low. audio.*: volumes 0-1. "
                    + "ui.*: accessibility. hud.<element>.place: visible,scale,x,y (fractions of the screen) or visible,scale,auto");
            }
        } catch (Exception e) {
            Starhaven.LOG.warn("Could not write {}: {}", file(), e.toString());
        }
    }

    private static String fmt(float v) {
        return String.format(Locale.ROOT, "%.3f", v);
    }
}
