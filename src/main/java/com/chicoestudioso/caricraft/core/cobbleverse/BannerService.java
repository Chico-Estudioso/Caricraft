package com.chicoestudioso.caricraft.core.cobbleverse;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.party.PlayerProfile;

import java.util.List;
import java.util.Random;

/**
 * Paneles destacados de CobbleCari (gacha): cada {@link #ROTATION_DAYS} días hay un panel con un Pokémon destacado
 * (6 IV perfectos, EV y naturaleza para su papel, habilidad oculta, un movimiento que no puede aprender y un 10 % de que sea
 * variocolor). Se tira con CobbleDollars; el destacado sale con un 0,8 %, sube a partir de la tirada 60 y está garantizado
 * en la 80. La cuenta (pity) se guarda por panel y por jugador. Lo demás son premios comunes, raros y épicos.
 */
public final class BannerService {
    public static final int ROTATION_DAYS = 3;
    public static final int SOFT_PITY = 60;
    public static final int HARD_PITY = 80;
    public static final double BASE_FEATURED = 0.008;
    /** Lo que sube la probabilidad del destacado por cada tirada pasada la {@link #SOFT_PITY}. */
    public static final double SOFT_STEP = 0.06;
    public static final double EPIC = 0.08;
    public static final double RARE = 0.22;
    public static final double FEATURED_SHINY = 0.10;
    static final String COUNTER = "banner_pulls";

    /**
     * Pokémon destacado de un panel.
     *
     * @param move   movimiento que no puede aprender (id de Showdown)
     * @param evs    las dos estadísticas con 252 EV (la tercera recibe 4)
     */
    public record Featured(String id, String species, String move, String nature, List<String> evs, String third) {
    }

    public enum Tier { FEATURED, EPIC, RARE, COMMON }

    /**
     * Premio que no es el destacado.
     *
     * @param species vacío si es un objeto; {@code *} = especie al azar
     */
    public record Prize(String id, Tier tier, String item, int count, String species, int level, int perfectIvs, double shinyChance) {
        public boolean pokemon() {
            return !species.isEmpty();
        }
    }

    /** Paneles en rotación (diseño propio: cada destacado con un movimiento que no puede aprender). */
    public static final List<Featured> BANNERS = List.of(
            new Featured("garchomp_extremespeed", "garchomp", "extremespeed", "jolly", List.of("attack", "speed"), "hp"),
            new Featured("gengar_spore", "gengar", "spore", "timid", List.of("special_attack", "speed"), "hp"),
            new Featured("scizor_dragondance", "scizor", "dragondance", "adamant", List.of("hp", "attack"), "special_defence"),
            new Featured("gyarados_shellsmash", "gyarados", "shellsmash", "jolly", List.of("attack", "speed"), "hp"),
            new Featured("lucario_quiverdance", "lucario", "quiverdance", "timid", List.of("special_attack", "speed"), "hp"),
            new Featured("umbreon_softboiled", "umbreon", "softboiled", "bold", List.of("hp", "defence"), "special_defence"),
            new Featured("metagross_shiftgear", "metagross", "shiftgear", "jolly", List.of("attack", "speed"), "hp"),
            new Featured("togekiss_geomancy", "togekiss", "geomancy", "timid", List.of("special_attack", "speed"), "hp"));

    public static final List<Prize> PRIZES = List.of(
            new Prize("poke_balls", Tier.COMMON, "cobblemon:poke_ball", 5, "", 0, 0, 0),
            new Prize("great_balls", Tier.COMMON, "cobblemon:great_ball", 3, "", 0, 0, 0),
            new Prize("potions", Tier.COMMON, "cobblemon:super_potion", 3, "", 0, 0, 0),
            new Prize("oran", Tier.COMMON, "cobblemon:oran_berry", 5, "", 0, 0, 0),
            new Prize("candy_s", Tier.COMMON, "cobblemon:exp_candy_s", 3, "", 0, 0, 0),
            new Prize("ultra_balls", Tier.RARE, "cobblemon:ultra_ball", 3, "", 0, 0, 0),
            new Prize("rare_candy", Tier.RARE, "cobblemon:rare_candy", 1, "", 0, 0, 0),
            new Prize("candy_m", Tier.RARE, "cobblemon:exp_candy_m", 3, "", 0, 0, 0),
            new Prize("revives", Tier.RARE, "cobblemon:revive", 2, "", 0, 0, 0),
            new Prize("pokemon_rare", Tier.RARE, "", 1, "*", 20, 2, 0.01),
            new Prize("rare_candies", Tier.EPIC, "cobblemon:rare_candy", 3, "", 0, 0, 0),
            new Prize("candy_xl", Tier.EPIC, "cobblemon:exp_candy_xl", 1, "", 0, 0, 0),
            new Prize("ability_capsule", Tier.EPIC, "cobblemon:ability_capsule", 1, "", 0, 0, 0),
            new Prize("pokemon_epic", Tier.EPIC, "", 1, "*", 30, 3, 0.10));

