package com.starhaven.client.audio;

import com.starhaven.client.ClientState;
import com.starhaven.mars.ClientWeatherView;
import com.starhaven.registry.ModSounds;
import com.starhaven.survival.Breathing;
import com.starhaven.survival.Oxygen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Soundscapes. Each place (keyed by dimension id string, so planned worlds work when they are added) has an outdoor bed
 * and seeded one-shot details; inside a pressurised habitat or vessel the bed is the habitat's ventilation and distant
 * machinery; sealed in the suit on an airless world it is the suit's own near-silence; under water it is the deep-water
 * bed. Beds are exact loops that crossfade over about a second when the context changes (a context must hold for half a
 * second first, so an airlock door does not flicker them). At most three beds play at once.
 */
public final class Ambience {

    /** One-shot detail: event, volume, min and max gap in ticks, positional (true: 8-24 blocks away). */
    private record Detail(SoundEvent ev, float volume, int min, int max, boolean around) {}

    /** A place's outdoor soundscape: its bed (may be null), the bed's volume and its details. */
    private record Scape(SoundEvent bed, float volume, List<Detail> details) {}

    private static final Map<String, Scape> PLACES = new HashMap<>();
    /** Stage 6: by planet id (looked up when the dimension id has no entry), so a new world needs only a row here. */
    private static final Map<String, Scape> PLANETS = new HashMap<>();
    /** Stage 6: deep-space sites by kind (see {@link AudioHooks#DEEP_SPACE_SITE}). */
    private static final Map<String, Scape> SITES = new HashMap<>();
    /** Aboard the Odyssey: the drive felt through the hull (rooms add their own loops: {@link OdysseyAcoustics}). */
    private static final Scape ODYSSEY = new Scape(ModSounds.ODYSSEY_ENGINE_DEEP, 0.45f,
        List.of(new Detail(ModSounds.ODYSSEY_VIBRATION, 0.3f, 900, 2400, true)));
    private static final Scape SUIT = new Scape(ModSounds.AMBIENT_SUIT, 0.5f,
        List.of(new Detail(ModSounds.AMBIENT_SUIT_DETAIL, 0.5f, 500, 1400, false)));
    private static final Scape HABITAT = new Scape(ModSounds.AMBIENT_HABITAT, 0.55f,
        List.of(new Detail(ModSounds.AMBIENT_HABITAT_DETAIL, 0.5f, 400, 1200, false)));   // inside the walls with you
    private static final Scape UNDERWATER = new Scape(ModSounds.AMBIENT_UNDERWATER, 0.6f,
        List.of(new Detail(ModSounds.CREATURE_LEVIATHAN_CALL, 0.5f, 3000, 7000, true),
            new Detail(ModSounds.CREATURE_SMALL_FISH_BUBBLES, 0.5f, 300, 900, true)));

