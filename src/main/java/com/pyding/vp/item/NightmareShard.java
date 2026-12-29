package com.pyding.vp.item;

import com.pyding.vp.entity.HungryOyster;
import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class NightmareShard extends Item {
    public NightmareShard(Properties p_41383_) {
        super(p_41383_);
    }

    public NightmareShard() {
        super(com.pyding.vp.item.ModItems.properties("nightmareshard").stacksTo(64));
    }

    @Override
    public net.minecraft.world.InteractionResult use(Level p_41432_, Player player, InteractionHand p_41434_) {
        ItemStack stack = player.getItemInHand(p_41434_);
        if(p_41432_.isClientSide())
            return super.use(p_41432_, player, p_41434_);
        LivingEntity entity = null;
        for(LivingEntity livingEntity: VPUtil.ray(player,2,2,true)){
            entity = livingEntity;
            break;
        }
        if(entity instanceof HungryOyster){
            if(!entity.getPersistentData().getBooleanOr("VPCool", false))
                stack.shrink(1);
            entity.getPersistentData().putBoolean("VPCool",true);
        } else if(VPUtil.getShield(player) == 0 && VPUtil.getOverShield(player) == 0) {
            stack.shrink(1);
            VPUtil.addOverShield(player,player.getMaxHealth()*1.5f,true);
            VPUtil.addShield(player,player.getMaxHealth()*3f,false);
        }
        return super.use(p_41432_, player, p_41434_);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay vpTooltipDisplay, java.util.function.Consumer<net.minecraft.network.chat.Component> components, TooltipFlag flag) {
        components.accept(Component.translatable("vp.nightmareshard.get").withStyle(ChatFormatting.GRAY));
        components.accept(Component.translatable("vp.nightmareshard.1").withStyle(ChatFormatting.GRAY));
        components.accept(Component.translatable("vp.nightmareshard.2").withStyle(ChatFormatting.GRAY));
    }
}
