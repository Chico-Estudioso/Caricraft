package com.chicoestudioso.caricraft.core.cobbleverse;

/**
 * Lo que paga el CobbleCentro (en CobbleDollars) por un Pokémon del equipo o del PC.
 * <pre>
 * precio máximo × calidad × rareza × variocolor × legendario × multiplicador
 *   calidad     = (nivel / 100 + IV totales / 186 + EV) / 3   → las tres cosas cuentan lo mismo
 *   EV          = EV totales / 510, solo si pasan de {@code evMinTotal} (200); si no, 0
 *   rareza      = 1 + 3 × (1 − ratio de captura / 255)        → de ×1 (común) a ×4 (muy raro)
 *   variocolor  = ×10
 *   legendario  = ×5 (solo si se permite venderlos)
 * </pre>
 * Un Pokémon de nivel 100 sin IV ni EV vale un tercio del máximo; con 6 IV perfectos, dos tercios; y con además más de
 * 200 EV, lo que le toque por ellos (todo con 510). Los EV de ir subiendo de nivel no llegan a contar. Se redondea a decenas.
 */
public final class PokemonPricing {
    /**
     * Datos del Pokémon que importan para el precio.
     *
     * @param evTotal EV totales (de 0 a 510)
     */
    public record PokemonInfo(String species, int level, int catchRate, int ivTotal, int evTotal, boolean shiny, boolean legendary) {
        /** Sin EV (para lo que no los mira). */
        public PokemonInfo(String species, int level, int catchRate, int ivTotal, boolean shiny, boolean legendary) {
            this(species, level, catchRate, ivTotal, 0, shiny, legendary);
        }
    }

    /**
     * @param maxPrice    lo que vale un Pokémon común de nivel 100, 6 IV perfectos y 510 EV
     * @param evMinTotal  los EV solo cuentan si suman más que esto
     * @param multiplier  multiplicador final ({@code sellPriceMultiplier})
     */
    public record Settings(long maxPrice, int evMinTotal, double multiplier) {
        public static Settings defaults() {
            return new Settings(DEFAULT_MAX_PRICE, DEFAULT_EV_MIN_TOTAL, 1.0);
        }
    }

    public static final int MAX_IV_TOTAL = 186;
    public static final int MAX_EV_TOTAL = 510;
    public static final long DEFAULT_MAX_PRICE = 5_000;
    public static final int DEFAULT_EV_MIN_TOTAL = 200;

    private PokemonPricing() {
    }

    /** Parte del nivel (de 0 a 1): el nivel 100 es el máximo. */
    public static double levelShare(int level) {
        return Math.max(1, Math.min(100, level)) / 100.0;
    }

    /** Parte de los IV (de 0 a 1). */
    public static double ivShare(int ivTotal) {
        return Math.max(0, Math.min(MAX_IV_TOTAL, ivTotal)) / (double) MAX_IV_TOTAL;
    }

    /** Parte de los EV (de 0 a 1): 0 hasta que pasan de {@code evMinTotal}. */
    public static double evShare(int evTotal, int evMinTotal) {
        int total = Math.max(0, Math.min(MAX_EV_TOTAL, evTotal));
        return total > Math.max(0, evMinTotal) ? total / (double) MAX_EV_TOTAL : 0;
    }

    /** Calidad del Pokémon (de 0 a 1): nivel, IV y EV a partes iguales. */
    public static double quality(PokemonInfo info, int evMinTotal) {
        return (levelShare(info.level()) + ivShare(info.ivTotal()) + evShare(info.evTotal(), evMinTotal)) / 3.0;
    }

    /** Rareza de la especie por su ratio de captura: de ×1 (255) a ×4 (muy difícil de capturar). */
    public static double rarity(int catchRate) {
        return 1 + 3 * (1 - Math.max(1, Math.min(255, catchRate)) / 255.0);
    }

    public static long sellPrice(PokemonInfo info, Settings settings) {
        double price = Math.max(0, settings.maxPrice()) * quality(info, settings.evMinTotal()) * rarity(info.catchRate())
                * (info.shiny() ? 10 : 1) * (info.legendary() ? 5 : 1) * Math.max(0, settings.multiplier());
        return Math.round(price / 10.0) * 10;
    }
}
