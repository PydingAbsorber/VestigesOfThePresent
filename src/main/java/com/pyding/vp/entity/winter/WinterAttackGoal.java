package com.pyding.vp.entity.winter;

import com.pyding.vp.util.FreezeMechanics;
import com.pyding.vp.util.NightmareFlight;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import com.pyding.vp.entity.castle.CastleBarrier;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.skeleton.AbstractSkeleton;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;
import java.util.UUID;

public final class WinterAttackGoal extends Goal {
    private final Mob mob;
    private final UUID owner;
    private WinterSnowman snowman;
    private int missingTicks, delay, attackDelay;
    private boolean rangedFailed;
    private int stalled, dashCooldown;
    private double previousDistance = Double.POSITIVE_INFINITY;
    private int digCooldown;
    public static final String DIGGING = "VPWinterDigging";
    private static final String DIG_COUNT = "VPWinterDigCount";

    public static boolean controlledFlight(Mob mob) {
        return mob.getPersistentData().read(WinterEvent.OWNER, net.minecraft.core.UUIDUtil.CODEC).isPresent() && (mob instanceof Vex || mob instanceof net.minecraft.world.entity.monster.Ghast || mob instanceof net.minecraft.world.entity.monster.Phantom || mob.getMoveControl() instanceof FlyingMoveControl);
    }

    private void flyToSnowman() {
        Vec3 delta = snowman.position().add(0, snowman.getBbHeight() * 0.55, 0).subtract(mob.position().add(0, mob.getBbHeight() * 0.5, 0));
        mob.setDeltaMovement(Vec3.ZERO);
        if (delta.lengthSqr() < 0.01) return;
        Vec3 step = delta.normalize().scale(Math.min(0.28, delta.length()));
        var swept = mob.getBoundingBox().expandTowards(step);
        if (!NightmareFlight.available(mob, swept) || CastleBarrier.blocks(CastleBarrier.nearby(mob.level(), swept), swept)) return;
        Vec3 next = mob.position().add(step);
        if (NightmareFlight.free(mob, next)) NightmareFlight.moveAstral(mob, next, delta);
    }

    @Override public void stop() { WinterAstral.finish(mob); }

