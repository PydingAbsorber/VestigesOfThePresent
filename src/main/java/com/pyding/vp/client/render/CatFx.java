package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.pyding.vp.client.sounds.SoundRegistry;
import com.pyding.vp.network.packets.CatFxPacket;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;

import java.util.*;

/** Client side of the Cat Ears: claws, wounds, blood, the pack of clones and everything they leave behind. */
@Mod.EventBusSubscriber(modid = "vp", value = Dist.CLIENT)
public abstract class CatFx extends RenderType {
    private static final ResourceLocation ATLAS = new ResourceLocation("vp", "textures/entity/cat_fx.png");
    private static final RenderType GLOW = atlas("vp_cat_glow", LIGHTNING_TRANSPARENCY);
    private static final RenderType SPRITE = atlas("vp_cat_sprite", TRANSLUCENT_TRANSPARENCY);

    // cells of the atlas, 8 in a row
    private static final int CLAW = 0, SOFT = 7, BURST = 8, DROP = 14, PAW = 16, EYE = 17, HEART = 18, SMOKE = 19, RING = 23, SCRATCH = 24, SPARKLE = 25, RIBBON = 28, SOLID = 31;
    private static final int CLAW_FRAMES = 7, BURST_FRAMES = 6, SMOKE_FRAMES = 4;
    /** Neon color of every clone. */
    static final int[] HUES = {0xFF4FA0, 0xFFA02E, 0xFFDD3C, 0xFF5648, 0xD45CFF, 0xFF7AC8, 0x4FE3FF, 0xFFC46B, 0x9B7BFF};
    private static final int OWNER_HUE = 0xFFC83C, BLOOD = 0xFF2347;
    private static final double VIEW_DISTANCE = 96;
    private static final int TRAIL_LIFE = 650, MAX_BITS = 900, MAX_DECALS = 400;

    /** One clone. In the Ultimate it follows the runs of the server, otherwise it sits and walks behind the wearer. */
    static class Clone {
        final int number;
        Vec3 pos, old, from, to, shift = Vec3.ZERO;
        long legStart, legTime;
        boolean running;
        float yaw, oldYaw, walk, oldWalk, step, alpha;
        final Trail trail = new Trail();

        Clone(int number, Vec3 pos) {
            this.number = number;
            this.pos = this.old = this.from = this.to = pos;
        }

        int hue() {
            return HUES[number % HUES.length];
        }

        Vec3 at(long now, float partial) {
            if (!running) return old.lerp(pos, partial);
            double progress = legTime <= 0 ? 1 : Mth.clamp((now - legStart) / (double) legTime, 0, 1);
            double hop = Math.min(0.9, from.distanceTo(to) * 0.07) * Math.sin(Math.PI * progress);
            return from.lerp(to, progress).add(shift.scale(1 - progress)).add(0, hop, 0);
        }
    }

    private static class Trail {
        final ArrayDeque<Vec3> points = new ArrayDeque<>();
        final ArrayDeque<Long> times = new ArrayDeque<>();
        Vec3 lastPaw;
        boolean leftPaw;

        void add(Vec3 pos, long time) {
            Vec3 last = points.peekLast();
            if (last != null && last.distanceToSqr(pos) < 0.04) return;
            if (last != null && last.distanceToSqr(pos) > 400) clear();
            points.addLast(pos);
            times.addLast(time);
        }

        void expire(long time) {
            while (!times.isEmpty() && time - times.peekFirst() > TRAIL_LIFE) {
                times.removeFirst();
                points.removeFirst();
            }
        }

        void clear() {
            points.clear();
            times.clear();
        }
    }

    /** Everything around one wearer. */
    private static class Pack {
        Player player;
        int idle, running, prey = -1;
        long zoomiesUntil, frozenUntil, seen, clock, lastFrame = Util.getMillis();
        final List<Clone> clones = new ArrayList<>();
        final Trail trail = new Trail();

        /** The time of trails stands still while everybody is frozen. */
        long clock(long now) {
            if (now > frozenUntil) clock += now - lastFrame;
            lastFrame = now;
            return clock;
        }
    }

    private static class Wound {
        int count;
        final long[] born = new long[16];
    }

    private record Slash(int entity, Vec3 at, Vec3 from, float size, float roll, boolean mirrored, long born, int life) {}
    private record Burst(Vec3 at, float size, float roll, long born) {}
    private record Wave(Vec3 at, float radius, int color, boolean flat, long born, int life) {}
    private record Decal(Vec3 at, float yaw, int cell, float size, int color, boolean glow, long born, int life) {}
    private record Ghost(int player, Vec3 at, float yaw, long born, int life, int color) {}
    private record Run(Vec3 start, Vec3 end, Vec3 around, long born, int time, float yaw, float pitch) {
        double progress(long now) {
            double part = Mth.clamp((now - born) / (double) time, 0, 1);
            return part * part * (3 - 2 * part);
        }

        Vec3 at(double part) {
            if (around == null) return start.lerp(end, part);
            Vec3 a = start.subtract(around), b = end.subtract(around);
            double first = Math.atan2(a.z, a.x), turn = Math.atan2(b.z, b.x) - first;
            if (turn > Math.PI) turn -= Math.PI * 2;
            if (turn < -Math.PI) turn += Math.PI * 2;
            double angle = first + turn * part, radius = Mth.lerp(part, a.horizontalDistance(), b.horizontalDistance());
            return new Vec3(around.x + Math.cos(angle) * radius, Mth.lerp(part, start.y, end.y), around.z + Math.sin(angle) * radius);
        }
    }

    /** Own particle. */
    private static class Bit {
        Vec3 pos, old, speed;
        int age, life, cell, frames = 1, color;
        float size, grow, gravity, drag = 0.93F, roll, spin;
        boolean glow, blood;
    }

    private static final Map<Integer, Pack> PACKS = new HashMap<>();
    private static final Map<Integer, Wound> WOUNDS = new HashMap<>();
    private static final Map<Integer, Run> RUNS = new HashMap<>();
    private static final List<Slash> SLASHES = new ArrayList<>();
    private static final List<Burst> BURSTS = new ArrayList<>();
    private static final List<Wave> WAVES = new ArrayList<>();
    private static final List<Decal> DECALS = new ArrayList<>();
    private static final List<Ghost> GHOSTS = new ArrayList<>();
    private static final List<Bit> BITS = new ArrayList<>();
    private static ClientLevel level;
    private static long shakeStart, shakeEnd;
    private static float shakePower, rage, oldRage;

