package com.chicoestudioso.caricraft.core.challenge;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.chronicle.ChronicleEntry;
import com.chicoestudioso.caricraft.core.chronicle.ChronicleService;
import com.chicoestudioso.caricraft.core.economy.EconomyService;
import com.chicoestudioso.caricraft.core.party.Party;

import java.util.UUID;

/**
 * Reglas del Desafío Dúo, sin Minecraft.
 *
 * <p>El servidor pasa un índice de día que cambia al amanecer (ver {@link #dayIndex(long)}), de modo que la
 * noche pertenece al mismo índice que la tarde anterior. Cada {@code intervalNights} noches hay un desafío
 * obligatorio; el dúo puede adelantarlo a la noche actual, lo que reinicia la cuenta.</p>
 */
public final class ChallengeService {
    public static final long TICKS_PER_DAY = 24_000L;
    public static final long NIGHT_START = 13_000L;
    public static final long NIGHT_END = 23_000L;
    /** Oleadas por noche (anochecer, medianoche y madrugada). */
    public static final int WAVES = 3;
    public static final String STAT_KILLS = "challenge_kills";
    public static final String STAT_BOSSES = "challenge_bosses";

    /**
     * Un jefe del desafío: una versión gigante y reforzada de un mob del desafío (los de la lista que ya se permiten
     * en COBBLEVERSE, así MobsBeGone no los bloquea). Los números son los del primer ciclo; luego crecen.
     *
     * @param entity tipo de entidad vanilla
     * @param scale  tamaño (atributo {@code scale})
     */
    public record Boss(String id, String entity, double health, double damage, double armor, double scale) {
    }

    /** Uno cada {@code bossEvery} niveles, en este orden y en bucle. */
    public static final java.util.List<Boss> BOSSES = java.util.List.of(
            new Boss("zombie_king", "minecraft:zombie", 120, 4, 8, 1.8),
            new Boss("spider_queen", "minecraft:spider", 150, 4, 6, 2.2),
            new Boss("skeleton_captain", "minecraft:skeleton", 170, 4, 10, 1.6),
            new Boss("great_witch", "minecraft:witch", 200, 3, 8, 1.6),
            new Boss("end_colossus", "minecraft:enderman", 240, 6, 10, 1.5),
            new Boss("abyssal_drowned", "minecraft:drowned", 280, 5, 12, 1.8));

    /** Multiplicador externo de la experiencia (eventos semanales). */
    private java.util.function.DoubleSupplier xpMultiplier = () -> 1.0;

    private final CaricraftConfig config;
    private final EconomyService economy;
    private final ChronicleService chronicle;

    public ChallengeService(CaricraftConfig config, EconomyService economy, ChronicleService chronicle) {
        this.config = config;
        this.economy = economy;
        this.chronicle = chronicle;
    }

    /** Índice de día que cambia al amanecer (tick 23000), no a medianoche. */
    public static long dayIndex(long dayTime) {
        return Math.floorDiv(dayTime + (TICKS_PER_DAY - NIGHT_END), TICKS_PER_DAY);
    }

    /** Oleada de la noche: 0 al anochecer, 1 a medianoche y 2 de madrugada (fuera de la noche, 0). */
    public static int wave(long dayTime) {
        if (!isNight(dayTime)) {
            return 0;
        }
        long t = Math.floorMod(dayTime, TICKS_PER_DAY);
        return t < 16_000 ? 0 : t < 19_500 ? 1 : 2;
    }

    public static boolean isNight(long dayTime) {
        long t = Math.floorMod(dayTime, TICKS_PER_DAY);
        return t >= NIGHT_START && t < NIGHT_END;
    }

    public boolean enabled() {
        return config.challenge.enabled;
    }

    // ------------------------------------------------------------------ nivel por experiencia

