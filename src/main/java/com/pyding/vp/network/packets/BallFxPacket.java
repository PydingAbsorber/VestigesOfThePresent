package com.pyding.vp.network.packets;

import com.pyding.vp.client.render.BallFx;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Visual effects of the Ball Lightning. The meaning of value, extra and points depends on the kind. */
public record BallFxPacket(int kind, int entity, float value, float extra, List<Vec3> points) {
    /** Pairs of points, value is the width. */
    public static final int ARCS = 0;
    /** Feet at the start and at the end, value is the time in ms, extra is the Charge. */
    public static final int FLIGHT = 1;
    /** Center on the ground and center of the cloud, value is the radius, extra is the time left in ms. */
    public static final int STORM = 2;
    /** Pairs of points, value is the radius, extra is the spent Charge. */
    public static final int FINALE = 3;
    public static final int STOP = 4;
    /** Ring on the ground, value is the radius. */
    public static final int BURST = 5;

    private static final int MAX_POINTS = 256;

    public static void encode(BallFxPacket packet, FriendlyByteBuf buf) {
        buf.writeByte(packet.kind);
        buf.writeVarInt(packet.entity);
        buf.writeFloat(packet.value);
        buf.writeFloat(packet.extra);
        int size = Math.min(MAX_POINTS, packet.points.size());
        buf.writeVarInt(size);
        for (int i = 0; i < size; i++) {
            Vec3 point = packet.points.get(i);
            buf.writeDouble(point.x);
            buf.writeDouble(point.y);
            buf.writeDouble(point.z);
        }
    }

    public static BallFxPacket decode(FriendlyByteBuf buf) {
        int kind = buf.readByte(), entity = buf.readVarInt();
        float value = buf.readFloat(), extra = buf.readFloat();
        int size = Math.min(MAX_POINTS, buf.readVarInt());
        List<Vec3> points = new ArrayList<>();
        for (int i = 0; i < size; i++) points.add(new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()));
        return new BallFxPacket(kind, entity, value, extra, points);
    }

    public static void handle(BallFxPacket packet, java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> supplied) {
        supplied.get().setPacketHandled(true);
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist == net.minecraftforge.api.distmarker.Dist.CLIENT) ClientHandler.handle(packet);
    }

    private static class ClientHandler {
        private static void handle(BallFxPacket msg) {
            BallFx.receive(msg);
        }
    }
}
