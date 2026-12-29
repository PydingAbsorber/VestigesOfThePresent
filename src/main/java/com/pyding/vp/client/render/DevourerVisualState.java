package com.pyding.vp.client.render;

import com.pyding.vp.fabric.EntityData;

import net.minecraft.Util;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

public final class DevourerVisualState {
    private static final String END = "vp_client_devourer_end";
    private static final String RANGE = "vp_client_devourer_range";
    private static final String ASTRAL = "vp_client_devourer_astral";

    private DevourerVisualState() {}

    public static void receive(Player player, CompoundTag packet) {
        CompoundTag data = EntityData.of(player);
        long remaining = Math.max(0L, packet.getLong("VPDevourerBeamRemaining"));
        float range = packet.getFloat("VPDevourerBeamRange");
        data.putLong(END, Util.getMillis() + remaining);
        data.putFloat(RANGE, remaining > 0 && Float.isFinite(range) ? Math.max(0F, range) : 0F);
        data.putBoolean(ASTRAL, remaining > 0 && packet.getBoolean("VPDevourerAstral"));
    }

    public static float range(Player player) {
        CompoundTag data = EntityData.of(player);
        return data.getLong(END) > Util.getMillis() ? data.getFloat(RANGE) : 0F;
    }

    public static boolean isAstral(Player player) {
        return player.level().isClientSide && EntityData.of(player).getLong(END) > Util.getMillis()
                && EntityData.of(player).getBoolean(ASTRAL);
    }
}
