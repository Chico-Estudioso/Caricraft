package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.company.Candidate;
import com.chicoestudioso.caricraft.core.company.CommerceService;
import com.chicoestudioso.caricraft.core.company.Companion;
import com.chicoestudioso.caricraft.core.company.CompanyService;
import com.chicoestudioso.caricraft.core.company.Profession;
import com.chicoestudioso.caricraft.core.company.RecruitService;
import com.chicoestudioso.caricraft.core.company.RecruitTopic;
import com.chicoestudioso.caricraft.core.company.TownMarket;
import com.chicoestudioso.caricraft.core.party.Party;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Aldea 3: tablón «Buscan aldea» (convencer por CariChat sin IA) y comercio (puestos, comprador, retirada y mercado negro). */
class RecruitCommerceTest {
    private static final RecruitService.Facts NOTHING = new RecruitService.Facts(false, false, false, false, 0, false, false);
    private static final RecruitService.Facts EVERYTHING = new RecruitService.Facts(true, true, true, true, 5, true, true);

    private static TestFixture village() {
        TestFixture f = TestFixture.withMissions(List.of());
        Party party = f.state.partyOf(f.alice);
        f.core.company().foundVillage(party, "Villa Cari", "minecraft:overworld", 0, 64, 0, 0);
        return f;
    }

    private static Candidate candidate(List<RecruitTopic> likes, RecruitTopic dislike) {
        // Semilla fija con forma de ser neutra (ni amable ni gruñona) para que las cuentas sean exactas.
        long seed = 0;
        for (long s = 1; s < 1000; s++) {
            var p = com.chicoestudioso.caricraft.core.company.Personality.of(s);
            if (p == com.chicoestudioso.caricraft.core.company.Personality.CONFIDENT) {
                seed = s;
                break;
            }
        }
        return new Candidate(UUID.randomUUID(), "Hugo", false, seed, Profession.FISHER, likes, dislike, 10);
    }

    @Test
    void theBoardFillsOncePerDayAndOnlyWithRoom() {
        TestFixture f = village();
        Party party = f.state.partyOf(f.alice);
        RecruitService recruit = f.core.recruit();
        recruit.refreshBoard(party, 1, false, new Random(1));
        assertEquals(RecruitService.BOARD_SIZE, party.company().candidates().size());
        assertTrue(party.company().candidates().stream().noneMatch(c -> c.likes().contains(RecruitTopic.POKEMON)
                || c.dislike() == RecruitTopic.POKEMON), "sin Cobblemon no hablan de Pokémon");
        assertTrue(party.company().candidates().stream().noneMatch(c -> c.dislike() == RecruitTopic.HOME));
        // El mismo día no se rellena aunque falte alguien.
        party.company().candidates().remove(0);
        recruit.refreshBoard(party, 1, false, new Random(2));
        assertEquals(RecruitService.BOARD_SIZE - 1, party.company().candidates().size());
        // Al día siguiente se rellena; pasados los días de estancia sin hablar, se van.
        recruit.refreshBoard(party, 2, false, new Random(3));
        assertEquals(RecruitService.BOARD_SIZE, party.company().candidates().size());
        List<Candidate> gone = recruit.refreshBoard(party, 2 + RecruitService.STAY_DAYS + 1, false, new Random(4));
        assertEquals(RecruitService.BOARD_SIZE, gone.size());
        // Sin hueco en la aldea, nadie nuevo.
        f.config.company.maxCompanions = 0;
        party.company().candidates().clear();
        recruit.refreshBoard(party, 20, false, new Random(5));
        assertTrue(party.company().candidates().isEmpty());
    }

