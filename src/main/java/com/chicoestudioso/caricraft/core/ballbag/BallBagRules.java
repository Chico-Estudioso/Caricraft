package com.chicoestudioso.caricraft.core.ballbag;

/**
 * Reglas de la ventana de la mochila de Poké Balls, que funciona como un cofre: cuántas bolas salen con cada clic, cuántas
 * páginas hay y cómo se escribe la cantidad encima de cada hueco. Java puro.
 */
public final class BallBagRules {
    /** Lo que se saca de un tipo con cada clic. */
    public enum Take {
        /** Clic izquierdo, Mayús + clic, tecla numérica o Ctrl + Q: un montón entero (64 Poké Balls) o lo que quede. */
        STACK,
        /** Clic derecho: medio montón (32), redondeando hacia arriba. */
        HALF,
        /** Q: una sola. */
        ONE
    }

    private static final char[] UNITS = {'k', 'M', 'G', 'T', 'P', 'E'};

    private BallBagRules() {
    }

    /** Cuántas bolas salen de un tipo con {@code stored} guardadas y montones de {@code maxStackSize}. */
    public static int amount(Take take, long stored, int maxStackSize) {
        if (take == null || stored <= 0 || maxStackSize <= 0) {
            return 0;
        }
        int stack = (int) Math.min(stored, maxStackSize);
        return switch (take) {
            case STACK -> stack;
            case HALF -> (stack + 1) / 2;
            case ONE -> 1;
        };
    }

    /** Páginas que hacen falta para {@code types} tipos con {@code perPage} huecos por página (al menos una). */
    public static int pages(int types, int perPage) {
        if (types <= 0 || perPage <= 0) {
            return 1;
        }
        return (types + perPage - 1) / perPage;
    }

    /** La página dentro de las que hay. */
    public static int clampPage(int page, int types, int perPage) {
        return Math.max(0, Math.min(page, pages(types, perPage) - 1));
    }

    /**
     * La cantidad abreviada para pintarla encima del hueco, en 4 caracteres como mucho: 999, 1,2k, 12k, 345k, 1,2M…
     * Redondea hacia abajo, para no enseñar nunca más de las que hay.
     */
    public static String shortCount(long count, char decimalSeparator) {
        if (count < 1000) {
            return Long.toString(Math.max(0, count));
        }
        long value = count;
        int unit = -1;
        long scaled = count;
        while (scaled >= 1000 && unit < UNITS.length - 1) {
            value = scaled;
            scaled /= 1000;
            unit++;
        }
        if (scaled < 10) {
            long tenths = (value / 100) % 10;
            return tenths == 0 ? scaled + "" + UNITS[unit] : scaled + "" + decimalSeparator + tenths + UNITS[unit];
        }
        return scaled + "" + UNITS[unit];
    }
}
