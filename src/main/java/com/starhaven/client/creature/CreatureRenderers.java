package com.starhaven.client.creature;

import com.starhaven.Starhaven;
import com.starhaven.creature.CreatureSpecies;
import com.starhaven.creature.Creatures;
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
     * pitch it shows (0..1), size variety (±), shadow, whether it is see-through, and parts that glow inside it.
     */
    public record Spec(Species species, ModelLayerLocation layer, Function<ModelPart, CreatureModel.Animator> animator,
                       float center, float pitchFactor, float sizeSpread, float shadow, boolean translucent,
                       List<String[]> lanterns) {}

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
    }

    private static void register(Species sp, Supplier<LayerDefinition> mesh, Function<ModelPart, CreatureModel.Animator> animator,
                                 float center, float pitchFactor, float sizeSpread, float shadow, boolean translucent,
                                 List<String[]> lanterns) {
        ModelLayerLocation layer = new ModelLayerLocation(Starhaven.id("creature/" + sp.id()), "main");
        EntityModelLayerRegistry.registerModelLayer(layer, mesh::get);
        Spec spec = new Spec(sp, layer, animator, center, pitchFactor, sizeSpread, shadow, translucent, lanterns);
        EntityRendererRegistry.register(Creatures.type(sp), ctx -> new CreatureRenderer(ctx, spec));
    }
}
