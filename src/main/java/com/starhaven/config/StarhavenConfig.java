package com.starhaven.config;

import com.starhaven.Starhaven;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

/**
 * Server-side balance settings, read once at start-up from {@code config/starhaven.properties} (written with the
 * defaults on first start; keys missing from an older file are appended, existing values are never changed). Oxygen
 * amounts are O₂ units: one unit is one second of breathing for one person.
 */
public final class StarhavenConfig {

    private static final Map<String, Entry> ENTRIES = new LinkedHashMap<>();

    // --- personal life support (O₂ units = seconds of breathing)
    public static final Entry SUIT_BASIC = entry("oxygen.suit.basic", 300, "Spacesuit without an oxygen module (5 min).");
    public static final Entry SUIT_IMPROVED = entry("oxygen.suit.improved", 600, "Spacesuit with the Oxygen Reserve module (10 min).");
    public static final Entry SUIT_ADVANCED = entry("oxygen.suit.advanced", 1200, "Spacesuit with the Advanced Life Support module (20 min).");
    public static final Entry TANK = entry("oxygen.tank.portable", 300, "Portable Oxygen Tank.");
    public static final Entry TANK_LARGE = entry("oxygen.tank.portable_large", 600, "High-Capacity Oxygen Tank.");
    public static final Entry SHELTER = entry("oxygen.shelter_pack", 600, "Emergency Shelter Pack reserve (shared by everyone inside).");
    public static final Entry CANDLE = entry("oxygen.candle", 90, "Oxygen released by one Oxygen Candle.");
    public static final Entry TRAVEL_TIME_PERCENT = entry("travel.time_percent", 100,
        "Journey durations in percent of the standard (Earth to Mars 3 min, to Jupiter 8 min); 50 halves every trip.");
    public static final Entry HABITAT_BREATHABLE_PERCENT = entry("oxygen.habitat.breathable_percent", 30,
        "A habitat is breathable once it holds this percentage of its air capacity (below it: pressurising / thin air).");
    // --- vehicles and spacecraft
    public static final Entry ROVER = entry("oxygen.rover", 1800, "Rover cabin reservoir (30 min).");
    public static final Entry EXOSUIT = entry("oxygen.exosuit", 1200, "Exosuit reservoir (20 min).");
    public static final Entry SUBMARINE = entry("oxygen.submarine", 2400, "Submersible reservoir (40 min).");
    public static final Entry SKYLARK = entry("oxygen.ship.skylark", 3600, "Skylark (small ship) reservoir (60 min).");
    public static final Entry KESTREL = entry("oxygen.ship.kestrel", 7200, "Kestrel (medium ship) reservoir (120 min).");
    /** Client: Starhaven's Overworld sky (lit Moon with true phases, Milky Way, planets). 0 = vanilla sky. */
    public static final Entry OVERWORLD_SKY = entry("client.overworld_sky", 1, "1 = Starhaven's Overworld sky (lit Moon with real phases, Milky Way, planets), 0 = vanilla sky.");
    /** Client (Stage 7K): 1 = no camera shake from launches and landings. Vanilla's "Screen Effects" slider scales it too. */
    public static final Entry REDUCED_MOTION = entry("client.reduced_motion", 0,
        "1 = no camera shake from spacecraft launches and landings (vanilla's Screen Effects slider also scales it), 0 = shake.");
    /** Stage 5: how long the capstone projects take, in percent (100 = 10 min relay alignment, 20 min route charting). */
    public static final Entry CAPSTONE_TIME_PERCENT = entry("capstone.time_percent", 100, "Capstone project durations in percent (100 = relay 10 min, route 20 min).");
    public static final Entry CONDOR = entry("oxygen.ship.condor", 14400, "Condor dropship reservoir (six people for 40 min, or one for 4 h).");
    public static final Entry WAYFARER = entry("oxygen.ship.wayfarer", 10800, "Wayfarer (large ship) reservoir (180 min).");
    /** Stage 6: the Odyssey flagship's breathing-air reservoir and its yard's build period. */
    public static final Entry ODYSSEY = entry("oxygen.ship.odyssey", 86400, "Odyssey flagship reservoir (24 person-hours: eight people for 3 h).");
    public static final Entry ODYSSEY_BUILD_SECONDS = entry("odyssey.build_seconds", 1200,
        "Flagship Yard build period once every stage is delivered (seconds; counts only while a player is within 64 blocks).");
    public static final Entry LONG_RANGE = entry("oxygen.ship.long_range", 10800, "Long-range spacecraft reservoir (180 min).");
    // --- infrastructure
    public static final Entry GENERATOR_RATE = entry("oxygen.generator.per_second", 20, "O₂ an Oxygen Generator makes per second while running.");
    public static final Entry GENERATOR_POWER = entry("oxygen.generator.power_per_tick", 12, "Power an Oxygen Generator draws per tick (E/t).");
    public static final Entry WATER_TO_OXYGEN = entry("oxygen.generator.per_water", 240, "O₂ split from one unit of water (a Water Canister holds 8).");
    public static final Entry STORAGE_TANK = entry("oxygen.storage.tank", 4000, "Oxygen Storage Tank block.");
    public static final Entry STORAGE_TANK_LARGE = entry("oxygen.storage.tank_large", 16000, "Large Oxygen Storage Tank block.");
    public static final Entry DISTRIBUTOR_RATE = entry("oxygen.distributor.per_second", 40, "O₂ a distributor can release into a habitat per second.");
    public static final Entry REFILL_RATE = entry("oxygen.refill.per_second", 30, "O₂ moved per second into a suit from a ship, vehicle or refill station.");
    public static final Entry DOCK_RATE = entry("oxygen.dock.per_second", 60, "O₂ a docking port or charging pad pushes into a parked craft per second.");

