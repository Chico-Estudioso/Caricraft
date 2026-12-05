package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.energy.EnergyRules;
import com.chicoestudioso.caricraft.core.energy.CubeStructure;
import com.chicoestudioso.caricraft.core.energy.EnergyTier;
import com.chicoestudioso.caricraft.core.energy.HeatSource;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Caritech: generadores, mejoras y reparto de energía por los cables. */
class EnergyRulesTest {
    private static EnergyRules rules() {
        return new EnergyRules(new CaricraftConfig().validated().caritech);
    }

    @Test
    void solarFollowsTheSunAndTheWeather() {
        EnergyRules rules = rules();
        assertEquals(128, rules.solar(true, 6000, false, false, false)); // mediodía
        assertEquals(512, rules.solar(true, 6000, false, false, true));  // avanzado ×4
        assertEquals(2048, rules.solar(true, 6000, false, false, EnergyRules.SOLAR_ELITE, 0)); // élite ×16
        assertEquals(0, rules.solar(true, 18000, false, false, false)); // medianoche
        assertEquals(0, rules.solar(false, 6000, false, false, false)); // a cubierto
        assertEquals(38, rules.solar(true, 6000, true, false, false));  // lluvia: 30 %
        assertEquals(19, rules.solar(true, 6000, true, true, false));   // tormenta: 15 %
        assertTrue(rules.solar(true, 1000, false, false, false) < rules.solar(true, 4000, false, false, false));
        // Días que siguen: la hora vuelve a empezar.
        assertEquals(128, rules.solar(true, 24000L * 5 + 6000, false, false, false));
    }

    @Test
    void lunarPanelWorksAtNightWithTheMoon() {
        EnergyRules rules = rules();
        assertEquals(1024, rules.lunar(true, 18000, 0, false, false, 0)); // medianoche con luna llena
        assertEquals(102, rules.lunar(true, 18000, 4, false, false, 0));  // luna nueva: 10 %
        assertEquals(512, rules.lunar(true, 18000, 2, false, false, 0));  // cuarto: 50 %
        assertEquals(0, rules.lunar(true, 6000, 0, false, false, 0));     // de día
        assertEquals(0, rules.lunar(false, 18000, 0, false, false, 0));   // a cubierto
        assertEquals(307, rules.lunar(true, 18000, 0, true, false, 0));   // lluvia: 30 %
        assertTrue(rules.lunar(true, 13000, 0, false, false, 0) < rules.lunar(true, 16000, 0, false, false, 0));
        // La eficiencia recupera parte del mal tiempo, como en el solar.
        assertTrue(rules.lunar(true, 18000, 0, true, false, 4) > 307);
    }

    @Test
    void windLikesHeightOpenAirAndStorms() {
        EnergyRules rules = rules();
        assertEquals(160, rules.wind(110, 1.0, false, false));
        assertEquals(320, rules.wind(170, 1.0, false, false));
        assertEquals(400, rules.wind(400, 1.0, false, false));  // techo de ×2,5
        assertEquals(40, rules.wind(-30, 1.0, false, false));   // en una cueva, poco
        assertEquals(80, rules.wind(110, 0.5, false, false));   // medio tapado
        assertEquals(288, rules.wind(110, 1.0, false, true));   // tormenta ×1,8
        assertEquals(0, rules.wind(110, 0.0, false, false));
    }

    @Test
    void vibrationsRanchAndMill() {
        EnergyRules rules = rules();
        assertEquals(240, rules.vibration(1));
        assertEquals(3600, rules.vibration(15));
        assertEquals(3600, rules.vibration(99));
        assertEquals(4800, rules.vibrationCap());
        // Rancho: 16 E/t por Pokémon, los eléctricos ×3, hasta 16.
        assertEquals(0, rules.ranch(0, 0));
        assertEquals(80, rules.ranch(5, 0));
        assertEquals(144, rules.ranch(5, 2));  // 3 × 16 + 2 eléctricos × 48
        assertEquals(256, rules.ranch(40, 0));
        assertEquals(768, rules.ranch(40, 40));
        // Molino: 128 E/t por molinero, hasta 4; el ánimo sube o baja un 25 % como mucho.
        assertEquals(0, rules.mill(0, 0));
        assertEquals(256, rules.mill(2, 0));
        assertEquals(512, rules.mill(9, 0));
        assertEquals(640, rules.mill(4, 10));
        assertEquals(384, rules.mill(4, -10));
    }

