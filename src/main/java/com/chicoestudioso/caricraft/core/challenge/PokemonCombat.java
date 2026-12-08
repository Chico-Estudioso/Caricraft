package com.chicoestudioso.caricraft.core.challenge;

import java.util.Collection;
import java.util.Map;
import java.util.Set;

/**
 * Reglas de los Pokémon que luchan en las noches del Desafío Dúo (Java puro para poder probarlas). Un Pokémon sacado
 * ataca a distancia a los mobs del desafío cercanos; su daño depende de su nivel y de su mejor ataque, sube con el
 * desafío (a la mitad de lo que sube la vida de los mobs) y cambia con la ventaja de tipo. Ayudan, pero no sustituyen al
 * jugador: un golpe nunca quita más de una parte de la vida del mob ({@link #capHit}). Los mobs le quitan PS reales según
 * su defensa. Ver docs/CHALLENGE.md.
 */
public final class PokemonCombat {
    private PokemonCombat() {
    }

    /** Ajustes (bloque {@code challenge.pokemon} de la configuración). */
    public record Settings(double damageMultiplier, double scaleShare, double bossFactor, double takenMultiplier, double maxHitShare,
                           double bossHitShare) {
        /** Con los topes por golpe por defecto (20 % de la vida; 4 % a los jefes). */
        public Settings(double damageMultiplier, double scaleShare, double bossFactor, double takenMultiplier) {
            this(damageMultiplier, scaleShare, bossFactor, takenMultiplier, 0.2, 0.04);
        }

        public static Settings defaults() {
            return new Settings(0.4, 0.5, 0.5, 1.0, 0.2, 0.04);
        }
    }

    /**
     * Tope de un golpe: como mucho {@code maxHitShare} de la vida máxima del mob ({@code bossHitShare} si es jefe), para que
     * ningún Pokémon, por fuerte que sea, tumbe a los mobs solo.
     */
    public static double capHit(double damage, double mobMaxHealth, boolean boss, Settings settings) {
        double share = boss ? settings.bossHitShare() : settings.maxHitShare();
        return Math.max(0, Math.min(damage, Math.max(1, mobMaxHealth) * share));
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

    /** Un movimiento que sabe el Pokémon: nombre de Cobblemon, tipo, si es físico y su potencia. */
    public record MoveOption(String name, String type, boolean physical, double power) {
    }

    /**
     * Movimiento con el que ataca: de los que hacen daño, uno de los mejores contra ese mob (potencia × mismo tipo ×
     * eficacia); entre los que se quedan a un 85 % del mejor, al azar, para que no repita siempre el mismo.
     *
     * @param roll número en [0, 1) para elegir entre los mejores
     * @return el movimiento, o {@code null} si no sabe ninguno que haga daño
     */
    public static MoveOption pickMove(java.util.List<MoveOption> moves, String mobEntity, Collection<String> pokemonTypes, double roll) {
        java.util.List<MoveOption> damaging = moves.stream().filter(m -> m.power() > 0).toList();
        if (damaging.isEmpty()) {
            return null;
        }
        double best = damaging.stream().mapToDouble(m -> expected(m, mobEntity, pokemonTypes)).max().orElse(0);
        java.util.List<MoveOption> top = damaging.stream().filter(m -> expected(m, mobEntity, pokemonTypes) >= best * 0.85).toList();
        return top.get(Math.min(top.size() - 1, (int) (Math.max(0, Math.min(0.999999, roll)) * top.size())));
    }

    private static double expected(MoveOption move, String mobEntity, Collection<String> pokemonTypes) {
        return move.power() * stab(move, pokemonTypes) * effectiveness(mobEntity, java.util.List.of(move.type()));
    }

    /** ×1,2 si el movimiento es de un tipo del Pokémon (como el bonus de mismo tipo de los juegos, pero más suave). */
    public static double stab(MoveOption move, Collection<String> pokemonTypes) {
        for (String type : pokemonTypes) {
            if (type.equalsIgnoreCase(move.type())) {
                return 1.2;
            }
        }
        return 1.0;
    }

    /**
     * Daño de un movimiento: el de siempre ({@link #damage}) con el ataque que toca (físico o especial), por
     * {@code (potencia / 70)^0,5} y el bonus de mismo tipo. Un movimiento de 70 de potencia de un tipo del Pokémon pega como
     * antes ×1,2; uno flojo (40), un 25 % menos; uno fuerte (120), un 30 % más.
     */
    public static double moveDamage(int level, int attack, int specialAttack, MoveOption move, Collection<String> pokemonTypes, double scale,
                                    double effectiveness, boolean boss, Settings settings) {
        int stat = move.physical() ? attack : specialAttack;
        double power = Math.pow(Math.max(10, Math.min(250, move.power())) / 70.0, 0.5);
        return damage(level, stat, stat, scale, effectiveness, boss, settings) * power * stab(move, pokemonTypes);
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
