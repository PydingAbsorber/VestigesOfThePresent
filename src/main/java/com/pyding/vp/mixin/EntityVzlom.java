package com.pyding.vp.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.entity.EntityInLevelCallback;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Entity.class)
public interface EntityVzlom {

    @Accessor("entityData")
    @Mutable
    SynchedEntityData getEntityData();

    @Accessor("type")
    EntityType<?> getTypeMix();

    @Accessor(value = "persistentData", remap = false)
    public void setPersistentData(CompoundTag tag);

    @Accessor("levelCallback")
    EntityInLevelCallback getLevelCallback();
}
