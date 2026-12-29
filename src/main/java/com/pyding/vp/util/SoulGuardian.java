package com.pyding.vp.util;

import com.pyding.vp.item.vestiges.SoulBlighter;
import com.pyding.vp.mixin.MobEntityVzlom;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Unit;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.*;

public final class SoulGuardian {
    public static final double GUARD_RADIUS = 15;
    public static final double RETURN_RADIUS = 24;
    private static final int COMBAT_MEMORY = 100;
    private static final int TICKET_RADIUS = 2;
    private static final TicketType<UUID> RECALL_TICKET = TicketType.create("vp_soul_guardian", UUID::compareTo, 40);
    private static final Set<Mob> INITIALIZED = Collections.newSetFromMap(new WeakHashMap<>());
    private static final TicketType<UUID> RECOVERY_TICKET = TicketType.create("vp_soul_guardian_recovery", UUID::compareTo, 60);
    private static final Map<LivingEntity, Long> RECALL_FAILURES = new WeakHashMap<>();
    private static final Map<LivingEntity, ChunkPos> TICKETS = new WeakHashMap<>();

    private SoulGuardian() {}

    public static boolean owned(Entity entity) {
        return entity != null && entity.getPersistentData().hasUUID("VPPlayer");
    }

    private static ServerPlayer owner(LivingEntity guardian) {
        if (!owned(guardian) || !(guardian.level() instanceof ServerLevel level)) return null;
        return level.getServer().getPlayerList().getPlayer(guardian.getPersistentData().getUUID("VPPlayer"));
    }

    public static boolean friendly(Entity guardian, Entity target) {
        if (!owned(guardian) || target == null) return false;
        UUID owner = guardian.getPersistentData().getUUID("VPPlayer");
        if (owner.equals(target.getUUID()) || target instanceof Player) return true;
        if (owned(target) && owner.equals(target.getPersistentData().getUUID("VPPlayer"))) return true;
        if (target instanceof TamableAnimal animal && owner.equals(animal.getOwnerUUID())) return true;
        return guardian.isAlliedTo(target);
    }

    private static boolean eligible(LivingEntity guardian, ServerPlayer owner, LivingEntity target) {
        return target != null && target != guardian && target.getType() != EntityType.ARMOR_STAND && target.isAlive() && !target.isRemoved() && !target.isInvulnerable()
                && !target.isSpectator() && target.level() == owner.level() && guardian.level() == owner.level()
                && target.distanceToSqr(owner) <= GUARD_RADIUS * GUARD_RADIUS && !friendly(guardian, target)
                && !VPUtil.isProtectedFromHit(owner, target);
    }

    private static boolean recentAttacker(ServerPlayer owner, LivingEntity target) {
        return target != null && (owner.getLastHurtByMob() == target && owner.tickCount - owner.getLastHurtByMobTimestamp() <= COMBAT_MEMORY || recorded(owner, target, "VPSoulAttacker"));
    }

    private static boolean recentAttacked(ServerPlayer owner, LivingEntity target) {
        return target != null && (owner.getLastHurtMob() == target && owner.tickCount - owner.getLastHurtMobTimestamp() <= COMBAT_MEMORY || recorded(owner, target, "VPSoulAttacked"));
    }

    private static boolean recorded(ServerPlayer owner, LivingEntity target, String key) {
        return owner.getPersistentData().hasUUID(key) && owner.getPersistentData().getUUID(key).equals(target.getUUID())
                && owner.getPersistentData().getLong(key + "Until") > System.currentTimeMillis();
    }

    public static void recordCombat(ServerPlayer owner, LivingEntity target, boolean attacker) {
        if (owner == target || !owner.getPersistentData().hasUUID("VPSlave")) return;
        String key = attacker ? "VPSoulAttacker" : "VPSoulAttacked";
        owner.getPersistentData().putUUID(key, target.getUUID());
        owner.getPersistentData().putLong(key + "Until", System.currentTimeMillis() + COMBAT_MEMORY * 50L);
    }

    private static LivingEntity recordedTarget(ServerPlayer owner, String key) {
        if (!owner.getPersistentData().hasUUID(key) || owner.getPersistentData().getLong(key + "Until") <= System.currentTimeMillis()) return null;
        Entity entity = owner.serverLevel().getEntity(owner.getPersistentData().getUUID(key));
        return entity instanceof LivingEntity living ? living : null;
    }

