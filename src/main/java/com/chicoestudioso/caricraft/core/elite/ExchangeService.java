package com.chicoestudioso.caricraft.core.elite;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.ActionResult;
import com.chicoestudioso.caricraft.core.CaricraftState;
import com.chicoestudioso.caricraft.core.Clock;
import com.chicoestudioso.caricraft.core.GameCalendar;
import com.chicoestudioso.caricraft.core.economy.EconomyService;
import com.chicoestudioso.caricraft.core.party.Party;

import java.util.OptionalLong;
import java.util.UUID;

/**
 * Cambio de monedas de la Tienda Élite: Carins por esmeraldas y por CobbleDollars, y al revés. Comprar
 * siempre cuesta más de lo que da vender (no hay bucles de ganancia) y lo que entra en Carins tiene un
 * tope diario por dúo, para que una granja de esmeraldas o de CobbleDollars no rompa la economía.
 */
public final class ExchangeService {
    public static final int MAX_EMERALDS = 640;
    public static final int MAX_PACKS = 100;

    public enum Direction { BUY_EMERALD, SELL_EMERALD, BUY_COBBLEDOLLARS, SELL_COBBLEDOLLARS }

    /** Esmeraldas del inventario y saldo de CobbleDollars del jugador. Lo implementa el servidor. */
    public interface Purse {
        long emeralds();

        /** Quita exactamente {@code amount} esmeraldas; falso si no las tiene. */
        boolean removeEmeralds(long amount);

        void giveEmeralds(long amount);

        /** Saldo, o vacío si CobbleDollars no está instalado. */
        OptionalLong cobbleDollars();

        boolean addCobbleDollars(long amount);

        boolean removeCobbleDollars(long amount);
    }

    private final CaricraftConfig config;
    private final EconomyService economy;
    private final EliteShopService elite;
    private final Clock clock;

    public ExchangeService(CaricraftConfig config, EconomyService economy, EliteShopService elite, Clock clock) {
        this.config = config;
        this.economy = economy;
        this.elite = elite;
        this.clock = clock;
    }

    public boolean enabled() {
        return config.elite.enabled && config.elite.exchange.enabled;
    }

    public long day() {
        return GameCalendar.of(config.timeZone).day(clock.now());
    }

    public long nextReset() {
        return GameCalendar.of(config.timeZone).nextDayAt(clock.now());
    }

    public long earnedToday(Party party) {
        return party.exchangeEarned().getOrDefault(String.valueOf(day()), 0L);
    }

    /** Carins que aún se pueden sacar hoy, o {@code Long.MAX_VALUE} si no hay tope. */
    public long remainingToday(Party party) {
        long cap = config.elite.exchange.dailyCarinsCap;
        return cap <= 0 ? Long.MAX_VALUE : Math.max(0, cap - earnedToday(party));
    }

    public static Direction parse(String direction) {
        try {
            return Direction.valueOf(direction.toUpperCase(java.util.Locale.ROOT));
        } catch (IllegalArgumentException | NullPointerException e) {
            return null;
        }
    }

    public ActionResult exchange(CaricraftState state, UUID player, Direction direction, int amount, Purse purse) {
        Party party = state.partyOf(player);
        if (party == null) {
            return ActionResult.fail("no_profile");
        }
        if (!enabled() || direction == null) {
            return ActionResult.fail("exchange_closed");
        }
        if (!elite.hasApp(party)) {
            return ActionResult.fail("app_locked", com.chicoestudioso.caricraft.core.shop.AppCatalog.ELITE);
        }
        CaricraftConfig.ExchangeConfig x = config.elite.exchange;
        boolean emeralds = direction == Direction.BUY_EMERALD || direction == Direction.SELL_EMERALD;
        if (amount < 1 || amount > (emeralds ? MAX_EMERALDS : MAX_PACKS)) {
            return ActionResult.fail("invalid_amount");
        }
        if (!emeralds && purse.cobbleDollars().isEmpty()) {
            return ActionResult.fail("cobbledollars_missing");
        }
        party.exchangeEarned().keySet().removeIf(key -> !key.equals(String.valueOf(day())));
        return switch (direction) {
            case BUY_EMERALD -> buy(party, amount * x.emeraldBuy, "emeralds", amount, () -> purse.giveEmeralds(amount), "exchange_got_emeralds");
            case BUY_COBBLEDOLLARS -> {
                long dollars = amount * x.cobbleDollarsPack;
                yield buy(party, amount * x.cobbleDollarsBuy, "cobbledollars", dollars, () -> {
                    if (!purse.addCobbleDollars(dollars)) {
                        throw new IllegalStateException("no se pudieron dar CobbleDollars");
                    }
                }, "exchange_got_cobbledollars");
            }
            case SELL_EMERALD -> sell(party, amount * x.emeraldSell, () -> purse.removeEmeralds(amount), () -> purse.giveEmeralds(amount),
                    "not_enough_emeralds", amount, "emeralds", "exchange_sold_emeralds");
            case SELL_COBBLEDOLLARS -> {
                long dollars = amount * x.cobbleDollarsPack;
                yield sell(party, amount * x.cobbleDollarsSell, () -> purse.removeCobbleDollars(dollars),
                        () -> purse.addCobbleDollars(dollars), "not_enough_cobbledollars", dollars, "cobbledollars", "exchange_sold_cobbledollars");
            }
        };
    }

    private ActionResult buy(Party party, long cost, String what, long amount, Runnable deliver, String okKey) {
        EconomyService.Result result = economy.debit(party.wallet(), cost, "exchange", what);
        if (result == EconomyService.Result.INSUFFICIENT_FUNDS) {
            return ActionResult.fail("insufficient_funds", cost - party.wallet().balance());
        }
        if (result != EconomyService.Result.OK) {
            return ActionResult.fail("invalid_amount");
        }
        try {
            deliver.run();
        } catch (RuntimeException e) {
            economy.credit(party.wallet(), cost, "exchange_refund", what, null);
            return ActionResult.fail("internal_error");
        }
        return ActionResult.ok(okKey, amount, cost);
    }

    private ActionResult sell(Party party, long carins, java.util.function.BooleanSupplier take, Runnable giveBack,
                              String missingKey, long amount, String what, String okKey) {
        long remaining = remainingToday(party);
        if (carins > remaining) {
            return ActionResult.fail("exchange_cap", remaining);
        }
        if (!take.getAsBoolean()) {
            return ActionResult.fail(missingKey);
        }
        EconomyService.Result result = economy.credit(party.wallet(), carins, "exchange", what, null);
        if (result != EconomyService.Result.OK) {
            giveBack.run();
            return ActionResult.fail("invalid_amount");
        }
        recordEarned(party, carins);
        return ActionResult.ok(okKey, carins, amount);
    }

    /** Apunta Carins sacados hoy con el cambio (también los del Técnico de Caritech, que comparten el tope). */
    public void recordEarned(Party party, long carins) {
        party.exchangeEarned().keySet().removeIf(key -> !key.equals(String.valueOf(day())));
        party.exchangeEarned().merge(String.valueOf(day()), carins, Long::sum);
    }
}
