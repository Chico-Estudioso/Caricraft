package com.chicoestudioso.caricraft.core.club;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Vecino de la aldea apuntado al club de entrenadores: su nivel (el de sus Pokémon), su equipo y su historial. */
public final class ClubTrainer {
    public static final int TEAM_SIZE = 3;

    final UUID companion;
    int level;
    final List<String> team = new ArrayList<>();
    int wins;
    int losses;
    /** Último día en que entrenó (una vez al día). */
    long trainedDay = Long.MIN_VALUE;

    public ClubTrainer(UUID companion, int level) {
        this.companion = companion;
        this.level = level;
    }

    /** Solo para cargar desde disco. */
    public static ClubTrainer restore(UUID companion, int level, List<String> team, int wins, int losses, long trainedDay) {
        ClubTrainer t = new ClubTrainer(companion, level);
        for (String species : team) {
            if (t.team.size() < TEAM_SIZE && species != null && !species.isEmpty()) {
                t.team.add(species);
            }
        }
        t.wins = Math.max(0, wins);
        t.losses = Math.max(0, losses);
        t.trainedDay = trainedDay;
        return t;
    }

    public UUID companion() {
        return companion;
    }

    public int level() {
        return level;
    }

    public List<String> team() {
        return List.copyOf(team);
    }

    public int wins() {
        return wins;
    }

    public int losses() {
        return losses;
    }

    public long trainedDay() {
        return trainedDay;
    }
}