    private static boolean aggressive(LivingEntity target) {
        return target instanceof Enemy || target instanceof NeutralMob neutral && neutral.isAngry()
                || target instanceof Mob mob && mob.isAggressive();
    }

    private static boolean valid(LivingEntity guardian, ServerPlayer owner, LivingEntity target) {
        return eligible(guardian, owner, target) && (aggressive(target) || recentAttacker(owner, target) || recentAttacked(owner, target)
                || guardian.getPersistentData().hasUUID("VPSoulTarget") && guardian.getPersistentData().getUUID("VPSoulTarget").equals(target.getUUID()));
    }

    public static boolean hostile(LivingEntity guardian, LivingEntity target) {
        if (!owned(guardian) || target == null) return false;
        ServerPlayer owner = owner(guardian);
        return owner != null && owner.isAlive() && !owner.isSpectator() && valid(guardian, owner, target);
    }

    public static void initialize(LivingEntity guardian) {
        if (!(guardian instanceof Mob mob) || !INITIALIZED.add(mob)) return;
        if (!mob.getPersistentData().contains("VPSoulOriginalPersistence")) mob.getPersistentData().putBoolean("VPSoulOriginalPersistence", mob.isPersistenceRequired());
        if (!mob.getPersistentData().contains("VPSoulOriginalNoAI")) mob.getPersistentData().putBoolean("VPSoulOriginalNoAI", mob.isNoAi());
        mob.targetSelector.disableControlFlag(Goal.Flag.TARGET);
        mob.setPersistenceRequired();
        mob.setNoAi(false);
        if (mob instanceof Warden warden) {
            var brain = warden.getBrain();
            brain.setMemoryWithExpiry(MemoryModuleType.DIG_COOLDOWN, Unit.INSTANCE, 1200);
            brain.eraseMemory(MemoryModuleType.IS_EMERGING);
            brain.eraseMemory(MemoryModuleType.ROAR_TARGET);
            brain.eraseMemory(MemoryModuleType.IS_SNIFFING);
            brain.setMemoryWithExpiry(MemoryModuleType.SNIFF_COOLDOWN, Unit.INSTANCE, 1200);
            if (warden.hasPose(Pose.DIGGING) || warden.hasPose(Pose.EMERGING) || warden.hasPose(Pose.ROARING) || warden.hasPose(Pose.SNIFFING)) warden.setPose(Pose.STANDING);
        } else if (!(mob instanceof WitherBoss) && !(mob instanceof EnderDragon)) {
            mob.goalSelector.addGoal(0, new FollowGuardianGoal(mob));
            if (!(mob instanceof Enemy))
                mob.goalSelector.addGoal(1, new GuardianMeleeGoal(mob));
        }
    }

    public static LivingEntity find(ServerPlayer owner, UUID id) {
        Entity entity = owner.serverLevel().getEntity(id);
        if (entity instanceof LivingEntity living) return living;
        for (ServerLevel level : owner.getServer().getAllLevels()) {
            if (level == owner.serverLevel()) continue;
            if (level.getEntity(id) instanceof LivingEntity living) return living;
        }
        return null;
    }

    private static LivingEntity selected(LivingEntity guardian, ServerLevel level) {
        if (!guardian.getPersistentData().hasUUID("VPSoulTarget")) return null;
        Entity entity = level.getEntity(guardian.getPersistentData().getUUID("VPSoulTarget"));
        return entity instanceof LivingEntity living ? living : null;
    }

    private static LivingEntity choose(LivingEntity guardian, ServerPlayer owner, LivingEntity current) {
        LivingEntity attacker = recordedTarget(owner, "VPSoulAttacker");
        if (eligible(guardian, owner, attacker)) return attacker;
        attacker = owner.getLastHurtByMob();
        if (recentAttacker(owner, attacker) && eligible(guardian, owner, attacker)) return attacker;
        LivingEntity attacked = recordedTarget(owner, "VPSoulAttacked");
        if (eligible(guardian, owner, attacked)) return attacked;
        attacked = owner.getLastHurtMob();
        if (recentAttacked(owner, attacked) && eligible(guardian, owner, attacked)) return attacked;
        if (valid(guardian, owner, current)) return current;
        LivingEntity result = null;
        double best = Double.MAX_VALUE;
        for (LivingEntity candidate : owner.serverLevel().getEntitiesOfClass(LivingEntity.class, owner.getBoundingBox().inflate(GUARD_RADIUS), entity -> valid(guardian, owner, entity))) {
            double distance = guardian.distanceToSqr(candidate);
            if (distance < best) {
                best = distance;
                result = candidate;
            }
        }
        return result;
    }

