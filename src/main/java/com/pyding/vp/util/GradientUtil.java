package com.pyding.vp.util;

import com.pyding.vp.capability.VestigeCapProvider;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.pyding.vp.VestigesOfThePresent;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.event.ServerChatEvent;

import java.awt.*;
import java.util.Map;

@EventBusSubscriber(modid = VestigesOfThePresent.MODID)
public class GradientUtil {

    @SubscribeEvent
    public static void onServerChat(ServerChatEvent event) {
        if(event.getPlayer() != null) {
            Player player = event.getPlayer();
            if(LeaderboardUtil.isSupporter(player.getName().getString(),player)) {
                event.setMessage(customGradient(event.getMessage().getString(), getSupporterChat(player)));
            }
            else if(LeaderboardUtil.hasGoldenName(player.getUUID(),player)) {
                event.setMessage(goldenGradient(event.getMessage().getString()));
            }
        }
    }

    public static Component goldenGradient(String message) {
        MutableComponent result = Component.empty();
        int length = message.length();
        if (length == 0) {
            return result;
        }

        long time = System.currentTimeMillis();
        float progress = (float) (time % 1000L) / 1000L;

        for (int i = 0; i < length; i++) {
            char c = message.charAt(i);
            float t = (float) i / (length - 1);
            float animatedT = (t + progress) % 1.0f;
            int color = getRainbowColor(animatedT, GOLD_TO_WHITE);
            result.append(
                    Component.literal(String.valueOf(c))
                            .withStyle(Style.EMPTY.withColor(color))
            );
        }

        return result;
    }

    public static Component stellarGradient(String message) {
        return stellarGradient(message, 1000L);
    }

    public static Component stellarGradient(String message, long periodMs) {
        MutableComponent result = Component.empty();
        int length = message.length();
        if (length == 0) {
            return result;
        }

        long time = System.currentTimeMillis();
        long period = Math.max(1L, periodMs);
        float progress = (float) (time % period) / period;

        for (int i = 0; i < length; i++) {
            char c = message.charAt(i);
            float t = (float) i / (length - 1);
            float animatedT = (t + progress) % 1.0f;
            int color = getRainbowColor(animatedT,RAINBOW_COLORS);
            result.append(
                    Component.literal(String.valueOf(c))
                            .withStyle(Style.EMPTY.withColor(color))
            );
        }

        return result;
    }

    public static Component customGradient(String message, int[] colors) {
        MutableComponent result = Component.empty();
        int length = message.length();
        if (length == 0) {
            return result;
        }

        long time = System.currentTimeMillis();
        float progress = (float) (time % 1000L) / 1000L;

        for (int i = 0; i < length; i++) {
            char c = message.charAt(i);
            float t = (float) i / (length - 1);
            float animatedT = (t + progress) % 1.0f;
            int color = getRainbowColor(animatedT,colors);
            result.append(
                    Component.literal(String.valueOf(c))
                            .withStyle(Style.EMPTY.withColor(color))
            );
        }

        return result;
    }

    private static final int[] DEFAULT_COLORS = {255, 255, 255};

    public static int[] getSupporterNick(Player player){
        if (player == null) return DEFAULT_COLORS;
        // the colours of other players come to the client with syncNick
        int[] color = player.level() != null && player.level().isClientSide ? player.getPersistentData().getIntArray("VPNickColors") : null;
        if (color == null || color.length == 0) color = player.getCapability(VestigeCapProvider.playerCap).map(cap -> cap.getColorNick()).orElse(null);
        return color == null || color.length == 0 ? DEFAULT_COLORS : color;
    }

    public static int[] getSupporterChat(Player player) {
        if (player == null) return DEFAULT_COLORS;
        int[] color = player.getCapability(VestigeCapProvider.playerCap).map(cap -> cap.getColorChat()).orElse(null);
        return color == null || color.length == 0 ? getSupporterNick(player) : color;
    }

    /** Sends the nick colours of the player to one who sees them. */
    public static void syncNick(Player player, net.minecraft.server.level.ServerPlayer viewer) {
        int[] color = player.getCapability(VestigeCapProvider.playerCap).map(cap -> cap.getColorNick()).orElse(null);
        if (color == null || color.length == 0) return;
        var tag = new net.minecraft.nbt.CompoundTag();
        tag.putIntArray("VPNickColors", color);
        com.pyding.vp.network.PacketHandler.sendToClient(new com.pyding.vp.network.packets.SendEntityNbtToClient(tag, player.getId()), viewer);
    }

    public static void setSupporterChat(int[] supporterChat, Player player) {
        if(player == null)
            return;
        player.getCapability(VestigeCapProvider.playerCap).ifPresent(cap -> {
            cap.setColorChat(supporterChat);
            cap.sync(player);
        });
    }

