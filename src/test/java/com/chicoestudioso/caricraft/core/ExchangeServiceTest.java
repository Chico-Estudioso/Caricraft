package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.elite.ExchangeService;
import com.chicoestudioso.caricraft.core.elite.ExchangeService.Direction;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.core.shop.AppCatalog;
import com.chicoestudioso.caricraft.server.StateCodec;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.OptionalLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Cambio de Carins por esmeraldas y CobbleDollars en la Tienda Élite. */
class ExchangeServiceTest {
    private static final long DAY = 86_400_000L;

    /** Inventario y saldo de CobbleDollars de mentira. */
    static final class FakePurse implements ExchangeService.Purse {
        long emeralds;
        Long dollars;
        boolean failDollars;

        FakePurse(long emeralds, Long dollars) {
            this.emeralds = emeralds;
            this.dollars = dollars;
        }

        @Override
        public long emeralds() {
            return emeralds;
        }

        @Override
        public boolean removeEmeralds(long amount) {
            if (emeralds < amount) {
                return false;
            }
            emeralds -= amount;
            return true;
        }

        @Override
        public void giveEmeralds(long amount) {
            emeralds += amount;
        }

        @Override
        public OptionalLong cobbleDollars() {
            return dollars == null ? OptionalLong.empty() : OptionalLong.of(dollars);
        }

        @Override
        public boolean addCobbleDollars(long amount) {
            if (dollars == null || failDollars) {
                return false;
            }
            dollars += amount;
            return true;
        }

        @Override
        public boolean removeCobbleDollars(long amount) {
            if (dollars == null || dollars < amount) {
                return false;
            }
            dollars -= amount;
            return true;
        }
    }

    private static TestFixture withApp() {
        TestFixture f = TestFixture.withMissions(List.of());
        EliteShopTest.ownOtherApps(f);
        f.state.partyOf(f.alice).ownedApps().add(AppCatalog.ELITE);
        return f;
    }

    private static String run(TestFixture f, Direction direction, int amount, FakePurse purse) {
        return f.core.exchange().exchange(f.state, f.alice, direction, amount, purse).key();
    }

    @Test
    void defaultRatesNeverMakeAProfit() {
        CaricraftConfig.ExchangeConfig x = new CaricraftConfig().validated().elite.exchange;
        assertTrue(x.emeraldSell < x.emeraldBuy);
        assertTrue(x.cobbleDollarsSell < x.cobbleDollarsBuy);
        assertTrue(x.dailyCarinsCap >= 64L * x.emeraldSell, "una pila de esmeraldas debe caber en el tope");

        CaricraftConfig bad = new CaricraftConfig();
        bad.elite.exchange.emeraldSell = 50;
        bad.elite.exchange.cobbleDollarsSell = 99;
        bad.elite.exchange.dailyCarinsCap = -3;
        CaricraftConfig.ExchangeConfig fixed = bad.validated().elite.exchange;
        assertTrue(fixed.emeraldSell <= fixed.emeraldBuy);
        assertTrue(fixed.cobbleDollarsSell <= fixed.cobbleDollarsBuy);
        assertEquals(0, fixed.dailyCarinsCap);
    }

    @Test
    void needsTheEliteAppAndAValidAmount() {
        TestFixture f = TestFixture.withMissions(List.of(), config -> config.elite.unlockedFromStart = false);
        f.give(f.alice, 1000);
        FakePurse purse = new FakePurse(10, 0L);
        assertEquals("caricraft.result.app_locked", run(f, Direction.BUY_EMERALD, 1, purse));
        f.state.partyOf(f.alice).ownedApps().add(AppCatalog.ELITE);
        assertEquals("caricraft.result.invalid_amount", run(f, Direction.BUY_EMERALD, 0, purse));
        assertEquals("caricraft.result.invalid_amount", run(f, Direction.SELL_EMERALD, ExchangeService.MAX_EMERALDS + 1, purse));
        assertEquals("caricraft.result.invalid_amount", run(f, Direction.BUY_COBBLEDOLLARS, ExchangeService.MAX_PACKS + 1, purse));
        assertEquals("caricraft.result.exchange_closed", run(f, null, 1, purse));
        f.config.elite.exchange.enabled = false;
        assertEquals("caricraft.result.exchange_closed", run(f, Direction.BUY_EMERALD, 1, purse));
        assertEquals(1000, f.balance(f.alice));
        assertEquals(10, purse.emeralds);
    }

