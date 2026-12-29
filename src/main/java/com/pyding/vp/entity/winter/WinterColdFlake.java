package com.pyding.vp.entity.winter;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

public class WinterColdFlake extends Entity {
    private UUID owner;
    private int missingOwnerTicks;

    public WinterColdFlake(EntityType<? extends WinterColdFlake> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public void setOwner(UUID owner) { this.owner = owner; }
    public UUID getOwnerUUID() { return owner; }
    public float spin(float partialTick) { return (tickCount + partialTick) * 8F; }

    @Override protected void defineSynchedData() {}
    @Override public boolean isPushable() { return false; }
    @Override public boolean isPickable() { return false; }
    @Override public boolean hurt(DamageSource source, float amount) { return false; }
    @Override public boolean canChangeDimensions() { return false; }
    @Override public void move(net.minecraft.world.entity.MoverType type, Vec3 movement) {}
    @Override public boolean isPushedByFluid() { return false; }
    @Override public net.minecraft.world.level.material.PushReaction getPistonPushReaction() { return net.minecraft.world.level.material.PushReaction.IGNORE; }
    @Override public boolean isAttackable() { return false; }

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(Vec3.ZERO);
        if (!(level() instanceof ServerLevel level)) return;
        if (owner == null) { discard(); return; }
        Entity entity = level.getEntity(owner);
        if (entity == null) {
            if (++missingOwnerTicks >= 100) discard();
            return;
        }
        missingOwnerTicks = 0;
        if (!(entity instanceof WinterSnowman snowman) || !snowman.ownsColdFlake(getUUID())) {
            discard();
            return;
        }
        if (tickCount % 20 == 0 && (level.getBlockCollisions(this, getBoundingBox()).iterator().hasNext()
                || level.containsAnyLiquid(getBoundingBox()))) {
            discard();
            return;
        }
        if (tickCount % 5 != 0) return;
        Vec3 center = position().add(0, 0.35, 0);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(1), Player::isAlive)) {
            if (player.isSpectator() || player.position().add(0, 0.65, 0).distanceToSqr(center) > 2.25) continue;
            if (level.clip(new ClipContext(player.getEyePosition(), center, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() != HitResult.Type.MISS) continue;
            snowman.collectColdFlake(this, player);
            return;
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (reason.shouldDestroy() && !level().isClientSide && owner != null && level() instanceof ServerLevel level && level.getEntity(owner) instanceof WinterSnowman snowman) {
            snowman.unregisterColdFlake(getUUID());
        }
        super.remove(reason);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (owner != null) tag.put("Owner", NbtUtils.createUUID(owner));
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (tag.hasUUID("Owner")) owner = tag.getUUID("Owner");
    }
    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getAddEntityPacket() {
        return new net.minecraft.network.protocol.game.ClientboundAddEntityPacket(this);
    }
}
