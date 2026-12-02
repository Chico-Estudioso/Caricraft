package com.chicoestudioso.caricraft.core.club;

import java.util.List;
import java.util.UUID;

/**
 * Combate de la cartelera del día: un entrenador del club contra un rival de otro club. La semilla la guarda el servidor (el
 * cliente nunca la ve) y las cuotas se fijan al crear la cartelera.
 *
 * @param homeTeam  equipo del entrenador del club al crear la cartelera (no cambia aunque luego se le recomiende otro o entrene:
 *                  las cuotas se calcularon con él)
 * @param homeLevel su nivel entonces
 * @param oddsHome  cuota (×100) si gana el entrenador del club
 * @param oddsAway  cuota (×100) si gana el rival
 * @param winner    -1 sin jugar, 0 gana el del club, 1 gana el rival
 * @param betSide   lado apostado: "home", "away" o "" (sin apuesta)
 */
public record ClubMatch(int index, UUID trainer, List<String> homeTeam, int homeLevel, String rivalName, int rivalClub,
                        List<String> rivalTeam, int rivalLevel, long seed, int oddsHome, int oddsAway, int winner, String betSide, long bet,
                        long payout) {
    public ClubMatch {
        homeTeam = List.copyOf(homeTeam);
        rivalTeam = List.copyOf(rivalTeam);
        betSide = betSide == null ? "" : betSide;
    }

    public boolean played() {
        return winner >= 0;
    }

    ClubMatch played(int winner, String side, long bet, long payout) {
        return new ClubMatch(index, trainer, homeTeam, homeLevel, rivalName, rivalClub, rivalTeam, rivalLevel, seed, oddsHome, oddsAway, winner,
                side, bet, payout);
    }
}