    @Test
    void emeraldsBothWays() {
        TestFixture f = withApp();
        CaricraftConfig.ExchangeConfig x = f.config.elite.exchange;
        f.give(f.alice, 100);
        FakePurse purse = new FakePurse(0, null);
        assertEquals("caricraft.result.exchange_got_emeralds", run(f, Direction.BUY_EMERALD, 6, purse));
        assertEquals(6, purse.emeralds);
        assertEquals(100 - 6 * x.emeraldBuy, f.balance(f.alice));
        // Sin saldo: no cobra nada ni da esmeraldas.
        assertEquals("caricraft.result.insufficient_funds", run(f, Direction.BUY_EMERALD, 64, purse));
        assertEquals(6, purse.emeralds);

        long before = f.balance(f.alice);
        assertEquals("caricraft.result.exchange_sold_emeralds", run(f, Direction.SELL_EMERALD, 4, purse));
        assertEquals(2, purse.emeralds);
        assertEquals(before + 4 * x.emeraldSell, f.balance(f.alice));
        assertEquals("caricraft.result.not_enough_emeralds", run(f, Direction.SELL_EMERALD, 3, purse));
        assertEquals(2, purse.emeralds);
        assertEquals(before + 4 * x.emeraldSell, f.balance(f.alice));
    }

    @Test
    void cobbleDollarsBothWaysAndOnlyWhenInstalled() {
        TestFixture f = withApp();
        CaricraftConfig.ExchangeConfig x = f.config.elite.exchange;
        f.give(f.alice, 1000);
        FakePurse missing = new FakePurse(5, null);
        assertEquals("caricraft.result.cobbledollars_missing", run(f, Direction.BUY_COBBLEDOLLARS, 1, missing));
        assertEquals("caricraft.result.cobbledollars_missing", run(f, Direction.SELL_COBBLEDOLLARS, 1, missing));
        assertEquals(1000, f.balance(f.alice));

        FakePurse purse = new FakePurse(0, 500L);
        assertEquals("caricraft.result.exchange_got_cobbledollars", run(f, Direction.BUY_COBBLEDOLLARS, 2, purse));
        assertEquals(500 + 2 * x.cobbleDollarsPack, purse.dollars);
        assertEquals(1000 - 2 * x.cobbleDollarsBuy, f.balance(f.alice));

        long before = f.balance(f.alice);
        assertEquals("caricraft.result.exchange_sold_cobbledollars", run(f, Direction.SELL_COBBLEDOLLARS, 1, purse));
        assertEquals(500 + x.cobbleDollarsPack, purse.dollars);
        assertEquals(before + x.cobbleDollarsSell, f.balance(f.alice));
        assertEquals("caricraft.result.not_enough_cobbledollars", run(f, Direction.SELL_COBBLEDOLLARS, 2, purse));
        assertEquals(before + x.cobbleDollarsSell, f.balance(f.alice));
    }

    @Test
    void failedDeliveryIsRefunded() {
        TestFixture f = withApp();
        f.give(f.alice, 1000);
        FakePurse purse = new FakePurse(0, 0L);
        purse.failDollars = true;
        assertEquals("caricraft.result.internal_error", run(f, Direction.BUY_COBBLEDOLLARS, 3, purse));
        assertEquals(1000, f.balance(f.alice));
        assertEquals(0L, purse.dollars);
    }

    @Test
    void dailyCapOnCarinsComingInResetsAtMidnight() {
        TestFixture f = withApp();
        CaricraftConfig.ExchangeConfig x = f.config.elite.exchange;
        x.dailyCarinsCap = 100;
        FakePurse purse = new FakePurse(1000, 100_000L);
        Party party = f.state.partyOf(f.alice);
        assertEquals("caricraft.result.exchange_sold_emeralds", run(f, Direction.SELL_EMERALD, 10, purse));
        assertEquals(10 * x.emeraldSell, f.core.exchange().earnedToday(party));
        long left = 100 - 10 * x.emeraldSell;
        assertEquals(left, f.core.exchange().remainingToday(party));
        // Lo que se pase del tope se rechaza sin quitar nada.
        assertEquals("caricraft.result.exchange_cap", run(f, Direction.SELL_COBBLEDOLLARS, 100, purse));
        assertEquals(100_000L, purse.dollars);
        assertEquals(990, purse.emeralds);
        // Comprar no gasta tope.
        f.give(f.alice, 500);
        assertEquals("caricraft.result.exchange_got_emeralds", run(f, Direction.BUY_EMERALD, 1, purse));
        assertEquals(left, f.core.exchange().remainingToday(party));

        CaricraftState loaded = StateCodec.read(StateCodec.write(f.state));
        assertEquals(10 * x.emeraldSell, loaded.partyOf(f.alice).exchangeEarned().get(String.valueOf(f.core.exchange().day())));

        f.clock.advance(DAY);
        assertEquals(100, f.core.exchange().remainingToday(party));
        assertEquals("caricraft.result.exchange_sold_emeralds", run(f, Direction.SELL_EMERALD, 1, purse));
        // Los días pasados se borran.
        assertEquals(1, party.exchangeEarned().size());

        x.dailyCarinsCap = 0;
        assertEquals(Long.MAX_VALUE, f.core.exchange().remainingToday(party));
        assertEquals("caricraft.result.exchange_sold_emeralds", run(f, Direction.SELL_EMERALD, 640, purse));
        assertFalse(purse.emeralds < 0);
    }
}
