package com.pyding.vp.entity;

import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.entity.castle.CastleWallEntity;
import com.pyding.vp.entity.castle.IceCastleEntity;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import java.util.function.Supplier;
import com.pyding.vp.fabric.ModRegistry;

public class ModEntities {
    public static final ModRegistry<EntityType<?>> ENTITIES =
            new ModRegistry<>(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE, VestigesOfThePresent.MODID);

    public static void register() {}

    public static final Supplier<EntityType<com.pyding.vp.entity.winter.WinterSnowman>> WINTER_SNOWMAN =
            ENTITIES.register("winter_snowman", () -> FabricEntityTypeBuilder.<com.pyding.vp.entity.winter.WinterSnowman>create(MobCategory.MISC, com.pyding.vp.entity.winter.WinterSnowman::new)
                    .specificSpawnBlocks(net.minecraft.world.level.block.Blocks.POWDER_SNOW).dimensions(EntityDimensions.scalable(0.7F, 1.9F)).trackRangeChunks(8).build());
    public static final Supplier<EntityType<com.pyding.vp.entity.winter.WinterGift>> WINTER_GIFT =
            ENTITIES.register("winter_gift", () -> FabricEntityTypeBuilder.<com.pyding.vp.entity.winter.WinterGift>create(MobCategory.MISC, com.pyding.vp.entity.winter.WinterGift::new)
                    .dimensions(EntityDimensions.scalable(0.9F, 0.9F)).trackRangeChunks(8).trackedUpdateRate(20).disableSummon().fireImmune().build());
    public static final Supplier<EntityType<com.pyding.vp.entity.winter.WinterColdFlake>> WINTER_COLD_FLAKE =
            ENTITIES.register("winter_cold_flake", () -> FabricEntityTypeBuilder.<com.pyding.vp.entity.winter.WinterColdFlake>create(MobCategory.MISC, com.pyding.vp.entity.winter.WinterColdFlake::new)
                    .dimensions(EntityDimensions.scalable(0.7F, 0.7F)).trackRangeChunks(8).trackedUpdateRate(2).fireImmune().disableSummon().build());

    public static final Supplier<EntityType<IceCastleEntity>> ICE_CASTLE =
            ENTITIES.register("ice_castle", () -> FabricEntityTypeBuilder.<IceCastleEntity>create(MobCategory.MISC, IceCastleEntity::new)
                    .dimensions(EntityDimensions.scalable(0.1F, 0.1F)).trackRangeChunks(12).trackedUpdateRate(20).fireImmune().disableSummon()
                    .build());

    public static final Supplier<EntityType<CastleWallEntity>> CASTLE_WALL =
            ENTITIES.register("castle_wall", () -> FabricEntityTypeBuilder.<CastleWallEntity>create(MobCategory.MISC, CastleWallEntity::new)
                    .dimensions(EntityDimensions.scalable(1.0F, 1.0F)).trackRangeChunks(12).trackedUpdateRate(20).fireImmune().disableSummon().disableSaving()
                    .build());

    public static final Supplier<EntityType<RollingSnowball>> ROLLING_SNOWBALL =
            ENTITIES.register("rolling_snowball", () -> FabricEntityTypeBuilder.<RollingSnowball>create(MobCategory.MISC, RollingSnowball::new)
                    .dimensions(EntityDimensions.scalable(2.0F, 2.0F)).trackRangeChunks(8).trackedUpdateRate(2)
                    .build());

    public static final Supplier<EntityType<BlackHole>> BLACK_HOLE =
            ENTITIES.register("black_hole", () -> FabricEntityTypeBuilder.<BlackHole>create(MobCategory.MISC, BlackHole::new)
                    .dimensions(EntityDimensions.scalable(11.0F, 11.0F))
                    .trackRangeChunks(64)
                    .build());

    public static final Supplier<EntityType<VortexEntity>> VORTEX =
            ENTITIES.register("vortex", () -> FabricEntityTypeBuilder.<VortexEntity>create(MobCategory.MISC, VortexEntity::new)
                    .dimensions(EntityDimensions.scalable(11.0F, 11.0F))
                    .trackRangeChunks(64)
                    .build());

    public static final Supplier<EntityType<HunterKiller>> KILLER =
            ENTITIES.register("killer", () -> FabricEntityTypeBuilder.create(MobCategory.MONSTER, HunterKiller::new)
                    .dimensions(EntityDimensions.scalable(2.0F, 2.0F))
                    .trackRangeChunks(64)
                    .build());

    public static final Supplier<EntityType<EasterEggEntity>> EASTER_EGG_ENTITY =
            ENTITIES.register("easter_egg_entity", () -> FabricEntityTypeBuilder.<EasterEggEntity>create(MobCategory.MISC, EasterEggEntity::new)
                    .dimensions(EntityDimensions.scalable(1.0F, 1.0F))
                    .trackRangeChunks(64)
                    .build());

    public static final Supplier<EntityType<CloudEntity>> CLOUD_ENTITY =
            ENTITIES.register("cloud_entity", () -> FabricEntityTypeBuilder.<CloudEntity>create(MobCategory.MISC, CloudEntity::new)
                    .dimensions(EntityDimensions.scalable(3.0F, 3.0F))
                    .trackRangeChunks(64)
                    .build());

    public static final Supplier<EntityType<HungryOyster>> OYSTER =
            ENTITIES.register("oyster", () -> FabricEntityTypeBuilder.create(MobCategory.WATER_CREATURE, HungryOyster::new)
                    .dimensions(EntityDimensions.scalable(3.0F, 3.0F))
                    .trackRangeChunks(64)
                    .build());

    public static final Supplier<EntityType<SillySeashell>> SEASHELL =
            ENTITIES.register("seashell", () -> FabricEntityTypeBuilder.create(MobCategory.WATER_CREATURE, SillySeashell::new)
                    .dimensions(EntityDimensions.scalable(3.0F, 3.0F))
                    .trackRangeChunks(64)
                    .build());

    public static final Supplier<EntityType<ShellHealEntity>> SHELLHEAL =
            ENTITIES.register("shellheal", () -> FabricEntityTypeBuilder.<ShellHealEntity>create(MobCategory.MISC, ShellHealEntity::new)
                    .dimensions(EntityDimensions.scalable(1.0F, 1.0F))
                    .trackRangeChunks(64)
                    .build());
}
