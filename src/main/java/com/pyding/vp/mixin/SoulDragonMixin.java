package com.pyding.vp.mixin;

import com.pyding.vp.util.SoulGuardian;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import com.pyding.vp.util.SoulGuardianAggro;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(EnderDragon.class)
public abstract class SoulDragonMixin {
    @ModifyVariable(method = {"knockBack", "hurt(Ljava/util/List;)V"}, at = @At("HEAD"), argsOnly = true)
    private List<Entity> vp$guardHits(List<Entity> targets) {
        EnderDragon dragon = (EnderDragon)(Object)this;
        if (!SoulGuardian.owned(dragon)) return targets;
        return targets.stream().filter(entity -> entity instanceof LivingEntity living && SoulGuardian.hostile(dragon, living)).toList();
    }

    @Redirect(method = "hurt(Lnet/minecraft/world/entity/boss/EnderDragonPart;Lnet/minecraft/world/damagesource/DamageSource;F)Z", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/damagesource/DamageSource;is(Lnet/minecraft/tags/TagKey;)Z"))
    private boolean vp$guardianDamage(DamageSource source, TagKey<DamageType> tag) {
        if (source.is(tag)) return true;
        if (!(source.getEntity() instanceof LivingEntity attacker)) return false;
        EnderDragon dragon = (EnderDragon)(Object)this;
        return SoulGuardian.owned(attacker) && SoulGuardian.hostile(attacker, dragon)
                || SoulGuardianAggro.canEngage(attacker, dragon);
    }

    @Inject(method = "checkWalls", at = @At("HEAD"), cancellable = true)
    private void vp$guardWalls(AABB box, CallbackInfoReturnable<Boolean> cir) {
        if (SoulGuardian.owned((EnderDragon)(Object)this)) cir.setReturnValue(false);
    }
}
