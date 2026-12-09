package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.company.Building;
import com.chicoestudioso.caricraft.core.company.BuildingPlan;
import com.chicoestudioso.caricraft.core.company.BuildingType;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BuildingPlanTest {

    @Test
    void needsListEverythingInOrderWithWhatThereIs() {
        List<BuildingPlan.Need> rows = BuildingPlan.needs(BuildingType.MINE, Map.of("stone", 40, "chest", 1));
        assertEquals(List.of("stone", "light", "chest"), rows.stream().map(BuildingPlan.Need::group).toList());
        assertTrue(rows.get(0).ok());
        assertFalse(rows.get(1).ok(), "falta la luz");
        assertEquals(0, rows.get(1).have());
        assertTrue(rows.get(2).ok());
        assertFalse(BuildingPlan.ready(BuildingType.MINE, Map.of("stone", 40, "chest", 1)));
        assertTrue(BuildingPlan.ready(BuildingType.MINE, Map.of("stone", 30, "chest", 1, "light", 2)));
    }

    @Test
    void groupsAddTheCapacityGroupOnlyOnce() {
        assertEquals(List.of("stone", "light", "chest"), BuildingPlan.groups(BuildingType.MINE));
        assertEquals(List.of("apricorn", "chest", "apricorn_tree"), BuildingPlan.groups(BuildingType.APRICORN_GROVE));
        for (BuildingType type : BuildingType.values()) {
            assertTrue(BuildingPlan.groups(type).size() <= 16, "el índice del grupo cabe en el paquete: " + type);
        }
    }

    @Test
    void capsGrowWithSize() {
        assertEquals(80, BuildingType.FARM.capacityCap(1));
        assertEquals(320, BuildingType.FARM.capacityCap(4));
        assertEquals(8, BuildingType.APRICORN_GROVE.capacityCap(1));
        assertEquals(16, BuildingType.APRICORN_GROVE.capacityCap(2));
        assertEquals(32, BuildingType.APRICORN_GROVE.capacityCap(9), "no pasa del tamaño máximo");
        assertEquals(2, BuildingType.NURSERY.capacityCap(1));
        assertEquals(-1, BuildingType.MINE.capacityCap(3), "la mina no tiene máximo");
        assertEquals("apricorn_tree", BuildingType.APRICORN_GROVE.capacityGroup());
    }

    @Test
    void reachKeepsWholeRingsThatFitInTheCap() {
        // Sin máximo o sin pasarse: toda la zona.
        BuildingPlan.Reach free = BuildingPlan.reach(new int[]{1, 3, 5, 9}, -1);
        assertEquals(3, free.ring());
        assertEquals(18, free.counted());
        assertFalse(free.limited());
        BuildingPlan.Reach fits = BuildingPlan.reach(new int[]{1, 3, 4}, 8);
        assertEquals(2, fits.ring());
        assertEquals(8, fits.counted());
        assertFalse(fits.limited());
        // Se pasa: anillos enteros hasta el máximo.
        BuildingPlan.Reach over = BuildingPlan.reach(new int[]{1, 3, 5, 9}, 8);
        assertTrue(over.limited());
        assertEquals(1, over.ring(), "el anillo 2 ya no cabe entero");
        assertEquals(4, over.counted());
        assertEquals(18, over.total());
        assertEquals(14, over.excess());
        // Ni el centro cabe: anillo 0 y no cuenta nada.
        BuildingPlan.Reach tiny = BuildingPlan.reach(new int[]{3, 2}, 2);
        assertEquals(0, tiny.ring());
        assertEquals(0, tiny.counted());
    }

    @Test
    void workReachAddsTheCanopyAndStaysInsideTheRadius() {
        BuildingPlan.Reach over = BuildingPlan.reach(new int[]{0, 2, 4, 2, 1, 1, 1, 1}, 8);
        assertEquals(3, over.ring());
        assertEquals(5, BuildingPlan.workReach(BuildingType.APRICORN_GROVE, 7, over), "los bonguris cuelgan 2 más allá del tronco");
        assertEquals(3, BuildingPlan.workReach(BuildingType.FARM, 6, over));
        assertEquals(4, BuildingPlan.workReach(BuildingType.APRICORN_GROVE, 4, over), "no pasa del radio");
        assertEquals(BuildingPlan.WHOLE, BuildingPlan.workReach(BuildingType.FARM, 6, BuildingPlan.reach(new int[]{1, 2}, 80)));
    }

    @Test
    void buildingKeepsItsReachAndLimitsTheWorkRadius() {
        Building grove = new Building("apricorn_grove", "minecraft:overworld", 0, 64, 0, true, 1, 8, 4);
        assertEquals(7, grove.radius());
        assertEquals(4, grove.workRadius());
        assertEquals(4, grove.withSize(2).reach(), "ampliar no borra el alcance hasta volver a mirarla");
        Building whole = grove.withState(true, 5, BuildingPlan.WHOLE);
        assertEquals(7, whole.workRadius());
        assertEquals(BuildingPlan.WHOLE, new Building("farm", "minecraft:overworld", 0, 64, 0, true, 2, 30).reach());
    }

    @Test
    void directionUsesMinecraftNorth() {
        assertEquals("n", BuildingPlan.direction(0, -5));
        assertEquals("s", BuildingPlan.direction(0, 5));
        assertEquals("e", BuildingPlan.direction(5, 0));
        assertEquals("w", BuildingPlan.direction(-5, 0));
        assertEquals("ne", BuildingPlan.direction(4, -4));
        assertEquals("sw", BuildingPlan.direction(-3, 3));
        assertEquals("here", BuildingPlan.direction(0, 0));
        assertEquals(2, BuildingPlan.ring(-2, 1));
    }
}
