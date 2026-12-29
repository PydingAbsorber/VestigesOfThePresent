package com.pyding.vp;

import com.mojang.logging.LogUtils;
import com.pyding.vp.client.sounds.SoundRegistry;
import com.pyding.vp.effects.SnowflakeParticles;
import com.pyding.vp.effects.VPEffects;
import com.pyding.vp.events.EntityCreation;
import com.pyding.vp.fabric.TrinketAccess;
import com.pyding.vp.item.ModCreativeModTab;
import com.pyding.vp.item.ModItems;
import com.pyding.vp.network.PacketHandler;
import com.pyding.vp.util.*;
import fuzs.forgeconfigapiport.fabric.api.forge.v4.ForgeConfigRegistry;
import net.fabricmc.api.ModInitializer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraftforge.fml.config.ModConfig;
import org.slf4j.Logger;

public class VestigesOfThePresent implements ModInitializer {
    public static final String MODID = "vp";
    public static final String VERSION = "1.21.1:1.8.2";
    public static final Logger LOGGER = LogUtils.getLogger();

    @Override
    public void onInitialize() {
        ForgeConfigRegistry.INSTANCE.register(MODID, ModConfig.Type.COMMON, ConfigHandler.SPEC);
        ForgeConfigRegistry.INSTANCE.register(MODID, ModConfig.Type.CLIENT, ClientConfig.SPEC);
        ForgeConfigRegistry.INSTANCE.register(MODID, ModConfig.Type.SERVER, ServerConfig.SPEC);
        ModItems.register();
        EntityCreation.createAttributes();
        ModCreativeModTab.register();
        VPEffects.register();
        SnowflakeParticles.register();
        SoundRegistry.register();
        TrinketAccess.register();
        PacketHandler.register();
        VPUtil.initEntities();
        VPUtil.initItems();
        VPUtil.initBlocks();
        VPUtil.initFlowers();
        VPUtil.initWorlds();
        VPUtil.initEffects();
        VPUtilParticles.fillParticleMaps();
        LeaderboardUtil.forceReloadAsync();
        com.pyding.vp.fabric.GameEvents.register();
    }

    public static void addCreative(CreativeModeTab.ItemDisplayParameters params, CreativeModeTab.Output event) {
    event.accept(ModItems.ANEMOCULUS.get());
    event.accept(ModItems.CROWN.get());
    event.accept(ModItems.ATLAS.get());
    event.accept(ModItems.KILLER.get());
    event.accept(ModItems.MASK.get());
    event.accept(ModItems.DONUT.get());
    event.accept(ModItems.MARK.get());
    event.accept(ModItems.EARS.get());
    event.accept(ModItems.MIDAS.get());
    event.accept(ModItems.ANOMALY.get());
    event.accept(ModItems.ARMOR.get());
    event.accept(ModItems.BOOK.get());
    event.accept(ModItems.PRISM.get());
    event.accept(ModItems.CHAOS.get());
    event.accept(ModItems.DEVOURER.get());
    event.accept(ModItems.FLOWER.get());
    event.accept(ModItems.CATALYST.get());
    event.accept(ModItems.BALL.get());
    event.accept(ModItems.TRIGON.get());
    event.accept(ModItems.SOULBLIGHTER.get());
    event.accept(ModItems.RUNE.get());
    event.accept(ModItems.LYRA.get());
    event.accept(ModItems.PEARL.get());
    event.accept(ModItems.WHIRLPOOL.get());
    event.accept(ModItems.ARCHLINX.get());
    event.accept(ModItems.TREASURE.get());
    event.accept(ModItems.SNOWFLAKE.get());
    event.accept(ModItems.STELLAR.get());
    event.accept(ModItems.REFRESHER.get());
    event.accept(ModItems.RING_OF_FALLEN_STAR.get());
    event.accept(ModItems.EARRING_OF_DEAD_HOPES.get());
    event.accept(ModItems.BELT_OF_BROKEN_MEMORIES.get());
    event.accept(ModItems.NECKLACE_OF_TORTURED_DREAMS.get());
    event.accept(ModItems.BOX.get());
    event.accept(ModItems.BOX_SAPLINGS.get());
    event.accept(ModItems.MYSTERY_CHEST.get());
    event.accept(ModItems.MINERAL_CLUSTER.get());
    event.accept(ModItems.SHARD.get());
    event.accept(ModItems.NIGHTMARESHARD.get());
    event.accept(ModItems.VORTEX.get());
    if(VPUtil.isEasterEvent()) {
        event.accept(ModItems.EASTER_EGG.get());
        event.accept(ModItems.BOX_EGGS.get());
    }
    event.accept(ModItems.HEARTY_PEARL.get());
    event.accept(ModItems.SEASHELL.get());
    event.accept(ModItems.FLIRTY_JELLYFISH.get());
    event.accept(ModItems.OYSTER_SUMMONER.get());
    event.accept(ModItems.SEASHELL_SUMMONER.get());
    event.accept(ModItems.CORRUPT_FRAGMENT.get());
    event.accept(ModItems.CORRUPT_ITEM.get());
    event.accept(ModItems.CHAOS_ORB.get());
    event.accept(ModItems.CELESTIAL_MIRROR.get());
    if (net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT
            ? com.pyding.vp.client.WinterClientState.active() : com.pyding.vp.entity.winter.WinterEvent.active())
        event.accept(ModItems.WINTER_BOOK.get());
    event.accept(ModItems.WELCOME_BOOK.get());
    event.accept(ModItems.GUIDE_BOOK.get());
    event.accept(ModItems.NIGHTMARE_BOOK.get());
    event.accept(ModItems.EVENT_HORIZON.get());
    }
}
