package com.pyding.vp.entity;

import com.pyding.vp.client.sounds.SoundRegistry;
import com.pyding.vp.item.ModItems;
import com.pyding.vp.item.Vortex;
import com.pyding.vp.item.vestiges.Vestige;
import com.pyding.vp.network.PacketHandler;
import com.pyding.vp.network.packets.SendEntityNbtToClient;
import com.pyding.vp.util.ConfigHandler;
import com.pyding.vp.util.VPUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

public class VortexEntity extends Projectile {

    public VortexEntity(EntityType<? extends Projectile> pEntityType, Level pLevel) {
        super(pEntityType, pLevel);
    }

    public List<String> items = new ArrayList<>();
    public int frags = 0;

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {

    }

    @Override
    protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("VPItems", String.join(",", items));
        tag.putInt("VPFrags", frags);
        tag.putInt("VPAge", tickCount);
    }

    @Override
    protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput tag) {
        super.readAdditionalSaveData(tag);
        items.clear();
        for (String item : tag.getStringOr("VPItems", "").split(","))
            if (!item.isBlank()) items.add(item);
        frags = tag.getIntOr("VPFrags", 0);
        tickCount = tag.getIntOr("VPAge", 0);
    }

    public VortexEntity(Level pLevel, LivingEntity owner) {
        this(ModEntities.VORTEX.get(), pLevel);
        setOwner(owner);
    }
    @Override
    public void refreshDimensions() {
        super.refreshDimensions();
        this.setBoundingBox(new AABB(this.getX(), this.getY(), this.getZ(), this.getX() + 1.0, this.getY() + 1.0, this.getZ() + 1.0));
        this.makeBoundingBox();
    }

    @Override
    public EntityDimensions getDimensions(Pose pPose) {
        return EntityDimensions.scalable((1+items.size()) * 2.0F, (1+items.size()) * 2.0F);
    }

    @Override
    public void tick() {
        super.tick();
        if(level().isClientSide())
            return;
        float r = 5;
        Player player = getOwner() instanceof Player owner ? owner : null;
        int maxSize = Vortex.getItems().size()-ConfigHandler.vortexReduction.get();
        if(player == null) {
            // The owner left the game or the dimension: keep the collected items and wait.
            tickCount--;
            return;
        }
        if(tickCount <= 2 && !level().isClientSide())
            PacketHandler.sendToAllAround(new SendEntityNbtToClient(getPersistentData(),getId()),player);
        getPersistentData().putLong("VPAntiTP",System.currentTimeMillis()+10000);
        setGlowingTag(true);
        for(ItemEntity itemEntity: level().getEntitiesOfClass(ItemEntity.class, new AABB(getX()+r,getY()+r,getZ()+r,getX()-r,getY()-r,getZ()-r))){
            if(items.size() < maxSize) {
                boolean add = false;
                for (String element : ConfigHandler.repairObjects.get().toString().split(",")) {
                    if (itemEntity.getItem().getItem().getDescriptionId().contains(element)) {
                        add = true;
                        for(String item: items){
                            if(item.equals(itemEntity.getItem().getItem().getDescriptionId()))
                                add = false;
                        }
                    }
                }
                if(add) {
                    items.add(itemEntity.getItem().getItem().getDescriptionId());
                    itemEntity.discard();
                }
                if(itemEntity.getItem().getItem() instanceof Vestige vestige){
                    items.add(itemEntity.getItem().getItem().getDescriptionId());
                    itemEntity.discard();
                    if(vestige.isTripleStellar(itemEntity.getItem()))
                        frags += 120;
                    else if(vestige.isDoubleStellar(itemEntity.getItem()))
                        frags += 80;
                    else if(vestige.isStellar(itemEntity.getItem()))
                        frags += 10;
                    else frags += 2;
                }
            }
            else {
                if(tickCount % 20 == 0)
                    VPUtil.spawnParticles(player, ParticleTypes.GLOW_SQUID_INK,4,4,4,1,0,0,0);
                if(itemEntity.getItem().isDamageableItem()){
                    ItemStack stack = itemEntity.getItem();
                    stack.setDamageValue(0);
                    VPUtil.setNbt(stack,"VPUnbreak",true);
                    VPUtil.giveStack(stack,player);
                    itemEntity.discard();
                    discard();
                    if(frags > 0)
                        VPUtil.giveStack(new ItemStack(ModItems.STELLAR.get(),frags),player);
                    return;
                }
            }
        }
        this.getPersistentData().putString("VPVortexList",VPUtil.filterString(items.toString()));
        if ((tickCount - 1) % loopSoundDurationInTicks == 0) {
            this.playSound(SoundRegistry.BLACK_HOLE.get(), items.size()+5, 1);
        }
        VPUtil.syncEntity(this);
        if(tickCount > 5*60*20) {
            discard();
            player.addItem(new ItemStack(ModItems.VORTEX.get()));
        }
    }

    private static final int loopSoundDurationInTicks = 6 * 20;

    @Override
    public boolean displayFireAnimation() {
        return false;
    }
}
