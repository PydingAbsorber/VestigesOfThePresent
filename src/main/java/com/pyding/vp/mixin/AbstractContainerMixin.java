package com.pyding.vp.mixin;

import com.pyding.vp.item.ChaosOrb;
import com.pyding.vp.item.CorruptFragment;
import com.pyding.vp.item.CorruptItem;
import com.pyding.vp.item.vestiges.Catalyst;
import com.pyding.vp.util.VPUtil;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.SmithingMenu;
import com.pyding.vp.item.accessories.Accessory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMixin {

    @Inject(method = "moveItemStackTo", at = @At("HEAD"), cancellable = true)
    private void vp$blockFrozenTransfer(ItemStack stack, int start, int end, boolean reverse, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        if (com.pyding.vp.item.FrozenItem.isFrozen(stack)) cir.setReturnValue(false);
    }

    @Inject(at = @At(value = "HEAD"), method = "doClick", cancellable = true)
    protected void onClick(int index, int action, ClickType clickType, Player player, CallbackInfo ci) {
        AbstractContainerMenu menu = (AbstractContainerMenu) (Object) this;
        if (com.pyding.vp.item.FrozenItem.isFrozen(menu.getCarried())
                || index >= 0 && index < menu.slots.size() && com.pyding.vp.item.FrozenItem.isFrozen(menu.slots.get(index).getItem())
                || clickType == ClickType.SWAP && action >= 0 && (action < 9 || action == 40)
                && com.pyding.vp.item.FrozenItem.isFrozen(player.getInventory().getItem(action))) {
            ci.cancel();
            return;
        }
        if (menu instanceof SmithingMenu && index == 3 && menu.getSlot(index).getItem().getItem() instanceof Accessory
                && VPUtil.getNbtI(menu.getSlot(index).getItem(), "VPFusionPreview") == 1) {
            if (clickType == ClickType.CLONE) {
                ci.cancel();
                return;
            }
            return;
        }
        if (clickType == ClickType.PICKUP && index >= 0 && index < menu.slots.size()
                && menu.slots.get(index).mayPickup(player)) {
            ItemStack carried = menu.getCarried();
            if (!carried.isEmpty() && (carried.getItem() instanceof CorruptFragment || carried.getItem() instanceof CorruptItem || carried.getItem() instanceof ChaosOrb)) {
                Slot targetSlot = menu.slots.get(index);
                ItemStack targetStack = targetSlot.getItem();
                if (!targetStack.isEmpty() && !(targetStack.getItem() instanceof CorruptFragment || targetStack.getItem() instanceof CorruptItem || targetStack.getItem() instanceof ChaosOrb)) {
                    VPUtil.useOrb(targetStack,carried,player);
                    ci.cancel();
                }
            } else if(!carried.isEmpty()){
                Potion potion = PotionUtils.getPotion(carried);
                Slot targetSlot = menu.slots.get(index);
                ItemStack stack = targetSlot.getItem();
                if (potion != Potions.EMPTY && stack.getItem() instanceof Catalyst) {
                    PotionUtils.setPotion(stack, potion);
                    carried.shrink(1);
                    ci.cancel();
                }
            }
        }
    }
}
