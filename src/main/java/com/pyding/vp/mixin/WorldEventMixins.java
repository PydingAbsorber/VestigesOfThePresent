package com.pyding.vp.mixin;

import net.minecraft.world.level.portal.DimensionTransition;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.pyding.vp.events.EventHandler;
import com.pyding.vp.fabric.GameEvents;
import com.pyding.vp.fabric.Hooks.*;
import com.pyding.vp.item.Vortex;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
abstract class EntityTravelEventsMixin {
    @Inject(method = "changeDimension", at = @At("HEAD"), cancellable = true)
    private void vp$changeDimension(DimensionTransition target, CallbackInfoReturnable<Entity> cir) {
        if (!GameEvents.allowsDimensionChange((Entity) (Object) this)) cir.setReturnValue(null);
    }
}

@Mixin(ServerPlayer.class)
abstract class ServerTravelEventsMixin {
    @Inject(method = "changeDimension", at = @At("HEAD"), cancellable = true)
    private void vp$changeDimension(DimensionTransition target, CallbackInfoReturnable<Entity> cir) {
        if (!GameEvents.allowsDimensionChange((Entity) (Object) this)) cir.setReturnValue(null);
    }
}

@Mixin(Projectile.class)
abstract class ProjectileEventsMixin {
    @Inject(method = "onHit", at = @At("HEAD"), cancellable = true)
    private void vp$impact(HitResult hit, CallbackInfo ci) {
        var event = new ProjectileImpactEvent((Projectile) (Object) this, hit);
        EventHandler.onProjectileImpact(event);
        if (event.isCanceled()) ci.cancel();
    }
}

@Mixin(ThrownEnderpearl.class)
abstract class EnderPearlEventsMixin {
    @Inject(method = "onHit", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;isAcceptingMessages()Z"), cancellable = true)
    private void vp$teleport(HitResult hit, CallbackInfo ci) {
        ThrownEnderpearl pearl = (ThrownEnderpearl) (Object) this;
        Entity owner = pearl.getOwner();
        EventHandler.enderPealEvent(new EnderPearl(owner));
        var event = new EntityTeleportEvent(owner);
        EventHandler.teleportEvent(event);
        if (event.isCanceled()) {
            pearl.discard();
            ci.cancel();
        }
    }
}

@Mixin(EnderMan.class)
abstract class EnderManEventsMixin {
    @Inject(method = "teleport(DDD)Z", at = @At("RETURN"))
    private void vp$teleported(double x, double y, double z, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue()) EventHandler.endermanTeleportEvent(new EnderEntity((EnderMan) (Object) this));
    }
}

@Mixin(LightningBolt.class)
abstract class LightningEventsMixin {
    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;thunderHit(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LightningBolt;)V"))
    private void vp$strike(Entity target, ServerLevel level, LightningBolt bolt, Operation<Void> original) {
        EventHandler.struck(new EntityStruckByLightningEvent(target));
        original.call(target, level, bolt);
    }
}

@Mixin(TamableAnimal.class)
abstract class TameEventsMixin {
    @Inject(method = "tame", at = @At("TAIL"))
    private void vp$tame(Player player, CallbackInfo ci) {
        EventHandler.tameEvent(new AnimalTameEvent((TamableAnimal) (Object) this, player));
    }
}

@Mixin(AbstractHorse.class)
abstract class HorseTameEventsMixin {
    @Inject(method = "tameWithName", at = @At("RETURN"))
    private void vp$tame(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue()) EventHandler.tameEvent(new AnimalTameEvent((AbstractHorse) (Object) this, player));
    }
}

