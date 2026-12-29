package com.pyding.vp.util;

import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.capability.VestigeCap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Challenge of Soulblighter: tame every creature that can be tamed. */
public class TameChallenge {
    private static final String COUNTED = "VPTameCounted";
    /** Everything with an owner, before the blacklist of the config is applied. */
    private static List<EntityType<?>> ownable;

    @SuppressWarnings("unchecked")
    public static void init(Player player) {
        if (ownable != null) return;
        List<EntityType<?>> list = new ArrayList<>();
        for (EntityType<?> type : VPUtil.getEntitiesList()) {
            try {
                // Only living creatures have attributes, there is no need to create the rest.
                if (type == EntityType.PLAYER || DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) type) == null) continue;
                Entity entity = type.create(player.level(), EntitySpawnReason.COMMAND);
                if (entity instanceof TamableAnimal || entity instanceof AbstractHorse) list.add(type);
            } catch (LinkageError | RuntimeException error) {
                VestigesOfThePresent.LOGGER.warn("Skipping broken mob type {}: {}", type, error.toString());
            }
        }
        ownable = list;
    }

    public static List<EntityType<?>> getTypes() {
        List<EntityType<?>> list = new ArrayList<>();
        if (ownable == null) return list;
        String[] blacklist = ConfigHandler.tameBlacklist.get().split(",");
        for (EntityType<?> type : ownable)
            if (!isBlacklisted(type.getDescriptionId(), blacklist)) list.add(type);
        return list;
    }

    private static boolean isBlacklisted(String id, String[] blacklist) {
        for (String name : blacklist)
            if (!name.isBlank() && id.contains(name.trim())) return true;
        return false;
    }

    public static boolean counts(String id) {
        return getTypes().stream().anyMatch(type -> type.getDescriptionId().equals(id));
    }

    /** Many mods set the owner without any event, so every pet is looked at once after it gets an owner. */
    public static void check(LivingEntity entity) {
        boolean tamed;
        if (entity instanceof TamableAnimal animal) tamed = animal.isTame();
        else if (entity instanceof AbstractHorse horse) tamed = horse.isTamed();
        else return;
        if (!tamed || entity.getPersistentData().getBooleanOr(COUNTED, false)) return;
        EntityReference<LivingEntity> reference = ((OwnableEntity) entity).getOwnerReference();
        UUID owner = reference == null ? null : reference.getUUID();
        if (owner == null || entity.level().getServer() == null) return;
        Player player = entity.level().getServer().getPlayerList().getPlayer(owner);
        if (player == null) return;
        VestigeCap cap = VPUtil.getCap(player);
        if (cap == null) return;
        entity.getPersistentData().putBoolean(COUNTED, true);
        cap.addMobTame(entity.getType().toString(), player);
    }
}
