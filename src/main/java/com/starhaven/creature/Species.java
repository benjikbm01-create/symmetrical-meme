package com.starhaven.creature;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Everything that makes one species what it is, as data: where it lives, how big it is, how it behaves, how it
 * spawns and how many may live together, what it sounds like. {@link WildCreature} and the goals in
 * {@link CreatureGoals} read only this, so a new species is a new definition (plus a model), not new AI code.
 *
 * <p>Built with {@link #builder(String)}; the Europa species are in {@link CreatureSpecies}.
 */
public final class Species {

    /** What the animal moves through. Only {@link #WATER} is implemented (Stage 5C); the others are reserved. */
    public enum Medium { WATER, LAND, AIR }

    /** Where in the world a species is found (decides the spawn predicate, see {@link CreatureSpawning}). */
    public enum Habitat {
        /** Open water just under an ice ceiling. */
        UNDER_ICE,
        /** Water in caves and crevices inside the ice shell (enclosed on several sides). */
        ICE_CAVE_WATER,
        /** The sea floor within a few blocks of a hydrothermal vent. */
        VENT_FIELD,
        /** Mid-water over the sea floor, under a deep ceiling. */
        MID_WATER,
        /** Deep, wide open water far from both the ice and the floor. */
        DEEP_OPEN_WATER
    }

    /** Behaviour flags; each one switches on a goal or changes one (see {@link CreatureGoals}). */
    public enum Trait {
        /** Swims with its neighbours (cohesion, alignment, separation from a bounded local query). */
        SCHOOLING,
        /** Approaches lights and vehicles to look, keeping a respectful distance. */
        CURIOUS,
        /** Flees players, moving submersibles and predators that come close. */
        SKITTISH,
        /** Keeps a home spot; warns intruders (flashes) and nips those who stay. */
        TERRITORIAL,
        /** Rests during the day (used by future surface species; Europa's ocean is always dark). */
        NOCTURNAL,
        /** Drifts toward lights (submersible headlights, helmet lamps, a lit torch in hand). */
        LIGHT_ATTRACTED,
        /** Backs away from bright lights. */
        LIGHT_REPELLED,
        /** Grazes and rests beside hydrothermal vents. */
        VENT_DWELLER,
        /** Keeps to the floor and walks on it. */
        BOTTOM_DWELLER,
        /** Hunts the species in {@code feedsOn}. */
        HUNTER,
        /** Filter-feeds while it cruises (opens its mouth now and then). */
        FILTER_FEEDER,
        /** Moves in slow pulses rather than steady swimming. */
        DRIFTER,
        /** Very rare: an extra spawn roll and a wide exclusion radius. */
        RARE
    }

    /**
     * A sound with a fallback: {@code id} (e.g. {@code starhaven:creature.frostglint.hurt}) is used when it is a
     * registered sound event, otherwise {@code fallback} (a vanilla sound), otherwise silence. Lets the audio work
     * replace placeholders without code changes.
     */
    public record Sound(String id, String fallback, float volume, float pitch) {
        public static final Sound NONE = new Sound("", "", 0, 1);
    }

    private final String id;
    private final String planet;
    private final ResourceKey<Level> dimension;
    private final List<ResourceKey<Biome>> biomes;
    private final Medium medium;
    private final Habitat habitat;
    private final Set<Trait> traits;
    private final List<String> feedsOn;
    private final float width, height;
    private final double health, attack, speed;
    private final float turnRate, maxPitch;
    private final MobCategory category;
    private final int weight, groupMin, groupMax;
    private final double densityRadius;
    private final int densityCap;
    private final int ceilingMin, ceilingMax, floorMin, floorMax;
    private final int rarity;
    private final float renderExtent;
    private final float beat, idleBeat;
    private final Sound ambient, hurt, death, signal, bite;
    private final int ambientInterval;

    private Species(Builder b) {
        this.id = b.id;
        this.planet = b.planet;
        this.dimension = b.dimension;
        this.biomes = List.copyOf(b.biomes);
        this.medium = b.medium;
        this.habitat = b.habitat;
        this.traits = b.traits.isEmpty() ? EnumSet.noneOf(Trait.class) : EnumSet.copyOf(b.traits);
        this.feedsOn = List.copyOf(b.feedsOn);
        this.width = b.width;
        this.height = b.height;
        this.health = b.health;
        this.attack = b.attack;
        this.speed = b.speed;
        this.turnRate = b.turnRate;
        this.maxPitch = b.maxPitch;
        this.category = b.category;
        this.weight = b.weight;
        this.groupMin = b.groupMin;
        this.groupMax = b.groupMax;
        this.densityRadius = b.densityRadius;
        this.densityCap = b.densityCap;
        this.ceilingMin = b.ceilingMin;
        this.ceilingMax = b.ceilingMax;
        this.floorMin = b.floorMin;
        this.floorMax = b.floorMax;
        this.rarity = b.rarity;
        this.renderExtent = b.renderExtent;
        this.beat = b.beat;
        this.idleBeat = b.idleBeat;
        this.ambient = b.ambient;
        this.hurt = b.hurt;
        this.death = b.death;
        this.signal = b.signal;
        this.bite = b.bite;
        this.ambientInterval = b.ambientInterval;
    }

    public static Builder builder(String id) {
        return new Builder(id);
    }

    public String id() { return id; }
    /** Planet id the PDA files it under (e.g. {@code europa}). */
    public String planet() { return planet; }
    public ResourceKey<Level> dimension() { return dimension; }
    public List<ResourceKey<Biome>> biomes() { return biomes; }
    public Medium medium() { return medium; }
    public Habitat habitat() { return habitat; }
    public boolean has(Trait trait) { return traits.contains(trait); }
    public Set<Trait> traits() { return traits; }
    /** Species ids it hunts (HUNTER) or a word for what it eats (shown in the PDA). */
    public List<String> feedsOn() { return feedsOn; }
    public float width() { return width; }
    public float height() { return height; }
    public double health() { return health; }
    public double attack() { return attack; }
    /** Cruising speed in blocks per tick. */
    public double speed() { return speed; }
    /** Degrees per tick it can turn. */
    public float turnRate() { return turnRate; }
    /** Largest pitch (degrees) it swims at. */
    public float maxPitch() { return maxPitch; }
    public MobCategory category() { return category; }
    public int weight() { return weight; }
    public int groupMin() { return groupMin; }
    public int groupMax() { return groupMax; }
    /** At most {@link #densityCap()} of this species within this many blocks when spawning. */
    public double densityRadius() { return densityRadius; }
    public int densityCap() { return densityCap; }
    /** Blocks of water between it and a solid ceiling (ice) it lives at: min..max. */
    public int ceilingMin() { return ceilingMin; }
    public int ceilingMax() { return ceilingMax; }
    /** Blocks of water between it and the floor: min..max. */
    public int floorMin() { return floorMin; }
    public int floorMax() { return floorMax; }
    /** RARE species: 1 in this many otherwise-valid spawn attempts succeeds. */
    public int rarity() { return rarity; }
    /** How far (blocks) the model reaches beyond the hitbox (render culling). */
    public float renderExtent() { return renderExtent; }
    /** Swim cycle advance per tick at full speed / when hovering (radians). */
    public float beat() { return beat; }
    public float idleBeat() { return idleBeat; }
    public Sound ambient() { return ambient; }
    public Sound hurt() { return hurt; }
    public Sound death() { return death; }
    /** The display sound (warning flash, pulse). */
    public Sound signal() { return signal; }
    public Sound bite() { return bite; }
    public int ambientInterval() { return ambientInterval; }
    /** The scanner discovery id for this species. */
    public String discoveryId() { return "creature_" + id; }

    public AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes()
            .add(Attributes.MAX_HEALTH, health)
            .add(Attributes.MOVEMENT_SPEED, 1.0)
            .add(Attributes.FOLLOW_RANGE, 16)
            .add(Attributes.ATTACK_DAMAGE, attack)
            .add(Attributes.KNOCKBACK_RESISTANCE, width > 2 ? 1.0 : 0.0);
    }

    @Override
    public String toString() {
        return "Species[" + id + "]";
    }

    public static final class Builder {
        private final String id;
        private String planet = "europa";
        private ResourceKey<Level> dimension;
        private List<ResourceKey<Biome>> biomes = List.of();
        private Medium medium = Medium.WATER;
        private Habitat habitat = Habitat.MID_WATER;
        private final EnumSet<Trait> traits = EnumSet.noneOf(Trait.class);
        private List<String> feedsOn = List.of();
        private float width = 0.5f, height = 0.5f;
        private double health = 6, attack = 0, speed = 0.08;
        private float turnRate = 8, maxPitch = 50;
        private MobCategory category = MobCategory.WATER_AMBIENT;
        private int weight = 10, groupMin = 1, groupMax = 1;
        private double densityRadius = 24;
        private int densityCap = 4;
        private int ceilingMin = 1, ceilingMax = 64, floorMin = 0, floorMax = 96;
        private int rarity = 1;
        private float renderExtent = 0.5f;
        private float beat = 0.6f, idleBeat = 0.12f;
        private Sound ambient = Sound.NONE, hurt = Sound.NONE, death = Sound.NONE, signal = Sound.NONE, bite = Sound.NONE;
        private int ambientInterval = 240;

        private Builder(String id) {
            this.id = id;
        }

        public Builder world(String planet, ResourceKey<Level> dimension, List<ResourceKey<Biome>> biomes) {
            this.planet = planet;
            this.dimension = dimension;
            this.biomes = biomes;
            return this;
        }

        public Builder habitat(Medium medium, Habitat habitat) {
            this.medium = medium;
            this.habitat = habitat;
            return this;
        }

        public Builder traits(Trait... t) {
            traits.addAll(List.of(t));
            return this;
        }

        public Builder feedsOn(String... what) {
            this.feedsOn = List.of(what);
            return this;
        }

        public Builder size(float width, float height, float renderExtent) {
            this.width = width;
            this.height = height;
            this.renderExtent = renderExtent;
            return this;
        }

        public Builder body(double health, double attack, double speed, float turnRate, float maxPitch) {
            this.health = health;
            this.attack = attack;
            this.speed = speed;
            this.turnRate = turnRate;
            this.maxPitch = maxPitch;
            return this;
        }

        public Builder spawns(MobCategory category, int weight, int groupMin, int groupMax) {
            this.category = category;
            this.weight = weight;
            this.groupMin = groupMin;
            this.groupMax = groupMax;
            return this;
        }

        public Builder density(int cap, double radius) {
            this.densityCap = cap;
            this.densityRadius = radius;
            return this;
        }

        public Builder band(int ceilingMin, int ceilingMax, int floorMin, int floorMax) {
            this.ceilingMin = ceilingMin;
            this.ceilingMax = ceilingMax;
            this.floorMin = floorMin;
            this.floorMax = floorMax;
            return this;
        }

        public Builder rarity(int oneIn) {
            this.rarity = oneIn;
            return this;
        }

        public Builder swim(float beat, float idleBeat) {
            this.beat = beat;
            this.idleBeat = idleBeat;
            return this;
        }

        public Builder sounds(Sound ambient, Sound hurt, Sound death, int ambientInterval) {
            this.ambient = ambient;
            this.hurt = hurt;
            this.death = death;
            this.ambientInterval = ambientInterval;
            return this;
        }

        public Builder signal(Sound signal, Sound bite) {
            this.signal = signal;
            this.bite = bite;
            return this;
        }

        public Species build() {
            if (dimension == null) throw new IllegalStateException(id + ": no world");
            return new Species(this);
        }
    }
}
