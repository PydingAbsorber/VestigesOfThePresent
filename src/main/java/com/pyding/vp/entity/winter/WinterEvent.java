package com.pyding.vp.entity.winter;

import com.pyding.vp.capability.VestigeCapProvider;

import com.pyding.vp.capability.VestigeCap;
import com.pyding.vp.entity.ModEntities;
import com.pyding.vp.item.ModItems;
import com.pyding.vp.util.ServerConfig;
import com.pyding.vp.util.VPUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class WinterEvent {
    public static final String OWNER = "VPWinterDefense";
    public static final String EXPIRY = "VPWinterExpiry";
    public static final int RADIUS = 32;
    private static String poolKeywords;
    private static List<EntityType<?>> normalSnapshot = List.of(), bossSnapshot = List.of();
    private static List<EntityType<?>> icy = List.of(), other = List.of(), icyBoss = List.of(), otherBoss = List.of();

    private WinterEvent() {}

    public static boolean active() {
        return ServerConfig.SPEC.isLoaded() && (ServerConfig.winterEvent.get() || WinterRules.inSeason(LocalDate.now()));
    }

    public static boolean activeFor(Player player) {
        if (player != null && player.level().isClientSide && player.getPersistentData().contains("VPWinterActive"))
            return player.getPersistentData().getBoolean("VPWinterActive");
        return active();
    }

    public static void announce(ServerPlayer player) {
        boolean active = active();
        if (!player.getPersistentData().contains("VPWinterActive") || player.getPersistentData().getBoolean("VPWinterActive") != active) {
            player.getPersistentData().putBoolean("VPWinterActive", active);
            VPUtil.sync(player);
        }
        if (!active) return;
        VestigeCap cap = player.getCapability(VestigeCapProvider.playerCap).orElse(null);
        if (cap == null) return;
        int season = WinterRules.season(LocalDate.now());
        if (cap.getWinterSeason() == season) return;
        cap.setWinterSeason(season, player);
        player.sendSystemMessage(Component.literal("[Vestiges of the Present] ").withStyle(ChatFormatting.AQUA)
                .append(Component.translatable("vp.winter.announcement").withStyle(ChatFormatting.WHITE)));
        if (!player.getInventory().contains(new ItemStack(ModItems.WINTER_BOOK.get())))
            VPUtil.giveStack(new ItemStack(ModItems.WINTER_BOOK.get()), player);
    }

    public static void playerTick(ServerPlayer player) {
        if (player.tickCount % 200 == 0 && ServerConfig.SPEC.isLoaded()) {
            announce(player);
            int maximum = VestigeCap.getMaximum(27, player);
            if (player.getPersistentData().getInt("VPMaxChallenge27") != maximum) {
                player.getPersistentData().putInt("VPMaxChallenge27", maximum);
                VPUtil.sync(player);
            }
        }
        if (player.tickCount % 1200 != 0 || !player.isAlive() || player.isSpectator() || !active()) return;
        ServerLevel level = player.serverLevel();
        if (!snowy(level, player.blockPosition())) return;
        double chance = Math.min(1.0, ServerConfig.winterSnowmanSpawnChance.get() * (snowing(level, player.blockPosition()) ? 2 : 1));
        if (player.getRandom().nextDouble() >= chance) return;
        if (!level.getEntitiesOfClass(WinterSnowman.class, player.getBoundingBox().inflate(64)).isEmpty()) return;
        WinterSnowman snowman = ModEntities.WINTER_SNOWMAN.get().create(level);
        if (snowman == null) return;
        snowman.refreshDimensions();
        for (int i = 0; i < 12; i++) {
            BlockPos pos = surface(level, player.blockPosition(), player.getRandom(), 18, 34);
            if (pos == null || !snowy(level, pos) || !place(level, snowman, pos)) continue;
            snowman.setHealth(snowman.getMaxHealth());
            snowman.setPersistenceRequired();
            level.addFreshEntity(snowman);
            return;
        }
    }

    public static boolean snowing(ServerLevel level, BlockPos pos) {
        return level.isRaining() && snowy(level, pos);
    }

    public static void notifySpawn(WinterSnowman snowman, ServerLevel level) {
        if (!active()) return;
        for (ServerPlayer player : level.players()) {
            if (!player.isAlive() || player.isSpectator() || player.distanceToSqr(snowman) > 64 * 64) continue;
            if (player.getMainHandItem().is(Items.CARROT) || player.getOffhandItem().is(Items.CARROT))
                player.sendSystemMessage(Component.translatable("vp.winter.snowman.nearby").withStyle(ChatFormatting.AQUA));
        }
    }

    private static boolean snowy(ServerLevel level, BlockPos pos) {
        var biome = level.getBiome(pos).value();
        return biome.hasPrecipitation() && biome.coldEnoughToSnow(pos);
    }

    static BlockPos surface(ServerLevel level, BlockPos center, RandomSource random, int min, int max) {
        double angle = random.nextDouble() * Math.PI * 2;
        double distance = min + random.nextDouble() * (max - min);
        int x = center.getX() + (int) Math.round(Math.cos(angle) * distance);
        int z = center.getZ() + (int) Math.round(Math.sin(angle) * distance);
        BlockPos column = new BlockPos(x, center.getY(), z);
        if (!level.hasChunkAt(column)) return null;
        BlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column);
        if (Math.abs(pos.getY() - center.getY()) > 12 || !level.getWorldBorder().isWithinBounds(pos)) return null;
        return pos;
    }

    static boolean place(ServerLevel level, Mob mob, BlockPos pos) {
        mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360, 0);
        AABB box = mob.getBoundingBox();
        if (!level.hasChunkAt(BlockPos.containing(box.minX, box.minY, box.minZ))
                || !level.hasChunkAt(BlockPos.containing(box.maxX, box.maxY, box.maxZ))) return false;
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)
                && level.noCollision(mob, box) && !level.containsAnyLiquid(box);
    }

    private static boolean eligible(EntityType<?> type) {
        return type.canSummon() && type != EntityType.ENDER_DRAGON && type != EntityType.GUARDIAN
                && type != EntityType.ELDER_GUARDIAN && type != ModEntities.KILLER.get()
                && type.getWidth() <= 5 && type.getHeight() <= 6;
    }

    private static boolean ice(EntityType<?> type, List<String> keywords) {
        var id = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        if (id == null) return false;
        for (String keyword : keywords) {
            if (keyword.indexOf(':') >= 0 ? id.toString().equals(keyword) : id.getPath().contains(keyword)) return true;
        }
        return false;
    }

    private static void refreshPools() {
        String keywords = ServerConfig.cruelFreezingMobKeywords.get();
        if (keywords.equals(poolKeywords) && normalSnapshot.equals(VPUtil.monsterList) && bossSnapshot.equals(VPUtil.bossList)) return;
        poolKeywords = keywords;
        normalSnapshot = List.copyOf(VPUtil.monsterList);
        bossSnapshot = List.copyOf(VPUtil.bossList);
        List<String> keys = java.util.Arrays.stream(keywords.split(",")).map(String::trim).map(s -> s.toLowerCase(Locale.ROOT)).filter(s -> !s.isEmpty()).toList();
        List<EntityType<?>> a = new ArrayList<>(), b = new ArrayList<>(), c = new ArrayList<>(), d = new ArrayList<>();
        for (EntityType<?> type : normalSnapshot) if (eligible(type)) (ice(type, keys) ? a : b).add(type);
        for (EntityType<?> type : bossSnapshot) if (eligible(type)) (ice(type, keys) ? c : d).add(type);
        icy = List.copyOf(a); other = List.copyOf(b); icyBoss = List.copyOf(c); otherBoss = List.copyOf(d);
    }

    static EntityType<?> choose(RandomSource random, boolean preferIce, boolean boss) {
        refreshPools();
        List<EntityType<?>> pool = preferIce ? (boss ? icyBoss : icy) : (boss ? otherBoss : other);
        if (pool.isEmpty()) pool = preferIce ? (boss ? otherBoss : other) : (boss ? icyBoss : icy);
        if (pool.isEmpty() && boss) return choose(random, preferIce, false);
        return pool.isEmpty() ? null : pool.get(random.nextInt(pool.size()));
    }

    static boolean isIce(EntityType<?> type) {
        return icy.contains(type) || icyBoss.contains(type);
    }
}
