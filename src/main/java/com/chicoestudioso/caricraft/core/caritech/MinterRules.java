package com.chicoestudioso.caricraft.core.caritech;

/**
 * Acuñadora de Caritech: convierte mucha energía en Carins poco a poco. Acuña siempre que tenga energía, pero lo acuñado
 * solo se recoge <b>de noche</b>; si no se recoge, se acumula hasta un tope. La luna cambia el rendimiento: llena ×1,5,
 * nueva ×0,5. Java puro para poder probarlo.
 */
public final class MinterRules {
    /** Ticks de un día de Minecraft. */
    public static final long DAY_TICKS = 24_000L;

    private MinterRules() {
    }

    /** Si es de noche (de 13.000 a 23.000 ticks del día), cuando se puede recoger. */
    public static boolean night(long dayTime) {
        long t = Math.floorMod(dayTime, DAY_TICKS);
        return t >= 13_000 && t < 23_000;
    }

    /** Rendimiento por la fase de la luna (0 = llena, 4 = nueva). */
    public static double moonFactor(int moonPhase) {
        return switch (Math.floorMod(moonPhase, 8)) {
            case 0 -> 1.5;
            case 4 -> 0.5;
            default -> 1.0;
        };
    }

    /**
     * Carins que caben como mucho dentro: lo que acuña en {@code maxDays} días con energía constante a {@code rate} E/t,
     * con la luna normal.
     */
    public static long cap(long rate, long energyPerCarin, int maxDays) {
        if (energyPerCarin <= 0) {
            return 0;
        }
        return Math.max(1, rate * DAY_TICKS * Math.max(1, maxDays) / energyPerCarin);
    }

    /** Día de Minecraft (para el tope diario): cambia al amanecer de cada día, como lo ve el jugador. */
    public static long day(long dayTime) {
        return Math.floorDiv(dayTime, DAY_TICKS);
    }

    /**
     * Carins que aún puede acuñar hoy con un tope de {@code dailyCap} al día (0 = sin tope) si hoy ya lleva
     * {@code mintedToday}.
     */
    public static long dailyRoom(int dailyCap, long mintedToday) {
        if (dailyCap <= 0) {
            return Long.MAX_VALUE;
        }
        return Math.max(0, dailyCap - mintedToday);
    }

    /**
     * Un tick de acuñado. {@code progress} es la energía ya metida para el siguiente Carin (con la luna aplicada).
     *
     * @return {nuevo progreso, Carins acuñados en este tick}
     */
    public static long[] mint(long progress, long energyUsed, double moon, long energyPerCarin) {
        if (energyPerCarin <= 0 || energyUsed <= 0) {
            return new long[]{progress, 0};
        }
        long total = progress + Math.round(energyUsed * moon);
        return new long[]{total % energyPerCarin, total / energyPerCarin};
    }
}