    @Test
    void convincingNeedsWhatTheyCareAboutBackedByTheVillage() {
        TestFixture f = village();
        Party party = f.state.partyOf(f.alice);
        RecruitService recruit = f.core.recruit();
        Candidate c = candidate(List.of(RecruitTopic.HOME, RecruitTopic.SAFETY), RecruitTopic.MONEY);
        party.company().candidates().add(c);
        // Sin temas: primero saluda y después da pistas de lo que le importa, en orden.
        assertEquals("greet", recruit.pitch(party, c, "¡Hola!", NOTHING, 1, 0, 0).key());
        assertEquals("hint_home", recruit.pitch(party, c, "¿y tú qué buscas?", NOTHING, 1, 0, 0).key());
        assertEquals(List.of(RecruitTopic.HOME), c.revealed());
        // Le importa, pero la aldea no lo tiene: lo dice y no suma.
        int before = c.interest();
        assertEquals("doubt_home", recruit.pitch(party, c, "Tenemos casa para ti", NOTHING, 1, 0, 0).key());
        assertEquals(before, c.interest());
        // Lo que le disgusta resta.
        RecruitService.Reply dislike = recruit.pitch(party, c, "Aquí hay mucho dinero", NOTHING, 1, 0, 0);
        assertEquals("dislike_money", dislike.key());
        assertTrue(dislike.delta() < 0 || c.interest() == 0);
        // Con la cama libre y la aldea protegida, sube mucho (y repetirlo no suma).
        assertEquals("backed_home", recruit.pitch(party, c, "Ya hay una cama libre en una casa", EVERYTHING, 1, 0, 0).key());
        assertEquals("backed_safety", recruit.pitch(party, c, "Y tenemos guardias", EVERYTHING, 1, 0, 0).key());
        assertEquals(2 * 45, c.interest());
        assertEquals("tired", recruit.pitch(party, c, "y guardias", EVERYTHING, 1, 0, 0).key(), "6 mensajes por día de Minecraft");
        // Al día siguiente del mundo, recordarle lo que le importa suma un poco, una vez al día, y le termina de convencer;
        // llega a la siguiente puesta de sol.
        RecruitService.Reply yes = recruit.pitch(party, c, "Hay guardias", EVERYTHING, 1, 30_000, 30_000);
        assertEquals("convinced", yes.key());
        assertEquals(RecruitService.REMIND, yes.delta());
        assertEquals(Candidate.State.COMING, c.state());
        assertEquals(30_000 + 7_000, c.arriveAt(), "a las 13000 del mismo día");
        assertEquals("coming", recruit.pitch(party, c, "hola", EVERYTHING, 1, 30_000, 30_000).key());
        assertFalse(recruit.due(c, 36_999));
        assertTrue(recruit.due(c, 37_000));
        // Llega con su aspecto y forma de ser, sin oficio ni cama y con corazones de más.
        Companion arrived = recruit.arrive(party, c);
        assertEquals(c.id(), arrived.id());
        assertEquals(c.seed(), arrived.skinSeed());
        assertEquals("", arrived.home());
        assertEquals(Profession.NONE, arrived.profession());
        assertEquals(f.config.company.startHearts + RecruitService.ARRIVAL_HEARTS, arrived.hearts());
        assertFalse(party.company().candidates().contains(c));
    }

