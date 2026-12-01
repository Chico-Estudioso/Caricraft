package com.chicoestudioso.caricraft.core.challenge;

import java.util.Collection;
import java.util.Map;
import java.util.Set;

/**
 * Reglas de los Pokémon que luchan en las noches del Desafío Dúo (Java puro para poder probarlas). Un Pokémon sacado
 * ataca a distancia a los mobs del desafío cercanos; su daño depende de su nivel y de su mejor ataque, sube con el
 * desafío (al 70 % de lo que sube la vida de los mobs) y cambia con la ventaja de tipo. Los mobs le quitan PS reales según
 * su defensa. Ver docs/CHALLENGE.md.
 */
public final class PokemonCombat {
    private PokemonCombat() {
    }

    /** Ajustes (bloque {@code challenge.pokemon} de la configuración). */
    public record Settings(double damageMultiplier, double scaleShare, double bossFactor, double takenMultiplier) {
        public static Settings defaults() {
            return new Settings(1.0, 0.7, 0.5, 1.0);
        }
    }

    /** Cuánto acompaña el Pokémon al refuerzo del desafío: {@code 1 + parte × (vida del mob − 1)}. */
    public static double scale(double mobHealthFactor, double share) {
        return 1 + Math.max(0, share) * Math.max(0, mobHealthFactor - 1);
    }

    /**
     * Daño de un golpe: {@code (2 + nivel × 0,15) × (mejor ataque / 100)^0,6 × escala × eficacia}, la mitad contra los jefes.
     */
    public static double damage(int level, int attack, int specialAttack, double scale, double effectiveness, boolean boss,
                                Settings settings) {
        double base = 2 + Math.max(1, level) * 0.15;
        double stat = Math.pow(Math.max(1, Math.max(attack, specialAttack)) / 100.0, 0.6);
        double value = base * stat * scale * effectiveness * settings.damageMultiplier();
        return boss ? value * settings.bossFactor() : value;
    }

    /** Ticks entre golpes: {@code 40 − Velocidad / 10} (2 s menos la velocidad), como poco 16 (0,8 s). */
    public static int cooldownTicks(int speed) {
        return (int) Math.max(16, Math.round(40 - Math.max(0, speed) / 10.0));
    }

    /** PS que pierde el Pokémon por un golpe de un mob: {@code daño × multiplicador × 100 / (100 + mejor defensa)}, al menos 1. */
    public static int damageTaken(double mobDamage, int defence, int specialDefence, Settings settings) {
        double value = Math.max(0, mobDamage) * settings.takenMultiplier() * 100.0 / (100.0 + Math.max(0, Math.max(defence, specialDefence)));
        return (int) Math.max(1, Math.round(value));
    }

    // ------------------------------------------------------------------ ventaja de tipo

    private static final Set<String> UNDEAD = Set.of("minecraft:zombie", "minecraft:husk", "minecraft:drowned", "minecraft:skeleton",
            "minecraft:stray");
    /** Tipos fuertes contra cada mob (además de los de los no muertos). */
    private static final Map<String, Set<String>> STRONG = Map.of(
            "minecraft:husk", Set.of("water"),
            "minecraft:drowned", Set.of("electric", "grass"),
            "minecraft:spider", Set.of("fire", "flying"),
            "minecraft:cave_spider", Set.of("fire", "flying"),
            "minecraft:witch", Set.of("psychic", "dark"),
            "minecraft:slime", Set.of("ice", "fire"),
            "minecraft:enderman", Set.of("ghost", "dark"));
    private static final Set<String> STRONG_VS_UNDEAD = Set.of("fire", "fighting");
    private static final Set<String> WEAK_VS_UNDEAD = Set.of("poison");

    /** ×1,5 si algún tipo del Pokémon tiene ventaja, ×0,5 si alguno no le hace casi nada (y ×1 si pasan las dos cosas). */
    public static double effectiveness(String mobEntity, Collection<String> types) {
        boolean strong = false;
        boolean weak = false;
        Set<String> extra = STRONG.getOrDefault(mobEntity, Set.of());
        boolean undead = UNDEAD.contains(mobEntity);
        for (String raw : types) {
            String type = raw.toLowerCase(java.util.Locale.ROOT);
            if (extra.contains(type) || (undead && STRONG_VS_UNDEAD.contains(type))) {
                strong = true;
            }
            if (undead && WEAK_VS_UNDEAD.contains(type)) {
                weak = true;
            }
        }
        if (strong == weak) {
            return 1.0;
        }
        return strong ? 1.5 : 0.5;
    }
}
