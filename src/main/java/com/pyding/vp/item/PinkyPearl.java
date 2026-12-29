package com.pyding.vp.item;

import net.minecraft.core.Holder;

import com.pyding.vp.capability.VestigeCapProvider;


import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class PinkyPearl extends Item {
    public PinkyPearl(Properties p_41383_) {
        super(p_41383_);
    }

    public PinkyPearl() {
        super(new Properties().stacksTo(64));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level p_41432_, Player player, InteractionHand p_41434_) {
        ItemStack stack = player.getItemInHand(p_41434_);
        var cap = VestigeCapProvider.get(player).orElse(null);
        if (cap == null) return InteractionResultHolder.fail(stack);
        stack.shrink(1);
        cap.addPearl(player);
        return super.use(p_41432_, player, p_41434_);
    }

    @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> components, TooltipFlag flag) {
        components.add(Component.translatable("vp.pinky_pearl").withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
