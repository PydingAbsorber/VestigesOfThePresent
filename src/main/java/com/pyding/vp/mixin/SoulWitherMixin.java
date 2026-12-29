package com.pyding.vp.mixin;

import com.pyding.vp.util.SoulGuardian;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(WitherBoss.class)
public abstract class SoulWitherMixin {
    @Invoker("performRangedAttack")
    public abstract void vp$invokeShot(int head, double x, double y, double z, boolean dangerous);

    @Redirect(method = "customServerAiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/boss/wither/WitherBoss;performRangedAttack(IDDDZ)V"))
    private void vp$guardIdleShot(WitherBoss wither, int head, double x, double y, double z, boolean dangerous) {
        if (!SoulGuardian.owned(wither)) vp$invokeShot(head, x, y, z, dangerous);
    }
}
