package com.pyding.vp.item.vestiges;

import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.client.sounds.SoundRegistry;
import com.pyding.vp.item.ModItems;
import com.pyding.vp.network.PacketHandler;
import com.pyding.vp.network.packets.CatFxPacket;
import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.animal.FlyingAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import top.theillusivec4.curios.api.SlotContext;

import java.util.*;

public class CatEars extends Vestige{
    /** Reputation that a villager has for the player who has just cured them. */
    public static final int CURED_REPUTATION = 125;
    public static final int MAX_CUTS = 9;
    public static final int MAX_CLONES = 9;
    private static final int CUT_TIME = 200;
    /** In this many ticks one enemy gets at most one cut from attacks and at most one hit in the back is counted. */
    private static final int CUT_DELAY = 20;
    /** Percent of attack for each cut every second. */
    private static final float BLEED_DAMAGE = 5;
    private static final float BLOODLOSS_DAMAGE = 50;
    private static final float BLOODLOSS_BACK_BONUS = 0.1f;
    /** Width + height of a player. */
    private static final float NORMAL_SIZE = 2.4f;

    private static final double HUNT_RANGE = 24;
    private static final int PREY_UNSEEN_TIME = 100;
    private static final float PREY_BACK_MULTIPLIER = 5;
    private static final float PREY_LIFESTEAL = 0.05f;
    private static final float CHASE_SPEED = 0.3f;
    private static final float SMALL_PREY = 1.2f;
    private static final int CLONE_LIFE = 1200;
    private static final float CLONE_DODGE = 0.05f;
    /** How far to the side of the straight back a hit still counts as a hit in the back. */
    private static final double BACK_ANGLE_COS = 0.35;

    private static final int SPECIAL_CHARGES = 2;
    private static final int SPECIAL_CD = 15;
    private static final double SPECIAL_RANGE = 10;
    private static final float SLASH_DAMAGE = 150;
    private static final int STUN_TIME = 20;
    private static final int FIRST_SLASH = 2, SLASH_STEP = 3, SLASHES = 3, RUN_BEHIND = 10;
    private static final int LUNGE_TIME = 100, BEHIND_TIME = 200;

    private static final long ZOOMIES_TIME = 10000;
    private static final double ZOOMIES_RADIUS = 16;
    private static final int ZOOMIES_MIN_CLONES = 3;
    private static final float ZOOMIES_DAMAGE = 60;
    private static final float COLLISION_DAMAGE = 30;
    private static final float ZOOMIES_SPEED = 0.8f;
    /** One enemy is cut at most once in this many ticks, however many clones there are. */
    private static final int ZOOMIES_HIT_DELAY = 5;
    private static final float WALL_CHANCE = 0.4f;
    private static final double WALL_RANGE = 14;
    private static final int FINALE_TIME = 20;
    private static final int SOFT_PAWS_TIME = 60;

    private static final int NINE_LIVES_DELAY = 100;
    private static final int NINE_LIVES_SAFE = 20;

    private static final Identifier SPEED_ID = id("vp.ears_speed");
    private static final Identifier STEP_ID = id("vp.ears_step");

    /** Everything here lives on the server thread only. */
    private static final Map<UUID, State> STATES = new HashMap<>();
    private static final Map<LivingEntity, Long> STUNNED = new WeakHashMap<>();
    /** Where the current strike of an ability comes from, null for the usual hits. */
    private static Vec3 strikeOrigin;
    private static boolean weakStrike;
    private static boolean bleeding;

    private static class Wounds {
        int cuts, backHits;
        long until, nextBleed, nextCut, nextBackHit;
    }

    private static class Rush {
        final LivingEntity target;
        int age;

        Rush(LivingEntity target) {
            this.target = target;
        }
    }

    private static class Runner {
        Vec3 from, to;
        int age, duration;
        boolean blocked, wall;
        LivingEntity goal;

        Runner(Vec3 pos) {
            from = to = pos;
        }

        Vec3 at(int tick) {
            return duration <= 0 ? to : from.lerp(to, Mth.clamp(tick / (double) duration, 0, 1));
        }
    }

    private static class Zoomies {
        final ResourceKey<Level> dimension;
        final List<Runner> runners = new ArrayList<>();
        final Map<LivingEntity, Long> nextHit = new HashMap<>();
        final Set<LivingEntity> struck = new HashSet<>();
        List<LivingEntity> targets = List.of();
        final double radius;
        Vec3 last;
        int age, bounces, finale = -1;

        Zoomies(Player player, double radius) {
            this.dimension = player.level().dimension();
            this.radius = radius;
            this.last = player.position();
        }
    }

    private static class State {
        final Map<LivingEntity, Wounds> wounds = new HashMap<>();
        /** Cuts are added after the damage has been dealt: Bloodloss must not kill in the middle of a hit. */
        final Map<LivingEntity, Integer> newCuts = new LinkedHashMap<>();
        LivingEntity prey;
        int preyUnseen, clones;
        long clonesUntil, chaseUntil, burstUntil, softPawsUntil, safeUntil, nineLivesAt, lastTick = -1;
        Vec3 last;
        Rush rush;
        Zoomies zoomies;
        boolean changed = true;
    }

