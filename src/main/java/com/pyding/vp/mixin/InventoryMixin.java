package com.pyding.vp.mixin;

import com.pyding.vp.util.VPUtil;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Inventory.class,priority = 0)
public abstract class InventoryMixin {

    @Shadow @Final public Player player;

    @Inject(method = "removeFromSelected(Z)Lnet/minecraft/world/item/ItemStack;", at = @At("HEAD"), cancellable = true)
    private void vp$blockFrozenDrop(boolean entireStack, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<net.minecraft.world.item.ItemStack> cir) {
        if (com.pyding.vp.item.FrozenItem.isFrozen(player.getMainHandItem())) cir.setReturnValue(net.minecraft.world.item.ItemStack.EMPTY);
    }

    @Inject(method = "pickSlot", at = @At("HEAD"), cancellable = true)
    private void vp$blockFrozenPick(int slot, CallbackInfo ci) {
        Inventory inventory = (Inventory) (Object) this;
        if (slot >= 0 && slot < inventory.getContainerSize() && com.pyding.vp.item.FrozenItem.isFrozen(inventory.getItem(slot))) ci.cancel();
        else if (com.pyding.vp.item.FrozenItem.isFrozen(inventory.getItem(inventory.getSuitableHotbarSlot()))) ci.cancel();
    }

    @Inject(method = "addAndPickItem", at = @At("HEAD"), cancellable = true)
    private void vp$blockFrozenCreativePick(net.minecraft.world.item.ItemStack stack, CallbackInfo ci) {
        Inventory inventory = (Inventory) (Object) this;
        if (com.pyding.vp.item.FrozenItem.isFrozen(stack)) ci.cancel();
        else if (com.pyding.vp.item.FrozenItem.isFrozen(inventory.getItem(inventory.getSuitableHotbarSlot()))) ci.cancel();
    }

    @Inject(method = "tick",at = @At("HEAD"),cancellable = true, require = 1)
    private void tick(CallbackInfo ci){
        if(VPUtil.isRoflanEbalo(this.player)){
            ci.cancel();
        }
    }
}
