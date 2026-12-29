package com.pyding.vp.item;

import net.minecraft.core.Holder;

import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class CorruptFragment extends Item{
    public CorruptFragment() {
        super(new Properties().stacksTo(64));
    }

    @Override
    public void inventoryTick(ItemStack stack, Level p_41405_, Entity entity, int p_41407_, boolean p_41408_) {
        super.inventoryTick(stack, p_41405_, entity, p_41407_, p_41408_);
        if (stack.getCount() >= 64 && !entity.level().isClientSide && entity instanceof Player player) {
            List<ItemStack> inventoryItems = player.getInventory().items;
            for (ItemStack inventoryStack : inventoryItems) {
                if (inventoryStack.getItem() instanceof StellarFragment) {
                    inventoryStack.split(1);
                    stack.setCount(0);
                    player.addItem(new ItemStack(ModItems.CORRUPT_ITEM.get()));
                    break;
                }
            }
        }

    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if(VPUtil.getCurseAmount(player.getOffhandItem()) > 0 || player.getCommandSenderWorld().isClientSide() || hand == InteractionHand.OFF_HAND){
            return super.use(level, player, hand);
        }
        VPUtil.useOrb(player.getOffhandItem(),player.getMainHandItem(),player);
        return super.use(level, player, hand);
    }

    @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> components, TooltipFlag flag) {
        if(Screen.hasShiftDown()) {
            components.add(Component.translatable("vp.corrupt_frag.desc").withStyle(ChatFormatting.GRAY));
            components.add(Component.translatable("vp.corrupt_frag.use").withStyle(ChatFormatting.GRAY));
        }
        else if(Screen.hasControlDown()){
            components.add(Component.translatable("vp.corrupt_frag.obtain").withStyle(ChatFormatting.GRAY));
        }
        else {
            components.add(Component.translatable("vp.press").append(Component.literal("SHIFT").withStyle(ChatFormatting.DARK_RED).append(Component.translatable("vp.shift"))));
            components.add(Component.translatable("vp.press").append(Component.literal("CTRL").withStyle(ChatFormatting.DARK_RED).append(Component.translatable("vp.ctrl"))));
        }
        super.appendHoverText(stack, context, components, flag);
    }
}