    /** Experiencia para pasar del nivel {@code level} al siguiente: {@code xpPerLevel × (1 + xpGrowth × (level − 1))}. */
    public long xpStep(int level) {
        CaricraftConfig.ChallengeConfig c = config.challenge;
        return Math.max(1, Math.round(c.xpPerLevel * (1 + c.xpGrowth * (Math.max(1, level) - 1))));
    }

    /** Experiencia total necesaria para llegar a un nivel (el 1 empieza en 0). */
    public long xpForLevel(int level) {
        long total = 0;
        for (int i = 1; i < Math.min(level, config.challenge.maxLevel); i++) {
            total += xpStep(i);
        }
        return total;
    }

    public int levelFromXp(long xp) {
        int level = 1;
        while (level < config.challenge.maxLevel && xp >= xpForLevel(level + 1)) {
            level++;
        }
        return level;
    }

    /** Grupos de antes de la experiencia: empiezan con la necesaria para su nivel por noches superadas. */
    private void migrate(Party party) {
        ChallengeState s = party.challenge();
        if (s.legacyLevel) {
            s.legacyLevel = false;
            int legacy = Math.min(config.challenge.maxLevel, 1 + s.nightsCompleted / config.challenge.nightsPerLevel);
            s.xp = Math.max(s.xp, xpForLevel(legacy));
        }
    }

    public int level(Party party) {
        migrate(party);
        return levelFromXp(party.challenge().xp);
    }

    public long xp(Party party) {
        migrate(party);
        return party.challenge().xp;
    }

    public void setXpMultiplier(java.util.function.DoubleSupplier multiplier) {
        this.xpMultiplier = multiplier == null ? () -> 1.0 : multiplier;
    }

    /** Suma experiencia (kills, escuadrones, noches, cofres). Devuelve el nivel que tenía antes. */
    public int gainXp(Party party, long amount) {
        int before = level(party);
        if (amount > 0) {
            party.challenge().xp += Math.max(1, Math.round(amount * xpMultiplier.getAsDouble()));
        }
        return before;
    }

    // ------------------------------------------------------------------ jefes

    public boolean bossesEnabled() {
        return enabled() && config.challenge.bosses;
    }

    /** Nivel del primer jefe que el grupo ya puede combatir y no ha derrotado (5, 10…), o 0 si no hay. */
    public int pendingBossLevel(Party party) {
        if (!bossesEnabled()) {
            return 0;
        }
        int every = config.challenge.bossEvery;
        int level = level(party);
        for (int milestone = every; milestone <= level; milestone += every) {
            if (!party.challenge().bossDefeated(milestone)) {
                return milestone;
            }
        }
        return 0;
    }

    /** Siguiente nivel con jefe que aún no se ha alcanzado. */
    public int nextBossLevel(Party party) {
        int every = config.challenge.bossEvery;
        int level = level(party);
        int next = (level / every + 1) * every;
        return next <= config.challenge.maxLevel ? next : 0;
    }

    /** Jefe de ese nivel (5 → el primero…), con la fuerza del ciclo en el que está. */
    public Boss boss(int milestone) {
        int index = Math.max(0, milestone / config.challenge.bossEvery - 1);
        Boss base = BOSSES.get(index % BOSSES.size());
        double scale = 1 + 0.5 * (index / BOSSES.size()) + 0.04 * milestone;
        return new Boss(base.id(), base.entity(), Math.round(base.health() * scale), base.damage() * scale, base.armor(), base.scale());
    }

    /** Carins por derrotar al jefe de ese nivel. */
    public long bossReward(int milestone) {
        return config.challenge.bossReward == 0 ? 0 : config.challenge.bossReward + 20L * milestone;
    }

