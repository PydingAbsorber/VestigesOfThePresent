package com.pyding.vp.network.packets;

import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.item.vestiges.Vestige;
import com.pyding.vp.util.VPUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.api.EnvType;

import java.util.UUID;

public record StackNbtSync(UUID playerID, CompoundTag tag, ItemStack stack) {

    public StackNbtSync {
        tag = tag == null ? new CompoundTag() : tag.copy();
        stack = stack.copy();
    }

    public static void encode(StackNbtSync msg, net.minecraft.network.FriendlyByteBuf buf) {
        buf.writeUUID(msg.playerID());
        buf.writeNbt(msg.tag());
        buf.writeItem(msg.stack());
    }
    public static StackNbtSync decode(net.minecraft.network.FriendlyByteBuf buf) { return new StackNbtSync(buf.readUUID(), buf.readNbt(), buf.readItem()); }

    @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
    public static void handle(final StackNbtSync payload) {

            if (net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT) {
                ClientHandler.handle(payload);
            }

    }

    private static class ClientHandler {
        private static void handle(StackNbtSync msg) {
            var level = Minecraft.getInstance().level;
            if (level == null) return;

            var player = level.getPlayerByUUID(msg.playerID());
            if (player != null) {
                        if (msg.stack().getItem() instanceof Vestige vestige) {
                            ItemStack vestigeStack = VPUtil.getVestigeStack(vestige, player);
                            if (vestigeStack == null || vestigeStack.isEmpty()) return;
                            com.pyding.vp.util.ForgeCompat.updateTag( vestigeStack, currentTag -> {
                                currentTag.merge(msg.tag());
                            });
                        }
            }
        }
    }
}
