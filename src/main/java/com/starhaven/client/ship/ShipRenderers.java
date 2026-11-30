package com.starhaven.client.ship;

import com.starhaven.registry.ModEntities;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

/** Client registration of the Skylark's model and renderer (geometry from {@code tools/art/generate_ship_textures.py}). */
public final class ShipRenderers {

    /** Horizontal lander: 5 blocks long, swept wings; pitches nose-up slightly as it climbs out. */
    public static final ShipStyle SKYLARK = ShipStyle.of("skylark", 2.0F, 5.0F, 8.0F, 1.4F, 1.5F);

    private ShipRenderers() {}

    public static void init() {
        EntityModelLayerRegistry.registerModelLayer(SKYLARK.layer(), ShipGeometry::skylark);
        EntityRendererRegistry.register(ModEntities.SKYLARK, context -> new SpacecraftRenderer(context, SKYLARK));
    }
}
