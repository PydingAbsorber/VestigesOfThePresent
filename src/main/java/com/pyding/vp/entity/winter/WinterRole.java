package com.pyding.vp.entity.winter;

import com.pyding.vp.fabric.EntityData;

import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Mob;

public final class WinterRole {
    public static final int NORMAL = 0, GHOST = 1, SNIPER = 2, BURROWER = 3;
    public static final String KEY = "VPWinterRole";
    private WinterRole() {}

    public static int get(Mob mob) { return EntityData.of(mob).getInt(KEY); }

    public static void assign(Mob mob, int wave, boolean icy, boolean boss) {
        if (!icy || boss || wave < 3) return;
        int roll = mob.getRandom().nextInt(100);
        int role = roll < 15 ? GHOST : roll < 30 ? SNIPER : roll < 45 ? BURROWER : NORMAL;
        if (role == NORMAL) return;
        EntityData.of(mob).putInt(KEY, role);
        mob.setCustomName(Component.translatable("vp.winter.role." + role));
    }
}
