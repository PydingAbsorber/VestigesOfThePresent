package com.pyding.vp.network;

import com.pyding.vp.network.packets.*;
import java.util.function.Consumer;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;

public final class ClientPackets {
    private static <P> void receive(Class<P> type, Function<FriendlyByteBuf, P> decoder, Consumer<P> handler) {
        ClientPlayNetworking.registerGlobalReceiver(PacketHandler.id(type), (client, listener, buffer, sender) -> {
            P packet = decoder.apply(buffer);
            client.execute(() -> handler.accept(packet));
        });
    }

    public static void register() {
        receive(SendPlayerNbtToClient.class, SendPlayerNbtToClient::decode, SendPlayerNbtToClient::handle);
        receive(SendPlayerCapaToClient.class, SendPlayerCapaToClient::decode, SendPlayerCapaToClient::handle);
        receive(PlayerFlyPacket.class, PlayerFlyPacket::decode, PlayerFlyPacket::handle);
        receive(SendEntityNbtToClient.class, SendEntityNbtToClient::decode, SendEntityNbtToClient::handle);
        receive(SoundPacket.class, SoundPacket::decode, SoundPacket::handle);
        receive(ParticlePacket.class, ParticlePacket::decode, ParticlePacket::handle);
        receive(LorePacket.class, LorePacket::decode, LorePacket::handle);
        receive(SuckPacket.class, SuckPacket::decode, SuckPacket::handle);
        receive(ItemAnimationPacket.class, ItemAnimationPacket::decode, ItemAnimationPacket::handle);
        receive(StackNbtSync.class, StackNbtSync::decode, StackNbtSync::handle);
        receive(SendStackToClient.class, SendStackToClient::decode, SendStackToClient::handle);
        receive(ParticleBurstPacket.class, ParticleBurstPacket::decode, ParticleBurstPacket::handle);
        receive(BallFxPacket.class, BallFxPacket::decode, BallFxPacket::handle);
        receive(CatFxPacket.class, CatFxPacket::decode, CatFxPacket::handle);
    }

    public static void send(Object packet) {
        var id = PacketHandler.id(packet.getClass());
        if (ClientPlayNetworking.canSend(id)) ClientPlayNetworking.send(id, PacketHandler.encode(packet));
    }
}
