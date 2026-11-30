package com.starboundfrontier.registry;

import com.starboundfrontier.StarboundFrontier;
import com.starboundfrontier.ship.SpacecraftEntity;
import com.starboundfrontier.spacecraft.HullType;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

public final class SBEntities {

    public static final EntityType<SpacecraftEntity> EXPLORATION_SHUTTLE = register("exploration_shuttle", 3.0f, 2.75f);
    public static final EntityType<SpacecraftEntity> INDUSTRIAL_FREIGHTER = register("industrial_freighter", 3.0f, 5.5f);

    private static EntityType<SpacecraftEntity> register(String name, float width, float height) {
        return Registry.register(BuiltInRegistries.ENTITY_TYPE, StarboundFrontier.id(name),
            EntityType.Builder.<SpacecraftEntity>of(SpacecraftEntity::new, MobCategory.MISC)
                .sized(width, height).clientTrackingRange(10).updateInterval(2).fireImmune().build(name));
    }

    public static EntityType<SpacecraftEntity> forHull(HullType hull) {
        return hull == HullType.FREIGHTER ? INDUSTRIAL_FREIGHTER : EXPLORATION_SHUTTLE;
    }

    private SBEntities() {}

    public static void init() {}
}
