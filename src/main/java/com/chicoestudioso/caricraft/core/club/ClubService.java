package com.chicoestudioso.caricraft.core.club;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.company.Companion;
import com.chicoestudioso.caricraft.core.company.CompanyState;
import com.chicoestudioso.caricraft.core.economy.EconomyService;
import com.chicoestudioso.caricraft.core.party.Party;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Club de entrenadores del casino de la aldea (Java puro, con tests). Los vecinos se apuntan, el dúo les recomienda Pokémon
 * de los que ha capturado y les paga entrenamientos, y cada día hay una cartelera de combates contra entrenadores de otros
 * clubes en los que se puede apostar.
 *
 * <p>Las cuotas las pone la casa con una cuenta sencilla (nivel y estadísticas base de cada equipo, sin mirar los tipos) y se
 * queda un pequeño margen. El combate de verdad sí mira los tipos y los movimientos: quien recomienda bien y se fija en el
 * rival encuentra apuestas que le salen a cuenta. El servidor decide todo; el cliente solo ve el resultado.
 */
public final class ClubService {
    /** Datos de las especies (los pone el servidor con Cobblemon; en los tests, unos de mentira). */
    public interface Dex {
        /** Ese Pokémon a ese nivel, o {@code null} si la especie no existe. */
        ClubMon mon(String species, int level);

        /** Especies que pueden llevar los rivales a ese nivel (sin legendarios). */
        List<String> rivalPool(int level);
    }

    /** Nombres de los entrenadores rivales. */
    public static final List<String> RIVAL_NAMES = List.of("Aitana", "Bruno", "Carla", "Dario", "Elena", "Fabio", "Gala", "Hugo", "Irene",
            "Jaime", "Lola", "Mateo", "Nerea", "Oscar", "Paula", "Quim", "Rocio", "Sergio", "Triana", "Unai", "Vera", "Xavi", "Yaiza", "Zoe");
    /** Clubes rivales (su nombre se traduce: {@code caricraft.club.rival_club.N}). */
    public static final int RIVAL_CLUBS = 12;

    private final CaricraftConfig config;
    private final EconomyService economy;

    public ClubService(CaricraftConfig config, EconomyService economy) {
        this.config = config;
        this.economy = economy;
    }

    private CaricraftConfig.ClubConfig settings() {
        return config.club;
    }

    // ------------------------------------------------------------------ apuntarse, recomendar y entrenar

    public ActionResult enroll(CompanyState company, UUID companionId) {
        ClubState club = company.club();
        Companion companion = company.get(companionId);
        if (companion == null) {
            return ActionResult.fail("company_unknown");
        }
        if (companion.child()) {
            return ActionResult.fail("club_child");
        }
        if (club.trainer(companionId) != null) {
            return ActionResult.fail("club_already");
        }
        if (club.trainers.size() >= settings().maxTrainers) {
            return ActionResult.fail("club_full", settings().maxTrainers);
        }
        club.trainers.add(new ClubTrainer(companionId, settings().startLevel));
        return ActionResult.ok("club_enrolled", companion.name());
    }

    public ActionResult leave(CompanyState company, UUID companionId) {
        ClubState club = company.club();
        ClubTrainer trainer = club.trainer(companionId);
        if (trainer == null) {
            return ActionResult.fail("club_not_member");
        }
        club.trainers.remove(trainer);
        club.card.removeIf(m -> m.trainer().equals(companionId) && !m.played());
        Companion companion = company.get(companionId);
        return ActionResult.ok("club_left", companion == null ? "?" : companion.name());
    }

    /**
     * Recomienda un Pokémon para un hueco del equipo (0 a 2). Solo especies que el dúo ya ha capturado; {@code ""} vacía el
     * hueco.
     */
    public ActionResult recommend(CompanyState company, UUID companionId, int slot, String species, Set<String> known, Dex dex) {
        ClubTrainer trainer = company.club().trainer(companionId);
        if (trainer == null) {
            return ActionResult.fail("club_not_member");
        }
        if (slot < 0 || slot >= ClubTrainer.TEAM_SIZE) {
            return ActionResult.fail("invalid_request");
        }
        if (species.isEmpty()) {
            if (slot < trainer.team.size()) {
                trainer.team.remove(slot);
            }
            return ActionResult.ok("club_team_removed");
        }
        if (!known.contains(species)) {
            return ActionResult.fail("club_unknown_species");
        }
        if (dex.mon(species, trainer.level) == null) {
            return ActionResult.fail("club_unknown_species");
        }
        int already = trainer.team.indexOf(species);
        if (already >= 0 && already != slot) {
            return ActionResult.fail("club_team_repeated");
        }
        if (slot < trainer.team.size()) {
            trainer.team.set(slot, species);
        } else {
            trainer.team.add(species);
        }
        return ActionResult.ok("club_team_set");
    }

