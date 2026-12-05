package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.caritech.FurnaceFunction;
import com.chicoestudioso.caricraft.core.caritech.FurnaceRules;
import com.chicoestudioso.caricraft.core.caritech.FurnaceTier;
import com.chicoestudioso.caricraft.core.energy.EnergyRules;
import com.chicoestudioso.caricraft.core.energy.UpgradeKind;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Módulos de Caritech (eficiencia y alcance en los generadores) y hornos por niveles. */
class CaritechModulesTest {
    private final CaricraftConfig.CaritechConfig config = new CaricraftConfig.CaritechConfig();
    private final EnergyRules rules = new EnergyRules(config);
    private final FurnaceRules furnaces = new FurnaceRules(rules);

    @Test
    void efficiencySavesUpToSixtyPercent() {
        assertEquals(1.0, rules.efficiencyCost(0), 1e-9);
        assertEquals(0.85, rules.efficiencyCost(1), 1e-9);
        assertEquals(0.4, rules.efficiencyCost(4), 1e-9);
        assertEquals(0.4, rules.efficiencyCost(99), 1e-9);
        assertEquals(1600, rules.efficient(1600, 0));
        assertEquals(640, rules.efficient(1600, 4));
        assertEquals(1, rules.efficient(1, 4));
        assertEquals(0, rules.efficient(0, 4));
    }

    @Test
    void windTurbineTellsItsHeightLimits() {
        // Sin módulos: el mínimo hasta Y 65 y el máximo (×2,5) desde Y 200.
        assertEquals(200, rules.windTopY(0));
        assertEquals(65, rules.windBottomY(0));
        assertEquals(2.5, rules.windHeight(200, 0), 1e-9);
        assertEquals(2.5, rules.windHeight(320, 0), 1e-9);
        assertEquals(0.25, rules.windHeight(60, 0), 1e-9);
        // Cada módulo de eficiencia baja el máximo 25 bloques.
        assertEquals(175, rules.windTopY(1));
        assertEquals(100, rules.windTopY(4));
        assertEquals(2.5, rules.windHeight(100, 4), 1e-9);
        assertTrue(rules.wind(120, 1.0, false, false, 2) > rules.wind(120, 1.0, false, false, 0));
        // El de siempre no cambia.
        assertEquals(rules.wind(140, 0.8, true, false), rules.wind(140, 0.8, true, false, 0));
        assertEquals(400, rules.wind(200, 1.0, false, false));
    }

    @Test
    void solarEfficiencyHelpsAtDawnAndInTheRainButNotAtNight() {
        long dawn = 600;
        assertTrue(rules.solar(true, dawn, false, false, false, 4) > rules.solar(true, dawn, false, false, false, 0));
        assertTrue(rules.solar(true, 6000, true, false, false, 2) > rules.solar(true, 6000, true, false, false, 0));
        assertEquals(rules.solar(true, 6000, false, false, false, 0), rules.solar(true, 6000, false, false, false, 4));
        assertEquals(0, rules.solar(true, 18_000, false, false, false, 4));
        assertEquals(0, rules.solar(false, 6000, false, false, false, 4));
    }

    @Test
    void rangeAndEfficiencyForTheOtherGenerators() {
        assertEquals(8, rules.vibrationRadius(0));
        assertEquals(12, rules.vibrationRadius(2));
        assertEquals(16, rules.vibrationRadius(4));
        assertEquals(16, rules.vibrationRadius(10));
        assertEquals(4800, rules.vibrationCap(0));
        assertEquals(14_400, rules.vibrationCap(4));
        assertEquals(8, rules.ranchRadius(0));
        assertEquals(16, rules.ranchRadius(4));
        assertEquals(16, rules.ranchMaxPokemon(0));
        assertEquals(32, rules.ranchMaxPokemon(4));
        assertEquals(rules.ranch(16, 0), rules.ranch(30, 0));
        assertTrue(rules.ranch(30, 0, 4) > rules.ranch(30, 0, 0));
        assertEquals(512, rules.mill(4, 0));
        assertEquals(Math.round(512 * 1.6), rules.mill(4, 0, 4));
        assertEquals("EfficiencyUpgrades", UpgradeKind.EFFICIENCY.nbtKey());
        assertEquals("SpeedUpgrades", UpgradeKind.SPEED.nbtKey());
    }

