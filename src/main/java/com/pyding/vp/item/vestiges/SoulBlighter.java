package com.pyding.vp.item.vestiges;

import com.pyding.vp.fabric.EntityData;

import com.pyding.vp.client.sounds.SoundRegistry;
import com.pyding.vp.util.ConfigHandler;
import com.pyding.vp.util.VPUtil;
import com.pyding.vp.util.SoulGuardian;
import com.pyding.vp.util.ForgeCompat;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import com.pyding.vp.fabric.TrinketAccess;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import com.pyding.vp.fabric.SlotContext;

import java.util.List;
import java.util.UUID;

public class SoulBlighter extends Vestige{
    public static CompoundTag capturedEntity(ItemStack stack) {
        CompoundTag tag = ForgeCompat.readTag(stack);
        return tag != null && tag.contains("entityData", net.minecraft.nbt.Tag.TAG_COMPOUND) ? tag.getCompound("entityData") : null;
    }

    private static final String GUARDIAN = "VPSoulGuardian";
    private static final String GUARDIAN_OWNER = "VPSoulGuardianOwner";
    private static final String HEALTH_UNTIL = "VPSoulHealthUntil";
    private static final String GUARDIAN_DIM = "VPSoulGuardianDim";
    private static final String GUARDIAN_CHUNK = "VPSoulGuardianChunk";
    private static final String RECOVERY_NEXT = "VPSoulRecoveryNext";
    private static final String RECOVERY_TRIES = "VPSoulRecoveryTries";
    private static final long HEALTH_DURATION = 60_000L;
    private static final ResourceLocation HEALTH_MODIFIER = ResourceLocation.fromNamespaceAndPath("vp", "soulblighter_hp_boost");
    private static final ResourceLocation LEGACY_HEALTH_ID = legacyHealthId("vp:soulblighter_hp_boost");
    private static final ResourceLocation LEGACY_PREFIXED_HEALTH_ID = legacyHealthId("vp:vp.soulblighter_hp_boost");
    private static final ResourceLocation OLD_HEALTH_ID = ResourceLocation.withDefaultNamespace("55ebb7f1-2368-4b6f-a123-f3b1a9fa30ea");

    public SoulBlighter(){
        super();
    }

    @Override
    public void dataInit(int vestigeNumber, ChatFormatting color, int specialCharges, int specialCd, int ultimateCharges, int ultimateCd, int specialMaxTime, int ultimateMaxTime, boolean hasDamage, ItemStack stack) {
        super.dataInit(20, ChatFormatting.LIGHT_PURPLE, 2, 30, 1, 330, 15, 300, true, stack);
    }

    public static float getPrice(float souls){
        return (float) (Math.min(Integer.MAX_VALUE,Math.log10(souls)*100)/3+10);
    }

    @Override
    public void doSpecial(long seconds, Player player, Level level, ItemStack stack) {
        VPUtil.play(player,SoundRegistry.MAGIC4.get());
        for(LivingEntity entity: VPUtil.abilityRay(player,6,30,true,2,stack)) {
            if (EntityData.of(entity).getLong("VPAstral") > System.currentTimeMillis()){
                float souls = VPUtil.getNbtF(stack, "VPSoulPool")+1;
                float price = getPrice(souls);
                if(souls > price) {
                    VPUtil.dealDamage(entity, player, player.damageSources().magic(), VPUtil.scalePower(125 + price,20,player), 2);
                    VPUtil.addRadiance(SoulBlighter.class,VPUtil.getRadianceSpecial(),player);
                    VPUtil.setNbt(stack,"VPSoulPool", VPUtil.getNbtF(stack, "VPSoulPool") - price);
                    VPUtil.modifySoulIntegrity(entity, player, (int) -VPUtil.scalePower(20 + price,20,player));
                }
            }
            EntityData.of(entity).putLong("VPAstral", System.currentTimeMillis() + specialMaxTime(stack));
            VPUtil.spawnParticles(player, ParticleTypes.SCULK_SOUL,entity.getX(),entity.getY(),entity.getZ(),8,0,-0.5,0);
            break;
        }
        super.doSpecial(seconds, player, level, stack);
    }