    @Test
    void repeatingWorkAndHousingNeverLeavesThemStuck() {
        TestFixture f = village();
        Party party = f.state.partyOf(f.alice);
        RecruitService recruit = f.core.recruit();
        // «Alojamiento», plurales y raíces cuentan (antes solo «casa», «cama»…: se quedaba en 50 con «trabajo y alojamiento»).
        assertEquals(Set.of(RecruitTopic.HOME, RecruitTopic.WORK), RecruitTopic.detect("Tengo trabajo y alojamiento para ti"));
        assertEquals(Set.of(RecruitTopic.HOME, RecruitTopic.WORK), RecruitTopic.detect("Hay casas con camas libres y trabajos"));
        assertEquals(Set.of(RecruitTopic.HOME), RecruitTopic.detect("Te puedes alojar en nuestras habitaciones"));
        assertEquals(Set.of(RecruitTopic.WORK), RecruitTopic.detect("Podrás trabajar de lo tuyo"));
        // Las palabras de sus propias pistas también cuentan.
        assertEquals(Set.of(RecruitTopic.SAFETY), RecruitTopic.detect("La aldea está bien protegida"));
        assertEquals(Set.of(RecruitTopic.MONEY), RecruitTopic.detect("Es una aldea que prospera"));
        assertEquals(Set.of(RecruitTopic.NATURE), RecruitTopic.detect("Hay cultivos y agua"));
        assertEquals(Set.of(RecruitTopic.POKEMON), RecruitTopic.detect("Tenemos guarderías"), "guardería no es guardia");
        Candidate home = candidate(List.of(RecruitTopic.HOME, RecruitTopic.WORK), RecruitTopic.MONEY);
        party.company().candidates().add(home);
        assertEquals("greet", recruit.pitch(party, home, "Hola", EVERYTHING, 1, 0, 0).key());
        assertEquals(2 * 45, recruit.pitch(party, home, "Tengo trabajo y alojamiento para ti", EVERYTHING, 1, 0, 0).delta());
        assertEquals(5 + 2 * 45, home.interest());

        // Le importan otras cosas que la aldea aún no tiene: trabajo y casa suman algo y te dice qué le importa.
        Candidate picky = candidate(List.of(RecruitTopic.SAFETY, RecruitTopic.NATURE), RecruitTopic.MONEY);
        party.company().candidates().add(picky);
        RecruitService.Facts basics = new RecruitService.Facts(true, true, false, false, 0, false, false);
        RecruitService.Reply first = recruit.pitch(party, picky, "Tengo trabajo y alojamiento para ti", basics, 1, 0, 0);
        assertEquals("neutral_like", first.key());
        assertEquals(List.of("caricraft.recruit.topic.safety"), first.args());
        assertEquals(2 * 8, picky.interest());
        // Repetirlo ya no suma, pero no deja la conversación en un callejón: desvela lo siguiente que le importa.
        RecruitService.Reply again = recruit.pitch(party, picky, "Que tengo trabajo y alojamiento", basics, 1, 0, 0);
        assertEquals("again_like", again.key());
        assertEquals(List.of("caricraft.recruit.topic.nature"), again.args());
        assertEquals(List.of(RecruitTopic.SAFETY, RecruitTopic.NATURE), picky.revealed());
        assertEquals("doubt_safety", recruit.pitch(party, picky, "Hay guardias", basics, 1, 0, 0).key());
        // Cuando la aldea lo tiene, suma lo de verdad.
        RecruitService.Facts safe = new RecruitService.Facts(true, true, true, false, 0, false, false);
        assertEquals("backed_safety", recruit.pitch(party, picky, "Ya hay guardias", safe, 1, 0, 0).key());
        assertEquals(16 + 45, picky.interest());
        // Recordárselo suma una vez por día de Minecraft; repetirlo el mismo día, no.
        RecruitService.Reply remind = recruit.pitch(party, picky, "Tenemos guardias", safe, 1, 0, 0);
        assertEquals("remind_like", remind.key());
        assertEquals(RecruitService.REMIND, remind.delta());
        assertEquals("again_like", recruit.pitch(party, picky, "Guardias, guardias", safe, 1, 0, 0).key());
        assertEquals(16 + 45 + RecruitService.REMIND, picky.interest());
        assertEquals("tired", recruit.pitch(party, picky, "Guardias", safe, 1, 0, 0).key());
        // Al día siguiente, el saludo y el recuerdo vuelven a sumar aunque no sean el primer mensaje.
        assertEquals("doubt_nature", recruit.pitch(party, picky, "Hay un río", safe, 1, 24_000, 24_000).key());
        assertEquals("greet", recruit.pitch(party, picky, "Por cierto, hola", safe, 1, 24_000, 24_000).key());
        assertEquals("remind_like", recruit.pitch(party, picky, "Y guardias", safe, 1, 24_000, 24_000).key());
        assertEquals(16 + 45 + 2 * RecruitService.REMIND + 5, picky.interest());
        // Otros temas aún suman; con todo contado, pide que se lo recuerdes otro día. Nunca se queda atascado.
        assertEquals("neutral_like", recruit.pitch(party, picky, "Tenemos vecinos", safe, 1, 24_000, 24_000).key());
        assertEquals("again_like", recruit.pitch(party, picky, "Vecinos", safe, 1, 24_000, 24_000).key());
        long dayTime = 48_000;
        for (int day = 0; day < 10 && picky.state() == Candidate.State.LOOKING; day++, dayTime += 24_000) {
            recruit.pitch(party, picky, "Hola", safe, 1, dayTime, dayTime);
            recruit.pitch(party, picky, "Recuerda que hay guardias", safe, 1, dayTime, dayTime);
        }
        assertEquals(Candidate.State.COMING, picky.state(), "con lo que la aldea respalda, acaba viniendo");
    }

