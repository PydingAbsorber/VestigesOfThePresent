package com.pyding.vp.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.emi.trinkets.SurvivalTrinketSlot;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeInventoryListener;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CreativeModeInventoryScreen.class)
abstract class CreativeTrinketSyncMixin {
    @Shadow private static CreativeModeTab selectedTab;

    @WrapMethod(method = "slotClicked")
    private void vp$syncTrinketChanges(Slot slot, int index, int button, ClickType type, Operation<Void> original) {
        var client = Minecraft.getInstance();
        if (selectedTab.getType() != CreativeModeTab.Type.INVENTORY || client.player == null || client.gameMode == null) {
            original.call(slot, index, button, type);
            return;
        }

        var inventory = client.player.inventoryMenu;
        Map<Integer, ItemStack> before = new LinkedHashMap<>();
        for (Slot candidate : inventory.slots) {
            if (candidate instanceof SurvivalTrinketSlot trinket && trinket.getType().getGroup().equals("vp")) {
                before.put(candidate.index, candidate.getItem().copy());
            }
        }
        original.call(slot, index, button, type);
        before.forEach((slotIndex, oldStack) -> {
            ItemStack stack = inventory.getSlot(slotIndex).getItem();
            if (!ItemStack.matches(oldStack, stack)) client.gameMode.handleCreativeModeItemAdd(stack, slotIndex);
        });
    }
}

@Mixin(CreativeInventoryListener.class)
abstract class CreativeTrinketListenerMixin {
    @Inject(method = "slotChanged", at = @At("HEAD"), cancellable = true)
    private void vp$skipTrinketEcho(AbstractContainerMenu inventory, int index, ItemStack stack, CallbackInfo ci) {
        // CreativeTrinketSyncMixin sends the trinket changes made by the click.
        if (inventory.getSlot(index) instanceof SurvivalTrinketSlot trinket && trinket.getType().getGroup().equals("vp")) {
            ci.cancel();
        }
    }
}
