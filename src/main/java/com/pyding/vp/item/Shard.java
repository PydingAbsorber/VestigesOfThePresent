package com.pyding.vp.item;

import com.pyding.vp.util.ConfigHandler;
import com.pyding.vp.util.ServerConfig;
import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.fish.TropicalFish;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.EntityHitResult;

import java.util.List;
import java.util.Random;
import java.util.UUID;

public class Shard extends Item {
    public Shard(Properties p_41383_) {
        super(p_41383_);
    }

    public Shard() {
        super(com.pyding.vp.item.ModItems.properties("shard").stacksTo(64));
    }

    private static boolean changeNightmareType(Player player, LivingEntity entity) {
        if (!player.isCreative() || !VPUtil.isNightmareBoss(entity) || (!player.level().isClientSide() && !ServerConfig.cruelMode.get())) return false;
        if (!player.level().isClientSide()) {
            int previous = entity.getPersistentData().getIntOr("VPBossType", 0);
            entity.getPersistentData().putInt("VPBossType", previous >= 1 && previous < 7 ? previous + 1 : 1);
            VPUtil.syncEntity(entity);
        }
        return true;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (changeNightmareType(player, target)) return InteractionResult.SUCCESS;
        return super.interactLivingEntity(stack, player, target, hand);
    }

    private static LivingEntity lookedAtNightmare(Player player) {
        Vec3 start = player.getEyePosition();
        Vec3 end = start.add(player.getLookAngle().scale(player.entityInteractionRange()));
        end = player.level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, start, end,
                player.getBoundingBox().expandTowards(end.subtract(start)).inflate(1.0),
                e -> e.isPickable() && !e.isSpectator(), start.distanceToSqr(end));
        if (hit == null) return null;
        Entity target = hit.getEntity();
        if (target instanceof net.neoforged.neoforge.entity.PartEntity<?> part) target = part.getParent();
        return target instanceof LivingEntity living && VPUtil.isNightmareBoss(living) ? living : null;
    }

    @Override
    public net.minecraft.world.InteractionResult use(Level p_41432_, Player player, InteractionHand p_41434_) {
        ItemStack stack = player.getItemInHand(p_41434_);
        LivingEntity entity = player.isCreative() ? lookedAtNightmare(player) : null;
        if (entity != null && changeNightmareType(player, entity)) return (p_41432_.isClientSide() ? net.minecraft.world.InteractionResult.SUCCESS : net.minecraft.world.InteractionResult.CONSUME).heldItemTransformedTo(stack);
        for(LivingEntity livingEntity: VPUtil.ray(player,2,2,true)){
            entity = livingEntity;
            break;
        }
        if(p_41432_.isClientSide())
            return super.use(p_41432_, player, p_41434_);
        if(!ServerConfig.cruelMode.get()){
            player.sendSystemMessage(Component.literal("Cruel mode is disabled!"));
            return super.use(p_41432_, player, p_41434_);
        }
        if (entity != null && changeNightmareType(player, entity)) return (false ? net.minecraft.world.InteractionResult.SUCCESS : net.minecraft.world.InteractionResult.CONSUME).heldItemTransformedTo(stack);
        if(entity== null || VPUtil.isEmpoweredMob(entity) || VPUtil.isNightmareBoss(entity)) {
            return super.use(p_41432_, player, p_41434_);
        }
        if(VPUtil.isBoss(entity)) {
            stack.shrink(1);
            Random random = new Random();
            if(random.nextDouble() < VPUtil.getChance(ServerConfig.nightmareTransformChance(),player) || player.isCreative()){
                if(entity.getPersistentData().read("VPPlayer", net.minecraft.core.UUIDUtil.CODEC).isPresent())
                    entity.getPersistentData().remove("VPPlayer");
                entity.getPersistentData().putBoolean("VPNightmareBoss",true);
                entity.getAttributes().addTransientAttributeModifiers(VPUtil.createAttributeMap(Attributes.MAX_HEALTH,10, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, "nightmare_hp"));
                entity.getAttributes().addTransientAttributeModifiers(VPUtil.createAttributeMap(Attributes.ATTACK_DAMAGE,10, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, "nightmare_attack"));
                VPUtil.addShield(entity, (float) (entity.getMaxHealth()*ServerConfig.shieldCruel.get()),false);
                entity.getPersistentData().putFloat("VPOverShield", (float) (entity.getMaxHealth()*ServerConfig.overShieldCruel.get()));
                entity.setGlowingTag(false);
                entity.getPersistentData().putInt("VPBossType",random.nextInt(7)+1);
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
            entity.getPersistentData().putLong("VPEating",System.currentTimeMillis());
        }
        else if(entity instanceof Monster){
            stack.shrink(1);
            Random random = new Random();
            VPUtil.boostEntity(entity,5,entity.getHealth()*3*(float)(0.5+4*random.nextDouble()),entity.getHealth()*(float)(0.5+4*random.nextDouble()));
        }
        return super.use(p_41432_, player, p_41434_);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay vpTooltipDisplay, java.util.function.Consumer<net.minecraft.network.chat.Component> components, TooltipFlag flag) {
        components.accept(Component.translatable("vp.shard.get").withStyle(ChatFormatting.GRAY));
        components.accept(Component.translatable("vp.shard").withStyle(ChatFormatting.GRAY));
        components.accept(Component.translatable("vp.shard.1").withStyle(ChatFormatting.GRAY));
    }

}
