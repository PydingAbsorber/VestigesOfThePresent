package com.pyding.vp.client;

import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.client.render.*;
import com.pyding.vp.client.render.blackhole.BlackHoleRenderer;
import com.pyding.vp.entity.ModEntities;
import com.pyding.vp.entity.models.Hunter;
import com.pyding.vp.item.ModItems;
import com.pyding.vp.item.accessories.BeltOfBrokenMemories;
import com.pyding.vp.item.accessories.EarringOfDeadHopes;
import com.pyding.vp.item.accessories.NecklaceOfTorturedDreams;
import com.pyding.vp.item.accessories.RingOfFallenStar;
import com.pyding.vp.network.PacketHandler;
import com.pyding.vp.network.packets.ButtonPressPacket;
import com.pyding.vp.util.KeyBinding;
import com.pyding.vp.util.VPUtil;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.TropicalFish;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.client.event.*;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;

import static com.pyding.vp.VestigesOfThePresent.MODID;
import static com.pyding.vp.client.ShieldOverlay.HUD_SHIELD;

public class ClientEvents {
    @EventBusSubscriber(modid = MODID, value = Dist.CLIENT)
    public static class ClientForgeEvents {
        @SubscribeEvent
        public static void onKeyInput(InputEvent.Key event) {
            if(KeyBinding.FIRST_KEY_ULT.isDown()) {
                PacketHandler.sendToServer(new ButtonPressPacket(3));
            } else if (KeyBinding.FIRST_KEY.isDown()) {
                PacketHandler.sendToServer(new ButtonPressPacket(1));
            }
            if(KeyBinding.SECOND_KEY_ULT.isDown()) {
                PacketHandler.sendToServer(new ButtonPressPacket(4));
            } else if (KeyBinding.SECOND_KEY.isDown()) {
                PacketHandler.sendToServer(new ButtonPressPacket(2));
            }
        }

        @SubscribeEvent
        public static void renderEvent(RenderLivingEvent.Pre<LivingEntity, ?> event) {
            LivingEntity entity = event.getEntity();
            if (VPUtil.isNightmareBoss(entity))
                event.getPoseStack().scale(3.0F, 3.0F, 3.0F);
            if(entity instanceof TropicalFish && entity.getPersistentData().getLong("VPEating") > 0) {
                float scale = Math.min(10,(System.currentTimeMillis()-entity.getPersistentData().getLong("VPEating"))/10000f);
                event.getPoseStack().scale(scale,scale,scale);
            }
        }
        @SubscribeEvent
        public static void renderDevourerBeam(RenderLevelStageEvent event) {
            NightmareDevourerBeamRenderer.render(event);
        }

        @SubscribeEvent
        public static void renderFrozen(RenderLivingEvent.Post<LivingEntity, ?> event) {
            if (com.pyding.vp.util.FreezeMechanics.isFullyFrozen(event.getEntity())) {
                FrozenEntityRenderer.render(event.getEntity(), event.getPoseStack(), event.getMultiBufferSource(), event.getPartialTick());
            }
        }
    }


    @EventBusSubscriber(modid = MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static class ClientModBusEvents {
        @SubscribeEvent
        public static void onKeyRegister(RegisterKeyMappingsEvent event) {
            event.register(KeyBinding.FIRST_KEY);
            event.register(KeyBinding.FIRST_KEY_ULT);
            event.register(KeyBinding.SECOND_KEY);
            event.register(KeyBinding.SECOND_KEY_ULT);
        }

        @SubscribeEvent
        public static void registerLayers(RegisterGuiOverlaysEvent event) {
            event.registerAbove(
                    VanillaGuiOverlay.PLAYER_HEALTH.id(),
                    "shield_hud",
                    HUD_SHIELD
            );
            event.registerAbove(
                    VanillaGuiOverlay.HELMET.id(),
                    "frozen_hud",
                    FrozenHudOverlay.LAYER
            );
        }

        @SubscribeEvent
        public static void registerLayer(EntityRenderersEvent.RegisterLayerDefinitions event){
            event.registerLayerDefinition(Hunter.LAYER_LOCATION, Hunter::createBodyLayer);
        }

        @SubscribeEvent
        public static void rendererRegister(EntityRenderersEvent.RegisterRenderers event) {
            event.registerEntityRenderer(ModEntities.WINTER_SNOWMAN.get(), net.minecraft.client.renderer.entity.SnowGolemRenderer::new);
            event.registerEntityRenderer(ModEntities.WINTER_GIFT.get(), WinterGiftRenderer::new);
            event.registerEntityRenderer(ModEntities.ICE_CASTLE.get(), IceCastleRenderer::new);
            event.registerEntityRenderer(ModEntities.CASTLE_WALL.get(), CastleWallRenderer::new);
            event.registerEntityRenderer(ModEntities.ROLLING_SNOWBALL.get(), RollingSnowballRenderer::new);
            event.registerEntityRenderer(ModEntities.BLACK_HOLE.get(), BlackHoleRenderer::new);
            event.registerEntityRenderer(ModEntities.VORTEX.get(), VortexRenderer::new);
            event.registerEntityRenderer(ModEntities.KILLER.get(), VestigeHunterKillerRenderer::new);
            event.registerEntityRenderer(ModEntities.EASTER_EGG_ENTITY.get(), EasterEggRenderer::new);
            event.registerEntityRenderer(ModEntities.CLOUD_ENTITY.get(), CloudRenderer::new);
            event.registerEntityRenderer(ModEntities.OYSTER.get(), OysterRenderer::new);
            event.registerEntityRenderer(ModEntities.SEASHELL.get(), SeashellRenderer::new);
            event.registerEntityRenderer(ModEntities.SHELLHEAL.get(), ShellHealRenderer::new);
        }

        @SubscribeEvent
        public static void registerNightmareShader(RegisterShadersEvent event) throws java.io.IOException {
            NightmareSurfaceRenderer.register(event);
            EventHorizonOutlineRenderer.register(event);
        }

        @SubscribeEvent
        public static void registerSnowflakeParticle(RegisterParticleProvidersEvent event) {
            event.registerSpriteSet(com.pyding.vp.effects.SnowflakeParticles.SNOWFLAKE.get(), com.pyding.vp.client.particle.SnowflakeParticle.Provider::new);
        }

        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            event.enqueueWork(() -> {
                ItemProperties.register(ModItems.BELT_OF_BROKEN_MEMORIES.get(),
                        new ResourceLocation(MODID, "belt"),
                        (stack, level, entity, seed) -> (float) BeltOfBrokenMemories.getType(stack));

                ItemProperties.register(ModItems.EARRING_OF_DEAD_HOPES.get(),
                        new ResourceLocation(MODID, "earring"),
                        (stack, level, entity, seed) -> (float) EarringOfDeadHopes.getType(stack));

                ItemProperties.register(ModItems.RING_OF_FALLEN_STAR.get(),
                        new ResourceLocation(MODID, "ring"),
                        (stack, level, entity, seed) -> (float) RingOfFallenStar.getType(stack));

                ItemProperties.register(ModItems.NECKLACE_OF_TORTURED_DREAMS.get(),
                        new ResourceLocation(MODID, "necklace"),
                        (stack, level, entity, seed) -> (float) NecklaceOfTorturedDreams.getType(stack));
            });
        }
    }
}
