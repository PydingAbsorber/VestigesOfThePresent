package com.pyding.vp.client;

import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

@Environment(EnvType.CLIENT)
public final class ItemScreens {
    private ItemScreens() {}

    public static void challenge(int id, List<ItemStack> items, Object[] data) {
        Minecraft client = Minecraft.getInstance();
        client.execute(() -> client.setScreen(new ChallengeScreen(id, items, data)));
    }

    public static void mysteryChest() { Minecraft.getInstance().setScreen(new MysteryChestScreen()); }
    public static void mysteryDrops() { Minecraft.getInstance().setScreen(new MysteryDropScreen()); }
    public static void guide() { Minecraft.getInstance().setScreen(new GuideScreen()); }
    public static void nightmare() { Minecraft.getInstance().setScreen(new NightmareScreen()); }
    public static void welcome() { Minecraft.getInstance().setScreen(new WelcomeScreen()); }
    public static void winter() { Minecraft.getInstance().setScreen(new WinterScreen()); }
    public static void vortex() { Minecraft.getInstance().setScreen(new VortexScreen()); }
}
