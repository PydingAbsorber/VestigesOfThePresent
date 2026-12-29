package com.pyding.vp.mixin;

import com.pyding.vp.fabric.EntityData;

import com.pyding.vp.item.ModItems;
import com.pyding.vp.util.ConfigHandler;
import com.pyding.vp.util.ServerConfig;
import com.pyding.vp.util.VPUtil;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = Mob.class)
public abstract class MobMixin {

    /** Stunned by the claws of the Cat Ears. */
    @Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true)
    private void vp$stun(CallbackInfo ci) {
        if (com.pyding.vp.item.vestiges.CatEars.isStunned((Mob) (Object) this))
            ci.cancel();
    }

    @Inject(method = "setTarget",at = @At("HEAD"),cancellable = true, require = 1)
    private void setTargetMixin(LivingEntity livingEntity, CallbackInfo ci){
        Mob mob = (Mob)(Object)this;
        if (livingEntity != null && com.pyding.vp.util.SoulGuardian.owned(mob) && !com.pyding.vp.util.SoulGuardian.hostile(mob, livingEntity)) ci.cancel();
    }

    @Inject(method = "getTarget",at = @At("RETURN"),cancellable = true, require = 1)
    private void getTargetMixin(CallbackInfoReturnable<LivingEntity> cir){
        Mob mob = ((Mob)(Object)this);
        if (com.pyding.vp.util.SoulGuardian.owned(mob)) {
            if (!com.pyding.vp.util.SoulGuardian.hostile(mob, cir.getReturnValue())) cir.setReturnValue(null);
            return;
        }
        LivingEntity companion = com.pyding.vp.util.SoulGuardianAggro.target(mob);
        if (companion != null) {
            cir.setReturnValue(companion);
            return;
        }
        if (!VPUtil.isNightmareBoss(mob)) return;
        if (!(cir.getReturnValue() instanceof Player current) || !current.isAlive() || current.isSpectator() || mob.distanceToSqr(current) > 45 * 45) {
            Player player = mob.level().getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), 45,
                    candidate -> candidate instanceof Player p && p.isAlive() && !p.isSpectator());
            cir.setReturnValue(player != null && player.isAlive() && !player.isSpectator() ? player : null);
        }
        else if(cir.getReturnValue() instanceof Player player && EntityData.of(mob).hasUUID("VPPlayer") && player.getUUID().compareTo(EntityData.of(mob).getUUID("VPPlayer")) == 0){
            cir.setReturnValue(null);
        }
    }

    @Inject(method = "getEquipmentDropChance",at = @At("RETURN"),cancellable = true, require = 1)
    private void getEquipmentDropChanceMixin(EquipmentSlot p_21520_, CallbackInfoReturnable<Float> cir){
        if (!ConfigHandler.isLoaded() || !ServerConfig.cruelMode.get() || cir.getReturnValue() >= 1F) return;
        Mob mob = (Mob)(Object)this;
        var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(mob.getItemBySlot(p_21520_).getItem());
        var type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType());
        if (item != null && "minecraft".equals(item.getNamespace()) && type != null && "minecraft".equals(type.getNamespace())) cir.setReturnValue(0F);
    }
}