    public static void setSupporterNick(int[] supporterNick, Player player) {
        if(player == null)
            return;
        player.getCapability(VestigeCapProvider.playerCap).ifPresent(cap -> {
            cap.setColorNick(supporterNick);
            cap.sync(player);
        });
        if(player.level() instanceof net.minecraft.server.level.ServerLevel level)
            for(net.minecraft.server.level.ServerPlayer viewer : level.players())
                syncNick(player, viewer);
    }

    public static int setGradient(CommandContext<CommandSourceStack> ctx, int steps, int id) {
        Player player = ctx.getSource().getPlayer();
        if(player == null)
            return 0;
        int[] colors = GradientUtil.parseColors(StringArgumentType.getString(ctx, "colors"));
        if (colors.length < 2) {
            ctx.getSource().sendFailure(Component.literal("Need at least 2 colors"));
            return 0;
        }
        if(id == 1)
            setSupporterNick(GradientUtil.makeLoopGradient(steps, colors),player);
        else setSupporterChat(GradientUtil.makeLoopGradient(steps, colors),player);
        ctx.getSource().sendSuccess(() -> Component.literal("Gradient updated: " + colors.length + " colors"), true);
        return 1;
    }

    public static final Map<String, Integer> COLORS = Map.ofEntries(
            Map.entry("black", 0x000000),
            Map.entry("white", 0xFFFFFF),
            Map.entry("red", 0xFF0000),
            Map.entry("green", 0x00FF00),
            Map.entry("blue", 0x0000FF),
            Map.entry("yellow", 0xFFFF00),
            Map.entry("orange", 0xFF8800),
            Map.entry("purple", 0xAA00FF),
            Map.entry("pink", 0xFF66CC),
            Map.entry("cyan", 0x00FFFF),
            Map.entry("lime", 0x00FF00),
            Map.entry("dark_green", 0x002000),
            Map.entry("dark_purple", 0x1A0030)
    );

    public static int parseColor(String color) {
        color = color.toLowerCase();

        if (COLORS.containsKey(color))
            return COLORS.get(color);

        return Integer.parseInt(color.replace("#", "").replace("0x", ""), 16) & 0xFFFFFF;
    }

    public static int[] parseColors(String raw) {
        String[] split = raw.trim().split("\\s+");
        int[] colors = new int[split.length];

        for (int i = 0; i < split.length; i++)
            colors[i] = parseColor(split[i]);

        return colors;
    }

    public static int[] makeLoopGradient(int steps, int... colors) {
        int[] result = new int[(colors.length - 1) * steps * 2];
        int i = 0;

        for (int c = 0; c < colors.length - 1; c++)
            for (int s = 0; s < steps; s++)
                result[i++] = lerpColor(colors[c], colors[c + 1], s / (float) steps);

        for (int c = colors.length - 1; c > 0; c--)
            for (int s = 0; s < steps; s++)
                result[i++] = lerpColor(colors[c], colors[c - 1], s / (float) steps);

        return result;
    }

    private static int lerpColor(int a, int b, float t) {
        return ((int) ((a >> 16 & 255) + ((b >> 16 & 255) - (a >> 16 & 255)) * t) << 16)
                | ((int) ((a >> 8 & 255) + ((b >> 8 & 255) - (a >> 8 & 255)) * t) << 8)
                | (int) ((a & 255) + ((b & 255) - (a & 255)) * t);
    }

    public static final int[] RAINBOW_COLORS = {
            0xf5a478,  // Оранжевый
            0xf5bd93,  // Светло-оранжевый
            0xffe4c4,  // Персиковый (переход к холодным тонам)
            0x7b68ee,  // Сине-фиолетовый (лавандовый)
            0x9370db,  // Средний фиолетовый
            0x8b00ff,  // Яркий фиолетовый
            0x6a0dad,  // Насыщенный фиолетовый
            0x450e4f,  // Бардовый (пиковая точка)
            0x6a0dad,  // Насыщенный фиолетовый
            0x8b00ff,  // Яркий фиолетовый
            0x9370db,  // Средний фиолетовый
            0x7b68ee,  // Сине-фиолетовый
            0xffe4c4,  // Персиковый (переход к теплым тонам)
            0xf5bd93,  // Светло-оранжевый
            0xf5a478,  // Оранжевый
    };

