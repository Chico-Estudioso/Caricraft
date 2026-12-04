package com.chicoestudioso.caricraft.core.company;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.economy.EconomyService;
import com.chicoestudioso.caricraft.core.party.Party;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * Comercio de la aldea (Aldea 3):
 * <ul>
 *   <li><b>Mercancía</b>: cada vecino con oficio tiene un puesto con 2 a 4 cosas de lo suyo, que cambian cada día. Se paga
 *   en Carins con descuento (5 % por nivel de la aldea y hasta un 20 % por sus corazones, como mucho un 35 %) y el dinero
 *   se gasta: no va a la tesorería.</li>
 *   <li><b>Comprador de mercancías</b>: viene día sí, día no. Paga en la tesorería (más con el mercado declarado y con
 *   comerciante), hasta un tope por visita.</li>
 *   <li><b>Retirada del alcalde</b>: de la tesorería al monedero, con un tope al día por nivel (el doble con banquero).</li>
 *   <li><b>Mercado negro</b>: el día después de ganar un asedio; un 15 % más barato si no cayó nadie.</li>
 * </ul>
 */
public final class CommerceService {
    /** Unidades de cada cosa del puesto que se pueden comprar al día. */
    public static final int STOCK = 2;
    public static final int MAX_DISCOUNT = 35;
    public static final double FLAWLESS_DISCOUNT = 0.15;

    /** Una cosa del puesto de un vecino: {@code count} unidades por {@code price} Carins (antes del descuento). */
    public record Good(String item, int count, long price) {
    }

    private static final Map<Profession, List<Good>> GOODS = Map.ofEntries(
            Map.entry(Profession.FARMER, List.of(new Good("minecraft:bread", 6, 12), new Good("minecraft:golden_carrot", 4, 30),
                    new Good("minecraft:pumpkin_pie", 3, 15), new Good("minecraft:cake", 1, 25), new Good("minecraft:hay_block", 4, 20))),
            Map.entry(Profession.LUMBERJACK, List.of(new Good("minecraft:oak_log", 16, 16), new Good("minecraft:spruce_log", 16, 16),
                    new Good("minecraft:apple", 6, 12), new Good("minecraft:charcoal", 8, 16), new Good("minecraft:dark_oak_log", 16, 18))),
            Map.entry(Profession.GATHERER, List.of(new Good("minecraft:string", 8, 12), new Good("minecraft:bone", 8, 10),
                    new Good("minecraft:gunpowder", 4, 16), new Good("minecraft:slime_ball", 2, 16))),
            Map.entry(Profession.FISHER, List.of(new Good("minecraft:cooked_cod", 6, 12), new Good("minecraft:cooked_salmon", 6, 14),
                    new Good("minecraft:name_tag", 1, 60), new Good("minecraft:nautilus_shell", 1, 80), new Good("minecraft:saddle", 1, 50))),
            Map.entry(Profession.GUARD, List.of(new Good("minecraft:arrow", 32, 16), new Good("minecraft:shield", 1, 30),
                    new Good("minecraft:iron_sword", 1, 40), new Good("minecraft:crossbow", 1, 45))),
            Map.entry(Profession.MINER, List.of(new Good("minecraft:iron_ingot", 6, 36), new Good("minecraft:coal", 16, 24),
                    new Good("minecraft:redstone", 16, 24), new Good("minecraft:lapis_lazuli", 8, 24), new Good("minecraft:gold_ingot", 4, 32))),
            Map.entry(Profession.MERCHANT, List.of(new Good("minecraft:emerald", 4, 40), new Good("minecraft:map", 1, 15),
                    new Good("minecraft:experience_bottle", 4, 40))),
            Map.entry(Profession.BANKER, List.of(new Good("minecraft:gold_nugget", 18, 20), new Good("minecraft:emerald", 2, 20),
                    new Good("minecraft:gold_ingot", 2, 16))),
            Map.entry(Profession.MILLER, List.of(new Good("minecraft:bread", 8, 16), new Good("minecraft:sugar", 16, 12),
                    new Good("minecraft:wheat", 16, 10))),
            Map.entry(Profession.QUARRYMAN, List.of(new Good("minecraft:stone_bricks", 32, 16), new Good("minecraft:polished_andesite", 32, 16),
                    new Good("minecraft:smooth_stone", 32, 18), new Good("minecraft:gravel", 32, 10), new Good("minecraft:flint", 8, 8))),
            Map.entry(Profession.NURSERY, List.of(new Good("cobblemon:oran_berry", 4, 20), new Good("cobblemon:sitrus_berry", 2, 30),
                    new Good("cobblemon:exp_candy_s", 2, 40), new Good("cobblemon:lum_berry", 2, 30))),
            Map.entry(Profession.HUNTER, List.of(new Good("minecraft:feather", 8, 10), new Good("minecraft:leather", 6, 18),
                    new Good("minecraft:rabbit_hide", 6, 12), new Good("minecraft:ender_pearl", 1, 30))),
            Map.entry(Profession.APRICORN, List.of(new Good("cobblemon:red_apricorn", 4, 16), new Good("cobblemon:blue_apricorn", 4, 16),
                    new Good("cobblemon:green_apricorn", 4, 16), new Good("cobblemon:black_apricorn", 4, 20),
                    new Good("cobblemon:poke_ball", 4, 24))));

