package com.pyding.vp.network.packets;

import com.pyding.vp.VestigesOfThePresent;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;

import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

public record SendPlayerNbtToClient(UUID playerID, CompoundTag tag) {

    public SendPlayerNbtToClient {
        tag = tag.copy();
    }

    public static void encode(SendPlayerNbtToClient msg, net.minecraft.network.FriendlyByteBuf buf) {
        buf.writeUUID(msg.playerID());
        buf.writeNbt(msg.tag());
    }
    public static SendPlayerNbtToClient decode(net.minecraft.network.FriendlyByteBuf buf) { return new SendPlayerNbtToClient(buf.readUUID(), buf.readNbt()); }

    public static void handle(final SendPlayerNbtToClient payload, final java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> supplied) {
        net.minecraftforge.network.NetworkEvent.Context context = supplied.get();
        context.setPacketHandled(true);
        context.enqueueWork(() -> {
            if (net.minecraftforge.fml.loading.FMLEnvironment.dist == net.minecraftforge.api.distmarker.Dist.CLIENT) {
                var level = Minecraft.getInstance().level;
                if (level != null) {
                    level.players().stream()
                            .filter(p -> p.getUUID().equals(payload.playerID()))
                            .findAny()
                            .ifPresent(p -> p.getPersistentData().merge(payload.tag()));
                }
            }
        });
    }
}
