package com.chicoestudioso.caricraft.core.cobbleverse;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.Clock;
import com.chicoestudioso.caricraft.core.cobbleverse.CobbleverseCatalog.Gift;
import com.chicoestudioso.caricraft.core.cobbleverse.CobbleverseCatalog.Offer;
import com.chicoestudioso.caricraft.core.party.PlayerProfile;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * Reglas de la parte Cobbleverse del Mercado: ofertas del día, límites por jugador, regalo misterioso diario
 * y ventas de Pokémon. El dinero es CobbleDollars (de otro mod), así que aquí solo se decide; el servidor
 * cobra, paga y entrega.
 */
public final class CobbleverseService {
    public static final long DAY_MS = 86_400_000L;

    private final CaricraftConfig config;
    private final CobbleverseCatalog catalog;
    private final Clock clock;

    public CobbleverseService(CaricraftConfig config, CobbleverseCatalog catalog, Clock clock) {
        this.config = config;
        this.catalog = catalog;
        this.clock = clock;
    }

    public CobbleverseCatalog catalog() {
        return catalog;
    }

    /** Activado en la configuración (el servidor comprueba además que Cobblemon esté instalado). */
    public boolean enabled() {
        return config.cobbleverse.enabled;
    }

    private com.chicoestudioso.caricraft.core.GameCalendar calendar() {
        return com.chicoestudioso.caricraft.core.GameCalendar.of(config.timeZone);
    }

    /** Día en la zona horaria configurada: todo lo diario cambia a las 00:00 locales. */
    public long day() {
        return calendar().day(clock.now());
    }

    public long nextDayAt() {
        return calendar().nextDayAt(clock.now());
    }

    /** Ofertas de hoy: las mismas para todos, distintas cada día. */
    public List<Offer> offersOfDay(long day) {
        List<Offer> shuffled = new ArrayList<>(catalog.offers());
        Collections.shuffle(shuffled, new Random(day * 7_919L + 104_729L));
        return List.copyOf(shuffled.subList(0, catalog.dailyOffers()));
    }

    static void rollDay(PlayerProfile profile, long day) {
        if (profile.cobbleverseDay() != day) {
            profile.setCobbleverseDay(day);
            profile.setSalesToday(0);
            profile.setWondersToday(0);
            profile.boughtToday().clear();
        }
    }

    /** Contador diario por clave (compras, cajas, tiradas…); vale 0 si es de otro día. */
    static int counter(PlayerProfile profile, String key, long day) {
        return profile.cobbleverseDay() == day ? profile.boughtToday().getOrDefault(key, 0) : 0;
    }

    static void count(PlayerProfile profile, String key, long day) {
        rollDay(profile, day);
        profile.boughtToday().merge(key, 1, Integer::sum);
    }

    public CaricraftConfig config() {
        return config;
    }

    public int boughtToday(PlayerProfile profile, String offerId, long day) {
        return profile.cobbleverseDay() == day ? profile.boughtToday().getOrDefault(offerId, 0) : 0;
    }

    public int salesToday(PlayerProfile profile, long day) {
        return profile.cobbleverseDay() == day ? profile.salesToday() : 0;
    }

    public int maxSalesPerDay() {
        return maxSalesPerDay(0);
    }

    /** Ventas al día con la mejora «Más ventas» del CobbleCentro a ese nivel (0 = sin mejora; 3 = el máximo, 30 por defecto). */
    public int maxSalesPerDay(int upgrade) {
        int base = config.cobbleverse.maxSalesPerDay;
        int[] levels = config.cobbleverse.salesPerDayUpgrades;
        if (upgrade <= 0 || levels == null || levels.length == 0) {
            return base;
        }
        return Math.max(base, levels[Math.min(upgrade, levels.length) - 1]);
    }

    /** Ventas que aún puede hacer hoy. */
    public int salesLeft(PlayerProfile profile, long day, int upgrade) {
        return Math.max(0, maxSalesPerDay(upgrade) - salesToday(profile, day));
    }

