package com.chicoestudioso.caricraft.core.xp;

/**
 * Banco de experiencia del dúo: puntos de experiencia guardados, sin pérdida. Lo comparten los dos jugadores. Aquí solo
 * están las cuentas; quitar y dar la experiencia al jugador lo hace el servidor.
 */
public final class XpBank {
    long points;
    long deposited;
    long withdrawn;

    public long points() {
        return points;
    }

    public long deposited() {
        return deposited;
    }

    public long withdrawn() {
        return withdrawn;
    }

    public void restore(long points, long deposited, long withdrawn) {
        this.points = Math.max(0, points);
        this.deposited = Math.max(0, deposited);
        this.withdrawn = Math.max(0, withdrawn);
    }

    /** Al formar un dúo se juntan los dos bancos. */
    public void mergeFrom(XpBank other) {
        points += other.points;
        deposited += other.deposited;
        withdrawn += other.withdrawn;
    }

    /** Al separarse, quien se va se lleva la mitad (hacia abajo). */
    public long split() {
        long half = points / 2;
        points -= half;
        return half;
    }

    /**
     * Cuántos puntos guardar con un jugador que tiene {@code playerPoints}.
     *
     * @param amount niveles que bajar ({@code "1"}, {@code "10"}…) o {@code all}
     * @param max    lo más que cabe en el banco
     * @return puntos a guardar (0 si nada)
     */
    public long depositAmount(long playerPoints, String amount, long max) {
        long room = Math.max(0, max - points);
        long take;
        if ("all".equals(amount)) {
            take = playerPoints;
        } else {
            int levels = parse(amount);
            if (levels <= 0) {
                return 0;
            }
            int level = XpMath.levelOf(playerPoints);
            long start = XpMath.pointsForLevel(level);
            // Con la barra a medias, el primer «nivel» es lo que lleva de este; si no, el anterior entero.
            int target = playerPoints > start ? level - levels + 1 : level - levels;
            take = playerPoints - XpMath.pointsForLevel(Math.max(0, target));
        }
        return Math.max(0, Math.min(take, room));
    }

    /**
     * Cuántos puntos dar a un jugador que tiene {@code playerPoints}.
     *
     * @param amount niveles que subir ({@code "1"}, {@code "10"}…), {@code to30} (hasta el nivel 30) o {@code all}
     * @param cap    lo más que puede llegar a tener el jugador
     */
    public long withdrawAmount(long playerPoints, String amount, long cap) {
        long give;
        if ("all".equals(amount)) {
            give = points;
        } else if ("to30".equals(amount)) {
            give = XpMath.pointsForLevel(30) - playerPoints;
        } else {
            int levels = parse(amount);
            if (levels <= 0) {
                return 0;
            }
            give = XpMath.pointsForLevel(XpMath.levelOf(playerPoints) + levels) - playerPoints;
        }
        return Math.max(0, Math.min(Math.min(give, points), cap - playerPoints));
    }

    /** Guarda puntos. */
    public void deposit(long amount) {
        if (amount > 0) {
            points += amount;
            deposited += amount;
        }
    }

    /** Saca puntos (nunca más de los que hay). */
    public long withdraw(long amount) {
        long take = Math.max(0, Math.min(amount, points));
        points -= take;
        withdrawn += take;
        return take;
    }

    private static int parse(String amount) {
        try {
            int value = Integer.parseInt(amount);
            return value > 0 && value <= 1000 ? value : 0;
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
