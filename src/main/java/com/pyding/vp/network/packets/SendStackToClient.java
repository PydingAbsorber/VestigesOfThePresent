package com.pyding.vp.network.packets;

import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.client.MysteryChestScreen;
import com.pyding.vp.client.sounds.SoundRegistry;
import com.pyding.vp.item.MysteryChest;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.fabricmc.api.EnvType;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

public record SendStackToClient(UUID playerID, ItemStack stack, String info) {

    public static void encode(SendStackToClient msg, net.minecraft.network.RegistryFriendlyByteBuf buf) {
        buf.writeUUID(msg.playerID());
        net.minecraft.world.item.ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, msg.stack());
        buf.writeUtf(msg.info());
    }
    public static SendStackToClient decode(net.minecraft.network.RegistryFriendlyByteBuf buf) { return new SendStackToClient(buf.readUUID(), net.minecraft.world.item.ItemStack.OPTIONAL_STREAM_CODEC.decode(buf), buf.readUtf()); }

    @net.fabricmc.api.Environment(net.fabricmc.api.EnvType.CLIENT)
    public static void handle(final SendStackToClient payload) {

            if (net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT) {
                ClientHandler.handle(payload);
            }

    }

    private static class ClientHandler {
        private static void handle(SendStackToClient msg) {
            var level = Minecraft.getInstance().level;
            if (level == null) return;

            level.players().stream()
                    .filter(player -> player.getUUID().equals(msg.playerID()))
                    .findAny()
                    .ifPresent(player -> {
                        MysteryChestScreen.drop = msg.stack();

                        String info = msg.info();
                        if (!info.isEmpty()) {
                            MysteryChestScreen.rarity = info;

                            SoundEvent sound = switch (info) {
                                case "legendary" -> SoundRegistry.CHEST_LEGENDARY.get();
                                case "mythic" -> SoundRegistry.CHEST_MYTHIC.get();
                                case "rare" -> SoundRegistry.CHEST_RARE.get();
                                default -> SoundRegistry.CHEST_COMMON.get();
                            };

                            Map<ItemStack, String> mapList = new HashMap<>();
                            Random random = new Random();
                            int count = random.nextInt(10) + 15;
                            for (int i = 0; i < count; i++) {
                                mapList.putAll(MysteryChest.getRandomDrop());
                            }

                            MysteryChestScreen.randomItems.clear();
                            MysteryChestScreen.randomItems.putAll(mapList);

                            player.level().playLocalSound(player.getX(), player.getY(), player.getZ(), sound, SoundSource.MASTER, 1, 1, false);
                        }
                    });
        }
    }
}
