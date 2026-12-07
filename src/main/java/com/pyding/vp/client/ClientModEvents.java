package com.pyding.vp.client;

import com.pyding.vp.client.render.CrownRender;
import com.pyding.vp.client.render.FrozenCurioRenderer;
import com.pyding.vp.client.render.EarsRender;
import com.pyding.vp.client.render.HornsRender;
import com.pyding.vp.item.ModItems;
import com.pyding.vp.item.MysteryChest;
import com.pyding.vp.item.Seashell;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import top.theillusivec4.curios.api.client.ICurioRenderer;

@EventBusSubscriber(modid = "vp", value = net.neoforged.api.distmarker.Dist.CLIENT)
public class ClientModEvents {

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ICurioRenderer.register(ModItems.EARS.get(), EarsRender::new);
            ICurioRenderer.register(ModItems.FROZEN_ITEM.get(), FrozenCurioRenderer::new);
            ICurioRenderer.register(ModItems.MASK.get(), HornsRender::new);
            ICurioRenderer.register(ModItems.CROWN.get(), CrownRender::new);
        });
    }

    @SubscribeEvent
    public static void onRegisterLayers(EntityRenderersEvent.AddLayers event) {
    }

}