    @Test
    void whenEverythingIsToldTheyAskToBeRemindedAnotherDay() {
        TestFixture f = village();
        Party party = f.state.partyOf(f.alice);
        RecruitService recruit = f.core.recruit();
        Candidate c = candidate(List.of(RecruitTopic.HOME, RecruitTopic.WORK), RecruitTopic.FRIENDS);
        party.company().candidates().add(c);
        RecruitService.Facts facts = new RecruitService.Facts(true, true, false, false, 0, false, false);
        assertEquals("backed_home", recruit.pitch(party, c, "Hay casa", facts, 1, 0, 0).key());
        for (int i = 0; i < 3; i++) {
            assertEquals("dislike_friends", recruit.pitch(party, c, "Hay vecinos", facts, 1, 0, 0).key());
        }
        assertEquals("neutral_like", recruit.pitch(party, c, "Hay seguridad, dinero y naturaleza", facts, 1, 0, 0).key());
        assertEquals("backed_work", recruit.pitch(party, c, "y trabajo", facts, 1, 0, 0).key());
        assertEquals(3 * 8 + 45, c.interest());
        // Ya se lo has contado todo: recordárselo suma una vez al día y luego pide que se lo recuerdes otro día.
        assertEquals("remind_done", recruit.pitch(party, c, "Casa y trabajo", facts, 1, 24_000, 24_000).key());
        RecruitService.Reply done = recruit.pitch(party, c, "Casa y trabajo", facts, 1, 24_000, 24_000);
        assertEquals("again_done", done.key());
        assertEquals(0, done.delta());
        assertEquals(3 * 8 + 45 + RecruitService.REMIND, c.interest());
    }

    @Test
    void theMessageLimitFollowsMinecraftDaysNotRealOnes() {
        TestFixture f = village();
        Party party = f.state.partyOf(f.alice);
        RecruitService recruit = f.core.recruit();
        Candidate c = candidate(List.of(RecruitTopic.HOME, RecruitTopic.SAFETY), RecruitTopic.MONEY);
        party.company().candidates().add(c);
        for (int i = 0; i < RecruitService.TALKS_PER_DAY; i++) {
            assertNotEquals("tired", recruit.pitch(party, c, "hola", NOTHING, 5, 100_000, 100_000 + i).key());
        }
        // Cambia el día real, pero no el del mundo: sigue cansado.
        assertEquals("tired", recruit.pitch(party, c, "hola", NOTHING, 6, 101_000, 101_000).key());
        assertEquals(0, RecruitService.TALKS_PER_DAY - c.talkToday(RecruitService.worldDay(101_000)));
        // Amanece en el mundo (o se duerme) el mismo día real: vuelve a contestar con 6 mensajes.
        assertEquals(RecruitService.TALKS_PER_DAY, RecruitService.TALKS_PER_DAY - c.talkToday(RecruitService.worldDay(120_000)));
        assertNotEquals("tired", recruit.pitch(party, c, "hola", NOTHING, 6, 120_000, 120_000).key());
        assertEquals(4, RecruitService.worldDay(119_999));
        assertEquals(5, RecruitService.worldDay(120_000));
    }

    @Test
    void insultsDriveThemAwayAndNightfallIsTheNextOne() {
        TestFixture f = village();
        Party party = f.state.partyOf(f.alice);
        Candidate c = candidate(List.of(RecruitTopic.WORK, RecruitTopic.NATURE), RecruitTopic.FRIENDS);
        party.company().candidates().add(c);
        f.core.recruit().pitch(party, c, "Tenemos granja y trabajo para ti", EVERYTHING, 1, 0, 0);
        assertTrue(c.interest() > 0);
        assertEquals("insulted", f.core.recruit().pitch(party, c, "eres tonto", EVERYTHING, 1, 0, 0).key());
        assertEquals(Candidate.State.GONE, c.state());
        assertEquals(0, c.interest());
        // De noche, llega a la puesta de sol de mañana.
        assertEquals(24_000 - 20_000 + 13_000, RecruitService.nextNightfall(0, 20_000));
        assertEquals(Set.of(RecruitTopic.HOME, RecruitTopic.WORK), RecruitTopic.detect("Hay casa y trabajo"));
    }

