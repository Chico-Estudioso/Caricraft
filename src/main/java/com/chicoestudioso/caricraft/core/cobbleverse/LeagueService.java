package com.chicoestudioso.caricraft.core.cobbleverse;

import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.party.PlayerProfile;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Mini Liga de CobbleCari: combates semanales contra entrenadores de la liga (personajes que reaparecen mejorados en cada
 * categoría) en seis categorías con nivel máximo. Los Pokémon del jugador por encima del máximo bajan a él solo en el combate,
 * siempre que su etapa evolutiva exista a ese nivel; para entrar en una categoría hace falta un level cap de COBBLEVERSE
 * igual o mayor que su máximo (y, en la de Campeones, haber vencido a los campeones de las cuatro regiones). Cada semana
 * hay clasificación nueva en cada categoría; la categoría NO se reinicia: el primero de cada una sube. Nada de esto cuenta
 * para la progresión de COBBLEVERSE.
 *
 * <p>Cada combate paga además una bolsa, gane o pierda ({@link #battlePurse}). La zona de entrenamiento deja combatir sin
 * clasificación contra todos los entrenadores de tu categoría para practicar y sacar dinero ({@link #trainingPurse}), con
 * un tope de combates pagados al día.
 */
public final class LeagueService {
    /** Combates al día por jugador. */
    public static final int DAILY_BATTLES = 10;
    /** Entrenadores de la categoría que tocan cada semana (de los personajes de la liga). */
    public static final int WEEKLY_TRAINERS = 5;
    /** Pokémon válidos que hacen falta para combatir. */
    public static final int MIN_TEAM = 3;
    /** Puntos por ganar a un entrenador por primera vez en la semana, y por cada Pokémon que quede en pie. */
    public static final int WIN_POINTS = 3;
    public static final int SURVIVOR_POINTS = 1;

    /** Categoría de la liga con su nivel máximo y lo que da cada victoria. */
    public enum Tier {
        BRONZE("bronze", 20, 25, 2_000),
        SILVER("silver", 35, 40, 4_000),
        GOLD("gold", 50, 60, 6_500),
        PLATINUM("platinum", 65, 85, 9_000),
        MASTER("master", 80, 120, 12_000),
        CHAMPION("champion", 100, 180, 18_000);

        private final String id;
        private final int maxLevel;
        private final long carins;
        private final long dollars;

        Tier(String id, int maxLevel, long carins, long dollars) {
            this.id = id;
            this.maxLevel = maxLevel;
            this.carins = carins;
            this.dollars = dollars;
        }

        public String id() {
            return id;
        }

        /** Nivel máximo de la categoría (al que combaten los rivales y al que bajan los Pokémon del jugador). */
        public int maxLevel() {
            return maxLevel;
        }

        public long carins() {
            return carins;
        }

        public long dollars() {
            return dollars;
        }

        public Tier next() {
            return this == CHAMPION ? CHAMPION : values()[ordinal() + 1];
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

    /** Entrenador de la liga: id (el de su JSON), categoría, personaje y nombre. */
    public record Trainer(String id, Tier tier, String character, String name) {
    }

    /** Puesto en la clasificación de la semana. */
    public record Standing(String player, String name, int points, int wins) {
    }

    /** Si un Pokémon puede combatir en la categoría: su etapa existe al nivel máximo (Charmeleon, 16, sí en Bronce). */
    public static boolean eligible(int stageMinLevel, Tier tier) {
        return stageMinLevel <= tier.maxLevel();
    }

    /** Nivel con el que combate: el suyo, o el máximo de la categoría si lo pasa. */
    public static int battleLevel(int level, Tier tier) {
        return Math.min(level, tier.maxLevel());
    }

    /**
     * Por qué no puede entrar en la categoría, o {@code null} si puede: le falta level cap de COBBLEVERSE o, en la de
     * Campeones, vencer a los campeones de las cuatro regiones.
     */
    public static ActionResult locked(Tier tier, int levelCap, boolean champions) {
        if (levelCap > 0 && levelCap < tier.maxLevel()) {
            return ActionResult.fail("league_level_cap", tier.maxLevel(), levelCap);
        }
        if (tier == Tier.CHAMPION && !champions) {
            return ActionResult.fail("league_need_champions");
        }
        return null;
    }

    /** Los {@link #WEEKLY_TRAINERS} de la categoría que tocan esta semana (los mismos para todos, cambian cada semana). */
    public static List<Trainer> weekly(List<Trainer> roster, Tier tier, long week) {
        List<Trainer> pool = new ArrayList<>(roster.stream().filter(t -> t.tier() == tier).toList());
        pool.sort(Comparator.comparing(Trainer::id));
        Collections.shuffle(pool, new Random(week * 31 + tier.ordinal()));
        return List.copyOf(pool.subList(0, Math.min(WEEKLY_TRAINERS, pool.size())));
    }

    /**
     * Un premio: Carins, CobbleDollars y objetos ({@code "id*cantidad"}).
     */
    public record Reward(long carins, long dollars, List<String> items) {
        public static final Reward NONE = new Reward(0, 0, List.of());

        public boolean empty() {
            return carins <= 0 && dollars <= 0 && items.isEmpty();
        }

        public Reward plus(Reward other) {
            List<String> all = new ArrayList<>(items);
            all.addAll(other.items);
            return new Reward(carins + other.carins, dollars + other.dollars, List.copyOf(all));
        }

        /** Multiplica el dinero (los objetos no cambian). */
        public Reward times(double factor) {
            double f = Double.isFinite(factor) ? Math.max(0, factor) : 1;
            return new Reward(Math.round(carins * f), Math.round(dollars * f), items);
        }
    }

    /** Contador diario de combates de entrenamiento pagados. */
    private static final String TRAINING_KEY = "league:training";

    /**
     * Bolsa de un combate de la liga, gane o pierda: al ganar, una quinta parte de los Carins y una cuarta de los ₽ de la
     * victoria de la categoría; al perder, la décima parte de cada cosa. Va aparte del premio de la primera victoria.
     */
    public static Reward battlePurse(Tier tier, boolean won) {
        return won ? new Reward(Math.max(1, tier.carins() / 5), tier.dollars() / 4, List.of())
                : new Reward(Math.max(1, tier.carins() / 10), tier.dollars() / 10, List.of());
    }

    /** Bolsa de un combate de la zona de entrenamiento: al ganar, Carins y ₽; al perder, solo unos pocos ₽. */
    public static Reward trainingPurse(Tier tier, boolean won) {
        return won ? new Reward(Math.max(1, tier.carins() / 10), tier.dollars() / 5, List.of())
                : new Reward(0, tier.dollars() / 20, List.of());
    }

    /** Entrenadores de la zona de entrenamiento: todos los de la categoría, ordenados. */
    public static List<Trainer> trainingRoster(List<Trainer> roster, Tier tier) {
        return roster.stream().filter(t -> t.tier() == tier).sorted(Comparator.comparing(Trainer::id)).toList();
    }

    /** Combates de entrenamiento pagados que le quedan hoy. */
    public static int trainingPaidLeft(PlayerProfile p, long day, int paidPerDay) {
        return Math.max(0, paidPerDay - CobbleverseService.counter(p, TRAINING_KEY, day));
    }

    /** Si puede entrenar contra ese entrenador: que sea de su categoría y que la categoría no esté cerrada para él. */
    public static ActionResult canTrain(PlayerProfile p, Trainer trainer, int levelCap, boolean champions) {
        if (trainer == null) {
            return ActionResult.fail("league_unknown");
        }
        if (trainer.tier() != tier(p)) {
            return ActionResult.fail("league_training_other_tier");
        }
        ActionResult lock = locked(trainer.tier(), levelCap, champions);
        return lock != null ? lock : ActionResult.ok("ok");
    }

    /**
     * Resultado de un combate de entrenamiento: paga la bolsa mientras queden combates pagados hoy; después cuenta como
     * práctica. Si el combate se cortó a la fuerza no paga ni gasta.
     */
    public static Reward recordTraining(PlayerProfile p, Trainer trainer, boolean won, boolean forced, long day, int paidPerDay) {
        if (forced || trainingPaidLeft(p, day, paidPerDay) <= 0) {
            return Reward.NONE;
        }
        CobbleverseService.count(p, TRAINING_KEY, day);
        return trainingPurse(trainer.tier(), won);
    }

    /** Puestos con premio cada semana en cada categoría. */
    public static final int PRIZED_PLACES = 4;

    /** Objetos del top 4 semanal de cada categoría (1.º a 4.º): mejores cuanto más alta es la categoría. */
    private static final Map<Tier, List<List<String>>> PODIUM_ITEMS = Map.of(
            Tier.BRONZE, List.of(List.of("cobblemon:rare_candy*3"), List.of("cobblemon:rare_candy*2"), List.of("cobblemon:rare_candy*1"),
                    List.of("cobblemon:exp_candy_m*2")),
            Tier.SILVER, List.of(List.of("cobblemon:rare_candy*5"), List.of("cobblemon:exp_candy_l*3"), List.of("cobblemon:exp_candy_l*2"),
                    List.of("cobblemon:exp_candy_l*1")),
            Tier.GOLD, List.of(List.of("cobblemon:ability_capsule*1", "cobblemon:rare_candy*5"), List.of("cobblemon:exp_candy_xl*2"),
                    List.of("cobblemon:exp_candy_xl*1"), List.of("cobblemon:rare_candy*3")),
            Tier.PLATINUM, List.of(List.of("cobblemon:ability_patch*1", "cobblemon:exp_candy_xl*3"), List.of("cobblemon:ability_capsule*1"),
                    List.of("cobblemon:exp_candy_xl*2"), List.of("cobblemon:exp_candy_xl*1")),
            Tier.MASTER, List.of(List.of("cobblemon:ability_patch*2", "cobblemon:exp_candy_xl*5"), List.of("cobblemon:ability_patch*1"),
                    List.of("cobblemon:ability_capsule*1"), List.of("cobblemon:exp_candy_xl*3")),
            Tier.CHAMPION, List.of(List.of("cobblemon:master_ball*1", "cobblemon:ability_patch*2"), List.of("cobblemon:ability_patch*2"),
                    List.of("cobblemon:ability_patch*1"), List.of("cobblemon:ability_capsule*2")));

    /** Premio por ganar a un entrenador (la primera vez en la semana). */
    public static Reward winReward(Tier tier) {
        return new Reward(tier.carins(), tier.dollars(), List.of());
    }

    /** Premio semanal por puesto dentro de la categoría (del 1.º al 4.º); crece con la categoría. */
    public static Reward podiumReward(Tier tier, int position) {
        if (position < 1 || position > PRIZED_PLACES) {
            return Reward.NONE;
        }
        long carins = new long[]{300, 180, 100, 60}[position - 1] * (tier.ordinal() + 1);
        long dollars = new long[]{5, 3, 2, 1}[position - 1] * tier.dollars();
        return new Reward(carins, dollars, PODIUM_ITEMS.get(tier).get(position - 1));
    }

    /** Premio por subir a {@code tier}. */
    public static Reward promotionReward(Tier tier) {
        return tier == Tier.BRONZE ? Reward.NONE : new Reward(150L * tier.ordinal(), 2_000L * tier.ordinal(), List.of());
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

    /** Si puede retar a ese entrenador ahora (sin contar el equipo, que lo mira el servidor). */
    public static ActionResult canChallenge(PlayerProfile p, Trainer trainer, List<Trainer> thisWeek, long day, long week, int levelCap,
                                            boolean champions) {
        rollWeek(p, week);
        if (trainer == null) {
            return ActionResult.fail("league_unknown");
        }
        if (trainer.tier() != tier(p) || !thisWeek.contains(trainer)) {
            return ActionResult.fail("league_not_this_week");
        }
        ActionResult lock = locked(trainer.tier(), levelCap, champions);
        if (lock != null) {
            return lock;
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
     * pie) y el premio de la categoría; las demás cuentan como práctica.
     *
     * @return el premio de la victoria, o {@link Reward#NONE}
     */
    public static Reward recordResult(PlayerProfile p, Trainer trainer, boolean won, int survivors, long week) {
        rollWeek(p, week);
        if (!won || p.leagueBeaten().contains(trainer.id())) {
            return Reward.NONE;
        }
        p.leagueBeaten().add(trainer.id());
        p.setLeaguePoints(p.leaguePoints() + WIN_POINTS + SURVIVOR_POINTS * Math.max(0, survivors));
        p.setLeagueTotalWins(p.leagueTotalWins() + 1);
        return winReward(trainer.tier());
    }

    /** Clasificación de la semana {@code week} en una categoría: por puntos y, a igualdad, por victorias. */
    public static List<Standing> standings(Map<?, PlayerProfile> profiles, Tier tier, long week) {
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
     * Cierre de una semana para un jugador que puntuó: el primero de su categoría sube (la de Campeones ya es la última) y
     * cada uno guarda el premio de su puesto para cobrarlo. Devuelve la categoría nueva si sube, o {@code null}.
     */
    public static Tier closeWeek(PlayerProfile p, int position) {
        Tier current = tier(p);
        addPending(p, podiumReward(current, position));
        Tier promoted = null;
        if (position == 1 && current != Tier.CHAMPION) {
            promoted = current.next();
            p.setLeagueTier(promoted.id());
            addPending(p, promotionReward(promoted));
        }
        p.setLeagueLastRank(position);
        p.setLeagueClosed(p.leagueWeek());
        return promoted;
    }

    /** Suma un premio a lo que hay por cobrar. */
    public static void addPending(PlayerProfile p, Reward reward) {
        p.setLeaguePending(p.leaguePending() + reward.carins());
        p.setLeaguePendingDollars(p.leaguePendingDollars() + reward.dollars());
        p.leaguePendingItems().addAll(reward.items());
    }

    /** Lo que hay por cobrar, y lo deja a cero. */
    public static Reward takePending(PlayerProfile p) {
        Reward reward = new Reward(p.leaguePending(), p.leaguePendingDollars(), List.copyOf(p.leaguePendingItems()));
        p.setLeaguePending(0);
        p.setLeaguePendingDollars(0);
        p.leaguePendingItems().clear();
        return reward;
    }
}
