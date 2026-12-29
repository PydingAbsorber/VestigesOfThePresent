package com.pyding.vp.mixin;

import com.pyding.vp.client.render.BallFx;
import com.pyding.vp.client.render.CatFx;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The server moves the player at once, the camera glides after them for the length of the flight. */
@Mixin(Camera.class)
public abstract class BallCameraMixin {
    @Shadow
    private Vec3 position;

    @Shadow
    protected abstract void setPosition(Vec3 pos);

    @Inject(method = "setup", at = @At("TAIL"))
    private void followBallLightning(BlockGetter level, Entity entity, boolean detached, boolean thirdPersonReverse, float partialTick, CallbackInfo ci) {
        Vec3 offset = BallFx.cameraOffset(entity);
        if (offset != null)
            setPosition(position.add(offset));
        Vec3 run = CatFx.cameraOffset(entity);
        if (run != null)
            setPosition(position.add(run));
    }
}
