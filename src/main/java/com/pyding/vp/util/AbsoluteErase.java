package com.pyding.vp.util;

import com.mojang.logging.LogUtils;
import com.pyding.vp.mixin.EntityVzlom;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.entity.EntityInLevelCallback;
import net.minecraft.world.level.entity.EntityLookup;
import net.minecraft.world.level.entity.EntitySection;
import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.world.level.entity.EntityTickList;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.slf4j.Logger;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.*;

/**
 * The last part of {@link VPUtil#deadInside}: nothing that a mob overrides, cancels or throws may keep it in the world.
 * The mob is first removed the usual way, then every storage of every level is checked for the very same object and
 * cleaned by hand. The fields are read by reflection on purpose: a mod that replaces a storage must not break the game,
 * the other steps still work.
 */
public class AbsoluteErase {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** How long the same UUID is not let back into the world, in ticks. */
    private static final int WATCH_TIME = 100;
    /** The death of the Ender Dragon takes 200 of its ticks and opens the portal, so it is erased only if it fails. */
    private static final int DRAGON_TIME = 300;
    private static final Map<UUID, Watch> WATCHED = new HashMap<>();
    private static final Map<String, Field> FIELDS = new HashMap<>();
    private static final Set<String> REPORTED = new HashSet<>();

    private record Watch(MinecraftServer server, LivingEntity entity, int until, int dragonAge) {}

    @FunctionalInterface
    public interface Step {
        void run() throws Throwable;
    }

