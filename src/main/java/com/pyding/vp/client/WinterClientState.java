package com.pyding.vp.client;

import com.pyding.vp.entity.winter.WinterEvent;
import net.minecraft.client.Minecraft;

public final class WinterClientState {
    private WinterClientState() {}

    public static boolean active() {
        return WinterEvent.activeFor(Minecraft.getInstance().player);
    }
}