    private CatFx() {
        super("vp_cat_fx", DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 256, false, false, () -> {}, () -> {});
    }

    private static RenderType atlas(String name, TransparencyStateShard transparency) {
        return RenderType.create(name, DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS, 65536, false, false,
                CompositeState.builder()
                        .setShaderState(new ShaderStateShard(GameRenderer::getPositionTexColorShader))
                        .setTextureState(new TextureStateShard(ATLAS, false, false))
                        .setTransparencyState(transparency)
                        .setCullState(NO_CULL)
                        .setDepthTestState(LEQUAL_DEPTH_TEST)
                        .setWriteMaskState(COLOR_WRITE)
                        .createCompositeState(false));
    }

    // ---------------------------------------------------------------- packets

    public static void receive(CatFxPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        checkLevel(mc);
        long now = Util.getMillis();
        List<Vec3> points = packet.points();
        List<Integer> data = packet.data();
        Entity entity = level.getEntity(packet.entity());
        RandomSource random = level.random;
        switch (packet.kind()) {
            case CatFxPacket.STATE -> {
                if (data.size() < 4 || !(entity instanceof Player player)) return;
                Pack pack = pack(player, now);
                pack.seen = now;
                pack.idle = data.get(0);
                pack.prey = data.get(1);
                pack.zoomiesUntil = data.get(2) > 0 ? now + data.get(2) : 0;
                pack.running = data.get(3);
            }
            case CatFxPacket.CUTS -> {
                int count = (int) packet.value();
                if (count <= 0) {
                    WOUNDS.remove(packet.entity());
                    return;
                }
                Wound wound = WOUNDS.computeIfAbsent(packet.entity(), id -> new Wound());
                for (int i = wound.count; i < count && i < wound.born.length; i++) wound.born[i] = now;
                wound.count = Math.min(count, wound.born.length);
            }
            case CatFxPacket.SLASH -> {
                if (entity == null || points.isEmpty()) return;
                int number = (int) packet.value();
                Vec3 face = entity.position().add(0, entity.getBbHeight() * 0.8, 0), way = points.get(0).subtract(face);
                way = way.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : way.normalize();
                Vec3 at = face.add(way.scale(entity.getBbWidth() * 0.55 + 0.1));
                float size = Mth.clamp(entity.getBbHeight() * 0.6F, 0.9F, 3.5F);
                SLASHES.add(new Slash(packet.entity(), at, points.get(0), size, number == 2 ? 48 : number * 14 - 6, number % 2 == 1, now, 330));
                blood(at, way, 12, 0.24);
                bit(at, Vec3.ZERO, SPARKLE, 0xFFE4EA, size * 0.55F, 4, true).spin = 9;
                shake(at, 260, 0.9F);
            }
            case CatFxPacket.SCRATCH -> {
                if (points.isEmpty()) return;
                SLASHES.add(new Slash(-1, points.get(0), null, 1.15F, packet.value(), packet.value() > 180, now, 260));
                blood(points.get(0), new Vec3(0, 0.6, 0), 5, 0.2);
            }
            case CatFxPacket.RUN -> {
                if (points.size() < 2) return;
                float yaw = entity == null ? 0 : entity.getYRot(), pitch = entity == null ? 0 : entity.getXRot();
                Run run = new Run(points.get(0), points.get(1), points.size() > 2 ? points.get(2) : null, now, Math.max(1, (int) packet.value()), yaw, pitch);
                RUNS.put(packet.entity(), run);
                smoke(run.start, 0xFFD9A0, 7, 0.45F);
                for (int i = 1; i < 6; i++) {
                    Vec3 spot = run.at(i / 6D), next = run.at(i / 6D + 0.05);
                    GHOSTS.add(new Ghost(packet.entity(), spot, yaw(next.subtract(spot)), now + (long) (run.time * i / 6F), 340, HUES[i % HUES.length]));
                }
            }
            case CatFxPacket.LEGS -> {
                if (!(entity instanceof Player player)) return;
                Pack pack = pack(player, now);
                pack.seen = now;
                for (int i = 0; i * 3 + 2 < data.size() && i * 2 + 1 < points.size(); i++) {
                    int number = data.get(i * 3);
                    if (number < 0 || number >= 16) continue;
                    pack.running = Math.max(pack.running, number + 1);
                    fill(pack, pack.running);
                    leg(pack, pack.clones.get(number), points.get(i * 2), points.get(i * 2 + 1), data.get(i * 3 + 1) * 50L, now);
                    if (data.get(i * 3 + 2) == 1) {
                        // the next wall will be hit when this run ends, the previous one has just been left
                        smoke(points.get(i * 2), 0xFFFFFF, 2, 0.3F);
                    }
                }
            }
            case CatFxPacket.BLOODLOSS -> {
                if (points.isEmpty()) return;
                Vec3 at = points.get(0);
                float size = Mth.clamp(packet.value(), 1, 9);
                WOUNDS.remove(packet.entity());
                BURSTS.add(new Burst(at, size * 0.85F, random.nextFloat() * 360, now));
                BURSTS.add(new Burst(at, size * 0.55F, random.nextFloat() * 360, now + 70));
                WAVES.add(new Wave(at, size * 1.15F, BLOOD, false, now, 380));
                blood(at, Vec3.ZERO, 26 + (int) (size * 6), 0.3 + size * 0.03);
                smoke(at, 0x8E1024, 8, size * 0.3F);
                for (int i = 0; i < 3; i++) SLASHES.add(new Slash(-1, at, null, size * 0.75F, i * 60 + random.nextInt(30), i == 1, now + i * 35L, 300));
                shake(at, 380, 1.1F + size * 0.1F);
            }
            case CatFxPacket.FREEZE -> {
                Pack pack = PACKS.get(packet.entity());
                if (pack == null) return;
                pack.frozenUntil = now + (long) packet.value();
                pack.zoomiesUntil = 0;
                WAVES.add(new Wave(pack.player.position().add(0, 0.1, 0), 7, 0xFFFFFF, true, now, 420));
            }
            case CatFxPacket.FINALE -> {
                if (points.isEmpty()) return;
                Vec3 at = points.get(0).add(0, 0.12, 0);
                Pack pack = PACKS.get(packet.entity());
                if (pack != null) pack.frozenUntil = 0;
                WAVES.add(new Wave(at, packet.value(), 0xFF4FA0, true, now, 750));
                WAVES.add(new Wave(at, packet.value() * 0.75F, OWNER_HUE, true, now + 90, 700));
                DECALS.add(new Decal(ground(at), pack == null ? 0 : pack.player.getYRot(), PAW, 3.6F, 0xE0609C, true, now, 1200));
                shake(at, 700, 2.2F);
            }
            case CatFxPacket.NINE_LIVES -> {
                if (points.isEmpty()) return;
                Vec3 at = points.get(0), middle = at.add(0, 0.9, 0);
                GHOSTS.add(new Ghost(packet.entity(), at, entity == null ? 0 : entity.getYRot(), now, 1300, 0xBFF4FF));
                WAVES.add(new Wave(middle, 3, 0xBFF4FF, false, now, 500));
                smoke(middle, 0xE8FBFF, 12, 0.6F);
                for (int i = 0; i < 18; i++) {
                    Bit bit = bit(middle, spread(random, 0.22), SPARKLE + random.nextInt(2), i % 2 == 0 ? 0xBFF4FF : OWNER_HUE, 0.16F + random.nextFloat() * 0.16F, 16 + random.nextInt(14), true);
                    bit.gravity = -0.004F;
                }
                shake(middle, 350, 1.2F);
            }
            default -> {}
        }
    }

