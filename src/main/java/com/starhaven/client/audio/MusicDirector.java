package com.starhaven.client.audio;

import com.starhaven.client.ClientState;
import com.starhaven.mars.ClientWeatherView;
import com.starhaven.registry.ModSounds;
import com.starhaven.survival.Breathing;
import com.starhaven.survival.Oxygen;
import com.starhaven.survival.SurvivalTicker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Starhaven's music: chooses a playlist for where you are and what is happening, and plays it near-continuously with
 * crossfades (or with vanilla-style silences, a setting). Takes over from Minecraft's music manager in Starhaven's
 * places and, optionally, on Earth; elsewhere (and when switched off) the game's own music plays as before.
 * <p>
 * Restraint is built in: a new context must hold for a while before the music reacts (8 s for walking in and out of
 * habitats, 1 s for danger and travel, at once for a new world); a track that does not fit the new context still gets
 * at least 60 s unless the change is urgent; a track that fits keeps playing; tracks are drawn from a shuffle bag and
 * the last few are not repeated. Cues (launch, discovery, coming home) play at most once every ten minutes.
 */
public final class MusicDirector {

    /** A context: its playlist and extra tracks that may keep playing in it (e.g. the launch cue during travel). */
    private record Context(String key, List<String> playlist, Set<String> alsoFits, boolean urgent, int holdTicks) {
        boolean fits(String track) {
            return playlist.contains(track) || alsoFits.contains(track);
        }
    }

    private static final Map<String, List<String>> PLACES = new HashMap<>();

    static {
        PLACES.put("minecraft:overworld", List.of("home_ground", "long_summer", "earthrise"));
        PLACES.put("starhaven:moon", List.of("regolith", "tranquility", "earthrise"));
        PLACES.put("starhaven:earth_orbit", List.of("low_orbit", "station_lights", "tranquility"));
        PLACES.put("starhaven:lunar_orbit", List.of("low_orbit", "station_lights", "regolith"));
        PLACES.put("starhaven:mars_orbit", List.of("low_orbit", "station_lights", "rust_and_stars"));
        PLACES.put("starhaven:mars", List.of("red_horizon", "rust_and_stars"));
        PLACES.put("starhaven:vessel_interiors", List.of("wayfarer", "safe_harbour", "station_lights"));
        PLACES.put("starhaven:mercury", List.of("quicksilver", "tranquility"));
        PLACES.put("starhaven:venus", List.of("sulphur_veil", "tranquility"));
        PLACES.put("starhaven:asteroid_belt", List.of("drift_field", "long_haul"));
        PLACES.put("starhaven:jupiter_orbit", List.of("banded_giant", "low_orbit"));
        PLACES.put("starhaven:europa", List.of("glass_shell", "regolith"));
        PLACES.put("starhaven:saturn_orbit", List.of("ringlight", "low_orbit"));
        PLACES.put("starhaven:titan", List.of("amber_haze", "tranquility"));
        PLACES.put("starhaven:enceladus", List.of("snowlight", "regolith"));
        PLACES.put("starhaven:viridia", List.of("canopy", "first_signal"));
        PLACES.put("starhaven:neridia", List.of("abyssal", "under_the_ice"));
        PLACES.put("starhaven:aetheris", List.of("prism_choir", "first_signal"));
        PLACES.put("starhaven:vulkar", List.of("vulkar_forge", "sulphur_veil"));
    }

    /** Stage 6: by planet id (when the dimension id has no entry) and by star (any other place around that star). */
    public static final Map<String, List<String>> PLANETS = new HashMap<>();
    public static final Map<String, List<String>> STARS = new HashMap<>();

    static {
        PLANETS.put("zephyria", List.of("zephyr_isles", "aurora_veil"));
        PLANETS.put("aurora", List.of("aurora_veil", "zephyr_isles"));
        PLANETS.put("pelagia", List.of("zephyr_isles", "abyssal", "aurora_veil"));
        PLANETS.put("ferrus", List.of("black_glass", "rust_and_stars"));
        PLANETS.put("tempest", List.of("black_glass", "dust_front"));
        PLANETS.put("infernum", List.of("black_glass", "vulkar_forge"));
        PLANETS.put("noctis", List.of("nyx_nocturne", "aurora_veil"));
        PLANETS.put("glacius", List.of("nyx_nocturne", "snowlight"));
        PLANETS.put("umbra", List.of("nyx_nocturne", "deep_field"));
        STARS.put("halcyon", List.of("first_signal", "canopy", "prism_choir", "low_orbit"));
        STARS.put("elysian", List.of("zephyr_isles", "aurora_veil", "first_signal"));
        STARS.put("obsidian", List.of("black_glass", "vulkar_forge", "sulphur_veil"));
        STARS.put("nyx", List.of("nyx_nocturne", "deep_field", "tranquility"));
    }

