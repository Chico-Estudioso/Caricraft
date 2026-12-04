package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.enchanting.OverMaxRules;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Encantamientos por encima del máximo con el yunque. */
class OverMaxRulesTest {
    @Test
    void capsFollowTheVanillaMax() {
        assertEquals(10, OverMaxRules.defaultCap(5), "Eficiencia V → hasta X");
        assertEquals(7, OverMaxRules.defaultCap(3), "Fortuna III → hasta VII");
        assertEquals(8, OverMaxRules.defaultCap(4), "Protección IV → hasta VIII");
        assertEquals(4, OverMaxRules.defaultCap(2), "Retroceso II → hasta IV");
        assertEquals(1, OverMaxRules.defaultCap(1), "Reparación y Toque de seda no suben");
        Map<String, Integer> overrides = new CaricraftConfig().workshop.overMaxLevels;
        assertEquals(5, OverMaxRules.cap("minecraft:lure", 3, overrides), "Atracción se queda en V");
        assertEquals(4, OverMaxRules.cap("minecraft:quick_charge", 3, overrides));
        assertEquals(7, OverMaxRules.cap("minecraft:fortune", 3, overrides));
        assertEquals(3, OverMaxRules.cap("x:y", 3, Map.of("x:y", 1)), "nunca por debajo del máximo normal");
        assertEquals(10, OverMaxRules.cap("x:y", 5, Map.of("x:y", 99)), "nunca por encima de X");
    }

    @Test
    void twoEqualAtOrAboveTheMaxGoUpOneWithAFixedCost() {
        // Fortuna: III + III → IV por 30; IV + IV → V por 35; de 5 en 5.
        assertTrue(OverMaxRules.isUpgrade(3, 3, 3, 7));
        assertEquals(4, OverMaxRules.merge(3, 3, 7));
        assertEquals(30, OverMaxRules.upgradeCost(3, 3, 30, 5));
        assertEquals(5, OverMaxRules.merge(4, 4, 7));
        assertEquals(35, OverMaxRules.upgradeCost(3, 4, 30, 5));
        assertEquals(40, OverMaxRules.upgradeCost(3, 5, 30, 5));
        assertEquals(45, OverMaxRules.upgradeCost(3, 6, 30, 5));
        // Eficiencia IX + IX → X por 50, y X + X se queda en X.
        assertEquals(50, OverMaxRules.upgradeCost(5, 9, 30, 5));
        assertEquals(10, OverMaxRules.merge(10, 10, 10));
        assertFalse(OverMaxRules.isUpgrade(10, 10, 5, 10));
    }

    @Test
    void belowTheMaxMinecraftDecidesAndHigherLevelsAreNeverCutDown() {
        assertFalse(OverMaxRules.involved(2, 2, 3, 7), "Fortuna II + II → III lo hace Minecraft");
        assertFalse(OverMaxRules.involved(1, 3, 3, 7));
        assertTrue(OverMaxRules.involved(3, 3, 3, 7));
        assertTrue(OverMaxRules.involved(5, 3, 3, 7), "Minecraft bajaría la V a III");
        assertEquals(5, OverMaxRules.merge(5, 3, 7), "se queda la V");
        assertEquals(6, OverMaxRules.merge(0, 6, 7), "un libro VI en un objeto limpio pasa tal cual");
        assertFalse(OverMaxRules.involved(1, 1, 1, 1), "los de nivel único no cambian");
    }
}
