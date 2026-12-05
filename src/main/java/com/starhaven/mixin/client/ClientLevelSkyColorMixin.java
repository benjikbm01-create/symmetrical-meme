package com.starhaven.mixin.client;

import com.starhaven.client.sky.celestial.CelestialRenderer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Stage 7: while a foreign shader pack is in use (not Starhaven Shaders, never without shaders), a Starhaven dimension
 * reports its own sky colour, which packs like Complementary turn into their sky gradient and daylight ambient (see
 * {@link CelestialRenderer#packSkyColour}).
 */
@Mixin(ClientLevel.class)
public abstract class ClientLevelSkyColorMixin {

    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
    private void starhaven$packSkyColour(Vec3 pos, float partialTick, CallbackInfoReturnable<Vec3> cir) {
        Vec3 c = CelestialRenderer.packSkyColour((ClientLevel) (Object) this, partialTick);
        if (c != null) cir.setReturnValue(c);
    }
}