    private final CaricraftConfig config;

    public BannerService(CaricraftConfig config) {
        this.config = config;
    }

    private static final CaricraftConfig.BannerConfig DEFAULTS = new CaricraftConfig.BannerConfig();

    private CaricraftConfig.BannerConfig settings() {
        return config.cobbleverse.banners == null ? DEFAULTS : config.cobbleverse.banners;
    }

    public boolean enabled() {
        return config.cobbleverse.enabled && settings().enabled;
    }

    public long price(int pulls) {
        return pulls >= 10 ? settings().tenPrice : settings().singlePrice * Math.max(1, pulls);
    }

    public int dailyPulls() {
        return settings().dailyPulls;
    }

    /** Panel del día: cambia cada {@link #ROTATION_DAYS} días. */
    public static Featured current(long day) {
        return BANNERS.get((int) Math.floorMod(Math.floorDiv(day, ROTATION_DAYS), (long) BANNERS.size()));
    }

    /** Días que le quedan al panel (contando hoy). */
    public static int daysLeft(long day) {
        return ROTATION_DAYS - (int) Math.floorMod(day, (long) ROTATION_DAYS);
    }

    /** Probabilidad del destacado en la tirada número {@code pity + 1} desde el último: 0,8 %, sube desde la 60, seguro en la 80. */
    public static double featuredChance(int pity) {
        int n = pity + 1;
        if (n >= HARD_PITY) {
            return 1;
        }
        if (n > SOFT_PITY) {
            return Math.min(1, BASE_FEATURED + SOFT_STEP * (n - SOFT_PITY));
        }
        return BASE_FEATURED;
    }

    public static Tier roll(int pity, Random random) {
        double r = random.nextDouble();
        double featured = featuredChance(pity);
        if (r < featured) {
            return Tier.FEATURED;
        }
        double rest = (r - featured) / (1 - featured);
        return rest < EPIC ? Tier.EPIC : rest < EPIC + RARE ? Tier.RARE : Tier.COMMON;
    }

    public static Prize prize(Tier tier, Random random) {
        List<Prize> pool = PRIZES.stream().filter(p -> p.tier() == tier).toList();
        return pool.get(random.nextInt(pool.size()));
    }

    public static int pity(PlayerProfile profile, String bannerId) {
        return profile.bannerPity().getOrDefault(bannerId, 0);
    }

    public int pullsToday(PlayerProfile profile, long day) {
        return CobbleverseService.counter(profile, COUNTER, day);
    }

    /** Si puede tirar {@code pulls} veces hoy con ese saldo de CobbleDollars. */
    public ActionResult canPull(PlayerProfile profile, int pulls, long day, long balance) {
        if (!enabled()) {
            return ActionResult.fail("cv_disabled");
        }
        if (pulls != 1 && pulls != 10) {
            return ActionResult.fail("invalid_request");
        }
        int left = dailyPulls() - pullsToday(profile, day);
        if (left < pulls) {
            return ActionResult.fail("banner_daily_limit", dailyPulls(), Math.max(0, left));
        }
        long cost = price(pulls);
        if (balance < cost) {
            return ActionResult.fail("cv_insufficient", cost - balance);
        }
        return ActionResult.ok("ok");
    }

    /** Apunta una tirada: sube la cuenta del panel (o la reinicia si salió el destacado) y la de hoy. */
    public void record(PlayerProfile profile, String bannerId, boolean featured, long day) {
        profile.bannerPity().merge(bannerId, 1, Integer::sum);
        if (featured) {
            profile.bannerPity().put(bannerId, 0);
        }
        CobbleverseService.count(profile, COUNTER, day);
    }
}