    /** Whatever happens in one step, the next ones are still done. */
    public static void step(String name, Step step) {
        try {
            step.run();
        } catch (Throwable error) {
            if (REPORTED.add(name + error.getClass().getName()))
                LOGGER.warn("deadInside: step '{}' failed, going on without it", name, error);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> T get(Class<?> owner, String name, Object from) throws ReflectiveOperationException {
        return (T) field(owner, name).get(from);
    }

    private static Field field(Class<?> owner, String name) throws ReflectiveOperationException {
        String key = owner.getName() + "." + name;
        Field field = FIELDS.get(key);
        if (field == null) {
            field = owner.getDeclaredField(name);
            field.setAccessible(true);
            FIELDS.put(key, field);
        }
        return field;
    }

    private static MinecraftServer server(Entity entity) {
        return entity.level() instanceof ServerLevel level ? level.getServer() : ServerLifecycleHooks.getCurrentServer();
    }

    private static boolean contains(Iterable<?> values, Object object) {
        for (Object value : values)
            if (value == object) return true;
        return false;
    }

    private static boolean holds(ServerLevel level, Entity entity) {
        boolean[] found = new boolean[1];
        step("find entity", () -> found[0] = contains(level.getAllEntities(), entity));
        if (!found[0]) step("find ticking entity", () -> {
            EntityTickList ticking = get(ServerLevel.class, "entityTickList", level);
            Map<Integer, Entity> active = get(EntityTickList.class, "active", ticking);
            found[0] = contains(active.values(), entity);
        });
        return found[0];
    }

    /** True if a mob that calls itself removed is still there. */
    public static boolean isInWorld(LivingEntity entity) {
        if (entity instanceof Player || !(entity.level() instanceof ServerLevel)) return false;
        for (ServerLevel level : server(entity).getAllLevels())
            if (holds(level, entity)) return true;
        return false;
    }

    /** Takes the entity out of the world, no matter what. Players only leave the usual way, or they could not respawn. */
    public static void erase(LivingEntity entity) {
        boolean server = entity.level() instanceof ServerLevel;
        if (server && !(entity instanceof Player)) step("dismount", () -> dismount(entity));
        UUID uuid = entity.getUUID();
        EntityInLevelCallback callback = ((EntityVzlom) entity).getLevelCallback();
        step("remove", () -> callback.onRemove(Entity.RemovalReason.DISCARDED));
        if (!server || entity instanceof Player) return;
        // a mob may swap the callback for its own one, then even hidden sections have to be searched
        boolean swapped = !callback.getClass().getName().startsWith(PersistentEntitySectionManager.class.getName());
        MinecraftServer minecraft = server(entity);
        for (ServerLevel level : minecraft.getAllLevels())
            if (swapped && level == entity.level() || holds(level, entity)) wipe(level, entity, uuid);
        step("callback", () -> field(Entity.class, "levelCallback").set(entity, EntityInLevelCallback.NULL));
        eraseCopies(minecraft, uuid);
    }

    /** Only for deadInside: Soulblighter takes mobs out of the world the same way, and those have to come back. */
    public static void watch(LivingEntity entity) {
        if (entity instanceof Player || !(entity.level() instanceof ServerLevel)) return;
        MinecraftServer server = server(entity);
        WATCHED.put(entity.getUUID(), new Watch(server, entity, server.getTickCount() + WATCH_TIME, -1));
    }

    /** For the Ender Dragon: lets the death animation play, erases the dragon if it does not work. */
    public static void watchDragon(EnderDragon dragon) {
        if (!(dragon.level() instanceof ServerLevel level)) return;
        if (dragon.isRemoved()) {
            if (isInWorld(dragon)) {
                erase(dragon);
                watch(dragon);
            }
            return;
        }
        WATCHED.putIfAbsent(dragon.getUUID(), new Watch(level.getServer(), dragon, level.getServer().getTickCount() + 1200, dragon.tickCount));
    }

    /** A mob that changes the dimension or adds itself again comes back as another object with the same UUID. */
    private static void eraseCopies(MinecraftServer server, UUID uuid) {
        for (ServerLevel level : server.getAllLevels()) {
            Entity copy = level.getEntity(uuid);
            if (copy == null || copy instanceof Player) continue;
            step("remove copy", () -> ((EntityVzlom) copy).getLevelCallback().onRemove(Entity.RemovalReason.DISCARDED));
            if (holds(level, copy)) wipe(level, copy, uuid);
        }
    }

    public static void tick(MinecraftServer server) {
        if (WATCHED.isEmpty()) return;
        for (Map.Entry<UUID, Watch> entry : new ArrayList<>(WATCHED.entrySet())) {
            Watch watch = entry.getValue();
            if (watch.server != server) {
                WATCHED.remove(entry.getKey());
                continue;
            }
            if (watch.dragonAge < 0) {
                eraseCopies(server, entry.getKey());
            } else if (watch.entity.tickCount - watch.dragonAge > DRAGON_TIME && isInWorld(watch.entity)) {
                WATCHED.remove(entry.getKey());
                step("dragon fight", () -> {
                    if (watch.entity instanceof EnderDragon dragon && dragon.getDragonFight() != null)
                        dragon.getDragonFight().setDragonKilled(dragon);
                });
                erase(watch.entity);
                watch(watch.entity);
                continue;
            }
            if (server.getTickCount() > watch.until) WATCHED.remove(entry.getKey(), watch);
        }
    }

    /** Called when an entity is about to join a level. */
    public static boolean isErased(Entity entity) {
        Watch watch = WATCHED.isEmpty() || entity instanceof Player ? null : WATCHED.get(entity.getUUID());
        return watch != null && watch.dragonAge < 0;
    }

    /** Without this a mount would keep its dead rider, save it and bring it back with the chunk. */
    private static void dismount(LivingEntity entity) {
        Entity vehicle = entity.getVehicle();
        if (vehicle != null) unlink(entity, vehicle);
        for (Entity passenger : List.copyOf(entity.getPassengers())) unlink(passenger, entity);
    }

    private static void unlink(Entity rider, Entity vehicle) {
        step("dismount", rider::removeVehicle);
        step("force dismount", () -> {
            if (get(Entity.class, "vehicle", rider) == vehicle) field(Entity.class, "vehicle").set(rider, null);
            List<Entity> passengers = get(Entity.class, "passengers", vehicle);
            if (contains(passengers, rider))
                field(Entity.class, "passengers").set(vehicle, passengers.stream().filter(entity -> entity != rider)
                        .collect(com.google.common.collect.ImmutableList.toImmutableList()));
        });
    }

    private static void wipe(ServerLevel level, Entity entity, UUID uuid) {
        step("tracker", () -> {
            Map<Integer, Object> tracked = get(ChunkMap.class, "entityMap", level.getChunkSource().chunkMap);
            for (Object tracker : new ArrayList<>(tracked.values())) {
                if (get(tracker.getClass(), "entity", tracker) != entity) continue;
                tracked.values().removeIf(value -> value == tracker);
                step("tracker packet", () -> {
                    Method method = tracker.getClass().getDeclaredMethod("broadcastRemoved");
                    method.setAccessible(true);
                    method.invoke(tracker);
                });
            }
        });
        step("client", () -> {
            for (ServerPlayer player : level.players()) player.connection.send(new ClientboundRemoveEntitiesPacket(entity.getId()));
        });
        step("tick list", () -> {
            EntityTickList ticking = get(ServerLevel.class, "entityTickList", level);
            // the list may be walked through right now, the game then changes a copy of it
            Method method = EntityTickList.class.getDeclaredMethod("ensureActiveIsNotIterated");
            method.setAccessible(true);
            method.invoke(ticking);
            Map<Integer, Entity> active = get(EntityTickList.class, "active", ticking);
            active.values().removeIf(value -> value == entity);
        });
        step("navigation", () -> {
            Set<Object> mobs = get(ServerLevel.class, "navigatingMobs", level);
            mobs.removeIf(mob -> mob == entity);
        });
        step("parts", () -> level.dragonParts().removeIf(part -> part.getParent() == entity));
        step("scoreboard", () -> level.getScoreboard().entityRemoved(entity));
        step("storage", () -> {
            Object manager = get(ServerLevel.class, "entityManager", level);
            step("lookup", () -> {
                Object lookup = get(PersistentEntitySectionManager.class, "visibleEntityStorage", manager);
                Map<Integer, Entity> byId = get(EntityLookup.class, "byId", lookup);
                Map<UUID, Entity> byUuid = get(EntityLookup.class, "byUuid", lookup);
                byId.values().removeIf(value -> value == entity);
                byUuid.values().removeIf(value -> value == entity);
            });
            step("sections", () -> {
                Object storage = get(PersistentEntitySectionManager.class, "sectionStorage", manager);
                Map<Long, EntitySection<Entity>> sections = get(EntitySectionStorage.class, "sections", storage);
                for (EntitySection<Entity> section : new ArrayList<>(sections.values()))
                    if (section.getEntities().anyMatch(value -> value == entity)) section.remove(entity);
            });
            step("uuid", () -> {
                Set<UUID> known = get(PersistentEntitySectionManager.class, "knownUuids", manager);
                known.remove(uuid);
                known.remove(entity.getUUID());
            });
        });
    }
}
