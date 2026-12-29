package com.pyding.vp.mixin;

import com.pyding.vp.fabric.EntityData;

import com.pyding.vp.capability.VestigeCapProvider;


import com.pyding.vp.item.VipActivator;
import com.pyding.vp.util.ConfigHandler;
import com.pyding.vp.util.ServerConfig;
import com.pyding.vp.util.VPUtil;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

@Mixin(value = LivingEntity.class, priority = 0)
public abstract class VPLivingEntityMixin {

    @Inject(method = "getDamageAfterMagicAbsorb",at = @At("RETURN"),cancellable = true, require = 1)
    protected void fuckEnchantmentsFinallyIHope(DamageSource p_21193_, float p_21194_,CallbackInfoReturnable<Float> info){
        LivingEntity entity = (LivingEntity)(Object)this;
        if (p_21193_.is(DamageTypeTags.BYPASSES_ENCHANTMENTS) || p_21193_.is(DamageTypeTags.BYPASSES_EFFECTS) || !(entity.level() instanceof ServerLevel level)) return;
        org.apache.commons.lang3.mutable.MutableFloat inverted = new org.apache.commons.lang3.mutable.MutableFloat();
        for (ItemStack stack : entity.getArmorSlots()) {
            VPUtil.negativeEnchantments(stack, entity.registryAccess()).forEach((enchantment, amount) ->
                    enchantment.value().modifyDamageProtection(level, -amount, stack, entity, p_21193_, inverted));
        }
        if (inverted.floatValue() != 0) {
            // The returned damage already includes resistance and the remaining positive protection.
            float protection = EnchantmentHelper.getDamageProtection(level, entity, p_21193_);
            float vanilla = 1F - Math.max(0F, Math.min(20F, protection)) / 25F;
            info.setReturnValue(info.getReturnValueF() / vanilla * (1F - Math.min(20F, protection - inverted.floatValue()) / 25F));
        }
    }

    @Inject(method = "getHealth",at = @At("HEAD"),cancellable = true, require = 1)
    protected void getHealth(CallbackInfoReturnable<Float> cir){
        LivingEntity entity = (LivingEntity)(Object)this;
        boolean roflan = VPUtil.isRoflanEbalo(entity);
        if (entity instanceof Player player && VPUtil.isTracking(player))
            VPUtil.printTrack("getHealthMix isRoflan: " + roflan, player);
        if (roflan){
            cir.setReturnValue(0f);
        }
    }

