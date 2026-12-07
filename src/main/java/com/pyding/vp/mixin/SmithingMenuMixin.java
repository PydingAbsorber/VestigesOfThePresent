package com.pyding.vp.mixin;

import com.pyding.vp.capability.VestigeCapProvider;

import com.pyding.vp.item.StellarFragment;
import com.pyding.vp.item.accessories.Accessory;
import com.pyding.vp.util.VPUtil;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SmithingTemplateItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(SmithingMenu.class)
public abstract class SmithingMenuMixin {
    @Unique
    private int vp$materialSlot() {
        Container input = ((SmithingVzlomMixing)this).getInputSlots();
        if (!(input.getItem(0).getItem() instanceof Accessory)) return -1;
        if (input.getItem(1).getItem() instanceof StellarFragment && input.getItem(2).getItem() instanceof Accessory) return 2;
        if (input.getItem(1).getItem() instanceof Accessory && input.getItem(2).getItem() instanceof StellarFragment) return 1;
        return -1;
    }

    @Unique
    private boolean vp$isAccessoryUpgrade() {
        return vp$materialSlot() >= 0;
    }

    @Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
    private void vp$allowAccessoryCraft(Player player, boolean hasStack, CallbackInfoReturnable<Boolean> cir) {
        if (vp$isAccessoryUpgrade()) cir.setReturnValue(hasStack);
    }

    @Inject(method = "onTake", at = @At("HEAD"), cancellable = true)
    private void vp$takeAccessory(Player player, ItemStack stack, CallbackInfo ci) {
        Container inputs = ((SmithingVzlomMixing)this).getInputSlots();
        if (vp$isAccessoryUpgrade()) {
            if (stack.getItem() instanceof Accessory accessory) {
                com.pyding.vp.util.ForgeCompat.updateTag( stack, tag -> {
                    tag.remove("VPFusionPreview");
                    tag.remove("VPFusionMaterialLevel");
                    tag.remove("VPFusionMaterialStat");
                });
                if (!player.level().isClientSide) accessory.lvlUp(stack, inputs.getItem(vp$materialSlot()), player);
            }
            inputs.getItem(0).shrink(1);
            inputs.getItem(1).shrink(1);
            inputs.getItem(2).shrink(1);
            inputs.setChanged();
            ((SmithingMenu)(Object)this).slotsChanged(inputs);
            player.level().levelEvent(1044, player.blockPosition(), 0);
            ci.cancel();
            return;
        }
        if (inputs.getItem(0).getItem() instanceof SmithingTemplateItem smithingTemplateItem
                && ((SmitingMixing)smithingTemplateItem).upgradeDescription().getContents() instanceof TranslatableContents translation) {
            if (!player.level().isClientSide) player.getCapability(VestigeCapProvider.playerCap).ifPresent(vpCap -> vpCap.addTemplate(translation.getKey(), player));
        }
    }

    @Inject(method = "createInputSlotDefinitions", at = @At("RETURN"), cancellable = true)
    private void vp$createInputSlots(CallbackInfoReturnable<ItemCombinerMenuSlotDefinition> cir) {
        cir.setReturnValue(ItemCombinerMenuSlotDefinition.create()
                .withSlot(0, 8, 48, stack -> stack.getItem() instanceof Accessory
                        || ((SmitingMenuVzlom)this).getRecipes().stream().anyMatch(r -> r.isTemplateIngredient(stack)))
                .withSlot(1, 26, 48, stack -> stack.getItem() instanceof StellarFragment || stack.getItem() instanceof Accessory
                        || ((SmitingMenuVzlom)this).getRecipes().stream().anyMatch(r -> r.isBaseIngredient(stack)))
                .withSlot(2, 44, 48, stack -> stack.getItem() instanceof Accessory || stack.getItem() instanceof StellarFragment
                        || ((SmitingMenuVzlom)this).getRecipes().stream().anyMatch(r -> r.isAdditionIngredient(stack)))
                .withResultSlot(3, 98, 48).build());
    }

    @Inject(method = "createResult", at = @At("HEAD"), cancellable = true)
    private void vp$previewAccessoryFusion(CallbackInfo ci) {
        if (!vp$isAccessoryUpgrade()) return;
        Container inputs = ((SmithingVzlomMixing)this).getInputSlots();
        ItemStack result = inputs.getItem(0).copyWithCount(1);
        VPUtil.setNbt(result, "VPFusionPreview", 1);
        ItemStack ingredient = inputs.getItem(vp$materialSlot());
        if (ingredient.getItem() instanceof Accessory material) {
            VPUtil.setNbt(result, "VPFusionMaterialLevel", Accessory.getType(inputs.getItem(0)) == Accessory.getType(ingredient) ? material.getLvl(ingredient) : Math.max(1, material.getLvl(ingredient)));
            VPUtil.setNbt(result, "VPFusionMaterialStat", material.getStatAmount(ingredient));
        }
        ((SmithingVzlomMixing)this).getResultSlots().setRecipeUsed(null);
        ((SmithingVzlomMixing)this).getResultSlots().setItem(0, result);
        ci.cancel();
    }

    @Inject(method = "canMoveIntoInputSlots", at = @At("HEAD"), cancellable = true)
    private void vp$canMoveAccessory(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (stack.getItem() instanceof Accessory || stack.getItem() instanceof StellarFragment) cir.setReturnValue(true);
    }

    @Inject(method = "getSlotToQuickMoveTo", at = @At("HEAD"), cancellable = true)
    private void vp$quickMoveDestination(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (stack.getItem() instanceof Accessory) cir.setReturnValue(0);
        else if (stack.getItem() instanceof StellarFragment) cir.setReturnValue(1);
    }
}
