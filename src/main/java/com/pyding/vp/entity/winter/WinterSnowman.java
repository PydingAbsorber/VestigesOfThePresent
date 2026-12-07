package com.pyding.vp.entity.winter;

import com.pyding.vp.effects.SnowflakeParticles;
import com.pyding.vp.entity.ModEntities;
import com.pyding.vp.util.FreezeMechanics;
import com.pyding.vp.util.VPUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.EventHooks;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class WinterSnowman extends SnowGolem {
    private static final int WAVES = WinterRules.WAVES;
    private static final int MAX_WAVE_TICKS = 6000;
    private static final int MAX_COLD = 100;
    private static final int COLD_LOSS = 5;
    private static final int FLAKE_COLD = 50;
    private static final int FROST_COLD = 12;
    private static final int MAX_FLAKES = 1;
    private static final int FLAKE_INTERVAL = 200;
    private static final int LOST_TICKS = 400;
    private static final float FLAKE_HEAL = 12.5F;
    private static final int FLAKE_SHIELD = 10;
    private static final float STARVATION_DAMAGE = 12F;

    private final Set<UUID> aliveMobs = new HashSet<>();
    private final Set<UUID> flakes = new HashSet<>();
    private final Map<UUID, Integer> missingMobs = new HashMap<>();
    private final ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), Component.translatable("vp.winter.defense"), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
    private final ServerBossEvent coldBar = new ServerBossEvent(UUID.randomUUID(), Component.translatable("vp.winter.cold", MAX_COLD), BossEvent.BossBarColor.WHITE, BossEvent.BossBarOverlay.PROGRESS);
    private int wave, waveTarget, spawned, icySpawned, bossSlots, waveTicks, breakTicks, emptyTicks, idleTicks;
    private int cold = MAX_COLD, flakeTicks, replacements;
    private boolean finished;

    public WinterSnowman(EntityType<? extends SnowGolem> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        setHealth(getMaxHealth());
    }

    public static AttributeSupplier.Builder createAttributes() {
        return SnowGolem.createAttributes().add(Attributes.MAX_HEALTH, 500).add(Attributes.ARMOR, 10).add(Attributes.SCALE, 1.25).add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(2, new RandomLookAroundGoal(this));
    }

    public boolean defending() { return wave > 0 && !finished; }
    public boolean owns(UUID uuid) { return defending() && aliveMobs.contains(uuid); }

    public void absorbFrost(int amount) {
        if (!level().isClientSide() && defending() && isAlive() && amount > 0)
            cold = (int)Math.min(MAX_COLD, cold + (long)amount * FROST_COLD);
    }

    public boolean ownsColdFlake(UUID uuid) { return defending() && isAlive() && flakes.contains(uuid); }

    public void unregisterColdFlake(UUID uuid) { flakes.remove(uuid); }

    public void collectColdFlake(WinterColdFlake flake, ServerPlayer player) {
        if (!(level() instanceof ServerLevel level) || flake == null || flake.isRemoved() || !defending() || !isAlive()
                || !getUUID().equals(flake.getOwnerUUID())) return;
        if (!flakes.remove(flake.getUUID())) return;
        cold = Math.min(MAX_COLD, cold + FLAKE_COLD);
        heal(FLAKE_HEAL);
        VPUtil.addShield(this, FLAKE_SHIELD, true);
        level.sendParticles(ParticleTypes.HEART, getX(), getY() + 1, getZ(), 5, 0.4, 0.4, 0.4, 0.02);
        level.playSound(null, this, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 0.65F, 1.5F);
        flake.discard();
    }

    private boolean spawnColdFlake(ServerLevel level) {
        if (!flakes.isEmpty()) return false;
        WinterColdFlake flake = ModEntities.WINTER_COLD_FLAKE.get().create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
        if (flake == null) return false;
        flake.setOwner(getUUID());
        for (int i = 0; i < 12; i++) {
            BlockPos pos = WinterEvent.surface(level, blockPosition(), random, 4, 12);
            if (pos == null) continue;
            flake.snapTo(pos.getX() + 0.5, pos.getY() + 0.12, pos.getZ() + 0.5, level.getRandom().nextFloat() * 360F, 0);
            var box = flake.getBoundingBox();
            if (level.getBlockCollisions(flake, box).iterator().hasNext() || level.containsAnyLiquid(box)) continue;
            flakes.add(flake.getUUID());
            if (level.addFreshEntity(flake)) return true;
            flakes.remove(flake.getUUID());
            return false;
        }
        return false;
    }

    private void tickCold(ServerLevel level) {
        if (tickCount % 20 == 0) flakes.removeIf(id -> !(level.getEntity(id) instanceof WinterColdFlake alive)
                || alive.isRemoved() || !getUUID().equals(alive.getOwnerUUID()));
        if (flakeTicks < FLAKE_INTERVAL) flakeTicks++;
        if (flakeTicks >= FLAKE_INTERVAL && flakes.size() < MAX_FLAKES && tickCount % 20 == 0 && spawnColdFlake(level)) flakeTicks = 0;
        if (tickCount % 20 == 0) {
            cold = Math.max(0, cold - COLD_LOSS);
            if (cold == 0) {
                if (getHealth() > STARVATION_DAMAGE) setHealth(getHealth() - STARVATION_DAMAGE);
                else {
                    setHealth(0);
                    die(damageSources().starve());
                }
            }
            coldBar.setName(Component.translatable("vp.winter.cold", cold));
            coldBar.setProgress(cold / (float)MAX_COLD);
        }
    }

    private void recoverMissing(ServerLevel level) {
        var it = aliveMobs.iterator();
        while (it.hasNext()) {
            UUID id = it.next();
            Entity entity = level.getEntity(id);
            boolean missing = !(entity instanceof Mob mob) || !mob.isAlive() || mob.distanceToSqr(this) > 32 * 32
                    || mob.getY() < getY() - 12 || mob.getY() > getY() + 20
                    || !WinterAstral.active(mob) && !FreezeMechanics.isFullyFrozen(mob) && !com.pyding.vp.util.NightmareFlight.free(mob, mob.position());
            if (!missing) {
                missingMobs.remove(id);
                continue;
            }
            if (missingMobs.merge(id, 20, Integer::sum) < LOST_TICKS) continue;
            it.remove();
            missingMobs.remove(id);
            replacements++;
            if (entity instanceof Mob mob && mob.getPersistentData().read(WinterEvent.OWNER, net.minecraft.core.UUIDUtil.CODEC).isPresent()
                    && getUUID().equals(mob.getPersistentData().read(WinterEvent.OWNER, net.minecraft.core.UUIDUtil.CODEC).orElseThrow())) mob.discard();
        }
    }

    @Override public boolean isPushable() { return !defending() && super.isPushable(); }
    @Override public boolean canBeLeashed() { return false; }
    @Override public boolean readyForShearing() { return false; }
    @Override public boolean canUsePortal(boolean allowPassengers) { return false; }
    @Override public boolean isSensitiveToWater() { return false; }
    @Override public boolean canFreeze() { return false; }

    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return FreezeMechanics.isIceDamage(source) || super.isInvulnerableTo(level, source);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(Items.CARROT) && !stack.is(Items.GOLDEN_CARROT)) return InteractionResult.PASS;
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        if (defending() || finished || !WinterEvent.active() || player.isSpectator()) return InteractionResult.CONSUME;
        ServerLevel level = (ServerLevel) level();
        if (level.getDifficulty() == Difficulty.PEACEFUL || !level.getEntitiesOfClass(WinterSnowman.class, getBoundingBox().inflate(48), s -> s != this && s.defending()).isEmpty()) {
            player.sendOverlayMessage(Component.translatable("vp.winter.unavailable"));
            return InteractionResult.CONSUME;
        }
        if (player instanceof ServerPlayer serverPlayer) VPUtil.initMonstersAndBosses(serverPlayer);
        if (stack.is(Items.GOLDEN_CARROT)) {
            VPUtil.addShield(this, 400, true);
            VPUtil.addOverShield(this, 100, false);
        }
        if (!player.getAbilities().instabuild) stack.shrink(1);
        cold = MAX_COLD;
        flakeTicks = 0;
        wave = 1;
        waveTarget = WinterRules.waveSize(wave);
        rollBossSlots();
        breakTicks = 60;
        level.playSound(null, this, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 1, 1);
        return InteractionResult.CONSUME;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) return;
        if (finished) {
            discard();
            return;
        }
        if (!isAlive()) return;
        if (tickCount % 20 == 0) {
            if (getHealth() < getMaxHealth() && WinterEvent.snowing(level, blockPosition())) heal(1F);
            if (getTicksFrozen() > 0) setTicksFrozen(0);
            if (FreezeMechanics.getFrost(this) > 0) FreezeMechanics.clearFrost(this);
        }
        if (!defending()) {
            if (++idleTicks >= 24000 || tickCount % 200 == 0 && !WinterEvent.active()) discard();
            return;
        }
        if (tickCount % 20 == 0) {
            var players = level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(WinterEvent.RADIUS), p -> p.isAlive() && !p.isSpectator());
            for (ServerPlayer p : Set.copyOf(bar.getPlayers())) if (!players.contains(p)) {
                bar.removePlayer(p);
                coldBar.removePlayer(p);
            }
            for (ServerPlayer p : players) {
                bar.addPlayer(p);
                coldBar.addPlayer(p);
            }
            bar.setName(Component.translatable("vp.winter.wave", wave, WAVES, aliveMobs.size() + replacements + Math.max(0, waveSize() - spawned)));
            bar.setProgress(Math.max(0, Math.min(1, getHealth() / getMaxHealth())));
            emptyTicks = players.isEmpty() ? emptyTicks + 20 : 0;
            if (emptyTicks >= 2400 || !WinterEvent.active() || level.getDifficulty() == Difficulty.PEACEFUL) {
                abort();
                return;
            }
        }
        if (bar.getPlayers().isEmpty()) return;
        tickCold(level);
        if (!isAlive() || finished) return;
        if (breakTicks > 0) {
            breakTicks--;
            return;
        }
        if (++waveTicks > MAX_WAVE_TICKS) {
            abort();
            return;
        }
        if (tickCount % 20 == 0) recoverMissing(level);
        if (waveTicks == 400) {
            for (UUID id : aliveMobs) if (level.getEntity(id) instanceof Mob mob) highlightMob(mob);
        }
        if ((spawned < waveSize() || replacements > 0) && tickCount % 10 == 0) {
            for (int i = 0; i < 2 && (spawned < waveSize() || replacements > 0); i++) if (!spawnMonster(level, replacements > 0)) break;
        }
        if (spawned == waveSize() && aliveMobs.isEmpty() && replacements == 0) {
            if (wave == WAVES) {
                succeed(level);
                return;
            }
            wave++;
            waveTarget = WinterRules.waveSize(wave);
            spawned = icySpawned = waveTicks = 0;
            rollBossSlots();
            breakTicks = 100;
            level.playSound(null, this, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 1, 1);
        }
    }

    private int waveSize() { return waveTarget > 0 ? waveTarget : WinterRules.waveSize(wave); }

    public boolean shouldHighlightWave() { return defending() && waveTicks >= 400; }

    public void highlightMob(Mob mob) {
        if (shouldHighlightWave() && !mob.isCurrentlyGlowing()) {
            if (!mob.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, MAX_WAVE_TICKS, 0, false, false)))
                mob.setGlowingTag(true);
        }
    }

    private void rollBossSlots() {
        bossSlots = 0;
        for (int i = 0; i < waveSize(); i++) if (random.nextInt(200) == 0) bossSlots++;
    }

    private boolean spawnMonster(ServerLevel level, boolean replacement) {
        boolean wantIce = replacement ? random.nextBoolean() : WinterRules.preferIce(wave, waveSize(), spawned, icySpawned);
        boolean boss = !replacement && spawned < bossSlots;
        EntityType<?> type = WinterEvent.choose(random, wantIce, boss);
        if (type == null) return false;
        Mob mob = null;
        try {
            if (!(type.create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT) instanceof Mob created)) return false;
            mob = created;
            for (int i = 0; i < 8; i++) {
                BlockPos pos = WinterEvent.surface(level, blockPosition(), random, 9, 19);
                if (pos == null || !WinterEvent.place(level, mob, pos)) continue;
                EventHooks.finalizeMobSpawn(mob, level, level.getCurrentDifficultyAt(pos), EntitySpawnReason.EVENT, null);
                if (mob.isSpawnCancelled()) return false;
                mob.ejectPassengers();
                if (mob.isPassenger()) mob.stopRiding();
                if (!WinterEvent.place(level, mob, pos)) return false;
                if (mob instanceof net.minecraft.world.entity.monster.piglin.AbstractPiglin piglin) piglin.setImmuneToZombification(true);
                if (mob instanceof net.minecraft.world.entity.monster.hoglin.Hoglin hoglin) hoglin.setImmuneToZombification(true);
                WinterRole.assign(mob, wave, WinterEvent.isIce(type), boss);
                mob.getPersistentData().store(WinterEvent.OWNER, net.minecraft.core.UUIDUtil.CODEC, getUUID());
                mob.getPersistentData().putLong(WinterEvent.EXPIRY, level.getGameTime() + MAX_WAVE_TICKS + 2400L);
                mob.setPersistenceRequired();
                aliveMobs.add(mob.getUUID());
                if (!level.addFreshEntity(mob)) {
                    aliveMobs.remove(mob.getUUID());
                    return false;
                }
                mob.setTarget(this);
                highlightMob(mob);
                if (replacement) replacements--;
                else {
                    spawned++;
                    if (WinterEvent.isIce(type)) icySpawned++;
                }
                return true;
            }
        } catch (RuntimeException | LinkageError e) {
            if (mob != null) {
                aliveMobs.remove(mob.getUUID());
                if (mob.isAddedToLevel() && !mob.isRemoved()) mob.discard();
            }
            com.pyding.vp.VestigesOfThePresent.LOGGER.debug("Winter wave skipped incompatible mob {}: {}", type, e.toString());
        }
        return false;
    }

    public void monsterDied(UUID uuid) {
        aliveMobs.remove(uuid);
        missingMobs.remove(uuid);
    }

    private void cleanMobs() {
        if (level() instanceof ServerLevel level) {
            for (UUID uuid : aliveMobs) {
                Entity entity = level.getEntity(uuid);
                if (entity != null && entity.getPersistentData().read(WinterEvent.OWNER, net.minecraft.core.UUIDUtil.CODEC).isPresent()
                        && entity.getPersistentData().read(WinterEvent.OWNER, net.minecraft.core.UUIDUtil.CODEC).orElseThrow().equals(getUUID())) entity.discard();
            }
            for (UUID uuid : Set.copyOf(flakes)) {
                Entity entity = level.getEntity(uuid);
                if (entity instanceof WinterColdFlake flake) flake.discard();
            }
        }
        aliveMobs.clear();
        missingMobs.clear();
        flakes.clear();
        replacements = 0;
        bar.removeAllPlayers();
        coldBar.removeAllPlayers();
    }

    private void announceResult(String key) {
        if (level() instanceof ServerLevel level) {
            for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(WinterEvent.RADIUS), p -> !p.isSpectator())) {
                p.sendSystemMessage(Component.translatable(key));
            }
        }
    }

    private void abort() {
        finished = true;
        cleanMobs();
        announceResult("vp.winter.failed");
        discard();
    }

    public void explodeOnDeath() {
        if (finished || !(level() instanceof ServerLevel level)) return;
        boolean wasDefending = defending();
        finished = true;
        level.sendParticles(SnowflakeParticles.SNOWFLAKE.get(), getX(), getY() + 1, getZ(), 220, 3, 2, 3, 0.35);
        level.playSound(null, this, SoundEvents.GLASS_BREAK, SoundSource.HOSTILE, 2, 0.7F);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(8), e -> e != this && e.isAlive() && e.distanceToSqr(this) <= 64)) {
            com.pyding.vp.util.VPUtil.hurtOnServer(target, damageSources().freeze(), 100);
        }
        cleanMobs();
        if (wasDefending) announceResult("vp.winter.failed");
    }

    private void succeed(ServerLevel level) {
        WinterGift gift = ModEntities.WINTER_GIFT.get().create(level, net.minecraft.world.entity.EntitySpawnReason.EVENT);
        if (gift == null) {
            abort();
            return;
        }
        gift.setPos(getX(), getY(), getZ());
        gift.randomize();
        if (!level.addFreshEntity(gift)) {
            abort();
            return;
        }
        finished = true;
        cleanMobs();
        level.sendParticles(ParticleTypes.HEART, getX(), getY() + 1, getZ(), 70, 2, 1.5, 2, 0.1);
        level.playSound(null, this, SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 1, 1);
        announceResult("vp.winter.success");
        discard();
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide()) {
            bar.removeAllPlayers();
            coldBar.removeAllPlayers();
        }
        if (!level().isClientSide() && reason.shouldDestroy() && !finished) cleanMobs();
        super.remove(reason);
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Wave", wave);
        tag.putInt("WaveTarget", waveTarget);
        tag.putInt("Spawned", spawned);
        tag.putInt("IcySpawned", icySpawned);
        tag.putInt("BossSlots", bossSlots);
        tag.putInt("WaveTicks", waveTicks);
        tag.putInt("BreakTicks", breakTicks);
        tag.putInt("EmptyTicks", emptyTicks);
        tag.putInt("IdleTicks", idleTicks);
        tag.putBoolean("Finished", finished);
        tag.putInt("Cold", cold);
        tag.putInt("FlakeTicks", flakeTicks);
        tag.putInt("Replacements", replacements);
        var flakeIds = tag.list("ColdFlakes", net.minecraft.core.UUIDUtil.CODEC);
        for (UUID uuid : flakes) flakeIds.add(uuid);
        var mobs = tag.list("WaveMobs", net.minecraft.core.UUIDUtil.CODEC);
        for (UUID uuid : aliveMobs) mobs.add(uuid);
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput tag) {
        super.readAdditionalSaveData(tag);
        float oldMax = getMaxHealth();
        if (getAttribute(Attributes.MAX_HEALTH) != null && getAttribute(Attributes.MAX_HEALTH).getBaseValue() != 500D) {
            float ratio = oldMax > 0 ? getHealth() / oldMax : 1F;
            getAttribute(Attributes.MAX_HEALTH).setBaseValue(500D);
            setHealth(getMaxHealth() * ratio);
        }
        wave = Math.max(0, Math.min(WAVES, tag.getIntOr("Wave", 0)));
        waveTarget = wave == 0 ? 0 : tag.keySet().contains("WaveTarget") ? Math.max(1, Math.min(44, tag.getIntOr("WaveTarget", 0))) : 8 + (wave - 1) * 4;
        spawned = Math.max(0, Math.min(waveSize(), tag.getIntOr("Spawned", 0)));
        icySpawned = tag.getIntOr("IcySpawned", 0);
        bossSlots = Math.max(0, Math.min(waveSize(), tag.getIntOr("BossSlots", 0)));
        waveTicks = tag.getIntOr("WaveTicks", 0);
        breakTicks = tag.getIntOr("BreakTicks", 0);
        emptyTicks = tag.getIntOr("EmptyTicks", 0);
        idleTicks = tag.getIntOr("IdleTicks", 0);
        finished = tag.getBooleanOr("Finished", false);
        cold = tag.keySet().contains("Cold") ? Math.max(0, Math.min(MAX_COLD, tag.getIntOr("Cold", 0))) : MAX_COLD;
        flakeTicks = Math.max(0, Math.min(FLAKE_INTERVAL, tag.getIntOr("FlakeTicks", 0)));
        replacements = Math.max(0, Math.min(spawned, tag.getIntOr("Replacements", 0)));
        missingMobs.clear();
        aliveMobs.clear();
        for (UUID mob : tag.listOrEmpty("WaveMobs", net.minecraft.core.UUIDUtil.CODEC)) if (aliveMobs.size() < 44) aliveMobs.add(mob);
        flakes.clear();
        for (UUID flake : tag.listOrEmpty("ColdFlakes", net.minecraft.core.UUIDUtil.CODEC)) if (flakes.size() < MAX_FLAKES) flakes.add(flake);
    }
}
