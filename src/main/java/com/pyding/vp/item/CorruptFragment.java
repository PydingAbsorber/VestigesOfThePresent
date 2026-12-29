package com.pyding.vp.item;

import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class CorruptFragment extends Item{
    public CorruptFragment() {
        super(com.pyding.vp.item.ModItems.properties("corrupted_fragment").stacksTo(64));
    }

    @Override
    public void inventoryTick(ItemStack stack, net.minecraft.server.level.ServerLevel p_41405_, Entity entity, net.minecraft.world.entity.EquipmentSlot p_41407_) {
        super.inventoryTick(stack, p_41405_, entity, p_41407_);
        if (stack.getCount() >= 64 && !entity.level().isClientSide() && entity instanceof Player player) {
            List<ItemStack> inventoryItems = player.getInventory().getNonEquipmentItems();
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
    public net.minecraft.world.InteractionResult use(Level level, Player player, InteractionHand hand) {
        if(VPUtil.getCurseAmount(player.getOffhandItem()) > 0 || player.level().isClientSide() || hand == InteractionHand.OFF_HAND){
            return super.use(level, player, hand);
        }
        VPUtil.useOrb(player.getOffhandItem(),player.getMainHandItem(),player);
        return super.use(level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, net.minecraft.world.item.component.TooltipDisplay vpTooltipDisplay, java.util.function.Consumer<net.minecraft.network.chat.Component> components, TooltipFlag flag) {
        if(flag.hasShiftDown()) {
            components.accept(Component.translatable("vp.corrupt_frag.desc").withStyle(ChatFormatting.GRAY));
            components.accept(Component.translatable("vp.corrupt_frag.use").withStyle(ChatFormatting.GRAY));
        }
        else if(flag.hasControlDown()){
            components.accept(Component.translatable("vp.corrupt_frag.obtain").withStyle(ChatFormatting.GRAY));
        }
        else {
            components.accept(Component.translatable("vp.press").append(Component.literal("SHIFT").withStyle(ChatFormatting.DARK_RED).append(Component.translatable("vp.shift"))));
            components.accept(Component.translatable("vp.press").append(Component.literal("CTRL").withStyle(ChatFormatting.DARK_RED).append(Component.translatable("vp.ctrl"))));
        }
        super.appendHoverText(stack, context, vpTooltipDisplay, components, flag);
    }
}
