package com.chicoestudioso.caricraft.core.company;

/**
 * Reglas de la defensa de la aldea (Java puro, con tests). Con la aldea inaugurada, cada 2 noches de desafío la siguiente
 * es un <b>asedio</b>: se avisa al acabar la segunda. Un asedio se gana si al amanecer sigue en pie al menos el 60 % de los
 * aldeanos que había al empezar; si nadie del dúo estuvo cerca, la aldea aguanta sola (sin premio).
 */
public final class DefenseRules {
    /** Noches de desafío normales entre asedios. */
    public static final int NIGHTS_BETWEEN_RAIDS = 2;
    /** Parte de los aldeanos que tiene que seguir en pie para ganar el asedio (%). */
    public static final int WIN_PERCENT = 60;

    public enum Outcome {
        /** Nada que contar. */
        NONE,
        /** La próxima noche de desafío será un asedio (avisar). */
        ANNOUNCE,
        /** Asedio ganado (con o sin bajas). */
        WON,
        /** Asedio perdido. */
        LOST,
        /** Nadie del dúo estuvo cerca: la aldea aguantó sola, sin premio. */
        ALONE
    }

    private DefenseRules() {
    }

    /** Empieza una noche de desafío. Devuelve si es un asedio. */
    public static boolean nightStarted(TownDefense d, long day, boolean inaugurated, int villagers) {
        if (!inaugurated) {
            return false;
        }
        if (d.raidNext && villagers > 0) {
            d.raidNext = false;
            d.challengeNights = 0;
            d.raidDay = day;
            d.raidEngaged = false;
            d.raidAlive = villagers;
            d.raidDeaths = 0;
            d.raidWaves = 0;
            return true;
        }
        d.challengeNights++;
        return false;
    }

    /** Acaba una noche de desafío (al amanecer o a la fuerza). El día puede ser ya el siguiente: cuenta el asedio en curso. */
    public static Outcome nightEnded(TownDefense d, long day, boolean inaugurated) {
        if (d.raidActive()) {
            d.lastRaidDay = d.raidDay;
            d.raidDay = -1;
            if (!d.raidEngaged) {
                d.lastRaidWon = false;
                d.lastRaidFlawless = false;
                return Outcome.ALONE;
            }
            int standing = Math.max(0, d.raidAlive - d.raidDeaths);
            boolean won = d.raidAlive > 0 && standing * 100 >= d.raidAlive * WIN_PERCENT;
            d.lastRaidWon = won;
            d.lastRaidFlawless = won && d.raidDeaths == 0;
            return won ? Outcome.WON : Outcome.LOST;
        }
        if (inaugurated && !d.raidNext && d.challengeNights >= NIGHTS_BETWEEN_RAIDS) {
            d.raidNext = true;
            return Outcome.ANNOUNCE;
        }
        return Outcome.NONE;
    }

    /** Noches de desafío que faltan para el asedio (0 si la próxima ya lo es). */
    public static int nightsUntilRaid(TownDefense d) {
        return d.raidNext ? 0 : Math.max(0, NIGHTS_BETWEEN_RAIDS - d.challengeNights);
    }

    /** Premio de un asedio ganado: 100 Carins y 10 por nivel de desafío. */
    public static long raidReward(int challengeLevel) {
        return 100 + 10L * Math.max(1, challengeLevel);
    }

    /** Mobs por oleada del asedio: 3 y uno más cada 4 niveles, hasta 8. */
    public static int waveSize(int challengeLevel) {
        return Math.min(8, 3 + Math.max(0, challengeLevel) / 4);
    }

    /** Coste de curar: 2 Carins por corazón que falte (redondeando hacia arriba), el doble durante un asedio, mínimo 10. */
    public static long healCost(double missingHealth, boolean raid) {
        if (missingHealth <= 0) {
            return 0;
        }
        long hearts = (long) Math.ceil(missingHealth / 2.0);
        long cost = Math.max(10, hearts * 2);
        return raid ? cost * 2 : cost;
    }
}