    private static final List<String> UNKNOWN_PLACE = List.of("tranquility", "low_orbit");
    private static final List<String> INTERSTELLAR = List.of("light_years", "long_haul", "deep_field");
    private static final List<String> ODYSSEY = List.of("hearth_of_stars", "homeward", "safe_harbour", "station_lights");
    private static final List<String> ODYSSEY_DEPARTURE = List.of("odyssey");
    private static final List<String> DERELICT = List.of("ghost_ship", "deep_field");
    private static final List<String> OBSERVATION = List.of("deep_field", "light_years", "tranquility");
    private static final int RETURN_AFTER = 3 * 60 * 20;
    private static final List<String> HABITAT = List.of("safe_harbour", "hearthlight", "station_lights");
    private static final List<String> MARS_HABITAT = List.of("hearthlight", "safe_harbour");
    private static final List<String> VESSEL = List.of("wayfarer", "safe_harbour", "station_lights");
    private static final List<String> TRAVEL = List.of("long_haul", "between_worlds");
    private static final List<String> STORM = List.of("dust_front", "pressure_drop");
    private static final List<String> DANGER = List.of("pressure_drop");
    private static final int MIN_DWELL = 60 * 20;
    private static final int CUE_COOLDOWN = 10 * 60 * 20;

    private static final RandomSource RNG = RandomSource.create();
    private static final Deque<String> recent = new ArrayDeque<>();
    private static Track current;
    private static Context context;
    private static String pendingKey = "";
    private static int pendingTicks;
    private static int gap;
    private static String cue;
    private static long now, lastCue = -CUE_COOLDOWN, dangerUntil;
    private static String lastDim = "";
    private static boolean wasActive;
    private static boolean wasAboardOdyssey;
    private static long leftOdysseyAt = -1;

    private MusicDirector() {}

    /** One playing track: a streamed music instance with its own fade. */
    static final class Track extends AbstractTickableSoundInstance {
        final String name;
        final long startedAt;
        final int lengthTicks;
        private float fade, fadeStep;
        private boolean out;

        Track(String name, SoundEvent ev, float fadeInTicks) {
            super(ev, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
            this.name = name;
            this.startedAt = now;
            this.lengthTicks = Math.round(MusicTracks.seconds(name) * 20);
            this.looping = false;
            this.relative = true;
            this.attenuation = SoundInstance.Attenuation.NONE;
            this.fadeStep = 1f / Math.max(1f, fadeInTicks);
            this.volume = fadeInTicks <= 1 ? 1f : 0.001f;
            this.fade = this.volume;
        }

        void fadeOut(float ticks) {
            out = true;
            fadeStep = 1f / Math.max(1f, ticks);
        }

        int age() {
            return (int) (now - startedAt);
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            fade = Mth.clamp(fade + (out ? -fadeStep : fadeStep), 0f, 1f);
            volume = Math.max(0.001f, fade);
            if (out && fade <= 0f) stop();
        }
    }

