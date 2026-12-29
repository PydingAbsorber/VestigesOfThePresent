package com.pyding.vp.network;

import com.pyding.vp.network.packets.*;
import java.util.HashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

public final class PacketHandler {
    private record Codec<P>(ResourceLocation id, Class<P> type, BiConsumer<P, FriendlyByteBuf> encoder) {
        FriendlyByteBuf encode(Object packet) {
            FriendlyByteBuf buffer = PacketByteBufs.create();
            encoder.accept(type.cast(packet), buffer);
            return buffer;
        }
    }

    private static final Map<Class<?>, Codec<?>> CODECS = new HashMap<>();

    private static <P> ResourceLocation register(String name, Class<P> type, BiConsumer<P, FriendlyByteBuf> encoder) {
        ResourceLocation id = new ResourceLocation("vp", name);
        CODECS.put(type, new Codec<>(id, type, encoder));
        return id;
    }

    private static <P> void receive(String name, Class<P> type, BiConsumer<P, FriendlyByteBuf> encoder,
                                    Function<FriendlyByteBuf, P> decoder, BiConsumer<P, ServerPlayer> handler) {
        ServerPlayNetworking.registerGlobalReceiver(register(name, type, encoder), (server, player, listener, buffer, sender) -> {
            P packet = decoder.apply(buffer);
            server.execute(() -> handler.accept(packet, player));
        });
    }

    public static void register() {
        receive("button_press", ButtonPressPacket.class, ButtonPressPacket::encode, ButtonPressPacket::decode, ButtonPressPacket::handle);
        receive("client_data", SendClientDataToServerPacket.class, SendClientDataToServerPacket::encode, SendClientDataToServerPacket::decode, SendClientDataToServerPacket::handle);
        register("send_player_nbt_to_client", SendPlayerNbtToClient.class, SendPlayerNbtToClient::encode);
        register("send_player_capa_to_client", SendPlayerCapaToClient.class, SendPlayerCapaToClient::encode);
        register("player_fly_packet", PlayerFlyPacket.class, PlayerFlyPacket::encode);
        register("send_entity_nbt_to_client", SendEntityNbtToClient.class, SendEntityNbtToClient::encode);
        register("sound_packet", SoundPacket.class, SoundPacket::encode);
        register("particle_packet", ParticlePacket.class, ParticlePacket::encode);
        register("lore_packet", LorePacket.class, LorePacket::encode);
        register("suck_packet", SuckPacket.class, SuckPacket::encode);
        register("item_animation_packet", ItemAnimationPacket.class, ItemAnimationPacket::encode);
        register("stack_nbt_sync", StackNbtSync.class, StackNbtSync::encode);
        register("send_stack_to_client", SendStackToClient.class, SendStackToClient::encode);
        register("particle_burst_packet", ParticleBurstPacket.class, ParticleBurstPacket::encode);
        register("ball_fx", BallFxPacket.class, BallFxPacket::encode);
        register("cat_fx", CatFxPacket.class, CatFxPacket::encode);
    }

    public static ResourceLocation id(Class<?> type) {
        return CODECS.get(type).id();
    }

    public static FriendlyByteBuf encode(Object packet) {
        return CODECS.get(packet.getClass()).encode(packet);
    }

    public static void sendToClient(Object packet, ServerPlayer player) {
        ResourceLocation id = id(packet.getClass());
        if (player.connection != null && ServerPlayNetworking.canSend(player, id)) {
            ServerPlayNetworking.send(player, id, encode(packet));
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
