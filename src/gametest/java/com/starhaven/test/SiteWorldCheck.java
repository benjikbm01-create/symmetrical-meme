package com.starhaven.test;

import com.starhaven.Starhaven;
import com.starhaven.block.InteractiveBlocks.DataTerminal;
import com.starhaven.block.InteractiveBlocks.SiteKind;
import com.starhaven.destination.DestinationSites;
import com.starhaven.registry.ModBlocks;
import com.starhaven.world.Planets;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Real-world check of the Stage 4 abandoned sites ({@code ./gradlew runSiteCheck}, fresh world in build/sitecheck): the
 * dedicated server generates, in each of the eight Stage 4 destinations, the chunks around the site near the origin
 * ({@code DestinationSites.siteOf(seed, kind, 0, 0)}) and looks for that site's data terminal, unlooted, of the right
 * kind. It also says, for each, whether the site lies at negative x or z (where Stage 4 never built it) and whether the
 * Stage 4 rule would have built it. Writes build/sitecheck/site-report.txt and stops the server; exit code 0 only if
 * every check passed.
 */
public final class SiteWorldCheck implements ModInitializer {

    private static final Map<SiteKind, ResourceKey<Level>> WORLDS = new LinkedHashMap<>();

    static {
        WORLDS.put(SiteKind.HELIOS, Planets.MERCURY_KEY);
        WORLDS.put(SiteKind.VENERA, Planets.VENUS_KEY);
        WORLDS.put(SiteKind.PROSPECTOR, Planets.ASTEROID_BELT_KEY);
        WORLDS.put(SiteKind.MAGNETOSPHERE, Planets.JUPITER_ORBIT_KEY);
        WORLDS.put(SiteKind.ABYSSAL, Planets.EUROPA_KEY);
        WORLDS.put(SiteKind.RING_BUOY, Planets.SATURN_ORBIT_KEY);
        WORLDS.put(SiteKind.METHANE_RIG, Planets.TITAN_KEY);
        WORLDS.put(SiteKind.PLUME, Planets.ENCELADUS_KEY);
    }

    private final List<String> report = new ArrayList<>();
    private boolean ok = true;

    @Override
    public void onInitialize() {
        if (!Boolean.getBoolean("starhaven.sitecheck")) return;
        ServerLifecycleEvents.SERVER_STARTED.register(this::run);
    }

    private void check(boolean c, String what) {
        report.add((c ? "PASS " : "FAIL ") + what);
        if (!c) ok = false;
    }

    private void run(MinecraftServer server) {
        long t0 = System.currentTimeMillis();
        try {
            report.add("seed " + server.overworld().getSeed());
            int negative = 0;
            for (var e : WORLDS.entrySet()) negative += world(server, e.getKey(), e.getValue()) ? 1 : 0;
            report.add(negative + " of " + WORLDS.size() + " origin sites at negative x or z");
            check(negative > 0, "at least one origin site lies at negative x or z, so this seed tests the fix (else pick another level-seed)");
        } catch (Throwable t) {
            Starhaven.LOG.error("[site-check] crashed", t);
            check(false, "no exception: " + t);
        }
        report.add(String.format("total %.1f s", (System.currentTimeMillis() - t0) / 1000.0));
        report.add(ok ? "RESULT: ALL PASSED" : "RESULT: FAILURES");
        try {
            Files.write(Path.of("site-report.txt"), report);
        } catch (Exception e) {
            Starhaven.LOG.error("[site-check] could not write the report", e);
        }
        report.forEach(l -> Starhaven.LOG.info("[site-check] {}", l));
        int code = ok ? 0 : 1;
        Thread watchdog = new Thread(() -> {
            try { Thread.sleep(60_000); } catch (InterruptedException ignored) {}
            Runtime.getRuntime().halt(code);
        }, "site-check-watchdog");
        watchdog.setDaemon(true);
        watchdog.start();
        server.halt(false);
    }

    /** @return whether the origin site lies at negative x or z */
    private boolean world(MinecraftServer server, SiteKind kind, ResourceKey<Level> key) {
        String name = key.location().getPath();
        ServerLevel level = server.getLevel(key);
        check(level != null, name + ": the dimension is loaded by the server");
        if (level == null) return false;
        check(DestinationSites.kindOf(key) == kind, name + ": its site kind is " + kind);
        long seed = level.getSeed();
        var site = DestinationSites.siteOf(seed, kind, 0, 0);
        int cell = DestinationSites.cell(kind);
        boolean negative = site.x() < 0 || site.z() < 0;
        boolean oldRule = site.equals(DestinationSites.siteOf(seed, kind, Math.floorDiv(site.x(), cell), Math.floorDiv(site.z(), cell)));
        long t0 = System.currentTimeMillis();
        int scx = site.x() >> 4, scz = site.z() >> 4;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) level.getChunk(scx + dx, scz + dz);
        // the terminal: every site puts it within a few blocks of the site's anchor (rotated by its facing)
        List<BlockPos> terminals = new ArrayList<>();
        int otherKind = 0;
        for (int x = site.x() - 12; x <= site.x() + 12; x++) {
            for (int z = site.z() - 12; z <= site.z() + 12; z++) {
                for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y++) {
                    BlockPos p = new BlockPos(x, y, z);
                    BlockState s = level.getBlockState(p);
                    if (!s.is(ModBlocks.DATA_TERMINAL)) continue;
                    if (s.getValue(DataTerminal.KIND) == kind && !s.getValue(DataTerminal.LOOTED)) terminals.add(p);
                    else otherKind++;
                }
            }
        }
        report.add(String.format("%s: site %d, %d (%s, %.0f blocks out, facing %s); Stage 4 rule would build it: %s; %d ms",
            name, site.x(), site.z(), negative ? "negative x or z" : "+x/+z", Math.hypot(site.x(), site.z()), site.facing(),
            oldRule ? "yes" : "NO", System.currentTimeMillis() - t0));
        check(terminals.size() == 1, name + ": one unlooted " + kind.getSerializedName() + " data terminal at the origin site "
            + (terminals.isEmpty() ? "(none)" : terminals.get(0).toShortString()) + (terminals.size() > 1 ? " +" + (terminals.size() - 1) : ""));
        check(otherKind == 0, name + ": no other terminal there (" + otherKind + ")");
        return negative;
    }
}