    private static Pack pack(Player player, long now) {
        Pack pack = PACKS.computeIfAbsent(player.getId(), id -> new Pack());
        pack.player = player;
        return pack;
    }

    private static void fill(Pack pack, int count) {
        while (pack.clones.size() < count) {
            Clone clone = new Clone(pack.clones.size(), pack.player.position());
            clone.yaw = clone.oldYaw = pack.player.getYRot();
            pack.clones.add(clone);
            smoke(clone.pos.add(0, 0.5, 0), clone.hue(), 5, 0.45F);
        }
    }

    private static void leg(Pack pack, Clone clone, Vec3 from, Vec3 to, long time, long now) {
        Vec3 shown = clone.at(now, 1);
        clone.shift = shown.distanceToSqr(from) > 64 ? Vec3.ZERO : shown.subtract(from);
        clone.trail.add(shown.add(0, 0.55, 0), pack.clock);
        clone.from = from;
        clone.to = to;
        clone.legStart = now;
        clone.legTime = time;
        clone.running = true;
        if (to.subtract(from).horizontalDistanceSqr() > 0.01) clone.yaw = clone.oldYaw = yaw(to.subtract(from));
    }

    private static float yaw(Vec3 way) {
        return (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90;
    }

    private static void checkLevel(Minecraft mc) {
        if (level == mc.level) return;
        level = mc.level;
        PACKS.clear();
        WOUNDS.clear();
        RUNS.clear();
        SLASHES.clear();
        BURSTS.clear();
        WAVES.clear();
        DECALS.clear();
        GHOSTS.clear();
        BITS.clear();
        shakeEnd = 0;
    }

    // ---------------------------------------------------------------- particles

    private static Vec3 spread(RandomSource random, double power) {
        return new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).scale(power * (0.35 + random.nextDouble() * 0.65));
    }

    private static Bit bit(Vec3 pos, Vec3 speed, int cell, int color, float size, int life, boolean glow) {
        Bit bit = new Bit();
        bit.pos = bit.old = pos;
        bit.speed = speed;
        bit.cell = cell;
        bit.color = color;
        bit.size = size;
        bit.life = life;
        bit.glow = glow;
        if (BITS.size() < MAX_BITS) BITS.add(bit);
        return bit;
    }

    private static void blood(Vec3 at, Vec3 way, int count, double power) {
        RandomSource random = level.random;
        for (int i = 0; i < count; i++) {
            Vec3 speed = spread(random, power).add(way.scale(power * 0.6)).add(0, power * 0.35, 0);
            Bit bit = bit(at, speed, DROP, 0xFFFFFF, 0.05F + random.nextFloat() * 0.09F, 16 + random.nextInt(18), false);
            bit.gravity = 0.035F;
            bit.drag = 0.95F;
            bit.blood = true;
        }
    }

    private static void smoke(Vec3 at, int color, int count, float size) {
        RandomSource random = level.random;
        for (int i = 0; i < count; i++) {
            Bit bit = bit(at.add(spread(random, size * 0.4)), spread(random, 0.05).add(0, 0.02, 0), SMOKE, color, size * (0.6F + random.nextFloat() * 0.6F), 12 + random.nextInt(9), false);
            bit.frames = SMOKE_FRAMES;
            bit.grow = 0.03F;
            bit.drag = 0.88F;
            bit.roll = random.nextInt(4) * 90;
        }
    }

