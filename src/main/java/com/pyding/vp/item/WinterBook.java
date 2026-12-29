package com.pyding.vp.item;

import net.minecraft.core.Holder;

import com.pyding.vp.client.WinterScreen;
import com.pyding.vp.util.GradientUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

public class WinterBook extends Item {
    public WinterBook() { super(new Properties().stacksTo(1)); }

    @Override public Component getName(ItemStack stack) {
        return GradientUtil.customGradient(super.getName(stack).getString(), GradientUtil.BLUE_LIGHT_BLUE);
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) open();
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
    private static void open() {
        com.pyding.vp.client.ItemScreens.winter();
    }
}
