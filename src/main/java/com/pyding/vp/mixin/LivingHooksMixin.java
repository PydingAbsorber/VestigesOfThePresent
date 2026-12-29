package com.pyding.vp.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.pyding.vp.events.EventHandler;
import com.pyding.vp.events.FreezeEvents;
import com.pyding.vp.fabric.GameEvents;
import com.pyding.vp.fabric.Hooks.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingHooksMixin {
    @Shadow protected Player lastHurtByPlayer;
    @Shadow protected int useItemRemaining;

    @Inject(method = "swing(Lnet/minecraft/world/InteractionHand;Z)V", at = @At("HEAD"))
    private void vp$swing(InteractionHand hand, boolean self, CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        ItemStack stack = entity.getItemInHand(hand);
        if (stack.getItem() instanceof com.pyding.vp.item.EventHorizon horizon) horizon.onEntitySwing(stack, entity);
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void vp$tick(CallbackInfo ci) {
        EventHandler.tick(new LivingTickEvent((LivingEntity) (Object) this));
    }

    @WrapOperation(method = "actuallyHurt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;getDamageAfterArmorAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F"))
    private float vp$beforeArmor(LivingEntity entity, DamageSource source, float amount, Operation<Float> original) {
        return original.call(entity, source, GameEvents.beforeArmor(entity, source, amount));
    }

    @WrapOperation(method = "actuallyHurt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;setHealth(F)V"))
    private void vp$afterAbsorption(LivingEntity entity, float health, Operation<Void> original, DamageSource source, float amount) {
        float damage = GameEvents.afterAbsorption(entity, source, entity.getHealth() - health);
        if (damage != 0) original.call(entity, entity.getHealth() - damage);
    }

    @ModifyArg(method = "heal", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;setHealth(F)V"))
    private float vp$heal(float health) {
        LivingEntity entity = (LivingEntity) (Object) this;
        var event = new LivingHealEvent(entity, health - entity.getHealth());
        EventHandler.onHeal(event);
        return entity.getHealth() + (event.isCanceled() ? 0 : event.getAmount());
    }

    @Inject(method = "checkTotemDeathProtection", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"), cancellable = true)
    private void vp$totem(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        var event = new LivingUseTotemEvent((LivingEntity) (Object) this, source);
        EventHandler.totemUsing(event);
        if (event.isCanceled()) cir.setReturnValue(false);
    }

    @Inject(method = "startUsingItem", at = @At("HEAD"), cancellable = true)
    private void vp$startUsing(InteractionHand hand, CallbackInfo ci) {
        LivingEntity entity = (LivingEntity) (Object) this;
        var event = new Start(entity, entity.getItemInHand(hand));
        FreezeEvents.useStart(event);
        if (event.isCanceled()) ci.cancel();
    }

    @Inject(method = "updateUsingItem", at = @At("HEAD"))
    private void vp$using(ItemStack stack, CallbackInfo ci) {
        var event = new Tick((LivingEntity) (Object) this, stack, useItemRemaining);
        EventHandler.onBowUseTick(event);
        useItemRemaining = event.getDuration();
    }

    @WrapOperation(method = "completeUsingItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;finishUsingItem(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack vp$finishEating(ItemStack stack, Level level, LivingEntity entity, Operation<ItemStack> original) {
        ItemStack before = stack.copy();
        ItemStack result = original.call(stack, level, entity);
        EventHandler.eatEvent(new Finish(entity, before));
        return result;
    }

    @Inject(method = "onEffectAdded", at = @At("TAIL"))
    private void vp$effect(MobEffectInstance effect, Entity source, CallbackInfo ci) {
        var event = new Added((LivingEntity) (Object) this, effect);
        EventHandler.effectEvent(event);
        EventHandler.onEffect(event);
    }

    @ModifyArg(method = "dropExperience", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/ExperienceOrb;award(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;I)V"), index = 2)
    private int vp$experience(int amount) {
        var event = new LivingExperienceDropEvent((LivingEntity) (Object) this, lastHurtByPlayer, amount);
        EventHandler.dropExpEvent(event);
        return event.getDroppedExperience();
    }

    @Inject(method = "getVisibilityPercent", at = @At("RETURN"), cancellable = true)
    private void vp$visibility(Entity observer, CallbackInfoReturnable<Double> cir) {
        double visibility = EventHandler.catVisibility((LivingEntity) (Object) this, cir.getReturnValue());
        if (visibility != cir.getReturnValue()) cir.setReturnValue(visibility);
    }

    @Inject(method = "causeFallDamage", at = @At("HEAD"), cancellable = true)
    private void vp$softLanding(float distance, float multiplier, DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        if (EventHandler.landsSoftly((LivingEntity) (Object) this)) cir.setReturnValue(false);
    }

    @Inject(method = "randomTeleport", at = @At("HEAD"), cancellable = true)
    private void vp$teleport(double x, double y, double z, boolean particles, CallbackInfoReturnable<Boolean> cir) {
        var event = new EntityTeleportEvent((LivingEntity) (Object) this);
        EventHandler.teleportEvent(event);
        if (event.isCanceled()) cir.setReturnValue(false);
    }
}
