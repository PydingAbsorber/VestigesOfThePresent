package com.pyding.vp.network;
import com.pyding.vp.network.packets.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
public final class PacketHandler {
    private static final String PROTOCOL = "1.8.0-forge-2";
    private static final SimpleChannel INSTANCE = NetworkRegistry.newSimpleChannel(new ResourceLocation("vp", "messages"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);
    private static int id;
    public static void register() {
        INSTANCE.messageBuilder(SendPlayerNbtToClient.class, id++, NetworkDirection.PLAY_TO_CLIENT).encoder(SendPlayerNbtToClient::encode).decoder(SendPlayerNbtToClient::decode).consumerMainThread(SendPlayerNbtToClient::handle).add();
        INSTANCE.messageBuilder(SendPlayerCapaToClient.class, id++, NetworkDirection.PLAY_TO_CLIENT).encoder(SendPlayerCapaToClient::encode).decoder(SendPlayerCapaToClient::decode).consumerMainThread(SendPlayerCapaToClient::handle).add();
        INSTANCE.messageBuilder(PlayerFlyPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT).encoder(PlayerFlyPacket::encode).decoder(PlayerFlyPacket::decode).consumerMainThread(PlayerFlyPacket::handle).add();
        INSTANCE.messageBuilder(SendEntityNbtToClient.class, id++, NetworkDirection.PLAY_TO_CLIENT).encoder(SendEntityNbtToClient::encode).decoder(SendEntityNbtToClient::decode).consumerMainThread(SendEntityNbtToClient::handle).add();
        INSTANCE.messageBuilder(SoundPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT).encoder(SoundPacket::encode).decoder(SoundPacket::decode).consumerMainThread(SoundPacket::handle).add();
        INSTANCE.messageBuilder(ParticlePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT).encoder(ParticlePacket::encode).decoder(ParticlePacket::decode).consumerMainThread(ParticlePacket::handle).add();
        INSTANCE.messageBuilder(LorePacket.class, id++, NetworkDirection.PLAY_TO_CLIENT).encoder(LorePacket::encode).decoder(LorePacket::decode).consumerMainThread(LorePacket::handle).add();
        INSTANCE.messageBuilder(SuckPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT).encoder(SuckPacket::encode).decoder(SuckPacket::decode).consumerMainThread(SuckPacket::handle).add();
        INSTANCE.messageBuilder(ItemAnimationPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT).encoder(ItemAnimationPacket::encode).decoder(ItemAnimationPacket::decode).consumerMainThread(ItemAnimationPacket::handle).add();
        INSTANCE.messageBuilder(StackNbtSync.class, id++, NetworkDirection.PLAY_TO_CLIENT).encoder(StackNbtSync::encode).decoder(StackNbtSync::decode).consumerMainThread(StackNbtSync::handle).add();
        INSTANCE.messageBuilder(SendStackToClient.class, id++, NetworkDirection.PLAY_TO_CLIENT).encoder(SendStackToClient::encode).decoder(SendStackToClient::decode).consumerMainThread(SendStackToClient::handle).add();
        INSTANCE.messageBuilder(ButtonPressPacket.class, id++, NetworkDirection.PLAY_TO_SERVER).encoder(ButtonPressPacket::encode).decoder(ButtonPressPacket::decode).consumerMainThread(ButtonPressPacket::handle).add();
        INSTANCE.messageBuilder(SendClientDataToServerPacket.class, id++, NetworkDirection.PLAY_TO_SERVER).encoder(SendClientDataToServerPacket::encode).decoder(SendClientDataToServerPacket::decode).consumerMainThread(SendClientDataToServerPacket::handle).add();
        INSTANCE.messageBuilder(ParticleBurstPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT).encoder(ParticleBurstPacket::encode).decoder(ParticleBurstPacket::decode).consumerMainThread(ParticleBurstPacket::handle).add();
        INSTANCE.messageBuilder(BallFxPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT).encoder(BallFxPacket::encode).decoder(BallFxPacket::decode).consumerMainThread(BallFxPacket::handle).add();
        INSTANCE.messageBuilder(CatFxPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT).encoder(CatFxPacket::encode).decoder(CatFxPacket::decode).consumerMainThread(CatFxPacket::handle).add();
    }
    public static void sendToClient(Object packet, ServerPlayer player) { if (player.connection != null) INSTANCE.send(PacketDistributor.PLAYER.with(() -> player), packet); }
    public static void sendToPlayer(Object packet, ServerPlayer player) { sendToClient(packet, player); }
    public static void sendToServer(Object packet) { INSTANCE.sendToServer(packet); }
    public static void sendToAllAround(Object packet, Entity entity) { if (!entity.level().isClientSide) INSTANCE.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(entity.getX(), entity.getY(), entity.getZ(), 64, entity.level().dimension())), packet); }
    public static void sendToClients(PacketDistributor.PacketTarget target, Object packet) { INSTANCE.send(target, packet); }
    public static void tracking(Entity entity, Object packet) { if (!entity.level().isClientSide) INSTANCE.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), packet); }
    public static void trackingOnly(Entity entity, Object packet) { if (!entity.level().isClientSide) INSTANCE.send(PacketDistributor.TRACKING_ENTITY.with(() -> entity), packet); }
}
