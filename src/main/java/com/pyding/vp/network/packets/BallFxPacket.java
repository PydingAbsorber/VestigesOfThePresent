package com.pyding.vp.network.packets;

import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.client.render.BallFx;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/** Visual effects of the Ball Lightning. The meaning of value, extra and points depends on the kind. */
public record BallFxPacket(int kind, int entity, float value, float extra, List<Vec3> points) implements CustomPacketPayload {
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

    public static final Type<BallFxPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID, "ball_fx"));

    public static final StreamCodec<FriendlyByteBuf, BallFxPacket> STREAM_CODEC = StreamCodec.of((buf, packet) -> {
        buf.writeByte(packet.kind);
        buf.writeVarInt(packet.entity);
        buf.writeFloat(packet.value);
        buf.writeFloat(packet.extra);
        int size = Math.min(MAX_POINTS, packet.points.size());
        buf.writeVarInt(size);
        for (int i = 0; i < size; i++) Vec3.STREAM_CODEC.encode(buf, packet.points.get(i));
    }, buf -> {
        int kind = buf.readByte(), entity = buf.readVarInt();
        float value = buf.readFloat(), extra = buf.readFloat();
        int size = Math.min(MAX_POINTS, buf.readVarInt());
        List<Vec3> points = new ArrayList<>();
        for (int i = 0; i < size; i++) points.add(Vec3.STREAM_CODEC.decode(buf));
        return new BallFxPacket(kind, entity, value, extra, points);
    });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final BallFxPacket payload, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (FMLEnvironment.getDist() == Dist.CLIENT) {
                ClientHandler.handle(payload);
            }
        });
    }

    private static class ClientHandler {
        private static void handle(BallFxPacket msg) {
            BallFx.receive(msg);
        }
    }
}
