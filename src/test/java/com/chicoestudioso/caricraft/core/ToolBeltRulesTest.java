package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.belt.BeltRules;
import com.chicoestudioso.caricraft.core.belt.BeltRules.Move;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Cinturón de herramientas: huecos, qué cabe, el cambio con la mano y el menú radial. */
class ToolBeltRulesTest {
    @Test
    void beltsGoFromTwoToNineSlots() {
        assertEquals(2, BeltRules.clampSlots(0));
        assertEquals(2, BeltRules.clampSlots(-5));
        assertEquals(5, BeltRules.clampSlots(5));
        assertEquals(9, BeltRules.clampSlots(40));
        assertTrue(BeltRules.canUpgrade(2));
        assertTrue(BeltRules.canUpgrade(8));
        assertFalse(BeltRules.canUpgrade(9));
        assertFalse(BeltRules.canUpgrade(12), "un cinturón editado por encima del máximo no se mejora");
    }

    @Test
    void onlyToolsAndAllowedItemsFit() {
        assertTrue(BeltRules.fits(1, false, false, false), "herramientas, armas, cubos…");
        assertFalse(BeltRules.fits(64, false, false, false), "los bloques no");
        assertTrue(BeltRules.fits(64, false, false, true), "salvo que estén en la lista de permitidos");
        assertFalse(BeltRules.fits(1, true, false, true), "ningún cinturón dentro de otro");
        assertFalse(BeltRules.fits(1, false, true, true), "lo prohibido gana a lo permitido");
    }

    @Test
    void choosingASlotSwapsWithTheHand() {
        assertEquals(Move.NOTHING, BeltRules.plan(true, false, true, true));
        assertEquals(Move.TAKE, BeltRules.plan(true, false, false, false));
        assertEquals(Move.STORE, BeltRules.plan(false, true, true, false));
        assertEquals(Move.SWAP, BeltRules.plan(false, true, false, false));
    }

    @Test
    void whatDoesNotFitGoesToTheInventoryOrNothingHappens() {
        assertEquals(Move.STASH_AND_TAKE, BeltRules.plan(false, false, false, true));
        assertEquals(Move.REFUSE_NO_ROOM, BeltRules.plan(false, false, false, false));
        assertEquals(Move.REFUSE_NOT_ALLOWED, BeltRules.plan(false, false, true, true));
    }

    @Test
    void radialMenuStartsAtTheTopAndGoesClockwise() {
        assertEquals(-1, BeltRules.sectorAt(2, 2, 4, 10), "en el centro no se elige nada");
        assertEquals(-1, BeltRules.sectorAt(50, 0, 0, 10));
        assertEquals(0, BeltRules.sectorAt(0, -50, 4, 10), "arriba");
        assertEquals(1, BeltRules.sectorAt(50, 0, 4, 10), "derecha");
        assertEquals(2, BeltRules.sectorAt(0, 50, 4, 10), "abajo");
        assertEquals(3, BeltRules.sectorAt(-50, 0, 4, 10), "izquierda");
        // Con dos huecos: arriba y abajo, y los lados se reparten por la mitad.
        assertEquals(0, BeltRules.sectorAt(-30, -40, 2, 10));
        assertEquals(1, BeltRules.sectorAt(30, 40, 2, 10));
        // Justo antes de volver arriba, aún es el último.
        assertEquals(8, BeltRules.sectorAt(-25, -50, 9, 10));
        assertEquals(0, BeltRules.sectorAt(-10, -50, 9, 10));
    }

    @Test
    void everySectorCenterPointsBackToItself() {
        for (int n = 2; n <= 9; n++) {
            for (int i = 0; i < n; i++) {
                double angle = BeltRules.sectorAngle(i, n);
                double dx = Math.sin(angle) * 40;
                double dy = -Math.cos(angle) * 40;
                assertEquals(i, BeltRules.sectorAt(dx, dy, n, 10), n + " huecos, hueco " + i);
            }
        }
    }
}
