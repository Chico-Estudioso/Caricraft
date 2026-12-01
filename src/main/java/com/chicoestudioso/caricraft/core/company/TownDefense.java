package com.chicoestudioso.caricraft.core.company;

import java.util.ArrayList;
import java.util.List;

/**
 * Defensa de la aldea: cuenta de noches de desafío hasta el siguiente asedio, el asedio de esta noche y su resultado, y las
 * construcciones declaradas. Lo gestiona {@link DefenseRules}.
 */
public final class TownDefense {
    /** Noches de desafío desde el último asedio. */
    public int challengeNights;
    /** La próxima noche de desafío es un asedio (ya avisado). */
    public boolean raidNext;
    /** Día del asedio en curso, o -1. */
    public long raidDay = -1;
    /** Algún miembro del dúo estuvo cerca de la aldea durante el asedio (si no, la aldea aguanta sola). */
    public boolean raidEngaged;
    /** Aldeanos vivos al empezar el asedio y los que han caído. */
    public int raidAlive;
    public int raidDeaths;
    /** Oleadas ya lanzadas esta noche. */
    public int raidWaves;
    /** Último asedio: día, si se ganó y si fue sin bajas. */
    public long lastRaidDay = -1;
    public boolean lastRaidWon;
    public boolean lastRaidFlawless;
    public final List<Building> buildings = new ArrayList<>();

    public boolean raidTonight(long day) {
        return raidDay == day;
    }

    /** Hay un asedio en curso (desde que empezó su noche hasta que acaba). */
    public boolean raidActive() {
        return raidDay >= 0;
    }

    public long graveyards() {
        return buildings.stream().filter(b -> BuildingType.GRAVEYARD.id().equals(b.type()) && b.ok()).count();
    }

    void mergeFrom(TownDefense other) {
        for (Building b : other.buildings) {
            if (!buildings.contains(b)) {
                buildings.add(b);
            }
        }
        challengeNights = Math.max(challengeNights, other.challengeNights);
        raidNext |= other.raidNext;
    }
}
