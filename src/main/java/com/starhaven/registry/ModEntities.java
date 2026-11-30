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

    private ModEntities() {}

    public static void init() {}
}
