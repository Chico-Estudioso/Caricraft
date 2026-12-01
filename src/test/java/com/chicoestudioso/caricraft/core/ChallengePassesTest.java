package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.challenge.ChallengeEvent;
import com.chicoestudioso.caricraft.core.challenge.ChallengeService;
import com.chicoestudioso.caricraft.core.party.Party;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** App Desafío: pases para saltar noches (uno cada 3 superadas, máx. 2, con coste) e incrementos de poder. */
class ChallengePassesTest {
    private static ChallengeEvent[] night(ChallengeService service, Party party, long d) {
        ChallengeEvent dusk = service.update(party, d, false);
        ChallengeEvent start = service.update(party, d, true);
        ChallengeEvent dawn = service.update(party, d + 1, false);
        return new ChallengeEvent[]{dusk, start, dawn};
    }

    /** Juega noches hasta superar {@code count} desafíos obligatorios; devuelve el día siguiente al último. */
    private static long survive(ChallengeService service, Party party, long from, int count) {
        long d = from;
        int done = 0;
        while (done < count) {
            ChallengeEvent[] events = night(service, party, d);
            if (events[2] != null && events[2].kind() == ChallengeEvent.Kind.SURVIVED) {
                done++;
            }
            d++;
        }
        return d;
    }

    @Test
    void passesComeEveryThreeNightsUpToTwo() {
        TestFixture f = TestFixture.withMissions(List.of());
        ChallengeService service = f.core.challenge();
        Party party = f.state.partyOf(f.alice);
        long d = survive(service, party, 100, 2);
        assertEquals(0, party.challenge().passes());
        assertEquals(2, party.challenge().passProgress());
        d = survive(service, party, d, 1);
        assertEquals(1, party.challenge().passes());
        assertEquals(0, party.challenge().passProgress());
        survive(service, party, d, 6);
        assertEquals(2, party.challenge().passes(), "como mucho 2");
    }

    @Test
    void skippingCostsCarinsAndMovesTheNextForcedNight() {
        TestFixture f = TestFixture.withMissions(List.of());
        ChallengeService service = f.core.challenge();
        Party party = f.state.partyOf(f.alice);
        assertEquals("caricraft.result.challenge_no_pass", service.skipNight(party, 100, false).key());
        long d = survive(service, party, 100, 3);
        assertEquals(1, party.challenge().passes());
        // Tras superar uno, el siguiente obligatorio es dentro de 3 noches.
        long until = service.nightsUntilForced(party, d);
        long cost = service.skipCost(party);
        assertEquals(50 + 10L * service.level(party), cost);
        f.give(f.alice, 1000);
        long before = f.balance(f.alice);
        assertEquals("caricraft.result.challenge_skip_raid", service.skipNight(party, d, true).key(), "los asedios no se saltan");
        ActionResult skipped = service.skipNight(party, d, false);
        assertTrue(skipped.success(), skipped.key());
        assertEquals(before - cost, f.balance(f.alice));
        assertEquals(0, party.challenge().passes());
        assertEquals(1, party.challenge().skipped());
        // La noche saltada pasa sin desafío (ni premio); el siguiente llega 3 noches después.
        int nights = party.challenge().nightsCompleted();
        for (long n = d; n <= d + until; n++) {
            assertNull(night(service, party, n)[1], "noche " + n + " saltada o libre");
        }
        assertEquals(nights, party.challenge().nightsCompleted());
        long next = d + until + 3;
        for (long n = d + until + 1; n < next; n++) {
            assertNull(night(service, party, n)[1]);
        }
        assertNotNull(night(service, party, next)[1], "llega el siguiente obligatorio");
    }

    @Test
    void cannotSkipAnActiveOrBroughtForwardNight() {
        TestFixture f = TestFixture.withMissions(List.of());
        f.give(f.alice, 1000);
        ChallengeService service = f.core.challenge();
        Party party = f.state.partyOf(f.alice);
        long d = survive(service, party, 100, 3);
        service.bringForward(party, d, false);
        assertEquals("caricraft.result.challenge_skip_scheduled", service.skipNight(party, d, false).key());
        service.update(party, d, true);
        assertEquals("caricraft.result.challenge_active", service.skipNight(party, d, false).key());
    }

    @Test
    void powerShowsThisLevelAndTheNext() {
        TestFixture f = TestFixture.withMissions(List.of());
        ChallengeService service = f.core.challenge();
        Party party = f.state.partyOf(f.alice);
        ChallengeService.Power one = service.power(party, 5);
        ChallengeService.Power two = service.power(party, 6);
        assertTrue(two.scaling().healthFactor() >= one.scaling().healthFactor());
        assertTrue(two.elite() >= one.elite());
        assertTrue(two.squadSize() >= one.squadSize());
    }
}
