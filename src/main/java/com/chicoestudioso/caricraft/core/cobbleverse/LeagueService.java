package com.chicoestudioso.caricraft.core.cobbleverse;

import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.party.PlayerProfile;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Mini Liga de CobbleCari: combates contra entrenadores de la liga (equipos competitivos, IA fuerte) en cinco
 * categorías. Cada semana se juega una clasificación nueva dentro de la categoría; la categoría NO se reinicia: quien gana
 * a casi todos sube y se queda arriba. No toca la progresión de COBBLEVERSE (los combates son aparte de los de RCT y con
 * los Pokémon ajustados al nivel de la categoría).
 */
public final class LeagueService {
    /** Victorias distintas en la semana para subir de categoría. */
    public static final int PROMOTE_WINS = 4;
    /** Combates al día por jugador. */
    public static final int DAILY_BATTLES = 10;
    /** Puntos por ganar a un entrenador por primera vez en la semana, y por cada Pokémon que quede en pie. */
    public static final int WIN_POINTS = 3;
    public static final int SURVIVOR_POINTS = 1;

    /**
     * Categoría de la liga.
     *
     * @param level   nivel al que se ajustan los Pokémon de los dos lados
     */
    public enum Tier {
        BRONZE("bronze", 30, 25, 2_000),
        SILVER("silver", 45, 40, 4_000),
        GOLD("gold", 60, 60, 6_500),
        PLATINUM("platinum", 75, 85, 9_000),
        MASTER("master", 90, 120, 12_000);

        private final String id;
        private final int level;
        private final long carins;
        private final long dollars;

        Tier(String id, int level, long carins, long dollars) {
            this.id = id;
            this.level = level;
            this.carins = carins;
            this.dollars = dollars;
        }

        public String id() {
            return id;
        }

        public int level() {
            return level;
        }

        /** Carins por ganar a un entrenador (la primera vez en la semana). */
        public long carins() {
            return carins;
        }

        /** CobbleDollars por ganar a un entrenador (la primera vez en la semana). */
        public long dollars() {
            return dollars;
        }

        public Tier next() {
            return this == MASTER ? MASTER : values()[ordinal() + 1];
        }

        public static Tier byId(String id) {
            for (Tier t : values()) {
                if (t.id.equals(id)) {
                    return t;
                }
            }
            return BRONZE;
        }
    }

    /** Entrenador de la liga: id (el de su JSON), categoría y nombre a mostrar. */
    public record Trainer(String id, Tier tier, String name) {
    }

    /** Puesto en la clasificación de la semana. */
    public record Standing(String player, String name, int points, int wins) {
    }

    /** Premio semanal por puesto dentro de la categoría (1.º, 2.º, 3.º), en Carins; se multiplica por la categoría. */
    public static long rankPrize(Tier tier, int position) {
        long base = switch (position) {
            case 1 -> 300;
            case 2 -> 180;
            case 3 -> 100;
            default -> 0;
        };
        return base * (tier.ordinal() + 1);
    }

    /** Carins por subir a {@code tier}. */
    public static long promotionPrize(Tier tier) {
        return 150L * tier.ordinal();
    }

    public static Tier tier(PlayerProfile p) {
        return Tier.byId(p.leagueTier());
    }

    /** Si cambió la semana, deja la ficha a cero para la nueva (la categoría se queda). */
    public static void rollWeek(PlayerProfile p, long week) {
        if (p.leagueWeek() != week) {
            p.setLeagueWeek(week);
            p.leagueBeaten().clear();
            p.setLeaguePoints(0);
        }
    }

    public static int battlesToday(PlayerProfile p, long day) {
        return p.leagueDay() == day ? p.leagueBattles() : 0;
    }

    /** Si puede retar a ese entrenador ahora. */
    public static ActionResult canChallenge(PlayerProfile p, Trainer trainer, long day, long week) {
        rollWeek(p, week);
        if (trainer == null) {
            return ActionResult.fail("league_unknown");
        }
        if (trainer.tier() != tier(p)) {
            return ActionResult.fail("league_wrong_tier", "caricraft.league.tier." + trainer.tier().id());
        }
        if (battlesToday(p, day) >= DAILY_BATTLES) {
            return ActionResult.fail("league_daily_limit", DAILY_BATTLES);
        }
        return ActionResult.ok("ok");
    }

    /** Apunta que empieza un combate (cuenta para el límite del día). */
    public static void recordBattle(PlayerProfile p, long day) {
        if (p.leagueDay() != day) {
            p.setLeagueDay(day);
            p.setLeagueBattles(0);
        }
        p.setLeagueBattles(p.leagueBattles() + 1);
    }

    /**
     * Resultado de un combate. La primera victoria de la semana contra ese entrenador da puntos (3 y 1 por cada Pokémon en
     * pie) y el premio de la categoría; las demás solo cuentan como práctica.
     *
     * @return el premio en Carins y CobbleDollars ({@code [carins, dollars]}), o {@code [0, 0]}
     */
    public static long[] recordResult(PlayerProfile p, Trainer trainer, boolean won, int survivors, long week) {
        rollWeek(p, week);
        if (!won || p.leagueBeaten().contains(trainer.id())) {
            return new long[]{0, 0};
        }
        p.leagueBeaten().add(trainer.id());
        p.setLeaguePoints(p.leaguePoints() + WIN_POINTS + SURVIVOR_POINTS * Math.max(0, survivors));
        p.setLeagueTotalWins(p.leagueTotalWins() + 1);
        return new long[]{trainer.tier().carins(), trainer.tier().dollars()};
    }

    /** Clasificación de la semana {@code week} en una categoría: por puntos y, a igualdad, por victorias. */
    public static List<Standing> standings(Map<String, PlayerProfile> profiles, Tier tier, long week) {
        List<Standing> out = new ArrayList<>();
        for (PlayerProfile p : profiles.values()) {
            if (p.leagueWeek() == week && tier(p) == tier && p.leaguePoints() > 0) {
                out.add(new Standing(p.uuid().toString(), p.name(), p.leaguePoints(), p.leagueBeaten().size()));
            }
        }
        out.sort(Comparator.comparingInt(Standing::points).reversed().thenComparing(Comparator.comparingInt(Standing::wins).reversed())
                .thenComparing(s -> s.name().toLowerCase(Locale.ROOT)));
        return out;
    }

    /**
     * Cierre de una semana para un jugador: sube de categoría si ganó a {@link #PROMOTE_WINS} entrenadores distintos y
     * guarda el premio de su puesto para cobrarlo. Devuelve la categoría nueva si sube, o {@code null}.
     */
    public static Tier closeWeek(PlayerProfile p, int position) {
        Tier current = tier(p);
        long prize = rankPrize(current, position);
        Tier promoted = null;
        if (p.leagueBeaten().size() >= PROMOTE_WINS && current != Tier.MASTER) {
            promoted = current.next();
            p.setLeagueTier(promoted.id());
            prize += promotionPrize(promoted);
        }
        p.setLeaguePending(p.leaguePending() + prize);
        p.setLeagueLastRank(position);
        return promoted;
    }
}
