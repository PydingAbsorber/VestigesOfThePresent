package com.pyding.vp.network.packets;

import com.pyding.vp.fabric.EntityData;

import com.pyding.vp.VestigesOfThePresent;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;

import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

public record SendPlayerNbtToClient(UUID playerID, CompoundTag tag) {

    public SendPlayerNbtToClient {
        tag = tag.copy();
    }

    public static void encode(SendPlayerNbtToClient msg, net.minecraft.network.RegistryFriendlyByteBuf buf) {
        buf.writeUUID(msg.playerID());
        buf.writeNbt(msg.tag());
    }
    public static SendPlayerNbtToClient decode(net.minecraft.network.RegistryFriendlyByteBuf buf) { return new SendPlayerNbtToClient(buf.readUUID(), buf.readNbt()); }

    @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
    public static void handle(SendPlayerNbtToClient payload) {
        ClientHandler.handle(payload);
    }

    private static final class ClientHandler {
        static void handle(SendPlayerNbtToClient payload) {
            var level = Minecraft.getInstance().level;
            if (level != null) {
                for (net.minecraft.world.entity.player.Player player : level.players()) {
                    if (player.getUUID().equals(payload.playerID())) {
                        EntityData.of(player).merge(payload.tag());
                        break;
                    }
                }
            }
        }
    }
}
