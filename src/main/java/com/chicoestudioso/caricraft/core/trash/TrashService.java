package com.chicoestudioso.caricraft.core.trash;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.economy.EconomyService;
import com.chicoestudioso.caricraft.core.party.Party;

import java.util.Locale;

/**
 * Papelera: tirar objetos y, si son la basura típica (piedra, tierra, Netherrack…), cobrar un poco por ellos.
 *
 * <p>Cada objeto se paga a precio completo hasta {@code fullPriceUnits} unidades por periodo, a mitad hasta
 * {@code halfPriceUnits}, al 20 % hasta {@code lowPriceUnits} y después nada. Además, un dúo no puede sacar más de
 * {@code maxCarinsPerPeriod} Carins por periodo. El periodo se reinicia con cada noche de desafío (o cada
 * {@code resetDays} días si el desafío está desactivado). Las cantidades se llevan en milésimas para que tirar
 * poco a poco no se pierda por redondeo.</p>
 */
public final class TrashService {
    public enum Currency { CARINS, COBBLEDOLLARS, NONE }

    /** Paga en CobbleDollars (lo da el servidor; el núcleo no conoce el mod). */
    public interface CobbleDollarPayer {
        boolean pay(long amount);

        boolean take(long amount);
    }

    /**
     * Resultado de tirar algo.
     *
     * @param paid         moneda pagada ahora (entera)
     * @param pricedUnits  unidades que han contado para el precio (las demás, gratis)
     * @param junk         el objeto tiene precio de basura
     * @param exhausted    este objeto ya no da nada hasta el siguiente periodo
     * @param periodCapHit el dúo ha llegado al tope de Carins del periodo
     * @param carinMillis  milésimas de Carin que ha sumado al tope del periodo
     * @param pendingDelta milésimas de la moneda que han quedado (o se han gastado) en la hucha de fracciones
     */
    public record Sale(long paid, Currency currency, long pricedUnits, boolean junk, boolean exhausted, boolean periodCapHit,
                       long carinMillis, long pendingDelta) {
        /** Tirada que no se paga. */
        public static Sale free(Currency currency, boolean junk, boolean exhausted, boolean periodCapHit) {
            return new Sale(0, currency, 0, junk, exhausted, periodCapHit, 0, 0);
        }
    }

    private final CaricraftConfig config;
    private final EconomyService economy;

    public TrashService(CaricraftConfig config, EconomyService economy) {
        this.config = config;
        this.economy = economy;
    }

    public boolean enabled() {
        return config.trash.enabled;
    }

    public Currency currency() {
        return switch (config.trash.currency.toLowerCase(Locale.ROOT)) {
            case "cobbledollars" -> Currency.COBBLEDOLLARS;
            case "none" -> Currency.NONE;
            default -> Currency.CARINS;
        };
    }

    public boolean isProtected(String itemId) {
        // Los bebés nunca van a la papelera.
        return config.trash.protectedItems.contains(itemId) || itemId.startsWith("caricraft:baby_");
    }

    /** Precio de una unidad en millonésimas de Carin (0 si no es basura). Tan fino para que no se pierda por redondeo. */
    public long unitCarinMicros(String itemId) {
        Double perStack = config.trash.pricePerStack.get(itemId);
        return perStack == null ? 0 : Math.round(perStack * 1_000_000.0 / 64.0);
    }

    /** Milésimas de Carin que valen {@code count} unidades a partir de la número {@code already}, por tramos. */
    long valueCarinMillis(long unitMicros, long already, long count) {
        CaricraftConfig.TrashConfig c = config.trash;
        long total = 0;
        long[][] tiers = {{0, c.fullPriceUnits, 100}, {c.fullPriceUnits, c.halfPriceUnits, 50}, {c.halfPriceUnits, c.lowPriceUnits, 20}};
        long from = already;
        long to = already + count;
        for (long[] tier : tiers) {
            long start = Math.max(from, tier[0]);
            long end = Math.min(to, tier[1]);
            if (end > start) {
                total += (end - start) * unitMicros * tier[2] / 100;
            }
        }
        return total / 1000;
    }

    /** Empieza un periodo nuevo para el grupo (con cada noche de desafío). */
    public void resetPeriod(Party party, long day) {
        party.trash().reset(day);
    }

    /** Sin Desafío Dúo, el periodo se reinicia cada {@code resetDays} días. */
    public void tick(Party party, long day, boolean challengeEnabled) {
        TrashLedger ledger = party.trash();
        if (ledger.periodStart == TrashLedger.UNSET) {
            ledger.periodStart = day;
        } else if (!challengeEnabled && day - ledger.periodStart >= config.trash.resetDays) {
            ledger.reset(day);
        }
    }

