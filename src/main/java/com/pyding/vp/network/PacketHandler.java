package com.pyding.vp.network;

import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.network.packets.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = VestigesOfThePresent.MODID)
public class PacketHandler {
    @SubscribeEvent
    public static void register(final RegisterPayloadHandlersEvent event) {
        final PayloadRegistrar registrar = event.registrar("1.0");
        registrar.playToClient(SendPlayerNbtToClient.TYPE, SendPlayerNbtToClient.STREAM_CODEC);
        registrar.playToClient(SendPlayerCapaToClient.TYPE, SendPlayerCapaToClient.STREAM_CODEC);
        registrar.playToClient(PlayerFlyPacket.TYPE, PlayerFlyPacket.STREAM_CODEC);
        registrar.playToClient(SendEntityNbtToClient.TYPE, SendEntityNbtToClient.STREAM_CODEC);
        registrar.playToClient(SoundPacket.TYPE, SoundPacket.STREAM_CODEC);
        registrar.playToClient(ParticlePacket.TYPE, ParticlePacket.STREAM_CODEC);
        registrar.playToClient(LorePacket.TYPE, LorePacket.STREAM_CODEC);
        registrar.playToClient(SuckPacket.TYPE, SuckPacket.STREAM_CODEC);
        registrar.playToClient(ItemAnimationPacket.TYPE, ItemAnimationPacket.STREAM_CODEC);
        registrar.playToClient(StackNbtSync.TYPE, StackNbtSync.STREAM_CODEC);
        registrar.playToClient(BallFxPacket.TYPE, BallFxPacket.STREAM_CODEC);
        registrar.playToClient(CatFxPacket.TYPE, CatFxPacket.STREAM_CODEC);
        registrar.playToClient(SendStackToClient.TYPE, SendStackToClient.STREAM_CODEC);
        registrar.playToServer(ButtonPressPacket.TYPE, ButtonPressPacket.STREAM_CODEC, ButtonPressPacket::handle);
        registrar.playToServer(SendClientDataToServerPacket.TYPE, SendClientDataToServerPacket.STREAM_CODEC, SendClientDataToServerPacket::handle);
    }

    public static void sendToClient(CustomPacketPayload packet, ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, packet);
    }

    public static void sendToServer(CustomPacketPayload packet) {
        ClientPayloadHandlers.sendToServer(packet);
    }

    public static void sendToPlayer(CustomPacketPayload packet, ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, packet);
    }

    public static void sendToAllAround(CustomPacketPayload packet, Player player) {
        sendToAllAround(packet, (Entity) player);
    }

    public static void sendToAllAround(CustomPacketPayload packet, Entity entity) {
        if (entity.level() instanceof ServerLevel serverLevel) {
            PacketDistributor.sendToPlayersNear(serverLevel, null, entity.getX(), entity.getY(), entity.getZ(), 64, packet);
        }
    }
}
