package com.pyding.vp.item;

import net.minecraft.core.Holder;

import com.pyding.vp.network.PacketHandler;
import com.pyding.vp.network.packets.PlayerFlyPacket;
import com.pyding.vp.util.WelcomeBookData;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class WelcomeBook extends Item {
    public WelcomeBook(Properties p_41383_) {
        super(p_41383_);
    }

    public WelcomeBook() {
        super(new Properties().stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        // Only the server knows whether the book was used in this world.
        if (player instanceof ServerPlayer serverPlayer && WelcomeBookData.canUse(serverPlayer))
            PacketHandler.sendToClient(new PlayerFlyPacket(16), serverPlayer);
        return super.use(level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> list, TooltipFlag tooltipFlag) {
        list.add(Component.translatable("vp.welcome_book.desc"));
        list.add(Component.translatable("vp.welcome_book.desc2"));
        super.appendHoverText(stack, context, list, tooltipFlag);
    }
}