    static {
        PLACES.put("minecraft:overworld", new Scape(ModSounds.AMBIENT_EARTH, 0.35f,
            List.of(new Detail(ModSounds.AMBIENT_EARTH_BIRD, 0.45f, 200, 700, true))));
        PLACES.put("starhaven:moon", new Scape(null, 0f, List.of()));
        PLACES.put("starhaven:mercury", new Scape(null, 0f, List.of(new Detail(ModSounds.AMBIENT_METAL_TICK, 0.6f, 200, 600, true))));
        PLACES.put("starhaven:venus", new Scape(ModSounds.VENUS_WIND, 0.45f, List.of(new Detail(ModSounds.AMBIENT_RUMBLE, 0.7f, 500, 1500, true))));
        PLACES.put("starhaven:mars", new Scape(ModSounds.AMBIENT_MARS_WIND, 0.4f, List.of()));
        PLACES.put("starhaven:asteroid_belt", new Scape(null, 0f, List.of(new Detail(ModSounds.AMBIENT_DISTANT_MINING, 0.6f, 400, 1200, true))));
        PLACES.put("starhaven:europa", new Scape(null, 0f, List.of(new Detail(ModSounds.AMBIENT_ICE_CRACK, 0.6f, 300, 1000, true),
            new Detail(ModSounds.EUROPA_ICE_CREAK, 0.5f, 600, 1600, true))));
        PLACES.put("starhaven:titan", new Scape(ModSounds.AMBIENT_TITAN_WIND, 0.45f, List.of(new Detail(ModSounds.AMBIENT_LIQUID, 0.5f, 200, 700, true))));
        PLACES.put("starhaven:enceladus", new Scape(null, 0f, List.of(new Detail(ModSounds.AMBIENT_ICE_CRACK, 0.5f, 300, 900, true),
            new Detail(ModSounds.GEYSER_BURST, 0.35f, 900, 2400, true))));
        PLACES.put("starhaven:viridia", new Scape(ModSounds.AMBIENT_VIRIDIA, 0.5f, List.of(
            new Detail(ModSounds.CREATURE_FOREST_CRITTER_CHIRP, 0.5f, 120, 500, true),
            new Detail(ModSounds.CREATURE_GLIDER_WHISTLE, 0.4f, 600, 1800, true))));
        PLACES.put("starhaven:neridia", new Scape(ModSounds.AMBIENT_SURF, 0.5f, List.of(
            new Detail(ModSounds.CREATURE_GLIDER_WHISTLE, 0.35f, 700, 2000, true))));
        PLACES.put("starhaven:aetheris", new Scape(ModSounds.AMBIENT_AETHERIS, 0.5f, List.of(
            new Detail(ModSounds.CREATURE_CRYSTAL_CHIME, 0.45f, 300, 1000, true))));
        PLACES.put("starhaven:vulkar", new Scape(ModSounds.AMBIENT_VULKAR, 0.55f, List.of(
            new Detail(ModSounds.AMBIENT_ERUPTION, 0.8f, 900, 2400, true),
            new Detail(ModSounds.CREATURE_LAVA_BEAST_RUMBLE, 0.4f, 1500, 4000, true))));
        // Stage 6: Elysian, Obsidian and Nyx (planet ids; unknown ids simply never match) ...
        PLANETS.put("zephyria", new Scape(ModSounds.AMBIENT_ZEPHYRIA, 0.5f, List.of(
            new Detail(ModSounds.CREATURE_GLIDER_WHISTLE, 0.4f, 500, 1600, true))));
        PLANETS.put("aurora", new Scape(ModSounds.AMBIENT_AURORA, 0.5f, List.of(
            new Detail(ModSounds.CREATURE_CRYSTAL_CHIME, 0.3f, 400, 1200, true),
            new Detail(ModSounds.CREATURE_FOREST_CRITTER_CHIRP, 0.35f, 300, 900, true))));
        PLANETS.put("pelagia", new Scape(ModSounds.AMBIENT_PELAGIA, 0.55f, List.of(
            new Detail(ModSounds.CREATURE_GLIDER_WHISTLE, 0.3f, 900, 2400, true))));
        PLANETS.put("ferrus", new Scape(ModSounds.AMBIENT_FERRUS, 0.5f, List.of(
            new Detail(ModSounds.AMBIENT_METAL_GROAN, 0.55f, 500, 1500, true),
            new Detail(ModSounds.AMBIENT_METAL_TICK, 0.4f, 300, 900, true))));
        PLANETS.put("tempest", new Scape(ModSounds.AMBIENT_TEMPEST, 0.55f, List.of(
            new Detail(ModSounds.AMBIENT_LIGHTNING, 0.8f, 400, 1400, true),
            new Detail(ModSounds.AMBIENT_STATIC_BURST, 0.5f, 150, 600, true))));
        PLANETS.put("infernum", new Scape(ModSounds.AMBIENT_INFERNUM, 0.55f, List.of(
            new Detail(ModSounds.AMBIENT_MAGMA_BURST, 0.6f, 300, 1000, true),
            new Detail(ModSounds.AMBIENT_ERUPTION, 0.7f, 1500, 4000, true))));
        PLANETS.put("noctis", new Scape(ModSounds.AMBIENT_NOCTIS, 0.5f, List.of(
            new Detail(ModSounds.AMBIENT_GLOW_CHIRP, 0.45f, 160, 600, true))));
        PLANETS.put("glacius", new Scape(ModSounds.AMBIENT_GLACIUS, 0.5f, List.of(
            new Detail(ModSounds.AMBIENT_ICE_GROAN, 0.6f, 600, 1800, true),
            new Detail(ModSounds.AMBIENT_ICE_CRACK, 0.5f, 300, 1000, true))));
        PLANETS.put("umbra", new Scape(ModSounds.AMBIENT_UMBRA, 0.5f, List.of(
            new Detail(ModSounds.AMBIENT_GRAVITY_PULSE, 0.55f, 500, 1600, true))));
        // ... and the deep-space sites
        SITES.put("derelict", new Scape(ModSounds.AMBIENT_DERELICT, 0.55f, List.of(
            new Detail(ModSounds.AMBIENT_DERELICT_CREAK, 0.6f, 200, 800, true))));
        SITES.put("station", new Scape(ModSounds.AMBIENT_DERELICT, 0.4f, List.of(
            new Detail(ModSounds.AMBIENT_DERELICT_CREAK, 0.5f, 300, 1000, true),
            new Detail(ModSounds.ODYSSEY_VIBRATION, 0.3f, 600, 1800, true))));
        SITES.put("nebula", new Scape(ModSounds.AMBIENT_NEBULA, 0.5f, List.of(
            new Detail(ModSounds.AMBIENT_STATIC_BURST, 0.25f, 400, 1400, true))));
        SITES.put("black_hole", new Scape(ModSounds.AMBIENT_BLACK_HOLE, 0.55f, List.of(
            new Detail(ModSounds.AMBIENT_GRAVITY_PULSE, 0.5f, 500, 1500, true))));
        SITES.put("anomaly", new Scape(ModSounds.AMBIENT_UMBRA, 0.45f, List.of(
            new Detail(ModSounds.AMBIENT_GRAVITY_PULSE, 0.4f, 600, 1800, true))));
    }

