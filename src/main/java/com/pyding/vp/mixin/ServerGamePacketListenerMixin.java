package com.pyding.vp.mixin;

import com.pyding.vp.util.VPUtil;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.network.protocol.PacketUtils;
import net.minecraft.network.protocol.game.ServerGamePacketListener;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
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

    @Inject(method = "handlePlayerAction", at = @At("HEAD"), cancellable = true)
    private void vp$blockFrozenSwap(net.minecraft.network.protocol.game.ServerboundPlayerActionPacket packet, CallbackInfo ci) {
        if (!player.serverLevel().getServer().isSameThread()) return;
        if (packet.getAction() == net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND && (com.pyding.vp.util.FreezeMechanics.isFullyFrozen(player) || com.pyding.vp.item.FrozenItem.isFrozen(player.getMainHandItem()) || com.pyding.vp.item.FrozenItem.isFrozen(player.getOffhandItem()))) ci.cancel();
    }

    @Inject(method = "handleMovePlayer", at = @At("HEAD"), cancellable = true)
    private void vp$freezePlayerMove(net.minecraft.network.protocol.game.ServerboundMovePlayerPacket packet, CallbackInfo ci) {
        if (!player.serverLevel().getServer().isSameThread() || !com.pyding.vp.util.FreezeMechanics.isFullyFrozen(player)) return;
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
        if (!player.serverLevel().getServer().isSameThread() || !player.isCreative()) return;
        int slot = packet.slotNum();
        if (com.pyding.vp.item.FrozenItem.isFrozen(packet.itemStack()) || slot >= 0 && slot < player.inventoryMenu.slots.size()
                && com.pyding.vp.item.FrozenItem.isFrozen(player.inventoryMenu.getSlot(slot).getItem())) {
            player.inventoryMenu.broadcastFullState();
            ci.cancel();
        }
    }

    @Inject(method = "handleClientCommand",at = @At("HEAD"),cancellable = true, require = 1)
    private void command(ServerboundClientCommandPacket packet, CallbackInfo ci){
        ci.cancel();
        PacketUtils.ensureRunningOnSameThread(packet, (ServerGamePacketListenerImpl)(Object)this, this.player.serverLevel());
        this.player.resetLastActionTime();
        MinecraftServer server = this.player.getServer();
        ServerboundClientCommandPacket.Action serverboundclientcommandpacket$action = packet.getAction();
        switch (serverboundclientcommandpacket$action) {
            case PERFORM_RESPAWN:
                if (this.player.wonGame) {
                    this.player.wonGame = false;
                    this.player = server.getPlayerList().respawn(this.player, true, net.minecraft.world.entity.Entity.RemovalReason.CHANGED_DIMENSION);
                    CriteriaTriggers.CHANGED_DIMENSION.trigger(this.player, Level.END, Level.OVERWORLD);
                } else {
                    if (this.player.getHealth() > 0.0F) {
                        return;
                    }
                    VPUtil.printTrack("Was Command Revive",player);
                    if(!VPUtil.canTeleport(player))
                        VPUtil.antiTp(player,-1);
                    if(!VPUtil.canResurrect(player))
                        VPUtil.antiResurrect(player,-1);
                    if(VPUtil.isRoflanEbalo(player))
                        VPUtil.setRoflanEbalo(player,-1);
                    this.player = server.getPlayerList().respawn(this.player, false, net.minecraft.world.entity.Entity.RemovalReason.KILLED);
                    if (server.isHardcore()) {
                        this.player.setGameMode(GameType.SPECTATOR);
                        ((GameRules.BooleanValue)this.player.level().getGameRules().getRule(GameRules.RULE_SPECTATORSGENERATECHUNKS)).set(false, server);
                    }
                }
                break;
            case REQUEST_STATS:
                this.player.getStats().sendStats(this.player);
        }
    }
}