    /** True while the director, not Minecraft's music manager, chooses the music. */
    public static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !AudioSettings.musicDirector()) return false;
        String dim = Places.id(mc.level);
        return Places.starhaven(dim) || dim.equals("minecraft:overworld") && AudioSettings.earthMusic();
    }

    public static void tick(Minecraft mc) {
        boolean act = active();
        if (act != wasActive) {
            AudioLog.log("music director {}", act ? "takes over" : "hands back to Minecraft's music");
            wasActive = act;
            if (!act) stop(60);
        }
        if (!act || mc.isPaused() || StarhavenAudio.settling()) return;
        now++;
        LocalPlayer p = mc.player;
        String dim = Places.id(mc.level);
        boolean newWorld = !dim.equals(lastDim);
        if (newWorld) lastDim = dim;
        boolean aboard = AudioHooks.aboardOdyssey();
        if (aboard != wasAboardOdyssey) {
            if (!aboard) leftOdysseyAt = now;
            else if (leftOdysseyAt >= 0 && now - leftOdysseyAt >= RETURN_AFTER) cue("homeward", "returning to the flagship");
            wasAboardOdyssey = aboard;
        }
        Context want = decide(mc, p, dim);
        if (context == null || !want.key().equals(context.key())) {
            if (!want.key().equals(pendingKey)) {
                pendingKey = want.key();
                pendingTicks = 0;
            }
            if (newWorld || context == null || ++pendingTicks >= want.holdTicks()) enter(want, newWorld);
        } else {
            pendingKey = want.key();
            pendingTicks = 0;
        }
        // a track that does not fit any more yields after its minimum time (urgent contexts already took over)
        if (current != null && cue == null && !context.fits(current.name) && current.age() >= MIN_DWELL) {
            AudioLog.log("music: {} has had its minute and does not fit {}: crossfade", current.name, context.key());
            next(120);
        }
        if (current != null && current.age() >= current.lengthTicks) {
            AudioLog.log("music: {} ended after {} s", current.name, current.age() / 20);
            current = null;
            cue = null;
            gap = AudioSettings.silenceGaps() ? 1200 + RNG.nextInt(2400) : 60 + RNG.nextInt(160);
            AudioLog.log("music: silence of {} s before the next track", gap / 20);
        }
        if (current == null && --gap <= 0) next(context.urgent() ? 40 : 1);
    }

    private static Context decide(Minecraft mc, LocalPlayer p, String dim) {
        if (ClientState.inTransit(mc.level.getGameTime())) {
            if (AudioHooks.interstellar()) return new Context("interstellar", INTERSTELLAR, Set.of("ignition", "odyssey"), true, 20);
            return new Context("travel", TRAVEL, Set.of("ignition", "odyssey"), true, 20);
        }
        boolean storm = dim.equals("starhaven:mars") && (ClientWeatherView.phase() == 2 || ClientWeatherView.intensity() > 0.5f);
        boolean gasping = ClientState.air == Breathing.Air.VACUUM && Oxygen.wearsFullSuit(p) && Oxygen.total(p) <= SurvivalTicker.WARN_CRITICAL;
        if (storm || gasping) dangerUntil = now + 600;                       // stays tense for 30 s after it passes
        if (storm || dangerUntil > now && context != null && context.key().equals("danger-storm")) {
            return new Context("danger-storm", STORM, Set.of(), true, 20);
        }
        if (gasping || dangerUntil > now && context != null && context.key().equals("danger")) {
            return new Context("danger", DANGER, Set.of("dust_front"), true, 20);
        }
        List<String> place = placeList(dim);
        String site = AudioHooks.site(dim, p.blockPosition());
        if (site != null) return siteContext(site);
        if (AudioHooks.aboardOdyssey()) {
            if (AudioHooks.vesselState().equals("LAUNCHING")) {
                return new Context("odyssey_departure", ODYSSEY_DEPARTURE, Set.copyOf(ODYSSEY), false, 20);
            }
            var v = AudioHooks.vessel();
            String parked = v == null ? null : AudioHooks.site("starhaven:" + v.getString("planet"), null);
            if (parked != null) return siteContext(parked);              // the Odyssey at a deep-space site
            return new Context("odyssey", ODYSSEY, Set.of("odyssey", "homeward"), false, 160);
        }
        if (ClientState.air == Breathing.Air.VESSEL || dim.equals("starhaven:vessel_interiors")) {
            return new Context("vessel", VESSEL, Set.of(), false, 160);
        }
        if (ClientState.air == Breathing.Air.HABITAT) {
            return new Context("habitat:" + dim, dim.equals("starhaven:mars") ? MARS_HABITAT : HABITAT, Set.copyOf(place), false, 160);
        }
        if (p.isEyeInFluid(FluidTags.WATER) && dim.equals("starhaven:europa")) {
            return new Context("underwater:" + dim, List.of("under_the_ice"), Set.copyOf(place), false, 160);
        }
        return new Context("place:" + dim, place, Set.of(), false, 160);
    }

    /** A place's playlist: by dimension id, else by planet id, else by the planet's star, else a quiet default. */
    private static List<String> placeList(String dim) {
        List<String> l = PLACES.get(dim);
        if (l != null) return l;
        String planet = AudioHooks.planetId(dim);
        l = PLANETS.get(planet);
        if (l != null) return l;
        return STARS.getOrDefault(AudioHooks.starOf(planet), UNKNOWN_PLACE);
    }

    private static Context siteContext(String site) {
        boolean wreck = site.equals("derelict") || site.equals("station");
        return new Context((wreck ? "derelict:" : "deep_space_observation:") + site, wreck ? DERELICT : OBSERVATION,
            Set.of(), false, 160);
    }

    private static void enter(Context want, boolean newWorld) {
        AudioLog.log("music context {} -> {}{}", context == null ? "(none)" : context.key(), want.key(),
            want.urgent() ? " (urgent)" : newWorld ? " (new world)" : "");
        boolean arrival = context != null && (context.key().equals("travel") || context.key().equals("interstellar"))
            && !want.urgent();
        context = want;
        pendingTicks = 0;
        if (arrival && want.key().equals("place:minecraft:overworld")) {   // the journey ends at home
            cue("home_ground", "coming home");
            return;
        }
        if (arrival && current != null && !want.fits(current.name)) {    // arriving somewhere: its music, now
            cue = null;
            next(100);
            return;
        }
        if (cue != null && !want.urgent()) return;                          // a cue plays out unless it is urgent
        if (current == null) {
            gap = Math.min(gap, newWorld ? 40 : want.urgent() ? 20 : gap);
            return;
        }
        if (want.fits(current.name)) return;
        if (want.urgent() || newWorld || current.age() >= MIN_DWELL) {
            cue = null;
            next(want.urgent() ? 60 : 100);
        }
    }

    /** Crossfade (or start) to the next track of the context, or to the pending cue. */
    private static void next(int fadeTicks) {
        String name = cue != null && (current == null || !cue.equals(current.name)) ? cue : pick(context.playlist());
        play(name, fadeTicks);
    }

    private static void cue(String track, String why) {
        if (now - lastCue < CUE_COOLDOWN || current != null && current.name.equals(track)) {
            AudioLog.log("music cue {} ({}) skipped: too soon or already playing", track, why);
            return;
        }
        if (context != null && context.urgent()) {
            AudioLog.log("music cue {} ({}) skipped: {} takes precedence", track, why, context.key());
            return;
        }
        lastCue = now;
        cue = track;
        AudioLog.log("music cue {} ({})", track, why);
        play(track, 80);
    }

    private static String pick(List<String> list) {
        List<String> fresh = list.stream().filter(t -> !recent.contains(t)).toList();
        List<String> from = fresh.isEmpty() ? list : fresh;
        String t = from.get(RNG.nextInt(from.size()));
        if (current != null && t.equals(current.name) && list.size() > 1) t = list.get((list.indexOf(t) + 1) % list.size());
        return t;
    }

    private static void play(String name, int fadeTicks) {
        SoundEvent ev = ModSounds.MUSIC_TRACKS.get(name);
        if (ev == null) return;
        if (current != null) {
            current.fadeOut(fadeTicks);
            AudioLog.log("music: fade out {} over {} s", current.name, fadeTicks / 20f);
        }
        current = new Track(name, ev, current == null ? Math.max(1, fadeTicks) : fadeTicks);
        Minecraft.getInstance().getSoundManager().play(current);
        recent.addLast(name);
        while (recent.size() > 3) recent.removeFirst();
        AudioLog.log("music: start {} ({} s) in {}", name, Math.round(MusicTracks.seconds(name)), context == null ? "-" : context.key());
    }

    // ------------------------------------------------------------------ cues from the other managers

    public static void onLaunch() {
        if (active()) cue("ignition", "launch");
    }

    public static void onDiscovery() {
        if (active()) cue("first_signal", "discovery");
    }

    /** The Odyssey starts a journey with the player aboard: its theme. */
    public static void onOdysseyDeparture() {
        if (active()) cue("odyssey", "odyssey departure");
    }

    /** Fade out what plays (leaving the director's places) or cut it (leaving the world). */
    public static void stop(int fadeTicks) {
        if (current != null) {
            if (fadeTicks <= 1) Minecraft.getInstance().getSoundManager().stop(current);
            else current.fadeOut(fadeTicks);
            AudioLog.log("music: stop {}", current.name);
        }
        current = null;
        cue = null;
        context = null;
        gap = 0;
    }

    /** Leaving the world: forget everything. */
    public static void reset() {
        stop(1);
        lastDim = "";
        wasActive = false;
        wasAboardOdyssey = false;
        leftOdysseyAt = -1;
        recent.clear();
    }
}
