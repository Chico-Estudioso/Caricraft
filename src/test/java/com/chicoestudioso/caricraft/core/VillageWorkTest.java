package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.company.CommunalLedger;
import com.chicoestudioso.caricraft.core.company.WorkRecord;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Trabajo de los vecinos fuera de carga y cofre comunitario. */
class VillageWorkTest {
    private static final long MIN = 60_000L;

    /** Un granjero visto 10 min produciendo 100 de trigo y 20 de semillas. */
    private static WorkRecord farmer() {
        WorkRecord r = new WorkRecord();
        long t = 1_000_000;
        for (int i = 0; i < 120; i++) {
            t += 5_000;
            r.observe("farmer", true, 5_000, t);
        }
        r.produced("minecraft:wheat", 100);
        r.produced("minecraft:wheat_seeds", 20);
        r.worked(100);
        return r;
    }

    @Test
    void accruesAtObservedRate() {
        WorkRecord r = farmer();
        assertEquals(720, r.perHour(5 * MIN), 1e-6); // 120 en 10 min
        long t = r.lastAccrual();
        // 10 minutos fuera de carga, a pasos de 10 s.
        for (int i = 0; i < 60; i++) {
            t += 10_000;
            assertTrue(r.accrue(t, 5 * MIN, 0));
        }
        Map<String, Integer> got = r.takePending();
        assertEquals(100, got.get("minecraft:wheat"), 1);
        assertEquals(20, got.get("minecraft:wheat_seeds"), 1);
        assertEquals(100, r.takePendingUnits(), 1);
    }

    @Test
    void capsPerHourAndLongGaps() {
        WorkRecord r = farmer();
        long t = r.lastAccrual();
        // Tope de 360/h: la mitad de su ritmo.
        for (int i = 0; i < 60; i++) {
            t += 10_000;
            r.accrue(t, 5 * MIN, 360);
        }
        int wheat = r.takePending().getOrDefault("minecraft:wheat", 0);
        assertEquals(50, wheat, 1);
        // Un salto de una hora (servidor parado) cuenta como mucho un minuto.
        r.accrue(t + 3_600_000L, 5 * MIN, 0);
        double after = r.pending().getOrDefault("minecraft:wheat", 0.0);
        assertTrue(after <= 100.0 / 10 + 1, "un minuto a 10/min: " + after);
    }

    @Test
    void needsObservationAndAbilityToWork() {
        WorkRecord r = new WorkRecord();
        r.observe("farmer", true, 60_000, 60_000);
        r.produced("minecraft:wheat", 50);
        assertFalse(r.accrue(120_000, 5 * MIN, 0), "solo 1 min observado");
        WorkRecord noTool = farmer();
        noTool.observe("farmer", false, 5_000, noTool.lastActive() + 5_000);
        assertFalse(noTool.accrue(noTool.lastAccrual() + 10_000, 5 * MIN, 0), "sin poder trabajar no produce");
        // Cambiar de oficio borra el ritmo.
        WorkRecord changed = farmer();
        changed.observe("fisher", true, 5_000, changed.lastActive() + 5_000);
        assertEquals(0, changed.produced().size());
    }

    @Test
    void windowKeepsTheRate() {
        WorkRecord r = farmer();
        // Mucho más tiempo observado al mismo ritmo: la ventana se recorta pero el ritmo no cambia.
        long t = r.lastActive();
        for (int i = 0; i < 2_000; i++) {
            t += 5_000;
            r.observe("farmer", true, 5_000, t);
            if (i % 50 == 0) {
                r.produced("minecraft:wheat", 50); // 50 cada 250 s = 720/h
            }
        }
        assertEquals(WorkRecord.WINDOW_MS, r.observedMs());
        assertTrue(r.perHour(5 * MIN) > 500 && r.perHour(5 * MIN) < 900, "ritmo " + r.perHour(5 * MIN));
    }

    @Test
    void communalShareIsTwoFifths() {
        assertEquals(0, WorkRecord.communalShare(2, 40));
        assertEquals(2, WorkRecord.communalShare(5, 40));
        assertEquals(40, WorkRecord.communalShare(100, 40));
        assertEquals(0, WorkRecord.communalShare(-3, 40));
        assertEquals(100, WorkRecord.communalShare(100, 150));
    }

    @Test
    void ledgerLimitsTypes() {
        CommunalLedger ledger = new CommunalLedger();
        assertEquals(10, ledger.add("a", 10, 2));
        assertEquals(5, ledger.add("b", 5, 2));
        assertEquals(0, ledger.add("c", 5, 2), "ya hay 2 tipos");
        assertEquals(7, ledger.add("a", 7, 2), "uno que ya está sí entra");
        assertEquals(22, ledger.total());
        assertEquals(17, ledger.take("a", 100));
        assertEquals(1, ledger.types());
        assertEquals(0, ledger.take("a", 1));
        assertEquals(CommunalLedger.MAX_PER_TYPE - 5, ledger.add("b", Long.MAX_VALUE, 2));
    }
}
