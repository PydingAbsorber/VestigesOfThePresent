package com.pyding.vp.network.packets;

import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.util.VPUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;

import net.minecraft.resources.ResourceLocation;
import net.fabricmc.api.EnvType;

public record SuckPacket(float number, BlockPos pos) {

    public static void encode(SuckPacket msg, net.minecraft.network.RegistryFriendlyByteBuf buf) {
        buf.writeFloat(msg.number());
        buf.writeBlockPos(msg.pos());
    }
    public static SuckPacket decode(net.minecraft.network.RegistryFriendlyByteBuf buf) { return new SuckPacket(buf.readFloat(), buf.readBlockPos()); }

    @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
    public static void handle(final SuckPacket payload) {

            if (net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT) {
                ClientHandler.handle(payload);
            }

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
