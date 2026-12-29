package com.pyding.vp.client.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.pyding.vp.item.ModItems;
import com.pyding.vp.item.vestiges.Ball;
import com.pyding.vp.network.packets.BallFxPacket;
import com.pyding.vp.util.VPUtil;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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

/** Client side of the Ball Lightning: electric arcs, the flying ball, the storm cloud, its burst. */
@Mod.EventBusSubscriber(modid = "vp", value = Dist.CLIENT)
public abstract class BallFx extends RenderType {
    private static final ResourceLocation PUFF = new ResourceLocation("vp", "textures/entity/storm_puff.png");
    private static final RenderType GLOW = RenderType.create("vp_ball_glow", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 65536, false, false,
            CompositeState.builder()
                    .setShaderState(RENDERTYPE_LIGHTNING_SHADER)
                    .setTransparencyState(LIGHTNING_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setDepthTestState(LEQUAL_DEPTH_TEST)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false));
    private static final RenderType CLOUD = RenderType.create("vp_storm_cloud", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 65536, false, false,
            CompositeState.builder()
                    .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_SHADER)
                    .setTextureState(new TextureStateShard(PUFF, false, false))
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setLightmapState(LIGHTMAP)
                    .setOverlayState(OVERLAY)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false));
    private static final int ARC_LIFE = 350;
    private static final int TRAIL_LIFE = 600;
    private static final int PUFFS = 90;
    private static final int MAX_ARCS = 300;
    private static final double VIEW_DISTANCE = 160;
    private static final double AURA_DISTANCE = 48;
    private static final int MAX_SPARKS = 500;
    private static final int MAX_ZAPS = 16;
    private static final int PATH_LIFE = 1100;

    private record Arc(Vec3 from, Vec3 to, float width, long born, long seed, int life) {}
    private record Flight(Vec3 start, Vec3 end, long born, int duration, float charge) {
        double progress() {
            return Mth.clamp((Util.getMillis() - born) / (double) duration, 0, 1);
        }
    }
    private record Ring(Vec3 center, float radius, long born, int life) {}

    /** Own particle: a hot streak that falls, bounces off blocks and burns out. */
    private static class Spark {
        Vec3 pos, old, speed;
        final int life;
        int age;

        Spark(Vec3 pos, Vec3 speed, int life) {
            this.pos = this.old = pos;
            this.speed = speed;
            this.life = life;
        }
    }

    /** Short discharge out of a charged player. It starts at the body and moves with it, the end stays in the world. */
    private record Zap(Vec3 from, Vec3 to, boolean grounded, long born, int life, long seed) {}
    /** Arc that crawls around the body: start angle and height, turn and rise. */
    private record Crawl(double angle, double height, double turn, double rise, long born, int life, long seed) {}
    private record Step(Vec3 pos, long time, long seed) {}

    /** Electricity around one charged player. */
    private static class Aura {
        final List<Zap> zaps = new ArrayList<>();
        final List<Crawl> crawls = new ArrayList<>();
        final ArrayDeque<Step> path = new ArrayDeque<>();
        Player player;
        float charge, run;
        double budget;
    }

    private static class Cloud {
        Vec3 ground, center;
        float radius;
        long born, end, flash;
        final long seed;

        Cloud(long seed) {
            this.seed = seed;
            this.born = Util.getMillis();
        }

        float strength() {
            long now = Util.getMillis();
            return Mth.clamp((now - born) / 700F, 0, 1) * Mth.clamp((end - now) / 700F, 0, 1);
        }
    }

    private static final List<Arc> ARCS = new ArrayList<>();
    private static final List<Ring> RINGS = new ArrayList<>();
    private static final Map<Integer, Flight> FLIGHTS = new HashMap<>();
    private static final Map<Integer, Cloud> CLOUDS = new HashMap<>();
    private static final Map<Integer, Aura> AURAS = new HashMap<>();
    private static final List<Spark> SPARKS = new ArrayList<>();
    private static ClientLevel level;
    private static long shakeEnd;
    private static float darkness, oldDarkness;

    private BallFx() {
        super("vp_ball_fx", DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS, 256, false, false, () -> {}, () -> {});
    }

    public static void receive(BallFxPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        checkLevel(mc);
        long now = Util.getMillis();
        List<Vec3> points = packet.points();
        switch (packet.kind()) {
            case BallFxPacket.ARCS -> addArcs(points, packet.value(), ARC_LIFE);
            case BallFxPacket.FLIGHT -> {
                if (points.size() < 2) return;
                FLIGHTS.put(packet.entity(), new Flight(points.get(0), points.get(1), now, Math.max(1, (int) packet.value()), packet.extra()));
                RINGS.add(new Ring(points.get(0).add(0, 0.1, 0), 2.5F, now, 400));
            }
            case BallFxPacket.STORM -> {
                if (points.size() < 2) return;
                Cloud cloud = CLOUDS.get(packet.entity());
                if (cloud == null || !cloud.ground.equals(points.get(0))) {
                    cloud = new Cloud(now ^ packet.entity());
                    CLOUDS.put(packet.entity(), cloud);
                }
                cloud.ground = points.get(0);
                cloud.center = points.get(1);
                cloud.radius = packet.value();
                cloud.end = now + (long) packet.extra() + 700;
            }
            case BallFxPacket.FINALE -> {
                addArcs(points, 0.2F, 700);
                Cloud cloud = CLOUDS.get(packet.entity());
                if (cloud == null) return;
                cloud.end = Math.min(cloud.end, now + 700);
                cloud.flash = now;
                RandomSource random = RandomSource.create(now);
                int bolts = 6 + (int) (packet.extra() / 6);
                for (int i = 0; i < bolts; i++) {
                    double angle = random.nextDouble() * Math.PI * 2, distance = Math.sqrt(random.nextDouble()) * cloud.radius;
                    Vec3 shift = new Vec3(Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
                    ARCS.add(new Arc(cloud.center.add(shift.scale(0.8)), cloud.ground.add(shift), 0.16F, now + random.nextInt(250), random.nextLong(), 500));
                }
                RINGS.add(new Ring(cloud.ground.add(0, 0.2, 0), cloud.radius, now, 700));
                flashSky(mc, 4);
                if (mc.player != null && mc.player.position().distanceTo(cloud.ground) < cloud.radius * 1.5) shakeEnd = now + 600;
            }
            case BallFxPacket.STOP -> {
                Cloud cloud = CLOUDS.get(packet.entity());
                if (cloud != null) cloud.end = Math.min(cloud.end, now + 700);
            }
            case BallFxPacket.BURST -> {
                for (Vec3 point : points) RINGS.add(new Ring(point, packet.value(), now, 400));
            }
            default -> {}
        }
    }

    private static void addArcs(List<Vec3> points, float width, int life) {
        long now = Util.getMillis();
        for (int i = 0; i + 1 < points.size() && ARCS.size() < MAX_ARCS; i += 2)
            ARCS.add(new Arc(points.get(i), points.get(i + 1), width, now, now * 31 + i, life));
        if (width >= 0.06F)
            for (int i = 0; i + 1 < points.size(); i += 2) sparks(points.get(i + 1), 9, 0.32);
        if (width >= 0.1F) {
            for (int i = 0; i + 1 < points.size(); i += 2) {
                for (Cloud cloud : CLOUDS.values())
                    if (cloud.center.distanceTo(points.get(i)) < cloud.radius + 4) cloud.flash = now;
            }
            flashSky(Minecraft.getInstance(), 2);
        }
    }

    private static void flashSky(Minecraft mc, int time) {
        if (mc.level != null && !mc.options.hideLightningFlash().get()) mc.level.setSkyFlashTime(time);
    }

    private static void sparks(Vec3 pos, int count, double power) {
        if (level == null) return;
        RandomSource random = level.random;
        for (int i = 0; i < count && SPARKS.size() < MAX_SPARKS; i++) {
            Vec3 speed = new Vec3(random.nextGaussian(), Math.abs(random.nextGaussian()) * 0.9 + 0.2, random.nextGaussian()).scale(power * (0.3 + random.nextDouble() * 0.5));
            SPARKS.add(new Spark(pos, speed, 8 + random.nextInt(14)));
        }
    }

    private static void tickSparks() {
        for (Iterator<Spark> iterator = SPARKS.iterator(); iterator.hasNext(); ) {
            Spark spark = iterator.next();
            if (++spark.age >= spark.life) {
                iterator.remove();
                continue;
            }
            spark.old = spark.pos;
            Vec3 next = spark.pos.add(spark.speed);
            BlockPos block = BlockPos.containing(next);
            if (!level.getBlockState(block).getCollisionShape(level, block).isEmpty()) {
                spark.speed = new Vec3(spark.speed.x * 0.6, Math.abs(spark.speed.y) * 0.5, spark.speed.z * 0.6);
                next = spark.pos;
            }
            spark.pos = next;
            spark.speed = spark.speed.scale(0.94).add(0, -0.035, 0);
        }
    }

    /** Charge of everybody around decides how much electricity runs over them; sprinting makes it stronger and leaves a trail. */
    private static void tickAuras(Minecraft mc, long now) {
        for (Player player : level.players()) {
            Aura aura = AURAS.get(player.getId());
            boolean visible = mc.player != null && player.isAlive() && !player.isInvisible() && !player.isSpectator() && player.distanceToSqr(mc.player) < AURA_DISTANCE * AURA_DISTANCE;
            ItemStack stack = visible && VPUtil.hasVestige(ModItems.BALL.get(), player) ? VPUtil.getVestigeStack(Ball.class, player) : null;
            int charge = stack == null ? 0 : Ball.getCharge(stack);
            if (aura == null) {
                if (charge <= 0) continue;
                AURAS.put(player.getId(), aura = new Aura());
            }
            aura.player = player;
            aura.charge = Mth.clamp(charge / (float) Ball.MAX_CHARGE, 0, 1);
            double moved = Math.hypot(player.getX() - player.xo, player.getZ() - player.zo);
            boolean running = charge > 0 && player.isSprinting() && moved > 0.08 && moved < 4;
            aura.run += ((running ? 1 : 0) - aura.run) * 0.2F;
            aura.zaps.removeIf(zap -> now > zap.born() + zap.life());
            aura.crawls.removeIf(crawl -> now > crawl.born() + crawl.life());
            while (!aura.path.isEmpty() && now > aura.path.peekFirst().time() + PATH_LIFE) aura.path.removeFirst();
            if (charge <= 0 || isFlying(player)) continue;

            RandomSource random = level.random;
            Vec3 feet = player.position();
            if (running) {
                Step last = aura.path.peekLast();
                double distance = last == null ? 1 : last.pos().distanceTo(feet);
                if (distance > 6) aura.path.clear();
                if (distance > 0.4) aura.path.addLast(new Step(feet, now, random.nextLong()));
                if (random.nextFloat() < 0.3F + aura.charge * 0.7F) sparks(feet.add(0, 0.1, 0), 1 + (int) (aura.charge * 3), 0.16);
            }
            float power = Math.min(1.8F, 0.12F + aura.charge * 0.95F + aura.run * (0.35F + aura.charge * 0.6F));
            aura.budget = Math.min(3, aura.budget + power);
            while (aura.budget >= 1) {
                aura.budget--;
                if (aura.zaps.size() < MAX_ZAPS) aura.zaps.add(zap(player, aura, random, now));
                aura.crawls.add(new Crawl(random.nextDouble() * Math.PI * 2, player.getBbHeight() * (0.1 + random.nextDouble() * 0.8), (random.nextBoolean() ? 1 : -1) * (0.9 + random.nextDouble() * 1.6),
                        random.nextGaussian() * 0.35, now, 140 + random.nextInt(160), random.nextLong()));
            }
        }
        AURAS.values().removeIf(aura -> aura.player.isRemoved() || aura.player.level() != level || aura.charge <= 0 && aura.path.isEmpty() && aura.zaps.isEmpty());
    }

    private static Zap zap(Player player, Aura aura, RandomSource random, long now) {
        double angle = random.nextDouble() * Math.PI * 2, reach = 0.9 + random.nextDouble() * (0.9 + aura.charge * 1.1 + aura.run * 0.6);
        Vec3 side = new Vec3(Math.cos(angle), 0, Math.sin(angle));
        double height = player.getBbHeight() * (0.15 + random.nextDouble() * 0.7);
        Vec3 from = side.scale(player.getBbWidth() * 0.45).add(0, height, 0), start = player.position().add(from);
        // most of the discharges look for the ground, the rest go to the sides and up
        double drop = random.nextInt(3) > 0 ? -height - 0.6 : random.nextDouble() * 1.3 - 0.3;
        Vec3 target = start.add(side.scale(reach)).add(0, drop, 0);
        BlockHitResult hit = level.clip(new ClipContext(start, target, ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, player));
        boolean grounded = hit.getType() != HitResult.Type.MISS;
        if (grounded && random.nextInt(3) == 0) sparks(hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(0.05)), 2, 0.14);
        return new Zap(from, grounded ? hit.getLocation() : target, grounded, now, 110 + random.nextInt(170), random.nextLong());
    }

    private static void checkLevel(Minecraft mc) {
        if (level == mc.level) return;
        level = mc.level;
        ARCS.clear();
        RINGS.clear();
        FLIGHTS.clear();
        CLOUDS.clear();
        AURAS.clear();
        SPARKS.clear();
        shakeEnd = 0;
    }

    public static boolean isFlying(Entity entity) {
        Flight flight = FLIGHTS.get(entity.getId());
        return flight != null && flight.progress() < 1;
    }

    /** How far the camera lags behind the entity that has already been moved. */
    public static Vec3 cameraOffset(Entity entity) {
        if (entity == null || FLIGHTS.isEmpty()) return null;
        Flight flight = FLIGHTS.get(entity.getId());
        if (flight == null) return null;
        double progress = flight.progress();
        return progress >= 1 ? null : flight.start().subtract(flight.end()).scale(1 - progress);
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        checkLevel(mc);
        if (level == null || mc.isPaused()) return;
        long now = Util.getMillis();
        ARCS.removeIf(arc -> now > arc.born() + arc.life());
        RINGS.removeIf(ring -> now > ring.born() + ring.life());
        FLIGHTS.values().removeIf(flight -> now > flight.born() + flight.duration() + TRAIL_LIFE);
        CLOUDS.values().removeIf(cloud -> now > cloud.end);

        float target = 0;
        for (Cloud cloud : CLOUDS.values()) {
            if (mc.player != null) {
                double distance = Math.hypot(mc.player.getX() - cloud.ground.x, mc.player.getZ() - cloud.ground.z);
                target = Math.max(target, cloud.strength() * (float) Mth.clamp((cloud.radius * 1.3 - distance) / (cloud.radius * 0.3), 0, 1));
            }
            for (int i = 0; i < 3; i++) {
                double angle = level.random.nextDouble() * Math.PI * 2;
                sparks(cloud.ground.add(Math.cos(angle) * cloud.radius, 0.2 + level.random.nextDouble(), Math.sin(angle) * cloud.radius), 1, 0.12);
            }
        }
        oldDarkness = darkness;
        darkness += (target - darkness) * 0.2F;
        tickSparks();
        tickAuras(mc, now);
    }

    @SubscribeEvent
    public static void hideFlying(RenderPlayerEvent.Pre event) {
        if (isFlying(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void shake(ViewportEvent.ComputeCameraAngles event) {
        long left = shakeEnd - Util.getMillis();
        if (left <= 0) return;
        float power = left / 600F * 1.6F * Minecraft.getInstance().options.screenEffectScale().get().floatValue();
        double time = Util.getMillis() / 18D;
        event.setPitch(event.getPitch() + (float) Math.sin(time) * power);
        event.setYaw(event.getYaw() + (float) Math.sin(time * 1.3 + 1) * power);
        event.setRoll(event.getRoll() + (float) Math.sin(time * 0.8 + 2) * power);
    }

    @SubscribeEvent
    public static void darkenFog(ViewportEvent.ComputeFogColor event) {
        float dark = 1 - 0.5F * Mth.lerp((float) event.getPartialTick(), oldDarkness, darkness);
        if (dark >= 0.999F) return;
        event.setRed(event.getRed() * dark);
        event.setGreen(event.getGreen() * dark);
        event.setBlue(event.getBlue() * dark);
    }

    @SubscribeEvent
    public static void darkenScreen(RenderGuiEvent.Pre event) {
        int alpha = (int) (70 * darkness);
        if (alpha > 2) event.getGuiGraphics().fill(0, 0, event.getGuiGraphics().guiWidth(), event.getGuiGraphics().guiHeight(), alpha << 24 | 0x060A1C);
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        if (ARCS.isEmpty() && RINGS.isEmpty() && FLIGHTS.isEmpty() && CLOUDS.isEmpty() && AURAS.isEmpty() && SPARKS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (level == null || mc.level != level) return;
        long now = Util.getMillis();
        Vec3 camera = event.getCamera().getPosition();
        Vec3 left = new Vec3(event.getCamera().getLeftVector()), up = new Vec3(event.getCamera().getUpVector());
        PoseStack.Pose pose = event.getPoseStack().last();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        for (Cloud cloud : CLOUDS.values())
            if (cloud.center.distanceTo(camera) < VIEW_DISTANCE) cloud(buffers.getBuffer(CLOUD), pose, camera, left, up, cloud, now);
        buffers.endBatch(CLOUD);

        VertexConsumer glow = buffers.getBuffer(GLOW);
        for (Cloud cloud : CLOUDS.values()) {
            if (cloud.center.distanceTo(camera) >= VIEW_DISTANCE) continue;
            float strength = cloud.strength();
            RandomSource random = RandomSource.create(cloud.seed + now / 90);
            for (int i = 0; i < 3; i++) {
                Vec3 a = inCloud(cloud, random), b = a.add(random.nextGaussian() * 4, random.nextGaussian(), random.nextGaussian() * 4);
                bolt(glow, pose, a.subtract(camera), b.subtract(camera), 0.07F, 0.7F * strength, random, 1);
            }
            if (random.nextInt(3) == 0) disc(glow, pose, inCloud(cloud, random).subtract(camera), left, up, cloud.radius * 0.35F, 90, 140, 255, 0.22F * strength);
        }
        for (Arc arc : ARCS) {
            float age = (now - arc.born()) / (float) arc.life();
            if (age < 0 || age > 1 || arc.from().distanceTo(camera) >= VIEW_DISTANCE) continue;
            RandomSource random = RandomSource.create(arc.seed() + (now - arc.born()) / 80);
            float alpha = (1 - age) * (0.75F + random.nextFloat() * 0.25F);
            bolt(glow, pose, arc.from().subtract(camera), arc.to().subtract(camera), arc.width(), alpha, random, 2);
            disc(glow, pose, arc.to().subtract(camera), left, up, 0.4F + arc.width() * 7, 110, 190, 255, alpha * 0.6F);
        }
        for (Ring ring : RINGS) {
            float age = (now - ring.born()) / (float) ring.life();
            if (age <= 1) ring(glow, pose, camera, ring, age, now);
        }
        float partial = event.getPartialTick();
        for (Aura aura : AURAS.values()) aura(glow, pose, camera, left, up, aura, now, partial, event);
        for (Spark spark : SPARKS) spark(glow, pose, camera, spark, partial);
        for (Map.Entry<Integer, Flight> entry : FLIGHTS.entrySet()) flight(glow, pose, camera, left, up, entry.getValue(), entry.getKey(), now, mc, event);
        buffers.endBatch(GLOW);
    }

    private static Vec3 inCloud(Cloud cloud, RandomSource random) {
        double angle = random.nextDouble() * Math.PI * 2, distance = Math.sqrt(random.nextDouble()) * cloud.radius * 0.75;
        return cloud.center.add(Math.cos(angle) * distance, random.nextDouble() * 1.5 - 0.5, Math.sin(angle) * distance);
    }

    private static void cloud(VertexConsumer buffer, PoseStack.Pose pose, Vec3 camera, Vec3 left, Vec3 up, Cloud cloud, long now) {
        record Puff(Vec3 pos, float size, float shade, double distance) {}
        float strength = cloud.strength();
        double turn = (now - cloud.born) / 14000D;
        RandomSource random = RandomSource.create(cloud.seed);
        List<Puff> puffs = new ArrayList<>(PUFFS);
        for (int i = 0; i < PUFFS; i++) {
            double part = Math.sqrt((i + 0.5) / PUFFS);
            double angle = i * 2.39996 + turn * (1.4 - part) + random.nextDouble() * 0.5;
            double distance = part * cloud.radius * 0.85 * (0.4 + 0.6 * strength);
            double height = (random.nextDouble() - 0.35) * 3.2 * (1.15 - part) + Math.sin(now / 900D + i) * 0.15;
            Vec3 pos = cloud.center.add(Math.cos(angle) * distance, height, Math.sin(angle) * distance).subtract(camera);
            float size = cloud.radius * (0.17F + random.nextFloat() * 0.1F) * (0.5F + 0.5F * strength);
            puffs.add(new Puff(pos, size, 0.2F + random.nextFloat() * 0.13F + (float) Math.max(0, height) * 0.05F, pos.lengthSqr()));
        }
        puffs.sort(Comparator.comparingDouble(puff -> -puff.distance()));
        float flash = Math.max(0, 1 - (now - cloud.flash) / 220F);
        int light = flash > 0 ? LightTexture.FULL_BRIGHT : LevelRenderer.getLightColor(level, BlockPos.containing(cloud.center));
        for (Puff puff : puffs) {
            // puffs right at the camera would fill the whole screen
            float near = (float) Mth.clamp((Math.sqrt(puff.distance()) - 1) / 4, 0, 1);
            int alpha = (int) (215 * strength * near);
            if (alpha < 4) continue;
            int r = shade(puff.shade() * 0.92F + flash * 0.2F), g = shade(puff.shade() + flash * 0.27F), b = shade(puff.shade() * 1.25F + flash * 0.42F);
            Vec3 x = left.scale(puff.size()), y = up.scale(puff.size() * 0.72);
            puff(buffer, pose, puff.pos().add(x).add(y), 0, 0, r, g, b, alpha, light);
            puff(buffer, pose, puff.pos().add(x).subtract(y), 0, 1, r, g, b, alpha, light);
            puff(buffer, pose, puff.pos().subtract(x).subtract(y), 1, 1, r, g, b, alpha, light);
            puff(buffer, pose, puff.pos().subtract(x).add(y), 1, 0, r, g, b, alpha, light);
        }
    }

    private static int shade(float value) {
        return (int) (255 * Mth.clamp(value, 0, 1));
    }

    private static void puff(VertexConsumer buffer, PoseStack.Pose pose, Vec3 pos, float u, float v, int r, int g, int b, int alpha, int light) {
        buffer.vertex(pose.pose(), (float) pos.x, (float) pos.y, (float) pos.z).color(r, g, b, alpha)
                .uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(pose.normal(), 0, 1, 0).endVertex();
    }

    private static void flight(VertexConsumer buffer, PoseStack.Pose pose, Vec3 camera, Vec3 left, Vec3 up, Flight flight, int entity, long now, Minecraft mc, RenderLevelStageEvent event) {
        double progress = flight.progress();
        Vec3 middle = new Vec3(0, 0.9, 0);
        Vec3 start = flight.start().add(middle).subtract(camera);
        Vec3 ball = flight.start().lerp(flight.end(), progress).add(middle).subtract(camera);
        float fade = 1 - Mth.clamp((now - flight.born() - flight.duration()) / (float) TRAIL_LIFE, 0, 1);
        RandomSource random = RandomSource.create(flight.born() + now / 60);
        if (start.distanceToSqr(ball) > 0.25) {
            for (int i = 0; i < 3; i++) bolt(buffer, pose, start, ball, i == 0 ? 0.13F : 0.05F, fade * (i == 0 ? 0.9F : 0.6F), random, 2);
        }
        if (progress >= 1) return;
        boolean own = event.getCamera().getEntity().getId() == entity && !event.getCamera().isDetached();
        float size = 0.9F + flight.charge() * 0.006F;
        if (!own) {
            disc(buffer, pose, ball, left, up, size * 2.2F, 50, 120, 255, 0.55F);
            disc(buffer, pose, ball, left, up, size, 150, 220, 255, 0.9F);
            disc(buffer, pose, ball, left, up, size * 0.55F, 255, 255, 255, 1);
        }
        for (int i = 0; i < 9; i++) {
            Vec3 direction = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
            bolt(buffer, pose, ball.add(direction.scale(own ? size : size * 0.4)), ball.add(direction.scale(size * (1.5 + random.nextDouble()))), 0.03F, 0.9F, random, 0);
        }
    }

    private static void aura(VertexConsumer buffer, PoseStack.Pose pose, Vec3 camera, Vec3 left, Vec3 up, Aura aura, long now, float partial, RenderLevelStageEvent event) {
        Player player = aura.player;
        Vec3 feet = player.getPosition(partial).subtract(camera);
        boolean own = event.getCamera().getEntity() == player && !event.getCamera().isDetached();
        path(buffer, pose, camera, feet, aura, now, own);
        if (isFlying(player) || aura.charge <= 0) return;
        float power = 0.55F + aura.charge * 0.45F, width = 0.012F + aura.charge * 0.012F + aura.run * 0.006F;
        for (Zap zap : aura.zaps) {
            // from the eyes only the discharges that start below them are seen, others would flash over the whole screen
            if (own && zap.from().y > player.getEyeHeight() * 0.65) continue;
            float age = (now - zap.born()) / (float) zap.life();
            if (age < 0 || age > 1) continue;
            RandomSource random = RandomSource.create(zap.seed() + (now - zap.born()) / 55);
            float alpha = power * (1 - age * age) * (0.6F + random.nextFloat() * 0.4F);
            Vec3 to = zap.to().subtract(camera);
            zigzag(buffer, pose, feet.add(zap.from()), to, width, alpha, random, !zap.grounded());
            if (zap.grounded()) disc(buffer, pose, to, left, up, 0.16F + aura.charge * 0.14F, 90, 170, 255, alpha * 0.55F);
        }
        if (own) {
            hand(buffer, pose, left, up, aura, now, player, event);
            return;
        }
        disc(buffer, pose, feet.add(0, player.getBbHeight() * 0.5, 0), left, up, player.getBbHeight() * 0.75F, 40, 110, 255, 0.1F + 0.14F * aura.charge + 0.08F * aura.run);
        for (Crawl crawl : aura.crawls) {
            float age = (now - crawl.born()) / (float) crawl.life();
            if (age < 0 || age > 1) continue;
            RandomSource random = RandomSource.create(crawl.seed() + (now - crawl.born()) / 55);
            int parts = 6;
            List<Vec3> points = new ArrayList<>(parts + 1);
            float[] fade = new float[parts + 1];
            for (int i = 0; i <= parts; i++) {
                double part = i / (double) parts, angle = crawl.angle() + crawl.turn() * part + random.nextGaussian() * 0.08;
                double radius = player.getBbWidth() * 0.62 + Math.sin(Math.PI * part) * 0.12 + random.nextDouble() * 0.08;
                points.add(feet.add(Math.cos(angle) * radius, crawl.height() + crawl.rise() * part + random.nextGaussian() * 0.06, Math.sin(angle) * radius));
                fade[i] = i == 0 || i == parts ? 0.25F : 1;
            }
            line(buffer, pose, points, false, false, width * 0.85F, power * (1 - age * age) * (0.6F + random.nextFloat() * 0.4F), fade);
        }
    }

    /** Short jagged discharge, the free end of which fades out. */
    private static void zigzag(VertexConsumer buffer, PoseStack.Pose pose, Vec3 from, Vec3 to, float width, float alpha, RandomSource random, boolean taper) {
        Vec3 line = to.subtract(from);
        double length = line.length();
        if (length < 0.05) return;
        int parts = Mth.clamp((int) (length * 4.5), 3, 12);
        double spread = Math.min(0.14, length * 0.09);
        List<Vec3> points = new ArrayList<>(parts + 1);
        float[] fade = new float[parts + 1];
        for (int i = 0; i <= parts; i++) {
            Vec3 point = from.add(line.scale(i / (double) parts));
            if (i > 0 && i < parts) {
                Vec3 shift = new Vec3(random.nextGaussian() * spread, random.nextGaussian() * spread, random.nextGaussian() * spread);
                point = point.add(shift.subtract(line.scale(shift.dot(line) / (length * length))));
            }
            points.add(point);
            fade[i] = taper ? 1 - i / (float) parts : 1;
            if (i == parts / 2 && random.nextInt(2) == 0) {
                Vec3 end = point.add(line.scale(0.3)).add(random.nextGaussian() * length * 0.15, random.nextGaussian() * length * 0.15, random.nextGaussian() * length * 0.15);
                Vec3 middle = point.lerp(end, 0.5).add(random.nextGaussian() * spread, random.nextGaussian() * spread, random.nextGaussian() * spread);
                line(buffer, pose, List.of(point, middle, end), false, true, width * 0.6F, alpha * 0.7F, new float[]{0, 1, 0});
            }
        }
        line(buffer, pose, points, false, false, width, alpha, fade);
    }

    /** The trail of a run: two live wires along the path that jump to the ground here and there. */
    private static void path(VertexConsumer buffer, PoseStack.Pose pose, Vec3 camera, Vec3 feet, Aura aura, long now, boolean own) {
        int count = aura.path.size();
        if (count < 2) return;
        float power = 0.45F + aura.charge * 0.55F;
        for (int wire = 0; wire < 2; wire++) {
            List<Vec3> points = new ArrayList<>(count + 1);
            float[] fade = new float[count + 1];
            int i = 0;
            for (Step step : aura.path) {
                RandomSource random = RandomSource.create(step.seed() + wire * 77 + (now - step.time()) / 110);
                float age = Mth.clamp((now - step.time()) / (float) PATH_LIFE, 0, 1);
                double spread = 0.1 + age * 0.12;
                Vec3 point = step.pos().subtract(camera).add(random.nextGaussian() * spread, (wire == 0 ? 0.12 : 0.85 - age * 0.45) + Math.abs(random.nextGaussian()) * spread, random.nextGaussian() * spread);
                points.add(point);
                // for the runner's own eyes the trail starts a few steps away
                float near = own ? (float) Mth.clamp((point.length() - 2.5) / 2, 0, 1) : 1;
                fade[i++] = near * (1 - age) * (0.6F + random.nextFloat() * 0.4F);
                if (wire == 1 && near > 0.5F && random.nextInt(5) == 0) {
                    Vec3 ground = step.pos().subtract(camera).add(random.nextGaussian() * 0.5, 0.03, random.nextGaussian() * 0.5);
                    zigzag(buffer, pose, point, ground, 0.012F, power * (1 - age), random, false);
                }
            }
            // the newest end holds on to the runner, unless the run is over
            if (!own && aura.run > 0.3F && points.get(count - 1).distanceTo(feet) < 3) {
                points.add(feet.add(0, wire == 0 ? 0.12 : 0.85, 0));
                fade[count] = 0.9F;
            }
            line(buffer, pose, points, false, false, (wire == 0 ? 0.022F : 0.016F) * (0.7F + aura.charge * 0.6F), power, fade);
        }
    }

    /** View from the eyes: arcs jump around the hand at the edge of the screen. */
    private static void hand(VertexConsumer buffer, PoseStack.Pose pose, Vec3 left, Vec3 up, Aura aura, long now, Player player, RenderLevelStageEvent event) {
        Vec3 look = new Vec3(event.getCamera().getLookVector());
        int arcs = 1 + Math.round(aura.charge * 2 + aura.run * 2);
        for (int i = 0; i < arcs; i++) {
            long time = now + i * 37L;
            RandomSource random = RandomSource.create(time / 70 * 31 + i * 1009L);
            if (random.nextFloat() > 0.35F + aura.charge * 0.35F + aura.run * 0.2F) continue;
            double side = player.getMainArm() == net.minecraft.world.entity.HumanoidArm.RIGHT == (i % 3 != 2) ? -1 : 1;
            Vec3 palm = look.scale(0.95).add(left.scale(side * (0.62 + random.nextGaussian() * 0.06))).add(up.scale(-0.42 + random.nextGaussian() * 0.05));
            Vec3 end = palm.add(left.scale(-side * (0.05 + random.nextDouble() * 0.22))).add(up.scale(random.nextGaussian() * 0.14 + 0.08)).add(look.scale(random.nextDouble() * 0.3));
            zigzag(buffer, pose, palm, end, 0.006F, 0.75F, random, true);
        }
    }

    private static void spark(VertexConsumer buffer, PoseStack.Pose pose, Vec3 camera, Spark spark, float partial) {
        Vec3 head = spark.old.lerp(spark.pos, partial).subtract(camera);
        double distance = head.length();
        if (distance < 0.4 || distance > 64) return;
        Vec3 tail = head.subtract(spark.speed.scale(0.9)), direction = along(tail, head, head);
        if (direction == null) return;
        float alpha = 1 - (spark.age + partial) / spark.life;
        Vec3 side = head.normalize().cross(direction), middle = head.lerp(tail, 0.3);
        for (int i = 0; i < 2; i++) {
            Vec3 edge = side.scale(i == 0 ? 0.06 : 0.014), front = head.add(direction.scale(i == 0 ? 0.06 : 0.01));
            int r = i == 0 ? 60 : 235, g = i == 0 ? 140 : 248, a = shade(alpha * (i == 0 ? 0.6F : 1));
            for (int sign = -1; sign <= 1; sign += 2) {
                glow(buffer, pose, middle, r, g, 255, a);
                glow(buffer, pose, front, r, g, 255, i == 0 ? 0 : a);
                glow(buffer, pose, middle.add(edge.scale(sign)), r, g, 255, 0);
                glow(buffer, pose, tail, r, g, 255, 0);
            }
        }
    }

    private static void ring(VertexConsumer buffer, PoseStack.Pose pose, Vec3 camera, Ring ring, float age, long now) {
        double radius = ring.radius() * (1 - Math.pow(1 - age, 3));
        RandomSource random = RandomSource.create(ring.born() + now / 70);
        int parts = Mth.clamp((int) (ring.radius() * 2.5), 14, 48);
        Vec3 center = ring.center().subtract(camera);
        double jitter = Math.min(0.12, radius * 0.03);
        List<Vec3> points = new ArrayList<>(parts);
        for (int i = 0; i < parts; i++) {
            double angle = Math.PI * 2 * i / parts, distance = radius + random.nextGaussian() * jitter;
            points.add(center.add(Math.cos(angle) * distance, random.nextGaussian() * jitter, Math.sin(angle) * distance));
        }
        line(buffer, pose, points, true, false, 0.03F + ring.radius() * 0.006F, (1 - age) * 0.9F);
    }

    /** Jagged line between two camera relative points with a few branches. */
    private static void bolt(VertexConsumer buffer, PoseStack.Pose pose, Vec3 from, Vec3 to, float width, float alpha, RandomSource random, int branches) {
        bolt(buffer, pose, from, to, width, alpha, random, branches, false);
    }

    private static void bolt(VertexConsumer buffer, PoseStack.Pose pose, Vec3 from, Vec3 to, float width, float alpha, RandomSource random, int branches, boolean branch) {
        Vec3 line = to.subtract(from);
        double length = line.length();
        if (length < 0.05 || alpha <= 0.01F) return;
        int parts = Mth.clamp((int) (length * 1.2), 3, 18);
        double spread = Math.min(0.9, length * 0.06);
        List<Vec3> points = new ArrayList<>(parts + 1);
        points.add(from);
        for (int i = 1; i <= parts; i++) {
            Vec3 point = from.add(line.scale(i / (double) parts));
            if (i < parts) {
                // only sideways: a shift along the line would fold the bolt back on itself
                Vec3 shift = new Vec3(random.nextGaussian() * spread, random.nextGaussian() * spread, random.nextGaussian() * spread);
                point = point.add(shift.subtract(line.scale(shift.dot(line) / (length * length))));
            }
            points.add(point);
            if (branches > 0 && i > 1 && i < parts && random.nextInt(4) == 0) {
                branches--;
                Vec3 side = line.scale(0.12 + random.nextDouble() * 0.12).add(random.nextGaussian() * length * 0.1, random.nextGaussian() * length * 0.05, random.nextGaussian() * length * 0.1);
                bolt(buffer, pose, point, point.add(side), width * 0.5F, alpha * 0.7F, random, 0, true);
            }
        }
        line(buffer, pose, points, false, branch, width, alpha);
    }

    /** Wide halo, bright glow and white core along one path. */
    private static void line(VertexConsumer buffer, PoseStack.Pose pose, List<Vec3> points, boolean closed, boolean branch, float width, float alpha) {
        line(buffer, pose, points, closed, branch, width, alpha, null);
    }

    /** The same with its own brightness at every point. */
    private static void line(VertexConsumer buffer, PoseStack.Pose pose, List<Vec3> points, boolean closed, boolean branch, float width, float alpha, float[] fade) {
        strip(buffer, pose, points, closed, branch, width, 6, 40, 110, 255, alpha * 0.5F, 0, fade);
        strip(buffer, pose, points, closed, branch, width, 2.2F, 110, 200, 255, alpha * 0.8F, 0, fade);
        strip(buffer, pose, points, closed, branch, width, 0.6F, 255, 255, 255, alpha, alpha, fade);
    }

    /**
     * One continuous band that faces the camera. Neighbour segments share the inner corner of a bend, and a fan rounds its outer side,
     * so the glow has neither gaps nor doubled spots there. A branch grows out of its bolt: its glow starts from zero.
     */
    private static void strip(VertexConsumer buffer, PoseStack.Pose pose, List<Vec3> points, boolean closed, boolean branch, float thickness, float scale, int r, int g, int b, float alpha, float edgeAlpha, float[] fade) {
        float width = thickness * scale;
        int count = points.size(), segments = closed ? count : count - 1;
        int[] middles = new int[count], edges = new int[count];
        for (int i = 0; i < count; i++) {
            middles[i] = shade(fade == null ? alpha : alpha * fade[i]);
            edges[i] = shade(fade == null ? edgeAlpha : edgeAlpha * fade[i]);
        }
        // corners of every segment: start +, start -, end +, end -
        Vec3[][] corners = new Vec3[segments][4];
        for (int i = 0; i < count; i++) {
            Vec3 point = points.get(i);
            int middle = middles[i], edge = edges[i];
            // a bolt that passes right by the camera must not cover the screen
            double size = width * Math.min(1, point.length() * 0.012 / thickness);
            int before = i > 0 ? i - 1 : closed ? segments - 1 : -1, after = i < segments ? i : -1;
            Vec3 in = before < 0 ? null : along(points.get(before), point, point), out = after < 0 ? null : along(point, points.get((i + 1) % count), point);
            if (in == null && out == null) continue;
            Vec3 view = point.normalize();
            if (in == null || out == null) {
                Vec3 direction = in == null ? out : in, side = view.cross(direction).scale(size);
                if (in == null) {
                    corners[after][0] = point.add(side);
                    corners[after][1] = point.subtract(side);
                } else {
                    corners[before][2] = point.add(side);
                    corners[before][3] = point.subtract(side);
                }
                if (!branch || in != null) fan(buffer, pose, point, side, direction.scale(in == null ? -size : size), Math.PI, r, g, b, middle, edge);
                continue;
            }
            Vec3 a = view.cross(in), c = view.cross(out);
            double cos = Mth.clamp(a.dot(c), -1, 1), sign = out.dot(a) >= 0 ? 1 : -1;
            Vec3 half = a.add(c);
            half = half.lengthSqr() < 1.0E-6 ? out.scale(sign) : half.normalize();
            // half of the visible length: inner corners of neighbour bends must never cross
            double limit = Math.min(visible(points.get(before), point), visible(points.get((i + 1) % count), point)) * 0.5;
            Vec3 inner = point.add(half.scale(sign * Math.min(size / Math.max(0.01, half.dot(a)), limit)));
            Vec3 outerIn = a.scale(-sign * size), outerOut = c.scale(-sign * size);
            int near = sign > 0 ? 0 : 1, far = 1 - near;
            corners[before][2 + near] = inner;
            corners[after][near] = inner;
            corners[before][2 + far] = point.add(outerIn);
            corners[after][far] = point.add(outerOut);
            double angle = Math.acos(cos);
            if (angle > 0.01) {
                Vec3 turn = outerOut.subtract(outerIn.scale(cos));
                turn = turn.lengthSqr() < 1.0E-12 ? in.scale(size) : turn.normalize().scale(size);
                fan(buffer, pose, point, outerIn, turn, angle, r, g, b, middle, edge);
            }
        }
        for (int i = 0; i < segments; i++) {
            Vec3 from = points.get(i), to = points.get((i + 1) % count);
            int next = (i + 1) % count, start = branch && i == 0 ? 0 : middles[i];
            for (int side = 0; side < 2; side++) {
                Vec3 first = corners[i][side], second = corners[i][2 + side];
                if (first == null || second == null) continue;
                glow(buffer, pose, from, r, g, b, start);
                glow(buffer, pose, to, r, g, b, middles[next]);
                glow(buffer, pose, second, r, g, b, edges[next]);
                glow(buffer, pose, first, r, g, b, Math.min(start, edges[i]));
            }
        }
    }

    /** Direction of a segment as it is seen at the point, or null when it goes straight along the view. */
    private static Vec3 along(Vec3 from, Vec3 to, Vec3 point) {
        Vec3 view = point.normalize(), line = to.subtract(from);
        line = line.subtract(view.scale(line.dot(view)));
        return line.lengthSqr() < 1.0E-8 ? null : line.normalize();
    }

    /** Length of a segment without its part along the view. */
    private static double visible(Vec3 other, Vec3 point) {
        Vec3 view = point.normalize(), line = other.subtract(point);
        return line.subtract(view.scale(line.dot(view))).length();
    }

    /** Sector around the center from the first radius towards the second one, which is perpendicular to it. */
    private static void fan(VertexConsumer buffer, PoseStack.Pose pose, Vec3 center, Vec3 first, Vec3 second, double angle, int r, int g, int b, int middle, int edge) {
        int parts = Math.max(1, (int) Math.ceil(angle / 0.8)) * 2;
        for (int i = 0; i < parts; i += 2) {
            glow(buffer, pose, center, r, g, b, middle);
            for (int j = 0; j < 3; j++) {
                double turn = angle * (i + j) / parts;
                glow(buffer, pose, center.add(first.scale(Math.cos(turn))).add(second.scale(Math.sin(turn))), r, g, b, edge);
            }
        }
    }

    /** Round spot that fades to its edge. */
    private static void disc(VertexConsumer buffer, PoseStack.Pose pose, Vec3 center, Vec3 left, Vec3 up, float radius, int r, int g, int b, float alpha) {
        int a = shade(alpha), parts = 16;
        for (int i = 0; i < parts; i += 2) {
            glow(buffer, pose, center, r, g, b, a);
            for (int j = 0; j < 3; j++) {
                double angle = Math.PI * 2 * (i + j) / parts;
                glow(buffer, pose, center.add(left.scale(Math.cos(angle) * radius)).add(up.scale(Math.sin(angle) * radius)), r, g, b, 0);
            }
        }
    }

    private static void glow(VertexConsumer buffer, PoseStack.Pose pose, Vec3 pos, int r, int g, int b, int a) {
        buffer.vertex(pose.pose(), (float) pos.x, (float) pos.y, (float) pos.z).color(r, g, b, a).endVertex();
    }
}
