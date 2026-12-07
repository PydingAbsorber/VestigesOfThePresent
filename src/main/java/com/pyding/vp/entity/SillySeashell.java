package com.pyding.vp.entity;



import com.pyding.vp.item.HeartyPearl;
import com.pyding.vp.item.ModItems;
import com.pyding.vp.util.VPUtil;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.EntityTypeTags;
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
import net.minecraft.world.entity.animal.fish.WaterAnimal;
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
    private static final List<EntityType<?>> AQUATIC_BOSSES = new ArrayList<>();
    private static boolean aquaticTypesLoaded;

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
        if(!player.level().isClientSide()) {
            ItemStack stack = player.getMainHandItem();
            if (stack.getItem() instanceof HeartyPearl && getPersistentData().getIntOr("VPPearls", 0) < 3) {
                stack.shrink(1);
                getPersistentData().putInt("VPPearls", getPersistentData().getIntOr("VPPearls", 0) + 1);
                if(getPersistentData().getIntOr("VPPearls", 0) == 3){
                    getPersistentData().putInt("VPWave", 1);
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
        if(level().isClientSide())
            return;
        if(tickCount % 4 == 0){
            VPUtil.spawnSphere(this,ParticleTypes.BUBBLE,15,3,0.1f);
        }
        if(this.getPersistentData().getIntOr("VPShellHeal", 0) >= 10){
            this.getPersistentData().putInt("VPShellHeal",0);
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
        if(getPersistentData().getIntOr("VPWave", 0) > 0) {
            int wave = getPersistentData().getIntOr("VPWave", 0);
            int entitiesPerWave = 3+wave;
            if(!getPersistentData().getBooleanOr("VPActivated", false)) {
                getPersistentData().putBoolean("VPActivated",true);
                startWave(wave,entitiesPerWave);
                VPUtil.syncEntity(this);
            } else if(getPersistentData().getIntOr("VPWaveKilled", 0) >= entitiesPerWave){
                if(wave == 10){
                    dropLoot();
                    return;
                }
                getPersistentData().putInt("VPWaveKilled",0);
                getPersistentData().putInt("VPWave",wave+1);
                clearWave();
                getPersistentData().putBoolean("VPActivated",false);
                VPUtil.syncEntity(this);
            } else if(tickCount % 100 == 0) {
                int missing = entitiesPerWave - getWaveEntities().size() - getPersistentData().getIntOr("VPWaveKilled", 0);
                if (missing > 0) startWave(wave, missing);
            }
        }
    }

    public List<LivingEntity> getWaveEntities(){
        List<LivingEntity> list = new ArrayList<>();
        for(LivingEntity entity: VPUtil.getEntitiesAround(this,40,40,40,false)){
            if(entity.getPersistentData().getBooleanOr("VPWaved", false))
                list.add(entity);
        }
        return list;
    }

    public void clearWave(){
        for(LivingEntity livingEntity: getWaveEntities())
            livingEntity.discard();
        double radius = 40;
        for(Object entity: level().getEntitiesOfClass(ShellHealEntity.class, new AABB(getX()+radius,getY()+radius,getZ()+radius,getX()-radius,getY()-radius,getZ()-radius))){
            if(entity instanceof ShellHealEntity shellHealEntity)
                shellHealEntity.discard();
        }
    }

    public void startWave(int wave, int entitiesPerWave){
        int shellHeals = 0;
        int radius = 25;
        for(Object entity: level().getEntitiesOfClass(ShellHealEntity.class, new AABB(getX()+radius,getY()+radius,getZ()+radius,getX()-radius,getY()-radius,getZ()-radius))){
            shellHeals++;
        }
        if(shellHeals < 10) {
            for (int i = 0; i < random.nextInt(7) + 10; i++) {
                ShellHealEntity shell = new ShellHealEntity(level());
                shell.setPos(getX(), getY(), getZ());
                if(VPUtil.placeAquaticEntity(shell, position(), 20))
                    level().addFreshEntity(shell);
            }
        }
        rebuildAquaticPools();
        if (AQUATIC_MONSTERS.isEmpty()) {
            getPersistentData().putInt("VPWave", 0);
            getPersistentData().putBoolean("VPActivated", false);
            return;
        }
        for (int attempts = 0, spawned = 0; spawned < entitiesPerWave && attempts < entitiesPerWave * 3 && !AQUATIC_MONSTERS.isEmpty(); attempts++) {
            EntityType<?> selected = (wave > 6 && random.nextDouble() < 0.1 && !AQUATIC_BOSSES.isEmpty())
                    ? AQUATIC_BOSSES.get(random.nextInt(AQUATIC_BOSSES.size()))
                    : AQUATIC_MONSTERS.get(random.nextInt(AQUATIC_MONSTERS.size()));
            Entity entity;
            try {
                entity = selected.create(level(), net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
            } catch (LinkageError | RuntimeException error) {
                com.pyding.vp.VestigesOfThePresent.LOGGER.warn("Skipping broken Silly Seashell mob {}: {}", selected, error.toString());
                AQUATIC_MONSTERS.remove(selected);
                AQUATIC_BOSSES.remove(selected);
                continue;
            }
            if (!(entity instanceof Monster monster)) continue;
            if (!VPUtil.placeAquaticEntity(monster, position(), 15)) continue;
            monster.getPersistentData().putBoolean("VPWaved", true);
            monster.setGlowingTag(true);
            if (!level().addFreshEntity(monster)) continue;
            monster.addEffect(new MobEffectInstance(MobEffects.GLOWING, 99999));
            monster.targetSelector.addGoal(0, new NearestAttackableTargetGoal<>(monster, SillySeashell.class, true));
            monster.setTarget(this);
            monster.setLastHurtByMob(this);
            if (random.nextDouble() < 0.1 && !VPUtil.isBoss(monster)) VPUtil.boostEntity(monster, 2, 200, 100);
            spawned++;
        }
    }

    private void rebuildAquaticPools() {
        if (aquaticTypesLoaded) return;
        aquaticTypesLoaded = true;
        AQUATIC_MONSTERS.clear();
        AQUATIC_BOSSES.clear();
        for (EntityType<?> type : VPUtil.getEntitiesListOfType(MobCategory.MONSTER)) {
            if (isValidAquaticWaveType(type)) AQUATIC_MONSTERS.add(type);
        }
        for (EntityType<?> type : VPUtil.bossList) {
            if (isValidAquaticWaveType(type)) AQUATIC_BOSSES.add(type);
        }
    }

    private boolean isValidAquaticWaveType(EntityType<?> type) {
        if (type != EntityType.DROWNED && type != EntityType.GUARDIAN && type != EntityType.ELDER_GUARDIAN && !type.builtInRegistryHolder().is(EntityTypeTags.AQUATIC)) return false;
        try {
            Entity entity = type.create(level(), net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
            return entity instanceof Monster;
        } catch (LinkageError | RuntimeException ignored) {
            return false;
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
                VPUtil.getCap(player).setChallenge(23,player);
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
        if (!list.isEmpty() && list.get(random.nextInt(list.size())).create(player.level(), net.minecraft.world.entity.EntitySpawnReason.TRIGGERED) instanceof LivingEntity livingEntity)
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
