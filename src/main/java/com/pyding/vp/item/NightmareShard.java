package com.pyding.vp.item;

import net.minecraft.core.Holder;

import com.pyding.vp.fabric.EntityData;

import com.pyding.vp.entity.HungryOyster;
import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class NightmareShard extends Item {
    public NightmareShard(Properties p_41383_) {
        super(p_41383_);
    }

    public NightmareShard() {
        super(new Properties().stacksTo(64));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level p_41432_, Player player, InteractionHand p_41434_) {
        ItemStack stack = player.getItemInHand(p_41434_);
        if(p_41432_.isClientSide)
            return super.use(p_41432_, player, p_41434_);
        LivingEntity entity = null;
        for(LivingEntity livingEntity: VPUtil.ray(player,2,2,true)){
            entity = livingEntity;
            break;
        }
        if(entity instanceof HungryOyster){
            if(!EntityData.of(entity).getBoolean("VPCool"))
                stack.shrink(1);
            EntityData.of(entity).putBoolean("VPCool",true);
        } else if(VPUtil.getShield(player) == 0 && VPUtil.getOverShield(player) == 0) {
            stack.shrink(1);
            VPUtil.addOverShield(player,player.getMaxHealth()*1.5f,true);
            VPUtil.addShield(player,player.getMaxHealth()*3f,false);
        }
        return super.use(p_41432_, player, p_41434_);
    }

    @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> components, TooltipFlag flag) {
        components.add(Component.translatable("vp.nightmareshard.get").withStyle(ChatFormatting.GRAY));
        components.add(Component.translatable("vp.nightmareshard.1").withStyle(ChatFormatting.GRAY));
        components.add(Component.translatable("vp.nightmareshard.2").withStyle(ChatFormatting.GRAY));
    }
}
