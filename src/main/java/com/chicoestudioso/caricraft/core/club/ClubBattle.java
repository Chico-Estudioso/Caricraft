package com.chicoestudioso.caricraft.core.club;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Combate del club: dos equipos de hasta tres Pokémon que luchan solos hasta que uno se queda sin nadie en pie. Daño con la
 * fórmula de los juegos (nivel, potencia, ataque contra defensa, mismo tipo, tabla de tipos, críticos y algo de azar), el
 * más rápido ataca antes y cada uno suele elegir su mejor movimiento contra el rival (a veces otro, para que sea vistoso).
 * Con la misma semilla sale siempre el mismo combate: el servidor la guarda y el cliente solo ve el resultado.
 */
public final class ClubBattle {
    /** Tope de turnos: si se llega, gana quien conserve más vida en proporción. */
    public static final int MAX_TURNS = 60;

    public enum Kind { SEND, MOVE, MISS, FAINT, END }

    /**
     * Lo que pasa en el combate, en orden.
     *
     * @param side   0 = local (el entrenador del club), 1 = visitante (el rival)
     * @param slot   Pokémon del equipo (0 a 2)
     * @param move   movimiento usado (en MOVE y MISS)
     * @param damage daño hecho (en MOVE)
     * @param hp     vida que le queda al que recibe (en MOVE) o al que sale (en SEND)
     * @param maxHp  su vida máxima
     * @param effect 0 normal, 1 muy eficaz, 2 poco eficaz, 3 no afecta
     */
    public record Event(Kind kind, int side, int slot, String move, String type, int damage, int hp, int maxHp, int effect, boolean crit) {
    }

    /** Resultado: quién gana (0 o 1) y lo que pasó. */
    public record Result(int winner, List<Event> events, int turns) {
    }

    private ClubBattle() {
    }

    public static Result fight(List<ClubMon> home, List<ClubMon> away, long seed) {
        Random random = new Random(seed);
        List<List<ClubMon>> teams = List.of(home, away);
        int[][] hp = {new int[home.size()], new int[away.size()]};
        for (int s = 0; s < 2; s++) {
            for (int i = 0; i < teams.get(s).size(); i++) {
                hp[s][i] = teams.get(s).get(i).hp();
            }
        }
        List<Event> events = new ArrayList<>();
        if (home.isEmpty() || away.isEmpty()) {
            int winner = home.isEmpty() ? 1 : 0;
            events.add(new Event(Kind.END, winner, 0, "", "", 0, 0, 0, 0, false));
            return new Result(winner, events, 0);
        }
        int[] active = {0, 0};
        for (int s = 0; s < 2; s++) {
            ClubMon m = teams.get(s).get(0);
            events.add(new Event(Kind.SEND, s, 0, "", "", 0, m.hp(), m.hp(), 0, false));
        }
        int turn = 0;
        int winner = -1;
        while (winner < 0 && turn < MAX_TURNS) {
            turn++;
            ClubMon a = teams.get(0).get(active[0]);
            ClubMon b = teams.get(1).get(active[1]);
            int first = a.spe() == b.spe() ? random.nextInt(2) : a.spe() > b.spe() ? 0 : 1;
            for (int k = 0; k < 2 && winner < 0; k++) {
                int side = k == 0 ? first : 1 - first;
                int foe = 1 - side;
                ClubMon attacker = teams.get(side).get(active[side]);
                ClubMon defender = teams.get(foe).get(active[foe]);
                if (hp[side][active[side]] <= 0) {
                    continue; // cayó antes de poder atacar este turno
                }
                ClubMove move = choose(attacker, defender, random);
                if (move.accuracy() > 0 && random.nextInt(100) >= move.accuracy()) {
                    events.add(new Event(Kind.MISS, side, active[side], move.id(), move.type(), 0, hp[foe][active[foe]], defender.hp(), 0,
                            false));
                    continue;
                }
                double eff = TypeChart.multiplier(move.type(), defender.types());
                boolean crit = eff > 0 && random.nextInt(16) == 0;
                int damage = eff <= 0 ? 0 : damage(attacker, defender, move, eff, crit, random);
                int left = Math.max(0, hp[foe][active[foe]] - damage);
                hp[foe][active[foe]] = left;
                int effect = eff <= 0 ? 3 : eff > 1 ? 1 : eff < 1 ? 2 : 0;
                events.add(new Event(Kind.MOVE, side, active[side], move.id(), move.type(), damage, left, defender.hp(), effect, crit));
                if (left <= 0) {
                    events.add(new Event(Kind.FAINT, foe, active[foe], "", "", 0, 0, defender.hp(), 0, false));
                    int next = active[foe] + 1;
                    if (next >= teams.get(foe).size()) {
                        winner = side;
                    } else {
                        active[foe] = next;
                        ClubMon m = teams.get(foe).get(next);
                        events.add(new Event(Kind.SEND, foe, next, "", "", 0, m.hp(), m.hp(), 0, false));
                    }
                }
            }
        }
        if (winner < 0) {
            winner = remaining(hp, teams, 0) >= remaining(hp, teams, 1) ? 0 : 1;
        }
        events.add(new Event(Kind.END, winner, 0, "", "", 0, 0, 0, 0, false));
        return new Result(winner, events, turn);
    }

    /** Vida que le queda a un equipo, en proporción a la que tenía. */
    private static double remaining(int[][] hp, List<List<ClubMon>> teams, int side) {
        double left = 0;
        double total = 0;
        for (int i = 0; i < teams.get(side).size(); i++) {
            left += hp[side][i];
            total += teams.get(side).get(i).hp();
        }
        return total <= 0 ? 0 : left / total;
    }

    /** Lo normal es su mejor golpe; una de cada cuatro veces, otro que afecte (para que el combate tenga de todo). */
    static ClubMove choose(ClubMon attacker, ClubMon defender, Random random) {
        ClubMove best = attacker.moves().get(0);
        double bestScore = -1;
        List<ClubMove> useful = new ArrayList<>();
        for (ClubMove m : attacker.moves()) {
            double score = expected(attacker, defender, m);
            if (score > 0) {
                useful.add(m);
            }
            if (score > bestScore) {
                bestScore = score;
                best = m;
            }
        }
        if (useful.size() > 1 && random.nextInt(4) == 0) {
            return useful.get(random.nextInt(useful.size()));
        }
        return best;
    }

    private static double expected(ClubMon attacker, ClubMon defender, ClubMove m) {
        double atk = m.special() ? attacker.spa() : attacker.atk();
        double def = Math.max(1, m.special() ? defender.spd() : defender.def());
        double stab = attacker.types().contains(m.type()) ? 1.5 : 1;
        double acc = m.accuracy() <= 0 ? 1 : m.accuracy() / 100.0;
        return m.power() * stab * TypeChart.multiplier(m.type(), defender.types()) * atk / def * acc;
    }

    /** Fórmula de daño de los juegos. */
    static int damage(ClubMon attacker, ClubMon defender, ClubMove m, double eff, boolean crit, Random random) {
        double atk = m.special() ? attacker.spa() : attacker.atk();
        double def = Math.max(1, m.special() ? defender.spd() : defender.def());
        double base = ((2.0 * attacker.level() / 5 + 2) * m.power() * atk / def) / 50 + 2;
        double stab = !m.type().isEmpty() && attacker.types().contains(m.type()) ? 1.5 : 1;
        double roll = 0.85 + random.nextInt(16) / 100.0;
        double total = base * stab * eff * (crit ? 1.5 : 1) * roll;
        return Math.max(1, (int) Math.floor(total));
    }
}
