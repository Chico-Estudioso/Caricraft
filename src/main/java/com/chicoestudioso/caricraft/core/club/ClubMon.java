package com.chicoestudioso.caricraft.core.club;

import java.util.List;

/**
 * Pokémon de un combate del club, con sus estadísticas ya calculadas para su nivel.
 *
 * @param bst suma de sus estadísticas base (la usa la casa para las cuotas)
 */
public record ClubMon(String species, int level, List<String> types, int hp, int atk, int def, int spa, int spd, int spe,
                      List<ClubMove> moves, int bst) {
    /** Valores individuales de todos los Pokémon del club (iguales para todos: así solo cuentan la especie y el nivel). */
    static final int IV = 15;

    /**
     * Crea el Pokémon a partir de sus estadísticas base ({@code hp, atk, def, spa, spd, spe}), con la fórmula de los juegos
     * sin esfuerzo ni naturaleza.
     */
    public static ClubMon of(String species, int level, List<String> types, int[] base, List<ClubMove> moves) {
        int lv = Math.max(1, Math.min(100, level));
        int hp = (2 * base[0] + IV) * lv / 100 + lv + 10;
        int[] s = new int[5];
        for (int i = 0; i < 5; i++) {
            s[i] = (2 * base[i + 1] + IV) * lv / 100 + 5;
        }
        int bst = 0;
        for (int b : base) {
            bst += b;
        }
        return new ClubMon(species, lv, List.copyOf(types), hp, s[0], s[1], s[2], s[3], s[4], moves.isEmpty() ? List.of(ClubMove.STRUGGLE)
                : List.copyOf(moves), bst);
    }
}
