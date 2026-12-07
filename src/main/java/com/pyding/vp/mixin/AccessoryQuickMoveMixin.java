package com.pyding.vp.mixin;

import com.pyding.vp.item.accessories.Accessory;
import com.pyding.vp.util.VPUtil;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemCombinerMenu.class)
public abstract class AccessoryQuickMoveMixin {
    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void vp$quickMoveFusion(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
        ItemCombinerMenu menu = (ItemCombinerMenu)(Object)this;
        if (!(menu instanceof SmithingMenu) || index != menu.getResultSlot()) return;
        Slot slot = menu.getSlot(index);
        ItemStack preview = slot.getItem();
        if (!(preview.getItem() instanceof Accessory) || VPUtil.getNbtI(preview, "VPFusionPreview") != 1) return;
        int free = player.getInventory().getFreeSlot();
        if (free < 0 || !slot.mayPickup(player)) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        ItemStack result = slot.remove(1);
        if (result.isEmpty()) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        slot.onTake(player, result);
        player.getInventory().setItem(free, result);
        cir.setReturnValue(result.copy());
    }
}