    /**
     * Stage 7: the settings an operator may change in game (Starhaven settings screen, "Server" tab), each with its
     * range and step. Everything else is shown read-only and changed in config/starhaven.properties.
     */
    public record Range(int min, int max, int step) {}

    public static final Map<String, Range> EDITABLE = Map.of(
        TRAVEL_TIME_PERCENT.key, new Range(10, 400, 5),
        CAPSTONE_TIME_PERCENT.key, new Range(5, 400, 5),
        ODYSSEY_BUILD_SECONDS.key, new Range(60, 7200, 60));

    private static boolean loaded;

    private StarhavenConfig() {}

    /** Every entry's key, in order (the settings screen lists them). */
    public static java.util.List<String> keys() {
        return java.util.List.copyOf(ENTRIES.keySet());
    }

    public static int value(String key) {
        Entry e = ENTRIES.get(key);
        return e == null ? 0 : e.value;
    }

    public static int defaultValue(String key) {
        Entry e = ENTRIES.get(key);
        return e == null ? 0 : e.def;
    }

    /** Whether this player may change server settings: an operator, or the host of a single-player world. */
    public static boolean mayEdit(net.minecraft.server.level.ServerPlayer player) {
        return player.hasPermissions(2) || player.server.isSingleplayerOwner(player.getGameProfile());
    }

