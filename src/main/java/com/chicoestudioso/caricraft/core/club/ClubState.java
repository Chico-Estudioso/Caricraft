package com.chicoestudioso.caricraft.core.club;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Club de entrenadores de la aldea de un dúo: los vecinos apuntados, la cartelera del día y el último combate visto. */
public final class ClubState {
    final List<ClubTrainer> trainers = new ArrayList<>();
    final List<ClubMatch> card = new ArrayList<>();
    long cardDay = Long.MIN_VALUE;
    /** Último combate (no se guarda en disco: es para verlo justo después). */
    ClubReplay last;
    long totalBet;
    long totalWon;
    int battles;

    public List<ClubTrainer> trainers() {
        return trainers;
    }

    public List<ClubMatch> card() {
        return card;
    }

    public long cardDay() {
        return cardDay;
    }

    public ClubReplay last() {
        return last;
    }

    public long totalBet() {
        return totalBet;
    }

    public long totalWon() {
        return totalWon;
    }

    public int battles() {
        return battles;
    }

    public ClubTrainer trainer(UUID companion) {
        for (ClubTrainer t : trainers) {
            if (t.companion.equals(companion)) {
                return t;
            }
        }
        return null;
    }

    /** Solo para cargar desde disco. */
    public void restore(List<ClubTrainer> list, List<ClubMatch> matches, long day, long bet, long won, int fights) {
        trainers.clear();
        trainers.addAll(list);
        card.clear();
        card.addAll(matches);
        cardDay = day;
        totalBet = Math.max(0, bet);
        totalWon = Math.max(0, won);
        battles = Math.max(0, fights);
    }
}
