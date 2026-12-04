package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.energy.PortMode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Caras de las baterías: el orden de la llave inglesa, qué deja pasar cada una y cómo quedan las de antes. */
class PortModeTest {
    @Test
    void theWrenchCyclesInputOutputBothAndNothing() {
        assertEquals(PortMode.OUTPUT, PortMode.INPUT.next());
        assertEquals(PortMode.BOTH, PortMode.OUTPUT.next());
        assertEquals(PortMode.NONE, PortMode.BOTH.next());
        assertEquals(PortMode.INPUT, PortMode.NONE.next());
    }

    @Test
    void bothFacesTakeAndGiveEnergy() {
        assertTrue(PortMode.BOTH.accepts());
        assertTrue(PortMode.BOTH.gives());
        assertTrue(PortMode.INPUT.accepts());
        assertFalse(PortMode.INPUT.gives());
        assertFalse(PortMode.OUTPUT.accepts());
        assertTrue(PortMode.OUTPUT.gives());
        assertFalse(PortMode.NONE.accepts());
        assertFalse(PortMode.NONE.gives());
    }

    @Test
    void oldBatteriesOutputThroughTheirFrontAndTakeEnergyEverywhereElse() {
        // Índices de Minecraft: abajo, arriba, norte, sur, oeste, este. Una batería que miraba al este.
        assertArrayEquals(new PortMode[]{PortMode.INPUT, PortMode.INPUT, PortMode.INPUT, PortMode.INPUT, PortMode.INPUT, PortMode.OUTPUT},
                PortMode.withOutput(5));
        assertEquals(1, java.util.Arrays.stream(PortMode.withOutput(0)).filter(m -> m == PortMode.OUTPUT).count());
    }
}
