package com.pyding.vp.entity;

import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.entity.castle.CastleWallEntity;
import com.pyding.vp.entity.castle.IceCastleEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES, VestigesOfThePresent.MODID);

    public static void register(IEventBus eventBus) {
        ENTITIES.register(eventBus);
    }

    public static final RegistryObject<EntityType<com.pyding.vp.entity.winter.WinterSnowman>> WINTER_SNOWMAN =
            ENTITIES.register("winter_snowman", () -> EntityType.Builder.<com.pyding.vp.entity.winter.WinterSnowman>of(com.pyding.vp.entity.winter.WinterSnowman::new, MobCategory.MISC)
                    .immuneTo(net.minecraft.world.level.block.Blocks.POWDER_SNOW).sized(0.7F, 1.9F).clientTrackingRange(8).build("vp:winter_snowman"));
    public static final RegistryObject<EntityType<com.pyding.vp.entity.winter.WinterGift>> WINTER_GIFT =
            ENTITIES.register("winter_gift", () -> EntityType.Builder.<com.pyding.vp.entity.winter.WinterGift>of(com.pyding.vp.entity.winter.WinterGift::new, MobCategory.MISC)
                    .sized(0.9F, 0.9F).clientTrackingRange(8).updateInterval(20).noSummon().fireImmune().build("vp:winter_gift"));
    public static final RegistryObject<EntityType<com.pyding.vp.entity.winter.WinterColdFlake>> WINTER_COLD_FLAKE =
            ENTITIES.register("winter_cold_flake", () -> EntityType.Builder.<com.pyding.vp.entity.winter.WinterColdFlake>of(com.pyding.vp.entity.winter.WinterColdFlake::new, MobCategory.MISC)
                    .sized(0.7F, 0.7F).clientTrackingRange(8).updateInterval(2).fireImmune().noSummon().build("vp:winter_cold_flake"));

    public static final RegistryObject<EntityType<IceCastleEntity>> ICE_CASTLE =
            ENTITIES.register("ice_castle", () -> EntityType.Builder.<IceCastleEntity>of(IceCastleEntity::new, MobCategory.MISC)
                    .sized(0.1F, 0.1F).clientTrackingRange(12).updateInterval(20).fireImmune().noSummon()
                    .build(VestigesOfThePresent.MODID + ":ice_castle"));

    public static final RegistryObject<EntityType<CastleWallEntity>> CASTLE_WALL =
            ENTITIES.register("castle_wall", () -> EntityType.Builder.<CastleWallEntity>of(CastleWallEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(12).updateInterval(20).fireImmune().noSummon().noSave()
                    .build(VestigesOfThePresent.MODID + ":castle_wall"));

    public static final RegistryObject<EntityType<RollingSnowball>> ROLLING_SNOWBALL =
            ENTITIES.register("rolling_snowball", () -> EntityType.Builder.<RollingSnowball>of(RollingSnowball::new, MobCategory.MISC)
                    .sized(2.0F, 2.0F).clientTrackingRange(8).updateInterval(2)
                    .build(new ResourceLocation("vp", "rolling_snowball").toString()));

    public static final RegistryObject<EntityType<BlackHole>> BLACK_HOLE =
            ENTITIES.register("black_hole", () -> EntityType.Builder.<BlackHole>of(BlackHole::new, MobCategory.MISC)
                    .sized(11.0F, 11.0F)
                    .clientTrackingRange(64)
                    .build(new ResourceLocation(VestigesOfThePresent.MODID, "black_hole").toString()));

    public static final RegistryObject<EntityType<VortexEntity>> VORTEX =
            ENTITIES.register("vortex", () -> EntityType.Builder.<VortexEntity>of(VortexEntity::new, MobCategory.MISC)
                    .sized(11.0F, 11.0F)
                    .clientTrackingRange(64)
                    .build(new ResourceLocation(VestigesOfThePresent.MODID, "vortex").toString()));

    public static final RegistryObject<EntityType<HunterKiller>> KILLER =
            ENTITIES.register("killer", () -> EntityType.Builder.of(HunterKiller::new, MobCategory.MONSTER)
                    .sized(2.0F, 2.0F)
                    .clientTrackingRange(64)
                    .build(new ResourceLocation(VestigesOfThePresent.MODID, "killer").toString()));

    public static final RegistryObject<EntityType<EasterEggEntity>> EASTER_EGG_ENTITY =
            ENTITIES.register("easter_egg_entity", () -> EntityType.Builder.<EasterEggEntity>of(EasterEggEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(64)
                    .build(new ResourceLocation(VestigesOfThePresent.MODID, "easter_egg_entity").toString()));

    public static final RegistryObject<EntityType<CloudEntity>> CLOUD_ENTITY =
            ENTITIES.register("cloud_entity", () -> EntityType.Builder.<CloudEntity>of(CloudEntity::new, MobCategory.MISC)
                    .sized(3.0F, 3.0F)
                    .clientTrackingRange(64)
                    .build(new ResourceLocation(VestigesOfThePresent.MODID, "cloud_entity").toString()));

    public static final RegistryObject<EntityType<HungryOyster>> OYSTER =
            ENTITIES.register("oyster", () -> EntityType.Builder.of(HungryOyster::new, MobCategory.WATER_CREATURE)
                    .sized(3.0F, 3.0F)
                    .clientTrackingRange(64)
                    .build(new ResourceLocation(VestigesOfThePresent.MODID, "oyster").toString()));

    public static final RegistryObject<EntityType<SillySeashell>> SEASHELL =
            ENTITIES.register("seashell", () -> EntityType.Builder.of(SillySeashell::new, MobCategory.WATER_CREATURE)
                    .sized(3.0F, 3.0F)
                    .clientTrackingRange(64)
                    .build(new ResourceLocation(VestigesOfThePresent.MODID, "seashell").toString()));

    public static final RegistryObject<EntityType<ShellHealEntity>> SHELLHEAL =
            ENTITIES.register("shellheal", () -> EntityType.Builder.<ShellHealEntity>of(ShellHealEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(64)
                    .build(new ResourceLocation(VestigesOfThePresent.MODID, "shellheal").toString()));
}
