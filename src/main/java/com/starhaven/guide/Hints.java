package com.starhaven.guide;

import com.starhaven.network.ModNetwork;
import com.starhaven.registry.ModAttachments;
import com.starhaven.survival.PlayerData;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * Contextual guidance: the first time something matters, a short hint appears on screen (and stays readable in the
 * PDA). Each hint is shown once per player. Text: {@code hint.starhaven.<id>.title} / {@code .text}.
 */
public final class Hints {

    /** In the order they are listed in the PDA. (radiation, jovian_storm and radiation_leak went with radiation; a
     *  player who saw them keeps the id in their saved list, harmlessly unlisted.) */
    public static final List<String> ALL = List.of(
        "welcome", "first_iron", "fabricator", "spacesuit", "electricity", "refinery", "skylark_kit", "cockpit",
        "vacuum", "low_oxygen", "first_scan", "unlocked_titanium", "unlocked_ice", "builder", "habitat_air",
        "habitat_no_air", "airlock", "landed_moon", "landed_earth", "fuel_warning",
        "anorthosite", "abandoned_site", "research", "docking_port", "navigation", "orbit", "docking", "spacewalk",
        "crater_cold", "shipyard", "kestrel_built", "condor_built", "vessel_built", "vessel_aboard",
        "mars_prep", "mars_arrival", "mars_cold", "dust_storm", "hematite", "mars_ice", "detector", "beacon", "shelter",
        "rover_kit", "rover", "charging", "garage", "vehicle_transport", "exosuit",
        // Stage 5: the first-habitat guide (step 7 is the refill station's own hint)
        "ls_sealed", "ls_power", "ls_water", "ls_generator", "ls_storage", "ls_distributor", "refill_station", "ls_reserve", "local_flight", "geyser_danger", "interstellar_route", "elevator",
        // Stage 6: the Odyssey flagship
        "odyssey_yard", "odyssey_aboard", "odyssey_life_support", "odyssey_bridge", "odyssey_journey", "odyssey_bays", "odyssey_berth",
        // Stage 6D: the galaxy
        "deep_space_observatory", "new_star_charted",
        // Stage 6G: Nyx
        "arrive_nyx_orbit", "arrive_noctis", "arrive_glacius", "arrive_umbra", "glacius_deep_cold", "gravity_well",
        // Stage 6D: propulsion and route plans
        "route_plan", "fusion_journey", "fold_journey",
        // Stage 6I: infrastructure
        "fusion_reactor", "transport_hub", "hub_mooring", "science_project",
        // Stage 6H: deep space
        "deep_space_survey", "arrive_derelict_field", "arrive_abandoned_station", "arrive_elysian_derelict", "arrive_ember_nebula",
        "arrive_erebus_black_hole", "ship_log", "hull_breach", "power_arcs", "anomaly", "tidal_zone",
        // Stage 7E: ancient ruins
        "ancient_ruin", "ancient_ward", "ancient_guardian",
        // Stage 7F: wildlife, farming and cooking
        "galley", "wildlife_temper", "alien_farming", "discovery_log",
        // Stage 7H: hand-built rooms, room purposes, environmental events
        "atmosphere_controller", "room_purposes", "solar_flare", "meteor_shower",
        // Stage 7K: the launch countdown, landing-pad trips, orbital repositioning
        "launch_countdown", "pad_trips", "orbital_reposition", "derelict_sighted",
        // Stage 7I: the Stage 7 systems that had no first-time hint (7C landforms, 7D equipment, 7F potions, 7G automation)
        "landforms", "planetary_equipment", "wild_potions", "automation", "excavator", "auto_fabricator");

    private Hints() {}

    public static void show(ServerPlayer player, String id) {
        PlayerData data = player.getAttachedOrCreate(ModAttachments.PLAYER);
        if (data.hasSeenHint(id)) return;
        player.setAttached(ModAttachments.PLAYER, data.withHint(id));
        ModNetwork.sendHint(player, id);
    }
}