    @Test
    void adsCostCarinsAndOnlyReplaceUntouchedCandidates() {
        TestFixture f = village();
        Party party = f.state.partyOf(f.alice);
        RecruitService recruit = f.core.recruit();
        recruit.refreshBoard(party, 1, false, new Random(7));
        Candidate talking = party.company().candidates().get(0);
        recruit.pitch(party, talking, "hola", NOTHING, 1, 0, 0);
        List<Candidate> gone = new ArrayList<>();
        assertEquals("caricraft.result.insufficient_funds", recruit.postAd(party, 1, false, new Random(8), gone).key());
        f.give(f.alice, 500);
        assertTrue(recruit.postAd(party, 1, false, new Random(8), gone).success());
        assertEquals(500 - recruit.adCost(party), f.balance(f.alice));
        assertEquals(RecruitService.BOARD_SIZE - 1, gone.size());
        assertTrue(party.company().candidates().contains(talking), "con quien ya hablas se queda");
        assertEquals(RecruitService.BOARD_SIZE, party.company().candidates().size());
    }

    @Test
    void stallsChangeDailyWithDiscountsAndLimitedStock() {
        TestFixture f = village();
        Party party = f.state.partyOf(f.alice);
        f.give(f.alice, 2000);
        ActionResult[] hired = new ActionResult[1];
        Companion farmer = f.core.company().hire(party, new Random(1), hired);
        CompanyService.addHearts(farmer, 20);
        assertTrue(f.core.company().setProfession(party, farmer.id(), Profession.FARMER).success());
        List<CommerceService.Good> today = CommerceService.stall(farmer, 10);
        assertTrue(today.size() >= 2 && today.size() <= 4);
        assertEquals(today, CommerceService.stall(farmer, 10), "el mismo día, lo mismo");
        assertEquals(0, CommerceService.discount(0, 0));
        assertEquals(5 * 2 + 4, CommerceService.discount(2, 20));
        assertEquals(CommerceService.MAX_DISCOUNT, CommerceService.discount(4, 100));
        assertEquals(10, CommerceService.price(new CommerceService.Good("minecraft:bread", 6, 12), 15));
        long before = f.balance(f.alice);
        CommerceService.Good[] bought = new CommerceService.Good[1];
        for (int i = 0; i < CommerceService.STOCK; i++) {
            assertTrue(f.core.commerce().buyGood(party, farmer, 0, 1, 10, bought).success());
        }
        assertEquals("caricraft.result.goods_sold_out", f.core.commerce().buyGood(party, farmer, 0, 1, 10, bought).key());
        long paid = CommerceService.price(today.get(0), CommerceService.discount(1, farmer.hearts())) * CommerceService.STOCK;
        assertEquals(before - paid, f.balance(f.alice));
        assertEquals(0, party.company().town().treasury(), "lo de los puestos se gasta");
        // Al día siguiente vuelve a haber.
        assertEquals(CommerceService.STOCK, CommerceService.left(party.company().town(), farmer.id(), 0, 11));
        Companion idle = f.core.company().hire(party, new Random(2), hired);
        assertTrue(CommerceService.stall(idle, 10).isEmpty(), "sin oficio no hay puesto");
    }