    /** Lingotes o gemas de otros mods que puede añadir el minero a su puesto cada día. */
    public static final int MODDED_MINER_GOODS = 2;

    private final CaricraftConfig config;
    private final EconomyService economy;
    private final ModMaterials materials;

    public CommerceService(CaricraftConfig config, EconomyService economy) {
        this(config, economy, new ModMaterials());
    }

    public CommerceService(CaricraftConfig config, EconomyService economy, ModMaterials materials) {
        this.config = config;
        this.economy = economy;
        this.materials = materials;
    }

    // ------------------------------------------------------------------ mercancía

    /**
     * Lo que tiene hoy en su puesto un vecino: lo de su oficio ({@link #stall(Companion, long)}) y, si es minero, hasta
     * {@link #MODDED_MINER_GOODS} lingotes o gemas de otros mods (los mismos todo el día).
     */
    public List<Good> goods(Companion c, long day) {
        List<Good> base = stall(c, day);
        CaricraftConfig.ModMaterialsConfig modded = config.company.modMaterials;
        if (base.isEmpty() || c.profession != Profession.MINER || !modded.minerStall) {
            return base;
        }
        List<Good> extra = new ArrayList<>();
        for (ModMaterials.Valued v : materials.valued(modded)) {
            if (v.form().buyable()) {
                extra.add(ModMaterials.minerGood(v));
            }
        }
        if (extra.isEmpty()) {
            return base;
        }
        Random random = new Random(c.id().getLeastSignificantBits() ^ (day * 0xC2B2AE3D27D4EB4FL) ^ 0x5DEECE66DL);
        Collections.shuffle(extra, random);
        List<Good> all = new ArrayList<>(base);
        all.addAll(extra.subList(0, Math.min(MODDED_MINER_GOODS, extra.size())));
        return List.copyOf(all);
    }

    /** Lo que tiene hoy en su puesto un vecino por su oficio (de 2 a 4 cosas, siempre las mismas en el mismo día). */
    public static List<Good> stall(Companion c, long day) {
        if (c.child || c.profession == Profession.NONE) {
            return List.of();
        }
        List<Good> all = new ArrayList<>(GOODS.getOrDefault(c.profession, List.of()));
        if (all.isEmpty()) {
            return List.of();
        }
        Random random = new Random(c.id().getMostSignificantBits() ^ c.id().getLeastSignificantBits() ^ (day * 0x9E3779B97F4A7C15L));
        Collections.shuffle(all, random);
        int count = Math.min(all.size(), 2 + random.nextInt(3));
        return List.copyOf(all.subList(0, count));
    }

    /** Descuento en %: 5 por nivel de la aldea y 1 por cada 5 corazones (hasta 20), como mucho {@link #MAX_DISCOUNT}. */
    public static int discount(int level, int hearts) {
        return Math.max(0, Math.min(MAX_DISCOUNT, 5 * Math.max(0, level) + Math.max(0, Math.min(20, hearts / 5))));
    }

