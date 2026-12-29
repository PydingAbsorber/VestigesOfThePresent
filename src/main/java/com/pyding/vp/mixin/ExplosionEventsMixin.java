package com.pyding.vp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.pyding.vp.events.EventHandler;
import com.pyding.vp.fabric.Hooks.Detonate;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Explosion.class)
abstract class ExplosionEventsMixin {
    @Shadow public abstract List<BlockPos> getToBlow();

    @WrapOperation(method = "explode", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
    private List<Entity> vp$explosion(Level level, Entity source, AABB bounds, Operation<List<Entity>> original) {
        List<Entity> entities = original.call(level, source, bounds);
        EventHandler.guardianExplosion(new Detonate((Explosion) (Object) this, getToBlow(), entities));
        return entities;
    }
}
