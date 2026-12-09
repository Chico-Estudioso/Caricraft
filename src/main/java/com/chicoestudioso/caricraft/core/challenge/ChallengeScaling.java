package com.chicoestudioso.caricraft.core.challenge;

/**
 * Cuánto se refuerza un mob del desafío.
 *
 * @param tier           categoría del dúo
 * @param level          nivel del mob (ya con la oleada, la élite y la gracia)
 * @param healthFactor   multiplicador de la vida (1 = vida normal)
 * @param damageFactor   multiplicador del daño
 * @param gearLevel      nivel con el que se elige el equipo (armadura, armas y encantamientos)
 * @param effectLevel    nivel con el que se eligen los efectos de poción
 * @param absorption     nivel de Absorción (0 = sin ella; 1 = Absorción I…)
 * @param fireResistance resistencia al fuego desde el principio
 * @param maxReduction   parte del daño de un jugador que pueden quitar, como mucho, su armadura, la Protección y la Resistencia
 *                       juntas (0,4 = cada golpe hace al menos el 60 %; 1 = sin tope, como en Minecraft)
 */
public record ChallengeScaling(ChallengeTier tier, int level, double healthFactor, double damageFactor, int gearLevel,
                               int effectLevel, int absorption, boolean fireResistance, double maxReduction) {
    /**
     * Daño que recibe un mob del desafío de un jugador tras su armadura, la Protección y la Resistencia: como mucho se quita
     * {@code maxReduction} del golpe ({@code raw}, antes de la armadura). Si ya se quita menos, se queda igual.
     */
    public static float floor(float raw, float reduced, double maxReduction) {
        if (!(raw > 0) || maxReduction >= 1 || !Double.isFinite(maxReduction)) {
            return reduced;
        }
        float minimum = (float) (raw * (1 - Math.max(0, maxReduction)));
        return Math.max(reduced, minimum);
    }
}
