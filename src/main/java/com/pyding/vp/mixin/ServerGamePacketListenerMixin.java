package com.pyding.vp.mixin;

import com.pyding.vp.util.VPUtil;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ServerGamePacketListenerImpl.class, priority = 0)
public abstract class ServerGamePacketListenerMixin {


    @Shadow public ServerPlayer player;
    @Shadow private boolean clientIsFloating;
    @Shadow private Vec3 awaitingPositionFromClient;

    @Inject(method = "handleMovePlayer", at = @At("HEAD"), cancellable = true)
    private void vp$freezePlayerMove(net.minecraft.network.protocol.game.ServerboundMovePlayerPacket packet, CallbackInfo ci) {
        if (!player.level().getServer().isSameThread() || !com.pyding.vp.util.FreezeMechanics.isFullyFrozen(player)) return;
        clientIsFloating = false;
        if (awaitingPositionFromClient != null) return;
        if (packet.hasPosition() && (packet.getX(player.getX()) != player.getX() || packet.getY(player.getY()) != player.getY() || packet.getZ(player.getZ()) != player.getZ())) {
            player.connection.teleport(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        } else if (packet.hasRotation()) {
            float yaw = packet.getYRot(player.getYRot());
            float pitch = packet.getXRot(player.getXRot());
            if (Float.isFinite(yaw) && Float.isFinite(pitch)) {
                player.setYRot(net.minecraft.util.Mth.wrapDegrees(yaw));
                player.setXRot(net.minecraft.util.Mth.clamp(pitch, -90F, 90F));
            }
        }
        ci.cancel();
    }

    @Inject(method = "handleSetCreativeModeSlot", at = @At("HEAD"), cancellable = true)
    private void vp$blockFrozenCreative(net.minecraft.network.protocol.game.ServerboundSetCreativeModeSlotPacket packet, CallbackInfo ci) {
        if (!player.level().getServer().isSameThread() || !player.isCreative()) return;
        int slot = packet.slotNum();
        if (com.pyding.vp.item.FrozenItem.isFrozen(packet.itemStack()) || slot >= 0 && slot < player.inventoryMenu.slots.size()
                && com.pyding.vp.item.FrozenItem.isFrozen(player.inventoryMenu.getSlot(slot).getItem())) {
            player.inventoryMenu.broadcastFullState();
            ci.cancel();
        }
    }

    @org.spongepowered.asm.mixin.injection.Redirect(method = "handleClientCommand", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/players/PlayerList;respawn(Lnet/minecraft/server/level/ServerPlayer;ZLnet/minecraft/world/entity/Entity$RemovalReason;)Lnet/minecraft/server/level/ServerPlayer;"))
    private ServerPlayer vp$respawn(net.minecraft.server.players.PlayerList list, ServerPlayer player, boolean keepInventory, Entity.RemovalReason reason) {
        if (reason == Entity.RemovalReason.KILLED && !keepInventory) {
            VPUtil.printTrack("Was Command Revive", player);
            if (!VPUtil.canTeleport(player)) VPUtil.antiTp(player, -1);
            if (!VPUtil.canResurrect(player)) VPUtil.antiResurrect(player, -1);
            if (VPUtil.isRoflanEbalo(player)) VPUtil.setRoflanEbalo(player, -1);
        }
        return list.respawn(player, keepInventory, reason);
    }
}
