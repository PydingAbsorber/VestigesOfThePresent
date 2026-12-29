package com.pyding.vp.item.vestiges;

import com.pyding.vp.util.ForgeCompat;
import com.pyding.vp.fabric.EntityData;
import com.pyding.vp.client.sounds.SoundRegistry;
import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.item.ModItems;
import com.pyding.vp.network.PacketHandler;
import com.pyding.vp.network.packets.BallFxPacket;
import com.pyding.vp.util.HitWindow;
import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import com.pyding.vp.fabric.SlotContext;

import java.util.*;

public class Ball extends Vestige{
    public static final int MAX_CHARGE = 100;
    /** Price of one empowered hit. */
    public static final int CHAIN_CHARGE = 10;
    private static final int HIT_CHARGE = 5;
    private static final int CHARGE_STEP = 25;
    /** The second jump works while there is more Charge than this. */
    public static final int AIR_DASH_MIN_CHARGE = 50;
    private static final int AIR_DASH_COST = 10;
    private static final double AIR_DASH_RANGE = 48;
    private static final float AIR_DASH_DAMAGE = 0.1f;
    private static final ResourceLocation SPEED_ID = new ResourceLocation(VestigesOfThePresent.MODID, "vp.ball_charge_speed");
    /** Movement speed at full Charge. */
    private static final float SPEED_BONUS = 1f;
    /** Ticks on one spot before Charge starts to leak, and ticks for each lost point after that. */
    private static final int IDLE_DELAY = 20;
    private static final int IDLE_STEP = 4;
    private static final int SOFT_LANDING_TICKS = 10;
    private static final int FLIGHT_TICKS = 4;
    private static final double FLIGHT_RANGE = 24;
    private static final long STORM_TIME = 8000;
    private static final double STORM_RADIUS = 20;
    private static final double STORM_HALF_HEIGHT = 16;
    private static final int STORM_TARGETS = 5;
    private static final int STORM_MAX_EXTENSIONS = 5;
    /** Old one-strike damage: bonuses in percent are shared out between weaker strikes in proportion to it. */
    private static final float FULL_STRIKE = 1000;

    /** Everything here lives on the server thread only. */
    private static final Map<UUID, State> STATES = new HashMap<>();
    private static boolean minorStrike = false;

    private record FlightHit(LivingEntity entity, double progress) {}

    private static class Flight {
        final List<FlightHit> hits;
        final Vec3 end;
        final long until;
        final boolean airDash;
        int age;

        Flight(List<FlightHit> hits, Vec3 end, long until, boolean airDash) {
            this.hits = hits;
            this.end = end;
            this.until = until;
            this.airDash = airDash;
        }
    }

    private static class Storm {
        final ResourceKey<Level> dimension;
        final Vec3 center;
        final double cloudY;
        final double radius;
        final Set<UUID> struck = new HashSet<>();
        int age;
        int extensions;

        Storm(ResourceKey<Level> dimension, Vec3 center, double cloudY, double radius) {
            this.dimension = dimension;
            this.center = center;
            this.cloudY = cloudY;
            this.radius = radius;
        }

        boolean contains(LivingEntity entity) {
            double x = entity.getX() - center.x, z = entity.getZ() - center.z;
            return entity.level().dimension() == dimension && x * x + z * z <= radius * radius
                    && Math.abs(entity.getY() - center.y) <= STORM_HALF_HEIGHT;
        }
    }

    private static class State {
        Flight flight;
        Storm storm;
        LivingEntity chainFrom;
        int gainedThisTick;
        boolean spentThisTick;
        boolean airDashed;
        /** Ticks on the ground during which a fall after the second jump still does not hurt. */
        int softLanding;
        int idle;
        double x, y, z, run;
        long lastTick = -1;
        final Set<LivingEntity> bonusHits = new LinkedHashSet<>();
        final Map<UUID, Long> bonusCooldown = new HashMap<>();
    }

    public Ball(){
        super();
    }

    @Override
    public void dataInit(int vestigeNumber, ChatFormatting color, int specialCharges, int specialCd, int ultimateCharges, int ultimateCd, int specialMaxTime, int ultimateMaxTime, boolean hasDamage, ItemStack stack) {
        super.dataInit(18, ChatFormatting.AQUA, 5, 25, 2, 70, 1, (int) (STORM_TIME / 1000), true, stack);
    }

