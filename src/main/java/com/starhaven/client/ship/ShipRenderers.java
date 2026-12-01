package com.starhaven.client.ship;

import com.starhaven.registry.ModEntities;
import com.starhaven.space.ShipClass;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

/** Client registration of the Skylark's model and renderer (geometry from {@code tools/art/generate_ship_textures.py}). */
public final class ShipRenderers {

    /** Horizontal lander: 5 blocks long, swept wings; pitches nose-up slightly as it climbs out. */
    public static final ShipStyle SKYLARK = ShipStyle.of("skylark", 2.0F, 5.0F, (float) ShipClass.SKYLARK.flightPitch(), (float) ShipClass.SKYLARK.pitchPivot(), 1.5F);
    /** Exploration shuttle: longer and lower, swept wings. */
    public static final ShipStyle KESTREL = ShipStyle.of("kestrel", 2.4F, 15.0F, (float) ShipClass.KESTREL.flightPitch(), (float) ShipClass.KESTREL.pitchPivot(), 3.0F);
    /** Deep-space vessel: 15 blocks long on a 7-block hitbox, so a generous culling margin; climbs out level. */
    public static final ShipStyle WAYFARER = ShipStyle.of("wayfarer", 4.5F, 20.0F, (float) ShipClass.WAYFARER.flightPitch(), (float) ShipClass.WAYFARER.pitchPivot(), 8.0F);

    /** Condor dropship: boxy troop carrier, lift fans; the model reaches 5.4 blocks forward, so a wide culling margin. */
    public static final ShipStyle CONDOR = ShipStyle.of("condor", 3.2F, 12.0F, (float) ShipClass.CONDOR.flightPitch(), (float) ShipClass.CONDOR.pitchPivot(), 5.0F);

    private ShipRenderers() {}

    public static void init() {
        EntityModelLayerRegistry.registerModelLayer(SKYLARK.layer(), ShipGeometry::skylark);
        EntityRendererRegistry.register(ModEntities.SKYLARK, context -> new SpacecraftRenderer<>(context, SKYLARK));
        EntityModelLayerRegistry.registerModelLayer(KESTREL.layer(), ShipGeometry::kestrel);
        EntityRendererRegistry.register(ModEntities.KESTREL, context -> new SpacecraftRenderer<>(context, KESTREL));
        EntityModelLayerRegistry.registerModelLayer(CONDOR.layer(), ShipGeometry::condor);
        EntityRendererRegistry.register(ModEntities.CONDOR, context -> new SpacecraftRenderer<>(context, CONDOR));
        EntityModelLayerRegistry.registerModelLayer(WAYFARER.layer(), ShipGeometry::wayfarer);
        EntityRendererRegistry.register(ModEntities.WAYFARER, context -> new SpacecraftRenderer<>(context, WAYFARER));
    }
}