    @Test
    void buyerPaysTheTreasuryEveryOtherDayAndTheMayorWithdrawsALimit() {
        TestFixture f = village();
        Party party = f.state.partyOf(f.alice);
        CommerceService commerce = f.core.commerce();
        assertTrue(CommerceService.buyerToday(10));
        assertFalse(CommerceService.buyerToday(11));
        assertEquals(1.2, CommerceService.buyerBonus(true, true), 1e-9);
        assertEquals(3 * 4 * 1.2, commerce.buyerPrice("minecraft:wheat", 64, 1.2), 1e-9, "×4 la tabla del comerciante");
        long cap = commerce.buyerCap(1);
        assertEquals(cap, commerce.sellToBuyer(party, cap + 500, 1, 10, 10_000));
        assertEquals(cap, party.company().town().treasury());
        assertEquals(0, commerce.sellToBuyer(party, 50, 1, 10, 10_000), "tope de la visita");
        assertEquals(30, commerce.sellToBuyer(party, 30, 1, 12, cap + 30), "y el de la tesorería");
        // Retirada: solo el alcalde, con tope diario.
        assertEquals("caricraft.result.town_not_inaugurated", commerce.withdraw(party, f.alice, 1, false, 12).key());
        f.core.town().inaugurate(party, f.alice, "Alice", "Villa Cari", 0);
        assertEquals("caricraft.result.town_mayor_only", commerce.withdraw(party, f.bob, 1, false, 12).key());
        long limit = commerce.withdrawLimit(1, false);
        assertTrue(commerce.withdraw(party, f.alice, 1, false, 12).success());
        assertEquals(limit, f.balance(f.alice));
        assertEquals("caricraft.result.town_withdraw_limit", commerce.withdraw(party, f.alice, 1, false, 12).key());
        assertEquals(2 * limit, commerce.withdrawLimit(1, true), "el doble con banquero");
        assertTrue(commerce.withdraw(party, f.alice, 1, false, 13).success(), "al día siguiente, más");
    }

    @Test
    void blackMarketSellsEachRarityOnceAndIsCheaperAfterAFlawlessRaid() {
        TestFixture f = village();
        Party party = f.state.partyOf(f.alice);
        f.give(f.alice, 2000);
        var town = party.company().town();
        TownMarket.BlackOffer totem = new TownMarket.BlackOffer("totem", "minecraft:totem_of_undying", 1, 400, "", false);
        TownMarket.BlackOffer[] bought = new TownMarket.BlackOffer[1];
        assertEquals("caricraft.result.black_closed", f.core.commerce().buyBlack(party, 0, 0, bought).key());
        CommerceService.openBlack(town, List.of(totem), true, 24_000);
        assertTrue(CommerceService.blackOpen(town, 100));
        assertFalse(CommerceService.blackOpen(town, 24_000));
        assertEquals(340, CommerceService.blackPrice(totem, true));
        assertTrue(f.core.commerce().buyBlack(party, 0, 100, bought).success());
        assertEquals(2000 - 340, f.balance(f.alice));
        assertEquals("caricraft.result.black_sold", f.core.commerce().buyBlack(party, 0, 100, bought).key());
        assertNotEquals(totem, town.market.black().get(0));
    }

    @Test
    void wagesAreOffByDefaultAndOnlyCountFromTheirLevel() {
        TestFixture f = village();
        Party party = f.state.partyOf(f.alice);
        f.give(f.alice, 2000);
        ActionResult[] hired = new ActionResult[1];
        Companion farmer = f.core.company().hire(party, new Random(1), hired);
        CompanyService.addHearts(farmer, 20);
        f.core.company().setProfession(party, farmer.id(), Profession.FARMER);
        f.core.town().inaugurate(party, f.alice, "Alice", "Villa Cari", 0);
        f.core.town().payday(party, 1, 0);
        com.chicoestudioso.caricraft.core.company.TownService.recordWork(farmer, 1, 30);
        assertEquals(0, f.core.town().payday(party, 2, 0).wages(), "apagados por defecto");
        f.config.company.wages = true;
        com.chicoestudioso.caricraft.core.company.TownService.recordWork(farmer, 2, 30);
        assertEquals(0, f.core.town().payday(party, 3, 0).wages(), "una aldea de nivel 1 aún no paga");
        f.config.company.wagesMinLevel = 1;
        com.chicoestudioso.caricraft.core.company.TownService.recordWork(farmer, 3, 30);
        assertEquals(8, f.core.town().payday(party, 4, 0).wages());
    }
}