    /**
     * Cobra por {@code count} unidades tiradas de {@code itemId}. Las Carins van al monedero del dúo; los CobbleDollars,
     * al jugador con {@code payer}.
     */
    public Sale sell(Party party, String itemId, long count, CobbleDollarPayer payer) {
        Currency currency = currency();
        long unit = unitCarinMicros(itemId);
        if (!enabled() || count <= 0 || unit <= 0 || currency == Currency.NONE) {
            return Sale.free(currency, unit > 0, false, false);
        }
        TrashLedger ledger = party.trash();
        long already = ledger.sold.getOrDefault(itemId, 0L);
        long value = valueCarinMillis(unit, already, count);
        long priced = Math.max(0, Math.min(count, config.trash.lowPriceUnits - already));
        ledger.sold.merge(itemId, count, Long::sum);
        boolean exhausted = already + count >= config.trash.lowPriceUnits;
        boolean capHit = false;
        long cap = config.trash.maxCarinsPerPeriod * 1000;
        if (cap > 0) {
            long room = Math.max(0, cap - ledger.paidCarinMillis);
            if (value >= room) {
                value = room;
                capHit = true;
            }
        }
        ledger.paidCarinMillis += value;
        long millis = currency == Currency.COBBLEDOLLARS ? value * config.trash.cobbleDollarsPerCarin : value;
        ledger.pendingMillis += millis;
        long whole = ledger.pendingMillis / 1000;
        long paid = 0;
        if (whole > 0) {
            boolean ok = currency == Currency.CARINS
                    ? economy.credit(party.wallet(), whole, "trash", itemId, null) == EconomyService.Result.OK
                    : payer != null && payer.pay(whole);
            if (ok) {
                ledger.pendingMillis -= whole * 1000;
                paid = whole;
            }
        }
        return new Sale(paid, currency, priced, true, exhausted, capHit, value, millis - paid * 1000);
    }

    /**
     * Lo que hay que devolver para deshacer una venta: lo pagado y, si la fracción que dejó ya se cobró con otra tirada
     * (del compañero, por ejemplo), una unidad más.
     */
    public long refundCost(Party party, Sale sale) {
        long pending = party.trash().pendingMillis - sale.pendingDelta();
        return sale.paid() + (pending < 0 ? (-pending + 999) / 1000 : 0);
    }

    /**
     * Deshace una venta al recuperar objetos de la papelera: resta las unidades y devuelve lo pagado.
     *
     * @return falso si el dúo (o el jugador) ya no tiene ese dinero
     */
    public boolean refund(Party party, String itemId, long count, Sale sale, CobbleDollarPayer payer) {
        TrashLedger ledger = party.trash();
        long due = refundCost(party, sale);
        if (due > 0) {
            boolean ok = switch (sale.currency()) {
                case CARINS -> economy.debit(party.wallet(), due, "trash_undo", itemId) == EconomyService.Result.OK;
                case COBBLEDOLLARS -> payer != null && payer.take(due);
                case NONE -> true;
            };
            if (!ok) {
                return false;
            }
        }
        // Deshace exactamente lo que hizo la venta: también las fracciones que dejó pendientes.
        ledger.pendingMillis = ledger.pendingMillis - sale.pendingDelta() + (due - sale.paid()) * 1000;
        ledger.paidCarinMillis = Math.max(0, ledger.paidCarinMillis - sale.carinMillis());
        ledger.sold.computeIfPresent(itemId, (k, v) -> v - count > 0 ? v - count : null);
        return true;
    }

    /** Carins (o su equivalente) que el dúo aún puede sacar en este periodo, o -1 si no hay tope. */
    public long remainingThisPeriod(Party party) {
        long cap = config.trash.maxCarinsPerPeriod;
        if (cap <= 0) {
            return -1;
        }
        long leftMillis = Math.max(0, cap * 1000 - party.trash().paidCarinMillis);
        // En ₽ se cuentan también las fracciones de Carin (4,5 Carins = ₽450).
        return currency() == Currency.COBBLEDOLLARS ? leftMillis * config.trash.cobbleDollarsPerCarin / 1000 : leftMillis / 1000;
    }

    /** Tope por periodo en la moneda elegida (0 = sin tope). */
    public long periodCap() {
        long cap = config.trash.maxCarinsPerPeriod;
        return currency() == Currency.COBBLEDOLLARS ? cap * config.trash.cobbleDollarsPerCarin : cap;
    }
}
