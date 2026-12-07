package com.pyding.vp.network.packets;

import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.client.render.DevourerVisualState;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SendEntityNbtToClient(CompoundTag tag, int id) implements CustomPacketPayload {
    public SendEntityNbtToClient {
        tag = tag.copy();
    }

    public static final Type<SendEntityNbtToClient> TYPE = new Type<>(Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID, "send_entity_nbt"));
    public static final StreamCodec<FriendlyByteBuf, SendEntityNbtToClient> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.COMPOUND_TAG, SendEntityNbtToClient::tag, ByteBufCodecs.INT, SendEntityNbtToClient::id, SendEntityNbtToClient::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final SendEntityNbtToClient payload, final IPayloadContext context) {
        context.enqueueWork(() -> {
            var level = Minecraft.getInstance().level;
            if (level == null) return;
            Entity entity = level.getEntity(payload.id());
            if (entity == null) return;
            if (entity instanceof Player player && payload.tag().contains("VPDevourerBeamRemaining")) {
                DevourerVisualState.receive(player, payload.tag());
                return;
            }
            boolean wasNightmare = entity.getPersistentData().getBooleanOr("VPNightmareBoss", false);
            entity.getPersistentData().merge(payload.tag());
            if (entity instanceof LivingEntity && wasNightmare != entity.getPersistentData().getBooleanOr("VPNightmareBoss", false)) {
                entity.refreshDimensions();
            }
        });
    }
}