    public static long price(Good good, int discount) {
        return Math.max(1, Math.round(good.price() * (100 - discount) / 100.0));
    }

    /** Unidades que quedan hoy de esa cosa del puesto. */
    public static int left(Town town, UUID companion, int index, long day) {
        TownMarket m = town.market;
        if (m.goodsDay != day) {
            return STOCK;
        }
        return Math.max(0, STOCK - m.goodsBought.getOrDefault(companion + "|" + index, 0));
    }

    /**
     * Compra una cosa del puesto de un vecino: cobra al dúo (con descuento) y devuelve lo que hay que darle al jugador en
     * {@code bought[0]}. El dinero se gasta.
     */
    public ActionResult buyGood(Party party, Companion c, int index, int level, long day, Good[] bought) {
        List<Good> stall = goods(c, day);
        if (index < 0 || index >= stall.size()) {
            return ActionResult.fail("invalid_request");
        }
        Town town = party.company().town;
        if (left(town, c.id(), index, day) <= 0) {
            return ActionResult.fail("goods_sold_out", c.name());
        }
        Good good = stall.get(index);
        long cost = price(good, discount(level, c.hearts));
        EconomyService.Result paid = economy.debit(party.wallet(), cost, "village_goods", good.item());
        if (paid == EconomyService.Result.INSUFFICIENT_FUNDS) {
            return ActionResult.fail("insufficient_funds", cost - party.wallet().balance());
        }
        if (paid != EconomyService.Result.OK) {
            return ActionResult.fail("invalid_amount");
        }
        TownMarket m = town.market;
        if (m.goodsDay != day) {
            m.goodsDay = day;
            m.goodsBought.clear();
        }
        m.goodsBought.merge(c.id() + "|" + index, 1, Integer::sum);
        bought[0] = good;
        return ActionResult.ok("goods_bought", good.count(), good.item(), cost, c.name());
    }

    // ------------------------------------------------------------------ comprador de mercancías

    /** Viene día sí, día no (los días pares del calendario del juego). */
    public static boolean buyerToday(long day) {
        return Math.floorMod(day, 2) == 0;
    }

    /** Si el comprador está hoy en esta aldea (su día o una visita extra). */
    public static boolean buyerHere(Town town, long day) {
        return buyerToday(day) || town.market.buyerVisitDay == day;
    }

    /** Lo que paga de más: +10 % con el mercado declarado y +10 % si hay comerciante. */
    public static double buyerBonus(boolean market, boolean merchant) {
        return 1.0 + (market ? 0.10 : 0) + (merchant ? 0.10 : 0);
    }

    public long buyerCap(int level) {
        return config.company.buyerCapPerLevel * Math.max(1, level);
    }

    /** Lo que aún puede pagar hoy. */
    public long buyerRoom(Town town, int level, long day) {
        long sold = town.market.buyerDay == day ? town.market.buyerSold : 0;
        return Math.max(0, buyerCap(level) - sold);
    }

    /**
     * Precio de {@code count} unidades para el comprador: la tabla del comerciante (por cada 64, con los minerales de otros
     * mods) por {@code buyerMultiplier} (×4: compra al por mayor) y su extra.
     */
    public double buyerPrice(String item, int count, double bonus) {
        Double per64 = materials.villagePer64(item, config.company);
        return per64 == null ? 0 : per64 * config.company.buyerMultiplier * count / 64.0 * bonus;
    }

    public boolean buys(String item) {
        return materials.villagePer64(item, config.company) != null;
    }

    /** Los minerales de otros mods que compra, además de la tabla del comerciante: id y precio por cada 64. */
    public Map<String, Double> moddedVillagePrices() {
        Map<String, Double> out = new LinkedHashMap<>();
        for (ModMaterials.Valued v : materials.valued(config.company.modMaterials)) {
            if (!config.company.merchantPrices.containsKey(v.item())) {
                out.put(v.item(), ModMaterials.villagePer64(v));
            }
        }
        return out;
    }

