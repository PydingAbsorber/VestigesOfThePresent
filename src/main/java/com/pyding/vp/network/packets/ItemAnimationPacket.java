package com.pyding.vp.network.packets;

import com.pyding.vp.VestigesOfThePresent;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;

public record ItemAnimationPacket(ItemStack stack) {

    public static void encode(ItemAnimationPacket msg, net.minecraft.network.FriendlyByteBuf buf) {
        buf.writeItem(msg.stack());
    }
    public static ItemAnimationPacket decode(net.minecraft.network.FriendlyByteBuf buf) { return new ItemAnimationPacket(buf.readItem()); }

    public static void handle(final ItemAnimationPacket payload, final java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> supplied) {
        net.minecraftforge.network.NetworkEvent.Context context = supplied.get();
        context.setPacketHandled(true);
        context.enqueueWork(() -> {
            if (FMLEnvironment.dist == Dist.CLIENT) {
                ClientProxy.displayAnimation(payload.stack());
            }
        });
    }

    private static class ClientProxy {
        public static void displayAnimation(ItemStack stack) {
            Minecraft.getInstance().gameRenderer.displayItemActivation(stack);
        }
    }
}
