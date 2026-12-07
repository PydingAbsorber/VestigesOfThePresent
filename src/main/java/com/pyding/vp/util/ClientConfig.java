package com.pyding.vp.util;

import net.minecraftforge.common.ForgeConfigSpec;

public class ClientConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.DoubleValue guiScaleChest = BUILDER.comment("Gui scale").defineInRange("guiScaleChest", 1, 0.01, 10);
    public static final ForgeConfigSpec.DoubleValue guiScaleLoot = BUILDER.comment("Gui scale").defineInRange("guiScaleLoot", 1, 0.01, 10);
    public static final ForgeConfigSpec.DoubleValue guiScaleGuide = BUILDER.comment("Gui scale").defineInRange("guiScaleGuide", 1, 0.01, 10);
    public static final ForgeConfigSpec.DoubleValue guiScaleVortex = BUILDER.comment("Gui scale").defineInRange("guiScaleVortex", 1, 0.01, 10);
    public static final ForgeConfigSpec.DoubleValue guiScaleChallenge = BUILDER.comment("Gui scale").defineInRange("guiScaleChallenge", 1, 0.01, 10);
    public static final ForgeConfigSpec.DoubleValue guiScaleLeaderboard = BUILDER.comment("Gui scale").defineInRange("guiScaleVestige", 1, 0.01, 10);
    public static final ForgeConfigSpec.DoubleValue guiScaleVestige = BUILDER.comment("Gui scale").defineInRange("guiScaleLeaderboard", 1, 0.01, 10);
    public static final ForgeConfigSpec.BooleanValue renderSoulIntegrity = BUILDER.comment("Should Soul Integrity be rendered?").define("renderSoulIntegrity", true);
    public static final ForgeConfigSpec.DoubleValue guiScaleWelcome = BUILDER.comment("Gui scale").defineInRange("guiScaleWelcome", 1.4, 0.01, 10);

    public static final ForgeConfigSpec SPEC = BUILDER.build();

    public static <T> void setAndSave(ForgeConfigSpec.ConfigValue<T> value, T setting) {
        if (!SPEC.isLoaded()) return;
        value.set(setting);
        value.save();
    }
    
}
