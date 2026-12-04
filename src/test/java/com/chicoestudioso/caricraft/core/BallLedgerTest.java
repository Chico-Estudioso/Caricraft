package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.ballbag.BallLedger;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.function.BiPredicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Mochila de Poké Balls: meter, sacar y que no tenga límite. */
class BallLedgerTest {
    private static final BiPredicate<String, String> SAME = String::equals;

    private static BallLedger<String> bag(Object... typeAndCount) {
        BallLedger<String> ledger = BallLedger.empty();
        for (int i = 0; i < typeAndCount.length; i += 2) {
            ledger = ledger.insert((String) typeAndCount[i], ((Number) typeAndCount[i + 1]).longValue(), SAME).ledger();
        }
        return ledger;
    }

    @Test
    void insertingTheSameTypeAddsUpAndANewTypeGoesLast() {
        BallLedger<String> ledger = bag("poke", 64, "great", 10, "poke", 36);
        assertEquals(2, ledger.types());
        assertEquals(100, ledger.count("poke", SAME));
        assertEquals(10, ledger.count("great", SAME));
        assertEquals("great", ledger.entries().get(1).key());
        assertEquals(110, ledger.total());
    }

    @Test
    void thereIsNoLimitButNothingOverflows() {
        BallLedger<String> ledger = bag("poke", Long.MAX_VALUE - 5);
        BallLedger.Change<String> change = ledger.insert("poke", 64, SAME);
        assertEquals(5, change.moved());
        assertEquals(Long.MAX_VALUE, change.ledger().count("poke", SAME));
        assertEquals(0, change.ledger().insert("poke", 1, SAME).moved());
        // El total tampoco se desborda con varios tipos llenos.
        BallLedger<String> two = change.ledger().insert("great", Long.MAX_VALUE, SAME).ledger();
        assertEquals(Long.MAX_VALUE, two.total());
    }

    @Test
    void takingLeavesTheRestAndAnEmptyTypeDisappears() {
        BallLedger<String> ledger = bag("poke", 100, "great", 10, "ultra", 3);
        BallLedger.Change<String> some = ledger.take(0, 64);
        assertEquals(64, some.moved());
        assertEquals(36, some.ledger().count("poke", SAME));

        BallLedger.Change<String> all = ledger.take(1, 64);
        assertEquals(10, all.moved());
        assertEquals(2, all.ledger().types());
        assertEquals(0, all.ledger().count("great", SAME));
    }

    @Test
    void emptyingTheBagLeavesItEmpty() {
        BallLedger.Change<String> change = bag("poke", 3).take(0, 64);
        assertEquals(3, change.moved());
        assertTrue(change.ledger().isEmpty());
        assertEquals(0, change.ledger().take(0, 1).moved());
        // Al vaciarse un tipo, los de detrás avanzan un puesto.
        BallLedger<String> after = bag("poke", 1, "great", 2, "ultra", 3).take(0, 1).ledger();
        assertEquals(List.of("great", "ultra"), after.entries().stream().map(BallLedger.Entry::key).toList());
    }

    @Test
    void badValuesAreIgnored() {
        BallLedger<String> ledger = bag("poke", 10);
        assertEquals(0, ledger.insert("great", 0, SAME).moved());
        assertEquals(0, ledger.insert(null, 5, SAME).moved());
        assertEquals(0, ledger.take(3, 5).moved());
        assertEquals(0, ledger.take(0, -1).moved());
        // Al cargar, los tipos sin bolas se quitan.
        BallLedger<String> loaded = BallLedger.of(List.of(new BallLedger.Entry<>("poke", 0), new BallLedger.Entry<>("great", 4)));
        assertEquals(1, loaded.types());
        assertTrue(BallLedger.<String>of(List.of()).isEmpty());
        assertSame(BallLedger.empty(), BallLedger.<String>of(List.of()));
    }
}
