package com.starhaven.client.audio;

import com.starhaven.Starhaven;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

/**
 * Starhaven's own audio settings, kept in {@code config/starhaven-client.properties} next to {@code sky_quality} (every
 * other key in that file is preserved). Each volume multiplies Minecraft's own sliders (Master and the sound's
 * category), it never replaces them. Edited in game from the PDA ("Audio" button).
 */
public final class AudioSettings {

    /** A volume group, with its key in the properties file and its default. */
    public enum Group {
        MUSIC("audio.music", 1.0f),
        /** The suit sealing, refills and the suit's quiet hum (Stage 7: was "breathing & suit", key audio.breathing). */
        SUIT("audio.suit", 0.8f),
        AMBIENCE("audio.ambience", 1.0f),
        MACHINERY("audio.machinery", 1.0f),
        VEHICLES("audio.vehicles", 1.0f),
        CREATURES("audio.creatures", 1.0f),
        WARNINGS("audio.warnings", 1.0f);

        public final String key;
        public final float def;

        Group(String key, float def) {
            this.key = key;
            this.def = def;
        }
    }

    /** Keys an older version wrote that mean nothing now; dropped from the file on the next save. */
    private static final String[] RETIRED_KEYS = {"audio.breathing"};

    private static final float[] volume = new float[Group.values().length];
    /** How strongly outside sounds are muffled where there is no air (0 = off, 1 = full). */
    private static float vacuumFilter = 0.85f;
    /** Vanilla-style silences between tracks (minutes) instead of near-continuous music. */
    private static boolean silenceGaps;
    /** Starhaven chooses and crossfades the music in its places (off: biome music as before). */
    private static boolean musicDirector = true;
    /** ... and on Earth too (off: Minecraft's own Overworld music). */
    private static boolean earthMusic = true;
    private static boolean loaded;

    private AudioSettings() {}

    public static float volume(Group g) {
        load();
        return volume[g.ordinal()];
    }

    public static void setVolume(Group g, float v) {
        load();
        volume[g.ordinal()] = clamp(v);
    }

    public static float vacuumFilter() {
        load();
        return vacuumFilter;
    }

    public static void setVacuumFilter(float v) {
        load();
        vacuumFilter = clamp(v);
    }

    public static boolean silenceGaps() {
        load();
        return silenceGaps;
    }

    public static void setSilenceGaps(boolean v) {
        load();
        silenceGaps = v;
    }

    public static boolean musicDirector() {
        load();
        return musicDirector;
    }

    public static void setMusicDirector(boolean v) {
        load();
        musicDirector = v;
    }

    public static boolean earthMusic() {
        load();
        return earthMusic;
    }

    public static void setEarthMusic(boolean v) {
        load();
        earthMusic = v;
    }

    private static float clamp(float v) {
        return Math.max(0f, Math.min(1f, v));
    }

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

    private static float num(Properties p, String key, float def) {
        try {
            return clamp(Float.parseFloat(p.getProperty(key, Float.toString(def)).trim()));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public static synchronized void load() {
        if (loaded) return;
        loaded = true;
        Properties p = read();
        for (Group g : Group.values()) volume[g.ordinal()] = num(p, g.key, g.def);
        vacuumFilter = num(p, "audio.vacuum_filter", 0.85f);
        silenceGaps = Boolean.parseBoolean(p.getProperty("audio.silence_gaps", "false").trim());
        musicDirector = Boolean.parseBoolean(p.getProperty("audio.music_director", "true").trim());
        earthMusic = Boolean.parseBoolean(p.getProperty("audio.earth_music", "true").trim());
        boolean missing = false;
        for (Group g : Group.values()) missing |= !p.containsKey(g.key);
        if (missing || !p.containsKey("audio.vacuum_filter")) save();     // write the defaults once, keep other keys
    }

    /** Writes the audio keys, keeping every other key (sky_quality, ...) of the file as it was. */
    public static synchronized void save() {
        Properties p = read();
        for (Group g : Group.values()) p.setProperty(g.key, fmt(volume[g.ordinal()]));
        for (String k : RETIRED_KEYS) p.remove(k);
        p.setProperty("audio.vacuum_filter", fmt(vacuumFilter));
        p.setProperty("audio.silence_gaps", Boolean.toString(silenceGaps));
        p.setProperty("audio.music_director", Boolean.toString(musicDirector));
        p.setProperty("audio.earth_music", Boolean.toString(earthMusic));
        if (!p.containsKey("sky_quality")) p.setProperty("sky_quality", "high");
        try {
            Files.createDirectories(file().getParent());
            try (Writer w = Files.newBufferedWriter(file())) {
                p.store(w, "Starhaven client settings. sky_quality: high, medium or low. audio.*: volumes 0-1 (multiplied "
                    + "with Minecraft's sliders), vacuum_filter 0-1, silence_gaps, music_director, earth_music: true/false");
            }
        } catch (Exception e) {
            Starhaven.LOG.warn("Could not write {}: {}", file(), e.toString());
        }
    }

    private static String fmt(float v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }
}
