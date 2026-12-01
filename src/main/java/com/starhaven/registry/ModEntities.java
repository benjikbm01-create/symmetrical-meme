package com.starhaven.registry;

import com.starhaven.Starhaven;
import com.starhaven.ship.SkylarkEntity;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class ModEntities {

    public static final EntityType<SkylarkEntity> SKYLARK = Registry.register(BuiltInRegistries.ENTITY_TYPE, Starhaven.id("skylark"),
        EntityType.Builder.<SkylarkEntity>of(SkylarkEntity::new, MobCategory.MISC).sized(3.0f, 2.75f)
            .clientTrackingRange(12).updateInterval(1).build("skylark"));

    public static final EntityType<SkylarkEntity> KESTREL = Registry.register(BuiltInRegistries.ENTITY_TYPE, Starhaven.id("kestrel"),
        EntityType.Builder.<SkylarkEntity>of(SkylarkEntity::new, MobCategory.MISC).sized(3.5f, 3.0f)
            .clientTrackingRange(12).updateInterval(1).build("kestrel"));
    /** Stage 5: the Condor dropship (pilot + five passengers). Its hull is ~8.7 long; the hitbox covers the cabin. */
    public static final EntityType<SkylarkEntity> CONDOR = Registry.register(BuiltInRegistries.ENTITY_TYPE, Starhaven.id("condor"),
        EntityType.Builder.<SkylarkEntity>of(SkylarkEntity::new, MobCategory.MISC).sized(6.0f, 3.8f)
            .clientTrackingRange(12).updateInterval(1).build("condor"));
    public static final EntityType<com.starhaven.space.WayfarerEntity> WAYFARER = Registry.register(BuiltInRegistries.ENTITY_TYPE,
        Starhaven.id("wayfarer"), EntityType.Builder.<com.starhaven.space.WayfarerEntity>of(com.starhaven.space.WayfarerEntity::new, MobCategory.MISC)
            .sized(7.0f, 5.0f).clientTrackingRange(16).updateInterval(1).build("wayfarer"));
    public static final EntityType<com.starhaven.furniture.SeatEntity> SEAT = Registry.register(BuiltInRegistries.ENTITY_TYPE, Starhaven.id("seat"),
        EntityType.Builder.<com.starhaven.furniture.SeatEntity>of(com.starhaven.furniture.SeatEntity::new, MobCategory.MISC).sized(0.1f, 0.1f)
            .noSummon().clientTrackingRange(8).build("seat"));

    public static final EntityType<com.starhaven.vehicle.RoverEntity> ROVER = Registry.register(BuiltInRegistries.ENTITY_TYPE, Starhaven.id("rover"),
        EntityType.Builder.<com.starhaven.vehicle.RoverEntity>of(com.starhaven.vehicle.RoverEntity::new, MobCategory.MISC).sized(2.6f, 2.2f)
            .clientTrackingRange(10).updateInterval(1).build("rover"));
    public static final EntityType<com.starhaven.vehicle.SubmersibleEntity> SUBMERSIBLE = Registry.register(BuiltInRegistries.ENTITY_TYPE,
        Starhaven.id("selkie_submersible"), EntityType.Builder.<com.starhaven.vehicle.SubmersibleEntity>of(com.starhaven.vehicle.SubmersibleEntity::new,
            MobCategory.MISC).sized(2.4f, 1.9f).clientTrackingRange(10).updateInterval(1).build("selkie_submersible"));
    public static final EntityType<com.starhaven.vehicle.ExosuitEntity> EXOSUIT = Registry.register(BuiltInRegistries.ENTITY_TYPE, Starhaven.id("exosuit"),
        EntityType.Builder.<com.starhaven.vehicle.ExosuitEntity>of(com.starhaven.vehicle.ExosuitEntity::new, MobCategory.MISC).sized(1.6f, 3.0f)
            .clientTrackingRange(10).updateInterval(1).build("exosuit"));

    // Stage 5C: Europa's wildlife (one type per species; see com.starhaven.creature)
    public static final EntityType<com.starhaven.creature.AquaticCreature> FROSTGLINT =
        com.starhaven.creature.Creatures.register(com.starhaven.creature.CreatureSpecies.FROSTGLINT);
    public static final EntityType<com.starhaven.creature.AquaticCreature> VENTSHELL =
        com.starhaven.creature.Creatures.register(com.starhaven.creature.CreatureSpecies.VENTSHELL);
    public static final EntityType<com.starhaven.creature.AquaticCreature> LANTERN_BELL =
        com.starhaven.creature.Creatures.register(com.starhaven.creature.CreatureSpecies.LANTERN_BELL);
    public static final EntityType<com.starhaven.creature.AquaticCreature> RIBBONJAW =
        com.starhaven.creature.Creatures.register(com.starhaven.creature.CreatureSpecies.RIBBONJAW);
    public static final EntityType<com.starhaven.creature.AquaticCreature> VEILWHALE =
        com.starhaven.creature.Creatures.register(com.starhaven.creature.CreatureSpecies.VEILWHALE);

    // Stage 5E: the Halcyon system's wildlife (see com.starhaven.creature.HalcyonSpecies)
    public static final EntityType<com.starhaven.creature.LandCreature> MOSSBACK =
        com.starhaven.creature.Creatures.registerLand(com.starhaven.creature.HalcyonSpecies.MOSSBACK);
    public static final EntityType<com.starhaven.creature.LandCreature> SPORE_CRAWLER =
        com.starhaven.creature.Creatures.registerLand(com.starhaven.creature.HalcyonSpecies.SPORE_CRAWLER);
    public static final EntityType<com.starhaven.creature.FlyingCreature> PARASOL_GLIDER =
        com.starhaven.creature.Creatures.registerFlying(com.starhaven.creature.HalcyonSpecies.PARASOL_GLIDER);
    public static final EntityType<com.starhaven.creature.FlyingCreature> GLOWMOTH =
        com.starhaven.creature.Creatures.registerFlying(com.starhaven.creature.HalcyonSpecies.GLOWMOTH);
    public static final EntityType<com.starhaven.creature.AquaticCreature> REEFDART =
        com.starhaven.creature.Creatures.register(com.starhaven.creature.HalcyonSpecies.REEFDART);
    public static final EntityType<com.starhaven.creature.AquaticCreature> LANTERN_SLUG =
        com.starhaven.creature.Creatures.register(com.starhaven.creature.HalcyonSpecies.LANTERN_SLUG);
    public static final EntityType<com.starhaven.creature.AquaticCreature> DEEPWING =
        com.starhaven.creature.Creatures.register(com.starhaven.creature.HalcyonSpecies.DEEPWING);
    public static final EntityType<com.starhaven.creature.LandCreature> SEEP_CRAB =
        com.starhaven.creature.Creatures.registerLand(com.starhaven.creature.HalcyonSpecies.SEEP_CRAB);
    public static final EntityType<com.starhaven.creature.FlyingCreature> CLOUDBELL =
        com.starhaven.creature.Creatures.registerFlying(com.starhaven.creature.HalcyonSpecies.CLOUDBELL);
    public static final EntityType<com.starhaven.creature.FlyingCreature> SHARDWING =
        com.starhaven.creature.Creatures.registerFlying(com.starhaven.creature.HalcyonSpecies.SHARDWING);
    public static final EntityType<com.starhaven.creature.LandCreature> CINDER_SKINK =
        com.starhaven.creature.Creatures.registerLand(com.starhaven.creature.HalcyonSpecies.CINDER_SKINK);
    public static final EntityType<com.starhaven.creature.LandCreature> ASH_DELVER =
        com.starhaven.creature.Creatures.registerLand(com.starhaven.creature.HalcyonSpecies.ASH_DELVER);

    private ModEntities() {}

    public static void init() {}
}
