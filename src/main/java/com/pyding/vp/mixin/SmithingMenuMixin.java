package com.pyding.vp.mixin;

import com.pyding.vp.item.StellarFragment;
import com.pyding.vp.item.accessories.Accessory;
import com.pyding.vp.util.VPUtil;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SmithingTemplateItem;
import net.minecraft.world.item.crafting.RecipeAccess;
import net.minecraft.world.item.crafting.RecipePropertySet;
import net.minecraft.world.inventory.ResultContainer;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;


@Mixin(SmithingMenu.class)
public abstract class SmithingMenuMixin {
    @Unique
    private boolean vp$isAccessoryUpgrade() {
        Container input = ((SmithingVzlomMixing)this).getInputSlots();
        return input.getItem(0).getItem() instanceof Accessory
                && input.getItem(1).getItem() instanceof StellarFragment
                && input.getItem(2).getItem() instanceof Accessory;
    }

    @Inject(method = "onTake", at = @At("HEAD"), cancellable = true)
    private void vp$takeAccessory(Player player, ItemStack stack, CallbackInfo ci) {
        Container inputs = ((SmithingVzlomMixing)this).getInputSlots();
        if (vp$isAccessoryUpgrade()) {
            if (!player.level().isClientSide()) {
                VPUtil.setNbt(stack, "VPFusionPreview", 0);
                CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
                    tag.remove("VPFusionMaterialLevel");
                    tag.remove("VPFusionMaterialStat");
                });
                if (stack.getItem() instanceof Accessory accessory) accessory.lvlUp(stack, inputs.getItem(2), player);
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
                && VPUtil.getSmithingDescription(smithingTemplateItem).getContents() instanceof TranslatableContents translation) {
            VPUtil.getCap(player).addTemplate(translation.getKey(), player);
        }
    }

    @Inject(method = "createInputSlotDefinitions", at = @At("RETURN"), cancellable = true)
    private static void vp$createInputSlots(RecipeAccess recipes, CallbackInfoReturnable<ItemCombinerMenuSlotDefinition> cir) {
        RecipePropertySet template = recipes.propertySet(RecipePropertySet.SMITHING_TEMPLATE);
        RecipePropertySet base = recipes.propertySet(RecipePropertySet.SMITHING_BASE);
        RecipePropertySet addition = recipes.propertySet(RecipePropertySet.SMITHING_ADDITION);
        cir.setReturnValue(ItemCombinerMenuSlotDefinition.create()
                .withSlot(0, 8, 48, stack -> stack.getItem() instanceof Accessory || template.test(stack))
                .withSlot(1, 26, 48, stack -> stack.getItem() instanceof StellarFragment || base.test(stack))
                .withSlot(2, 44, 48, stack -> stack.getItem() instanceof Accessory || addition.test(stack))
                .withResultSlot(3, 98, 48).build());
    }

    @Inject(method = "createResult", at = @At("HEAD"), cancellable = true)
    private void vp$previewAccessoryFusion(CallbackInfo ci) {
        if (!vp$isAccessoryUpgrade()) return;
        Container inputs = ((SmithingVzlomMixing)this).getInputSlots();
        ItemStack result = inputs.getItem(0).copyWithCount(1);
        VPUtil.setNbt(result, "VPFusionPreview", 1);
        if (inputs.getItem(2).getItem() instanceof Accessory material) {
            VPUtil.setNbt(result, "VPFusionMaterialLevel", Accessory.getType(inputs.getItem(0)) == Accessory.getType(inputs.getItem(2)) ? material.getLvl(inputs.getItem(2)) : Math.max(1, material.getLvl(inputs.getItem(2))));
            VPUtil.setNbt(result, "VPFusionMaterialStat", material.getStatAmount(inputs.getItem(2)));
        }
        ResultContainer results = ((SmithingVzlomMixing)this).getResultSlots();
        results.setRecipeUsed(null);
        results.setItem(0, result);
        ci.cancel();
    }

    @Inject(method = "canMoveIntoInputSlots", at = @At("HEAD"), cancellable = true)
    private void vp$findSlotForAccessory(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        SmithingMenu menu = (SmithingMenu)(Object)this;
        if (stack.getItem() instanceof Accessory) {
            cir.setReturnValue(!menu.getSlot(0).hasItem() || !menu.getSlot(2).hasItem());
        } else if (stack.getItem() instanceof StellarFragment) {
            cir.setReturnValue(!menu.getSlot(1).hasItem());
        }
    }
}
