package com.chicoestudioso.caricraft.core.xp;

/**
 * Cuentas de experiencia de Minecraft (las mismas que el juego): puntos que hacen falta para pasar de un nivel al siguiente
 * y puntos totales de cada nivel.
 */
public final class XpMath {
    /** Nivel más alto que se tiene en cuenta (más allá, los puntos no caben en un {@code int}). */
    public static final int MAX_LEVEL = 21_000;

    private XpMath() {
    }

    /** Puntos para pasar del nivel {@code level} al siguiente. */
    public static long neededForNext(int level) {
        if (level >= 30) {
            return 112 + (level - 30) * 9L;
        }
        if (level >= 15) {
            return 37 + (level - 15) * 5L;
        }
        return 7 + level * 2L;
    }

    /** Puntos totales al empezar el nivel {@code level}. */
    public static long pointsForLevel(int level) {
        long l = Math.max(0, Math.min(MAX_LEVEL, level));
        if (l <= 16) {
            return l * l + 6 * l;
        }
        if (l <= 31) {
            return (5 * l * l - 81 * l + 720) / 2;
        }
        return (9 * l * l - 325 * l + 4440) / 2;
    }

    /** Nivel que se tiene con {@code points} puntos totales. */
    public static int levelOf(long points) {
        int lo = 0;
        int hi = MAX_LEVEL;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (pointsForLevel(mid) <= points) {
                lo = mid;
            } else {
                hi = mid - 1;
            }
        }
        return lo;
    }

    /** Puntos totales de un jugador con ese nivel y esa barra (0 a 1). */
    public static long total(int level, float progress) {
        long needed = neededForNext(Math.max(0, level));
        long inLevel = Math.max(0, Math.min(needed - 1, Math.round(progress * needed)));
        return pointsForLevel(level) + inLevel;
    }
}