    public long trainCost(ClubTrainer trainer) {
        return settings().trainBaseCost + settings().trainCostPerLevel * trainer.level;
    }

    /** Un entrenamiento al día por entrenador: sube {@code trainLevels} niveles a cambio de Carins. */
    public ActionResult train(Party party, UUID companionId, long day) {
        ClubTrainer trainer = party.company().club().trainer(companionId);
        if (trainer == null) {
            return ActionResult.fail("club_not_member");
        }
        if (trainer.level >= settings().maxLevel) {
            return ActionResult.fail("club_max_level", settings().maxLevel);
        }
        if (trainer.trainedDay == day) {
            return ActionResult.fail("club_trained_today");
        }
        long cost = trainCost(trainer);
        if (cost > 0) {
            EconomyService.Result paid = economy.debit(party.wallet(), cost, "club_train", "");
            if (paid != EconomyService.Result.OK) {
                return ActionResult.fail("insufficient_funds", cost);
            }
        }
        int before = trainer.level;
        trainer.level = Math.min(settings().maxLevel, trainer.level + settings().trainLevels);
        trainer.trainedDay = day;
        return ActionResult.ok("club_trained", trainer.level - before, trainer.level, cost);
    }

    // ------------------------------------------------------------------ cartelera

    /**
     * Cartelera del día: un combate por entrenador con equipo (hasta {@code matchesPerDay}). Si es de otro día se rehace; si es
     * de hoy, solo se añaden los entrenadores que aún no tienen combate (los que acaban de recibir su primer Pokémon).
     */
    public void refreshCard(CompanyState company, long day, Dex dex, Random random) {
        ClubState club = company.club();
        if (club.cardDay != day) {
            club.card.clear();
            club.cardDay = day;
        }
        sync(company, dex);
        Set<UUID> scheduled = new java.util.HashSet<>();
        club.card.forEach(m -> scheduled.add(m.trainer()));
        List<ClubTrainer> ready = new ArrayList<>(club.trainers.stream()
                .filter(t -> !t.team.isEmpty() && !scheduled.contains(t.companion)).toList());
        Collections.shuffle(ready, random);
        for (ClubTrainer trainer : ready) {
            if (club.card.size() >= settings().matchesPerDay) {
                break;
            }
            ClubMatch match = rival(club.card.size(), trainer, dex, random);
            if (match != null) {
                club.card.add(match);
            }
        }
    }

    private ClubMatch rival(int index, ClubTrainer trainer, Dex dex, Random random) {
        int level = Math.max(1, Math.min(100, trainer.level + random.nextInt(7) - 3));
        List<String> pool = new ArrayList<>(dex.rivalPool(level));
        if (pool.isEmpty()) {
            return null;
        }
        Collections.shuffle(pool, random);
        List<String> team = new ArrayList<>();
        for (String species : pool) {
            if (team.size() >= trainer.team.size()) {
                break;
            }
            if (dex.mon(species, level) != null) {
                team.add(species);
            }
        }
        if (team.isEmpty()) {
            return null;
        }
        List<ClubMon> home = mons(trainer.team, trainer.level, dex);
        List<ClubMon> away = mons(team, level, dex);
        int[] odds = odds(home, away, settings().houseEdge);
        String name = RIVAL_NAMES.get(random.nextInt(RIVAL_NAMES.size()));
        return new ClubMatch(index, trainer.companion, trainer.team, trainer.level, name, random.nextInt(RIVAL_CLUBS), team, level,
                random.nextLong(), odds[0], odds[1], -1, "", 0, 0);
    }