    @Test
    void thermoNeedsHeatAndColdBalanced() {
        EnergyRules rules = rules();
        assertEquals(4096, rules.thermo(12, 12, 0));  // equilibrado: el máximo
        assertEquals(4096, rules.thermo(30, 30, 0));  // de más no da más
        assertEquals(2048, rules.thermo(12, 6, 0));   // rinde según el lado que menos tiene
        assertEquals(2048, rules.thermo(6, 40, 0));
        assertEquals(0, rules.thermo(0, 20, 0));      // solo frío: nada
        assertEquals(0, rules.thermo(20, 0, 0));      // solo calor: nada
        // Con eficiencia llega al máximo con menos: 12 → 10 → 8 → 6 → 4.
        assertEquals(12, rules.thermoTarget(0));
        assertEquals(4, rules.thermoTarget(4));
        assertEquals(4096, rules.thermo(4, 4, 4));
        // Tres fuentes de lava y dos bloques de hielo azul: el máximo también en el Nether.
        int heat = 3 * HeatSource.LAVA_SOURCE.heat();
        int cold = 2 * HeatSource.BLUE_ICE.cold();
        assertEquals(4096, rules.thermo(heat, cold, 0));
    }

    @Test
    void hydroTurbineCountsTheWaterfall() {
        EnergyRules rules = rules();
        assertEquals(0, rules.hydro(0, 0));
        assertEquals(2560, rules.hydro(10, 0));
        assertEquals(8192, rules.hydro(32, 0));
        assertEquals(8192, rules.hydro(100, 0));   // tope de 32 bloques
        assertEquals(48, rules.hydroMaxBlocks(4));
        assertEquals(12_288, rules.hydro(100, 4)); // con 4 de eficiencia, 48 bloques
    }

    @Test
    void voltDynamoUsesElectricLevels() {
        EnergyRules rules = rules();
        assertEquals(0, rules.dynamo(new int[0], false, 0));
        assertEquals(0, rules.dynamo(null, false, 0));
        assertEquals(2000, rules.dynamo(new int[]{100}, false, 0));
        assertEquals(3000, rules.dynamo(new int[]{50, 100}, false, 0));
        // Cuentan los 4 de más nivel.
        assertEquals(8000, rules.dynamo(new int[]{100, 100, 100, 100, 100}, false, 0));
        assertEquals(7200, rules.dynamo(new int[]{10, 100, 100, 80, 80}, false, 0));
        assertEquals(3000, rules.dynamo(new int[]{100}, true, 0)); // tormenta ×1,5
        // Uno más por módulo de eficiencia.
        assertEquals(10_000, rules.dynamo(new int[]{100, 100, 100, 100, 100}, false, 1));
    }

    @Test
    void boilerAndStarCoreFuel() {
        EnergyRules rules = rules();
        assertEquals(409_600, rules.boilerEnergyPerFuel(1600, 0));      // un carbón
        assertEquals(5_120_000, rules.boilerEnergyPerFuel(20_000, 0));  // un cubo de lava
        assertEquals(1_024_000, rules.boilerEnergyPerFuel(1600, 4));    // con 4 de eficiencia, 60 % menos gasto
        assertEquals(24_000, rules.starCoreTicksPerStar(0));            // un día de Minecraft
        assertEquals(60_000, rules.starCoreTicksPerStar(4));
        // La caldera y el núcleo suben solo un 12,5 % por módulo de velocidad (×1,5 con cuatro).
        long heavy = rules.config().heavySpeedBonus == 0.125 ? rules.boosted(131_072, 4, 0.125) : -1;
        assertEquals(196_608, heavy);
        assertTrue(heavy <= EnergyTier.STELLAR.transfer(), "cabe por un cable estelar");
    }

