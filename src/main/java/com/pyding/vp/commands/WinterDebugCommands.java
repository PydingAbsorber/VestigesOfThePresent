package com.pyding.vp.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.pyding.vp.entity.ModEntities;
import com.pyding.vp.entity.winter.WinterGift;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

@EventBusSubscriber(modid = "vp")
public final class WinterDebugCommands {
    private WinterDebugCommands() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("vestiges")
                .then(Commands.literal("test")
                        .then(Commands.literal("present").requires(source -> source.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER))
                                .executes(WinterDebugCommands::spawnPresent))));
    }

    private static int spawnPresent(CommandContext<CommandSourceStack> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        ServerLevel level = player.level();
        WinterGift gift = ModEntities.WINTER_GIFT.get().create(level, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
        if (gift == null) return 0;
        gift.snapTo(player.getX(), player.getY(), player.getZ(), player.getYRot(), 0);
        gift.randomize();
        if (!level.addFreshEntity(gift)) return 0;
        context.getSource().sendSuccess(() -> Component.literal("Spawned Winter Present."), false);
        return 1;
    }
}
