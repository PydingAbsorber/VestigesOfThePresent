package com.pyding.vp.util;

import com.pyding.vp.effects.VPEffects;
import com.pyding.vp.entity.winter.WinterSnowman;
import com.pyding.vp.effects.SnowflakeParticles;
import com.pyding.vp.item.FrozenItem;
import com.pyding.vp.item.ModItems;
import com.pyding.vp.item.vestiges.Snowflake;
import com.pyding.vp.item.vestiges.Vestige;
import com.pyding.vp.network.PacketHandler;
import com.pyding.vp.network.packets.SendEntityNbtToClient;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.Mob;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

public final class FreezeMechanics {
    private static final String ITEMS = "VPFrozenItems";
    private static final String FROST = "VPFrost";
    private static final String LIMIT = "VPFrostLimit";
    private static final String HITS = "VPFrostHits";
    private static final String TIME = "VPFrostTime";
    private static final String ITEM_TIME = "VPFrozenItemTime";
    private static final String WARM = "VPFrostWarm";
    private static final String SHATTER = "VPFrostShatter";
    private static final String SHATTER_SOURCE = "VPFrostShatterSource";
    private static final String SHATTER_BOOST = "VPFrostShatterBoost";
    private static final String FULL_DURATION = "VPFrostFullDuration";
    private static final String FULL_PROGRESS = "VPFrostFullProgress";
    public static final int BASE_FULL_FROST_TICKS = 200;
    public static final ResourceKey<DamageType> SNOWBALL_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath("vp", "snowball"));
    private static final TagKey<DamageType> ICE_DAMAGE = TagKey.create(Registries.DAMAGE_TYPE, Identifier.fromNamespaceAndPath("vp", "ice"));
    private static final TagKey<Block> HEAT_SOURCES = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("vp", "heat_sources"));
    private static final Identifier SPEED = Identifier.fromNamespaceAndPath("vp", "frost_speed");
    private static final EquipmentSlot[] EQUIPMENT = EquipmentSlot.values();
    private static final int HEAT_RADIUS = 3;

    private FreezeMechanics() {}

    public static boolean hasSnowflake(LivingEntity entity) {
        return entity instanceof Player player && CuriosApi.getCuriosInventory(player)
                .flatMap(handler -> handler.findFirstCurio(stack -> stack.is(ModItems.SNOWFLAKE.get()))).isPresent();
    }

    public static int getFrost(LivingEntity entity) {
        return entity.getPersistentData().getIntOr(FROST, 0);
    }

    public static int getFrostLimit(LivingEntity entity) {
        if (entity instanceof Player) return hasSnowflake(entity) ? 40 : 10;
        if (VPUtil.isNightmareBoss(entity)) return 40;
        return VPUtil.isBoss(entity) ? 20 : 10;
    }

    public static int getFrozenItemCount(LivingEntity entity) {
        return entity.getPersistentData().getIntOr(ITEMS, 0);
    }

    public static boolean isFullyFrozen(LivingEntity entity) {
        CompoundTag data = entity.getPersistentData();
        int frost = data.getIntOr(FROST, 0);
        return frost >= 10 && frost >= Math.max(10, data.getIntOr(LIMIT, 0));
    }

    public static boolean isIceDamage(DamageSource source) {
        return source.is(DamageTypeTags.IS_FREEZING) || source.is(ICE_DAMAGE);
    }

    private record ItemSlot(ItemStack stack, Consumer<ItemStack> replace) {}

    private static List<ItemSlot> matchingSlots(LivingEntity entity, Predicate<ItemStack> predicate) {
        List<ItemSlot> result = new ArrayList<>();
        if (entity instanceof Player player) {
            var inventory = player.getInventory();
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                int slot = i;
                ItemStack stack = inventory.getItem(slot);
                if (!stack.isEmpty() && predicate.test(stack)) result.add(new ItemSlot(stack, replacement -> inventory.setItem(slot, replacement)));
            }
        } else {
            for (EquipmentSlot slot : EQUIPMENT) {
                if (slot == EquipmentSlot.BODY && !(entity instanceof Mob)) continue;
                ItemStack stack = entity.getItemBySlot(slot);
                if (!stack.isEmpty() && predicate.test(stack)) result.add(new ItemSlot(stack, replacement -> entity.setItemSlot(slot, replacement)));
            }
        }
        CuriosApi.getCuriosInventory(entity).ifPresent(handler -> {
            for (var inventory : handler.getCurios().values()) {
                var stacks = inventory.getStacks();
                for (int i = 0; i < stacks.getSlots(); i++) {
                    int slot = i;
                    ItemStack stack = stacks.getStackInSlot(slot);
                    if (!stack.isEmpty() && predicate.test(stack)) result.add(new ItemSlot(stack, replacement -> stacks.setStackInSlot(slot, replacement)));
                }
            }
        });
        return result;
    }

    private static int countFrozen(LivingEntity entity) {
        int count = 0;
        if (entity instanceof Player player) {
            var inventory = player.getInventory();
            for (int i = 0; i < inventory.getContainerSize(); i++) if (FrozenItem.isFrozen(inventory.getItem(i))) count++;
        } else {
            for (EquipmentSlot slot : EQUIPMENT) {
                if (slot == EquipmentSlot.BODY && !(entity instanceof Mob)) continue;
                if (FrozenItem.isFrozen(entity.getItemBySlot(slot))) count++;
            }
        }
        var curios = CuriosApi.getCuriosInventory(entity).orElse(null);
        if (curios != null) {
            for (var inventory : curios.getCurios().values()) {
                var stacks = inventory.getStacks();
                for (int i = 0; i < stacks.getSlots(); i++) if (FrozenItem.isFrozen(stacks.getStackInSlot(i))) count++;
            }
        }
        return count;
    }

    public static boolean freezeRandomItem(LivingEntity entity) {
        if (entity instanceof WinterSnowman || entity.level().isClientSide() || !entity.isAlive()) return false;
        List<ItemSlot> slots = matchingSlots(entity, FrozenItem::canFreeze);
        if (slots.isEmpty()) return false;
        ItemSlot slot = slots.get(entity.getRandom().nextInt(slots.size()));
        ItemStack frozen;
        try {
            frozen = FrozenItem.freeze(slot.stack(), entity.level());
        } catch (RuntimeException e) {
            com.pyding.vp.VestigesOfThePresent.LOGGER.warn("Could not freeze item {}", slot.stack().getItem(), e);
            return false;
        }
        if (frozen.isEmpty()) return false;
        if (entity.isUsingItem() && entity.getUseItem() == slot.stack()) entity.stopUsingItem();
        slot.replace().accept(frozen);
        updateItemCount(entity, countFrozen(entity));
        if (entity instanceof ServerPlayer player) {
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
            player.getPersistentData().putBoolean("VPAcsNeedsRefresh", true);
        }
        if (getFrost(entity) > 0) updateFrost(entity, getFrost(entity), getFrostLimit(entity));
        return true;
    }

    public static boolean thawRandomItem(LivingEntity entity) {
        if (entity.level().isClientSide()) return false;
        List<ItemSlot> slots = matchingSlots(entity, FrozenItem::isFrozen);
        if (slots.isEmpty()) {
            updateItemCount(entity, 0);
            return false;
        }
        ItemSlot slot = slots.get(entity.getRandom().nextInt(slots.size()));
        ItemStack original;
        try {
            original = FrozenItem.original(slot.stack(), entity.level());
        } catch (RuntimeException e) {
            com.pyding.vp.VestigesOfThePresent.LOGGER.warn("Could not thaw item for {}", entity.getUUID(), e);
            return false;
        }
        if (original.isEmpty()) return false;
        slot.replace().accept(original);
        updateItemCount(entity, countFrozen(entity));
        if (entity instanceof ServerPlayer player) {
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
            player.getPersistentData().putBoolean("VPAcsNeedsRefresh", true);
        }
        if (getFrost(entity) > 0) updateFrost(entity, getFrost(entity), getFrostLimit(entity));
        return true;
    }

    public static int thawAll(LivingEntity entity) {
        if (entity.level().isClientSide()) return 0;
        int restored = 0;
        for (ItemSlot slot : matchingSlots(entity, FrozenItem::isFrozen)) {
            ItemStack original;
            try {
                original = FrozenItem.original(slot.stack(), entity.level());
            } catch (RuntimeException e) {
                com.pyding.vp.VestigesOfThePresent.LOGGER.warn("Could not thaw item for {}", entity.getUUID(), e);
                continue;
            }
            if (original.isEmpty()) continue;
            slot.replace().accept(original);
            restored++;
        }
        CompoundTag data = entity.getPersistentData();
        data.putInt(ITEMS, countFrozen(entity));
        data.putInt(ITEM_TIME, 0);
        data.remove(SHATTER);
        data.remove(SHATTER_SOURCE);
        data.remove(SHATTER_BOOST);
        clearFrost(entity);
        AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(SPEED);
        entity.removeEffect(VPEffects.FROST);
        entity.setTicksFrozen(0);
        if (entity instanceof ServerPlayer player) {
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
            player.getPersistentData().putBoolean("VPAcsNeedsRefresh", true);
        }
        sync(entity);
        return restored;
    }

    public static void noticeFrozenItem(LivingEntity entity) {
        if (getFrozenItemCount(entity) == 0) updateItemCount(entity, countFrozen(entity));
    }

    private static void updateItemCount(LivingEntity entity, int count) {
        CompoundTag data = entity.getPersistentData();
        int previous = data.getIntOr(ITEMS, 0);
        if (previous == count) return;
        data.putInt(ITEMS, count);
        if (previous == 0 && count > 0) data.putInt(ITEM_TIME, -1);
        if (count == 0) data.putInt(ITEM_TIME, 0);
        sync(entity);
    }

    public static void applyFreezing(LivingEntity entity, boolean freezeItems, int fullDurationTicks) {
        applyFreezing(entity, freezeItems, fullDurationTicks, null);
    }

    public static void applyFreezing(LivingEntity entity, boolean freezeItems, int fullDurationTicks, Player source) {
        if (entity.level().isClientSide() || !entity.isAlive()) return;
        int amount = entity.isInWaterOrRain() ? 2 : 1;
        if (entity instanceof WinterSnowman snowman) { snowman.absorbFrost(amount); return; }
        boolean itemFrozen = false;
        if (freezeItems) {
            for (int i = 0; i < amount; i++) {
                if (!freezeRandomItem(entity)) break;
                itemFrozen = true;
            }
        }
        int previousFrost = getFrost(entity);
        addFrost(entity, amount, fullDurationTicks);
        if (source != null && source != entity && (itemFrozen || getFrost(entity) > previousFrost)) {
            VPUtil.addRadiance(Snowflake.class, 2, source);
        }
    }

    public static void addFrost(LivingEntity entity, int amount) {
        addFrost(entity, amount, BASE_FULL_FROST_TICKS);
    }

    public static void addFrost(LivingEntity entity, int amount, int fullDurationTicks) {
        if (entity.level().isClientSide() || amount <= 0 || !entity.isAlive()) return;
        if (entity instanceof WinterSnowman snowman) { snowman.absorbFrost(amount); return; }
        int limit = getFrostLimit(entity);
        int previous = getFrost(entity);
        int next = (int) Math.min(limit, (long) previous + amount);
        if (previous == 0 || previous < limit && next == limit) {
            entity.getPersistentData().putInt(TIME, -1);
            entity.getPersistentData().putInt(HITS, 0);
        }
        updateFrost(entity, next, limit);
        if (previous < limit && next >= limit) {
            entity.getPersistentData().putInt(FULL_DURATION, Math.max(1, fullDurationTicks));
            if (entity instanceof ServerPlayer player) syncTo(entity, player);
        }
    }

    public static boolean reduceFrost(LivingEntity entity, int amount) {
        if (entity.level().isClientSide() || amount <= 0 || !entity.isAlive()) return false;
        int frost = getFrost(entity);
        if (frost <= 0) return false;
        updateFrost(entity, Math.max(0, frost - amount), getFrostLimit(entity));
        return true;
    }

    public static void clearFrost(LivingEntity entity) {
        if (!entity.level().isClientSide()) updateFrost(entity, 0, getFrostLimit(entity));
    }

    private static void updateFrost(LivingEntity entity, int amount, int limit) {
        CompoundTag data = entity.getPersistentData();
        int old = data.getIntOr(FROST, 0);
        int oldLimit = Math.max(10, data.getIntOr(LIMIT, 0));
        boolean changed = old != amount || oldLimit != limit;
        int frost = Math.max(0, Math.min(limit, amount));
        if (changed) {
            data.putInt(FROST, frost);
            data.putInt(LIMIT, limit);
        }
        if (frost == 0 || old >= oldLimit && frost < limit || old < oldLimit && frost >= limit) {
            data.putInt(TIME, frost == 0 ? 0 : -1);
            data.putInt(HITS, 0);
            data.remove(FULL_DURATION);
            data.remove(FULL_PROGRESS);
            if (frost >= limit) {
                data.putInt(FULL_DURATION, BASE_FULL_FROST_TICKS);
                if (!hasSnowflake(entity)) refreshHeat(entity, data);
            }
        }
        if (changed || frost > 0 && !entity.hasEffect(VPEffects.FROST)) {
            AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null) {
                speed.removeModifier(SPEED);
                if (frost > 0) speed.addTransientModifier(new AttributeModifier(SPEED, -(double) frost / limit, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
            if (frost == 0) entity.removeEffect(VPEffects.FROST);
            else {
                MobEffectInstance effect = entity.getEffect(VPEffects.FROST);
                if (effect == null || effect.getAmplifier() != frost - 1) {
                    entity.removeEffect(VPEffects.FROST);
                    entity.addEffect(new MobEffectInstance(VPEffects.FROST, -1, frost - 1, false, false, true));
                }
            }
            if (frost >= limit) {
                entity.stopRiding();
                entity.setDeltaMovement(Vec3.ZERO);
                entity.stopUsingItem();
            }
        }
        if (changed) sync(entity);
    }

    private static boolean nearHeat(LivingEntity entity) {
        if (entity.isOnFire() || entity.isInLava()) return true;
        Level level = entity.level();
        BlockPos center = entity.blockPosition();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = -HEAT_RADIUS; x <= HEAT_RADIUS; x++) {
            for (int y = -HEAT_RADIUS; y <= HEAT_RADIUS; y++) {
                for (int z = -HEAT_RADIUS; z <= HEAT_RADIUS; z++) {
                    if (x*x + y*y + z*z > HEAT_RADIUS*HEAT_RADIUS) continue;
                    pos.set(center.getX()+x, center.getY()+y, center.getZ()+z);
                    if (!level.hasChunkAt(pos)) continue;
                    BlockState state = level.getBlockState(pos);
                    if (state.is(BlockTags.FIRE) || state.getFluidState().is(FluidTags.LAVA)
                            || state.is(HEAT_SOURCES) && (!state.hasProperty(BlockStateProperties.LIT) || state.getValue(BlockStateProperties.LIT))) return true;
                }
            }
        }
        return false;
    }

    private static boolean refreshHeat(LivingEntity entity, CompoundTag data) {
        boolean warm = nearHeat(entity);
        if (warm != data.getBooleanOr(WARM, false)) {
            data.putBoolean(WARM, warm);
            data.putInt(TIME, -1);
            data.putInt(ITEM_TIME, -1);
        }
        return warm;
    }

    private static void tickFullThaw(LivingEntity entity, CompoundTag data) {
        if (!isFullyFrozen(entity) || entity instanceof Player && data.getIntOr(LIMIT, 0) == 40) return;
        int duration = data.getIntOr(FULL_DURATION, 0);
        if (duration <= 0) duration = BASE_FULL_FROST_TICKS;
        int progress = data.getIntOr(FULL_PROGRESS, 0);
        int step = data.getBooleanOr(WARM, false) ? 2 : 1;
        if (progress >= duration - step) {
            clearFrost(entity);
        } else {
            data.putInt(FULL_PROGRESS, progress + step);
        }
    }

    public static void tick(LivingEntity entity) {
        if (entity.level().isClientSide() || !entity.isAlive()) return;
        CompoundTag data = entity.getPersistentData();
        if (data.getBooleanOr(SHATTER, false)) {
            data.remove(SHATTER);
            LivingEntity attacker = entity;
            if (data.read(SHATTER_SOURCE, net.minecraft.core.UUIDUtil.CODEC).isPresent() && entity.level() instanceof ServerLevel level && level.getEntity(data.read(SHATTER_SOURCE, net.minecraft.core.UUIDUtil.CODEC).orElseThrow()) instanceof LivingEntity source) attacker = source;
            data.remove(SHATTER_SOURCE);
            float multiplier = data.getBooleanOr(SHATTER_BOOST, false) ? 0.8F : 0.4F;
            data.remove(SHATTER_BOOST);
            VPUtil.dealParagonDamage(entity, attacker, entity.getMaxHealth() * multiplier, 0, false, false);
            if (!entity.isAlive()) {
                if (attacker instanceof Player player && player != entity) restoreSpecialAfterShatter(player);
                return;
            }
        }
        int frost = getFrost(entity);
        int items = getFrozenItemCount(entity);
        if (frost == 0 && items == 0) return;
        if (isFullyFrozen(entity)) entity.setDeltaMovement(Vec3.ZERO);
        if (entity.tickCount % 20 != 0) {
            if (frost >= 10) tickFullThaw(entity, data);
            return;
        }
        if (items > 0) {
            items = countFrozen(entity);
            updateItemCount(entity, items);
        }
        boolean snowflake = frost > 0 && hasSnowflake(entity);
        int limit = frost > 0 ? getFrostLimit(entity) : 10;
        if (frost > 0) {
            frost = Math.min(frost, limit);
            updateFrost(entity, frost, limit);
            if (entity.getAttribute(Attributes.MOVEMENT_SPEED) != null && entity.getAttribute(Attributes.MOVEMENT_SPEED).getModifier(SPEED) == null) {
                entity.getAttribute(Attributes.MOVEMENT_SPEED).addTransientModifier(new AttributeModifier(SPEED, -(double) frost / limit, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }
        if (items == 0 && (frost == 0 || snowflake)) return;
        boolean warm = refreshHeat(entity, data);
        if (items > 0 && warm) {
            int time = data.getIntOr(ITEM_TIME, 0) + 1;
            if (time >= 10) {
                if (thawRandomItem(entity) && frost > 0) {
                    frost = getFrost(entity);
                    snowflake = hasSnowflake(entity);
                    limit = getFrostLimit(entity);
                }
                time = 0;
            }
            data.putInt(ITEM_TIME, time);
        } else if (data.getIntOr(ITEM_TIME, 0) != 0) data.putInt(ITEM_TIME, 0);
        if (frost <= 0 || snowflake) return;
        if (frost >= limit) {
            tickFullThaw(entity, data);
            if (isFullyFrozen(entity) && entity instanceof ServerPlayer player) syncTo(entity, player);
            return;
        }
        int seconds = data.getIntOr(TIME, 0) + 1;
        int required = warm ? 10 : 40;
        if (seconds >= required) {
            updateFrost(entity, frost - 1, limit);
            seconds = 0;
        }
        data.putInt(TIME, seconds);
    }

    private static void playIceHit(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return;
        level.playSound(null, entity.getX(), entity.getY() + entity.getBbHeight() * 0.5, entity.getZ(),
                Blocks.ICE.defaultBlockState().getSoundType().getBreakSound(), SoundSource.PLAYERS,
                0.65F, 1.35F + entity.getRandom().nextFloat() * 0.25F);
    }

    private static void playShatter(LivingEntity entity) {
        if (!(entity.level() instanceof ServerLevel level)) return;
        double y = entity.getY() + entity.getBbHeight() * 0.5;
        level.playSound(null, entity.getX(), y, entity.getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.6F, 0.8F);
        float radius = Math.max(0.65F, Math.min(2.5F, Math.max(entity.getBbWidth(), entity.getBbHeight()) * 0.6F));
        VPUtil.spawnSphere(entity, SnowflakeParticles.SNOWFLAKE.get(), 48, radius, 0.26F);
        double horizontal = Math.max(0.25, Math.min(2.0, entity.getBbWidth() * 0.5));
        double vertical = Math.max(0.35, Math.min(2.5, entity.getBbHeight() * 0.45));
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ICE.defaultBlockState()),
                entity.getX(), y, entity.getZ(), 64, horizontal, vertical, horizontal, 0.24);
    }

    public static boolean recordHit(LivingEntity entity, DamageSource source) {
        return recordHit(entity, source.getEntity() instanceof LivingEntity living ? living : null);
    }

    public static boolean recordHit(LivingEntity entity, LivingEntity attacker) {
        if (entity.level().isClientSide() || !isFullyFrozen(entity)) return false;
        playIceHit(entity);
        if (!entity.isAlive()) return false;
        CompoundTag data = entity.getPersistentData();
        int hits = data.getIntOr(HITS, 0) + 1;
        if (hits <= 10) {
            data.putInt(HITS, hits);
            return false;
        }
        clearFrost(entity);
        data.putBoolean(SHATTER, true);
        boolean boosted = attacker instanceof Player && hasSnowflake(attacker);
        data.putBoolean(SHATTER_BOOST, boosted);
        if (boosted && attacker instanceof Player player && attacker != entity) {
            VPUtil.addRadiance(Snowflake.class, 10, player);
        }
        if (attacker != null) data.store(SHATTER_SOURCE, net.minecraft.core.UUIDUtil.CODEC, attacker.getUUID());
        else data.remove(SHATTER_SOURCE);
        playShatter(entity);
        return true;
    }

    private static void restoreSpecialAfterShatter(Player player) {
        ItemStack snowflake = VPUtil.getVestigeStack(Snowflake.class, player);
        if (snowflake == null || !(Vestige.isDoubleStellar(snowflake) || Vestige.isTripleStellar(snowflake))) return;
        for (ItemStack stack : VPUtil.getVestigeList(player)) {
            if (!(stack.getItem() instanceof Vestige vestige) || vestige.currentChargeSpecial(stack) >= vestige.specialCharges(stack)) continue;
            vestige.setCurrentChargeSpecial(vestige.currentChargeSpecial(stack) + 1, stack);
            vestige.setCdSpecialActive(Math.max(0, vestige.cdSpecialActive(stack) - vestige.specialCd(stack)), stack);
        }
    }

    public static boolean isInternalKey(String key) {
        return switch (key) {
            case HITS, TIME, ITEM_TIME, WARM, SHATTER, SHATTER_SOURCE, SHATTER_BOOST, FULL_DURATION, FULL_PROGRESS -> true;
            default -> false;
        };
    }

    public static int getRemainingThawSeconds(LivingEntity entity) {
        CompoundTag data = entity.getPersistentData();
        int duration = data.getIntOr(FULL_DURATION, 0);
        if (duration <= 0) duration = BASE_FULL_FROST_TICKS;
        int step = data.getBooleanOr(WARM, false) ? 2 : 1;
        return (int) Math.max(0L, ((long) duration - data.getIntOr(FULL_PROGRESS, 0) + 20L * step - 1) / (20L * step));
    }

    private static CompoundTag syncData(LivingEntity entity) {
        CompoundTag tag = new CompoundTag();
        tag.putInt(ITEMS, getFrozenItemCount(entity));
        tag.putInt(FROST, getFrost(entity));
        tag.putInt(LIMIT, Math.max(10, entity.getPersistentData().getIntOr(LIMIT, 0)));
        if (entity instanceof Player) {
            tag.putInt("VPFrostRemainingSeconds", isFullyFrozen(entity) ? getRemainingThawSeconds(entity) : 0);
            tag.putBoolean("VPFrostThawBlocked", isFullyFrozen(entity) && hasSnowflake(entity));
        }
        return tag;
    }

    public static void sync(LivingEntity entity) {
        if (!entity.level().isClientSide()) PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, new SendEntityNbtToClient(syncData(entity), entity.getId()));
    }

    public static void syncTo(LivingEntity entity, ServerPlayer player) {
        PacketHandler.sendToClient(new SendEntityNbtToClient(syncData(entity), entity.getId()), player);
    }
}