    /**
     * El dúo derrota al jefe de ese nivel: Carins, experiencia, estadística, crónica y registro para la vitrina.
     *
     * @return Carins ganados, o -1 si ese jefe ya estaba derrotado
     */
    public long onBossDefeated(Party party, int milestone, UUID player, String playerName, String players, long now) {
        if (party.challenge().bossDefeated(milestone)) {
            return -1;
        }
        Boss boss = boss(milestone);
        party.challenge().bosses.add(new ChallengeState.BossRecord(milestone, boss.id(), now, players));
        party.incrementStat(STAT_BOSSES, 1);
        chronicle.add(party, ChronicleEntry.BOSS_DEFEATED, player, playerName, "caricraft.boss." + boss.id(), String.valueOf(milestone));
        gainXp(party, config.challenge.xpPerBoss);
        long reward = bossReward(milestone);
        if (reward > 0 && economy.credit(party.wallet(), reward, "challenge_boss", boss.id(),
                "boss:" + party.id() + ":" + milestone) == EconomyService.Result.OK) {
            party.challenge().totalCarins += reward;
            return reward;
        }
        return 0;
    }

    /** Experiencia de un mob derrotado: más cuanto más fuerte; triple si es élite. */
    public long killXp(int mobLevel, boolean elite) {
        long base = config.challenge.xpPerKill + Math.max(1, mobLevel) / 5;
        return elite ? base * 3 : base;
    }

    /** Nivel con el que aparecen ahora los mobs: nivel del grupo más la oleada (con el tope de los días de gracia). */
    public int effectiveLevel(Party party, int wave) {
        return Math.min(graceCap(party), difficultyLevel(party) + (config.challenge.waves ? Math.max(0, Math.min(2, wave)) : 0));
    }

    // ------------------------------------------------------------------ valoración de las noches

    /** Ajuste de dificultad mínimo y máximo que dan las valoraciones. */
    public static final int MIN_ADJUST = -8;
    public static final int MAX_ADJUST = 4;
    /** Valoraciones posibles y cuánto mueven el ajuste. */
    public static final java.util.Map<String, Integer> RATINGS = java.util.Map.of(
            "muy_facil", 2, "facil", 1, "normal", 0, "dificil", -1, "muy_dificil", -2);

    /** Nivel con el que salen los mobs: el del dúo más el ajuste de las valoraciones (al menos 1). */
    public int difficultyLevel(Party party) {
        return Math.max(1, level(party) + party.challenge().adjust);
    }

    /**
     * Parte de los mobs del desafío que no llegan a aparecer: con el ajuste en negativo (noches valoradas difíciles), un 8 %
     * menos por punto, hasta la mitad. Con el ajuste en positivo no aparecen más (se hacen más fuertes).
     */
    public double spawnSkipChance(Party party) {
        int adjust = party.challenge().adjust;
        return adjust >= 0 ? 0 : Math.min(0.5, 0.08 * -adjust);
    }

    /**
     * El dúo valora la última noche: muy fácil y fácil la endurecen (+2 / +1), difícil y muy difícil la suavizan (−1 / −2).
     * Una valoración por noche (la da el primero que conteste).
     */
    public ActionResult rate(Party party, String rating, String playerName) {
        ChallengeState s = party.challenge();
        Integer delta = RATINGS.get(rating);
        if (delta == null) {
            return ActionResult.fail("invalid_request");
        }
        if (s.ratePendingDay == ChallengeState.NONE) {
            return ActionResult.fail("challenge_rate_none");
        }
        s.adjust = Math.max(MIN_ADJUST, Math.min(MAX_ADJUST, s.adjust + delta));
        s.ratePendingDay = ChallengeState.NONE;
        s.lastRating = rating;
        s.ratedBy = playerName == null ? "" : playerName;
        return ActionResult.ok("challenge_rated", "caricraft.challenge.rating." + rating, s.adjust);
    }

    /** Probabilidad de que un mob sea élite a este nivel. */
    public double eliteChance(int effectiveLevel) {
        return eliteChance(effectiveLevel, ChallengeTier.OVERWORLD);
    }

