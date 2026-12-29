package com.pyding.vp.mixin;

import com.pyding.vp.fabric.EntityData;

import com.pyding.vp.item.vestiges.Rune;
import com.pyding.vp.util.VPUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import org.jetbrains.annotations.Nullable;

@Mixin(value = ItemStack.class)
public abstract class MaxDurabilityMixin {

    @org.spongepowered.asm.mixin.injection.Inject(
            method = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerPlayer;Ljava/util/function/Consumer;)V",
            at = @At("HEAD"), cancellable = true)
    private void vp$protectItem(int amount, net.minecraft.server.level.ServerLevel level, @Nullable ServerPlayer player,
                                java.util.function.Consumer<net.minecraft.world.item.Item> onBreak,
                                org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (VPUtil.getTag((ItemStack) (Object) this).getBoolean("VPUnbreak")) {
            ci.cancel();
            return;
        }
        if (player != null) {
            ItemStack stack = VPUtil.getVestigeStack(Rune.class,player);
            if(stack != null && stack.getItem() instanceof Rune rune){
                if(rune.isUltimateActive(stack)) {
                    if(rune.isStellar(stack))
                        VPUtil.regenOverShield(player,amount);
                    ci.cancel();
                    return;
                }
                else if(rune.isStellar(stack)){
                    if(VPUtil.getOverShield(player) > amount){
                        EntityData.of(player).putFloat("VPOverShield",VPUtil.getOverShield(player)-amount);
                        ci.cancel();
                    return;
                    }
                    else if(VPUtil.getShield(player) > amount){
                        EntityData.of(player).putFloat("VPShield",VPUtil.getShield(player)-amount);
                        ci.cancel();
                    return;
                    }
                }
            }
        }
    }
}
