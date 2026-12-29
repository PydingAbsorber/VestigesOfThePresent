package com.pyding.vp.client;

import com.pyding.vp.client.render.CatFx;
import com.pyding.vp.item.vestiges.CatEars;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** During the Ultimate of the Cat Ears the player runs up walls and jumps off them. */
@EventBusSubscriber(modid = "vp", value = Dist.CLIENT)
public class CatParkour {
    private static final double CLIMB_SPEED = 0.55;
    private static boolean wasJumping;

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.isPaused())
            return;
        boolean jumping = player.input.keyPresses.jump(), pressed = jumping && !wasJumping;
        wasJumping = jumping;
        if (!CatFx.isRunningWild(player) || player.getAbilities().flying || player.isPassenger() || player.isFallFlying() || player.isInWater() || player.isSpectator())
            return;
        Vec3 wall = wall(player);
        if (wall == null)
            return;
        Vec3 motion = player.getDeltaMovement();
        if (pressed && !player.onGround()) {
            Vec3 look = Vec3.directionFromRotation(0, player.getYRot());
            // straight away from the wall, a little to where the player looks if it is not the wall itself
            double into = Math.min(0, look.dot(wall));
            Vec3 jump = wall.scale(0.75).add(look.subtract(wall.scale(into)).scale(0.45));
            player.setDeltaMovement(jump.x, 0.62, jump.z);
            player.playSound(CatEars.catSound("purreow"), 0.4F, 1.6F);
        } else if (player.horizontalCollision && player.input.hasForwardImpulse()) {
            player.setDeltaMovement(motion.x, Math.max(motion.y, player.isShiftKeyDown() ? 0 : CLIMB_SPEED), motion.z);
            player.resetFallDistance();
        }
    }

    /** Direction away from the wall the player touches. */
    private static Vec3 wall(LocalPlayer player) {
        Vec3 away = Vec3.ZERO;
        for (int[] side : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}})
            if (!player.level().noCollision(player, player.getBoundingBox().deflate(0.05, 0.1, 0.05).move(side[0] * 0.15, 0, side[1] * 0.15)))
                away = away.subtract(side[0], 0, side[1]);
        return away.lengthSqr() < 0.01 ? null : away.normalize();
    }
}
