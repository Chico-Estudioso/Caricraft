package com.chicoestudioso.caricraft.core.enchanting;

/**
 * Reglas del Infusor de encantamientos y del Desencantador del CariPhone: el jugador elige el encantamiento y su nivel
 * exacto, y paga experiencia y lapislázuli según el nivel y la rareza. Más barato que jugársela a la mesa normal (que
 * cuesta 30 niveles por un resultado al azar), pero sin regalar nada.
 *
 * <p>La rareza es el coste de yunque de Minecraft: 1 común (Afilado, Protección, Eficiencia, Poder), 2 poco común
 * (Irrompibilidad, Caída de pluma), 4 raro (Fortuna, Botín, Respiración) y 8 muy raro (Toque de seda, Infinidad, Espinas).
 */
public final class EnchantingRules {
    /** Estanterías que hacen falta para el nivel máximo, como en la mesa de Minecraft. */
    public static final int MAX_SHELVES = 15;
    /** Tope de niveles de experiencia de una sola infusión. */
    public static final int MAX_COST = 30;
    /** Niveles extra por cada encantamiento que ya tiene el objeto: acumular encantamientos sale más caro. */
    public static final int PER_EXISTING = 2;

    private EnchantingRules() {
    }

    /**
     * Nivel más alto que deja elegir la mesa con esas estanterías: el máximo del encantamiento solo con las 15 (la mesa a nivel
     * 30); con menos, la parte proporcional (redondeando hacia arriba) pero nunca el máximo; sin ninguna, nivel I.
     */
    public static int maxLevelFor(int enchantmentMax, int shelves) {
        if (enchantmentMax <= 1) {
            return 1;
        }
        int clamped = Math.max(0, Math.min(MAX_SHELVES, shelves));
        if (clamped >= MAX_SHELVES) {
            return enchantmentMax;
        }
        int level = (int) Math.ceil(enchantmentMax * clamped / (double) MAX_SHELVES);
        return Math.max(1, Math.min(enchantmentMax - 1, level));
    }

    /**
     * Niveles de experiencia por poner un encantamiento a {@code level}: nivel × (2 + rareza) × 0,75, más
     * {@link #PER_EXISTING} por cada encantamiento que ya tenga el objeto, multiplicado por {@code multiplier} y entre 1 y
     * {@link #MAX_COST}. Ejemplos con un objeto limpio: Afilado V 11, Protección IV 9, Irrompibilidad III 9, Fortuna III 14,
     * Toque de seda 8, Espinas III 23.
     */
    public static int infuseCost(int level, int anvilCost, int existingEnchantments, double multiplier) {
        double base = Math.max(1, level) * (2 + Math.max(1, anvilCost)) * 0.75 + PER_EXISTING * Math.max(0, existingEnchantments);
        return (int) Math.max(1, Math.min(MAX_COST, Math.round(base * Math.max(0.1, multiplier))));
    }

    /** Lapislázuli: uno por nivel del encantamiento. */
    public static int lapisCost(int level) {
        return Math.max(1, level);
    }

    /**
     * Encantamientos especiales (los de tesoro que la mesa no da, como Reparación): lo mismo que {@link #infuseCost} por
     * {@code specialMultiplier}, sin pasar de {@link #MAX_COST}. Con el multiplicador de serie (4), Reparación cuesta 18
     * niveles en un objeto limpio.
     */
    public static int specialCost(int level, int anvilCost, int existingEnchantments, double multiplier, double specialMultiplier) {
        return infuseCost(level, anvilCost, existingEnchantments, multiplier * Math.max(1, specialMultiplier));
    }

    /** Lapislázuli de un encantamiento especial: el normal por {@code specialMultiplier} (redondeando hacia arriba). */
    public static int specialLapis(int level, double specialMultiplier) {
        return (int) Math.ceil(lapisCost(level) * Math.max(1, specialMultiplier));
    }

    /** Nivel más alto que deja elegir la mesa para un encantamiento especial: todos con las estanterías pedidas, si no ninguno. */
    public static int specialMaxLevelFor(int enchantmentMax, int shelves, int neededShelves) {
        return shelves >= Math.max(0, Math.min(MAX_SHELVES, neededShelves)) ? Math.max(1, enchantmentMax) : 0;
    }

    /** Niveles por pasar un encantamiento a un libro: la mitad de lo que costaría ponerlo en un objeto limpio. */
    public static int disenchantCost(int level, int anvilCost, double multiplier) {
        return Math.max(1, (int) Math.ceil(infuseCost(level, anvilCost, 0, multiplier) / 2.0));
    }
}