    private static State state(Player player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> new State());
    }

    public static void forget(Player player) {
        STATES.remove(player.getUUID());
    }

    /** True while a weak strike (cloud, chain, bonus damage) is dealt. It strips Shields less and gives no Radiance. */
    public static boolean isMinorStrike() {
        return minorStrike;
    }

    public static float shieldStrip() {
        return minorStrike ? 0.25f : 1;
    }

    public static boolean isFlying(Player player) {
        State state = STATES.get(player.getUUID());
        return state != null && state.flight != null && player.level().getGameTime() <= state.flight.until;
    }

    public static int getCharge(ItemStack stack) {
        return VPUtil.getNbtI(stack, "VPStatic");
    }

    private static void setCharge(int value, ItemStack stack) {
        VPUtil.setNbt(stack, "VPStatic", Math.max(0, Math.min(MAX_CHARGE, value)));
    }

    private static void addCharge(int amount, Player player, ItemStack stack) {
        int before = getCharge(stack);
        if (before >= MAX_CHARGE)
            return;
        setCharge(before + amount, stack);
        int step = getCharge(stack) / CHARGE_STEP;
        if (step > before / CHARGE_STEP)
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(), SoundRegistry.BALL_CRACKLE.get(), SoundSource.PLAYERS, 0.4f, 0.8f + step * 0.15f);
    }

    /** Charge makes the wearer faster. The modifier is not saved and is touched only when its value changes. */
    public static void updateSpeed(Player player, float charge) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null)
            return;
        double amount = charge <= 0 ? 0 : VPUtil.scalePower(SPEED_BONUS * charge / MAX_CHARGE, 18, player);
        AttributeModifier current = speed.getModifier(ForgeCompat.modifierId(SPEED_ID));
        if (amount <= 0) {
            if (current != null)
                speed.removeModifier(ForgeCompat.modifierId(SPEED_ID));
        } else if (current == null || current.getAmount() != amount) {
                speed.removeModifier(ForgeCompat.modifierId(SPEED_ID));
                speed.addTransientModifier(ForgeCompat.modifier(SPEED_ID, amount, AttributeModifier.Operation.MULTIPLY_BASE));
            }
    }

    public static boolean isInAir(Player player) {
        return !player.onGround() && !player.isPassenger() && !player.isInWater() && !player.isInLava() && !player.onClimbable();
    }

    /** The first landing after the second jump does not hurt. */
    public static boolean useSoftLanding(Player player) {
        State state = STATES.get(player.getUUID());
        if (state == null || state.softLanding <= 0)
            return false;
        state.softLanding = 0;
        return true;
    }

    /** Second jump in the air: twice as long Special for Charge, which deals only a part of its damage. */
    public static void airDash(ServerPlayer player) {
        ItemStack stack = VPUtil.getVestigeStack(Ball.class, player);
        if (stack == null || !(stack.getItem() instanceof Ball ball) || getCharge(stack) <= AIR_DASH_MIN_CHARGE)
            return;
        State state = state(player);
        long now = System.currentTimeMillis();
        if (state.airDashed || !player.isAlive() || player.isSpectator() || player.getAbilities().flying || !isInAir(player) || !VPUtil.canTeleport(player)
                || EntityData.of(player).getLong("VPForbidden") > now || EntityData.of(player).getLong("VPBubble") > now)
            return;
        setCharge(getCharge(stack) - AIR_DASH_COST, stack);
        VPUtil.play(player, SoundRegistry.BOLT.get());
        ball.launch(player, player.level(), stack, true);
        state.airDashed = true;
        state.softLanding = SOFT_LANDING_TICKS;
    }

    /** Called for every incoming damage of the wearer to somebody else. */
    public static void onHit(Player player, LivingEntity entity, DamageSource source) {
        if (minorStrike || player == entity || player.level().isClientSide)
            return;
        ItemStack stack = VPUtil.getVestigeStack(Ball.class, player);
        if (stack == null)
            return;
        State state = state(player);
        boolean lightning = source.is(DamageTypes.LIGHTNING_BOLT);
        // one swing either spends Charge or builds it up, never both; a hit that the target ignores does neither
        if (!state.spentThisTick && !HitWindow.isProtected(entity)) {
            if (!lightning && state.gainedThisTick == 0 && getCharge(stack) >= CHAIN_CHARGE) {
                state.spentThisTick = true;
                setCharge(getCharge(stack) - CHAIN_CHARGE, stack);
                state.chainFrom = entity;
            } else if (state.gainedThisTick < HIT_CHARGE * 2) {
                state.gainedThisTick += HIT_CHARGE;
                addCharge(HIT_CHARGE, player, stack);
            }
        }
        if (lightning)
            return;
        if (state.storm != null && state.storm.contains(player) && state.bonusHits.size() < 64) {
            long now = player.level().getGameTime();
            if (state.bonusCooldown.getOrDefault(entity.getUUID(), 0L) <= now) {
                state.bonusCooldown.put(entity.getUUID(), now + 10);
                state.bonusHits.add(entity);
            }
        }
    }

    /** Stellar: kills inside the storm keep it going. */
    public static void onKill(Player player, LivingEntity entity) {
        State state = STATES.get(player.getUUID());
        if (state == null || state.storm == null || entity == player || state.storm.extensions >= STORM_MAX_EXTENSIONS || !state.storm.contains(entity))
            return;
        ItemStack stack = VPUtil.getVestigeStack(Ball.class, player);
        if (stack == null || !isStellar(stack) || !(stack.getItem() instanceof Ball ball) || ball.timeUlt(stack) <= 0)
            return;
        state.storm.extensions++;
        ball.setTimeUlt(ball.timeUlt(stack) + 1000, stack);
        ball.sendStorm(player, state.storm, stack);
    }

    private static boolean isTarget(Player player, LivingEntity entity) {
        if (entity == player || !entity.isAlive() || entity.isSpectator() || entity instanceof ArmorStand || VPUtil.isProtectedFromHit(player, entity))
            return false;
        return entity instanceof Enemy || entity instanceof Player || entity.getLastHurtByMob() == player || player.getLastHurtMob() == entity
                || (entity instanceof Mob mob && mob.getTarget() == player);
    }

    private static boolean isWet(LivingEntity entity) {
        return entity.isInWaterRainOrBubble() || EntityData.of(entity).getLong("VPWet") > System.currentTimeMillis();
    }

    /** +50% for each piece of armor worn, +10% for each point of armor, +0.1% for each Shield. */
    private static float defenceBonus(LivingEntity entity) {
        float shield = VPUtil.getShield(entity) + VPUtil.getOverShield(entity);
        return 1 + shield * 0.001f + entity.getArmorCoverPercentage() * 2 + entity.getArmorValue() * 0.1f;
    }

    private static Vec3 body(LivingEntity entity) {
        return entity.position().add(0, entity.getBbHeight() * 0.5, 0);
    }

    /**
     * Weak lightning strike. It skips weapon durability and other per-ability costs of VPUtil.dealDamage,
     * and keeps the invulnerability time, so it neither eats the wearer's own hits nor is eaten by them.
     */
    private static void minorStrike(LivingEntity entity, Player player, float percent, int type) {
        if (!entity.isAlive() || VPUtil.isProtectedFromHit(player, entity))
            return;
        int invulnerable = entity.invulnerableTime;
        EntityData.of(entity).putInt("VPDealType", type);
        entity.invulnerableTime = 0;
        minorStrike = true;
        try {
            EntityData.of(player).putBoolean("VPAttacked", true);
            entity.hurt(new DamageSource(player.damageSources().lightningBolt().typeHolder(), player), VPUtil.getAttack(player, true) * percent / 100);
        } finally {
            minorStrike = false;
            entity.invulnerableTime = invulnerable;
        }
    }

    /** Percent of attack of a strike together with its share of the percent damage bonus. */
    private static float sharedPercent(Player player, float base, float multiplier, int type) {
        return VPUtil.scalePower(base * multiplier, 18, player) + (VPUtil.damagePercentBonus(player, type) - 1) * base / FULL_STRIKE;
    }

    private static void slow(LivingEntity entity, Player player) {
        int level = Math.round(VPUtil.scalePower(4f, 18, player)) - 1;
        if (level < 0)
            return;
        entity.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, Math.min(level, 5)), player);
        entity.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 100, Math.min(level, 5)), player);
    }

    /** The farthest free place along the look, walls in between do not matter. */
    private static Vec3 landing(Player player, Vec3 look, double range) {
        Level level = player.level();
        Vec3 start = player.position();
        for (double distance = range; distance >= 1; distance -= 0.5) {
            for (double lift = 0; lift <= 3; lift += 0.5) {
                Vec3 place = start.add(look.scale(distance)).add(0, lift, 0);
                AABB box = player.getDimensions(player.getPose()).makeBoundingBox(place);
                BlockPos pos = BlockPos.containing(place);
                if (box.minY < level.getMinBuildHeight() || box.maxY > level.getMaxBuildHeight() || !level.hasChunkAt(pos)
                        || !level.getWorldBorder().isWithinBounds(box) || level.getFluidState(pos).is(FluidTags.LAVA))
                    continue;
                if (level.noCollision(player, box))
                    return place;
            }
        }
        return start;
    }

    @Override
    public void doSpecial(long seconds, Player player, Level level, ItemStack stack) {
        VPUtil.play(player, SoundRegistry.BOLT.get());
        addCharge(20, player, stack);
        if (player.isAlive())
            launch(player, level, stack, false);
        super.doSpecial(seconds, player, level, stack);
    }

    private void launch(Player player, Level level, ItemStack stack, boolean airDash) {
        State state = state(player);
        finishFlight(player, state, stack);
        Vec3 start = player.position();
        Vec3 end = VPUtil.canTeleport(player) ? landing(player, player.getLookAngle(), airDash ? AIR_DASH_RANGE : FLIGHT_RANGE) : start;
        player.stopRiding();
        player.teleportTo(end.x, end.y, end.z);
        end = player.position();
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();

        Vec3 middle = new Vec3(0, player.getBbHeight() * 0.5, 0);
        Vec3 from = start.add(middle), to = end.add(middle);
        double radius = 1.5 * VPUtil.abilityAreaMultiplier(player, 2, stack);
        double length = from.distanceTo(to);
        List<FlightHit> hits = new ArrayList<>();
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(radius))) {
            if (entity == player || !entity.isAlive() || entity instanceof ArmorStand || VPUtil.isProtectedFromHit(player, entity))
                continue;
            AABB box = entity.getBoundingBox().inflate(radius);
            if (box.contains(from))
                hits.add(new FlightHit(entity, 0));
            else box.clip(from, to).ifPresent(point -> hits.add(new FlightHit(entity, length > 0 ? point.distanceTo(from) / length : 0)));
        }
        state.flight = new Flight(hits, end, level.getGameTime() + FLIGHT_TICKS + 1, airDash);
        PacketHandler.sendToAllAround(new BallFxPacket(BallFxPacket.FLIGHT, player.getId(), FLIGHT_TICKS * 50, getCharge(stack), List.of(start, end)), player);
    }

    private void strikeFlight(Player player, State state, ItemStack stack, double progress) {
        Iterator<FlightHit> iterator = state.flight.hits.iterator();
        while (iterator.hasNext()) {
            FlightHit hit = iterator.next();
            if (hit.progress() > progress)
                continue;
            iterator.remove();
            if (!hit.entity().isAlive() || hit.entity().level() != player.level())
                continue;
            if (state.flight.airDash) {
                minorStrike(hit.entity(), player, (VPUtil.scalePower(500f, 18, player) + VPUtil.damagePercentBonus(player, 2)) * AIR_DASH_DAMAGE, 2);
                slow(hit.entity(), player);
                continue;
            }
            VPUtil.dealDamage(hit.entity(), player, player.damageSources().lightningBolt(), VPUtil.scalePower(500f, 18, player), 2);
            slow(hit.entity(), player);
            VPUtil.addRadiance(Ball.class, VPUtil.getRadianceSpecial(), player);
        }
    }

    private void finishFlight(Player player, State state, ItemStack stack) {
        if (state.flight == null)
            return;
        Flight flight = state.flight;
        strikeFlight(player, state, stack, 1);
        state.flight = null;
        PacketHandler.sendToAllAround(new BallFxPacket(BallFxPacket.BURST, player.getId(), 3, 0, List.of(flight.end.add(0, 0.1, 0))), player);
    }

    @Override
    public void curioTick(SlotContext slotContext, ItemStack stack) {
        super.curioTick(slotContext, stack);
        if (!(slotContext.entity() instanceof ServerPlayer player))
            return;
        // stacks made before the storm existed keep the old one second duration
        if (ultimateDurationBase(stack) != STORM_TIME) {
            setUltimateDurationBase(STORM_TIME, stack);
            applyBonus(stack, player);
        }
        State state = state(player);
        long now = player.level().getGameTime();
        if (state.lastTick == now)
            return;
        if (state.lastTick + 5 < now) {
            state.x = player.getX();
            state.y = player.getY();
            state.z = player.getZ();
            state.idle = 0;
        }
        state.lastTick = now;
        state.gainedThisTick = 0;
        state.spentThisTick = false;
        if (now % 200 == 0)
            state.bonusCooldown.values().removeIf(time -> time <= now);

        double moved = Math.hypot(player.getX() - state.x, player.getZ() - state.z);
        boolean idle = moved < 0.01 && Math.abs(player.getY() - state.y) < 0.01;
        state.x = player.getX();
        state.y = player.getY();
        state.z = player.getZ();
        state.idle = idle ? state.idle + 1 : 0;
        if (state.idle > IDLE_DELAY && state.idle % IDLE_STEP == 0 && getCharge(stack) > 0)
            setCharge(getCharge(stack) - 1, stack);
        if ((state.airDashed || state.softLanding > 0) && !isInAir(player)) {
            state.airDashed = false;
            // the server may see the ground a little earlier than the client reports the fall
            state.softLanding--;
        }
        if (player.isSprinting() && !player.isPassenger() && moved < 3)
            state.run += moved;
        if (state.run >= 4) {
            state.run -= 4;
            addCharge(1, player, stack);
        }
        if (state.flight != null) {
            state.flight.age++;
            if (state.flight.age >= FLIGHT_TICKS)
                finishFlight(player, state, stack);
            else strikeFlight(player, state, stack, state.flight.age / (double) FLIGHT_TICKS);
        }
        if (!state.bonusHits.isEmpty())
            bonusHits(player, state);
        if (state.chainFrom != null)
            chain(player, state, stack);
        if (state.storm != null && !isUltimateActive(stack))
            stopStorm(player, state);
        updateSpeed(player, getCharge(stack));
    }

    private void bonusHits(Player player, State state) {
        List<LivingEntity> targets = new ArrayList<>(state.bonusHits);
        state.bonusHits.clear();
        float percent = VPUtil.scalePower(60f, 18, player) * (1 + (VPUtil.damagePercentBonus(player, 1) - 1) / 100);
        List<Vec3> arcs = new ArrayList<>();
        for (LivingEntity entity : targets) {
            if (!entity.isAlive() || entity.level() != player.level())
                continue;
            minorStrike(entity, player, percent, 1);
            if (arcs.size() < 32) {
                arcs.add(player.position().add(0, player.getBbHeight() * 0.7, 0));
                arcs.add(body(entity));
            }
        }
        sendArcs(player, arcs, 0.03f);
    }

    private void chain(Player player, State state, ItemStack stack) {
        LivingEntity from = state.chainFrom;
        state.chainFrom = null;
        if (from.level() != player.level())
            return;
        int limit = isWet(from) ? 6 : 3;
        double range = 10 * VPUtil.abilityAreaMultiplier(player, 1, stack);
        float percent = sharedPercent(player, 150, 1, 1);
        List<LivingEntity> free = new ArrayList<>(player.level().getEntitiesOfClass(LivingEntity.class, from.getBoundingBox().inflate(range * 2), entity -> entity != from && isTarget(player, entity)));
        List<Vec3> arcs = new ArrayList<>();
        arcs.add(player.position().add(0, player.getBbHeight() * 0.7, 0));
        arcs.add(body(from));
        LivingEntity last = from;
        List<LivingEntity> targets = new ArrayList<>(List.of(from));
        while (targets.size() < limit && !free.isEmpty()) {
            LivingEntity current = last;
            LivingEntity next = Collections.min(free, Comparator.comparingDouble(entity -> entity.distanceToSqr(current)));
            if (next.distanceToSqr(current) > range * range)
                break;
            free.remove(next);
            targets.add(next);
            arcs.add(body(current));
            arcs.add(body(next));
            last = next;
        }
        for (LivingEntity entity : targets)
            minorStrike(entity, player, percent, 1);
        player.level().playSound(null, from.getX(), from.getY(), from.getZ(), SoundRegistry.BALL_STRIKE.get(), SoundSource.PLAYERS, 0.8f, 0.9f + player.getRandom().nextFloat() * 0.25f);
        sendArcs(player, arcs, 0.08f);
    }

    private static void sendArcs(Player player, List<Vec3> arcs, float width) {
        if (!arcs.isEmpty())
            PacketHandler.sendToAllAround(new BallFxPacket(BallFxPacket.ARCS, player.getId(), width, 0, arcs), player);
    }

    @Override
    public void doUltimate(long seconds, Player player, Level level, ItemStack stack) {
        VPUtil.play(player, SoundRegistry.BOLT.get());
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1, 0.7f);
        Vec3 eye = player.getEyePosition();
        HitResult ceiling = level.clip(new ClipContext(eye, player.position().add(0, 12, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double cloudY = ceiling.getType() == HitResult.Type.MISS ? player.getY() + 12 : Math.max(player.getY() + 3, ceiling.getLocation().y - 1);
        State state = state(player);
        state.storm = new Storm(level.dimension(), player.position(), cloudY, STORM_RADIUS * VPUtil.abilityAreaMultiplier(player, 3, stack));
        sendStorm(player, state.storm, stack);
        super.doUltimate(seconds, player, level, stack);
    }

    private void sendStorm(Player player, Storm storm, ItemStack stack) {
        long left = Math.max(0, timeUlt(stack) - System.currentTimeMillis());
        PacketHandler.sendToAllAround(new BallFxPacket(BallFxPacket.STORM, player.getId(), (float) storm.radius, left,
                List.of(storm.center, new Vec3(storm.center.x, storm.cloudY, storm.center.z))), player);
    }

    private void stopStorm(Player player, State state) {
        state.storm = null;
        PacketHandler.sendToAllAround(new BallFxPacket(BallFxPacket.STOP, player.getId(), 0, 0, List.of()), player);
    }

    private static List<LivingEntity> stormTargets(Player player, Storm storm) {
        return player.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(storm.center, storm.center).inflate(storm.radius, STORM_HALF_HEIGHT, storm.radius),
                entity -> storm.contains(entity) && isTarget(player, entity));
    }

    @Override
    public void whileUltimate(Player player, ItemStack stack) {
        super.whileUltimate(player, stack);
        State state = STATES.get(player.getUUID());
        if (state == null || state.storm == null)
            return;
        Storm storm = state.storm;
        if (player.level().dimension() != storm.dimension) {
            stopStorm(player, state);
            return;
        }
        storm.age++;
        if (storm.age % 20 == 0)
            sendStorm(player, storm, stack);
        if (storm.age % 10 == 0)
            pulse(player, storm, stack);
    }

    private static int priority(LivingEntity entity) {
        int priority = 0;
        if (VPUtil.getShield(entity) + VPUtil.getOverShield(entity) > 0) priority += 4;
        if (entity.getArmorValue() > 0) priority += 2;
        if (isWet(entity)) priority++;
        return priority;
    }

    private static Vec3 cloudPoint(Storm storm, LivingEntity entity) {
        double x = entity.getRandom().nextGaussian() * 1.5, z = entity.getRandom().nextGaussian() * 1.5;
        return new Vec3(entity.getX() + x, Math.max(storm.cloudY, entity.getY() + entity.getBbHeight() + 1), entity.getZ() + z);
    }

    private void pulse(Player player, Storm storm, ItemStack stack) {
        List<LivingEntity> all = stormTargets(player, storm);
        if (all.isEmpty())
            return;
        List<LivingEntity> targets = new ArrayList<>(all);
        targets.sort(Comparator.<LivingEntity>comparingInt(entity -> -priority(entity)).thenComparingDouble(entity -> entity.distanceToSqr(player)));
        if (targets.size() > STORM_TARGETS)
            targets = new ArrayList<>(targets.subList(0, STORM_TARGETS));
        boolean stellar = isStellar(stack);
        List<Vec3> arcs = new ArrayList<>(), conducted = new ArrayList<>();
        Set<LivingEntity> touched = new HashSet<>(targets);
        for (LivingEntity entity : targets) {
            boolean wet = isWet(entity);
            float bonus = defenceBonus(entity);
            arcs.add(cloudPoint(storm, entity));
            arcs.add(entity.position().add(0, entity.getBbHeight() * 0.8, 0));
            minorStrike(entity, player, sharedPercent(player, 60, bonus, 3), 3);
            if (storm.struck.add(entity.getUUID())) {
                VPUtil.addRadiance(Ball.class, VPUtil.getRadianceUltimate(), player);
                if (stellar && wet)
                    VPUtil.dealParagonDamage(entity, player, VPUtil.scalePower((bonus - 1) * 10, 18, player), 3, true);
            }
            if (!stellar || !wet)
                continue;
            int count = 0;
            for (LivingEntity other : all) {
                if (count >= 3)
                    break;
                if (touched.contains(other) || !isWet(other) || other.distanceToSqr(entity) > 64)
                    continue;
                touched.add(other);
                count++;
                conducted.add(body(entity));
                conducted.add(body(other));
                minorStrike(other, player, sharedPercent(player, 30, defenceBonus(other), 3), 3);
            }
        }
        addCharge(1, player, stack);
        LivingEntity first = targets.get(0);
        player.level().playSound(null, first.getX(), first.getY(), first.getZ(), SoundRegistry.BALL_STRIKE.get(), SoundSource.PLAYERS, 0.8f, 0.7f + player.getRandom().nextFloat() * 0.2f);
        sendArcs(player, arcs, 0.12f);
        sendArcs(player, conducted, 0.05f);
    }

    /** The cloud bursts: all Charge turns into one discharge over the whole zone. */
    @Override
    public void ultimateEnds(Player player, ItemStack stack) {
        State state = STATES.get(player.getUUID());
        if (state != null && state.storm != null) {
            Storm storm = state.storm;
            state.storm = null;
            if (storm.dimension == player.level().dimension()) {
                int charge = getCharge(stack);
                boolean stellar = isStellar(stack);
                List<Vec3> arcs = new ArrayList<>();
                for (LivingEntity entity : stormTargets(player, storm)) {
                    float bonus = defenceBonus(entity);
                    boolean wet = isWet(entity);
                    float base = 100 + 3 * charge;
                    if (arcs.size() < 64) {
                        arcs.add(cloudPoint(storm, entity));
                        arcs.add(entity.position());
                    }
                    VPUtil.dealDamage(entity, player, player.damageSources().lightningBolt(), sharedPercent(player, base, bonus, 3) - VPUtil.damagePercentBonus(player, 3), 3);
                    if (stellar && wet)
                        VPUtil.dealParagonDamage(entity, player, VPUtil.scalePower((bonus - 1) * 10, 18, player), 3, true);
                }
                setCharge(0, stack);
                player.level().playSound(null, storm.center.x, storm.center.y, storm.center.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 2, 0.6f);
                VPUtil.play(player, SoundRegistry.BOLT.get());
                PacketHandler.sendToAllAround(new BallFxPacket(BallFxPacket.FINALE, player.getId(), (float) storm.radius, charge, arcs), player);
            }
        }
        super.ultimateEnds(player, stack);
    }

    @Override
    public void curioSucks(Player player, ItemStack stack) {
        super.curioSucks(player, stack);
        if (player.level().isClientSide)
            return;
        updateSpeed(player, 0);
        State state = STATES.remove(player.getUUID());
        if (state != null && state.storm != null)
            stopStorm(player, state);
        if (!isTripleStellar(stack))
            setCharge(0, stack);
    }
}
