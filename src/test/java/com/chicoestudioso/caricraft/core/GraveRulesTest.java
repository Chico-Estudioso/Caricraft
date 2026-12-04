package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.graves.GraveRules;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Lápidas del jugador: cuándo salen, quién las abre, dónde se ponen y a qué hueco vuelve cada objeto. */
class GraveRulesTest {
    @Test
    void aGraveNeedsTheServerAndThePlayerAndNoKeepInventory() {
        assertTrue(GraveRules.shouldPlace(true, true, false));
        assertFalse(GraveRules.shouldPlace(false, true, false), "apagadas en el servidor");
        assertFalse(GraveRules.shouldPlace(true, false, false), "el jugador las apagó en su app");
        assertFalse(GraveRules.shouldPlace(true, true, true), "con keepInventory no cae nada");
    }

    @Test
    void onlyTheOwnerOrTheirDuoPartnerCanOpenIt() {
        UUID owner = UUID.randomUUID();
        UUID partner = UUID.randomUUID();
        UUID stranger = UUID.randomUUID();
        UUID duo = UUID.randomUUID();
        assertTrue(GraveRules.canOpen(owner, owner, duo, duo, false));
        assertTrue(GraveRules.canOpen(owner, partner, duo, duo, true));
        assertFalse(GraveRules.canOpen(owner, partner, duo, duo, false), "sin permiso del dúo, solo su dueño");
        assertFalse(GraveRules.canOpen(owner, stranger, duo, UUID.randomUUID(), true));
        assertFalse(GraveRules.canOpen(owner, stranger, null, null, true), "sin dúo no hay compañero");
        assertFalse(GraveRules.canOpen(null, owner, duo, duo, true));
    }

    @Test
    void theGraveGoesWhereThePlayerDiedOrTheClosestFreeSpot() {
        // Donde murió está libre: ahí mismo.
        assertEquals(new GraveRules.Spot(5, 70, 5), GraveRules.find(5, 70, 5, -64, 319, 4, (x, y, z) -> GraveRules.GOOD));
        // Murió dentro de un bloque (asfixia): el hueco libre más cercano, el de abajo si empatan.
        GraveRules.Spot spot = GraveRules.find(0, 10, 0, -64, 319, 3, (x, y, z) -> y == 11 || y == 9 ? GraveRules.GOOD : GraveRules.BLOCKED);
        assertEquals(new GraveRules.Spot(0, 9, 0), spot);
        // En lava, mejor un hueco seco algo más lejos que la propia lava.
        GraveRules.Spot dry = GraveRules.find(0, 30, 0, -64, 319, 4,
                (x, y, z) -> x == 3 && y == 30 && z == 0 ? GraveRules.GOOD : GraveRules.FLUID);
        assertEquals(new GraveRules.Spot(3, 30, 0), dry);
        // Solo lava: la más cercana.
        assertEquals(new GraveRules.Spot(0, 30, 0), GraveRules.find(0, 30, 0, -64, 319, 2, (x, y, z) -> GraveRules.FLUID));
        // Por debajo del mundo: se sube a la altura mínima.
        assertEquals(new GraveRules.Spot(0, -64, 0), GraveRules.find(0, -120, 0, -64, 319, 0, (x, y, z) -> GraveRules.GOOD));
        // Sin sitio, nada.
        assertNull(GraveRules.find(0, 30, 0, -64, 319, 2, (x, y, z) -> GraveRules.BLOCKED));
        assertNull(GraveRules.find(0, 30, 0, 10, 5, 2, (x, y, z) -> GraveRules.GOOD), "mundo sin alturas válidas");
    }

    @Test
    void itemsGoBackToTheirSlotWhenItIsFree() {
        boolean[] occupied = new boolean[41];
        occupied[0] = true; // ha cogido algo en el hueco 0 después de morir
        int[] plan = GraveRules.restoreSlots(new int[]{0, 1, 39, -1, 1, 99}, occupied);
        // 0 está ocupado → donde quepa; 1 libre; la armadura (39) a su sitio; sin hueco conocido → donde quepa;
        // el segundo que quería el 1 ya no lo tiene; un hueco que no existe → donde quepa.
        assertArrayEquals(new int[]{-1, 1, 39, -1, -1, -1}, plan);
        assertFalse(occupied[1], "no toca el array de entrada");
    }
}
