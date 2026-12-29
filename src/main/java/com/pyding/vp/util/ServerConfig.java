package com.pyding.vp.util;

import com.pyding.vp.capability.VestigeCap;
import net.minecraftforge.common.ForgeConfigSpec;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class ServerConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.BooleanValue winterEvent = BUILDER.define("winterEvent", false);
    public static final ForgeConfigSpec.DoubleValue winterSnowmanSpawnChance = BUILDER.defineInRange("winterSnowmanSpawnChance", 2.0 / 3.0, 0.0, 1.0);

    public static final ForgeConfigSpec.BooleanValue firstPlayer = BUILDER.comment("Legacy, now stored per world. Read once for worlds created before the change.").define("firstPlayer", false);
    public static final ForgeConfigSpec.BooleanValue usedBook = BUILDER.comment("Legacy, now stored per world. Read once for worlds created before the change.").define("usedBook", false);

    public static final ForgeConfigSpec.ConfigValue<List<Integer>> reduceChallenges = BUILDER
            .comment("Those are numbers for each Challenge to reduce their maximum")
            .define("reduceChallenges", getReduceList());

    public static final ForgeConfigSpec.BooleanValue reduceChallengesPercent = BUILDER
            .comment("If true, numbers above for reducing Challenges maximum number will count as Percent from maximum")
            .define("reduceChallengesPercent", false);

    public static final ForgeConfigSpec.BooleanValue vanillaChallenges = BUILDER
            .comment("If true, Challenges count only elements of vanilla Minecraft, content of other mods is ignored.")
            .define("vanillaChallenges", false);

    public static final ForgeConfigSpec.DoubleValue maxPower = BUILDER
            .comment("Maximum power of Vestiges.")
            .defineInRange("maxPower", 100d, 1d, 2100000000d);

    public static final ForgeConfigSpec.ConfigValue<List<Integer>> powerScales = BUILDER
            .comment("Each Vestige Power Scale in percents.")
            .define("powerScales",getSacleList());

    public static final ForgeConfigSpec.DoubleValue powerBoost = BUILDER
            .comment("Power Scale increase by completing new challenges.")
            .defineInRange("powerBoost", 5d, 1d, 2100000000d);

    // --- Cruel Mode ---
    public static final ForgeConfigSpec.BooleanValue cruelMode = BUILDER
            .comment("Enables Cruel mode: all bosses will have x4 hp, x2 damage, 100 armor, Shields and Over Shield, Healing, damage absorption 90%")
            .define("cruelMode", false);

    public static final ForgeConfigSpec.IntValue extraCruelPreset = BUILDER.defineInRange("extraCruelPreset", -1, -1, 1);

    public static double nightmareTransformChance() {
        int preset = extraCruelPreset.get();
        boolean extra = preset == 1 || preset == -1 && armorCruel.get() == 120
                && Double.compare(absorbCruel.get(), 0.1d) == 0
                && Double.compare(bossHP.get(), 3.0d) == 0
                && Double.compare(bossAttack.get(), 6.0d) == 0;
        return extra ? 0.10d : 0.05d;
    }

    public static final ForgeConfigSpec.DoubleValue cruelIceFreezeChance = BUILDER.defineInRange("cruelIceFreezeChance", 0.1d, 0d, 1d);
    public static final ForgeConfigSpec.ConfigValue<String> cruelFreezingMobKeywords = BUILDER.define("cruelFreezingMobKeywords", "stray,ice,frost,snow,frozen,freezing,glacial,glacier,blizzard,icicle,winter,cold");

    public static String cruelIceFreezeChancePercent() {
        return BigDecimal.valueOf(cruelIceFreezeChance.get()).movePointRight(2).stripTrailingZeros().toPlainString();
    }

    public static final ForgeConfigSpec.DoubleValue bossHP = BUILDER
            .comment("Cruel mode Hp scale")
            .defineInRange("bossHP", 1.5d, 1d, 2100000000d);

    public static final ForgeConfigSpec.DoubleValue bossAttack = BUILDER
            .comment("Cruel mode attack scale")
            .defineInRange("bossAttack", 3d, 1d, 2100000000d);

    public static final ForgeConfigSpec.IntValue armorCruel = BUILDER
            .comment("Cruel mode armor and armor toughness")
            .defineInRange("armorCruel", 60, 1, 2100000000);

    public static final ForgeConfigSpec.DoubleValue damageCruel = BUILDER
            .comment("Cruel mode damage percent from maximum hp when starving, drowning. Set 0 to disable.")
            .defineInRange("damageCruel", 0.15d, 0d, 2100000000d);

    public static final ForgeConfigSpec.DoubleValue absorbCruel = BUILDER
            .comment("Cruel mode DPS cap from max health %, 0.1 is 10%")
            .defineInRange("absorbCruel", 0.4d, 0d, (double) Integer.MAX_VALUE);

    public static final ForgeConfigSpec.DoubleValue shieldCruel = BUILDER
            .comment("Cruel mode Shield from hp percent 1 is 100%")
            .defineInRange("shieldCruel", 0.75d, 0.1d, 2100000000d);

    public static final ForgeConfigSpec.DoubleValue overShieldCruel = BUILDER
            .comment("Cruel mode Over Shield from hp percent")
            .defineInRange("overShieldCruel", 0.25d, 0.1d, 2100000000d);

    public static final ForgeConfigSpec.DoubleValue healPercent = BUILDER
            .comment("Cruel mode Heal percent from max hp")
            .defineInRange("healPercent", 0.005d, 0d, 2100000000d);

    public static final ForgeConfigSpec.DoubleValue expMultiplier = BUILDER
            .comment("Exp base multiplier from bosses in Cruel mode")
            .defineInRange("expMultiplier", 10d, 1d, 2100000000d);

    public static final ForgeConfigSpec.DoubleValue empoweredChance = BUILDER
            .comment("Chance to spawn Empowered mob in Hardcore mode")
            .defineInRange("empoweredChance", 0.01d, 0d, 2100000000d);

    public static final ForgeConfigSpec.DoubleValue healthBoost = BUILDER
            .comment("Health Boost for all monsters in Cruel Mode. Leave at 1.0 to disable.")
            .defineInRange("healthBoost", 2.0d, 0d, 2100000000d);

    public static final ForgeConfigSpec.DoubleValue cruelItemChance = BUILDER
            .comment("Base chance for Cruel Mode exclusive item to drop, like Orb of Chaos or Mirror.")
            .defineInRange("cruelItemChance", 0.001d, 0.0001d, 1d);

    public static final ForgeConfigSpec.DoubleValue rareItemChance = BUILDER.defineInRange("rareItemChance", 0.025d, 0.0001d, 1d);

    public static final ForgeConfigSpec.BooleanValue leaderboard = BUILDER.define("leaderboard", false);

    public static List<Integer> getReduceList(){
        List<Integer> reduceList = new ArrayList<>();
        for (int i = 0; i < VestigeCap.totalVestiges; i++)
            reduceList.add(0);
        return reduceList;
    }

    public static List<Integer> getSacleList(){
        List<Integer> scaleList = new ArrayList<>();
        for(int i = 0; i < VestigeCap.totalVestiges; i++)
            scaleList.add(30);
        return scaleList;
    }

    public static int getChallengeReduceByNumber(int number) {
        List<Integer> values = reduceChallenges.get();
        return number > 0 && number <= values.size() ? values.get(number - 1) : 0;
    }

    public static int powerScale(int number) {
        List<Integer> values = powerScales.get();
        return number >= 0 && number < values.size() ? values.get(number) : 30;
    }



    public static final ForgeConfigSpec SPEC = BUILDER.build();
}
