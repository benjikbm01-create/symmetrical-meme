package com.starhaven.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.serialization.Lifecycle;
import com.starhaven.Starhaven;
import net.minecraft.client.gui.screens.worldselection.WorldOpenFlows;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.WorldStem;
import net.minecraft.world.level.storage.WorldData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Starhaven's planets are datapack dimensions, which makes vanilla flag every world as using "experimental settings"
 * and ask for a backup each time it is opened (and warn when one is created). That warning is about vanilla
 * features that may break; here it only means "this world has Starhaven's dimensions", so it is skipped for those
 * worlds. Worlds with other experimental content still get the warning.
 */
@Mixin(WorldOpenFlows.class)
public abstract class WorldOpenFlowsMixin {

    @WrapOperation(method = "openWorldCheckWorldStemCompatibility",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/WorldData;worldGenSettingsLifecycle()Lcom/mojang/serialization/Lifecycle;"))
    private Lifecycle starhaven$ourDimensionsAreStable(WorldData data, Operation<Lifecycle> original, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) WorldStem stem) {
        Lifecycle lifecycle = original.call(data);
        if (lifecycle == Lifecycle.stable()) return lifecycle;
        var stems = stem.registries().compositeAccess().registryOrThrow(Registries.LEVEL_STEM);
        boolean ours = stems.keySet().stream().anyMatch(id -> id.getNamespace().equals(Starhaven.MOD_ID));
        boolean onlyOurs = stems.entrySet().stream()
            .filter(e -> stems.registrationInfo(e.getKey()).map(i -> i.lifecycle()).orElse(Lifecycle.stable()) != Lifecycle.stable())
            .allMatch(e -> e.getKey().location().getNamespace().equals(Starhaven.MOD_ID));
        return ours && onlyOurs ? Lifecycle.stable() : lifecycle;
    }

    @ModifyVariable(method = "confirmWorldCreation", at = @At("HEAD"), argsOnly = true)
    private static Lifecycle starhaven$creationIsStable(Lifecycle lifecycle) {
        // a new world gets Starhaven's dimensions from the mod itself; nothing else changes the lifecycle at creation
        // unless the player picked experimental options, which vanilla reports separately (feature flags)
        return lifecycle == Lifecycle.experimental() ? Lifecycle.stable() : lifecycle;
    }
}