    /** Comprueba una compra con el saldo de CobbleDollars del jugador. */
    public ActionResult canBuy(PlayerProfile profile, String offerId, long day, long balance) {
        Offer offer = offersOfDay(day).stream().filter(o -> o.id().equals(offerId)).findFirst().orElse(null);
        if (offer == null) {
            return ActionResult.fail("cv_offer_gone");
        }
        if (boughtToday(profile, offerId, day) >= offer.dailyLimitOrDefault()) {
            return ActionResult.fail("cv_sold_out");
        }
        if (balance < offer.price()) {
            return ActionResult.fail("cv_insufficient", offer.price() - balance);
        }
        return ActionResult.ok("ok");
    }

    public void recordPurchase(PlayerProfile profile, String offerId, long day) {
        rollDay(profile, day);
        profile.boughtToday().merge(offerId, 1, Integer::sum);
    }

    public ActionResult canSell(PlayerProfile profile, long day) {
        return canSell(profile, day, 0);
    }

    public ActionResult canSell(PlayerProfile profile, long day, int upgrade) {
        if (salesToday(profile, day) >= maxSalesPerDay(upgrade)) {
            return ActionResult.fail("cv_sell_limit", maxSalesPerDay(upgrade));
        }
        return ActionResult.ok("ok");
    }

    public void recordSale(PlayerProfile profile, long day) {
        rollDay(profile, day);
        profile.setSalesToday(profile.salesToday() + 1);
    }

    public long sellPrice(PokemonPricing.PokemonInfo info) {
        return PokemonPricing.sellPrice(info, pricing());
    }

    public PokemonPricing.Settings pricing() {
        return new PokemonPricing.Settings(config.cobbleverse.sellMaxPrice, config.cobbleverse.sellEvMinTotal,
                config.cobbleverse.sellPriceMultiplier);
    }

    /** Clave del motivo por el que no se puede vender, o {@code null}. */
    public String sellBlocked(PokemonPricing.PokemonInfo info, boolean lastInParty, boolean inBattle) {
        if (inBattle) {
            return "in_battle";
        }
        if (lastInParty) {
            return "last";
        }
        if (info.legendary() && !config.cobbleverse.sellLegendaries) {
            return "legendary";
        }
        return null;
    }

    // ------------------------------------------------------------------ Centro Pokémon de bolsillo

    public boolean pocketHealEnabled() {
        return enabled() && config.cobbleverse.pocketHeal;
    }

    public long healPrice() {
        return config.cobbleverse.pocketHealPrice;
    }

    /** Espera del Centro Pokémon de bolsillo con la mejora «Centro rápido» (cada nivel quita un tercio). */
    public long healCooldownMinutes(int upgrade) {
        long base = config.cobbleverse.pocketHealCooldownMinutes;
        return Math.max(1, Math.round(base * (3 - Math.max(0, Math.min(2, upgrade))) / 3.0));
    }

    /** Cuándo se puede volver a curar (epoch ms). */
    public long healReadyAt(PlayerProfile profile) {
        return healReadyAt(profile, 0);
    }

    public long healReadyAt(PlayerProfile profile, int upgrade) {
        return profile.lastHealAt() <= 0 ? 0 : profile.lastHealAt() + healCooldownMinutes(upgrade) * 60_000L;
    }

    /**
     * @param needed  algún Pokémon del equipo está herido, debilitado o sin PP
     * @param balance saldo de CobbleDollars
     */
    public ActionResult canHeal(PlayerProfile profile, boolean needed, boolean inBattle, long balance) {
        return canHeal(profile, needed, inBattle, balance, 0);
    }

    public ActionResult canHeal(PlayerProfile profile, boolean needed, boolean inBattle, long balance, int upgrade) {
        if (!pocketHealEnabled()) {
            return ActionResult.fail("cv_disabled");
        }
        if (inBattle) {
            return ActionResult.fail("cv_heal_battle");
        }
        if (!needed) {
            return ActionResult.fail("cv_heal_not_needed");
        }
        long wait = healReadyAt(profile, upgrade) - clock.now();
        if (wait > 0) {
            return ActionResult.fail("cv_heal_wait", Math.max(1, (wait + 59_999) / 60_000));
        }
        if (balance < healPrice()) {
            return ActionResult.fail("cv_insufficient", healPrice() - balance);
        }
        return ActionResult.ok("ok");
    }

    // ------------------------------------------------------------------ entrenador personal

