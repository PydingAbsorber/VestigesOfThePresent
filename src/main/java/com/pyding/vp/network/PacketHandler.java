package com.pyding.vp.network;

import com.pyding.vp.network.packets.*;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public final class PacketHandler {
    record Payload<P>(CustomPacketPayload.Type<Payload<P>> type, P packet) implements CustomPacketPayload {}

    private static final Map<Class<?>, CustomPacketPayload.Type<?>> TYPES = new HashMap<>();

    private static <P> CustomPacketPayload.Type<Payload<P>> register(
            PayloadTypeRegistry<RegistryFriendlyByteBuf> registry, String name, Class<P> packetClass,
            BiConsumer<P, RegistryFriendlyByteBuf> encoder, Function<RegistryFriendlyByteBuf, P> decoder) {
        CustomPacketPayload.Type<Payload<P>> type = new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("vp", name));
        registry.register(type, StreamCodec.of(
                (buffer, payload) -> encoder.accept(payload.packet(), buffer),
                buffer -> new Payload<>(type, decoder.apply(buffer))));
        TYPES.put(packetClass, type);
        return type;
    }

    private static <P> void receive(String name, Class<P> packetClass, BiConsumer<P, RegistryFriendlyByteBuf> encoder,
                                    Function<RegistryFriendlyByteBuf, P> decoder, BiConsumer<P, ServerPlayer> handler) {
        var type = register(PayloadTypeRegistry.playC2S(), name, packetClass, encoder, decoder);
        ServerPlayNetworking.registerGlobalReceiver(type, (payload, context) ->
                handler.accept(payload.packet(), context.player()));
    }

    public static void register() {
        receive("button_press", ButtonPressPacket.class, ButtonPressPacket::encode, ButtonPressPacket::decode, ButtonPressPacket::handle);
        receive("client_data", SendClientDataToServerPacket.class, SendClientDataToServerPacket::encode, SendClientDataToServerPacket::decode, SendClientDataToServerPacket::handle);
        register(PayloadTypeRegistry.playS2C(), "send_player_nbt_to_client", SendPlayerNbtToClient.class, SendPlayerNbtToClient::encode, SendPlayerNbtToClient::decode);
        register(PayloadTypeRegistry.playS2C(), "send_player_capa_to_client", SendPlayerCapaToClient.class, SendPlayerCapaToClient::encode, SendPlayerCapaToClient::decode);
        register(PayloadTypeRegistry.playS2C(), "player_fly_packet", PlayerFlyPacket.class, PlayerFlyPacket::encode, PlayerFlyPacket::decode);
        register(PayloadTypeRegistry.playS2C(), "send_entity_nbt_to_client", SendEntityNbtToClient.class, SendEntityNbtToClient::encode, SendEntityNbtToClient::decode);
        register(PayloadTypeRegistry.playS2C(), "sound_packet", SoundPacket.class, SoundPacket::encode, SoundPacket::decode);
        register(PayloadTypeRegistry.playS2C(), "particle_packet", ParticlePacket.class, ParticlePacket::encode, ParticlePacket::decode);
        register(PayloadTypeRegistry.playS2C(), "lore_packet", LorePacket.class, LorePacket::encode, LorePacket::decode);
        register(PayloadTypeRegistry.playS2C(), "suck_packet", SuckPacket.class, SuckPacket::encode, SuckPacket::decode);
        register(PayloadTypeRegistry.playS2C(), "item_animation_packet", ItemAnimationPacket.class, ItemAnimationPacket::encode, ItemAnimationPacket::decode);
        register(PayloadTypeRegistry.playS2C(), "stack_nbt_sync", StackNbtSync.class, StackNbtSync::encode, StackNbtSync::decode);
        register(PayloadTypeRegistry.playS2C(), "send_stack_to_client", SendStackToClient.class, SendStackToClient::encode, SendStackToClient::decode);
        register(PayloadTypeRegistry.playS2C(), "particle_burst_packet", ParticleBurstPacket.class, ParticleBurstPacket::encode, ParticleBurstPacket::decode);
        register(PayloadTypeRegistry.playS2C(), "ball_fx", BallFxPacket.class, BallFxPacket::encode, BallFxPacket::decode);
        register(PayloadTypeRegistry.playS2C(), "cat_fx", CatFxPacket.class, CatFxPacket::encode, CatFxPacket::decode);
    }

    @SuppressWarnings("unchecked")
    static <P> CustomPacketPayload.Type<Payload<P>> type(Class<P> packetClass) {
        return (CustomPacketPayload.Type<Payload<P>>) TYPES.get(packetClass);
    }

    @SuppressWarnings("unchecked")
    static <P> Payload<P> payload(P packet) {
        return new Payload<>(type((Class<P>) packet.getClass()), packet);
    }

    public static void sendToClient(Object packet, ServerPlayer player) {
        var payload = payload(packet);
        if (player.connection != null && ServerPlayNetworking.canSend(player, payload.type())) {
            ServerPlayNetworking.send(player, payload);
        }
    }

    public static void sendToPlayer(Object packet, ServerPlayer player) { sendToClient(packet, player); }

    public static void sendToServer(Object packet) {
        ClientPackets.send(packet);
    }

    public static void sendToAllAround(Object packet, Entity entity) {
        if (entity.level() instanceof ServerLevel level) {
            for (ServerPlayer player : PlayerLookup.around(level, entity.position(), 64)) sendToClient(packet, player);
        }
    }

    public static void tracking(Entity entity, Object packet) {
        trackingOnly(entity, packet);
        if (entity instanceof ServerPlayer player) sendToClient(packet, player);
    }

    public static void trackingOnly(Entity entity, Object packet) {
        if (entity.level() instanceof ServerLevel) {
            for (ServerPlayer player : PlayerLookup.tracking(entity)) sendToClient(packet, player);
        }
    }
}
