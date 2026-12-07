package com.pyding.vp.item;

import com.pyding.vp.client.NightmareScreen;
import com.pyding.vp.client.sounds.SoundRegistry;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class NightmareBook extends Item {
    public NightmareBook(Properties p_41383_) {
        super(p_41383_);
    }

    public NightmareBook() {
        super(com.pyding.vp.item.ModItems.properties("nightmare_book").stacksTo(1));
    }

    @Override
    public net.minecraft.world.InteractionResult use(Level level, Player player, InteractionHand p_41434_) {
        if (!level.isClientSide()) return super.use(level, player, p_41434_);
        Minecraft.getInstance().execute(() -> Minecraft.getInstance().setScreen(new NightmareScreen()));
        player.level().playLocalSound(player.getX(), player.getY(), player.getZ(), SoundRegistry.BOOK_OPEN.get(), SoundSource.MASTER, 1, 1, false);
        return super.use(level, player, p_41434_);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay vpTooltipDisplay, java.util.function.Consumer<net.minecraft.network.chat.Component> components, TooltipFlag flag) {
        components.accept(Component.translatable("vp.nightmare_book.desc").withStyle(ChatFormatting.GRAY));
    }
}
