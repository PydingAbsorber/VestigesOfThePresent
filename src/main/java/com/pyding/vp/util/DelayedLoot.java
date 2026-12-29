package com.pyding.vp.util;

import com.mojang.logging.LogUtils;
import com.pyding.vp.mixin.LivingEntityVzlom;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import org.slf4j.Logger;

import java.util.*;
import java.util.stream.IntStream;

/**
 * Some bosses give their loot only at the end of the death animation. {@link VPUtil#deadInside} takes them out of the
 * world at once, so the animation never ends and the loot is lost. This class plays the end of the animation for them.
 * It never decides whether the boss dies: it only works with a boss that deadInside has already removed.
 */
public class DelayedLoot {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Ends every animation that waits for "deathTime >= something". */
    private static final int END = 10000;
    /** The loot is taken from the corpse by hand, so a corpse is left instead of the animation. */
    private static final Rule CORPSE = new Rule(1, false, new int[0]);
    private static final Map<String, Rule> BOSSES = new HashMap<>();
    private static final Map<LivingEntity, Pending> PENDING = new IdentityHashMap<>();

    /**
     * @param delay     ticks between the death and the loot
     * @param animation true if the mod counts its own animation ticks (Citadel) instead of deathTime
     * @param times     deathTime before each call of tickDeath, until the boss removes itself
     */
    private record Rule(int delay, boolean animation, int[] times) {}

    private record Pending(Rule rule, MinecraftServer server, DamageSource source, int tick) {}

    private static void add(int[] times, String... ids) {
        for (String id : ids) BOSSES.put(id, new Rule(1, false, times));
    }

    private static int[] at(int... times) {
        return times;
    }

    static {
        // The King also leaves the soul that lets him respawn.
        add(at(END), "irons_spellbooks:fire_boss", "irons_spellbooks:dead_king");
        // The loot goes into a chest. The first numbers are the ends of the animations in 1.20.1.
        add(at(END), "twilightforest:minoshroom", "twilightforest:knight_phantom", "twilightforest:alpha_yeti",
                "twilightforest:snow_queen");
        add(at(143, END), "twilightforest:naga");
        add(at(174, END), "twilightforest:lich");
        add(at(79, END), "twilightforest:ur_ghast");
        add(at(199), "twilightforest:hydra");
        add(at(END), "thaumaturge:eldritch_hierophant", "solarcraft:uldera_crystal_boss", "raids_enhanced:raid_blimp",
                "goety:redstone_golem", "goety:hostile_redstone_golem", "goety:grave_golem",
                "goety:redstone_monstrosity", "goety:grave_monstrosity");
        // Every mob of these mods drops its loot after the animation.
        add(at(END), "mowziesmobs:*", "eeeabsmobs:*");
        // The pearls fall during the animation, the rest at its end.
        add(at(102, 108, 114, 120, 126, 132, 138, 144, END), "mutantmonsters:mutant_enderman");
        // A part of the worm ends at 20, the whole worm at 80.
        add(at(19, 79), "alexsmobs:void_worm");
        // Exact ticks that depend on the length of the animation. They also switch their altar on again.
        add(IntStream.range(0, 1200).toArray(), "fdbosses:chesed", "fdbosses:malkuth");
        add(IntStream.range(1, 1200).toArray(), "fdbosses:geburah");
        // It counts its own ticks, deathTime is not used.
        add(IntStream.range(0, 200).toArray(), "draconicevolution:draconic_guardian");
        // It explodes, so the player gets the usual time to step back.
        BOSSES.put("bosses_of_mass_destruction:gauntlet", new Rule(50, false, at(49)));
        // Ice and Fire and its Community Edition.
        for (String dragon : List.of("fire_dragon", "ice_dragon", "lightning_dragon")) BOSSES.put("iceandfire:" + dragon, CORPSE);
        BOSSES.put("alexscaves:hullbreaker", new Rule(1, true, at(14, 21, 28, 35, 42, 46)));
        BOSSES.put("alexscaves:luxtructosaurus", new Rule(1, true, at(111)));
    }

    private static Rule rule(LivingEntity entity) {
        String id = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();
        Rule rule = BOSSES.get(id);
        return rule != null ? rule : BOSSES.get(id.substring(0, id.indexOf(':')) + ":*");
    }

