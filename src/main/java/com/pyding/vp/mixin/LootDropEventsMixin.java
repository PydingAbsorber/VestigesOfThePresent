package com.pyding.vp.mixin;

import net.minecraft.server.level.ServerLevel;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.pyding.vp.events.EventHandler;
import com.pyding.vp.fabric.DeathLootCapture;
import com.pyding.vp.fabric.Hooks.LivingDropsEvent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
abstract class LootDropEventsMixin implements DeathLootCapture {
    @Unique private List<ItemEntity> vp$deathLoot;

    @WrapMethod(method = "dropAllDeathLoot")
    private void vp$deathLoot(ServerLevel level, DamageSource source, Operation<Void> original) {
        LivingEntity entity = (LivingEntity) (Object) this;
        if (entity.level().isClientSide) {
            original.call(level, source);
            return;
        }
        List<ItemEntity> drops = new ArrayList<>();
        List<ItemEntity> previous = vp$deathLoot;
        vp$deathLoot = drops;
        try {
            original.call(level, source);
        } finally {
            vp$deathLoot = previous;
        }
        EventHandler.onLootDrops(new LivingDropsEvent(entity, source, drops, false));
        drops.forEach(entity.level()::addFreshEntity);
    }

    @Override
    public boolean vp$captureDeathDrop(ItemEntity item) {
        return vp$deathLoot != null && vp$deathLoot.add(item);
    }
}


@Mixin(Entity.class)
abstract class EntityDropCaptureMixin {
    @WrapOperation(method = "spawnAtLocation(Lnet/minecraft/world/item/ItemStack;F)Lnet/minecraft/world/entity/item/ItemEntity;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private boolean vp$spawnDrop(Level level, Entity item, Operation<Boolean> original) {
        if (this instanceof DeathLootCapture capture && item instanceof ItemEntity drop && capture.vp$captureDeathDrop(drop)) {
            return true;
        }
        return original.call(level, item);
    }
}
