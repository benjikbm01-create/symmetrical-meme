package com.starhaven.client.machine;

import net.fabricmc.fabric.api.renderer.v1.Renderer;
import net.fabricmc.fabric.api.renderer.v1.RendererAccess;
import net.fabricmc.fabric.api.renderer.v1.material.BlendMode;
import net.fabricmc.fabric.api.renderer.v1.material.RenderMaterial;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.fabricmc.fabric.api.util.TriState;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Supplier;

/**
 * A machine model with render hints: the generator marks faces with a tint index — 9 emissive (full light, no
 * shading or ambient occlusion: lit displays and lamps glow in a dark room), 8 translucent (glass, water), 10 both
 * (plasma behind glass). Everything else is drawn exactly as the baked model. The hints are applied while the chunk
 * is meshed (no per-frame cost); the tint index is cleared so no colour provider is looked up.
 */
public final class MachineRenderModel extends ForwardingBakedModel {

    private static RenderMaterial emissive, translucent, glowGlass;

    private static final RenderContext.QuadTransform HINTS = q -> {
        int tint = q.colorIndex();
        if (tint == 9) q.material(emissive);
        else if (tint == 8) q.material(translucent);
        else if (tint == 10) q.material(glowGlass);
        else return true;
        q.colorIndex(-1);
        return true;
    };

    public MachineRenderModel(BakedModel wrapped) {
        this.wrapped = wrapped;
        if (emissive == null) {
            Renderer r = RendererAccess.INSTANCE.getRenderer();
            emissive = r.materialFinder().emissive(true).disableDiffuse(true).ambientOcclusion(TriState.FALSE).find();
            translucent = r.materialFinder().blendMode(BlendMode.TRANSLUCENT).find();
            glowGlass = r.materialFinder().blendMode(BlendMode.TRANSLUCENT).emissive(true).disableDiffuse(true)
                .ambientOcclusion(TriState.FALSE).find();
        }
    }

    @Override
    public boolean isVanillaAdapter() {
        return false;
    }

    @Override
    public void emitBlockQuads(BlockAndTintGetter blockView, BlockState state, BlockPos pos, Supplier<RandomSource> randomSupplier, RenderContext context) {
        context.pushTransform(HINTS);
        super.emitBlockQuads(blockView, state, pos, randomSupplier, context);
        context.popTransform();
    }

    @Override
    public void emitItemQuads(ItemStack stack, Supplier<RandomSource> randomSupplier, RenderContext context) {
        context.pushTransform(HINTS);
        super.emitItemQuads(stack, randomSupplier, context);
        context.popTransform();
    }
}
