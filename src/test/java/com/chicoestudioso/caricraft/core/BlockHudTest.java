package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.hud.EnergyFormat;
import com.chicoestudioso.caricraft.core.hud.FlowAverage;
import com.chicoestudioso.caricraft.core.hud.ProbeTracker;
import org.junit.jupiter.api.Test;

import java.util.OptionalLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** HUD de bloques: formato de la energía, media de lo que pasa por los cables y consultas de cada jugador. */
class BlockHudTest {
    @Test
    void energyIsShownShort() {
        assertEquals("0", EnergyFormat.compact(0, ','));
        assertEquals("950", EnergyFormat.compact(950, ','));
        assertEquals("1k", EnergyFormat.compact(1000, ','));
        assertEquals("4k", EnergyFormat.compact(4096, ','), "4,09k se queda en 4k (hacia abajo)");
        assertEquals("4,5k", EnergyFormat.compact(4500, ','));
        assertEquals("4.5k", EnergyFormat.compact(4500, '.'));
        assertEquals("9,9k", EnergyFormat.compact(9999, ','), "redondea hacia abajo: nunca 10k con 9.999");
        assertEquals("512k", EnergyFormat.compact(512_000, ','));
        assertEquals("999k", EnergyFormat.compact(999_999, ','));
        assertEquals("1,5M", EnergyFormat.compact(1_500_000, ','));
        assertEquals("10M", EnergyFormat.compact(10_000_000, ','));
        assertEquals("2G", EnergyFormat.compact(2_000_000_000L, ','));
        assertEquals("-1,2k", EnergyFormat.compact(-1234, ','));
        assertEquals("+120", EnergyFormat.signed(120, ','));
        assertEquals("-80", EnergyFormat.signed(-80, ','));
        assertEquals("9,2E", EnergyFormat.compact(Long.MAX_VALUE, ','));
        assertEquals("-9,2E", EnergyFormat.compact(Long.MIN_VALUE, ','));
    }

    @Test
    void percentNeverLiesAboutFull() {
        assertEquals(0, EnergyFormat.percent(0, 100));
        assertEquals(0, EnergyFormat.percent(5, 0));
        assertEquals(99, EnergyFormat.percent(999, 1000), "casi lleno no es lleno");
        assertEquals(100, EnergyFormat.percent(1000, 1000));
        assertEquals(50, EnergyFormat.percent(500, 1000));
    }

    @Test
    void cableFlowIsSmoothedAndDropsToZero() {
        FlowAverage flow = new FlowAverage();
        for (int i = 0; i < 100; i++) {
            flow.add(1000);
        }
        assertTrue(Math.abs(flow.get() - 1000) <= 1, "con energía constante llega al valor real: " + flow.get());
        flow.add(0);
        assertTrue(flow.get() > 800, "un tick sin energía no lo deja a 0 de golpe");
        for (int i = 0; i < 200; i++) {
            flow.add(0);
        }
        assertEquals(0, flow.get(), "si deja de pasar energía, vuelve a 0");
        flow.add(-50);
        assertEquals(0, flow.get(), "nunca negativo");
    }

    @Test
    void probesAreRateLimited() {
        ProbeTracker tracker = new ProbeTracker();
        assertTrue(tracker.allow(100, 2));
        assertFalse(tracker.allow(101, 2), "demasiado seguido");
        assertTrue(tracker.allow(102, 2));
        assertTrue(tracker.allow(50, 2), "si el tiempo del mundo vuelve atrás (otro mundo), se acepta");
    }

    @Test
    void netRateComesFromTwoReadings() {
        ProbeTracker tracker = new ProbeTracker();
        long battery = 42L;
        assertEquals(OptionalLong.empty(), tracker.sample(battery, 1000, 0), "con una sola lectura aún no se sabe");
        assertEquals(OptionalLong.of(100), tracker.sample(battery, 1500, 5), "+500 en 5 ticks = +100 E/t");
        // Suavizado: la mitad de lo anterior y la mitad de lo nuevo.
        assertEquals(OptionalLong.of(0), tracker.sample(battery, 1000, 10), "(100 + -100) / 2");
        assertEquals(OptionalLong.of(0), tracker.sample(battery, 1000, 10), "mismo tick: no cambia");
        // Otro bloque: empieza de cero.
        assertEquals(OptionalLong.empty(), tracker.sample(7L, 50, 15));
        assertEquals(OptionalLong.of(-10), tracker.sample(7L, 0, 20));
        tracker.reset();
        assertEquals(OptionalLong.empty(), tracker.sample(7L, 0, 25), "tras dejar de mirarlo, vuelve a empezar");
    }

    @Test
    void hudConfigIsValidated() {
        CaricraftConfig config = new CaricraftConfig();
        config.hud = null;
        assertTrue(config.validated().hud.enabled, "sin sección, viene encendido");
        config.hud.maxDistance = 1000;
        config.hud.minProbeTicks = 0;
        config.validated();
        assertEquals(64, config.hud.maxDistance);
        assertEquals(1, config.hud.minProbeTicks);
    }
}
