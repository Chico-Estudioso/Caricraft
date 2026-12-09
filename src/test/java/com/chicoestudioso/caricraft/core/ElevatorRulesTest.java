package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.elevator.ElevatorRules;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ascensor: a qué ascensor lleva saltar o agacharse. */
class ElevatorRulesTest {
    private static int target(int fromY, boolean up, int range, Set<Integer> elevators, Set<Integer> blocked) {
        return ElevatorRules.target(fromY, up, range, -64, 320, elevators::contains, y -> !blocked.contains(y));
    }

    @Test
    void goesToTheNearestElevatorInThatDirection() {
        Set<Integer> elevators = Set.of(64, 70, 80, 50);
        assertEquals(70, target(64, true, 32, elevators, Set.of()));
        assertEquals(50, target(64, false, 32, elevators, Set.of()));
        assertEquals(80, target(70, true, 32, elevators, Set.of()));
    }

    @Test
    void skipsElevatorsWithoutRoomAndIgnoresFloorsInBetween() {
        Set<Integer> elevators = Set.of(64, 70, 80);
        assertEquals(80, target(64, true, 32, elevators, Set.of(70)), "el de 70 tiene el techo encima: se salta");
        assertEquals(ElevatorRules.NONE, target(64, true, 32, elevators, Set.of(70, 80)));
    }

    @Test
    void respectsTheRangeAndTheWorldLimits() {
        Set<Integer> elevators = Set.of(64, 100);
        assertEquals(ElevatorRules.NONE, target(64, true, 32, elevators, Set.of()), "36 bloques: fuera de alcance");
        assertEquals(100, target(64, true, 36, elevators, Set.of()));
        assertEquals(ElevatorRules.NONE, target(64, false, 32, elevators, Set.of()), "no hay nada debajo");
        assertEquals(ElevatorRules.NONE, ElevatorRules.target(-63, false, 32, -64, 320, y -> y == -70, y -> true),
                "no busca por debajo del mundo");
        assertEquals(ElevatorRules.NONE, ElevatorRules.target(318, true, 32, -64, 320, y -> y == 322, y -> true),
                "ni por encima");
    }

    @Test
    void rangeIsClamped() {
        assertEquals(ElevatorRules.MIN_RANGE, ElevatorRules.clampRange(0));
        assertEquals(32, ElevatorRules.clampRange(32));
        assertEquals(ElevatorRules.MAX_RANGE, ElevatorRules.clampRange(10_000));
    }

    @Test
    void standingOnCountsTheJumpStart() {
        assertTrue(ElevatorRules.standingOn(65.0, 65, 1.3), "de pie encima");
        assertTrue(ElevatorRules.standingOn(65.42, 65, 1.3), "primer tick del salto");
        assertFalse(ElevatorRules.standingOn(66.5, 65, 1.3), "ya muy arriba");
        assertFalse(ElevatorRules.standingOn(64.5, 65, 1.3), "dentro del bloque");
    }
}
