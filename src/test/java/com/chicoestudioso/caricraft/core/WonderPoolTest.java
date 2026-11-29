package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.cobbleverse.CobbleverseService;
import com.chicoestudioso.caricraft.core.cobbleverse.WonderPool;
import com.chicoestudioso.caricraft.core.cobbleverse.WonderPool.Candidate;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Pool grande del intercambio prodigioso: todos los tipos, más básicas que finales y nada de finales a nivel bajo. */
class WonderPoolTest {
    private static final String[] TYPES = {"normal", "fire", "water", "grass", "electric", "ice", "fighting", "poison",
            "ground", "flying", "psychic", "bug", "rock", "ghost", "dragon", "dark", "steel", "fairy"};

    /** Una pool de ejemplo: por cada tipo, 6 básicas, 4 primeras evoluciones y 2 finales (con algún doble tipo). */
    private static WonderPool samplePool() {
        List<Candidate> list = new ArrayList<>();
        for (int t = 0; t < TYPES.length; t++) {
            for (int i = 0; i < 12; i++) {
                int stage = i < 6 ? 1 : i < 10 ? 2 : 3;
                List<String> types = i == 0 ? List.of(TYPES[t], TYPES[(t + 1) % TYPES.length]) : List.of(TYPES[t]);
                list.add(new Candidate(TYPES[t] + "_" + i, types, stage));
            }
        }
        return WonderPool.of(list);
    }

    @Test
    void everyTypeComesOutRoughlyEvenly() {
        WonderPool pool = samplePool();
        assertEquals(18, pool.typeCount());
        Random random = new Random(42);
        Map<String, Integer> byType = new HashMap<>();
        for (int i = 0; i < 18_000; i++) {
            Candidate c = pool.pick(50, random).orElseThrow();
            byType.merge(c.species().substring(0, c.species().indexOf('_')), 1, Integer::sum);
        }
        assertEquals(18, byType.size(), byType.toString());
        // Cada tipo, alrededor de 1.000 de 18.000 (con margen por los dobles tipos).
        byType.forEach((type, n) -> assertTrue(n > 700 && n < 1400, type + " = " + n));
    }

    @Test
    void lowLevelsOnlyGiveBasicFormsAndBasicsAreCommonest() {
        WonderPool pool = samplePool();
        Random random = new Random(7);
        for (int i = 0; i < 2000; i++) {
            assertEquals(1, pool.pick(8, random).orElseThrow().stage(), "a nivel 8 solo formas básicas");
            assertTrue(pool.pick(25, random).orElseThrow().stage() <= 2, "a nivel 25, como mucho la primera evolución");
        }
        int[] stages = new int[4];
        for (int i = 0; i < 9000; i++) {
            stages[pool.pick(60, random).orElseThrow().stage()]++;
        }
        assertTrue(stages[1] > stages[2] && stages[2] > stages[3], "básicas > primeras > finales: " + stages[1] + "/" + stages[2] + "/" + stages[3]);
        assertTrue(stages[3] > 0);
    }

    @Test
    void variedSpeciesAndSafeWhenEmpty() {
        WonderPool pool = samplePool();
        Random random = new Random(3);
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < 40_000; i++) {
            seen.add(pool.pick(40, random).orElseThrow().species());
        }
        assertEquals(pool.size(), seen.size(), "a la larga salen todas las especies");
        assertTrue(WonderPool.of(List.of()).pick(10, random).isEmpty());
    }

    @Test
    void inADuoTheOtherPlayersPokemonIsOnlySometimesChosen() {
        UUID alice = UUID.randomUUID();
        UUID bob = UUID.randomUUID();
        List<UUID> owners = List.of(bob, bob, alice);
        Random random = new Random(1);
        int fromBob = 0;
        for (int i = 0; i < 10_000; i++) {
            int index = CobbleverseService.pickFromPool(owners, alice, 0.25, random);
            if (index >= 0) {
                assertTrue(index == 0 || index == 1, "nunca el propio");
                fromBob++;
            }
        }
        assertTrue(fromBob > 2000 && fromBob < 3000, "≈25 %: " + fromBob);
        assertEquals(-1, CobbleverseService.pickFromPool(List.of(alice), alice, 1.0, random));
        assertEquals(-1, CobbleverseService.pickFromPool(owners, alice, 0.0, random));
    }
}
