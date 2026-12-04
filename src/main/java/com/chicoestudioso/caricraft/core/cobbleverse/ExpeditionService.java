package com.chicoestudioso.caricraft.core.cobbleverse;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.party.PlayerProfile;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Expediciones: un Pokémon del equipo se va unos días de Minecraft a un destino y vuelve con dinero (CobbleDollars y
 * Carins, siempre) y objetos. Hay cuatro niveles: cuanto más alto, más días fuera, más nivel mínimo para el Pokémon y
 * más botín (las dos más largas traen además objetos raros). Los Pokémon cuyo tipo encaja con el destino traen más.
 *
 * <p>Los días se cuentan con el reloj de expediciones del servidor ({@link #TICKS_PER_DAY} ticks por día): avanza con
 * la hora del mundo (dormir también cuenta) y nunca se para ni va hacia atrás.
 */
public final class ExpeditionService {
    /** Ticks de un día de Minecraft (20 minutos reales si nadie duerme). */
    public static final long TICKS_PER_DAY = 24_000L;
    private static final String COUNT_KEY = "exp:count";

    public record Loot(String item, int min, int max, int weight) {
    }

    public record Destination(String id, String icon, List<String> types, int dollarsMin, int dollarsMax, List<Loot> loot) {
    }

    /**
     * Nivel de expedición. {@code dollars} y {@code carins} se pagan siempre (además de lo que sale en cada tirada);
     * {@code rareRolls} tiradas en la tabla de objetos raros.
     */
    public record Tier(String id, int minLevel, int rolls, int rareRolls, long dollars, long carins) {
    }

    /** CobbleDollars, Carins y objetos (id → cantidad). */
    public record Reward(long dollars, long carins, Map<String, Integer> items) {
    }

    public static final List<Tier> TIERS = List.of(
            new Tier("stroll", 1, 3, 0, 500, 6),
            new Tier("trip", 15, 5, 0, 1_400, 15),
            new Tier("journey", 30, 8, 1, 3_200, 35),
            new Tier("grand", 45, 12, 3, 6_500, 70));

    public static final List<Destination> DESTINATIONS = List.of(
            new Destination("forest", "minecraft:oak_sapling", List.of("grass", "bug", "normal", "fairy", "poison"), 120, 220, List.of(
                    new Loot("cobblemon:oran_berry", 3, 6, 25), new Loot("cobblemon:sitrus_berry", 1, 3, 14),
                    new Loot("cobblemon:lum_berry", 1, 2, 6), new Loot("cobblemon:poke_ball", 2, 5, 20),
                    new Loot("cobblemon:great_ball", 1, 3, 12), new Loot("cobblemon:exp_candy_s", 1, 3, 18),
                    new Loot("cobblemon:exp_candy_m", 1, 2, 8), new Loot("cobblemon:leaf_stone", 1, 1, 4),
                    new Loot("cobblemon:miracle_seed", 1, 1, 2))),
            new Destination("cave", "minecraft:iron_pickaxe", List.of("rock", "ground", "steel", "dark", "ghost", "fighting", "fire"), 100, 200,
                    List.of(new Loot("minecraft:coal", 4, 10, 20), new Loot("minecraft:raw_iron", 2, 5, 20),
                            new Loot("minecraft:raw_gold", 1, 3, 12), new Loot("minecraft:amethyst_shard", 2, 4, 10),
                            new Loot("cobblemon:exp_candy_s", 1, 3, 12), new Loot("cobblemon:exp_candy_m", 1, 2, 6),
                            new Loot("cobblemon:fire_stone", 1, 1, 4), new Loot("cobblemon:thunder_stone", 1, 1, 4),
                            new Loot("cobblemon:moon_stone", 1, 1, 3), new Loot("cobblemon:hard_stone", 1, 1, 2),
                            new Loot("minecraft:diamond", 1, 1, 3))),
            new Destination("coast", "minecraft:nautilus_shell", List.of("water", "ice", "flying", "electric", "psychic", "dragon"), 160, 300,
                    List.of(new Loot("cobblemon:great_ball", 1, 3, 15), new Loot("cobblemon:relic_coin", 2, 4, 16),
                            new Loot("minecraft:prismarine_shard", 2, 5, 14), new Loot("cobblemon:exp_candy_s", 1, 3, 12),
                            new Loot("cobblemon:exp_candy_m", 1, 2, 6), new Loot("cobblemon:water_stone", 1, 1, 4),
                            new Loot("cobblemon:ice_stone", 1, 1, 3), new Loot("cobblemon:ultra_ball", 1, 2, 5),
                            new Loot("minecraft:nautilus_shell", 1, 1, 3), new Loot("cobblemon:mystic_water", 1, 1, 2))));

    /** Objetos raros: solo en las expediciones de nivel 3 y 4. */
    public static final List<Loot> RARE = List.of(
            new Loot("cobblemon:exp_candy_l", 1, 2, 18), new Loot("cobblemon:exp_candy_xl", 1, 1, 6),
            new Loot("cobblemon:rare_candy", 1, 2, 10), new Loot("cobblemon:ultra_ball", 2, 4, 16),
            new Loot("cobblemon:max_revive", 1, 2, 8), new Loot("cobblemon:pp_up", 1, 1, 6),
            new Loot("cobblemon:hp_up", 1, 2, 4), new Loot("cobblemon:protein", 1, 2, 4), new Loot("cobblemon:iron", 1, 2, 4),
            new Loot("cobblemon:calcium", 1, 2, 4), new Loot("cobblemon:zinc", 1, 2, 4), new Loot("cobblemon:carbos", 1, 2, 4),
            new Loot("cobblemon:ability_capsule", 1, 1, 6), new Loot("cobblemon:shiny_stone", 1, 1, 3),
            new Loot("cobblemon:dusk_stone", 1, 1, 3), new Loot("cobblemon:dawn_stone", 1, 1, 3),
            new Loot("cobblemon:relic_coin_sack", 1, 1, 4), new Loot("cobblemon:lucky_egg", 1, 1, 2),
            new Loot("cobblemon:ability_patch", 1, 1, 1), new Loot("minecraft:diamond", 1, 3, 8),
            new Loot("minecraft:emerald", 2, 5, 8));

    private final CaricraftConfig config;

    public ExpeditionService(CaricraftConfig config) {
        this.config = config;
    }

    public boolean enabled() {
        return config.cobbleverse.enabled && config.cobbleverse.expeditions;
    }

    public int perDay() {
        return perDay(0);
    }

    /** Expediciones al día con la mejora «Más expediciones» (+1 por nivel). */
    public int perDay(int upgrade) {
        return config.cobbleverse.expeditionsPerDay + Math.max(0, Math.min(2, upgrade));
    }

    /** Pokémon que pueden estar fuera a la vez: 1, y uno más por nivel de la mejora. */
    public static int slots(int upgrade) {
        return 1 + Math.max(0, Math.min(2, upgrade));
    }

    public static Destination destination(String id) {
        return DESTINATIONS.stream().filter(d -> d.id().equals(id)).findFirst().orElse(null);
    }

    /** Nivel de expedición por índice (0–3), o {@code null}. */
    public static Tier tier(int index) {
        return index >= 0 && index < TIERS.size() ? TIERS.get(index) : null;
    }

    /** Días de Minecraft que dura el nivel {@code index} (configurable). */
    public int days(int index) {
        List<Integer> days = config.cobbleverse.expeditionDays;
        return days != null && index >= 0 && index < days.size() ? days.get(index) : 1;
    }

    public long durationTicks(int index) {
        return days(index) * TICKS_PER_DAY;
    }

    public static boolean typeMatch(Destination destination, List<String> types) {
        return types.stream().anyMatch(destination.types()::contains);
    }

    /** Multiplicador del dinero: hasta ×1,5 por nivel y ×1,25 si el tipo encaja con el destino. */
    public static double factor(int level, boolean typeMatch) {
        return (1 + Math.min(100, Math.max(1, level)) / 200.0) * (typeMatch ? 1.25 : 1.0);
    }

    /** Lo que se gana como mínimo (sin tiradas) con un Pokémon de ese nivel: para enseñarlo en la app. */
    public Reward guaranteed(Tier tier, int level, boolean typeMatch) {
        double multiplier = config.cobbleverse.expeditionRewardMultiplier;
        return new Reward(Math.round(tier.dollars() * factor(level, typeMatch) * multiplier),
                Math.round(tier.carins() * (typeMatch ? 1.25 : 1.0) * multiplier), Map.of());
    }

    public Reward roll(Destination destination, Tier tier, int level, boolean typeMatch, Random random) {
        double multiplier = config.cobbleverse.expeditionRewardMultiplier;
        double factor = factor(level, typeMatch) * multiplier;
        long dollars = tier.dollars();
        Map<String, Integer> items = new LinkedHashMap<>();
        for (int i = 0; i < tier.rolls(); i++) {
            dollars += destination.dollarsMin() + random.nextInt(destination.dollarsMax() - destination.dollarsMin() + 1);
            pick(destination.loot(), items, random);
        }
        for (int i = 0; i < tier.rareRolls(); i++) {
            pick(RARE, items, random);
        }
        long carins = Math.round(tier.carins() * (typeMatch ? 1.25 : 1.0) * multiplier);
        return new Reward(Math.round(dollars * factor), carins, items);
    }

    private static void pick(List<Loot> table, Map<String, Integer> items, Random random) {
        int pick = random.nextInt(table.stream().mapToInt(Loot::weight).sum());
        for (Loot loot : table) {
            pick -= loot.weight();
            if (pick < 0) {
                items.merge(loot.item(), loot.min() + random.nextInt(loot.max() - loot.min() + 1), Integer::sum);
                return;
            }
        }
    }

    public int startedToday(PlayerProfile profile, long day) {
        return CobbleverseService.counter(profile, COUNT_KEY, day);
    }

    public ActionResult canStart(PlayerProfile profile, long day, int away, int upgrade, String destinationId, int tierIndex, int level) {
        if (!enabled()) {
            return ActionResult.fail("cv_disabled");
        }
        Tier tier = tier(tierIndex);
        if (destination(destinationId) == null || tier == null) {
            return ActionResult.fail("invalid_request");
        }
        if (level < tier.minLevel()) {
            return ActionResult.fail("cv_exp_low_level", tier.minLevel());
        }
        if (away >= slots(upgrade)) {
            return ActionResult.fail("cv_exp_busy");
        }
        if (startedToday(profile, day) >= perDay(upgrade)) {
            return ActionResult.fail("cv_exp_limit", perDay(upgrade));
        }
        return ActionResult.ok("ok");
    }

    public void recordStart(PlayerProfile profile, long day) {
        CobbleverseService.count(profile, COUNT_KEY, day);
    }

    /** Lo que avanza el reloj de expediciones en un tick: lo que avanzó la hora del mundo, o 1 si se paró o fue hacia atrás. */
    public static long clockStep(long previousDayTime, long dayTime) {
        long delta = dayTime - previousDayTime;
        return delta >= 1 && delta <= TICKS_PER_DAY ? delta : 1;
    }
}
