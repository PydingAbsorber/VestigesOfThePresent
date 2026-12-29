package com.pyding.vp.events;

import com.pyding.vp.util.ForgeCompat;
import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.capability.VestigeCap;
import com.pyding.vp.capability.VestigeCapProvider;
import com.pyding.vp.client.sounds.SoundRegistry;
import com.pyding.vp.commands.VPCommands;
import com.pyding.vp.effects.VPEffects;
import com.pyding.vp.entity.EasterEggEntity;
import com.pyding.vp.entity.HungryOyster;
import com.pyding.vp.entity.ModEntities;
import com.pyding.vp.entity.SillySeashell;
import com.pyding.vp.item.*;
import com.pyding.vp.item.accessories.Accessory;
import com.pyding.vp.item.vestiges.*;
import com.pyding.vp.mixin.LivingEntityVzlom;
import com.pyding.vp.mixin.MobEntityVzlom;
import com.pyding.vp.network.PacketHandler;
import com.pyding.vp.network.packets.*;
import com.pyding.vp.util.ConfigHandler;
import com.pyding.vp.util.LeaderboardUtil;
import com.pyding.vp.util.ServerConfig;
import com.pyding.vp.util.TameChallenge;
import com.pyding.vp.util.VPUtil;
import com.pyding.vp.util.VanillaChallenges;
import com.pyding.vp.util.WelcomeBookData;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.TropicalFish;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.CommandEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.enchanting.EnchantmentLevelSetEvent;
import net.minecraftforge.event.entity.*;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.*;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.TickEvent.ServerTickEvent;

import java.util.*;

