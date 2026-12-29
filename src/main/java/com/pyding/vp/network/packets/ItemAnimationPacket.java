package com.pyding.vp.network.packets;

import com.pyding.vp.VestigesOfThePresent;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.api.EnvType;

public record ItemAnimationPacket(ItemStack stack) {

    public static void encode(ItemAnimationPacket msg, net.minecraft.network.FriendlyByteBuf buf) {
        buf.writeItem(msg.stack());
    }
    public static ItemAnimationPacket decode(net.minecraft.network.FriendlyByteBuf buf) { return new ItemAnimationPacket(buf.readItem()); }

    @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
    public static void handle(final ItemAnimationPacket payload) {

            if (net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT) {
                ClientProxy.displayAnimation(payload.stack());
            }

    }

    private static class ClientProxy {
        public static void displayAnimation(ItemStack stack) {
            Minecraft.getInstance().gameRenderer.displayItemActivation(stack);
        }
    }
}
