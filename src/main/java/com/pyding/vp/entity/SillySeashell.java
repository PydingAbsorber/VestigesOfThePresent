package com.pyding.vp.entity;

import com.pyding.vp.fabric.EntityData;

import com.pyding.vp.capability.VestigeCapProvider;



import com.pyding.vp.item.HeartyPearl;
import com.pyding.vp.item.ModItems;
import com.pyding.vp.util.VPUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class SillySeashell extends WaterAnimal {
    private static final List<EntityType<?>> AQUATIC_MONSTERS = new ArrayList<>();
    private static boolean aquaticTypesLoaded;

    private boolean isAquaticMonster(EntityType<?> type) {
        try {
            return type.create(level()) instanceof Monster monster && monster.getMobType() == MobType.WATER;
        } catch (RuntimeException | LinkageError error) {
            com.pyding.vp.VestigesOfThePresent.LOGGER.warn("Skipping incompatible aquatic mob {}: {}", type, error.toString());
            return false;
        }
    }

    public SillySeashell(EntityType<? extends WaterAnimal> p_33002_, Level p_33003_) {
        super(p_33002_, p_33003_);
    }
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 1000)
                .add(Attributes.ARMOR, 20)
                .add(Attributes.MOVEMENT_SPEED, 0)
                .add(Attributes.ARMOR_TOUGHNESS, 15)
                .add(Attributes.KNOCKBACK_RESISTANCE, 100)
                .add(Attributes.FOLLOW_RANGE, 255);
    }


    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(2,new LookAtPlayerGoal(this, Player.class,15f));
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if(!player.level().isClientSide) {
            ItemStack stack = player.getMainHandItem();
            if (stack.getItem() instanceof HeartyPearl && EntityData.of(this).getInt("VPPearls") < 3) {
                stack.shrink(1);
                EntityData.of(this).putInt("VPPearls", EntityData.of(this).getInt("VPPearls") + 1);
                if(EntityData.of(this).getInt("VPPearls") == 3){
                    EntityData.of(this).putInt("VPWave", 1);
                    VPUtil.addShield(this, 100, true);
                }
                VPUtil.syncEntity(this);
            }
        }
        return super.mobInteract(player,hand);
    }

    @Override
    public void tick() {
        super.tick();
        if(getCommandSenderWorld().isClientSide)
            return;
        if(tickCount % 4 == 0){
            VPUtil.spawnSphere(this,ParticleTypes.BUBBLE,15,3,0.1f);
        }
        if(EntityData.of(this).getInt("VPShellHeal") >= 10){
            EntityData.of(this).putInt("VPShellHeal",0);
            this.heal(100);
            VPUtil.addShield(this,100,true);
        }
        if(tickCount % 20 == 0){
            for(LivingEntity entity: VPUtil.getEntitiesAround(this,40,40,40,false)){
                if(entity instanceof Monster monster){
                    monster.setTarget(this);
                    monster.setLastHurtByMob(this);
                }
            }
        }
        if(EntityData.of(this).getInt("VPWave") > 0) {
            int wave = EntityData.of(this).getInt("VPWave");
            int entitiesPerWave = 3+wave;
            if(!EntityData.of(this).getBoolean("VPActivated")) {
                EntityData.of(this).putBoolean("VPActivated",true);
                startWave(wave,entitiesPerWave);
                VPUtil.syncEntity(this);
            } else if(EntityData.of(this).getInt("VPWaveKilled") >= entitiesPerWave){
                if(wave == 10){
                    dropLoot();
                    return;
                }
                EntityData.of(this).putInt("VPWaveKilled",0);
                EntityData.of(this).putInt("VPWave",wave+1);
                clearWave();
                EntityData.of(this).putBoolean("VPActivated",false);
                VPUtil.syncEntity(this);
            } else if(tickCount % 20 == 0 && (getWaveEntities().size()+EntityData.of(this).getInt("VPWaveKilled")) < entitiesPerWave) {
                clearWave();
                for(LivingEntity livingEntity: VPUtil.getEntitiesAround(this,25,25,25,false)){
                    if(livingEntity instanceof Player player)
                        player.sendSystemMessage(Component.literal("Not enough monsters to complete the wave, restarting..."));
                }
                startWave(wave,entitiesPerWave);
            }
        }
    }

    public List<LivingEntity> getWaveEntities(){
        List<LivingEntity> list = new ArrayList<>();
        for(LivingEntity entity: VPUtil.getEntitiesAround(this,40,40,40,false)){
            if(EntityData.of(entity).getBoolean("VPWaved"))
                list.add(entity);
        }
        return list;
    }

    public void clearWave(){
        for(LivingEntity livingEntity: getWaveEntities())
            livingEntity.discard();
        double radius = 40;
        for(Object entity: getCommandSenderWorld().getEntitiesOfClass(ShellHealEntity.class, new AABB(getX()+radius,getY()+radius,getZ()+radius,getX()-radius,getY()-radius,getZ()-radius))){
            if(entity instanceof ShellHealEntity shellHealEntity)
                shellHealEntity.discard();
        }
    }

    public void startWave(int wave, int entitiesPerWave){
        int shellHeals = 0;
        int radius = 25;
        for(Object entity: getCommandSenderWorld().getEntitiesOfClass(ShellHealEntity.class, new AABB(getX()+radius,getY()+radius,getZ()+radius,getX()-radius,getY()-radius,getZ()-radius))){
            shellHeals++;
        }
        if(shellHeals < 10) {
            for (int i = 0; i < random.nextInt(7) + 10; i++) {
                ShellHealEntity shell = new ShellHealEntity(getCommandSenderWorld());
                shell.setPos(getX(), getY(), getZ());
                if(VPUtil.teleportRandomly(shell, 20, true))
                    getCommandSenderWorld().addFreshEntity(shell);
            }
        }
        if (!aquaticTypesLoaded) {
            aquaticTypesLoaded = true;
            for (EntityType<?> type : VPUtil.getEntitiesListOfType(MobCategory.MONSTER)) {
                if (isAquaticMonster(type)) AQUATIC_MONSTERS.add(type);
            }
        }
        if (AQUATIC_MONSTERS.isEmpty()) {
            EntityData.of(this).putInt("VPWave", 0);
            EntityData.of(this).putBoolean("VPActivated", false);
            return;
        }
        List<EntityType<?>> bossList = new ArrayList<>();
        if (wave > 6) {
            for (EntityType<?> type : VPUtil.bossList) {
                if (AQUATIC_MONSTERS.contains(type)) bossList.add(type);
            }
        }
        for (int i = 0; i < entitiesPerWave; i++) {
            if (AQUATIC_MONSTERS.isEmpty()) break;
            Entity entity;
            EntityType<?> selected = (wave > 6 && random.nextDouble() < 0.1 && !bossList.isEmpty())
                    ? bossList.get(random.nextInt(bossList.size()))
                    : AQUATIC_MONSTERS.get(random.nextInt(AQUATIC_MONSTERS.size()));
            try {
                entity = selected.create(getCommandSenderWorld());
            } catch (LinkageError | RuntimeException error) {
                com.pyding.vp.VestigesOfThePresent.LOGGER.warn("Skipping broken Silly Seashell mob {}: {}", selected, error.toString());
                AQUATIC_MONSTERS.remove(selected);
                bossList.remove(selected);
                continue;
            }
            if (entity == null) continue;
            entity.setPos(getX(),getY(),getZ());
            VPUtil.teleportRandomly(entity,15,true);
            EntityData.of(entity).putBoolean("VPWaved",true);
            getCommandSenderWorld().addFreshEntity(entity);
            if(entity instanceof Monster monster){
                monster.addEffect(new MobEffectInstance(MobEffects.GLOWING,99999));
                monster.goalSelector.addGoal(0, new NearestAttackableTargetGoal<>(monster, SillySeashell.class, true));
                monster.setTarget(this);
                monster.setLastHurtByMob(this);
                if(random.nextDouble() < 0.1 && !VPUtil.isBoss(monster))
                    VPUtil.boostEntity(monster,2,200,100);
            }
        }
    }

    public void dropLoot(){
        clearWave();
        VPUtil.spawnSphere(this,ParticleTypes.BUBBLE,20,3,0.2f);
        VPUtil.spawnSphere(this,ParticleTypes.BUBBLE,20,5,0.5f);
        VPUtil.spawnSphere(this,ParticleTypes.BUBBLE,20,4,1f);
        VPUtil.spawnSphere(this,ParticleTypes.BUBBLE_COLUMN_UP,20,4,0.2f);
        int count = 0;
        Player solo = null;
        for(LivingEntity entity: VPUtil.getEntitiesAround(this,40,40,40,false)){
            if(entity instanceof Player player){
                count++;
                solo = player;
                randomLoot(player);
                VestigeCapProvider.get(player).ifPresent(vpCap -> vpCap.setChallenge(23,player));
            }
        }
        if(count == 1 && VPUtil.hasVestige(ModItems.PEARL.get(), solo)){
            randomLoot(solo);
        }
        this.discard();
        VPUtil.deadInside(this);
    }

    public void randomLoot(Player player){
        Random random = new Random();
        if (random.nextDouble() < VPUtil.getChance(0.05, player))
            VPUtil.giveStack(new ItemStack(ModItems.PEARL.get()), player);
        VPUtil.giveStack(new ItemStack(ModItems.SEASHELL.get()),player);
        VPUtil.giveStack(new ItemStack(ModItems.STELLAR.get(),random.nextInt(4)+4),player);
        for(int i = 0; i < 20; i++){
            VPUtil.giveStack(VPUtil.getFishDrop(player),player);
        }
        List<EntityType> list = new ArrayList<>();
        if(random.nextDouble() < VPUtil.getChance(0.1,player)){
            list.addAll(VPUtil.bossList);
        }
        else list.addAll(VPUtil.getEntitiesList());
        if (!list.isEmpty() && list.get(random.nextInt(list.size())).create(player.getCommandSenderWorld()) instanceof LivingEntity livingEntity)
            VPUtil.dropEntityLoot(livingEntity,player,false);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource p_33034_) {
        return super.getHurtSound(p_33034_);
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return super.getAmbientSound();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return super.getDeathSound();
    }
}