    /** Apunta una venta al comprador: el dinero va a la tesorería (hasta su tope y el de la visita). Devuelve lo pagado. */
    public long sellToBuyer(Party party, long carins, int level, long day, long treasuryCap) {
        Town town = party.company().town;
        TownMarket m = town.market;
        if (m.buyerDay != day) {
            m.buyerDay = day;
            m.buyerSold = 0;
        }
        long amount = Math.max(0, Math.min(carins, buyerRoom(town, level, day)));
        amount = Math.min(amount, Math.max(0, treasuryCap - town.treasury));
        m.buyerSold += amount;
        town.treasury += amount;
        if (amount > 0) {
            party.incrementStat("buyer_carins", amount);
        }
        return amount;
    }

    // ------------------------------------------------------------------ retirada del alcalde

    public long withdrawLimit(int level, boolean banker) {
        return config.company.withdrawPerLevel * Math.max(1, level) * (banker ? 2 : 1);
    }

    public long withdrawRoom(Town town, int level, boolean banker, long day) {
        long taken = town.market.withdrawDay == day ? town.market.withdrawn : 0;
        return Math.max(0, withdrawLimit(level, banker) - taken);
    }

    /** El alcalde pasa de la tesorería al monedero del dúo lo que se pueda hoy. */
    public ActionResult withdraw(Party party, UUID player, int level, boolean banker, long day) {
        CompanyState state = party.company();
        Town town = state.town;
        if (!town.inaugurated()) {
            return ActionResult.fail("town_not_inaugurated");
        }
        if (!player.equals(town.mayor)) {
            return ActionResult.fail("town_mayor_only", town.mayorName);
        }
        if (town.treasury <= 0) {
            return ActionResult.fail("town_treasury_empty");
        }
        long room = withdrawRoom(town, level, banker, day);
        if (room <= 0) {
            return ActionResult.fail("town_withdraw_limit", withdrawLimit(level, banker));
        }
        long amount = Math.min(room, town.treasury);
        if (economy.credit(party.wallet(), amount, "village_taxes", state.village == null ? "" : state.village.name(), null)
                != EconomyService.Result.OK) {
            return ActionResult.fail("invalid_amount");
        }
        town.treasury -= amount;
        TownMarket m = town.market;
        if (m.withdrawDay != day) {
            m.withdrawDay = day;
            m.withdrawn = 0;
        }
        m.withdrawn += amount;
        return ActionResult.ok("town_collected", amount);
    }

    // ------------------------------------------------------------------ mercado negro

    public static boolean blackOpen(Town town, long gameTime) {
        return town.market.blackUntil > gameTime && !town.market.black.isEmpty();
    }

    /** Abre el mercado negro con sus rarezas hasta {@code until} (tiempo de juego). */
    public static void openBlack(Town town, List<TownMarket.BlackOffer> offers, boolean flawless, long until) {
        TownMarket m = town.market;
        m.black.clear();
        m.black.addAll(offers);
        m.blackFlawless = flawless;
        m.blackUntil = until;
    }

    public static long blackPrice(TownMarket.BlackOffer offer, boolean flawless) {
        return flawless ? Math.round(offer.price() * (1 - FLAWLESS_DISCOUNT)) : offer.price();
    }

    /** Compra una rareza del mercado negro (una vez cada una). La entrega la hace el servidor con {@code bought[0]}. */
    public ActionResult buyBlack(Party party, int index, long gameTime, TownMarket.BlackOffer[] bought) {
        Town town = party.company().town;
        TownMarket m = town.market;
        if (!blackOpen(town, gameTime)) {
            return ActionResult.fail("black_closed");
        }
        if (index < 0 || index >= m.black.size() || m.black.get(index).sold()) {
            return ActionResult.fail("black_sold");
        }
        TownMarket.BlackOffer offer = m.black.get(index);
        long cost = blackPrice(offer, m.blackFlawless);
        EconomyService.Result paid = economy.debit(party.wallet(), cost, "black_market", offer.kind());
        if (paid == EconomyService.Result.INSUFFICIENT_FUNDS) {
            return ActionResult.fail("insufficient_funds", cost - party.wallet().balance());
        }
        if (paid != EconomyService.Result.OK) {
            return ActionResult.fail("invalid_amount");
        }
        m.black.set(index, offer.sold(true));
        bought[0] = offer;
        return ActionResult.ok("black_bought", cost);
    }
}
