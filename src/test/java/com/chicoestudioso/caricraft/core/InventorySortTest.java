package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.inventory.InventorySort;
import com.chicoestudioso.caricraft.core.inventory.InventorySort.Placement;
import com.chicoestudioso.caricraft.core.inventory.InventorySort.Stack;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ordenar inventario: juntar montones, ordenar y no perder ni inventar nada. */
class InventorySortTest {
    private static Stack s(String item, int count) {
        return new Stack(item, item, count, item.equals("espada") ? 1 : 64);
    }

    @Test
    void mergesSortsAndPacksFromTheFirstSlot() {
        List<Stack> slots = Arrays.asList(s("tierra", 10), null, s("piedra", 40), s("tierra", 60), new Stack("x", "x", 0, 64),
                s("espada", 1), s("piedra", 40), s("espada", 1));
        List<Placement> plan = InventorySort.plan(slots, slots.size());
        // espada, espada, piedra 64 + 16, tierra 64 + 6, y huecos vacíos al final
        assertEquals(List.of(new Placement(5, 1), new Placement(5, 1), new Placement(2, 64), new Placement(2, 16),
                new Placement(0, 64), new Placement(0, 6), Placement.EMPTY, Placement.EMPTY), plan);
        // No se pierde ni se inventa nada.
        assertEquals(total(slots), plan.stream().mapToInt(Placement::count).sum());
    }

    @Test
    void sameItemWithDifferentComponentsStaysApart() {
        List<Stack> slots = List.of(new Stack("libro#afilado", "libro", 1, 1), new Stack("libro#seda", "libro", 1, 1),
                new Stack("libro#afilado", "libro", 1, 1));
        List<Placement> plan = InventorySort.plan(slots, 3);
        assertEquals(List.of(new Placement(0, 1), new Placement(0, 1), new Placement(1, 1)), plan);
    }

    @Test
    void refusesWhenOversizedStacksWouldNotFit() {
        // Un mod puede dejar 100 en un hueco con tope 64: al separarlo harían falta dos huecos.
        List<Stack> full = new ArrayList<>(List.of(new Stack("a", "a", 100, 64), s("b", 1)));
        assertNull(InventorySort.plan(full, 2));
        assertTrue(InventorySort.plan(full, 3) != null);
        assertEquals(List.of(Placement.EMPTY, Placement.EMPTY), InventorySort.plan(List.of(), 2));
    }

    private static int total(List<Stack> stacks) {
        return stacks.stream().filter(java.util.Objects::nonNull).mapToInt(Stack::count).sum();
    }
}
