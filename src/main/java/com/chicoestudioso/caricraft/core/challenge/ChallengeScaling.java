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
 */
public record ChallengeScaling(ChallengeTier tier, int level, double healthFactor, double damageFactor, int gearLevel,
                               int effectLevel, int absorption, boolean fireResistance) {
}
