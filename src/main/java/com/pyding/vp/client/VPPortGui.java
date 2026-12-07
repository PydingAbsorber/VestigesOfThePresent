package com.pyding.vp.client;

final class VPPortGui {
    private VPPortGui() {}
    static int legacyTextColor(int color) {
        return (color & 0xFC000000) == 0 ? color | 0xFF000000 : color;
    }
    static int alphaWhite(float alpha) {
        return (Math.round(Math.max(0F, Math.min(1F, alpha)) * 255F) << 24) | 0xFFFFFF;
    }
}
