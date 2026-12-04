package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.challenge.ChallengeTier;
import com.chicoestudioso.caricraft.core.enchanting.EnchantingRules;
import com.chicoestudioso.caricraft.core.enchanting.InfuserGate;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
        // El máximo solo con las 15 estanterías (mesa a nivel 30): con 14 o 13, uno menos.
        assertEquals(4, EnchantingRules.maxLevelFor(5, 14));
        assertEquals(4, EnchantingRules.maxLevelFor(5, 13));
        assertEquals(2, EnchantingRules.maxLevelFor(3, 14));
        assertEquals(1, EnchantingRules.maxLevelFor(1, 14));
    }

    @Test
    void disenchantingCostsHalf() {
        assertEquals(6, EnchantingRules.disenchantCost(5, 1, 1.0));  // Afilado V: 11 / 2
        assertEquals(4, EnchantingRules.disenchantCost(1, 8, 1.0));  // Toque de seda: 8 / 2
        assertEquals(1, EnchantingRules.disenchantCost(1, 1, 1.0));
    }

    @Test
    void infuserOpensAtModerateNetherLevel() {
        ChallengeTier nether = InfuserGate.tierOf("nether");
        // Superficie, aunque el nivel sea alto: cerrado.
        assertFalse(InfuserGate.open(true, true, ChallengeTier.OVERWORLD, 25, nether, 10));
        // Infierno, pero aún flojos: cerrado.
        assertFalse(InfuserGate.open(true, true, ChallengeTier.NETHER, 9, nether, 10));
        // Infierno a nivel 10, o el Fin: abierto.
        assertTrue(InfuserGate.open(true, true, ChallengeTier.NETHER, 10, nether, 10));
        assertTrue(InfuserGate.open(true, true, ChallengeTier.END, 12, nether, 10));
        // Sin categorías solo cuenta el nivel; sin desafío, siempre abierto.
        assertTrue(InfuserGate.open(true, false, ChallengeTier.OVERWORLD, 10, nether, 10));
        assertFalse(InfuserGate.open(true, false, ChallengeTier.OVERWORLD, 3, nether, 10));
        assertTrue(InfuserGate.open(false, true, ChallengeTier.OVERWORLD, 1, nether, 10));
        // Un valor raro en la configuración vuelve al Infierno.
        assertEquals(ChallengeTier.NETHER, InfuserGate.tierOf("lava"));
        assertEquals(ChallengeTier.END, InfuserGate.tierOf("END"));
    }

    @Test
    void mendingIsASpecialEnchantmentThatCostsMore() {
        // Reparación: nivel 1, coste de yunque 4. Normal serían 5 niveles; como especial, por 4.
        assertEquals(5, EnchantingRules.infuseCost(1, 4, 0, 1.0));
        assertEquals(18, EnchantingRules.specialCost(1, 4, 0, 1.0, 4.0));
        assertEquals(4, EnchantingRules.specialLapis(1, 4.0));
        // Con otros encantamientos en el objeto sube, sin pasar del tope.
        assertEquals(26, EnchantingRules.specialCost(1, 4, 1, 1.0, 4.0));
        assertEquals(EnchantingRules.MAX_COST, EnchantingRules.specialCost(1, 4, 3, 1.0, 4.0));
        // El multiplicador general también cuenta, y uno por debajo de 1 no lo abarata.
        assertEquals(9, EnchantingRules.specialCost(1, 4, 0, 0.5, 4.0));
        assertEquals(5, EnchantingRules.specialCost(1, 4, 0, 1.0, 0.2));
        assertEquals(1, EnchantingRules.specialLapis(1, 0.5));
    }

    @Test
    void specialEnchantmentsNeedTheShelvesOrNothing() {
        assertEquals(1, EnchantingRules.specialMaxLevelFor(1, 15, 15));
        assertEquals(0, EnchantingRules.specialMaxLevelFor(1, 14, 15));
        assertEquals(0, EnchantingRules.specialMaxLevelFor(1, 0, 15));
        assertEquals(1, EnchantingRules.specialMaxLevelFor(1, 0, 0));
        // Más de 15 estanterías pedidas cuenta como 15; un especial de varios niveles se abre entero.
        assertEquals(3, EnchantingRules.specialMaxLevelFor(3, 15, 40));
    }
}
