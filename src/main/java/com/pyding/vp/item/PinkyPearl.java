package com.pyding.vp.item;


import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class PinkyPearl extends Item {
    public PinkyPearl(Properties p_41383_) {
        super(p_41383_);
    }

    public PinkyPearl() {
        super(com.pyding.vp.item.ModItems.properties("pinky_pearl").stacksTo(64));
    }

    @Override
    public net.minecraft.world.InteractionResult use(Level p_41432_, Player player, InteractionHand p_41434_) {
        ItemStack stack = player.getItemInHand(p_41434_);
        stack.shrink(1);
        VPUtil.getCap(player).addPearl(player);
        return super.use(p_41432_, player, p_41434_);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay vpTooltipDisplay, java.util.function.Consumer<net.minecraft.network.chat.Component> components, TooltipFlag flag) {
        components.accept(Component.translatable("vp.pinky_pearl").withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
