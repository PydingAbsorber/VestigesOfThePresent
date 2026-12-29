package com.pyding.vp.mixin;

import com.pyding.vp.item.ModItems;
import com.pyding.vp.item.vestiges.CatEars;
import com.pyding.vp.util.VPUtil;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Everybody loves cats: villagers treat the wearer of the Cat Ears as the one who cured them. */
@Mixin(Villager.class)
public abstract class VillagerMixin {
    @Inject(method = "getPlayerReputation", at = @At("RETURN"), cancellable = true)
    private void vp$loveCats(Player player, CallbackInfoReturnable<Integer> cir) {
        if (cir.getReturnValue() < CatEars.CURED_REPUTATION && VPUtil.hasVestige(ModItems.EARS.get(), player))
            cir.setReturnValue(CatEars.CURED_REPUTATION);
    }
}
