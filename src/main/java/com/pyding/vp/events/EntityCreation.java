package com.pyding.vp.events;

import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.entity.HungryOyster;
import com.pyding.vp.entity.HunterKiller;
import com.pyding.vp.entity.ModEntities;
import com.pyding.vp.entity.SillySeashell;

public class EntityCreation {

    public static void createAttributes(){
        net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(ModEntities.WINTER_SNOWMAN.get(), com.pyding.vp.entity.winter.WinterSnowman.createAttributes().build());
        net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(ModEntities.KILLER.get(), HunterKiller.createAttributes().build());
        net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(ModEntities.OYSTER.get(), HungryOyster.createAttributes().build());
        net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry.register(ModEntities.SEASHELL.get(), SillySeashell.createAttributes().build());
    }
}
