package com.pyding.vp.network.packets;

import com.pyding.vp.VestigesOfThePresent;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;

import static com.pyding.vp.util.VPUtil.soundCd;

public record SoundPacket(ResourceLocation soundLocation, float volume, float pitch, double x, double y,
                          double z) {

    public static void encode(SoundPacket msg, net.minecraft.network.FriendlyByteBuf buf) {
        buf.writeResourceLocation(msg.soundLocation());
        buf.writeFloat(msg.volume());
        buf.writeFloat(msg.pitch());
        buf.writeDouble(msg.x());
        buf.writeDouble(msg.y());
        buf.writeDouble(msg.z());
    }
    public static SoundPacket decode(net.minecraft.network.FriendlyByteBuf buf) { return new SoundPacket(buf.readResourceLocation(), buf.readFloat(), buf.readFloat(), buf.readDouble(), buf.readDouble(), buf.readDouble()); }

    public static void handle(final SoundPacket payload, final java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> supplied) {
        net.minecraftforge.network.NetworkEvent.Context context = supplied.get();
        context.setPacketHandled(true);
        context.enqueueWork(() -> {
            if (FMLEnvironment.dist == Dist.CLIENT) {
                ClientHandler.handle(payload);
            }
        });
    }

    private static class ClientHandler {
        private static void handle(SoundPacket msg) {
            SoundEvent soundEvent = BuiltInRegistries.SOUND_EVENT.get(msg.soundLocation());
            if (soundEvent != null) {
                Player player = Minecraft.getInstance().player;
                if (player != null) {
                    ResourceLocation soundLocation = msg.soundLocation();
                    double x = msg.x();
                    double y = msg.y();
                    double z = msg.z();
                    float volume = msg.volume();
                    float pitch = msg.pitch();
                    if (!soundCd.containsKey(soundLocation))
                        soundCd.put(soundLocation, 0L);
                    if (soundCd.get(soundLocation) < System.currentTimeMillis()) {
                        if (x == 0 && y == 0 && z == 0)
                            player.getCommandSenderWorld().playLocalSound(player.getX(), player.getY(), player.getZ(), soundEvent, SoundSource.MASTER, volume, pitch, false);
                        else
                            player.getCommandSenderWorld().playLocalSound(x, y, z, soundEvent, SoundSource.MASTER, volume, pitch, false);
                        soundCd.put(soundLocation, System.currentTimeMillis() + 100);
                    }
                }
            }
        }
    }
}
