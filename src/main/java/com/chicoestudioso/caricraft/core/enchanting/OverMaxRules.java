package com.chicoestudioso.caricraft.core.enchanting;

import java.util.Map;

/**
 * Encantamientos por encima del máximo normal, estilo Apotheosis, solo con el yunque: juntando dos iguales del mismo nivel
 * (dos libros, o el objeto y un libro, o dos objetos iguales) a partir del máximo normal, el nivel sube uno. Nunca sale del
 * Infusor ni de la mesa.
 *
 * <p>Tope por defecto según el máximo normal: II → IV, III → VII, IV → VIII, V → X (los de nivel único, como Reparación o
 * Toque de seda, no suben). El coste es fijo: {@code base} niveles para pasar del máximo al siguiente (Fortuna III → IV, 30)
 * y {@code step} más por cada nivel después (IV → V, 35; V → VI, 40…), sin el límite de «¡Demasiado caro!».
 */
public final class OverMaxRules {
    /** Nivel más alto que se puede ver con números romanos en Minecraft. */
    public static final int HARD_CAP = 10;

    private OverMaxRules() {
    }

    /** Tope por defecto según el máximo normal del encantamiento. */
    public static int defaultCap(int vanillaMax) {
        return switch (vanillaMax) {
            case 0, 1 -> Math.max(1, vanillaMax);
            case 2 -> 4;
            case 3 -> 7;
            case 4 -> 8;
            default -> Math.max(vanillaMax, Math.min(HARD_CAP, vanillaMax * 2));
        };
    }

    /**
     * Tope de un encantamiento: el de {@code overrides} si lo tiene (nunca por debajo del máximo normal ni por encima de
     * {@link #HARD_CAP}), o el de por defecto.
     */
    public static int cap(String id, int vanillaMax, Map<String, Integer> overrides) {
        Integer custom = overrides == null ? null : overrides.get(id);
        if (custom != null) {
            return Math.max(vanillaMax, Math.min(Math.max(HARD_CAP, vanillaMax), custom));
        }
        return defaultCap(vanillaMax);
    }

    /** Niveles de experiencia por subir de {@code from} a {@code from + 1}, estando {@code from} en el máximo normal o por encima. */
    public static int upgradeCost(int vanillaMax, int from, int base, int step) {
        return Math.max(1, base + Math.max(0, step) * Math.max(0, from - vanillaMax));
    }

    /**
     * Nivel que resulta de juntar {@code left} y {@code right} del mismo encantamiento:
     * iguales y por debajo del tope suben uno; distintos, el mayor. Nunca baja lo que ya tenía el objeto (Minecraft lo
     * recortaría al máximo normal) ni pasa del tope salvo que ya viniera así.
     */
    public static int merge(int left, int right, int cap) {
        if (left == right) {
            return left < cap ? left + 1 : left;
        }
        return Math.max(left, right);
    }

    /** Si al juntar esos niveles hace falta la regla de Caricraft (Minecraft recortaría o no dejaría subir). */
    public static boolean involved(int left, int right, int vanillaMax, int cap) {
        if (Math.max(left, right) > vanillaMax) {
            return true;
        }
        return left == right && left >= vanillaMax && left < cap;
    }

    /** Si al juntar esos niveles se pasa del máximo normal a uno más (y se cobra el coste fijo). */
    public static boolean isUpgrade(int left, int right, int vanillaMax, int cap) {
        return left == right && left >= vanillaMax && left < cap;
    }
}
