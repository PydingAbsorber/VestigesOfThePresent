package com.pyding.vp.item.vestiges;

import com.pyding.vp.client.sounds.SoundRegistry;
import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import top.theillusivec4.curios.api.SlotContext;

import java.util.HashMap;
import java.util.Iterator;
import java.util.UUID;

public class Armor extends Vestige{
    public Armor(){
        super(com.pyding.vp.item.ModItems.properties("armor").stacksTo(1));
    }

    @Override
    public void dataInit(int vestigeNumber, ChatFormatting color, int specialCharges, int specialCd, int ultimateCharges, int ultimateCd, int specialMaxTime, int ultimateMaxTime, boolean hasDamage, ItemStack stack) {
        super.dataInit(11, ChatFormatting.RED, 4, 10, 1, 60, 60, 25, true, stack);
    }

    public java.util.Map<UUID,java.util.Map<TagKey<DamageType>,Integer>> damageSources = new java.util.concurrent.ConcurrentHashMap<>();

    /** Damage without a known tag (a hit of a mob, a cactus) is remembered by its own type. */
    private static java.util.List<TagKey<DamageType>> getAdaptTypes(DamageSource source){
        java.util.List<TagKey<DamageType>> types = VPUtil.getTypes(source);
        if(types.isEmpty())
            source.typeHolder().unwrapKey().map(key -> key.identifier()).ifPresent(id -> types.add(TagKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE, id)));
        return types;
    }

    public int getAbsorbPercent(DamageSource source, UUID uuid){
        for(TagKey<DamageType> type: getAdaptTypes(source)) {
            if (!damageSources.containsKey(uuid))
                damageSources.put(uuid, new java.util.concurrent.ConcurrentHashMap<>());
            if (!damageSources.get(uuid).containsKey(type))
                damageSources.get(uuid).put(type, 0);
            return damageSources.get(uuid).get(type);
        }
        return 0;
    }

    public void increaseAbsorb(DamageSource source, UUID uuid){
        for(TagKey<DamageType> type: getAdaptTypes(source)) {
            if (!damageSources.containsKey(uuid))
                damageSources.put(uuid, new java.util.concurrent.ConcurrentHashMap<>());
            if (!damageSources.get(uuid).containsKey(type))
                damageSources.get(uuid).put(type, 0);
            damageSources.get(uuid).put(type, Math.min(90, damageSources.get(uuid).get(type) + 5));
        }
    }

    public void clearDamage(UUID uuid){
        if(!damageSources.containsKey(uuid))
            damageSources.put(uuid, new java.util.concurrent.ConcurrentHashMap<>());
        for(TagKey<DamageType> type: damageSources.get(uuid).keySet()){
            damageSources.get(uuid).put(type,0);
        }
    }

    @Override
    public void doSpecial(long seconds, Player player, Level level, ItemStack stack) {
        VPUtil.play(player, SoundRegistry.FLESH.get());
        player.addEffect(new MobEffectInstance(VPUtil.getRandomEffect(false), 60 * 20));
        player.addEffect(new MobEffectInstance(VPUtil.getRandomEffect(false), 60 * 20));
        float debuffCount = 0;
        Iterator<MobEffectInstance> iterator = player.getActiveEffects().iterator();
        while (iterator.hasNext()) {
            MobEffectInstance effectInstance = iterator.next();
            MobEffect effect = effectInstance.getEffect().value();
            if (!effect.isBeneficial()) {
                debuffCount++;
            }
        }
        player.hurt(player.damageSources().cactus(),VPUtil.scalePower(VPUtil.getAttack(player,true)*(0.3f + debuffCount),11,player));
        VPUtil.setHealDebt(player,VPUtil.getHealDebt(player)+VPUtil.scalePower((debuffCount+4)/4*player.getMaxHealth()*0.4f,11,player));
        if(VPUtil.getHealDebt(player) > player.getMaxHealth()*6) {
            VPUtil.setNbt(stack,"VPArmor", getPain(stack) + VPUtil.scalePower(40f,11,player));
            VPUtil.addShield(player,VPUtil.scalePower(VPUtil.getNbtF(stack, "VPArmor")*0.1f,11,player),true);
        }
        VPUtil.spawnParticles(player, ParticleTypes.CRIMSON_SPORE,3,1,0,-0.1,0,0,false);
        super.doSpecial(seconds, player, level, stack); 
    }

    @Override
    public void doUltimate(long seconds, Player player, Level level, ItemStack stack) {
        VPUtil.play(player, SoundRegistry.FLESH2.get());
        VPUtil.spawnParticles(player, ParticleTypes.CRIT,3,1,0,0,0,0,false);
        super.doUltimate(seconds, player, level, stack);
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        if(slotContext.entity() instanceof Player player){
            long time = player.getPersistentData().getLongOr("VPArmorAdapt", 0L);
            if(time > 0) {
                if (time < System.currentTimeMillis()) {
                    clearDamage(player.getUUID());
                    player.getPersistentData().putLong("VPArmorAdapt",0);
                    VPUtil.sync(player);
                }
            } else player.getPersistentData().putLong("VPArmorAdapt",System.currentTimeMillis()+300000);
        }
        super.curioTick(slotContext, stack);
    }

    @Override
    public void ultimateEnds(Player player, ItemStack stack) {
        VPUtil.repairAll(player,(int)getPain(stack));
        VPUtil.setNbt(stack,"VPArmor",0);
        super.ultimateEnds(player, stack);
    }

    @Override
    public void curioSucks(Player player, ItemStack stack) {
        VPUtil.setNbt(stack,"VPArmor",0);
        super.curioSucks(player, stack);
    }

    public static float getPain(ItemStack stack){
        return VPUtil.getNbtF(stack, "VPArmor");
    }
}
