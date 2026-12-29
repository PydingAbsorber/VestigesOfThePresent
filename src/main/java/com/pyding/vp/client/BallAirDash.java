package com.pyding.vp.client;

import com.pyding.vp.item.ModItems;
import com.pyding.vp.item.vestiges.Ball;
import com.pyding.vp.network.PacketHandler;
import com.pyding.vp.network.packets.ButtonPressPacket;
import com.pyding.vp.util.VPUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.TickEvent;

/** Second jump in the air with the Ball Lightning. The server checks everything again. */
@Mod.EventBusSubscriber(modid = "vp", value = Dist.CLIENT)
public class BallAirDash {
    private static int airTicks;
    private static boolean used, wasJumping, wasFlying, wasGliding;

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            airTicks = 0;
            return;
        }
        boolean jumping = player.input.jumping, flying = player.getAbilities().flying, gliding = player.isFallFlying();
        boolean pressed = jumping && !wasJumping;
        // the same press may have just switched creative flight or opened an elytra
        boolean busy = flying || wasFlying || gliding && !wasGliding;
        wasJumping = jumping;
        wasFlying = flying;
        wasGliding = gliding;
        if (!Ball.isInAir(player)) {
            airTicks = 0;
            used = false;
            return;
        }
        if (pressed && !busy && !used && airTicks >= 2 && VPUtil.hasVestige(ModItems.BALL.get(), player)) {
            ItemStack stack = VPUtil.getVestigeStack(Ball.class, player);
            if (stack != null && Ball.getCharge(stack) > Ball.AIR_DASH_MIN_CHARGE) {
                used = true;
                PacketHandler.sendToServer(new ButtonPressPacket(ButtonPressPacket.BALL_AIR_DASH));
            }
        }
        airTicks++;
    }
}
