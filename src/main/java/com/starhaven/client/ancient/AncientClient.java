package com.starhaven.client.ancient;

import com.starhaven.Starhaven;
import com.starhaven.ancient.AncientBlocks;
import com.starhaven.ancient.AncientContent;
import com.starhaven.ancient.AncientItems;
import com.starhaven.client.creature.CreatureModel;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;

import java.util.function.Function;
import java.util.function.Supplier;

/** Stage 7E on the client: the guardians' models and renderers, the bolt sprite, cut-out blocks, the bow's draw. */
public final class AncientClient {

    private AncientClient() {}

    public static void init() {
        reg(AncientContent.SENTINEL, "ancient_sentinel", AncientGeometry::ancientSentinel, AncientAnimations.SentinelAnim::new, 0.5f);
        reg(AncientContent.BASTION_ENGINE, "bastion_engine", AncientGeometry::bastionEngine, AncientAnimations.BastionAnim::new, 1.6f);
        reg(AncientContent.HOLLOWMAW, "hollowmaw", AncientGeometry::hollowmaw, AncientAnimations.MawAnim::new, 1.4f);
        reg(AncientContent.GYRE_WARDEN, "gyre_warden", AncientGeometry::gyreWarden, AncientAnimations.GyreAnim::new, 0f);
        EntityRendererRegistry.register(AncientContent.BOLT, BoltRenderer::new);
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), AncientBlocks.ANCIENT_ALLOY_GRATE, AncientBlocks.CRUMBLING_TILES);
        ItemProperties.register(AncientItems.GYRE_BOW, ResourceLocation.withDefaultNamespace("pull"), (stack, level, entity, seed) ->
            entity == null || entity.getUseItem() != stack ? 0 : (stack.getUseDuration(entity) - entity.getUseItemRemainingTicks()) / 20f);
        ItemProperties.register(AncientItems.GYRE_BOW, ResourceLocation.withDefaultNamespace("pulling"), (stack, level, entity, seed) ->
            entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1 : 0);
    }

    @SuppressWarnings("unchecked")
    private static <T extends Mob> void reg(EntityType<T> type, String id, Supplier<LayerDefinition> mesh,
                                            Function<ModelPart, CreatureModel.Animator> animator, float shadow) {
        ModelLayerLocation layer = new ModelLayerLocation(Starhaven.id("ancient/" + id), "main");
        EntityModelLayerRegistry.registerModelLayer(layer, mesh::get);
        EntityRendererRegistry.register((EntityType<Mob>) (EntityType<?>) type, ctx -> new AncientRenderer(ctx, id, layer, animator, shadow));
    }
}
