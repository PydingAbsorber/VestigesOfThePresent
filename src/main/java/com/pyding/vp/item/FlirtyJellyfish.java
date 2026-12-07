package com.pyding.vp.item;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class FlirtyJellyfish extends Item {
    public FlirtyJellyfish(Properties p_41383_) {
        super(p_41383_);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay vpTooltipDisplay, java.util.function.Consumer<net.minecraft.network.chat.Component> components, TooltipFlag flag) {
        if(flag.hasShiftDown()) {
            components.accept(Component.translatable("vp.flirty_jellyfish.1").withStyle(ChatFormatting.GRAY));
        } else {
            components.accept(Component.translatable("vp.press").append(Component.literal("SHIFT").withStyle(ChatFormatting.BLUE).append(Component.translatable("vp.ctrl"))));
        }
        super.appendHoverText(stack, context, vpTooltipDisplay, components, flag);
    }
}
