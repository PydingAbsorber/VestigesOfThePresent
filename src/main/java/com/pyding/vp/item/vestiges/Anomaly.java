package com.pyding.vp.item.vestiges;

import com.pyding.vp.capability.VestigeCapProvider;


import com.pyding.vp.capability.VestigeCap;
import com.pyding.vp.client.sounds.SoundRegistry;
import com.pyding.vp.util.ConfigHandler;
import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.EnderEyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class Anomaly extends Vestige{
    public Anomaly(){
        super();
    }

    @Override
    public void dataInit(int vestigeNumber, ChatFormatting color, int specialCharges, int specialCd, int ultimateCharges, int ultimateCd, int specialMaxTime, int ultimateMaxTime, boolean hasDamage, ItemStack stack) {
        super.dataInit(10, ChatFormatting.LIGHT_PURPLE, 4, 15, 1, 360, 30, 1, true, stack);
    }

    @Override
    public void doSpecial(long seconds, Player player, Level level, ItemStack stack) {
        VPUtil.play(player,SoundRegistry.TELEPORT1.get());
        if(player.getMainHandItem().getItem() instanceof EnderEyeItem){
            fuckNbt();
            VPUtil.setNbt(stack,"VPReturnX", player.getX());
            VPUtil.setNbt(stack,"VPReturnY", player.getY());
            VPUtil.setNbt(stack,"VPReturnZ", player.getZ());
            VPUtil.setNbt(stack,"VPReturnKey", player.getCommandSenderWorld().dimension().location().getPath());
            VPUtil.setNbt(stack,"VPReturnDir", player.getCommandSenderWorld().dimension().location().getNamespace());
        } else {
            for(LivingEntity entity: VPUtil.abilityRay(player,3,60,true,2,stack)){
                if(player instanceof ServerPlayer serverPlayer){
                    double localX = player.getDeltaMovement().x * Math.cos(-player.getYRot()) - player.getDeltaMovement().z * Math.sin(-player.getYRot());
                    if (!(localX < -0.1 || localX > 0.1)) {
                        serverPlayer.teleportTo(entity.getX() - 1, entity.getY(), entity.getZ() - 1);
                        VPUtil.dealDamage(entity, player, player.damageSources().dragonBreath(), VPUtil.scalePower(400, 10, player), 2);
                        VPUtil.addRadiance(this.getClass(), VPUtil.getRadianceSpecial(), player);
                        VPUtil.antiTp(entity, seconds);
                    }
                }
            }
        }
        VPUtil.spawnParticles(player, ParticleTypes.PORTAL,3,1,0,-0.1,0,1,false);
        super.doSpecial(seconds, player, level, stack);
    }

    @Override
    public void doUltimate(long seconds, Player player, Level level, ItemStack stack) {
        if(player instanceof ServerPlayer serverPlayer){
            VestigeCap cap = serverPlayer.getCapability(VestigeCapProvider.playerCap).orElse(null);
            if (cap == null) return;
            Random random = new Random();
            if(isStellar(stack) && (random.nextDouble() < VPUtil.scalePower(ConfigHandler.anomalyPlayerTeleportChance.get(),10,player))){
                int counter = 0;
                List<ServerPlayer> players = new ArrayList<>(serverPlayer.getCommandSenderWorld().getServer().getPlayerList().getPlayers());
                java.util.Collections.shuffle(players);
                for(ServerPlayer victim: players){
                    if(victim != serverPlayer){
                        counter++;
                        serverPlayer.teleportTo((ServerLevel) victim.getCommandSenderWorld(),victim.getX(),victim.getY(),victim.getZ(),0,0);
                        break;
                    }
                }
                if(counter == 0)
                    player.sendSystemMessage(Component.literal("There are no other players!"));
                VPUtil.play(player, SoundRegistry.TELEPORT2.get());
            }
            else {
                List<String> list = new ArrayList<>(cap.getRandomDimension());
                if(list.isEmpty()) {
                    player.sendSystemMessage(Component.literal("Somehow world list is empty?!?!?!?!?!?!"));
                    return;
                }
                String key = list.get(0);
                String path = list.get(1);
                ServerLevel serverLevel = serverPlayer.getCommandSenderWorld().getServer().getLevel(VPUtil.getWorldKey(path, key));
                if (serverLevel == null) {
                    serverLevel = serverPlayer.getCommandSenderWorld().getServer().getLevel(Level.OVERWORLD);
                }
                double x;
                double z;
                double borderX;
                double borderZ;
                if(ConfigHandler.anomalyBorder.get() == 0){
                    borderX = level.getWorldBorder().getMaxX();
                    borderZ = level.getWorldBorder().getMaxZ();
                } else {
                    borderX = ConfigHandler.anomalyBorder.get();
                    borderZ = borderX;
                }
                if (random.nextDouble() < 0.5) {
                    x = random.nextInt(Math.max(1, (int) borderX));
                } else {
                    x = random.nextInt(Math.max(1, (int) borderX));
                    x *= -1;
                }
                if (random.nextDouble() < 0.5) {
                    z = random.nextInt(Math.max(1, (int) borderZ));
                } else {
                    z = random.nextInt(Math.max(1, (int) borderZ));
                    z *= -1;
                }
                double y = random.nextInt(220);
                serverPlayer.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING,5*20));
                serverPlayer.teleportTo(serverLevel, x, y, z, 0, 0);
                VPUtil.teleportRandomly(serverPlayer,50);
                VPUtil.spawnParticles(player, ParticleTypes.PORTAL,8,1,0,-0.1,0,1,false);
                VPUtil.play(player, SoundRegistry.TELEPORT2.get());
            }
        }
        super.doUltimate(seconds, player, level, stack);
    }
}
