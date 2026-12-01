package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.energy.EnergyRules;
import com.chicoestudioso.caricraft.core.energy.EnergyTier;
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
        assertEquals(16, rules.solar(true, 6000, false, false, false)); // mediodía
        assertEquals(64, rules.solar(true, 6000, false, false, true));  // avanzado ×4
        assertEquals(0, rules.solar(true, 18000, false, false, false)); // medianoche
        assertEquals(0, rules.solar(false, 6000, false, false, false)); // a cubierto
        assertEquals(5, rules.solar(true, 6000, true, false, false));   // lluvia: 30 %
        assertEquals(2, rules.solar(true, 6000, true, true, false));    // tormenta: 15 %
        assertTrue(rules.solar(true, 1000, false, false, false) < rules.solar(true, 4000, false, false, false));
        // Días que siguen: la hora vuelve a empezar.
        assertEquals(16, rules.solar(true, 24000L * 5 + 6000, false, false, false));
    }

    @Test
    void windLikesHeightOpenAirAndStorms() {
        EnergyRules rules = rules();
        assertEquals(20, rules.wind(110, 1.0, false, false));
        assertEquals(40, rules.wind(170, 1.0, false, false));
        assertEquals(50, rules.wind(400, 1.0, false, false));  // techo de ×2,5
        assertEquals(5, rules.wind(-30, 1.0, false, false));   // en una cueva, poco
        assertEquals(10, rules.wind(110, 0.5, false, false));  // medio tapado
        assertEquals(36, rules.wind(110, 1.0, false, true));   // tormenta ×1,8
        assertEquals(0, rules.wind(110, 0.0, false, false));
    }

    @Test
    void vibrationsRanchAndMill() {
        EnergyRules rules = rules();
        assertEquals(30, rules.vibration(1));
        assertEquals(450, rules.vibration(15));
        assertEquals(450, rules.vibration(99));
        assertEquals(600, rules.vibrationCap());
        // Rancho: 2 E/t por Pokémon, los eléctricos ×3, hasta 16.
        assertEquals(0, rules.ranch(0, 0));
        assertEquals(10, rules.ranch(5, 0));
        assertEquals(18, rules.ranch(5, 2));  // 3 × 2 + 2 eléctricos × 6
        assertEquals(32, rules.ranch(40, 0));
        assertEquals(96, rules.ranch(40, 40));
        // Molino: 16 E/t por molinero, hasta 4; el ánimo sube o baja un 25 % como mucho.
        assertEquals(0, rules.mill(0, 0));
        assertEquals(32, rules.mill(2, 0));
        assertEquals(64, rules.mill(9, 0));
        assertEquals(80, rules.mill(4, 10));
        assertEquals(48, rules.mill(4, -10));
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
        assertNull(EnergyTier.DIAMOND.next());
        assertEquals(4, EnergyTier.IRON.transfer() / EnergyTier.COPPER.transfer());
        assertEquals(EnergyTier.GOLD, EnergyTier.of("gold"));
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
