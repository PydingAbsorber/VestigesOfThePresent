package com.pyding.vp.network.packets;

import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.capability.VestigeCapProvider;
import com.pyding.vp.util.VPUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

public record SendPlayerCapaToClient(CompoundTag tag) {

    public SendPlayerCapaToClient {
        tag = tag.copy();
    }

    public static void encode(SendPlayerCapaToClient msg, net.minecraft.network.RegistryFriendlyByteBuf buf) {
        buf.writeNbt(msg.tag());
    }
    public static SendPlayerCapaToClient decode(net.minecraft.network.RegistryFriendlyByteBuf buf) { return new SendPlayerCapaToClient(buf.readNbt()); }

    @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
    public static void handle(final SendPlayerCapaToClient payload) {

            if (net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT) {
                ClientHandler.handle(payload.tag());
            }

    }

    private static class ClientHandler {
        public static void handle(CompoundTag tag) {
            Player player = Minecraft.getInstance().player;
            if (player != null) {
                VestigeCapProvider.get(player).ifPresent(cap -> {
                    cap.deserializeNBT(tag);
                    VPUtil.updatePowerList(player);
                });
            }
        }
    }
}