    private static final String TRAIN_KEY = "train:levels";

    public boolean trainerEnabled() {
        return enabled() && config.cobbleverse.trainer;
    }

    /** Carins por subir un nivel desde {@code level}. */
    public long trainerPrice(int level) {
        return config.cobbleverse.trainerBasePrice + Math.max(1, level);
    }

    public int trainerLevelsLeft(PlayerProfile profile, long day) {
        return Math.max(0, config.cobbleverse.trainerLevelsPerDay - counter(profile, TRAIN_KEY, day));
    }

    /**
     * @param cap level cap del jugador (RCT), o 0 si no hay (entonces el máximo es 100)
     */
    public ActionResult canTrain(PlayerProfile profile, long day, int level, int cap, boolean inBattle, long carins) {
        if (!trainerEnabled()) {
            return ActionResult.fail("cv_disabled");
        }
        if (inBattle) {
            return ActionResult.fail("cv_train_battle");
        }
        int max = cap > 0 ? Math.min(cap, 100) : 100;
        if (level >= max) {
            return ActionResult.fail(cap > 0 ? "cv_train_cap" : "cv_train_max", max);
        }
        if (trainerLevelsLeft(profile, day) <= 0) {
            return ActionResult.fail("cv_train_limit", config.cobbleverse.trainerLevelsPerDay);
        }
        long price = trainerPrice(level);
        if (carins < price) {
            return ActionResult.fail("insufficient_funds", price - carins);
        }
        return ActionResult.ok("ok");
    }

    public void recordTrain(PlayerProfile profile, long day) {
        count(profile, TRAIN_KEY, day);
    }

    // ------------------------------------------------------------------ entrenador personal: EV

    private static final String EV_KEY = "train:evs";
    /** Estadísticas que se entrenan, en el orden de los EV que manda el servidor. */
    public static final List<String> EV_STATS = List.of("hp", "attack", "defence", "special_attack", "special_defence", "speed");
    /** Límites de Cobblemon (verificados en {@code EVs.MAX_STAT_VALUE} y {@code EVs.MAX_TOTAL_VALUE}). */
    public static final int EV_MAX_STAT = 252;
    public static final int EV_MAX_TOTAL = 510;

    public int trainerEvSessionsLeft(PlayerProfile profile, long day) {
        return Math.max(0, config.cobbleverse.trainerEvSessionsPerDay - counter(profile, EV_KEY, day));
    }

    /** EV que aún caben en esa estadística (por su tope y por el total). */
    public static int evRoom(List<Integer> evs, int stat) {
        if (evs == null || evs.size() != EV_STATS.size() || stat < 0 || stat >= EV_STATS.size()) {
            return 0;
        }
        int total = 0;
        for (Integer ev : evs) {
            total += ev == null ? 0 : Math.max(0, ev);
        }
        int current = evs.get(stat) == null ? 0 : evs.get(stat);
        return Math.max(0, Math.min(EV_MAX_STAT - current, EV_MAX_TOTAL - total));
    }

    /** EV que sumará una sesión en esa estadística (lo de la configuración, sin pasarse de los topes). */
    public int evGain(List<Integer> evs, int stat) {
        return Math.min(config.cobbleverse.trainerEvPerSession, evRoom(evs, stat));
    }

    /**
     * Una sesión de EV: suma {@code trainerEvPerSession} EV a una estadística por {@code trainerEvPrice} Carins. Los EV no cambian
     * el nivel, así que no tocan el level cap ni la progresión de los entrenadores.
     */
    public ActionResult canTrainEv(PlayerProfile profile, long day, List<Integer> evs, int stat, boolean inBattle, long carins) {
        if (!trainerEnabled() || !config.cobbleverse.trainerEvs) {
            return ActionResult.fail("cv_disabled");
        }
        if (inBattle) {
            return ActionResult.fail("cv_train_battle");
        }
        if (stat < 0 || stat >= EV_STATS.size()) {
            return ActionResult.fail("invalid_request");
        }
        if (evGain(evs, stat) <= 0) {
            return ActionResult.fail("cv_train_ev_full");
        }
        if (trainerEvSessionsLeft(profile, day) <= 0) {
            return ActionResult.fail("cv_train_ev_limit", config.cobbleverse.trainerEvSessionsPerDay);
        }
        long price = config.cobbleverse.trainerEvPrice;
        if (carins < price) {
            return ActionResult.fail("insufficient_funds", price - carins);
        }
        return ActionResult.ok("ok");
    }

