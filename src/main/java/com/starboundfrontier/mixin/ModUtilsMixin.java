package com.starboundfrontier.mixin;

import com.starboundfrontier.travel.FlightController;
import earth.terrarium.adastra.api.planets.Planet;
import earth.terrarium.adastra.common.utils.ModUtils;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Enforces the filed flight plan when Ad Astra's own planet menu is used (orbit plans hand over to that menu so the
 * player can dock at or construct a station). Every Ad Astra land / dock / construct packet passes through these.
 */
@Mixin(value = ModUtils.class, remap = false)
public abstract class ModUtilsMixin {

    @Inject(method = "canTeleportToPlanet", at = @At("RETURN"), cancellable = true)
    private static void sbf$restrictToPlan(Player player, Planet targetPlanet, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && !FlightController.menuChoiceAllowed(player, targetPlanet)) {
            player.displayClientMessage(Component.translatable("message.starbound_frontier.off_course")
                .withStyle(ChatFormatting.RED), true);
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "land", at = @At("HEAD"), cancellable = true)
    private static void sbf$guardLanding(ServerPlayer player, ServerLevel targetLevel, Vec3 pos, CallbackInfo ci) {
        if (!FlightController.landingAllowed(player, targetLevel)) {
            player.displayClientMessage(Component.translatable("message.starbound_frontier.orbit_only")
                .withStyle(ChatFormatting.RED), true);
            ci.cancel();
        }
    }
}