    /** Cats have several voices in this version and no constants for them, this is the classic one. */
    public static net.minecraft.sounds.SoundEvent catSound(String suffix) {
        var registry = net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT;
        var id = Identifier.withDefaultNamespace("entity.cat." + suffix);
        return registry.get(id).map(net.minecraft.core.Holder::value).orElseGet(() -> net.minecraft.sounds.SoundEvent.createVariableRangeEvent(id));
    }

    public CatEars(){
        super(com.pyding.vp.item.ModItems.properties("ears").stacksTo(1));
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID, path);
    }

    @Override
    public void dataInit(int vestigeNumber, ChatFormatting color, int specialCharges, int specialCd, int ultimateCharges, int ultimateCd, int specialMaxTime, int ultimateMaxTime, boolean hasDamage, ItemStack stack) {
        super.dataInit(8, ChatFormatting.YELLOW, SPECIAL_CHARGES, SPECIAL_CD, 1, 75, 1, (int) (ZOOMIES_TIME / 1000), true, stack);
    }

    private static State state(Player player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> new State());
    }

    private static long now(Entity entity) {
        return entity.level().getGameTime();
    }

    /** The wearer took the Ears off or left. */
    public static void forget(Player player) {
        updateModifier(player, Attributes.MOVEMENT_SPEED, SPEED_ID, 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        updateModifier(player, Attributes.STEP_HEIGHT, STEP_ID, 0, AttributeModifier.Operation.ADD_VALUE);
        if (STATES.remove(player.getUUID()) != null && !player.level().isClientSide())
            PacketHandler.sendToAllAround(new CatFxPacket(CatFxPacket.STATE, player.getId(), 0, List.of(0, -1, 0, 0), List.of()), player);
    }

    /** True while clones cut or wounds bleed: such damage is not a hit of the wearer for other vestiges. */
    public static boolean isWeakStrike() {
        return weakStrike || bleeding;
    }

    public static boolean isStunned(Entity entity) {
        if (STUNNED.isEmpty() || !(entity instanceof LivingEntity living) || entity.level().isClientSide() || entity instanceof Player)
            return false;
        Long until = STUNNED.get(living);
        if (until == null)
            return false;
        if (until > now(entity))
            return true;
        STUNNED.remove(living);
        return false;
    }

    private static void stun(LivingEntity entity, int time) {
        if (entity instanceof Player) {
            entity.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, time, 9, false, false));
            entity.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, time, 9, false, false));
            return;
        }
        STUNNED.merge(entity, now(entity) + time, Math::max);
        entity.setDeltaMovement(Vec3.ZERO);
    }

    /** Evasion chance that the clones of the wearer give. */
    public static float cloneDodge(Player player) {
        State state = STATES.get(player.getUUID());
        return state == null ? 0 : state.clones * CLONE_DODGE;
    }

    public static boolean isSafe(Player player) {
        State state = STATES.get(player.getUUID());
        return state != null && now(player) < state.safeUntil;
    }

    /** Cats land on their feet: falls do not hurt during the Ultimate and right after it. */
    public static boolean landsOnFeet(Player player) {
        State state = STATES.get(player.getUUID());
        return state != null && (state.zoomies != null || now(player) < state.softPawsUntil);
    }

    private static boolean isTarget(Player player, LivingEntity entity) {
        if (entity == player || !entity.isAlive() || entity.isSpectator() || entity instanceof ArmorStand || VPUtil.isProtectedFromHit(player, entity))
            return false;
        return entity instanceof Enemy || entity instanceof Player || entity.getLastHurtByMob() == player || player.getLastHurtMob() == entity
                || (entity instanceof Mob mob && mob.getTarget() == player);
    }

    private static Vec3 body(LivingEntity entity) {
        return entity.position().add(0, entity.getBbHeight() * 0.5, 0);
    }

    private static Vec3 facing(LivingEntity entity) {
        return Vec3.directionFromRotation(0, entity instanceof Player ? entity.getYRot() : entity.yBodyRot);
    }

    public static boolean isBehind(Vec3 from, LivingEntity entity) {
        Vec3 to = new Vec3(from.x - entity.getX(), 0, from.z - entity.getZ());
        return to.lengthSqr() > 1.0E-4 && to.normalize().dot(facing(entity)) < -BACK_ANGLE_COS;
    }

    private static void sound(Entity at, Holder<SoundEvent> sound, float volume, float pitch) {
        sound(at, sound.value(), volume, pitch);
    }

    private static void sound(Entity at, SoundEvent sound, float volume, float pitch) {
        at.level().playSound(null, at.getX(), at.getY(), at.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    private static void fx(Entity around, int kind, Entity entity, float value, List<Integer> data, List<Vec3> points) {
        PacketHandler.sendToAllAround(new CatFxPacket(kind, entity.getId(), value, data, points), around);
    }

    private static void updateModifier(Player player, Holder<Attribute> attribute, Identifier id, double amount, AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null)
            return;
        AttributeModifier current = instance.getModifier(id);
        if (amount <= 0) {
            if (current != null)
                instance.removeModifier(id);
        } else if (current == null || current.amount() != amount)
            instance.addOrUpdateTransientModifier(new AttributeModifier(id, amount, operation));
    }

    /** Called for every damage the wearer is about to deal, returns the new amount. */
    public static float onHit(Player player, LivingEntity entity, DamageSource source, float amount) {
        if (bleeding || amount <= 0 || player == entity || !(player instanceof ServerPlayer))
            return amount;
        State state = state(player);
        boolean back = isBehind(strikeOrigin != null ? strikeOrigin : player.position(), entity);
        // a hit that the target ignores leaves no cut
        if (entity.invulnerableTime <= 10 || source.is(DamageTypeTags.BYPASSES_COOLDOWN)) {
            if (back) {
                Wounds stabbed = state.wounds.computeIfAbsent(entity, key -> new Wounds());
                if (now(player) >= stabbed.nextBackHit) {
                    stabbed.nextBackHit = now(player) + CUT_DELAY;
                    stabbed.backHits++;
                }
            }
            if (strikeOrigin == null && source.is(DamageTypes.PLAYER_ATTACK)) {
                Wounds attacked = state.wounds.computeIfAbsent(entity, key -> new Wounds());
                if (now(player) >= attacked.nextCut) {
                    attacked.nextCut = now(player) + CUT_DELAY;
                    state.newCuts.merge(entity, 1, Integer::sum);
                }
            }
            Wounds wounds = state.wounds.get(entity);
            if (wounds != null)
                wounds.until = now(player) + CUT_TIME;
        }
        if (back && entity == state.prey)
            amount *= Math.max(1, 1 + VPUtil.scalePower(PREY_BACK_MULTIPLIER - 1, 8, player));
        return amount;
    }

    /** Lifesteal from the damage that has really been dealt to the Prey. */
    public static void onDamageDealt(Player player, LivingEntity entity, float damage) {
        State state = STATES.get(player.getUUID());
        if (state == null || entity != state.prey || damage <= 0 || !player.isAlive())
            return;
        player.heal(VPUtil.scalePower(Math.min(damage, entity.getMaxHealth()) * PREY_LIFESTEAL, 8, player));
    }

    private static void cut(Player player, State state, LivingEntity entity, int amount) {
        if (!entity.isAlive() || entity.level() != player.level() || VPUtil.isProtectedFromHit(player, entity))
            return;
        Wounds wounds = state.wounds.computeIfAbsent(entity, key -> new Wounds());
        if (wounds.cuts == 0)
            wounds.nextBleed = now(player) + 20;
        wounds.cuts = Math.min(MAX_CUTS, wounds.cuts + (entity == state.prey ? amount * 2 : amount));
        wounds.until = now(player) + CUT_TIME;
        if (wounds.cuts >= MAX_CUTS)
            bloodLoss(player, state, entity, wounds);
        else fx(entity, CatFxPacket.CUTS, entity, wounds.cuts, List.of(), List.of());
    }

    /** 50 * (width + height) / 2.4 * (1 + 10% for each hit in the back). Fewer than 9 cuts deal their share. */
    public static float bloodLossDamage(LivingEntity entity, int cuts, int backHits) {
        return BLOODLOSS_DAMAGE * (entity.getBbWidth() + entity.getBbHeight()) / NORMAL_SIZE * (1 + BLOODLOSS_BACK_BONUS * backHits) * cuts / MAX_CUTS;
    }

    private static void bloodLoss(Player player, State state, LivingEntity entity, Wounds wounds) {
        float damage = VPUtil.scalePower(bloodLossDamage(entity, wounds.cuts, wounds.backHits), 8, player);
        wounds.cuts = 0;
        fx(entity, CatFxPacket.BLOODLOSS, entity, entity.getBbWidth() + entity.getBbHeight(), List.of(), List.of(body(entity)));
        sound(entity, SoundRegistry.CAT_BLOODLOSS, 1, 0.9f + player.getRandom().nextFloat() * 0.2f);
        entity.getPersistentData().putInt("VPDealType", 3);
        float health = entity.getHealth();
        bleeding = true;
        try {
            VPUtil.dealParagonDamage(entity, player, damage, 3, true);
        } finally {
            bleeding = false;
        }
        onDamageDealt(player, entity, health - Math.max(0, entity.getHealth()));
    }

    /**
     * Strike without weapon durability and other costs of VPUtil.dealDamage. It keeps the invulnerability time,
     * so it neither eats the wearer's own hits nor is eaten by them.
     */
    private static void weakStrike(Player player, LivingEntity entity, float percent, Vec3 origin) {
        int invulnerable = entity.invulnerableTime;
        entity.getPersistentData().putInt("VPDealType", 3);
        entity.invulnerableTime = 0;
        strikeOrigin = origin;
        weakStrike = true;
        try {
            player.getPersistentData().putBoolean("VPAttacked", true);
            VPUtil.hurtOnServer(entity, player.damageSources().playerAttack(player), VPUtil.getAttack(player, true) * percent / 100);
        } finally {
            weakStrike = false;
            strikeOrigin = null;
            entity.invulnerableTime = invulnerable;
        }
    }

    private static void tickWounds(Player player, State state, long now) {
        if (!state.newCuts.isEmpty()) {
            Map<LivingEntity, Integer> cuts = new LinkedHashMap<>(state.newCuts);
            state.newCuts.clear();
            cuts.forEach((entity, amount) -> cut(player, state, entity, amount));
        }
        if (state.wounds.isEmpty())
            return;
        for (LivingEntity entity : new ArrayList<>(state.wounds.keySet())) {
            Wounds wounds = state.wounds.get(entity);
            if (wounds == null)
                continue;
            if (!entity.isAlive() || entity.level() != player.level() || now > wounds.until) {
                state.wounds.remove(entity);
                if (entity.isAlive() && wounds.cuts > 0)
                    fx(entity, CatFxPacket.CUTS, entity, 0, List.of(), List.of());
                continue;
            }
            if (wounds.cuts <= 0 || now < wounds.nextBleed)
                continue;
            wounds.nextBleed = now + 20;
            if (VPUtil.isProtectedFromHit(player, entity))
                continue;
            int invulnerable = entity.invulnerableTime;
            entity.getPersistentData().putInt("VPDealType", 1);
            entity.invulnerableTime = 0;
            bleeding = true;
            try {
                player.getPersistentData().putBoolean("VPAttacked", true);
                VPUtil.hurtOnServer(entity, new DamageSource(player.damageSources().generic().typeHolder(), player), VPUtil.getAttack(player, true) * VPUtil.scalePower(BLEED_DAMAGE, 8, player) * wounds.cuts / 100);
            } finally {
                bleeding = false;
                entity.invulnerableTime = invulnerable;
            }
        }
    }

    private static void tickHunt(Player player, State state, ItemStack stack, long now) {
        LivingEntity prey = state.prey;
        double range = HUNT_RANGE * VPUtil.abilityAreaMultiplier(player, 1, stack);
        if (prey != null && prey.isDeadOrDying()) {
            state.prey = null;
            state.changed = true;
            if (prey.getKillCredit() == player || prey.getLastHurtByMob() == player)
                caught(player, state, prey, now);
        } else if (prey != null && now % 5 == 0) {
            state.preyUnseen = player.hasLineOfSight(prey) ? 0 : state.preyUnseen + 5;
            if (prey.isRemoved() || prey.level() != player.level() || state.preyUnseen >= PREY_UNSEEN_TIME || prey.distanceToSqr(player) > range * range * 2.25 || !isTarget(player, prey)) {
                state.prey = null;
                state.changed = true;
            }
        }
        if (state.prey == null && (now % 5 == 0 || state.changed)) {
            LivingEntity nearest = null;
            List<LivingEntity> around = new ArrayList<>(player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range), entity -> isTarget(player, entity)));
            around.sort(Comparator.comparingDouble(entity -> entity.distanceToSqr(player)));
            for (LivingEntity entity : around) {
                if (entity.distanceToSqr(player) <= range * range && player.hasLineOfSight(entity)) {
                    nearest = entity;
                    break;
                }
            }
            if (nearest != null) {
                state.prey = nearest;
                state.preyUnseen = 0;
                state.changed = true;
            }
        }
        if (state.clones > 0 && now > state.clonesUntil) {
            state.clones = 0;
            state.changed = true;
        }
    }

    private static void caught(Player player, State state, LivingEntity prey, long now) {
        boolean small = prey.getBbWidth() + prey.getBbHeight() < SMALL_PREY || prey instanceof Phantom || prey instanceof Ghast || prey instanceof FlyingAnimal || prey instanceof AmbientCreature || prey instanceof Vex;
        state.clones = Math.min(MAX_CLONES, state.clones + (small ? 2 : 1));
        state.clonesUntil = now + CLONE_LIFE;
        VPUtil.addRadiance(CatEars.class, VPUtil.getRadianceUltimate(), player);
        sound(player, catSound("purreow"), 0.8f, 1.1f);
    }

    private static void tickSpeed(Player player, State state, long now) {
        Vec3 moved = state.last == null ? Vec3.ZERO : player.position().subtract(state.last).multiply(1, 0, 1);
        state.last = player.position();
        if (state.prey != null && moved.lengthSqr() > 0.0025 && moved.lengthSqr() < 9) {
            Vec3 to = state.prey.position().subtract(player.position()).multiply(1, 0, 1);
            if (to.lengthSqr() < 4 || to.normalize().dot(moved.normalize()) > 0.6)
                state.chaseUntil = now + 10;
        }
        boolean running = state.zoomies != null && state.zoomies.finale < 0;
        float speed = now < state.chaseUntil ? CHASE_SPEED : 0;
        if (running)
            speed += ZOOMIES_SPEED + 0.1f * Math.min(5, state.zoomies.bounces / 6);
        else if (now < state.burstUntil)
            speed += ZOOMIES_SPEED;
        updateModifier(player, Attributes.MOVEMENT_SPEED, SPEED_ID, VPUtil.scalePower(speed, 8, player), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        updateModifier(player, Attributes.STEP_HEIGHT, STEP_ID, running || now < state.burstUntil ? 1 : 0, AttributeModifier.Operation.ADD_VALUE);
    }

    private void sendState(Player player, State state, ItemStack stack) {
        boolean running = state.zoomies != null && state.zoomies.finale < 0;
        int left = running ? (int) Math.max(0, timeUlt(stack) - System.currentTimeMillis()) : 0;
        fx(player, CatFxPacket.STATE, player, 0, List.of(state.clones, state.prey == null ? -1 : state.prey.getId(), left, state.zoomies == null ? 0 : state.zoomies.runners.size()), List.of());
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        super.curioTick(slotContext, stack);
        if (!(slotContext.entity() instanceof ServerPlayer player))
            return;
        // stacks made before the rework keep the old charges and durations
        if (ultimateDurationBase(stack) != ZOOMIES_TIME || specialCdBase(stack) != SPECIAL_CD * 20) {
            setUltimateDurationBase(ZOOMIES_TIME, stack);
            setSpecialDurationBase(1000, stack);
            setSpecialChargesBase(SPECIAL_CHARGES, stack);
            setSpecialCdBase(SPECIAL_CD * 20, stack);
            applyBonus(stack, player);
            setCdSpecialActive(Math.max(0, specialCharges(stack) - currentChargeSpecial(stack)) * specialCd(stack), stack);
        }
        State state = state(player);
        long now = now(player);
        if (state.lastTick == now)
            return;
        state.lastTick = now;
        if (!player.isAlive() || player.isSpectator())
            return;
        tickWounds(player, state, now);
        tickHunt(player, state, stack, now);
        if (state.rush != null)
            tickRush(player, state);
        if (state.zoomies != null)
            tickZoomies(player, state, stack, now);
        tickSpeed(player, state, now);
        if (state.changed || now % 20 == 0) {
            state.changed = false;
            sendState(player, state, stack);
        }
    }

    // ---------------------------------------------------------------- Special

    private static LivingEntity findTarget(Player player, ItemStack stack) {
        double range = SPECIAL_RANGE * VPUtil.abilityAreaMultiplier(player, 2, stack);
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle(), end = eye.add(look.scale(range));
        LivingEntity best = null;
        double bestScore = Double.MAX_VALUE;
        for (LivingEntity entity : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(range))) {
            if (entity == player || !entity.isAlive() || entity.isSpectator() || entity instanceof ArmorStand || VPUtil.isProtectedFromHit(player, entity))
                continue;
            AABB box = entity.getBoundingBox();
            double distance = Math.sqrt(box.distanceToSqr(eye));
            if (distance > range || !player.hasLineOfSight(entity))
                continue;
            // the one under the crosshair goes first, then enemies close to it
            boolean aimed = box.inflate(0.3).contains(eye) || box.inflate(0.3).clip(eye, end).isPresent();
            double angle = body(entity).subtract(eye).normalize().dot(look);
            if (!aimed && (angle < 0.75 || !isTarget(player, entity)))
                continue;
            double score = aimed ? distance : 1000 * (2 - angle);
            if (score < bestScore) {
                bestScore = score;
                best = entity;
            }
        }
        return best;
    }

    /** Without anybody to scratch the charge is not spent. */
    @Override
    public int setSpecialActive(long seconds, Player player, ItemStack stack) {
        if (!player.level().isClientSide() && currentChargeSpecial(stack) > 0 && findTarget(player, stack) == null) {
            sound(player, catSound("hiss"), 0.5f, 1.4f);
            return 0;
        }
        return super.setSpecialActive(seconds, player, stack);
    }

    @Override
    public void doSpecial(long seconds, Player player, Level level, ItemStack stack) {
        LivingEntity target = findTarget(player, stack);
        if (target != null) {
            State state = state(player);
            state.rush = new Rush(target);
            sound(player, catSound("hiss"), 1, 1);
            stun(target, STUN_TIME);
            Vec3 to = player.position().subtract(target.position());
            if (!(target instanceof Player)) {
                float yaw = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90;
                target.setYRot(yaw);
                target.setYBodyRot(yaw);
                target.setYHeadRot(yaw);
            }
            double reach = target.getBbWidth() / 2 + 1.6;
            Vec3 side = to.multiply(1, 0, 1);
            if (VPUtil.canTeleport(player) && to.length() > reach + 1 && side.lengthSqr() > 0.01) {
                Vec3 place = free(player, target.position().add(side.normalize().scale(reach)));
                if (place != null)
                    run(player, place, null, player.getYRot(), player.getXRot(), LUNGE_TIME);
            }
        }
        super.doSpecial(seconds, player, level, stack);
    }

    /** Free place for the player at the point or a little above or below it. */
    private static Vec3 free(Player player, Vec3 place) {
        Level level = player.level();
        for (double lift : new double[]{0, 0.5, 1, -0.5, -1, 1.5, 2}) {
            Vec3 pos = place.add(0, lift, 0);
            AABB box = player.getDimensions(player.getPose()).makeBoundingBox(pos);
            if (box.minY >= level.getMinY() && level.getWorldBorder().isWithinBounds(box) && level.noCollision(player, box))
                return pos;
        }
        return null;
    }

    private static void run(Player player, Vec3 to, Vec3 around, float yaw, float pitch, int time) {
        fx(player, CatFxPacket.RUN, player, time, List.of(), around == null ? List.of(player.position(), to) : List.of(player.position(), to, around));
        player.stopRiding();
        if (player instanceof ServerPlayer serverPlayer)
            serverPlayer.connection.teleport(to.x, to.y, to.z, yaw, pitch);
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
    }

    private static void tickRush(Player player, State state) {
        Rush rush = state.rush;
        LivingEntity target = rush.target;
        if (!target.isAlive() || target.level() != player.level() || target.distanceToSqr(player) > 1024) {
            state.rush = null;
            return;
        }
        rush.age++;
        int slash = rush.age - FIRST_SLASH;
        if (slash >= 0 && slash % SLASH_STEP == 0 && slash / SLASH_STEP < SLASHES) {
            stun(target, STUN_TIME);
            fx(target, CatFxPacket.SLASH, target, slash / SLASH_STEP, List.of(), List.of(player.getEyePosition()));
            sound(target, SoundRegistry.CAT_SLASH, 1, 0.95f + slash * 0.03f);
            strikeOrigin = player.position();
            try {
                VPUtil.dealDamage(target, player, player.damageSources().playerAttack(player), VPUtil.scalePower(SLASH_DAMAGE, 8, player), 2);
            } finally {
                strikeOrigin = null;
            }
            if (!(target instanceof Player))
                target.setDeltaMovement(Vec3.ZERO);
            state.newCuts.merge(target, 1, Integer::sum);
            if (slash == 0)
                VPUtil.addRadiance(CatEars.class, VPUtil.getRadianceSpecial(), player);
        }
        if (rush.age >= RUN_BEHIND) {
            state.rush = null;
            if (VPUtil.canTeleport(player))
                runBehind(player, target);
        }
    }

    private static void runBehind(Player player, LivingEntity target) {
        Vec3 back = facing(target).scale(-1);
        double reach = target.getBbWidth() / 2 + 1.1;
        for (int angle : new int[]{0, 25, -25, 50, -50}) {
            Vec3 place = free(player, target.position().add(back.yRot(angle * Mth.DEG_TO_RAD).scale(reach)));
            if (place == null)
                continue;
            Vec3 look = body(target).add(0, target.getBbHeight() * 0.2, 0).subtract(place.add(0, player.getEyeHeight(), 0));
            float yaw = (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90;
            float pitch = (float) -(Mth.atan2(look.y, look.horizontalDistance()) * Mth.RAD_TO_DEG);
            run(player, place, target.position(), yaw, Mth.clamp(pitch, -60, 60), BEHIND_TIME);
            return;
        }
    }

    // ---------------------------------------------------------------- Ultimate

    @Override
    public void doUltimate(long seconds, Player player, Level level, ItemStack stack) {
        State state = state(player);
        Zoomies zoomies = new Zoomies(player, ZOOMIES_RADIUS * VPUtil.abilityAreaMultiplier(player, 3, stack));
        for (int i = Math.max(ZOOMIES_MIN_CLONES, state.clones); i > 0; i--)
            zoomies.runners.add(new Runner(player.position()));
        state.zoomies = zoomies;
        state.changed = true;
        sound(player, catSound("ambient"), 1.2f, 1.3f);
        sound(player, catSound("stray_ambient"), 1, 0.9f);
        super.doUltimate(seconds, player, level, stack);
    }

    private static void tickZoomies(Player player, State state, ItemStack stack, long now) {
        Zoomies zoomies = state.zoomies;
        state.softPawsUntil = now + SOFT_PAWS_TIME;
        if (player.level().dimension() != zoomies.dimension) {
            state.zoomies = null;
            state.changed = true;
            return;
        }
        if (zoomies.finale >= 0) {
            if (++zoomies.finale >= FINALE_TIME)
                finale(player, state, zoomies);
            return;
        }
        if (zoomies.age++ % 4 == 0)
            zoomies.targets = player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(zoomies.radius), entity -> isTarget(player, entity));
        if (zoomies.age % 100 == 0)
            zoomies.nextHit.values().removeIf(time -> time <= now);

        List<Integer> data = new ArrayList<>();
        List<Vec3> points = new ArrayList<>();
        for (int i = 0; i < zoomies.runners.size(); i++) {
            Runner runner = zoomies.runners.get(i);
            Vec3 before = runner.at(runner.age);
            Vec3 after = runner.at(++runner.age);
            if (!before.equals(after))
                scratch(player, state, zoomies, before.add(0, 0.6, 0), after.add(0, 0.6, 0), now);
            if (runner.age < runner.duration)
                continue;
            if (runner.wall)
                zoomies.bounces++;
            launch(player, zoomies, runner);
            data.add(i);
            data.add(runner.duration);
            data.add(runner.wall ? 1 : 0);
            points.add(runner.from);
            points.add(runner.to);
        }
        if (!data.isEmpty())
            fx(player, CatFxPacket.LEGS, player, 0, data, points);

        Vec3 middle = new Vec3(0, player.getBbHeight() * 0.5, 0), position = player.position();
        double moved = position.distanceToSqr(zoomies.last);
        if (moved > 0.02 && moved < 100)
            scratch(player, state, zoomies, zoomies.last.add(middle), position.add(middle), now);
        zoomies.last = position;
        if (zoomies.age % 5 == 0)
            collide(player, zoomies);
    }

    private static BlockHitResult clip(Player player, Vec3 from, Vec3 to) {
        return player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
    }

    /** The next straight run of a clone: through an enemy if there is one, otherwise anywhere around the wearer. Walls turn it back. */
    private static void launch(Player player, Zoomies zoomies, Runner runner) {
        var random = player.getRandom();
        Vec3 lift = new Vec3(0, 0.6, 0), start = runner.to;
        List<LivingEntity> targets = zoomies.targets;
        LivingEntity goal = null;
        boolean far = start.distanceToSqr(player.position()) > zoomies.radius * zoomies.radius * 2;
        for (int i = 0; i < 4 && !far && !targets.isEmpty(); i++) {
            LivingEntity entity = targets.get(random.nextInt(targets.size()));
            if (entity.isAlive() && (entity != runner.goal || targets.size() == 1)) {
                goal = entity;
                break;
            }
        }
        // the pack likes to bounce: from an enemy a clone often goes to the nearest wall and comes back from there
        Vec3 end = runner.wall || far || goal != null && random.nextFloat() > WALL_CHANCE ? null : findWall(player, start.add(lift));
        if (end != null) {
            goal = null;
            end = end.subtract(lift);
        } else if (goal != null) {
            Vec3 way = goal.position().subtract(start);
            Vec3 flat = way.multiply(1, 0, 1);
            Vec3 direction = flat.lengthSqr() < 0.25 ? new Vec3(1, 0, 0).yRot(random.nextFloat() * Mth.TWO_PI) : flat.normalize().yRot((random.nextFloat() - 0.5f) * 0.5f);
            end = goal.position().add(direction.scale(goal.getBbWidth() / 2 + 2 + random.nextFloat() * 3));
        } else {
            double distance = far ? 2 : 4 + random.nextFloat() * 6;
            end = player.position().add(new Vec3(distance, 0, 0).yRot(random.nextFloat() * Mth.TWO_PI));
        }
        runner.goal = goal;
        BlockHitResult wall = clip(player, start.add(lift), end.add(lift));
        runner.wall = false;
        // a clone that has been stopped twice in a row goes through: it is a phantom after all
        if (wall.getType() != HitResult.Type.MISS && !runner.blocked) {
            Vec3 back = start.subtract(end);
            end = wall.getLocation().subtract(lift).add(back.lengthSqr() < 0.01 ? Vec3.ZERO : back.normalize().scale(0.4));
            runner.wall = runner.blocked = true;
        } else {
            runner.blocked = false;
            BlockHitResult ground = clip(player, end.add(0, 1.5, 0), end.add(0, -5, 0));
            if (ground.getType() != HitResult.Type.MISS && !ground.isInside())
                end = ground.getLocation();
        }
        double speed = 1.1 * (1 + Math.min(1, zoomies.bounces * 0.02));
        runner.from = start;
        runner.to = end;
        runner.age = 0;
        runner.duration = Mth.clamp((int) Math.round(start.distanceTo(end) / speed), 3, 16);
    }

    /** A point behind the surface of some wall around, or null in the open. */
    private static Vec3 findWall(Player player, Vec3 from) {
        Vec3 best = null;
        double nearest = Double.MAX_VALUE;
        float turn = player.getRandom().nextFloat() * Mth.TWO_PI;
        for (int i = 0; i < 6; i++) {
            Vec3 way = new Vec3(1, 0.1, 0).yRot(turn + i * Mth.TWO_PI / 6);
            BlockHitResult hit = clip(player, from, from.add(way.scale(WALL_RANGE)));
            double distance = hit.getLocation().distanceTo(from);
            if (hit.getType() != HitResult.Type.MISS && distance > 1.5 && distance < nearest) {
                nearest = distance;
                best = hit.getLocation().add(way.scale(0.5));
            }
        }
        return best;
    }

    private static void scratch(Player player, State state, Zoomies zoomies, Vec3 from, Vec3 to, long now) {
        for (LivingEntity entity : zoomies.targets) {
            if (!entity.isAlive() || zoomies.nextHit.getOrDefault(entity, 0L) > now)
                continue;
            AABB box = entity.getBoundingBox().inflate(0.8);
            if (!box.contains(from) && box.clip(from, to).isEmpty() || !isTarget(player, entity))
                continue;
            zoomies.nextHit.put(entity, now + ZOOMIES_HIT_DELAY);
            if (zoomies.struck.add(entity))
                VPUtil.addRadiance(CatEars.class, VPUtil.getRadianceSpecial(), player);
            Vec3 way = to.subtract(from).multiply(1, 0, 1);
            weakStrike(player, entity, VPUtil.scalePower(ZOOMIES_DAMAGE, 8, player) + (VPUtil.damagePercentBonus(player, 3) - 1) * 0.1f, from);
            fx(entity, CatFxPacket.SCRATCH, entity, player.getRandom().nextFloat() * 360, List.of(), List.of(body(entity)));
            sound(entity, SoundRegistry.CAT_SLASH, 0.45f, 1.1f + player.getRandom().nextFloat() * 0.4f);
            if (!entity.isAlive())
                continue;
            state.newCuts.merge(entity, 1, Integer::sum);
            double resistance = 1 - Mth.clamp(entity.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0, 1);
            if (resistance > 0 && !VPUtil.isBoss(entity) && way.lengthSqr() > 1.0E-4) {
                Vec3 toss = way.normalize().scale(0.35 * resistance);
                entity.setDeltaMovement(toss.x, 0.32 * resistance, toss.z);
                entity.hurtMarked = true;
            }
        }
    }

    /** Tossed enemies hurt each other. */
    private static void collide(Player player, Zoomies zoomies) {
        List<LivingEntity> tossed = new ArrayList<>();
        for (LivingEntity entity : zoomies.targets)
            if (entity.isAlive() && !entity.onGround() && zoomies.struck.contains(entity) && tossed.size() < 24)
                tossed.add(entity);
        Set<LivingEntity> hurt = new LinkedHashSet<>();
        for (LivingEntity entity : tossed)
            for (LivingEntity other : zoomies.targets)
                if (other != entity && other.isAlive() && entity.getBoundingBox().intersects(other.getBoundingBox())) {
                    hurt.add(entity);
                    hurt.add(other);
                }
        for (LivingEntity entity : hurt) {
            if (!isTarget(player, entity))
                continue;
            Vec3 motion = entity.getDeltaMovement();
            // straight from the front: a collision is not a hit in the back
            weakStrike(player, entity, VPUtil.scalePower(COLLISION_DAMAGE, 8, player), entity.position().add(facing(entity)));
            entity.setDeltaMovement(motion);
        }
    }

    /** Everybody freezes for a second. */
    @Override
    public void ultimateEnds(Player player, ItemStack stack) {
        State state = STATES.get(player.getUUID());
        if (state != null && state.zoomies != null && state.zoomies.finale < 0) {
            Zoomies zoomies = state.zoomies;
            zoomies.finale = 0;
            state.changed = true;
            for (LivingEntity entity : zoomies.struck)
                if (entity.isAlive() && entity.level() == player.level())
                    stun(entity, FINALE_TIME + 5);
            fx(player, CatFxPacket.FREEZE, player, FINALE_TIME * 50, List.of(), List.of());
            sound(player, catSound("hiss"), 1.2f, 0.7f);
        }
        super.ultimateEnds(player, stack);
    }

    /** All cuts that are left open at once. */
    private static void finale(Player player, State state, Zoomies zoomies) {
        state.zoomies = null;
        state.changed = true;
        fx(player, CatFxPacket.FINALE, player, (float) zoomies.radius, List.of(), List.of(player.position()));
        for (LivingEntity entity : zoomies.struck) {
            Wounds wounds = state.wounds.get(entity);
            if (wounds != null && wounds.cuts > 0 && entity.isAlive() && entity.level() == player.level() && !VPUtil.isProtectedFromHit(player, entity))
                bloodLoss(player, state, entity, wounds);
        }
    }

    // ---------------------------------------------------------------- Stellar

    /** A clone dies instead of the wearer. */
    public static boolean nineLives(ServerPlayer player, DamageSource source) {
        State state = STATES.get(player.getUUID());
        long now = now(player);
        if (state == null || state.clones <= 0 || now < state.nineLivesAt || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || !VPUtil.canResurrect(player)
                || !VPUtil.hasStellarVestige(ModItems.EARS.get(), player))
            return false;
        state.clones--;
        state.changed = true;
        state.nineLivesAt = now + NINE_LIVES_DELAY;
        state.safeUntil = now + NINE_LIVES_SAFE;
        state.softPawsUntil = state.burstUntil = now + SOFT_PAWS_TIME;
        player.setHealth(Math.max(1, player.getMaxHealth() * Math.min(1, VPUtil.scalePower(0.3f, 8, player))));
        Vec3 from = player.position(), to = from;
        if (VPUtil.canTeleport(player)) {
            float turn = player.getRandom().nextFloat() * Mth.TWO_PI;
            for (int i = 0; i < 16; i++) {
                Vec3 point = from.add(new Vec3(7 - i / 4, 0, 0).yRot(turn + i * 1.7f));
                BlockHitResult ground = clip(player, point.add(0, 1.5, 0), point.add(0, -3, 0));
                if (ground.getType() == HitResult.Type.MISS || ground.isInside() || !player.level().getFluidState(ground.getBlockPos().above()).isEmpty())
                    continue;
                Vec3 place = free(player, ground.getLocation());
                if (place != null) {
                    to = place;
                    break;
                }
            }
        }
        fx(player, CatFxPacket.NINE_LIVES, player, 0, List.of(), List.of(from, to));
        if (to != from)
            run(player, to, null, player.getYRot(), player.getXRot(), 150);
        sound(player, catSound("hurt"), 1, 1);
        return true;
    }

    @Override
    public void curioSucks(Player player, ItemStack stack) {
        super.curioSucks(player, stack);
        if (!player.level().isClientSide())
            forget(player);
    }
}
