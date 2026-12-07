package com.pyding.vp.client.render;

import net.minecraft.util.Util;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

public final class DevourerVisualState {
    private static final String END = "vp_client_devourer_end";
    private static final String RANGE = "vp_client_devourer_range";
    private static final String ASTRAL = "vp_client_devourer_astral";

    private DevourerVisualState() {}

    public static void receive(Player player, CompoundTag packet) {
        CompoundTag data = player.getPersistentData();
        long remaining = Math.max(0L, packet.getLongOr("VPDevourerBeamRemaining", 0L));
        float range = packet.getFloatOr("VPDevourerBeamRange", 0F);
        data.putLong(END, Util.getMillis() + remaining);
        data.putFloat(RANGE, remaining > 0 && Float.isFinite(range) ? Math.max(0F, range) : 0F);
        data.putBoolean(ASTRAL, remaining > 0 && packet.getBooleanOr("VPDevourerAstral", false));
    }

    public static float range(Player player) {
        CompoundTag data = player.getPersistentData();
        return data.getLongOr(END, 0L) > Util.getMillis() ? data.getFloatOr(RANGE, 0F) : 0F;
    }

    public static boolean isAstral(Player player) {
        return player.level().isClientSide() && player.getPersistentData().getLongOr(END, 0L) > Util.getMillis()
                && player.getPersistentData().getBooleanOr(ASTRAL, false);
    }
}
