package com.chicoestudioso.caricraft.core.club;

/**
 * Movimiento de un Pokémon del club (solo los que hacen daño).
 *
 * @param id       nombre del movimiento (para traducirlo en el cliente)
 * @param type     tipo ("" para «Forcejeo»)
 * @param power    potencia
 * @param special  especial (ataque y defensa especiales) o físico
 * @param accuracy precisión en % (0 o menos: nunca falla)
 */
public record ClubMove(String id, String type, int power, boolean special, int accuracy) {
    /** Lo que usa un Pokémon sin movimientos que hagan daño. */
    public static final ClubMove STRUGGLE = new ClubMove("struggle", "", 50, false, 0);
}
