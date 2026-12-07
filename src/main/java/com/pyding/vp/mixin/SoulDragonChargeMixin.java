package com.pyding.vp.mixin;

import com.pyding.vp.util.SoulGuardian;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.AbstractDragonPhaseInstance;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonChargePlayerPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DragonChargePlayerPhase.class)
public abstract class SoulDragonChargeMixin extends AbstractDragonPhaseInstance {
    protected SoulDragonChargeMixin(EnderDragon dragon) {
        super(dragon);
    }

    @Inject(method = "doServerTick", at = @At("HEAD"), cancellable = true)
    private void vp$guardCharge(CallbackInfo ci) {
        if (SoulGuardian.owned(dragon)) ci.cancel();
    }
}