    /** Called from the death event. Ordinary deaths are left alone. */
    public static void onDeath(LivingEntity entity, DamageSource source) {
        if (!(entity.level() instanceof ServerLevel level) || !VPUtil.isRoflanEbalo(entity)) return;
        Rule rule = rule(entity);
        if (rule != null)
            PENDING.putIfAbsent(entity, new Pending(rule, level.getServer(), source, level.getServer().getTickCount() + rule.delay));
    }

    public static void tick(MinecraftServer server) {
        if (PENDING.isEmpty()) return;
        List<Map.Entry<LivingEntity, Pending>> ready = new ArrayList<>();
        PENDING.entrySet().removeIf(entry -> {
            Pending pending = entry.getValue();
            if (pending.server != server) return true;
            if (server.getTickCount() < pending.tick) return false;
            ready.add(Map.entry(entry.getKey(), pending));
            return true;
        });
        for (Map.Entry<LivingEntity, Pending> entry : ready) finish(entry.getKey(), entry.getValue());
    }

    /**
     * Twilight Forest for 1.20.1 gives no chest and does not open the stronghold if the last Knight Phantom
     * died from a source that bypasses invulnerability, and deadInside uses such a source. The phantom is dead already,
     * so the second call only runs the code of the mod. Newer versions have getDeathContainer and do not need it.
     */
    private static boolean lostPhantomLoot(LivingEntity entity) {
        if (!BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString().equals("twilightforest:knight_phantom")) return false;
        return Arrays.stream(entity.getClass().getMethods()).noneMatch(method -> method.getName().equals("getDeathContainer"));
    }

    /**
     * Puts a dead copy of the dragon in its place, the same way the game loads a saved corpse. What the dragon has
     * already dropped is not in the copy. The copy has its own UUID, so the mark of deadInside does not touch it.
     * A corpse has zero health, so Paragon damage skips it.
     */
    private static void leaveCorpse(LivingEntity dragon, ServerLevel level) {
        TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, level.registryAccess());
        dragon.saveWithoutId(output);
        CompoundTag tag = output.buildResult();
        // No such tag: another version of the mod, nothing is known about its corpse. True: it was a corpse already.
        if (!tag.contains("ModelDead") || tag.getBooleanOr("ModelDead", false)) return;
        tag.remove("UUID");
        tag.putBoolean("ModelDead", true);
        tag.putFloat("Health", 0);
        if (!(dragon.getType().create(level, EntitySpawnReason.TRIGGERED) instanceof LivingEntity corpse)) return;
        corpse.load(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
        ((LivingEntityVzlom) corpse).setDead(true);
        corpse.yBodyRot = dragon.yBodyRot;
        corpse.yHeadRot = dragon.yHeadRot;
        if (!level.addFreshEntity(corpse)) return;
        // Cruel mode heals every mob that joins the world.
        corpse.setHealth(0);
        // The dragon is out of the world already, this only removes its separate body parts.
        dragon.remove(Entity.RemovalReason.DISCARDED);
    }

    private static void finish(LivingEntity entity, Pending pending) {
        try {
            // Still in the world: the boss ends the animation by itself.
            if (entity.isRemoved() || !(entity.level() instanceof ServerLevel level) || level.getEntity(entity.getId()) != null) return;
            if (pending.rule == CORPSE) {
                leaveCorpse(entity, level);
                return;
            }
            LivingEntityVzlom access = (LivingEntityVzlom) entity;
            if (entity.getLastDamageSource() == null) {
                access.setLastDamageSource(pending.source);
                access.setLastDamageStamp(level.getGameTime());
            }
            if (lostPhantomLoot(entity)) entity.die(entity.damageSources().generic());
            for (int time : pending.rule.times) {
                if (pending.rule.animation)
                    entity.getClass().getMethod("setAnimationTick", int.class).invoke(entity, time);
                else entity.deathTime = time;
                access.invokeTickDeath();
                if (entity.isRemoved()) break;
            }
        } catch (Throwable error) {
            // The boss is dead anyway, only its loot is at stake.
            LOGGER.error("Could not give the delayed loot of {}", entity.getType(), error);
        }
    }
}
