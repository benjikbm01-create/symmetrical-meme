package com.starhaven.deepspace;

import com.starhaven.discovery.Discoveries;
import com.starhaven.world.Planet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

/**
 * Stage 6H: the deep-space places — not planetary surfaces but places in open space, each found by a Deep-Space
 * Observatory survey and then reached like any orbit (an Odyssey parks there; a shuttle founds an outpost station with a
 * Station Kit). They are orbit places in {@link com.starhaven.world.Planets#ALL} (zero gravity, vacuum, suit tether,
 * observatory site), each in the star system that makes sense on the galaxy map:
 * <ul>
 *   <li>{@code derelict_field} — the Outer Belt Graveyard, beyond Saturn in the Sun's system: two derelict ships;</li>
 *   <li>{@code abandoned_station} — Threshold Station at the edge of the Halcyon system;</li>
 *   <li>{@code elysian_derelict} — the seed ark Amaranth, adrift above an ice giant at Elysian;</li>
 *   <li>{@code ember_nebula} — the Ember Nebula beside Obsidian: a gas-skimming rig and the nebular gas;</li>
 *   <li>{@code erebus_black_hole} — Erebus, a black hole a short hop from Nyx, and the observation post Erebus Watch.</li>
 * </ul>
 * A place is listed in navigation (and on the galaxy map and the PDA) only for players who know its survey result
 * ({@link Place#research()}, crew-shared because it starts with {@code research_}) or have been there.
 *
 * <p>Must not read static fields of {@code Planets} (loaded while {@code Planets} initialises).
 */
public final class DeepSpacePlaces {

    /** The Sun's outer system: a system of its own (an interplanetary journey from Saturn). */
    public static final String OUTER_BELT = "outer_belt";

    public static final ResourceKey<Level> DERELICT_FIELD_KEY = key("derelict_field");
    public static final ResourceKey<Level> ABANDONED_STATION_KEY = key("abandoned_station");
    public static final ResourceKey<Level> ELYSIAN_DERELICT_KEY = key("elysian_derelict");
    public static final ResourceKey<Level> EMBER_NEBULA_KEY = key("ember_nebula");
    public static final ResourceKey<Level> EREBUS_KEY = key("erebus_black_hole");

    // Orbit places: zero gravity, never breathable. "au" for the outer belt is its distance from the Sun; inside another
    // star's system it is the place's distance from that star (only used for in-system distances).
    /** The Outer Belt Graveyard: 11 au out, beyond Saturn, where an old gravitational eddy gathered two lost ships. Dim sunlight. */
    public static final Planet DERELICT_FIELD = new Planet("derelict_field", "morrow", true, DERELICT_FIELD_KEY, false, 0.0, 6,
        0x8C93A0, OUTER_BELT, 11.0, EnumSet.of(Planet.Hazard.DARK));
    /** Threshold Station: an abandoned research station above Tarrow, Halcyon's outermost giant. */
    public static final Planet ABANDONED_STATION = new Planet("abandoned_station", "tarrow", true, ABANDONED_STATION_KEY, false, 0.0, 45,
        0x9FB4B8, "halcyon", 3.4, EnumSet.noneOf(Planet.Hazard.class));
    /** The seed ark Amaranth, adrift above the ice giant Corvane at the edge of the Elysian system. */
    public static final Planet ELYSIAN_DERELICT = new Planet("elysian_derelict", "corvane", true, ELYSIAN_DERELICT_KEY, false, 0.0, 40,
        0x8FC8B0, "elysian", 4.1, EnumSet.noneOf(Planet.Hazard.class));
    /** The Ember Nebula: glowing gas around young stars, a short hop from Obsidian; nebular gas is collected only here. */
    public static final Planet EMBER_NEBULA = new Planet("ember_nebula", "ember_nebula", true, EMBER_NEBULA_KEY, false, 0.0, 70,
        0xFF7A4A, "obsidian", 6.0, EnumSet.noneOf(Planet.Hazard.class));
    /** Erebus: a black hole a short hop from Nyx. Its accretion disk lights the place; a marked tidal zone is lethal. */
    public static final Planet EREBUS = new Planet("erebus_black_hole", "erebus", true, EREBUS_KEY, false, 0.0, 30,
        0xFFB060, "nyx", 9.0, EnumSet.noneOf(Planet.Hazard.class));

    /** In discovery order. */
    public static final List<Planet> ALL = List.of(DERELICT_FIELD, ABANDONED_STATION, ELYSIAN_DERELICT, EMBER_NEBULA, EREBUS);

    /**
     * What a deep-space place is about: the research its observatory survey teaches (the survey id is the place id), the
     * hint and the advancement on arrival.
     */
    public enum Place {
        DERELICT_FIELD(DeepSpacePlaces.DERELICT_FIELD, "deep_space_derelict"),
        ABANDONED_STATION(DeepSpacePlaces.ABANDONED_STATION, "deep_space_station"),
        ELYSIAN_DERELICT(DeepSpacePlaces.ELYSIAN_DERELICT, "deep_space_ark"),
        EMBER_NEBULA(DeepSpacePlaces.EMBER_NEBULA, "deep_space_nebula"),
        EREBUS(DeepSpacePlaces.EREBUS, "deep_space_black_hole");

        public final Planet planet;
        public final String advancement;

        Place(Planet planet, String advancement) {
            this.planet = planet;
            this.advancement = advancement;
        }

        public String id() {
            return planet.id();
        }

        /** The survey result that makes this place known: {@code research_site_<place>} (crew-shared). */
        public String research() {
            return "research_site_" + planet.id();
        }

        @Nullable
        public static Place of(Planet p) {
            for (Place pl : values()) if (pl.planet == p) return pl;
            return null;
        }

        @Nullable
        public static Place of(ResourceKey<Level> dim) {
            for (Place pl : values()) if (pl.planet.dimension().equals(dim)) return pl;
            return null;
        }
    }

    private DeepSpacePlaces() {}

    private static ResourceKey<Level> key(String id) {
        return ResourceKey.create(Registries.DIMENSION, ResourceLocation.fromNamespaceAndPath("starhaven", id));
    }

    public static boolean isDeepSpace(Planet p) {
        return Place.of(p) != null;
    }

    public static boolean isDeepSpace(ResourceKey<Level> dim) {
        return Place.of(dim) != null;
    }

    public static Optional<Planet> of(ResourceKey<Level> dim) {
        Place p = Place.of(dim);
        return p == null ? Optional.empty() : Optional.of(p.planet);
    }

    /**
     * Whether a place is shown to this player (navigation, the Odyssey's bridge, the galaxy map, the PDA): every ordinary
     * place always; a deep-space place once its survey result is known (crews share it) or the player has been there.
     * No player (a ship without a pilot): hidden.
     */
    public static boolean visibleTo(@Nullable Player player, Planet p) {
        Place place = Place.of(p);
        if (place == null) return true;
        if (player == null) return false;
        return Discoveries.knows(player, place.research()) || Discoveries.knows(player, "visited_" + p.id());
    }

    /** Distance from the place's star in km (journeys within one system add the two). */
    public static long starDistanceKm(String body) {
        return switch (body) {
            case "tarrow" -> 510_000_000L;
            case "corvane" -> 615_000_000L;
            case "ember_nebula" -> 900_000_000L;
            case "erebus" -> 1_350_000_000L;
            default -> 0;
        };
    }
}