    @Inject(method = "isAlive",at = @At("HEAD"),cancellable = true, require = 1)
    protected void isAlive(CallbackInfoReturnable<Boolean> cir){
        LivingEntity entity = (LivingEntity)(Object)this;
        boolean roflan = VPUtil.isRoflanEbalo(entity);
        if (entity instanceof Player player && VPUtil.isTracking(player))
            VPUtil.printTrack("isAliveMix isRoflan: " + roflan, player);
        if (roflan){
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "setHealth",at = @At("HEAD"),cancellable = true, require = 1)
    protected void setHealthMix(float amount, CallbackInfo ci){
        LivingEntity entity = (LivingEntity)(Object)this;
        if(VPUtil.isRoflanEbalo(entity)) {
            ci.cancel();
            return;
        }
        if(entity.getHealth() < amount)
            return;
        if(VPUtil.isNpc(entity.getType()) || VPUtil.getOverShield(entity) > 0){
            ci.cancel();
            return;
        }
        if(ConfigHandler.isLoaded() && ServerConfig.cruelMode.get() && (VPUtil.isNightmareBoss(entity) || VPUtil.isBoss(entity))){
            ci.cancel();
            float damage = VPUtil.dpsAbsorption(entity,entity.getHealth()-amount);
            ((EntityVzlom)this).getEntityData().set(LivingEntityVzlom.getDataHealth(),entity.getHealth() - damage);
        }
    }

    @Inject(method = "getMaxHealth",at = @At("RETURN"),cancellable = true, require = 1)
    protected void getMaxHealthMix(CallbackInfoReturnable<Float> cir){
        LivingEntity entity = (LivingEntity)(Object)this;
        if(ConfigHandler.isLoaded() && ServerConfig.cruelMode.get() && ((ConfigHandler.unlockHp.get() || cir.getReturnValue() <= 2048) && VPUtil.isNightmareBoss(entity)) && VPUtil.getBaseHealth(((EntityVzlom)this).getTypeMix()) != 0){
            float maxHealth = Math.max(600,VPUtil.getBaseHealth(((EntityVzlom)this).getTypeMix())) * (float)(ServerConfig.bossHP.get()+0);
            if(entity.getAttributes() != null){
                maxHealth *= 10;
            }
            cir.setReturnValue(maxHealth); //i hate this so fucking much, some bullshit server mod locks hp to 2048 and thats it
        }
        // The attribute stops at 1024, which took the added health away from the bosses of Cruel mode.
        else if(cir.getReturnValue() >= 1024 && !(entity instanceof Player) && ConfigHandler.isLoaded() && ServerConfig.cruelMode.get() && VPUtil.isBoss(entity) && !VPUtil.isNightmareBoss(entity)){
            float maxHealth = VPUtil.uncappedMaxHealth(entity);
            if(maxHealth > cir.getReturnValue())
                cir.setReturnValue(maxHealth);
        }
    }

    @Inject(method = "getScale",at = @At("RETURN"),cancellable = true, require = 1)
    protected void getScaleMix(CallbackInfoReturnable<Float> cir){
        LivingEntity entity = (LivingEntity)(Object)this;
        if(VPUtil.isNightmareBoss(entity)){
            cir.setReturnValue(3f);
        }
    }

    @Inject(method = "getDimensions(Lnet/minecraft/world/entity/Pose;)Lnet/minecraft/world/entity/EntityDimensions;", at = @At("RETURN"), cancellable = true)
    private void vp$nightmareFixedSize(net.minecraft.world.entity.Pose pose, CallbackInfoReturnable<net.minecraft.world.entity.EntityDimensions> cir) {
        LivingEntity entity = (LivingEntity) (Object) this;
        var size = cir.getReturnValue();
        if (pose != net.minecraft.world.entity.Pose.SLEEPING && size.fixed() && VPUtil.isNightmareBoss(entity)) {
            cir.setReturnValue(net.minecraft.world.entity.EntityDimensions.fixed(size.width() * 3F, size.height() * 3F));
        }
    }

    @Inject(method = "die",at = @At("HEAD"),cancellable = true, require = 1)
    protected void dieMix(DamageSource p_21014_, CallbackInfo ci){
        LivingEntity entity = (LivingEntity)(Object)this;
        if(VPUtil.isNightmareBoss(entity) && (VPUtil.getOverShield(entity) > 0 || entity.getHealth() > 0) && VPUtil.canResurrect(entity)){
            ci.cancel();
        }
    }

    @Inject(method = "dropAllDeathLoot", at = @At("HEAD"), cancellable = true)
    private void onDropAllDeathLoot(ServerLevel level, DamageSource damageSource, CallbackInfo ci) {
        if((Object)this instanceof LivingEntity livingEntity){
            EntityData.of(livingEntity).putBoolean("VPWasDrop",true);
        }
        if((Object)this instanceof Player player) {
            if (VestigeCapProvider.get(player).map(cap -> cap.getVip()).orElse(0L) > System.currentTimeMillis()) {
                boolean oneHourOfTortures = VPUtil.isRoflanEbalo(player);
                if(oneHourOfTortures)
                    VPUtil.setRoflanEbalo(player,-1);
                VipActivator.saveInventory(player);
                ci.cancel();
                if(oneHourOfTortures)
                    VPUtil.setRoflanEbalo(player,VPUtil.deathTime+System.currentTimeMillis());
            } else VipActivator.discardBackup(player);
        }
    }

    @Inject(method = "hasEffect",at = @At("RETURN"),cancellable = true, require = 1)
    private void hasEffect(Holder<MobEffect> effect, CallbackInfoReturnable<Boolean> cir){
        if(VPUtil.isRoflanEbalo(((LivingEntity)(Object)this)))
            cir.setReturnValue(false);
    }

    @Inject(method = "getEffect",at = @At("RETURN"),cancellable = true, require = 1)
    private void getEffect(Holder<MobEffect> effect, CallbackInfoReturnable<MobEffectInstance> cir){
        if(VPUtil.isRoflanEbalo(((LivingEntity)(Object)this)))
            cir.setReturnValue(null);
    }

    @Inject(method = "getActiveEffects",at = @At("RETURN"),cancellable = true, require = 1)
    private void getEffects(CallbackInfoReturnable<Collection<MobEffectInstance>> cir){
        if(VPUtil.isRoflanEbalo(((LivingEntity)(Object)this))) {
            cir.setReturnValue(new ArrayList<>());
        }
    }

    @Inject(method = "getActiveEffectsMap",at = @At("RETURN"),cancellable = true, require = 1)
    private void getEffectsMap(CallbackInfoReturnable<Map<MobEffect, MobEffectInstance>> cir){
        if(VPUtil.isRoflanEbalo(((LivingEntity)(Object)this))) {
            cir.setReturnValue(new HashMap<>());
        }
    }
}
