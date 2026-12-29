package com.pyding.vp.item.vestiges;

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
import top.theillusivec4.curios.api.SlotContext;

public class SweetDonut extends Vestige{
    public SweetDonut(){
        super(com.pyding.vp.item.ModItems.properties("donut").stacksTo(1));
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
        float shieldBonus = player.getPersistentData().getFloatOr("VPShieldBonusDonut", 0.0F);
        float shield = VPUtil.scalePower(player.getMaxHealth()*3,6,player);
        if(VPUtil.getShield(player) < shield*(1+shieldBonus/100))
            VPUtil.addShield(player,shield,false);
        super.doSpecial(seconds, player, level, stack);
    }


    @Override
    public void doUltimate(long seconds, Player player, Level level, ItemStack stack) {
        VPUtil.play(player,SoundRegistry.HEAL1.get());
        player.getPersistentData().putBoolean("VPSweetUlt",true);
        if(isStellar(stack))
            VPUtil.setHealDebt(player,0);
        super.doUltimate(seconds, player, level, stack);
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        Player player = (Player) slotContext.entity();
        float bonus = VPUtil.scalePower(ConfigHandler.donutHealBonus.get(),6,player);
        if(player.getHealth() <= player.getMaxHealth()*0.5)
            bonus *= 2;
        player.getPersistentData().putFloat("VPHealBonusDonutPassive",bonus);
        // The bonuses of Saturation last only while there are Shields.
        float saturation = VPUtil.getShield(player) > 0 ? player.getPersistentData().getFloatOr("VPSaturation", 0F) : 0;
        player.getPersistentData().putFloat("VPHealBonusDonut", VPUtil.scalePower(saturation / 10,6,player));
        player.getPersistentData().putFloat("VPShieldBonusDonut", VPUtil.scalePower(saturation,6,player));
        if (saturation <= 0)
            player.getPersistentData().putFloat("VPDurationBonusDonut", 0);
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
            float saturation = player.getPersistentData().getFloatOr("VPSaturation", 0.0F);
            player.getPersistentData().putFloat("VPDurationBonusDonut", saturation / 10);
        }
        super.whileUltimate(player, stack);
    }

    @Override
    public void ultimateRecharges(Player player, ItemStack stack) {
        reset(player);
        super.ultimateRecharges(player, stack);
    }


    public void reset(Player player){
        player.getPersistentData().putBoolean("VPSweetUlt",false);
        player.getPersistentData().putFloat("VPSaturation",0);
        player.getPersistentData().putFloat("VPHealBonusDonut", 0);
        player.getPersistentData().putFloat("VPShieldBonusDonut", 0);
        player.getPersistentData().putFloat("VPHealBonusDonutPassive",0);
    }
}
