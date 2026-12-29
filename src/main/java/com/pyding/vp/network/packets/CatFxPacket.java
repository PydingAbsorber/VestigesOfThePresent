package com.pyding.vp.network.packets;

import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.client.render.CatFx;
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

/** Visual effects of the Cat Ears. The meaning of value, data and points depends on the kind. */
public record CatFxPacket(int kind, int entity, float value, List<Integer> data, List<Vec3> points) implements CustomPacketPayload {
    /** State of the wearer. Data: clones, id of the Prey or -1, time of the Ultimate left in ms, clones in the Ultimate. */
    public static final int STATE = 0;
    /** The entity is wounded, value is the number of cuts. */
    public static final int CUTS = 1;
    /** Claws hit the face of the entity, value is the number of the strike, the point is where the claws came from. */
    public static final int SLASH = 2;
    /** The wearer runs from the first point to the second one, around the third one if it exists. Value is the time in ms. */
    public static final int RUN = 3;
    /** Runs of the clones. Data: number of the clone, time in ticks, 1 if it ends on a wall. Points: start and end. */
    public static final int LEGS = 4;
    /** All cuts of the entity open, value is the size of the entity, the point is its middle. */
    public static final int BLOODLOSS = 5;
    /** Everybody stops before the end of the Ultimate, value is the time in ms. */
    public static final int FREEZE = 6;
    /** End of the Ultimate, value is the radius, the point is its center. */
    public static final int FINALE = 7;
    /** A clone took the deadly hit at the first point, the wearer is at the second one. */
    public static final int NINE_LIVES = 8;
    /** A passing scratch at the point, value is its angle. */
    public static final int SCRATCH = 9;

    private static final int MAX_SIZE = 128;

    public static final Type<CatFxPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID, "cat_fx"));

    public static final StreamCodec<FriendlyByteBuf, CatFxPacket> STREAM_CODEC = StreamCodec.of((buf, packet) -> {
        buf.writeByte(packet.kind);
        buf.writeVarInt(packet.entity);
        buf.writeFloat(packet.value);
        int size = Math.min(MAX_SIZE, packet.data.size());
        buf.writeVarInt(size);
        for (int i = 0; i < size; i++) buf.writeInt(packet.data.get(i));
        size = Math.min(MAX_SIZE, packet.points.size());
        buf.writeVarInt(size);
        for (int i = 0; i < size; i++) Vec3.STREAM_CODEC.encode(buf, packet.points.get(i));
    }, buf -> {
        int kind = buf.readByte(), entity = buf.readVarInt();
        float value = buf.readFloat();
        List<Integer> data = new ArrayList<>();
        for (int i = Math.min(MAX_SIZE, buf.readVarInt()); i > 0; i--) data.add(buf.readInt());
        List<Vec3> points = new ArrayList<>();
        for (int i = Math.min(MAX_SIZE, buf.readVarInt()); i > 0; i--) points.add(Vec3.STREAM_CODEC.decode(buf));
        return new CatFxPacket(kind, entity, value, data, points);
    });

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final CatFxPacket payload, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (FMLEnvironment.getDist() == Dist.CLIENT) {
                ClientHandler.handle(payload);
            }
        });
    }

    private static class ClientHandler {
        private static void handle(CatFxPacket msg) {
            CatFx.receive(msg);
        }
    }
}
