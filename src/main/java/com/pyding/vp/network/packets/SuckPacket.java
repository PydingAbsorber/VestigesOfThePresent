package com.pyding.vp.network.packets;

import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.util.VPUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;

public record SuckPacket(float number, BlockPos pos) {

    public static void encode(SuckPacket msg, net.minecraft.network.FriendlyByteBuf buf) {
        buf.writeFloat(msg.number());
        buf.writeBlockPos(msg.pos());
    }
    public static SuckPacket decode(net.minecraft.network.FriendlyByteBuf buf) { return new SuckPacket(buf.readFloat(), buf.readBlockPos()); }

    public static void handle(final SuckPacket payload, final java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> supplied) {
        net.minecraftforge.network.NetworkEvent.Context context = supplied.get();
        context.setPacketHandled(true);
        context.enqueueWork(() -> {
            if (FMLEnvironment.dist == Dist.CLIENT) {
                ClientHandler.handle(payload);
            }
        });
    }

    private static class ClientHandler {
        private static void handle(SuckPacket msg) {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null) {
                VPUtil.suckToPos(player, msg.pos(), msg.number());
            }
        }
    }
}
