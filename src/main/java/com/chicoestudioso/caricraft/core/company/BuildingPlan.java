package com.chicoestudioso.caricraft.core.company;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Reglas del planificador de construcciones de la aldea: la lista de requisitos con lo que hay de cada cosa y el
 * <b>máximo</b> de la capacidad por tamaño.
 *
 * <p>Algunas construcciones tienen un máximo de lo que cuentan (tierra de cultivo, árboles de bonguri, rediles) que
 * crece al ampliarlas ({@link BuildingType#capacityCap(int)}). Lo que pasa del máximo no cuenta: el vecino solo trabaja
 * en lo más cercano al centro. Para saber hasta dónde, el servidor cuenta los bloques del grupo por <b>anillos</b>
 * (distancia en cuadrado al centro: 0 es la columna del centro, 1 las 8 de alrededor…) y se queda con los anillos que
 * caben enteros ({@link #reach(int[], int)}).
 */
public final class BuildingPlan {
    /** Sin límite de alcance: toda la zona de la construcción. */
    public static final int WHOLE = -1;

    private BuildingPlan() {
    }

    /** Una fila de la lista de requisitos. */
    public record Need(String group, int have, int need) {
        public boolean ok() {
            return have >= need;
        }
    }

    /**
     * Hasta dónde llega el trabajo con el máximo.
     *
     * @param ring    último anillo que cuenta (el radio entero si no hay máximo o no se pasa)
     * @param counted lo que cuenta (como mucho el máximo)
     * @param total   todo lo que hay en la zona
     * @param cap     el máximo ({@code -1} si no tiene)
     */
    public record Reach(int ring, int counted, int total, int cap) {
        /** Si hay más de lo que cabe y una parte se queda fuera. */
        public boolean limited() {
            return cap >= 0 && total > cap;
        }

        /** Lo que sobra (no cuenta hasta ampliar). */
        public int excess() {
            return total - counted;
        }
    }

    /** Lo que pide, en su orden, con lo que hay de cada cosa. */
    public static List<Need> needs(BuildingType type, Map<String, Integer> counts) {
        List<Need> rows = new ArrayList<>();
        type.needs().forEach((group, need) -> rows.add(new Need(group, counts.getOrDefault(group, 0), need)));
        return rows;
    }

    /** Si cumple todo lo que pide. */
    public static boolean ready(BuildingType type, Map<String, Integer> counts) {
        return type.missing(counts).isEmpty();
    }

    /**
     * Grupos que enseña el planificador, en orden: lo que pide y, si no está ya, el de la capacidad. El índice de cada
     * grupo en esta lista es el que lleva cada bloque resaltado (cliente y servidor la calculan igual).
     */
    public static List<String> groups(BuildingType type) {
        Set<String> groups = new LinkedHashSet<>(type.needs().keySet());
        groups.add(type.capacityGroup());
        return List.copyOf(groups);
    }

    /** Anillo de una posición respecto al centro: la mayor de las distancias en X y Z. */
    public static int ring(int dx, int dz) {
        return Math.max(Math.abs(dx), Math.abs(dz));
    }

    /**
     * Con cuántos bloques del grupo hay en cada anillo ({@code perRing[0]} el centro…), los anillos que caben enteros en
     * el máximo. Sin máximo ({@code cap < 0}) o si cabe todo, cuenta toda la zona.
     */
    public static Reach reach(int[] perRing, int cap) {
        int total = 0;
        for (int count : perRing) {
            total += Math.max(0, count);
        }
        int last = Math.max(0, perRing.length - 1);
        if (cap < 0 || total <= cap) {
            return new Reach(last, total, total, cap);
        }
        int counted = 0;
        int ring = -1;
        for (int i = 0; i < perRing.length; i++) {
            int next = counted + Math.max(0, perRing[i]);
            if (next > cap) {
                break;
            }
            counted = next;
            ring = i;
        }
        return new Reach(Math.max(0, ring), counted, total, cap);
    }

    /**
     * Cuánto más allá del último anillo llega el trabajo: los bonguris cuelgan alrededor del tronco (que es lo que se
     * cuenta), así que el bongurero llega 2 bloques más; el resto, nada.
     */
    public static int canopy(String group) {
        return "apricorn_tree".equals(group) ? 2 : 0;
    }

    /**
     * Alcance de trabajo que se guarda en la construcción: {@link #WHOLE} si no hay máximo o no se pasa; si no, el último
     * anillo que cuenta más el margen de su grupo (sin pasar del radio).
     */
    public static int workReach(BuildingType type, int radius, Reach reach) {
        if (!reach.limited()) {
            return WHOLE;
        }
        return Math.min(radius, reach.ring() + canopy(type.capacityGroup()));
    }

    /**
     * Rumbo de un punto visto desde otro, en 8 direcciones ({@code n}, {@code ne}, {@code e}… o {@code here} si está
     * encima): norte es Z negativa, como en Minecraft.
     */
    public static String direction(int dx, int dz) {
        if (dx == 0 && dz == 0) {
            return "here";
        }
        double angle = Math.toDegrees(Math.atan2(dx, -dz)); // 0 = norte, 90 = este
        int sector = (int) Math.floorMod(Math.round(angle / 45.0), 8);
        return new String[]{"n", "ne", "e", "se", "s", "sw", "w", "nw"}[sector];
    }
}
