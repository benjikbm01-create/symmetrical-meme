package com.starhaven.client.creature;

import com.starhaven.Starhaven;
import com.starhaven.creature.CreatureSpecies;
import com.starhaven.creature.Creatures;
import com.starhaven.creature.HalcyonSpecies;
import com.starhaven.creature.Species;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;

import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/** Registers the model layer and renderer of every species (client entrypoint). */
public final class CreatureRenderers {

    /**
     * How one species is drawn: its mesh, animator, the height (blocks) its body pitches around, how much of the swim
     * pitch it shows (0..1), size variety (±), shadow, whether it is see-through, parts that glow inside it, a fixed yaw
     * offset (degrees; crabs walk sideways), the roll when resting (degrees; a perched glider hangs upside down) and how
     * far it sinks when resting (blocks; a burrower in its ash).
     */
    public record Spec(Species species, ModelLayerLocation layer, Function<ModelPart, CreatureModel.Animator> animator,
                       float center, float pitchFactor, float sizeSpread, float shadow, boolean translucent,
                       List<String[]> lanterns, float yawOffset, float restRoll, float sink) {}

    private CreatureRenderers() {}

    public static void init() {
        register(CreatureSpecies.FROSTGLINT, CreatureGeometry::frostglint, CreatureAnimations.Frostglint::new,
            CreatureGeometry.FROSTGLINT_CENTER, 1.0f, 0.12f, 0.15f, false, List.of());
        register(CreatureSpecies.VENTSHELL, CreatureGeometry::ventshell, CreatureAnimations.Ventshell::new,
            CreatureGeometry.VENTSHELL_CENTER, 0.6f, 0.1f, 0.45f, false, List.of());
        register(CreatureSpecies.LANTERN_BELL, CreatureGeometry::lanternBell, CreatureAnimations.LanternBell::new,
            CreatureGeometry.LANTERN_BELL_CENTER, 0.25f, 0.15f, 0.0f, true,
            List.of(new String[]{"bell", "core"}, new String[]{"bell", "core_stem"}));
        register(CreatureSpecies.RIBBONJAW, CreatureGeometry::ribbonjaw, CreatureAnimations.Ribbonjaw::new,
            CreatureGeometry.RIBBONJAW_CENTER, 1.0f, 0.08f, 0.3f, false, List.of());
        register(CreatureSpecies.VEILWHALE, CreatureGeometry::veilwhale, CreatureAnimations.Veilwhale::new,
            CreatureGeometry.VEILWHALE_CENTER, 0.8f, 0.05f, 1.6f, false, List.of());

        // Halcyon (Stage 5E)
        register(HalcyonSpecies.MOSSBACK, CreatureGeometry::mossback, CreatureAnimations.Mossback::new,
            CreatureGeometry.MOSSBACK_CENTER, 0f, 0.08f, 0.8f, false, List.of());
        register(HalcyonSpecies.SPORE_CRAWLER, CreatureGeometry::sporeCrawler, CreatureAnimations.SporeCrawler::new,
            CreatureGeometry.SPORE_CRAWLER_CENTER, 0f, 0.12f, 0.4f, false, List.of());
        register(new Spec(HalcyonSpecies.PARASOL_GLIDER, layer(HalcyonSpecies.PARASOL_GLIDER), CreatureAnimations.ParasolGlider::new,
            CreatureGeometry.PARASOL_GLIDER_CENTER, 0.6f, 0.1f, 0.25f, false, List.of(), 0, 180, 0), CreatureGeometry::parasolGlider);
        register(HalcyonSpecies.GLOWMOTH, CreatureGeometry::glowmoth, CreatureAnimations.Glowmoth::new,
            CreatureGeometry.GLOWMOTH_CENTER, 0.5f, 0.15f, 0.15f, false, List.of());
        register(HalcyonSpecies.REEFDART, CreatureGeometry::reefdart, CreatureAnimations.Reefdart::new,
            CreatureGeometry.REEFDART_CENTER, 1.0f, 0.12f, 0.15f, false, List.of());
        register(HalcyonSpecies.LANTERN_SLUG, CreatureGeometry::lanternSlug, CreatureAnimations.LanternSlug::new,
            CreatureGeometry.LANTERN_SLUG_CENTER, 0.4f, 0.12f, 0.3f, false, List.of());
        register(HalcyonSpecies.DEEPWING, CreatureGeometry::deepwing, CreatureAnimations.Deepwing::new,
            CreatureGeometry.DEEPWING_CENTER, 0.8f, 0.06f, 1.6f, false, List.of());
        register(new Spec(HalcyonSpecies.SEEP_CRAB, layer(HalcyonSpecies.SEEP_CRAB), CreatureAnimations.SeepCrab::new,
            CreatureGeometry.SEEP_CRAB_CENTER, 0f, 0.15f, 0.35f, false, List.of(), 90, 0, 0), CreatureGeometry::seepCrab);
        register(HalcyonSpecies.CLOUDBELL, CreatureGeometry::cloudbell, CreatureAnimations.Cloudbell::new,
            CreatureGeometry.CLOUDBELL_CENTER, 0.2f, 0.12f, 0.0f, true, List.<String[]>of(new String[]{"body", "heart"}));
        register(HalcyonSpecies.SHARDWING, CreatureGeometry::shardwing, CreatureAnimations.Shardwing::new,
            CreatureGeometry.SHARDWING_CENTER, 0.8f, 0.1f, 0.2f, false, List.of());
        register(HalcyonSpecies.CINDER_SKINK, CreatureGeometry::cinderSkink, CreatureAnimations.CinderSkink::new,
            CreatureGeometry.CINDER_SKINK_CENTER, 0f, 0.12f, 0.35f, false, List.of());
        register(new Spec(HalcyonSpecies.ASH_DELVER, layer(HalcyonSpecies.ASH_DELVER), CreatureAnimations.AshDelver::new,
            CreatureGeometry.ASH_DELVER_CENTER, 0f, 0.08f, 0.5f, false, List.of(), 0, 0, 0.45f), CreatureGeometry::ashDelver);

        // Elysian (Stage 6E)
        ElysianCreatureRenderers.init();
    }

    static ModelLayerLocation layerOf(Species sp) {
        return layer(sp);
    }

    static void registerSpec(Spec spec, Supplier<LayerDefinition> mesh) {
        register(spec, mesh);
    }

    public static ModelLayerLocation layer(Species sp) {
        return new ModelLayerLocation(Starhaven.id("creature/" + sp.id()), "main");
    }

    private static void register(Species sp, Supplier<LayerDefinition> mesh, Function<ModelPart, CreatureModel.Animator> animator,
                                 float center, float pitchFactor, float sizeSpread, float shadow, boolean translucent,
                                 List<String[]> lanterns) {
        register(new Spec(sp, layer(sp), animator, center, pitchFactor, sizeSpread, shadow, translucent, lanterns, 0, 0, 0), mesh);
    }

    /** Public for the Stage 6 star systems, which register their own species' meshes and animators. */
    public static void register(Spec spec, Supplier<LayerDefinition> mesh) {
        EntityModelLayerRegistry.registerModelLayer(spec.layer(), mesh::get);
        EntityRendererRegistry.register(Creatures.type(spec.species()), ctx -> new CreatureRenderer(ctx, spec));
    }
}
