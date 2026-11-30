package com.chicoestudioso.caricraft.core.inventory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Orden de un inventario: junta los montones iguales hasta su tope, los ordena y los reparte desde el primer hueco.
 * No sabe nada de Minecraft: el servidor le pasa una descripción de cada montón y aplica el resultado.
 */
public final class InventorySort {
    private InventorySort() {
    }

    /**
     * Un montón de un hueco.
     *
     * @param group    los montones con el mismo grupo son el mismo objeto con los mismos componentes (se juntan)
     * @param sortKey  orden en el que se colocan los grupos
     * @param count    cantidad
     * @param maxStack tope de una pila de ese objeto en ese inventario
     */
    public record Stack(String group, String sortKey, int count, int maxStack) {
        public Stack {
            maxStack = Math.max(1, maxStack);
            count = Math.max(0, count);
        }
    }

    /**
     * Lo que va en un hueco: copia del montón {@code source} con {@code count} unidades, o vacío si {@code source} es -1.
     */
    public record Placement(int source, int count) {
        public static final Placement EMPTY = new Placement(-1, 0);

        public boolean empty() {
            return source < 0 || count <= 0;
        }
    }

    /**
     * Reparto ordenado para {@code slots} huecos.
     *
     * @param stacks lo que hay en cada hueco (los vacíos con cantidad 0 o {@code null})
     * @return un {@link Placement} por hueco, o {@code null} si no cabe (montones de más del tope que al separarse no caben)
     */
    public static List<Placement> plan(List<Stack> stacks, int slots) {
        Map<String, int[]> groups = new LinkedHashMap<>(); // grupo → {primer montón, total, tope}
        Map<String, String> keys = new LinkedHashMap<>();
        for (int i = 0; i < stacks.size(); i++) {
            Stack stack = stacks.get(i);
            if (stack == null || stack.count() <= 0) {
                continue;
            }
            int index = i;
            int[] group = groups.computeIfAbsent(stack.group(), g -> new int[]{index, 0, stack.maxStack()});
            group[1] += stack.count();
            group[2] = Math.min(group[2], stack.maxStack());
            keys.putIfAbsent(stack.group(), stack.sortKey());
        }
        List<String> order = new ArrayList<>(groups.keySet());
        order.sort(Comparator.comparing((String g) -> keys.get(g)).thenComparing(g -> g));
        List<Placement> result = new ArrayList<>(slots);
        for (String g : order) {
            int[] group = groups.get(g);
            int left = group[1];
            while (left > 0) {
                int take = Math.min(left, group[2]);
                result.add(new Placement(group[0], take));
                left -= take;
            }
        }
        if (result.size() > slots) {
            return null;
        }
        while (result.size() < slots) {
            result.add(Placement.EMPTY);
        }
        return result;
    }
}
