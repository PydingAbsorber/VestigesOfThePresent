package com.pyding.vp.item.vestiges;

import com.pyding.vp.capability.VestigeCapProvider;

import com.pyding.vp.fabric.EntityData;

import com.pyding.vp.client.sounds.SoundRegistry;
import com.pyding.vp.effects.VPEffects;
import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.level.Level;
import com.pyding.vp.fabric.SlotContext;

public class Book extends Vestige{
    public Book(){
        super();
    }

    @Override
    public void dataInit(int vestigeNumber, ChatFormatting color, int specialCharges, int specialCd, int ultimateCharges, int ultimateCd, int specialMaxTime, int ultimateMaxTime, boolean hasDamage, ItemStack stack) {
        super.dataInit(12, ChatFormatting.LIGHT_PURPLE, 1, 10, 1, 90, 15, 60, hasDamage, stack);
    }

    @Override
    public void doSpecial(long seconds, Player player, Level level, ItemStack stack) {
        if (level.isClientSide) return;
        VPUtil.play(player,SoundRegistry.MAGIC_EFFECT2.get());
        for(LivingEntity entity: VPUtil.getAbilityEntities(player,30,30,30,false,2,stack)){
            if (!entity.isAlive() || entity.isRemoved() || VPUtil.isProtectedFromHit(player,entity))
                continue;
            VPUtil.negativnoEnchant(entity,player);
            long expiry = System.currentTimeMillis() + 15000L;
            if (entity instanceof Player target) {
                VestigeCapProvider.get(target).ifPresent(cap -> {
                    if (cap.getBookCurse() < expiry) cap.setBookCurse(expiry, target);
                });
            }
            if (EntityData.of(entity).getLong("VPBookCurse") < expiry) EntityData.of(entity).putLong("VPBookCurse", expiry);
            entity.addEffect(new MobEffectInstance(VPEffects.DISAPPOINED.get(), (15*20)));
        }
        VPUtil.spawnParticles(player, ParticleTypes.ENCHANT,10,1,0,-0.1,0,1,false);
        super.doSpecial(seconds, player, level, stack);
    }

    @Override
    public void doUltimate(long seconds, Player player, Level level, ItemStack stack) {
        VPUtil.play(player,SoundRegistry.MAGIC_EFFECT1.get());
        VPUtil.spawnParticles(player, ParticleTypes.ENCHANTED_HIT,8,1,0,-0.1,0,1,false);
        super.doUltimate(seconds, player, level, stack);
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        super.curioTick(slotContext, stack);
    }

    public static void loseStar(ItemStack stack, Player player){
        if(isTripleStellar(stack))
            VPUtil.setNbt(stack,"VPCursed",0);
        if(isStellar(stack)){
            int soul = (VPUtil.getSoulIntegrity(player) + VPUtil.getMaxSoulIntegrity(player))/4;
            for(LivingEntity entity: VPUtil.getAbilityEntities(player,30,30,30,true,1,stack)){
                if(entity != player){
                    VPUtil.modifySoulIntegrity(entity,player,-VPUtil.scalePower(soul,12,player));
                }
            }
        }
        decreaseStars(stack);
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return super.isEnchantable(stack);
    }
}