    @Test
    void upgradesAndTiers() {
        EnergyRules rules = rules();
        assertEquals(16, rules.boosted(16, 0));
        assertEquals(24, rules.boosted(16, 1));
        assertEquals(48, rules.boosted(16, 4));
        assertEquals(48, rules.boosted(16, 9)); // tope de 4
        assertEquals(10_000, rules.capacity(10_000, 0));
        assertEquals(50_000, rules.capacity(10_000, 4));
        assertEquals(EnergyTier.IRON, EnergyTier.COPPER.next());
        assertEquals(EnergyTier.NETHERITE, EnergyTier.DIAMOND.next());
        assertEquals(EnergyTier.STELLAR, EnergyTier.NETHERITE.next());
        assertNull(EnergyTier.STELLAR.next());
        for (EnergyTier tier : EnergyTier.values()) {
            if (tier.next() != null) {
                assertEquals(4, tier.next().transfer() / tier.transfer(), "cada nivel mueve cuatro veces más");
            }
        }
        assertEquals(512, EnergyTier.COPPER.transfer());
        assertEquals(524_288, EnergyTier.STELLAR.transfer());
        assertEquals(EnergyTier.GOLD, EnergyTier.of("gold"));
        assertEquals(EnergyTier.STELLAR, EnergyTier.of("stellar"));
    }

    @Test
    void cubeStructureFindsTheCasing() {
        java.util.Set<String> casings = new java.util.HashSet<>();
        // Controlador en (0, 0, 0); cubo con centro en (1, 0, 0): el controlador en el centro de su cara oeste.
        for (int x = 0; x <= 2; x++) {
            for (int y = -1; y <= 1; y++) {
                for (int z = -1; z <= 1; z++) {
                    if (x != 0 || y != 0 || z != 0) {
                        casings.add(x + "," + y + "," + z);
                    }
                }
            }
        }
        CubeStructure.Lookup lookup = (x, y, z) -> casings.contains(x + "," + y + "," + z);
        assertArrayEquals(new int[]{1, 0, 0}, CubeStructure.find(0, 0, 0, lookup));
        assertEquals(0, CubeStructure.missing(0, 0, 0, lookup));
        // Falta una carcasa (incluido el centro del cubo): no está formado y el aviso dice cuántas faltan.
        casings.remove("1,0,0");
        assertNull(CubeStructure.find(0, 0, 0, lookup));
        assertEquals(1, CubeStructure.missing(0, 0, 0, lookup));
        casings.remove("2,1,1");
        assertEquals(2, CubeStructure.missing(0, 0, 0, lookup));
        // El controlador en una esquina no forma nada.
        assertNull(CubeStructure.find(0, 1, 1, lookup));
        // Nada alrededor: faltan las 26.
        assertEquals(26, CubeStructure.missing(50, 50, 50, (x, y, z) -> false));
    }

    @Test
    void cablesShareFairly() {
        // Tres máquinas: una pide poco y lo que le sobra va a las otras dos.
        long[] given = EnergyRules.distribute(300, new long[]{50, 1000, 1000});
        assertArrayEquals(new long[]{50, 125, 125}, given);
        // Hay de sobra: cada una recibe lo que pide.
        assertArrayEquals(new long[]{10, 20}, EnergyRules.distribute(1000, new long[]{10, 20}));
        // Nada que repartir o nadie que lo quiera.
        assertArrayEquals(new long[]{0, 0}, EnergyRules.distribute(0, new long[]{10, 20}));
        assertEquals(0, EnergyRules.distribute(100, new long[0]).length);
        // Nunca se reparte más de lo que hay.
        long[] odd = EnergyRules.distribute(100, new long[]{100, 100, 100});
        assertEquals(100, Arrays.stream(odd).sum());
    }
}
