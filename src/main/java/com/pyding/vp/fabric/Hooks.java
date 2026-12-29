package com.pyding.vp.fabric;

import com.mojang.brigadier.CommandDispatcher;
import java.util.Collection;
import java.util.List;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

public final class Hooks {
    private Hooks() {}

    public static class Cancellable {
        private boolean canceled;
        public boolean isCanceled() { return canceled; }
        public void setCanceled(boolean canceled) { this.canceled = canceled; }
    }

    public record Detonate(Explosion getExplosion, List<BlockPos> getAffectedBlocks, List<Entity> getAffectedEntities) {}
    public record EntityLeaveLevelEvent(Entity getEntity, Level getLevel) {}
    public record Finish(LivingEntity getEntity, ItemStack getItem) {}
    public record EnderPearl(Entity getEntity) {}
    public record EnderEntity(LivingEntity getEntityLiving) {}
    public record AnimalTameEvent(Animal getAnimal, Player getTamer) { public Animal getEntity() { return getAnimal; } }
    public record ItemCraftedEvent(Player getEntity, ItemStack getCrafting) {}
    public record PlayerLoggedInEvent(Player getEntity) {}
    public record PlayerLoggedOutEvent(Player getEntity) {}
    public record PlayerRespawnEvent(Player getEntity) {}
    public record Added(LivingEntity getEntity, MobEffectInstance getEffectInstance) {}
    public record EntityStruckByLightningEvent(Entity getEntity) {}
    public record AdvancementEarnEvent(Player getEntity, AdvancementHolder getAdvancement) {}
    public record ServerTickEvent(MinecraftServer getServer) {}
    public record StartTracking(Player getEntity, Entity getTarget) {}
    public record LivingTickEvent(LivingEntity getEntity) {}
    public record Clone(Player getEntity, Player getOriginal, boolean isWasDeath) {}
    public record EntityItemPickupEvent(Player getEntity, ItemEntity getItem) {}
    public record AnvilRepairEvent(Player getEntity, ItemStack getRight) {}
    public record BreakEvent(Player getPlayer, BlockPos getPos, BlockState getState) {}
    public record EntityPlaceEvent(Entity getEntity, BlockState getState) {}
    public record ItemFishedEvent(Player getEntity, List<ItemStack> getDrops) {}
    public record LivingDropsEvent(LivingEntity getEntity, DamageSource getSource, Collection<ItemEntity> getDrops, boolean isCanceled) {}
    public record RegisterCommandsEvent(CommandDispatcher<CommandSourceStack> getDispatcher) {}
    public record ItemTooltipEvent(ItemStack getItemStack, List<Component> getToolTip) {}

    public static final class LivingUseTotemEvent extends Cancellable {
        private final LivingEntity getEntity;
        private final DamageSource getSource;
        public LivingUseTotemEvent(LivingEntity getEntity, DamageSource getSource) {
            this.getEntity = getEntity;
            this.getSource = getSource;
        }
        public LivingEntity getEntity() { return getEntity; }
        public DamageSource getSource() { return getSource; }
    }

    public static final class EntityMobGriefingEvent extends Cancellable {
        private final Entity getEntity;
        public EntityMobGriefingEvent(Entity getEntity) {
            this.getEntity = getEntity;
        }
        public Entity getEntity() { return getEntity; }
    }

    public static final class EntityJoinLevelEvent extends Cancellable {
        private final Entity getEntity;
        private final Level getLevel;
        private final boolean loadedFromDisk;
        public EntityJoinLevelEvent(Entity getEntity, Level getLevel, boolean loadedFromDisk) {
            this.getEntity = getEntity;
            this.getLevel = getLevel;
            this.loadedFromDisk = loadedFromDisk;
        }
        public Entity getEntity() { return getEntity; }
        public Level getLevel() { return getLevel; }
        public boolean loadedFromDisk() { return loadedFromDisk; }
    }

    public static final class EntityTeleportEvent extends Cancellable {
        private final Entity getEntity;
        public EntityTeleportEvent(Entity getEntity) {
            this.getEntity = getEntity;
        }
        public Entity getEntity() { return getEntity; }
    }

    public static final class EntityTravelToDimensionEvent extends Cancellable {
        private final Entity getEntity;
        public EntityTravelToDimensionEvent(Entity getEntity) {
            this.getEntity = getEntity;
        }
        public Entity getEntity() { return getEntity; }
    }

    public static final class AttackEntityEvent extends Cancellable {
        private final Player getEntity;
        public AttackEntityEvent(Player getEntity) {
            this.getEntity = getEntity;
        }
        public Player getEntity() { return getEntity; }
    }

    public static final class ProjectileImpactEvent extends Cancellable {
        private final Projectile getProjectile;
        private final HitResult getRayTraceResult;
        public ProjectileImpactEvent(Projectile getProjectile, HitResult getRayTraceResult) {
            this.getProjectile = getProjectile;
            this.getRayTraceResult = getRayTraceResult;
        }
        public Projectile getProjectile() { return getProjectile; }
        public HitResult getRayTraceResult() { return getRayTraceResult; }
    }

