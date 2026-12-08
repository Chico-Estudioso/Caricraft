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
    void strongPokemonHelpButStartersHitSoft() {
        // Garchomp nivel 50 (ataque ~182) contra un zombi de nivel 10 en la Superficie (vida ×1,4).
        double garchomp = PokemonCombat.damage(50, 182, 100, PokemonCombat.scale(1.4, S.scaleShare()), 1.0, false, S);
        assertTrue(garchomp > 6 && garchomp < 7.5, "unos 6,5 por golpe (antes 24): " + garchomp);
        // Inicial de nivel 15 (ataque ~35) contra un zombi de nivel 3 (vida ×1,12).
        double starter = PokemonCombat.damage(15, 35, 30, PokemonCombat.scale(1.12, S.scaleShare()), 1.0, false, S);
        assertTrue(starter > 0.8 && starter < 1.2, "más o menos 1 por golpe: " + starter);
        double boss = PokemonCombat.damage(50, 182, 100, 1.0, 1.0, true, S);
        assertEquals(PokemonCombat.damage(50, 182, 100, 1.0, 1.0, false, S) / 2, boss, 1e-9, "a los jefes, la mitad");
    }

    @Test
    void aHitNeverTakesMoreThanAFifthOfTheMob() {
        // Un legendario de nivel 100 contra un zombi de 32 de vida: como mucho 6,4 por golpe (5 golpes como poco).
        double huge = PokemonCombat.damage(100, 300, 300, 1.6, 1.5, false, S);
        assertTrue(huge > 6.4, "sin tope pegaría más: " + huge);
        assertEquals(6.4, PokemonCombat.capHit(huge, 32, false, S), 1e-9);
        // Contra un jefe de 144 de vida, como mucho un 4 %.
        assertEquals(144 * 0.04, PokemonCombat.capHit(huge, 144, true, S), 1e-9);
        // Si pega menos que el tope, no cambia.
        assertEquals(2.0, PokemonCombat.capHit(2.0, 32, false, S), 1e-9);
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

    @Test
    void picksTheBestDamagingMove() {
        var ember = new PokemonCombat.MoveOption("ember", "fire", false, 40);
        var scratch = new PokemonCombat.MoveOption("scratch", "normal", true, 40);
        var growl = new PokemonCombat.MoveOption("growl", "normal", false, 0);
        var flamethrower = new PokemonCombat.MoveOption("flamethrower", "fire", false, 90);
        List<String> charmander = List.of("fire");
        // Contra un zombi, el fuego es eficaz y del mismo tipo: Ascuas antes que Arañazo.
        assertEquals("ember", PokemonCombat.pickMove(List.of(scratch, ember, growl), "minecraft:zombie", charmander, 0.0).name());
        assertEquals("ember", PokemonCombat.pickMove(List.of(scratch, ember, growl), "minecraft:zombie", charmander, 0.99).name());
        // Lanzallamas gana a Ascuas; sin movimientos de daño, ninguno.
        assertEquals("flamethrower", PokemonCombat.pickMove(List.of(ember, flamethrower), "minecraft:zombie", charmander, 0.5).name());
        assertEquals(null, PokemonCombat.pickMove(List.of(growl), "minecraft:zombie", charmander, 0.5));
        // Dos parecidos: a veces uno y a veces otro.
        var tackle = new PokemonCombat.MoveOption("tackle", "normal", true, 40);
        assertEquals("scratch", PokemonCombat.pickMove(List.of(scratch, tackle), "minecraft:creeper", List.of("normal"), 0.1).name());
        assertEquals("tackle", PokemonCombat.pickMove(List.of(scratch, tackle), "minecraft:creeper", List.of("normal"), 0.9).name());
    }

    @Test
    void moveDamageUsesTheRightStatPowerAndStab() {
        var physical = new PokemonCombat.MoveOption("tackle", "normal", true, 70);
        var special = new PokemonCombat.MoveOption("swift", "normal", false, 70);
        double base = PokemonCombat.damage(30, 100, 100, 1, 1, false, S);
        // Con 70 de potencia y sin mismo tipo, como el golpe de siempre con ese ataque.
        assertEquals(base, PokemonCombat.moveDamage(30, 100, 50, physical, List.of("fire"), 1, 1, false, S), 1e-9);
        assertTrue(PokemonCombat.moveDamage(30, 100, 50, special, List.of("fire"), 1, 1, false, S) < base, "usa el ataque especial, más bajo");
        assertEquals(base * 1.2, PokemonCombat.moveDamage(30, 100, 50, physical, List.of("normal"), 1, 1, false, S), 1e-9);
        var strong = new PokemonCombat.MoveOption("hyperbeam", "normal", false, 150);
        assertTrue(PokemonCombat.moveDamage(30, 100, 100, strong, List.of("fire"), 1, 1, false, S) > base * 1.4);
    }
}
