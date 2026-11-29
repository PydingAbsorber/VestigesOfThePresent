package com.pyding.vp.client;

import com.pyding.vp.client.render.WinterColdFlakeRenderer;
import com.pyding.vp.entity.ModEntities;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = "vp", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class WinterClientEvents {
    private WinterClientEvents() {}

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.WINTER_COLD_FLAKE.get(), WinterColdFlakeRenderer::new);
    }
}
