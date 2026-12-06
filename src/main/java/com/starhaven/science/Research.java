package com.starhaven.science;

import com.starhaven.discovery.Discoveries;
import com.starhaven.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

/**
 * Research projects. Each one analyses a physical sample you found while exploring (no research points, no waiting
 * timers beyond a short analysis) and unlocks blueprints. Completed research is stored with your discoveries.
 */
public enum Research {
    ORBITAL_CONSTRUCTION(() -> ModItems.PROBE_DATA_CORE, 1, List.of()),
    LUNAR_GEOLOGY(() -> ModItems.ANORTHOSITE, 4, List.of()),
    ROVER_SYSTEMS(() -> ModItems.ROVER_DRIVE_UNIT, 1, List.of()),
    LIFE_SUPPORT(() -> ModItems.OUTPOST_RESEARCH_LOG, 1, List.of()),
    DEEP_SPACE(() -> ModItems.PHOTONIC_CRYSTAL, 2, List.of("research_orbital_construction", "research_rover_systems")),
    // Stage 3: Mars. Every sample has a reliable source: hematite ore everywhere, the Martian air itself, and sites that
    // repeat in every 2x2 block of 256-block cells.
    MARTIAN_GEOLOGY(() -> ModItems.HEMATITE_CONCRETION, 2, List.of()),
    WATER_PROSPECTING(() -> ModItems.SURVEY_RECORDS, 1, List.of()),
    ATMOSPHERIC_CHEMISTRY(() -> ModItems.ATMOSPHERIC_SAMPLE, 1, List.of()),
    VEHICLE_LOGISTICS(() -> ModItems.VEHICLE_BAY_SCHEMATICS, 1, List.of("research_rover_systems")),
    EXOSUIT_ENGINEERING(() -> ModItems.EXOSUIT_ACTUATOR_DATA, 1, List.of("research_rover_systems")),
    // Stage 4: the solar system. Each destination's abandoned site holds one sample (one site per 320-block cell,
    // always one near the origin); iridium comes from metallic asteroids.
    EXTREME_ENVIRONMENTS(() -> ModItems.THERMAL_SURVEY_DATA, 1, List.of()),
    PRESSURE_ENGINEERING(() -> ModItems.PROBE_TELEMETRY, 1, List.of("research_extreme_environments")),
    ASTEROID_MINING(() -> ModItems.MINING_SURVEY_LOG, 1, List.of()),
    DEEP_SPACE_PROPULSION(() -> ModItems.RAW_IRIDIUM, 2, List.of("research_deep_space")),
    /** Shown as "Jovian Magnetosphere" since radiation was removed (id kept): unlocks the Jovian Energy Cell recipe. */
    JOVIAN_RADIATION(() -> ModItems.MAGNETOSPHERE_DATA, 1, List.of()),
    OCEANOGRAPHY(() -> ModItems.OCEAN_SAMPLES, 1, List.of("research_pressure_engineering")),
    RING_DYNAMICS(() -> ModItems.RING_PARTICLE_DATA, 1, List.of()),
    HYDROCARBON_CHEMISTRY(() -> ModItems.HYDROCARBON_SAMPLES, 1, List.of()),
    CRYOGENICS(() -> ModItems.PLUME_CRYSTAL, 1, List.of()),
    // Stage 5D: Halcyon. Every survey-probe wreck in the system holds a log (one always near where a ship comes in).
    HALCYON_SURVEY(() -> com.starhaven.halcyon.HalcyonItems.SURVEY_PROBE_LOG, 1, List.of()),
    // Stage 6E: Elysian. Each world's Pathfinder research site holds its world's sample (one site per 320-block cell,
    // always one 96-160 blocks from where ships come in).
    ZEPHYRIAN_AEROLOGY(() -> com.starhaven.elysian.ElysianItems.AEROSTAT_LOG, 1, List.of()),
    AURORA_BIOLOGY(() -> com.starhaven.elysian.ElysianItems.BIOSURVEY_SAMPLE, 1, List.of()),
    PELAGIC_ECOLOGY(() -> com.starhaven.elysian.ElysianItems.REEF_SURVEY_CORE, 1, List.of()),
    // ---- Stage 6F: Obsidian. Each salvage site's recorder holds its world's sample (one site always near the landing).
    FERRUS_METALLURGY(() -> com.starhaven.obsidian.ObsidianItems.MINING_RIG_LOG, 1, List.of()),
    STORM_ELECTRICS(() -> com.starhaven.obsidian.ObsidianItems.STORM_STATION_LOG, 1, List.of()),
    THERMAL_ENGINEERING(() -> com.starhaven.obsidian.ObsidianItems.THERMAL_PROBE_CORE, 1, List.of()),
    // Stage 6G: Nyx. Each world's Deep Survey station holds its sample (one always near where a ship comes in).
    NOCTIS_ECOLOGY(() -> com.starhaven.nyx.NyxItems.NOCTIS_SPECIMEN, 1, List.of()),
    GLACIAL_CRYOGEOLOGY(() -> com.starhaven.nyx.NyxItems.ICE_CORE_SAMPLE, 1, List.of()),
    UMBRA_GRAVIMETRY(() -> com.starhaven.nyx.NyxItems.GRAVIMETRIC_LOG, 1, List.of()),
    // ---- Stage 6H: deep space (com.starhaven.deepspace). Samples salvaged at the deep-space sites, the nebula's gas and
    // the Horizon Array's observation of Erebus. Keep this order (append after it).
    DERELICT_SALVAGE(() -> com.starhaven.deepspace.DeepSpaceItems.FLIGHT_RECORDER, 1, List.of()),
    STATION_ARCHIVES(() -> com.starhaven.deepspace.DeepSpaceItems.STATION_ARCHIVE, 1, List.of()),
    ARK_GENETICS(() -> com.starhaven.deepspace.DeepSpaceItems.ARK_SEED_CORE, 1, List.of()),
    NEBULAR_CHEMISTRY(() -> com.starhaven.deepspace.DeepSpaceItems.NEBULAR_GAS, 4, List.of()),
    SINGULARITY_PHYSICS(() -> com.starhaven.deepspace.DeepSpaceItems.SINGULARITY_DATASET, 1, List.of("research_nebular_chemistry"));

    private final Supplier<Item> sample;
    public final int samples;
    public final List<String> prerequisites;

    Research(Supplier<Item> sample, int samples, List<String> prerequisites) {
        this.sample = sample;
        this.samples = samples;
        this.prerequisites = prerequisites;
    }

    public String id() {
        return "research_" + name().toLowerCase();
    }

    public Item sample() {
        return sample.get();
    }

    public Component title() {
        return Component.translatable("research.starhaven." + id());
    }

    /** "Unlocks: …" text. */
    public Component unlocks() {
        return Component.translatable("research.starhaven." + id() + ".unlocks");
    }

    @Nullable
    public static Research forSample(ItemStack stack) {
        for (Research r : values()) if (!stack.isEmpty() && stack.is(r.sample())) return r;
        return null;
    }

    /** Why this research cannot start for the player, or null. */
    @Nullable
    public Component blocker(Player player) {
        if (Discoveries.knows(player, id())) return Component.translatable("research.starhaven.done");
        for (String p : prerequisites) {
            if (!Discoveries.knows(player, p)) return Component.translatable("research.starhaven.needs", Component.translatable("research.starhaven." + p));
        }
        return null;
    }
}
