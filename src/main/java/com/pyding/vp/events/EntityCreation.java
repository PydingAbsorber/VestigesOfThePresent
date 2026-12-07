package com.pyding.vp.events;

import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.entity.HungryOyster;
import com.pyding.vp.entity.HunterKiller;
import com.pyding.vp.entity.ModEntities;
import com.pyding.vp.entity.SillySeashell;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;

@EventBusSubscriber(modid = VestigesOfThePresent.MODID, bus = EventBusSubscriber.Bus.MOD)
public class EntityCreation {
    @SubscribeEvent
    public static void createAttributes(EntityAttributeCreationEvent event){
        event.put(ModEntities.WINTER_SNOWMAN.get(), com.pyding.vp.entity.winter.WinterSnowman.createAttributes().build());
        event.put(ModEntities.KILLER.get(), HunterKiller.createAttributes().build());
        event.put(ModEntities.OYSTER.get(), HungryOyster.createAttributes().build());
        event.put(ModEntities.SEASHELL.get(), SillySeashell.createAttributes().build());
    }
}