    public static final class RightClickBlock extends Cancellable {
        private final Player getEntity;
        private final ItemStack getItemStack;
        private final BlockHitResult getHitVec;
        public RightClickBlock(Player getEntity, ItemStack getItemStack, BlockHitResult getHitVec) {
            this.getEntity = getEntity;
            this.getItemStack = getItemStack;
            this.getHitVec = getHitVec;
        }
        public Player getEntity() { return getEntity; }
        public ItemStack getItemStack() { return getItemStack; }
        public BlockHitResult getHitVec() { return getHitVec; }
    }

    public static final class EntityInteract extends Cancellable {
        private final Player getEntity;
        private final ItemStack getItemStack;
        private final Entity getTarget;
        public EntityInteract(Player getEntity, ItemStack getItemStack, Entity getTarget) {
            this.getEntity = getEntity;
            this.getItemStack = getItemStack;
            this.getTarget = getTarget;
        }
        public Player getEntity() { return getEntity; }
        public ItemStack getItemStack() { return getItemStack; }
        public Entity getTarget() { return getTarget; }
    }

    public static final class EntityInteractSpecific extends Cancellable {
        private final Player getEntity;
        private final ItemStack getItemStack;
        public EntityInteractSpecific(Player getEntity, ItemStack getItemStack) {
            this.getEntity = getEntity;
            this.getItemStack = getItemStack;
        }
        public Player getEntity() { return getEntity; }
        public ItemStack getItemStack() { return getItemStack; }
    }

    public static final class RightClickItem extends Cancellable {
        private final Player getEntity;
        private final ItemStack getItemStack;
        private final InteractionHand getHand;
        public RightClickItem(Player getEntity, ItemStack getItemStack, InteractionHand getHand) {
            this.getEntity = getEntity;
            this.getItemStack = getItemStack;
            this.getHand = getHand;
        }
        public Player getEntity() { return getEntity; }
        public ItemStack getItemStack() { return getItemStack; }
        public InteractionHand getHand() { return getHand; }
    }

    public static final class LeftClickBlock extends Cancellable {
        private final Player getEntity;
        private final ItemStack getItemStack;
        public LeftClickBlock(Player getEntity, ItemStack getItemStack) {
            this.getEntity = getEntity;
            this.getItemStack = getItemStack;
        }
        public Player getEntity() { return getEntity; }
        public ItemStack getItemStack() { return getItemStack; }
    }

    public static final class Start extends Cancellable {
        private final LivingEntity getEntity;
        private final ItemStack getItem;
        public Start(LivingEntity getEntity, ItemStack getItem) {
            this.getEntity = getEntity;
            this.getItem = getItem;
        }
        public LivingEntity getEntity() { return getEntity; }
        public ItemStack getItem() { return getItem; }
    }

    public static final class Damage extends Cancellable {
        private final LivingEntity entity;
        private final DamageSource source;
        private float amount;

        public Damage(LivingEntity entity, DamageSource source, float amount) {
            this.entity = entity;
            this.source = source;
            this.amount = amount;
        }

        public LivingEntity getEntity() { return entity; }
        public DamageSource getSource() { return source; }
        public float getAmount() { return amount; }
        public void setAmount(float amount) { this.amount = amount; }
    }

    public static final class LivingHealEvent extends Cancellable {
        private final LivingEntity entity;
        private float amount;

        public LivingHealEvent(LivingEntity entity, float amount) {
            this.entity = entity;
            this.amount = amount;
        }

        public LivingEntity getEntity() { return entity; }
        public float getAmount() { return amount; }
        public void setAmount(float amount) { this.amount = amount; }
    }

    public static final class Tick {
        private final LivingEntity entity;
        private final ItemStack item;
        private int duration;

        public Tick(LivingEntity entity, ItemStack item, int duration) {
            this.entity = entity;
            this.item = item;
            this.duration = duration;
        }

        public LivingEntity getEntity() { return entity; }
        public ItemStack getItem() { return item; }
        public int getDuration() { return duration; }
        public void setDuration(int duration) { this.duration = duration; }
    }

    public static final class LivingExperienceDropEvent {
        private final LivingEntity entity;
        private final Player player;
        private int experience;

        public LivingExperienceDropEvent(LivingEntity entity, Player player, int experience) {
            this.entity = entity;
            this.player = player;
            this.experience = experience;
        }

        public LivingEntity getEntity() { return entity; }
        public Player getAttackingPlayer() { return player; }
        public int getDroppedExperience() { return experience; }
        public void setDroppedExperience(int experience) { this.experience = experience; }
    }

    public static final class ServerChatEvent {
        private final ServerPlayer player;
        private Component message;

        public ServerChatEvent(ServerPlayer player, Component message) {
            this.player = player;
            this.message = message;
        }

        public ServerPlayer getPlayer() { return player; }
        public Component getMessage() { return message; }
        public void setMessage(Component message) { this.message = message; }
    }
}
