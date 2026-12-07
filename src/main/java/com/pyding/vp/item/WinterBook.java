package com.pyding.vp.item;

import com.pyding.vp.client.WinterScreen;
import com.pyding.vp.util.GradientUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class WinterBook extends Item {
    public WinterBook() { super(com.pyding.vp.item.ModItems.properties("winter_book").stacksTo(1)); }

    @Override public Component getName(ItemStack stack) {
        return GradientUtil.customGradient(super.getName(stack).getString(), GradientUtil.BLUE_LIGHT_BLUE);
    }

    @Override public net.minecraft.world.InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) open();
        return (level.isClientSide() ? net.minecraft.world.InteractionResult.SUCCESS : net.minecraft.world.InteractionResult.CONSUME).heldItemTransformedTo(player.getItemInHand(hand));
    }

    private static void open() {
        Minecraft.getInstance().setScreen(new WinterScreen());
    }
}
