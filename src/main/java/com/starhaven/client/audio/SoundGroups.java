package com.starhaven.client.audio;

import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;

import java.util.HashMap;
import java.util.Map;

/** Which of Starhaven's audio groups a sound belongs to (by its event id), and whether vacuum may muffle it. */
public final class SoundGroups {

    /** Starhaven ids -> group (a null value: no group). Other mods' and vanilla sounds have no group. */
    private static final Map<ResourceLocation, AudioSettings.Group> CACHE = new HashMap<>();

    private SoundGroups() {}

    public static AudioSettings.Group of(ResourceLocation id) {
        if (!"starhaven".equals(id.getNamespace())) return null;
        AudioSettings.Group g = CACHE.get(id);
        if (g == null && !CACHE.containsKey(id)) {
            g = classify(id.getPath());
            CACHE.put(id, g);
        }
        return g;
    }

    static AudioSettings.Group classify(String p) {
        if (p.startsWith("music.")) return AudioSettings.Group.MUSIC;
        if (p.startsWith("breath.") || p.equals("oxygen.suit_pressurise") || p.equals("oxygen.refill")
            || p.equals("ambient.suit") || p.equals("ambient.suit_detail")) return AudioSettings.Group.BREATHING;
        if (p.equals("oxygen_low") || p.equals("oxygen_critical") || p.equals("oxygen.reserve") || p.equals("oxygen.tank_depleted")
            || p.equals("oxygen.escape") || p.equals("oxygen.hiss_leak") || p.equals("ship.fuel_warning")
            || p.equals("storm.warning")) return AudioSettings.Group.WARNINGS;
        if (p.startsWith("creature.")) return AudioSettings.Group.CREATURES;
        // Stage 6: the Odyssey's machines vs. its room tones; the interstellar drive is the vessel's
        if (p.equals("odyssey.engine_deep") || p.equals("odyssey.ventilation") || p.equals("odyssey.room_tone")
            || p.equals("odyssey.bridge") || p.equals("odyssey.hangar_field")) return AudioSettings.Group.AMBIENCE;
        if (p.startsWith("odyssey.")) return AudioSettings.Group.MACHINERY;
        if (p.startsWith("drive.")) return AudioSettings.Group.VEHICLES;
        if (p.startsWith("ambient.") || p.equals("storm.wind") || p.equals("venus.wind") || p.equals("europa.ice_creak")
            || p.equals("geyser.burst")) return AudioSettings.Group.AMBIENCE;
        if (p.startsWith("ship.") || p.equals("rover.motor") || p.equals("rover.start") || p.equals("rover.wheels")
            || p.equals("rover.suspension") || p.startsWith("exosuit.") || p.startsWith("submarine.") || p.equals("engine_roar")
            || p.equals("launch_ignition") || p.equals("touchdown") || p.equals("docking_clamp") || p.equals("transit_whoosh")) {
            return AudioSettings.Group.VEHICLES;
        }
        if (p.startsWith("machine") || p.equals("oxygen.generator") || p.equals("drill.asteroid") || p.equals("charging")
            || p.equals("rover.charge") || p.equals("refuel") || p.startsWith("airlock") || p.equals("build_module")
            || p.equals("dismantle_module") || p.equals("hatch")) return AudioSettings.Group.MACHINERY;
        return null;
    }

    /**
     * Sounds vacuum never muffles: music, non-positional and listener-relative sounds (UI, the helmet), and Starhaven's
     * breathing, suit and warning sounds.
     */
    public static boolean protectedFromVacuum(SoundInstance s) {
        SoundSource src = s.getSource();
        if (src == SoundSource.MUSIC || src == SoundSource.MASTER || src == SoundSource.VOICE || src == SoundSource.RECORDS) return true;
        if (s.isRelative() || s.getAttenuation() == SoundInstance.Attenuation.NONE) return true;
        AudioSettings.Group g = of(s.getLocation());
        return g == AudioSettings.Group.BREATHING || g == AudioSettings.Group.WARNINGS || g == AudioSettings.Group.MUSIC;
    }
}
