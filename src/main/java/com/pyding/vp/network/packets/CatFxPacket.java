package com.pyding.vp.network.packets;

import com.pyding.vp.client.render.CatFx;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Visual effects of the Cat Ears. The meaning of value, data and points depends on the kind. */
public record CatFxPacket(int kind, int entity, float value, List<Integer> data, List<Vec3> points) {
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

    public static void encode(CatFxPacket packet, FriendlyByteBuf buf) {
        buf.writeByte(packet.kind);
        buf.writeVarInt(packet.entity);
        buf.writeFloat(packet.value);
        int size = Math.min(MAX_SIZE, packet.data.size());
        buf.writeVarInt(size);
        for (int i = 0; i < size; i++) buf.writeInt(packet.data.get(i));
        size = Math.min(MAX_SIZE, packet.points.size());
        buf.writeVarInt(size);
        for (int i = 0; i < size; i++) {
            Vec3 point = packet.points.get(i);
            buf.writeDouble(point.x);
            buf.writeDouble(point.y);
            buf.writeDouble(point.z);
        }
    }

    public static CatFxPacket decode(FriendlyByteBuf buf) {
        int kind = buf.readByte(), entity = buf.readVarInt();
        float value = buf.readFloat();
        List<Integer> data = new ArrayList<>();
        for (int i = Math.min(MAX_SIZE, buf.readVarInt()); i > 0; i--) data.add(buf.readInt());
        List<Vec3> points = new ArrayList<>();
        for (int i = Math.min(MAX_SIZE, buf.readVarInt()); i > 0; i--) points.add(new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()));
        return new CatFxPacket(kind, entity, value, data, points);
    }

    public static void handle(CatFxPacket packet, java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> supplied) {
        supplied.get().setPacketHandled(true);
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist == net.minecraftforge.api.distmarker.Dist.CLIENT) ClientHandler.handle(packet);
    }

    private static class ClientHandler {
        private static void handle(CatFxPacket msg) {
            CatFx.receive(msg);
        }
    }
}