    /** Probabilidad de élite en una categoría: las altas suman su {@code eliteBonus} (también al tope). */
    public double eliteChance(int effectiveLevel, ChallengeTier tier) {
        double bonus = tierConfig(tier) == null ? 0 : tierConfig(tier).eliteBonus;
        return config.challenge.elites ? Math.min(0.25 + bonus, 0.04 + 0.01 * effectiveLevel + bonus) : 0;
    }

    /** Probabilidad de que un mob aparezca acompañado (horda) a este nivel. */
    public double hordeChance(int effectiveLevel) {
        return hordeChance(effectiveLevel, ChallengeTier.OVERWORLD, false);
    }

    /** Probabilidad de horda en una categoría. Durante los días de gracia no hay hordas. */
    public double hordeChance(int effectiveLevel, ChallengeTier tier, boolean grace) {
        if (!config.challenge.hordes || grace) {
            return 0;
        }
        double bonus = tierConfig(tier) == null ? 0 : tierConfig(tier).hordeBonus;
        return Math.min(0.5 + bonus, 0.03 * effectiveLevel + bonus);
    }

    // ------------------------------------------------------------------ categorías y días de gracia

    /** Categoría del grupo (siempre la superficie si las categorías están desactivadas). */
    public ChallengeTier tier(Party party) {
        return config.challenge.tiers ? party.challenge().tier : ChallengeTier.OVERWORLD;
    }

    private CaricraftConfig.TierConfig tierConfig(ChallengeTier tier) {
        if (!config.challenge.tiers || tier == null) {
            return null;
        }
        return switch (tier) {
            case OVERWORLD -> null;
            case NETHER -> config.challenge.nether;
            case END -> config.challenge.end;
        };
    }

    /**
     * Alguien del grupo ha entrado en una dimensión de una categoría más alta: el desafío sube para siempre.
     *
     * @return verdadero si la categoría ha subido
     */
    public boolean reachTier(Party party, ChallengeTier tier, UUID player, String playerName) {
        ChallengeState s = party.challenge();
        if (!config.challenge.tiers || tier == null || tier.ordinal() <= s.tier.ordinal()) {
            return false;
        }
        s.tier = tier;
        chronicle.add(party, ChronicleEntry.CHALLENGE_TIER, player, playerName == null ? "" : playerName, tier.key());
        return true;
    }

    /** Pone la categoría tal cual (administración y pruebas), sin crónica. */
    public void setTier(Party party, ChallengeTier tier) {
        party.challenge().tier = tier == null ? ChallengeTier.OVERWORLD : tier;
    }

    /** Días de gracia que le quedan al grupo (0 = ninguno). Solo en la superficie: entrar en el Nether la termina. */
    public int graceDaysLeft(Party party) {
        ChallengeState s = party.challenge();
        int days = config.challenge.graceDays;
        if (!config.challenge.tiers || days <= 0 || s.tier != ChallengeTier.OVERWORLD
                || s.startDay == ChallengeState.UNSET || s.currentDay == ChallengeState.UNSET) {
            return 0;
        }
        return (int) Math.max(0, days - Math.max(0, s.currentDay - s.startDay));
    }

    /** Nivel máximo de los mobs durante la gracia: 2 al empezar, luego 3 y 4. Sin gracia, sin tope. */
    public int graceCap(Party party) {
        int left = graceDaysLeft(party);
        if (left <= 0) {
            return Integer.MAX_VALUE;
        }
        int days = config.challenge.graceDays;
        return 2 + 3 * (days - left) / days;
    }

    /** Daño extra por nivel en el Infierno y el Fin, sobre el daño propio del mob (antes de multiplicar por la categoría). */
    public static final double TIER_DAMAGE_PER_LEVEL = 0.05;

