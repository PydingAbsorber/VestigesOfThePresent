package com.pyding.vp.mixin;


import com.pyding.vp.util.VPUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.animal.fish.TropicalFish;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.MobBucketItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemUtils.class)
public abstract class BucketMixin {

    @Inject(method = "createFilledResult(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;Z)Lnet/minecraft/world/item/ItemStack;", at = @At("HEAD"))
    private static void onBucket(ItemStack stack1, Player player, ItemStack stack2, boolean wtf, CallbackInfoReturnable<ItemStack> cir) {
        if (!player.level().isClientSide() && stack1.getItem() instanceof BucketItem && stack2.getItem() instanceof MobBucketItem mobBucketItem) {
            String fish = mobBucketItem.getDescriptionId();
            Axolotl.Variant axolotl = stack2.get(DataComponents.AXOLOTL_VARIANT);
            TropicalFish.Pattern pattern = stack2.get(DataComponents.TROPICAL_FISH_PATTERN);
            if (axolotl != null) {
                fish = axolotl.getName();
            } else if (pattern != null) {
                fish = pattern.getSerializedName();
            }
            VPUtil.getCap(player).addSea(fish, player);
        }
    }
}