    public void recordEvTraining(PlayerProfile profile, long day) {
        count(profile, EV_KEY, day);
    }

    public void recordHeal(PlayerProfile profile) {
        profile.setLastHealAt(clock.now());
    }

    public long now() {
        return clock.now();
    }

    // ------------------------------------------------------------------ intercambio prodigioso

    public int wondersLeft(PlayerProfile profile, long day) {
        if (!config.cobbleverse.wonderTrade) {
            return 0;
        }
        int done = profile.cobbleverseDay() == day ? profile.wondersToday() : 0;
        return Math.max(0, config.cobbleverse.wonderTradesPerDay - done);
    }

    public ActionResult canWonderTrade(PlayerProfile profile, long day) {
        if (!config.cobbleverse.wonderTrade) {
            return ActionResult.fail("cv_disabled");
        }
        if (wondersLeft(profile, day) <= 0) {
            return ActionResult.fail("cv_wonder_done");
        }
        return ActionResult.ok("ok");
    }

    public void recordWonderTrade(PlayerProfile profile, long day) {
        rollDay(profile, day);
        profile.setWondersToday(profile.wondersToday() + 1);
    }

    /**
     * Elige al azar un Pokémon de la bolsa que no sea del propio jugador.
     *
     * @param owners dueño de cada Pokémon de la bolsa, en orden
     * @return índice elegido, o -1 si no hay ninguno de otro jugador (entonces se genera uno)
     */
    public static int pickFromPool(List<java.util.UUID> owners, java.util.UUID player, Random random) {
        return pickFromPool(owners, player, 1.0, random);
    }

    /**
     * Igual, pero solo toma uno de otro jugador con probabilidad {@code playerChance}; si no, se genera uno de la
     * pool grande. En un servidor de dos, si siempre tocara el de otro jugador, solo os pasaríais los descartes.
     */
    public static int pickFromPool(List<java.util.UUID> owners, java.util.UUID player, double playerChance, Random random) {
        List<Integer> candidates = new ArrayList<>();
        for (int i = 0; i < owners.size(); i++) {
            if (!owners.get(i).equals(player)) {
                candidates.add(i);
            }
        }
        if (candidates.isEmpty() || random.nextDouble() >= playerChance) {
            return -1;
        }
        return candidates.get(random.nextInt(candidates.size()));
    }

    /** Nivel del Pokémon generado: el del ofrecido ±3. */
    public static int wonderLevel(int offeredLevel, Random random) {
        return Math.max(1, Math.min(100, offeredLevel + random.nextInt(7) - 3));
    }

    public double wonderShinyChance() {
        return config.cobbleverse.wonderShinyChance;
    }

    // ------------------------------------------------------------------ regalo misterioso

    public boolean giftAvailable(PlayerProfile profile, long day) {
        return config.cobbleverse.mysteryGift && !catalog.gifts().isEmpty() && giftsLeft(profile, day) > 0;
    }

    /** Regalos que quedan hoy ({@code giftsPerDay} al día). */
    public int giftsLeft(PlayerProfile profile, long day) {
        int opened = profile.giftDay() == day ? Math.max(1, profile.giftsToday()) : 0;
        return Math.max(0, config.cobbleverse.giftsPerDay - opened);
    }

    public int giftsPerDay() {
        return config.cobbleverse.giftsPerDay;
    }

    /** Premio al azar según los pesos del catálogo. */
    public Gift pickGift(Random random) {
        int total = catalog.gifts().stream().mapToInt(Gift::weight).sum();
        int roll = random.nextInt(total);
        for (Gift gift : catalog.gifts()) {
            roll -= gift.weight();
            if (roll < 0) {
                return gift;
            }
        }
        return catalog.gifts().getLast();
    }

    public void recordGift(PlayerProfile profile, long day) {
        if (profile.giftDay() != day) {
            profile.setGiftDay(day);
            profile.setGiftsToday(0);
        }
        profile.setGiftsToday(profile.giftsToday() + 1);
    }
}
