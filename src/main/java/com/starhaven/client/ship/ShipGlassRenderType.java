package com.starhaven.client.ship;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

/**
 * Cockpit and cabin glass: vanilla's translucent, back-face-culled entity rendering, but without writing depth.
 *
 * <p>Entity render types like {@link RenderType#entityTranslucentCull} are drawn as soon as the next entity asks for a
 * different buffer. With depth writes on, glass drawn that way hid every player who happened to be drawn after the
 * ship: crew in the seats disappeared behind the windows for everyone else (0.5.1, found with the Kestrel cabin
 * screenshots). The glass is nearly clear, so occupants drawn after it simply show through untinted; the hull behind
 * the glass is drawn first and keeps its depth.
 */
public final class ShipGlassRenderType extends RenderType {

    private static final Map<ResourceLocation, RenderType> CACHE = new HashMap<>();

    private ShipGlassRenderType(RenderType base) {
        super("starhaven_ship_glass", base.format(), base.mode(), base.bufferSize(), base.affectsCrumbling(), true,
            () -> {
                base.setupRenderState();
                RenderSystem.depthMask(false);
            },
            () -> {
                RenderSystem.depthMask(true);
                base.clearRenderState();
            });
    }

    public static RenderType of(ResourceLocation texture) {
        return CACHE.computeIfAbsent(texture, t -> new ShipGlassRenderType(RenderType.entityTranslucentCull(t)));
    }
}
