package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.compress.Compression;
import org.junit.jupiter.api.Test;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CompressionTest {
    @Test
    void eachTierHoldsNineOfThePrevious() {
        assertEquals(9, Compression.blocks(1));
        assertEquals(81, Compression.blocks(2));
        for (int tier = 2; tier <= Compression.TIERS; tier++) {
            assertEquals(Compression.blocks(tier - 1) * 9, Compression.blocks(tier));
        }
        assertEquals(387_420_489L, Compression.blocks(9));
    }

    @Test
    void idsAndNames() {
        assertEquals("compressed_cobblestone_3", Compression.id("cobblestone", 3));
        assertEquals("I", Compression.roman(1));
        assertEquals("IV", Compression.roman(4));
        assertEquals("IX", Compression.roman(9));
        assertEquals(Compression.BASES.size(), new HashSet<>(Compression.BASES).size(), "sin repetidos");
        assertThrows(IllegalArgumentException.class, () -> Compression.id("stone", 0));
        assertThrows(IllegalArgumentException.class, () -> Compression.blocks(10));
    }

    @Test
    void harderAndDarkerEachTier() {
        assertEquals(3.0F, Compression.hardness(2.0F, 1), 1e-6);
        assertEquals(11.0F, Compression.hardness(2.0F, 9), 1e-6);
        assertEquals(60.0F, Compression.resistance(6.0F, 9), 1e-6);
        assertEquals(3_600_000.0F, Compression.resistance(3_600_000.0F, 2), 1e-6);
        for (int tier = 2; tier <= Compression.TIERS; tier++) {
            assertTrue(Compression.hardness(1.0F, tier) > Compression.hardness(1.0F, tier - 1));
            assertTrue(Compression.shade(tier) < Compression.shade(tier - 1));
        }
        assertTrue(Compression.shade(9) > 0.5F, "el IX todavía se reconoce");
    }

    @Test
    void groupsDigits() {
        assertEquals("9", Compression.group(9));
        assertEquals("729", Compression.group(729));
        assertEquals("6 561", Compression.group(6_561));
        assertEquals("387 420 489", Compression.group(387_420_489L));
    }
}
