package com.pyding.vp.mixin;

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
public abstract class SmithingQuickMoveMixin {
    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void vp$takeFusionResult(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
        if (!((Object)this instanceof SmithingMenu menu) || index != menu.getResultSlot()) return;
        Slot result = menu.getSlot(index);
        if (VPUtil.getNbtI(result.getItem(), "VPFusionPreview") != 1) return;
        if (player.level().isClientSide()) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        int freeSlot = player.getInventory().getFreeSlot();
        if (freeSlot < 0 || !result.mayPickup(player)) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        ItemStack crafted = result.safeTake(1, 1, player);
        if (!crafted.isEmpty()) {
            player.getInventory().setItem(freeSlot, crafted);
            player.getInventory().setChanged();
        }
        cir.setReturnValue(crafted);
    }
}
