package com.pyding.vp.item.vestiges;

import com.pyding.vp.client.sounds.SoundRegistry;
import com.pyding.vp.util.ConfigHandler;
import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.Random;

public class Chaos extends Vestige{
    public Chaos(){
        super(com.pyding.vp.item.ModItems.properties("chaos").stacksTo(1));
    }

    @Override
    public void dataInit(int vestigeNumber, ChatFormatting color, int specialCharges, int specialCd, int ultimateCharges, int ultimateCd, int specialMaxTime, int ultimateMaxTime, boolean hasDamage, ItemStack stack) {
        super.dataInit(14, ChatFormatting.DARK_PURPLE, 1, 20, 1, 30, 20, 20, hasDamage, stack);
    }

    @Override
    public void doUltimate(long seconds, Player player, Level level, ItemStack stack) {
        VPUtil.play(player,SoundRegistry.CHAOS_CORE.get());
        player.getPersistentData().putInt("VPChaosArrows", VPUtil.scalePower(10 + new Random().nextInt(70),14,player));
        VPUtil.spawnParticles(player, ParticleTypes.NAUTILUS,12,1,0,-0.1,0,1,false);
        super.doUltimate(seconds, player, level, stack);
    }

    @Override
    public void whileUltimate(Player player, ItemStack stack) {
        int strelyalki = player.getPersistentData().getIntOr("VPChaosArrows", 0);
        if(strelyalki > 0){
            double range = 5 * VPUtil.abilityAreaMultiplier(player, 3, stack);
            for(Object o: VPUtil.getEntitiesAroundOfType(Projectile.class,player,range,range,range,false)){
                if(o instanceof Projectile projectile){
                    Entity entity = projectile.getOwner();
                    if(entity != player && strelyalki > 0) {
                        projectile.setDeltaMovement(projectile.getDeltaMovement().reverse());
                        projectile.setOwner(player);
                        player.getPersistentData().putInt("VPChaosArrows", --strelyalki);
                    }
                }
            }
        }
        super.whileUltimate(player, stack);
    }

    @Override
    public void doSpecial(long seconds, Player player, Level level, ItemStack stack) {
        VPUtil.play(player,SoundRegistry.CHAOS_CORE.get());
        Random random = new Random();
        player.getPersistentData().putInt("VPChaos",random.nextInt(ConfigHandler.chaosCharges.get()) + 1);
        VPUtil.spawnParticles(player, ParticleTypes.NAUTILUS,12,1,0,-0.1,0,1,false);
        super.doSpecial(seconds, player, level, stack);
    }

    @Override
    public void ultimateEnds(Player player, ItemStack stack) {
        player.getPersistentData().putInt("VPChaosArrows", 0);
        super.ultimateEnds(player, stack);
    }
}
