package com.chicoestudioso.caricraft.core.gadget;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Energía, topes y cuentas de materiales de los gadgets (Java puro, con tests). */
public final class GadgetRules {
    /** Energía que cabe en un gadget. */
    public static final long CAPACITY = 500_000;
    /** Lo que entra o sale de un gadget por tick (cargadores, Gigaconstructor, portabaterías). */
    public static final long TRANSFER = 16_384;
    /** Alcance de los gadgets en bloques (como en Building Gadgets): actúan sobre el bloque al que se mira hasta esa distancia. */
    public static final int RANGE = 32;
    /** Energía que guarda el Gigaconstructor de cada jugador (entre el hueco de descargar y el de cargar). */
    public static final long GIGA_BUFFER = 2_000_000;

    private GadgetRules() {
    }

    /** Energía por bloque de cada gadget. Copiar cuesta poco (solo lee); pegar, como construir. */
    public static long costPerBlock(GadgetKind kind, GadgetMode mode) {
        return switch (kind) {
            case BUILDING -> 100;
            case EXCHANGING -> 150;
            case DESTRUCTION -> 75;
            case COPY_PASTE -> mode == GadgetMode.COPY ? 5 : 100;
        };
    }

    /** Coste de una acción de {@code blocks} bloques. */
    public static long cost(GadgetKind kind, GadgetMode mode, int blocks) {
        return costPerBlock(kind, mode) * Math.max(0, blocks);
    }

    /** Cuántos bloques da para hacer la energía que hay (para recortar una acción si no llega). */
    public static int affordable(GadgetKind kind, GadgetMode mode, long energy) {
        long per = costPerBlock(kind, mode);
        return per <= 0 ? Integer.MAX_VALUE : (int) Math.min(Integer.MAX_VALUE, energy / per);
    }

    /**
     * Lo que falta para pegar una plantilla: por cada objeto, lo que hace falta menos lo que hay. Solo salen los que faltan.
     *
     * @param needed objeto → cuántos pide la plantilla
     * @param have   objeto → cuántos hay en el inventario
     */
    public static Map<String, Integer> missing(Map<String, Integer> needed, Map<String, Integer> have) {
        Map<String, Integer> out = new LinkedHashMap<>();
        needed.forEach((item, count) -> {
            int lack = count - have.getOrDefault(item, 0);
            if (lack > 0) {
                out.put(item, lack);
            }
        });
        return out;
    }

    /** Lista de materiales de una plantilla: suma los objetos de cada bloque (los que no tienen objeto no cuentan). */
    public static Map<String, Integer> materials(Template template) {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (Template.Block b : template.blocks()) {
            String item = template.items().get(b.palette());
            int count = template.itemCounts().get(b.palette());
            if (item != null && !item.isEmpty() && count > 0) {
                out.merge(item, count, Integer::sum);
            }
        }
        return out;
    }

    /**
     * Gira una posición de la plantilla {@code quarters} cuartos de vuelta en el sentido de las agujas del reloj (vista desde
     * arriba), dentro de su caja de {@code width}×{@code depth}. Así la plantilla girada sigue empezando en (0, 0).
     */
    public static int[] rotate(int x, int z, int width, int depth, int quarters) {
        return switch (Math.floorMod(quarters, 4)) {
            case 1 -> new int[]{depth - 1 - z, x};
            case 2 -> new int[]{width - 1 - x, depth - 1 - z};
            case 3 -> new int[]{z, width - 1 - x};
            default -> new int[]{x, z};
        };
    }

    /** Las dos esquinas de la zona a copiar, como mínimo y máximo, y si caben en el tope. */
    public static boolean copyFits(List<int[]> corners, int maxSide) {
        if (corners.size() < 2) {
            return false;
        }
        int[] a = corners.get(0);
        int[] b = corners.get(1);
        for (int i = 0; i < 3; i++) {
            if (Math.abs(a[i] - b[i]) + 1 > maxSide) {
                return false;
            }
        }
        return true;
    }
}