    /**
     * Refuerzo de un mob del desafío. En la superficie crece en línea recta ({@code overworldHealthPerLevel} de vida y
     * {@code overworldDamagePerLevel} de daño por nivel, +4 % cada uno) hasta {@code overworldCap}. En el Infierno y el Fin la
     * vida crece de forma exponencial ({@code healthBase × healthGrowth^nivel}, con tope), el equipo y los efectos van
     * algunos niveles por delante y hay Absorción y resistencia al fuego. El daño extra es siempre sobre el daño propio del
     * mob: no multiplica el arma ni los efectos. Su armadura, la Protección y la Resistencia juntas no quitan más de
     * {@code maxReduction} del golpe de un jugador (antes llegaban al 85 % en el Infierno y hacían falta 30 espadazos).
     */
    public ChallengeScaling scaling(ChallengeTier tier, int mobLevel) {
        int level = Math.max(1, mobLevel);
        CaricraftConfig.TierConfig t = tierConfig(tier);
        if (t == null) {
            int capped = config.challenge.tiers ? Math.min(level, config.challenge.overworldCap) : level;
            return new ChallengeScaling(ChallengeTier.OVERWORLD, capped, 1 + config.challenge.overworldHealthPerLevel * capped,
                    1 + config.challenge.overworldDamagePerLevel * capped, capped, capped, 0, false, config.challenge.overworldMaxReduction);
        }
        double health = Math.min(t.maxHealthFactor, t.healthBase * Math.pow(t.healthGrowth, level));
        double damage = (1 + TIER_DAMAGE_PER_LEVEL * level) * t.damage;
        int absorption = t.absorptionEvery > 0 ? Math.min(10, level / t.absorptionEvery) : 0;
        return new ChallengeScaling(tier, level, health, damage, level + t.gearBonus, level + t.effectBonus, absorption, true,
                t.maxReduction);
    }

    /** Multiplicador de los Carins del desafío en la categoría del grupo. */
    public double rewardMultiplier(Party party) {
        CaricraftConfig.TierConfig t = tierConfig(tier(party));
        return t == null ? 1.0 : t.rewardMultiplier;
    }

    /** Multiplicador de la vida de los jefes en la categoría del grupo. */
    public double bossHealthMultiplier(Party party) {
        CaricraftConfig.TierConfig t = tierConfig(tier(party));
        return t == null ? 1.0 : t.bossHealth;
    }

    private long withTier(Party party, long reward) {
        return reward <= 0 ? reward : Math.round(reward * rewardMultiplier(party));
    }

    /** Noches que faltan para el próximo desafío obligatorio (0 = esta noche). */
    public long nightsUntilForced(Party party, long day) {
        ChallengeState s = party.challenge();
        if (s.scheduledDay == day || s.active) {
            return 0;
        }
        long last = s.lastChallengeDay == ChallengeState.UNSET ? day : s.lastChallengeDay;
        return Math.max(0, config.challenge.intervalNights - (day - last));
    }

    /** ¿Es noche de desafío para este grupo (activa o a punto de empezar)? */
    public boolean isChallengeNight(Party party, long day, boolean night) {
        ChallengeState s = party.challenge();
        return enabled() && (s.active || (night && s.scheduledDay == day));
    }

    /**
     * Avanza el estado. Se llama periódicamente (cada segundo) mientras algún miembro está conectado.
     *
     * @return evento producido, o {@code null}
     */
    public ChallengeEvent update(Party party, long day, boolean night) {
        ChallengeState s = party.challenge();
        if (s.lastChallengeDay == ChallengeState.UNSET) {
            s.lastChallengeDay = day; // el primer desafío obligatorio llega dentro de N noches
        }
        s.currentDay = day;
        if (s.startDay == ChallengeState.UNSET) {
            // Los grupos que ya jugaban no tienen gracia: no se les rebaja el desafío de golpe.
            boolean played = s.nightsCompleted > 0 || s.xp > 0 || s.legacyLevel;
            s.startDay = played ? day - config.challenge.graceDays : day;
        }
        if (s.active) {
            boolean ended = !enabled() || !night || day != s.scheduledDay;
            if (!ended) {
                return null;
            }
            boolean survived = enabled() && (day == s.scheduledDay || day == s.scheduledDay + 1);
            return end(party, survived);
        }
        if (!enabled()) {
            s.scheduledDay = ChallengeState.NONE;
            return null;
        }
        if (s.scheduledDay != ChallengeState.NONE && s.scheduledDay < day) {
            s.scheduledDay = ChallengeState.NONE; // programado para una noche que ya pasó sin jugar
        }
        if (night) {
            if (s.scheduledDay != day && day - s.lastChallengeDay >= config.challenge.intervalNights) {
                s.scheduledDay = day;
                s.forced = true;
            }
            if (s.scheduledDay == day) {
                s.active = true;
                s.nightKills = 0;
                s.nightCarins = 0;
                return new ChallengeEvent(ChallengeEvent.Kind.STARTED, s.forced, level(party), 0, 0, 0);
            }
        }
        return null;
    }

