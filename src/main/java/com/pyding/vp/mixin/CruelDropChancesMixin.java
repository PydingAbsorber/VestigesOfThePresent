package com.pyding.vp.mixin;

import com.pyding.vp.util.ConfigHandler;
import com.pyding.vp.util.ServerConfig;
import net.minecraft.world.entity.DropChances;
import net.minecraft.world.entity.EquipmentSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DropChances.class)
public abstract class CruelDropChancesMixin {
    @Inject(method = "byEquipment(Lnet/minecraft/world/entity/EquipmentSlot;)F", at = @At("HEAD"), cancellable = true)
    private void vp$cruelEquipmentDrop(EquipmentSlot slot, CallbackInfoReturnable<Float> cir) {
        if (ConfigHandler.isLoaded() && ServerConfig.cruelMode.get()) cir.setReturnValue(0F);
    }
}