    public static final int[] GOLD_TO_WHITE = {
            0xFFFAE6,  // Почти белый с золотистым оттенком
            0xFFF8D6,  // Очень светлый золотой
            0xFFF3B0,  // Кремово-золотой
            0xFFED8A,  // Мягкий золотистый
            0xFFE55C,  // Светло-золотой
            0xFFD700,  // Яркий золотой (Gold)
            0xFFE55C,  // Светло-золотой
            0xFFED8A,  // Мягкий золотистый
            0xFFF3B0,  // Кремово-золотой
            0xFFF8D6,  // Очень светлый золотой
            0xFFFAE6,  // Почти белый с золотистым оттенком
            0xFFFFFF   // Чистый белый (White)
    };

    public static final int[] PURPLE_DARK_PURPLE = {
            0x4B1B6D, // Интенсивный фиолетовый
            0x5A267A, // Яркий королевский фиолетовый
            0x6A3588, // Сочно-фиолетовый
            0x7B4495, // Малиново-фиолетовый
            0x8D55A3, // Нежно-сиреневый с фиолетовым оттенком
            0x9F67B0, // Пастельно-фиолетовый
            0xB27ABD, // Лавандово-молочный
            0xC58ECA, // Светло-лавандовый
            0xD8A3D6, // Очень светлый перламутровый фиолетовый
            0xC58ECA, // Возврат к светло-лавандовому
            0xB27ABD, // Лавандово-молочный
            0x9F67B0, // Пастельно-фиолетовый
            0x8D55A3, // Нежно-сиреневый
            0x7B4495, // Малиново-фиолетовый
            0x6A3588, // Сочно-фиолетовый
            0x5A267A, // Яркий королевский фиолетовый
            0x4B1B6D, // Интенсивный фиолетовый
    };

    public static final int[] BLUE_LIGHT_BLUE = {
            0x00008B, // Тёмно-синий
            0x0000CD, // Средне-синий
            0x0000FF, // Синий
            0x1E90FF, // Ярко-голубой
            0x00BFFF, // Насыщенный небесный
            0x87CEEB, // Небесно-голубой
            0x87CEFA, // Светло-небесный
            0xADD8E6, // Светло-голубой
            0xE0FFFF, // Очень светлый голубой (бирюзовый оттенок)
            0xADD8E6, // Светло-голубой
            0x87CEFA, // Светло-небесный
            0x87CEEB, // Небесно-голубой
            0x00BFFF, // Насыщенный небесный
            0x1E90FF, // Ярко-голубой
            0x0000FF, // Синий
            0x0000CD, // Средне-синий
            0x00008B, // Тёмно-синий
    };


    public static final int[] MYSTERY = {
            // Фиолетовая гамма (15 шагов: светлый → тёмный)
            0xE0B0FF, 0xD19BEE, 0xC287DD, 0xB373CC, 0xA45FBB,
            0x954BAA, 0x863799, 0x772388, 0x680F77, 0x590066,
            0x4A0055, 0x3B0044, 0x2C0033, 0x1D0022, 0x1A0030,

            // Зелёная гамма (15 шагов: тёмный → обычный)
            0x002000, 0x003000, 0x004000, 0x005000, 0x006000,
            0x007000, 0x008000, 0x009000, 0x00A000, 0x00B000,
            0x00C000, 0x00D000, 0x00E000, 0x00F000, 0x00FF00,

            // Обратный путь для циклического эффекта
            0x00F000, 0x00E000, 0x00D000, 0x00C000, 0x00B000,
            0x00A000, 0x009000, 0x008000, 0x007000, 0x006000,
            0x005000, 0x004000, 0x003000, 0x002000, 0x1A0030,
            0x2C0033, 0x3B0044, 0x4A0055, 0x590066, 0x680F77,
            0x772388, 0x863799, 0x954BAA, 0xA45FBB, 0xB373CC,
            0xC287DD, 0xD19BEE, 0xE0B0FF
    };

    private static int getRainbowColor(float t, int[] colors) {
        int colorCount = colors.length;
        float segment = 1.0f / (colorCount - 1);

        int index1 = (int) (t / segment);
        int index2 = (index1 + 1) % colorCount;

        float localT = (t % segment) / segment;

        return interpolateColor(colors[index1], colors[index2], localT);
    }


    public static int interpolateColor(int start, int end, float t) {
        int r1 = (start >> 16) & 0xFF;
        int g1 = (start >> 8) & 0xFF;
        int b1 = start & 0xFF;
        int r2 = (end >> 16) & 0xFF;
        int g2 = (end >> 8) & 0xFF;
        int b2 = end & 0xFF;

        int r = (int) (r1 + (r2 - r1) * t);
        int g = (int) (g1 + (g2 - g1) * t);
        int b = (int) (b1 + (b2 - b1) * t);

        return (r << 16) | (g << 8) | b;
    }
}