    /**
     * Pone al día los combates sin jugar: si al entrenador se le ha recomendado otro Pokémon o ha subido de nivel, el combate
     * usa su equipo de ahora y las cuotas se vuelven a calcular (el rival y la semilla no cambian). Si se ha quedado sin
     * equipo, su combate sale de la cartelera.
     */
    public void sync(CompanyState company, Dex dex) {
        ClubState club = company.club();
        List<ClubMatch> out = new ArrayList<>();
        for (ClubMatch m : club.card) {
            ClubTrainer t = club.trainer(m.trainer());
            if (m.played() || t == null) {
                out.add(m.withHome(out.size(), m.homeTeam(), m.homeLevel(), new int[]{m.oddsHome(), m.oddsAway()}));
                continue;
            }
            if (t.team.isEmpty()) {
                continue;
            }
            if (t.team.equals(m.homeTeam()) && t.level == m.homeLevel()) {
                out.add(m.withHome(out.size(), m.homeTeam(), m.homeLevel(), new int[]{m.oddsHome(), m.oddsAway()}));
                continue;
            }
            List<String> rival = rivalOfSize(m, t.team.size(), dex);
            int[] odds = odds(mons(t.team, t.level, dex), mons(rival, m.rivalLevel(), dex), settings().houseEdge);
            out.add(m.withHome(out.size(), t.team, t.level, rival, odds));
        }
        club.card.clear();
        club.card.addAll(out);
    }

    /**
     * El rival lleva tantos Pokémon como el entrenador: si a este le han recomendado más, el rival suma otros (siempre los
     * mismos para ese combate, porque salen de su semilla); si tiene menos, el rival se queda con los primeros.
     */
    static List<String> rivalOfSize(ClubMatch m, int size, Dex dex) {
        List<String> rival = new ArrayList<>(m.rivalTeam());
        if (rival.size() > size) {
            return new ArrayList<>(rival.subList(0, Math.max(1, size)));
        }
        if (rival.size() < size) {
            List<String> pool = new ArrayList<>(dex.rivalPool(m.rivalLevel()));
            Collections.shuffle(pool, new Random(m.seed() + rival.size()));
            for (String species : pool) {
                if (rival.size() >= size) {
                    break;
                }
                if (!rival.contains(species) && dex.mon(species, m.rivalLevel()) != null) {
                    rival.add(species);
                }
            }
        }
        return rival;
    }

    static List<ClubMon> mons(List<String> species, int level, Dex dex) {
        List<ClubMon> out = new ArrayList<>();
        for (String s : species) {
            ClubMon mon = dex.mon(s, level);
            if (mon != null) {
                out.add(mon);
            }
        }
        return out;
    }

    /**
     * Cuotas de la casa (×100) para cada lado. Fuerza de un equipo: la suma de nivel × estadísticas base de sus Pokémon (sin
     * mirar los tipos). La probabilidad que calcula la casa se lleva un margen ({@code houseEdge}). Entre 1,05 y 10.
     */
    public static int[] odds(List<ClubMon> home, List<ClubMon> away, double edge) {
        double a = strength(home);
        double b = strength(away);
        double p = a + b <= 0 ? 0.5 : a * a / (a * a + b * b);
        p = Math.max(0.05, Math.min(0.95, p));
        return new int[]{quote(p, edge), quote(1 - p, edge)};
    }

    private static int quote(double p, double edge) {
        long value = Math.round(100 * (1 - edge) / p);
        return (int) Math.max(105, Math.min(1000, value));
    }

    static double strength(List<ClubMon> team) {
        double s = 0;
        for (ClubMon m : team) {
            s += (double) m.bst() * m.level();
        }
        return s;
    }

    /** Apuesta máxima con el casino de ese tamaño (1 a 4). */
    public long maxBet(int casinoSize) {
        return settings().maxBet + settings().maxBetPerSize * (Math.max(1, Math.min(4, casinoSize)) - 1);
    }

    // ------------------------------------------------------------------ combate y apuesta

    /**
     * Juega un combate de la cartelera. {@code side}: {@code "home"} (el del club), {@code "away"} (el rival) o {@code ""} para
     * verlo sin apostar. Se cobra la apuesta, se pelea con la semilla guardada y se paga si se acierta: la apuesta vuelve
     * ({@code club_bet_refund}) y la ganancia aparte ({@code club_win}, que sí lleva el extra del banco).
     */
    public ActionResult play(Party party, int index, String side, long amount, long day, int casinoSize, Dex dex, long replayId) {
        return play(party, index, side, amount, 0, day, casinoSize, dex, replayId);
    }