    @Override
    public void doUltimate(long seconds, Player player, Level level, ItemStack stack) {
        if (level.isClientSide || !(player instanceof net.minecraft.server.level.ServerPlayer)) return;
        VPUtil.play(player, SoundRegistry.MAGIC3.get());
        CompoundTag entityDataComponent = capturedEntity(stack);
        if (entityDataComponent != null) {
            CompoundTag entityData = entityDataComponent.contains("DataVersion") ? entityDataComponent.copy()
                    : ForgeCompat.upgradeLegacyTag(net.minecraft.util.datafix.fixes.References.ENTITY_TREE, entityDataComponent);
            BlockPos pos = VPUtil.rayCords(player, level, 6);
            EntityType<?> type = EntityType.by(entityData).orElse(null);
            if (type == null) return;
            Entity created = type.create(level);
            if (!(created instanceof LivingEntity entity) || entity instanceof Player) return;
            try {
                entity.load(entityData);
            } catch (RuntimeException exception) {
                return;
            }
            if (SoulGuardian.find((ServerPlayer) player, entity.getUUID()) != null) return;
            EntityData.of(entity).putUUID("VPPlayer", player.getUUID());
            EntityData.of(entity).remove("VPSlave");
            EntityData.of(entity).remove("VPSoulTarget");
            EntityData.of(entity).remove("VPSoulKillReward");
            entity.absMoveTo(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 0, 0);
            if (entity instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon dragon) {
                dragon.getPhaseManager().setPhase(net.minecraft.world.entity.boss.enderdragon.phases.EnderDragonPhase.HOVERING);
            }
            if (!level.addFreshEntity(entity)) return;
            link((ServerPlayer) player, stack, entity);
            ForgeCompat.updateTag(stack, tag -> tag.remove("entityData"));
            SoulGuardian.initialize(entity);
            VPUtil.spawnParticles(player, ParticleTypes.SCULK_SOUL, entity.getX(), entity.getY(), entity.getZ(), 8, 0, -0.5, 0);
            ensureHealth(player, stack);
            SoulGuardian.recall(entity, (ServerPlayer) player);
        } else {
            VPUtil.setHealDebt(player, VPUtil.getHealDebt(player) + player.getMaxHealth() * 20);
            for (LivingEntity entity : VPUtil.abilityRay(player,4,30,true,3,stack)) {
                if (entity instanceof Player || VPUtil.isNpc(entity.getType()) || entity.isRemoved() || !entity.isAlive()) continue;
                if (entity instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon dragon) {
                    var fight = ((net.minecraft.server.level.ServerLevel) level).getDragonFight();
                    if (fight != null && entity.getUUID().equals(fight.getDragonUUID())) continue;
                }
                if (com.pyding.vp.util.SoulGuardian.owned(entity) && !EntityData.of(entity).getUUID("VPPlayer").equals(player.getUUID())) continue;
                if ((entity instanceof Player || VPUtil.isProtectedFromHit(player, entity)) &&
                        !(EntityData.of(entity).hasUUID("VPPlayer") && EntityData.of(entity).getUUID("VPPlayer").equals(player.getUUID())))
                    continue;
                double chance = VPUtil.calculateCatchChance(player.getMaxHealth(), entity.getMaxHealth(), entity.getHealth());
                if (EntityData.of(entity).getLong("VPAstral") > System.currentTimeMillis()) chance *= 2;
                if (level.random.nextDouble() < VPUtil.getChance(chance, player)
                        || (EntityData.of(entity).hasUUID("VPPlayer") && EntityData.of(entity).getUUID("VPPlayer").equals(player.getUUID()))
                        || player.isCreative()) {
                    CompoundTag saveTag = new CompoundTag();
                    entity.saveWithoutId(saveTag);
                    saveTag.putInt("DataVersion", net.minecraft.SharedConstants.getCurrentVersion().getDataVersion().getVersion());
                    saveTag.putString("id", BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString());
                    float capturedHealth = entity.getMaxHealth();
                    despawn(entity);
                    if (!entity.isRemoved()) return;
                    unlink((ServerPlayer) player, stack);
                    ForgeCompat.updateTag(stack, tag -> tag.put("entityData", saveTag));
                    VPUtil.setNbt(stack, "VPMaxHealth", capturedHealth);
                    VPUtil.spawnParticles(player, ParticleTypes.SCULK_SOUL, entity.getX(), entity.getY(), entity.getZ(), 8, 0, -0.5, 0);
                    refreshHealth(player, stack);
                }
                break;
            }
        }
        super.doUltimate(seconds, player, level, stack);
    }