    /** A place's outdoor soundscape: by dimension id, else by planet id; a deep-space site overrides both. */
    private static Scape placeScape(String dim, String site) {
        if (site != null && SITES.containsKey(site)) return SITES.get(site);
        Scape s = PLACES.get(dim);
        if (s == null) s = PLANETS.get(AudioHooks.planetId(dim));
        return s;
    }

    private static final RandomSource RNG = RandomSource.create();
    private static final Map<SoundEvent, LoopSound> beds = new HashMap<>();
    private static final Map<Detail, int[]> nextDetail = new HashMap<>();
    private static String context = "";
    private static String pending = "";
    private static int pendingTicks;
    private static Scape[] layers = new Scape[0];
    private static float[] layerVolumes = new float[0];

    private Ambience() {}

    public static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || !p.isAlive()) return;
        String dim = Places.id(mc.level);
        Breathing.Air air = ClientState.air;
        boolean underwater = p.isEyeInFluid(FluidTags.WATER) && !dim.equals("minecraft:overworld");
        boolean inside = air == Breathing.Air.HABITAT || air == Breathing.Air.VESSEL;
        boolean sealed = air == Breathing.Air.VACUUM && Oxygen.wearsFullSuit(p);
        boolean cab = air == Breathing.Air.COCKPIT || air == Breathing.Air.VEHICLE;
        String site = AudioHooks.site(dim, p.blockPosition());
        boolean odyssey = inside && AudioHooks.aboardOdyssey();
        String ctx = dim + (site == null ? "" : "@" + site) + (underwater ? "|water" : odyssey ? "|odyssey" : inside ? "|inside"
            : cab ? "|cab" : sealed ? "|suit" : "|open");
        if (!ctx.equals(pending)) {
            pending = ctx;
            pendingTicks = 0;
        }
        if (!ctx.equals(context) && ++pendingTicks >= 10) switchTo(mc, ctx, dim, site, underwater, inside, odyssey, sealed, cab);
        // beds follow the weather (the Mars storm has its own wind) and the time of day (Earth's birds sleep)
        for (int i = 0; i < layers.length; i++) {
            Scape s = layers[i];
            if (s.bed() == null) continue;
            LoopSound l = beds.get(s.bed());
            if (l == null) continue;
            float v = layerVolumes[i];
            if (s.bed() == ModSounds.AMBIENT_MARS_WIND) v *= 1f - ClientWeatherView.intensity();
            if (s.bed() == ModSounds.AMBIENT_EARTH) v *= outdoors(mc, p) ? 1f : 0.15f;
            if (s.bed() == ModSounds.ODYSSEY_ENGINE_DEEP && AudioHooks.interstellar()) v *= 1.5f;   // the drive works hard
            l.target(v, 1f);
        }
        details(mc, p);
    }

    private static boolean outdoors(Minecraft mc, LocalPlayer p) {
        return mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getBlockX(), p.getBlockZ()) <= p.getEyeY() + 1
            && !mc.level.isRaining();
    }

    private static void switchTo(Minecraft mc, String ctx, String dim, String site, boolean underwater, boolean inside,
                                 boolean odyssey, boolean sealed, boolean cab) {
        AudioLog.log("ambience context {} -> {}", context.isEmpty() ? "(none)" : context, ctx);
        context = ctx;
        Scape place = placeScape(dim, site);
        if (place == null && Places.starhaven(dim)) place = new Scape(null, 0, List.of());
        if (underwater) {
            layers = new Scape[]{UNDERWATER};
            layerVolumes = new float[]{UNDERWATER.volume()};
        } else if (odyssey) {
            layers = new Scape[]{ODYSSEY};
            layerVolumes = new float[]{ODYSSEY.volume()};
        } else if (inside) {
            layers = new Scape[]{HABITAT};
            layerVolumes = new float[]{HABITAT.volume()};
        } else if (cab) {
            layers = place == null || place.bed() == null ? new Scape[0] : new Scape[]{new Scape(place.bed(), place.volume() * 0.3f, List.of())};
            layerVolumes = layers.length == 0 ? new float[0] : new float[]{layers[0].volume()};
        } else if (place != null) {
            boolean airless = Places.airless(dim) || site != null;
            if (sealed && airless) {
                layers = new Scape[]{SUIT, place};
                layerVolumes = new float[]{SUIT.volume(), place.volume()};
            } else if (sealed) {                                     // a suit on a world with air: the suit, quieter
                layers = new Scape[]{place, SUIT};
                layerVolumes = new float[]{place.volume(), SUIT.volume() * 0.5f};
            } else {
                layers = new Scape[]{place};
                layerVolumes = new float[]{place.volume()};
            }
        } else {
            layers = new Scape[0];
            layerVolumes = new float[0];
        }
        // release beds no longer wanted, start the new ones (silent; they fade in)
        java.util.Set<SoundEvent> want = new java.util.HashSet<>();
        for (Scape s : layers) if (s.bed() != null) want.add(s.bed());
        for (Iterator<Map.Entry<SoundEvent, LoopSound>> it = beds.entrySet().iterator(); it.hasNext(); ) {
            var e = it.next();
            if (!want.contains(e.getKey())) {
                e.getValue().release();
                it.remove();
            }
        }
        for (SoundEvent ev : want) {
            if (beds.containsKey(ev)) continue;
            LoopSound l = new LoopSound("bed " + ev.getLocation().getPath(), ev, SoundSource.AMBIENT, null, true, 20);
            beds.put(ev, l);
            mc.getSoundManager().play(l);
            AudioLog.log("loop bed start {}", ev.getLocation().getPath());
        }
        nextDetail.clear();
    }

    private static void details(Minecraft mc, LocalPlayer p) {
        for (Scape s : layers) {
            for (Detail d : s.details()) {
                int[] left = nextDetail.get(d);
                if (left == null) {
                    left = new int[]{d.min() / 2 + RNG.nextInt(Math.max(1, d.max() - d.min()))};
                    nextDetail.put(d, left);
                }
                if (--left[0] <= 0) {
                    left[0] = d.min() + RNG.nextInt(Math.max(1, d.max() - d.min()));
                    if (d.ev() == ModSounds.AMBIENT_EARTH_BIRD && (!mc.level.isDay() || !outdoors(mc, p))) continue;
                    if (d.around()) {
                        double a = RNG.nextDouble() * Math.PI * 2, r = 8 + RNG.nextDouble() * 16;
                        Sfx.play(Sfx.at(d.ev(), SoundSource.AMBIENT, d.volume(), 0.9f + 0.2f * RNG.nextFloat(),
                            p.getX() + Math.cos(a) * r, p.getEyeY() + RNG.nextDouble() * 6 - 2, p.getZ() + Math.sin(a) * r));
                    } else {
                        Sfx.play(Sfx.head(d.ev(), SoundSource.AMBIENT, d.volume(), 0.95f + 0.1f * RNG.nextFloat()));
                    }
                }
            }
        }
    }

    /** Stop everything at once (death, dimension change, leaving the world). */
    public static void stopAll() {
        for (LoopSound l : beds.values()) l.kill();
        beds.clear();
        context = "";
        pending = "";
        layers = new Scape[0];
        layerVolumes = new float[0];
        nextDetail.clear();
    }
}
