package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.company.Building;
import com.chicoestudioso.caricraft.core.company.BuildingType;
import com.chicoestudioso.caricraft.core.company.Companion;
import com.chicoestudioso.caricraft.core.company.DefenseRules;
import com.chicoestudioso.caricraft.core.company.TownDefense;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VillageDefenseTest {
    @Test
    void everyThirdChallengeNightIsARaid() {
        TownDefense d = new TownDefense();
        assertFalse(DefenseRules.nightStarted(d, 3, true, 5));
        assertEquals(DefenseRules.Outcome.NONE, DefenseRules.nightEnded(d, 3, true));
        assertEquals(1, DefenseRules.nightsUntilRaid(d));
        assertFalse(DefenseRules.nightStarted(d, 6, true, 5));
        assertEquals(DefenseRules.Outcome.ANNOUNCE, DefenseRules.nightEnded(d, 6, true), "se avisa al acabar la segunda");
        assertEquals(0, DefenseRules.nightsUntilRaid(d));
        assertTrue(DefenseRules.nightStarted(d, 9, true, 5), "la tercera es un asedio");
        assertTrue(d.raidTonight(9));
        d.raidEngaged = true;
        d.raidDeaths = 2;
        assertEquals(DefenseRules.Outcome.WON, DefenseRules.nightEnded(d, 10, true), "3 de 5 en pie = 60 % (al amanecer ya es otro día)");
        assertEquals(9, d.lastRaidDay);
        assertFalse(d.lastRaidFlawless);
        assertEquals(-1, d.raidDay);
        assertFalse(DefenseRules.nightStarted(d, 12, true, 5), "vuelve a empezar la cuenta");
    }

    @Test
    void raidsCanBeLostOrFoughtAlone() {
        TownDefense d = new TownDefense();
        d.raidNext = true;
        assertTrue(DefenseRules.nightStarted(d, 1, true, 4));
        d.raidEngaged = true;
        d.raidDeaths = 2;
        assertEquals(DefenseRules.Outcome.LOST, DefenseRules.nightEnded(d, 1, true), "2 de 4 es menos del 60 %");
        d.raidNext = true;
        assertTrue(DefenseRules.nightStarted(d, 4, true, 4));
        assertEquals(DefenseRules.Outcome.ALONE, DefenseRules.nightEnded(d, 4, true), "sin nadie del dúo cerca");
        d.raidNext = true;
        assertTrue(DefenseRules.nightStarted(d, 7, true, 3));
        d.raidEngaged = true;
        assertEquals(DefenseRules.Outcome.WON, DefenseRules.nightEnded(d, 7, true));
        assertTrue(d.lastRaidFlawless);
    }

    @Test
    void noRaidsWithoutInaugurationOrVillagers() {
        TownDefense d = new TownDefense();
        for (int i = 0; i < 5; i++) {
            assertFalse(DefenseRules.nightStarted(d, i, false, 5));
            assertEquals(DefenseRules.Outcome.NONE, DefenseRules.nightEnded(d, i, false));
        }
        d.raidNext = true;
        assertFalse(DefenseRules.nightStarted(d, 9, true, 0), "sin aldeanos no hay asedio");
    }

    @Test
    void healCostAndWaves() {
        assertEquals(0, DefenseRules.healCost(0, false));
        assertEquals(10, DefenseRules.healCost(3, false), "mínimo 10");
        assertEquals(20, DefenseRules.healCost(20, false), "10 corazones × 2");
        assertEquals(40, DefenseRules.healCost(20, true), "el doble en un asedio");
        assertEquals(3, DefenseRules.waveSize(1));
        assertEquals(5, DefenseRules.waveSize(10));
        assertEquals(8, DefenseRules.waveSize(40));
        assertEquals(200, DefenseRules.raidReward(10));
    }

    @Test
    void graveyardNeedsSoilFencesAndLight() {
        Map<String, Integer> missing = BuildingType.GRAVEYARD.missing(Map.of("soil", 12, "fence", 2));
        assertEquals(Map.of("fence", 2, "light", 1), missing);
        assertTrue(BuildingType.GRAVEYARD.missing(Map.of("soil", 9, "fence", 4, "light", 1)).isEmpty());
        Building yard = new Building("graveyard", "minecraft:overworld", 10, 64, 10, true);
        assertTrue(yard.contains("minecraft:overworld", 14, 64, 6));
        assertFalse(yard.contains("minecraft:overworld", 20, 64, 10));
        assertFalse(yard.contains("minecraft:the_nether", 10, 64, 10));
    }

    @Test
    void fallenCompanionsWaitForRevival() {
        Companion c = new Companion(UUID.randomUUID(), "Lucía", true, 7);
        c.fall("minecraft:overworld", 1, 64, 2);
        assertTrue(c.fallen());
        assertTrue(c.injured(Long.MAX_VALUE - 1), "no vuelve sola");
        c.revive();
        assertFalse(c.fallen());
        assertFalse(c.injured(0));
    }
}
