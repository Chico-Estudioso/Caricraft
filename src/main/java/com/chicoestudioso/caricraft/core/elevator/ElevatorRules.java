package com.chicoestudioso.caricraft.core.elevator;

import java.util.function.IntPredicate;

/**
 * Reglas del ascensor (Java puro, con tests): a qué altura lleva un ascensor al saltar (sube) o al agacharse (baja).
 * <p>
 * Desde el ascensor en {@code fromY} se busca en la misma columna, en la dirección pedida y hasta {@code range} bloques, el
 * primer ascensor del <b>mismo color</b> con <b>dos bloques libres encima</b> (donde cabe el jugador). Los que no tienen
 * sitio se saltan y se sigue buscando; los bloques que haya en medio (suelos, techos) no importan.
 */
public final class ElevatorRules {
    /** Alcance mínimo y máximo que acepta la configuración. */
    public static final int MIN_RANGE = 2;
    public static final int MAX_RANGE = 256;
    /** Valor de {@link #target} cuando no hay a dónde ir. */
    public static final int NONE = Integer.MIN_VALUE;

    private ElevatorRules() {
    }

    public static int clampRange(int range) {
        return Math.max(MIN_RANGE, Math.min(MAX_RANGE, range));
    }

    /**
     * Altura del ascensor de destino, o {@link #NONE}.
     *
     * @param fromY      altura del ascensor en el que está el jugador
     * @param up         {@code true} al saltar (buscar hacia arriba), {@code false} al agacharse
     * @param range      bloques como mucho entre los dos ascensores
     * @param minY       altura mínima del mundo (incluida)
     * @param maxY       altura máxima del mundo (excluida)
     * @param sameColor  si en esa altura hay un ascensor del mismo color
     * @param roomAbove  si en esa altura hay dos bloques libres encima del ascensor
     */
    public static int target(int fromY, boolean up, int range, int minY, int maxY, IntPredicate sameColor, IntPredicate roomAbove) {
        int step = up ? 1 : -1;
        int limit = clampRange(range);
        for (int d = 1; d <= limit; d++) {
            int y = fromY + step * d;
            if (y < minY || y >= maxY) {
                break;
            }
            if (sameColor.test(y) && roomAbove.test(y)) {
                return y;
            }
        }
        return NONE;
    }

    /**
     * Si un jugador con los pies en {@code feetY} está «encima» del ascensor cuya cara de arriba está en {@code topY}: de pie
     * sobre él o subiendo en el salto (hasta {@code tolerance} bloques por encima).
     */
    public static boolean standingOn(double feetY, int topY, double tolerance) {
        double above = feetY - topY;
        return above >= -0.05 && above <= tolerance;
    }
}
