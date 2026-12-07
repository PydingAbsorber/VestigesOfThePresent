package com.pyding.vp.item;

import com.pyding.vp.client.GuideScreen;
import com.pyding.vp.client.WelcomeScreen;
import com.pyding.vp.client.sounds.SoundRegistry;
import com.pyding.vp.util.ServerConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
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
        super(com.pyding.vp.item.ModItems.properties("welcome_book").stacksTo(1));
    }

    @Override
    public net.minecraft.world.InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide()) return super.use(level, player, hand);
        if ((!ServerConfig.usedBook.get() || player.isCreative())) {
            Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreen(new WelcomeScreen()));
            player.level().playLocalSound(player.getX(), player.getY(), player.getZ(), SoundRegistry.BOOK_OPEN.get(), SoundSource.MASTER, 1, 1, false);
        }
        return super.use(level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay vpTooltipDisplay, java.util.function.Consumer<net.minecraft.network.chat.Component> list, TooltipFlag tooltipFlag) {
        list.accept(Component.translatable("vp.welcome_book.desc"));
        list.accept(Component.translatable("vp.welcome_book.desc2"));
        super.appendHoverText(stack, context, vpTooltipDisplay, list, tooltipFlag);
    }
}
