package com.starhaven.mixin.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.starhaven.client.StarhavenClient;
import com.starhaven.ship.SkylarkEntity;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Flight keys win in the cockpit. Vanilla gives each physical key to exactly one key mapping, and its Advancements key
 * is also L by default: pressing L in a flying ship opened the Advancements screen instead of landing. While the
 * player sits in a spacecraft, a press of the take-off or land key goes to that key (everywhere else vanilla decides).
 */
@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin {

    @Inject(method = "click", at = @At("HEAD"), cancellable = true)
    private static void starhaven$flightKeysFirst(InputConstants.Key key, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || !(mc.player.getVehicle() instanceof SkylarkEntity)) return;
        for (KeyMapping flight : new KeyMapping[]{StarhavenClient.TAKEOFF, StarhavenClient.LAND}) {
            if (KeyBindingHelper.getBoundKeyOf(flight).equals(key)) {
                KeyMappingAccessor acc = (KeyMappingAccessor) flight;
                acc.starhaven$setClickCount(acc.starhaven$getClickCount() + 1);
                ci.cancel();
                return;
            }
        }
    }
}
