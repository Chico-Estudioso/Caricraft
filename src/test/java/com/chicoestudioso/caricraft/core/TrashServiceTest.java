package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.core.trash.TrashLedger;
import com.chicoestudioso.caricraft.core.trash.TrashService;
import com.chicoestudioso.caricraft.core.trash.TrashService.Currency;
import com.chicoestudioso.caricraft.core.trash.TrashService.Sale;
import com.chicoestudioso.caricraft.server.StateCodec;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Papelera: basura que se paga poco, cada vez menos, con tope y reinicio en cada noche de desafío. */
class TrashServiceTest {
    private static final String STONE = "minecraft:cobblestone";
    private static final String NETHERRACK = "minecraft:netherrack";

    /** CobbleDollars de mentira. */
    static final class Wallet implements TrashService.CobbleDollarPayer {
        long balance;

        @Override
        public boolean pay(long amount) {
            balance += amount;
            return true;
        }

        @Override
        public boolean take(long amount) {
            if (balance < amount) {
                return false;
            }
            balance -= amount;
            return true;
        }
    }

    private static TestFixture fixture() {
        return TestFixture.withMissions(List.of());
    }

    @Test
    void junkPaysLittleAndOtherThingsNothing() {
        TestFixture f = fixture();
        TrashService trash = f.core.trash();
        Party party = f.state.partyOf(f.alice);
        assertEquals(Currency.CARINS, trash.currency());
        // 0,5 Carins cada 64: 1.024 piedras = 8 Carins.
        Sale sale = trash.sell(party, STONE, 1024, null);
        assertEquals(8, sale.paid());
        assertTrue(sale.junk());
        assertEquals(8, f.balance(f.alice));
        // Un diamante no es basura: se tira sin pagar.
        Sale diamond = trash.sell(party, "minecraft:diamond", 5, null);
        assertEquals(0, diamond.paid());
        assertFalse(diamond.junk());
        assertTrue(trash.isProtected("caricraft:cariphone"));
    }

    @Test
    void smallThrowsAddUpWithoutLosingFractions() {
        TestFixture f = fixture();
        TrashService trash = f.core.trash();
        Party party = f.state.partyOf(f.alice);
        long paid = 0;
        for (int i = 0; i < 16; i++) {
            paid += trash.sell(party, STONE, 64, null).paid();
        }
        // 16 × 64 = 1.024 piedras = 8 Carins, aunque cada tirada vale menos de uno.
        assertEquals(8, paid);
        assertEquals(8, f.balance(f.alice));
    }

    @Test
    void massSellingPaysLessAndLessUntilNothing() {
        TestFixture f = fixture();
        f.config.trash.maxCarinsPerPeriod = 0; // sin tope, para ver solo los tramos
        TrashService trash = f.core.trash();
        Party party = f.state.partyOf(f.alice);
        long full = trash.sell(party, NETHERRACK, 1024, null).paid();   // 100 %
        long half = trash.sell(party, NETHERRACK, 1024, null).paid();   // 50 %
        assertEquals(8, full);
        assertEquals(4, half);
        trash.sell(party, NETHERRACK, 2048, null);                      // sigue al 50 %
        Sale low = trash.sell(party, NETHERRACK, 4096, null);           // 20 % y se agota
        assertEquals(6, low.paid());   // 4.096 × 0,5/64 × 20 % = 6,4 Carins
        assertTrue(low.exhausted());
        Sale nothing = trash.sell(party, NETHERRACK, 5000, null);
        assertEquals(0, nothing.paid());
        assertTrue(nothing.exhausted());
        assertTrue(nothing.junk());
        // Otro objeto lleva su propia cuenta.
        assertEquals(8, trash.sell(party, STONE, 1024, null).paid());
    }

    @Test
    void periodCapAndResetOnChallengeNight() {
        TestFixture f = fixture();
        f.config.trash.maxCarinsPerPeriod = 20;
        TrashService trash = f.core.trash();
        Party party = f.state.partyOf(f.alice);
        trash.tick(party, 10, true);
        long total = 0;
        Sale last = null;
        for (String item : List.of(STONE, NETHERRACK, "minecraft:dirt", "minecraft:gravel", "minecraft:sand")) {
            last = trash.sell(party, item, 1024, null);
            total += last.paid();
        }
        assertEquals(20, total);
        assertTrue(last.periodCapHit());
        assertEquals(0, trash.remainingThisPeriod(party));
        // Con desafío activado, los días solos no reinician.
        trash.tick(party, 20, true);
        assertEquals(0, trash.remainingThisPeriod(party));
        // La noche de desafío sí.
        trash.resetPeriod(party, 21);
        assertEquals(20, trash.remainingThisPeriod(party));
        assertEquals(8, trash.sell(party, STONE, 1024, null).paid());
        // Sin desafío, cada resetDays (2) días.
        trash.tick(party, 22, false);
        assertEquals(12, trash.remainingThisPeriod(party));
        trash.tick(party, 23, false);
        assertEquals(20, trash.remainingThisPeriod(party));
    }