    private ChallengeEvent end(Party party, boolean survived) {
        ChallengeState s = party.challenge();
        int previous = level(party);
        long day = s.scheduledDay;
        int kills = s.nightKills;
        s.active = false;
        s.lastChallengeDay = day;
        s.scheduledDay = ChallengeState.NONE;
        s.forced = false;
        if (config.challenge.nightRatings) {
            s.ratePendingDay = day; // al amanecer, el dúo dice qué tal ha ido
        }
        long bonus = 0;
        if (survived) {
            s.nightsCompleted++;
            if (config.challenge.nightReward > 0
                    && economy.credit(party.wallet(), config.challenge.nightReward, "challenge_night", String.valueOf(day),
                    "challenge:" + party.id() + ":" + day) == EconomyService.Result.OK) {
                bonus = config.challenge.nightReward;
                s.nightCarins += bonus;
                s.totalCarins += bonus;
            }
            chronicle.add(party, ChronicleEntry.CHALLENGE_SURVIVED, null, "", String.valueOf(s.nightsCompleted),
                    String.valueOf(kills), String.valueOf(s.nightCarins));
            gainXp(party, config.challenge.xpPerNight);
            // Pases para saltar noches: uno cada skipEveryNights superadas, hasta maxSkipPasses.
            if (config.challenge.skipEveryNights > 0) {
                s.passProgress++;
                if (s.passProgress >= config.challenge.skipEveryNights) {
                    s.passProgress = 0;
                    s.passes = Math.min(Math.max(0, config.challenge.maxSkipPasses), s.passes + 1);
                }
            }
        }
        return new ChallengeEvent(survived ? ChallengeEvent.Kind.SURVIVED : ChallengeEvent.Kind.ENDED, false,
                level(party), kills, s.nightCarins, bonus, previous);
    }

    /** El dúo adelanta el desafío a la noche actual (o a la de hoy si aún es de día). */
    public ActionResult bringForward(Party party, long day, boolean night) {
        if (!enabled()) {
            return ActionResult.fail("challenge_disabled");
        }
        ChallengeState s = party.challenge();
        if (s.active) {
            return ActionResult.fail("challenge_active");
        }
        if (s.scheduledDay == day) {
            return ActionResult.fail("challenge_already_scheduled");
        }
        s.scheduledDay = day;
        s.forced = false;
        return ActionResult.ok(night ? "challenge_starting" : "challenge_scheduled");
    }

    /** Carins que cuesta además usar un pase: {@code skipBaseCost + skipCostPerLevel × nivel}. */
    public long skipCost(Party party) {
        return config.challenge.skipBaseCost + config.challenge.skipCostPerLevel * level(party);
    }

