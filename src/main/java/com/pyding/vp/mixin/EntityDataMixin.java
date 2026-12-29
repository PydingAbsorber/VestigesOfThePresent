package com.pyding.vp.mixin;

import com.pyding.vp.capability.VestigeCap;
import com.pyding.vp.fabric.EntityData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
abstract class EntityDataMixin implements EntityData {
    @Unique private CompoundTag vp$data;
    @Unique private VestigeCap vp$progress;
    @Unique private boolean vp$loaded;

    @Override public boolean vp$wasLoaded() { return vp$loaded; }

    @Override
    public CompoundTag vp$data() {
        if (vp$data == null) vp$data = new CompoundTag();
        return vp$data;
    }

    @Override
    public VestigeCap vp$progress() {
        if (vp$progress == null) vp$progress = new VestigeCap();
        return vp$progress;
    }

    @Inject(method = "saveWithoutId", at = @At("RETURN"))
    private void vp$save(CompoundTag tag, CallbackInfoReturnable<CompoundTag> cir) {
        if (vp$data != null && !vp$data.isEmpty()) tag.put("ForgeData", vp$data.copy());
        if ((Object) this instanceof Player) {
            CompoundTag progress = new CompoundTag();
            vp$progress().saveNBT(progress);
            tag.put("vp:properties", progress);
        }
    }

    @Inject(method = "load", at = @At("HEAD"))
    private void vp$load(CompoundTag tag, CallbackInfo ci) {
        vp$loaded = true;
        vp$data = tag.getCompound("ForgeData").copy();
        if ((Object) this instanceof Player) {
            CompoundTag oldCapabilities = tag.getCompound("ForgeCaps");
            if (tag.contains("vp:properties", Tag.TAG_COMPOUND)) {
                vp$progress().loadNBT(tag.getCompound("vp:properties"));
            } else if (oldCapabilities.contains("vp:properties", Tag.TAG_COMPOUND)) {
                vp$progress().loadNBT(oldCapabilities.getCompound("vp:properties"));
            }
        }
    }
}
