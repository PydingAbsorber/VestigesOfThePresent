package com.pyding.vp.entity.castle;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import java.util.UUID;

public final class CastleWallEntity extends Entity {
    private UUID castleId;
    private long expiresAt;
    public CastleWallEntity(EntityType<? extends CastleWallEntity> type, Level level) {
        super(type,level);
        setNoGravity(true); noPhysics=true; setInvulnerable(true); setSilent(true);
    }
    public void initialize(UUID castleId,long expiresAt) {
        this.castleId=castleId; this.expiresAt=expiresAt;
    }
    public boolean belongsTo(UUID id) { return id.equals(castleId); }
    @Override protected void defineSynchedData() {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {
        if(castleId!=null) tag.putUUID("Castle",castleId);
        tag.putLong("ExpiresAt",expiresAt);
    }
    @Override protected void readAdditionalSaveData(CompoundTag tag) {
        castleId=tag.hasUUID("Castle")?tag.getUUID("Castle"):null;
        expiresAt=tag.getLong("ExpiresAt");
    }
    @Override public boolean canBeCollidedWith() { return !isRemoved(); }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean canBeHitByProjectile() { return !isRemoved(); }
    @Override public boolean hurt(DamageSource source,float amount) { return false; }
    @Override public void tick() {
        super.tick(); setDeltaMovement(Vec3.ZERO);
        if(!level().isClientSide && (castleId==null || level().getGameTime()>=expiresAt)) discard();
    }
    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getAddEntityPacket() {
        return new net.minecraft.network.protocol.game.ClientboundAddEntityPacket(this);
    }
}
