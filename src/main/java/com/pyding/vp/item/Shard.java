package com.pyding.vp.item;

import net.minecraft.core.Holder;

import com.pyding.vp.fabric.EntityData;

import com.pyding.vp.util.ConfigHandler;
import com.pyding.vp.util.ServerConfig;
import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.TropicalFish;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.EntityHitResult;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import java.util.List;
import java.util.Random;
import java.util.UUID;

public class Shard extends Item {
    public Shard(Properties p_41383_) {
        super(p_41383_);
    }

    public Shard() {
        super(new Properties().stacksTo(64));
    }

    private static boolean changeNightmareType(Player player, LivingEntity entity) {
        if (!player.isCreative() || !VPUtil.isNightmareBoss(entity) || (!player.level().isClientSide && !ServerConfig.cruelMode.get())) return false;
        if (!player.level().isClientSide) {
            int previous = EntityData.of(entity).getInt("VPBossType");
            EntityData.of(entity).putInt("VPBossType", previous >= 1 && previous < 7 ? previous + 1 : 1);
            VPUtil.syncEntity(entity);
        }
        return true;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (changeNightmareType(player, target)) return InteractionResult.sidedSuccess(player.level().isClientSide);
        return super.interactLivingEntity(stack, player, target, hand);
    }

    private static LivingEntity lookedAtNightmare(Player player) {
        Vec3 start = player.getEyePosition();
        Vec3 end = start.add(player.getLookAngle().scale((player.isCreative() ? 6.0 : 3.0)));
        end = player.level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, start, end,
                player.getBoundingBox().expandTowards(end.subtract(start)).inflate(1.0),
                e -> e.isPickable() && !e.isSpectator(), start.distanceToSqr(end));
        if (hit == null) return null;
        Entity target = hit.getEntity();
        if (target instanceof net.minecraft.world.entity.boss.EnderDragonPart part) target = part.parentMob;
        return target instanceof LivingEntity living && VPUtil.isNightmareBoss(living) ? living : null;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level p_41432_, Player player, InteractionHand p_41434_) {
        ItemStack stack = player.getItemInHand(p_41434_);
        LivingEntity entity = player.isCreative() ? lookedAtNightmare(player) : null;
        if (entity != null && changeNightmareType(player, entity)) return InteractionResultHolder.sidedSuccess(stack, p_41432_.isClientSide);
        for(LivingEntity livingEntity: VPUtil.ray(player,2,2,true)){
            entity = livingEntity;
            break;
        }
        if(p_41432_.isClientSide)
            return super.use(p_41432_, player, p_41434_);
        if(!ServerConfig.cruelMode.get()){
            player.sendSystemMessage(Component.literal("Cruel mode is disabled!"));
            return super.use(p_41432_, player, p_41434_);
        }
        if (entity != null && changeNightmareType(player, entity)) return InteractionResultHolder.sidedSuccess(stack, false);
        if(entity== null || VPUtil.isEmpoweredMob(entity) || VPUtil.isNightmareBoss(entity)) {
            return super.use(p_41432_, player, p_41434_);
        }
        if(VPUtil.isBoss(entity)) {
            stack.shrink(1);
            Random random = new Random();
            if(random.nextDouble() < VPUtil.getChance(ServerConfig.nightmareTransformChance(),player) || player.isCreative()){
                if(EntityData.of(entity).hasUUID("VPPlayer"))
                    EntityData.of(entity).remove("VPPlayer");
                EntityData.of(entity).putBoolean("VPNightmareBoss",true);
                entity.getAttributes().addTransientAttributeModifiers(VPUtil.createAttributeMap(Attributes.MAX_HEALTH,10, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, "nightmare_hp"));
                entity.getAttributes().addTransientAttributeModifiers(VPUtil.createAttributeMap(Attributes.ATTACK_DAMAGE,10, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, "nightmare_attack"));
                VPUtil.addShield(entity, (float) (entity.getMaxHealth()*ServerConfig.shieldCruel.get()),false);
                EntityData.of(entity).putFloat("VPOverShield", (float) (entity.getMaxHealth()*ServerConfig.overShieldCruel.get()));
                entity.setGlowingTag(false);
                EntityData.of(entity).putInt("VPBossType",random.nextInt(7)+1);
                VPUtil.ensureNightmareSize(entity);
                VPUtil.syncEntity(entity);
                VPUtil.setHealth(entity,entity.getMaxHealth());
                if(player.getName().getString().equals("Pyding"))
                    player.sendSystemMessage(Component.literal(entity.getMaxHealth() + " curent" + entity.getHealth()));
                VPUtil.modifySoulIntegrity(entity, 99999);
                VPUtil.setHealDebt(entity,0);
            }
        }
        else if(entity instanceof TropicalFish){
            stack.shrink(1);
            EntityData.of(entity).putLong("VPEating",System.currentTimeMillis());
        }
        else if(entity instanceof Monster){
            stack.shrink(1);
            Random random = new Random();
            VPUtil.boostEntity(entity,5,entity.getHealth()*3*(float)(0.5+4*random.nextDouble()),entity.getHealth()*(float)(0.5+4*random.nextDouble()));
        }
        return super.use(p_41432_, player, p_41434_);
    }

    @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> components, TooltipFlag flag) {
        components.add(Component.translatable("vp.shard.get").withStyle(ChatFormatting.GRAY));
        components.add(Component.translatable("vp.shard").withStyle(ChatFormatting.GRAY));
        components.add(Component.translatable("vp.shard.1").withStyle(ChatFormatting.GRAY));
    }

}
