package com.pyding.vp.util;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

public final class KeyBinding {
    public static final KeyMapping FIRST_KEY = new KeyMapping("vp.key.first", InputConstants.KEY_C, "vp.key");
    public static final KeyMapping SECOND_KEY = new KeyMapping("vp.key.second", InputConstants.KEY_V, "vp.key");
    public static final KeyMapping FIRST_KEY_ULT = new KeyMapping("vp.key.first_ult", InputConstants.UNKNOWN.getValue(), "vp.key");
    public static final KeyMapping SECOND_KEY_ULT = new KeyMapping("vp.key.second_ult", InputConstants.UNKNOWN.getValue(), "vp.key");
}
