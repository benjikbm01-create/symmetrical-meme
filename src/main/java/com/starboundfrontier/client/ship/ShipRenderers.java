package com.starboundfrontier.client.ship;

import com.starboundfrontier.registry.SBEntities;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

/**
 * Client registration of the crewed spacecraft exteriors. Call {@link #init()} once from the client entrypoint.
 * Models, atlases and emissive layers are produced by {@code tools/art/generate_ship_textures.py}.
 */
public final class ShipRenderers {

    /** Horizontal lander: 5 blocks long, swept wings, belly lift jets; pitches nose-up slightly when climbing out. */
    public static final ShipStyle EXPLORATION_SHUTTLE = ShipStyle.of("exploration_shuttle",
        2.0F, 5.0F, 8.0F, 1.4F, 1.5F);
    /** Vertical hauler: 3x3 footprint, 5.5 blocks tall, four-bell engine cluster; climbs straight up. */
    public static final ShipStyle INDUSTRIAL_FREIGHTER = ShipStyle.of("industrial_freighter",
        2.2F, 10.0F, 0.0F, 2.75F, 1.0F);

    private ShipRenderers() {}

    public static void init() {
        EntityModelLayerRegistry.registerModelLayer(EXPLORATION_SHUTTLE.layer(), ShipGeometry::explorationShuttle);
        EntityModelLayerRegistry.registerModelLayer(INDUSTRIAL_FREIGHTER.layer(), ShipGeometry::industrialFreighter);
        EntityRendererRegistry.register(SBEntities.EXPLORATION_SHUTTLE,
            context -> new SpacecraftRenderer(context, EXPLORATION_SHUTTLE));
        EntityRendererRegistry.register(SBEntities.INDUSTRIAL_FREIGHTER,
            context -> new SpacecraftRenderer(context, INDUSTRIAL_FREIGHTER));
    }
}