    public static void tick(LivingEntity guardian) {
        if (!(guardian.level() instanceof ServerLevel level) || !owned(guardian)) return;
        ServerPlayer owner = owner(guardian);
        if (owner == null || !owner.isAlive() || owner.isSpectator()) {
            clearTarget(guardian, owner);
            removeTicket(guardian);
            return;
        }
        ItemStack linked = SoulBlighter.linkedStack(owner, guardian);
        if (linked == null) {
            if (!VPUtil.isRoflanEbalo(owner) && owner.getCapability(com.pyding.vp.capability.VestigeCapProvider.playerCap).isPresent()) release(guardian, owner);
            else {
                clearTarget(guardian, owner);
                removeTicket(guardian);
            }
            return;
        }
        initialize(guardian);
        if (guardian.tickCount % 10 == 0) SoulBlighter.rememberGuardianLocation(linked, guardian);
        if (owner.level() != level) {
            clearTarget(guardian, owner);
            return;
        }
        if (needsRecall(guardian, owner)) {
            recall(guardian, owner);
            return;
        }
        if (guardian.tickCount % 10 == 0 || !TICKETS.containsKey(guardian)) refreshTicket(guardian);
        SoulGuardianAggro.notice(guardian);
        LivingEntity previous = selected(guardian, level);
        LivingEntity target = valid(guardian, owner, previous) ? previous : null;
        if (guardian.tickCount % 5 == 0 || target == null && guardian.tickCount % 5 == 1 && previous != null)
            target = choose(guardian, owner, target);
        if (target == null) guardian.getPersistentData().remove("VPSoulTarget");
        else if (target != previous) guardian.getPersistentData().putUUID("VPSoulTarget", target.getUUID());
        if (guardian instanceof Warden warden) {
            tickWarden(warden, owner, target, previous);
        } else if (guardian instanceof WitherBoss wither) {
            tickWither(wither, owner, target);
        } else if (guardian instanceof EnderDragon dragon) {
            tickDragon(dragon, owner, target);
        } else if (guardian instanceof Mob mob) {
            if (friendly(mob, mob.getLastHurtByMob())) mob.setLastHurtByMob(null);
            if (friendly(mob, mob.getLastAttacker())) mob.setLastHurtByPlayer(null);
            if (mob.getTarget() != target) ((MobEntityVzlom) mob).vpSetTarget(target);
            if (mob.getBrain().checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED)) {
                if (target == null) mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
                else mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, target);
            }
            if (target == null && guardian.distanceToSqr(owner) > 16 && guardian.tickCount % 10 == 0) mob.getNavigation().moveTo(owner, 1.5);
        }
    }

    private static void tickWarden(Warden warden, ServerPlayer owner, LivingEntity target, LivingEntity previous) {
        var brain = warden.getBrain();
        if (warden.tickCount % 100 == 0 || !brain.hasMemoryValue(MemoryModuleType.DIG_COOLDOWN)) {
            brain.setMemoryWithExpiry(MemoryModuleType.DIG_COOLDOWN, Unit.INSTANCE, 1200);
            brain.setMemoryWithExpiry(MemoryModuleType.SNIFF_COOLDOWN, Unit.INSTANCE, 1200);
        }
        warden.clearAnger(owner);
        LivingEntity old = warden.getTarget();
        if (old != null && old != target) warden.clearAnger(old);
        if (previous != null && previous != target) warden.clearAnger(previous);
        boolean interrupted = warden.hasPose(Pose.ROARING) || warden.hasPose(Pose.SNIFFING) || warden.hasPose(Pose.EMERGING) || warden.hasPose(Pose.DIGGING);
        brain.eraseMemory(MemoryModuleType.ROAR_TARGET);
        brain.eraseMemory(MemoryModuleType.IS_SNIFFING);
        brain.eraseMemory(MemoryModuleType.IS_EMERGING);
        brain.eraseMemory(MemoryModuleType.DISTURBANCE_LOCATION);
        if (interrupted) {
            brain.stopAll(owner.serverLevel(), warden);
            warden.setPose(Pose.STANDING);
        }
        if (target != null) {
            if (old != target || !warden.getAngerLevel().isAngry()) warden.increaseAngerAt(target, 150, false);
            if (warden.getTarget() != target) warden.setAttackTarget(target);
            brain.setActiveActivityIfPossible(Activity.FIGHT);
        } else {
            brain.eraseMemory(MemoryModuleType.ATTACK_TARGET);
            brain.setActiveActivityIfPossible(Activity.IDLE);
            if (warden.distanceToSqr(owner) > 16 && warden.tickCount % 10 == 0)
                brain.setMemory(MemoryModuleType.WALK_TARGET, new WalkTarget(owner, 1.5F, 3));
        }
    }

    private static void tickWither(WitherBoss wither, ServerPlayer owner, LivingEntity target) {
        if (wither.getTarget() != target) ((MobEntityVzlom) wither).vpSetTarget(target);
        int id = target == null ? 0 : target.getId();
        for (int head = 0; head < 3; head++) if (wither.getAlternativeTarget(head) != id) wither.setAlternativeTarget(head, id);
        if (target == null) {
            Vec3 offset = owner.position().add(3, 4, 0).subtract(wither.position());
            if (offset.lengthSqr() > 9) wither.setDeltaMovement(wither.getDeltaMovement().scale(0.8).add(offset.normalize().scale(0.18)));
            else wither.setDeltaMovement(wither.getDeltaMovement().scale(0.8));
        }
    }

    private static void tickDragon(EnderDragon dragon, ServerPlayer owner, LivingEntity target) {
        if (dragon.getPhaseManager().getCurrentPhase().getPhase() != EnderDragonPhase.CHARGING_PLAYER)
            dragon.getPhaseManager().setPhase(EnderDragonPhase.CHARGING_PLAYER);
        Vec3 destination;
        if (target != null) {
            destination = target.position().add(0, target.getBbHeight() * 0.5, 0);
            if (dragon.tickCount % 20 == 0 && dragon.distanceToSqr(target) <= 36 && dragon.hasLineOfSight(target)
                    && (target.getLastHurtByMob() != dragon || target.tickCount - target.getLastHurtByMobTimestamp() >= 20))
                target.hurt(dragon.damageSources().mobAttack(dragon), 10F);
        } else {
            double angle = dragon.tickCount * 0.035;
            destination = owner.position().add(Math.cos(angle) * 8, 8, Math.sin(angle) * 8);
        }
        dragon.getPhaseManager().getPhase(EnderDragonPhase.CHARGING_PLAYER).setTarget(destination);
    }

    private static void clearTarget(LivingEntity guardian, Player owner) {
        guardian.getPersistentData().remove("VPSoulTarget");
        LivingEntity wardenTarget = guardian instanceof Warden warden ? warden.getTarget() : null;
        if (guardian instanceof Mob mob) {
            ((MobEntityVzlom) mob).vpSetTarget(null);
            mob.getNavigation().stop();
            if (mob.getBrain().checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED)) mob.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        }
        if (guardian instanceof Warden warden) {
            if (owner != null) warden.clearAnger(owner);
            if (wardenTarget != null) warden.clearAnger(wardenTarget);
            warden.getBrain().eraseMemory(MemoryModuleType.ROAR_TARGET);
            warden.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
            if (!warden.getBrain().hasMemoryValue(MemoryModuleType.DIG_COOLDOWN)) warden.getBrain().setMemoryWithExpiry(MemoryModuleType.DIG_COOLDOWN, Unit.INSTANCE, 1200);
            warden.getBrain().setActiveActivityIfPossible(Activity.IDLE);
        }
        if (guardian instanceof WitherBoss wither)
            for (int head = 0; head < 3; head++) wither.setAlternativeTarget(head, 0);
        if (guardian instanceof EnderDragon dragon) dragon.getPhaseManager().setPhase(EnderDragonPhase.HOVERING);
    }

    public static void release(LivingEntity guardian, Player owner) {
        clearTarget(guardian, owner);
        removeTicket(guardian);
        RECALL_FAILURES.remove(guardian);
        guardian.getPersistentData().remove("VPPlayer");
        if (guardian instanceof Mob mob) {
            INITIALIZED.remove(mob);
            mob.targetSelector.enableControlFlag(Goal.Flag.TARGET);
            for (var goal : List.copyOf(mob.goalSelector.getAvailableGoals()))
                if (goal.getGoal() instanceof FollowGuardianGoal || goal.getGoal() instanceof GuardianMeleeGoal) mob.goalSelector.removeGoal(goal.getGoal());
            if (mob.getPersistentData().contains("VPSoulOriginalPersistence")) {
                ((com.pyding.vp.mixin.SoulMobPersistenceAccessor) mob).vp$setPersistenceRequired(mob.getPersistentData().getBoolean("VPSoulOriginalPersistence"));
                mob.getPersistentData().remove("VPSoulOriginalPersistence");
            }
            if (mob.getPersistentData().contains("VPSoulOriginalNoAI")) {
                mob.setNoAi(mob.getPersistentData().getBoolean("VPSoulOriginalNoAI"));
                mob.getPersistentData().remove("VPSoulOriginalNoAI");
            }
            if (mob instanceof EnderDragon dragon) dragon.getPhaseManager().setPhase(EnderDragonPhase.HOLDING_PATTERN);
        }
        if (owner != null && owner.getPersistentData().hasUUID("VPSlave") && owner.getPersistentData().getUUID("VPSlave").equals(guardian.getUUID()))
            owner.getPersistentData().remove("VPSlave");
    }

    private static boolean needsRecall(LivingEntity guardian, ServerPlayer owner) {
        if (guardian.level() != owner.level() || guardian.distanceToSqr(owner) > RETURN_RADIUS * RETURN_RADIUS) return true;
        ServerLevel level = owner.serverLevel();
        return !level.isPositionEntityTicking(guardian.blockPosition())
                || !level.isPositionEntityTicking(BlockPos.containing(guardian.position().add(guardian.getDeltaMovement().scale(5))));
    }

    public static void recall(LivingEntity guardian, ServerPlayer owner) {
        if (!guardian.isAlive() || guardian.isRemoved() || !owned(guardian) || !guardian.getPersistentData().getUUID("VPPlayer").equals(owner.getUUID())) return;
        if (!needsRecall(guardian, owner)) {
            RECALL_FAILURES.remove(guardian);
            if (!TICKETS.containsKey(guardian) || owner.tickCount % 10 == 0) refreshTicket(guardian);
            return;
        }
        Vec3 position = safePosition(guardian, owner);
        if (position == null) {
            long failedSince = RECALL_FAILURES.computeIfAbsent(guardian, ignored -> System.currentTimeMillis());
            if (System.currentTimeMillis() - failedSince < 10_000L) refreshTicket(guardian);
            else removeTicket(guardian);
            return;
        }
        RECALL_FAILURES.remove(guardian);
        clearTarget(guardian, owner);
        removeTicket(guardian);
        if (guardian.level() == owner.level()) {
            guardian.moveTo(position.x, position.y, position.z, guardian.getYRot(), guardian.getXRot());
            guardian.setDeltaMovement(Vec3.ZERO);
            guardian.fallDistance = 0;
            refreshTicket(guardian);
            ItemStack stack = SoulBlighter.linkedStack(owner, guardian);
            if (stack != null) SoulBlighter.rememberGuardianLocation(stack, guardian);
        } else if (owner.serverLevel().getEntity(guardian.getUUID()) == null) {
            UUID id = guardian.getUUID();
            boolean moved = guardian.teleportTo(owner.serverLevel(), position.x, position.y, position.z, Set.of(), guardian.getYRot(), guardian.getXRot());
            if (moved && owner.serverLevel().getEntity(id) instanceof LivingEntity living) {
                living.setDeltaMovement(Vec3.ZERO);
                living.fallDistance = 0;
                refreshTicket(living);
                ItemStack stack = SoulBlighter.linkedStack(owner, living);
                if (stack != null) SoulBlighter.rememberGuardianLocation(stack, living);
            } else if (!guardian.isRemoved()) refreshTicket(guardian);
        }
    }

    private static Vec3 safePosition(LivingEntity guardian, ServerPlayer owner) {
        ServerLevel level = owner.serverLevel();
        boolean airborne = guardian instanceof EnderDragon || guardian instanceof WitherBoss || guardian instanceof FlyingMob;
        BlockPos center = owner.blockPosition();
        for (int i = 0; i < 32; i++) {
            double angle = i * Math.PI * 2 / 8;
            int radius = (airborne && guardian instanceof EnderDragon ? 9 : 3) + i / 8;
            int dx = (int) Math.round(Math.cos(angle) * radius);
            int dz = (int) Math.round(Math.sin(angle) * radius);
            int dy = airborne ? (guardian instanceof EnderDragon ? 8 : 4) + i / 8 : switch (i / 8) { case 0 -> 0; case 1 -> 1; case 2 -> -1; default -> 2; };
            BlockPos pos = center.offset(dx, dy, dz);
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos) || !level.isPositionEntityTicking(pos)) continue;
            if (!airborne && !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) continue;
            Vec3 destination = Vec3.atBottomCenterOf(pos);
            AABB box = guardian.getBoundingBox().move(destination.subtract(guardian.position()));
            if (box.minY < level.getMinBuildHeight() || box.maxY >= level.getMaxBuildHeight() || !level.getWorldBorder().isWithinBounds(box)) continue;
            if (!level.hasChunksAt(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) continue;
            if (guardian instanceof EnderDragon || level.noCollision(guardian, box)) return destination;
        }
        return null;
    }

    public static void requestRecovery(ServerPlayer owner, UUID id, String dimension, long chunk) {
        ServerLevel level = recoveryLevel(owner, dimension);
        if (level != null) level.getChunkSource().addRegionTicket(RECOVERY_TICKET, new ChunkPos(chunk), TICKET_RADIUS, id);
    }

    public static void cancelRecovery(ServerPlayer owner, UUID id, String dimension, long chunk) {
        ServerLevel level = recoveryLevel(owner, dimension);
        if (level != null) level.getChunkSource().removeRegionTicket(RECOVERY_TICKET, new ChunkPos(chunk), TICKET_RADIUS, id);
    }

    private static ServerLevel recoveryLevel(ServerPlayer owner, String dimension) {
        ResourceLocation key = ResourceLocation.tryParse(dimension);
        return key == null ? null : owner.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, key));
    }

    private static void refreshTicket(LivingEntity guardian) {
        if (!(guardian.level() instanceof ServerLevel level) || guardian.isRemoved()) return;
        ChunkPos pos = guardian.chunkPosition();
        ChunkPos old = TICKETS.put(guardian, pos);
        if (old != null && !old.equals(pos)) level.getChunkSource().removeRegionTicket(RECALL_TICKET, old, TICKET_RADIUS, guardian.getUUID());
        level.getChunkSource().addRegionTicket(RECALL_TICKET, pos, TICKET_RADIUS, guardian.getUUID());
    }

    public static void removeTicket(LivingEntity guardian) {
        ChunkPos old = TICKETS.remove(guardian);
        if (old != null && guardian.level() instanceof ServerLevel level)
            level.getChunkSource().removeRegionTicket(RECALL_TICKET, old, TICKET_RADIUS, guardian.getUUID());
    }

    private static final class FollowGuardianGoal extends Goal {
        private final Mob mob;
        private FollowGuardianGoal(Mob mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE));
        }
        @Override public boolean canUse() {
            ServerPlayer owner = owner(mob);
            return owner != null && owner.isAlive() && owner.level() == mob.level() && mob.getTarget() == null && mob.distanceToSqr(owner) > 16;
        }
        @Override public void tick() {
            ServerPlayer owner = owner(mob);
            if (owner != null && mob.tickCount % 10 == 0) mob.getNavigation().moveTo(owner, 1.5);
        }
        @Override public void stop() { mob.getNavigation().stop(); }
    }

    private static final class GuardianMeleeGoal extends Goal {
        private final Mob mob;
        private int cooldown;
        private GuardianMeleeGoal(Mob mob) {
            this.mob = mob;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }
        @Override public boolean canUse() { return owned(mob) && hostile(mob, mob.getTarget()); }
        @Override public void tick() {
            LivingEntity target = mob.getTarget();
            if (target == null) return;
            mob.getLookControl().setLookAt(target, 30, 30);
            if (mob.tickCount % 10 == 0) mob.getNavigation().moveTo(target, 1.25);
            if (cooldown > 0) cooldown--;
            double reach = Math.max(1.5, mob.getBbWidth() * 2);
            if (cooldown == 0 && mob.distanceToSqr(target) <= reach * reach + target.getBbWidth() && mob.hasLineOfSight(target)) {
                cooldown = 20;
                mob.swing(InteractionHand.MAIN_HAND);
                if (mob.getAttribute(Attributes.ATTACK_DAMAGE) != null && mob.getAttribute(Attributes.ATTACK_KNOCKBACK) != null) mob.doHurtTarget(target);
                else target.hurt(mob.damageSources().mobAttack(mob), mob.getAttribute(Attributes.ATTACK_DAMAGE) == null ? 2F : (float) mob.getAttributeValue(Attributes.ATTACK_DAMAGE));
            }
        }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void stop() { mob.getNavigation().stop(); }
    }
}