    private void dig(ServerLevel level) {
        if (digCooldown > 0 || mob.getPersistentData().getIntOr(DIG_COUNT, 0) >= 4 || !level.getGameRules().get(GameRules.MOB_GRIEFING)) return;
        digCooldown = 40;
        Vec3 from = mob.getEyePosition(), delta = snowman.getEyePosition().subtract(from);
        if (delta.lengthSqr() < 0.01) return;
        BlockHitResult hit = level.clip(new ClipContext(from, from.add(delta.normalize().scale(Math.min(2.5, delta.length()))), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob));
        if (hit.getType() != HitResult.Type.BLOCK) return;
        BlockPos pos = hit.getBlockPos();
        if (!level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)) return;
        var state = level.getBlockState(pos);
        if (state.hasBlockEntity() || state.getDestroySpeed(level, pos) < 0 || !(state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || state.is(BlockTags.SNOW))) return;
        var tag = mob.getPersistentData();
        tag.putBoolean(DIGGING, true);
        try {
            if (EventHooks.canEntityGrief(level, mob) && state.canEntityDestroy(level, pos, mob) && EventHooks.onEntityDestroyBlock(mob, pos, state) && level.destroyBlock(pos, true, mob))
                tag.putInt(DIG_COUNT, tag.getIntOr(DIG_COUNT, 0) + 1);
        } finally { tag.remove(DIGGING); }
    }

    private boolean shootArc(ServerLevel level) {
        if (mob instanceof AbstractSkeleton && !canAttackAtRange()) return false;
        Vec3 from = mob.getEyePosition().add(0, -0.1, 0), to = snowman.position().add(0, snowman.getBbHeight() * 0.6, 0);
        Vec3 delta = to.subtract(from);
        double time = Math.max(22, Math.min(38, delta.horizontalDistance() * 1.6));
        double drag = 0.99, sum = (1 - Math.pow(drag, time)) / (1 - drag);
        double vy = (delta.y + 0.05 * (time - sum) / (1 - drag)) / sum;
        Arrow arrow = new Arrow(level, mob, new ItemStack(Items.ARROW), null);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        arrow.setBaseDamage(4);
        arrow.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOWNESS, 60, 0));
        arrow.setDeltaMovement(delta.x / sum, vy, delta.z / sum);
        return level.addFreshEntity(arrow);
    }

    public WinterAttackGoal(Mob mob, UUID owner) {
        this.mob = mob;
        this.owner = owner;
        delay = mob.getRandom().nextInt(20);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override public boolean canUse() { return true; }
    @Override public boolean canContinueToUse() { return true; }
    @Override public boolean requiresUpdateEveryTick() { return true; }

    private boolean canAttackAtRange() {
        if (rangedFailed || !(mob instanceof RangedAttackMob)) return false;
        if (mob instanceof AbstractSkeleton) {
            var weapon = mob.getItemInHand(ProjectileUtil.getWeaponHoldingHand(mob, item -> item instanceof BowItem));
            return !weapon.isEmpty() && weapon.getItem() instanceof BowItem;
        }
        return true;
    }

    @Override public void tick() {
        if (!(mob.level() instanceof ServerLevel level)) return;
        if (attackDelay > 0) attackDelay--;
        if (dashCooldown > 0) dashCooldown--;
        if (digCooldown > 0) digCooldown--;
        int role = WinterRole.get(mob);
        if (WinterAstral.active(mob)) {
            if (level.getGameTime() >= mob.getPersistentData().getLongOr(WinterEvent.EXPIRY, 0L)) { WinterAstral.finish(mob); mob.discard(); return; }
            if (level.getEntity(owner) instanceof WinterSnowman s && s.isAlive() && s.owns(mob.getUUID())) snowman = s;
            else { WinterAstral.finish(mob); snowman = null; return; }
            WinterAstral.tick(mob, snowman);
            if (!WinterAstral.active(mob)) { dashCooldown = 100; stalled = 0; previousDistance = Double.POSITIVE_INFINITY; }
            return;
        }
        if (delay-- <= 0) {
            delay = 19;
            if (level.getGameTime() >= mob.getPersistentData().getLongOr(WinterEvent.EXPIRY, 0L)) { mob.discard(); return; }
            snowman = level.getEntity(owner) instanceof WinterSnowman s && s.isAlive() && s.owns(mob.getUUID()) ? s : null;
            if (snowman == null) {
                if (level.getEntity(owner) instanceof WinterSnowman) { mob.discard(); return; }
                mob.getNavigation().stop();
                if ((missingTicks += 20) >= 200) mob.discard();
                return;
            }
            missingTicks = 0;
            snowman.highlightMob(mob);
            if (mob.distanceToSqr(snowman) > 48 * 48) { mob.discard(); return; }
            if (mob.getTarget() != snowman) mob.setTarget(snowman);
            if (!FreezeMechanics.isFullyFrozen(mob)) {
                double distance = mob.distanceTo(snowman);
                boolean visible = mob.getSensing().hasLineOfSight(snowman);
                boolean melee = mob.isWithinMeleeAttackRange(snowman);
                boolean canHit = visible && (melee || canAttackAtRange() && distance <= 12 || role == WinterRole.SNIPER && distance <= 24);
                if (canHit && melee) {
                    var reach = mob.getBoundingBox().minmax(snowman.getBoundingBox());
                    if (CastleBarrier.blocks(CastleBarrier.nearby(level, reach), reach)) canHit = false;
                }
                stalled = canHit || previousDistance - distance > 0.6 ? 0 : stalled + 20;
                previousDistance = distance;
                if (!canHit && role == WinterRole.BURROWER && stalled >= 20) dig(level);
                if (!canHit && dashCooldown == 0 && stalled >= (role == WinterRole.GHOST ? 40 : 100) && WinterAstral.start(mob)) return;
            }
            if (!controlledFlight(mob) && !FreezeMechanics.isFullyFrozen(mob) && !mob.isWithinMeleeAttackRange(snowman)) {
                if (!mob.getNavigation().moveTo(snowman, 1.15) && mob.getSensing().hasLineOfSight(snowman))
                    mob.getMoveControl().setWantedPosition(snowman.getX(), snowman.getY(), snowman.getZ(), 1.15);
            }
        }
        if (snowman == null || !snowman.isAlive() || FreezeMechanics.isFullyFrozen(mob)) return;
        mob.getLookControl().setLookAt(snowman, 30, 30);
        if (controlledFlight(mob) && (!mob.isWithinMeleeAttackRange(snowman) || !mob.hasLineOfSight(snowman))) flyToSnowman();
        if (role == WinterRole.SNIPER && mob.distanceToSqr(snowman) <= 576 && (!(mob instanceof AbstractSkeleton) || canAttackAtRange())) {
            if (attackDelay <= 0) { attackDelay = 60; shootArc(level); }
            if (mob.getSensing().hasLineOfSight(snowman)) { mob.getNavigation().stop(); return; }
        }
        if (canAttackAtRange() && mob instanceof RangedAttackMob ranged && mob.distanceToSqr(snowman) <= 144 && mob.getSensing().hasLineOfSight(snowman)) {
            mob.getNavigation().stop();
            if (attackDelay <= 0) {
                attackDelay = 40;
                try {
                    ranged.performRangedAttack(snowman, (float)Math.min(1, Math.sqrt(mob.distanceToSqr(snowman)) / 15));
                } catch (IllegalArgumentException e) {
                    rangedFailed = true;
                    com.pyding.vp.VestigesOfThePresent.LOGGER.warn("Winter mob {} has incompatible ranged attack: {}", mob.getType(), e.toString());
                }
            }
            return;
        }
        if (attackDelay <= 0 && mob.isWithinMeleeAttackRange(snowman) && mob.getSensing().hasLineOfSight(snowman)) {
            var reach = mob.getBoundingBox().minmax(snowman.getBoundingBox());
            if (CastleBarrier.blocks(CastleBarrier.nearby(level, reach), reach)) return;
            attackDelay = 20;
            mob.getNavigation().stop();
            if (mob.getAttribute(Attributes.ATTACK_DAMAGE) != null && mob.getAttributeValue(Attributes.ATTACK_DAMAGE) > 0) mob.doHurtTarget(level, snowman);
            else snowman.hurtServer(level, mob.damageSources().mobAttack(mob), 4);
            mob.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        }
    }
}
