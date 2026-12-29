package com.pyding.vp.item.vestiges;

import com.pyding.vp.fabric.EntityData;

import com.pyding.vp.client.sounds.SoundRegistry;
import com.pyding.vp.network.PacketHandler;
import com.pyding.vp.network.packets.PlayerFlyPacket;
import com.pyding.vp.util.ConfigHandler;
import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import com.pyding.vp.fabric.SlotContext;

public class SweetDonut extends Vestige{
    public SweetDonut(){
        super();
    }

    @Override
    public void dataInit(int vestigeNumber, ChatFormatting color, int specialCharges, int specialCd, int ultimateCharges, int ultimateCd, int specialMaxTime, int ultimateMaxTime, boolean hasDamage, ItemStack stack) {
        super.dataInit(6, ChatFormatting.RED, 2, 50, 1, 100, 1, 10, hasDamage, stack);
    }

    @Override
    public void doSpecial(long seconds, Player player, Level level, ItemStack stack) {
        VPUtil.play(player,SoundRegistry.HEAL3.get());
        VPUtil.spawnParticles(player, ParticleTypes.HEART,1,1,0,-0.1,0,1,false);
        boolean low = player.getHealth() <= player.getMaxHealth() * 0.5;
        player.heal(VPUtil.scalePower(player.getMaxHealth()*0.4f,6,player));
        if(player instanceof ServerPlayer serverPlayer) {
            VPUtil.clearEffects(serverPlayer,false);
            if (low) {
                serverPlayer.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 20 * 20, 4));
                PacketHandler.sendToClient(new PlayerFlyPacket(4), serverPlayer);
            }
        }
        float shieldBonus = EntityData.of(player).getFloat("VPShieldBonusDonut");
        float shield = VPUtil.scalePower(player.getMaxHealth()*3,6,player);
        if(VPUtil.getShield(player) < shield*(1+shieldBonus/100))
            VPUtil.addShield(player,shield,false);
        super.doSpecial(seconds, player, level, stack);
    }


    @Override
    public void doUltimate(long seconds, Player player, Level level, ItemStack stack) {
        VPUtil.play(player,SoundRegistry.HEAL1.get());
        EntityData.of(player).putBoolean("VPSweetUlt",true);
        if(isStellar(stack))
            VPUtil.setHealDebt(player,0);
        super.doUltimate(seconds, player, level, stack);
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        if (!(slotContext.entity() instanceof Player player)) return;
        float bonus = VPUtil.scalePower(ConfigHandler.donutHealBonus.get(),6,player);
        if(player.getHealth() <= player.getMaxHealth()*0.5)
            bonus *= 2;
        EntityData.of(player).putFloat("VPHealBonusDonutPassive",bonus);
        // The bonuses of Saturation last only while there are Shields.
        float saturation = VPUtil.getShield(player) > 0 ? EntityData.of(player).getFloat("VPSaturation") : 0;
        EntityData.of(player).putFloat("VPHealBonusDonut", VPUtil.scalePower(saturation / 10,6,player));
        EntityData.of(player).putFloat("VPShieldBonusDonut", VPUtil.scalePower(saturation,6,player));
        if (saturation <= 0)
            EntityData.of(player).putFloat("VPDurationBonusDonut", 0);
        if(isStellar(stack) && VPUtil.getShield(player)>0)
            VPUtil.clearEffects(player,false);
        if(player.getHealth() >= player.getMaxHealth() && player.hasEffect(MobEffects.REGENERATION)){
            player.heal(VPUtil.scalePower(player.getEffect(MobEffects.REGENERATION).getAmplifier()+1,6,player));
        }
        super.curioTick(slotContext, stack);
    }

    @Override
    public void whileUltimate(Player player, ItemStack stack) {
        if(VPUtil.getShield(player) > 0) {
            if(player.tickCount % 20 == 0)
                VPUtil.spawnParticles(player, ParticleTypes.HEART,1,1,0,-0.1,0,1,false);
            float saturation = EntityData.of(player).getFloat("VPSaturation");
            EntityData.of(player).putFloat("VPDurationBonusDonut", saturation / 10);
        }
        super.whileUltimate(player, stack);
    }

    @Override
    public void ultimateRecharges(Player player, ItemStack stack) {
        reset(player);
        super.ultimateRecharges(player, stack);
    }


    public void reset(Player player){
        EntityData.of(player).putBoolean("VPSweetUlt",false);
        EntityData.of(player).putFloat("VPSaturation",0);
        EntityData.of(player).putFloat("VPHealBonusDonut", 0);
        EntityData.of(player).putFloat("VPShieldBonusDonut", 0);
        EntityData.of(player).putFloat("VPHealBonusDonutPassive",0);
    }
}
