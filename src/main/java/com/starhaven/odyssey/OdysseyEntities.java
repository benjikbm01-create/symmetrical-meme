package com.starhaven.odyssey;

import com.starhaven.Starhaven;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** The Odyssey's exterior shell entity ({@code starhaven:odyssey}). */
public final class OdysseyEntities {

    /**
     * A broad, low box around the midships: big enough to click from a spacewalk, never pushing anyone. Tracked as far as
     * the server allows (64 chunks, capped by the view distance): the renderer draws the 135-block hull up to 1,024 blocks.
     */
    public static final EntityType<OdysseyEntity> ODYSSEY = Registry.register(BuiltInRegistries.ENTITY_TYPE, Starhaven.id("odyssey"),
        EntityType.Builder.<OdysseyEntity>of(OdysseyEntity::new, MobCategory.MISC).sized(24.0f, 14.0f).clientTrackingRange(64)
            .updateInterval(2).build("odyssey"));

    private OdysseyEntities() {}

    public static void init() {}
}
