package com.pyding.vp.entity;

import com.pyding.vp.effects.SnowflakeParticles;
import com.pyding.vp.util.FreezeMechanics;
import com.pyding.vp.util.VPUtil;
import com.pyding.vp.entity.castle.CastleBarrier;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class RollingSnowball extends Projectile {
    private int age;
    private boolean exploded;
    private boolean empowered;
    private boolean stellar;
    private int frostDurationTicks = FreezeMechanics.BASE_FULL_FROST_TICKS;
    private Vec3 correction = Vec3.ZERO;
    private int correctionSteps;
    private float roll;
    private float previousRoll;
    private float rollingYaw = Float.NaN;

    public RollingSnowball(EntityType<? extends Projectile> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public RollingSnowball(Level level, Player owner, Vec3 direction, int frostDurationTicks, boolean stellar) {
        this(ModEntities.ROLLING_SNOWBALL.get(), level);
        setOwner(owner);
        this.stellar = stellar;
        this.frostDurationTicks = Math.max(1, frostDurationTicks);
        setDeltaMovement(direction.x * 0.48, -0.12, direction.z * 0.48);
        rollingYaw = directionYaw(direction.x, direction.z);
        setYRot(rollingYaw);
    }

    @Override
    protected void defineSynchedData() {}

    @Override
    public void recreateFromPacket(ClientboundAddEntityPacket packet) {
        super.recreateFromPacket(packet);
        Vec3 velocity = new Vec3(packet.getXa(), packet.getYa(), packet.getZa());
        if (velocity.horizontalDistanceSqr() < 0.000001) {
            Vec3 direction = Vec3.directionFromRotation(0, packet.getYRot());
            velocity = new Vec3(direction.x * 0.48, -0.12, direction.z * 0.48);
        }
        setDeltaMovement(velocity);
        rollingYaw = directionYaw(velocity.x, velocity.z);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        Vec3 velocity = getDeltaMovement();
        Vec3 error = new Vec3(x, y, z).add(velocity).subtract(position());
        double horizontalError = error.horizontalDistanceSqr();
        correction = new Vec3(horizontalError > 0.64 ? error.x : 0,
                Math.abs(error.y) > 0.5 ? error.y : 0, horizontalError > 0.64 ? error.z : 0);
        correctionSteps = correction.lengthSqr() > 0.000001 ? 2 : 0;
        setYRot(yaw);
        setXRot(pitch);
    }

    private static float directionYaw(double x, double z) {
        return (float) Math.toDegrees(Math.atan2(-x, z));
    }

    public float getRollingYaw() {
        if (!Float.isNaN(rollingYaw)) return rollingYaw;
        Vec3 velocity = getDeltaMovement();
        return velocity.horizontalDistanceSqr() > 0.000001 ? directionYaw(velocity.x, velocity.z) : getYRot();
    }

    public float getRoll(float partialTick) {
        return previousRoll + (roll - previousRoll) * partialTick;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            double x = getX();
            double z = getZ();
            previousRoll = roll;
            if (level().hasChunkAt(blockPosition())) advanceMovement();
            if (correctionSteps > 0) {
                Vec3 step = correction.scale(1.0 / correctionSteps);
                AABB corrected = getBoundingBox().move(step);
                if (!hasBlockCollision(corrected) && !CastleBarrier.blocks(CastleBarrier.nearby(level(), corrected), corrected)) {
                    setPos(getX() + step.x, getY() + step.y, getZ() + step.z);
                }
                correction = correction.subtract(step);
                correctionSteps--;
            }
            double dx = getX() - x;
            double dz = getZ() - z;
            double distance = Math.hypot(dx, dz);
            if (Float.isNaN(rollingYaw) && distance > 0.01) {
                rollingYaw = directionYaw(dx, dz);
            }
            roll += (float) (distance * 45.0);
            return;
        }
        if (!(getOwner() instanceof Player owner) || !owner.isAlive() || owner.level() != level()) {
            discard();
            return;
        }
        if (++age >= 100) {
            explode(owner);
            return;
        }
        if (!level().hasChunkAt(blockPosition())) {
            discard();
            return;
        }
        AABB old = getBoundingBox();
        Vec3 velocity = getDeltaMovement();
        if (!level().hasChunkAt(BlockPos.containing(getX() + velocity.x * 3, getY(), getZ() + velocity.z * 3))) {
            discard();
            return;
        }
        if (!advanceMovement()) {
            explode(owner);
            return;
        }
        AABB swept = old.minmax(getBoundingBox()).inflate(0.05);
        if (!level().getEntitiesOfClass(LivingEntity.class, swept, living -> living != owner && living.isAlive() && !(living instanceof com.pyding.vp.entity.winter.WinterSnowman)
                && !VPUtil.isProtectedFromHit(owner, living) && (!(living instanceof Player player) || owner.canHarmPlayer(player))).isEmpty()) explode(owner);
    }

    private boolean advanceMovement() {
        Vec3 velocity = getDeltaMovement();
        if (velocity.horizontalDistanceSqr() < 0.0001 || hasBlockCollision(getBoundingBox())) return false;
        double dy = Math.max(-0.65, velocity.y - 0.055);
        AABB before = getBoundingBox();
        var castles = CastleBarrier.nearby(level(), before.expandTowards(velocity.x, dy, velocity.z));
        double actualY = Shapes.collide(Direction.Axis.Y, before, level().getBlockCollisions(this, before.expandTowards(0, dy, 0)), dy);
        if (actualY < 0 && CastleBarrier.blocks(castles, before.expandTowards(0, actualY, 0))) actualY = 0;
        setPos(getX(), getY() + actualY, getZ());
        setOnGround(dy < 0 && actualY > dy + 0.00001);
        if (onGround()) dy = 0;
        AABB box = getBoundingBox();
        boolean inside = CastleBarrier.inside(castles, box.getCenter());
        if (CastleBarrier.blocks(castles, box.expandTowards(velocity.x, 0, velocity.z))) {
            if (!inside) return false;
            boolean hitX = CastleBarrier.blocks(castles, box.expandTowards(velocity.x, 0, 0));
            boolean hitZ = CastleBarrier.blocks(castles, box.expandTowards(0, 0, velocity.z));
            if (!hitX && !hitZ) { hitX = true; hitZ = true; }
            velocity = new Vec3(hitX ? -velocity.x : velocity.x, dy, hitZ ? -velocity.z : velocity.z);
            if (CastleBarrier.blocks(castles, box.expandTowards(velocity.x, 0, velocity.z))) return false;
            setDeltaMovement(velocity);
            if (!level().isClientSide) hasImpulse = true;
        }
        if (!hasBlockCollision(box.move(velocity.x, 0, velocity.z))) {
            setPos(getX() + velocity.x, getY(), getZ() + velocity.z);
        } else {
            boolean climbed = false;
            if (onGround() || dy == 0) {
                for (int step = 1; step <= 8; step++) {
                    double height = step * 0.25;
                    AABB lifted = box.move(0, height, 0);
                    if (hasBlockCollision(lifted)) break;
                    if (!hasBlockCollision(lifted.move(velocity.x, 0, velocity.z)) && !CastleBarrier.blocks(castles, lifted.expandTowards(velocity.x, 0, velocity.z))) {
                        setPos(getX(), getY() + height, getZ());
                        setPos(getX() + velocity.x, getY(), getZ() + velocity.z);
                        dy = 0;
                        climbed = true;
                        break;
                    }
                }
            }
            if (!climbed) return false;
        }
        setDeltaMovement(velocity.x, dy, velocity.z);
        rollingYaw = directionYaw(velocity.x, velocity.z);
        setYRot(rollingYaw);
        return true;
    }

    public void empower() {
        if (!level().isClientSide) empowered = true;
    }

    private boolean hasBlockCollision(AABB box) {
        return level().getBlockCollisions(this, box).iterator().hasNext();
    }

    public void explode(Player owner) {
        if (exploded || !(level() instanceof ServerLevel server)) return;
        exploded = true;
        Vec3 center = position().add(0, 1, 0);
        float damage = VPUtil.scalePower(empowered ? 500F : 250F, 27, owner);
        DamageSource source = new DamageSource(server.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE)
                .getHolderOrThrow(FreezeMechanics.SNOWBALL_DAMAGE), owner);
        double radius = 5 * VPUtil.abilityAreaMultiplier(owner, 2, null);
        if (stellar && CastleBarrier.inside(CastleBarrier.nearby(server, getBoundingBox()), center)) radius *= 2;
        for (LivingEntity living : server.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius),
                target -> target != owner && target.isAlive())) {
            if (living.distanceToSqr(center) > radius * radius || VPUtil.isProtectedFromHit(owner, living)
                    || living instanceof Player targetPlayer && !owner.canHarmPlayer(targetPlayer)) continue;
            VPUtil.dealDamage(living, owner, source, damage, 2);
            FreezeMechanics.applyFreezing(living, true, frostDurationTicks, owner);
        }
        VPUtil.spawnSphere(this, SnowflakeParticles.SNOWFLAKE.get(), 32, 1.3F, 0.17F);
        server.playSound(null, getX(), getY(), getZ(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1F, 0.65F);
        discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Age", age);
        tag.putBoolean("Empowered", empowered);
        tag.putBoolean("Stellar", stellar);
        tag.putInt("FrostDurationTicks", frostDurationTicks);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        age = Math.max(0, tag.getInt("Age"));
        empowered = tag.getBoolean("Empowered");
        stellar = tag.getBoolean("Stellar");
        if (tag.contains("FrostDurationTicks")) frostDurationTicks = Math.max(1, tag.getInt("FrostDurationTicks"));
    }
    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getAddEntityPacket() {
        return new net.minecraft.network.protocol.game.ClientboundAddEntityPacket(this);
    }
}
