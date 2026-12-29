package com.pyding.vp.network.packets;

import com.pyding.vp.VestigesOfThePresent;
import com.pyding.vp.capability.VestigeCap;
import com.pyding.vp.item.WelcomeBook;
import com.pyding.vp.util.ServerConfig;
import com.pyding.vp.util.VPUtil;
import com.pyding.vp.util.WelcomeBookData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public record SendClientDataToServerPacket(int id, String message) implements CustomPacketPayload {

    public static final Type<SendClientDataToServerPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath(VestigesOfThePresent.MODID, "send_client_data"));

    public static final StreamCodec<FriendlyByteBuf, SendClientDataToServerPacket> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.INT, SendClientDataToServerPacket::id,
            ByteBufCodecs.stringUtf8(128), SendClientDataToServerPacket::message,
            SendClientDataToServerPacket::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(final SendClientDataToServerPacket payload, final IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                if (payload.id() == 1) {
                    VPUtil.osMap.put(player.getUUID(), payload.message().substring(0, Math.min(80, payload.message().length())));
                } else if(payload.id() == 2){
                    InteractionHand hand = null;
                    if(player.getMainHandItem().getItem() instanceof WelcomeBook)
                        hand = InteractionHand.MAIN_HAND;
                    else if(player.getOffhandItem().getItem() instanceof WelcomeBook)
                        hand = InteractionHand.OFF_HAND;
                    // A client can forge packets. Invalid messages must not consume the book,
                    // change world rules, or crash the network handler.
                    String[] options = payload.message().split(",", -1);
                    if (options.length != 3) return;
                    int challengeDifficulty;
                    int vestigePower;
                    int worldDifficulty;
                    try {
                        challengeDifficulty = Integer.parseInt(options[0]);
                        vestigePower = Integer.parseInt(options[1]);
                        worldDifficulty = Integer.parseInt(options[2]);
                    } catch (NumberFormatException ignored) {
                        return;
                    }
                    if (challengeDifficulty < 0 || challengeDifficulty > 4
                            || vestigePower < 0 || vestigePower > 3
                            || worldDifficulty < 1 || worldDifficulty > 3) return;
                    if (hand != null && WelcomeBookData.canUse(player)) {
                        WelcomeBookData.get(player.level().getServer()).markUsed();
                        if (!player.isCreative()) player.getItemInHand(hand).shrink(1);
                        List<Integer> reduceList = new ArrayList<>();
                        ServerConfig.vanillaChallenges.set(challengeDifficulty == 0);
                        ServerConfig.reduceChallengesPercent.set(true);
                        if (challengeDifficulty == 1){
                            for(int i = 0; i < VestigeCap.totalVestiges; i++)
                                reduceList.add(50);
                        } else if (challengeDifficulty == 2){
                            for(int i = 0; i < VestigeCap.totalVestiges; i++)
                                reduceList.add(25);
                        } else if (challengeDifficulty == 3){
                            for(int i = 0; i < VestigeCap.totalVestiges; i++)
                                reduceList.add(10);
                        } else {
                            for(int i = 0; i < VestigeCap.totalVestiges; i++)
                                reduceList.add(0);
                        }
                        ServerConfig.reduceChallenges.set(reduceList);
                        List<Integer> scaleList = new ArrayList<>();
                        ServerConfig.maxPower.set(vestigePower == 0 ? 30D : 100D);
                        if(vestigePower == 0){
                            for(int i = 0; i < VestigeCap.totalVestiges; i++)
                                scaleList.add(1);
                            ServerConfig.powerBoost.set(1D);
                        } else if(vestigePower == 1){
                            for(int i = 0; i < VestigeCap.totalVestiges; i++)
                                scaleList.add(5);
                            ServerConfig.powerBoost.set(2D);
                        } else if(vestigePower == 2){
                            for(int i = 0; i < VestigeCap.totalVestiges; i++)
                                scaleList.add(30);
                            ServerConfig.powerBoost.set(5D);
                        }else if(vestigePower == 3){
                            for(int i = 0; i < VestigeCap.totalVestiges; i++)
                                scaleList.add(100);
                            ServerConfig.powerBoost.set(0D);
                        }
                        ServerConfig.powerScales.set(scaleList);
                        if(worldDifficulty == 2){
                            ServerConfig.extraCruelPreset.set(0);
                            ServerConfig.cruelMode.set(true);
                            ServerConfig.armorCruel.set(ServerConfig.armorCruel.getDefault());
                            ServerConfig.damageCruel.set(ServerConfig.damageCruel.getDefault());
                            ServerConfig.absorbCruel.set(ServerConfig.absorbCruel.getDefault());
                            ServerConfig.shieldCruel.set(ServerConfig.shieldCruel.getDefault());
                            ServerConfig.overShieldCruel.set(ServerConfig.overShieldCruel.getDefault());
                            ServerConfig.expMultiplier.set(ServerConfig.expMultiplier.getDefault());
                            ServerConfig.empoweredChance.set(ServerConfig.empoweredChance.getDefault());
                            ServerConfig.healthBoost.set(ServerConfig.healthBoost.getDefault());
                            ServerConfig.bossHP.set(ServerConfig.bossHP.getDefault());
                            ServerConfig.bossAttack.set(ServerConfig.bossAttack.getDefault());
                            ServerConfig.healPercent.set(ServerConfig.healPercent.getDefault());
                            ServerConfig.cruelItemChance.set(ServerConfig.cruelItemChance.getDefault());
                        } else if(worldDifficulty == 3){
                            ServerConfig.extraCruelPreset.set(1);
                            ServerConfig.cruelMode.set(true);
                            ServerConfig.armorCruel.set(120);
                            ServerConfig.damageCruel.set(0.3d);
                            ServerConfig.absorbCruel.set(0.1d);
                            ServerConfig.shieldCruel.set(1.5d);
                            ServerConfig.overShieldCruel.set(0.5d);
                            ServerConfig.expMultiplier.set(20d);
                            ServerConfig.empoweredChance.set(0.02d);
                            ServerConfig.healthBoost.set(4.0d);
                            ServerConfig.bossHP.set(3.0d);
                            ServerConfig.bossAttack.set(6.0d);
                            ServerConfig.healPercent.set(0.01d);
                            ServerConfig.cruelItemChance.set(0.002d);
                        }
                        ServerConfig.SPEC.save();
                        VestigeCap cap = VPUtil.getCap(player);
                        cap.initMaximum(player);
                        cap.sync(player);
                        VPUtil.sync(player);
                    }
                }
            }
        });
    }
}
