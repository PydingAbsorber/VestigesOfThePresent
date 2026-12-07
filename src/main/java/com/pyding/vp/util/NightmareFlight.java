package com.pyding.vp.util;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class NightmareFlight {
    private static final String ACTIVE = "vpGhostFlight";
    private static final String OLD_GRAVITY = "vpGhostOldGravity";
    private static final String OLD_PHYSICS = "vpGhostOldPhysics";
    private static final String ANCHOR = "vpGhostAnchor";
    private static final int DURATION_MS = 13000;
    private static final double MAX_SPEED = 0.8;
    private static final int[][] EXIT_DIRECTIONS = {{1,0},{-1,0},{0,1},{0,-1},{1,1},{1,-1},{-1,1},{-1,-1}};

    private NightmareFlight() {}

    public static boolean controlsMovement(LivingEntity entity) {
        return entity instanceof Mob mob && !entity.level().isClientSide() && (entity.getPersistentData().getBooleanOr(ACTIVE, false) || entity.getPersistentData().getBooleanOr("VPWinterAstral", false) || com.pyding.vp.entity.winter.WinterAttackGoal.controlledFlight(mob));
    }

    public static void tick(Monster mob, int reachInterval) {
        if (!(mob.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) || mob.getPersistentData().read("VPWinterDefense", net.minecraft.core.UUIDUtil.CODEC).isPresent()) return;
        CompoundTag data = mob.getPersistentData();
        long now = System.currentTimeMillis();
        LivingEntity target = mob.getTarget();
        boolean valid = target instanceof Player && target.isAlive() && !target.isSpectator() && target.level() == mob.level() && mob.distanceToSqr(target) <= 45 * 45;
        if (data.getBooleanOr(ACTIVE, false)) {
            mob.noPhysics = true;
            mob.setNoGravity(true);
            mob.setDeltaMovement(Vec3.ZERO);
            mob.resetFallDistance();
            if (FreezeMechanics.isFullyFrozen(mob)) return;
            if (!valid || data.getLongOr("VPGhost", 0L) <= now) {
                data.putLong("VPGhost", 0L);
                if (mob.tickCount % 20 == 0) finish(mob);
                return;
            }
            if (canReach(mob, target)) {
                mob.doHurtTarget(serverLevel, target);
                data.putLong("VPGhost", 0L);
                finish(mob);
                return;
            }
            Vec3 delta = target.position().subtract(mob.position());
            double distance = delta.length();
            if (distance < 1.0E-6) return;
            Vec3 next = mob.position().add(delta.scale(Math.min(MAX_SPEED, distance) / distance));
            if (!available(mob, mob.getBoundingBox().move(next.subtract(mob.position())))) {
                data.putLong("VPGhost", 0L);
                finish(mob);
                return;
            }
            moveAstral(mob, next, delta);
            if (canReach(mob, target)) {
                mob.doHurtTarget(serverLevel, target);
                data.putLong("VPGhost", 0L);
                finish(mob);
            }
            return;
        }
        if (FreezeMechanics.isFullyFrozen(mob)) return;
        if (!valid) {
            if (data.getIntOr("VPReach", 0) != 0) data.putInt("VPReach", 0);
            if (data.getLongOr("VPGhost", 0L) != 0) {
                data.putLong("VPGhost", 0L);
                VPUtil.syncEntity(mob);
            }
            return;
        }
        if (data.getLongOr("VPGhost", 0L) > now) {
            begin(mob, now);
            return;
        }
        if (mob.tickCount % reachInterval != 0) return;
        if (mob.isWithinMeleeAttackRange(target) && mob.hasLineOfSight(target)) {
            data.putInt("VPReach", 0);
            return;
        }
        int reach = data.getIntOr("VPReach", 0) + 1;
        data.putInt("VPReach", reach);
        if (reach >= 13) begin(mob, now);
    }

    private static boolean canReach(Monster mob, LivingEntity target) {
        return mob.isWithinMeleeAttackRange(target) && (mob.distanceToSqr(target) <= 1.0 || mob.hasLineOfSight(target));
    }

    private static void begin(Monster mob, long now) {
        CompoundTag data = mob.getPersistentData();
        data.putBoolean(OLD_GRAVITY, mob.isNoGravity());
        data.putBoolean(OLD_PHYSICS, mob.noPhysics);
        data.putDouble(ANCHOR + "X", mob.getX());
        data.putDouble(ANCHOR + "Y", mob.getY());
        data.putDouble(ANCHOR + "Z", mob.getZ());
        data.putBoolean(ACTIVE, true);
        data.putInt("VPReach", 0);
        data.putLong("VPGhost", now + DURATION_MS);
        mob.stopRiding();
        mob.getNavigation().stop();
        mob.noPhysics = true;
        mob.setNoGravity(true);
        mob.setDeltaMovement(Vec3.ZERO);
        VPUtil.syncEntity(mob);
    }

    public static void moveAstral(Mob mob, Vec3 next, Vec3 delta) {
        mob.getNavigation().stop();
        mob.setPos(next);
        mob.setOnGround(false);
        mob.setDeltaMovement(Vec3.ZERO);
        mob.resetFallDistance();
        float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
        mob.setYRot(yaw);
        mob.setYBodyRot(yaw);
        mob.setYHeadRot(yaw);
    }

    public static boolean available(Mob mob, AABB box) {
        BlockPos min = BlockPos.containing(box.minX, box.minY, box.minZ);
        BlockPos max = BlockPos.containing(box.maxX, box.maxY, box.maxZ);
        return mob.level().isInWorldBounds(min) && mob.level().isInWorldBounds(max)
                && mob.level().getWorldBorder().isWithinBounds(box) && mob.level().hasChunksAt(min, max);
    }

    public static boolean free(Mob mob, Vec3 pos) {
        AABB box = mob.getBoundingBox().move(pos.subtract(mob.position()));
        return available(mob, box) && !mob.level().getBlockCollisions(mob, box.deflate(0.001)).iterator().hasNext();
    }

    private static Vec3 exitPosition(Monster mob) {
        Vec3 origin = mob.position();
        if (free(mob, origin)) return origin;
        for (int radius = 1; radius <= 4; radius++) {
            Vec3 up = origin.add(0, radius, 0);
            if (free(mob, up)) return up;
            Vec3 down = origin.add(0, -radius, 0);
            if (free(mob, down)) return down;
            for (int[] direction : EXIT_DIRECTIONS) {
                Vec3 candidate = origin.add(direction[0] * radius, 0, direction[1] * radius);
                if (free(mob, candidate)) return candidate;
                if (free(mob, candidate.add(0, radius, 0))) return candidate.add(0, radius, 0);
                if (free(mob, candidate.add(0, -radius, 0))) return candidate.add(0, -radius, 0);
            }
        }
        CompoundTag data = mob.getPersistentData();
        Vec3 anchor = new Vec3(data.getDoubleOr(ANCHOR + "X", 0D), data.getDoubleOr(ANCHOR + "Y", 0D), data.getDoubleOr(ANCHOR + "Z", 0D));
        return free(mob, anchor) ? anchor : null;
    }

    private static void finish(Monster mob) {
        CompoundTag data = mob.getPersistentData();
        Vec3 exit = exitPosition(mob);
        if (exit == null) return;
        if (!exit.equals(mob.position())) mob.setPos(exit);
        mob.noPhysics = data.getBooleanOr(OLD_PHYSICS, false);
        mob.setNoGravity(data.getBooleanOr(OLD_GRAVITY, false));
        mob.setDeltaMovement(Vec3.ZERO);
        mob.resetFallDistance();
        data.remove(ACTIVE);
        data.remove(OLD_GRAVITY);
        data.remove(OLD_PHYSICS);
        data.remove(ANCHOR + "X");
        data.remove(ANCHOR + "Y");
        data.remove(ANCHOR + "Z");
        data.putLong("VPGhost", 0L);
        data.putInt("VPReach", 0);
        VPUtil.syncEntity(mob);
    }
}