@EventBusSubscriber(modid = VestigesOfThePresent.MODID)
public class EventHandler {
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void damageEventLowest(LivingDamageEvent event){
        if(!event.isCanceled()) {
            LivingEntity entity = event.getEntity();
            if(entity instanceof ServerPlayer flying && (Ball.isFlying(flying) || CatEars.isSafe(flying)) && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                event.setCanceled(true);
                return;
            }
            if(VPUtil.isNpc(entity.getType())) {
                event.setCanceled(true);
                event.setAmount(0);
            }
            CompoundTag tag = entity.getPersistentData();
            VPUtil.damageAdoption(entity, event);
            Random random = new Random();
            if(VPUtil.hasLyra(entity,8))
                event.setAmount(event.getAmount()*(1-Math.min(0.95f,0.95f*VPUtil.lyraPower(entity))));
            if (entity.getPersistentData().getBoolean("VPKillerQueen") && event.getSource().is(DamageTypeTags.IS_EXPLOSION)) {
                entity.getPersistentData().putBoolean("VPKillerQueen", false);
                event.setAmount((float) (event.getAmount() * (1+ConfigHandler.killerRes.get()/10)));
            }
            if (entity.getPersistentData().getLong("VPFlowerStellar") > System.currentTimeMillis() && VPUtil.isDamagePhysical(event.getSource()) && VPUtil.getShield(entity) > 0) {
                event.setAmount(event.getAmount()*0.1f);
            }
            if (event.getSource() == null)
                return;
            boolean astralAttacker = (event.getSource().getEntity() != null && event.getSource().getEntity().getPersistentData().getLong("VPAstral") > System.currentTimeMillis());
            if(entity.getPersistentData().getLong("VPAstral") > System.currentTimeMillis() || astralAttacker){
                if(event.getSource().is(DamageTypes.MAGIC) || event.getSource().is(DamageTypes.INDIRECT_MAGIC)) {
                    event.setAmount(event.getAmount()*10);
                } else event.setAmount(0);
            }
            if(entity.getPersistentData().getLong("VPWhirlOther") > System.currentTimeMillis()){
                event.setAmount(event.getAmount()*2);
            }
            LivingEntity attacker = null;
            if(event.getSource().getEntity() instanceof LivingEntity)
                attacker = (LivingEntity) event.getSource().getEntity();
            boolean isNightmare = VPUtil.isNightmareBoss(entity);
            if (event.getSource().getEntity() instanceof Player player) {
                if(VPUtil.hasCurse(player,4) && !player.getPersistentData().getBoolean("VPAttacked")){
                    event.setAmount(0);
                    event.setCanceled(true);
                    return;
                }
                /*List<ItemStack> list = VPUtil.getVestigeList(player);
                for(ItemStack stack: list){
                    if(stack.getItem() instanceof Vestige vestige && vestige.damageType)
                        vestige.addRadiance(1,stack,player);
                }*/
                event.setAmount(event.getAmount()*(1+player.getPersistentData().getFloat("VPAcsDamage")/100));
                if (entity != player && event.getSource().is(DamageTypeTags.IS_EXPLOSION) && !player.getPersistentData().getBoolean("VPKillerBlast") && VPUtil.hasVestige(ModItems.KILLER.get(), player))
                    event.setAmount(event.getAmount() * (1 + VPUtil.scalePower(50f, 4, player) / 100) + VPUtil.scalePower((float) player.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.1f, 4, player));
                if (event.getSource().is(DamageTypes.FALL) && player.getPersistentData().getInt("VPGravity") < 30 && random.nextDouble() < VPUtil.getChance(ConfigHandler.atlasChance.get(),player)) {
                    player.getPersistentData().putInt("VPGravity", Math.min(30, player.getPersistentData().getInt("VPGravity") + 1));
                    VPUtil.addRadiance(Atlas.class,4,player);
                }
                if (VPUtil.hasVestige(ModItems.ANEMOCULUS.get(), player) && !entity.onGround()) {
                    event.setAmount(event.getAmount() * (1 + VPUtil.scalePower(7f,1,player)));
                    VPUtil.equipmentDurability(VPUtil.scalePower(10,1,player), entity, player, VPUtil.hasStellarVestige(ModItems.ANEMOCULUS.get(), player));
                    VPUtil.addRadiance(Anemoculus.class,2,player);
                }
                float curses = player.getPersistentData().getFloat("VPOverdrive");
                if(VPUtil.hasStellarVestige(ModItems.MARK.get(), player) && curses > 0 && !event.getSource().is(DamageTypes.MAGIC)){
                    float healDebt = VPUtil.getHealDebt(player);
                    VPUtil.dealDamage(entity,player,player.damageSources().magic(),VPUtil.scalePower(curses*10+healDebt,7,player),3,true);
                    VPUtil.setHealDebt(player,healDebt*0.9f);
                    VPUtil.addRadiance(Mark.class,2,player);
                }
                if (VPUtil.hasVestige(ModItems.MASK.get(), player))
                    VPUtil.setHealDebt(entity,VPUtil.getHealDebt(entity)+Math.min(entity.getMaxHealth()*0.1f,(VPUtil.getHealDebt(entity)*0.01f)));
                if (player.getPersistentData().getInt("VPMadness") > 0 && VPUtil.hasVestige(ModItems.MARK.get(), player)) {
                    //madness duplicate
                    if (entity.getHealth() <= entity.getMaxHealth() * 0.5 && random.nextDouble() < 0.5) {
                        VPUtil.addRadiance(Mark.class,5,player);
                    } else {
                        player.getPersistentData().putInt("VPMadness", player.getPersistentData().getInt("VPMadness") - 1);
                    }
                    entity.invulnerableTime = 0;
                    if(curses > 0)
                        VPUtil.setHealDebt(entity,VPUtil.getHealDebt(entity)+10*curses);
                    event.setAmount(event.getAmount()*2);
                    player.heal(VPUtil.scalePower(event.getAmount()*0.03f,7,player));
                    VPUtil.addRadiance(Mark.class,5,player);
                }
                if(player.getPersistentData().getInt("VPMadness") < 0)
                    player.getPersistentData().putInt("VPMadness",0);
                if (VPUtil.hasStellarVestige(ModItems.MIDAS.get(), player)) {
                    float luck = (float) player.getAttribute(Attributes.LUCK).getValue();
                    event.setAmount(event.getAmount() * (1 + VPUtil.scalePower(luck / 10,9,player)));
                }
                if (VPUtil.hasVestige(ModItems.DEVOURER.get(), player) && player.getPersistentData().getInt("VPDevourerHits") > 0
                        && player.getPersistentData().getLong("VPDevourerCd") < System.currentTimeMillis()) {
                    player.getPersistentData().putLong("VPDevourerCd",System.currentTimeMillis()+ConfigHandler.devourerCdTime.get());
                    ItemStack stack = VPUtil.getVestigeStack(Devourer.class,player);
                    if(stack != null) {
                        int souls = VPUtil.getNbtI(stack, "VPDevoured"); 
                        int attributesBetter = 0;
                        if (VPUtil.hasStellarVestige(ModItems.DEVOURER.get(), player))
                            attributesBetter = VPUtil.compareStats(player, entity, true);
                        double chance = ConfigHandler.devourerChance.get() * souls;
                        if (random.nextDouble() < VPUtil.getChance(chance,player))
                            VPUtil.modifySoulIntegrity(entity,player, (int) (VPUtil.scalePower((1 + attributesBetter)*(1 + VPUtil.damagePercentBonus(player,3)/400),15,player)*-1));
                        if (VPUtil.hasStellarVestige(ModItems.DEVOURER.get(), player))
                            entity.getPersistentData().putLong("VPSoulRottingStellar", System.currentTimeMillis()+600000);
                        player.getPersistentData().putInt("VPDevourerHits", player.getPersistentData().getInt("VPDevourerHits") - 1);
                    }
                }
                if (VPUtil.isCursed(entity))
                    event.setAmount(event.getAmount() * 1.5f);
                if (VPUtil.hasVestige(ModItems.EARS.get(), player))
                    event.setAmount(CatEars.onHit(player, entity, event.getSource(), event.getAmount()));
                if (VPUtil.hasVestige(ModItems.BALL.get(), player)) {
                    if(event.getAmount() > 0 && !CatEars.isWeakStrike())
                        Ball.onHit(player, entity, event.getSource());
                    if(event.getSource().is(DamageTypes.LIGHTNING_BOLT)){
                        float shield = VPUtil.getShield(entity);
                        if(shield > 0)
                            entity.getPersistentData().putFloat("VPShield", Math.max(0,shield - (float)(Math.max(shield,entity.getPersistentData().getFloat("VPShieldInit"))*VPUtil.scalePower(ConfigHandler.ballShield.get(),18,player))*Ball.shieldStrip()));
                        float overShield = VPUtil.getOverShield(entity);
                        if(overShield > 0)
                            entity.getPersistentData().putFloat("VPOverShield", Math.max(0,overShield - (float)(Math.max(overShield,entity.getPersistentData().getFloat("VPOverShieldMax"))*VPUtil.scalePower(ConfigHandler.ballOverShield.get(),18,player))*Ball.shieldStrip()));
                        entity.getPersistentData().putLong("VPBallDebuff",System.currentTimeMillis()+10000);
                    }
                }
                if (event.getAmount() <= 3) {
                    tag.putBoolean("VPCrownDR", true);
                    double chance = 0.05;
                    if(!VPUtil.canResurrect(entity))
                        chance = 0.2;
                    if(random.nextDouble() < VPUtil.getChance(chance,player) && VPUtil.hasVestige(ModItems.CROWN.get(), player)){
                        ItemStack stack = VPUtil.getVestigeStack(Crown.class,player);
                        if(stack != null && stack.getItem() instanceof Crown crown && crown.currentChargeSpecial(stack) < crown.specialCharges(stack))
                            crown.setCurrentChargeSpecial(crown.currentChargeSpecial(stack)+1,stack);
                    }
                }
                else {
                    entity.getPersistentData().putBoolean("VPCrownDR", false);
                }
                if(entity.getPersistentData().getLong("VPBubble") > System.currentTimeMillis() && !event.getSource().is(DamageTypeTags.IS_DROWNING)){
                    entity.getPersistentData().putLong("VPBubble",0);
                    VPUtil.dealDamage(entity,player,player.damageSources().drown(),VPUtil.scalePower(1000,24,player),3);
                    VPUtil.addRadiance(Whirlpool.class,VPUtil.getRadianceUltimate(),player);
                    entity.getPersistentData().putLong("VPWet",System.currentTimeMillis()+20000);
                    long time = 10000;
                    if(VPUtil.hasStellarVestige(ModItems.WHIRLPOOL.get(),player)){
                        ItemStack stack = VPUtil.getVestigeStack(Whirlpool.class,player);
                        if(stack.getItem() instanceof Vestige vestige && (vestige.ultimateMaxTime(stack)-vestige.ultimateDurationBase(stack)) > 0)
                            time += vestige.ultimateMaxTime(stack)-vestige.ultimateDurationBase(stack);
                    }
                    if(VPUtil.hasStellarVestige(ModItems.WHIRLPOOL.get(), player)){
                        DamageSource source = event.getSource();
                        if(source.is(DamageTypes.WITHER))
                            entity.getPersistentData().putLong("VPWhirlHeal",System.currentTimeMillis()+time);
                        else if(source.is(DamageTypes.MAGIC)) {
                            entity.getPersistentData().putLong("VPAntiShield", System.currentTimeMillis() + time);
                            VPUtil.antiResurrect(entity,time);
                            VPUtil.antiTp(entity,time);
                        }
                        else if(source.is(DamageTypes.FELL_OUT_OF_WORLD)) {
                            entity.getPersistentData().putLong("VPWhirlVoid", System.currentTimeMillis() + time);
                            entity.getAttributes().addTransientAttributeModifiers(VPUtil.createAttributeMap(Attributes.MAX_HEALTH,-0.8f, AttributeModifier.Operation.MULTIPLY_TOTAL,"vp.whirl_health"));
                        }
                        else entity.getPersistentData().putLong("VPWhirlOther",System.currentTimeMillis()+time);
                    }
                }
                if(!isNightmare && player.getPersistentData().getBoolean("VPAttacked"))
                    player.getPersistentData().putBoolean("VPAttacked",false);
            }
            if(isNightmare){
                int type = entity.getPersistentData().getInt("VPBossType");
                if(type == 3 && attacker != null) {
                    attacker.hurt(event.getSource(), event.getAmount() * 0.1f);
                    if(entity.getPersistentData().getLong("VPDef") < System.currentTimeMillis()) {
                        event.setAmount(0);
                        event.setCanceled(true);
                    }
                }
                if(type == 4){
                    int freezeShield = entity.getPersistentData().getInt("VPFreezeShield");
                    if(freezeShield > 0){
                        if(attacker != null && freezeShield == 1)
                            attacker.hurt(entity.damageSources().freeze(),attacker.getMaxHealth()*20);
                        VPUtil.play(entity,SoundEvents.GLASS_BREAK);
                        event.setAmount(0);
                        event.setCanceled(true);
                        entity.getPersistentData().putInt("VPFreezeShield",freezeShield-1);
                    }
                }
            }
            if (entity instanceof Player player) {
                if(attacker != null && VPUtil.isNightmareBoss(attacker)){
                    VPUtil.nightmareDamageEvent(attacker,player,event);
                }
                if(astralAttacker && VPUtil.hasStellarVestige(ModItems.SOULBLIGHTER.get(),player))
                    VPUtil.modifySoulIntegrity(attacker,player,-10);
                if(ServerConfig.cruelMode.get() && ServerConfig.damageCruel.get() > 0 && ((event.getSource().is(DamageTypes.STARVE) && player.getFoodData().getFoodLevel() <= 1)
                || (event.getSource().is(DamageTypes.DROWN) && player.getAirSupply() <= 1)
                || (event.getSource().is(DamageTypes.DROWN) && player.getAirSupply() <= 1)
                || (event.getSource().is(DamageTypes.LAVA))
                || (event.getSource().is(DamageTypes.FELL_OUT_OF_WORLD) && player.getY() <= -30))){
                    VPUtil.dealParagonDamage(player,player,(float)(player.getMaxHealth()*ServerConfig.damageCruel.get()),0,false);
                }
                double damagePlayer = player.getAttribute(Attributes.ATTACK_DAMAGE).getValue();
                double entityDamage = 0;
                if(VPUtil.isPoisonedByNightmare(player) && event.getSource().is(DamageTypes.MAGIC)) {
                    if(player.getHealth() > event.getAmount() * 20)
                        event.setAmount(event.getAmount() * 20);
                    else VPUtil.deadInside(player);
                }
                if(attacker != null && attacker.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE))
                    entityDamage = attacker.getAttribute(Attributes.ATTACK_DAMAGE).getValue();
                if(VPUtil.hasVestige(ModItems.PEARL.get(),player) && event.getSource().is(DamageTypeTags.IS_DROWNING) && random.nextDouble() < VPUtil.getChance(0.2,player))
                    player.setAirSupply(Math.min(player.getMaxAirSupply(),player.getAirSupply()+(int)(player.getMaxAirSupply()*0.1)));
                if(VPUtil.hasVestige(ModItems.CROWN.get(), player)) {
                    if (damagePlayer > entityDamage)
                        event.setAmount(Math.max(0,event.getAmount() - (float) VPUtil.scalePower(damagePlayer - entityDamage,2,player)));
                    else event.setAmount(Math.max(0,event.getAmount() - (float) VPUtil.scalePower(entityDamage - damagePlayer,2,player)));
                }
                if (player.getPersistentData().getBoolean("VPMarkUlt")) {
                    player.getPersistentData().putFloat("VPDamageReduced", event.getAmount() + player.getPersistentData().getFloat("VPDamageReduced"));
                    event.setAmount(0);
                }
                if (event.getSource().is(DamageTypeTags.IS_EXPLOSION))
                    player.getCapability(VestigeCapProvider.playerCap).ifPresent(vpCap -> vpCap.failChallenge(18, player));
                if (VPUtil.hasVestige(ModItems.ARMOR.get(), player)) {
                    ItemStack stack = VPUtil.getVestigeStack(Armor.class,player);
                    float damageBefore = event.getAmount();
                    if(stack != null && stack.getItem() instanceof Armor armor) {
                        int absorb = armor.getAbsorbPercent(event.getSource(),player.getUUID());
                        event.setAmount(event.getAmount()*(1-(float)absorb/100));
                        if(absorb == 85)
                            VPUtil.setNbt(stack,"VPArmor",Armor.getPain(stack)+VPUtil.scalePower(150f,11,player));
                        if (absorb < 90) {
                            armor.increaseAbsorb(event.getSource(), player.getUUID());
                            player.getPersistentData().putLong("VPArmorAdapt",0);
                            VPUtil.sync(player);
                        }
                        if(!armor.isUltimateActive(stack)){
                            float cost = Math.min(event.getAmount(),Armor.getPain(stack)*0.1f);
                            VPUtil.setNbt(stack,"VPArmor",Armor.getPain(stack)-cost);
                            VPUtil.addRadiance(Armor.class,5,player);
                            event.setAmount(event.getAmount()-cost);
                        }
                        else {
                            VPUtil.setNbt(stack,"VPArmor", Armor.getPain(stack) + VPUtil.scalePower((float) (event.getAmount() * ConfigHandler.armorAbsorbPercent.get()),11,player));
                            if (armor.isStellar(stack) && !event.getSource().is(DamageTypes.CACTUS) && attacker != null) {
                                VPUtil.dealDamage(attacker, player, player.damageSources().cactus(), VPUtil.scalePower(damageBefore * (3f + Armor.getPain(stack) / 10), 11, player), 3, true);
                                VPUtil.addRadiance(Armor.class,10,player);
                            }
                        }
                    }
                }
                if(!VPUtil.isDamagePhysical(event.getSource()) && VPUtil.hasCurse(player,1)){
                    event.setAmount(0);
                    event.setCanceled(true);
                    return;
                }
                VPUtil.printDamage(player,event);
            }
            if(event.getSource().getEntity() instanceof Player player){
                if(VPUtil.hasVestige(ModItems.ARCHLINX.get(),player)){
                    if(player.getPersistentData().getFloat("VPHeadBonus") > 0 && event.getSource().is(DamageTypeTags.IS_PROJECTILE))
                        event.setAmount(event.getAmount() * VPUtil.scalePower(1 + player.getPersistentData().getFloat("VPHeadBonus")*0.05f,25,player));
                    if(player.getPersistentData().getBoolean("VPHeadshot")){
                        player.getPersistentData().putBoolean("VPHeadshot",false);
                        event.setAmount(event.getAmount()*Math.max(2f,VPUtil.scalePower(8,25,player)));
                    }
                    ItemStack stack = VPUtil.getVestigeStack(Archlinx.class,player);
                    if(stack.getItem() instanceof Archlinx archlinx && archlinx.isUltimateActive(stack) && event.getSource().is(DamageTypeTags.IS_PROJECTILE)){
                        player.getPersistentData().putFloat("VPArchdamage",player.getPersistentData().getFloat("VPArchdamage")+event.getAmount()*0.9f);
                        event.setAmount(event.getAmount()*0.1f);
                    }
                    if(new Random().nextDouble() < VPUtil.getChance(0.2,player) && event.getSource().is(DamageTypeTags.IS_PROJECTILE)){
                        for(LivingEntity livingEntity: VPUtil.getAbilityEntitiesAround(player, entity, 10, true, 1, stack)){
                            if(livingEntity != player){
                                VPUtil.dealDamage(livingEntity,player,player.damageSources().freeze(),VPUtil.scalePower(event.getAmount()*0.3f,25,player),1,true);
                                VPUtil.spawnSphere(livingEntity,ParticleTypes.SNOWFLAKE,25,1.5f,0.2f);
                                VPUtil.addRadiance(Archlinx.class,VPUtil.getRadianceSpecial(),player);
                            }
                        }
                    }
                }
                if(VPUtil.hasVestige(ModItems.ANOMALY.get(),player)){
                    ItemStack stack = VPUtil.getVestigeStack(Anomaly.class,player);
                    int bonus = VPUtil.getNbtI(stack, "VPTeleports");
                    if(bonus > 0)
                        event.setAmount(event.getAmount()*(1+VPUtil.scalePower((float)bonus,10,player)));
                    VPUtil.setNbt(stack,"VPTeleports",0);
                }
                if (VPUtil.hasStellarVestige(ModItems.BOOK.get(), player) && entity instanceof Player target && VPUtil.isCursed(target)) {
                    VPUtil.stealRadiance(target,player,1);
                }
                VPUtil.printDamage(player,event);
            }
            if (event.getAmount() <= 0)
                return;
            float overShield = VPUtil.getOverShield(entity);
            float shield = entity.getPersistentData().getFloat("VPShield");
            if((isNightmare || VPUtil.isBoss(entity)) && ServerConfig.cruelMode.get()) {
                if((overShield > 0 || shield > 0))
                    event.setAmount(VPUtil.dpsAbsorption(entity, event.getAmount()));
                if (event.getSource().getEntity() != null && event.getSource().getEntity().getPersistentData().getBoolean("VPAttacked")) {
                    event.getSource().getEntity().getPersistentData().putBoolean("VPAttacked", false);
                }
            }
            if (overShield > 0) {
                if(!Ball.isMinorStrike() && attacker instanceof Player player && VPUtil.hasVestige(ModItems.BALL.get(),player))
                    VPUtil.addRadiance(Ball.class,2,player);
                if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) || event.getSource().is(DamageTypes.MAGIC)) {
                    event.setAmount(event.getAmount() * 0.1f);
                }
                float shieldDamage = event.getAmount();
                if(entity.getPersistentData().getLong("VPWhirlParagon") > System.currentTimeMillis()) {
                    shieldDamage *= 8;
                }
                entity.getPersistentData().putFloat("VPOverShield", Math.max(0, entity.getPersistentData().getFloat("VPOverShield") - shieldDamage));
                if (event.getSource().getEntity() instanceof Player player) {
                    player.getCapability(VestigeCapProvider.playerCap).ifPresent(vpCap -> vpCap.setChallenge(19, vpCap.getChallenge(19) + (int) Math.min(overShield, event.getAmount()), player));
                }
                event.setAmount(0);
                if (tag.getFloat("VPOverShield") <= 0) {
                    VPUtil.play(entity, SoundRegistry.OVERSHIELD_BREAK.get());
                    if(entity.getPersistentData().getInt("VPBossType") == 4 && VPUtil.isNightmareBoss(entity) && attacker != null)
                        attacker.hurt(entity.damageSources().freeze(),attacker.getMaxHealth()*20);
                    tag.putFloat("VPOverShieldMax", 0);
                }
            }
            float damage = event.getAmount();
            if(shield > 0) {
                if(!Ball.isMinorStrike() && attacker instanceof Player player && VPUtil.hasVestige(ModItems.BALL.get(),player))
                    VPUtil.addRadiance(Ball.class,2,player);
                if (shield > damage) {
                    if (event.getSource().getEntity() instanceof Player player) {
                        player.getCapability(VestigeCapProvider.playerCap).ifPresent(vpCap -> vpCap.setChallenge(19, vpCap.getChallenge(19) + (int) Math.min(shield, event.getAmount()), player));
                    }
                    entity.getPersistentData().putFloat("VPShield", shield - damage);
                    event.setAmount(0);
                } else {
                    if (event.getSource().getEntity() instanceof Player player) {
                        player.getCapability(VestigeCapProvider.playerCap).ifPresent(vpCap -> vpCap.setChallenge(19, vpCap.getChallenge(19) + (int) Math.min(shield, event.getAmount()), player));
                    }
                    event.setAmount(damage - shield);
                    VPUtil.play(entity, SoundRegistry.SHIELD_BREAK.get());
                    if (entity.getPersistentData().getLong("VPFlowerStellar") > 0 && event.getSource().getEntity() instanceof LivingEntity livingEntity)
                        livingEntity.hurt(entity.damageSources().magic(), entity.getPersistentData().getFloat("VPShieldInit"));
                    entity.getPersistentData().putFloat("VPShield", 0);
                    entity.getPersistentData().putFloat("VPShieldInit", 0);
                    if (entity.getPersistentData().getInt("VPBossType") == 4 && VPUtil.isNightmareBoss(entity) && attacker != null)
                        attacker.hurt(entity.damageSources().freeze(), attacker.getMaxHealth() * 20);
                }
            }
            entity.getPersistentData().putBoolean("VPCrownHit",false);
        } else {
            event.getEntity().getPersistentData().putBoolean("VPCrownDR", true);
        }
        if(event.getAmount() > 0 && event.getEntity() instanceof Player player && event.getSource().getEntity() != null && event.getSource().getEntity() instanceof LivingEntity attacker && VPUtil.hasVestige(ModItems.RUNE.get(), player) && VPUtil.isBoss(attacker) && (VPUtil.getShield(player) <= 0 || VPUtil.getOverShield(player) <= 0)){
            if(VPUtil.getShield(player) <= 0)
                VPUtil.addShield(player,VPUtil.scalePower(event.getAmount()*0.5f,21,player),false);
            if(VPUtil.getOverShield(player) <= 0)
                VPUtil.addOverShield(player,VPUtil.scalePower(event.getAmount()*0.5f,21,player),true);
        }
        LivingEntity entity = event.getEntity();
        if(entity instanceof Player player)
            VPUtil.sync(player);
        else VPUtil.syncEntity(event.getEntity());
    }
    @SubscribeEvent
    public static void totemUsing(LivingUseTotemEvent event){
        LivingEntity entity = event.getEntity();
        if(!VPUtil.canResurrect(entity)) {
            event.setCanceled(true);
            return;
        }
        if(entity instanceof Player player){
            player.getCapability(VestigeCapProvider.playerCap).ifPresent(vpCap -> vpCap.addDamageDie(event.getSource().getMsgId(),player));
        }
    }
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void guardianAttack(net.minecraftforge.event.entity.living.LivingAttackEvent event) {
        if (event.getSource().getEntity() instanceof LivingEntity guardian
                && com.pyding.vp.util.SoulGuardian.owned(guardian)
                && !com.pyding.vp.util.SoulGuardian.hostile(guardian, event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void guardianRetaliation(LivingAttackEvent event) {
        if (!event.getEntity().level().isClientSide && event.getAmount() > 0
                && event.getSource().getEntity() instanceof LivingEntity guardian
                && com.pyding.vp.util.SoulGuardian.owned(guardian))
            com.pyding.vp.util.SoulGuardianAggro.attacked(guardian, event.getEntity());
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void guardianGrief(net.minecraftforge.event.entity.EntityMobGriefingEvent event) {
        if (com.pyding.vp.util.SoulGuardian.owned(event.getEntity())) event.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
    }

    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.HIGHEST)
    public static void guardianExplosion(net.minecraftforge.event.level.ExplosionEvent.Detonate event) {
        LivingEntity source = event.getExplosion().getIndirectSourceEntity();
        if (com.pyding.vp.util.SoulGuardian.owned(source)) {
            event.getAffectedBlocks().clear();
            event.getAffectedEntities().removeIf(target -> !(target instanceof LivingEntity living) || !com.pyding.vp.util.SoulGuardian.hostile(source, living));
        }
    }

    @SubscribeEvent
    public static void attackEvent(LivingHurtEvent event){
        LivingEntity victim = event.getEntity();
        Random random = new Random();
        if(!VPUtil.strictOptimization() && VPUtil.isNpc(victim.getType())) {
            event.setCanceled(true);
            return;
        }
        if(event.getSource().getEntity() instanceof Player player){
            if(VPUtil.isProtectedFromHit(player,victim)) {
                event.setCanceled(true);
                return;
            }
        }
        if(victim instanceof Player player){
            if(VPUtil.hasVestige(ModItems.EARS.get(), player)) {
                float cap = ConfigHandler.catDodgeCap.get() / 100f;
                float chance = VPUtil.scalePower(Math.min(cap, player.getArmorValue() / 100f + CatEars.cloneDodge(player)),8,player);
                if (random.nextDouble() < Math.min(cap,VPUtil.getChance(chance,player))) {
                    if(player.getPersistentData().getLong("VPSoundCd") < System.currentTimeMillis())
                        VPUtil.play(player,SoundEvents.ENDER_DRAGON_FLAP);
                    player.getPersistentData().putLong("VPSoundCd",System.currentTimeMillis()+1000);
                    event.setCanceled(true);
                    VPUtil.addRadiance(CatEars.class,3,player);
                    return;
                }
            }
            if(VPUtil.hasVestige(ModItems.WHIRLPOOL.get(), player)){
                int block = player.getPersistentData().getInt("VPWhirlpool");
                if(block > 0){
                    player.getPersistentData().putInt("VPWhirlpool",block-1);
                    VPUtil.play(player,SoundEvents.BUBBLE_COLUMN_WHIRLPOOL_INSIDE);
                    event.setCanceled(true);
                    return;
                }
            }
            if(player.getPersistentData().getBoolean("VPChaosHit"))
                player.getPersistentData().putBoolean("VPChaosHit",false);
            else if (VPUtil.hasVestige(ModItems.CHAOS.get(), player)) {
                double passiveChance = ConfigHandler.chaosChance.get();
                boolean hasStellar = VPUtil.hasStellarVestige(ModItems.CHAOS.get(), player);
                VPUtil.addRadiance(Chaos.class,1,player);
                if(hasStellar)
                    passiveChance += player.getAttribute(Attributes.LUCK).getValue() / 100;
                float amount = event.getAmount();
                DamageSource damageSource = event.getSource();
                if (random.nextDouble() < VPUtil.getChance(Math.min(0.99,passiveChance),player)) {
                    if(random.nextDouble() < 0.5){
                        if (random.nextDouble() < 0.5) {
                            amount = (event.getAmount() + VPUtil.scalePower(random.nextInt(ConfigHandler.chaosDamageCap.get()),14,player));
                        } else amount = (event.getAmount() - VPUtil.scalePower(random.nextInt(ConfigHandler.chaosDamageCap.get()),14,player));
                        player.getPersistentData().putBoolean("VPChaosHit",true);
                        event.setCanceled(true);
                        player.hurt(damageSource,amount);
                    } else {
                        player.invulnerableTime = 0;
                        damageSource = VPUtil.randomizeDamageType(player);
                        player.getPersistentData().putBoolean("VPChaosHit",true);
                        event.setCanceled(true);
                        if (random.nextDouble() < VPUtil.getChance(0.3,player) && hasStellar) {
                            for (LivingEntity livingEntity : VPUtil.getAbilityEntities(player, 30, false, 1, null)) {
                                livingEntity.hurt(damageSource, amount);
                            }
                        }
                        player.hurt(damageSource, event.getAmount());
                    }
                }
                double chance = ConfigHandler.chaosChance.get()*10 + random.nextInt(90);
                if (random.nextDouble() < VPUtil.getChance(chance / 100,player) && event.getSource().getEntity() != null && event.getSource().getEntity() instanceof LivingEntity livingEntity && livingEntity != player) {
                    if (player.getPersistentData().getInt("VPChaos") > 0) {
                        player.getPersistentData().putInt("VPChaos", player.getPersistentData().getInt("VPChaos")-1);
                        livingEntity.hurt(damageSource, amount);
                        event.setCanceled(true);
                    }
                }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void attackEventLowest(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if(victim instanceof Player player && event.isCanceled() && VPUtil.hasVestige(ModItems.WHIRLPOOL.get(),player))
            VPUtil.addRadiance(Whirlpool.class,6,player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void playerSwitching(PlayerEvent.PlayerChangeGameModeEvent event){
        //LeaderboardUtil.setCheating(event.getEntity());
    }

    @SubscribeEvent
    public static void commandEvent(CommandEvent event){
        /*if(ServerConfig.leaderboard.get() && event.getParseResults().getContext().getSource().getEntity() instanceof Player player && event.getParseResults().getContext().getSource().hasPermission(2)){
            LeaderboardUtil.setCheating(player);
        }*/
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void guardianKill(LivingDeathEvent event) {
        if (event.isCanceled() || event.getEntity().level().isClientSide) return;
        if (event.getSource().getEntity() instanceof LivingEntity guardian && com.pyding.vp.util.SoulGuardian.owned(guardian))
            SoulBlighter.rewardGuardianKill(guardian, event.getEntity());
        if (com.pyding.vp.util.SoulGuardian.owned(event.getEntity())) SoulBlighter.guardianDied(event.getEntity());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void guardianCombat(LivingDamageEvent event) {
        if (event.isCanceled() || event.getAmount() <= 0 || event.getEntity().level().isClientSide) return;
        if (event.getEntity() instanceof ServerPlayer owner && event.getSource().getEntity() instanceof LivingEntity attacker)
            com.pyding.vp.util.SoulGuardian.recordCombat(owner, attacker, true);
        if (event.getSource().getEntity() instanceof ServerPlayer owner)
            com.pyding.vp.util.SoulGuardian.recordCombat(owner, event.getEntity(), false);
    }

    @SubscribeEvent
    public static void guardianLeave(EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide && event.getEntity() instanceof LivingEntity guardian && com.pyding.vp.util.SoulGuardian.owned(guardian))
            com.pyding.vp.util.SoulGuardian.removeTicket(guardian);
    }

    @SubscribeEvent(priority = EventPriority.LOW,receiveCanceled = true)
    public static void deathEventLowest(LivingDeathEvent event){
        com.pyding.vp.util.DelayedLoot.onDeath(event.getEntity(), event.getSource());
        Random random = new Random();
        if(event.getEntity().getPersistentData().getLong("VPQueenDeath") > 0 && event.getEntity().getPersistentData().getLong("VPQueenDeath") <= System.currentTimeMillis()){
            event.getEntity().getPersistentData().putLong("VPQueenDeath",-1);
        }
        if(!event.isCanceled()) {
            LivingEntity entity = event.getEntity();
            if(event.getSource().getEntity() instanceof LivingEntity livingEntity && VPUtil.isNightmareBoss(livingEntity)){
                VPUtil.setHealDebt(livingEntity,0);
            }
            if(VPUtil.isNightmareBoss(entity) && (entity.getHealth() > 0 || VPUtil.getOverShield(entity) > 0) && entity.getPersistentData().getInt("VPSoulRotting") < 100){
                event.setCanceled(true);
                entity.setHealth(entity.getMaxHealth());
                return;
            }
            if(!event.isCanceled() && event.getSource().getEntity() instanceof ServerPlayer killer)
                Ball.onKill(killer, entity);
            if(entity.getPersistentData().hasUUID("VPPlayer")){
                Player player = entity.getCommandSenderWorld().getPlayerByUUID(entity.getPersistentData().getUUID("VPPlayer"));
                if(player != null && player.getPersistentData().hasUUID("VPSlave") && player.getPersistentData().getUUID("VPSlave").equals(entity.getUUID())){
                    player.getPersistentData().remove("VPSlave");
                }
            }
            if(entity.getPersistentData().getBoolean("VPSummoned")){
                entity.discard();
                return;
            }
            if(entity.getPersistentData().getBoolean("VPWaved")){
                for(LivingEntity livingEntity: VPUtil.getEntitiesAround(entity,40,40,40,false)) {
                    if (livingEntity instanceof SillySeashell sillySeashell) {
                        sillySeashell.getPersistentData().putInt("VPWaveKilled",sillySeashell.getPersistentData().getInt("VPWaveKilled")+1);
                        break;
                    }
                }
                entity.discard();
                return;
            }
            if (event.getSource().getEntity() instanceof Player player) {
                if (VPUtil.isProtectedFromHit(player,entity)) {
                    event.setCanceled(true);
                    return;
                }
                if(VPUtil.hasVestige(ModItems.MASK.get(),player) && VPUtil.getHealBonus(entity) < 0){
                    VPUtil.addRadiance(MaskOfDemon.class,5,player);
                }
                if(VPUtil.hasVestige(ModItems.DEVOURER.get(),player)){
                    if(VPUtil.isBoss(entity))
                        VPUtil.addRadiance(Devourer.class,50,player);
                    if(!VPUtil.canTeleport(entity))
                        VPUtil.modifySoulIntegrity(player,30);
                    if(entity.getPersistentData().getDouble("VPDevourerX") != 0)
                        VPUtil.addRadiance(Devourer.class,5,player);
                }
                if(entity.getPersistentData().getLong("VPAstral") > System.currentTimeMillis() && VPUtil.hasVestige(ModItems.SOULBLIGHTER.get(),player)){
                    ItemStack stack = VPUtil.getVestigeStack(SoulBlighter.class,player);
                    VPUtil.setNbt(stack,"VPSoulPool", (float) (VPUtil.getNbtF(stack, "VPSoulPool") + Math.min(Integer.MAX_VALUE,Math.log10(entity.getMaxHealth())*10)));
                    VPUtil.addRadiance(SoulBlighter.class,40,player);
                }
                if(entity instanceof WaterAnimal && random.nextDouble() < VPUtil.getChance(0.001d,player))
                    VPUtil.giveStack(new ItemStack(ModItems.FLIRTY_JELLYFISH.get()),player);
                VestigeCap challange = player.getCapability(VestigeCapProvider.playerCap).orElse(null);
                CompoundTag tag = entity.getPersistentData();
                if (challange != null) {
                    if (player.getCommandSenderWorld().dimension() == Level.NETHER && player.getHealth() <= 1.5) {
                        if(entity.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE) && player.getAttribute(Attributes.ATTACK_DAMAGE).getValue() < entity.getAttribute(Attributes.ATTACK_DAMAGE).getValue())
                            challange.setChallenge(5, challange.getChallenge(5) + 1, player);
                        else if(entity.getAttributes().hasAttribute(Attributes.MAX_HEALTH) && player.getAttribute(Attributes.MAX_HEALTH).getValue() < entity.getAttribute(Attributes.MAX_HEALTH).getValue())
                            challange.setChallenge(5, challange.getChallenge(5) + 1, player);
                    }
                    if (entity.getType().getCategory() == MobCategory.MONSTER && !VPUtil.isBoss(entity))
                        challange.addMonsterKill(entity.getType().toString(), player);
                    if (VPUtil.isBoss(entity))
                        challange.addBossKill(entity.getType().toString(), player);
                    if(!player.onGround() && !entity.onGround() && !entity.isInWater())
                        challange.addCreatureKilledAir(event.getEntity().getType().toString(), player);
                    if(event.getSource().is(DamageTypeTags.IS_EXPLOSION))
                        challange.setChallenge(4,player);
                        /*if(entity instanceof EnderMan && player.getMainHandItem().getItem() instanceof TieredItem tieredItem)
                            challange.addTool(tieredItem.toString(),player);*/
                    int requiredCurses = VestigeCap.getMaximum(12,player);
                    if((entity instanceof Player || entity instanceof Warden) && requiredCurses > 0 && VPUtil.getChallengeCurses(player) >= requiredCurses)
                        challange.setChallenge(12,requiredCurses,player);
                        /*if(VPUtil.isBoss(entity))
                            challange.addDamageDo(event.getSource(),player);*/
                    if(entity.getType().getDescriptionId().equals(challange.getRandomEntity())) {
                        challange.setChallenge(14, player);
                        challange.setChaosTime(System.currentTimeMillis(),player);
                        challange.setRandomEntity(VPUtil.getRandomEntity(),player);
                    }
                }
                int count = 0;
                if(VPUtil.hasVestige(ModItems.PRISM.get(), player) && entity.getPersistentData().getLong("VPPrismBuff") > 0){
                    ItemStack stack2 = VPUtil.getVestigeStack(Prism.class,player);
                    if(stack2 != null && stack2.getItem() instanceof Prism prism) {
                        double chance = VPUtil.scalePower(VPUtil.getNbtI(stack2, "VPPrismKill")*ConfigHandler.prismChance.get(),13,player);
                        chance /= 100; 
                        VPUtil.dropEntityLoot(entity, player,true);
                        count++;
                        while (random.nextDouble() < VPUtil.getChance(chance,player)) {
                            VPUtil.dropEntityLoot(entity, player,true);
                            chance /= 10;
                            count++;
                            if(player.getRandom().nextDouble() < VPUtil.getChance(0.01,player))
                                VPUtil.giveStack(new ItemStack(ModItems.BOX_EGGS.get()),player);
                        }
                        prism.fuckNbt();
                        VPUtil.addRadiance(Prism.class,count*10,player);
                        if(prism.isUltimateActive(stack2))
                            VPUtil.setNbt(stack2,"VPPrismKill", VPUtil.getNbtI(stack2, "VPPrismKill") + 1);
                    }
                }
                if(VPUtil.isNightmareBoss(entity)){
                    VPUtil.giveNightmareDrop(entity,player);
                }
                if(VPUtil.isEasterEvent()) {
                    double chanceEgg = 0.0001;
                    double add = 1+ConfigHandler.easterChance.get()/100d;
                    if (VPUtil.isBoss(entity))
                        chanceEgg *= 100;
                    if(count > 0)
                        chanceEgg *= count*10;
                    chanceEgg *= add;
                    if (random.nextDouble() < VPUtil.getChance(chanceEgg,player) && player.getCommandSenderWorld() instanceof ServerLevel serverLevel) {
                        BlockPos pos = entity.getOnPos();
                        EasterEggEntity easterEggEntity = new EasterEggEntity(serverLevel);
                        easterEggEntity.setPos(pos.getX(),pos.getY(),pos.getZ());
                        serverLevel.addFreshEntity(easterEggEntity);
                        VPUtil.play(player,SoundEvents.EGG_THROW);
                    }
                }
                ItemStack stack = VPUtil.getVestigeStack(Midas.class,player);
                if(stack != null && stack.getItem() instanceof Midas midas) {
                    int kill = 1;
                    if (player.getPersistentData().getFloat("VPMidasTouch") > 0) {
                        player.getPersistentData().putFloat("VPMidasTouch", player.getPersistentData().getFloat("VPMidasTouch") - 1);
                        if (VPUtil.isBoss(entity))
                            kill *= 10;
                        else kill *= 2;
                    }
                    VPUtil.addRadiance(Midas.class,kill,player);
                    midas.fuckNbt();
                    VPUtil.setNbt(stack,"VPKills", VPUtil.getNbtI(stack, "VPKills") + kill);
                }
                Enchantment lootingHolder = Enchantments.MOB_LOOTING;
                Enchantment fortuneHolder = Enchantments.BLOCK_FORTUNE;
                double looting = VPUtil.scaleDown((double) net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(lootingHolder, player.getMainHandItem()) / 10.0 + (double) net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(fortuneHolder, player.getMainHandItem()) / 20.0 + 1.0, 20);
                double baseChance = ServerConfig.cruelItemChance.get();
                double corruptedFragmentChance = baseChance*looting;
                double corruptedItemChance = baseChance/10*looting;
                double orbChance = baseChance/100*looting;
                double mirrorChance = baseChance/10000*looting;
                double multiplier = 1;
                if(VPUtil.isNightmareBoss(entity)) {
                    VPUtil.dropStack(new ItemStack(ModItems.CORRUPT_FRAGMENT.get(),random.nextInt(20)+20),entity);
                    VPUtil.dropStack(new ItemStack(ModItems.CORRUPT_ITEM.get(),random.nextInt(2)+2),entity);
                    multiplier = 500;
                }
                else if(VPUtil.isBoss(entity) && ServerConfig.cruelMode.get() && !VPUtil.isNightmareBoss(entity)) {
                    VPUtil.dropStack(new ItemStack(ModItems.SHARD.get(),random.nextInt(2)+1),entity);
                    VPUtil.dropStack(new ItemStack(ModItems.CORRUPT_FRAGMENT.get(),random.nextInt(20)+1),entity);
                    multiplier = 100;
                }
                else if(VPUtil.isEmpoweredMob(entity)){
                    VPUtil.dropStack(new ItemStack(ModItems.CORRUPT_FRAGMENT.get(), 1),entity);
                    multiplier = 10;
                }
                corruptedFragmentChance *= count+multiplier;
                corruptedItemChance *= count+multiplier;
                orbChance *= count+multiplier;
                mirrorChance *= count+multiplier;
                if(entity instanceof Monster && ServerConfig.cruelMode.get()){
                    if(random.nextDouble() < VPUtil.getChance(corruptedFragmentChance,player)) {
                        ItemStack itemStack = new ItemStack(ModItems.CORRUPT_FRAGMENT.get(), (random.nextInt(4) + 1) * (count + 1));
                        VPUtil.dropStack(itemStack, entity);
                        if (challange != null) challange.addrareItems(itemStack.getDescriptionId(),player);
                    }
                    if(random.nextDouble() < VPUtil.getChance(corruptedItemChance,player)) {
                        ItemStack itemStack = new ItemStack(ModItems.CORRUPT_ITEM.get(), (random.nextInt(1) + 1) * (count + 1));
                        VPUtil.dropStack(itemStack, entity);
                        if (challange != null) challange.addrareItems(itemStack.getDescriptionId(),player);
                    }
                    if(random.nextDouble() < VPUtil.getChance(orbChance,player)) {
                        ItemStack itemStack = new ItemStack(ModItems.CHAOS_ORB.get(), (random.nextInt(1) + 1) * (count + 1));
                        VPUtil.dropStack(itemStack, entity);
                        if (challange != null) challange.addrareItems(itemStack.getDescriptionId(),player);
                    }
                    if(random.nextDouble() < VPUtil.getChance(mirrorChance,player)) {
                        ItemStack mirror = new ItemStack(ModItems.CELESTIAL_MIRROR.get(), 1);
                        UUID uuid = UUID.randomUUID();
                        VPUtil.setNbt(mirror,"VPMirror",uuid);
                        VPUtil.dropStack(mirror, entity);
                    }
                }
                if(VPUtil.hasVestige(ModItems.DEVOURER.get(), player) && VPUtil.isBoss(entity)){
                    ItemStack stack3 = VPUtil.getVestigeStack(Devourer.class,player);
                    if(stack3 != null && stack3.getItem() instanceof Devourer devourer) {
                        devourer.fuckNbt();
                        VPUtil.setNbt(stack3,"VPDevoured",VPUtil.getNbtI(stack3, "VPDevoured") + 1);
                    }
                }
                if(VPUtil.hasVestige(ModItems.CROWN.get(), player) && entity.getPersistentData().getBoolean("VPCrownHitDeath")) {
                    VPUtil.addShield(player, VPUtil.scalePower(entity.getMaxHealth() / 100 * ConfigHandler.crownShield.get(),2,player), true);
                    VPUtil.addOverShield(player, VPUtil.scalePower(entity.getMaxHealth() / 100 * ConfigHandler.crownShield.get(),2,player), true);
                }
                if(VPUtil.hasStellarVestige(ModItems.TREASURE.get(), player) && entity.getPersistentData().getInt("VPDealType") == 2) {
                    VPUtil.addShield(player, VPUtil.scalePower(entity.getArmorValue()*6f,26,player), true);
                }
                if (VPUtil.hasVestige(ModItems.WHIRLPOOL.get(), player) && event.getSource().is(DamageTypeTags.IS_DROWNING)){
                    VPUtil.addShield(player,VPUtil.scalePower(20,24,player),true);
                    VPUtil.addOverShield(player,VPUtil.scalePower(20,24,player),true);
                }
                if(player.getPersistentData().getBoolean("VPWasHeadshot") && entity instanceof Monster){
                    player.getCapability(VestigeCapProvider.playerCap).ifPresent(vpCap -> vpCap.addHeadshot(entity.getType().getDescriptionId(),player));
                }
                if(VPUtil.hasStellarVestige(ModItems.ARCHLINX.get(),player) && entity.getStringUUID().equals(player.getPersistentData().getString("VPHeadTarget"))
                        && (event.getSource().is(DamageTypeTags.IS_PROJECTILE) || event.getSource().is(DamageTypeTags.IS_FREEZING))){
                    player.getPersistentData().putBoolean("VPWasHeadshot",false);
                    player.getPersistentData().putLong("VPArchBuff",System.currentTimeMillis()+15*60*1000);
                    AttributeMap map = player.getAttributes();
                    AttributeMap map2 = entity.getAttributes();
                    List<Attribute> list = VPUtil.attributeList();
                    for(int i = 0; i < list.size(); i++){
                        Attribute attribute = list.get(i);
                        String modifierId = "vp.arch" + attribute.getDescriptionId();
                        ResourceLocation id = new ResourceLocation(VestigesOfThePresent.MODID, modifierId);
                        if (map.hasAttribute(attribute) && map2.hasAttribute(attribute)) {
                            double amount = VPUtil.scalePower(map2.getValue(attribute) * 0.3, 25, player);
                            if (attribute.equals(Attributes.MOVEMENT_SPEED))
                                amount = Math.min(amount, 0.3D);
                            if (map.hasModifier(attribute, com.pyding.vp.util.ForgeCompat.modifierId(id))) {
                                double current = map.getModifierValue(attribute, com.pyding.vp.util.ForgeCompat.modifierId(id));
                                if (current >= amount && (!attribute.equals(Attributes.MOVEMENT_SPEED) || current <= 0.3D))
                                    continue;
                                VPUtil.removeAttributeModifier(player, attribute, modifierId);
                            }
                            map.addTransientAttributeModifiers(VPUtil.createAttributeMap(attribute, amount, AttributeModifier.Operation.ADDITION, modifierId));
                        }
                    }
                }
            }
            if (event.getEntity() instanceof Player player){
                player.getCapability(VestigeCapProvider.playerCap).ifPresent(challange -> {
                    challange.addDamageDie(event.getSource().getMsgId(),player);
                    challange.failChallenge(18,player);
                });
                if(event.getSource().getEntity() != null && event.getSource().getEntity() instanceof LivingEntity livingEntity && VPUtil.isCursed(livingEntity) && VPUtil.hasVestige(ModItems.BOOK.get(), player)){
                    ItemStack stack = VPUtil.getVestigeStack(Book.class,player);
                    if(stack != null && stack.getItem() instanceof Book book) {
                        if (book.isUltimateActive(stack)) {
                            if (event.getSource().getEntity() instanceof LivingEntity dealer && dealer != entity) {
                                VPUtil.enchantCurseAll(dealer);
                                if(dealer instanceof Player target){
                                   target.getCapability(VestigeCapProvider.playerCap).ifPresent(vpCap -> vpCap.setBookCurse(System.currentTimeMillis()+24*60*60*1000,target));
                                } else {
                                    dealer.getPersistentData().putLong("VPBookCurse",System.currentTimeMillis()+24*60*60*1000);
                                }
                                dealer.addEffect(new MobEffectInstance(VPEffects.DISAPPOINED.get(), (24*60*60*20)));
                            }
                        }
                    }
                }
                if(VPUtil.hasVestige(ModItems.ARMOR.get(), player)){
                    ItemStack stack = VPUtil.getVestigeStack(Armor.class,player);
                    VPUtil.setNbt(stack,"VPArmor",0);
                }
                if(VPUtil.hasVestige(ModItems.KILLER.get(), player) && player.getPersistentData().getLong("VPQueenDeath") >= 0 && (player.getPersistentData().getLong("VPQueenDeath") > 0 || ((Killer) VPUtil.getVestigeStack(Killer.class,player).getItem()).cdSpecialActive(VPUtil.getVestigeStack(Killer.class,player)) <= 0 || ((Killer) VPUtil.getVestigeStack(Killer.class,player).getItem()).currentChargeSpecial(VPUtil.getVestigeStack(Killer.class,player)) > 0) && VPUtil.canResurrect(entity) && !(player.getPersistentData().getLong("VPQueenDeath") > 0 && player.getPersistentData().getLong("VPQueenDeath") < System.currentTimeMillis())){
                    int percent = VPUtil.scalePower(800,4,player);
                    boolean ultimateExplosion = player.getPersistentData().getLong("VPQueenDeath") > 0;
                    if(ultimateExplosion){
                        percent = VPUtil.scalePower(8000,4,player);
                        player.setHealth(player.getMaxHealth()/2);
                        event.setCanceled(true);
                        player.getPersistentData().putLong("VPQueenDeath",-1);
                        ItemStack stack = VPUtil.getVestigeStack(Killer.class,player);
                        if(player instanceof ServerPlayer serverPlayer)
                            PacketHandler.sendToClient(new ItemAnimationPacket(stack),serverPlayer);
                        VPUtil.play(player, SoundEvents.TOTEM_USE);
                        VPUtil.spawnParticles(player, ParticleTypes.GLOW, player.getX(), player.getY(), player.getZ(), 8, 0, 0, 0);
                    }
                    boolean stellar = VPUtil.hasStellarVestige(ModItems.KILLER.get(), player);
                    for(LivingEntity livingEntity: VPUtil.getAbilityEntities(player,20,false,ultimateExplosion ? 3 : 1,VPUtil.getVestigeStack(Killer.class,player))){
                        Killer.explode(livingEntity,player,percent,3);
                        VPUtil.addRadiance(Killer.class,VPUtil.getRadianceUltimate(),player);
                        VPUtil.setHealDebt(livingEntity,VPUtil.getHealDebt(livingEntity)+VPUtil.scalePower(1000f,4,player));
                        if(stellar){
                            livingEntity.getPersistentData().putLong("VPAntiShield",3*60*1000+System.currentTimeMillis());
                            VPUtil.antiTp(livingEntity,3*60*1000);
                        }
                    }
                }
                if(VPUtil.hasVestige(ModItems.BOOK.get(),player)){
                    int cost = 100+VPUtil.getMaxSoulIntegrity(player)/4;
                    if(VPUtil.getSoulIntegrity(player) > cost){
                        VPUtil.modifySoulIntegrity(player,player,-cost);
                        entity.setHealth(entity.getMaxHealth());
                        event.setCanceled(true);
                        return;
                    } else {
                        Book.loseStar(VPUtil.getVestigeStack(Book.class,player),player);
                    }
                }
            }
            Player playerNear = entity.getCommandSenderWorld().getNearestPlayer(entity,20);
            if(playerNear != null && VPUtil.hasVestige(ModItems.CATALYST.get(), playerNear)) {
                List<MobEffectInstance> effectList = new ArrayList<>(VPUtil.getEffectsHas(entity,false));
                for (LivingEntity iterator : VPUtil.getAbilityEntitiesAround(playerNear, entity, 25, false, 1, null)) {
                    for(MobEffectInstance instance: effectList){
                        iterator.addEffect(new MobEffectInstance(instance));
                        VPUtil.spawnParticles(playerNear, ParticleTypes.BUBBLE_POP,iterator.getX(),iterator.getY(),iterator.getZ(),8,0,-0.5,0);
                    }
                }
            }
            for(Player bard : entity.level().players()) {
                ItemStack stack = VPUtil.getVestigeStack(Lyra.class, bard);
                if (stack != null && stack.getItem() instanceof Vestige vestige) {
                    double radius = 20 * VPUtil.abilityAreaMultiplier(bard, 3, stack);
                    if (Math.abs(bard.getX() - entity.getX()) <= radius && Math.abs(bard.getY() - entity.getY()) <= radius
                            && Math.abs(bard.getZ() - entity.getZ()) <= radius) {
                        if (vestige.isUltimateActive(stack) && VPUtil.getHealDebt(bard) <= 0 && VPUtil.canResurrect(entity)) {
                            VPUtil.setHealDebt(bard,VPUtil.getHealDebt(bard)+entity.getMaxHealth() * 3);
                            entity.setHealth(entity.getMaxHealth());
                            event.setCanceled(true);
                        }
                    }
                }
            }
        } else {
            LivingEntity entity = event.getEntity();
            if(!VPUtil.canResurrect(entity)){
                VPUtil.setHealth(entity,0);
                event.setCanceled(false);
            }
        }
        if(event.getEntity() instanceof Player player)
            VPUtil.printTrack("Was Death, IsCancelled: " + event.isCanceled(),player);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST,receiveCanceled = true)
    public static void onLootDrops(LivingDropsEvent event) {
        LivingEntity entity = event.getEntity();
        if (event.getSource().getEntity() instanceof Player player && !event.isCanceled() && VPUtil.getRareDrops(entity) != null && !VPUtil.getRareDrops(entity).isEmpty()){
            for(ItemEntity itemEntity: event.getDrops()){
                for(Item item: VPUtil.getRareDrops(entity)){
                    if(itemEntity.getItem().getItem().getDescriptionId().equals(item.getDescriptionId())) {
                        player.getCapability(VestigeCapProvider.playerCap).ifPresent(vpCap -> vpCap.addrareItems(item.getDescriptionId(),player));
                    }
                }
            }
        }
        if (!event.isCanceled() && VPUtil.isEmpoweredMob(entity) && entity.getServer() != null) {
            for (ItemEntity original : new ArrayList<>(event.getDrops())) {
                ItemEntity duplicate = new ItemEntity(entity.level(), original.getX(), original.getY(), original.getZ(), original.getItem().copy());
                duplicate.setDeltaMovement(original.getDeltaMovement());
                duplicate.setDefaultPickUpDelay();
                event.getDrops().add(duplicate);
            }
        }
    }
    @SubscribeEvent
    public static void eatEvent(LivingEntityUseItemEvent.Finish event){
        if(event.getEntity() instanceof Player player) {
            if(VPUtil.hasVestige(ModItems.DONUT.get(),player))
                VPUtil.addRadiance(SweetDonut.class,15,player);
            if(VPUtil.hasVestige(ModItems.EARS.get(),player)) {
                for(String name: ConfigHandler.catFood.get().toString().split(",")){
                    if(event.getItem().getItem().getDescriptionId().contains(name)){
                        if(!player.hasEffect(MobEffects.NIGHT_VISION))
                            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 2000));
                        else {
                            int duration = player.getEffect(MobEffects.NIGHT_VISION).getDuration();
                            int amp = player.getEffect(MobEffects.NIGHT_VISION).getAmplifier();
                            player.removeEffect(MobEffects.NIGHT_VISION);
                            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, duration+2000,amp));
                        }
                    }
                }
            }
            if(player.getCommandSenderWorld().isClientSide)
                return;
            VestigeCap challange = player.getCapability(VestigeCapProvider.playerCap).orElse(null);
            if (challange == null) return;
            if(event.getItem().getItem().isEdible())
                challange.addFood(event.getItem().getDescriptionId(), player);
            if (event.getItem().getItem().getDescriptionId().contains("enchanted_golden_apple")) {
                Random random = new Random();
                int numba = random.nextInt(100);
                if (numba < challange.getGoldenChance()) {
                    challange.setChallenge(9, player);
                }
            }
        }
    }

    @SubscribeEvent
    public static void useBlock(PlayerInteractEvent.RightClickBlock event){
        ItemStack stack = event.getItemStack();
        Player player = event.getEntity();
        if(stack.getItem() instanceof net.minecraft.world.item.RecordItem && player.level().getBlockState(event.getHitVec().getBlockPos()).getBlock() == Blocks.JUKEBOX){
            player.getCapability(VestigeCapProvider.playerCap).ifPresent(vpCap -> vpCap.addMusic(stack.getItem().getDescriptionId(),player));
        }
    }
    @SubscribeEvent
    public static void interactEvent(PlayerInteractEvent.EntityInteract event){
        Player player = event.getEntity();
        Entity entity = event.getTarget();
    }
    @SubscribeEvent
    public static void useEvent(PlayerInteractEvent.RightClickItem event){
        Player player = event.getEntity();
        if(event.getHand().compareTo(InteractionHand.OFF_HAND) == 0 && player.getPersistentData().getBoolean("VPBlockHand")) {
            player.getPersistentData().putBoolean("VPBlockHand",false);
            event.setCanceled(true);
        }
        if(player.getCommandSenderWorld().isClientSide) {
            return;
        }
        ItemStack stack = event.getItemStack();
        if(stack.getItem() instanceof EnderEyeItem && VPUtil.hasVestige(ModItems.ANOMALY.get(), player)){
            if(player instanceof ServerPlayer serverPlayer){
                ItemStack stackInSlot = VPUtil.getVestigeStack(Anomaly.class,player);
                if(stackInSlot != null && stackInSlot.getItem() instanceof Anomaly anomaly) {
                    anomaly.fuckNbt();
                    double x = VPUtil.getNbtD(stackInSlot, "VPReturnX");
                    double y = VPUtil.getNbtD(stackInSlot, "VPReturnY");
                    double z = VPUtil.getNbtD(stackInSlot, "VPReturnZ");
                    String key = VPUtil.getNbtS(stackInSlot, "VPReturnKey");
                    String path = VPUtil.getNbtS(stackInSlot, "VPReturnDir");
                    if(x != 0 && y != 0 && z != 0 && !key.isEmpty()) {
                        ServerLevel serverLevel = serverPlayer.getCommandSenderWorld().getServer().getLevel(VPUtil.getWorldKey(key,path));
                        if(serverLevel == null){
                            player.sendSystemMessage(Component.literal("World is null somehow..."));
                            event.setCanceled(true);
                            return;
                        }
                        if(ConfigHandler.anomaly.get()){
                            for(LivingEntity entity: VPUtil.getAbilityEntities(player,4,true,1,stackInSlot)){
                                if(VPUtil.isProtectedFromHit(player,entity))
                                    continue;
                                entity.teleportTo(serverLevel, x, y, z, java.util.Set.of(), entity.getYRot(), entity.getXRot());
                            }
                        }
                        else {
                            double radius = 4 * VPUtil.abilityAreaMultiplier(player, 1, stackInSlot);
                            for (Object entity : VPUtil.getEntitiesAroundOfType(Entity.class, player, radius, radius, radius, true)) {
                                if (entity instanceof ServerPlayer victim) {
                                    if(VPUtil.isProtectedFromHit(player,victim))
                                        continue;
                                    victim.teleportTo(serverLevel, x, y, z, 0, 0);
                                }
                                else if (entity instanceof Entity target) {
                                    if(VPUtil.isProtectedFromHit(player,target))
                                        continue;
                                    target.teleportTo(serverLevel, x, y, z, java.util.Set.of(), target.getYRot(), target.getXRot());
                                }
                            }
                        }
                        serverPlayer.teleportTo(serverLevel, x, y, z, 0, 0);
                    } else {
                        ServerLevel home = serverPlayer.getServer().getLevel(serverPlayer.getRespawnDimension());
                        net.minecraft.core.BlockPos respawn = serverPlayer.getRespawnPosition();
                        if(home == null || respawn == null) {
                            home = serverPlayer.getServer().overworld();
                            respawn = home.getSharedSpawnPos();
                        }
                        for(LivingEntity entity: VPUtil.getAbilityEntities(player,4,false,1,stackInSlot)){
                            if(VPUtil.isProtectedFromHit(player,entity))
                                continue;
                            entity.teleportTo(home, respawn.getX()+0.5, respawn.getY()+0.6, respawn.getZ()+0.5, java.util.Set.of(), entity.getYRot(), entity.getXRot());
                        }
                        serverPlayer.teleportTo(home, respawn.getX()+0.5, respawn.getY()+0.6, respawn.getZ()+0.5, serverPlayer.getYRot(), serverPlayer.getXRot());
                    }
                    event.setCanceled(true);
                }
            }
        }
    }

    @SubscribeEvent
    public static void enderPealEvent(EntityTeleportEvent.EnderPearl event){
        if(event.getEntity() instanceof Player player){
            for (LivingEntity livingEntity: VPUtil.getEntitiesAround(player,2,2,2,false)){
                if(livingEntity instanceof EnderMan && livingEntity.getPersistentData().getLong("VPTeleported") > System.currentTimeMillis())
                    player.getCapability(VestigeCapProvider.playerCap).ifPresent(vpCap -> vpCap.setChallenge(10, player));
            }
            if(VPUtil.hasVestige(ModItems.ANOMALY.get(),player)){
                ItemStack stack = VPUtil.getVestigeStack(Anomaly.class,player);
                VPUtil.setNbt(stack,"VPTeleports",Math.min(10,VPUtil.getNbtI(stack, "VPTeleports")+1));
            }
        }
    }

    @SubscribeEvent
    public static void endermanTeleportEvent(EntityTeleportEvent.EnderEntity event){
        if(event.getEntityLiving() instanceof EnderMan)
            event.getEntityLiving().getPersistentData().putLong("VPTeleported",System.currentTimeMillis()+500);
    }

    @SubscribeEvent
    public static void tameEvent(AnimalTameEvent event){
        Animal animal = event.getAnimal();
        Player player = event.getTamer();
        VestigeCap challange = player.getCapability(VestigeCapProvider.playerCap).orElse(null);
        if (challange == null) return;
        challange.addMobTame(event.getEntity().getType().toString(),player);
        if(animal instanceof Cat cat){
            String barsik = String.valueOf(cat.getVariant());
            barsik = barsik.substring("CatVariant[texture=minecraft:textures/entity/cat/".length());
            barsik = barsik.substring(0,barsik.length()-5);
            challange.addCat(barsik,player);
        }
        if(animal.getType().getDescriptionId().equals(challange.getRandomEntity())){
            challange.setChallenge(14, player);
            challange.setChaosTime(System.currentTimeMillis(),player);
            challange.setRandomEntity(VPUtil.getRandomEntity(),player);
        }
    }
    @SubscribeEvent
    public static void craftEvent(PlayerEvent.ItemCraftedEvent event){
        ItemStack stack = event.getCrafting();
        String desc = stack.getItem().getDescriptionId();
        if(desc.contains("gold")){
            Player player = event.getEntity();
            player.getCapability(VestigeCapProvider.playerCap).ifPresent(vpCap -> vpCap.addGold(desc,player));
        }
    }

    @SubscribeEvent
    public static void loginIn(PlayerEvent.PlayerLoggedInEvent event){
        Player player = event.getEntity();
        VestigeCap.initMaximum(player);
        player.getCapability(VestigeCapProvider.playerCap).ifPresent(cap -> {
            cap.checkInfiniteRefresher(player);
            cap.sync(player);
            VPUtil.resync(cap,player);
        });
        VPUtil.updateStats(player);
        if(player instanceof ServerPlayer serverPlayer) {
            LeaderboardUtil.forceReloadAsync();
            PacketHandler.sendToClient(new PlayerFlyPacket(7),serverPlayer);
            /*if(LeaderboardUtil.isLeaderboardsActive(player)) {
                if (player.isCreative())
                    LeaderboardUtil.setCheating(player);
            } else if(Math.random() < 0.1)
                player.sendSystemMessage(Component.translatable("vp.leaderboard.chat"));*/
        }
        MysteryChest.init();
        Vortex.init();
        //VPUtil.setRoflanEbalo(player,-1);
        VPUtil.antiResurrect(player,-1);
        VPUtil.antiTp(player,-1);
        if(player instanceof ServerPlayer serverPlayer && WelcomeBookData.get(serverPlayer.server).markGiven()){
            VPUtil.giveStack(new ItemStack(ModItems.WELCOME_BOOK.get()),player);
        }
    }

    @SubscribeEvent
    public static void loginOut(PlayerEvent.PlayerLoggedOutEvent event){
        Player player = event.getEntity();
        player.getCapability(VestigeCapProvider.playerCap).ifPresent(vpCap -> vpCap.sync(player));
        Ball.forget(player);
        CatEars.forget(player);
    }

    /** Mobs notice the wearer of the Cat Ears from half the distance. */
    @SubscribeEvent
    public static void catVisibility(LivingEvent.LivingVisibilityEvent event){
        if(event.getEntity() instanceof ServerPlayer player && VPUtil.hasVestige(ModItems.EARS.get(), player))
            event.modifyVisibility(Math.max(0, 1 - VPUtil.scalePower(0.5, 8, player)));
    }

    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void catNineLives(LivingDeathEvent event){
        if(event.getEntity() instanceof ServerPlayer player && CatEars.nineLives(player, event.getSource()))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void ballLanding(LivingFallEvent event){
        if(event.getEntity() instanceof ServerPlayer player && (Ball.useSoftLanding(player) || CatEars.landsOnFeet(player)))
            event.setCanceled(true);
    }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHeal(LivingHealEvent event){
        LivingEntity entity = event.getEntity();
        CompoundTag tag = entity.getPersistentData();
        if (tag != null) {
            if(!VPUtil.canResurrect(entity)) {
                event.setAmount(0);
                event.setCanceled(true);
                return;
            }
            if(tag.getLong("VPWhirlHeal") > System.currentTimeMillis())
                event.setAmount(Math.max(0,event.getAmount()-50));
            float healingBonus = VPUtil.getHealBonus(entity);
            float resedHeal = 0;
            if(healingBonus < 0)
                resedHeal = (event.getAmount()*(healingBonus/100))*-1;
            event.setAmount(Math.max(0,event.getAmount()+(event.getAmount()*(healingBonus/100))));
            float healDebt = VPUtil.getHealDebt(entity);
            if(healDebt > 0 && event.getAmount() > 0) {
                float lastHeal = event.getAmount();
                event.setAmount(Math.max(0, lastHeal - healDebt));
                if(healDebt-lastHeal > 0) {
                    resedHeal += lastHeal;
                    VPUtil.setHealDebt(entity,VPUtil.getHealDebt(entity)-lastHeal);
                }
                else {
                    resedHeal += event.getAmount();
                    VPUtil.setHealDebt(entity,0);
                }
            }
            if(entity instanceof Player player) {
                ItemStack flower = VPUtil.getVestigeStack(Flower.class,player);
                if(flower != null && flower.getItem() instanceof Flower flowerVestige && flowerVestige.isSpecialActive(flower)){
                    for(LivingEntity livingEntity: VPUtil.getAbilityEntities(player,20,true,2,flower)){
                        if (!(livingEntity instanceof Animal) && !(livingEntity instanceof Player && livingEntity != player
                                && (VPUtil.isFriendlyFireBetween(player, livingEntity) || VPUtil.isProtectedFromHit(player, livingEntity)))) continue;
                        livingEntity.heal(resedHeal);
                        VPUtil.spawnParticles(player, ParticleTypes.HEART,livingEntity.getX(),livingEntity.getY(),livingEntity.getZ(),4,0,0.5,0);
                        VPUtil.addRadiance(Flower.class,1,player);
                    }
                }
                event.setAmount(VPUtil.redirectGuardianHealing(player, event.getAmount()));
            }
            if(entity.getHealth()+event.getAmount() > entity.getMaxHealth() || entity.getPersistentData().getBoolean("VPMarkUlt")) {
                float overHeal = entity.getHealth() + event.getAmount() - entity.getMaxHealth();
                if(entity.getPersistentData().getBoolean("VPMarkUlt"))
                    overHeal = event.getAmount();
                if(entity instanceof Player player) {
                    if(VPUtil.hasStellarVestige(ModItems.TRIGON.get(), player)) {
                        VPUtil.regenOverShield(player, VPUtil.scalePower((float)(overHeal*ConfigHandler.trigonHeal.get()),19,player));
                    }
                }
                if(entity.getPersistentData().getBoolean("VPSweetUlt")){
                    float saturation = entity.getPersistentData().getFloat("VPSaturation");
                    if(saturation + overHeal < ConfigHandler.donutMaxSaturation.get())
                        entity.getPersistentData().putFloat("VPSaturation",overHeal+saturation);
                    else entity.getPersistentData().putFloat("VPSaturation",ConfigHandler.donutMaxSaturation.get());
                }
                if(entity.getPersistentData().getBoolean("MaskStellar") && entity.getPersistentData().getLong("VPMaskStellarCD")+1000 <= System.currentTimeMillis()){
                    VPUtil.equipmentDurability(5,entity);
                    entity.getPersistentData().putLong("VPMaskStellarCD",System.currentTimeMillis());
                }
            }
            if(entity.getPersistentData().getBoolean("VPMarkUlt")){
                entity.getPersistentData().putFloat("VPHealReduced",event.getAmount()+entity.getPersistentData().getFloat("VPHealReduced"));
                event.setAmount(0);
            }
            if(entity instanceof Player player) {
                if(VPUtil.hasCurse(player,2)) {
                    VPUtil.regenOverShield(player,event.getAmount());
                    event.setAmount(0);
                    event.setCanceled(true);
                }
            }
        }
    }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void teleportEvent(EntityTeleportEvent event){
        if(event.getEntity() instanceof LivingEntity entity){
            if(!VPUtil.canTeleport(entity))
                event.setCanceled(true);
            if(entity instanceof Player player && VPUtil.hasVestige(ModItems.ANOMALY.get(),player))
                VPUtil.addRadiance(Anomaly.class,5,player);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void effectEvent(MobEffectEvent.Added event){
        if(event.getEntity() instanceof Player player && event.getEffectInstance() != null){
            if(VPUtil.hasVestige(ModItems.CATALYST.get(),player) && !event.getEffectInstance().getEffect().isBeneficial())
                VPUtil.addRadiance(Catalyst.class,5,player);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void entityChangeDimension(EntityTravelToDimensionEvent event){
        if(event.getEntity() instanceof LivingEntity entity){
            if(!VPUtil.canTeleport(entity))
                event.setCanceled(true);
        }
    }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void playerChangeDimension(EntityTravelToDimensionEvent event){
        Entity player = event.getEntity();
        if(!VPUtil.canTeleport(player))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void struck(EntityStruckByLightningEvent event){
        if(event.getEntity() instanceof Creeper creeper && !creeper.getCommandSenderWorld().isClientSide){
            for(LivingEntity entity: VPUtil.getEntitiesAround(creeper,4,4,4,false)){
                if(entity instanceof Player player && player.getPersistentData().getLong("VPBallChallCd") <= System.currentTimeMillis()) {
                    player.getPersistentData().putLong("VPBallChallCd",System.currentTimeMillis()+1000);
                    player.getCapability(VestigeCapProvider.playerCap).ifPresent(vpCap -> vpCap.setChallenge(18,player));
                    break;
                }
            }
        }
    }

    @SubscribeEvent
    public static void dropExpEvent(LivingExperienceDropEvent event){
        if(ServerConfig.cruelMode.get()) {
            if(VPUtil.isNightmareBoss(event.getEntity()))
                event.setDroppedExperience((int)(event.getDroppedExperience() * ServerConfig.expMultiplier.get() * 10));
            else if(VPUtil.isEmpoweredMob(event.getEntity()))
                event.setDroppedExperience((int)(event.getDroppedExperience() * (1+ServerConfig.expMultiplier.get()/10)));
            else if(VPUtil.isBoss(event.getEntity()))
                event.setDroppedExperience((int)(event.getDroppedExperience() * ServerConfig.expMultiplier.get()));
            }
        if(event.getAttackingPlayer() != null) {
            Player player = event.getAttackingPlayer();
            if(player.getCapability(VestigeCapProvider.playerCap).map(cap -> cap.getVip()).orElse(0L) > System.currentTimeMillis())
                event.setDroppedExperience(event.getDroppedExperience() * 4);
        }
    }

    @SubscribeEvent
    public static void advancementEvent(AdvancementEvent.AdvancementEarnEvent event){
        Player player = event.getEntity();
        if(player.tickCount > 20 && !player.level().isClientSide && !event.getAdvancement().getId().getPath().startsWith("recipes/") && event.getAdvancement().getDisplay() != null) {
            VestigeCap cap = player.getCapability(VestigeCapProvider.playerCap).orElse(null);
            if (cap == null) return;
            cap.addAdvancement(player);
            if (new Random().nextDouble() < (ConfigHandler.mysteryChestAdvancementChance.get() + (ConfigHandler.mysteryChestAdvancementBoost.get() * cap.getAdvancements()))) {
                ItemStack stack = new ItemStack(ModItems.MYSTERY_CHEST.get());
                VPUtil.setNbt(stack,"VPOpen",0);
                VPUtil.giveStack(stack, event.getEntity());
            }
        }
    }

    private static final UUID BOSS_HEALTH_ID = com.pyding.vp.util.ForgeCompat.modifierId(new ResourceLocation(VestigesOfThePresent.MODID,"vp.boss_health"));
    private static final Map<LivingEntity, CompoundTag> LAST_BOSS_SYNC = new WeakHashMap<>();

    @SubscribeEvent
    public static void serverTick(ServerTickEvent event){
        if (event.phase == TickEvent.Phase.END) VPUtil.clearEntities(event.getServer(),false);
        if (event.phase == TickEvent.Phase.END) com.pyding.vp.util.DelayedLoot.tick(event.getServer());
    }

    private static CompoundTag guardianBossSnapshot(Entity entity) {
        CompoundTag snapshot = new CompoundTag();
        CompoundTag data = entity.getPersistentData();
        for (String key : data.getAllKeys()) {
            if (key.startsWith("VP") && data.get(key) != null) snapshot.put(key, data.get(key).copy());
        }
        return snapshot;
    }

    @SubscribeEvent
    public static void bossTracking(PlayerEvent.StartTracking event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getTarget() instanceof LivingEntity living && VPUtil.isBoss(living)) {
            PacketHandler.sendToClient(new SendEntityNbtToClient(guardianBossSnapshot(living), living.getId()), player);
        }
    }

    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent event){
        LivingEntity entity = event.getEntity();
        {
            if (!entity.level().isClientSide && entity.tickCount % 20 == 0) TameChallenge.check(entity);
            if (entity instanceof ServerPlayer winterPlayer) com.pyding.vp.entity.winter.WinterEvent.playerTick(winterPlayer);
            if (!entity.level().isClientSide && entity.tickCount % 40 == 0 && entity.getPersistentData().hasUUID(com.pyding.vp.entity.winter.WinterEvent.OWNER)
                    && entity.level().getGameTime() >= entity.getPersistentData().getLong(com.pyding.vp.entity.winter.WinterEvent.EXPIRY)) {
                entity.discard();
                return;
            }
            if (entity instanceof ServerPlayer pendingChestPlayer) {
                com.pyding.vp.network.packets.ButtonPressPacket.deliverPendingRewards(pendingChestPlayer);
                if (pendingChestPlayer.getPersistentData().getBoolean("VPAcsNeedsRefresh")) {
                    pendingChestPlayer.getPersistentData().remove("VPAcsNeedsRefresh");
                    ModItems.RING_OF_FALLEN_STAR.get().refreshStats(pendingChestPlayer);
                }
            }
            CompoundTag tag = entity.getPersistentData();
            Random random = java.util.concurrent.ThreadLocalRandom.current();
            if (!entity.isAlive())
                return;
            com.pyding.vp.util.FreezeMechanics.tick(entity);
            if (!entity.isAlive()) return;
            if (entity.getHealth() > entity.getMaxHealth())
                entity.setHealth(entity.getMaxHealth());
            if (entity.tickCount % 20 == 0 && (VPUtil.getShield(entity) > 0 || VPUtil.getOverShield(entity) > 0))
                VPUtil.syncEntity(entity);
            try {
                if (!entity.level().isClientSide && ConfigHandler.isLoaded() && ServerConfig.cruelMode.get() && VPUtil.isBoss(entity) && entity.getAttributes() != null && !entity.getAttributes().hasModifier(Attributes.MAX_HEALTH, BOSS_HEALTH_ID)) {
                    VPUtil.spawnBoss(entity);
                }
            }catch (Exception ignored){

            }
            if (!entity.level().isClientSide && entity instanceof Mob enemy) com.pyding.vp.util.SoulGuardianAggro.tick(enemy);
            if (!entity.level().isClientSide && tag.hasUUID("VPPlayer")) {
                com.pyding.vp.util.SoulGuardian.tick(entity);
            } else if (!entity.level().isClientSide && tag.contains("VPSoulOriginalPersistence")) {
                com.pyding.vp.util.SoulGuardian.release(entity, null);
            }
            VPUtil.bindTick(entity);
            if (entity instanceof TropicalFish fish) {
                long eat = fish.getPersistentData().getLong("VPEating");
                if (eat > 0) {
                    if (eat + ConfigHandler.eatingMinutes.get() * 60 * 1000 < System.currentTimeMillis() && !fish.getPersistentData().getBoolean("VPEat")) {
                        fish.getPersistentData().putBoolean("VPEat", true);
                        VPUtil.spawnSphere(fish, ParticleTypes.HEART, 20, 2, 0.1f);
                    }
                    if (entity.tickCount % 20 == 0) {
                        VPUtil.spawnSphere(fish, ParticleTypes.BUBBLE, 10, 2, 0.1f);
                        for (LivingEntity livingEntity : VPUtil.getEntitiesAround(entity, 30, 30, 30, false)) {
                            if (livingEntity instanceof Monster monster) {
                                monster.setTarget(fish);
                            }
                        }
                    }
                }
            }
        /*if(entity.tickCount < 10 && VPUtil.isBoss(entity))
            entity.heal(9999);*/
            if (entity.tickCount % 20 == 0) {
                if (ServerConfig.cruelMode.get() && VPUtil.isBoss(entity))
                    entity.heal((float) (entity.getMaxHealth() * ServerConfig.healPercent.get()));
                if (VPUtil.isNpc(entity.getType())) {
                    VPUtil.antiTp(entity, 99999);
                }
                if (entity.getPersistentData().getLong("VPLyra1") != 0 && entity.getPersistentData().getLong("VPLyra1") < System.currentTimeMillis()) {
                    entity.getAttributes().removeAttributeModifiers(VPUtil.createAttributeMap(Attributes.MAX_HEALTH,  1.6f, AttributeModifier.Operation.MULTIPLY_TOTAL, "vp.lyra.1"));
                    entity.getPersistentData().putLong("VPLyra1", 0);
                }
                if (VPUtil.hasLyra(entity, 2))
                    entity.heal(10*VPUtil.lyraPower(entity));
                if (entity.getPersistentData().getLong("VPLyra5") != 0 && entity.getPersistentData().getLong("VPLyra5") < System.currentTimeMillis()) {
                    entity.getAttributes().removeAttributeModifiers(VPUtil.createAttributeMap(Attributes.ARMOR,  100, AttributeModifier.Operation.ADDITION, "vp.lyra.5"));
                        entity.getPersistentData().putLong("VPLyra5", 0);
                    }
                    if (entity.getPersistentData().getLong("VPRuneUlt") != 0 && entity.getPersistentData().getLong("VPRuneUlt") < System.currentTimeMillis()) {
                        entity.getAttributes().removeAttributeModifiers(VPUtil.createAttributeMap(Attributes.ARMOR, 0, AttributeModifier.Operation.ADDITION, "vp.rune"));
                        entity.getAttributes().removeAttributeModifiers(VPUtil.createAttributeMap(Attributes.ARMOR_TOUGHNESS, 0, AttributeModifier.Operation.ADDITION, "vp.rune2"));
                        entity.getPersistentData().putLong("VPRuneUlt", 0);
                    }
                if (entity.getPersistentData().getLong("VPWhirlVoid") != 0 && entity.getPersistentData().getLong("VPWhirlVoid") < System.currentTimeMillis()) {
                    entity.getAttributes().removeAttributeModifiers(VPUtil.createAttributeMap(Attributes.MAX_HEALTH, 0.2f, AttributeModifier.Operation.MULTIPLY_TOTAL, "vp.whirl_health"));
                    entity.getPersistentData().putLong("VPWhirlVoid", 0);
                }
                if (entity.getPersistentData().getBoolean("VPWaved")) {
                    for (LivingEntity livingEntity : VPUtil.getEntitiesAround(entity, 20, 20, 20, false)) {
                        if (livingEntity instanceof SillySeashell sillySeashell) {
                            if (entity.getPersistentData().getInt("VPAbuse") >= 10) {
                                VPUtil.teleportRandomly(livingEntity, 15);
                                continue;
                            }
                            if (entity instanceof Monster monster) {
                                if (monster.isWithinMeleeAttackRange(sillySeashell))
                                    monster.getPersistentData().putInt("VPAbuse", 0);
                                else
                                    monster.getPersistentData().putInt("VPAbuse", monster.getPersistentData().getInt("VPAbuse") + 1);
                            }
                        }
                    }
                }
                if (tag.getFloat("VPHealResMask") != 0) {
                    tag.putFloat("VPHealResMask", 0);
                }
                if (tag.getBoolean("MaskStellar")) {
                    tag.putBoolean("MaskStellar", false);
                }
                if (VPUtil.isNightmareBoss(entity))
                    entity.getPersistentData().putFloat("VPDPSAbsorb", (float) (entity.getMaxHealth() * ConfigHandler.nightmareDpsCap.get()));
                else if (VPUtil.isBoss(entity))
                    entity.getPersistentData().putFloat("VPDPSAbsorb", (float) (entity.getMaxHealth() * ServerConfig.absorbCruel.get()));
            }
            if (entity.getPersistentData().getLong("VPBubble") > System.currentTimeMillis()) {
                VPUtil.spawnSphere(entity, ParticleTypes.BUBBLE, 60, 3, 1);
                if (entity.tickCount % 20 == 0 && entity.getKillCredit() != null && entity.getKillCredit() instanceof Player player) {
                    entity.hurt(player.damageSources().drown(), 10);
                    VPUtil.play(player, SoundRegistry.BUBBLE1.get());
                }
            }
            if (!entity.level().isClientSide && VPUtil.isNightmareBoss(entity) && !tag.hasUUID("VPPlayer")) {
                VPUtil.nightmareTickEvent(entity);
            }
            if (entity.getPersistentData().getInt("VPGravity") > 30)
                entity.getPersistentData().putInt("VPGravity", 30);
            if (entity.getPersistentData().getLong("VPSoulRottingStellar") >= System.currentTimeMillis() && VPUtil.getSoulIntegrity(entity) < (VPUtil.getMaxSoulIntegrity(entity) * 0.5))
                VPUtil.clearEffects(entity, true);
            if (entity.tickCount % 1200 == 0) {
                VPUtil.modifySoulIntegrity(entity, 10);
            }
            if (entity.getPersistentData().getLong("VPAntiShield") != 0 && entity.getPersistentData().getLong("VPAntiShield") <= System.currentTimeMillis()) {
                entity.getPersistentData().putLong("VPAntiShield", 0);
            }
            if (entity.getPersistentData().getLong("VPDonutSpecial") != 0 && entity.getPersistentData().getLong("VPDonutSpecial") <= System.currentTimeMillis())
                entity.getPersistentData().putLong("VPDonutSpecial", 0);
            if (entity.getPersistentData().getLong("VPFlowerStellar") != 0 && entity.getPersistentData().getLong("VPFlowerStellar") <= System.currentTimeMillis())
                entity.getPersistentData().putLong("VPFlowerStellar", 0);
            if (entity.getPersistentData().getLong("VPPrismBuff") != 0 && entity.getPersistentData().getLong("VPPrismBuff") <= System.currentTimeMillis()) {
                entity.getPersistentData().putLong("VPPrismBuff", 0);
                entity.getPersistentData().putInt("VPPrismDamage", 0);
            }
            if (!entity.level().isClientSide && entity.tickCount % 20 == 0) VPUtil.negativnoDisenchant(entity);
            if (entity.tickCount % 2 == 0) {
                if (entity instanceof ServerPlayer player && !player.getCommandSenderWorld().isClientSide) {
                    List<LivingEntity> list = VPUtil.ray(player, 3, 50, true);
                    if (list.isEmpty()) {
                        player.getPersistentData().putFloat("VPRender1", 0);
                        player.getPersistentData().putFloat("VPRender2", 0);
                        player.getPersistentData().putFloat("VPRender3", 0);
                        player.getPersistentData().putString("VPRender4", "");
                    } else {
                        for (LivingEntity target : list) {
                            player.getPersistentData().putFloat("VPRender1", VPUtil.getShield(target));
                            player.getPersistentData().putFloat("VPRender2", VPUtil.getOverShield(target));
                            player.getPersistentData().putFloat("VPRender3", VPUtil.getHealDebt(target));
                            player.getPersistentData().putString("VPRender4", VPUtil.getSoulIntegrity(target) + "/" + VPUtil.getMaxSoulIntegrity(target));
                            break;
                        }
                    }
                    VPUtil.syncIfChanged(player);
                } else if (!entity.level().isClientSide && VPUtil.isBoss(entity)) {
                    CompoundTag snapshot = guardianBossSnapshot(entity);
                    CompoundTag previous = LAST_BOSS_SYNC.get(entity);
                    boolean full = previous == null || entity.tickCount % 100 == 0;
                    if (full || !snapshot.equals(previous)) {
                        CompoundTag changed = new CompoundTag();
                        List<String> removed = new ArrayList<>();
                        if (previous != null) {
                            for (String key : previous.getAllKeys()) {
                                if (!snapshot.contains(key)) removed.add(key);
                            }
                        }
                        for (String key : snapshot.getAllKeys()) {
                            if (full || !java.util.Objects.equals(snapshot.get(key), previous.get(key)))
                                changed.put(key, snapshot.get(key).copy());
                        }
                        LAST_BOSS_SYNC.put(entity, snapshot);
                        PacketHandler.tracking(entity, new SendEntityNbtToClient(changed, entity.getId(), removed));
                    }
                }
            }
            if(event.getEntity() instanceof ServerPlayer serverPlayer){
                if(entity.tickCount % 6000 == 0){
                    LeaderboardUtil.reloadAsync();
                    PacketHandler.sendToClient(new PlayerFlyPacket(15),serverPlayer);
                }
            }
            if (entity.tickCount % 20 == 0 && entity instanceof ServerPlayer playerServer) {
                playerServer.getCapability(VestigeCapProvider.playerCap).ifPresent(cap -> {
                    cap.sync(playerServer);
                    if (cap.getVip() > System.currentTimeMillis()) {
                        playerServer.addEffect(new MobEffectInstance(VPEffects.VIP_EFFECT.get(), (int) Math.min((cap.getVip() - System.currentTimeMillis()) * 20 / 1000, Integer.MAX_VALUE), 0, false, false));
                    } else {
                        playerServer.removeEffect(VPEffects.VIP_EFFECT.get());
                    }
                });
                if (VPUtil.isEvent(playerServer)) {
                    PacketHandler.sendToClient(new PlayerFlyPacket(2), playerServer);
                }
                if(playerServer.getPersistentData().getInt("VPNDevour") > 0
                        && playerServer.getPersistentData().getLong("VPNDevourTime") < System.currentTimeMillis())
                    playerServer.getPersistentData().putInt("VPNDevour",0);
                if (VPUtil.hasStellarVestige(ModItems.CHAOS.get(), playerServer)) {
                    for (LivingEntity livingEntity : VPUtil.getAbilityEntities(playerServer, 20, false,1,null)) {
                        if (VPUtil.isProtectedFromHit(playerServer, livingEntity))
                            continue;
                        float healDebt = (float) (VPUtil.getHealDebt(livingEntity) / ConfigHandler.chaosCoreStellarHpRes.get());
                        if (healDebt > 0 && VPUtil.getOverShield(livingEntity) <= 0) {
                            if (healDebt > livingEntity.getMaxHealth())
                                VPUtil.deadInside(livingEntity, playerServer);
                            else
                                livingEntity.getAttributes().addTransientAttributeModifiers(VPUtil.createAttributeMap(Attributes.MAX_HEALTH, -healDebt, AttributeModifier.Operation.ADDITION, "vp.chaos.maxhp"));
                        }
                    }
                }
                if (VPUtil.hasVestige(ModItems.LYRA.get(), playerServer)) {
                    for (net.minecraft.core.BlockPos pos : net.minecraft.core.BlockPos.betweenClosed(playerServer.blockPosition().offset(-3, -3, -3), playerServer.blockPosition().offset(3, 3, 3))) {
                        if (playerServer.level().getBlockState(pos).is(net.minecraft.world.level.block.Blocks.JUKEBOX)
                                && playerServer.level().getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.JukeboxBlockEntity jukebox && jukebox.isRecordPlaying()) {
                            playerServer.getPersistentData().putLong("VPJuke", System.currentTimeMillis() + 5000);
                            break;
                        }
                    }
                }
                if (playerServer.isInWaterRainOrBubble() && VPUtil.hasVestige(ModItems.WHIRLPOOL.get(), playerServer)) {
                    playerServer.heal(VPUtil.scalePower(playerServer.getMaxHealth() * 0.05f, 24, playerServer));
                }
                if (playerServer.getPersistentData().getLong("VPIgnisTime") != 0 && playerServer.getPersistentData().getLong("VPIgnisTime") < System.currentTimeMillis()) {
                    playerServer.getPersistentData().putLong("VPIgnisTime", 0);
                    playerServer.getPersistentData().putFloat("VPIgnis", 0);
                    playerServer.getAttributes().removeAttributeModifiers(VPUtil.createAttributeMap(Attributes.MAX_HEALTH,  1, AttributeModifier.Operation.ADDITION, "vp.ignis_hp"));
                    playerServer.getAttributes().removeAttributeModifiers(VPUtil.createAttributeMap(Attributes.ARMOR, 1, AttributeModifier.Operation.ADDITION, "vp.ignis_armor"));
                }
                float curseMultiplier = VPUtil.getCurseMultiplier(playerServer, 1);
                if (curseMultiplier != 0 && (!playerServer.getAttributes().hasModifier(Attributes.MAX_HEALTH, com.pyding.vp.util.ForgeCompat.modifierId(new ResourceLocation(VestigesOfThePresent.MODID,"vp.vestige_curse.1")))
                        || Math.abs(playerServer.getAttributes().getModifierValue(Attributes.MAX_HEALTH, com.pyding.vp.util.ForgeCompat.modifierId(new ResourceLocation(VestigesOfThePresent.MODID,"vp.vestige_curse.1"))) - curseMultiplier) > 1.0E-4)) {
                    playerServer.getAttributes().addTransientAttributeModifiers(VPUtil.createAttributeMap(Attributes.MAX_HEALTH,  curseMultiplier, AttributeModifier.Operation.MULTIPLY_TOTAL, "vp.vestige_curse.1"));
                } else if (curseMultiplier == 0 && playerServer.getAttributes().hasModifier(Attributes.MAX_HEALTH, com.pyding.vp.util.ForgeCompat.modifierId(new ResourceLocation(VestigesOfThePresent.MODID,"vp.vestige_curse.1")))) {
                    playerServer.getAttributes().removeAttributeModifiers(VPUtil.createAttributeMap(Attributes.MAX_HEALTH,  1, AttributeModifier.Operation.MULTIPLY_TOTAL, "vp.vestige_curse.1"));
                }
                float shield = VPUtil.getShield(playerServer);
                float overShield = VPUtil.getOverShield(playerServer);
                if (VPUtil.hasCurse(playerServer, 5)) {
                    if (shield > 0)
                        tag.putFloat("VPShield", 0);
                    if (overShield > 0)
                        tag.putFloat("VPOverShield", 0);
                }
                VPUtil.setLuck(playerServer);
                VPUtil.sync(playerServer);
            }
            if (entity.tickCount % 1000 == 0)
                Objects.requireNonNull(entity.getAttribute(Attributes.MAX_HEALTH)).removeModifier(com.pyding.vp.util.ForgeCompat.modifierId(new ResourceLocation(VestigesOfThePresent.MODID,"vp.chaos.maxhp")));
            if (event.getEntity() instanceof Player player) {
                if (player.getPersistentData().getInt("VPHold") > 0)
                    player.getPersistentData().putInt("VPHold", player.getPersistentData().getInt("VPHold") - 1);
                if (entity.tickCount % 4000 == 0 && random.nextDouble() < VPUtil.getChance(0.2 + ConfigHandler.easterChance.get() / 100d, player)) {
                    if (VPUtil.isEasterEvent()) {
                        VPUtil.spawnEgg(player);
                    }
                }
                List<ItemStack> slotResultList = VPUtil.getVestigeList(player);
                CompoundTag playerTag = player.getPersistentData();
                if (playerTag == null)
                    playerTag = new CompoundTag();
                if (player.tickCount % 1000 == 0) {
                    player.getPersistentData().putInt("VPDevourerShow", 0);
                }
                if (player.tickCount % 1200 == 0) {
                    player.getPersistentData().putFloat("VPHeadBonus", 0);
                }
                if (com.pyding.vp.util.FreezeMechanics.isFullyFrozen(player)) {
                    if (playerTag.getBoolean("VPButton1")) playerTag.putBoolean("VPButton1", false);
                    if (playerTag.getBoolean("VPButton2")) playerTag.putBoolean("VPButton2", false);
                    if (playerTag.getBoolean("VPButton3")) playerTag.putBoolean("VPButton3", false);
                    if (playerTag.getBoolean("VPButton4")) playerTag.putBoolean("VPButton4", false);
                } else if (playerTag.getBoolean("VPButton1") || playerTag.getBoolean("VPButton3")) {
                    List<ItemStack> stackList = VPUtil.getFirstVestige(player);
                    ItemStack stackInSlot = null;
                    if (!stackList.isEmpty())
                        stackInSlot = stackList.get(0);
                    if (stackInSlot != null && stackInSlot.getItem() instanceof Vestige vestige) {
                        if (player.getPersistentData().getBoolean("VPButton1")) {
                            vestige.setSpecialActive(vestige.specialMaxTime(stackInSlot), player, stackInSlot);
                        } else {
                            vestige.refreshUltimateDuration(stackInSlot, player);
                            vestige.setUltimateActive(vestige.ultimateMaxTime(stackInSlot), player, stackInSlot);
                        }
                    }
                    player.getPersistentData().putBoolean("VPButton1", false);
                    player.getPersistentData().putBoolean("VPButton3", false);
                } else if (playerTag.getBoolean("VPButton2") || playerTag.getBoolean("VPButton4")) {
                    ItemStack stack;
                    if (slotResultList.size() > 1)
                        stack = slotResultList.get(1);
                    else if (!slotResultList.isEmpty())
                        stack = slotResultList.get(0);
                    else stack = null;
                    if (stack != null && stack.getItem() instanceof Vestige vestige) {
                        if (player.getPersistentData().getBoolean("VPButton2")) {
                            vestige.setSpecialActive(vestige.specialMaxTime(stack), player, stack);
                        } else {
                            vestige.refreshUltimateDuration(stack, player);
                            vestige.setUltimateActive(vestige.ultimateMaxTime(stack), player, stack);
                        }
                    }
                    player.getPersistentData().putBoolean("VPButton2", false);
                    player.getPersistentData().putBoolean("VPButton4", false);
                }
                if (player.tickCount % 20 == 0) {
                    for (ItemStack stack : player.getInventory().items) {
                        if (stack.getItem() instanceof Accessory accessory) {
                            if (Accessory.getType(stack) == 0 && !player.getCommandSenderWorld().isClientSide)
                                accessory.init(stack, player);
                        }
                    }
                    long archBuffExpires = player.getPersistentData().getLong("VPArchBuff");
                    if (archBuffExpires > 0 && archBuffExpires <= System.currentTimeMillis()) {
                        Archlinx.removeModifiers(player);
                        player.getPersistentData().remove("VPArchBuff");
                    }
                    if(VPUtil.isCursed(player)) {
                        if(!player.hasEffect(VPEffects.DISAPPOINED.get()))
                            player.addEffect(new MobEffectInstance(VPEffects.DISAPPOINED.get(), 40));
                    } else player.removeEffect(VPEffects.DISAPPOINED.get());
                    if (!VPUtil.canTeleport(player)) {
                        if (!player.hasEffect(VPEffects.ANTI_TELEPORT.get()))
                            player.addEffect(new MobEffectInstance(VPEffects.ANTI_TELEPORT.get(), 40));
                    } else player.removeEffect(VPEffects.ANTI_TELEPORT.get());
                    if (entity.getPersistentData().getLong("VPSoulRottingStellar") >= System.currentTimeMillis() && VPUtil.getSoulIntegrity(entity) < (VPUtil.getMaxSoulIntegrity(entity) * 0.9)) {
                        if (!player.hasEffect(VPEffects.ANTI_SHIELD.get()))
                            player.addEffect(new MobEffectInstance(VPEffects.ANTI_SHIELD.get(), 40));
                    } else player.removeEffect(VPEffects.ANTI_SHIELD.get());
                    if (player.getPersistentData().getLong("VPOrchestra") > System.currentTimeMillis()) {
                        if (!player.hasEffect(VPEffects.ORCHESTRA.get()))
                            player.addEffect(new MobEffectInstance(VPEffects.ORCHESTRA.get(), 40));
                    } else player.removeEffect(VPEffects.ORCHESTRA.get());
                    if (player.getPersistentData().getLong("VPForbidden") > System.currentTimeMillis() || player.getPersistentData().getLong("VPBubble") > System.currentTimeMillis()) {
                        if (!player.hasEffect(VPEffects.SILENCE.get()))
                            player.addEffect(new MobEffectInstance(VPEffects.SILENCE.get(), 40));
                    } else player.removeEffect(VPEffects.SILENCE.get());
                }
                if (!slotResultList.isEmpty()) {
                    if (slotResultList.get(0).getItem() instanceof Vestige vestige) {
                        if (vestige.getVestigeNumber(slotResultList.get(0)) != player.getPersistentData().getInt("VPCurioSucks1"))
                            vestige.curioSucks(player, slotResultList.get(0));
                        player.getPersistentData().putInt("VPCurioSucks1", vestige.getVestigeNumber(slotResultList.get(0)));
                    } else {
                        player.getPersistentData().putInt("VPCurioSucks1", 0);
                        VPUtil.vestigeNullify(player);
                    }
                    if (slotResultList.size() > 1 && slotResultList.get(1).getItem() instanceof Vestige vestige) {
                        if (vestige.getVestigeNumber(slotResultList.get(1)) != player.getPersistentData().getInt("VPCurioSucks2"))
                            vestige.curioSucks(player, slotResultList.get(1));
                        player.getPersistentData().putInt("VPCurioSucks2", vestige.getVestigeNumber(slotResultList.get(1)));
                    } else if (player.getPersistentData().getInt("VPCurioSucks2") > 0) {
                        player.getPersistentData().putInt("VPCurioSucks2", 0);
                        VPUtil.vestigeNullify(player);
                    }
                } else if (player.getPersistentData().getInt("VPCurioSucks1") != 0 || player.getPersistentData().getInt("VPCurioSucks2") != 0) {
                    player.getPersistentData().putInt("VPCurioSucks1", 0);
                    player.getPersistentData().putInt("VPCurioSucks2", 0);
                    VPUtil.vestigeNullify(player);
                }
            /*ItemStack stack = player.inventoryMenu.getCarried();
            System.out.println(stack);
            if(stack.getItem() instanceof Vestige vestige){
                System.out.println("yes yes skibidy");
                vestige.curioSucks(player,stack);
            }*/
                VestigeCap cap = player.getCapability(VestigeCapProvider.playerCap).orElse(null);
                if (cap == null) return;
                if (player.tickCount % 8000 == 0 && VPUtil.getCurrentBiome(player) != null) {
                    Level level = player.getCommandSenderWorld();
                    String biome = VPUtil.getCurrentBiome(player).getPath();
                    if (biome.contains("ocean") && !biome.contains("frozen") && !biome.contains("cold")) {
                        double chance = ConfigHandler.oysterChance.get();
                        if (biome.contains("warm"))
                            chance *= 3;
                        if (random.nextDouble() < VPUtil.getChance(chance, player)) {
                            HungryOyster oyster = new HungryOyster(ModEntities.OYSTER.get(), level);
                            oyster.setPos(player.getX(), player.getY(), player.getZ());
                            if (VPUtil.teleportRandomly(oyster, 30, true)) {
                                level.addFreshEntity(oyster);
                                if (random.nextDouble() < VPUtil.getChance(0.1, player)) {
                                    oyster.getPersistentData().putBoolean("VPCool", true);
                                    VPUtil.syncEntity(oyster);
                                }
                                VPUtil.play(player, SoundRegistry.BUBBLEPOP.get(), oyster.getX(), oyster.getY(), oyster.getZ(), 0.4f);
                                for (int i = 0; i < 3; i++) {
                                    TropicalFish fish = new TropicalFish(EntityType.TROPICAL_FISH, level);
                                    fish.setPos(player.getX(), player.getY(), player.getZ());
                                    VPUtil.teleportRandomly(fish, 30, true);
                                    fish.getPersistentData().putLong("VPEating", System.currentTimeMillis());
                                    level.addFreshEntity(fish);
                                }
                            }
                        }
                    } else if (biome.contains("ocean") && biome.contains("deep") && !biome.contains("warm")) {
                        double chance = ConfigHandler.seashellChance.get();
                        if (biome.contains("cold") || biome.contains("frozen"))
                            chance *= 3;
                        if (random.nextDouble() < VPUtil.getChance(chance, player)) {
                            SillySeashell shell = new SillySeashell(ModEntities.SEASHELL.get(), level);
                            shell.setPos(player.getX(), player.getY(), player.getZ());
                            if (VPUtil.teleportRandomly(shell, 30, true)) {
                                level.addFreshEntity(shell);
                                VPUtil.play(player, SoundRegistry.BUBBLEPOP.get(), shell.getX(), shell.getY(), shell.getZ(), 0.4f);
                            }
                        }
                    }
                }
                cap.addBiome(player);
                cap.addDimension(player, player.getCommandSenderWorld().dimension().location().getPath(), player.getCommandSenderWorld().dimension().location().getNamespace());
                boolean maximumChanged = false;
                if (player instanceof ServerPlayer && VanillaChallenges.changed(player)) VestigeCap.initMaximum(player);
                for (int i = 0; i < VestigeCap.totalVestiges; i++) {
                    if (i + 1 == 27 && !com.pyding.vp.entity.winter.WinterEvent.active()) continue;
                    int maximum = VestigeCap.getMaximum(i + 1, player);
                    // Keep the displayed maximum equal to the checked one, even if the config changed after login.
                    if (player instanceof ServerPlayer && player.getPersistentData().getInt("VPMaxChallenge" + (i + 1)) != maximum) {
                        player.getPersistentData().putInt("VPMaxChallenge" + (i + 1), maximum);
                        maximumChanged = true;
                    }
                    if (cap.getChallenge(i + 1) >= maximum && !cap.hasCoolDown(i + 1) && maximum > 0) {
                        if (i + 1 == 11) {
                            if (player.getPersistentData().getLong("VPGiveVestigeCd") == 0) {
                                player.getPersistentData().putLong("VPGiveVestigeCd", System.currentTimeMillis() + 10000);
                            }
                            if (player.getPersistentData().getLong("VPGiveVestigeCd") < System.currentTimeMillis()) {
                                player.getPersistentData().putLong("VPGiveVestigeCd", 0);
                                cap.giveVestige(player, i + 1);
                            }
                        } else cap.giveVestige(player, i + 1);
                    }
                }
                if (maximumChanged) VPUtil.sync(player);
                if (System.currentTimeMillis() - cap.getTimeCd() >= VPUtil.coolDown(player)) {
                    cap.clearCoolDown(player);
                    cap.addTimeCd(System.currentTimeMillis(), player);
                }
                if (!player.getCommandSenderWorld().isClientSide && ConfigHandler.lore.get() && !cap.getSleep() && player.tickCount > 24000 && player.tickCount < 24100 && !cap.getLore(player, 2)) {
                    player.sendSystemMessage(Component.translatable("vp.sleep"));
                    cap.setSleep(true);
                }
                if (player.tickCount % 100 == 0 && !cap.getLore(player, 1))
                    cap.addLore(player, 1);
                if (cap.getLore(player, 4) && player.tickCount % 24000 == 0)
                    cap.addLore(player, 6);
                if (cap.getLore(player, 7) && player.tickCount % 24000 == 0)
                    cap.addLore(player, 8);
                if (cap.getChaosTime() <= 0) {
                    cap.setChaosTime(System.currentTimeMillis(), player);
                    cap.setRandomEntity(VPUtil.getRandomEntity(), player);
                }
                if (cap.getRandomEntity().isEmpty())
                    cap.setRandomEntity(VPUtil.getRandomEntity(), player);
                if (cap.getChaosTime() + VPUtil.getChaosTime() < System.currentTimeMillis()) {
                    cap.setChallenge(14, 0, player);
                    cap.setChaosTime(System.currentTimeMillis(), player);
                    cap.setRandomEntity(VPUtil.getRandomEntity(), player);
                }
                if (player.isSleepingLongEnough()) {
                    cap.addLore(player, 2);
                    if (cap.getLore(player, 3))
                        cap.addLore(player, 5);
                }
            } else if (entity.tickCount < 20) {
                VPUtil.modifySoulIntegrity(entity, 99999);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerCloned(PlayerEvent.Clone event) {
        Player oldPlayer = event.getOriginal();
        Player newPlayer = event.getEntity();
        if (newPlayer.level().isClientSide || oldPlayer == newPlayer) return;
        oldPlayer.reviveCaps();
        try {
            oldPlayer.getCapability(VestigeCapProvider.playerCap).ifPresent(oldData ->
                    newPlayer.getCapability(VestigeCapProvider.playerCap).ifPresent(newData -> {
                        newData.copyNBT(oldData);
                    }));
            if (event.isWasDeath()) VipActivator.loadInventory(oldPlayer, newPlayer);
        } finally {
            oldPlayer.invalidateCaps();
        }
        VPUtil.printTrack("Was Clone, IsWasDeath: " + event.isWasDeath(), newPlayer);
    }

    @SubscribeEvent
    public static void onPlayerRespawned(PlayerEvent.PlayerRespawnEvent event) {
        resendPlayerData(event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        resendPlayerData(event.getEntity());
    }

    /** The client drops its copy on respawn and dimension change, so the next sync must not be skipped. */
    private static void resendPlayerData(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) return;
        VPUtil.forgetSync(serverPlayer);
        player.getCapability(VestigeCapProvider.playerCap).ifPresent(cap -> {
            VestigeCap.initMaximum(player);
            cap.forceSync(player);
            VPUtil.resync(cap, player);
        });
    }

    @SubscribeEvent
    public static void onPlayerPickUp(net.minecraftforge.event.entity.player.EntityItemPickupEvent event){
        Player player = event.getEntity();
        ItemStack stack = event.getItem().getItem();
        if(stack.getItem() instanceof Vestige vestige){
            vestige.curioSucks(player,stack);
        }
    }


    @SubscribeEvent
    public static void onAnvilUse(AnvilRepairEvent event) {
        Player player = event.getEntity();
        ItemStack right = event.getRight();
        for (Enchantment enchantment : EnchantmentHelper.getEnchantments(right).keySet()) {
            if (enchantment.isCurse()) {
                player.getCapability(VestigeCapProvider.playerCap).ifPresent(vpCap -> vpCap.setChallenge(7, player));
                break;
            }
        }
    }

    @SubscribeEvent
    public static void onMobSpawn(EntityJoinLevelEvent event) {
        if(event.getEntity() instanceof Player player){
            VestigeCap cap = player.getCapability(VestigeCapProvider.playerCap).orElse(null);
            if (cap == null) return;
            if (!player.level().isClientSide) {
                if (cap.getSoulIntegrity() <= 0) {
                    VPUtil.modifySoulIntegrity(player, (int) Math.max(1,VPUtil.getMaxSoulIntegrity(player) * (float)Math.pow(0.9, cap.getSoulDeaths())));
                    cap.increaseSoulDeaths(player);
                }
            }
            VPUtil.updateStats(player);
            VPUtil.antiResurrect(player,-1);
            if(player.hasEffect(VPEffects.VIP_EFFECT.get())){
                player.removeEffect(VPEffects.VIP_EFFECT.get());
            }
            if(player.level().isClientSide){
                PacketHandler.sendToServer(new SendClientDataToServerPacket(1,System.getProperty("os.name").toLowerCase(Locale.ROOT)));
                VPUtil.osMap.put(player.getUUID(),System.getProperty("os.name").toLowerCase(Locale.ROOT));
            }

        }
        else if(event.getEntity() instanceof LivingEntity entity) {
            VPUtil.modifySoulIntegrity(entity, 99999);
            if (ConfigHandler.isLoaded() && ServerConfig.cruelMode.get() && !entity.level().isClientSide()) {
                RandomSource random = entity.getRandom();
                if(ServerConfig.healthBoost.get() > 1 && !VPUtil.isBoss(entity) && !(entity instanceof com.pyding.vp.entity.winter.WinterSnowman)) {
                    entity.getAttributes().addTransientAttributeModifiers(VPUtil.createAttributeMap(Attributes.MAX_HEALTH, (float) (ServerConfig.healthBoost.get() + 0), AttributeModifier.Operation.MULTIPLY_TOTAL, "vp.cruel_health"));
                    entity.setHealth(entity.getMaxHealth());
                }
                if (VPUtil.isBoss(entity))
                    VPUtil.spawnBoss(entity);
                else if (entity instanceof Monster monster && !com.pyding.vp.util.SoulGuardian.owned(entity)) {
                    double chance = ServerConfig.empoweredChance.get();
                    if(random.nextDouble() < (chance <= 0.01 ? chance*10 : chance * (1 + Math.exp(-chance)))) {
                        for(EquipmentSlot equipmentslot : EquipmentSlot.values()) {
                            if (equipmentslot.getType() == EquipmentSlot.Type.ARMOR && monster.getItemBySlot(equipmentslot).isEmpty())
                                monster.setItemSlot(equipmentslot, new ItemStack(VPUtil.getRandomArmor(equipmentslot)));
                        }
                    }
                    if(random.nextDouble() < chance) {
                        VPUtil.boostEntity(entity, 5, entity.getHealth() * 3 * (float) (0.5 + 4 * random.nextDouble()), entity.getHealth() * (float) (0.5 + 4 * random.nextDouble()));
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent event){
        Player player = event.getPlayer();
        Block block = event.getState().getBlock();
        VestigeCap cap = player.getCapability(VestigeCapProvider.playerCap).orElse(null);
        if(block instanceof FlowerBlock flowerBlock) {
            if (cap != null) cap.addFlower(flowerBlock.getDescriptionId(), player);
        }
        if(block instanceof CoralBlock || block instanceof CoralPlantBlock || block instanceof CoralWallFanBlock || block instanceof CoralFanBlock) {
            if (cap != null) cap.addSea(block.getDescriptionId(), player);
        }
        if(VPUtil.getOres().contains(block.getDescriptionId())) {
            if (cap != null) cap.addOre(block.getDescriptionId(), player);
            if(VPUtil.hasVestige(ModItems.TREASURE.get(),player)){
                if(player.getRandom().nextDouble() < VPUtil.getChance(0.06,player))
                    VPUtil.giveStack(new ItemStack(ModItems.MINERAL_CLUSTER.get()),player);
                VPUtil.addRadiance(Treasure.class,2,player);
            }
        }
        Level level = player.level();
        if(player.getPersistentData().getInt("VPBreak") > player.tickCount+2)
            player.getPersistentData().putInt("VPBreak",player.tickCount);
        if(player instanceof ServerPlayer serverPlayer && !Treasure.isDigging() && player.getPersistentData().getInt("VPBreak") < player.tickCount && player.getMainHandItem().getItem() instanceof PickaxeItem && VPUtil.hasVestige(ModItems.TREASURE.get(),player)){
            ItemStack stack = VPUtil.getVestigeStack(Treasure.class,player);
            player.getPersistentData().putInt("VPBreak",player.tickCount);
            if(stack != null && stack.getItem() instanceof Treasure treasure && treasure.isUltimateActive(stack) && player.hasCorrectToolForDrops(event.getState())){
                Treasure.dig(serverPlayer, event.getPos(), event.getState().getDestroySpeed(level, event.getPos()), treasure.getRadius(stack));
            }
        }
        if((block instanceof FlowerBlock || block instanceof CropBlock) && VPUtil.hasVestige(ModItems.FLOWER.get(),player) && player.getRandom().nextDouble() < VPUtil.getChance(0.01,player)){
            VPUtil.giveStack(new ItemStack(ModItems.BOX_SAPLINGS.get()),player);
        }
    }

    @SubscribeEvent
    public static void fishEvent(ItemFishedEvent event){
        event.getDrops().removeIf(drop -> drop.getItem() instanceof Vestige);
        Player player = event.getEntity();
        Random random = new Random();
        if(VPUtil.hasVestige(ModItems.PEARL.get(), player)){
            if(player.getPersistentData().getInt("VPLures") > 0) {
                float drowning = player.getMaxAirSupply() - player.getAirSupply();
                player.getPersistentData().putInt("VPLures", player.getPersistentData().getInt("VPLures") - 1);
                ItemStack stack = VPUtil.getFishDrop(player);
                if (drowning > 0 && !event.getDrops().isEmpty()
                        && random.nextDouble() < VPUtil.getChance(drowning / 100, player)) {
                    stack = VPUtil.getFishDrop(player);
                    VPUtil.giveStack(event.getDrops().get(random.nextInt(event.getDrops().size())).copy(), player);
                }
                if (player.getCapability(VestigeCapProvider.playerCap).map(cap -> cap.getPearls()).orElse(0) > 0) {
                    Enchantment fortuneHolder = Enchantments.FISHING_LUCK;
                    int luck = (int) (net.minecraft.world.item.enchantment.EnchantmentHelper.getItemEnchantmentLevel(fortuneHolder, player.getMainHandItem()) / 3f + player.getAttributeValue(Attributes.LUCK) / 10);
                    if (random.nextDouble() < VPUtil.getChance(Math.min(0.001d, luck / 1000d), player)) {
                        ItemStack itemStack;
                        if (random.nextDouble() < VPUtil.getChance(Math.min(0.01d, luck / 1000d), player))
                            itemStack = new ItemStack(ModItems.BOX.get());
                        else if (random.nextDouble() < VPUtil.getChance(Math.min(0.1d, luck / 100d), player))
                            itemStack = new ItemStack(ModItems.BOX_EGGS.get());
                        else itemStack = new ItemStack(ModItems.BOX_SAPLINGS.get());
                        VPUtil.giveStack(itemStack, player);
                        VPUtil.play(player, SoundRegistry.SUCCESS.get());
                    }
                }
                VPUtil.giveStack(stack, player);
            }
            VPUtil.addRadiance(Pearl.class,3,player);
        }
    }

    @SubscribeEvent
    public static void onPlaced(BlockEvent.EntityPlaceEvent event){
        if(event.getEntity() instanceof Player player) {
            if (event.getState().getBlock() instanceof FlowerBlock && ConfigHandler.failFlowers.get()) {
                player.getCapability(VestigeCapProvider.playerCap).ifPresent(vpCap -> vpCap.failChallenge(16,player));
            }
        }
    }

    @SubscribeEvent
    public static void onProjectileImpact(ProjectileImpactEvent event) {
        Projectile proj = event.getProjectile();
        HitResult ray = event.getRayTraceResult();
        if (!(ray instanceof EntityHitResult ehr)) return;
        if (ehr.getEntity() instanceof com.pyding.vp.entity.castle.CastleWallEntity) {
            event.setCanceled(true);
            if (!proj.level().isClientSide) proj.discard();
            return;
        }
        if (!(ehr.getEntity() instanceof LivingEntity target)) return;
        if (!(proj.getOwner() instanceof Player player)) return;
        double hitY = proj.getY();
        double eyeY = target.getY() + target.getEyeHeight();
        player.getPersistentData().putString("VPHeadTarget", hitY >= eyeY ? target.getStringUUID() : "");
        if (hitY >= eyeY) {
            player.getPersistentData().putBoolean("VPHeadshot",true);
            player.getPersistentData().putBoolean("VPWasHeadshot",true);
            if(VPUtil.hasVestige(ModItems.ARCHLINX.get(),player)) {
                VPUtil.addRadiance(Archlinx.class,7,player);
                player.getPersistentData().putFloat("VPHeadBonus",player.getPersistentData().getFloat("VPHeadBonus")+1);
                if(VPUtil.getOs(player).contains("linux")) {
                    VPUtil.stealShields(target,player,VPUtil.scalePower(5,25,player),false);
                }
                VPUtil.spawnSphere(target,ParticleTypes.ENCHANTED_HIT,25,1.5f,0.2f);
                if(player.getPersistentData().getInt("VPArchShots") > 0) {
                    VPUtil.dealDamage(target, player, player.damageSources().freeze(), VPUtil.scalePower(130f,25,player), 2);
                    VPUtil.addRadiance(Archlinx.class,VPUtil.getRadianceSpecial(),player);
                    player.getPersistentData().putInt("VPArchShots",player.getPersistentData().getInt("VPArchShots")-1);
                    VPUtil.spawnSphere(target,ParticleTypes.SNOWFLAKE,25,1.5f,0.2f);
                }
            }
        } else if(player.getPersistentData().getInt("VPArchShots") > 0 && VPUtil.hasVestige(ModItems.ARCHLINX.get(),player)){
            VPUtil.dealDamage(target,player,player.damageSources().freeze(),VPUtil.scalePower(30f,25,player),2);
            VPUtil.addRadiance(Archlinx.class,VPUtil.getRadianceSpecial(),player);
            player.getPersistentData().putInt("VPArchShots",player.getPersistentData().getInt("VPArchShots")-1);
            VPUtil.spawnSphere(target,ParticleTypes.SNOWFLAKE,25,1.5f,0.2f);
        }
    }

    @SubscribeEvent
    public static void onBowUseTick(LivingEntityUseItemEvent.Tick event) {
        if (event.getEntity() instanceof Player player &&
                event.getItem().getItem() instanceof BowItem) {
            float bonus = player.getPersistentData().getFloat("VPHeadBonus");
            if (bonus > 0) {
                float speedMultiplier = 1.0f + (0.05f * bonus);
                int newDuration = event.getDuration() - (int)(1 * speedMultiplier);
                event.setDuration(Math.max(newDuration, 0));
            }
        }
    }

    @SubscribeEvent
    public static void enchantEvent(EnchantmentLevelSetEvent event){
    }
    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        VPCommands.register(event.getDispatcher());
    }


    @SubscribeEvent
    public static void tooltipEvent(ItemTooltipEvent event){
        ItemStack stack = event.getItemStack();
        if(VPUtil.getNbtB(stack, "VPMirrored"))
            event.getToolTip().add(Component.translatable("vp.mirrored").withStyle(ChatFormatting.BOLD).withStyle(ChatFormatting.DARK_AQUA));
    }

    @SubscribeEvent
    public static void onEffect(MobEffectEvent.Added event){
        if(event.getEntity() instanceof Player player) {
            player.getCapability(VestigeCapProvider.playerCap).ifPresent(vpCap -> vpCap.addEffect(event.getEffectInstance().getDescriptionId(), player));
        }
    }
}
