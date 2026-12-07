package com.pyding.vp.entity;

import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.entity.castle.CastleWallEntity;
import com.pyding.vp.entity.castle.IceCastleEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, VestigesOfThePresent.MODID);

    public static void register(IEventBus eventBus) {
        ENTITIES.register(eventBus);
    }

    public static final DeferredHolder<EntityType<?>, EntityType<com.pyding.vp.entity.winter.WinterSnowman>> WINTER_SNOWMAN =
            ENTITIES.register("winter_snowman", () -> EntityType.Builder.<com.pyding.vp.entity.winter.WinterSnowman>of(com.pyding.vp.entity.winter.WinterSnowman::new, MobCategory.MISC)
                    .immuneTo(net.minecraft.world.level.block.Blocks.POWDER_SNOW).sized(0.7F, 1.9F).eyeHeight(1.7F).clientTrackingRange(8).build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID, "winter_snowman"))));
    public static final DeferredHolder<EntityType<?>, EntityType<com.pyding.vp.entity.winter.WinterGift>> WINTER_GIFT =
            ENTITIES.register("winter_gift", () -> EntityType.Builder.<com.pyding.vp.entity.winter.WinterGift>of(com.pyding.vp.entity.winter.WinterGift::new, MobCategory.MISC)
                    .sized(0.9F, 0.9F).clientTrackingRange(8).updateInterval(20).noSummon().fireImmune().build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID, "winter_gift"))));
    public static final DeferredHolder<EntityType<?>, EntityType<com.pyding.vp.entity.winter.WinterColdFlake>> WINTER_COLD_FLAKE =
            ENTITIES.register("winter_cold_flake", () -> EntityType.Builder.<com.pyding.vp.entity.winter.WinterColdFlake>of(com.pyding.vp.entity.winter.WinterColdFlake::new, MobCategory.MISC)
                    .sized(0.7F, 0.7F).clientTrackingRange(8).updateInterval(2).fireImmune().noSummon().build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID, "winter_cold_flake"))));

    public static final DeferredHolder<EntityType<?>, EntityType<IceCastleEntity>> ICE_CASTLE =
            ENTITIES.register("ice_castle", () -> EntityType.Builder.<IceCastleEntity>of(IceCastleEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).clientTrackingRange(12).updateInterval(20).fireImmune().noSummon()
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID, "ice_castle"))));

    public static final DeferredHolder<EntityType<?>, EntityType<CastleWallEntity>> CASTLE_WALL =
            ENTITIES.register("castle_wall", () -> EntityType.Builder.<CastleWallEntity>of(CastleWallEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(12).updateInterval(20).fireImmune().noSummon().noSave()
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID, "castle_wall"))));

    public static final DeferredHolder<EntityType<?>, EntityType<RollingSnowball>> ROLLING_SNOWBALL =
            ENTITIES.register("rolling_snowball", () -> EntityType.Builder.<RollingSnowball>of(RollingSnowball::new, MobCategory.MISC)
                    .sized(2.0F, 2.0F).clientTrackingRange(8).updateInterval(2)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID, "rolling_snowball"))));

    public static final DeferredHolder<EntityType<?>, EntityType<BlackHole>> BLACK_HOLE =
            ENTITIES.register("black_hole", () -> EntityType.Builder.<BlackHole>of(BlackHole::new, MobCategory.MISC)
                    .sized(11.0F, 11.0F)
                    .clientTrackingRange(64)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID, "black_hole"))));

    public static final DeferredHolder<EntityType<?>, EntityType<VortexEntity>> VORTEX =
            ENTITIES.register("vortex", () -> EntityType.Builder.<VortexEntity>of(VortexEntity::new, MobCategory.MISC)
                    .sized(11.0F, 11.0F)
                    .clientTrackingRange(64)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID, "vortex"))));

    public static final DeferredHolder<EntityType<?>, EntityType<HunterKiller>> KILLER =
            ENTITIES.register("killer", () -> EntityType.Builder.of(HunterKiller::new, MobCategory.MONSTER)
                    .sized(2.0F, 2.0F)
                    .clientTrackingRange(64)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID, "killer"))));

    public static final DeferredHolder<EntityType<?>, EntityType<EasterEggEntity>> EASTER_EGG_ENTITY =
            ENTITIES.register("easter_egg_entity", () -> EntityType.Builder.<EasterEggEntity>of(EasterEggEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(64)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID, "easter_egg_entity"))));

    public static final DeferredHolder<EntityType<?>, EntityType<CloudEntity>> CLOUD_ENTITY =
            ENTITIES.register("cloud_entity", () -> EntityType.Builder.<CloudEntity>of(CloudEntity::new, MobCategory.MISC)
                    .sized(3.0F, 3.0F)
                    .clientTrackingRange(64)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID, "cloud_entity"))));

    public static final DeferredHolder<EntityType<?>, EntityType<HungryOyster>> OYSTER =
            ENTITIES.register("oyster", () -> EntityType.Builder.of(HungryOyster::new, MobCategory.WATER_CREATURE)
                    .sized(3.0F, 3.0F)
                    .clientTrackingRange(64)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID, "oyster"))));

    public static final DeferredHolder<EntityType<?>, EntityType<SillySeashell>> SEASHELL =
            ENTITIES.register("seashell", () -> EntityType.Builder.of(SillySeashell::new, MobCategory.WATER_CREATURE)
                    .sized(3.0F, 3.0F)
                    .clientTrackingRange(64)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID, "seashell"))));

    public static final DeferredHolder<EntityType<?>, EntityType<ShellHealEntity>> SHELLHEAL =
            ENTITIES.register("shellheal", () -> EntityType.Builder.<ShellHealEntity>of(ShellHealEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(64)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID, "shellheal"))));
}