    /**
     * Usa un pase para saltar la próxima noche obligatoria: no hay desafío esa noche (ni premio) y la siguiente llega
     * {@code intervalNights} después. No se puede con el desafío en marcha, con uno adelantado por el dúo ni si la próxima
     * noche es un asedio a la aldea ({@code raidNext}).
     */
    public ActionResult skipNight(Party party, long day, boolean raidNext) {
        if (!enabled()) {
            return ActionResult.fail("challenge_disabled");
        }
        ChallengeState s = party.challenge();
        if (s.active) {
            return ActionResult.fail("challenge_active");
        }
        if (s.scheduledDay == day) {
            return ActionResult.fail("challenge_skip_scheduled");
        }
        if (raidNext) {
            return ActionResult.fail("challenge_skip_raid");
        }
        if (s.passes <= 0) {
            return ActionResult.fail("challenge_no_pass", config.challenge.skipEveryNights);
        }
        long cost = skipCost(party);
        EconomyService.Result paid = economy.debit(party.wallet(), cost, "challenge_skip", String.valueOf(day));
        if (paid == EconomyService.Result.INSUFFICIENT_FUNDS) {
            return ActionResult.fail("insufficient_funds", cost - party.wallet().balance());
        }
        if (paid != EconomyService.Result.OK) {
            return ActionResult.fail("invalid_amount");
        }
        if (s.lastChallengeDay == ChallengeState.UNSET) {
            s.lastChallengeDay = day;
        }
        long skippedDay = day + nightsUntilForced(party, day);
        s.lastChallengeDay = skippedDay;
        s.passes--;
        s.skipped++;
        return ActionResult.ok("challenge_skipped", skippedDay - day, cost, config.challenge.intervalNights);
    }

    /** Cómo de fuertes son los mobs a un nivel (con el tope de los días de gracia): refuerzo, élites, hordas y escuadrones. */
    public record Power(int level, ChallengeScaling scaling, double elite, double horde, int squads, int squadSize) {
    }

    public Power power(Party party, int groupLevel) {
        ChallengeTier tier = tier(party);
        boolean grace = graceDaysLeft(party) > 0;
        int level = Math.min(graceCap(party), Math.max(1, groupLevel + party.challenge().adjust));
        return new Power(level, scaling(tier, level), eliteChance(level, tier), hordeChance(level, tier, grace), squadsPerNight(level),
                squadSize(level));
    }

    /** Fuerza el final (administración). */
    public ChallengeEvent forceEnd(Party party) {
        return party.challenge().active ? end(party, false) : null;
    }

    // ------------------------------------------------------------------ escuadrones

    /** Escuadrones por noche: 1, y uno más cada 8 niveles, hasta {@code maxSquadsPerNight}. */
    public int squadsPerNight(int level) {
        if (!config.challenge.squads) {
            return 0;
        }
        return Math.min(config.challenge.maxSquadsPerNight, 1 + (Math.max(1, level) - 1) / 8);
    }

    /** Mobs por escuadrón, capitán incluido: 3, y uno más cada 5 niveles (máx. 7). */
    public static int squadSize(int level) {
        return Math.min(7, 3 + Math.max(1, level) / 5);
    }

    /** Tabla de botín: 1 (niveles 1–9), 2 (10–19) o 3 (20 o más). */
    public static int lootTier(int level) {
        return level >= 20 ? 3 : level >= 10 ? 2 : 1;
    }

    /** Hora (dentro del día) a la que aparece el escuadrón {@code index} de {@code count}, repartidos por la noche. */
    public static long squadTime(int index, int count) {
        long span = NIGHT_END - NIGHT_START - 2_000L;
        return NIGHT_START + 600L + span * index / Math.max(1, count);
    }

    /** Carins por derrotar un escuadrón: {@code squadReward + 5 × nivel}. */
    public long squadReward(int level) {
        return config.challenge.squadReward == 0 ? 0 : config.challenge.squadReward + 5L * Math.max(1, level);
    }

