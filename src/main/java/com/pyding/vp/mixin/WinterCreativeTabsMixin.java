package com.pyding.vp.mixin;

import com.pyding.vp.client.WinterClientState;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CreativeModeTabs.class)
public abstract class WinterCreativeTabsMixin {
    @Shadow private static CreativeModeTab.ItemDisplayParameters CACHED_PARAMETERS;
    @Unique private static Boolean vp$winterActive;

    @Inject(method = "tryRebuildTabContents", at = @At("HEAD"))
    private static void vp$invalidateWinterTab(FeatureFlagSet flags, boolean permissions, HolderLookup.Provider registries, CallbackInfoReturnable<Boolean> cir) {
        boolean active = WinterClientState.active();
        if (vp$winterActive == null || vp$winterActive != active) {
            vp$winterActive = active;
            CACHED_PARAMETERS = null;
        }
    }
}
