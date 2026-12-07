package com.pyding.vp.util;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.schedule.Activity;

import java.lang.ref.WeakReference;
import java.util.Map;
import java.util.WeakHashMap;

public final class SoulGuardianAggro {
    private static final double RANGE = 15.0;
    private static final double RETALIATION_RANGE = 32.0;
    private static final int PASSIVE_TICKS = 40;
    private static final int RETALIATION_TICKS = 200;
    private static final Map<Mob, Threat> THREATS = new WeakHashMap<>();

    private record Threat(WeakReference<LivingEntity> guardian, long until, long retaliationUntil) {}

    private SoulGuardianAggro() {}

    public static boolean canEngage(LivingEntity enemy, LivingEntity guardian) {
        return enemy instanceof Mob mob && enemy != guardian && guardian != null && !enemy.level().isClientSide
                && !mob.isNoAi() && !SoulGuardian.owned(enemy) && SoulGuardian.owned(guardian)
                && (enemy instanceof Enemy || enemy instanceof NeutralMob neutral && neutral.isAngry() || mob.isAggressive())
                && enemy.isAlive() && !enemy.isRemoved() && guardian.isAlive() && !guardian.isRemoved()
                && !guardian.isInvulnerable() && !guardian.isSpectator() && guardian.level() == enemy.level()
                && !enemy.isAlliedTo(guardian) && !guardian.isAlliedTo(enemy)
                && enemy.level().getWorldBorder().isWithinBounds(guardian.getBoundingBox());
    }

    public static LivingEntity target(Mob enemy) {
        if (enemy.level().isClientSide) return null;
        Threat threat = THREATS.get(enemy);
        if (threat == null) return null;
        LivingEntity guardian = threat.guardian().get();
        if (threat.until() <= enemy.level().getGameTime() || !canEngage(enemy, guardian)
                || enemy.distanceToSqr(guardian) > RETALIATION_RANGE * RETALIATION_RANGE) return null;
        return guardian;
    }

    public static void notice(LivingEntity guardian) {
        if (!(guardian.level() instanceof ServerLevel level) || guardian.tickCount % 10 != 0 || !SoulGuardian.owned(guardian)) return;
        for (Mob enemy : level.getEntitiesOfClass(Mob.class, guardian.getBoundingBox().inflate(RANGE), candidate ->
                canEngage(candidate, guardian) && candidate.distanceToSqr(guardian) <= RANGE * RANGE)) {
            if (enemy instanceof Warden || enemy.hasLineOfSight(guardian)) provoke(enemy, guardian, false);
        }
    }

    public static void attacked(LivingEntity guardian, LivingEntity victim) {
        if (victim instanceof Mob enemy && canEngage(enemy, guardian)
                && enemy.distanceToSqr(guardian) <= RETALIATION_RANGE * RETALIATION_RANGE) provoke(enemy, guardian, true);
    }

    private static void provoke(Mob enemy, LivingEntity guardian, boolean retaliation) {
        long now = enemy.level().getGameTime();
        LivingEntity previous = target(enemy);
        Threat old = THREATS.get(enemy);
        if (!retaliation) {
            if (previous != null && previous != guardian && (old.retaliationUntil() > now || enemy.distanceToSqr(previous) <= enemy.distanceToSqr(guardian))) return;
            if (previous == null && !(enemy instanceof EnderDragon)) {
                LivingEntity current = enemy.getTarget();
                if (current != null && current != guardian && current.isAlive() && !current.isRemoved()
                        && (enemy.getLastHurtByMob() == current && enemy.tickCount - enemy.getLastHurtByMobTimestamp() <= RETALIATION_TICKS
                        || enemy.distanceToSqr(current) <= enemy.distanceToSqr(guardian))) return;
            }
        }
        long retaliationUntil = retaliation ? now + RETALIATION_TICKS : previous == guardian && old != null ? old.retaliationUntil() : 0L;
        long until = Math.max(now + PASSIVE_TICKS, retaliationUntil);
        THREATS.put(enemy, new Threat(new WeakReference<>(guardian), until, retaliationUntil));
        if (previous != guardian) {
            if (!(enemy instanceof Warden) && !(enemy instanceof EnderDragon)) enemy.setTarget(guardian);
            apply(enemy, guardian);
        }
    }

    public static void tick(Mob enemy) {
        if (enemy.level().isClientSide || !THREATS.containsKey(enemy)) return;
        LivingEntity guardian = target(enemy);
        if (guardian == null) {
            Threat old = THREATS.remove(enemy);
            LivingEntity previous = old.guardian().get();
            if (previous != null && (!SoulGuardian.owned(previous) || previous.isRemoved() || !previous.isAlive() || previous.level() != enemy.level())) {
                if (enemy instanceof Warden warden) {
                    warden.clearAnger(previous);
                    if (warden.getTarget() == previous) warden.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
                } else if (enemy.getTarget() == previous) enemy.setTarget(null);
                if (enemy.getBrain().checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED)
                        && enemy.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) == previous)
                    enemy.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
            }
            return;
        }
        apply(enemy, guardian);
    }

    private static void apply(Mob enemy, LivingEntity guardian) {
        if (enemy instanceof Warden warden) {
            if (warden.hasPose(Pose.EMERGING) || warden.hasPose(Pose.DIGGING)) return;
            if (warden.getTarget() != guardian) {
                warden.increaseAngerAt(guardian, 150, false);
                warden.setAttackTarget(guardian);
            } else if (!warden.getAngerLevel().isAngry()) warden.increaseAngerAt(guardian, 150, false);
            warden.getBrain().eraseMemory(MemoryModuleType.ROAR_TARGET);
            warden.getBrain().setActiveActivityIfPossible(Activity.FIGHT);
        } else if (enemy instanceof EnderDragon dragon) {
            var phase = dragon.getPhaseManager().getCurrentPhase().getPhase();
            if (phase == EnderDragonPhase.HOLDING_PATTERN || phase == EnderDragonPhase.STRAFE_PLAYER
                    || phase == EnderDragonPhase.HOVERING || phase == EnderDragonPhase.CHARGING_PLAYER) {
                if (phase != EnderDragonPhase.CHARGING_PLAYER) dragon.getPhaseManager().setPhase(EnderDragonPhase.CHARGING_PLAYER);
                dragon.getPhaseManager().getPhase(EnderDragonPhase.CHARGING_PLAYER).setTarget(guardian.position().add(0, guardian.getBbHeight() * 0.5, 0));
            }
        } else {
            if (enemy instanceof WitherBoss wither) {
                for (int head = 0; head < 3; head++) if (wither.getAlternativeTarget(head) != guardian.getId()) wither.setAlternativeTarget(head, guardian.getId());
            }
            var brain = enemy.getBrain();
            if (brain.checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED)
                    && brain.getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) != guardian) {
                brain.setMemory(MemoryModuleType.ATTACK_TARGET, guardian);
                brain.setActiveActivityIfPossible(Activity.FIGHT);
            }
        }
    }
}
