package com.pyding.vp.item.vestiges;

import com.pyding.vp.client.sounds.SoundRegistry;
import com.pyding.vp.entity.BlackHole;
import com.pyding.vp.network.PacketHandler;
import com.pyding.vp.network.packets.PlayerFlyPacket;
import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class Atlas extends Vestige{
    public Atlas(){
        super(com.pyding.vp.item.ModItems.properties("atlas").stacksTo(1));
    }

    @Override
    public void dataInit(int vestigeNumber, ChatFormatting color, int specialCharges, int specialCd, int ultimateCharges, int ultimateCd, int specialMaxTime, int ultimateMaxTime, boolean hasDamage, ItemStack stack) {
        super.dataInit(3, ChatFormatting.RED, 2, 10, 1, 220, 1, 4, true, stack);
    }

    @Override
    public void doSpecial(long seconds, Player player, Level level, ItemStack stack) {
        VPUtil.play(player, SoundRegistry.GRAVITY.get());
        for(LivingEntity entity: VPUtil.abilityRay(player,6,128,false,2,stack)){
            if(!VPUtil.isProtectedFromHit(player,entity)) {
                VPUtil.fall(entity, -10);
                if (entity instanceof ServerPlayer serverPlayer) {
                    PacketHandler.sendToClient(new PlayerFlyPacket(2), serverPlayer);
                }
                VPUtil.dealDamage(entity, player, player.damageSources().fall(), VPUtil.scalePower(50,3,player), 2);
                player.getPersistentData().putInt("VPGravity", Math.min(30, player.getPersistentData().getIntOr("VPGravity", 0) + SPECIAL_GRAVITY));
                VPUtil.addRadiance(Atlas.class,VPUtil.getRadianceSpecial(),player);
            }
        }
        VPUtil.rayParticles(player, ParticleTypes.GLOW_SQUID_INK,distance,8,30,0,-1,0,5,false);
        super.doSpecial(seconds, player, level, stack);
    }
    int distance = 30;

    /** Gravity for every creature hit by the special. */
    public static final int SPECIAL_GRAVITY = 3;

    @Override
    public int setUltimateActive(long seconds, Player player, ItemStack stack) {
        long gravity = Math.min(30,player.getPersistentData().getIntOr("VPGravity", 0));
        if(gravity <= 0){
            // Without Gravity there is nothing to make a black hole of, so the charge is kept.
            if(player instanceof ServerPlayer serverPlayer && currentChargeUltimate(stack) > 0)
                serverPlayer.sendOverlayMessage(net.minecraft.network.chat.Component.translatable("vp.atlas.empty"));
            return 0;
        }
        long stellarBonus = 0;
        if(isStellar(stack)){
            double area = VPUtil.abilityAreaMultiplier(player, 0, null) + upcomingUltimateArea(player, stack);
            for (LivingEntity entity : VPUtil.scaledRay(player, (float)((8 + gravity) * area), Math.max(1, (int)(distance * area)), true)) {
                stellarBonus++;
            }
        }
        player.getPersistentData().putInt("VPGravityBonus", (int) stellarBonus);
        return super.setUltimateActive((long) ((seconds+gravity*1000)*(1+stellarBonus/10f)), player, stack);
    }

    @Override
    public void doUltimate(long seconds, Player player, Level level, ItemStack stack) {
        long gravity = Math.min(30,player.getPersistentData().getIntOr("VPGravity", 0));
        if(player.level() instanceof ServerLevel serverLevel) {
            BlockPos pos = VPUtil.rayCords(player,serverLevel,10);
            int time = (int) (seconds/50);
            BlackHole blackHole = new BlackHole(serverLevel,player,gravity+1,pos,time);
            blackHole.setPos(pos.getX(),pos.getY(),pos.getZ());
            blackHole.getPersistentData().putDouble("VPAbilityArea", VPUtil.abilityAreaMultiplier(player, 3, stack));
            if(isStellar(stack))
                blackHole.getPersistentData().putFloat("VPLife", 1 + player.getPersistentData().getIntOr("VPGravityBonus", 0) / 10F);
            serverLevel.addFreshEntity(blackHole);
        }
        player.getPersistentData().putInt("VPGravity", 0);
        if(isStellar(stack))
            player.getPersistentData().putInt("VPGravity", Math.min(30, player.getPersistentData().getIntOr("VPGravityBonus", 0)));
        super.doUltimate(seconds, player, level, stack);
    }

}
