package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.company.Building;
import com.chicoestudioso.caricraft.core.company.Companion;
import com.chicoestudioso.caricraft.core.company.CompanyService;
import com.chicoestudioso.caricraft.core.company.Profession;
import com.chicoestudioso.caricraft.core.company.TownService;
import com.chicoestudioso.caricraft.core.economy.EconomyService;
import com.chicoestudioso.caricraft.core.party.Party;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Banco de la aldea: con la construcción en pie y un banquero trabajando, las ganancias del dúo llevan un +2 %. */
class BankBonusTest {
    private static TestFixture fixture() {
        TestFixture f = TestFixture.withMissions(List.of());
        f.core.company().foundVillage(f.state.partyOf(f.alice), "Villa Cari", "minecraft:overworld", 0, 64, 0, 0);
        f.give(f.alice, 10_000);
        return f;
    }

    private static void openBank(TestFixture f, Party party) {
        ActionResult[] result = new ActionResult[1];
        Companion banker = f.core.company().hire(party, new Random(20), result);
        assertTrue(result[0].success(), result[0].key());
        CompanyService.addHearts(banker, 50 - banker.hearts());
        f.core.town().inaugurate(party, f.alice, "Alice", "", 0);
        ActionResult job = f.core.company().setProfession(party, banker.id(), Profession.BANKER);
        assertTrue(job.success(), job.key());
        party.company().town().defense.buildings.add(new Building("bank", "minecraft:overworld", 4, 64, 4, true));
    }

    private static long credit(TestFixture f, Party party, long amount, String reason) {
        long before = party.wallet().balance();
        assertEquals(EconomyService.Result.OK, f.core.economy().credit(party.wallet(), amount, reason, "", null));
        return party.wallet().balance() - before;
    }

    @Test
    void earningsGetTwoPercentOnlyWithAWorkingBank() {
        TestFixture f = fixture();
        Party party = f.state.partyOf(f.alice);
        assertEquals(100, credit(f, party, 100, "mission"), "sin banco, nada extra");
        openBank(f, party);
        assertTrue(TownService.bankOpen(party.company(), f.clock.now()));
        assertEquals(102, credit(f, party, 100, "mission"), "+2 % de una misión");
        assertEquals(1020, credit(f, party, 1000, "challenge_night"));
        assertEquals("bank_bonus", party.wallet().ledger().peekFirst().reason(), "el extra sale aparte en el historial");
        assertEquals("2", party.wallet().ledger().peekFirst().detail());
        // Sin la construcción en pie, no hay extra.
        var buildings = party.company().town().defense.buildings;
        buildings.set(0, buildings.get(0).withOk(false));
        assertFalse(TownService.bankOpen(party.company(), f.clock.now()));
        assertEquals(100, credit(f, party, 100, "mission"));
    }

    @Test
    void transfersAndRefundsDoNotCount() {
        TestFixture f = fixture();
        Party party = f.state.partyOf(f.alice);
        openBank(f, party);
        for (String reason : List.of("savings_withdraw", "village_loan", "exchange", "market_refund", "elite_refund", "admin_give",
                "starting_balance", "party_merge", "bank_bonus")) {
            assertFalse(EconomyService.isIncome(reason), reason);
            assertEquals(500, credit(f, party, 500, reason), reason);
        }
        assertTrue(EconomyService.isIncome("league_win"));
        assertTrue(EconomyService.isIncome("caritech_minter"));
    }

    @Test
    void canBeTurnedOff() {
        TestFixture f = fixture();
        Party party = f.state.partyOf(f.alice);
        openBank(f, party);
        f.config.company.bankerIncomeBonus = 0;
        assertEquals(100, credit(f, party, 100, "mission"));
    }
}
