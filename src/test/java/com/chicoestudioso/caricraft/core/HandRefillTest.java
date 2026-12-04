package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.inventory.HandRefill;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Relleno de la mano: cuándo se rellena y de qué hueco sale. */
class HandRefillTest {
    @Test
    void onlyWhenTheLastOneIsUsedUpOutsideCreative() {
        assertTrue(HandRefill.shouldRefill(true, false, true, true));
        assertFalse(HandRefill.shouldRefill(false, false, true, true), "apagado por el servidor o el jugador");
        assertFalse(HandRefill.shouldRefill(true, true, true, true), "en creativo no se gasta nada");
        assertFalse(HandRefill.shouldRefill(true, false, false, true), "la mano ya estaba vacía");
        assertFalse(HandRefill.shouldRefill(true, false, true, false), "aún queda algo en la mano");
    }

    @Test
    void takesFromTheBackpackBeforeTheHotbar() {
        Set<Integer> stone = Set.of(2, 20, 31);
        assertEquals(20, HandRefill.source(0, stone::contains), "primero la mochila, sin tocar la barra rápida");
        assertEquals(2, HandRefill.source(0, Set.of(2, 5)::contains), "sin nada en la mochila, otro hueco de la barra");
    }

    @Test
    void neverItsOwnSlotAndNothingIfThereIsNoMore() {
        assertEquals(-1, HandRefill.source(4, Set.of(4)::contains));
        assertEquals(-1, HandRefill.source(0, slot -> false));
        assertEquals(4, HandRefill.source(HandRefill.OFFHAND, Set.of(4)::contains), "la mano secundaria puede tirar de la barra");
    }
}
