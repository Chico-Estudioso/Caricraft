package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.challenge.PokemonCombat;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PokemonCombatTest {
    private static final PokemonCombat.Settings S = PokemonCombat.Settings.defaults();

    @Test
    void scaleFollowsTheMobsAtSeventyPercent() {
        assertEquals(1.0, PokemonCombat.scale(1.0, 0.7), 1e-9);
        assertEquals(1.7, PokemonCombat.scale(2.0, 0.7), 1e-9);
        assertEquals(1.0, PokemonCombat.scale(0.5, 0.7), 1e-9, "nunca baja de 1");
    }

    @Test
    void strongPokemonHitHardAndStartersHitSoft() {
        // Garchomp nivel 50 (ataque ~182) contra un zombi de nivel 10 en la Superficie (vida ×2,08).
        double garchomp = PokemonCombat.damage(50, 182, 100, PokemonCombat.scale(2.08, 0.7), 1.0, false, S);
        assertTrue(garchomp > 22 && garchomp < 26, "unos 24 por golpe: " + garchomp);
        // Inicial de nivel 15 (ataque ~35) contra un zombi de nivel 3 (vida ×1,24).
        double starter = PokemonCombat.damage(15, 35, 30, PokemonCombat.scale(1.24, 0.7), 1.0, false, S);
        assertTrue(starter > 1.9 && starter < 3, "unos 2–3 por golpe: " + starter);
        double boss = PokemonCombat.damage(50, 182, 100, 1.0, 1.0, true, S);
        assertEquals(PokemonCombat.damage(50, 182, 100, 1.0, 1.0, false, S) / 2, boss, 1e-9, "a los jefes, la mitad");
    }

    @Test
    void speedSetsTheCooldown() {
        assertEquals(40, PokemonCombat.cooldownTicks(0));
        assertEquals(30, PokemonCombat.cooldownTicks(100));
        assertEquals(16, PokemonCombat.cooldownTicks(400), "como mucho cada 0,8 s");
    }

    @Test
    void defenceReducesTheDamageTaken() {
        assertEquals(5, PokemonCombat.damageTaken(10, 115, 90, S), "10 × 100/215");
        assertEquals(8, PokemonCombat.damageTaken(10, 30, 20, S));
        assertEquals(9, PokemonCombat.damageTaken(10, 115, 90, new PokemonCombat.Settings(1, 0.7, 0.5, 2.0)), "con el doble");
        assertEquals(1, PokemonCombat.damageTaken(0.1, 300, 300, S), "al menos 1");
    }

    @Test
    void typesMatter() {
        assertEquals(1.5, PokemonCombat.effectiveness("minecraft:zombie", List.of("fire", "flying")));
        assertEquals(1.5, PokemonCombat.effectiveness("minecraft:skeleton", List.of("Fighting")));
        assertEquals(0.5, PokemonCombat.effectiveness("minecraft:zombie", List.of("poison")));
        assertEquals(1.0, PokemonCombat.effectiveness("minecraft:zombie", List.of("fire", "poison")), "se compensan");
        assertEquals(1.5, PokemonCombat.effectiveness("minecraft:drowned", List.of("electric")));
        assertEquals(1.5, PokemonCombat.effectiveness("minecraft:husk", List.of("water")));
        assertEquals(1.5, PokemonCombat.effectiveness("minecraft:witch", List.of("psychic")));
        assertEquals(1.5, PokemonCombat.effectiveness("minecraft:enderman", List.of("ghost")));
        assertEquals(1.5, PokemonCombat.effectiveness("minecraft:slime", List.of("ice")));
        assertEquals(1.0, PokemonCombat.effectiveness("minecraft:spider", List.of("water")));
    }
}