    private static void shake(Vec3 at, int time, float power) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        float near = (float) Mth.clamp(1.2 - mc.player.position().distanceTo(at) / 16, 0, 1);
        long now = Util.getMillis();
        if (near <= 0 || shakeEnd > now && shakePower * (shakeEnd - now) / (shakeEnd - shakeStart) > power * near) return;
        shakeStart = now;
        shakeEnd = now + time;
        shakePower = power * near;
    }

    private static Vec3 ground(Vec3 at) {
        BlockHitResult hit = level.clip(new ClipContext(at.add(0, 0.6, 0), at.add(0, -2.5, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, Minecraft.getInstance().player));
        return hit.getType() == HitResult.Type.MISS ? at : hit.getLocation().add(0, 0.02, 0);
    }

    /** Neon paw prints along the way. */
    private static void paws(Trail trail, Vec3 pos, float yaw, int color, long now) {
        if (trail.lastPaw != null && trail.lastPaw.distanceToSqr(pos) < 0.7 || DECALS.size() >= MAX_DECALS) return;
        trail.lastPaw = pos;
        trail.leftPaw = !trail.leftPaw;
        Vec3 side = Vec3.directionFromRotation(0, yaw + (trail.leftPaw ? 90 : -90)).scale(0.2);
        Vec3 ground = ground(pos.add(side));
        if (Math.abs(ground.y - pos.y) < 0.6 && ground.y != pos.y + side.y)
            DECALS.add(new Decal(ground.add(0, trail.leftPaw ? 0.003 : 0, 0), yaw, PAW, 0.2F, color, true, now, 1400));
    }

    private static void tickBits(long now) {
        for (Iterator<Bit> iterator = BITS.iterator(); iterator.hasNext(); ) {
            Bit bit = iterator.next();
            if (++bit.age >= bit.life) {
                iterator.remove();
                continue;
            }
            bit.old = bit.pos;
            Vec3 next = bit.pos.add(bit.speed);
            if (bit.blood) {
                BlockPos block = BlockPos.containing(next);
                if (!level.getBlockState(block).getCollisionShape(level, block).isEmpty()) {
                    // a drop that falls leaves a spot
                    if (bit.speed.y < 0 && DECALS.size() < MAX_DECALS) {
                        Vec3 spot = ground(bit.pos);
                        if (spot.y != bit.pos.y) DECALS.add(new Decal(spot.add(0, level.random.nextDouble() * 0.005, 0), level.random.nextFloat() * 360, BURST + 2, bit.size * 2.4F, 0xC04050, false, now, 2600));
                    }
                    iterator.remove();
                    continue;
                }
            }
            bit.pos = next;
            bit.speed = bit.speed.scale(bit.drag).add(0, -bit.gravity, 0);
            bit.size += bit.grow;
            bit.roll += bit.spin;
        }
    }

    // ---------------------------------------------------------------- ticks

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        checkLevel(mc);
        if (level == null || mc.player == null || mc.isPaused()) return;
        long now = Util.getMillis();
        SLASHES.removeIf(slash -> now > slash.born + slash.life);
        BURSTS.removeIf(burst -> now > burst.born + 480);
        WAVES.removeIf(wave -> now > wave.born + wave.life);
        DECALS.removeIf(decal -> now > decal.born + decal.life);
        GHOSTS.removeIf(ghost -> now > ghost.born + ghost.life);
        RUNS.values().removeIf(run -> now > run.born + run.time + 50);
        tickBits(now);

        for (Iterator<Map.Entry<Integer, Wound>> iterator = WOUNDS.entrySet().iterator(); iterator.hasNext(); ) {
            Map.Entry<Integer, Wound> entry = iterator.next();
            Entity entity = level.getEntity(entry.getKey());
            if (entity == null || !entity.isAlive()) {
                iterator.remove();
                continue;
            }
            if (level.random.nextInt(14) < entry.getValue().count) {
                Vec3 spot = mark(entity, level.random.nextInt(entry.getValue().count), 1).at;
                Bit bit = bit(spot, new Vec3(0, -0.02, 0), DROP, 0xFFFFFF, 0.05F + level.random.nextFloat() * 0.03F, 24, false);
                bit.gravity = 0.03F;
                bit.blood = true;
            }
        }
        float target = 0;
        for (Iterator<Pack> iterator = PACKS.values().iterator(); iterator.hasNext(); ) {
            Pack pack = iterator.next();
            if (pack.player.isRemoved() || pack.player.level() != level || now - pack.seen > 5000) {
                for (Clone clone : pack.clones) smoke(clone.pos.add(0, 0.5, 0), clone.hue(), 5, 0.45F);
                iterator.remove();
                continue;
            }
            tickPack(pack, now);
            if (pack.player == mc.player && now < pack.zoomiesUntil) target = 1;
            if (pack.player.distanceToSqr(mc.player) < 1024 && level.random.nextInt(12) == 0) love(pack.player);
        }
        oldRage = rage;
        rage += (target - rage) * 0.2F;
    }

    private static void love(Player player) {
        List<Villager> villagers = level.getEntitiesOfClass(Villager.class, player.getBoundingBox().inflate(6));
        if (villagers.isEmpty()) return;
        Villager villager = villagers.get(level.random.nextInt(villagers.size()));
        Bit bit = bit(villager.position().add(level.random.nextGaussian() * 0.25, villager.getBbHeight() + 0.25, level.random.nextGaussian() * 0.25), new Vec3(0, 0.035, 0), HEART, 0xFFFFFF, 0.16F, 26, false);
        bit.drag = 0.97F;
    }

    private static void tickPack(Pack pack, long now) {
        Player player = pack.player;
        boolean zoomies = now < pack.zoomiesUntil, frozen = now < pack.frozenUntil, ultimate = pack.running > 0;
        long clock = pack.clock;
        fill(pack, Math.max(pack.idle, pack.running));
        while (pack.clones.size() > Math.max(pack.idle, pack.running)) {
            Clone clone = pack.clones.remove(pack.clones.size() - 1);
            smoke(clone.pos.add(0, 0.5, 0), clone.hue(), 7, 0.5F);
        }
        for (Clone clone : pack.clones) {
            clone.alpha = Math.min(1, clone.alpha + 0.12F);
            clone.oldYaw = clone.yaw;
            clone.oldWalk = clone.walk;
            if (ultimate) {
                Vec3 at = clone.at(now, 1);
                clone.old = clone.pos;
                clone.pos = at;
                if (!frozen) {
                    clone.trail.add(at.add(0, 0.55, 0), clock);
                    paws(clone.trail, at, clone.yaw, clone.hue(), now);
                    if (level.random.nextInt(5) == 0) bit(at.add(spread(level.random, 0.3)).add(0, 0.6, 0), Vec3.ZERO, SPARKLE + 1, clone.hue(), 0.13F, 9, true);
                }
            } else idle(pack, clone);
            clone.trail.expire(clock);
        }
        double moved = Math.hypot(player.getX() - player.xo, player.getZ() - player.zo);
        Run run = RUNS.get(player.getId());
        if (run != null) pack.trail.add(run.at(run.progress(now)).add(0, 0.6, 0), clock);
        else if (zoomies && moved < 8) {
            pack.trail.add(player.position().add(0, player.getBbHeight() * 0.5, 0), clock);
            if (moved > 0.1) {
                paws(pack.trail, player.position(), player.yBodyRot, OWNER_HUE, now);
                int pause = moved > 0.45 ? 6 : 8;
                if (player.tickCount % pause == 0)
                    level.playLocalSound(player.getX(), player.getY(), player.getZ(), SoundRegistry.CAT_GALLOP.get(), SoundSource.PLAYERS, 0.7F, 0.92F + level.random.nextFloat() * 0.2F, false);
            }
        }
        pack.trail.expire(clock);
    }

    /** Between hunts clones trot after the wearer and sit down as soon as they stop. */
    private static void idle(Pack pack, Clone clone) {
        Player player = pack.player;
        if (clone.running) {
            clone.running = false;
            clone.old = clone.pos;
        }
        // a wedge: nobody stands right behind the wearer, where the camera is
        int row = clone.number / 2;
        double side = (clone.number % 2 == 0 ? 1 : -1) * (1.5 + row * 0.8), back = 0.5 + row * 0.95;
        Vec3 behind = Vec3.directionFromRotation(0, player.yBodyRot + 180), right = Vec3.directionFromRotation(0, player.yBodyRot + 90);
        Vec3 slot = player.position().add(behind.scale(back)).add(right.scale(side));
        clone.old = clone.pos;
        if (clone.pos.distanceToSqr(player.position()) > 400) {
            clone.pos = clone.old = slot;
            clone.trail.clear();
        }
        Vec3 way = slot.subtract(clone.pos).multiply(1, 0, 1);
        double distance = way.length();
        // they do not follow every turn of the head
        boolean go = distance > (clone.walk > 0.2F ? 0.25 : 1.3);
        Vec3 step = go ? way.scale(Math.min(0.24, 0.75 / Math.max(distance, 0.1))) : Vec3.ZERO;
        Vec3 next = clone.pos.add(step);
        double floor = player.getY();
        BlockHitResult hit = level.clip(new ClipContext(new Vec3(next.x, Math.max(player.getY(), clone.pos.y) + 1.1, next.z), new Vec3(next.x, player.getY() - 4, next.z), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.MISS && !hit.isInside()) floor = hit.getLocation().y;
        clone.pos = new Vec3(next.x, Mth.lerp(0.5, clone.pos.y, floor), next.z);
        clone.from = clone.to = clone.pos;
        clone.shift = Vec3.ZERO;
        clone.walk += ((go && step.length() > 0.03 ? 1 : 0) - clone.walk) * 0.35F;
        clone.step += (float) step.length() * 2.6F;
        float yaw = go && step.length() > 0.05 ? yaw(step) : player.getYRot();
        clone.yaw = clone.yaw + Mth.wrapDegrees(yaw - clone.yaw) * 0.3F;
    }

    // ---------------------------------------------------------------- movement, camera, screen

    /** The local player is in the Ultimate. */
    public static boolean isRunningWild(Player player) {
        Pack pack = PACKS.get(player.getId());
        return pack != null && Util.getMillis() < pack.zoomiesUntil;
    }

    /** How far the camera lags behind the wearer who has already been moved. */
    public static Vec3 cameraOffset(Entity entity) {
        Run run = entity == null ? null : RUNS.get(entity.getId());
        if (run == null) return null;
        double progress = run.progress(Util.getMillis());
        return progress >= 1 ? null : run.at(progress).subtract(run.end);
    }

    @SubscribeEvent
    public static void hideRunning(RenderPlayerEvent.Pre event) {
        Run run = RUNS.get(event.getEntity().getId());
        if (run != null && run.progress(Util.getMillis()) < 1) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles event) {
        long now = Util.getMillis();
        Run run = RUNS.get(event.getCamera().getEntity() == null ? -1 : event.getCamera().getEntity().getId());
        if (run != null && run.around != null) {
            float part = (float) run.progress(now);
            // the eyes stay on the target while the wearer runs around it
            float first = Mth.wrapDegrees(run.yaw - yaw(run.around.subtract(run.start))), last = Mth.wrapDegrees(event.getYaw() - yaw(run.around.subtract(run.end)));
            event.setYaw(yaw(run.around.subtract(run.at(part))) + Mth.lerp(part, first, last));
            event.setPitch(Mth.lerp(part, run.pitch, event.getPitch()));
        }
        long left = shakeEnd - now;
        if (left <= 0) return;
        float power = left / (float) (shakeEnd - shakeStart) * shakePower * Minecraft.getInstance().options.screenEffectScale().get().floatValue();
        double time = now / 16D;
        event.setPitch(event.getPitch() + (float) Math.sin(time) * power);
        event.setYaw(event.getYaw() + (float) Math.sin(time * 1.3 + 1) * power);
        event.setRoll(event.getRoll() + (float) Math.sin(time * 0.8 + 2) * power * 1.3F);
    }

    @SubscribeEvent
    public static void screen(RenderGuiEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        GuiGraphics gui = event.getGuiGraphics();
        int width = gui.guiWidth(), height = gui.guiHeight();
        long now = Util.getMillis();
        Pack pack = PACKS.get(mc.player.getId());
        if (pack != null && now < pack.frozenUntil) {
            // the moment of silence: the world gets dark and narrow
            float part = Mth.clamp((1000 - (pack.frozenUntil - now)) / 160F, 0, 1);
            int bar = (int) (height * 0.11F * part);
            gui.fill(0, 0, width, height, (int) (95 * part) << 24 | 0x14020A);
            gui.fill(0, 0, width, bar, 0xFF000000);
            gui.fill(0, height - bar, width, height, 0xFF000000);
        }
        float power = Mth.lerp(event.getPartialTick(), oldRage, rage);
        if (power > 0.02F) {
            int edge = height / 5, alpha = (int) (power * (70 + 25 * Math.sin(now / 130D)));
            gui.fillGradient(0, 0, width, edge, alpha << 24 | 0xFF3C8C, 0xFF3C8C);
            gui.fillGradient(0, height - edge, width, height, 0xFF9A28, alpha << 24 | 0xFF9A28);
        }
    }

    // ---------------------------------------------------------------- render

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        boolean bodies = event.getStage() == RenderLevelStageEvent.Stage.AFTER_ENTITIES;
        if (!bodies && event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        if (level == null || mc.level != level) return;
        if (PACKS.isEmpty() && WOUNDS.isEmpty() && RUNS.isEmpty() && SLASHES.isEmpty() && BURSTS.isEmpty() && WAVES.isEmpty() && DECALS.isEmpty() && GHOSTS.isEmpty() && BITS.isEmpty()) return;
        long now = Util.getMillis();
        float partial = event.getPartialTick();
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        if (bodies) {
            bodies(event.getPoseStack(), buffers, camera, now, partial);
            return;
        }
        Vec3 left = new Vec3(event.getCamera().getLeftVector()), up = new Vec3(event.getCamera().getUpVector());
        PoseStack.Pose pose = event.getPoseStack().last();
        boolean firstPerson = !event.getCamera().isDetached();
        Entity viewer = event.getCamera().getEntity();

        VertexConsumer sprite = buffers.getBuffer(SPRITE);
        for (Decal decal : DECALS) if (!decal.glow) decal(sprite, pose, camera, decal, now);
        for (Map.Entry<Integer, Wound> entry : WOUNDS.entrySet()) wound(sprite, pose, camera, entry.getKey(), entry.getValue(), now, partial, false);
        for (Bit bit : BITS) if (!bit.glow) bit(sprite, pose, camera, left, up, bit, partial);
        for (Burst burst : BURSTS) burst(sprite, pose, camera, left, up, burst, now, 1);
        for (Slash slash : SLASHES) slash(sprite, pose, camera, left, up, slash, now, 1, 1);
        Pack own = mc.player == null ? null : PACKS.get(mc.player.getId());
        LivingEntity prey = own != null && level.getEntity(own.prey) instanceof LivingEntity living && living.isAlive() ? living : null;
        if (prey != null) eyes(sprite, pose, camera, left, up, prey, now, partial, false);
        buffers.endBatch(SPRITE);

        VertexConsumer glow = buffers.getBuffer(GLOW);
        for (Pack pack : PACKS.values()) {
            long clock = pack.clock(now);
            for (Clone clone : pack.clones) {
                Vec3 at = clone.at(now, partial);
                if (at.distanceTo(camera) > VIEW_DISTANCE) continue;
                if (pack.running > 0) {
                    ribbon(glow, pose, camera, clone.trail, at.add(0, 0.55, 0), clone.hue(), 0.42F, clock, false);
                    quad(glow, pose, at.add(0, 0.6, 0).subtract(camera), left.scale(1.3), up.scale(1.3), SOFT, clone.hue(), 0.3F);
                }
            }
            boolean mine = firstPerson && pack.player == viewer;
            if (!pack.trail.points.isEmpty()) {
                Run run = RUNS.get(pack.player.getId());
                Vec3 at = run != null ? run.at(run.progress(now)).add(0, 0.6, 0) : pack.player.getPosition(partial).add(0, pack.player.getBbHeight() * 0.5, 0);
                ribbon(glow, pose, camera, pack.trail, at, OWNER_HUE, 0.6F, clock, mine);
            }
        }
        for (Decal decal : DECALS) if (decal.glow) decal(glow, pose, camera, decal, now);
        for (Map.Entry<Integer, Wound> entry : WOUNDS.entrySet()) wound(glow, pose, camera, entry.getKey(), entry.getValue(), now, partial, true);
        for (Bit bit : BITS) if (bit.glow) bit(glow, pose, camera, left, up, bit, partial);
        for (Burst burst : BURSTS) {
            burst(glow, pose, camera, left, up, burst, now, 0.55F);
            float age = (now - burst.born) / 260F;
            if (age >= 0 && age < 1) quad(glow, pose, burst.at.subtract(camera), left.scale(burst.size * 1.5), up.scale(burst.size * 1.5), SOFT, BLOOD, (1 - age) * 0.8F * (float) Mth.clamp((burst.at.distanceTo(camera) - 1) / 3, 0.15, 1));
        }
        for (Slash slash : SLASHES) slash(glow, pose, camera, left, up, slash, now, 1.05F, 0.3F);
        for (Wave wave : WAVES) wave(glow, pose, camera, left, up, wave, now);
        if (prey != null) eyes(glow, pose, camera, left, up, prey, now, partial, true);
        buffers.endBatch(GLOW);
    }

    private static void bodies(PoseStack pose, MultiBufferSource.BufferSource buffers, Vec3 camera, long now, float partial) {
        for (Pack pack : PACKS.values()) {
            if (!(pack.player instanceof AbstractClientPlayer player) || player.isSpectator()) continue;
            boolean frozen = now < pack.frozenUntil;
            for (Clone clone : pack.clones) {
                Vec3 at = clone.at(now, partial);
                double distance = at.add(0, 0.8, 0).distanceTo(camera);
                if (distance > VIEW_DISTANCE) continue;
                float near = (float) Mth.clamp((distance - 0.9) / (clone.running ? 1.2 : 2.6), 0, 1), alpha = clone.alpha * near * (clone.running ? 0.92F : 0.72F);
                if (alpha < 0.03F) continue;
                float gait = clone.running ? 1 : Mth.lerp(partial, clone.oldWalk, clone.walk);
                float phase = clone.running ? frozen ? 0.9F + clone.number : now / 62F + clone.number * 1.3F : clone.step;
                CatCloneRenderer.render(pose, buffers, player, at.subtract(camera), Mth.rotLerp(partial, clone.oldYaw, clone.yaw), gait, phase, clone.running, player.getAttackAnim(partial), clone.hue(), alpha, now + clone.number * 700L);
            }
        }
        for (Ghost ghost : GHOSTS) {
            float age = (now - ghost.born) / (float) ghost.life;
            if (age < 0 || age > 1 || !(level.getEntity(ghost.player) instanceof AbstractClientPlayer player)) continue;
            boolean soul = ghost.life > 1000;
            Vec3 at = ghost.at.add(0, soul ? age * 1.6 : 0, 0).subtract(camera);
            float near = (float) Mth.clamp((at.add(0, 0.8, 0).length() - 0.9) / 1.2, 0, 1);
            if (near * (1 - age) > 0.03F)
                CatCloneRenderer.render(pose, buffers, player, at, ghost.yaw + (soul ? age * 220 : 0), soul ? 0 : 1, ghost.born / 60F, !soul, 0, ghost.color, (1 - age) * near * 0.8F, now);
        }
        CatCloneRenderer.end(buffers);
    }

    private record Mark(Vec3 at, Vec3 right, Vec3 up) {}

    /** The place of a wound on the body: it stays there when the body turns. */
    private static Mark mark(Entity entity, int number, float partial) {
        RandomSource random = RandomSource.create(entity.getId() * 31L + number * 977L);
        random.nextInt();
        float yaw = entity instanceof LivingEntity living ? Mth.rotLerp(partial, living.yBodyRotO, living.yBodyRot) : entity.getViewYRot(partial);
        // around the body, the front and the back get most of them
        double angle = yaw + number * 137.5 + random.nextInt(30);
        Vec3 out = Vec3.directionFromRotation(0, (float) angle), side = new Vec3(-out.z, 0, out.x);
        double radius = entity.getBbWidth() * 0.5 + 0.03, height = entity.getBbHeight() * (0.3 + 0.5 * ((number * 0.618 + random.nextFloat() * 0.1) % 1));
        double roll = Math.toRadians((number % 2 == 0 ? 35 : -40) + random.nextInt(24) - 12), size = Mth.clamp(entity.getBbHeight() * 0.2, 0.16, 1.1);
        Vec3 right = side.scale(Math.cos(roll)).add(0, Math.sin(roll), 0).scale(size), up = side.scale(-Math.sin(roll)).add(0, Math.cos(roll), 0).scale(size);
        return new Mark(entity.getPosition(partial).add(out.scale(radius)).add(0, height, 0), right, up);
    }

    private static void wound(VertexConsumer buffer, PoseStack.Pose pose, Vec3 camera, int id, Wound wound, long now, float partial, boolean glow) {
        Entity entity = level.getEntity(id);
        if (entity == null || entity.isInvisible() || entity.distanceToSqr(camera) > 2304) return;
        for (int i = 0; i < wound.count; i++) {
            Mark mark = mark(entity, i, partial);
            float fresh = Math.max(0, 1 - (now - wound.born[i]) / 350F), scale = 1 + fresh * 0.7F;
            Vec3 at = mark.at.subtract(camera);
            if (glow) {
                float pulse = 0.5F + 0.2F * (float) Math.sin(now / 160D + i) + wound.count * 0.035F;
                quad(buffer, pose, at, mark.right.scale(scale * 1.15), mark.up.scale(scale * 1.15), SCRATCH, 0xFF4060, Math.min(1, pulse + fresh));
                quad(buffer, pose, at, mark.right.scale(1.3), mark.up.scale(0.8), SOFT, BLOOD, 0.22F + fresh * 0.5F);
            } else quad(buffer, pose, at, mark.right.scale(scale), mark.up.scale(scale), SCRATCH, 0xFFFFFF, 1);
        }
    }

    private static void slash(VertexConsumer buffer, PoseStack.Pose pose, Vec3 camera, Vec3 left, Vec3 up, Slash slash, long now, float scale, float alpha) {
        float age = (now - slash.born) / (float) slash.life;
        if (age < 0 || age >= 1) return;
        Vec3 at = slash.at;
        if (slash.entity >= 0 && level.getEntity(slash.entity) == null) return;
        Vec3 right = left.scale(-1), top = up;
        if (slash.from != null) {
            // the claws are drawn across the face, square to the way they came
            Vec3 way = slash.from.subtract(at).normalize();
            right = new Vec3(0, 1, 0).cross(way);
            right = right.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : right.normalize();
            top = way.cross(right);
        }
        double roll = Math.toRadians(slash.roll), size = slash.size * scale * (0.92 + age * 0.16);
        Vec3 x = right.scale(Math.cos(roll)).add(top.scale(Math.sin(roll))).scale(slash.mirrored ? -size : size);
        Vec3 y = top.scale(Math.cos(roll)).subtract(right.scale(Math.sin(roll))).scale(size);
        // the sweep itself is fast, then the trace falls apart
        int frame = age < 0.12F ? 0 : age < 0.26F ? 1 : age < 0.42F ? 2 : 3 + (int) ((age - 0.42F) / 0.58F * (CLAW_FRAMES - 3));
        quad(buffer, pose, at.subtract(camera), x, y, CLAW + Math.min(CLAW_FRAMES - 1, frame), 0xFFFFFF, alpha);
    }

    private static void burst(VertexConsumer buffer, PoseStack.Pose pose, Vec3 camera, Vec3 left, Vec3 up, Burst burst, long now, float alpha) {
        float age = (now - burst.born) / 400F;
        if (age < 0 || age >= 1) return;
        double roll = Math.toRadians(burst.roll), size = burst.size * (0.85 + age * 0.35);
        quad(buffer, pose, burst.at.subtract(camera), left.scale(Math.cos(roll)).add(up.scale(Math.sin(roll))).scale(size), up.scale(Math.cos(roll)).subtract(left.scale(Math.sin(roll))).scale(size),
                BURST + (int) (age * BURST_FRAMES), 0xFFFFFF, alpha);
    }

    private static void wave(VertexConsumer buffer, PoseStack.Pose pose, Vec3 camera, Vec3 left, Vec3 up, Wave wave, long now) {
        float age = (now - wave.born) / (float) wave.life;
        if (age < 0 || age >= 1) return;
        double radius = wave.radius * (1 - Math.pow(1 - age, 3)), width = wave.radius * 0.16 * (1 - age) * Math.min(1, age * 5) + 0.05;
        Vec3 center = wave.at.subtract(camera), x = wave.flat ? new Vec3(1, 0, 0) : left, y = wave.flat ? new Vec3(0, 0, 1) : up;
        // a wave that rolls over the camera must not blind
        float near = wave.flat ? 1 : (float) Mth.clamp((center.length() - radius) / 2.5, 0, 1);
        int parts = 40, alpha = shade((1 - age) * 0.95F * near);
        if (alpha < 3) return;
        // a real band and not a stretched picture: its width does not depend on the radius
        for (int i = 0; i < parts; i++) {
            double a = Math.PI * 2 * i / parts, b = Math.PI * 2 * (i + 1) / parts;
            Vec3 first = x.scale(Math.cos(a)).add(y.scale(Math.sin(a))), second = x.scale(Math.cos(b)).add(y.scale(Math.sin(b)));
            for (int layer = 0; layer < 2; layer++) {
                double inside = Math.max(0, radius - width * (layer == 0 ? 2.4 : 0.5)), outside = radius + width * (layer == 0 ? 0.8 : 0.25);
                int color = layer == 0 ? wave.color : 0xFFFFFF;
                vertex(buffer, pose, center.add(first.scale(inside)), u(SOLID, 0.5F), v(SOLID, 0.5F), color, 0);
                vertex(buffer, pose, center.add(second.scale(inside)), u(SOLID, 0.5F), v(SOLID, 0.5F), color, 0);
                vertex(buffer, pose, center.add(second.scale(outside)), u(SOLID, 0.5F), v(SOLID, 0.5F), color, layer == 0 ? alpha : alpha * 2 / 3);
                vertex(buffer, pose, center.add(first.scale(outside)), u(SOLID, 0.5F), v(SOLID, 0.5F), color, layer == 0 ? alpha : alpha * 2 / 3);
            }
        }
    }

    private static void decal(VertexConsumer buffer, PoseStack.Pose pose, Vec3 camera, Decal decal, long now) {
        float age = (now - decal.born) / (float) decal.life;
        if (age < 0 || age >= 1 || decal.at.distanceToSqr(camera) > 4096) return;
        Vec3 forward = Vec3.directionFromRotation(0, decal.yaw).scale(decal.size), side = new Vec3(-forward.z, 0, forward.x);
        float grow = decal.size > 2 ? 0.6F + 0.4F * Math.min(1, age * 6) : 1;
        quad(buffer, pose, decal.at.subtract(camera), side.scale(grow), forward.scale(grow), decal.cell, decal.color, Math.min(1, (1 - age) * 1.6F) * (decal.glow ? 0.85F : 0.8F));
    }

    private static void bit(VertexConsumer buffer, PoseStack.Pose pose, Vec3 camera, Vec3 left, Vec3 up, Bit bit, float partial) {
        Vec3 at = bit.old.lerp(bit.pos, partial).subtract(camera);
        double distance = at.length();
        if (distance < 0.35 || distance > 64) return;
        float age = (bit.age + partial) / bit.life;
        Vec3 x = left.scale(-1), y = up;
        if (bit.blood) {
            // a drop is stretched along its flight, the sharp end is behind
            Vec3 view = at.scale(1 / distance), way = bit.speed.subtract(view.scale(bit.speed.dot(view)));
            if (way.lengthSqr() > 1.0E-5) {
                y = way.normalize().scale(-1);
                x = view.cross(y);
                y = y.scale(1 + Math.min(1.6, way.length() * 5));
            }
        } else if (bit.roll != 0) {
            double roll = Math.toRadians(bit.roll + bit.spin * partial);
            Vec3 right = x;
            x = right.scale(Math.cos(roll)).add(up.scale(Math.sin(roll)));
            y = up.scale(Math.cos(roll)).subtract(right.scale(Math.sin(roll)));
        }
        float size = bit.size * (bit.glow ? 1 - age * 0.7F : 1), alpha = bit.frames > 1 ? 0.8F * (1 - age * 0.6F) : Math.min(1, (1 - age) * 3);
        quad(buffer, pose, at, x.scale(size), y.scale(size), bit.cell + Math.min(bit.frames - 1, (int) (age * bit.frames)), bit.color, alpha);
    }

    /** Eyes of a cat over the Prey. */
    private static void eyes(VertexConsumer buffer, PoseStack.Pose pose, Vec3 camera, Vec3 left, Vec3 up, LivingEntity prey, long now, float partial, boolean glow) {
        Vec3 at = prey.getPosition(partial).add(0, prey.getBbHeight() + 0.5 + Math.sin(now / 420D) * 0.05, 0).subtract(camera);
        double distance = at.length();
        double size = Mth.clamp(distance * 0.024, 0.17, 0.6), blink = now % 3400 < 170 ? Math.abs(now % 3400 - 85) / 85D : 1;
        for (int side = -1; side <= 1; side += 2) {
            double tilt = side * 0.24;
            Vec3 center = at.add(left.scale(side * size * 1.25));
            Vec3 x = left.scale(-1).add(up.scale(-tilt)).scale(size), y = up.add(left.scale(tilt)).scale(size * Math.max(0.06, blink));
            if (glow) quad(buffer, pose, center, x.scale(2.1), y.scale(1.7), SOFT, 0xFFA020, 0.4F + 0.12F * (float) Math.sin(now / 200D));
            else quad(buffer, pose, center, x, y, EYE, 0xFFFFFF, 1);
        }
    }

    /** Neon band behind a runner, it faces the camera and gets thin and pale to its end. */
    private static void ribbon(VertexConsumer buffer, PoseStack.Pose pose, Vec3 camera, Trail trail, Vec3 head, int color, float width, long clock, boolean own) {
        int count = trail.points.size() + 1;
        if (count < 2) return;
        Vec3[] points = new Vec3[count];
        float[] life = new float[count];
        int n = 0;
        Iterator<Long> times = trail.times.iterator();
        for (Vec3 point : trail.points) {
            points[n] = point.subtract(camera);
            life[n++] = Mth.clamp(1 - (clock - times.next()) / (float) TRAIL_LIFE, 0, 1);
        }
        points[n] = head.subtract(camera);
        life[n] = life[n - 1];
        Vec3[] sides = new Vec3[count];
        for (int i = 0; i < count; i++) {
            Vec3 way = points[Math.min(count - 1, i + 1)].subtract(points[Math.max(0, i - 1)]);
            Vec3 side = points[i].cross(way);
            sides[i] = side.lengthSqr() < 1.0E-6 ? i > 0 ? sides[i - 1] : new Vec3(0, 1, 0) : side.normalize();
            if (i > 0 && sides[i].dot(sides[i - 1]) < 0) sides[i] = sides[i].scale(-1);
        }
        double length = 0;
        for (int i = 0; i + 1 < count; i++) {
            double next = length + points[i].distanceTo(points[i + 1]);
            // the picture must not be cut by the edge of its cell
            float from = (float) (length * 0.35 % 1), to = Math.min(1, from + (float) ((next - length) * 0.35));
            for (int layer = 0; layer < 2; layer++) {
                float size = width * (layer == 0 ? 1 : 0.28F);
                int tint = layer == 0 ? color : 0xFFF3E0;
                for (int end = 0; end < 2; end++) {
                    int k = i + end;
                    float near = own ? (float) Mth.clamp((points[k].length() - 2) / 3, 0, 1) : (float) Mth.clamp((points[k].length() - 1) / 2.5, 0, 1);
                    int alpha = shade(life[k] * near * (layer == 0 ? 0.75F : 0.9F));
                    Vec3 edge = sides[k].scale(size * (0.25 + 0.75 * life[k]));
                    float u = u(RIBBON, end == 0 ? from : to);
                    vertex(buffer, pose, points[k].add(end == 0 ? edge : edge.scale(-1)), u, v(RIBBON, end == 0 ? 0.02F : 0.98F), tint, alpha);
                    vertex(buffer, pose, points[k].add(end == 0 ? edge.scale(-1) : edge), u, v(RIBBON, end == 0 ? 0.98F : 0.02F), tint, alpha);
                }
            }
            length = next;
        }
    }

    private static int shade(float value) {
        return (int) (255 * Mth.clamp(value, 0, 1));
    }

    private static float u(int cell, float part) {
        return (cell % 8 + Mth.clamp(part, 0.005F, 0.995F)) / 8F;
    }

    private static float v(int cell, float part) {
        return (cell / 8 + Mth.clamp(part, 0.005F, 0.995F)) / 4F;
    }

    private static void quad(VertexConsumer buffer, PoseStack.Pose pose, Vec3 at, Vec3 right, Vec3 up, int cell, int color, float alpha) {
        int a = shade(alpha);
        if (a < 3) return;
        vertex(buffer, pose, at.subtract(right).add(up), u(cell, 0), v(cell, 0), color, a);
        vertex(buffer, pose, at.subtract(right).subtract(up), u(cell, 0), v(cell, 1), color, a);
        vertex(buffer, pose, at.add(right).subtract(up), u(cell, 1), v(cell, 1), color, a);
        vertex(buffer, pose, at.add(right).add(up), u(cell, 1), v(cell, 0), color, a);
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose pose, Vec3 at, float u, float v, int color, int alpha) {
        buffer.vertex(pose.pose(), (float) at.x, (float) at.y, (float) at.z).uv(u, v).color(color >> 16 & 255, color >> 8 & 255, color & 255, alpha).endVertex();
    }
}
