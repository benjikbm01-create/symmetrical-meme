package com.starhaven.client.creature;

import com.starhaven.elysian.ElysianCreatures;

import java.util.List;

/**
 * Renderers of the Elysian species (Stage 6E), on the shared {@link CreatureRenderer}. Called from
 * {@link CreatureRenderers#init()}. Spec values: center, pitch factor, size spread, shadow, translucency, lantern parts,
 * yaw offset, rest roll (the roosting Nightwisp hangs upside down like the Parasol Glider), rest sink.
 */
final class ElysianCreatureRenderers {

    private ElysianCreatureRenderers() {}

    private static void reg(com.starhaven.creature.Species sp, java.util.function.Supplier<net.minecraft.client.model.geom.builders.LayerDefinition> mesh,
                            java.util.function.Function<net.minecraft.client.model.geom.ModelPart, CreatureModel.Animator> anim,
                            float center, float pitch, float spread, float shadow, float restRoll) {
        CreatureRenderers.registerSpec(new CreatureRenderers.Spec(sp, CreatureRenderers.layerOf(sp), anim, center, pitch, spread, shadow,
            false, List.of(), 0, restRoll, 0), mesh);
    }

    static void init() {
        reg(ElysianCreatures.WINDRAY, ElysianCreatureGeometry::windray, ElysianCreatureAnimations.Windray::new,
            ElysianCreatureGeometry.WINDRAY_CENTER, 0.7f, 0.08f, 1.2f, 0);
        reg(ElysianCreatures.PUFFKIN, ElysianCreatureGeometry::puffkin, ElysianCreatureAnimations.Puffkin::new,
            ElysianCreatureGeometry.PUFFKIN_CENTER, 0.2f, 0.15f, 0.15f, 0);
        reg(ElysianCreatures.PLUMEHORN, ElysianCreatureGeometry::plumehorn, ElysianCreatureAnimations.Plumehorn::new,
            ElysianCreatureGeometry.PLUMEHORN_CENTER, 0f, 0.08f, 0.6f, 0);
        reg(ElysianCreatures.SHIMMERHORN, ElysianCreatureGeometry::shimmerhorn, ElysianCreatureAnimations.Shimmerhorn::new,
            ElysianCreatureGeometry.SHIMMERHORN_CENTER, 0f, 0.07f, 0.9f, 0);
        reg(ElysianCreatures.GLIMMERKIT, ElysianCreatureGeometry::glimmerkit, ElysianCreatureAnimations.Glimmerkit::new,
            ElysianCreatureGeometry.GLIMMERKIT_CENTER, 0f, 0.12f, 0.3f, 0);
        reg(ElysianCreatures.NIGHTWISP, ElysianCreatureGeometry::nightwisp, ElysianCreatureAnimations.Nightwisp::new,
            ElysianCreatureGeometry.NIGHTWISP_CENTER, 0.6f, 0.12f, 0.2f, 180);
        reg(ElysianCreatures.THORNMAW, ElysianCreatureGeometry::thornmaw, ElysianCreatureAnimations.Thornmaw::new,
            ElysianCreatureGeometry.THORNMAW_CENTER, 0f, 0.08f, 0.8f, 0);
        reg(ElysianCreatures.PEARLBACK, ElysianCreatureGeometry::pearlback, ElysianCreatureAnimations.Pearlback::new,
            ElysianCreatureGeometry.PEARLBACK_CENTER, 0.6f, 0.1f, 0.6f, 0);
        reg(ElysianCreatures.SUNSKIPPER, ElysianCreatureGeometry::sunskipper, ElysianCreatureAnimations.Sunskipper::new,
            ElysianCreatureGeometry.SUNSKIPPER_CENTER, 1.0f, 0.12f, 0.15f, 0);
        reg(ElysianCreatures.SHORE_STRIDER, ElysianCreatureGeometry::shoreStrider, ElysianCreatureAnimations.ShoreStrider::new,
            ElysianCreatureGeometry.SHORE_STRIDER_CENTER, 0f, 0.1f, 0.4f, 0);
    }
}
