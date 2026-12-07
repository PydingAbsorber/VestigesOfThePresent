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

    public static void encode(SendPlayerCapaToClient msg, net.minecraft.network.FriendlyByteBuf buf) {
        buf.writeNbt(msg.tag());
    }
    public static SendPlayerCapaToClient decode(net.minecraft.network.FriendlyByteBuf buf) { return new SendPlayerCapaToClient(buf.readNbt()); }

    public static void handle(final SendPlayerCapaToClient payload, final java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> supplied) {
        net.minecraftforge.network.NetworkEvent.Context context = supplied.get();
        context.setPacketHandled(true);
        context.enqueueWork(() -> {
            if (net.minecraftforge.fml.loading.FMLEnvironment.dist == net.minecraftforge.api.distmarker.Dist.CLIENT) {
                ClientHandler.handle(payload.tag());
            }
        });
    }

    private static class ClientHandler {
        public static void handle(CompoundTag tag) {
            Player player = Minecraft.getInstance().player;
            if (player != null) {
                player.getCapability(VestigeCapProvider.playerCap).ifPresent(cap -> {
                    cap.deserializeNBT(tag);
                    VPUtil.updatePowerList(player);
                });
            }
        }
    }
}
