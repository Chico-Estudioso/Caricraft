package com.chicoestudioso.caricraft.core.company;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.economy.EconomyService;
import com.chicoestudioso.caricraft.core.party.Party;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Mercader extranjero de la app Compañía: compra y vende minerales y materiales por lotes, para tener Carins desde el principio
 * (sin aldea). Lo que le compras cuesta un {@code penalty} % más que su precio justo y lo que le vendes te lo paga un
 * {@code sellPenalty} % menos (de serie, el precio justo). Cuando la aldea tiene su mercado declarado y un comerciante, la
 * desventaja desaparece. Como nunca paga más de lo justo ni cobra menos, no se gana comprando y revendiendo. Lo que paga va
 * directo al monedero del dúo, con un tope al día.
 */
public final class ForeignMerchant {
    /** Un lote: {@code count} unidades de {@code item} con su precio justo en Carins. */
    public record Lot(String item, int count, long fair) {
    }

    private final CaricraftConfig config;
    private final EconomyService economy;

    public ForeignMerchant(CaricraftConfig config, EconomyService economy) {
        this.config = config;
        this.economy = economy;
    }

    /** Lotes que trata (los de la configuración, en su orden). */
    public Map<String, Lot> lots() {
        Map<String, Lot> lots = new LinkedHashMap<>();
        config.company.foreign.lots.forEach((item, spec) -> {
            if (spec != null && spec.count > 0 && spec.price > 0) {
                lots.put(item, new Lot(item, spec.count, spec.price));
            }
        });
        return lots;
    }

    /** Lo que cobra de más al comprarle, en %: 0 con mercado y comerciante en la aldea. */
    public int penalty(boolean villageMerchant) {
        CaricraftConfig.ForeignConfig foreign = config.company.foreign;
        return villageMerchant && foreign.villageMerchantRemovesPenalty ? 0 : Math.max(0, Math.min(90, foreign.penaltyPercent));
    }

    /** Lo que paga de menos al venderle, en %: 0 con mercado y comerciante en la aldea. */
    public int sellPenalty(boolean villageMerchant) {
        CaricraftConfig.ForeignConfig foreign = config.company.foreign;
        return villageMerchant && foreign.villageMerchantRemovesPenalty ? 0 : Math.max(0, Math.min(90, foreign.sellPenaltyPercent));
    }

    /** Lo que cuesta comprarle un lote (redondeando hacia arriba). */
    public static long buyPrice(long fair, int penalty) {
        return (long) Math.ceil(fair * (100 + penalty) / 100.0);
    }

    /** Lo que paga por un lote (redondeando hacia abajo, al menos 1). */
    public static long sellPrice(long fair, int penalty) {
        return Math.max(1, (long) Math.floor(fair * (100 - penalty) / 100.0));
    }

    /** Carins que aún puede pagar hoy al dúo. */
    public long room(Party party, long day) {
        TownMarket m = party.company().town().market;
        long sold = m.foreignDay == day ? m.foreignSold : 0;
        return Math.max(0, config.company.foreign.dailySellCap - sold);
    }

    public long soldToday(Party party, long day) {
        TownMarket m = party.company().town().market;
        return m.foreignDay == day ? m.foreignSold : 0;
    }

    /**
     * Cuántos lotes le puede vender ahora: los que tiene, sin pasar del tope del día.
     *
     * @param have lotes enteros que lleva encima
     */
    public int sellableLots(Party party, long day, long pricePerLot, int have) {
        long room = room(party, day);
        return (int) Math.max(0, Math.min(have, room / Math.max(1, pricePerLot)));
    }

    /** Apunta una venta: paga al monedero del dúo y lo cuenta para el tope del día. */
    public ActionResult paySale(Party party, String item, int lots, long pricePerLot, long day) {
        long total = pricePerLot * lots;
        if (lots <= 0 || total <= 0 || total > room(party, day)) {
            return ActionResult.fail("foreign_cap_reached", soldToday(party, day));
        }
        TownMarket m = party.company().town().market;
        if (m.foreignDay != day) {
            m.foreignDay = day;
            m.foreignSold = 0;
        }
        if (economy.credit(party.wallet(), total, "foreign_sell", item, null) != EconomyService.Result.OK) {
            return ActionResult.fail("invalid_amount");
        }
        m.foreignSold += total;
        return ActionResult.ok("foreign_sold", (long) lots, item, total);
    }

    /** Cobra una compra. */
    public ActionResult chargeBuy(Party party, String item, int lots, long pricePerLot) {
        long total = pricePerLot * lots;
        EconomyService.Result result = economy.debit(party.wallet(), total, "foreign_buy", item);
        if (result == EconomyService.Result.INSUFFICIENT_FUNDS) {
            return ActionResult.fail("insufficient_funds", total - party.wallet().balance());
        }
        if (result != EconomyService.Result.OK) {
            return ActionResult.fail("invalid_amount");
        }
        return ActionResult.ok("foreign_bought", lots, item, total);
    }
}