    public static void despawn(LivingEntity livingEntity){
        if(VPUtil.isNpc(livingEntity.getType()))
            return;
        VPUtil.spawnSphere(livingEntity,ParticleTypes.ASH,50,2,0.01f);
        VPUtil.spawnSphere(livingEntity,ParticleTypes.WHITE_ASH,50,2,0.01f);
        VPUtil.play(livingEntity,SoundRegistry.DESPAWN.get());
        if (!(livingEntity instanceof Player)) livingEntity.discard();
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        if (capturedEntity(stack) != null) {
            EntityType<?> type = VPUtil.entityTypeFromNbt(capturedEntity(stack).copy());
            tooltip.add(Component.translatable("vp.soul.exist").withStyle(color)
                    .append(type.getDescription()).withStyle(color));
        } else {
            tooltip.add(Component.translatable("vp.soul.empty").withStyle(color));
        }
    }

    private static boolean belongsTo(ItemStack stack, Player owner, UUID guardian) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof SoulBlighter
                && VPUtil.hasUUID(stack, GUARDIAN) && VPUtil.getNbtU(stack, GUARDIAN).equals(guardian)
                && VPUtil.hasUUID(stack, GUARDIAN_OWNER) && VPUtil.getNbtU(stack, GUARDIAN_OWNER).equals(owner.getUUID());
    }

    public static ItemStack linkedStack(ServerPlayer owner, LivingEntity guardian) {
        if (!SoulGuardian.owned(guardian) || !EntityData.of(guardian).getUUID("VPPlayer").equals(owner.getUUID())) return null;
        ItemStack linked = TrinketAccess.equipped(owner)
                .flatMap(handler -> handler.findFirstCurio(candidate -> belongsTo(candidate, owner, guardian.getUUID())))
                .map(com.pyding.vp.fabric.TrinketAccess.SlotResult::stack).orElse(null);
        if (linked != null) return linked;
        if (!EntityData.of(owner).hasUUID("VPSlave") || !EntityData.of(owner).getUUID("VPSlave").equals(guardian.getUUID())) return null;
        ItemStack legacy = VPUtil.getVestigeStack(SoulBlighter.class, owner);
        if (legacy == null || capturedEntity(legacy) != null || VPUtil.hasUUID(legacy, GUARDIAN)) return null;
        com.pyding.vp.util.ForgeCompat.updateTag(legacy, nbt -> nbt.putUUID(GUARDIAN, guardian.getUUID()));
        com.pyding.vp.util.ForgeCompat.updateTag(legacy, nbt -> nbt.putUUID(GUARDIAN_OWNER, owner.getUUID()));
        if (isStellar(legacy) && VPUtil.getNbtF(legacy, "VPMaxHealth") > 0) com.pyding.vp.util.ForgeCompat.updateTag(legacy, nbt -> nbt.putLong(HEALTH_UNTIL, System.currentTimeMillis() + HEALTH_DURATION));
        rememberGuardianLocation(legacy, guardian);
        return legacy;
    }

    private static void link(ServerPlayer owner, ItemStack stack, LivingEntity guardian) {
        unlink(owner, stack, guardian.getUUID());
        com.pyding.vp.util.ForgeCompat.updateTag(stack, nbt -> nbt.putUUID(GUARDIAN, guardian.getUUID()));
        com.pyding.vp.util.ForgeCompat.updateTag(stack, nbt -> nbt.putUUID(GUARDIAN_OWNER, owner.getUUID()));
        EntityData.of(owner).putUUID("VPSlave", guardian.getUUID());
        rememberGuardianLocation(stack, guardian);
        if (isStellar(stack)) com.pyding.vp.util.ForgeCompat.updateTag(stack, nbt -> nbt.putLong(HEALTH_UNTIL, System.currentTimeMillis() + HEALTH_DURATION));
    }

    private static void unlink(ServerPlayer owner, ItemStack stack) {
        unlink(owner, stack, null);
    }

    private static void unlink(ServerPlayer owner, ItemStack stack, UUID except) {
        UUID id = null;
        if (VPUtil.hasUUID(stack, GUARDIAN) && VPUtil.hasUUID(stack, GUARDIAN_OWNER) && owner.getUUID().equals(VPUtil.getNbtU(stack, GUARDIAN_OWNER)))
            id = VPUtil.getNbtU(stack, GUARDIAN);
        else if (!VPUtil.hasUUID(stack, GUARDIAN) && EntityData.of(owner).hasUUID("VPSlave")) {
            UUID legacyId = EntityData.of(owner).getUUID("VPSlave");
            boolean alreadyLinked = VPUtil.getVestigeList(owner).stream().anyMatch(candidate -> candidate != stack && belongsTo(candidate, owner, legacyId));
            if (!alreadyLinked) id = legacyId;
        }
        if (id != null) cancelRecovery(owner, stack, id);
        clearGuardianLocation(stack);
        ForgeCompat.updateTag(stack, tag -> tag.remove(GUARDIAN));
        ForgeCompat.updateTag(stack, tag -> tag.remove(GUARDIAN_OWNER));
        ForgeCompat.updateTag(stack, tag -> tag.remove(HEALTH_UNTIL));
        if (id == null || id.equals(except)) return;
        if (EntityData.of(owner).hasUUID("VPSlave") && EntityData.of(owner).getUUID("VPSlave").equals(id)) EntityData.of(owner).remove("VPSlave");
        LivingEntity guardian = SoulGuardian.find(owner, id);
        if (guardian != null && SoulGuardian.owned(guardian) && EntityData.of(guardian).getUUID("VPPlayer").equals(owner.getUUID())) SoulGuardian.release(guardian, owner);
    }

    public static void rememberGuardianLocation(ItemStack stack, LivingEntity guardian) {
        String dimension = guardian.level().dimension().location().toString();
        long chunk = guardian.chunkPosition().toLong();
        if (!dimension.equals(VPUtil.getNbtS(stack, GUARDIAN_DIM))) com.pyding.vp.util.ForgeCompat.updateTag(stack, nbt -> nbt.putString(GUARDIAN_DIM, dimension));
        if (!VPUtil.hasNbt(stack, GUARDIAN_CHUNK) || VPUtil.getNbtL(stack, GUARDIAN_CHUNK) != chunk) com.pyding.vp.util.ForgeCompat.updateTag(stack, nbt -> nbt.putLong(GUARDIAN_CHUNK, chunk));
    }

    private static void clearGuardianLocation(ItemStack stack) {
        ForgeCompat.updateTag(stack, tag -> tag.remove(GUARDIAN_DIM));
        ForgeCompat.updateTag(stack, tag -> tag.remove(GUARDIAN_CHUNK));
        ForgeCompat.updateTag(stack, tag -> tag.remove(RECOVERY_NEXT));
        ForgeCompat.updateTag(stack, tag -> tag.remove(RECOVERY_TRIES));
    }

    private static void cancelRecovery(ServerPlayer owner, ItemStack stack, UUID id) {
        if (VPUtil.hasNbt(stack, GUARDIAN_DIM) && VPUtil.hasNbt(stack, GUARDIAN_CHUNK))
            SoulGuardian.cancelRecovery(owner, id, VPUtil.getNbtS(stack, GUARDIAN_DIM), VPUtil.getNbtL(stack, GUARDIAN_CHUNK));
    }

    private static void recoverGuardian(ServerPlayer owner, ItemStack stack, UUID id) {
        if (!belongsTo(stack, owner, id) || !VPUtil.hasNbt(stack, GUARDIAN_DIM) || !VPUtil.hasNbt(stack, GUARDIAN_CHUNK)) return;
        long now = System.currentTimeMillis();
        if (VPUtil.getNbtI(stack, RECOVERY_TRIES) >= 3 || VPUtil.getNbtL(stack, RECOVERY_NEXT) > now) return;
        SoulGuardian.requestRecovery(owner, id, VPUtil.getNbtS(stack, GUARDIAN_DIM), VPUtil.getNbtL(stack, GUARDIAN_CHUNK));
        com.pyding.vp.util.ForgeCompat.updateTag(stack, nbt -> nbt.putInt(RECOVERY_TRIES, VPUtil.getNbtI(stack, RECOVERY_TRIES) + 1));
        com.pyding.vp.util.ForgeCompat.updateTag(stack, nbt -> nbt.putLong(RECOVERY_NEXT, now + 5_000L));
    }

    public static void guardianDied(LivingEntity guardian) {
        if (!(guardian.level() instanceof ServerLevel level) || !SoulGuardian.owned(guardian)) return;
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(EntityData.of(guardian).getUUID("VPPlayer"));
        if (owner == null) return;
        ItemStack stack = linkedStack(owner, guardian);
        if (stack == null) return;
        cancelRecovery(owner, stack, guardian.getUUID());
        clearGuardianLocation(stack);
        ForgeCompat.updateTag(stack, tag -> tag.remove(GUARDIAN));
        if (EntityData.of(owner).hasUUID("VPSlave") && EntityData.of(owner).getUUID("VPSlave").equals(guardian.getUUID())) EntityData.of(owner).remove("VPSlave");
    }

    private static float healthBase(Player player, ItemStack stack, long now) {
        if (stack.isEmpty() || !(stack.getItem() instanceof SoulBlighter) || !isStellar(stack)) return 0F;
        float capturedHealth = VPUtil.getNbtF(stack, "VPMaxHealth");
        if (!Float.isFinite(capturedHealth) || capturedHealth <= 0F) return 0F;
        if (capturedEntity(stack) != null) return capturedHealth;
        return VPUtil.hasUUID(stack, GUARDIAN_OWNER) && VPUtil.getNbtU(stack, GUARDIAN_OWNER).equals(player.getUUID())
                && VPUtil.getNbtL(stack, HEALTH_UNTIL) > now ? capturedHealth : 0F;
    }

    private static boolean hasHealthBonus(Player player, ItemStack stack) {
        return healthBase(player, stack, System.currentTimeMillis()) > 0F;
    }

    private static ResourceLocation legacyHealthId(String name) {
        return ResourceLocation.withDefaultNamespace(UUID.nameUUIDFromBytes(name.getBytes(java.nio.charset.StandardCharsets.UTF_8)).toString());
    }

    private static boolean removeModifier(net.minecraft.world.entity.ai.attributes.AttributeInstance attribute, ResourceLocation id) {
        if (attribute.getModifier(id) == null) return false;
        attribute.removeModifier(id);
        return true;
    }

    private static void clampHealth(Player player) {
        if (player.isAlive() && player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    private static void removeHealth(Player player) {
        var attribute = player.getAttribute(Attributes.MAX_HEALTH);
        if (attribute == null) return;
        boolean changed = removeModifier(attribute, HEALTH_MODIFIER);
        changed |= removeModifier(attribute, LEGACY_HEALTH_ID);
        changed |= removeModifier(attribute, LEGACY_PREFIXED_HEALTH_ID);
        changed |= removeModifier(attribute, OLD_HEALTH_ID);
        if (changed) clampHealth(player);
    }

    private static void refreshHealth(Player player, ItemStack stack) {
        var attribute = player.getAttribute(Attributes.MAX_HEALTH);
        if (attribute == null) return;
        long now = System.currentTimeMillis();
        float bestHealth = healthBase(player, stack, now);
        for (ItemStack candidate : VPUtil.getVestigeList(player)) {
            if (candidate != stack) bestHealth = Math.max(bestHealth, healthBase(player, candidate, now));
        }
        if (bestHealth <= 0F) {
            removeHealth(player);
            return;
        }
        double amount = VPUtil.scalePower(1F + bestHealth * 0.3F, 20, player);
        if (!Double.isFinite(amount) || amount <= 0D) {
            removeHealth(player);
            return;
        }
        var existing = attribute.getModifier(HEALTH_MODIFIER);
        boolean changed = false;
        if (existing == null || Double.compare(existing.amount(), amount) != 0) {
            if (existing != null) attribute.removeModifier(HEALTH_MODIFIER);
            attribute.addTransientModifier(ForgeCompat.modifier(HEALTH_MODIFIER, amount, AttributeModifier.Operation.ADD_VALUE));
            changed = true;
        }
        changed |= removeModifier(attribute, LEGACY_HEALTH_ID);
        changed |= removeModifier(attribute, LEGACY_PREFIXED_HEALTH_ID);
        changed |= removeModifier(attribute, OLD_HEALTH_ID);
        if (changed) clampHealth(player);
    }

    public static void rewardGuardianKill(LivingEntity guardian, LivingEntity victim) {
        if (!(guardian.level() instanceof ServerLevel level) || !SoulGuardian.owned(guardian) || victim == guardian || SoulGuardian.friendly(guardian, victim)) return;
        ServerPlayer owner = level.getServer().getPlayerList().getPlayer(EntityData.of(guardian).getUUID("VPPlayer"));
        if (owner == null || !owner.isAlive() || owner.level() != level) return;
        ItemStack stack = linkedStack(owner, guardian);
        if (stack == null || !(stack.getItem() instanceof SoulBlighter soulBlighter) || capturedEntity(stack) != null) return;
        if (EntityData.of(victim).hasUUID("VPSoulKillReward") && EntityData.of(victim).getUUID("VPSoulKillReward").equals(guardian.getUUID())) return;
        EntityData.of(victim).putUUID("VPSoulKillReward", guardian.getUUID());
        soulBlighter.addRadiance(2, stack, owner);
        if (isStellar(stack) && VPUtil.getNbtF(stack, "VPMaxHealth") > 0) {
            long until = Math.max(System.currentTimeMillis(), VPUtil.getNbtL(stack, HEALTH_UNTIL));
            com.pyding.vp.util.ForgeCompat.updateTag(stack, nbt -> nbt.putLong(HEALTH_UNTIL, until > Long.MAX_VALUE - HEALTH_DURATION ? Long.MAX_VALUE : until + HEALTH_DURATION));
            ensureHealth(owner, stack);
        }
    }

    private static boolean hasLegacyHealthModifier(net.minecraft.world.entity.ai.attributes.AttributeInstance attribute) {
        return attribute.getModifier(LEGACY_HEALTH_ID) != null
                || attribute.getModifier(LEGACY_PREFIXED_HEALTH_ID) != null
                || attribute.getModifier(OLD_HEALTH_ID) != null;
    }

    private static void ensureHealth(Player player, ItemStack stack) {
        var attribute = player.getAttribute(Attributes.MAX_HEALTH);
        if (attribute == null) return;
        if (hasHealthBonus(player, stack)) {
            if (attribute.getModifier(HEALTH_MODIFIER) == null || hasLegacyHealthModifier(attribute))
                refreshHealth(player, stack);
        } else if (attribute.getModifier(HEALTH_MODIFIER) != null || hasLegacyHealthModifier(attribute)) {
            boolean otherBonus = TrinketAccess.equipped(player)
                    .flatMap(handler -> handler.findFirstCurio(candidate -> candidate != stack && candidate.getItem() instanceof SoulBlighter && hasHealthBonus(player, candidate)))
                    .isPresent();
            if (!otherBonus) removeHealth(player);
        }
    }

    @Override
    public void onEquip(SlotContext slotContext, ItemStack previousStack, ItemStack stack) {
        super.onEquip(slotContext, previousStack, stack);
        if (slotContext.entity() instanceof ServerPlayer owner) {
            long now = System.currentTimeMillis();
            if (Float.compare(healthBase(owner, previousStack, now), healthBase(owner, stack, now)) != 0) {
                refreshHealth(owner, stack);
            } else {
                ensureHealth(owner, stack);
            }
        }
    }

    @Override
    public void onUnequip(SlotContext slotContext, ItemStack newStack, ItemStack stack) {
        if (slotContext.entity() instanceof ServerPlayer owner) {
            boolean replacedWithSoulBlighter = !newStack.isEmpty() && newStack.getItem() instanceof SoulBlighter;
            if (VPUtil.hasUUID(stack, GUARDIAN)) {
                UUID id = VPUtil.getNbtU(stack, GUARDIAN);
                if (belongsTo(stack, owner, id) && !belongsTo(newStack, owner, id)
                        && TrinketAccess.equipped(owner)
                        .flatMap(handler -> handler.findFirstCurio(candidate -> belongsTo(candidate, owner, id))).isEmpty()) {
                    unlink(owner, stack.copy());
                }
            } else if (!replacedWithSoulBlighter && capturedEntity(stack) == null) {
                unlink(owner, stack.copy());
            }
            if (!replacedWithSoulBlighter) refreshHealth(owner, ItemStack.EMPTY);
        }
        super.onUnequip(slotContext, newStack, stack);
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        if (!(slotContext.entity() instanceof Player player)) return;
        super.curioTick(slotContext, stack);
        if (!(player instanceof ServerPlayer owner)) return;
        long until = VPUtil.getNbtL(stack, HEALTH_UNTIL);
        if (until > 0 && until <= System.currentTimeMillis()) {
            ForgeCompat.updateTag(stack, tag -> tag.remove(HEALTH_UNTIL));
            if (capturedEntity(stack) == null) refreshHealth(owner, stack);
        }
        ensureHealth(owner, stack);
        if (owner.tickCount % 20 == 0 && capturedEntity(stack) != null)
            VPUtil.regenOverShield(owner, VPUtil.scalePower((float) (VPUtil.getNbtF(stack, "VPMaxHealth") * 0.1F * ConfigHandler.soulBlighterHeal.get()),20,owner));
        if (owner.tickCount % 5 != 0) return;
        UUID id = null;
        if (VPUtil.hasUUID(stack, GUARDIAN) && VPUtil.hasUUID(stack, GUARDIAN_OWNER) && owner.getUUID().equals(VPUtil.getNbtU(stack, GUARDIAN_OWNER))) id = VPUtil.getNbtU(stack, GUARDIAN);
        else if (!VPUtil.hasUUID(stack, GUARDIAN) && EntityData.of(owner).hasUUID("VPSlave")) id = EntityData.of(owner).getUUID("VPSlave");
        if (id == null || !owner.isAlive() || owner.isSpectator()) return;
        LivingEntity living = SoulGuardian.find(owner, id);
        if (living == null) {
            recoverGuardian(owner, stack, id);
            return;
        }
        if (!living.isAlive() || linkedStack(owner, living) != stack) return;
        if (VPUtil.hasNbt(stack, RECOVERY_TRIES)) {
            cancelRecovery(owner, stack, id);
            ForgeCompat.updateTag(stack, tag -> tag.remove(RECOVERY_TRIES));
            ForgeCompat.updateTag(stack, tag -> tag.remove(RECOVERY_NEXT));
        }
        rememberGuardianLocation(stack, living);
        if (!EntityData.of(owner).hasUUID("VPSlave") || !EntityData.of(owner).getUUID("VPSlave").equals(id)) EntityData.of(owner).putUUID("VPSlave", id);
        SoulGuardian.recall(living, owner);
        if (owner.tickCount % 10 == 0 && living.level() == owner.level())
            VPUtil.spawnParticles(owner, ParticleTypes.SOUL, living.getX(), living.getY(), living.getZ(), 4, 0, -0.5, 0);
    }
}
