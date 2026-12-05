package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.ranch.RanchAssignment;
import com.chicoestudioso.caricraft.core.ranch.RanchAssignment.Collector;
import com.chicoestudioso.caricraft.core.ranch.RanchAssignment.Spot;
import com.chicoestudioso.caricraft.core.ranch.RanchMath;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RanchCollectorTest {
    private static Spot spot(long id, int x, int z) {
        return new Spot(id, x, 64, z);
    }

    private static Collector collector(Spot spot) {
        return new Collector(spot, Set.of(), Set.of());
    }

    @Test
    void rateFollowsPastureLootWithFriendship() {
        assertEquals(7.5, RanchMath.ratePerHour(7.5, 0, 1.0, 1.0), 1e-9);
        assertEquals(15.0, RanchMath.ratePerHour(7.5, 255, 1.0, 1.0), 1e-9, "a amistad máxima, el doble");
        assertEquals(11.25, RanchMath.ratePerHour(7.5, 255, 1.0, 0.75), 1e-9, "el ajuste de Caricraft multiplica");
        assertEquals(7.5, RanchMath.ratePerHour(7.5, 999, 0, 1.0), 1e-9, "sin extra de amistad");
        assertEquals(15.0, RanchMath.ratePerHour(7.5, 300, 1.0, 1.0), 1e-9, "la amistad se corta en 255");
        assertEquals(RanchMath.MAX_PER_HOUR, RanchMath.ratePerHour(5000, 0, 0, 1.0), 1e-9);
        assertEquals(0, RanchMath.ratePerHour(0, 255, 1.0, 1.0));
        assertEquals(0, RanchMath.ratePerHour(7.5, 255, 1.0, 0));
    }

    @Test
    void rollsMatchTheExpectedAmount() {
        long day = 24 * RanchMath.TICKS_PER_HOUR;
        assertEquals(180, RanchMath.rolls(7.5, day, 0.99), "24 h a 7,5 por hora son 180 tiradas justas");
        assertEquals(360, RanchMath.rolls(15, day, 0.5));
        // 7,5 por hora durante media hora: 3,75 tiradas → 3 o 4 según la suerte.
        long half = RanchMath.TICKS_PER_HOUR / 2;
        assertEquals(4, RanchMath.rolls(7.5, half, 0.74));
        assertEquals(3, RanchMath.rolls(7.5, half, 0.75));
        assertEquals(0, RanchMath.rolls(7.5, 0, 0));
        assertEquals(0, RanchMath.rolls(0, day, 0));
        assertEquals(RanchMath.MAX_ROLLS, RanchMath.rolls(3600, 1000 * day, 0));
    }

    @Test
    void averageRollsAreExact() {
        long ticks = 12_345;
        double perHour = 9.7;
        double expected = perHour * ticks / RanchMath.TICKS_PER_HOUR;
        long total = 0;
        int samples = 10_000;
        for (int i = 0; i < samples; i++) {
            total += RanchMath.rolls(perHour, ticks, (i + 0.5) / samples);
        }
        assertEquals(expected, total / (double) samples, 1e-3);
    }

    @Test
    void awayTimeIgnoresShortGapsAndIsCapped() {
        assertEquals(0, RanchMath.away(1000, 1020, 100), "el paso normal de las comprobaciones no cuenta");
        assertEquals(0, RanchMath.away(1000, 1100, 100));
        assertEquals(101, RanchMath.away(1000, 1101, 100));
        assertEquals(0, RanchMath.away(5000, 1000, 100), "si el reloj va hacia atrás, nada");
        long max = RanchMath.maxTicks(24);
        assertEquals(24 * RanchMath.TICKS_PER_HOUR, max);
        assertEquals(max, RanchMath.addPending(max - 10, 500, max));
        assertEquals(600, RanchMath.addPending(100, 500, max));
        assertEquals(0, RanchMath.addPending(100, 500, 0), "con 0 horas no se acumula nada");
        assertEquals(max, RanchMath.addPending(Long.MAX_VALUE - 1, Long.MAX_VALUE - 1, max), "sin desbordar");
        assertEquals(0, RanchMath.maxTicks(0));
    }

    @Test
    void generatorEnergyStopsWhenFull() {
        assertEquals(2_000, RanchMath.energy(20, 100, 50_000));
        assertEquals(50_000, RanchMath.energy(20, 1_000_000, 50_000));
        assertEquals(50_000, RanchMath.energy(Long.MAX_VALUE / 2, Long.MAX_VALUE / 2, 50_000), "sin desbordar");
        assertEquals(0, RanchMath.energy(20, 100, 0));
        assertEquals(0, RanchMath.energy(0, 100, 50));
    }

    @Test
    void fillPercent() {
        assertEquals(0, RanchMath.fillPercent(0, 54));
        assertEquals(40, RanchMath.fillPercent(22, 54));
        assertEquals(98, RanchMath.fillPercent(53, 54), "casi lleno no dice 100");
        assertEquals(100, RanchMath.fillPercent(54, 54));
        assertEquals(0, RanchMath.fillPercent(3, 0));
    }

    @Test
    void closestCollectorKeepsThePasture() {
        Spot a = spot(1, 0, 0);
        Spot b = spot(2, 10, 0);
        Spot p1 = spot(101, 2, 0);
        Spot p2 = spot(102, 7, 0);
        Spot far = spot(103, 40, 0);
        Map<Long, Long> result = RanchAssignment.assign(List.of(collector(a), collector(b)), List.of(p1, p2, far), 8, 16, 4);
        assertEquals(1L, result.get(101L));
        assertEquals(2L, result.get(102L), "a 7 de A pero a 3 de B: es de B");
        assertFalse(result.containsKey(103L), "fuera del radio de los dos");
    }

    @Test
    void eachCollectorTakesAtMostMaxAndTheRestGoToTheNext() {
        Spot a = spot(1, 0, 0);
        Spot b = spot(2, 6, 0);
        List<Spot> pastures = List.of(spot(101, 1, 0), spot(102, 2, 0), spot(103, 0, 1), spot(104, 0, 2), spot(105, 3, 0));
        Map<Long, Long> onlyA = RanchAssignment.assign(List.of(collector(a)), pastures, 8, 16, 4);
        assertEquals(4, onlyA.size(), "tope de 4");
        assertFalse(onlyA.containsKey(105L), "se queda fuera el más lejano");
        Map<Long, Long> both = RanchAssignment.assign(List.of(collector(a), collector(b)), pastures, 8, 16, 4);
        assertEquals(5, both.size());
        assertEquals(2L, both.get(105L), "el que no cabe en A va a B");
    }

    @Test
    void wrenchLinksBeatDistanceAndUnlinksAreRespected() {
        Spot a = spot(1, 0, 0);
        Spot b = spot(2, 10, 0);
        Spot near = spot(101, 9, 0);
        Spot outOfAuto = spot(102, -12, 0);
        Collector manualA = new Collector(a, Set.of(101L, 102L), Set.of());
        Map<Long, Long> result = RanchAssignment.assign(List.of(manualA, collector(b)), List.of(near, outOfAuto), 8, 16, 4);
        assertEquals(1L, result.get(101L), "vinculado a mano a A aunque B está más cerca");
        assertEquals(1L, result.get(102L), "a mano llega más lejos que el radio automático");

        Collector excludedB = new Collector(b, Set.of(), Set.of(101L));
        Map<Long, Long> unlinked = RanchAssignment.assign(List.of(collector(a), excludedB), List.of(near), 8, 16, 4);
        assertTrue(unlinked.isEmpty(), "B lo desvinculó y A no llega (a 9 bloques)");

        Collector tooFar = new Collector(a, Set.of(103L), Set.of());
        assertTrue(RanchAssignment.assign(List.of(tooFar), List.of(spot(103, 30, 0)), 8, 16, 4).isEmpty(),
                "ni a mano pasa del alcance de la llave");
    }

    @Test
    void tiesAreDeterministic() {
        Spot a = spot(1, -5, 0);
        Spot b = spot(2, 5, 0);
        Spot middle = spot(101, 0, 0);
        assertEquals(1L, RanchAssignment.assign(List.of(collector(b), collector(a)), List.of(middle), 8, 16, 4).get(101L));
        assertEquals(1L, RanchAssignment.assign(List.of(collector(a), collector(b)), List.of(middle), 8, 16, 4).get(101L));
        assertTrue(RanchAssignment.assign(List.of(collector(a)), List.of(middle), 8, 16, 0).isEmpty());
    }
}