@Mixin(FishingHook.class)
abstract class FishingEventsMixin {
    @WrapOperation(method = "retrieve", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/storage/loot/LootTable;getRandomItems(Lnet/minecraft/world/level/storage/loot/LootParams;)Lit/unimi/dsi/fastutil/objects/ObjectArrayList;"))
    private ObjectArrayList<ItemStack> vp$fish(LootTable table, LootParams params, Operation<ObjectArrayList<ItemStack>> original) {
        ObjectArrayList<ItemStack> drops = original.call(table, params);
        Player owner = ((FishingHook) (Object) this).getPlayerOwner();
        if (owner != null) EventHandler.fishEvent(new ItemFishedEvent(owner, drops));
        return drops;
    }
}

@Mixin(ItemEntity.class)
abstract class PickupEventsMixin {
    @Inject(method = "playerTouch", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Inventory;add(Lnet/minecraft/world/item/ItemStack;)Z"))
    private void vp$pickup(Player player, CallbackInfo ci) {
        EventHandler.onPlayerPickUp(new EntityItemPickupEvent(player, (ItemEntity) (Object) this));
    }
}

@Mixin(BlockItem.class)
abstract class PlacementEventsMixin {
    @WrapOperation(method = "place", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/Block;setPlacedBy(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;)V"))
    private void vp$placement(Block block, Level level, BlockPos pos, BlockState state, LivingEntity placer,
                              ItemStack stack, Operation<Void> original) {
        original.call(block, level, pos, state, placer, stack);
        if (!level.isClientSide) EventHandler.onPlaced(new EntityPlaceEvent(placer, state));
    }
}

@Mixin(PlayerAdvancements.class)
abstract class AdvancementEventsMixin {
    @WrapOperation(method = "award", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/advancements/AdvancementRewards;grant(Lnet/minecraft/server/level/ServerPlayer;)V"))
    private void vp$advancement(AdvancementRewards rewards, ServerPlayer player, Operation<Void> original,
                                AdvancementHolder advancement, String criterion) {
        original.call(rewards, player);
        EventHandler.advancementEvent(new AdvancementEarnEvent(player, advancement));
    }
}

@Mixin(ResultSlot.class)
abstract class CraftingEventsMixin {
    @WrapOperation(method = "checkTakeAchievements", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;onCraftedBy(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/player/Player;I)V"))
    private void vp$craft(ItemStack stack, Level level, Player player, int count, Operation<Void> original) {
        original.call(stack, level, player, count);
        if (!level.isClientSide) EventHandler.craftEvent(new ItemCraftedEvent(player, stack));
    }
}

@Mixin(AnvilMenu.class)
abstract class AnvilEventsMixin {
    @Inject(method = "onTake", at = @At("HEAD"))
    private void vp$take(Player player, ItemStack result, CallbackInfo ci) {
        if (!player.level().isClientSide) {
            EventHandler.onAnvilUse(new AnvilRepairEvent(player, ((ItemCombinerMenuVzlom) this).getInputSlots().getItem(1)));
        }
    }
}

@Mixin(PlayerList.class)
abstract class ServerChatEventsMixin {
    @WrapOperation(method = "broadcastChatMessage(Lnet/minecraft/network/chat/PlayerChatMessage;Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/network/chat/ChatType$Bound;)V",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/server/players/PlayerList;broadcastChatMessage(Lnet/minecraft/network/chat/PlayerChatMessage;Ljava/util/function/Predicate;Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/network/chat/ChatType$Bound;)V"))
    private void vp$chat(PlayerList list, PlayerChatMessage message, java.util.function.Predicate<ServerPlayer> filter,
                         ServerPlayer sender, ChatType.Bound type, Operation<Void> original) {
        var event = new ServerChatEvent(sender, message.decoratedContent());
        com.pyding.vp.util.GradientUtil.onServerChat(event);
        original.call(list, message.withUnsignedContent(event.getMessage()), filter, sender, type);
    }
}

@Mixin(Player.class)
abstract class PlayerDropEventsMixin {
    @Inject(method = "drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;", at = @At("HEAD"), cancellable = true)
    private void vp$drop(ItemStack stack, boolean random, boolean retainOwnership, CallbackInfoReturnable<ItemEntity> cir) {
        Player player = (Player) (Object) this;
        if (!player.level().isClientSide && stack.getItem() instanceof Vortex vortex && !vortex.onDroppedByPlayer(stack, player)) {
            if (!stack.isEmpty() && !player.getInventory().add(stack)) player.spawnAtLocation(stack);
            cir.setReturnValue(null);
        }
    }
}
