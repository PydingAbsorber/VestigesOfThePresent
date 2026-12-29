package com.pyding.vp.entity;

import com.pyding.vp.fabric.EntityData;

import com.pyding.vp.util.VPUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

public class CloudEntity extends Projectile {

    public CloudEntity(EntityType<? extends Projectile> pEntityType, Level pLevel) {
        super(pEntityType, pLevel);
    }


    public CloudEntity(Level pLevel, LivingEntity owner) {
        this(ModEntities.CLOUD_ENTITY.get(), pLevel);
        setOwner(owner);
    }
    @Override
    public void refreshDimensions() {
        super.refreshDimensions();
        this.setBoundingBox(new AABB(this.getX(), this.getY(), this.getZ(), this.getX() + 1.0, this.getY() + 1.0, this.getZ() + 1.0));
        this.makeBoundingBox();
    }


    @Override
    protected void defineSynchedData() {

    }

    @Override
    public void tick() {
        super.tick();
        if(this.getCommandSenderWorld().isClientSide)
            return;
        LivingEntity entity = (LivingEntity) getOwner();
        double r = 10 * (EntityData.of(this).contains("VPAbilityArea") ? Math.max(0.1D, EntityData.of(this).getDouble("VPAbilityArea")) : 1D);
        Player player = null;
        if(tickCount % 20 == 0 && entity != null) {
            for(LivingEntity livingEntity: getCommandSenderWorld().getEntitiesOfClass(LivingEntity.class, new AABB(getX()+r,getY()+r,getZ()+r,getX()-r,getY()-r,getZ()-r))){
                if(livingEntity != entity && livingEntity != null){
                    if(livingEntity instanceof Player player1) {
                        player = player1;
                        if(player.isCreative())
                            continue;
                    }
                    livingEntity.addEffect(new MobEffectInstance(MobEffects.POISON,255,255));
                    livingEntity.hurtTime = 0;
                    VPUtil.equipmentDurability(5,livingEntity);
                    if(entity instanceof Player owner)
                        VPUtil.dealDamage(livingEntity,owner,owner.damageSources().indirectMagic(livingEntity,owner),VPUtil.scalePower(60f,17,owner),2);
                    else if(entity.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE))
                        livingEntity.hurt(entity.damageSources().magic(), (float) (entity.getAttribute(Attributes.ATTACK_DAMAGE).getValue()*0.5));
                }
            }
        }
        if(tickCount % 2 == 0) {
            VPUtil.spawnSphere(this, ParticleTypes.COMPOSTER, 30, 5, 0);
        }
        if(tickCount > 20*20) {
            discard();
            kill();
        }
        if(tickCount % 4 == 0 && player != null)
            VPUtil.suckToPos(this,player.blockPosition(),3);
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
