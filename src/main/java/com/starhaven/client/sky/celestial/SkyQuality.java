package com.starhaven.client.sky.celestial;

import com.starhaven.Starhaven;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Sky detail, from {@code config/starhaven-client.properties} ({@code sky_quality=high|medium|low}, written with the
 * default on first start). Low keeps every celestial body but fewer stars, coarser spheres and no nebulae, auroras or
 * meteors.
 */
public enum SkyQuality {
    HIGH(1.0f, 40, 96, 18, 40, true, true, true, true),
    MEDIUM(0.6f, 28, 64, 12, 28, true, true, true, true),
    LOW(0.35f, 18, 40, 8, 18, false, true, false, false);

    final float starFactor;
    final int belowRings, belowSectors, bodyRings, bodySectors;
    final boolean nebulae, galaxy, clouds, effects;

    SkyQuality(float starFactor, int belowRings, int belowSectors, int bodyRings, int bodySectors, boolean nebulae, boolean galaxy,
               boolean clouds, boolean effects) {
        this.starFactor = starFactor;
        this.belowRings = belowRings;
        this.belowSectors = belowSectors;
        this.bodyRings = bodyRings;
        this.bodySectors = bodySectors;
        this.nebulae = nebulae;
        this.galaxy = galaxy;
        this.clouds = clouds;
        this.effects = effects;
    }

    private static SkyQuality current;

    public static SkyQuality get() {
        if (current == null) current = load();
        return current;
    }

    /** Stage 7 settings screen: change the sky detail now and save it (every other key of the file kept). */
    public static void set(SkyQuality q) {
        current = q;
        Path file = FabricLoader.getInstance().getConfigDir().resolve("starhaven-client.properties");
        Properties p = new Properties();
        try {
            if (Files.exists(file)) {
                try (Reader r = Files.newBufferedReader(file)) {
                    p.load(r);
                }
            }
            p.setProperty("sky_quality", q.name().toLowerCase(java.util.Locale.ROOT));
            Files.createDirectories(file.getParent());
            try (Writer w = Files.newBufferedWriter(file)) {
                p.store(w, "Starhaven client settings (Settings screen: PDA -> Settings). sky_quality: high, medium or low");
            }
        } catch (Exception e) {
            Starhaven.LOG.warn("Could not write {}: {}", file, e.toString());
        }
    }

    private static SkyQuality load() {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("starhaven-client.properties");
        Properties p = new Properties();
        try {
            if (Files.exists(file)) {
                try (Reader r = Files.newBufferedReader(file)) {
                    p.load(r);
                }
            } else {
                p.setProperty("sky_quality", "high");
                try (Writer w = Files.newBufferedWriter(file)) {
                    p.store(w, "Starhaven client settings. sky_quality: high, medium or low (fewer stars, simpler planets, no nebulae/meteors/auroras)");
                }
            }
            return SkyQuality.valueOf(p.getProperty("sky_quality", "high").trim().toUpperCase(java.util.Locale.ROOT));
        } catch (Exception e) {
            Starhaven.LOG.warn("Could not read {}: {}; using high sky quality", file, e.toString());
            return HIGH;
        }
    }
}
