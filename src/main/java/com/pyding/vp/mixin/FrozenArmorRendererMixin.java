package com.pyding.vp.mixin;

import com.pyding.vp.client.render.FrozenItemVisuals;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HumanoidMobRenderer.class)
public abstract class FrozenArmorRendererMixin {
    @Inject(method="getEquipmentIfRenderable",at=@At("HEAD"),cancellable=true)
    private static void vp$originalArmor(LivingEntity entity,EquipmentSlot slot,CallbackInfoReturnable<ItemStack> cir) {
        ItemStack actual=entity.getItemBySlot(slot);
        ItemStack original=FrozenItemVisuals.original(actual);
        if(original==actual) return;
        var equipment=original.get(DataComponents.EQUIPPABLE);
        if(equipment!=null && equipment.slot()==slot) cir.setReturnValue(original.copy());
    }
}