    /**
     * Como {@link #play(Party, int, String, long, long, int, Dex, long)}, comprobando que la cuota es la que vio el jugador
     * ({@code expectedOdds} ×100; 0 para no comprobarla): si ha cambiado (porque cambió el equipo), no se apuesta.
     */
    public ActionResult play(Party party, int index, String side, long amount, int expectedOdds, long day, int casinoSize, Dex dex,
                             long replayId) {
        CompanyState company = party.company();
        ClubState club = company.club();
        if (club.cardDay != day) {
            return ActionResult.fail("club_card_old");
        }
        sync(company, dex);
        ClubMatch match = index >= 0 && index < club.card.size() ? club.card.get(index) : null;
        if (match == null) {
            return ActionResult.fail("invalid_request");
        }
        if (match.played()) {
            return ActionResult.fail("club_match_played");
        }
        boolean betting = !side.isEmpty();
        if (betting && !side.equals("home") && !side.equals("away")) {
            return ActionResult.fail("invalid_request");
        }
        if (betting && (amount < settings().minBet || amount > maxBet(casinoSize))) {
            return ActionResult.fail("club_bet_limits", settings().minBet, maxBet(casinoSize));
        }
        int odds = side.equals("away") ? match.oddsAway() : match.oddsHome();
        if (betting && expectedOdds > 0 && expectedOdds != odds) {
            return ActionResult.fail("club_odds_changed", odds / 100 + "," + String.format(java.util.Locale.ROOT, "%02d", odds % 100));
        }
        ClubTrainer trainer = club.trainer(match.trainer());
        Companion companion = company.get(match.trainer());
        if (trainer == null || companion == null) {
            return ActionResult.fail("club_not_member");
        }
        // El equipo y el nivel con los que se calcularon las cuotas (están al día gracias a sync).
        List<ClubMon> home = mons(match.homeTeam(), match.homeLevel(), dex);
        List<ClubMon> away = mons(match.rivalTeam(), match.rivalLevel(), dex);
        if (home.isEmpty() || away.isEmpty()) {
            return ActionResult.fail("club_unknown_species");
        }
        if (betting) {
            EconomyService.Result paid = economy.debit(party.wallet(), amount, "club_bet", match.rivalName());
            if (paid != EconomyService.Result.OK) {
                return ActionResult.fail("insufficient_funds", amount);
            }
        }
        ClubBattle.Result result = ClubBattle.fight(home, away, match.seed());
        boolean won = betting && (result.winner() == 0) == side.equals("home");
        long payout = 0;
        if (won) {
            payout = amount * odds / 100;
            economy.credit(party.wallet(), amount, "club_bet_refund", match.rivalName(), null);
            if (payout > amount) {
                economy.credit(party.wallet(), payout - amount, "club_win", match.rivalName(), null);
            }
        }
        boolean levelUp = false;
        if (result.winner() == 0) {
            trainer.wins++;
            if (trainer.level < settings().maxLevel && new Random(match.seed() ^ 0x5DEECE66DL).nextDouble() < settings().winLevelChance) {
                trainer.level++;
                levelUp = true;
            }
        } else {
            trainer.losses++;
        }
        club.card.set(index, match.played(result.winner(), side, betting ? amount : 0, payout));
        club.battles++;
        club.totalBet += betting ? amount : 0;
        club.totalWon += payout;
        club.last = new ClubReplay(replayId, companion.name(), match.rivalName(), match.rivalClub(), replayMons(home), replayMons(away),
                result.events(), result.winner(), side, betting ? amount : 0, payout, levelUp);
        if (!betting) {
            return ActionResult.ok(result.winner() == 0 ? "club_watched_won" : "club_watched_lost", companion.name());
        }
        return won ? ActionResult.ok("club_bet_won", payout) : ActionResult.ok("club_bet_lost", amount);
    }

    private static List<ClubReplay.Mon> replayMons(List<ClubMon> team) {
        return team.stream().map(m -> new ClubReplay.Mon(m.species(), m.level(), m.hp())).toList();
    }
}