    @Test
    void cobbleDollarsAndNoCurrency() {
        TestFixture f = fixture();
        f.config.trash.currency = "cobbledollars";
        TrashService trash = f.core.trash();
        Party party = f.state.partyOf(f.alice);
        Wallet wallet = new Wallet();
        Sale sale = trash.sell(party, STONE, 1024, wallet);
        assertEquals(Currency.COBBLEDOLLARS, sale.currency());
        assertEquals(800, sale.paid());
        assertEquals(800, wallet.balance);
        assertEquals(0, f.balance(f.alice));
        assertEquals(15_000, trash.periodCap());
        // Medio Carin más (64 de tierra = ₽50): lo que queda se cuenta en ₽ con fracciones.
        assertEquals(50, trash.sell(party, "minecraft:dirt", 64, wallet).paid());
        assertEquals(15_000 - 850, trash.remainingThisPeriod(party));

        f.config.trash.currency = "none";
        Sale free = trash.sell(party, STONE, 1024, wallet);
        assertEquals(0, free.paid());
        assertEquals(850, wallet.balance);
    }

    @Test
    void undoGivesTheMoneyBackAndFreesTheTier() {
        TestFixture f = fixture();
        TrashService trash = f.core.trash();
        Party party = f.state.partyOf(f.alice);
        Sale sale = trash.sell(party, STONE, 1024, null);
        assertEquals(8, f.balance(f.alice));
        assertTrue(trash.refund(party, STONE, 1024, sale, null));
        assertEquals(0, f.balance(f.alice));
        assertFalse(party.trash().sold().containsKey(STONE));
        assertEquals(0, party.trash().paidCarinMillis());
        // Se puede volver a tirar a precio completo.
        Sale again = trash.sell(party, STONE, 1024, null);
        assertEquals(8, again.paid());
        // Si ya se gastó el dinero, no se puede deshacer.
        f.core.economy().debit(party.wallet(), 8, "test", "");
        assertFalse(trash.refund(party, STONE, 1024, again, null));
    }

    @Test
    void undoingAFractionLeavesNothingBehind() {
        TestFixture f = fixture();
        TrashService trash = f.core.trash();
        Party party = f.state.partyOf(f.alice);
        // 64 piedras = medio Carin: no se paga nada todavía, pero queda pendiente.
        Sale half = trash.sell(party, STONE, 64, null);
        assertEquals(0, half.paid());
        assertEquals(500, party.trash().pendingMillis());
        assertTrue(trash.refund(party, STONE, 64, half, null));
        assertEquals(0, party.trash().pendingMillis());
        assertEquals(0, party.trash().paidCarinMillis());
        // Tirar y recuperar una y otra vez no da nada.
        for (int i = 0; i < 5; i++) {
            Sale s = trash.sell(party, STONE, 64, null);
            assertTrue(trash.refund(party, STONE, 64, s, null));
        }
        assertEquals(0, f.balance(f.alice));
        assertEquals(0, party.trash().pendingMillis());

        // Si la fracción ya la cobró otra tirada (la del compañero), recuperar cuesta un Carin entero.
        Sale mine = trash.sell(party, STONE, 64, null);                  // 0,5 pendiente
        Sale partner = trash.sell(party, "minecraft:dirt", 64, null);    // 1 Carin pagado
        assertEquals(1, partner.paid());
        assertEquals(1, trash.refundCost(party, mine));
        assertTrue(trash.refund(party, STONE, 64, mine, null));
        assertEquals(0, f.balance(f.alice));
        assertEquals(500, party.trash().pendingMillis());               // el medio Carin de la tierra
        assertEquals(500, party.trash().paidCarinMillis());
    }

    @Test
    void ledgerSurvivesSaving() {
        TestFixture f = fixture();
        TrashService trash = f.core.trash();
        Party party = f.state.partyOf(f.alice);
        trash.tick(party, 5, true);
        trash.sell(party, STONE, 100, null);
        CaricraftState loaded = StateCodec.read(StateCodec.write(f.state));
        TrashLedger ledger = loaded.partyOf(f.alice).trash();
        assertEquals(100L, ledger.sold().get(STONE));
        assertEquals(5, ledger.periodStart());
        assertEquals(party.trash().pendingMillis(), ledger.pendingMillis());
        assertEquals(party.trash().paidCarinMillis(), ledger.paidCarinMillis());
    }
}
