package com.pyding.vp.client;

import com.pyding.vp.client.render.*;
import com.pyding.vp.client.render.blackhole.BlackHoleRenderer;
import com.pyding.vp.entity.ModEntities;
import com.pyding.vp.entity.models.Hunter;
import com.pyding.vp.item.ModItems;
import com.pyding.vp.item.accessories.*;
import com.pyding.vp.network.ClientPackets;
import com.pyding.vp.network.PacketHandler;
import com.pyding.vp.network.packets.ButtonPressPacket;
import com.pyding.vp.util.KeyBinding;
import dev.emi.trinkets.api.client.TrinketRendererRegistry;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.*;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;

import static com.pyding.vp.VestigesOfThePresent.MODID;

public final class ClientEvents implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPackets.register();
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.JOIN.register((listener, sender, client) -> {
            var player = client.player;
            if (player != null) com.pyding.vp.events.EventHandler.onMobSpawn(
                    new com.pyding.vp.fabric.Hooks.EntityJoinLevelEvent(player, player.level(), false));
        });
        KeyBindingHelper.registerKeyBinding(KeyBinding.FIRST_KEY);
        KeyBindingHelper.registerKeyBinding(KeyBinding.SECOND_KEY);
        KeyBindingHelper.registerKeyBinding(KeyBinding.FIRST_KEY_ULT);
        KeyBindingHelper.registerKeyBinding(KeyBinding.SECOND_KEY_ULT);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (KeyBinding.FIRST_KEY.consumeClick()) PacketHandler.sendToServer(new ButtonPressPacket(KeyBinding.FIRST_KEY_ULT.isUnbound() && Screen.hasShiftDown() ? 3 : 1));
            while (KeyBinding.SECOND_KEY.consumeClick()) PacketHandler.sendToServer(new ButtonPressPacket(KeyBinding.SECOND_KEY_ULT.isUnbound() && Screen.hasShiftDown() ? 4 : 2));
            while (KeyBinding.FIRST_KEY_ULT.consumeClick()) PacketHandler.sendToServer(new ButtonPressPacket(3));
            while (KeyBinding.SECOND_KEY_ULT.consumeClick()) PacketHandler.sendToServer(new ButtonPressPacket(4));
            VestigeHoverHandler.onClientTick();
            BallAirDash.tick();
            CatParkour.tick();
            BallFx.tick();
            CatFx.tick();
        });
        HudRenderCallback.EVENT.register(ShieldOverlay.HUD_SHIELD);
        HudRenderCallback.EVENT.register(FrozenHudOverlay.LAYER);
        EntityModelLayerRegistry.registerModelLayer(Hunter.LAYER_LOCATION, Hunter::createBodyLayer);
        EntityRendererRegistry.register(ModEntities.WINTER_SNOWMAN.get(), net.minecraft.client.renderer.entity.SnowGolemRenderer::new);
        EntityRendererRegistry.register(ModEntities.WINTER_GIFT.get(), WinterGiftRenderer::new);
        EntityRendererRegistry.register(ModEntities.ICE_CASTLE.get(), IceCastleRenderer::new);
        EntityRendererRegistry.register(ModEntities.CASTLE_WALL.get(), CastleWallRenderer::new);
        EntityRendererRegistry.register(ModEntities.ROLLING_SNOWBALL.get(), RollingSnowballRenderer::new);
        EntityRendererRegistry.register(ModEntities.BLACK_HOLE.get(), BlackHoleRenderer::new);
        EntityRendererRegistry.register(ModEntities.VORTEX.get(), VortexRenderer::new);
        EntityRendererRegistry.register(ModEntities.KILLER.get(), VestigeHunterKillerRenderer::new);
        EntityRendererRegistry.register(ModEntities.EASTER_EGG_ENTITY.get(), EasterEggRenderer::new);
        EntityRendererRegistry.register(ModEntities.CLOUD_ENTITY.get(), CloudRenderer::new);
        EntityRendererRegistry.register(ModEntities.OYSTER.get(), OysterRenderer::new);
        EntityRendererRegistry.register(ModEntities.SEASHELL.get(), SeashellRenderer::new);
        EntityRendererRegistry.register(ModEntities.SHELLHEAL.get(), ShellHealRenderer::new);
        EntityRendererRegistry.register(ModEntities.WINTER_COLD_FLAKE.get(), WinterColdFlakeRenderer::new);
        CoreShaderRegistrationCallback.EVENT.register(context -> {
            NightmareSurfaceRenderer.register(context);
            EventHorizonOutlineRenderer.register(context);
        });
        WorldRenderEvents.AFTER_ENTITIES.register(NightmareDevourerBeamRenderer::render);
        WorldRenderEvents.AFTER_ENTITIES.register(context -> CatFx.render(new FxEvents.Render(true, context.camera(), context.matrixStack(), context.tickDelta())));
        WorldRenderEvents.AFTER_TRANSLUCENT.register(context -> {
            var event = new FxEvents.Render(false, context.camera(), context.matrixStack(), context.tickDelta());
            BallFx.render(event);
            CatFx.render(event);
        });
        ParticleFactoryRegistry.getInstance().register(com.pyding.vp.effects.SnowflakeParticles.SNOWFLAKE.get(),
                com.pyding.vp.client.particle.SnowflakeParticle.Provider::new);
        TrinketRendererRegistry.registerRenderer(ModItems.EARS.get(), new EarsRender());
        TrinketRendererRegistry.registerRenderer(ModItems.FROZEN_ITEM.get(), new FrozenCurioRenderer());
        TrinketRendererRegistry.registerRenderer(ModItems.MASK.get(), new HornsRender());
        TrinketRendererRegistry.registerRenderer(ModItems.CROWN.get(), new CrownRender());
        ModItems.SEASHELL.get().registerChick();
        ModItems.MYSTERY_CHEST.get().registerChick();
        net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, context, lines) ->
                com.pyding.vp.events.EventHandler.tooltipEvent(new com.pyding.vp.fabric.Hooks.ItemTooltipEvent(stack, lines)));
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
    }
}