    @Test
    void furnaceTiersGetFasterAndWider() {
        FurnaceTier previous = null;
        for (FurnaceTier tier : FurnaceTier.values()) {
            assertTrue(tier.ticks() < FurnaceTier.VANILLA_TICKS);
            if (previous != null) {
                assertTrue(tier.ticks() < previous.ticks());
                assertTrue(tier.lanes() >= previous.lanes());
                assertEquals(previous, tier.previous());
                assertEquals(tier, previous.next());
            }
            previous = tier;
        }
        assertNull(FurnaceTier.COPPER.previous());
        assertNull(FurnaceTier.NETHERITE.next());
        assertEquals(3, FurnaceTier.COPPER.lanes());
        assertEquals(FurnaceTier.MAX_LANES, FurnaceTier.NETHERITE.lanes());
        assertTrue(FurnaceTier.OBSIDIAN.lanes() < FurnaceTier.NETHERITE.lanes());
        assertEquals(FurnaceTier.OBSIDIAN, FurnaceTier.of("obsidian"));
        assertEquals(1.25, FurnaceTier.COPPER.speed(), 1e-9);
        assertEquals(20.0, FurnaceTier.NETHERITE.speed(), 1e-9);
        assertEquals(4, FurnaceRules.lanes(FurnaceTier.IRON, FurnaceFunction.FACTORY));
        assertEquals(1, FurnaceRules.lanes(FurnaceTier.IRON, FurnaceFunction.FUEL));
        assertEquals(0, FurnaceRules.lanes(FurnaceTier.IRON, FurnaceFunction.GENERATOR));
        assertEquals(FurnaceFunction.FUEL, FurnaceFunction.of("rubbish"));
    }

    @Test
    void furnaceSpeedFuelAndEnergy() {
        // Hierro: 120 ticks por objeto; con 2 módulos de velocidad (+100 %), 60.
        assertEquals(120, furnaces.realTicks(FurnaceTier.IRON, 0, 200));
        assertEquals(60, furnaces.realTicks(FurnaceTier.IRON, 2, 200));
        // El combustible va al mismo ritmo: un carbón (1.600) sigue fundiendo 8 objetos; con eficiencia, más.
        assertEquals(8.0, furnaces.itemsPerFuel(1600, 0), 1e-9);
        assertEquals(20.0, furnaces.itemsPerFuel(1600, 4), 1e-9);
        assertEquals(furnaces.speed(FurnaceTier.GOLD, 1), furnaces.fuelPerTick(FurnaceTier.GOLD, 1, 0), 1e-9);
        assertTrue(furnaces.fuelPerTick(FurnaceTier.GOLD, 1, 2) < furnaces.fuelPerTick(FurnaceTier.GOLD, 1, 0));
        // Fábrica: 1.000 E por objeto normal (5 E por tick de horno), menos con eficiencia.
        assertEquals(1000, furnaces.energyPerItem(200, 0));
        assertEquals(500, furnaces.energyPerItem(100, 0));
        assertEquals(400, furnaces.energyPerItem(200, 4));
        assertEquals(5, furnaces.energyForStep(1.0, 0));
        assertEquals(1, furnaces.energyForStep(0.01, 4));
        assertEquals(0, furnaces.energyForStep(0, 0));
        // Generador: 16 E por tick de combustible; un carbón da 25.600 E (con eficiencia, más) y el nivel solo cambia el ritmo.
        assertEquals(25_600, furnaces.generatorEnergyPerFuel(1600, 0));
        assertEquals(64_000, furnaces.generatorEnergyPerFuel(1600, 4));
        assertEquals(20, furnaces.generatorRate(FurnaceTier.COPPER, 0));
        assertEquals(320, furnaces.generatorRate(FurnaceTier.NETHERITE, 0));
    }

    @Test
    void factorySplitsTheInputBetweenLanes() {
        Object[] items = {"iron_ore", null, null, null};
        int[] counts = {64, 0, 0, 0};
        List<FurnaceRules.Move> moves = FurnaceRules.balance(items, counts);
        assertEquals(List.of(new FurnaceRules.Move(0, 1, 32), new FurnaceRules.Move(0, 2, 16), new FurnaceRules.Move(1, 3, 16)), moves);
        // Con uno solo no se parte; las líneas llenas no se tocan.
        assertEquals(List.of(), FurnaceRules.balance(new Object[]{"sand", null}, new int[]{1, 0}));
        assertEquals(List.of(), FurnaceRules.balance(new Object[]{"sand", "clay"}, new int[]{40, 3}));
    }
}
