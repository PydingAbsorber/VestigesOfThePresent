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
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;

@EventBusSubscriber(modid = "vp", bus = EventBusSubscriber.Bus.MOD, value = net.minecraftforge.api.distmarker.Dist.CLIENT)
public class ClientModEvents {

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            CuriosRendererRegistry.register(ModItems.EARS.get(), EarsRender::new);
            CuriosRendererRegistry.register(ModItems.FROZEN_ITEM.get(), FrozenCurioRenderer::new);
            CuriosRendererRegistry.register(ModItems.MASK.get(), HornsRender::new);
            CuriosRendererRegistry.register(ModItems.CROWN.get(), CrownRender::new);
            { Seashell seashell = (Seashell) ModItems.SEASHELL.get();
                seashell.registerChick();
            }
            { MysteryChest mystery = (MysteryChest) ModItems.MYSTERY_CHEST.get();
                mystery.registerChick();
            }
        });
    }

    @SubscribeEvent
    public static void onRegisterLayers(EntityRenderersEvent.AddLayers event) {
    }

    private static <T extends LivingEntity, M extends HumanoidModel<T>, R extends LivingEntityRenderer<T, M>>
    void addEntityLayer(EntityRenderersEvent.AddLayers evt, EntityType<? extends T> entityType) {
    }
}
