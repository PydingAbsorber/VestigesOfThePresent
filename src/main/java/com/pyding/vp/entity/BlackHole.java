package com.pyding.vp.entity;

import com.pyding.vp.fabric.EntityData;

import com.pyding.vp.client.sounds.SoundRegistry;
import com.pyding.vp.item.vestiges.Atlas;
import com.pyding.vp.network.PacketHandler;
import com.pyding.vp.network.packets.SendEntityNbtToClient;
import com.pyding.vp.network.packets.SuckPacket;
import com.pyding.vp.util.ConfigHandler;
import com.pyding.vp.util.VPUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public class BlackHole extends Projectile {
    private static final EntityDataAccessor<Float> DATA_RADIUS = SynchedEntityData.defineId(BlackHole.class, EntityDataSerializers.FLOAT);

    public BlackHole(EntityType<? extends Projectile> pEntityType, Level pLevel) {
        super(pEntityType, pLevel);
    }
    float gravity;
    BlockPos pos;
    int ticks;

    public ServerPlayer serverPlayer;
    public BlackHole(Level pLevel, LivingEntity owner, float gravitation, BlockPos position,int time) {
        this(ModEntities.BLACK_HOLE.get(), pLevel);
        gravity = gravitation;
        pos = position;
        setOwner(owner);
        if (getOwner() instanceof ServerPlayer ownerPlayer) serverPlayer = ownerPlayer;
        EntityData.of(this).putFloat("VPGravity",gravitation);
        ticks = time;
        VPUtil.syncEntity(this);
    }
    @Override
    public void refreshDimensions() {
        super.refreshDimensions();
        this.setBoundingBox(new AABB(this.getX(), this.getY(), this.getZ(), this.getX() + 1.0, this.getY() + 1.0, this.getZ() + 1.0));
        this.makeBoundingBox();
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> pKey) {
        if (DATA_RADIUS.equals(pKey)) {
            this.refreshDimensions();
        }

        super.onSyncedDataUpdated(pKey);
    }
    @Override
    public EntityDimensions getDimensions(Pose pPose) {
        return EntityDimensions.scalable((1+gravity) * 2.0F, (1+gravity) * 2.0F);
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_RADIUS, 1.0F);
    }

    /** The hole lives longer with more Gravity, the stellar Atlas adds 10% for every creature caught. */
    public float lifeTicks() {
        float life = EntityData.of(this).getFloat("VPLife");
        return 5 * (EntityData.of(this).getFloat("VPGravity") / 2 + 16) * Math.max(1F, life);
    }

    /** Small with little Gravity; grows for the first second and shrinks for the last one. */
    public float visualScale(float partialTick) {
        float age = tickCount + partialTick;
        float size = Math.min(1F, Math.min(age, lifeTicks() - age) / 20F);
        if (size <= 0) return 0;
        return (3 + EntityData.of(this).getFloat("VPGravity") * 0.35F) * size * size * (3 - 2 * size);
    }

    @Override
    public void tick() {
        super.tick();
        float gravity = EntityData.of(this).getFloat("VPGravity")/2+15;
        double r = gravity+1;
        boolean despawn = tickCount > lifeTicks();
        double area = EntityData.of(this).contains("VPAbilityArea") ? Math.max(0.1D, EntityData.of(this).getDouble("VPAbilityArea")) : 1D;
        double effectRadius = r * area;
        if (!(getOwner() instanceof Player player)) {
            if (!level().isClientSide) discard();
            return;
        }
        if(tickCount <= 2 && !getCommandSenderWorld().isClientSide)
            PacketHandler.sendToAllAround(new SendEntityNbtToClient(EntityData.of(this),getId()),player);
        if (tickCount % 20 == 1)
            EntityData.of(this).putLong("VPAntiTP", System.currentTimeMillis() + 10000);
        setGlowingTag(true);
        for(LivingEntity entity: getCommandSenderWorld().getEntitiesOfClass(LivingEntity.class, new AABB(getX()+effectRadius,getY()+effectRadius,getZ()+effectRadius,getX()-effectRadius,getY()-effectRadius,getZ()-effectRadius))){
            if(!entity.getUUID().equals(player.getUUID()) && !VPUtil.isProtectedFromHit(player,entity)) {
                double safeDistance = Math.max(0.5D, entity.distanceTo(this));
                if(!VPUtil.isProtectedFromHit(player,entity))
                    VPUtil.suckToPos(entity, blockPosition(), r / (safeDistance * 2));
                if(entity instanceof ServerPlayer serverPlayer1)
                    PacketHandler.sendToClient(new SuckPacket((float) (r / (safeDistance * 2)),blockPosition()),serverPlayer1);
                if (entity.distanceTo(this) <= Math.max(10,gravity-10) * area && tickCount % Math.max(1, ConfigHandler.blackhole.get()) == 0) {
                    VPUtil.dealDamage(entity, player, player.damageSources().fellOutOfWorld(), (float) VPUtil.scalePower(10 / safeDistance, 3, player), 3);
                    VPUtil.addRadiance(Atlas.class, 1, player);
                }
            }
        }
        if (!getCommandSenderWorld().isClientSide) {
            if (despawn) {
                this.discard();
                for(LivingEntity entity: getCommandSenderWorld().getEntitiesOfClass(LivingEntity.class, new AABB(getX()+effectRadius,getY()+effectRadius,getZ()+effectRadius,getX()-effectRadius,getY()-effectRadius,getZ()-effectRadius))){
                    if(entity.getUUID() != player.getUUID() && !VPUtil.isProtectedFromHit(player,entity)) {
                        if (entity.distanceTo(this) <= Math.max(20,gravity+10) * area)
                            VPUtil.dealParagonDamage(entity,player,VPUtil.scalePower((10/(entity.distanceTo(this)+1f))*(gravity*10),3,player),3,true);
                    }
                }
                VPUtil.spawnParticles(player, ParticleTypes.EXPLOSION,r,20,0,0,0,0,false);
            }
            if ((tickCount - 1) % loopSoundDurationInTicks == 0) {
                this.playSound(SoundRegistry.BLACK_HOLE.get(), gravity, 1);
            }
            if (tickCount % 20 == 1 || despawn) VPUtil.syncEntity(this);
        }
        if(despawn) {
            discard();
        }
    }

    private static final int loopSoundDurationInTicks = 6 * 20;

    @Override
    public boolean displayFireAnimation() {
        return false;
    }
    @Override
    public net.minecraft.network.protocol.Packet<net.minecraft.network.protocol.game.ClientGamePacketListener> getAddEntityPacket() {
        return new net.minecraft.network.protocol.game.ClientboundAddEntityPacket(this);
    }
}
