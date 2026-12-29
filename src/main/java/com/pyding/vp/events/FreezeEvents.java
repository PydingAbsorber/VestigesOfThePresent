package com.pyding.vp.events;

import com.pyding.vp.fabric.EntityData;

import com.pyding.vp.fabric.Hooks.*;

import com.pyding.vp.item.FrozenItem;
import com.pyding.vp.util.FreezeMechanics;
import com.pyding.vp.util.ServerConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Stray;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public final class FreezeEvents {
    private record FreezingKeywords(String config, List<String> values) {}

    private static volatile FreezingKeywords freezingKeywords = new FreezingKeywords("", List.of());

    private FreezeEvents() {}

    private static boolean isFreezingMonster(Entity attacker, Entity direct) {
        if (!(attacker instanceof Mob) || !(attacker instanceof Enemy || attacker.getType().getCategory() == MobCategory.MONSTER)) return false;
        if (attacker instanceof Stray && !(direct instanceof AbstractArrow)) return false;
        String config = ServerConfig.cruelFreezingMobKeywords.get();
        FreezingKeywords keywords = freezingKeywords;
        if (!config.equals(keywords.config())) {
            keywords = new FreezingKeywords(config, Arrays.stream(config.split(","))
                    .map(String::trim).map(value -> value.toLowerCase(Locale.ROOT))
                    .filter(value -> !value.isEmpty()).distinct().toList());
            freezingKeywords = keywords;
        }
        if (keywords.values().isEmpty()) return false;
        var id = BuiltInRegistries.ENTITY_TYPE.getKey(attacker.getType());
        if (id == null) return false;
        for (String keyword : keywords.values()) {
            if (keyword.indexOf(':') >= 0 ? id.toString().equals(keyword) : id.getPath().contains(keyword)) return true;
        }
        return false;
    }

    public static void incomingDamage(Damage event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide) return;
        var source = event.getSource();
        if (FreezeMechanics.isIceDamage(source) && (target instanceof com.pyding.vp.entity.winter.WinterSnowman || FreezeMechanics.hasSnowflake(target))) {
            event.setCanceled(true);
            return;
        }
        if (source.getEntity() instanceof LivingEntity attacker) {
            if (source.getDirectEntity() == attacker && FreezeMechanics.isFullyFrozen(attacker)) {
                event.setCanceled(true);
                return;
            }
            if (FreezeMechanics.getFrozenItemCount(target) > 0 && FreezeMechanics.hasSnowflake(attacker)) event.setAmount(event.getAmount() * 1.5F);
        }
    }

    public static void damageApplied(Damage event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide || event.getAmount() <= 0) return;
        var source = event.getSource();
        if (FreezeMechanics.recordHit(target, source)) return;
        if (!target.isAlive() || !ServerConfig.SPEC.isLoaded() || !ServerConfig.cruelMode.get()) return;
        Entity attacker = source.getEntity();
        Entity direct = source.getDirectEntity();
        if (attacker instanceof Player || direct instanceof Player) return;
        if (direct instanceof Projectile projectile) {
            Entity owner = projectile.getOwner();
            if (owner instanceof Player) return;
            if (attacker == null || attacker == direct) attacker = owner;
        }
        if (isFreezingMonster(attacker, direct)) {
            FreezeMechanics.applyFreezing(target, target instanceof Player, FreezeMechanics.BASE_FULL_FROST_TICKS);
        } else if (target instanceof ServerPlayer && !source.is(FreezeMechanics.SNOWBALL_DAMAGE)
                && FreezeMechanics.isIceDamage(source) && target.getRandom().nextDouble() < ServerConfig.cruelIceFreezeChance.get()) {
            FreezeMechanics.applyFreezing(target, true, FreezeMechanics.BASE_FULL_FROST_TICKS);
        }
    }

    public static void tracking(StartTracking event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !(event.getTarget() instanceof LivingEntity target)) return;
        if (FreezeMechanics.getFrost(target) > 0 || FreezeMechanics.getFrozenItemCount(target) > 0) FreezeMechanics.syncTo(target, player);
        if (target instanceof Player other) com.pyding.vp.util.GradientUtil.syncNick(other, player);
        if (com.pyding.vp.util.VPUtil.isNightmareBoss(target)) {
            var tag = new net.minecraft.nbt.CompoundTag();
            tag.putBoolean("VPNightmareBoss", true);
            tag.putInt("VPBossType", EntityData.of(target).getInt("VPBossType"));
            tag.putLong("VPGhost", EntityData.of(target).getLong("VPGhost"));
            com.pyding.vp.network.PacketHandler.sendToClient(new com.pyding.vp.network.packets.SendEntityNbtToClient(tag, target.getId()), player);
        }
    }

    public static void login(PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) FreezeMechanics.syncTo(player, player);
    }

    public static void respawn(PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) FreezeMechanics.syncTo(player, player);
    }

    private static boolean blocked(LivingEntity entity, ItemStack stack) {
        return FrozenItem.isFrozen(stack) || FreezeMechanics.isFullyFrozen(entity);
    }

    public static void rightClickItem(RightClickItem event) {
        if (blocked(event.getEntity(), event.getItemStack())) event.setCanceled(true);
    }

    public static void rightClickBlock(RightClickBlock event) {
        if (blocked(event.getEntity(), event.getItemStack())) event.setCanceled(true);
    }

    public static void interactEntity(EntityInteract event) {
        if (blocked(event.getEntity(), event.getItemStack())) event.setCanceled(true);
    }

    public static void interactSpecific(EntityInteractSpecific event) {
        if (blocked(event.getEntity(), event.getItemStack())) event.setCanceled(true);
    }

    public static void leftClickBlock(LeftClickBlock event) {
        if (blocked(event.getEntity(), event.getItemStack())) event.setCanceled(true);
    }

    public static void attack(AttackEntityEvent event) {
        if (blocked(event.getEntity(), event.getEntity().getMainHandItem())) event.setCanceled(true);
    }

    public static void useStart(Start event) {
        if (blocked(event.getEntity(), event.getItem())) event.setCanceled(true);
    }


}
