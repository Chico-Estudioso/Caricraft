package com.chicoestudioso.caricraft.core.ranch;

/**
 * Cuentas del Recolector del rancho, sin Minecraft: cuánto tiempo ha estado parado un rancho, cuántas tiradas de botín le
 * tocan por ese tiempo y cuánta energía le toca al generador de rancho.
 *
 * <p>El ritmo es el de PastureLoot: tiradas por hora de juego y Pokémon (72.000 ticks), con un extra por amistad que crece
 * en línea recta de 0 a 255. Solo cuenta el tiempo de juego, que no avanza con el servidor apagado.
 */
public final class RanchMath {
    /** Ticks en una hora de juego (20 por segundo). */
    public static final long TICKS_PER_HOUR = 72_000;
    /** Tope de PastureLoot: una tirada por segundo. */
    public static final double MAX_PER_HOUR = 3600;
    public static final int MAX_FRIENDSHIP = 255;
    /** Tope de tiradas en una sola puesta al día por Pokémon, para que una configuración rara no congele el servidor. */
    public static final int MAX_ROLLS = 20_000;

    private RanchMath() {
    }

    /**
     * Tiradas por hora de un Pokémon: el ritmo base por el extra de amistad (1 + extra × amistad / 255) y por el ajuste de
     * Caricraft. Entre 0 y {@link #MAX_PER_HOUR}.
     */
    public static double ratePerHour(double base, int friendship, double maxBonus, double multiplier) {
        if (!(base > 0) || !(multiplier > 0)) {
            return 0;
        }
        int clamped = Math.max(0, Math.min(MAX_FRIENDSHIP, friendship));
        double rate = base * (1 + Math.max(0, maxBonus) * clamped / MAX_FRIENDSHIP) * multiplier;
        return Math.min(MAX_PER_HOUR, rate);
    }

    /**
     * Tiradas que tocan por {@code ticks} de ausencia: la parte entera de las esperadas, más una con la probabilidad de la
     * parte decimal ({@code random} entre 0 y 1). De media sale exactamente lo esperado.
     */
    public static int rolls(double perHour, long ticks, double random) {
        if (!(perHour > 0) || ticks <= 0) {
            return 0;
        }
        double expected = perHour * ticks / TICKS_PER_HOUR;
        if (expected >= MAX_ROLLS) {
            return MAX_ROLLS;
        }
        int whole = (int) Math.floor(expected);
        return whole + (random < expected - whole ? 1 : 0);
    }

    /** Ticks máximos que se acumulan (horas de juego de la configuración, como mínimo 0). */
    public static long maxTicks(double maxHours) {
        return maxHours > 0 ? (long) Math.min(Long.MAX_VALUE / 4, maxHours * TICKS_PER_HOUR) : 0;
    }

    /**
     * Tiempo parado desde la última vez que se vio el rancho funcionando: el hueco si pasa de {@code minGap} ticks (los
     * huecos cortos son el ritmo normal de las comprobaciones), si no 0.
     */
    public static long away(long lastSeen, long now, long minGap) {
        long gap = now - lastSeen;
        return gap > Math.max(0, minGap) ? gap : 0;
    }

    /** Suma tiempo pendiente sin pasar del tope. */
    public static long addPending(long pending, long add, long max) {
        if (max <= 0) {
            return 0;
        }
        long sum = Math.max(0, pending) + Math.max(0, add);
        return sum < 0 ? max : Math.min(max, sum);
    }

    /** Energía que le toca al generador por {@code ticks} parado a {@code perTick}, sin pasar de lo que le cabe. */
    public static long energy(long perTick, long ticks, long space) {
        if (perTick <= 0 || ticks <= 0 || space <= 0) {
            return 0;
        }
        if (perTick > space / ticks) {
            return space;
        }
        return Math.min(space, perTick * ticks);
    }

    /** Porcentaje de huecos ocupados (0 a 100, hacia abajo salvo si está del todo lleno). */
    public static int fillPercent(int used, int size) {
        if (size <= 0) {
            return 0;
        }
        int clamped = Math.max(0, Math.min(size, used));
        return clamped == size ? 100 : clamped * 100 / size;
    }
}
