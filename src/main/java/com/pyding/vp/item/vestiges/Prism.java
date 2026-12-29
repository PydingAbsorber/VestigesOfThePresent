package com.pyding.vp.item.vestiges;

import com.pyding.vp.client.sounds.SoundRegistry;
import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Random;

public class Prism extends Vestige{
    public Prism(){
        super(com.pyding.vp.item.ModItems.properties("prism").stacksTo(1));
    }

    @Override
    public void dataInit(int vestigeNumber, ChatFormatting color, int specialCharges, int specialCd, int ultimateCharges, int ultimateCd, int specialMaxTime, int ultimateMaxTime, boolean hasDamage, ItemStack stack) {
        super.dataInit(13, ChatFormatting.RED, 4, 60, 1, 60, 40, 60, hasDamage, stack);
    }

    @Override
    public void doSpecial(long seconds, Player player, Level level, ItemStack stack) {
        VPUtil.play(player,SoundRegistry.SOUL2.get());
        boolean found = false;
        for(LivingEntity entity: VPUtil.abilityRay(player,6,60,true,2,stack)) {
            if (entity instanceof Player && !isStellar(stack))
                continue;
            if (entity != null) {
                entity.getPersistentData().putLong("VPPrismBuff", System.currentTimeMillis() + specialMaxTime(stack));
                entity.getPersistentData().putInt("VPPrismDamage", new Random().nextInt(VPUtil.playerDamageSources(player,player).size())+1);
                VPUtil.spawnParticles(player, ParticleTypes.SOUL_FIRE_FLAME, entity.getX(), entity.getY(), entity.getZ(), 20, 0, 0.5, 0);
                found = true;
                break;
            }
        }
        if(isStellar(stack) && !found){
            player.getPersistentData().putLong("VPPrismBuff", System.currentTimeMillis() + specialMaxTime(stack));
            player.getPersistentData().putInt("VPPrismDamage", new Random().nextInt(VPUtil.playerDamageSources(player,player).size())+1);
            VPUtil.spawnParticles(player, ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY(), player.getZ(), 20, 0, 0.5, 0);
        }
        super.doSpecial(seconds, player, level, stack);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity entity, InteractionHand p_41401_) {
        if(player.isCreative()){
            player.sendSystemMessage(Component.literal("Is empty: " + VPUtil.getRareDrops().isEmpty() + " For entity: " + VPUtil.getRareDrops(entity)));
        }
        return super.interactLivingEntity(stack, player, entity, p_41401_);
    }

    @Override
    public void doUltimate(long seconds, Player player, Level level, ItemStack stack) {
        VPUtil.play(player,SoundRegistry.SOUL.get());
        VPUtil.spawnParticles(player, ParticleTypes.SOUL,6,1,0,-0.1,0,1,false);
        super.doUltimate(seconds, player, level, stack);
    }


    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
            return super.onLeftClickEntity(stack, player, entity);
    }
}
