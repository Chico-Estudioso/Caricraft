package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.energy.BatteryFlow;
import com.chicoestudioso.caricraft.core.energy.BatteryFlow.Plan;
import com.chicoestudioso.caricraft.core.energy.BatteryFlow.Role;
import com.chicoestudioso.caricraft.core.energy.PortMode;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Reparto de una red de cables entre máquinas y baterías: que una batería con entrada y salida no se devuelva su energía. */
class BatteryFlowTest {
    private static final long[] NONE = new long[0];

    @Test
    void theRoleDependsOnTheFacesThatTouchTheNetwork() {
        assertEquals(Role.SINK, BatteryFlow.role(List.of(PortMode.INPUT)));
        assertEquals(Role.SINK, BatteryFlow.role(List.of(PortMode.INPUT, PortMode.NONE)));
        assertEquals(Role.SOURCE, BatteryFlow.role(List.of(PortMode.OUTPUT)));
        assertEquals(Role.BUFFER, BatteryFlow.role(List.of(PortMode.BOTH)));
        // Una cara de entrada y otra de salida en la misma red: también guarda lo que sobra y da lo que falta.
        assertEquals(Role.BUFFER, BatteryFlow.role(List.of(PortMode.INPUT, PortMode.OUTPUT)));
        assertNull(BatteryFlow.role(List.of(PortMode.NONE)));
        assertNull(BatteryFlow.role(List.of()));
    }

    @Test
    void generatorsFeedTheMachinesFirstAndTheBufferKeepsTheRest() {
        // Generadores: 100 en la red. Una máquina pide 30. La batería con entrada y salida podría dar 200 y guardar 200.
        Plan plan = BatteryFlow.plan(256, 100, new long[]{30}, new long[]{200}, new long[]{200});
        assertArrayEquals(new long[]{30}, plan.toConsumers());
        assertArrayEquals(new long[]{0}, plan.fromSources());
        assertArrayEquals(new long[]{70}, plan.toBuffers());
        assertEquals(100, plan.fromNetwork());
        assertEquals(100, plan.moved());
    }

    @Test
    void whenTheGeneratorsFallShortTheBatteryGivesOnlyWhatIsMissing() {
        // De noche el panel da 10; la máquina pide 50: la batería pone 40 y no guarda nada ese tick.
        Plan plan = BatteryFlow.plan(256, 10, new long[]{50}, new long[]{200}, new long[]{200});
        assertArrayEquals(new long[]{50}, plan.toConsumers());
        assertArrayEquals(new long[]{40}, plan.fromSources());
        assertArrayEquals(new long[]{0}, plan.toBuffers());
        assertEquals(10, plan.fromNetwork());
    }

    @Test
    void aBufferNeverChargesFromItsOwnOrAnotherBatterysEnergy() {
        // Sin generadores ni máquinas: dos baterías con entrada y salida no se pasan nada.
        Plan idle = BatteryFlow.plan(256, 0, NONE, new long[]{200, 200}, new long[]{200, 200});
        assertEquals(0, idle.moved());
        assertArrayEquals(new long[]{0, 0}, idle.fromSources());
        // Con una máquina que pide: sale de las baterías hacia la máquina, nunca hacia otra batería-depósito.
        Plan busy = BatteryFlow.plan(256, 0, new long[]{60}, new long[]{200, 200}, new long[]{200, 200});
        assertEquals(60, busy.fromSources()[0] + busy.fromSources()[1]);
        assertArrayEquals(new long[]{0, 0}, busy.toBuffers());
        assertEquals(0, busy.fromNetwork());
    }

    @Test
    void aSourceBatteryChargesABatteryThatOnlyTakesEnergy() {
        // Cadena: una batería que solo da y otra que solo se carga (las de carga cuentan como una máquina más).
        Plan plan = BatteryFlow.plan(128, 0, new long[]{500}, new long[]{90}, NONE);
        assertArrayEquals(new long[]{90}, plan.toConsumers());
        assertArrayEquals(new long[]{90}, plan.fromSources());
    }

    @Test
    void nothingPassesTheWeakestCable() {
        // El cable aguanta 64: aunque los generadores tengan 500 y todos pidan mucho, no se mueve más de 64 en total.
        Plan plan = BatteryFlow.plan(64, 500, new long[]{100, 100}, new long[]{300}, new long[]{300});
        assertEquals(64, plan.toConsumers()[0] + plan.toConsumers()[1]);
        assertArrayEquals(new long[]{0}, plan.toBuffers());
        Plan surplus = BatteryFlow.plan(64, 500, new long[]{20}, new long[]{300}, new long[]{300});
        assertArrayEquals(new long[]{20}, surplus.toConsumers());
        assertArrayEquals(new long[]{44}, surplus.toBuffers());
        assertTrue(surplus.moved() <= 64);
    }

    @Test
    void theSurplusIsSharedBetweenBuffersAndLimitedByTheirRoom() {
        Plan plan = BatteryFlow.plan(1000, 300, NONE, new long[]{0, 0}, new long[]{50, 500});
        assertArrayEquals(new long[]{50, 250}, plan.toBuffers());
        assertEquals(300, plan.fromNetwork());
        Plan full = BatteryFlow.plan(1000, 300, NONE, new long[]{0}, new long[]{0});
        assertEquals(0, full.fromNetwork());
    }

    @Test
    void negativeOrEmptyInputsMoveNothing() {
        Plan plan = BatteryFlow.plan(-5, 100, new long[]{10}, new long[]{10}, new long[]{10});
        assertEquals(0, plan.moved());
        assertEquals(0, plan.fromNetwork());
    }
}
