package com.pyding.vp.item;

import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class CorruptItem extends Item{
    public CorruptItem() {
        super(com.pyding.vp.item.ModItems.properties("corrupted_item").stacksTo(64));
    }

    @Override
    public net.minecraft.world.InteractionResult use(Level level, Player player, InteractionHand hand) {
        if(level.isClientSide() || hand == InteractionHand.OFF_HAND)
            return super.use(level, player, hand);
        VPUtil.useOrb(player.getOffhandItem(),player.getMainHandItem(),player);
        return super.use(level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay vpTooltipDisplay, java.util.function.Consumer<net.minecraft.network.chat.Component> components, TooltipFlag flag) {
        if(flag.hasShiftDown()) {
            components.accept(Component.translatable("vp.corrupt_item.desc1").withStyle(ChatFormatting.GRAY));
            components.accept(Component.translatable("vp.corrupt_item.desc2").withStyle(ChatFormatting.GRAY));
        }
        else {
            components.accept(Component.translatable("vp.press").append(Component.literal("SHIFT").withStyle(ChatFormatting.RED).append(Component.translatable("vp.shift"))));
        }
        super.appendHoverText(stack, context, vpTooltipDisplay, components, flag);
    }
}
