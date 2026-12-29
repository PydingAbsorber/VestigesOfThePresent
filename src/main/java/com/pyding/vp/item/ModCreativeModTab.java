package com.pyding.vp.item;

import com.pyding.vp.VestigesOfThePresent;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public final class ModCreativeModTab {
    private static CreativeModeTab tab;

    public static void register() {
        tab = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, ResourceLocation.fromNamespaceAndPath("vp", "vp_tab"),
                FabricItemGroup.builder()
                        .icon(() -> new ItemStack(ModItems.STELLAR.get()))
                        .title(Component.translatable("itemGroup.vptab"))
                        .displayItems(VestigesOfThePresent::addCreative)
                        .build());
    }

    public static final java.util.function.Supplier<CreativeModeTab> VP_TAB = () -> tab;
}
