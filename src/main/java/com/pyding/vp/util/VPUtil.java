package com.pyding.vp.util;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Lists;
import com.google.common.collect.Multimap;
import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.compat.NoGriefCompat;
import com.pyding.vp.capability.VestigeCap;
import com.pyding.vp.capability.VestigeCapProvider;
import com.pyding.vp.client.*;
import com.pyding.vp.client.sounds.SoundRegistry;
import com.pyding.vp.effects.VPEffects;
import com.pyding.vp.entity.*;
import com.pyding.vp.item.*;
import com.pyding.vp.item.accessories.Accessory;
import com.pyding.vp.item.vestiges.*;
import com.pyding.vp.mixin.*;
import com.pyding.vp.network.PacketHandler;
import com.pyding.vp.network.packets.*;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.fish.TropicalFish;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceWithEnchantedBonusCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class VPUtil {
    public static Iterable<ItemStack> getArmorSlots(LivingEntity entity) {
        return java.util.List.of(entity.getItemBySlot(EquipmentSlot.FEET),
                entity.getItemBySlot(EquipmentSlot.LEGS),
                entity.getItemBySlot(EquipmentSlot.CHEST),
                entity.getItemBySlot(EquipmentSlot.HEAD));
    }


    public static boolean hurtOnServer(Entity target, DamageSource source, float amount) {
        return target.level() instanceof ServerLevel level && target.hurtServer(level, source, amount);
    }

    public static VestigeCap getCap(Player player){
        return player.getData(VestigeCapProvider.PLAYER_DATA.get());
    }

    public static void setNbt(ItemStack stack, String key, Object value) {
        if (stack == null || stack.isEmpty()) return;
        net.minecraft.nbt.Tag next;
        if (value instanceof Integer i) next = net.minecraft.nbt.IntTag.valueOf(i);
        else if (value instanceof Float f) next = net.minecraft.nbt.FloatTag.valueOf(f);
        else if (value instanceof String text) next = net.minecraft.nbt.StringTag.valueOf(text);
        else if (value instanceof Double d) next = net.minecraft.nbt.DoubleTag.valueOf(d);
        else if (value instanceof Boolean b) next = net.minecraft.nbt.ByteTag.valueOf(b);
        else if (value instanceof Long l) next = net.minecraft.nbt.LongTag.valueOf(l);
        else if (value instanceof UUID uuid) next = new net.minecraft.nbt.IntArrayTag(net.minecraft.core.UUIDUtil.uuidToIntArray(uuid));
        else return;
        if (next.equals(readTag(stack).get(key))) return;
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.put(key, next));
    }

    public static CompoundTag getTag(ItemStack stack) {
        CustomData data = stack == null ? null : stack.get(DataComponents.CUSTOM_DATA);
        return data != null ? data.copyTag() : new CompoundTag();
    }

    private static final CompoundTag EMPTY_READ_TAG = new CompoundTag();

    private static CompoundTag readTag(ItemStack stack) {
        CustomData data = stack == null ? null : stack.get(DataComponents.CUSTOM_DATA);
        return data != null ? data.tag : EMPTY_READ_TAG;
    }

    public static String getNbtS(ItemStack stack, String key) { return readTag(stack).getStringOr(key, ""); }
    public static boolean getNbtB(ItemStack stack, String key) { return readTag(stack).getBooleanOr(key, false); }
    public static int getNbtI(ItemStack stack, String key) { return readTag(stack).getIntOr(key, 0); }
    public static float getNbtF(ItemStack stack, String key) { return readTag(stack).getFloatOr(key, 0.0F); }
    public static double getNbtD(ItemStack stack, String key) { return readTag(stack).getDoubleOr(key, 0.0D); }
    public static long getNbtL(ItemStack stack, String key) { return readTag(stack).getLongOr(key, 0L); }
    public static UUID getNbtU(ItemStack stack, String key) { return readTag(stack).read(key, net.minecraft.core.UUIDUtil.CODEC).orElseThrow(); }
    public static boolean hasUUID(ItemStack stack, String key) { return readTag(stack).read(key, net.minecraft.core.UUIDUtil.CODEC).isPresent(); }
    public static boolean hasNbt(ItemStack stack, String key) { return readTag(stack).contains(key); }

    public static long coolDown(Player player){
        if(ServerConfig.leaderboard.get())
            return 12*60*60*1000;
        double reduce = 1;
        if(getSet(player) == 10)
            reduce = 0.9;
        return (long) (ConfigHandler.cooldown.get()*60*60*1000*reduce);
    }

    public static void onVestigeAbilityUsed(Player player) {
        if (!player.level().isClientSide() && getSet(player) == 1) player.heal(player.getMaxHealth() * 0.1F);
    }

    public static double abilityAreaMultiplier(Player player, int type, ItemStack ability) {
        double multiplier = 1D;
        ItemStack treasureStack = getVestigeStack(Treasure.class, player);
        if (treasureStack != null && treasureStack.getItem() instanceof Treasure treasure && treasure.isUltimateActive(treasureStack))
            multiplier += Math.min(10, treasure.getRadius(treasureStack)) * 0.05D;
        if (getSet(player) == 5) multiplier -= 0.5D;
        if (type == 3 && ability != null) {
            float bonus = getNbtF(ability, "VPUltimateAreaBonus");
            if (Float.isFinite(bonus)) multiplier += Math.max(0F, bonus);
        }
        return Math.max(0.1D, multiplier);
    }

    public static List<LivingEntity> getAbilityEntities(Player player, double radius, boolean self, int type, ItemStack ability) {
        return getAbilityEntities(player, radius, radius, radius, self, type, ability);
    }

    public static List<LivingEntity> getAbilityEntities(Player player, double x, double y, double z, boolean self, int type, ItemStack ability) {
        double scale = abilityAreaMultiplier(player, type, ability);
        return player.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(player.getX() - x * scale, player.getY() - y * scale, player.getZ() - z * scale,
                        player.getX() + x * scale, player.getY() + y * scale, player.getZ() + z * scale),
                entity -> self || entity != player);
    }

    public static List<LivingEntity> getEntities(Player player,double radius,boolean self){
        if(hasVestige(ModItems.TREASURE.get(),player)){
            ItemStack stack = getVestigeStack(Treasure.class,player);
            if(stack != null && stack.getItem() instanceof Treasure treasure && treasure.isUltimateActive(stack))
                radius *= 1+treasure.getRadius(stack)*0.05;
        }
        List<LivingEntity> list = new ArrayList<>(player.level().getEntitiesOfClass(LivingEntity.class, new AABB(player.getX()+radius,player.getY()+radius,player.getZ()+radius,player.getX()-radius,player.getY()-radius,player.getZ()-radius)));
        if(!self)
            list.remove(player);
        return list;
    }

    public static float damagePercentBonus(Player player,int type){
        float percentBonus = 1;
        int set = type >= 1 && type <= 3 ? getSet(player) : 0;
        if (type >= 1 && type <= 3 && set == 5) percentBonus += 200;
        if(type == 1)
            percentBonus += 0;
        else if(type == 2) {
            if(set == 2)
                percentBonus += 400;
            percentBonus += player.getPersistentData().getFloatOr("VPTrigonBonus", 0.0F);
            if(hasVestige(ModItems.ANOMALY.get(),player)) {
                ItemStack stack = getVestigeStack(Anomaly.class, player);
                percentBonus += scalePower(VPUtil.getNbtI(stack, "VPTeleports")*20f,10,player);
            }
        }
        else if(type == 3) {
            if(set == 4)
                percentBonus += 200;
            percentBonus += scalePower(player.getPersistentData().getIntOr("VPGravity", 0) * 20f,3,player);
        }
        if(hasLyra(player,4))
            percentBonus += 50*lyraPower(player);
        if(hasVestige(ModItems.CATALYST.get(),player)){
            percentBonus += scalePower(getEffectsHas(player,true).size()*10f,17,player);
        }
        if(hasVestige(ModItems.NIGHTMARE_DEVOURER.get(),player))
            percentBonus += player.getPersistentData().getIntOr("VPNDevour", 0);
        return percentBonus;
    }

    public static boolean isCursed(LivingEntity entity){
        if(entity instanceof Player player){
            return VPUtil.getCap(player).getBookCurse() > System.currentTimeMillis();
        } else return entity.getPersistentData().getLongOr("VPBookCurse", 0L) > System.currentTimeMillis();
    }

    /** With PvP or friendly fire off the game rejects damage a player deals to themself, so such damage has no attacker. */
    private static DamageSource damageSourceFor(LivingEntity entity, Player player, DamageSource source){
        if(entity == player && !player.canHarmPlayer(player))
            return new DamageSource(source.typeHolder());
        return new DamageSource(source.typeHolder(),player);
    }

    public static void dealDamage(LivingEntity entity,Player player, DamageSource source, float percent, int type){
        if(entity instanceof com.pyding.vp.entity.winter.WinterSnowman && FreezeMechanics.isIceDamage(source)) return;
        if(isProtectedFromHit(player,entity))
            return;
        entity.getPersistentData().putInt("VPDealType",type);
        entity.invulnerableTime = 0;
        ItemStack stack = player.getMainHandItem();
        boolean hasDurability = stack.isDamageableItem() && stack.getDamageValue()+1 < stack.getMaxDamage();
        if(hasDurability) {
            stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        }
        if(hasVestige(ModItems.DEVOURER.get(),player) && player.getPersistentData().getIntOr("VPDevourerHits", 0) > 0 && !canTeleport(entity)){
            int soulDamage = 1;
            if(type == 1)
                soulDamage = 3;
            else if(type == 2)
                soulDamage = 7;
            else if(type == 3)
                soulDamage = 10;
            VPUtil.modifySoulIntegrity(entity,player, (VPUtil.scalePower(soulDamage,15,player)*-1));
            VPUtil.modifySoulIntegrity(player,player, (VPUtil.scalePower(soulDamage,15,player)*-1));
            player.getPersistentData().putInt("VPDevourerHits", player.getPersistentData().getIntOr("VPDevourerHits", 0) - 1);
        }
        DamageSource damageSource = damageSourceFor(entity,player,source);
        player.getPersistentData().putBoolean("VPAttacked",damageSource.getEntity() == player);
        com.pyding.vp.util.VPUtil.hurtOnServer(entity, damageSource,getAttack(player,hasDurability)*((percent+damagePercentBonus(player,type))/100));
    }

    public static void dealDamage(LivingEntity entity,Player player, DamageSource source, float damage, int type, boolean invulPierce){
        if(entity instanceof com.pyding.vp.entity.winter.WinterSnowman && FreezeMechanics.isIceDamage(source)) return;
        if(isProtectedFromHit(player,entity))
            return;
        entity.getPersistentData().putInt("VPDealType",type);
        if(invulPierce)
            entity.invulnerableTime = 0;
        ItemStack stack = player.getMainHandItem();
        boolean hasDurability = stack.isDamageableItem() && stack.getDamageValue()+1 < stack.getMaxDamage();
        if(hasDurability) {
            stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        }
        if(hasVestige(ModItems.DEVOURER.get(),player) && player.getPersistentData().getIntOr("VPDevourerHits", 0) > 0 && !canTeleport(entity)){
            int soulDamage = 1;
            if(type == 1)
                soulDamage = 3;
            else if(type == 2)
                soulDamage = 7;
            else if(type == 3)
                soulDamage = 10;
            VPUtil.modifySoulIntegrity(entity,player, (VPUtil.scalePower(soulDamage,15,player)*-1));
            VPUtil.modifySoulIntegrity(player,player, (VPUtil.scalePower(soulDamage,15,player)*-1));
            player.getPersistentData().putInt("VPDevourerHits", player.getPersistentData().getIntOr("VPDevourerHits", 0) - 1);
        }
        float curseMultiplier = getCurseMultiplier(player,4);
        if(curseMultiplier > 0)
            damage *= curseMultiplier;
        DamageSource damageSource = damageSourceFor(entity,player,source);
        player.getPersistentData().putBoolean("VPAttacked",damageSource.getEntity() == player);
        com.pyding.vp.util.VPUtil.hurtOnServer(entity, damageSource,damage*(1 + damagePercentBonus(player,type)/100));
    }

    public static boolean hasVestige(Item item, Player player) {
        return item instanceof Vestige && player != null && CuriosApi.getCuriosInventory(player)
                .flatMap(handler -> handler.findFirstCurio(stack -> stack != null && !stack.isEmpty() && stack.getItem() == item)).isPresent();
    }

    public static ItemStack getVestigeStack(Vestige vestige, Player player) {
        if (player == null || vestige == null) return null;
        return CuriosApi.getCuriosInventory(player)
                .flatMap(handler -> handler.findFirstCurio(stack -> stack != null && !stack.isEmpty() && stack.getItem() == vestige))
                .map(SlotResult::stack).orElse(null);
    }
    public static ItemStack getVestigeStack(Class vestige, Player player) {
        if (player == null) return null;
        return CuriosApi.getCuriosInventory(player)
                .flatMap(handler -> handler.findFirstCurio(stack -> stack != null && !stack.isEmpty() && stack.getItem().getClass() == vestige))
                .map(SlotResult::stack).orElse(null);
    }
    public static List<ItemStack> getFirstVestige(Player player) {
        List<ItemStack> stacks = new ArrayList<>(1);
        CuriosApi.getCuriosInventory(player).flatMap(handler -> handler.findFirstCurio(stack -> stack.getItem() instanceof Vestige))
                .ifPresent(result -> stacks.add(result.stack()));
        return stacks;
    }
    public static List<ItemStack> getVestigeList(Player player) {
        List<ItemStack> stacks = new ArrayList<>();
        CuriosApi.getCuriosInventory(player).ifPresent(handler -> {
            for (SlotResult result : handler.findCurios(stack -> stack.getItem() instanceof Vestige)) stacks.add(result.stack());
        });
        return stacks;
    }

    public static List<ItemStack> getCurioList(Player player) {
        List<ItemStack> stacks = new ArrayList<>();
        CuriosApi.getCuriosInventory(player).ifPresent(handler -> {
            for (SlotResult result : handler.findCurios(stack -> stack.getItem() instanceof ICurioItem)) stacks.add(result.stack());
        });
        return stacks;
    }

    public static List<ItemStack> getAccessoryList(Player player) {
        List<ItemStack> stacks = new ArrayList<>();
        CuriosApi.getCuriosInventory(player).ifPresent(handler -> {
            for (SlotResult result : handler.findCurios(stack -> stack.getItem() instanceof Accessory)) stacks.add(result.stack());
        });
        return stacks;
    }

    public static boolean hasStellarVestige(Item item,Player player){
        if(!(item instanceof Vestige))
            return false;
        List<SlotResult> result = new ArrayList<>();
        CuriosApi.getCuriosInventory(player).ifPresent(handler -> {
            // Not findCurios(Item): Curios caches it for the tick, so a vestige that was just taken off would still be found
            result.addAll(handler.findCurios(stack -> stack != null && !stack.isEmpty() && stack.getItem() == item));
        });
        for(SlotResult stack: result){
            if(stack.stack().getItem() instanceof Vestige vestige && vestige.isStellar(stack.stack()))
                return true;
        }
        return false;
    }

    public static List<LivingEntity> getEntitiesAround(Player player,double x, double y, double z){
        if(hasVestige(ModItems.TREASURE.get(),player)){
            ItemStack stack = getVestigeStack(Treasure.class,player);
            if(stack != null && stack.getItem() instanceof Treasure treasure && treasure.isUltimateActive(stack)) {
                x *= 1 + treasure.getRadius(stack) * 0.05;
                y *= 1 + treasure.getRadius(stack) * 0.05;
                z *= 1 + treasure.getRadius(stack) * 0.05;
            }
        }
        return player.level().getEntitiesOfClass(LivingEntity.class, new AABB(player.getX()+x,player.getY()+y,player.getZ()+z,player.getX()-x,player.getY()-y,player.getZ()-z));
    }

    public static List getEntitiesAroundOfType(Class entityClass,Player player,double x, double y, double z,boolean self){
        if(self)
            return player.level().getEntitiesOfClass(entityClass, new AABB(player.getX()+x,player.getY()+y,player.getZ()+z,player.getX()-x,player.getY()-y,player.getZ()-z));
        else {
            List list = new ArrayList<>();
            for(Object entity: player.level().getEntitiesOfClass(entityClass, new AABB(player.getX()+x,player.getY()+y,player.getZ()+z,player.getX()-x,player.getY()-y,player.getZ()-z))){
                if(entity != player)
                    list.add(entity);
            }
            return list;
        }
    }

    public static List<LivingEntity> getEntitiesAround(Player player,double x, double y, double z,boolean self){
        if(hasVestige(ModItems.TREASURE.get(),player)){
            ItemStack stack = getVestigeStack(Treasure.class,player);
            if(stack != null && stack.getItem() instanceof Treasure treasure && treasure.isUltimateActive(stack)) {
                x *= 1 + treasure.getRadius(stack) * 0.05;
                y *= 1 + treasure.getRadius(stack) * 0.05;
                z *= 1 + treasure.getRadius(stack) * 0.05;
            }
        }
        if(self)
            return player.level().getEntitiesOfClass(LivingEntity.class, new AABB(player.getX()+x,player.getY()+y,player.getZ()+z,player.getX()-x,player.getY()-y,player.getZ()-z));
        else {
            List<LivingEntity> list = new ArrayList<>();
            for(LivingEntity entity: player.level().getEntitiesOfClass(LivingEntity.class, new AABB(player.getX()+x,player.getY()+y,player.getZ()+z,player.getX()-x,player.getY()-y,player.getZ()-z))){
                if(entity != player)
                    list.add(entity);
            }
            return list;
        }
    }

    public static List<LivingEntity> getEntitiesAround(LivingEntity entity,double x, double y, double z,boolean self){
        if(entity instanceof Player player && hasVestige(ModItems.TREASURE.get(),player)){
            ItemStack stack = getVestigeStack(Treasure.class,player);
            if(stack != null && stack.getItem() instanceof Treasure treasure && treasure.isUltimateActive(stack)) {
                x *= 1 + treasure.getRadius(stack) * 0.05;
                y *= 1 + treasure.getRadius(stack) * 0.05;
                z *= 1 + treasure.getRadius(stack) * 0.05;
            }
        }
        if(self)
            return entity.level().getEntitiesOfClass(LivingEntity.class, new AABB(entity.getX()+x,entity.getY()+y,entity.getZ()+z,entity.getX()-x,entity.getY()-y,entity.getZ()-z));
        else {
            List<LivingEntity> list = new ArrayList<>();
            for(LivingEntity livingEntity: entity.level().getEntitiesOfClass(LivingEntity.class, new AABB(entity.getX()+x,entity.getY()+y,entity.getZ()+z,entity.getX()-x,entity.getY()-y,entity.getZ()-z))){
                if(livingEntity != entity)
                    list.add(livingEntity);
            }
            return list;
        }
    }

    public static List<LivingEntity> getEntitiesAround(Entity player,double x, double y, double z,boolean self){
        if(self)
            return player.level().getEntitiesOfClass(LivingEntity.class, new AABB(player.getX()+x,player.getY()+y,player.getZ()+z,player.getX()-x,player.getY()-y,player.getZ()-z));
        else {
            List<LivingEntity> list = new ArrayList<>();
            for(LivingEntity entity: player.level().getEntitiesOfClass(LivingEntity.class, new AABB(player.getX()+x,player.getY()+y,player.getZ()+z,player.getX()-x,player.getY()-y,player.getZ()-z))){
                if(entity != player)
                    list.add(entity);
            }
            return list;
        }
    }

    public static void adaptiveDamageHurt(LivingEntity entity, Player player,float percent){
        boolean adopted = entity.getPersistentData().getBooleanOr("VPCrownDR", false);
        int damage = entity.getPersistentData().getIntOr("VPCrownDamage", 0);
        if(damage >= playerDamageSources(player,player).size())
            damage = 0;
        if(adopted){
            VPUtil.addRadiance(Crown.class,5,player);
            damage++;
            if(damage >= playerDamageSources(player,player).size())
                damage = 0;
            entity.getPersistentData().putInt("VPCrownDamage", damage);
        }
        DamageSource source = new DamageSource(playerDamageSources(player,entity).get(damage).typeHolder(),player);
        dealDamage(entity,player,source,percent,2);
        VPUtil.addRadiance(Crown.class,VPUtil.getRadianceSpecial(),player);
        //this fucking stinky dinky spaggety code wrote by an absolute disgusting imbecile(me lol) didn't work even after 20 tries to fix it
    }

    public static DamageSource randomizeDamageType(Player player){
        List<DamageSource> sources = playerDamageSources(player,player);
        int numba = new Random().nextInt(sources.size());
        return sources.get(numba);
    }

    public static float getShieldBonus(LivingEntity entity){
        float curseMultiplier = 0;
        if(entity instanceof Player player) {
            curseMultiplier = getCurseMultiplier(player,2);
        }
        float shieldBonus = (entity.getPersistentData().getFloatOr("VPShieldBonusDonut", 0.0F)
                +entity.getPersistentData().getFloatOr("VPShieldBonusFlower", 0.0F)
                +entity.getPersistentData().getFloatOr("VPAcsShields", 0.0F)
                +entity.getPersistentData().getFloatOr("VPRuneBonus", 0.0F)
                +entity.getPersistentData().getIntOr("VPNDevour", 0)
                -entity.getPersistentData().getFloatOr("VPIgnis", 0.0F)
                -curseMultiplier);
        if(entity.getPersistentData().getLongOr("VPBallDebuff", 0L) > System.currentTimeMillis())
            shieldBonus -= ConfigHandler.ballDebuff.get();
        if(hasLyra(entity,6))
            shieldBonus += 70*lyraPower(entity);
        return shieldBonus;
    }

    public static void addShield(LivingEntity entity,float amount,boolean add){
        if(entity.getPersistentData().getLongOr("VPSoulRottingStellar", 0L) >= System.currentTimeMillis() && VPUtil.getSoulIntegrity(entity) < (VPUtil.getMaxSoulIntegrity(entity)*0.9))
            return;
        CompoundTag tag = entity.getPersistentData();
        float shieldBonus = getShieldBonus(entity);
        float shield;
        if(!add) {
            if(amount*(1 + shieldBonus/100) > tag.getFloatOr("VPShield", 0F))
                shield = amount*(1 + shieldBonus/100);
            else return;
        }
        else shield = tag.getFloatOr("VPShield", 0F) + amount*(1 + shieldBonus/100);
        if(entity instanceof Player player) {
            float curseShield = getCurseMultiplier(player, 5);
            if (curseShield != 0) {
                cursedShield(player, curseShield, shield);
                return;
            }
        }
        Random random = new Random();
        if(tag.getLongOr("VPAntiShield", 0L) < System.currentTimeMillis()) {
            if(entity instanceof Player player && hasVestige(ModItems.SOULBLIGHTER.get(), player)){
                if(random.nextDouble() < getChance(0.2,player))
                    addOverShield(player,shield*0.05f,false);
            }
            tag.putFloat("VPShield", shield);
            if(entity instanceof Player player && VPUtil.hasVestige(ModItems.DONUT.get(),player))
                VPUtil.addRadiance(SweetDonut.class,10,player);
        }
        if(entity instanceof ServerPlayer player) {
            PacketHandler.sendToClient(new SendPlayerNbtToClient(player.getUUID(), player.getPersistentData()),player);
        } else {
            if(!entity.level().isClientSide())
                PacketHandler.sendToAllAround(new SendEntityNbtToClient(entity.getPersistentData(),entity.getId()),entity);
        }
        if(tag.getFloatOr("VPShieldInit", 0F) == 0) {
            tag.putFloat("VPShieldInit", shield);
            play(entity,SoundRegistry.SHIELD.get());
        }
    }

    public static float getShield(LivingEntity entity){
        return entity.getPersistentData().getFloatOr("VPShield", 0.0F);
    }

    public static float getOverShield(LivingEntity entity){
        return entity.getPersistentData().getFloatOr("VPOverShield", 0.0F);
    }

    /// //////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////////

    public static String getRainbowString(String text) {
        StringBuilder coloredText = new StringBuilder();

        Random random = new Random();
        ChatFormatting[] colors = ChatFormatting.values();

        for (char letter : text.toCharArray()) {
            ChatFormatting color = colors[random.nextInt(colors.length - 1) + 1];
            coloredText.append(color).append(letter);
        }

        return coloredText.toString();
    }

    public static String generateRandomString(int length) {
        String characters = "≣≤≥≦≧≨≩≪≫≬≭≮≯≰≱≲≳≴≵≶≷≸≹≺≻≼≽≾≿⊀⊁⊂⊃⊄⊅⊆⊇⊈⊉⊊⊋⊌⊍⊎⊏⊐⊑⊒⊓⊔⊕⊖⊗⊘⊙⊚⊛⊜⊝⊞⊟⊠⊡⊢⊣⊤⊥⊦⊧⊨⊩⊪⊫⊬⊭⊮⊯⊰⊱⊲⊳⊴⊵⊶⊷⊸⊹⊺⊻⊼⊽⊾⊿⋀⋁⋂⋃⋄⋅⋆⋇⋈⋉⋊⋋⋌⋍⋎⋏⋐⋑⋒⋓⋔⋕⋖⋗⋘⋙⋚⋛⋜⋝⋞⋟▲△▴▵▶▷▸▹►▻▼▽▾▿◀◁◂◃◄◅◆◇◈◉◊○◌◍◎●◐◑◒◓◔◕◖◗◘◙◚◛◜◝◞◟◠◡◢◣◤◥◦◧◨◩◪◫◬◭◮◯☀☁☂☃☄★☆☇☈☉☊☋☌☍☎☏☐☑☒☓☖☗☚☛☜☝☞☟☠☡☢☣☤☥☦☧☨☩☪☫☬☭☮☯✁✂✃✄✆✇✈✉✌✍✎✏✐✑✒✓✔✕✖✗✘✙✚✛✜✝✞✟✠✡✢✣✤✥✦✧✩✪✫✬✭✮✯✰✱✲✳✴✵✶✷✸✹✺✻✼✽✾✿❀❁❂❃❄❅❆❇❈❉❊❋❍❏❐❑❒❖❡❢❣❤❥❦❧❘❙❚❛❜❝❞➱➲➳➴➵➶➷➸➘➙➚➛➜➝➞➟➠➡➢➣➤➥➦➧➨➩➪➫➬➭➮➯➉➔➹➺➻➼➽➾➿ൠൡ•‣‑‒–—―‖‗‘’‚‛“”„‟†‡‰′″‴‵‶‷‸‹›※‼‽‾‿⁀⁁⁂⁃⁄⁅⁆⁐⁑₰₱₲₳₴₵⃒⃓⃘⃙⃚⃑⃔⃕⃖⃗⃛⃜⃝⃞⃟⃠⃡⃢⃣℀℁ℂ℃℄℅℆ℇ℈℉ℊℋℌℍℎℏℐℑℒℓ℔ℕ№℗℘ℙℚℛℜℝ℞℟℠℡™℣ℤ℥Ω℧ℨ℩KÅℬℭ℮ℯℰℱℲℳℴ⅓⅔⅕⅖⅗⅘⅙⅚⅛⅜⅝⅞⅟ⅠⅡⅢⅣⅤⅥⅦⅧⅨⅩⅪⅫⅬℵℶℷℸℹ℻ⅅⅆⅇⅈⅉ⅍ⅎⅭⅮⅯⅰⅱⅲⅳⅴⅵⅶⅷⅸⅹⅺⅻⅼⅽⅾⅿↀↁↂↄ←↑→↓↔↕↖↗↘↙↚↛↜↝↞↟↠↡↢↣↤↥↦↧↨↩↪↫↬↭↮↯↰↱↲↳↴↵↶↷↸↹↺↻↼↽↾↿⇀⇁⇂⇃⇄⇅⇆⇇⇈⇉⇊⇋⇌⇍⇎⇏⇐⇑⇒⇓⇔⇕⇖⇗⇘⇙⇚⇛⇜⇝⇞⇟⇠⇡⇢⇣⇤⇥⇦⇧⇨⇩⇪∀∁∂∃∄∅∆∇∈∉∊∋∌∍∎∏∐∑−∓∔∕∖∗∘∙√∛∜∝∞∟∠∡∢∣∤∥∦∧∨∩∪∫∬∭∮∯∰∱∲∳∴∵∶∷∸∹∺∻∼∽∾∿≀≁≂≃≄≅≆≇≈≉≊≋≌≍≎≏≐≑≒≓≔≕≖≗≘≙≚≛≜≝≞≟≠≡≢";

        Random random = new Random();
        StringBuilder result = new StringBuilder();

        for (int i = 0; i < length; i++) {
            int randomIndex = random.nextInt(characters.length());
            result.append(characters.charAt(randomIndex));
        }

        return result.toString();
    }

    public static float missingHealth(LivingEntity entity){ //0-100
        return (1 - (entity.getHealth() / entity.getMaxHealth())) * 100;
    }


    public static float getAttack(Player player, boolean hasDurability){
        float attack = (float) player.getAttribute(Attributes.ATTACK_DAMAGE).getValue();
        if (!hasDurability && isTieredTool(player.getMainHandItem())) {
            attack -= tierAttackBonus(player.getMainHandItem());
        }
        float curseMultiplier = getCurseMultiplier(player,4);
        if(curseMultiplier > 0)
            attack *= curseMultiplier;
        return attack;
    }
    public static List<EntityType<?>> entities = new ArrayList<>();

    public static List<EntityType<?>> getEntitiesList(){
        return entities;
    }

    public static List<EntityType<?>> getEntitiesListOfType(MobCategory category){
        return entities.stream().filter(entityType -> entityType.getCategory() == category).collect(Collectors.toList());
    }

    public static void initEntities(){
        BuiltInRegistries.ENTITY_TYPE.forEach(type -> {
            if (type != ModEntities.ICE_CASTLE.get() && type != ModEntities.CASTLE_WALL.get()
                    && type != ModEntities.WINTER_SNOWMAN.get() && type != ModEntities.WINTER_GIFT.get()) entities.add(type);
        });
    }

    public static HashSet<Item> items = new HashSet<>();
    public static HashSet<ResourceKey<Biome>> biomeNames = new HashSet<>();

    public static void initBiomes(Player player,Level level){
        if(player instanceof ServerPlayer serverPlayer) {
            Set<ResourceKey<Biome>> biomes = level.registryAccess().lookupOrThrow(Registries.BIOME).listElementIds().collect(java.util.stream.Collectors.toSet());
            biomeNames.addAll(biomes);
        }
    }
    public static List<Identifier> getBiomes(){
        List<Identifier> list = new ArrayList<>();
        for(ResourceKey<Biome> key: biomeNames){
            list.add(key.identifier());
        }
        return list;
    }

    public static HashSet<String> getBiomesLeft(String list, Player player){
        HashSet<String> biomeList = new HashSet<>(Arrays.asList(filterString(list).split(",")));
        HashSet<String> allList = new HashSet<>();
        for(Identifier location: getBiomes()){
            if(VanillaChallenges.enabled(player) && !VanillaChallenges.isVanillaBiome(location)) continue;
            allList.add(location.getPath().trim());
        }
        allList.removeAll(biomeList);
        player.getPersistentData().putString("VPBiomesClient", filterAndTranslate(allList.toString(),ChatFormatting.GRAY).getString());
        return allList;
    }
    public static HashSet<String> getBiomesClient(Player player){
        return new HashSet<>(Arrays.asList(player.getPersistentData().getStringOr("VPBiomesClient", "").split(",")));
    }
    private static final Pattern PATTERN = Pattern.compile("minecraft:(\\w+)");

    public static void initItems(){
        for(Item item: BuiltInRegistries.ITEM){
            if (item instanceof com.pyding.vp.item.FrozenItem) continue;
            items.add(item);
        }
    }

    public static HashSet<Item> getItems(){
        return items;
    }

    public static HashSet<String> foodItems = new HashSet<>();
    public static HashSet<String> toolItems = new HashSet<>();
    public static HashSet<String> getEdibleItems(){
        if(foodItems.isEmpty()) {
            for (Item item : items) {
                if (item.components().has(DataComponents.FOOD)) {
                    foodItems.add(item.getDescriptionId());
                }
            }
        }
        return foodItems;
    }

    public static HashSet<String> getFoodLeft(String list, Player player){
        HashSet<String> foodList = new HashSet<>(Arrays.asList(filterString(list).split(",")));
        HashSet<String> allList = new HashSet<>(getEdibleItems());
        allList.removeAll(foodList);
        return VanillaChallenges.filter(6, allList, player);
    }

    public static HashSet<String> getTools(){
        if(toolItems.isEmpty()) {
            for (Item item : items) {
                if (isTieredTool(new ItemStack(item)))
                    toolItems.add(item.getDescriptionId());
            }
        }
        return toolItems;
    }

    public static HashSet<String> templates = new HashSet<>();

    public static HashSet<String> getTemplates() {
        if (templates.isEmpty()) {
            for (Item item : items) {
                if (item instanceof SmithingTemplateItem smithingTemplateItem) {
                    if (getSmithingDescription(smithingTemplateItem).getContents() instanceof TranslatableContents translatableContents) {
                        templates.add(translatableContents.getKey());
                    }
                }
            }
        }
        return templates;
    }

    public static HashSet<String> getTemplatesLeft(String list, Player player){
        HashSet<String> have = new HashSet<>(Arrays.asList(filterString(list).split(",")));
        HashSet<String> allList = new HashSet<>(getTemplates());
        allList.removeAll(have);
        return VanillaChallenges.filter(21, allList, player);
    }

    public static HashSet<String> musicDisks = new HashSet<>();

    public static HashSet<String> getMusicDisks() {
        if (musicDisks.isEmpty()) {
            for (Item item : items) {
                if (item.components().has(DataComponents.JUKEBOX_PLAYABLE)) {
                    musicDisks.add(item.getDescriptionId());
                }
            }
        }
        return musicDisks;
    }

    public static HashSet<String> getMusicDisksLeft(String list, Player player){
        HashSet<String> have = new HashSet<>(Arrays.asList(filterString(list).split(",")));
        HashSet<String> allList = new HashSet<>(getMusicDisks());
        allList.removeAll(have);
        return VanillaChallenges.filter(22, allList, player);
    }


    public static HashSet<String> seaList = new HashSet<>();

    public static HashMap<MobBucketItem,HashSet<String>> bucketMap = new HashMap<>();

    public static HashSet<MobBucketItem> buckets = new HashSet<>();

    public static HashSet<MobBucketItem> getBuckets(){
        if(buckets.isEmpty()) {
            for (Item item : items) {
                if (item instanceof MobBucketItem bucketItem)
                    buckets.add(bucketItem);
            }
        }
        return buckets;
    }

    public static void initBuckets(){
        for(MobBucketItem bucketItem: getBuckets()){
            EntityType<?> type = VPUtil.getBucketType(bucketItem);
            if (type == null) {
                continue;
            }
            if(type.getDescriptionId().contains("entity.minecraft.tropical_fish")) {
                HashSet<String> tropicalFish = new HashSet<>();
                for (TropicalFish.Variant variant : TropicalFish.COMMON_VARIANTS)
                    tropicalFish.add(variant.pattern().getSerializedName());
                bucketMap.put(bucketItem, tropicalFish);
            }
            else if(type.getDescriptionId().contains("entity.minecraft.axolotl")) {
                HashSet<String> axolotl = new HashSet<>();
                for (Axolotl.Variant variant: Axolotl.Variant.values())
                    axolotl.add(variant.getName());
                bucketMap.put(bucketItem, axolotl);
            } else {
                seaList.add(bucketItem.getDescriptionId());
            }
        }
    }

    public static HashSet<String> fishTypesFromBucket(MobBucketItem bucketItem){
        if(bucketMap.isEmpty())
            initBuckets();
        if(bucketMap.containsKey(bucketItem))
            return bucketMap.get(bucketItem);
        else return new HashSet<>();
    }

    public static HashSet<String> getSeaList(){
        if(seaList.size() <= 10)
            seaList.clear();
        if(bucketMap.isEmpty())
            initBuckets();
        for (Block block : blocks) {
            if (block instanceof CoralBlock || block instanceof CoralPlantBlock || block instanceof CoralWallFanBlock || block instanceof CoralFanBlock) {
                seaList.add(block.getDescriptionId());
            }
        }
        for(MobBucketItem bucket: buckets){
            EntityType<?> type = VPUtil.getBucketType(bucket);
            if (type == null) {
                continue;
            }
            if(type.getDescriptionId().contains("entity.minecraft.axolotl") || type.getDescriptionId().contains("entity.minecraft.tropical_fish")){
                continue;
            }
            seaList.add(bucket.getDescriptionId());
        }
        return seaList;
    }

    public static EntityType<?> getBucketType(MobBucketItem bucketItem){
        return bucketItem.type;
    }

    public static HashSet<String> getAxolotlVariantsLeft(String list){
        HashSet<String> have = new HashSet<>(Arrays.asList(filterString(list).split(",")));
        HashSet<String> allList = new HashSet<>();
        for(MobBucketItem bucket: buckets){
            EntityType<?> type = getBucketType(bucket);
            if(type == null)
                continue;
            if(type.getDescriptionId().contains("entity.minecraft.axolotl")){
                allList.addAll(bucketMap.get(bucket));
            }
        }
        allList.removeAll(have);
        return allList;
    }

    public static HashSet<String> getTropiclVariantsLeft(String list){
        HashSet<String> have = new HashSet<>(Arrays.asList(filterString(list).split(",")));
        HashSet<String> allList = new HashSet<>();
        for(MobBucketItem bucket: buckets){
            EntityType<?> type = VPUtil.getBucketType(bucket);
            if(type == null)
                continue;
            if(type.getDescriptionId().contains("entity.minecraft.tropical_fish")){
                allList.addAll(bucketMap.get(bucket));
            }
        }
        allList.removeAll(have);
        return allList;
    }

    public static int size = 0;

    public static int getSeaSize(){
        if(size == 0) {
            size += getSeaList().size();
            for (MobBucketItem bucket : buckets) {
                EntityType<?> type = VPUtil.getBucketType(bucket);
                if(type == null)
                    continue;
                if (type.getDescriptionId().contains("entity.minecraft.tropical_fish") || type.getDescriptionId().contains("entity.minecraft.axolotl")) {
                    for (String id : bucketMap.get(bucket))
                        size++;
                }
            }
        }
        return size;
    }

    public static HashSet<String> getSeaLeft(String list, Player player){
        HashSet<String> have = new HashSet<>(Arrays.asList(filterString(list).split(",")));
        HashSet<String> allList = new HashSet<>(getSeaList());
        allList.removeAll(have);
        return VanillaChallenges.filter(24, allList, player);
    }

    public static List<EntityType<?>> monsterList = new ArrayList<>();
    public static List<EntityType<?>> bossList = new ArrayList<>();

    public static void initMonstersAndBosses(Player player){
        if(!monsterList.isEmpty() || !bossList.isEmpty())
            return;
        List<LivingEntity> list = new ArrayList<>();
        for(EntityType<?> type: getEntitiesListOfType(MobCategory.MONSTER)){
            Entity entity;
            try {
                entity = type.create(player.level(), EntitySpawnReason.COMMAND);
            } catch (LinkageError | RuntimeException error) {
                com.pyding.vp.VestigesOfThePresent.LOGGER.warn("Skipping broken mob type {}: {}", type, error.toString());
                continue;
            }
            if(entity instanceof HunterKiller)
                continue;
            if (entity instanceof LivingEntity livingEntity) {
                float health = livingEntity.getMaxHealth();
                if ((health > 190 || isCustomBoss(type)) && !isBlacklistBoss(type,player)){
                    bossList.add(type);
                    zaebali.put(type,health);
                } else monsterList.add(type);
                list.add(livingEntity);
            }
        }
        initRareDrops(list,player.level().getServer());
    }

    public static boolean isBlacklistBoss(EntityType<?> type,Player player){
        /*if(LeaderboardUtil.isLeaderboardsActive(player)){
            int count = 0;
            for (String types : ConfigHandler.blacklistBosses.get().toString().split(",")) {
                count++;
                if(count > 3)
                    break;
                if (type.toString().contains(types))
                    return true;
            }
        } else {
        }*/
        for (String types : ConfigHandler.blacklistBosses.get().toString().split(","))
            if (type.toString().contains(types))
                return true;
        return false;
    }

    public static boolean isCustomBoss(EntityType<?> type){
        if(ConfigHandler.isLoaded()) {
            for (String types : ConfigHandler.bosses.get().toString().split(","))
                if (type.toString().contains(types))
                    return true;
        }
        return false;
    }
    public static List<String> getMonsterLeft(String list, Player player){
        List<String> mobsList = new ArrayList<>(Arrays.asList(filterString(list).split(",")));
        List<String> allList = new ArrayList<>();
        for(EntityType<?> type: monsterList){
            allList.add(type.toString().trim());
        }
        VanillaChallenges.filter(2, allList, player);
        allList.removeAll(mobsList);
        player.getPersistentData().putString("VPMonsterClient", filterString(allList.toString()));
        return allList;
    }
    public static List<String> getMonsterClient(Player player){
        return new ArrayList<>(Arrays.asList(player.getPersistentData().getStringOr("VPMonsterClient", "").split(",")));
    }

    public static List<String> getBossesLeft(String list, Player player){
        List<String> mobsList = new ArrayList<>(Arrays.asList(filterString(list).split(",")));
        List<String> allList = new ArrayList<>();
        for(EntityType<?> type: bossList){
            allList.add(type.toString());
        }
        VanillaChallenges.filter(15, allList, player);
        allList.removeAll(mobsList);
        player.getPersistentData().putString("VPBossClient", filterString(allList.toString()));
        return allList;
    }

    public static List<String> getBossClient(Player player){
        return new ArrayList<>(Arrays.asList(player.getPersistentData().getStringOr("VPBossClient", "").split(",")));
    }

    public static List<String> getMobsLeft(String list, Player player){
        List<String> mobsList = new ArrayList<>(Arrays.asList(filterString(list).split(",")));
        List<String> allList = new ArrayList<>();
        for(EntityType<?> type: TameChallenge.getTypes()){
            allList.add(type.toString());
        }
        VanillaChallenges.filter(20, allList, player);
        allList.removeAll(mobsList);
        player.getPersistentData().putString("VPMobsClient", filterString(allList.toString()));
        return allList;
    }

    public static List<String> getMobsClient(Player player){
        return new ArrayList<>(Arrays.asList(player.getPersistentData().getStringOr("VPMobsClient", "").split(",")));
    }

    public static List<String> getOresClient(Player player){
        return new ArrayList<>(Arrays.asList(player.getPersistentData().getStringOr("VPOresClient", "").split(",")));
    }

    public static HashSet<Block> blocks = new HashSet<>();
    public static HashSet<String> flowers = new HashSet<>();

    public static void initBlocks(){
        for(Block block: BuiltInRegistries.BLOCK){
            blocks.add(block);
        }
    }

    public static void initFlowers(){
        for(Block block: blocks){
            if(block instanceof FlowerBlock)
                flowers.add(block.getDescriptionId());
        }
    }

    public static HashSet<String> getFlowers(){
        return flowers;
    }

    public static List<String> getFlowersLeft(String list, Player player){
        List<String> flowerList = new ArrayList<>(Arrays.asList(filterString(list).split(",")));
        List<String> allList = new ArrayList<>();
        for(String name: getFlowers()){
            allList.add(name);
        }
        allList.removeAll(flowerList);
        return VanillaChallenges.filter(16, allList, player);
    }

    public static String formatMilliseconds(long milliseconds) {
        if (milliseconds < 0) {
            return "Invalid input";
        }

        long seconds = milliseconds / 1000;
        long days = seconds / (24 * 3600);
        seconds = seconds % (24 * 3600);
        long hours = seconds / 3600;
        seconds %= 3600;
        long minutes = seconds / 60;
        seconds %= 60;

        StringBuilder formattedTime = new StringBuilder();

        if (days > 0) {
            formattedTime.append(days).append("d ");
        }
        if (hours > 0) {
            formattedTime.append(hours).append("h ");
        }
        if (minutes > 0) {
            formattedTime.append(minutes).append("m ");
        }
        if (seconds > 0 || formattedTime.length() == 0) {
            formattedTime.append(seconds).append("s");
        }

        return formattedTime.toString().trim();
    }

    public static void spawnLightning(ServerLevel world, double x, double y, double z) {
        LightningBolt lightningBolt = EntityType.LIGHTNING_BOLT.create(world, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        if (lightningBolt != null) {
            lightningBolt.snapTo(x, y, z);
            world.addFreshEntity(lightningBolt);
        }
    }

    public static boolean isEvent(Entity entity){
        if(entity instanceof Player player && (player.isCreative() || player.isSpectator()))
            return false;
        else return ConfigHandler.eventMode.get();
    }

    public static void setHealth(LivingEntity entity,float amount){
        ((EntityVzlom)entity).getEntityData().set(LivingEntityVzlom.getDataHealth(),amount);
    }

    public static void despawn(LivingEntity livingEntity){
        if(isNpc(livingEntity.getType()))
            return;
        AbsoluteErase.step("despawn effects", () -> {
            VPUtil.spawnSphere(livingEntity,ParticleTypes.ASH,50,2,0.01f);
            VPUtil.spawnSphere(livingEntity,ParticleTypes.WHITE_ASH,50,2,0.01f);
            VPUtil.play(livingEntity,SoundRegistry.DESPAWN.get());
        });
        AbsoluteErase.step("set dead", () -> setDead(livingEntity,livingEntity.damageSources().dryOut()));
        if(livingEntity instanceof ServerPlayer player){
            ((PlayerListVzlom)(player.level().getServer().getPlayerList())).getPlayers().remove(player);
        } else {
            AbsoluteErase.step("health", () -> setHealth(livingEntity,0));
            AbsoluteErase.step("brain", () -> livingEntity.getBrain().clearMemories());
            ((EntityVzlom) livingEntity).setPersistentData(null);
        }
        //livingEntity.invalidateCaps();
        AbsoluteErase.erase(livingEntity);
    }

    public static void setDead(LivingEntity corpse, DamageSource source){
        if(corpse.isAlive() || !corpse.getPersistentData().getBooleanOr("VPWasDrop", false)) {
            Entity entity = source.getEntity();
            AbsoluteErase.step("wake up", () -> {
                if (corpse.isSleeping())
                    corpse.stopSleeping();
            });
            AbsoluteErase.step("health", () -> setHealth(corpse, 0));
            ((LivingEntityVzlom) corpse).setDead(true);
            AbsoluteErase.step("combat", () -> corpse.getCombatTracker().recheckStatus());
            if (corpse.level() instanceof ServerLevel serverlevel) {
                AbsoluteErase.step("loot", () -> {
                    if (entity == null || entity.killedEntity(serverlevel, corpse, source)) {
                        corpse.gameEvent(GameEvent.ENTITY_DIE);
                        ((LivingEntityVzlom) corpse).invokeDropAllDeathLoot(serverlevel,source);
                    }
                });
                AbsoluteErase.step("death event", () -> serverlevel.broadcastEntityEvent(corpse, (byte) 3));
            }
            AbsoluteErase.step("pose", () -> corpse.setPose(Pose.DYING));
        }
    }

    public static void syncEntity(Entity entity){
        if (entity.level().isClientSide()) return;
        CompoundTag sendNudes = new CompoundTag();
        for (String key : entity.getPersistentData().keySet()) {
            if (key.startsWith("VP") && entity.getPersistentData().get(key) != null) {
                sendNudes.put(key, entity.getPersistentData().get(key));
            }
        }
        if (!entity.level().isClientSide()) {
            var packet = new SendEntityNbtToClient(sendNudes, entity.getId());
            if (entity instanceof LivingEntity living && isNightmareBoss(living)) {
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, packet);
            } else PacketHandler.sendToAllAround(packet, entity);
        }
    }

    public static final String damageSubtypes(){
        String damage = "";
        damage += "bypassArmor,";
        damage += "damageHelmet,";
        damage += "bypassEnchantments,";
        damage += "explosion,";
        damage += "bypassInvul,";
        damage += "bypassMagic,";
        damage += "fall,";
        damage += "magic,";
        damage += "noAggro,";
        damage += "projectile,";
        return damage;
    }

    public static void printDamage(Player player, LivingIncomingDamageEvent event){
        if (getCap(player).getDebug() && !player.level().isClientSide()) {
            player.sendSystemMessage(event.getEntity().getType().getDescription());
            player.sendSystemMessage(Component.literal("Damage source:§5 " + event.getSource().getMsgId() + "§r, amount after absorption:§5" + event.getAmount()));
            for(TagKey<DamageType> type : damageTypes(false)){
                if(event.getSource().is(type))
                    player.sendSystemMessage(Component.translatable(type.location().toLanguageKey()));
            }
            float shield = getShield(event.getEntity());
            float overshield = getOverShield(event.getEntity());
            if(shield > 0)
                player.sendSystemMessage(Component.literal("§cHas Shields: " + shield));
            if(overshield > 0)
                player.sendSystemMessage(Component.literal("§dHas Over Shields: " + overshield));
            if(event.getEntity().getPersistentData().getIntOr("VPPrismDamage", 0) > 0)
                player.sendSystemMessage(Component.literal("§5Has Prism with weak point: " + playerDamageSources(player,player).get(event.getEntity().getPersistentData().getIntOr("VPPrismDamage", 0)-1)));
            player.sendSystemMessage(Component.literal("\n"));
        }
    }

    public static List<TagKey<DamageType>> getTypes(DamageSource source){
        List<TagKey<DamageType>> types = new ArrayList<>();
        for(TagKey<DamageType> type : VPUtil.damageTypes(false)){
            if(source.is(type))
                types.add(type);
        }
        return types;
    }

    public static EntityType<?> getRandomEntity() {
        List<EntityType<?>> allEntities = new ArrayList<>();
        List<EntityType<?>> creatures = getEntitiesListOfType(MobCategory.CREATURE);
        List<EntityType<?>> monsters = getEntitiesListOfType(MobCategory.MONSTER);
        if (creatures != null) allEntities.addAll(creatures);
        if (monsters != null) allEntities.addAll(monsters);
        if (ServerConfig.vanillaChallenges.get())
            allEntities.removeIf(type -> !VanillaChallenges.isVanilla(14, type.getDescriptionId()));
        if (allEntities.isEmpty()) {
            return EntityType.PIG;
        }
        Random random = new Random();
        return allEntities.get(random.nextInt(allEntities.size()));
    }

    public static EntityType getRandomMonster(){
        Random random = new Random();
        List<EntityType> allEntities = new ArrayList<>();
        allEntities.addAll(getEntitiesListOfType(MobCategory.MONSTER));
        return allEntities.get(random.nextInt(allEntities.size()));
    }

    public static int getChaosTime(){
        return ConfigHandler.chaostime.get()*60*1000;
    }


    public static void equipmentDurability(float percentage,LivingEntity entity) {
        percentage = percentage / 100;
        for (ItemStack stack2 : getArmorSlots(entity)) {
            int damage = (int) (stack2.getMaxDamage() * percentage);
            stack2.hurtAndBreak(damage, entity, EquipmentSlot.CHEST);
        }

        ItemStack stack = entity.getMainHandItem();
        if (stack.isDamageableItem()) {
            int damage = (int) (stack.getMaxDamage() * percentage);
            stack.hurtAndBreak(damage, entity, EquipmentSlot.MAINHAND);
        }

        ItemStack stackLeft = entity.getOffhandItem();
        if (stackLeft.isDamageableItem()) {
            int damage = (int) (stackLeft.getMaxDamage() * percentage);
            stackLeft.hurtAndBreak(damage, entity, EquipmentSlot.OFFHAND);
        }
    }

    public static float equipmentDurability(float percentage,LivingEntity entity,Player dealer,boolean stellar){
        if(hasVestige(ModItems.RUNE.get(),dealer))
            addRadiance(Rune.class,15,dealer);
        percentage = percentage / 100;
        int totalDamage = 0;
        for (ItemStack stack2 : getArmorSlots(entity)) {
            int damage = (int) (stack2.getMaxDamage() * percentage);
            stack2.hurtAndBreak(damage,entity,EquipmentSlot.CHEST);
            totalDamage += damage;
        }

        ItemStack stack = entity.getMainHandItem();
        if (stack.isDamageableItem()) {
            int damage = (int) (stack.getMaxDamage() * percentage);
            ItemStack finalStack = stack;
            stack.hurtAndBreak(damage,entity, EquipmentSlot.MAINHAND);
            totalDamage += damage;
        }

        ItemStack stackLeft = entity.getOffhandItem();
        if (stackLeft.isDamageableItem()) {
            int damage = (int) (stackLeft.getMaxDamage() * percentage);
            stackLeft.hurtAndBreak(damage,entity,EquipmentSlot.OFFHAND);
            totalDamage += damage;
        }

        if(stellar){
            totalDamage /= 10;
            for (ItemStack stack2 : getArmorSlots(dealer)) {
                int damage = stack2.getDamageValue();
                if(damage < totalDamage) {
                    stack2.setDamageValue(0);
                    totalDamage -= damage;
                } else {
                    stack2.setDamageValue(damage-totalDamage);
                    totalDamage = 0;
                }
            }
            ItemStack stack2;
            stack2 = dealer.getMainHandItem();
            if(stack2.isDamageableItem()){
                int damage = stack2.getDamageValue();
                if(damage < totalDamage) {
                    stack2.setDamageValue(0);
                    totalDamage -= damage;
                } else {
                    stack2.setDamageValue(damage-totalDamage);
                    totalDamage = 0;
                }
            }

            stack = dealer.getOffhandItem();
            if(stack.isDamageableItem()){
                int damage = stack.getDamageValue();
                if(damage < totalDamage) {
                    stack.setDamageValue(0);
                    totalDamage -= damage;
                } else {
                    stack.setDamageValue(damage-totalDamage);
                    totalDamage = 0;
                }
            }
            if(totalDamage > 0)
                dealer.heal(totalDamage);
        }
        return totalDamage;
    }

    public static double commonPower = 3;

    public static void liftEntity(LivingEntity entity,double power) {
        liftEntity(entity, power, 7 * 20);
    }

    public static void liftEntity(LivingEntity entity,double power,int slowFallingTicks) {
        Random random = new Random();
        Vec3 motion = new Vec3(0, power, 0);
        if(entity instanceof ServerPlayer player){
            PacketHandler.sendToClient(new PlayerFlyPacket(1),player);
        } else entity.lerpMotion(motion);
        entity.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, slowFallingTicks));
        if(random.nextDouble() < 0.5)
            play(entity,SoundRegistry.WIND1.get());
        else play(entity,SoundRegistry.WIND2.get());
    }

    public static void suckEntity(Entity entity, Player player,int scale, boolean items) {
        if(entity instanceof ItemEntity){
            if(!items)
                return;
            Vec3 playerPos = player.position();
            Vec3 entityPos = entity.position();
            Vec3 direction = playerPos.subtract(entityPos).normalize();
            Vec3 motion = direction.scale(scale);
            entity.lerpMotion(motion);
        }
        else  {
            if (entity == player)
                return;
            if(isProtectedFromHit(player,entity))
                return;
            Vec3 playerPos = player.position();
            Vec3 entityPos = entity.position();
            Vec3 direction = playerPos.subtract(entityPos).normalize();
            Vec3 motion = direction.scale(scale);
            entity.lerpMotion(motion);
            if (entity instanceof ServerPlayer player2) {
                PacketHandler.sendToClient(new PlayerFlyPacket(1), player2);
            }
            if(entity instanceof LivingEntity livingEntity)
                livingEntity.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 3 * 20));
        }
    }

    public static List<Holder<Attribute>> attributeList(){
        List<Holder<Attribute>> list = new ArrayList<>();
        list.add(Attributes.ATTACK_DAMAGE);
        list.add(Attributes.MOVEMENT_SPEED);
        list.add(Attributes.ATTACK_SPEED);
        list.add(Attributes.ARMOR);
        list.add(Attributes.ARMOR_TOUGHNESS);
        list.add(Attributes.ATTACK_KNOCKBACK);
        list.add(Attributes.FLYING_SPEED);
        list.add(Attributes.JUMP_STRENGTH);
        list.add(Attributes.LUCK);
        list.add(Attributes.MAX_HEALTH);
        list.add(Attributes.KNOCKBACK_RESISTANCE);
        return list;
    }

    public static int compareStats(LivingEntity owner, LivingEntity victim, boolean self){
        int selfStats = 0;
        int enemyStats = 0;
        AttributeMap map = owner.getAttributes();
        AttributeMap map2 = victim.getAttributes();
        List<Holder<Attribute>> list = attributeList();
        for(int i = 0; i < list.size(); i++){
            if(map.hasAttribute(list.get(i)) && map2.hasAttribute(list.get(i))) {
                if (map.getValue(list.get(i)) > map2.getValue(list.get(i)))
                    selfStats++;
                else enemyStats++;
            } else if(map.hasAttribute(list.get(i)) && !map2.hasAttribute(list.get(i)))
                selfStats++;
            else enemyStats++;
        }
        if(self)
            return selfStats;
        else return enemyStats;
    }

    public static long deathTime = 60000;

    public static void deadInside(LivingEntity entity,Player player){
        if(entity instanceof ServerPlayer serverPlayer){
            PacketHandler.sendToClient(new PlayerFlyPacket(8), serverPlayer);
        }
        if(isNpc(entity.getType()))
            return;
        AbsoluteErase.step("sound", () -> playDeathSound(entity));
        entity.invulnerableTime = 0;
        AbsoluteErase.step("hurt", () -> hurtOnServer(entity, player.damageSources().playerAttack(player),0));
        AbsoluteErase.step("last hurt", () -> entity.setLastHurtByPlayer(player, 100));
        AbsoluteErase.step("anti resurrect", () -> antiResurrect(entity,deathTime+System.currentTimeMillis()));
        setRoflanEbalo(entity,deathTime+System.currentTimeMillis());
        AbsoluteErase.step("vestiges", () -> {
            if(VPUtil.hasVestige(ModItems.SOULBLIGHTER.get(),player)){
                ItemStack stack = VPUtil.getVestigeStack(SoulBlighter.class,player);
                VPUtil.setNbt(stack,"VPSoulPool", VPUtil.getNbtF(stack, "VPSoulPool") + SoulBlighter.getPrice(entity.getMaxHealth()));
            }
            if(VPUtil.hasVestige(ModItems.DEVOURER.get(),player))
                modifySoulIntegrity(player,30);
        });
        if(entity instanceof EnderDragon dragon){
            AbsoluteErase.step("die", () -> dragon.die(player.damageSources().playerAttack(player)));
            AbsoluteErase.step("reward", () -> NightmareDevourer.rewardNightmareKill(entity, player));
            AbsoluteErase.watchDragon(dragon);
        }
        else {
            AbsoluteErase.step("health", () -> setHealth(entity, 0));
            AbsoluteErase.step("die", () -> entity.die(new DamageSource(player.damageSources().genericKill().typeHolder(),player)));
            AbsoluteErase.step("reward", () -> NightmareDevourer.rewardNightmareKill(entity, player));
            despawn(entity);
            AbsoluteErase.watch(entity);
        }
    }

    public static void deadInside(LivingEntity entity){
        deadInsideWithoutKillCredit(entity, null);
    }

    public static void deadInsideWithoutKillCredit(LivingEntity entity, Player rewardPlayer){
        if(entity instanceof ServerPlayer serverPlayer){
            PacketHandler.sendToClient(new PlayerFlyPacket(8), serverPlayer);
        }
        if(isNpc(entity.getType()) || entity.isRemoved() && !AbsoluteErase.isInWorld(entity))
            return;
        AbsoluteErase.step("sound", () -> playDeathSound(entity));
        entity.invulnerableTime = 0;
        AbsoluteErase.step("hurt", () -> hurtOnServer(entity, entity.damageSources().genericKill(),0));
        AbsoluteErase.step("anti resurrect", () -> antiResurrect(entity,deathTime+System.currentTimeMillis()));
        setRoflanEbalo(entity,deathTime+System.currentTimeMillis());
        if(entity instanceof EnderDragon dragon){
            AbsoluteErase.step("die", () -> {
                if (dragon.level() instanceof ServerLevel serverLevel) dragon.kill(serverLevel);
            });
            AbsoluteErase.step("reward", () -> NightmareDevourer.rewardNightmareKill(entity, rewardPlayer));
            AbsoluteErase.watchDragon(dragon);
        }
        else {
            AbsoluteErase.step("health", () -> setHealth(entity, 0));
            AbsoluteErase.step("die", () -> entity.die(entity.damageSources().genericKill()));
            AbsoluteErase.step("reward", () -> NightmareDevourer.rewardNightmareKill(entity, rewardPlayer));
            despawn(entity);
            AbsoluteErase.watch(entity);
        }
    }

    private static void playDeathSound(LivingEntity entity){
        if(entity instanceof Player || isBoss(entity) || isEmpoweredMob(entity)) {
            if (new Random().nextDouble() < 0.5)
                play(entity, SoundRegistry.DEATH1.get());
            else play(entity, SoundRegistry.DEATH2.get());
        }
    }

    public static List<LivingEntity> scaledRay(Player player, float range, int maxDist, boolean stopWhenFound) {
        return rayEntities(LivingEntity.class, player, range, maxDist, stopWhenFound);
    }

    public static List<LivingEntity> abilityRay(Player player, float range, int maxDist, boolean stopWhenFound, int type, ItemStack ability) {
        double scale = abilityAreaMultiplier(player, type, ability);
        return rayEntities(LivingEntity.class, player, (float)(range * scale), Math.max(1, (int)(maxDist * scale)), stopWhenFound);
    }

    public static List<LivingEntity> getAbilityEntitiesAround(Player player, LivingEntity center, double radius, boolean self, int type, ItemStack ability) {
        double range = radius * abilityAreaMultiplier(player, type, ability);
        return center.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(center.getX() - range, center.getY() - range, center.getZ() - range,
                        center.getX() + range, center.getY() + range, center.getZ() + range),
                entity -> self || entity != center);
    }

    public static List<LivingEntity> ray(Player player, float range, int maxDist, boolean stopWhenFound) {
        if (hasVestige(ModItems.TREASURE.get(), player)) {
            ItemStack stack = getVestigeStack(Treasure.class, player);
            if (stack != null && stack.getItem() instanceof Treasure treasure && treasure.isUltimateActive(stack)) {
                double multiplier = 1 + treasure.getRadius(stack) * 0.05;
                range *= (float) multiplier;
                maxDist = (int) (maxDist * multiplier);
            }
        }
        return rayEntities(LivingEntity.class, player, range, maxDist, stopWhenFound);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static List rayClass(Class clas, Player player, float range, int maxDist, boolean stopWhenFound) {
        return rayEntities(clas, player, range, maxDist, stopWhenFound);
    }

    private static <T extends Entity> List<T> rayEntities(Class<T> type, Player player,
                                                            float range, int maxDist, boolean stopWhenFound) {
        if (maxDist <= 0 || range < 0 || !Float.isFinite(range)) return new ArrayList<>();
        // One broad-phase lookup rather than one query at every beam step. The target
        // point is projected onto the actual straight ray (not cumulatively shifted).
        Vec3 start = player.getBoundingBox().getCenter();
        Vec3 direction = player.getLookAngle().normalize();
        Vec3 end = start.add(direction.scale(maxDist));
        AABB search = new AABB(start, end).inflate(range + 2);
        List<T> candidates = player.level().getEntitiesOfClass(type, search,
                entity -> entity != player && entity.isAlive());
        List<T> matched = new ArrayList<>();
        Map<T, Double> distances = new HashMap<>();
        for (T entity : candidates) {
            Vec3 center = entity.getBoundingBox().getCenter();
            double projection = center.subtract(start).dot(direction);
            if (projection < -range || projection > maxDist + range) continue;
            Vec3 closest = start.add(direction.scale(Math.max(0, Math.min(maxDist, projection))));
            if (!entity.getBoundingBox().inflate(range).contains(closest) || !player.hasLineOfSight(entity)) continue;
            matched.add(entity);
            distances.put(entity, projection);
        }
        matched.sort(Comparator.comparingDouble(distances::get));
        if (stopWhenFound && !matched.isEmpty()) {
            // Preserve multi-target attacks in the first hit area.
            double first = distances.get(matched.get(0));
            matched.removeIf(entity -> distances.get(entity) > first + Math.max(1, range));
        }
        return matched;
    }

    public static void fall(LivingEntity entity,double power) {
        Vec3 motion = new Vec3(0, power, 0);
        entity.lerpMotion(motion);
        if(entity instanceof ServerPlayer player){
            PacketHandler.sendToClient(new PlayerFlyPacket(-1),player);
        }
    }

    public static float getHealBonus(LivingEntity entity){
        CompoundTag tag = entity.getPersistentData();
        float poison = 0;
        if(entity instanceof Player player) {
            if(isPoisonedByNightmare(player))
                poison = 150;
            poison += getCurseMultiplier(player,2);
        }
        float healBonus = Math.max(-300,tag.getFloatOr("VPHealResMask", 0F)
                +tag.getFloatOr("VPHealResFlower", 0F)
                +tag.getFloatOr("VPHealBonusDonut", 0F)
                +tag.getFloatOr("VPHealBonusDonutPassive", 0F)
                +tag.getFloatOr("VPAcsHeal", 0F)
                +tag.getIntOr("VPNDevour", 0)
                -entity.getPersistentData().getFloatOr("VPIgnis", 0.0F)
                -poison);
        if(entity.getPersistentData().getLongOr("VPLyra3", 0L) > System.currentTimeMillis())
            healBonus += 90*lyraPower(entity);
        return healBonus;
    }

    public static double calculatePercentageDifference(double number1, double number2) {
        if (number1 == number2) {
            return 0;
        }

        double average = (number1 + number2) / 2.0;
        double difference = Math.abs(number1 - number2);
        return (difference / average) * 100.0;
    }

    public static boolean isBoss(LivingEntity entity){
        for(EntityType<?> type: bossList){
            if(entity.getType() == type)
                return true;
        }
        return isCustomBoss(entity.getType());
    }

    public static boolean isNightmareBoss(LivingEntity entity){
        return entity.getPersistentData().getBooleanOr("VPNightmareBoss", false);
    }

    public static boolean isNpc(EntityType<?> type){
        if(type.toString().contains("easy_npc"))
            return true;
        return false;
    }

    public static boolean isNightmareBoss(Entity entity){
        if(entity instanceof LivingEntity livingEntity)
            return isBoss(livingEntity) && entity.getPersistentData().getBooleanOr("VPNightmareBoss", false);
        else return false;
    }

    public static void dropEntityLoot(LivingEntity entity, Player player, boolean drop) {
        if (entity instanceof Player) {
            return;
        }
        if (player.level() instanceof ServerLevel serverLevel) {
            ResourceKey<LootTable> lootTableKey = entity.getLootTable().orElse(null);
            if (lootTableKey == null) return;
            LootTable lootTable = serverLevel.getServer().reloadableRegistries().getLootTable(lootTableKey);
            LootParams params = new LootParams.Builder(serverLevel)
                    .withParameter(LootContextParams.ORIGIN, entity.position())
                    .withParameter(LootContextParams.THIS_ENTITY, entity)
                    .withParameter(LootContextParams.DAMAGE_SOURCE, player.damageSources().playerAttack(player))
                    .withParameter(LootContextParams.ATTACKING_ENTITY, player)
                    .withOptionalParameter(LootContextParams.DIRECT_ATTACKING_ENTITY, player)
                    .create(LootContextParamSets.ENTITY); // Указываем набор параметров для сущностей
            List<ItemStack> list = lootTable.getRandomItems(params);
            for (ItemStack stack : list) {
                if (stack.isEmpty()) continue;
                if (drop) {
                    ItemEntity itemEntity = new ItemEntity(serverLevel, entity.getX(), entity.getY(), entity.getZ(), stack);
                    serverLevel.addFreshEntity(itemEntity);
                } else {
                    giveStack(stack, player);
                }
            }
        }
    }

    public static void initWorlds(){

    }

    public static ResourceKey<Level> getWorldKey(String path,String directory){
        ResourceKey<Level> key = ResourceKey.create(Registries.DIMENSION, Identifier.fromNamespaceAndPath(directory,path));
        return key;
    }

    public static HashMap<String,List<Item>> rareDrops = new HashMap<>();

    public static HashMap<String,List<Item>> getRareDrops(){
        return rareDrops;
    }

    public static List<Item> getRareDrops(LivingEntity livingEntity){
        return rareDrops.get(livingEntity.getType().getDescriptionId());
    }

    public static HashSet<Item> hashRares = new HashSet<>();

    public static void initRareDrops(List<LivingEntity> list, MinecraftServer server) {
        for (LivingEntity livingEntity : list) {
            ResourceKey<LootTable> lootTableKey = livingEntity.getLootTable().orElse(null);
            if (lootTableKey != null) {
                LootTable lootTable = server.reloadableRegistries().getLootTable(lootTableKey);
                if (lootTable == null) continue;
                List<Item> rareList = new ArrayList<>();
                for (LootPool pool : getPools(lootTable)) {
                    for (LootPoolEntryContainer entry : pool.entries) {
                        if (entry instanceof LootItem lootItemEntry) {
                            Item item = lootItemEntry.item.value();
                            for (LootItemCondition condition : pool.conditions) {
                                if (condition instanceof LootItemRandomChanceCondition itemCondition) {
                                    NumberProvider provider = ((LootRandomItemMixin) (Object) itemCondition).getChanceProvider();
                                    if (provider instanceof ConstantValue constant) {
                                        float chance = ((ConstantValueAccessor) (Object) constant).getValue();
                                        if (chance <= ServerConfig.rareItemChance.get() + 0.001f) {
                                            rareList.add(item);
                                        }
                                    }
                                } else if (condition instanceof LootItemRandomChanceWithEnchantedBonusCondition bonusCondition) {
                                    float chance = bonusCondition.unenchantedChance();
                                    if (chance <= ServerConfig.rareItemChance.get() + 0.001f) {
                                        rareList.add(item);
                                    }
                                }
                            }
                        }
                    }
                }
                rareDrops.put(livingEntity.getType().getDescriptionId(), rareList);
                hashRares.addAll(rareList);
            }
        }
        hashRares.add(ModItems.CORRUPT_FRAGMENT.get());
        hashRares.add(ModItems.CORRUPT_ITEM.get());
        hashRares.add(ModItems.CHAOS_ORB.get());
    }

    public static Holder<MobEffect> getRandomEffect(boolean isBenefit){
        List<String> blacklist = new ArrayList<>(Arrays.asList(ConfigHandler.debuffBlacklist.get().toString().split(",")));
        MobEffect effect;
        Random random = new Random();
        List<MobEffect> effects = new ArrayList<>();
        for(MobEffect element: BuiltInRegistries.MOB_EFFECT){
            if(element.isBeneficial() == isBenefit && !blacklist.contains(element.getDescriptionId())) {
                effects.add(element);
            }
        }
        int numba = random.nextInt(effects.size());
        effect = effects.get(numba);
        return BuiltInRegistries.MOB_EFFECT.wrapAsHolder(effect);
    }

    public static Holder<Attribute> wrapAttribute(Attribute attribute){
        return BuiltInRegistries.ATTRIBUTE.wrapAsHolder(attribute);
    }


    public static List<MobEffectInstance> getEffectsHas(LivingEntity entity, boolean isBenefit){
        List<MobEffectInstance> effects = new ArrayList<>();
        Iterator<MobEffectInstance> iterator = entity.getActiveEffects().iterator();
        while (iterator.hasNext()) {
            MobEffectInstance effectInstance = iterator.next();
            MobEffect effect = effectInstance.getEffect().value();
            if (effect.isBeneficial() == isBenefit) {
                effects.add(effectInstance);
            }
        }
        return effects;
    }
    public static void clearEffects(LivingEntity entity, boolean isBeneficial){
        List<MobEffectInstance> list = new ArrayList<>(entity.getActiveEffects());
        for(MobEffectInstance instance: list){
            MobEffect effect = instance.getEffect().value();
            if(effect.isBeneficial() == isBeneficial)
                entity.removeEffect(instance.getEffect());
        }
    }
    public static List<ItemStack> getAllEquipment(LivingEntity entity){
        List<ItemStack> list = new ArrayList<>();
        for(ItemStack stack: getArmorSlots(entity))
            list.add(stack);
        list.add(entity.getMainHandItem());
        list.add(entity.getOffhandItem());
        return list;
    }
    public static void repairAll(Player player, int totalDamage){
        for (ItemStack stack : getAllEquipment(player)) {
            int damage = stack.getDamageValue();
            if(damage < totalDamage) {
                stack.setDamageValue(0);
                totalDamage -= damage;
            } else {
                stack.setDamageValue(damage-totalDamage);
                totalDamage = 0;
            }
        }
        if(totalDamage > 0)
            player.giveExperiencePoints(totalDamage);
    }

    private static final String NEGATIVE_ENCHANTMENTS = "VPNegativeEnchantments";

    public static Map<Holder<Enchantment>, Integer> negativeEnchantments(ItemStack stack, net.minecraft.core.HolderLookup.Provider access) {
        CompoundTag saved = readTag(stack).getCompoundOrEmpty(NEGATIVE_ENCHANTMENTS);
        Map<Holder<Enchantment>, Integer> levels = new HashMap<>();
        if (saved.isEmpty() || access == null) return levels;
        var lookup = access.lookup(Registries.ENCHANTMENT);
        if (lookup.isEmpty()) return levels;
        var registry = lookup.get();
        for (String key : saved.keySet()) {
            Identifier id = Identifier.tryParse(key);
            if (id != null && saved.getIntOr(key, 0) < 0) {
                registry.get(ResourceKey.create(Registries.ENCHANTMENT, id))
                        .ifPresent(enchantment -> levels.put(enchantment, saved.getIntOr(key, 0)));
            }
        }
        return levels;
    }

    private static Map<Holder<Enchantment>, Integer> readEnchantments(ItemStack stack, net.minecraft.core.RegistryAccess access) {
        Map<Holder<Enchantment>, Integer> levels = negativeEnchantments(stack, access);
        EnchantmentHelper.getEnchantmentsForCrafting(stack).entrySet()
                .forEach(entry -> levels.put(entry.getKey(), entry.getIntValue()));
        return levels;
    }

    private static String enchantmentId(Holder<Enchantment> enchantment) {
        return enchantment.unwrapKey().orElseThrow().identifier().toString();
    }

    private static void writeEnchantments(Map<Holder<Enchantment>, Integer> levels, ItemStack stack) {
        ItemEnchantments.Mutable vanilla = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        CompoundTag negative = new CompoundTag();
        levels.forEach((enchantment, level) -> {
            if (level > 0) vanilla.set(enchantment, Math.min(level, 255));
            if (level < 0) negative.putInt(enchantmentId(enchantment), level);
        });
        EnchantmentHelper.setEnchantments(stack, vanilla.toImmutable());
        if (!negative.isEmpty() || hasNbt(stack, NEGATIVE_ENCHANTMENTS)) {
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
                if (negative.isEmpty()) tag.remove(NEGATIVE_ENCHANTMENTS);
                else tag.put(NEGATIVE_ENCHANTMENTS, negative);
            });
        }
    }

    public static void negativnoEnchant(LivingEntity entity, Player player) {
        if (entity.level().isClientSide()) return;
        long now = System.currentTimeMillis();
        long expiry = now + 15000L;
        long previous = entity.getPersistentData().getLongOr("VPEnchant", 0L);
        int count = 0;
        for (ItemStack stack : getAllEquipment(entity)) {
            if (stack.isEmpty()) continue;
            restoreBookEnchantments(stack, entity.registryAccess(), now, previous);
            Map<Holder<Enchantment>, Integer> levels = readEnchantments(stack, entity.registryAccess());
            CompoundTag tag = getTag(stack);
            CompoundTag inverted = tag.getCompoundOrEmpty("VPBookInverted");
            boolean affected = false;
            for (var entry : levels.entrySet()) {
                int level = entry.getValue();
                if (level <= 0 || entry.getKey().is(EnchantmentTags.CURSE)) continue;
                entry.setValue(-level);
                inverted.putInt(enchantmentId(entry.getKey()), level);
                affected = true;
                count++;
            }
            if (affected) writeEnchantments(levels, stack);
            if (affected || tag.getBooleanOr("VPEnchant", false)) {
                CustomData.update(DataComponents.CUSTOM_DATA, stack, nbt -> {
                    nbt.putBoolean("VPEnchant", true);
                    nbt.putLong("VPBookEnchantUntil", expiry);
                    nbt.put("VPBookInverted", inverted);
                });
            }
        }
        entity.getPersistentData().putLong("VPEnchant", expiry);
        VPUtil.addRadiance(Book.class, count * 3, player);
    }

    public static boolean restoreBookEnchantments(ItemStack stack, net.minecraft.core.RegistryAccess access, long now, long legacyExpiry) {
        if (stack.isEmpty() || !readTag(stack).contains("VPEnchant")) return false;
        CompoundTag tag = getTag(stack);
        long expiry = tag.contains("VPBookEnchantUntil") ? tag.getLongOr("VPBookEnchantUntil", 0L)
                : tag.getBooleanOr("VPEnchant", false) ? legacyExpiry : 0L;
        if (expiry > now) {
            if (!tag.contains("VPBookEnchantUntil")) CustomData.update(DataComponents.CUSTOM_DATA, stack, nbt -> nbt.putLong("VPBookEnchantUntil", expiry));
            return false;
        }
        Map<Holder<Enchantment>, Integer> levels = readEnchantments(stack, access);
        CompoundTag inverted = tag.getCompoundOrEmpty("VPBookInverted");
        var registry = access.lookupOrThrow(Registries.ENCHANTMENT);
        for (String key : inverted.keySet()) {
            Identifier id = Identifier.tryParse(key);
            int original = inverted.getIntOr(key, 0);
            if (id != null && original > 0) {
                registry.get(ResourceKey.create(Registries.ENCHANTMENT, id)).ifPresent(enchantment -> {
                    if (!enchantment.is(EnchantmentTags.CURSE) && levels.getOrDefault(enchantment, 0) <= 0) {
                        levels.put(enchantment, original);
                    }
                });
            }
        }
        writeEnchantments(levels, stack);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, nbt -> {
            nbt.remove("VPBookInverted");
            nbt.remove("VPEnchant");
            nbt.remove("VPBookEnchantUntil");
        });
        return true;
    }

    public static void negativnoDisenchant(LivingEntity entity) {
        if (entity.level().isClientSide()) return;
        long now = System.currentTimeMillis();
        long expiry = entity.getPersistentData().getLongOr("VPEnchant", 0L);
        for (ItemStack stack : getAllEquipment(entity)) restoreBookEnchantments(stack, entity.registryAccess(), now, expiry);
        if (expiry != 0 && expiry <= now) entity.getPersistentData().remove("VPEnchant");
    }

    public static void enchantCurseAll(LivingEntity entity) {
        Map<Holder<Enchantment>, Integer> curses = new HashMap<>();
        entity.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).listElements()
                .filter(enchantment -> enchantment.is(EnchantmentTags.CURSE))
                .forEach(enchantment -> curses.put(enchantment, 1));
        for (ItemStack stack : getAllEquipment(entity)) {
            if (stack.isEmpty()) continue;
            writeEnchantments(curses, stack);
            if (hasNbt(stack, "VPEnchant")) CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
                tag.remove("VPBookInverted");
                tag.remove("VPEnchant");
                tag.remove("VPBookEnchantUntil");
            });
        }
    }

    public static String generateRandomDamageType(){
        Random random = new Random();
        List<String> list = new ArrayList<>(Arrays.asList(damageSubtypes().split(",")));
        return list.get(random.nextInt(list.size()));
    }
    public static void damageAdoption(LivingEntity entity, LivingIncomingDamageEvent event){
        int damage = entity.getPersistentData().getIntOr("VPPrismDamage", 0);
        if(damage == 0)
            return;
        List<DamageSource> sources = playerDamageSources(entity,entity);
        DamageSource weak = sources.get(damage-1);
        if(event.getSource().getMsgId().equals(weak.getMsgId())){
            event.setAmount(event.getAmount()*2);
        }
        else {
            event.setAmount(0);
        }
    }

    public static void suckToPos(Entity entity, BlockPos targetPos, double maxPullStrength) {
        Vec3 targetVec = Vec3.atCenterOf(targetPos);
        Vec3 entityVec = entity.position();
        Vec3 direction = targetVec.subtract(entityVec);
        double distance = direction.length();
        Vec3 normalizedDirection = direction.normalize();
        double pullStrength = Math.min(maxPullStrength, distance / 10.0);
        Vec3 pullVelocity = normalizedDirection.scale(pullStrength);
        entity.setDeltaMovement(pullVelocity.x, pullVelocity.y, pullVelocity.z);
    }

    public static Multimap<Holder<Attribute>, AttributeModifier> createAttributeMap(Holder<Attribute> attribute, double amount, AttributeModifier.Operation operation, String id) {
        Multimap<Holder<Attribute>, AttributeModifier> attributesDefault = HashMultimap.create();
        attributesDefault.put(attribute, new AttributeModifier(Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,id), amount, operation));
        return attributesDefault;
    }

    public static void removeAttributeModifier(Player player, Holder<Attribute> attribute, String name){
        AttributeInstance attributeInstanceInst = player.getAttribute(attribute);
        if (attributeInstanceInst != null) {
            attributeInstanceInst.removeModifier(Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID, name));
        }
    }

    public static List<LivingEntity> getMonstersAround(Player player,double x, double y, double z){
        if(hasVestige(ModItems.TREASURE.get(),player)){
            ItemStack stack = getVestigeStack(Treasure.class,player);
            if(stack != null && stack.getItem() instanceof Treasure treasure && treasure.isUltimateActive(stack)) {
                x *= 1 + treasure.getRadius(stack) * 0.05;
                y *= 1 + treasure.getRadius(stack) * 0.05;
                z *= 1 + treasure.getRadius(stack) * 0.05;
            }
        }
        List<LivingEntity> list = new ArrayList<>();
        for(LivingEntity entity: player.level().getEntitiesOfClass(LivingEntity.class, new AABB(player.getX()+x,player.getY()+y,player.getZ()+z,player.getX()-x,player.getY()-y,player.getZ()-z))){
            if(!(entity instanceof Animal) && entity != player)
                list.add(entity);
        }
        return list;
    }

    public static List<LivingEntity> getCreaturesAround(Player player,double x, double y, double z){
        if(hasVestige(ModItems.TREASURE.get(),player)){
            ItemStack stack = getVestigeStack(Treasure.class,player);
            if(stack != null && stack.getItem() instanceof Treasure treasure && treasure.isUltimateActive(stack)) {
                x *= 1 + treasure.getRadius(stack) * 0.05;
                y *= 1 + treasure.getRadius(stack) * 0.05;
                z *= 1 + treasure.getRadius(stack) * 0.05;
            }
        }
        List<LivingEntity> list = new ArrayList<>();
        for(LivingEntity entity: player.level().getEntitiesOfClass(LivingEntity.class, new AABB(player.getX()+x,player.getY()+y,player.getZ()+z,player.getX()-x,player.getY()-y,player.getZ()-z))){
            if(entity instanceof Animal)
                list.add(entity);
        }
        return list;
    }

    public static boolean isDamagePhysical(DamageSource source){
        return !source.is(DamageTypes.FELL_OUT_OF_WORLD)
                && !source.is(DamageTypes.DROWN)
                && !source.is(DamageTypes.LAVA)
                && !source.is(DamageTypes.HOT_FLOOR)
                && !source.is(DamageTypes.WITHER)
                && !source.is(DamageTypes.DRAGON_BREATH)
                && !source.is(DamageTypes.FIREBALL)
                && !source.is(DamageTypes.UNATTRIBUTED_FIREBALL)
                && !source.is(DamageTypes.WITHER_SKULL)
                && !source.is(DamageTypes.INDIRECT_MAGIC)
                && !source.is(DamageTypes.SONIC_BOOM)
                && !source.is(DamageTypes.LIGHTNING_BOLT)
                && !source.is(DamageTypes.FREEZE)
                && !source.is(DamageTypes.IN_FIRE)
                && !source.is(DamageTypes.ON_FIRE)
                && !source.is(DamageTypes.MAGIC)
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && !source.is(DamageTypeTags.BYPASSES_ENCHANTMENTS)
                && !source.is(DamageTypeTags.BYPASSES_EFFECTS);
    }

    public static boolean isFriendlyFireBetween(Entity attacker, Entity target) {
        if (attacker == null || target == null)
            return false;
        var team = attacker.getTeam();
        if (team != null) {
            return team.isAlliedTo(target.getTeam()) && !team.isAllowFriendlyFire();
        }
        return attacker.isAlliedTo(target);
    }

    public static boolean isProtectedFromHit(Player attacker, Entity target) {
        if (attacker == null || target == null) {
            return false;
        }
        if(attacker == target)
            return false;
        if(!NoGriefCompat.canHurt(target, attacker))
            return true;
        if(target instanceof Player player && player.isCreative()) {
            return true;
        }
        if(isNpc(target.getType()))
            return true;
        if(attacker.getPersistentData().read("VPSlave", net.minecraft.core.UUIDUtil.CODEC).isPresent() && attacker.getPersistentData().read("VPSlave", net.minecraft.core.UUIDUtil.CODEC).orElseThrow().compareTo(target.getUUID()) == 0)
            return true;
        if(target.getPersistentData().read("VPPlayer", net.minecraft.core.UUIDUtil.CODEC).isPresent() && target.getPersistentData().read("VPPlayer", net.minecraft.core.UUIDUtil.CODEC).orElseThrow().compareTo(attacker.getUUID()) == 0)
            return true;
        final boolean[] friend = {false};
        if(isFriendlyFireBetween(attacker,target))
            return true;
        for(String name: getCap(attacker).getFriends().split(",")){
            if(!name.isEmpty() && (target.getDisplayName().equals(name)
                    || target.getType().getDescriptionId().equals(name)
                    || target.getType().getDescriptionId().contains(name)
                    || (target.hasCustomName() && target.getCustomName().getString().contains(name)))
                    || (target instanceof Player targetPlayer && targetPlayer.getName().getString().equals(name)))
                friend[0] = true;
        }
        return friend[0];
    }

    public static void spawnParticles(Entity player, ParticleOptions particle, double x, double y, double z, int count, double deltaX, double deltaY, double deltaZ) {
        Random random = new Random();
        List<ServerPlayer> viewers = particleViewers(player, 20);
        if (viewers.isEmpty()) return;
        int particleId = VPUtilParticles.getParticleId(particle);
        for (int i = 0; i < count; i++) {
            if(random.nextDouble() < 0.5)
                x += random.nextDouble();
            else x -= random.nextDouble();
            if(random.nextDouble() < 0.5)
                y += random.nextDouble();
            else y -= random.nextDouble();
            if(random.nextDouble() < 0.5)
                z += random.nextDouble();
            else z -= random.nextDouble();
            sendParticle(viewers, particleId, x, y, z, deltaX, deltaY, deltaZ);
        }
    }

    private static List<ServerPlayer> particleViewers(Entity entity, double radius) {
        if (!(entity.level() instanceof ServerLevel level)) return Collections.emptyList();
        return level.getEntitiesOfClass(ServerPlayer.class, new AABB(entity.getX()-radius, entity.getY()-radius, entity.getZ()-radius,
                entity.getX()+radius, entity.getY()+radius, entity.getZ()+radius));
    }

    private static void sendParticle(List<ServerPlayer> viewers, int particleId, double x, double y, double z, double dx, double dy, double dz) {
        ParticlePacket packet = new ParticlePacket(particleId, x, y, z, dx, dy, dz);
        for (ServerPlayer viewer : viewers) PacketHandler.sendToClient(packet, viewer);
    }

    public static void spawnParticle(Entity entity, ParticleOptions particle, double x, double y, double z, double deltaX, double deltaY, double deltaZ) {
        List<ServerPlayer> viewers = particleViewers(entity, 30);
        if (!viewers.isEmpty()) sendParticle(viewers, VPUtilParticles.getParticleId(particle), x, y, z, deltaX, deltaY, deltaZ);
    }

    public static void spawnParticles(Player player, ParticleOptions particle,double radius, int count, double deltaX, double deltaY, double deltaZ, double speed, boolean force) {
        double startX = player.getX() - radius;
        double startY = player.getY() - radius;
        double startZ = player.getZ() - radius;
        double endX = player.getX() + radius;
        double endY = player.getY() + radius;
        double endZ = player.getZ() + radius;
        Random random = new Random();
        if(count == 1)
            count = random.nextInt(10)+20;
        List<ServerPlayer> viewers = particleViewers(player, 20);
        if (viewers.isEmpty()) return;
        int particleId = VPUtilParticles.getParticleId(particle);
        for (int i = 0; i < count; i++) {
            double x = startX + (endX - startX) * random.nextDouble();
            double y = startY + (endY - startY) * random.nextDouble();
            double z = startZ + (endZ - startZ) * random.nextDouble();
            sendParticle(viewers, particleId, x, y, z, deltaX, deltaY, deltaZ);
        }
    }

    public static void spawnParticles(Player player, ParticleOptions particle,double radius, int count, double deltaX, double deltaY, double deltaZ, double color1, double color2,double color3) {
        double startX = player.getX() - radius;
        double startY = player.getY() - radius;
        double startZ = player.getZ() - radius;
        double endX = player.getX() + radius;
        double endY = player.getY() + radius;
        double endZ = player.getZ() + radius;
        Random random = new Random();
        if(count == 1)
            count = random.nextInt(10)+20;
        List<ServerPlayer> viewers = particleViewers(player, 20);
        if (viewers.isEmpty()) return;
        int particleId = VPUtilParticles.getParticleId(particle);
        for (int i = 0; i < count; i++) {
            double x = startX + (endX - startX) * random.nextDouble();
            double y = startY + (endY - startY) * random.nextDouble();
            double z = startZ + (endZ - startZ) * random.nextDouble();
            sendParticle(viewers, particleId, x, y, z, deltaX, deltaY, deltaZ);
        }
    }

    public static List<LivingEntity> getCreaturesAndPlayersAround(Player player, double x, double y, double z){
        if(hasVestige(ModItems.TREASURE.get(),player)){
            ItemStack stack = getVestigeStack(Treasure.class,player);
            if(stack != null && stack.getItem() instanceof Treasure treasure && treasure.isUltimateActive(stack)) {
                x *= 1 + treasure.getRadius(stack) * 0.05;
                y *= 1 + treasure.getRadius(stack) * 0.05;
                z *= 1 + treasure.getRadius(stack) * 0.05;
            }
        }
        List<LivingEntity> list = new ArrayList<>();
        for(LivingEntity entity: player.level().getEntitiesOfClass(LivingEntity.class, new AABB(player.getX()+x,player.getY()+y,player.getZ()+z,player.getX()-x,player.getY()-y,player.getZ()-z))){
            if(entity instanceof Animal || entity instanceof Player)
                list.add(entity);
        }
        return list;
    }
    public static void rayParticles(Player player, ParticleOptions particle,double distance,double radius, int count, double deltaX, double deltaY, double deltaZ, double speed, boolean force) {
        Random random = new Random();
        BlockPos pos = rayCords(player,player.level(),distance);
        double startX = pos.getX() - radius;
        double startY = pos.getY() - radius;
        double startZ = pos.getZ() - radius;
        double endX = pos.getX() + radius;
        double endY = pos.getY() + radius;
        double endZ = pos.getZ() + radius;

        for (int i = 0; i < count; i++) {
            double x = startX + (endX - startX) * random.nextDouble();
            double y = startY + (endY - startY) * random.nextDouble();
            double z = startZ + (endZ - startZ) * random.nextDouble();
            for (LivingEntity entity: getEntitiesAround(player,20,20,20,true)){
                if(entity instanceof ServerPlayer serverPlayer){
                    PacketHandler.sendToClient(new ParticlePacket(VPUtilParticles.getParticleId(particle),x,y,z,deltaX,deltaY,deltaZ),serverPlayer);
                }
            }
        }
    }

    public static BlockPos rayCords(LivingEntity entity, Level level, double distance){
        Vec3 eyePosition = entity.getEyePosition(1.0F);
        Vec3 viewDirection = entity.getViewVector(1.0F);
        Vec3 targetPosition = eyePosition.add(viewDirection.x * distance, viewDirection.y * distance, viewDirection.z * distance);
        BlockHitResult hitResult = level.clip(new ClipContext(eyePosition, targetPosition, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, entity));
        BlockPos finalBlockPos;
        Vec3i what = new Vec3i((int) (viewDirection.x * distance), (int) (viewDirection.y * distance), (int) (viewDirection.z * distance));
        if (hitResult.getType() == BlockHitResult.Type.BLOCK) {
            finalBlockPos = hitResult.getBlockPos();
        } else {
            Vec3 end = eyePosition.add(entity.getLookAngle().scale(distance));
            finalBlockPos = new BlockPos((int) end.x,(int)end.y,(int)end.z);
            //finalBlockPos = new BlockPos((int) (viewDirection.x * distance), (int) (viewDirection.y * distance), (int) (viewDirection.z * distance));
        }

        return finalBlockPos;
    }

    public static void play(LivingEntity main, SoundEvent sound,double x,double y,double z, float volume){
        for(LivingEntity entity: getEntitiesAround(main,20,20,20,true)) {
            if (entity instanceof ServerPlayer player) {
                PacketHandler.sendToClient(new SoundPacket(sound.location(), volume, 1,x,y,z),player);
            }
        }
    }

    public static HashMap<Identifier,Long> soundCd = new HashMap<>();

    public static void play(LivingEntity main, SoundEvent sound){
        if(!main.level().isClientSide()) {
            double x = 0;
            double y = 0;
            double z = 0;
            if(main instanceof ServerPlayer serverPlayer){
                x = serverPlayer.getX();
                y = serverPlayer.getY();
                z = serverPlayer.getZ();
            }
            for (LivingEntity entity : getEntitiesAround(main, 20, 20, 20, true)) {
                if (entity instanceof ServerPlayer player) {
                    PacketHandler.sendToClient(new SoundPacket(sound.location(), 1, 1, x,y,z), player);
                }
            }
        }
    }

    public static void cursedShield(Player player, float curseMultiplier, float shield){
        for(LivingEntity livingEntity: getEntities(player,30,false)){
            if(!isProtectedFromHit(player,livingEntity)){
                CompoundTag tag = livingEntity.getPersistentData();
                float entityShield = getShield(livingEntity);
                float entityOverShield = getOverShield(livingEntity);
                if(entityShield > shield*curseMultiplier){
                    tag.putFloat("VPShield", entityShield-shield*curseMultiplier);
                } else tag.putFloat("VPShield", 0);
                if(entityOverShield > shield*curseMultiplier){
                    tag.putFloat("VPOverShield", entityOverShield-shield*curseMultiplier);
                } else tag.putFloat("VPOverShield", 0);
            }
        }
        sync(player);
    }

    public static void addOverShield(LivingEntity entity,float amount, boolean applyBonus){
        if(entity.getPersistentData().getLongOr("VPSoulRottingStellar", 0L) >= System.currentTimeMillis() && VPUtil.getSoulIntegrity(entity) < (VPUtil.getMaxSoulIntegrity(entity)*0.9))
            return;
        CompoundTag tag = entity.getPersistentData();
        if(tag.getFloatOr("VPOverShield", 0F) <= 0) {
            play(entity, SoundRegistry.OVERSHIELD.get());
            tag.putFloat("VPOverShieldMax", 0);
        }
        float shieldBonus = getShieldBonus(entity);
        if(!applyBonus)
            shieldBonus = 0;
        float shield = (tag.getFloatOr("VPOverShield", 0F) + amount*(1 + shieldBonus/100));
        if(tag.getLongOr("VPAntiShield", 0L) < System.currentTimeMillis()) {
            if(entity instanceof Player player){
                float curseShield = getCurseMultiplier(player,5);
                if(curseShield != 0){
                    cursedShield(player,curseShield,shield);
                    return;
                }
            }
            tag.putFloat("VPOverShield", shield);
            if(entity instanceof Player player && hasVestige(ModItems.RUNE.get(),player))
                VPUtil.addRadiance(Rune.class,5,player);
        }
        if(entity instanceof ServerPlayer player) {
            PacketHandler.sendToClient(new SendPlayerNbtToClient(player.getUUID(), player.getPersistentData()),player);
        } else {
            if(!entity.level().isClientSide())
                PacketHandler.sendToAllAround(new SendEntityNbtToClient(entity.getPersistentData(),entity.getId()),entity);
        }
        if(tag.getFloatOr("VPOverShieldMax", 0F) < shield || tag.getFloatOr("VPOverShieldMax", 0F) <= 0) {
            tag.putFloat("VPOverShieldMax", shield);
        }
    }

    public static void regenOverShield(LivingEntity entity,float amount){
        if((entity.getPersistentData().getLongOr("VPSoulRottingStellar", 0L) >= System.currentTimeMillis() && VPUtil.getSoulIntegrity(entity) < (VPUtil.getMaxSoulIntegrity(entity)*0.9)))
            return;
        CompoundTag tag = entity.getPersistentData();
        float shieldBonus = getShieldBonus(entity);
        if(tag.getFloatOr("VPOverShield", 0F) <= 0)
            return;
        float shield = (tag.getFloatOr("VPOverShield", 0F) + amount*(1 + shieldBonus/100));
        if(tag.getLongOr("VPAntiShield", 0L) < System.currentTimeMillis()) {
            if(entity instanceof Player player) {
                float curseShield = getCurseMultiplier(player, 5);
                if (curseShield != 0) {
                    cursedShield(player, curseShield, shield);
                    return;
                }
            }
            if (tag.getFloatOr("VPOverShieldMax", 0F) <= 0) {
                tag.putFloat("VPOverShield", shield);
                tag.putFloat("VPOverShieldMax", shield);
            } else tag.putFloat("VPOverShield", Math.min(tag.getFloatOr("VPOverShieldMax", 0F), shield));
        }
        if(entity instanceof ServerPlayer player) {
            PacketHandler.sendToClient(new SendPlayerNbtToClient(player.getUUID(), player.getPersistentData()),player);
        } else {
            if(!entity.level().isClientSide())
                PacketHandler.sendToAllAround(new SendEntityNbtToClient(entity.getPersistentData(),entity.getId()),entity);
        }
    }

    public static void stealShields(LivingEntity entity,LivingEntity stealer,float percent, boolean applyBonus){
        if(stealer.getPersistentData().getIntOr("VPSoulRotting", 0) >= 10)
            return;
        CompoundTag tag = entity.getPersistentData();
        float shieldBonus = getShieldBonus(stealer);
        if(!applyBonus)
            shieldBonus = 0;
        float stolenShield = (tag.getFloatOr("VPShield", 0F)*(percent/100))*(1 + shieldBonus/100);
        float shield = (stealer.getPersistentData().getFloatOr("VPShield", 0.0F) + stolenShield);
        float stolenOverShield = (tag.getFloatOr("VPOverShield", 0F)*(percent/100))*(1 + shieldBonus/100);
        float overShield = (stealer.getPersistentData().getFloatOr("VPOverShield", 0.0F) + stolenOverShield);
        if(stealer.getPersistentData().getFloatOr("VPOverShield", 0.0F) <= 0 && overShield > 0)
            play(entity,SoundRegistry.OVERSHIELD.get());
        if(stealer.getPersistentData().getFloatOr("VPShield", 0.0F) <= 0 && shield > 0)
            play(entity,SoundRegistry.SHIELD.get());
        if(stealer.getPersistentData().getLongOr("VPAntiShield", 0L) < System.currentTimeMillis()) {
            tag.putFloat("VPShield", Math.max(0,tag.getFloatOr("VPShield", 0F)-stolenShield));
            tag.putFloat("VPOverShield", Math.max(0,tag.getFloatOr("VPOverShield", 0F)-stolenOverShield));
            if(stealer instanceof Player player) {
                float curseShield = getCurseMultiplier(player, 5);
                if (curseShield != 0) {
                    cursedShield(player, curseShield, shield);
                    cursedShield(player, curseShield, overShield);
                    return;
                }
            }
            stealer.getPersistentData().putFloat("VPShield", shield);
            stealer.getPersistentData().putFloat("VPOverShield", overShield);
        }
        if(entity instanceof ServerPlayer player) {
            PacketHandler.sendToClient(new SendPlayerNbtToClient(player.getUUID(), player.getPersistentData()),player);
        } else {
            if(!entity.level().isClientSide())
                PacketHandler.sendToAllAround(new SendEntityNbtToClient(entity.getPersistentData(),entity.getId()),entity);
        }
        if(stealer.getPersistentData().getFloatOr("VPOverShieldMax", 0.0F) < overShield) {
            stealer.getPersistentData().putFloat("VPOverShieldMax", overShield);
        }
    }

    public static Identifier getCurrentBiome(Player player) {
        if (player.level() instanceof ServerLevel serverLevel) {
            BlockPos pos = player.blockPosition();
            return serverLevel.getBiomeManager().getBiome(pos).unwrapKey().get().identifier();
        }
        return null;
    }

    public static HashSet<MobEffect> effects = new HashSet<>();

    public static void initEffects(){
        for(MobEffect effect: BuiltInRegistries.MOB_EFFECT){
            if(effect.equals(VPEffects.ANTI_SHIELD.get()) ||
                    effect.equals(VPEffects.ANTI_TELEPORT.get()) ||
                    effect.equals(VPEffects.BOUND.get()) ||
                    effect.equals(VPEffects.VIP_EFFECT.get()) ||
                    effect.equals(VPEffects.SILENCE.get()) ||
                    effect.equals(VPEffects.ORCHESTRA.get()) ||
                    effect.equals(VPEffects.DISAPPOINED.get()))
                continue;
            effects.add(effect);
        }
    }

    private static HashSet<MobEffect> countedEffects = new HashSet<>();
    private static String countedEffectsBlacklist;

    /** Effects of the Infested Catalyst challenge, without the blacklisted ones. */
    public static HashSet<MobEffect> getEffects(){
        String blacklist = ConfigHandler.effectBlacklist.get();
        if(!blacklist.equals(countedEffectsBlacklist)){
            HashSet<MobEffect> counted = new HashSet<>();
            for(MobEffect effect: effects){
                boolean blocked = false;
                for(String name: blacklist.split(","))
                    if(!name.isBlank() && effect.getDescriptionId().contains(name.trim())) blocked = true;
                if(!blocked) counted.add(effect);
            }
            countedEffects = counted;
            countedEffectsBlacklist = blacklist;
        }
        return countedEffects;
    }

    public static boolean isEffectCounted(String id){
        for(MobEffect effect: getEffects())
            if(effect.getDescriptionId().equals(id)) return true;
        return false;
    }

    public static List<String> getEffectsLeft(String list, Player player){
        List<String> effectList = new ArrayList<>(Arrays.asList(filterString(list).split(",")));
        List<String> allList = new ArrayList<>();
        for(MobEffect effect: getEffects()){
            allList.add(effect.getDescriptionId());
        }
        allList.removeAll(effectList);
        return VanillaChallenges.filter(17, allList, player);
    }

    public static List<String> getDamageKinds(){
        List<String> damageSourceNames  = new ArrayList<>();
        damageSourceNames.add("inFire");
        damageSourceNames.add("lightningBolt");
        damageSourceNames.add("onFire");
        damageSourceNames.add("lava");
        damageSourceNames.add("hotFloor");
        damageSourceNames.add("inWall");
        //damageSourceNames.add("cramming"); ?
        damageSourceNames.add("drown");
        damageSourceNames.add("starve");
        damageSourceNames.add("cactus");
        damageSourceNames.add("fall");
        damageSourceNames.add("flyIntoWall");
        damageSourceNames.add("outOfWorld");
        damageSourceNames.add("generic");
        damageSourceNames.add("magic");
        damageSourceNames.add("wither");
        damageSourceNames.add("anvil");
        damageSourceNames.add("fallingBlock");
        damageSourceNames.add("dragonBreath");
        //damageSourceNames.add("dryout"); !!!
        damageSourceNames.add("sweetBerryBush");
        damageSourceNames.add("freeze");
        damageSourceNames.add("fallingStalactite");
        damageSourceNames.add("stalagmite");
        damageSourceNames.add("sting");
        damageSourceNames.add("mob");
        damageSourceNames.add("player");
        damageSourceNames.add("arrow");
        damageSourceNames.add("trident");
        damageSourceNames.add("fireworks");
        damageSourceNames.add("witherSkull");
        //damageSourceNames.add("thrown"); !
        damageSourceNames.add("indirectMagic");
        damageSourceNames.add("thorns");
        damageSourceNames.add("explosion");
        damageSourceNames.add("sonic_boom");
        return damageSourceNames;
    }

    public static List<String> getDamageKindsLeft(String list, Player player){
        List<String> damageList = new ArrayList<>(Arrays.asList(filterString(list).split(",")));
        List<String> allList = new ArrayList<>(getDamageKinds());
        allList.removeAll(damageList);
        return VanillaChallenges.filter(11, allList, player);
    }

    public static List<String> getRareItemsLeft(String list,Player player){
        List<String> rareList = new ArrayList<>(Arrays.asList(filterString(list).split(",")));
        List<String> allList = new ArrayList<>();
        for(Item item: hashRares){
            allList.add(item.getDescriptionId());
        }
        VanillaChallenges.filter(13, allList, player);
        allList.removeAll(rareList);
        player.getPersistentData().putString("VPRaresClient", filterString(allList.toString()));
        return allList;
    }

    public static List<String> ores = new ArrayList<>();

    public static List<String> getOres(){
        if(ores.isEmpty()) {
            TagKey<Item> forgeOreTag = TagKey.create(
                    BuiltInRegistries.ITEM.key(),
                    Identifier.fromNamespaceAndPath("forge", "ores")
            );
            for (Holder<Item> holder : BuiltInRegistries.ITEM.getTagOrEmpty(forgeOreTag)) {
                ores.add(holder.value().getDescriptionId());
            }
            String debris = net.minecraft.world.level.block.Blocks.ANCIENT_DEBRIS.getDescriptionId();
            if (!ores.contains(debris))
                ores.add(debris);
            for (Block block : blocks) {
                String name = block.getDescriptionId();
                if (name.contains("_ore") && !ores.contains(name))
                    ores.add(name);
            }
        }
        return ores;
    }

    public static List<String> getOresLeft(String list,Player player){
        List<String> oreList = new ArrayList<>(Arrays.asList(filterString(list).split(",")));
        List<String> allList = new ArrayList<>();
        for(String item: getOres()){
            allList.add(item);
        }
        VanillaChallenges.filter(26, allList, player);
        allList.removeAll(oreList);
        player.getPersistentData().putString("VPOresClient", filterString(allList.toString()));
        return allList;
    }

    public static List<String> getRaresClient(Player player){
        return new ArrayList<>(Arrays.asList(player.getPersistentData().getStringOr("VPRaresClient", "").split(",")));
    }

    public static double calculateCatchChance(float playerHealth, float entityMaxHealth, float entityHealth){
        if (entityMaxHealth <= 0.0F) return 0.0D;
        double hpPercent = Mth.clamp(entityHealth / entityMaxHealth, 0.0D, 1.0D);
        double missingHp = 1.0D - hpPercent;
        double power = Math.tanh(playerHealth / entityMaxHealth);
        double baseChance = 0.04D * (0.65D + 0.35D * power);
        double lowHpBonus = 0.86D * Math.pow(missingHp, 1.35D) * (0.10D + 0.90D * power);
        return Mth.clamp(baseChance + lowHpBonus, 0.01D, 0.95D)*ConfigHandler.soulBlighterChance.get();
    }

    public static EntityType<?> entityTypeFromNbt(CompoundTag nbtTagCompound) {
        Identifier typeId = Identifier.parse(nbtTagCompound.getStringOr("id", ""));
        return BuiltInRegistries.ENTITY_TYPE.getValue(typeId);
    }

    public static void teleportRandomly(Entity entity, int radius) {
        Random random = new Random();
        Level world = entity.level();
        double originalX = entity.getX();
        double originalY = entity.getY();
        double originalZ = entity.getZ();

        for (int i = 0; i < 100+radius; i++) {
            double targetX = originalX + (random.nextDouble() - 0.5) * 2.0 * radius;
            double targetY = Math.min(Math.max(originalY + (random.nextInt(2 * radius) - radius), 0), world.getMaxY());
            double targetZ = originalZ + (random.nextDouble() - 0.5) * 2.0 * radius;

            if (isSafeLocation(world, targetX, targetY, targetZ)) {
                entity.teleportTo(targetX, targetY, targetZ);
                break;
            }
        }
    }

    public static boolean teleportRandomly(Entity entity, int radius,boolean water) {
        Random random = new Random();
        Level world = entity.level();
        double originalX = entity.getX();
        double originalY = entity.getY();
        double originalZ = entity.getZ();

        for (int i = 0; i < 100+radius; i++) {
            double targetX = originalX + (random.nextDouble() - 0.5) * 2.0 * radius;
            double targetY = Math.min(Math.max(originalY + (random.nextInt(2 * radius) - radius), 0), world.getMaxY());
            double targetZ = originalZ + (random.nextDouble() - 0.5) * 2.0 * radius;
            BlockPos blockPos = new BlockPos((int) targetX, (int) targetY, (int) targetZ);
            if (world.isWaterAt(blockPos.above(3)) && world.isWaterAt(blockPos) && world.isWaterAt(blockPos.east())
                    && world.isWaterAt(blockPos.west()) && world.isWaterAt(blockPos.north()) && world.isWaterAt(blockPos.south())) {
                entity.teleportTo(targetX, targetY, targetZ);
                return true;
            }
        }
        return false;
    }

    public static boolean placeAquaticEntity(Entity entity, Vec3 center, int radius) {
        Vec3 pos = findAquaticPosition(entity, center, radius);
        if (pos == null) return false;
        entity.snapTo(pos.x, pos.y, pos.z);
        return true;
    }

    public static Vec3 findAquaticPosition(Entity entity, Vec3 center, int radius) {
        Level world = entity.level();
        if (world.isClientSide() || radius < 1) return null;
        var random = java.util.concurrent.ThreadLocalRandom.current();
        for (int i = 0; i < 192; i++) {
            int x = Mth.floor(center.x) + random.nextInt(-radius, radius + 1);
            int y = Mth.floor(center.y) + random.nextInt(-radius, radius + 1);
            int z = Mth.floor(center.z) + random.nextInt(-radius, radius + 1);
            if (isAquaticPosition(entity, x + 0.5, y, z + 0.5)) return new Vec3(x + 0.5, y, z + 0.5);
        }
        int minY = Math.max(world.getMinY(), Mth.floor(center.y) - radius);
        int maxY = Math.min(world.getMaxY(), Mth.floor(center.y) + radius);
        int height = Math.max(1, Mth.ceil(entity.getBoundingBox().getYsize()));
        for (int i = 0; i < 192; i++) {
            int x = Mth.floor(center.x) + random.nextInt(-radius, radius + 1);
            int z = Mth.floor(center.z) + random.nextInt(-radius, radius + 1);
            if (!world.hasChunkAt(new BlockPos(x, minY, z))) continue;
            int surface = world.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            int y = Math.min(maxY, surface - height);
            if (y < minY) continue;
            if (isAquaticPosition(entity, x + 0.5, y, z + 0.5)) return new Vec3(x + 0.5, y, z + 0.5);
        }
        return null;
    }

    private static boolean isAquaticPosition(Entity entity, double x, double y, double z) {
        Level world = entity.level();
        BlockPos pos = BlockPos.containing(x, y, z);
        if (!world.isInsideBuildHeight(pos) || !world.hasChunkAt(pos) || !world.isWaterAt(pos)) return false;
        AABB box = entity.getBoundingBox().move(x - entity.getX(), y - entity.getY(), z - entity.getZ());
        if (box.minY < world.getMinY() || box.maxY > world.getMaxY() + 1.0 || !world.getWorldBorder().isWithinBounds(box)) return false;
        int minX = Mth.floor(box.minX + 0.0001), maxX = Mth.floor(box.maxX - 0.0001);
        int minY = Mth.floor(box.minY + 0.0001), maxY = Mth.floor(box.maxY - 0.0001);
        int minZ = Mth.floor(box.minZ + 0.0001), maxZ = Mth.floor(box.maxZ - 0.0001);
        BlockPos.MutableBlockPos check = new BlockPos.MutableBlockPos();
        for (int bx = minX; bx <= maxX; bx++) for (int bz = minZ; bz <= maxZ; bz++) {
            if (!world.hasChunkAt(check.set(bx, minY, bz))) return false;
            for (int by = minY; by <= maxY; by++) {
                if (!world.isWaterAt(check.set(bx, by, bz))) return false;
            }
        }
        return world.noCollision(entity, box);
    }

    public static BlockPos randomPos(Entity entity, int radius) {
        Random random = new Random();
        Level world = entity.level();
        double originalX = entity.getX();
        double originalY = entity.getY();
        double originalZ = entity.getZ();

        for (int i = 0; i < 100+radius; i++) {
            double targetX = originalX + (random.nextDouble() - 0.5) * 2.0 * radius;
            double targetY = Math.min(Math.max(originalY + (random.nextInt(2 * radius) - radius), 0), world.getMaxY());
            double targetZ = originalZ + (random.nextDouble() - 0.5) * 2.0 * radius;

            if (isSafeLocation(world, targetX, targetY, targetZ)) {
                return BlockPos.containing(targetX, targetY, targetZ);
            }
        }
        return null;
    }

    private static boolean isSafeLocation(Level world, double x, double y, double z) {
        BlockPos blockPos = BlockPos.containing(x, y, z);
        return world.isEmptyBlock(blockPos)
                && world.isEmptyBlock(blockPos.above())
                && !world.isEmptyBlock(blockPos.below());
    }

    public static void dealParagonDamage(LivingEntity entity,Player player,float damage, int type, boolean hurt){
        if(isProtectedFromHit(player,entity) || entity.isDeadOrDying())
            return;
        player.getPersistentData().putBoolean("VPAttacked",true);
        entity.setLastHurtByPlayer(player, 100);
        float health = damage*(1+damagePercentBonus(player,type)/100);
        if (FreezeMechanics.getFrozenItemCount(entity) > 0 && FreezeMechanics.hasSnowflake(player)) health *= 1.5F;
        float overShields = getOverShield(entity);
        if(type != 5 && entity instanceof Player victim && hasStellarVestige(ModItems.ARMOR.get(),victim)){
            ItemStack stack = getVestigeStack(Armor.class,victim);
            if(stack.getItem() instanceof Armor armor && armor.isUltimateActive(stack))
                dealParagonDamage(player,entity,scalePower(damage*(3f+Armor.getPain(stack)/10),11,victim),5,true);
        }
        if(entity.getPersistentData().getLongOr("VPBubble", 0L) > System.currentTimeMillis()) {
            VPUtil.play(player, SoundRegistry.BUBBLE1.get());
            entity.getPersistentData().putLong("VPBubble", 0);
            VPUtil.dealDamage(entity, player, player.damageSources().drown(), scalePower(1000f,24,player), 3);
            VPUtil.addRadiance(Whirlpool.class,VPUtil.getRadianceUltimate(),player);
            entity.getPersistentData().putLong("VPWet", System.currentTimeMillis() + 20000);
            overShields /= 2;
            entity.getPersistentData().putFloat("VPOverShield",overShields);
            long time = 10000;
            if(hasStellarVestige(ModItems.WHIRLPOOL.get(),player)){
                ItemStack stack = getVestigeStack(Whirlpool.class,player);
                if(stack.getItem() instanceof Vestige vestige && (vestige.ultimateMaxTime(stack)-vestige.ultimateDurationBase(stack)) > 0)
                    time += vestige.ultimateMaxTime(stack)-vestige.ultimateDurationBase(stack);
            }
            entity.getPersistentData().putLong("VPWhirlParagon",System.currentTimeMillis()+time);
        }
        if(isCursed(entity))
            health *= 1.5f;
        if(entity.getPersistentData().getIntOr("VPBossType", 0) == 7){
            for(LivingEntity livingEntity: getEntitiesAround(entity,20,20,20,false)){
                if(livingEntity.getPersistentData().getBooleanOr("VPSummoned", false))
                    return;
            }
        }
        if(overShields > 0) {
            if(entity.getPersistentData().getLongOr("VPWhirlParagon", 0L) > System.currentTimeMillis()) {
                health *= 8;
            }
            /*if(isNightmareBoss(entity))
                health *= 0.1f;*/
            if (overShields > health) {
                entity.getPersistentData().putFloat("VPOverShield", overShields - health);
                return;
            } else {
                entity.getPersistentData().putFloat("VPOverShield", 0);
                health -= overShields;
            }
        }
        float curseMultiplier = getCurseMultiplier(player,4);
        if(curseMultiplier > 0)
            health *= curseMultiplier;
        if(entity.getHealth()-health > 0) {
            setHealth(entity,entity.getHealth() - health);
            if (health > 0) FreezeMechanics.recordHit(entity, player);
            if(hurt)
                com.pyding.vp.util.VPUtil.hurtOnServer(entity, player.damageSources().generic(),0);
            if(entity instanceof Player deb && hasVestige(ModItems.RUNE.get(), deb) && (VPUtil.getShield(deb) <= 0 || VPUtil.getOverShield(deb) <= 0)){
                if(VPUtil.getShield(deb) <= 0)
                    VPUtil.addShield(deb,scalePower(health*0.5f,21,deb),false);
                if(VPUtil.getOverShield(deb) <= 0)
                    VPUtil.addOverShield(deb,scalePower(health*0.5f,21,deb),true);
            }
        } else {
            if(hasVestige(ModItems.TRIGON.get(),player))
                addRadiance(Trigon.class,25,player);
            deadInside(entity,player);
        }
    }

    public static void dealParagonDamage(LivingEntity entity,LivingEntity player,float damage, int type, boolean hurt){ //only boss
        dealParagonDamage(entity, player, damage, type, hurt, true);
    }

    public static void dealParagonDamage(LivingEntity entity, LivingEntity player, float damage, int type, boolean hurt, boolean applyBonuses) {
        if(entity.isDeadOrDying())
            return;
        player.getPersistentData().putBoolean("VPAttacked",true);
        float health = damage;
        if (applyBonuses && type >= 1 && type <= 3 && player instanceof Player attackingPlayer && getSet(attackingPlayer) == 5) health *= 3F;
        if (applyBonuses && FreezeMechanics.getFrozenItemCount(entity) > 0 && FreezeMechanics.hasSnowflake(player)) health *= 1.5F;
        float overShields = getOverShield(entity);
        if(overShields > 0) {
            if (overShields > health) {
                entity.getPersistentData().putFloat("VPOverShield", overShields - health);
                return;
            } else {
                entity.getPersistentData().putFloat("VPOverShield", 0);
                health -= overShields;
            }
        }
        if(applyBonuses && player instanceof Player playerEntity){
            float curseMultiplier = getCurseMultiplier(playerEntity,4);
            if(curseMultiplier > 0)
                health *= curseMultiplier;
        }
        if(entity.getHealth()-health > 0) {
            if(hurt)
                com.pyding.vp.util.VPUtil.hurtOnServer(entity, player.damageSources().generic(),0);
            entity.setHealth(entity.getHealth() - health);
            if (health > 0) FreezeMechanics.recordHit(entity, player);
            if(entity instanceof Player deb && hasVestige(ModItems.RUNE.get(), deb) && (VPUtil.getShield(deb) <= 0 || VPUtil.getOverShield(deb) <= 0)){
                if(VPUtil.getShield(deb) <= 0)
                    VPUtil.addShield(deb,scalePower(health*0.5f,21,deb),false);
                if(VPUtil.getOverShield(deb) <= 0)
                    VPUtil.addOverShield(deb,scalePower(health*0.5f,21,deb),true);
            }
        } else {
            deadInside(entity);
        }
    }

    public static List<TagKey<DamageType>> damageTypes(boolean warden){
        List<TagKey<DamageType>> damageTypes = new ArrayList<>();
        damageTypes.add(DamageTypeTags.DAMAGES_HELMET);
        damageTypes.add(DamageTypeTags.BYPASSES_ARMOR);
        damageTypes.add(DamageTypeTags.BYPASSES_SHIELD);
        damageTypes.add(DamageTypeTags.BYPASSES_INVULNERABILITY);
        damageTypes.add(DamageTypeTags.BYPASSES_EFFECTS);
        damageTypes.add(DamageTypeTags.BYPASSES_RESISTANCE);
        damageTypes.add(DamageTypeTags.BYPASSES_ENCHANTMENTS);
        if(!warden)
            damageTypes.add(DamageTypeTags.IS_FIRE);
        damageTypes.add(DamageTypeTags.IS_PROJECTILE);
        damageTypes.add(DamageTypeTags.WITCH_RESISTANT_TO);
        damageTypes.add(DamageTypeTags.IS_EXPLOSION);
        damageTypes.add(DamageTypeTags.IS_FALL);
        damageTypes.add(DamageTypeTags.IS_DROWNING);
        damageTypes.add(DamageTypeTags.IS_FREEZING);
        damageTypes.add(DamageTypeTags.IS_LIGHTNING);
        if(!warden)
            damageTypes.add(DamageTypeTags.NO_ANGER);
        damageTypes.add(DamageTypeTags.NO_IMPACT);
        damageTypes.add(DamageTypeTags.ALWAYS_MOST_SIGNIFICANT_FALL);
        damageTypes.add(DamageTypeTags.WITHER_IMMUNE_TO);
        if(!warden)
            damageTypes.add(DamageTypeTags.IGNITES_ARMOR_STANDS);
        if(!warden)
            damageTypes.add(DamageTypeTags.BURNS_ARMOR_STANDS);
        damageTypes.add(DamageTypeTags.AVOIDS_GUARDIAN_THORNS);
        damageTypes.add(DamageTypeTags.ALWAYS_TRIGGERS_SILVERFISH);
        damageTypes.add(DamageTypeTags.ALWAYS_HURTS_ENDER_DRAGONS);
        return damageTypes;
    }

    public static List<DamageSource> playerDamageSources(LivingEntity player, LivingEntity entity){
        List<DamageSource> damageSources = new ArrayList<>();
        damageSources.add(player.damageSources().lightningBolt());
        damageSources.add(player.damageSources().inWall());
        damageSources.add(player.damageSources().cramming());
        damageSources.add(player.damageSources().drown());
        damageSources.add(player.damageSources().starve());
        damageSources.add(player.damageSources().cactus());
        damageSources.add(player.damageSources().fall());
        damageSources.add(player.damageSources().flyIntoWall());
        damageSources.add(player.damageSources().fellOutOfWorld());
        damageSources.add(player.damageSources().generic());
        damageSources.add(player.damageSources().magic());
        damageSources.add(player.damageSources().wither());
        damageSources.add(player.damageSources().dragonBreath());
        //damageSources.add(player.damageSources().dryOut());
        damageSources.add(player.damageSources().sweetBerryBush());
        damageSources.add(player.damageSources().freeze());
        damageSources.add(player.damageSources().stalagmite());
        damageSources.add(player.damageSources().fallingBlock(player));
        damageSources.add(player.damageSources().anvil(player));
        damageSources.add(player.damageSources().fallingStalactite(player));
        damageSources.add(player.damageSources().sting(player));
        damageSources.add(player.damageSources().mobAttack(player));
        damageSources.add(player.damageSources().trident(player,entity));
        damageSources.add(player.damageSources().mobProjectile(player,entity));
        damageSources.add(player.damageSources().thorns(player));
        damageSources.add(player.damageSources().explosion(player,entity));
        damageSources.add(player.damageSources().sonicBoom(player));
        damageSources.add(player.damageSources().inFire());
        damageSources.add(player.damageSources().onFire());
        damageSources.add(player.damageSources().lava());
        damageSources.add(player.damageSources().hotFloor());
        return damageSources;
    }

    public static void vestigeNullify(Player player){
        Archlinx.removeModifiers(player);
        if (!hasVestige(ModItems.BALL.get(), player))
            Ball.updateSpeed(player, 0);
        if (!hasVestige(ModItems.EARS.get(), player))
            CatEars.forget(player);
        player.getPersistentData().putBoolean("VPMarkUlt",false);
        player.getPersistentData().putFloat("VPShield", 0);
        player.getPersistentData().putFloat("VPOverShield", 0);
        player.getPersistentData().putInt("VPDevourerHits",0);
        player.getPersistentData().putFloat("VPHealResFlower", 0);
        player.getPersistentData().putFloat("VPShieldBonusFlower", 0);
        Multimap<Holder<Attribute>, AttributeModifier> mark = HashMultimap.create();
        mark.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,"vp.attack_speed_modifier_mark"), 2, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        mark.put(Attributes.ATTACK_SPEED, new AttributeModifier(Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,"vp.speed_modifier_mark") , 2, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        mark.put(Attributes.MOVEMENT_SPEED, new AttributeModifier(Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,"vp.speed_modifier_mark") , 2, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        player.getAttributes().removeAttributeModifiers(mark);
        if (!Mark.isUltimateWorn(player)) {
            Mark.removeOverdrive(player);
            player.getPersistentData().putFloat("VPDamageReduced", 0);
            player.getPersistentData().putFloat("VPHealReduced", 0);
        }
        if (!hasVestige(ModItems.PEARL.get(), player))
            player.getPersistentData().putFloat("VPDepth", 0);
        Multimap<Holder<Attribute>, AttributeModifier> mask = HashMultimap.create();
        mask.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,"vp.attack_speed_modifier") , 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        mask.put(Attributes.MOVEMENT_SPEED, new AttributeModifier(Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,"vp.speed_modifier") , 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        player.getAttributes().removeAttributeModifiers(mask);
        Multimap<Holder<Attribute>, AttributeModifier> midas = HashMultimap.create();
        midas.put(Attributes.LUCK, new AttributeModifier(Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID,"vp.luck") , 0, AttributeModifier.Operation.ADD_VALUE));
        if (!hasVestige(ModItems.MIDAS.get(), player))
            player.getAttributes().removeAttributeModifiers(midas);
        player.getPersistentData().putInt("VPPrism", 0);
        player.getAttributes().removeAttributeModifiers(VPUtil.createAttributeMap(Attributes.MAX_HEALTH, 0, AttributeModifier.Operation.ADD_VALUE,"vp.soulblighter_hp_boost"));
        player.getPersistentData().putBoolean("VPSweetUlt",false); 
        player.getPersistentData().putFloat("VPSaturation",0);
        player.getPersistentData().putFloat("VPHealBonusDonut", 0);
        player.getPersistentData().putFloat("VPShieldBonusDonut", 0);
        player.getPersistentData().putFloat("VPHealBonusDonutPassive",0);
        player.getPersistentData().putFloat("VPTrigonBonus", 0);
        player.getAttributes().removeAttributeModifiers(VPUtil.createAttributeMap(Attributes.MAX_HEALTH,  1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, "vp.trigon_hp_boost"));
        if(player.isAlive() && player.getHealth() > player.getMaxHealth())
            player.setHealth(player.getMaxHealth());
        player.getAbilities().setFlyingSpeed(Anemoculus.VANILLA_FLY_SPEED);
        player.onUpdateAbilities();
        VPUtil.removeAttributeModifier(player,Attributes.ARMOR,"vp.treasure.armor");
        VPUtil.removeAttributeModifier(player,Attributes.ARMOR_TOUGHNESS,"vp.treasure.armor_tough");
        player.getPersistentData().putFloat("VPRuneBonus",0);
        VPUtil.removeAttributeModifier(player,Attributes.ARMOR,"vp.rune");
        VPUtil.removeAttributeModifier(player,Attributes.ARMOR_TOUGHNESS,"vp.rune2");
        player.getPersistentData().putInt("VPNDevour",0);
        Archlinx.removeModifiers(player);
        sync(player);
        if (player.isCreative()) {
            return;
        }
        player.getAbilities().mayfly = false;
        player.getAbilities().flying = false;
        player.onUpdateAbilities();
        if (player instanceof ServerPlayer serverPlayer)
            PacketHandler.sendToClient(new PlayerFlyPacket(2), serverPlayer);
    }

    private static final Map<ServerPlayer, CompoundTag> LAST_PLAYER_SYNC = new WeakHashMap<>();
    private static final Map<ServerPlayer, CompoundTag> LAST_FULL_PLAYER_SYNC = new WeakHashMap<>();

    public static void forgetSync(ServerPlayer player) {
        LAST_PLAYER_SYNC.remove(player);
        LAST_FULL_PLAYER_SYNC.remove(player);
    }

    public static void syncIfChanged(ServerPlayer player) {
        CompoundTag snapshot = playerSyncTag(player, false);
        CompoundTag previous = LAST_PLAYER_SYNC.get(player);
        if (!snapshot.equals(previous)) {
            SendPlayerNbtToClient packet = new SendPlayerNbtToClient(player.getUUID(), snapshot);
            LAST_PLAYER_SYNC.put(player, packet.tag());
            PacketHandler.sendToClient(packet, player);
        }
    }

    private static CompoundTag playerSyncTag(Player player, boolean includeMaximumChallenges) {
        CompoundTag result = new CompoundTag();
        CompoundTag data = player.getPersistentData();
        for (String key : data.keySet()) {
            if (key.startsWith("VP") && !FreezeMechanics.isInternalKey(key) && (includeMaximumChallenges || !key.startsWith("VPMaxChallenge"))) {
                result.put(key, data.get(key));
            }
        }
        return result;
    }

    public static void sync(Player player){
        if(player instanceof ServerPlayer serverPlayer) {
            CompoundTag snapshot = playerSyncTag(player, true);
            CompoundTag partial = playerSyncTag(player, false);
            if (!snapshot.equals(LAST_FULL_PLAYER_SYNC.get(serverPlayer)) || !partial.equals(LAST_PLAYER_SYNC.get(serverPlayer))) {
                SendPlayerNbtToClient packet = new SendPlayerNbtToClient(player.getUUID(), snapshot);
                LAST_FULL_PLAYER_SYNC.put(serverPlayer, packet.tag());
                CompoundTag sentPartial = new CompoundTag();
                for (String key : partial.keySet()) sentPartial.put(key, packet.tag().get(key));
                LAST_PLAYER_SYNC.put(serverPlayer, sentPartial);
                PacketHandler.sendToClient(packet, serverPlayer);
            }
        }
    }

    public static float getAccessoryRadianceBonus(Player player) {
        return player == null ? 0.0F : player.getPersistentData().getFloatOr("VPAcsRadiance", 0.0F);
    }

    public static void setAccessoryRadianceBonus(Player player, float percent) {
        if (player != null) player.getPersistentData().putFloat("VPAcsRadiance", Math.max(0.0F, percent));
    }

    public static int getSet(Player player){
        if (player == null) return 0;
        int set = 0, size = 0;
        int[] counts = new int[7];
        for (ItemStack stack : getAccessoryList(player)) {
            if (stack.getItem() instanceof Accessory accessory) {
                int type = accessory.getType(stack);
                size++;
                if (type > 0 && type < counts.length) counts[type]++;
            }
        }
        if (size == 0) return 0;

        int uniqueCounts = 0;
        for (int count : counts) {
            if (count > 0) {
                uniqueCounts++;
            }
        }

        if (counts[6] >= 4) {
            set = 11;
        } else if (counts[6] >= 2 && counts[1] >= 2) {
            set = 12;
        } else if (counts[1] >= 2 && counts[4] >= 2) {
            set = 1;
        } else if (counts[2] >= 2 && counts[3] >= 2) {
            set = 2;
        } else if (counts[5] >= 2 && counts[4] >= 2) {
            set = 3;
        } else if (counts[3] >= 4) {
            set = 4;
        } else if (counts[2] >= 4) {
            set = 5;
        } else if (counts[5] >= 4) {
            set = 6;
        } else if (counts[1] >= 4) {
            set = 7;
        } else if (counts[4] >= 4) {
            set = 8;
        } else if (uniqueCounts == 4) {
            set = 9;
        } else if (size == 4) {
            set = 10;
        }
        return set;
    }

    public static int getCurseAmount(ItemStack stack) {
        ItemEnchantments enchantments = stack.getEnchantments();
        int totalCurses = 0;
        for (var entry : enchantments.entrySet()) {
            Holder<Enchantment> enchantment = entry.getKey();
            int level = entry.getIntValue();
            if (enchantment.is(EnchantmentTags.CURSE) && level > 0) {
                totalCurses++;
            }
        }
        return totalCurses;
    }

    public static int getCurseAmount(Player player) {
        int count = 0;
        for (ItemStack theStack : getFullEquipment(player)) {
            if (theStack != null) {
                count += getCurseAmount(theStack);
            }
        }

        return count;
    }

    /** Curses for the Forbidden Knowledge challenge: in the vanilla mode curses of other mods don't count. */
    public static int getChallengeCurses(Player player) {
        if (!VanillaChallenges.enabled(player)) return getCurseAmount(player);
        int count = 0;
        for (ItemStack stack : getFullEquipment(player)) {
            if (stack == null) continue;
            for (var entry : stack.getEnchantments().entrySet())
                if (entry.getIntValue() > 0 && entry.getKey().is(EnchantmentTags.CURSE)
                        && entry.getKey().unwrapKey().map(key -> key.identifier().getNamespace().equals("minecraft")).orElse(false)) count++;
        }
        return count;
    }

    public static List<ItemStack> getFullEquipment(Player player) {
        List<ItemStack> equipmentStacks = Lists.newArrayList();

        equipmentStacks.add(player.getMainHandItem());
        equipmentStacks.add(player.getOffhandItem());
        for (ItemStack armor : getArmorSlots(player)) equipmentStacks.add(armor);
        equipmentStacks.addAll(getCurioList(player));

        return equipmentStacks;
    }

    public static boolean isEasterEvent() {
        if(ConfigHandler.easter.get())
            return true;
        LocalDate today = LocalDate.now();
        int year = today.getYear();

        int a = year % 19;
        int b = year / 100;
        int c = year % 100;
        int d = b / 4;
        int e = b % 4;
        int f = (b + 8) / 25;
        int g = (b - f + 1) / 3;
        int h = (19 * a + b - d - g + 15) % 30;
        int i = c / 4;
        int k = c % 4;
        int l = (32 + 2 * e + 2 * i - h - k) % 7;
        int m = (a + 11 * h + 22 * l) / 451;
        int i1 = h + l - 7 * m + 114;
        int month = i1 / 31;
        int day = (i1 % 31) + 1;

        LocalDate easterDate = LocalDate.of(year, month, day);

        return today.equals(easterDate);
    }

    public static boolean spawnEgg(Player player){
        BlockPos pos = player.getOnPos();
        EasterEggEntity easterEggEntity = new EasterEggEntity(player.level());
        easterEggEntity.setPos(pos.getX(),pos.getY(),pos.getZ());
        VPUtil.teleportRandomly(easterEggEntity,60);
        int x = player.getPersistentData().getIntOr("VPEggX", 0);
        int y = player.getPersistentData().getIntOr("VPEggY", 0);
        int z = player.getPersistentData().getIntOr("VPEggZ", 0);
        double distance = pos.distToCenterSqr(new Vec3(x,y,z));
        if(isSafeLocation(player.level(),easterEggEntity.getX(),easterEggEntity.getY(),easterEggEntity.getZ()) && distance > 20000) {
            player.level().addFreshEntity(easterEggEntity);
            player.getPersistentData().putInt("VPEggX", (int) player.getX());
            player.getPersistentData().putInt("VPEggY", (int) player.getY());
            player.getPersistentData().putInt("VPEggZ", (int) player.getZ());
            play(player, SoundEvents.EGG_THROW);
            return true;
        }
        return false;
    }

    public static void giveStack(ItemStack stack, Player player) {
        if (stack.isEmpty() || player.level().isClientSide()) return;
        ItemStack remaining = stack.copy();
        player.getInventory().add(remaining);
        if (!remaining.isEmpty()) player.drop(remaining, false);
    }

    public static void resync(VestigeCap cap, Player player){
        if(!player.level().isClientSide()) {
            VPUtil.getBiomesLeft(cap.getBiomesFound(), player);
            VPUtil.getMonsterLeft(cap.getMonstersKilled(),player);
            VPUtil.getBossesLeft(cap.getBosses(),player);
            VPUtil.getMobsLeft(cap.getMobsTamed(),player);
            VPUtil.getRareItemsLeft(cap.getrareItems(),player);
            VPUtil.getOresLeft(cap.getOres(),player);
        }
    }

    public static boolean notContains(String list, String word){
        boolean notContains = true;
        if(list.isEmpty())
            return true;
        for (String element : list.split(",")) {
            if (element.equals(word)) {
                notContains = false;
                break;
            }
        }
        return notContains;
    }

    public static float dreadAbsorbtion(float number,float capAbsorb) {
        float maxCap = (float) (ConfigHandler.nightmareDpsCap.get() + 0);
        float baseAbsorb = 0.05f;
        float cap = Math.max(1,(maxCap-capAbsorb));
        float damage;
        if (number <= cap) {
            damage = number * baseAbsorb;
        } else {
            damage = baseAbsorb*100 + 10f * (float) Math.log10(number);
        }
        return damage*maxCap/(maxCap+cap*baseAbsorb*100);
    }

    public static float dpsAbsorption(LivingEntity entity, float damage) {
        if(damage < 0)
            return damage;
        float buffer = entity.getPersistentData().getFloatOr("VPDPSAbsorb", 0.0F);
        int type = entity.getPersistentData().getIntOr("VPDealType", 0);
        if(damage > buffer) {
            damage = buffer*0.75f;
        }
        entity.getPersistentData().putFloat("VPDPSAbsorb",buffer-damage);
        entity.getPersistentData().putInt("VPDealType",0);
        return damage*(1+type*2);
    }

    /** Power of the bard whose song the entity carries; songs without a stored power work at full strength. */
    public static float lyraPower(LivingEntity entity){
        float power = entity.getPersistentData().getFloatOr("VPLyraPower", 0F);
        return power > 0 ? power : 1;
    }

    public static boolean hasLyra(LivingEntity entity, int number){
        return entity.getPersistentData().getLongOr("VPLyra"+number, 0L) > System.currentTimeMillis();
    }

    public static List<Item> fishList = new ArrayList<>();
    private static final Map<Identifier, List<Item>> biomeFishMap = new HashMap<>();
    private static boolean fishItemsInitialized;

    public static void initFishItems(){
        fishItemsInitialized = true;
        fishList.clear();
        biomeFishMap.clear();
        for (Item item : items) {
            if (isBlackListed(item)) continue;
            for (String part : ConfigHandler.fishObjects.get().split(",")) {
                String filter = part.trim();
                if (!filter.isEmpty() && (item.getDescriptionId().contains(filter)
                        || BuiltInRegistries.ITEM.getKey(item).toString().contains(filter))) {
                    fishList.add(item);
                    break;
                }
            }
        }
        fishList.sort(java.util.Comparator.comparing(item -> BuiltInRegistries.ITEM.getKey(item).toString()));
    }

    public static boolean isBlackListed(Item item){
        if (item instanceof Vestige || item instanceof com.pyding.vp.item.FrozenItem) return true;
        for (String part : ConfigHandler.fishingBlacklist.get().split(",")) {
            String filter = part.trim();
            if (!filter.isEmpty() && (item.getDescriptionId().contains(filter)
                    || BuiltInRegistries.ITEM.getKey(item).toString().contains(filter))) return true;
        }
        return false;
    }

    public static void initFishDrops(List<Identifier> biomes) {
        biomeFishMap.clear();
        if (biomes.isEmpty() || fishList.isEmpty()) return;
        Random random = new Random();
        List<Identifier> sortedBiomes = new ArrayList<>(biomes);
        sortedBiomes.sort(java.util.Comparator.comparing(Identifier::toString));
        for (Identifier biome : sortedBiomes) biomeFishMap.put(biome, new ArrayList<>());
        for (int index = 0; index < fishList.size(); index++) {
            Identifier biome = sortedBiomes.get(index % sortedBiomes.size());
            biomeFishMap.get(biome).add(fishList.get(index));
        }
        for (Identifier biome : sortedBiomes) {
            List<Item> drops = biomeFishMap.get(biome);
            while (drops.size() < 8) {
                drops.add(fishList.get(random.nextInt(fishList.size())));
            }
        }
    }

    public static ItemStack getFishDrop(Player player){
        if (!(player.level() instanceof ServerLevel)) return ItemStack.EMPTY;
        initFishMap();
        List<Item> pool = biomeFishMap.get(getCurrentBiome(player));
        if (pool == null || pool.isEmpty()) return ItemStack.EMPTY;
        double rareChance = Math.max(0.0D, Math.min(1.0D,
                getChance(ConfigHandler.rareFishingDropChance.get(), player)));
        double total = 0.0D;
        int eligibleCount = 0;
        boolean hasOrdinaryDrop = false;
        for (Item candidate : pool) {
            if (isBlackListed(candidate)) continue;
            eligibleCount++;
            if (!(candidate instanceof PinkyPearl) && !isRare(new ItemStack(candidate))) {
                hasOrdinaryDrop = true;
                total += 1.0D;
            } else {
                total += candidate instanceof PinkyPearl ? rareChance / 10.0D : rareChance;
            }
        }
        if (total <= 0.0D) return ItemStack.EMPTY;
        double selection = java.util.concurrent.ThreadLocalRandom.current().nextDouble(
                hasOrdinaryDrop ? total : eligibleCount);
        if (selection >= total) return ItemStack.EMPTY;
        Item fallback = null;
        for (Item candidate : pool) {
            if (isBlackListed(candidate)) continue;
            double weight = candidate instanceof PinkyPearl ? rareChance / 10.0D
                    : isRare(new ItemStack(candidate)) ? rareChance : 1.0D;
            if (weight <= 0.0D) continue;
            fallback = candidate;
            selection -= weight;
            if (selection < 0.0D) return new ItemStack(candidate);
        }
        return fallback == null ? ItemStack.EMPTY : new ItemStack(fallback);
    }

    public static boolean isRare(ItemStack stack){
        if(stack.getItem().getDescriptionId().equals("item.vp.hearty_pearl")
                || stack.getItem().getDescriptionId().equals("item.vp.seashell")
                ||stack.getItem().getDescriptionId().equals("item.vp.flirty_jellyfish")
                || stack.getItem().getDescriptionId().equals("item.vp.hungry_oyster_summoner")
                || stack.getItem().getDescriptionId().equals("item.vp.silly_seashell_summoner"))
            return true;
        for(String name: ConfigHandler.rareItems.get().toString().split(",")) {
            if (stack.getItem().getDescriptionId().contains(name))
                return true;
        }
        return false;
    }

    public static void initFishMap(){
        if (!fishItemsInitialized) initFishItems();
        if (biomeFishMap.isEmpty() && !fishList.isEmpty()) initFishDrops(getBiomes());
    }

    public static void printFishDrop(Player player){
        if (!fishItemsInitialized) initFishItems();
        if (biomeFishMap.isEmpty() && !fishList.isEmpty()) initFishDrops(getBiomes());
        List<Item> items = biomeFishMap.getOrDefault(getCurrentBiome(player), new ArrayList<>());
        Item item;
        Random random = new Random();
        ChatFormatting style;
        player.sendSystemMessage(Component.literal(""));
        player.sendSystemMessage(Component.literal(""));
        for(int i = 0; i < items.size();i++) {
            int numba = random.nextInt(3);
            item = items.get(i);
            if (isBlackListed(item)) continue;
            if(isRare(new ItemStack(item))) {
                style = ChatFormatting.RED;
                player.sendSystemMessage(Component.literal((i + 1) + ") ").append(Component.translatable(item.getDescriptionId())).withStyle(style).withStyle(ChatFormatting.BOLD));
            }
            else {
                if (numba == 1)
                    style = ChatFormatting.BLUE;
                else if (numba == 2)
                    style = ChatFormatting.AQUA;
                else
                    style = ChatFormatting.DARK_AQUA;
                player.sendSystemMessage(Component.literal((i + 1) + ") ").append(Component.translatable(item.getDescriptionId())).withStyle(style));
            }
        }
    }

    public static int getWaterDepth(Player player) {
        Level level = player.level();
        BlockPos playerPos = player.blockPosition();

        if(!player.isInWaterOrRain())
            return 0;

        int depth = 0;
        BlockPos checkPos = playerPos;

        while (level.getBlockState(checkPos).getBlock() == Blocks.WATER) {
            depth++;
            checkPos = checkPos.above();
        }

        return depth;
    }

    public static String filterString(String string){
        if(string.isEmpty())
            return string;
        StringBuilder builder = new StringBuilder(string);
        if(string.startsWith("["))
            builder.deleteCharAt(0);
        if(string.endsWith("]"))
            builder.deleteCharAt(builder.length() - 1);
        return builder.toString();
    }

    public static Component translateString(String string, ChatFormatting color) {
        List<String> list = new ArrayList<>(List.of(string.split(",")));
        StringBuilder translatedText = new StringBuilder();
        for (String name : list) {
            Component translatedComponent = Component.translatable(name.trim());
            String plain = translatedComponent.getString().replaceAll("§.", "");
            translatedText.append(plain).append(", ");
        }
        if (translatedText.length() > 2) {
            translatedText.setLength(translatedText.length() - 2);
        }
        return Component.literal(translatedText.toString()).withStyle(color);
    }


    public static Component filterAndTranslate(String string, ChatFormatting color){
        return translateString(filterString(string),color);
    }

    public static Component filterAndTranslate(String string){
        return translateString(filterString(string),ChatFormatting.GRAY);
    }

    public static List<String> filterList(List<String> list){
        List<String> filtered = new ArrayList<>();
        for(String element: list){
            filtered.add(element.trim());
        }
        return filtered;
    }

    public static Map<EntityType<?>,Float> zaebali = new HashMap<>();

    public static float getBaseHealth(EntityType<?> type){
        if(zaebali.isEmpty() || !zaebali.containsKey(type)){
            return 0;
        }
        return zaebali.get(type);
    }

    /** The max health without the limit of the attribute (1024 by default). */
    public static float uncappedMaxHealth(LivingEntity entity){
        var health = entity.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) return 0;
        double base = health.getBaseValue(), multiplier = 1, total = 1;
        for (AttributeModifier modifier : health.getModifiers()) {
            double amount = modifier.amount();
            switch (modifier.operation().ordinal()) {
                case 0 -> base += amount;
                case 1 -> multiplier += amount;
                default -> total *= 1 + amount;
            }
        }
        return (float) Math.min(Float.MAX_VALUE, base * multiplier * total);
    }

    public static void spawnBoss(LivingEntity entity){
        entity.getAttributes().addTransientAttributeModifiers(VPUtil.createAttributeMap(Attributes.MAX_HEALTH,(float)(ServerConfig.bossHP.get()+0), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL,"vp.boss_health"));
        entity.getAttributes().addTransientAttributeModifiers(VPUtil.createAttributeMap(Attributes.ATTACK_DAMAGE,(float)(ServerConfig.bossAttack.get()+0), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL,"vp.boss_damage"));
        entity.getAttributes().addTransientAttributeModifiers(VPUtil.createAttributeMap(Attributes.ARMOR,ServerConfig.armorCruel.get(), AttributeModifier.Operation.ADD_VALUE,"vp.boss_armor"));
        entity.getAttributes().addTransientAttributeModifiers(VPUtil.createAttributeMap(Attributes.ARMOR_TOUGHNESS,ServerConfig.armorCruel.get(), AttributeModifier.Operation.ADD_VALUE,"vp.boss_armor_toughness"));
        VPUtil.setHealth(entity,entity.getMaxHealth()); //test
        entity.getPersistentData().putFloat("VPShield", (float) (entity.getMaxHealth()*ServerConfig.shieldCruel.get()));
        entity.getPersistentData().putFloat("VPOverShield", (float) (entity.getMaxHealth()*ServerConfig.overShieldCruel.get()));
        if(VPUtil.isNightmareBoss(entity)){
            entity.getAttributes().addTransientAttributeModifiers(VPUtil.createAttributeMap(Attributes.MAX_HEALTH, 10, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL,"vp.nightmare.hp"));
            entity.getAttributes().addTransientAttributeModifiers(VPUtil.createAttributeMap(Attributes.ATTACK_DAMAGE, 10, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL,"vp.nightmare.attack"));
            entity.setHealth(entity.getMaxHealth());
            entity.getPersistentData().putFloat("VPShield", (float) (entity.getMaxHealth()*ServerConfig.shieldCruel.get()));
            entity.getPersistentData().putFloat("VPOverShield", (float) (entity.getMaxHealth()*ServerConfig.overShieldCruel.get()));
            ensureNightmareSize(entity);
        }
        entity.refreshDimensions();
    }

    public static void ensureNightmareSize(LivingEntity entity) {
        if (!isNightmareBoss(entity)) return;
        if (!entity.level().isClientSide()) {
            AttributeInstance scale = entity.getAttribute(Attributes.SCALE);
            if (scale != null && Double.compare(scale.getBaseValue(), 3.0D) != 0) scale.setBaseValue(3.0D);
            if (entity.hasGlowingTag()) entity.setGlowingTag(false);
        }
        EntityDimensions size = entity.getDimensions(entity.getPose());
        AABB box = entity.getBoundingBox();
        if (Math.abs(entity.getBbWidth() - size.width()) > 0.001F
                || Math.abs(entity.getBbHeight() - size.height()) > 0.001F
                || Math.abs(box.getXsize() - size.width()) > 0.001D
                || Math.abs(box.getYsize() - size.height()) > 0.001D
                || Math.abs(box.getZsize() - size.width()) > 0.001D) {
            entity.refreshDimensions();
        }
    }

    public static void vzlomatJopu(float value){
        final Attribute attribute = Attributes.MAX_HEALTH.value();
        if (attribute instanceof RangedAttribute ranged) {
            final VzlomJopiMixin vzlom = (VzlomJopiMixin) (Object) attribute;
            if (ranged.getMaxValue() != value)
                vzlom.vzlomatJopu(value);
        }
    }

    public static boolean isPoisonedByNightmare(Player player){
        if(player.hasEffect(MobEffects.POISON)){
            for(LivingEntity entity: getEntitiesAround(player,30,30,30,false)){
                if(isNightmareBoss(entity))
                    return true;
            }
        }
        return false;
    }

    public static void updateStats(Player player){
        List<ItemStack> list = VPUtil.getVestigeList(player);
        for(ItemStack itemStack: list){
            if(itemStack.getItem() instanceof Vestige vestige){
                vestige.init(itemStack);
                vestige.applyBonus(itemStack,player);
            }
        }
    }

    public static void nightmareDamageEvent(LivingEntity boss, Player player, LivingIncomingDamageEvent event){
        Random random = new Random();
        float attack = 300;
        if(boss.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE))
            attack += (float) boss.getAttribute(Attributes.ATTACK_DAMAGE).getValue();
        int type = boss.getPersistentData().getIntOr("VPBossType", 0);
        if(boss.getHealth() <= boss.getMaxHealth()*0.5f){
            dealParagonDamage(player,boss,event.getAmount()*0.1f,0,true);
        }
        if(type == 1){
            VPUtil.setHealDebt(player,VPUtil.getHealDebt(player) + player.getMaxHealth() * 2);
            float stack = player.getPersistentData().getFloatOr("VPIgnis", 0.0F);
            if ((player.getHealth() < player.getMaxHealth() * 0.3 || player.getMaxHealth() <= 5) && random.nextDouble() < getChance(0.2,player)) {
                deadInside(player);
                return;
            }
            player.getPersistentData().putFloat("VPIgnis",Math.min(99,stack+5));
            player.getAttributes().removeAttributeModifiers(VPUtil.createAttributeMap(Attributes.MAX_HEALTH,1, AttributeModifier.Operation.ADD_VALUE,"vp.ignis_hp"));
            player.getAttributes().removeAttributeModifiers(VPUtil.createAttributeMap(Attributes.ARMOR,1, AttributeModifier.Operation.ADD_VALUE,"vp.ignis_armor"));
            player.getAttributes().addTransientAttributeModifiers(createAttributeMap(Attributes.MAX_HEALTH,-player.getMaxHealth()*(stack/100f), AttributeModifier.Operation.ADD_VALUE,"vp.ignis_hp"));
            player.getAttributes().addTransientAttributeModifiers(createAttributeMap(Attributes.ARMOR,-player.getArmorValue()*(stack/100f), AttributeModifier.Operation.ADD_VALUE,"vp.ignis_armor"));
            player.getPersistentData().putLong("VPIgnisTime",System.currentTimeMillis()+60000);
            if(player.getHealth() > player.getMaxHealth())
                player.setHealth(player.getMaxHealth());
        }
        if(type == 2){
            player.addEffect(new MobEffectInstance(MobEffects.POISON,255,255));
            player.addEffect(new MobEffectInstance(getRandomEffect(false),255,255));
            updateStats(player);
        }
        if(type == 3){
            List<MobEffectInstance> list = getEffectsHas(player,true);
            if(!list.isEmpty()) {
                MobEffectInstance effectInstance = list.get(random.nextInt(list.size()));
                boss.addEffect(effectInstance);
                player.removeEffect(effectInstance.getEffect());
            }
        }
        if(type == 4){
            if(random.nextDouble() < getChance(0.3,player)){
                player.invulnerableTime = 0;
                float damage = attack;
                int shield = 1;
                if(player.isInWaterOrRain()) {
                    damage *= 30;
                    shield = 5;
                }
                com.pyding.vp.util.VPUtil.hurtOnServer(player, boss.damageSources().freeze(),damage);
                boss.getPersistentData().putInt("VPFreezeShield",shield);
            }
        }
        if(type == 5){
            if((!player.onGround() && !player.isInWater()) || (!boss.onGround() && !boss.isInWater()))
                dealParagonDamage(player,boss,attack*0.05f,0,true);
        }
        if(type == 6 && (getShield(player) > 0 || getOverShield(player) > 0))
            event.setAmount(event.getAmount()*8);
        double brightness = (player.level().getBrightness(LightLayer.BLOCK,boss.blockPosition())+player.level().getBrightness(LightLayer.SKY,boss.blockPosition()))/2D;
        if(type == 7){
            boolean somebodyHelp = false;
            for(LivingEntity livingEntity: getEntities(player,20,false)){
                if(livingEntity instanceof Player)
                    somebodyHelp = true;
            }
            if(!somebodyHelp)
                event.setAmount(event.getAmount()*10);
            if(brightness <=7) {
                player.invulnerableTime = 0;
                float damage = attack * 2;
                if (!somebodyHelp) {
                    damage *= 10;
                }
                com.pyding.vp.util.VPUtil.hurtOnServer(player, boss.damageSources().fellOutOfWorld(), damage);
                dealParagonDamage(player,boss,50,0,true);
            }
        }
    }

    public static void boostEntity(LivingEntity livingEntity,float amount, float shields, float overShields){
        livingEntity.getAttributes().addTransientAttributeModifiers(createAttributeMap(Attributes.MAX_HEALTH, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, "vp.boss7.1"));
        livingEntity.getAttributes().addTransientAttributeModifiers(createAttributeMap(Attributes.ARMOR, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, "vp.boss7.5"));
        livingEntity.getAttributes().addTransientAttributeModifiers(createAttributeMap(Attributes.ARMOR_TOUGHNESS, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, "vp.boss7.6"));
        livingEntity.getAttributes().addTransientAttributeModifiers(createAttributeMap(Attributes.ATTACK_DAMAGE, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, "vp.boss7.4"));
        livingEntity.getAttributes().addTransientAttributeModifiers(createAttributeMap(Attributes.MOVEMENT_SPEED, scaleDown(amount,1.25f), AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL, "vp.boss7.7"));
        livingEntity.setHealth(livingEntity.getMaxHealth());
        if(shields > 0) {
            livingEntity.getPersistentData().putFloat("VPShieldInit",shields);
            addShield(livingEntity, shields, true);
        }
        if(overShields > 0) {
            livingEntity.getPersistentData().putFloat("VPOverShield", overShields);
            livingEntity.getPersistentData().putFloat("VPOverShieldMax", overShields);
        }
        livingEntity.getPersistentData().putBoolean("VPEmpowered",true);
        syncEntity(livingEntity);
        var registry = livingEntity.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
        for (EquipmentSlot equipmentslot : EquipmentSlot.values()) {
            ItemStack stack = livingEntity.getItemBySlot(equipmentslot);
            if (!stack.isEmpty()) {
                Stream<Holder<Enchantment>> enchantmentStream = registry.listElements().map(reference -> reference);
                List<EnchantmentInstance> possible = EnchantmentHelper.selectEnchantment(livingEntity.getRandom(), stack, 30, enchantmentStream);
                for (EnchantmentInstance enchantment : possible) {
                    stack.enchant(enchantment.enchantment(), enchantment.level());
                }
            }
        }
    }

    public static void nightmareTickEvent(LivingEntity entity){
        Random random = new Random();
        float slow = 1;
        boolean rage = entity.getHealth() < entity.getMaxHealth() * 0.5;
        if(rage)
            slow = 1;
        if(entity.getHealth() < entity.getMaxHealth() * 0.15)
            slow = 0.2f;
        if(rage && entity.getPersistentData().getLongOr("VPGhost", 0L) <= System.currentTimeMillis()
                && !NightmareFlight.controlsMovement(entity) && entity.getPersistentData().getLongOr("VPTick", 0L) < System.currentTimeMillis()){
            entity.getPersistentData().putLong("VPTick",System.currentTimeMillis()+1000);
            entity.tick();
        }
        if(getOverShield(entity) > 0)
            setHealth(entity,entity.getMaxHealth());
        if(entity.tickCount > (20*60*20))
            despawn(entity);
        if (!entity.level().isClientSide() && entity instanceof Monster monster) {
            NightmareFlight.tick(monster, Math.max(1, Math.round(20 * slow)));
        }
        /*if(entity.tickCount % (2*20*slow) == 0) {
            entity.getPersistentData().putFloat("VPDreadAbsorb", Math.min((float)(ConfigHandler.nightmareDamageCap.get()+0),entity.getPersistentData().getFloat("VPDreadAbsorb")+(float)(ConfigHandler.nightmareDamageCap.get()*0.01)));
        }*/
        if (entity.getHealth() < entity.getMaxHealth() * 0.5) {
            entity.addEffect(new MobEffectInstance(MobEffects.SPEED, 255, 255));
            entity.addEffect(new MobEffectInstance(MobEffects.HASTE, 255, 255));
        }
        if(entity.tickCount % (5*20*slow) == 0)
            clearEffects(entity,false);
        if (entity.tickCount % 20 == 0) ensureNightmareSize(entity);
        float attack = (float)(100*ServerConfig.damageCruel.get());
        if(entity.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE))
            attack = (float) entity.getAttribute(Attributes.ATTACK_DAMAGE).getValue();
        int type = entity.getPersistentData().getIntOr("VPBossType", 0);
        if(entity.tickCount % 2 == 0) {
            nightmareAura(type, entity);
        }
        if(type == 1 && entity.tickCount % (20*slow) == 0){
            spawnCircleParticles(entity,60,ParticleTypes.FLAME,5,0.5);
            spawnCircleParticles(entity,30,ParticleTypes.FLAME,3,1);
            spawnCircleParticles(entity,10,ParticleTypes.FLAME,2,1.5);
        }
        if(type == 2){
            if(entity.tickCount % (40*slow) == 0) {
                int count = 0;
                for (LivingEntity livingEntity : getEntitiesAround(entity, 20, 20, 20, false)) {
                    if (livingEntity instanceof Player)
                        count++;
                }
                entity.getPersistentData().putFloat("VPAcsHeal", count * 30);
            }
            if(entity.tickCount % (5*20*slow) == 0) {
                CloudEntity cloudEntity = new CloudEntity(entity.level(), entity);
                cloudEntity.teleportTo(entity.getX(),entity.getY(),entity.getZ());
                teleportRandomly(cloudEntity,20);
                entity.level().addFreshEntity(cloudEntity);
            }
        }
        if(type == 3){
            if(entity.tickCount % (200*slow) == 0) {
                regenOverShield(entity, getOverShield(entity) * 0.1f);
                if(random.nextDouble() < 0.2){
                    spawnCircleParticles(entity,30,ParticleTypes.POOF,30,0.5);
                    for(LivingEntity livingEntity: getEntitiesAround(entity,20,20,20,false)){
                        livingEntity.invulnerableTime = 0;
                        com.pyding.vp.util.VPUtil.hurtOnServer(livingEntity, entity.damageSources().inWall(),attack*40);
                    }
                    play(entity, SoundEvents.STONE_BREAK);
                    play(entity, SoundEvents.STONE_PLACE);
                    play(entity, SoundEvents.STONE_BREAK);
                    play(entity, SoundEvents.STONE_BREAK);
                    play(entity, SoundEvents.STONE_BREAK);
                    play(entity, SoundEvents.STONE_BREAK);
                }
            }
            for(LivingEntity livingEntity: getEntitiesAround(entity,20,20,20,false)){
                if(livingEntity instanceof Player player && player.getPersistentData().getBooleanOr("VPAttacked", false)) {
                    player.getPersistentData().putBoolean("VPAttacked", false);
                    player.invulnerableTime = 0;
                    com.pyding.vp.util.VPUtil.hurtOnServer(player, randomizeDamageType(player),random.nextInt(Integer.MAX_VALUE));
                    entity.getPersistentData().putLong("VPDef",System.currentTimeMillis()+10000);
                }
            }
            if((entity.tickCount % (200*slow) == 0 && entity.getPersistentData().getLongOr("VPDef", 0L) == 0))
                entity.getPersistentData().putLong("VPDef",System.currentTimeMillis());
        }
        if(type == 4){
            if(entity.getPersistentData().getIntOr("VPFreezeShield", 0) > 0)
                spawnSphere(entity,ParticleTypes.SNOWFLAKE,20,3,0);
            if(entity.tickCount % (50*slow) == 0 && random.nextDouble() < 0.3){
                entity.getPersistentData().putLong("VPBlizzard",System.currentTimeMillis()+10000);
            }
        }
        if(type == 5){
            double x = 5;
            double y = 5;
            double z = 5;
            for(Entity element: entity.level().getEntitiesOfClass(Projectile.class, new AABB(entity.getX()+x,entity.getY()+y,entity.getZ()+z,entity.getX()-x,entity.getY()-y,entity.getZ()-z))){
                if(element instanceof Projectile projectile && projectile.getOwner() != entity && !(element instanceof BlackHole) && !(element instanceof VortexEntity) && !(element instanceof CloudEntity)){
                    projectile.setDeltaMovement(projectile.getDeltaMovement().reverse());
                    projectile.setOwner(entity);
                }
            }
        }
        if(type == 6){
            if(entity.tickCount % (3*20*slow) == 0)
                regenOverShield(entity,getOverShield(entity)*0.05f);
            for(LivingEntity livingEntity: getEntitiesAround(entity,5,5,5,false)) {
                if (livingEntity instanceof Player player && !player.isCreative()) {
                    player.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE,255,255));
                    player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,255,255));
                    player.getPersistentData().putLong("VPForbidden",System.currentTimeMillis()+1000);
                }
            }
        }
        if(type == 7){
            int amount = 0;
            for(LivingEntity livingEntity: getEntitiesAround(entity,40,40,40,false)){
                if(livingEntity.getPersistentData().getBooleanOr("VPSummoned", false))
                    amount++;
            }
            if(entity instanceof Monster boss && boss.getTarget() != null && boss.getTarget().getPersistentData().getBooleanOr("VPSummoned", false)) {
                boss.setTarget(null);
                Player player = boss.level().getNearestPlayer(boss,40);
                if(player != null){
                    boss.setTarget(player);
                }
            }
            float shield = 3000;
            float overShield = 1000;
            if(entity.tickCount % (30*20*slow) == 0 && amount < 20) {
                Level level = entity.level();
                for (int i = 0; i < random.nextInt(15)+5; i++) {
                    Entity monster = getRandomMonster().create(level, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
                    if (monster instanceof LivingEntity livingEntity) {
                        int count = 0;
                        while((isBoss(livingEntity) || livingEntity instanceof HunterKiller) && count < 100){
                            count++;
                            monster = getRandomMonster().create(level, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
                            if(monster instanceof LivingEntity livingEntity1)
                                livingEntity = livingEntity1;
                        }
                        if(count >= 100)
                            continue;
                        livingEntity.teleportTo(entity.getX(), entity.getY(), entity.getZ());
                        teleportRandomly(livingEntity, 10);
                        livingEntity.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100000, 255));
                        boostEntity(livingEntity,10,shield,overShield);
                        livingEntity.getPersistentData().putBoolean("VPSummoned", true);
                        livingEntity.setHealth(livingEntity.getMaxHealth());
                        level.addFreshEntity(livingEntity);
                    }
                }
            }
            if(entity.tickCount % (10*20*slow) == 0) {
                for(LivingEntity livingEntity: getEntitiesAround(entity,20,20,20,false)){
                    if(livingEntity.getPersistentData().getBooleanOr("VPSummoned", false)){
                        livingEntity.heal(livingEntity.getMaxHealth()*0.1f);
                        livingEntity.getPersistentData().putFloat("VPShieldInit", getShield(livingEntity)+shield);
                        addShield(livingEntity,shield,false);
                        regenOverShield(livingEntity,overShield);
                        if(livingEntity instanceof Monster monster && entity instanceof Monster boss && boss.getTarget() != null)
                            monster.setTarget(boss.getTarget());
                    }
                }
            }
        }
        BlockPos pos = randomPos(entity,20);
        boolean lift = false;
        BlockPos position = randomPos(entity,15);
        ServerLevel serverLevel = null;
        List<LivingEntity> lightList = new ArrayList<>();
        for(LivingEntity livingEntity: getEntitiesAround(entity,30,30,30,false)){
            if(livingEntity instanceof Player player && !player.isCreative()) {
                double x = player.getX();
                double y = player.getY();
                double z = player.getZ();
                if(type == 1 && entity.tickCount % (4*20*slow) == 0){
                    player.setRemainingFireTicks(entity.getRemainingFireTicks()+10000);
                    com.pyding.vp.util.VPUtil.hurtOnServer(player, entity.damageSources().lava(),attack*0.6f);
                }
                if(type == 2 && (entity.tickCount % (10*20*slow)) == 0){
                    spawnParticle(player,ParticleTypes.CLOUD,x,y,z,0,0,0);
                }
                if(type == 4){
                    player.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE,255,255));
                    player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS,255,255));
                    player.setIsInPowderSnow(true);
                    player.setTicksFrozen(player.getTicksRequiredToFreeze());
                    if(entity.tickCount % (40*slow) == 0 && random.nextInt(3) == 2)
                        play(player,SoundEvents.SNOW_GOLEM_HURT);
                    if(entity.getPersistentData().getLongOr("VPBlizzard", 0L) > System.currentTimeMillis() && entity.tickCount % 20 == 0){
                        player.invulnerableTime = 0;
                        com.pyding.vp.util.VPUtil.hurtOnServer(player, entity.damageSources().freeze(),attack*10);
                        player.getPersistentData().putLong("VPForbidden",System.currentTimeMillis()+1000);
                    }
                }
                if(entity.tickCount % (2*20*slow) == 0 && type == 5){
                    if(random.nextDouble() < 0.5) {
                        if(!player.isCreative() && player.getAbilities().flying) {
                            clearEffects(player,true);
                            if(random.nextDouble() < 0.5)
                                play(player,SoundRegistry.WIND1.get());
                            else play(player,SoundRegistry.WIND2.get());
                            player.getAbilities().mayfly = false;
                            player.getAbilities().flying = false;
                            player.onUpdateAbilities();
                            if (player instanceof ServerPlayer serverPlayer)
                                PacketHandler.sendToClient(new PlayerFlyPacket(2), serverPlayer);
                            player.invulnerableTime = 0;
                            com.pyding.vp.util.VPUtil.hurtOnServer(player, entity.damageSources().fall(), attack * 8);
                        }
                    } else {
                        if(pos != null) {
                            clearEffects(player,true);
                            play(player,SoundRegistry.WIND3.get());
                            suckToPos(player, pos, 10);
                        }
                    }
                    if(random.nextDouble() < 0.3){
                        if(random.nextDouble() < 0.5)
                            play(player,SoundRegistry.WIND1.get());
                        else play(player,SoundRegistry.WIND2.get());
                        liftEntity(player,8);
                        lift = true;
                    }
                }
                if(entity.tickCount % (1*20*slow) == 0 && type == 6){
                    if(position != null && livingEntity.distanceToSqr(position.getCenter()) <= 5){
                        lightList.add(livingEntity);
                    }
                    entity.getPersistentData().putLong("VPBossL",System.currentTimeMillis()+random.nextInt(10)*1000);
                    if(player.level() instanceof ServerLevel serverLevel1) {
                        serverLevel = serverLevel1;
                        if(random.nextDouble() < 0.2){
                            lightList.add(livingEntity);
                            spawnLightning(serverLevel, livingEntity.getX(), livingEntity.getY(), livingEntity.getZ());
                        }
                    }
                }
                if(entity.tickCount % (10*20*slow) == 0 && random.nextDouble() < 0.5 && type == 6){
                    entity.teleportTo(player.getX(),player.getY(),player.getZ());
                }
                if(entity.getPersistentData().getLongOr("VPBlizzard", 0L) > System.currentTimeMillis() && entity.tickCount % 20 == 0){
                    spawnSphere(player,ParticleTypes.SNOWFLAKE,20,4,2);
                    spawnSphere(player,ParticleTypes.SNOWFLAKE,20,2,1);
                    play(entity,SoundEvents.POWDER_SNOW_HIT);
                }
            }
            if(entity.tickCount % (2*slow) == 0 && entity.getPersistentData().getLongOr("VPBossL", 0L) > System.currentTimeMillis() && serverLevel != null){
                if(position != null)
                    spawnLightning(serverLevel, position.getX(), position.getY(), position.getZ());
                if(!lightList.isEmpty()){
                    for(LivingEntity living: lightList){
                        if(living == entity)
                            continue;
                        living.invulnerableTime = 0;
                        com.pyding.vp.util.VPUtil.hurtOnServer(living, entity.damageSources().lightningBolt(),attack*0.5f);
                        stealShields(living,entity,15,true);
                    }
                    entity.getPersistentData().putFloat("VPAcsHeal",entity.getPersistentData().getFloatOr("VPAcsHeal", 0.0F)+lightList.size());
                }
            }
            if(lift)
                liftEntity(entity,8);
        }
    }

    public static void spawnCircleParticles(Entity entity, int particleCount, SimpleParticleType type, double radius,double height) {
        List<ServerPlayer> viewers = particleViewers(entity, 30);
        if (viewers.isEmpty()) return;
        int particleId = VPUtilParticles.getParticleId(type);
        Vec3 entityPosition = entity.position();
        Random random = new Random();
        for (int i = 0; i < particleCount; i++) {
            double angle = 2 * Math.PI * random.nextDouble();
            double xOffset = Math.cos(angle) * radius;
            double zOffset = Math.sin(angle) * radius;

            double x = entityPosition.x + xOffset;
            double y = entityPosition.y + height;
            double z = entityPosition.z + zOffset;
            double numba = random.nextDouble();
            double velocityX = xOffset * 0.1;
            double velocityY = numba * 0.1;
            double velocityZ = zOffset * 0.1;

            sendParticle(viewers, particleId, x, y, z, velocityX, velocityY, velocityZ);
        }
    }

    public static void spawnAura(Entity entity, int particleCount, SimpleParticleType type, double radius) {
        List<ServerPlayer> viewers = particleViewers(entity, 30);
        if (viewers.isEmpty()) return;
        int particleId = VPUtilParticles.getParticleId(type);
        Vec3 entityPosition = entity.position();
        Random random = new Random();
        double speed = 1;
        if (type == ParticleTypes.ELECTRIC_SPARK || type == ParticleTypes.MYCELIUM) {
            speed = 4;
            particleCount *= 2;
        }
        radius += entity.getBbWidth();
        for (int i = 0; i < particleCount; i++) {
            double angle = 2 * Math.PI * random.nextDouble();
            double xOffset = Math.cos(angle) * radius;
            double zOffset = Math.sin(angle) * radius;
            double x = entityPosition.x + xOffset;
            double y = entityPosition.y + 0.5;
            double z = entityPosition.z + zOffset;
            if (type == ParticleTypes.DRIPPING_OBSIDIAN_TEAR)
                y += 6;
            double numba = random.nextDouble()*speed;
            double velocityX = xOffset * 0.01;
            double velocityY = numba * 0.1;
            double velocityZ = zOffset * 0.01;

            sendParticle(viewers, particleId, x, y, z, velocityX*numba, velocityY+1, velocityZ*numba);
        }
    }

    public static void spawnSphere(Entity entity,ParticleOptions type, int count, float radius, float speed) {
        if (entity.level().isClientSide() || count <= 0) return;
        List<ServerPlayer> viewers = particleViewers(entity, 30);
        if (viewers.isEmpty()) return;
        int particleId = VPUtilParticles.getParticleId(type);
        Vec3 entityPos = entity.position();
        var random = entity.level().getRandom();
        for (int i = 0; i < count; i++) {
            double theta = 2 * Math.PI * random.nextDouble();
            double phi = Math.acos(2 * random.nextDouble() - 1);

            double xOffset = radius * Math.sin(phi) * Math.cos(theta);
            double yOffset = radius * Math.sin(phi) * Math.sin(theta);
            double zOffset = radius * Math.cos(phi);

            double xSpeed = xOffset * speed;
            double ySpeed = yOffset * speed;
            double zSpeed = zOffset * speed;
            ParticlePacket packet = new ParticlePacket(particleId,entityPos.x + xOffset,
                    entityPos.y + yOffset + entity.getBbHeight() / 2,
                    entityPos.z + zOffset,
                    xSpeed,
                    ySpeed,
                    zSpeed);
            for (ServerPlayer viewer : viewers) PacketHandler.sendToClient(packet, viewer);
        }
    }

    public static void nightmareAura(int type, LivingEntity entity){
        SimpleParticleType particleType = null;
        Random random = new Random();
        double radius = 2;
        switch (type){
            case 1: {
                particleType = ParticleTypes.FLAME;
                break;
            }
            case 2:{
                particleType = ParticleTypes.GLOW_SQUID_INK;
                break;
            }
            case 3:{
                particleType = ParticleTypes.ENCHANT;
                break;
            }
            case 4:{
                particleType = ParticleTypes.SNOWFLAKE;
                break;
            }
            case 5:{
                particleType = ParticleTypes.CLOUD;
                break;
            }
            case 6:{
                particleType = ParticleTypes.ELECTRIC_SPARK;
                break;
            }
            case 7:{
                if(random.nextDouble() < 0.5)
                    particleType = ParticleTypes.SOUL_FIRE_FLAME;
                else particleType = ParticleTypes.SOUL;
                break;
            }
        }
        spawnAura(entity,30,particleType,radius);
    }

    public static void setLuck(Player player){
        int luck = getCap(player).getPearls();
        if(hasVestige(ModItems.CHAOS.get(),player))
            luck += 7;
        player.getPersistentData().putInt("VPPearlsLuck",luck);
    }

    public static int getLuck(Player player){
        return player.getPersistentData().getIntOr("VPPearlsLuck", 0);
    }

    public static double getChance(double chance,Player player){
        double multiplier = 1.2d;
        double newChance = chance + Math.log1p(getLuck(player)*multiplier / 100.0) * (1 - chance);
        if(chance >= 100)
            newChance = chance;
        return Math.min(newChance, chance * 3);
    }

    public static void spawnGuardianParticle(LivingEntity livingEntity,LivingEntity target){
        double d5 = 0.5;
        double d0 = target.getX() - livingEntity.getX();
        double d1 = target.getY(0.5D) - livingEntity.getEyeY();
        double d2 = target.getZ() - livingEntity.getZ();
        double d3 = Math.sqrt(d0 * d0 + d1 * d1 + d2 * d2);
        d0 /= d3;
        d1 /= d3;
        d2 /= d3;
        double d4 = livingEntity.getRandom().nextDouble();

        while(d4 < d3) {
            d4 += 1.8D - d5 + livingEntity.getRandom().nextDouble() * (1.7D - d5);
            livingEntity.level().addParticle(ParticleTypes.BUBBLE, livingEntity.getX() + d0 * d4, livingEntity.getEyeY() + d1 * d4, livingEntity.getZ() + d2 * d4, 0.0D, 0.0D, 0.0D);
        }
    }

    public static boolean isHalloween() {
        LocalDate today = LocalDate.now();
        return today.getMonthValue() == 10 && today.getDayOfMonth() == 31;
    }

    public static boolean isEmpoweredMob(LivingEntity livingEntity){
        return (livingEntity.getPersistentData().getBooleanOr("VPEmpowered", false));
    }

    public static boolean curseVestige(ItemStack stack, int curse,Player player){
        if(VPUtil.getNbtI(stack, "VPCursed") <= 0){
            if(Math.random() < 0.05) {
                curse = 6;
                Vestige.increaseStars(stack,player);
            }
            VPUtil.setNbt(stack,"VPCursed",curse);
            return true;
        }
        return false;
    }

    public static int getVestigeCurse(ItemStack stack){
        return VPUtil.getNbtI(stack, "VPCursed");
    }

    public static boolean isEnchantable(ItemStack stack){
        if(isArmor(stack) || isTieredTool(stack) || stack.getItem() instanceof BowItem){
            return true;
        }
        return false;
    }

    public static void dropStack(ItemStack stack,LivingEntity livingEntity){
        ItemEntity itemEntity = new ItemEntity(livingEntity.level(), livingEntity.getX(), livingEntity.getY(), livingEntity.getZ(), stack);
        livingEntity.level().addFreshEntity(itemEntity);
        SoundEvent sound = null;
        SimpleParticleType particle = null;
        if(stack.getItem() instanceof CorruptFragment) {
            sound = SoundRegistry.DROP_CORRUPT1.get();
            particle = ParticleTypes.CRIMSON_SPORE;
        }
        else if(stack.getItem() instanceof CorruptItem) {
            sound = SoundRegistry.DROP_CORRUPT2.get();
            particle = ParticleTypes.FLAME;
        }
        else if(stack.getItem() instanceof ChaosOrb) {
            sound = SoundRegistry.DROP_CHAOS.get();
            particle = ParticleTypes.WAX_ON;
        }
        else if(stack.getItem() instanceof CelestialMirror) {
            sound = SoundRegistry.DROP_MIRROR.get();
            particle = ParticleTypes.GLOW_SQUID_INK;
        }
        if(sound != null){
            VPUtil.play(livingEntity, sound);
            VPUtil.spawnSphere(livingEntity,particle,40,2,0.1f);
        }
    }

    public static boolean hasCurse(Player player, int curse){
        List<ItemStack> list = getVestigeList(player);
        for(ItemStack stack: list){
            if(getVestigeCurse(stack) == curse)
                return true;
        }
        return false;
    }

    public static float getCurseMultiplier(Player player, int curse){
        List<ItemStack> list = getVestigeList(player);
        for(ItemStack stack: list){
            if(getVestigeCurse(stack) == curse && stack.getItem() instanceof Vestige vestige) {
                if(curse > 0) {
                    float multiplier = 0;
                    if(curse == 1) {
                        multiplier = -0.9f; //maxhp*
                        if(vestige.isStellar(stack))
                            multiplier = -0.75f;
                        if(vestige.isDoubleStellar(stack))
                            multiplier = -0.45f;
                        if(vestige.isTripleStellar(stack))
                            multiplier = -0.35f;
                    }
                    else if (curse == 2){
                        multiplier = 80; //bonus-
                        if(vestige.isStellar(stack))
                            multiplier = 65;
                        if(vestige.isDoubleStellar(stack))
                            multiplier = 50;
                        if(vestige.isTripleStellar(stack))
                            multiplier = 40;
                    }
                    else if(curse == 3){
                        multiplier = 0.01f; //shields-shields*s
                        if(vestige.isStellar(stack))
                            multiplier = 0.005f;
                        if(vestige.isDoubleStellar(stack))
                            multiplier = 0.001f;
                        if(vestige.isTripleStellar(stack))
                            multiplier = 0.0001f;
                    }
                    else if(curse == 4){
                        multiplier = 1.4f; //damage*
                        if(vestige.isStellar(stack))
                            multiplier = 1.7f;
                        if(vestige.isDoubleStellar(stack))
                            multiplier = 2.1f;
                        if(vestige.isTripleStellar(stack))
                            multiplier = 2.6f;
                    }
                    else if(curse == 5){
                        multiplier = 1.5f;  //enemy shields - your add shield*
                        if(vestige.isStellar(stack))
                            multiplier = 2.25f;
                        if(vestige.isDoubleStellar(stack))
                            multiplier = 3.5f;
                        if(vestige.isTripleStellar(stack))
                            multiplier = 4.5f;
                    }
                    else if(curse == 6) {
                        multiplier = 0.6f;
                        if (vestige.isDoubleStellar(stack))
                            multiplier = 0.5f;
                        if (vestige.isTripleStellar(stack))
                            multiplier = 0.4f;
                    }
                    return multiplier;
                }
            }
        }
        return 0;
    }

    public static int scaleDown(int number, int cap) {
        if (number <= cap) {
            return number;
        }
        double scaled = cap + Math.log((number - cap) + 1);
        return (int) Math.round(scaled);
    }

    public static float scaleDown(float number, float cap) {
        if (number <= cap) {
            return number;
        }
        return (float) (cap + Math.log((number - cap) + 1));
    }

    public static double scaleDown(double number, double cap) {
        if (number <= cap) {
            return number;
        }
        return cap + Math.log((number - cap) + 1);
    }


    public static void bindEntity(LivingEntity entity, long time){
        antiTp(entity,time);
        if(entity instanceof Player player){
            VestigeCap cap = getCap(player);
            cap.setBindTime(System.currentTimeMillis() + time);
            cap.setBindX(entity.getX());
            cap.setBindY(entity.getY());
            cap.setBindZ(entity.getZ());
        } else {
            entity.getPersistentData().putDouble("VPDevourerX", entity.getX());
            entity.getPersistentData().putDouble("VPDevourerY", entity.getY());
            entity.getPersistentData().putDouble("VPDevourerZ", entity.getZ());
        }
        entity.addEffect(new MobEffectInstance(VPEffects.BOUND, (int) (time/1000*20)));
        entity.addEffect(new MobEffectInstance(VPEffects.ANTI_TELEPORT, (int) (time/1000*20)));
    }

    public static void antiTp(LivingEntity entity, long time){
        if(time == -1){
            entity.getPersistentData().putLong("VPAntiTP", 0);
            if(entity instanceof ServerPlayer serverPlayer){
                getCap(serverPlayer).setAntiTp(0);
                PacketHandler.sendToClient(new PlayerFlyPacket(11),serverPlayer);
            }
            return;
        }
        entity.getPersistentData().putLong("VPAntiTP", System.currentTimeMillis() + time);
        syncEntity(entity);
        if(entity instanceof Player player){
            getCap(player).setAntiTp(System.currentTimeMillis() + time);
        }
    }

    public static void antiResurrect(LivingEntity entity, long time){
        if(time == -1){
            entity.getPersistentData().putLong("VPDeath", 0);
            if(entity instanceof ServerPlayer serverPlayer){
                PacketHandler.sendToClient(new PlayerFlyPacket(10),serverPlayer);
            }
            return;
        }
        entity.getPersistentData().putLong("VPDeath", System.currentTimeMillis()+time);
        syncEntity(entity);
    }

    public static boolean canResurrect(Entity entity){
        return entity.getPersistentData().getLongOr("VPDeath", 0L) < System.currentTimeMillis();
    }

    public static boolean canTeleport(Entity entity){
        if(entity.getPersistentData().getLongOr("VPAntiTP", 0L) > System.currentTimeMillis() || VPUtil.isEvent(entity)) {
            return false;
        }
        AtomicBoolean teleport = new AtomicBoolean(true);
        if(entity instanceof Player player){
            if(getCap(player).getAntiTp() > System.currentTimeMillis()) {
                teleport.set(false);
            }
        }
        return teleport.get();
    }

    public static void bindTick(LivingEntity livingEntity){
        if(livingEntity instanceof Player player){
            VestigeCap cap = getCap(player);
            if(cap.getBindTime() > System.currentTimeMillis()) {
                BlockPos pos = new BlockPos((int) cap.getBindX(),(int)cap.getBindY(),(int)cap.getBindZ());
                VPUtil.suckToPos(player,pos,1);
                if(player instanceof ServerPlayer serverPlayer)
                    PacketHandler.sendToClient(new PlayerFlyPacket(301),serverPlayer);
            }
        } else if(livingEntity.getPersistentData().getDoubleOr("VPDevourerX", 0.0D) != 0){
            if(livingEntity.getPersistentData().getLongOr("VPAntiTP", 0L) < System.currentTimeMillis()){
                livingEntity.getPersistentData().putDouble("VPDevourerX", 0);
                livingEntity.getPersistentData().putDouble("VPDevourerY", 0);
                livingEntity.getPersistentData().putDouble("VPDevourerZ", 0);
                return;
            }
            BlockPos pos = new BlockPos((int) livingEntity.getPersistentData().getDoubleOr("VPDevourerX", 0.0D),(int)livingEntity.getPersistentData().getDoubleOr("VPDevourerY", 0.0D),(int)livingEntity.getPersistentData().getDoubleOr("VPDevourerZ", 0.0D));
            VPUtil.suckToPos(livingEntity,pos,1);
        }
    }

    public static String addMysteryLoot(String base, String id, String rarity) {
        int index = rarityToIndex(rarity);
        String[] segments = base.split(">");
        if (segments.length != 4) {
            throw new IllegalArgumentException("Invalid base string format");
        }
        String[] parts = segments[index].split("<", 2);
        if (parts.length != 2) {
            throw new IllegalArgumentException("Invalid segment format at index " + index);
        }
        String chance = parts[0];
        String dropList = parts[1].trim();
        String[] drops = dropList.split(",");
        for (String drop : drops) {
            if (drop.trim().equals(id)) {
                return base;
            }
        }
        if (dropList.isEmpty()) {
            dropList = id;
        } else {
            dropList = dropList + "," + id;
        }
        segments[index] = chance + "<" + dropList;
        StringBuilder sb = new StringBuilder();
        for (String seg : segments) {
            sb.append(seg).append(">");
        }
        return sb.toString();
    }

    public static String removeMysteryLoot(String base, String id, String rarity) {
        int index = rarityToIndex(rarity);
        String[] segments = base.split(">");
        if (segments.length != 4) {
            throw new IllegalArgumentException("Invalid base string format ");
        }
        String[] parts = segments[index].split("<", 2);
        if (parts.length != 2) {
            throw new IllegalArgumentException("Invalid segment format at index " + index);
        }
        String chance = parts[0];
        String dropList = parts[1].trim();
        String[] drops = dropList.split(",");
        StringBuilder newDropList = new StringBuilder();
        for (String drop : drops) {
            String trimmed = drop.trim();
            if (!trimmed.equals(id)) {
                if (newDropList.length() > 0) {
                    newDropList.append(",");
                }
                newDropList.append(trimmed);
            }
        }
        segments[index] = chance + "<" + newDropList.toString();
        StringBuilder sb = new StringBuilder();
        for (String seg : segments) {
            sb.append(seg).append(">");
        }
        return sb.toString();
    }

    private static int rarityToIndex(String rarity) {
        switch (rarity.toLowerCase()) {
            case "common": return 0;
            case "rare": return 1;
            case "mythic": return 2;
            case "legendary": return 3;
            default: throw new IllegalArgumentException("Unknown rarity: " + rarity);
        }
    }

    public static boolean strictOptimization(){
        return ConfigHandler.strictOptimization.get();
    }

    public static HashMap<UUID,String> osMap = new HashMap<>();

    public static String getOs(Player player){
        if(osMap.get(player.getUUID()) == null)
            return "windows";
        return osMap.get(player.getUUID());
    }

    public static void giveNightmareDrop(LivingEntity entity, Player player){
        if(entity.getPersistentData().getBooleanOr("VPNDrop", false))
            return;
        entity.getPersistentData().putBoolean("VPNDrop",true);
        Random random = new Random();
        for(LivingEntity livingEntity: VPUtil.getEntitiesAround(entity,20,20,20,false)){
            if(livingEntity instanceof Player killer){
                int min = ConfigHandler.nightmareLootMin.get();
                int max = ConfigHandler.nightmareLoot.get();
                int amount = random.nextInt(Math.max(1,max-min))+min;
                for(int i = 0;i < amount;i++) {
                    VPUtil.dropEntityLoot(entity, killer,false);
                }
                min = ConfigHandler.nightmareFragsMin.get();
                max = ConfigHandler.nightmareFrags.get();
                amount = random.nextInt(Math.max(1,max-min))+min;
                VPUtil.giveStack(new ItemStack(ModItems.STELLAR.get(),amount),killer);
                if(random.nextDouble() < VPUtil.getChance(ConfigHandler.nightmareRefresherChance.get(),player))
                    VPUtil.giveStack(new ItemStack(ModItems.REFRESHER.get()),killer);
                if(random.nextDouble() < VPUtil.getChance(ConfigHandler.nightmareBoxChance.get(),player)) {
                    min = ConfigHandler.nightmareBoxesMin.get();
                    max = ConfigHandler.nightmareBoxes.get();
                    VPUtil.giveStack(new ItemStack(ModItems.BOX_EGGS.get(),random.nextInt(Math.max(1,max-min))+min),killer);
                    VPUtil.giveStack(new ItemStack(ModItems.BOX.get(),random.nextInt(Math.max(1,max-min))+min),killer);
                    VPUtil.giveStack(new ItemStack(ModItems.BOX_SAPLINGS.get(),random.nextInt(Math.max(1,max-min))+min),killer);
                }
                VPUtil.giveStack(new ItemStack(ModItems.NIGHTMARESHARD.get()),killer);
                            }
                        }
        getCap(player).addNightmareChallenge(entity.getPersistentData().getIntOr("VPBossType", 0),player);
    }

    public static final java.util.concurrent.ConcurrentMap<UUID, Long> roflan = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.concurrent.atomic.AtomicLong NEXT_ROFLAN_CLEANUP = new java.util.concurrent.atomic.AtomicLong();

    public static void setRoflanEbalo(LivingEntity entity, long time){
        if(entity == null)
            return;
        if(time == -1){
            removeRoflan(entity);
            return;
        }
        if(entity instanceof ServerPlayer serverPlayer){
            PacketHandler.sendToClient(new PlayerFlyPacket(12),serverPlayer);
        }
        roflan.put(entity.getUUID(),time);
    }

    public static boolean isRoflanEbalo(LivingEntity entity){
        if (entity == null) return false;
        long now = System.currentTimeMillis();
        long nextCleanup = NEXT_ROFLAN_CLEANUP.get();
        if (roflan.size() > 20 && now >= nextCleanup
                && NEXT_ROFLAN_CLEANUP.compareAndSet(nextCleanup, now + 1000)) {
            roflan.entrySet().removeIf(entry -> entry.getValue() <= now);
        }
        Long expiry = roflan.get(entity.getUUID());
        if (expiry == null) return false;
        if (expiry > now) return true;
        roflan.remove(entity.getUUID(), expiry);
        return false;
    }

    public static void removeRoflan(LivingEntity entity){
        roflan.remove(entity.getUUID());
        if(entity instanceof ServerPlayer serverPlayer){
            PacketHandler.sendToClient(new PlayerFlyPacket(9),serverPlayer);
        }
    }
    public static void removeRoflan(UUID uuid){
        roflan.remove(uuid);
    }

    public static int getSoulIntegrity(LivingEntity entity){
        if(entity instanceof Player player){
            return getCap(player).getSoulIntegrity();
        } else return entity.getPersistentData().getIntOr("VPSoulIntegrity", 0);
    }

    public static int getMaxSoulIntegrity(LivingEntity entity){
        if(!isBoss(entity) && !(entity instanceof Player))
            return 100;
        int maxSoul = 100;
        maxSoul += (int) (Math.log10(entity.getMaxHealth())*100);
        if(isBoss(entity)) {
            maxSoul *= 2;
            if (isNightmareBoss(entity))
                maxSoul *= 4;
        }
        else if(entity instanceof Player player){
            maxSoul += (int) (getCap(player).getAdvancements()*0.1);
            maxSoul += getCap(player).getAllLore().split(",").length*25;
            if(hasStellarVestige(ModItems.SOULBLIGHTER.get(),player)){
                ItemStack stack = getVestigeStack(SoulBlighter.class,player);
                if(stack != null && stack.get(net.minecraft.core.component.DataComponents.ENTITY_DATA) != null)
                    maxSoul += (int)Math.log10((VPUtil.getNbtF(stack, "VPMaxHealth"))*100);
            }
            maxSoul *= 4;
            if(hasStellarVestige(ModItems.NIGHTMARE_DEVOURER.get(),player)){
                boolean soulVestige = hasVestige(ModItems.BOOK.get(),player) || hasVestige(ModItems.DEVOURER.get(),player) || hasVestige(ModItems.SOULBLIGHTER.get(),player);
                maxSoul = Math.round(maxSoul * (soulVestige ? 1.8F : 1.4F));
            }
        }
        return maxSoul;
    }

    public static void modifySoulIntegrity(LivingEntity entity, int number){
        if(entity instanceof Player player){
            VestigeCap cap = getCap(player);
            cap.setSoulIntegrity(Math.min(getMaxSoulIntegrity(entity),cap.getSoulIntegrity()+number));
            cap.sync(player);
        } else {
            entity.getPersistentData().putInt("VPSoulIntegrity",Math.min(getMaxSoulIntegrity(entity),entity.getPersistentData().getIntOr("VPSoulIntegrity", 0)+number));
            if(entity.getPersistentData().getIntOr("VPSoulIntegrity", 0) <= 0)
                deadInside(entity);
            syncEntity(entity);
        }
    }

    public static void stealRadiance(Player target, Player player, float amount){
        Random random = new Random();
        List<ItemStack> list = VPUtil.getVestigeList(target);
        ItemStack stack = null;
        if (list.size() > 1) {
            if (random.nextDouble() < 0.5)
                stack = list.get(0);
            else stack = list.get(1);
        } else if(!list.isEmpty())
            stack = list.get(0);
        if(stack != null && stack.getItem() instanceof Vestige vestige){
            float radiance = vestige.getRadiance(stack);
            if(radiance > amount) {
                vestige.setRadiance(radiance - amount, stack);
                List<ItemStack> list2 = VPUtil.getVestigeList(player);
                ItemStack stack2 = null;
                if (list2.size() > 1) {
                    if (random.nextDouble() < 0.5)
                        stack2 = list2.get(0);
                    else stack2 = list2.get(1);
                } else if(!list2.isEmpty())
                    stack2 = list2.get(0);
                if(stack2 != null && stack2.getItem() instanceof Vestige vestige2){
                    vestige2.addRadiance(1,stack2,player);
                }
            } else vestige.setRadiance(0, stack);
        }
    }

    public static void modifySoulIntegrity(LivingEntity entity,Player modifier, int number){
        if(isCursed(entity))
            number = (int) (number * 1.5);
        if(entity instanceof Player player){
            if(hasVestige(ModItems.SOULBLIGHTER.get(),modifier))
                VPUtil.addRadiance(SoulBlighter.class,10,modifier);
            VestigeCap cap = getCap(player);
            cap.setSoulIntegrity(Math.min(getMaxSoulIntegrity(entity),cap.getSoulIntegrity()+number));
            if(number < 0)
                player.getPersistentData().putLong("VPSoulShow",System.currentTimeMillis()+120000);
            cap.sync(player);
            if(cap.getSoulIntegrity() <= 0)
                deadInside(player,modifier);
        } else {
            entity.getPersistentData().putInt("VPSoulIntegrity",Math.min(getMaxSoulIntegrity(entity),entity.getPersistentData().getIntOr("VPSoulIntegrity", 0)+number));
            if(entity.getPersistentData().getIntOr("VPSoulIntegrity", 0) <= 0)
                deadInside(entity,modifier);
            syncEntity(entity);
        }
    }

    public static boolean isTracking(Player player) {
        return player != null && player.getInventory() != null && player.getOffhandItem().getItem() instanceof TestItem;
    }

    public static void printTrack(String message, Player player){
        if (isTracking(player))
            player.sendSystemMessage(Component.literal("IsClient: " + player.level().isClientSide() + " " + message));
    }

    public static void setHealDebt(LivingEntity entity, float amount){
        entity.getPersistentData().putFloat("VPHealDebt",amount);
        if(entity instanceof Player player){
            if(hasVestige(ModItems.CHAOS.get(),player)) {
                ItemStack stack = getVestigeStack(Chaos.class, player);
                if (stack.getItem() instanceof Vestige vestige && vestige.isUltimateActive(stack)) {
                    for (LivingEntity livingEntity : VPUtil.getAbilityEntities(player, 30, false, 3, stack)) {
                        livingEntity.getPersistentData().putFloat("VPHealDebt", amount * 0.3f);
                    }
                }
                addRadiance(Chaos.class, 3, player);
            }
            if(hasVestige(ModItems.LYRA.get(),player) && amount <= 0) {
                addRadiance(Lyra.class, 20, player);
            }
        }
    }

    public static float getHealDebt(LivingEntity entity){
        return entity.getPersistentData().getFloatOr("VPHealDebt", 0.0F);
    }

    public static void updatePowerList(Player player) {
        VestigeCap cap = getCap(player);
        cap.getCommonChallenges();
        cap.getStellarChallenges();
    }

    public static double getPower(int challenge, Player player) {
        double max = ServerConfig.maxPower.get();
        double power;
        if (challenge == 666) power = 100D;
        else {
            VestigeCap cap = getCap(player);
            double basePower = 0;
            basePower += cap.getCommonChallenges() * ServerConfig.powerBoost.get();
            basePower += cap.getStellarChallenges() * ServerConfig.powerBoost.get() * 2;
            power = Math.min(max, basePower + ServerConfig.powerScale(challenge - 1));
        }
        if (power < max && player.isCreative()) power = max;
        if (power + 15 < max && CuriosApi.getCuriosInventory(player)
                .flatMap(handler -> handler.findFirstCurio(stack -> stack.getItem() instanceof Vestige vestige
                        && vestige.vestigeNumber == challenge && Vestige.isStellar(stack))).isPresent()) power += 15;
        if(player.getPersistentData().getLongOr("VPOrchestra", 0L) > System.currentTimeMillis())
            power += 15;
        if (challenge == 27) power += 2.0 * FreezeMechanics.getFrozenItemCount(player);
        return power;
    }

    public static double scalePower(double number,int challenge, Player player){
        return number*(getPower(challenge,player)/100);
    }
    public static float scalePower(float number,int challenge, Player player){
        return (float) (number*(getPower(challenge,player)/100));
    }
    public static int scalePower(int number,int challenge, Player player){
        return (int) (number*(getPower(challenge,player)/100));
    }

    public static int getRadianceSpecial(){
        return 5;
    }

    public static int getRadianceUltimate(){
        return 10;
    }

    public static void addRadiance(Class clazz, int number, Player player){
        ItemStack stack = getVestigeStack(clazz,player);
        if(stack != null && stack.getItem() instanceof Vestige vestige){
            int used = player.getPersistentData().getIntOr("VPRadianceUsed", 0);
            if((player.getPersistentData().getLongOr("VPRadianceTime", 0L) + 100) > System.currentTimeMillis()){
                number /= 2*(used);
                player.getPersistentData().putInt("VPRadianceUsed",used+1);
            } else {
                player.getPersistentData().putLong("VPRadianceTime",System.currentTimeMillis());
                player.getPersistentData().putInt("VPRadianceUsed",1);
            }
            vestige.addRadiance(number,stack,player);
        }
    }

    public static boolean isArmor(ItemStack stack) {
        var equippable = stack.get(DataComponents.EQUIPPABLE);
        return equippable != null && equippable.slot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR
                && (stack.is(net.minecraft.tags.ItemTags.HEAD_ARMOR) || stack.is(net.minecraft.tags.ItemTags.CHEST_ARMOR) || stack.is(net.minecraft.tags.ItemTags.LEG_ARMOR) || stack.is(net.minecraft.tags.ItemTags.FOOT_ARMOR));
    }

    public static boolean isTieredTool(ItemStack stack) {
        return stack.is(net.minecraft.tags.ItemTags.SWORDS) || stack.is(net.minecraft.tags.ItemTags.PICKAXES)
                || stack.is(net.minecraft.tags.ItemTags.AXES) || stack.is(net.minecraft.tags.ItemTags.SHOVELS)
                || stack.is(net.minecraft.tags.ItemTags.HOES);
    }

    private static float tierAttackBonus(ItemStack stack) {
        String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        if (path.startsWith("netherite_")) return 4;
        if (path.startsWith("diamond_")) return 3;
        if (path.startsWith("iron_")) return 2;
        if (path.startsWith("copper_") || path.startsWith("stone_")) return 1;
        return 0;
    }

    public static List<Item> armorList = new ArrayList<>();

    public static List<Item> getArmorList() {
        if (armorList.isEmpty()) {
            for (Item item : getItems()) if (isArmor(new ItemStack(item))) armorList.add(item);
        }
        return armorList;
    }

    public static Item getRandomArmor(EquipmentSlot slot) {
        List<Item> candidates = getArmorList().stream().filter(item -> {
            var equip = new ItemStack(item).get(DataComponents.EQUIPPABLE);
            return equip != null && equip.slot() == slot;
        }).toList();
        return candidates.isEmpty() ? Items.AIR : candidates.get(java.util.concurrent.ThreadLocalRandom.current().nextInt(candidates.size()));
    }

    public static void useOrb(ItemStack stack, ItemStack orb, Player player){
        if(stack.isEmpty() || orb.isEmpty())
            return;
        if (orb.getItem() instanceof CorruptFragment) {
            var registry = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            if (isEnchantable(stack) && getCurseAmount(stack) == 0) {
                RandomSource random = player.getRandom();
                if (random.nextDouble() < getChance(0.8, player)) {
                    List<Holder<Enchantment>> regularEnchants = registry.listElements().filter(holder -> !holder.is(EnchantmentTags.CURSE)).collect(Collectors.toUnmodifiableList());
                    if (regularEnchants.isEmpty()) return;
                    Holder<Enchantment> enchantment = regularEnchants.get(random.nextInt(regularEnchants.size()));
                    int currentLvl = stack.getEnchantmentLevel(enchantment);
                    if (currentLvl >= enchantment.value().getMaxLevel()) return;
                    ItemEnchantments currentEnchants = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
                    ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(currentEnchants);
                    mutable.set(enchantment, currentLvl + 1);
                    EnchantmentHelper.setEnchantments(stack, mutable.toImmutable());
                } else {
                    List<Holder<Enchantment>> curses = registry.listElements().filter(holder -> holder.is(EnchantmentTags.CURSE)).collect(Collectors.toUnmodifiableList());
                    if (!curses.isEmpty()) {
                        Holder<Enchantment> curse = curses.get(random.nextInt(curses.size()));
                        ItemEnchantments currentEnchants = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
                        ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(currentEnchants);
                        mutable.set(curse, curse.value().getMaxLevel());
                        EnchantmentHelper.setEnchantments(stack, mutable.toImmutable());
                    }
                    getCap(player).setChallenge(7, player);
                }

                orb.shrink(1);
                player.getPersistentData().putBoolean("VPBlockHand", true);
            }
        }
        else if (orb.getItem() instanceof CorruptItem) {
            boolean isCursed = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getBooleanOr("VPCursed", false);
            if (!isCursed) {
                if (VPUtil.isEnchantable(stack)) {
                    var registry = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
                    RandomSource random = player.getRandom();
                    int modifier = 2;
                    if (VPUtil.hasVestige(ModItems.BOOK.get(), player)) modifier *= 2;
                    List<Holder<Enchantment>> allEnchants = registry.listElements().collect(Collectors.toUnmodifiableList());
                    List<Holder<Enchantment>> curses = allEnchants.stream().filter(h -> h.is(EnchantmentTags.CURSE)).toList();
                    List<Holder<Enchantment>> regular = allEnchants.stream().filter(h -> !h.is(EnchantmentTags.CURSE)).toList();
                    ItemEnchantments currentEnchants = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
                    ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(currentEnchants);
                    if (!curses.isEmpty()) {
                        Holder<Enchantment> curse = curses.get(random.nextInt(curses.size()));
                        mutable.set(curse, curse.value().getMaxLevel() * modifier);
                    }
                    getCap(player).setChallenge(7, player);
                    if (!regular.isEmpty()) {
                        for (int attempts = 0; attempts < 5; attempts++) {
                            Holder<Enchantment> enchantment = regular.get(random.nextInt(regular.size()));
                            int originalLevel = mutable.getLevel(enchantment);

                            // Устанавливаем новый уровень (Макс * модификатор + старый уровень)
                            mutable.set(enchantment, enchantment.value().getMaxLevel() * modifier + originalLevel);
                        }
                    }
                    EnchantmentHelper.setEnchantments(stack, mutable.toImmutable());
                    stack.update(DataComponents.CUSTOM_DATA, CustomData.EMPTY, data ->
                            data.update(tag -> tag.putBoolean("VPCursed", true))
                    );
                    orb.shrink(1);
                    player.getPersistentData().putBoolean("VPBlockHand", true);
                }
                if (stack.getItem() instanceof Vestige) {
                    if (VPUtil.curseVestige(stack, player.getRandom().nextInt(Vestige.maxCurses) + 1, player)) {
                        orb.shrink(1);
                    }
                }
            }
        }
        else if(orb.getItem() instanceof ChaosOrb){
            if (VPUtil.isEnchantable(stack) && !readEnchantments(stack, player.registryAccess()).isEmpty()) {
                RandomSource random = player.getRandom();
                var registry = player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
                List<Holder<Enchantment>> allEnchants = registry.listElements().collect(Collectors.toUnmodifiableList());
                List<Holder<Enchantment>> cursedList = allEnchants.stream().filter(h -> h.is(EnchantmentTags.CURSE)).toList();
                List<Holder<Enchantment>> goodEnchant = allEnchants.stream().filter(h -> !h.is(EnchantmentTags.CURSE)).toList();
                Map<Holder<Enchantment>, Integer> levels = readEnchantments(stack, player.registryAccess());
                Set<Holder<Enchantment>> keysForChaos = new HashSet<>(levels.keySet());
                for (Holder<Enchantment> enchantment : keysForChaos) {
                    if (enchantment.is(EnchantmentTags.CURSE)) continue;

                    Holder<Enchantment> randomEnchant = goodEnchant.get(random.nextInt(goodEnchant.size()));
                    int oldLvl = levels.getOrDefault(enchantment, 0);

                    if (levels.containsKey(randomEnchant) && !randomEnchant.equals(enchantment)) {
                        int newLvl = oldLvl + levels.getOrDefault(randomEnchant, 0);
                        levels.remove(enchantment);
                        levels.put(randomEnchant, newLvl);
                    } else {
                        levels.remove(enchantment);
                        levels.put(randomEnchant, oldLvl);
                    }
                }
                double negativeChance = 0.02 * (cursedList.size() + 1);
                if (random.nextDouble() < negativeChance && !levels.keySet().isEmpty()) {
                    List<Holder<Enchantment>> currentKeys = new ArrayList<>(levels.keySet());
                    Holder<Enchantment> target = currentKeys.get(random.nextInt(currentKeys.size()));
                    int original = levels.getOrDefault(target, 0);
                    if (original > 0) original *= -1;
                    levels.put(target, original);
                }
                double splitChance = 0.05;
                if (random.nextDouble() < getChance(splitChance, player) && !levels.keySet().isEmpty()) {
                    List<Holder<Enchantment>> currentKeys = new ArrayList<>(levels.keySet());
                    Holder<Enchantment> target = currentKeys.get(random.nextInt(currentKeys.size()));
                    int lvlToDistribute = levels.getOrDefault(target, 0);
                    levels.remove(target);

                    while (lvlToDistribute > 0 && !levels.keySet().isEmpty()) {
                        List<Holder<Enchantment>> remainingKeys = new ArrayList<>(levels.keySet());
                        Holder<Enchantment> distTarget = remainingKeys.get(random.nextInt(remainingKeys.size()));
                        levels.put(distTarget, levels.getOrDefault(distTarget, 0) + 1);
                        lvlToDistribute--;
                    }
                    while (lvlToDistribute < 0 && !levels.keySet().isEmpty()) {
                        List<Holder<Enchantment>> remainingKeys = new ArrayList<>(levels.keySet());
                        Holder<Enchantment> distTarget = remainingKeys.get(random.nextInt(remainingKeys.size()));
                        levels.put(distTarget, levels.getOrDefault(distTarget, 0) - 1);
                        lvlToDistribute++;
                    }
                }
                double bookChance = 0.005;
                if (random.nextDouble() < getChance(bookChance, player) && !levels.keySet().isEmpty()) {
                    List<Holder<Enchantment>> currentKeys = new ArrayList<>(levels.keySet());
                    Holder<Enchantment> target = currentKeys.get(random.nextInt(currentKeys.size()));
                    ItemStack enchantedBook = new ItemStack(Items.ENCHANTED_BOOK);
                    writeEnchantments(Map.of(target, levels.get(target)), enchantedBook);
                    giveStack(enchantedBook, player);
                }
                double bookEnchantChance = 0.001;
                if (random.nextDouble() < getChance(bookEnchantChance, player)) {
                    for (ItemStack inventoryStack : player.getInventory().getNonEquipmentItems()) {
                        if (inventoryStack.is(Items.ENCHANTED_BOOK)) {
                            Map<Holder<Enchantment>, Integer> bookEnchants = readEnchantments(inventoryStack, player.registryAccess());
                            for (Holder<Enchantment> ench : bookEnchants.keySet()) {
                                int bookLevel = bookEnchants.get(ench);
                                int currentLevel = levels.getOrDefault(ench, 0);

                                if (currentLevel > 0) {
                                    levels.put(ench, currentLevel + bookLevel);
                                } else {
                                    levels.put(ench, bookLevel);
                                }
                            }
                            break;
                        }
                    }
                }
                writeEnchantments(levels, stack);
                orb.shrink(1);
                player.getPersistentData().putBoolean("VPBlockHand", true);
            } else if(stack.getItem() instanceof Vestige vestige && getVestigeCurse(stack) != 0){
                if(getVestigeCurse(stack) == 6)
                    Vestige.decreaseStars(stack);
                if(Math.random() < 0.05) {
                    Vestige.increaseStars(stack,player);
                    VPUtil.setNbt(stack,"VPCursed",6);
                } else VPUtil.setNbt(stack,"VPCursed",new Random().nextInt(Vestige.maxCurses)+1);
                orb.split(1);
            } else if(stack.getItem() instanceof Accessory accessory){
                Random random = new Random();
                int lvl = accessory.getLvl(stack);
                if(new Random().nextDouble() < getChance(0.03,player)){
                    int typeRoll = random.nextInt(11);
                    VPUtil.setNbt(stack,"VPType",typeRoll == 10 ? 6 : typeRoll / 2 + 1);
                }
                int type = VPUtil.getNbtI(stack, "VPType");
                VPUtil.setNbt(stack,"VPStat",0);
                float min = Accessory.getUpgradeMin(type), max = Accessory.getUpgradeMax(type);
                double roll = type == 6 ? random.nextDouble() : Math.min(1, Math.max(0, getChance(random.nextDouble(), player)));
                float stat = (float) ((min + (max - min) * roll) * (lvl + 1));
                VPUtil.setNbt(stack,"VPStat", stat);
                orb.split(1);
            }
        }
    }

    public static void clearEntities(MinecraftServer server, boolean ignoreConfig) {
        if (!ConfigHandler.isLoaded()) return;
        int interval = ConfigHandler.clearEntities.get();
        if (interval <= 0 && !ignoreConfig) return;
        int ticks = server.getTickCount();
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        if (!ignoreConfig && interval >= 20 && ticks % interval == interval - Math.max(1, interval / 10)) {
            for (ServerPlayer player : players) {
                player.sendSystemMessage(Component.translatable("vp.entity_clear", Math.max(1, interval / 10))
                        .withStyle(ChatFormatting.GREEN));
            }
        }
        if (!ignoreConfig && ticks % interval != 0) return;
        int count = 0;
        String[] blacklist = ConfigHandler.clearEntitiesBlacklist.get().split(",");
        // Players in one level must not trigger repeated scans of every loaded entity.
        Set<ServerLevel> levels = new HashSet<>();
        for (ServerPlayer player : players) levels.add(player.level());
        for (ServerLevel level : levels) {
            List<Entity> entities = new ArrayList<>();
            level.getAllEntities().forEach(entities::add);
            for (Entity entity : entities) {
                boolean excluded = false;
                String description = entity.getType().getDescriptionId();
                for (String name : blacklist) {
                    if (!name.isBlank() && description.contains(name.trim())) {
                        excluded = true;
                        break;
                    }
                }
                if (excluded || entity instanceof com.pyding.vp.entity.winter.WinterSnowman
                        || entity instanceof com.pyding.vp.entity.winter.WinterGift
                        || entity instanceof Mob && entity.getPersistentData().read(com.pyding.vp.entity.winter.WinterEvent.OWNER, net.minecraft.core.UUIDUtil.CODEC).isPresent()
                        || entity instanceof TamableAnimal tame && tame.isTame()
                        || entity instanceof Villager || isNpc(entity.getType())
                        || description.contains("ironspell")) continue;
                if (entity instanceof ItemEntity || entity instanceof Projectile) {
                    entity.discard();
                } else if (entity instanceof LivingEntity living && !(entity instanceof Player)
                        && !entity.hasCustomName() && !isBoss(living)) {
                    setHealth(living, 0);
                    living.discard();
                    count++;
                }
            }
        }
        for (ServerPlayer player : players) {
            player.sendSystemMessage(Component.translatable("vp.entity_cleared", count)
                    .withStyle(ChatFormatting.GREEN));
        }
    }

    public static String getChallengeString(int vestigeNumber, Player player, VestigeCap cap){
        String text;
        switch (vestigeNumber) {
            case 2: {
                text = VPUtil.getMonsterClient(player).toString();
                break;
            }
            case 3: {
                text = VPUtil.getBiomesClient(player).toString();
                break;
            }
            case 6: {
                text = VPUtil.filterString(VPUtil.getFoodLeft(cap.getFoodEaten(), player).toString());
                break;
            }
            case 9: {
                text = cap.getGoldenItems();
                break;
            }
            case 11:{
                text = VPUtil.getDamageKindsLeft(cap.getDamageDie(), player).toString();
                break;
            }
            case 13:{
                text = VPUtil.getRaresClient(player).toString();
                break;
            }
            case 15: {
                text = VPUtil.getBossClient(player).toString();
                break;
            }
            case 16: {
                text = VPUtil.filterString(VPUtil.getFlowersLeft(cap.getFlowers(), player).toString());
                break;
            }
            case 17: {
                text = VPUtil.filterAndTranslate(VPUtil.getEffectsLeft(cap.getEffects(), player).toString(),ChatFormatting.GRAY).getString();
                break;
            }
            case 20:{
                text = VPUtil.getMobsClient(player).toString();
                break;
            }
            case 21:{
                text = VPUtil.filterString(VPUtil.getTemplatesLeft(cap.getTemplates(), player).toString());
                break;
            }
            case 22:{
                text =  VPUtil.filterString(VPUtil.getMusicDisksLeft(cap.getMusic(), player).toString());
                break;
            }
            case 24:{
                text =  VPUtil.filterString(VPUtil.getSeaLeft(cap.getSea(), player).toString());
                break;
            }
            case 26:{
                text = VPUtil.getOresClient(player).toString();
                break;
            }
            default:
                text = "";
        }
        return text;
    }

    public static List<ItemStack> getChallengeList(int vestigeNumber, Player player){
        List<ItemStack> list = new ArrayList<>();
        String text = getChallengeString(vestigeNumber,player,getCap(player));
        if(text != null)
            text = filterString(text);
        int[] items = {6,9,13,16,21,22,24,26};
        for (int numb : items) {
            if (numb == vestigeNumber) {
                for(Item item: VPUtil.getItems()) {
                    for(String id: text.split(",")){
                        if (item instanceof SmithingTemplateItem templateItem && getSmithingDescription(templateItem).getContents() instanceof TranslatableContents translatableContents
                                && translatableContents.getKey().equals(id.trim()))
                            list.add(new ItemStack(templateItem));
                        else if (item.getDescriptionId().equals(id.trim()))
                            list.add(new ItemStack(item));
                    }
                }
            }
        }
        if ((vestigeNumber == 2 || vestigeNumber == 20 || vestigeNumber == 15) && !text.isEmpty()) {
            for (EntityType<?> type : entities) {
                for (String id : text.split(",")) {
                    if(type == null)
                        continue;
                    if (type.getDescriptionId().equals(id.trim())) {
                        ItemStack egg;
                        Item spawnEgg = SpawnEggItem.byId(type).map(Holder::value).orElse(null);
                        if (spawnEgg != null) {
                            egg = new ItemStack(spawnEgg);
                        } else {
                            egg = new ItemStack(Items.SKELETON_SPAWN_EGG);
                        }
                        setNbt(egg,"EggName",type.getDescriptionId());
                        list.add(egg);
                    }
                }
            }
        }
        return list;
    }

    public static Component getSmithingDescription(SmithingTemplateItem smithingTemplateItem){
        var id = BuiltInRegistries.ITEM.getKey(smithingTemplateItem);
        String path = id.getPath();
        if (path.endsWith("_armor_trim_smithing_template")) return Component.translatable("trim_pattern." + id.getNamespace() + "." + path.replace("_armor_trim_smithing_template", ""));
        if (path.equals("netherite_upgrade_smithing_template")) return Component.translatable("upgrade.minecraft.netherite_upgrade");
        return Component.translatable(smithingTemplateItem.getDescriptionId());
    }

    public static List<LootPool> getPools(LootTable lootTable){
        return lootTable.pools;
    }

    public static String getSong(ItemStack stack, Level level){
        AtomicReference<String> name = new AtomicReference<>("");
        var playable = stack.get(DataComponents.JUKEBOX_PLAYABLE);
        if (playable != null) name.set(playable.song().value().description().getString());
        return name.get();
    }

    public static boolean isCoolGui(){
        return Minecraft.getInstance().screen instanceof VestigeScreen
                || Minecraft.getInstance().screen instanceof LeaderboardScreen
                || Minecraft.getInstance().screen instanceof MysteryChestScreen
                || Minecraft.getInstance().screen instanceof MysteryDropScreen
                || Minecraft.getInstance().screen instanceof ChallengeScreen
                || Minecraft.getInstance().screen instanceof GuideScreen
                || Minecraft.getInstance().screen instanceof NightmareScreen
                || Minecraft.getInstance().screen instanceof com.pyding.vp.client.WinterScreen;
    }
}
