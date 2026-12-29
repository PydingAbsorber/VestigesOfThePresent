package com.pyding.vp.network;

import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.network.packets.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;

@EventBusSubscriber(modid = VestigesOfThePresent.MODID, value = Dist.CLIENT)
public final class ClientPayloadHandlers {
    private ClientPayloadHandlers() {}

    @SubscribeEvent
    public static void register(RegisterClientPayloadHandlersEvent event) {
        event.register(SendPlayerNbtToClient.TYPE, SendPlayerNbtToClient::handle);
        event.register(SendPlayerCapaToClient.TYPE, SendPlayerCapaToClient::handle);
        event.register(PlayerFlyPacket.TYPE, PlayerFlyPacket::handle);
        event.register(SendEntityNbtToClient.TYPE, SendEntityNbtToClient::handle);
        event.register(SoundPacket.TYPE, SoundPacket::handle);
        event.register(ParticlePacket.TYPE, ParticlePacket::handle);
        event.register(LorePacket.TYPE, LorePacket::handle);
        event.register(SuckPacket.TYPE, SuckPacket::handle);
        event.register(ItemAnimationPacket.TYPE, ItemAnimationPacket::handle);
        event.register(StackNbtSync.TYPE, StackNbtSync::handle);
        event.register(BallFxPacket.TYPE, BallFxPacket::handle);
        event.register(CatFxPacket.TYPE, CatFxPacket::handle);
        event.register(SendStackToClient.TYPE, SendStackToClient::handle);
    }

    public static void sendToServer(CustomPacketPayload payload) {
        ClientPacketDistributor.sendToServer(payload);
    }
}
