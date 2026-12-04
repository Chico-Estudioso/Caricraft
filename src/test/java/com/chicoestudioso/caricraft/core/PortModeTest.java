package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.energy.PortMode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Caras de las baterías: el orden de la llave inglesa y cómo quedan las de antes. */
class PortModeTest {
    @Test
    void theWrenchCyclesInputOutputAndNothing() {
        assertEquals(PortMode.OUTPUT, PortMode.INPUT.next());
        assertEquals(PortMode.NONE, PortMode.OUTPUT.next());
        assertEquals(PortMode.INPUT, PortMode.NONE.next());
    }

    @Test
    void oldBatteriesOutputThroughTheirFrontAndTakeEnergyEverywhereElse() {
        // Índices de Minecraft: abajo, arriba, norte, sur, oeste, este. Una batería que miraba al este.
        assertArrayEquals(new PortMode[]{PortMode.INPUT, PortMode.INPUT, PortMode.INPUT, PortMode.INPUT, PortMode.INPUT, PortMode.OUTPUT},
                PortMode.withOutput(5));
        assertEquals(1, java.util.Arrays.stream(PortMode.withOutput(0)).filter(m -> m == PortMode.OUTPUT).count());
    }
}
