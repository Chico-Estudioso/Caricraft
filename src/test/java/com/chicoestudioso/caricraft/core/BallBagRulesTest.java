package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.ballbag.BallBagRules;
import com.chicoestudioso.caricraft.core.ballbag.BallBagRules.Take;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Ventana de la mochila de Poké Balls: cuántas salen con cada clic, páginas y cantidades abreviadas. */
class BallBagRulesTest {
    @Test
    void eachClickTakesItsShare() {
        // Mayús + clic o clic izquierdo: un montón de 64, o lo que quede.
        assertEquals(64, BallBagRules.amount(Take.STACK, 1_000_000, 64));
        assertEquals(12, BallBagRules.amount(Take.STACK, 12, 64));
        assertEquals(16, BallBagRules.amount(Take.STACK, Long.MAX_VALUE, 16));
        // Clic derecho: medio montón, redondeando hacia arriba.
        assertEquals(32, BallBagRules.amount(Take.HALF, 500, 64));
        assertEquals(7, BallBagRules.amount(Take.HALF, 13, 64));
        assertEquals(1, BallBagRules.amount(Take.HALF, 1, 64));
        // Q: una.
        assertEquals(1, BallBagRules.amount(Take.ONE, 500, 64));
        // Nada que sacar.
        assertEquals(0, BallBagRules.amount(Take.STACK, 0, 64));
        assertEquals(0, BallBagRules.amount(Take.ONE, -3, 64));
        assertEquals(0, BallBagRules.amount(null, 10, 64));
    }

    @Test
    void pagesHold54TypesEach() {
        assertEquals(1, BallBagRules.pages(0, 54));
        assertEquals(1, BallBagRules.pages(54, 54));
        assertEquals(2, BallBagRules.pages(55, 54));
        assertEquals(0, BallBagRules.clampPage(-1, 10, 54));
        assertEquals(1, BallBagRules.clampPage(5, 60, 54));
        assertEquals(0, BallBagRules.clampPage(1, 54, 54));
    }

    @Test
    void bigCountsAreShortened() {
        assertEquals("0", BallBagRules.shortCount(0, ','));
        assertEquals("64", BallBagRules.shortCount(64, ','));
        assertEquals("999", BallBagRules.shortCount(999, ','));
        assertEquals("1k", BallBagRules.shortCount(1000, ','));
        assertEquals("1,2k", BallBagRules.shortCount(1299, ','));
        assertEquals("1.2k", BallBagRules.shortCount(1299, '.'));
        assertEquals("12k", BallBagRules.shortCount(12_999, ','));
        assertEquals("999k", BallBagRules.shortCount(999_999, ','));
        assertEquals("1,2M", BallBagRules.shortCount(1_234_567, ','));
        assertEquals("9,2E", BallBagRules.shortCount(Long.MAX_VALUE, ','));
    }
}
