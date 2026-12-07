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
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {}
    @Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput tag) {
        if(castleId!=null) tag.store("Castle", net.minecraft.core.UUIDUtil.CODEC, castleId);
        tag.putLong("ExpiresAt",expiresAt);
    }
    @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput tag) {
        castleId=tag.read("Castle", net.minecraft.core.UUIDUtil.CODEC).isPresent()?tag.read("Castle", net.minecraft.core.UUIDUtil.CODEC).orElseThrow():null;
        expiresAt=tag.getLongOr("ExpiresAt", 0L);
    }
    @Override public boolean canBeCollidedWith(net.minecraft.world.entity.Entity other) { return !isRemoved(); }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean canBeHitByProjectile() { return !isRemoved(); }
    @Override public boolean hurtServer(net.minecraft.server.level.ServerLevel level, DamageSource source, float amount) { return false; }
    @Override public void tick() {
        super.tick(); setDeltaMovement(Vec3.ZERO);
        if(!level().isClientSide() && (castleId==null || level().getGameTime()>=expiresAt)) discard();
    }
}
