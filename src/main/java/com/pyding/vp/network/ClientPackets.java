package com.pyding.vp.network;

import com.pyding.vp.network.packets.*;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;

public final class ClientPackets {
    private static <P> void receive(Class<P> type, Consumer<P> handler) {
        ClientPlayNetworking.registerGlobalReceiver(PacketHandler.type(type),
                (payload, context) -> handler.accept(payload.packet()));
    }

    public static void register() {
        receive(SendPlayerNbtToClient.class, SendPlayerNbtToClient::handle);
        receive(SendPlayerCapaToClient.class, SendPlayerCapaToClient::handle);
        receive(PlayerFlyPacket.class, PlayerFlyPacket::handle);
        receive(SendEntityNbtToClient.class, SendEntityNbtToClient::handle);
        receive(SoundPacket.class, SoundPacket::handle);
        receive(ParticlePacket.class, ParticlePacket::handle);
        receive(LorePacket.class, LorePacket::handle);
        receive(SuckPacket.class, SuckPacket::handle);
        receive(ItemAnimationPacket.class, ItemAnimationPacket::handle);
        receive(StackNbtSync.class, StackNbtSync::handle);
        receive(SendStackToClient.class, SendStackToClient::handle);
        receive(ParticleBurstPacket.class, ParticleBurstPacket::handle);
        receive(BallFxPacket.class, BallFxPacket::handle);
        receive(CatFxPacket.class, CatFxPacket::handle);
    }

    public static void send(Object packet) {
        var payload = PacketHandler.payload(packet);
        if (ClientPlayNetworking.canSend(payload.type())) ClientPlayNetworking.send(payload);
    }
}
