package com.pyding.vp.network.packets;

import com.pyding.vp.util.VPUtilParticles;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.fabricmc.api.EnvType;

import java.util.Random;

public record ParticleBurstPacket(int id, int mode, int count, long seed, double x, double y, double z, double a, double b, double c) {
    public static final int MAX_COUNT = 512;

    public static void encode(ParticleBurstPacket packet, RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(packet.id);
        buf.writeByte(packet.mode);
        buf.writeVarInt(packet.count);
        buf.writeLong(packet.seed);
        buf.writeDouble(packet.x);
        buf.writeDouble(packet.y);
        buf.writeDouble(packet.z);
        buf.writeDouble(packet.a);
        buf.writeDouble(packet.b);
        buf.writeDouble(packet.c);
    }

    public static ParticleBurstPacket decode(RegistryFriendlyByteBuf buf) {
        return new ParticleBurstPacket(buf.readVarInt(), buf.readUnsignedByte(), buf.readVarInt(), buf.readLong(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
    public static void handle(ParticleBurstPacket packet) {

        if (net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT) ClientHandler.handle(packet);
    }

    private static class ClientHandler {
        private static void handle(ParticleBurstPacket packet) {
            var level = net.minecraft.client.Minecraft.getInstance().level;
            if (level == null || packet.count <= 0 || packet.count > MAX_COUNT || packet.mode < 0 || packet.mode > 1) return;
            var particle = VPUtilParticles.getParticleById(packet.id);
            if (particle == null) return;
            Random random = new Random(packet.seed);
            double x = packet.x;
            double y = packet.y;
            double z = packet.z;
            for (int i = 0; i < packet.count; i++) {
                if (packet.mode == 0) {
                    double theta = 2 * Math.PI * random.nextDouble();
                    double phi = Math.acos(2 * random.nextDouble() - 1);
                    double dx = packet.a * Math.sin(phi) * Math.cos(theta);
                    double dy = packet.a * Math.sin(phi) * Math.sin(theta);
                    double dz = packet.a * Math.cos(phi);
                    level.addParticle(particle, x + dx, y + dy, z + dz, dx * packet.b, dy * packet.b, dz * packet.b);
                } else {
                    x += random.nextDouble() < 0.5 ? random.nextDouble() : -random.nextDouble();
                    y += random.nextDouble() < 0.5 ? random.nextDouble() : -random.nextDouble();
                    z += random.nextDouble() < 0.5 ? random.nextDouble() : -random.nextDouble();
                    level.addParticle(particle, x, y, z, packet.a, packet.b, packet.c);
                }
            }
        }
    }
}
