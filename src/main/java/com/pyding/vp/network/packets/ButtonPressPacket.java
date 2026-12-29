package com.pyding.vp.network.packets;

import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.item.CelestialMirror;
import com.pyding.vp.item.ModItems;
import com.pyding.vp.item.MysteryChest;
import com.pyding.vp.item.VipActivator;
import com.pyding.vp.item.vestiges.Ball;
import com.pyding.vp.network.PacketHandler;
import com.pyding.vp.util.ConfigHandler;
import com.pyding.vp.util.VPUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Map;
import java.util.UUID;

public record ButtonPressPacket(int id) implements CustomPacketPayload {
    public static final int BALL_AIR_DASH = 5;

    public static final Type<ButtonPressPacket> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(VestigesOfThePresent.MODID, "button_press"));

    public static final StreamCodec<FriendlyByteBuf, ButtonPressPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, ButtonPressPacket::id,
            ButtonPressPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final ButtonPressPacket payload, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            int msgId = payload.id();
            if (com.pyding.vp.util.FreezeMechanics.isFullyFrozen(player) && (msgId >= 1 && msgId <= BALL_AIR_DASH || msgId == 6665242)) return;
            if (msgId == 6665242) {
                ItemStack mainHand = player.getMainHandItem();
                if (mainHand.is(ModItems.MYSTERY_CHEST.get())
                        && player.getPersistentData().getList("VPChestPendingRewards", Tag.TAG_COMPOUND).size() < 128) {
                    Map<ItemStack, String> map = MysteryChest.getRandomDrop();
                    ItemStack drop = null;
                    for (ItemStack stack : map.keySet()) {
                        drop = stack;
                    }
                    if (drop != null && !drop.isEmpty()) {
                        ItemStack reward = drop.copy();
                        if (reward.getItem() instanceof CelestialMirror) {
                            reward = new ItemStack(ModItems.CELESTIAL_MIRROR.get(), 1);
                            CustomData.update(DataComponents.CUSTOM_DATA, reward, tag ->
                                    tag.putUUID("VPMirror", UUID.randomUUID()));
                        } else if (reward.getItem() instanceof VipActivator) {
                            CustomData.update(DataComponents.CUSTOM_DATA, reward, tag -> tag.putInt("VPDays", 3));
                        }
                        ListTag pending = player.getPersistentData().getList("VPChestPendingRewards", Tag.TAG_COMPOUND);
                        CompoundTag entry = new CompoundTag();
                        entry.put("Stack", reward.save(player.registryAccess()));
                        entry.putLong("Due", player.serverLevel().getGameTime() + 40);
                        pending.add(entry);
                        player.getPersistentData().put("VPChestPendingRewards", pending);
                        mainHand.shrink(1);
                        PacketHandler.sendToClient(new SendStackToClient(player.getUUID(), reward, map.get(drop)), player);
                    }
                }
            } else if (msgId == 42) {
                if (player.hasPermissions(2)) {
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
    public static void deliverPendingRewards(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains("VPChestPendingRewards", Tag.TAG_LIST)) return;
        ListTag pending = data.getList("VPChestPendingRewards", Tag.TAG_COMPOUND);
        if (pending.isEmpty()) {
            data.remove("VPChestPendingRewards");
            return;
        }
        long now = player.serverLevel().getGameTime();
        for (int i = pending.size() - 1; i >= 0; i--) {
            CompoundTag entry = pending.getCompound(i);
            if (now < entry.getLong("Due")) continue;
            ItemStack reward = ItemStack.parseOptional(player.registryAccess(), entry.getCompound("Stack"));
            if (!reward.isEmpty()) VPUtil.giveStack(reward, player);
            pending.remove(i);
        }
        if (pending.isEmpty()) data.remove("VPChestPendingRewards");
    }

}
