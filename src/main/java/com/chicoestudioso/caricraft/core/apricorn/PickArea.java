package com.chicoestudioso.caricraft.core.apricorn;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Zona del Recogebonguris: los bloques hasta {@link #RADIUS} de distancia en cada eje alrededor del que se toca, del más
 * cercano al más lejano. El servidor (al recoger) y el cliente (al marcar los que va a recoger) recorren la misma lista,
 * así que los dos eligen los mismos bonguris.
 */
public final class PickArea {
    /** Bloques a la redonda, en cada eje (un cubo de 13 × 13 × 13). */
    public static final int RADIUS = 6;
    /** Bonguris como mucho por clic. */
    public static final int MAX_PER_USE = 64;
    /** Usos de la herramienta: un bonguri recogido gasta uno. */
    public static final int DURABILITY = 512;
    /** Espera entre dos recogidas de zona, en ticks. */
    public static final int COOLDOWN_TICKS = 10;

    private static final List<int[]> OFFSETS = build(RADIUS);

    private PickArea() {
    }

    /** Desplazamientos {dx, dy, dz} de la zona, del centro hacia fuera. No se modifica. */
    public static List<int[]> offsets() {
        return OFFSETS;
    }

    /** Cuántos puede recoger de una vez con {@code remaining} usos: en creativo no se gasta. */
    public static int limit(int remaining, boolean creative) {
        return creative ? MAX_PER_USE : Math.max(0, Math.min(MAX_PER_USE, remaining));
    }

    static List<int[]> build(int radius) {
        List<int[]> out = new ArrayList<>((2 * radius + 1) * (2 * radius + 1) * (2 * radius + 1));
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = -radius; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    out.add(new int[] {dx, dy, dz});
                }
            }
        }
        // Del más cercano al más lejano; a igual distancia, primero los de arriba (los bonguris cuelgan de la copa).
        out.sort(Comparator.<int[]>comparingInt(PickArea::distanceSq).thenComparingInt(o -> -o[1])
                .thenComparingInt(o -> o[0]).thenComparingInt(o -> o[2]));
        return List.copyOf(out);
    }

    static int distanceSq(int[] o) {
        return o[0] * o[0] + o[1] * o[1] + o[2] * o[2];
    }
}
