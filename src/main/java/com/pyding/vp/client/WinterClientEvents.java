package com.pyding.vp.client;

import com.pyding.vp.client.render.WinterColdFlakeRenderer;
import com.pyding.vp.entity.ModEntities;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = "vp", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WinterClientEvents {
    private WinterClientEvents() {}

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.WINTER_COLD_FLAKE.get(), WinterColdFlakeRenderer::new);
    }
}
