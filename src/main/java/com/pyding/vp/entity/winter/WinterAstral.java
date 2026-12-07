package com.pyding.vp.entity.winter;

import com.pyding.vp.entity.castle.CastleBarrier;
import com.pyding.vp.network.packets.SendEntityNbtToClient;
import com.pyding.vp.util.FreezeMechanics;
import com.pyding.vp.util.NightmareFlight;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

public final class WinterAstral {
    public static final String ACTIVE = "VPWinterAstral";
    private static final String GRAVITY = "VPWinterAstralGravity", PHYSICS = "VPWinterAstralPhysics", UNTIL = "VPWinterAstralUntil", SAFE = "VPWinterAstralSafe";
    public static final int DURATION = 40;
    private static final double SPEED = 0.9;
    private WinterAstral() {}

    public static boolean active(Mob mob) { return mob.getPersistentData().getBooleanOr(ACTIVE, false); }

    public static boolean start(Mob mob) {
        if (active(mob) || FreezeMechanics.isFullyFrozen(mob)) return false;
        if (CastleBarrier.blocks(CastleBarrier.nearby(mob.level(), mob.getBoundingBox()), mob.getBoundingBox())) return false;
        CompoundTag tag = mob.getPersistentData();
        tag.putBoolean(GRAVITY, mob.isNoGravity());
        tag.putBoolean(PHYSICS, mob.noPhysics);
        tag.putLong(UNTIL, mob.level().getGameTime() + DURATION);
        saveSafe(tag, mob.position());
        tag.putBoolean(ACTIVE, true);
        mob.stopRiding();
        mob.getNavigation().stop();
        mob.noPhysics = true;
        mob.setNoGravity(true);
        mob.setDeltaMovement(Vec3.ZERO);
        sync(mob);
        return true;
    }

    public static void tick(Mob mob, WinterSnowman target) {
        if (!(mob.level() instanceof net.minecraft.server.level.ServerLevel serverLevel)) return;
        CompoundTag tag = mob.getPersistentData();
        if (target == null || !target.isAlive() || FreezeMechanics.isFullyFrozen(mob) || mob.level().getGameTime() >= tag.getLongOr(UNTIL, 0L)) { finish(mob); return; }
        mob.noPhysics = true;
        mob.setNoGravity(true);
        Vec3 delta = target.position().add(0, target.getBbHeight() * 0.45, 0).subtract(mob.position().add(0, mob.getBbHeight() * 0.45, 0));
        double distance = delta.length();
        if (mob.getBoundingBox().inflate(0.35).intersects(target.getBoundingBox()) || mob.isWithinMeleeAttackRange(target)) {
            var reach = mob.getBoundingBox().minmax(target.getBoundingBox());
            if (!CastleBarrier.blocks(CastleBarrier.nearby(mob.level(), reach), reach)) {
                if (mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) != null && mob.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE) > 0) mob.doHurtTarget(serverLevel, target);
                else target.hurtServer(serverLevel, mob.damageSources().mobAttack(mob), 4);
            }
            finish(mob);
            return;
        }
        if (distance < 0.1) { finish(mob); return; }
        Vec3 step = delta.scale(Math.min(SPEED, distance) / distance);
        var swept = mob.getBoundingBox().expandTowards(step);
        var castles = CastleBarrier.nearby(mob.level(), swept);
        if (!NightmareFlight.available(mob, swept) || CastleBarrier.blocks(castles, swept)) { finish(mob); return; }
        NightmareFlight.moveAstral(mob, mob.position().add(step), delta);
        if (NightmareFlight.free(mob, mob.position())) saveSafe(tag, mob.position());
    }

    private static void saveSafe(CompoundTag tag, Vec3 pos) {
        tag.putDouble(SAFE + "X", pos.x); tag.putDouble(SAFE + "Y", pos.y); tag.putDouble(SAFE + "Z", pos.z);
    }

    private static boolean safe(Mob mob, Vec3 pos) {
        if (!NightmareFlight.free(mob, pos)) return false;
        var box = mob.getBoundingBox().expandTowards(pos.subtract(mob.position()));
        return !CastleBarrier.blocks(CastleBarrier.nearby(mob.level(), box), box);
    }

    public static void finish(Mob mob) {
        if (!active(mob)) return;
        CompoundTag tag = mob.getPersistentData();
        Vec3 pos = mob.position();
        if (!safe(mob, pos)) {
            Vec3 previous = new Vec3(tag.getDoubleOr(SAFE + "X", 0D), tag.getDoubleOr(SAFE + "Y", 0D), tag.getDoubleOr(SAFE + "Z", 0D));
            if (safe(mob, previous)) mob.setPos(previous);
            else {
                boolean found = false;
                for (int radius = 1; radius <= 4 && !found; radius++) {
                    for (int y = -1; y <= 1 && !found; y++) for (int x = -1; x <= 1 && !found; x++) for (int z = -1; z <= 1 && !found; z++) {
                        if (x == 0 && y == 0 && z == 0) continue;
                        Vec3 candidate = pos.add(x * radius, y * radius, z * radius);
                        if (safe(mob, candidate)) { mob.setPos(candidate); found = true; }
                    }
                }
                if (!found) {
                    tag.putBoolean(ACTIVE, false);
                    mob.discard();
                    return;
                }
            }
        }
        mob.noPhysics = tag.getBooleanOr(PHYSICS, false);
        mob.setNoGravity(tag.getBooleanOr(GRAVITY, false));
        mob.setDeltaMovement(Vec3.ZERO);
        mob.resetFallDistance();
        tag.putBoolean(ACTIVE, false);
        tag.remove(GRAVITY); tag.remove(PHYSICS); tag.remove(UNTIL);
        tag.remove(SAFE + "X"); tag.remove(SAFE + "Y"); tag.remove(SAFE + "Z");
        sync(mob);
    }

    private static void sync(Mob mob) {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean(ACTIVE, active(mob));
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(mob, new SendEntityNbtToClient(tag, mob.getId()));
    }
}
