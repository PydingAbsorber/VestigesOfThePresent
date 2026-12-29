package com.pyding.vp.network.packets;

import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.item.CelestialMirror;
import com.pyding.vp.item.ModItems;
import com.pyding.vp.item.MysteryChest;
import com.pyding.vp.item.VipActivator;
import com.pyding.vp.item.vestiges.Ball;
import com.pyding.vp.network.PacketHandler;
import com.pyding.vp.util.ConfigHandler;
import com.pyding.vp.util.FreezeMechanics;
import com.pyding.vp.util.VPUtil;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Map;
import java.util.UUID;

public record ButtonPressPacket(int id) implements CustomPacketPayload {
    public static final int BALL_AIR_DASH = 5;
    private static final String PENDING = "VPChestPendingRewards";
    public static final Type<ButtonPressPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID, "button_press"));
    public static final StreamCodec<FriendlyByteBuf, ButtonPressPacket> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.INT, ButtonPressPacket::id, ButtonPressPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final ButtonPressPacket payload, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            int msgId = payload.id();
            if (FreezeMechanics.isFullyFrozen(player) && (msgId >= 1 && msgId <= BALL_AIR_DASH || msgId == 6665242)) return;
            if (msgId == 6665242) {
                openChest(player);
            } else if (msgId == 42) {
                if (player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
                    ConfigHandler.lootDrops.set(ConfigHandler.getDefaultLoot());
                    MysteryChest.init();
                }
            } else if (msgId >= 1 && msgId <= 4) {
                player.getPersistentData().putBoolean("VPButton" + msgId, true);
            } else if (msgId == BALL_AIR_DASH) {
                Ball.airDash(player);
            }
        });
    }

    private static void openChest(ServerPlayer player) {
        ItemStack mainHand = player.getMainHandItem();
        if (!mainHand.is(ModItems.MYSTERY_CHEST.get())) return;
        CompoundTag data = player.getPersistentData();
        ListTag pending = data.getListOrEmpty(PENDING);
        if (pending.size() >= 128) return;
        Map<ItemStack, String> map = MysteryChest.getRandomDrop();
        ItemStack drop = null;
        for (ItemStack stack : map.keySet()) drop = stack;
        if (drop == null || drop.isEmpty()) return;
        ItemStack reward = drop.copy();
        if (reward.getItem() instanceof CelestialMirror) {
            reward = new ItemStack(ModItems.CELESTIAL_MIRROR.get(), 1);
            CustomData.update(DataComponents.CUSTOM_DATA, reward, tag -> tag.store("VPMirror", UUIDUtil.CODEC, UUID.randomUUID()));
        } else if (reward.getItem() instanceof VipActivator) {
            CustomData.update(DataComponents.CUSTOM_DATA, reward, tag -> tag.putInt("VPDays", 3));
        }
        var ops = player.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        Tag encoded = ItemStack.CODEC.encodeStart(ops, reward).result().orElse(null);
        if (encoded == null) return;
        CompoundTag entry = new CompoundTag();
        entry.put("Stack", encoded);
        entry.putLong("Due", player.level().getGameTime() + 40);
        pending.add(entry);
        data.put(PENDING, pending);
        mainHand.shrink(1);
        PacketHandler.sendToClient(new SendStackToClient(player.getUUID(), reward, map.get(drop)), player);
    }

    public static void deliverPendingRewards(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        ListTag pending = data.getList(PENDING).orElse(null);
        if (pending == null) return;
        if (pending.isEmpty()) {
            data.remove(PENDING);
            return;
        }
        long now = player.level().getGameTime();
        for (int i = pending.size() - 1; i >= 0; i--) {
            CompoundTag entry = pending.getCompoundOrEmpty(i);
            if (now < entry.getLongOr("Due", 0L)) continue;
            Tag encoded = entry.get("Stack");
            if (encoded == null) continue;
            var ops = player.registryAccess().createSerializationContext(NbtOps.INSTANCE);
            ItemStack reward = ItemStack.CODEC.parse(ops, encoded).result().orElse(ItemStack.EMPTY);
            if (reward.isEmpty()) continue;
            VPUtil.giveStack(reward, player);
            pending.remove(i);
        }
        if (pending.isEmpty()) data.remove(PENDING);
    }
}
