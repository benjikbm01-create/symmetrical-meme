package com.starhaven.infra;

import com.starhaven.capstone.Capstones;
import com.starhaven.discovery.Discoveries;
import com.starhaven.elysian.ElysianItems;
import com.starhaven.halcyon.HalcyonItems;
import com.starhaven.nyx.NyxItems;
import com.starhaven.obsidian.ObsidianItems;
import com.starhaven.registry.ModItems;
import com.starhaven.space.Shipyard;
import com.starhaven.world.Planet;
import com.starhaven.world.Planets;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Stage 6I: the long-term scientific projects. Each is optional, built at one Project Console on the world that suits
 * it, in three delivery stages of materials from across the explored worlds (anyone may deliver: co-operative), then
 * a long powered run that only advances while the console is loaded. Its reward is knowledge ({@link Project#reward},
 * a {@code research_} id): crews share it, everyone near the finished console learns it, and visitors learn it later.
 * Every material is something a player can make or mine (GameTest {@code everyProjectPartIsObtainable}).
 */
public final class Projects {

    public record Stage(String id, List<Shipyard.Part> parts) {
        public Component title() {
            return Component.translatable("infra.starhaven.stage." + id);
        }
    }

    /**
     * @param place  the planet id it must be built on
     * @param power  E/t during the run
     * @param ticks  length of the run at the default {@code capstone.time_percent}
     * @param reward the research id everyone near (and their crews) learns
     */
    public record Project(String id, String place, List<Stage> stages, int power, int ticks, String reward) {
        public Component title() {
            return Component.translatable("infra.starhaven.project." + id);
        }

        public Component placeName() {
            return Planets.byId(place).map(Planet::displayName).orElse(Component.literal(place));
        }

        /** The run's length with the server's {@code capstone.time_percent}. */
        public int scaledTicks() {
            return Math.max(20, (int) ((long) ticks * com.starhaven.config.StarhavenConfig.CAPSTONE_TIME_PERCENT.get() / 100));
        }
    }

    private static Shipyard.Part p(Item item, int count) {
        return new Shipyard.Part(item, count);
    }

    private static Stage s(String id, Shipyard.Part... parts) {
        return new Stage(id, List.of(parts));
    }

    public static final String COMMS = "comms_array", GRAVITY = "gravity_observatory", GENOME = "genome_archive", PROPULSION = "propulsion_lab";

    /** Rewards: research ids (crew-shared like every {@code research_} discovery). */
    public static final String COMMS_REWARD = "research_project_comms_array", GRAVITY_REWARD = "research_project_gravity_observatory",
        GENOME_REWARD = "research_project_genome_archive", PROPULSION_REWARD = "research_project_propulsion_lab";

    public static final List<Project> ALL = List.of(
        // Jupiter orbit: the giant's magnetosphere is a natural reflector for a big dish; weak sunlight (bring power)
        new Project(COMMS, "jupiter_orbit", List.of(
            s("dish", p(ModItems.IRIDIUM_INGOT, 8), p(ModItems.TITANIUM_INGOT, 16), p(ModItems.STRUCTURAL_PANEL, 8)),
            s("receivers", p(ModItems.SUPERCONDUCTOR, 4), p(NyxItems.BIOLENS, 2), p(ModItems.PHOTONIC_CRYSTAL, 4)),
            s("signal_core", p(ObsidianItems.STORM_CELL, 2), p(ModItems.CIRCUIT_BOARD, 8), p(HalcyonItems.AETHER_CRYSTAL, 4))),
            300, 36_000, COMMS_REWARD),
        // Mercury: deep in the Sun's gravity well (where relativity was first tested), with sunlight to spare
        new Project(GRAVITY, "mercury", List.of(
            s("foundation", p(ModItems.IMPACT_GLASS, 16), p(ObsidianItems.FERRITE_INGOT, 8)),
            s("arms", p(NyxItems.GRAVITON_LATTICE, 4), p(ModItems.SUPERCONDUCTOR, 4), p(ModItems.IRIDIUM_INGOT, 4)),
            s("detectors", p(NyxItems.CRYOGENIC_CORE, 2), p(ModItems.PHOTOVOLTAIC_WAFER, 4), p(ModItems.CIRCUIT_BOARD, 4))),
            400, 36_000, GRAVITY_REWARD),
        // Europa: a cold, shielded vault under the ice, beside the vents where the system's first life was found
        new Project(GENOME, "europa", List.of(
            s("vault", p(ModItems.PRESSURE_CERAMIC, 4), p(ModItems.HABITAT_INSULATION, 4), p(ModItems.TITANIUM_INGOT, 8)),
            s("sol_halcyon_samples", p(Items.WHEAT, 16), p(ModItems.VENT_MINERALS, 4), p(HalcyonItems.SUNPOD, 8), p(HalcyonItems.THREADLEAF_FIBRE, 8)),
            s("elysian_nyx_samples", p(ElysianItems.VITALIS_ROOT, 8), p(ElysianItems.SEAGRAPE, 8), p(NyxItems.LUMICAP_GEL, 8),
                p(NyxItems.PHOTOPHORE_EXTRACT, 4))),
            200, 24_000, GENOME_REWARD),
        // Titan: a propellant test stand beside the methane lakes (Titan's methane is what it burns in the tests)
        new Project(PROPULSION, "titan", List.of(
            s("test_stand", p(ObsidianItems.FERRITE_INGOT, 8), p(ObsidianItems.INFERNITE_INGOT, 8)),
            s("injectors", p(ObsidianItems.THERMAL_NOZZLE, 4), p(ModItems.SULFUR, 8), p(ModItems.PRESSURE_CERAMIC, 4)),
            s("field_coils", p(NyxItems.GRAVITON_LATTICE, 2), p(ModItems.SUPERCONDUCTOR, 4), p(ModItems.FUEL_CANISTER, 16))),
            300, 36_000, PROPULSION_REWARD));

    /**
     * GameTests run in the Overworld: a test registers its console's absolute position here with the project it stands
     * in for (the console then counts as being on that project's world).
     */
    public static final Map<BlockPos, String> TEST_SITES = new ConcurrentHashMap<>();

    private Projects() {}

    public static Optional<Project> byId(String id) {
        return ALL.stream().filter(p -> p.id().equals(id)).findFirst();
    }

    /** Whether a console at {@code pos} stands where {@code project} must be built. */
    public static boolean rightPlace(ServerLevel level, BlockPos pos, Project project) {
        String test = TEST_SITES.get(pos);
        if (test != null) return test.equals(project.id());
        return Planets.of(level.dimension()).map(p -> p.id().equals(project.place())).orElse(false);
    }

    // ------------------------------------------------------------------ rewards in use

    /** Whether someone within {@code range} of {@code pos} knows {@code research} (a finished project's reward). */
    public static boolean knownNear(ServerLevel level, BlockPos pos, String research, int range) {
        for (ServerPlayer p : Capstones.near(level, pos, range)) if (Discoveries.knows(p, research)) return true;
        return false;
    }

    /** Deep-Space Communication Array: the Deep-Space Observatory surveys twice as fast for those who know it. */
    public static int observatoryStep(ServerLevel level, BlockPos pos) {
        return knownNear(level, pos, COMMS_REWARD, 24) ? 2 : 1;
    }

    /** Gravitational Observatory: Orbital Survey Scanners map twice as fast and chart up to 40 sites. */
    public static int scannerStep(ServerLevel level, BlockPos pos) {
        return knownNear(level, pos, GRAVITY_REWARD, 24) ? 2 : 1;
    }

    public static int scannerFinds(ServerLevel level, BlockPos pos, int base) {
        return knownNear(level, pos, GRAVITY_REWARD, 24) ? 40 : base;
    }

    /** Fuel factor of the Fuel Recycler upgrade (the Advanced Propulsion Lab's blueprint). */
    public static final double RECYCLER_FUEL = 0.85;

    @Nullable
    public static Project of(String id) {
        return byId(id).orElse(null);
    }
}
