package com.chicoestudioso.caricraft.core.club;

import java.util.List;

/**
 * Último combate visto, para que el cliente lo reproduzca paso a paso.
 *
 * @param home    Pokémon del entrenador del club (especie, nivel y vida máxima)
 * @param away    Pokémon del rival
 * @param winner  0 el del club, 1 el rival
 * @param betSide "home", "away" o ""
 * @param payout  lo cobrado (apuesta incluida; 0 si se perdió o no se apostó)
 */
public record ClubReplay(long id, String homeName, String awayName, int awayClub, List<Mon> home, List<Mon> away,
                         List<ClubBattle.Event> events, int winner, String betSide, long bet, long payout, boolean levelUp) {
    public record Mon(String species, int level, int maxHp) {
    }
}
