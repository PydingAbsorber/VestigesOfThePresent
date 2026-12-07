package com.pyding.vp.mixin;

import com.pyding.vp.item.ModItems;
import com.pyding.vp.util.VPUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.JukeboxSong;
import net.minecraft.world.item.JukeboxSongPlayer;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(JukeboxSongPlayer.class)
public abstract class JukeboxMixin {
    @Shadow @Final private BlockPos blockPos;

    @Inject(method = "play", at = @At("TAIL"))
    private void vp$onSongStart(LevelAccessor level, Holder<JukeboxSong> song, CallbackInfo ci) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        for (Player player : serverLevel.getEntitiesOfClass(Player.class, new AABB(blockPos).inflate(3.0))) {
            if (VPUtil.hasVestige(ModItems.LYRA.get(), player)) {
                player.getPersistentData().putLong("VPJuke", System.currentTimeMillis() + 5000);
            }
        }
    }
}
