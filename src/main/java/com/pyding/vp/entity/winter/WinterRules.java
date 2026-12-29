package com.pyding.vp.entity.winter;

import java.time.LocalDate;

public final class WinterRules {
    public static final int WAVES = 10;
    public static final int BASE_CHALLENGE = 20;

    private WinterRules() {}

    public static boolean inSeason(LocalDate date) {
        int month = date.getMonthValue();
        return month == 12 || month == 1 || month == 2 && date.getDayOfMonth() <= 7;
    }

    public static int season(LocalDate date) {
        return date.getMonthValue() == 12 ? date.getYear() : date.getYear() - 1;
    }

    public static int waveSize(int wave) {
        return 6 + (Math.max(1, Math.min(WAVES, wave)) - 1) * 3;
    }

    public static boolean preferIce(int wave, int spawned, int icySpawned) {
        return preferIce(wave, waveSize(wave), spawned, icySpawned);
    }

    public static boolean preferIce(int wave, int size, int spawned, int icySpawned) {
        int half = (size + (wave % 4 == 2 ? 1 : 0)) / 2;
        return icySpawned < half && (icySpawned * 2 <= spawned || spawned - icySpawned >= size - half);
    }

    public static int challengeMaximum(int reduction, boolean percent) {
        if (!percent) return BASE_CHALLENGE - reduction;
        // Rounding down to 0 would make the challenge impossible to complete.
        return reduction >= 100 ? 0 : Math.max(1, (int)(BASE_CHALLENGE * (1 - reduction / 100F)));
    }
}