    /** A validated edit from the settings screen (server thread): permission, key and range checked, saved, broadcast. */
    public static void edit(net.minecraft.server.level.ServerPlayer player, String key, int value) {
        Range r = EDITABLE.get(key);
        Entry e = ENTRIES.get(key);
        if (r == null || e == null) {
            Starhaven.LOG.warn("{} tried to change {}, which cannot be changed in game", player.getGameProfile().getName(), key);
            return;
        }
        if (!mayEdit(player)) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.starhaven.settings.not_operator")
                .withStyle(net.minecraft.ChatFormatting.RED), true);
            return;
        }
        int v = Math.max(r.min(), Math.min(r.max(), value));
        v = r.min() + Math.round((v - r.min()) / (float) r.step()) * r.step();
        if (v == e.value) return;
        int before = e.value;
        e.value = v;
        save(key, v);
        Starhaven.LOG.info("[settings] {} changed {} from {} to {}", player.getGameProfile().getName(), key, before, v);
        for (var p : player.server.getPlayerList().getPlayers()) com.starhaven.network.ModNetwork.sendBalance(p);
        player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.starhaven.settings.changed",
            net.minecraft.network.chat.Component.translatable("config.starhaven." + key), v), true);
    }

    /** Rewrites one key's line of config/starhaven.properties (comments and every other line kept). */
    private static void save(String key, int value) {
        Path file = FabricLoader.getInstance().getConfigDir().resolve("starhaven.properties");
        try {
            java.util.List<String> lines = Files.exists(file) ? new java.util.ArrayList<>(Files.readAllLines(file)) : new java.util.ArrayList<>();
            boolean found = false;
            for (int i = 0; i < lines.size(); i++) {
                String l = lines.get(i).trim();
                if (l.startsWith(key + "=") || l.startsWith(key + " =")) {
                    lines.set(i, key + "=" + value);
                    found = true;
                }
            }
            if (!found) lines.add(key + "=" + value);
            Files.createDirectories(file.getParent());
            Files.write(file, lines);
        } catch (IOException ex) {
            Starhaven.LOG.warn("Could not save {} to {}", key, file, ex);
        }
    }

    public static final class Entry {
        final String key;
        final int def;
        final String comment;
        int value;

        Entry(String key, int def, String comment) {
            this.key = key;
            this.def = def;
            this.comment = comment;
            this.value = def;
        }

        public int get() {
            return value;
        }

        public String key() {
            return key;
        }
    }

    private static Entry entry(String key, int def, String comment) {
        Entry e = new Entry(key, def, comment);
        ENTRIES.put(key, e);
        return e;
    }

    /** Every value, for syncing to clients (their HUD and tooltips must show the server's capacities). */
    public static Map<String, Integer> values() {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (Entry e : ENTRIES.values()) out.put(e.key, e.value);
        return out;
    }

    /** Client side: the values the server sent on join. Unknown keys (a newer server) are ignored. */
    public static void apply(Map<String, Integer> values) {
        values.forEach((k, v) -> {
            Entry e = ENTRIES.get(k);
            if (e != null && v != null && v > 0 && !k.startsWith("client.")) e.value = v;   // client settings stay the player's
        });
    }

    public static void load() {
        if (loaded) return;
        loaded = true;
        Path file = FabricLoader.getInstance().getConfigDir().resolve("starhaven.properties");
        Properties props = new Properties();
        if (Files.exists(file)) {
            try (Reader r = Files.newBufferedReader(file)) {
                props.load(r);
            } catch (IOException e) {
                Starhaven.LOG.warn("Could not read {}; using defaults", file, e);
            }
        }
        StringBuilder missing = new StringBuilder();
        for (Entry e : ENTRIES.values()) {
            String v = props.getProperty(e.key);
            if (v == null) {
                missing.append("# ").append(e.comment).append(" Default ").append(e.def).append('\n')
                    .append(e.key).append('=').append(e.def).append('\n');
                continue;
            }
            try {
                e.value = Math.max(1, Integer.parseInt(v.trim()));
            } catch (NumberFormatException ex) {
                Starhaven.LOG.warn("Bad value '{}' for {} in {}; using {}", v, e.key, file, e.def);
            }
        }
        if (!missing.isEmpty()) {
            try {
                Files.createDirectories(file.getParent());
                boolean fresh = !Files.exists(file);
                try (Writer w = Files.newBufferedWriter(file, java.nio.file.StandardOpenOption.CREATE, java.nio.file.StandardOpenOption.APPEND)) {
                    if (fresh) w.write("# Starhaven server settings. O2 amounts are units: one unit = one second of breathing.\n"
                        + "# Changes take effect after a restart. Lowering a capacity never deletes oxygen already stored.\n");
                    w.write(missing.toString());
                }
            } catch (IOException e) {
                Starhaven.LOG.warn("Could not write {}", file, e);
            }
        }
    }
}
