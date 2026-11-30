package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.enchanting.EnchantingRules;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Infusor y Desencantador: costes razonables y estanterías como en la mesa de Minecraft. */
class EnchantingRulesTest {
    @Test
    void costsGrowWithLevelAndRarityButStayReasonable() {
        assertEquals(11, EnchantingRules.infuseCost(5, 1, 0, 1.0));  // Afilado V
        assertEquals(9, EnchantingRules.infuseCost(4, 1, 0, 1.0));   // Protección IV
        assertEquals(9, EnchantingRules.infuseCost(3, 2, 0, 1.0));   // Irrompibilidad III
        assertEquals(14, EnchantingRules.infuseCost(3, 4, 0, 1.0));  // Fortuna III
        assertEquals(8, EnchantingRules.infuseCost(1, 8, 0, 1.0));   // Toque de seda
        assertEquals(23, EnchantingRules.infuseCost(3, 8, 0, 1.0));  // Espinas III
        assertEquals(2, EnchantingRules.infuseCost(1, 1, 0, 1.0));   // Afilado I
        // Cada nivel más cuesta más.
        for (int level = 1; level < 5; level++) {
            assertTrue(EnchantingRules.infuseCost(level + 1, 1, 0, 1.0) > EnchantingRules.infuseCost(level, 1, 0, 1.0));
        }
        // Acumular encantamientos encarece: un objeto con tres ya puestos paga 6 niveles más.
        assertEquals(17, EnchantingRules.infuseCost(5, 1, 3, 1.0));
        // Nunca más de 30 niveles, ni menos de 1, con cualquier multiplicador.
        assertEquals(30, EnchantingRules.infuseCost(5, 8, 10, 2.0));
        assertEquals(1, EnchantingRules.infuseCost(1, 1, 0, 0.1));
        assertEquals(5, EnchantingRules.lapisCost(5));
    }

    @Test
    void bookshelvesLimitTheLevelLikeTheVanillaTable() {
        assertEquals(1, EnchantingRules.maxLevelFor(5, 0));
        assertEquals(2, EnchantingRules.maxLevelFor(5, 4));
        assertEquals(3, EnchantingRules.maxLevelFor(5, 8));
        assertEquals(5, EnchantingRules.maxLevelFor(5, 15));
        assertEquals(5, EnchantingRules.maxLevelFor(5, 40));
        assertEquals(1, EnchantingRules.maxLevelFor(1, 0));
        assertEquals(3, EnchantingRules.maxLevelFor(3, 15));
        assertEquals(2, EnchantingRules.maxLevelFor(3, 6));
    }

    @Test
    void disenchantingCostsHalf() {
        assertEquals(6, EnchantingRules.disenchantCost(5, 1, 1.0));  // Afilado V: 11 / 2
        assertEquals(4, EnchantingRules.disenchantCost(1, 8, 1.0));  // Toque de seda: 8 / 2
        assertEquals(1, EnchantingRules.disenchantCost(1, 1, 1.0));
    }
}
