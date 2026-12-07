package com.pyding.vp.entity.castle;

import com.pyding.vp.entity.ModEntities;
import com.pyding.vp.util.VPUtil;
import com.pyding.vp.util.FreezeMechanics;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.*;

public final class IceCastleEntity extends Entity {
    private static final EntityDataAccessor<String> OWNER = SynchedEntityData.defineId(IceCastleEntity.class,EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Long> STARTS = SynchedEntityData.defineId(IceCastleEntity.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> EXPIRES = SynchedEntityData.defineId(IceCastleEntity.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<String> FOUNDATION = SynchedEntityData.defineId(IceCastleEntity.class,EntityDataSerializers.STRING);
    private String cachedFoundation = "";
    private CastleGeometry.Blueprint cachedBlueprint = CastleGeometry.BASE;
    private long lastPulseAge = 0;
    private double auraScale = 1D;
    private long nextWallCheckAge;
    private int loadedChunkMask = -1;
    private final Set<BlockPos> wallPositions = new HashSet<>();
    private List<WallPlan> wallPlan = List.of();
    private CastleGeometry.Blueprint plannedBlueprint;
    private BlockPos plannedOrigin;
    private record WallPlan(BlockPos pos, int landTick, boolean foundation) {}
    private static final int WALL_REPAIR_INTERVAL = 10;
    public IceCastleEntity(EntityType<? extends IceCastleEntity> type, Level level) {
        super(type,level);
        setNoGravity(true); noPhysics=true; setInvulnerable(true); setSilent(true);
    }
    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(OWNER,"");builder.define(STARTS,0L);builder.define(EXPIRES,0L);builder.define(FOUNDATION,"");
    }
    
    public CastleGeometry.Blueprint getBlueprint() {
        String profile=entityData.get(FOUNDATION);
        if(!profile.equals(cachedFoundation)) {
            cachedBlueprint=CastleGeometry.blueprint(profile);
            cachedFoundation=profile;
        }
        return cachedBlueprint;
    }
    private static String sampleFoundation(ServerLevel level,BlockPos center) {
        int available=center.getY()-level.getMinY();
        return CastleGeometry.encodeFoundation((x,z)->CastleGeometry.scanDepth(available,d->{
            BlockPos p=center.offset(x,-d,z);
            return level.getBlockState(p).isCollisionShapeFullBlock(level,p);
        }));
    }
    public UUID getOwnerUUID() { String value = entityData.get(OWNER); return value.isEmpty() ? null : UUID.fromString(value); }
    public Player getOwner() { UUID id=getOwnerUUID();return id==null?null:level().getPlayerByUUID(id); }
    public long getExpiresAt() { return entityData.get(EXPIRES); }
    public long getLifetimeTicks() { return getExpiresAt()-entityData.get(STARTS); }
    public long getAgeInTicks() { return level().getGameTime()-entityData.get(STARTS); }
    public BlockPos origin() { return blockPosition(); }
    @Override public boolean isPickable() { return false; }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean canBeHitByProjectile() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean canBeCollidedWith(net.minecraft.world.entity.Entity other) { return false; }
    @Override public boolean hurtServer(net.minecraft.server.level.ServerLevel level, DamageSource source, float amount) { return false; }
    @Override public void tick() {
        super.tick(); setDeltaMovement(Vec3.ZERO);
        if (!(level() instanceof ServerLevel server)) return;
        if (getOwnerUUID()==null || getExpiresAt()==0) { discard(); return; }
        long age=getAgeInTicks();
        long lifetime=getLifetimeTicks();
        if (age > lifetime) { discard(); return; }
        if (CastleGeometry.frostPulse(age,lifetime) && lastPulseAge!=age) {
            lastPulseAge=age;
            frostPulse(server);
        }
        if (age >= lifetime) { discard(); return; }
        int chunkMask = loadedChunks(server);
        boolean repair = age >= nextWallCheckAge || chunkMask != loadedChunkMask;
        if (age <= CastleGeometry.BUILD_TICKS || repair) {
            ensureWalls(server, age, repair);
            if (repair) {
                nextWallCheckAge = age + WALL_REPAIR_INTERVAL;
                loadedChunkMask = chunkMask;
            }
        }
    }
    private int loadedChunks(ServerLevel server) {
        BlockPos p = origin();
        int r = CastleGeometry.RADIUS;
        int mask = 0;
        int bit = 1;
        for (int x = (p.getX() - r) >> 4; x <= (p.getX() + r) >> 4; x++) {
            for (int z = (p.getZ() - r) >> 4; z <= (p.getZ() + r) >> 4; z++) {
                if (server.hasChunk(x, z)) mask |= bit;
                bit <<= 1;
            }
        }
        return mask;
    }

    private AABB wallBounds() {
        BlockPos p=origin();
        int r=CastleGeometry.RADIUS;
        return new AABB(p.getX()-r,p.getY()-getBlueprint().depth(),p.getZ()-r,p.getX()+r+1,p.getY()+CastleGeometry.HEIGHT,p.getZ()+r+1);
    }
    
    private void ensureWalls(ServerLevel server, long age, boolean repair) {
        CastleGeometry.Blueprint blueprint = getBlueprint();
        BlockPos center = origin();
        if (plannedBlueprint != blueprint || !center.equals(plannedOrigin)) {
            List<WallPlan> plan = new ArrayList<>(blueprint.cells().size());
            for (CastleGeometry.Cell c : blueprint.cells())
                plan.add(new WallPlan(center.offset(c.x(), c.y(), c.z()), CastleGeometry.landTick(c), c.y() < 0));
            plan.sort(Comparator.comparingInt(WallPlan::landTick));
            wallPlan = plan;
            plannedBlueprint = blueprint;
            plannedOrigin = center;
            repair = true;
        }
        if (repair) {
            wallPositions.clear();
            for (CastleWallEntity wall : server.getEntitiesOfClass(CastleWallEntity.class, wallBounds(), w -> w.belongsTo(getUUID()))) {
                if (!wallPositions.add(wall.blockPosition())) wall.discard();
            }
        }
        for (WallPlan cell : wallPlan) {
            if (cell.landTick() > age) break;
            BlockPos pos = cell.pos();
            if (wallPositions.contains(pos) || !server.hasChunkAt(pos) || server.isOutsideBuildHeight(pos)) continue;
            if (cell.foundation() && server.getBlockState(pos).isCollisionShapeFullBlock(server, pos)) continue;
            CastleWallEntity wall = new CastleWallEntity(ModEntities.CASTLE_WALL.get(), server);
            wall.setPos(pos.getX()+0.5, pos.getY(), pos.getZ()+0.5);
            wall.initialize(getUUID(), getExpiresAt());
            if (server.addFreshEntity(wall)) wallPositions.add(pos);
        }
    }
    private void frostPulse(ServerLevel server) {
        Player owner=getOwner();
        if (owner==null || !owner.isAlive() || owner.isSpectator()) return;
        DamageSource source=owner.damageSources().freeze();
        float damagePercent=VPUtil.scalePower(CastleGeometry.FROST_DAMAGE_PERCENT,27,owner);
        BlockPos p=origin();
        double lo=CastleGeometry.AURA_MIN_XZ*auraScale,hi=CastleGeometry.AURA_MAX_XZ*auraScale;
        double bottom=CastleGeometry.AURA_MIN_Y*auraScale, top=CastleGeometry.AURA_MAX_Y*auraScale;
        AABB interior=new AABB(p.getX()+lo,p.getY()+bottom,p.getZ()+lo,
            p.getX()+hi,p.getY()+top,p.getZ()+hi);
        for(LivingEntity target:server.getEntitiesOfClass(LivingEntity.class,interior,e->e.isAlive()&&!e.isSpectator())) {
            if(!CastleGeometry.inside((target.getX()-p.getX())/auraScale,(target.getY()-p.getY())/auraScale,(target.getZ()-p.getZ())/auraScale)) continue;
            if(target instanceof com.pyding.vp.entity.winter.WinterSnowman) {
                FreezeMechanics.applyFreezing(target,false,FreezeMechanics.BASE_FULL_FROST_TICKS);
                continue;
            }
            if(target==owner || VPUtil.isProtectedFromHit(owner,target)
                    || target instanceof Player player && !owner.canHarmPlayer(player)) {
                FreezeMechanics.applyFreezing(target,false,FreezeMechanics.BASE_FULL_FROST_TICKS);
                continue;
            }

            if(target.canFreeze()) target.setTicksFrozen(Math.max(target.getTicksFrozen(),Math.max(0,target.getTicksRequiredToFreeze()-1)));
            target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,CastleGeometry.SLOW_TICKS,CastleGeometry.SLOW_AMPLIFIER,false,true,true));
            VPUtil.dealDamage(target,owner,source,damagePercent,3);
            if (target.isAlive()) FreezeMechanics.applyFreezing(target,true,FreezeMechanics.BASE_FULL_FROST_TICKS,owner);
        }
    }
    @Override public void remove(RemovalReason reason) {
        if (reason.shouldDestroy() && level() instanceof ServerLevel server) cleanup(server);
        super.remove(reason);
    }
    private void cleanup(ServerLevel server) {
        for(CastleWallEntity wall:server.getEntitiesOfClass(CastleWallEntity.class,wallBounds(),w->w.belongsTo(getUUID()))) wall.discard();
    }
    @Override protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput tag) {
        if (getOwnerUUID()!=null) tag.store("Owner", net.minecraft.core.UUIDUtil.CODEC, getOwnerUUID());
        tag.putLong("StartsAt",entityData.get(STARTS));
        tag.putLong("ExpiresAt",getExpiresAt());
        tag.putLong("LastPulseAge",lastPulseAge);
        tag.putDouble("AuraScale",auraScale);
        tag.putString("Foundation",entityData.get(FOUNDATION));
    }
    @Override protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput tag) {
        entityData.set(OWNER,tag.read("Owner", net.minecraft.core.UUIDUtil.CODEC).map(UUID::toString).orElse(""));
        entityData.set(EXPIRES,tag.getLongOr("ExpiresAt", 0L));
        entityData.set(STARTS,tag.keySet().contains("StartsAt") ? tag.getLongOr("StartsAt", 0L) : getExpiresAt()-CastleGeometry.LIFETIME);
        lastPulseAge=tag.getLongOr("LastPulseAge", 0L);
        auraScale=tag.keySet().contains("AuraScale") ? Math.max(0.1D, tag.getDoubleOr("AuraScale", 0.0D)) : 1D;

        entityData.set(FOUNDATION,tag.getStringOr("Foundation", ""));
    }
    
    public static boolean canSummon(ServerPlayer owner) {
        ServerLevel level=owner.level();
        BlockPos center=owner.blockPosition();
        for (CastleGeometry.Cell c:CastleGeometry.CELLS) {
            BlockPos p=center.offset(c.x(),c.y(),c.z());
            if (level.isOutsideBuildHeight(p) || !level.getWorldBorder().isWithinBounds(p))
                return false;
        }
        return true;
    }
    public static Component summon(ServerPlayer owner,long durationMillis, double auraScale) {
        if (!canSummon(owner)) return Component.translatable("vp.castle.bounds");
        ServerLevel level=owner.level();
        BlockPos center=owner.blockPosition();
        IceCastleEntity castle=new IceCastleEntity(ModEntities.ICE_CASTLE.get(),level);
        castle.setPos(center.getX()+0.5,center.getY(),center.getZ()+0.5);
        castle.auraScale = Math.max(0.1D, auraScale);
        castle.entityData.set(OWNER,owner.getUUID().toString());
        long start=level.getGameTime();
        castle.entityData.set(STARTS,start);
        castle.entityData.set(EXPIRES,start+CastleGeometry.durationTicks(durationMillis));
        castle.entityData.set(FOUNDATION,sampleFoundation(level,center));
        return level.addFreshEntity(castle)?null:Component.translatable("vp.castle.failed");
    }
}
