package com.pyding.vp.item;

import net.minecraft.core.Holder;

import com.pyding.vp.client.sounds.SoundRegistry;
import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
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

public class Box extends Item {
    public Box(Properties p_41383_) {
        super(p_41383_);
    }

    public Box() {
        super(new Properties().stacksTo(64));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack box = player.getItemInHand(hand);
        if (!level.isClientSide) {
            RandomSource random = level.getRandom();
            ItemStack accessory;
            if (random.nextBoolean()) {
                accessory = new ItemStack(random.nextBoolean()
                        ? ModItems.RING_OF_FALLEN_STAR.get() : ModItems.BELT_OF_BROKEN_MEMORIES.get());
            } else {
                accessory = new ItemStack(random.nextBoolean()
                        ? ModItems.EARRING_OF_DEAD_HOPES.get() : ModItems.NECKLACE_OF_TORTURED_DREAMS.get());
            }
            if (accessory.getItem() instanceof com.pyding.vp.item.accessories.Accessory item) {
                item.init(accessory, player);
            }
            box.shrink(1);
            VPUtil.giveStack(accessory, player);
            VPUtil.play(player, SoundRegistry.OPEN.get(), player.getX(), player.getY(), player.getZ(), 2F);
        }
        return InteractionResultHolder.sidedSuccess(box, level.isClientSide);
    }

    @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> components, TooltipFlag flag) {
        Player player = Minecraft.getInstance().player;
        components.add(Component.translatable("box.info.1").withStyle(ChatFormatting.LIGHT_PURPLE));
    }

}
