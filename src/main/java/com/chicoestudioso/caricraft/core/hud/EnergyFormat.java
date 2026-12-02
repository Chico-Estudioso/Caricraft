package com.chicoestudioso.caricraft.core.hud;

/** Formato corto de cantidades de energía para el HUD: 950, 4,1k, 512k, 1,5M… */
public final class EnergyFormat {
    private static final String[] UNITS = {"", "k", "M", "G", "T", "P", "E"};

    private EnergyFormat() {
    }

    /**
     * Cantidad corta con el separador decimal indicado. Por debajo de 1.000 sale tal cual; después, con una cifra decimal
     * hasta 10 y sin decimales desde ahí, siempre redondeando hacia abajo (para no enseñar "10k" con 9.999).
     */
    public static String compact(long value, char decimal) {
        if (value == Long.MIN_VALUE) {
            return "-" + compact(Long.MAX_VALUE, decimal);
        }
        if (value < 0) {
            return "-" + compact(-value, decimal);
        }
        if (value < 1000) {
            return Long.toString(value);
        }
        int unit = 0;
        long scale = 1;
        while (unit < UNITS.length - 1 && value / scale >= 1000) {
            scale *= 1000;
            unit++;
        }
        long whole = value / scale;
        if (whole < 10) {
            long tenth = (value % scale) / (scale / 10);
            return tenth == 0 ? whole + UNITS[unit] : whole + String.valueOf(decimal) + tenth + UNITS[unit];
        }
        return whole + UNITS[unit];
    }

    /** Con signo delante siempre (+12, -3, 0), para lo que entra o sale por tick. */
    public static String signed(long value, char decimal) {
        return value > 0 ? "+" + compact(value, decimal) : compact(value, decimal);
    }

    /** Porcentaje entero (0-100) de {@code amount} sobre {@code capacity}; 0 si no hay capacidad. */
    public static int percent(long amount, long capacity) {
        if (capacity <= 0 || amount <= 0) {
            return 0;
        }
        if (amount >= capacity) {
            return 100;
        }
        return (int) Math.min(99, Math.max(0, (long) Math.floor(amount * 100.0 / capacity)));
    }
}
