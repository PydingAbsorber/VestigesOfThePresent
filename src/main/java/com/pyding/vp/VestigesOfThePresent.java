package com.pyding.vp;

import com.mojang.logging.LogUtils;
import com.pyding.vp.capability.VestigeCapProvider;
import com.pyding.vp.client.sounds.SoundRegistry;
import com.pyding.vp.effects.VPEffects;
import com.pyding.vp.entity.ModEntities;
import com.pyding.vp.item.ModCreativeModTab;
import com.pyding.vp.item.ModItems;
import com.pyding.vp.util.*;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.resources.ResourceLocation;
import com.pyding.vp.capability.VestigeCap;
import com.pyding.vp.network.PacketHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import org.slf4j.Logger;

@Mod(VestigesOfThePresent.MODID)
public class VestigesOfThePresent {
    public static final String MODID = "vp";
    public static final String VERSION = "1.20.1:1.8.0";
    public static final Logger LOGGER = LogUtils.getLogger();

    public VestigesOfThePresent() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        modEventBus.addListener(this::registerCapabilities);
        LeaderboardUtil.forceReloadAsync();
        modEventBus.addListener(this::commonSetup);
        MinecraftForge.EVENT_BUS.register(this);
        modEventBus.addListener(this::addCreative);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, ConfigHandler.SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);
        ModItems.register(modEventBus);
        ModEntities.ENTITIES.register(modEventBus);
        ModCreativeModTab.register(modEventBus);
        VPEffects.register(modEventBus);
        com.pyding.vp.effects.SnowflakeParticles.register(modEventBus);
        SoundRegistry.register(modEventBus);
        modEventBus.addListener(this::postInit);
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) { event.register(VestigeCap.class); }

    @SubscribeEvent
    public void attachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) event.addCapability(new ResourceLocation(MODID, "properties"), new VestigeCapProvider());
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(PacketHandler::register);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if(event.getTab() == ModCreativeModTab.VP_TAB.get()){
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
            if (net.minecraftforge.fml.loading.FMLEnvironment.dist == net.minecraftforge.api.distmarker.Dist.CLIENT
                    ? com.pyding.vp.client.WinterClientState.active() : com.pyding.vp.entity.winter.WinterEvent.active())
                event.accept(ModItems.WINTER_BOOK.get());
            event.accept(ModItems.WELCOME_BOOK.get());
            event.accept(ModItems.GUIDE_BOOK.get());
            event.accept(ModItems.NIGHTMARE_BOOK.get());
            event.accept(ModItems.EVENT_HORIZON.get());
        }
    }

    private void postInit(InterModEnqueueEvent event) {
        LOGGER.info("Sending messages to Curios API...");
        VPUtil.initEntities();
        VPUtil.initItems();
        VPUtil.initBlocks();
        VPUtil.initFlowers();
        VPUtil.initWorlds();
        VPUtil.initEffects();
        VPUtilParticles.fillParticleMaps();
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
    }
}
