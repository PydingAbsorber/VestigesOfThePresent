package com.pyding.vp.network.packets;

import com.pyding.vp.VestigesOfThePresent;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;

public record SendEntityNbtToClient(CompoundTag tag, int id, java.util.List<String> removed, boolean replace) {

    public SendEntityNbtToClient(CompoundTag tag, int id) {
        this(tag, id, java.util.List.of(), false);
    }

    public SendEntityNbtToClient(CompoundTag tag, int id, java.util.List<String> removed) {
        this(tag, id, removed, true);
    }

    public SendEntityNbtToClient {
        tag = tag == null ? new CompoundTag() : tag.copy();
        removed = java.util.List.copyOf(removed);
    }

    public static void encode(SendEntityNbtToClient msg, net.minecraft.network.FriendlyByteBuf buf) {
        buf.writeNbt(msg.tag());
        buf.writeInt(msg.id());
        buf.writeVarInt(msg.removed().size());
        for (String key : msg.removed()) buf.writeUtf(key);
        buf.writeBoolean(msg.replace());
    }
    public static SendEntityNbtToClient decode(net.minecraft.network.FriendlyByteBuf buf) {
        CompoundTag tag = buf.readNbt();
        int id = buf.readInt();
        int size = buf.readVarInt();
        if (size < 0 || size > 16384) throw new IllegalArgumentException("Invalid entity NBT delta");
        java.util.List<String> removed = new java.util.ArrayList<>(size);
        for (int i = 0; i < size; i++) removed.add(buf.readUtf());
        return new SendEntityNbtToClient(tag, id, removed, buf.readBoolean());
    }

    public static void handle(final SendEntityNbtToClient payload, final java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context> supplied) {
        net.minecraftforge.network.NetworkEvent.Context context = supplied.get();
        context.setPacketHandled(true);
        context.enqueueWork(() -> {
            if (FMLEnvironment.dist == Dist.CLIENT) {
                ClientHandler.handle(payload);
            }
        });
    }

    private static class ClientHandler {
        private static void handle(SendEntityNbtToClient msg) {
            Level level = Minecraft.getInstance().level;
            if (level != null) {
                Entity entity = level.getEntity(msg.id());
                if (entity != null) {
                    if (entity instanceof net.minecraft.world.entity.player.Player player && msg.tag().contains("VPDevourerBeamRemaining")) {
                        com.pyding.vp.client.render.DevourerVisualState.receive(player, msg.tag());
                        return;
                    }
                    boolean wasNightmare = entity.getPersistentData().getBoolean("VPNightmareBoss");
                    for (String key : msg.removed()) {
                        if (key.startsWith("VP")) entity.getPersistentData().remove(key);
                    }
                    if (msg.replace()) {
                        for (String key : msg.tag().getAllKeys()) {
                            if (key.startsWith("VP") && msg.tag().get(key) != null)
                                entity.getPersistentData().put(key, msg.tag().get(key).copy());
                        }
                    } else entity.getPersistentData().merge(msg.tag());
                    if (entity instanceof net.minecraft.world.entity.LivingEntity
                            && wasNightmare != entity.getPersistentData().getBoolean("VPNightmareBoss")) {
                        entity.refreshDimensions();
                    }
                }
            }
        }
    }
}
