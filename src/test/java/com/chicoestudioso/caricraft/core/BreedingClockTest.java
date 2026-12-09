package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.ranch.BreedingClock;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class BreedingClockTest {

    @Test
    void nextEggCountsDownFromWhenItStarted() {
        assertEquals(6000, BreedingClock.nextEgg(1000, 9000, 4000, 0, 3));
        assertEquals(0, BreedingClock.nextEgg(1000, 9000, 20_000, 1, 3), "ya le toca: lo pone en cuanto funcione");
        assertEquals(9000, BreedingClock.nextEgg(5000, 9000, 4000, 0, 3), "un reloj hacia atrás no da más tiempo");
    }

    @Test
    void nextEggKnowsWhenItIsStoppedOrFull() {
        assertEquals(BreedingClock.STOPPED, BreedingClock.nextEgg(-1, 9000, 4000, 0, 3));
        assertEquals(BreedingClock.STOPPED, BreedingClock.nextEgg(1000, 0, 4000, 0, 3));
        assertEquals(BreedingClock.FULL, BreedingClock.nextEgg(1000, 9000, 4000, 3, 3));
    }

    @Test
    void caughtUpAddsOneEggPerCycleUpToTheCapacity() {
        int average = BreedingClock.average(8400, 18000);
        assertEquals(13200, average);
        assertEquals(1, BreedingClock.caughtUp(1, 3, 0, 9000, 8999, average), "aún no ha cumplido el primero");
        assertEquals(2, BreedingClock.caughtUp(1, 3, 0, 9000, 9000, average));
        assertEquals(2, BreedingClock.caughtUp(0, 3, 0, 9000, 9000 + 13200, average), "el primero y otro de media");
        assertEquals(3, BreedingClock.caughtUp(0, 3, 0, 9000, 9000 + 2 * 13200, average));
        assertEquals(3, BreedingClock.caughtUp(0, 3, 0, 9000, 1_000_000, average), "no pasa de la capacidad");
        assertEquals(2, BreedingClock.caughtUp(2, 3, -1, 9000, 1_000_000, average), "sin criar no pone");
    }

    @Test
    void ivsAndClock() {
        int[] ivs = {31, 31, 0, 31, 12, -1};
        assertEquals(3, BreedingClock.perfectIvs(ivs));
        assertEquals(105, BreedingClock.ivTotal(ivs));
        assertEquals("0:00", BreedingClock.clock(0));
        assertEquals("5:00", BreedingClock.clock(6000));
        assertEquals("1:02:03", BreedingClock.clock((3600 + 120 + 3) * 20L));
    }

    @Test
    void linksRoundTripTheirKey() {
        BreedingClock.Link link = new BreedingClock.Link("minecraft:overworld", -12, 64, 300);
        assertEquals("minecraft:overworld|-12|64|300", link.key());
        assertEquals(link, BreedingClock.Link.parse(link.key()));
        assertNull(BreedingClock.Link.parse("minecraft:overworld|1|2"));
        assertNull(BreedingClock.Link.parse("x|a|2|3"));
        assertNull(BreedingClock.Link.parse(null));
    }
}
