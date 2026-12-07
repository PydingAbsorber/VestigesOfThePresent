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
import com.google.common.reflect.TypeToken;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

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
        public static void renderEvent(RenderLivingEvent.Pre<?,?,?> event) {
            FrozenEntityRenderer.scaleFish(event.getRenderState(),event.getPoseStack());
        }
        @SubscribeEvent
        public static void extractDevourerBeam(ExtractLevelRenderStateEvent event) {
            NightmareDevourerBeamRenderer.extract(event);
        }
        @SubscribeEvent
        public static void renderDevourerBeam(SubmitCustomGeometryEvent event) {
            NightmareDevourerBeamRenderer.render(event);
        }
        @SubscribeEvent
        public static void renderFrozen(RenderLivingEvent.Post<?,?,?> event) {
            FrozenEntityRenderer.render(event.getRenderState(),event.getPoseStack(),event.getSubmitNodeCollector());
        }

    }


    @EventBusSubscriber(modid = MODID, value = Dist.CLIENT)
    public static class ClientModBusEvents {
        @SubscribeEvent
        public static void onKeyRegister(RegisterKeyMappingsEvent event) {
            event.registerCategory(KeyBinding.KEY_CATEGORY_VP);
            event.register(KeyBinding.FIRST_KEY);
            event.register(KeyBinding.FIRST_KEY_ULT);
            event.register(KeyBinding.SECOND_KEY);
            event.register(KeyBinding.SECOND_KEY_ULT);
        }

        @SubscribeEvent
        public static void registerLayers(RegisterGuiLayersEvent event) {
            event.registerAbove(
                    VanillaGuiLayers.PLAYER_HEALTH,
                    Identifier.fromNamespaceAndPath(MODID, "shield_hud"),
                    HUD_SHIELD
            );
            event.registerAbove(
                    VanillaGuiLayers.CAMERA_OVERLAYS,
                    Identifier.fromNamespaceAndPath(MODID, "frozen_hud"),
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
        public static void registerRenderStates(RegisterRenderStateModifiersEvent event) {
            event.registerEntityModifier(new TypeToken<LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?>>() {}, (entity, state) -> {
                state.setRenderData(NightmareSurfaceRenderer.COLOR, NightmareSurfaceRenderer.color(entity));
                FrozenEntityRenderer.extract(entity, state, state.partialTick);
            });
            event.registerEntityModifier(EnderDragonRenderer.class, (dragon, state) -> {
                boolean boss = VPUtil.isNightmareBoss(dragon);
                state.setRenderData(NightmareSurfaceRenderer.DRAGON_BOSS, boss);
                state.setRenderData(NightmareSurfaceRenderer.COLOR, boss ? NightmareSurfaceRenderer.color(dragon) : null);
            });
        }

        @SubscribeEvent
        public static void registerVPPipelines(RegisterRenderPipelinesEvent event) {
            VPShaderPipelines.register(event);
        }


        @SubscribeEvent
        public static void registerSnowflakeParticle(RegisterParticleProvidersEvent event) {
            event.registerSpriteSet(com.pyding.vp.effects.SnowflakeParticles.SNOWFLAKE.get(), com.pyding.vp.client.particle.SnowflakeParticle.Provider::new);
        }
    }
}