    /**
     * El dúo ha derrotado un escuadrón: recompensa, estadística y crónica.
     *
     * @return Carins ganados (0 si el desafío ya no está activo)
     */
    public long onSquadDefeated(Party party, int level, UUID player, String playerName) {
        ChallengeState s = party.challenge();
        if (!s.active) {
            return 0;
        }
        party.incrementStat("challenge_squads", 1);
        chronicle.add(party, ChronicleEntry.SQUAD_DEFEATED, player, playerName, String.valueOf(level));
        gainXp(party, config.challenge.xpPerSquad);
        long reward = withTier(party, squadReward(level));
        if (reward > 0 && economy.credit(party.wallet(), reward, "challenge_squad", "", null) == EconomyService.Result.OK) {
            s.nightCarins += reward;
            s.totalCarins += reward;
            return reward;
        }
        return 0;
    }

    /** Un miembro ha derrotado un mob del desafío (nivel 1, no élite). */
    public long onKill(Party party) {
        return onKill(party, level(party), false);
    }

    /**
     * Un miembro ha derrotado un mob del desafío. Recompensa: {@code killReward + nivel/2}, triple si es élite.
     *
     * @return Carins ganados
     */
    public long onKill(Party party, int mobLevel, boolean elite) {
        ChallengeState s = party.challenge();
        if (!s.active) {
            return 0;
        }
        s.nightKills++;
        s.totalKills++;
        party.incrementStat(STAT_KILLS, 1);
        gainXp(party, killXp(mobLevel, elite));
        if (elite) {
            party.incrementStat("challenge_elites", 1);
        }
        long base = config.challenge.killReward == 0 ? 0 : config.challenge.killReward + Math.max(1, mobLevel) / 2;
        long reward = withTier(party, elite ? base * 3 : base);
        if (reward > 0 && economy.credit(party.wallet(), reward, "challenge_kill", "", null) == EconomyService.Result.OK) {
            s.nightCarins += reward;
            s.totalCarins += reward;
            return reward;
        }
        return 0;
    }

    // ------------------------------------------------------------------ cofres del desafío por el mundo

    /** Oleadas de la emboscada: 2 (niveles 1–9), 3 (10–19) o 4 (20 o más). */
    public static int chestWaves(int level) {
        return level >= 20 ? 4 : level >= 10 ? 3 : 2;
    }

    /** Mobs por oleada: 3, y uno más cada 4 niveles (máx. 8). La última oleada trae uno más (el capitán). */
    public static int chestWaveSize(int level, int wave, int waves) {
        int base = Math.min(8, 3 + Math.max(1, level) / 4);
        return wave >= waves ? base + 1 : base;
    }

    /** Nivel del Pokémon guardián: 12 + 2 por nivel de desafío, entre 10 y 80. */
    public static int guardianLevel(int level) {
        return Math.max(10, Math.min(80, 12 + 2 * Math.max(1, level)));
    }

    /** Carins por conquistar un cofre: {@code chestReward + 5 × nivel}. */
    public long chestReward(int level) {
        return config.challenge.chestReward == 0 ? 0 : config.challenge.chestReward + 5L * Math.max(1, level);
    }

    /**
     * El dúo conquista un cofre del desafío (de día o de noche): Carins, experiencia, estadística y crónica.
     *
     * @return Carins ganados
     */
    public long onChestConquered(Party party, int level, boolean guardian, UUID player, String playerName) {
        party.incrementStat("challenge_chests", 1);
        chronicle.add(party, guardian ? ChronicleEntry.GUARDIAN_DEFEATED : ChronicleEntry.CHEST_CONQUERED, player, playerName,
                String.valueOf(level));
        gainXp(party, config.challenge.xpPerChest);
        long reward = withTier(party, chestReward(level));
        if (reward > 0 && economy.credit(party.wallet(), reward, "challenge_chest", "", null) == EconomyService.Result.OK) {
            party.challenge().totalCarins += reward;
            return reward;
        }
        return 0;
    }

    /** Experiencia por un mob de la emboscada de un cofre (cuenta igual que en la noche, sin Carins). */
    public void onAmbushKill(Party party, int mobLevel, boolean elite) {
        party.challenge().totalKills++;
        party.incrementStat(STAT_KILLS, 1);
        gainXp(party, killXp(mobLevel, elite));
    }
}
