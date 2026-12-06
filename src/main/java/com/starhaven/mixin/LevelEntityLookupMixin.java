package com.starhaven.mixin;

import com.starhaven.odyssey.OdysseyEntity;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Entity look-ups only search the sections near the box asked about, and an entity lives in the section of its centre.
 * A parked Odyssey's hull is 135 blocks long, so a player floating beside it is many sections from that centre and the
 * crosshair never finds it. Like vanilla does for dragon parts, loaded shells whose box crosses the search box are added.
 */
@Mixin(Level.class)
public abstract class LevelEntityLookupMixin {

    @Inject(method = "getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;", at = @At("RETURN"))
    private void starhaven$addOdysseyHulls(Entity except, AABB box, Predicate<? super Entity> predicate, CallbackInfoReturnable<List<Entity>> cir) {
        if (OdysseyEntity.LOADED.isEmpty()) return;
        Level self = (Level) (Object) this;
        List<Entity> found = cir.getReturnValue();
        for (OdysseyEntity shell : OdysseyEntity.LOADED) {
            if (shell == except || shell.isRemoved() || shell.level() != self || found.contains(shell)) continue;
            if (shell.getBoundingBox().intersects(box) && predicate.test(shell)) found.add(shell);
        }
    }
}
