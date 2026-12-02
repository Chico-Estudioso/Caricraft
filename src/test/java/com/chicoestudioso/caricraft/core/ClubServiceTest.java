package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.club.ClubBattle;
import com.chicoestudioso.caricraft.core.club.ClubMatch;
import com.chicoestudioso.caricraft.core.club.ClubMon;
import com.chicoestudioso.caricraft.core.club.ClubMove;
import com.chicoestudioso.caricraft.core.club.ClubService;
import com.chicoestudioso.caricraft.core.club.ClubTrainer;
import com.chicoestudioso.caricraft.core.club.TypeChart;
import com.chicoestudioso.caricraft.core.company.Companion;
import com.chicoestudioso.caricraft.core.party.Party;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Club de entrenadores del casino: tabla de tipos, combates, cuotas, apuntarse, recomendar, entrenar y apostar. */
class ClubServiceTest {
    private static final ClubMove EMBER = new ClubMove("ember", "fire", 40, true, 100);
    private static final ClubMove WATER_GUN = new ClubMove("water_gun", "water", 40, true, 100);
    private static final ClubMove VINE_WHIP = new ClubMove("vine_whip", "grass", 45, false, 100);
    private static final ClubMove TACKLE = new ClubMove("tackle", "normal", 40, false, 100);
    private static final ClubMove THUNDER_SHOCK = new ClubMove("thunder_shock", "electric", 40, true, 100);

    /** Especies de mentira con datos de los juegos. */
    static final ClubService.Dex DEX = new ClubService.Dex() {
        private final Map<String, Object[]> data = Map.of(
                "charmander", new Object[]{List.of("fire"), new int[]{39, 52, 43, 60, 50, 65}, List.of(EMBER, TACKLE)},
                "squirtle", new Object[]{List.of("water"), new int[]{44, 48, 65, 50, 64, 43}, List.of(WATER_GUN, TACKLE)},
                "bulbasaur", new Object[]{List.of("grass", "poison"), new int[]{45, 49, 49, 65, 65, 45}, List.of(VINE_WHIP, TACKLE)},
                "pikachu", new Object[]{List.of("electric"), new int[]{35, 55, 40, 50, 50, 90}, List.of(THUNDER_SHOCK, TACKLE)});

        @Override
        @SuppressWarnings("unchecked")
        public ClubMon mon(String species, int level) {
            Object[] d = data.get(species);
            return d == null ? null : ClubMon.of(species, level, (List<String>) d[0], (int[]) d[1], (List<ClubMove>) d[2]);
        }

        @Override
        public List<String> rivalPool(int level) {
            return List.of("charmander", "squirtle", "bulbasaur", "pikachu");
        }
    };

    @Test
    void typeChart() {
        assertEquals(2, TypeChart.multiplier("fire", List.of("grass")));
        assertEquals(4, TypeChart.multiplier("grass", List.of("water", "ground")));
        assertEquals(0, TypeChart.multiplier("electric", List.of("ground", "flying")));
        assertEquals(0.5, TypeChart.multiplier("water", List.of("grass", "poison")) * 1, 1e-9, "agua contra planta/veneno");
        assertEquals(0, TypeChart.multiplier("fighting", List.of("ghost")));
        assertEquals(1, TypeChart.multiplier("", List.of("ghost")), "Forcejeo no mira tipos");
        assertEquals(18, TypeChart.TYPES.size());
    }

    @Test
    void statsLikeTheGames() {
        ClubMon pika = DEX.mon("pikachu", 50);
        assertEquals(102, pika.hp());
        assertEquals(67, pika.atk());
        assertEquals(102, pika.spe());
        assertEquals(320, pika.bst());
    }

    @Test
    void battlesAreDeterministicAndTypesMatter() {
        List<ClubMon> water = List.of(DEX.mon("squirtle", 30));
        List<ClubMon> fire = List.of(DEX.mon("charmander", 30));
        ClubBattle.Result a = ClubBattle.fight(water, fire, 42);
        ClubBattle.Result b = ClubBattle.fight(water, fire, 42);
        assertEquals(a, b, "misma semilla, mismo combate");
        assertEquals(ClubBattle.Kind.SEND, a.events().get(0).kind());
        assertEquals(ClubBattle.Kind.END, a.events().get(a.events().size() - 1).kind());
        assertTrue(a.events().stream().anyMatch(e -> e.kind() == ClubBattle.Kind.FAINT));
        int waterWins = 0;
        for (int seed = 0; seed < 200; seed++) {
            waterWins += ClubBattle.fight(water, fire, seed).winner() == 0 ? 1 : 0;
        }
        assertTrue(waterWins > 170, "el agua gana casi siempre al fuego: " + waterWins);
        // Mucho más nivel gana siempre, aunque el tipo vaya en contra.
        List<ClubMon> strongFire = List.of(DEX.mon("charmander", 60));
        for (int seed = 0; seed < 50; seed++) {
            assertEquals(1, ClubBattle.fight(List.of(DEX.mon("squirtle", 10)), strongFire, seed).winner());
        }
        // Equipos de tres: salen uno tras otro.
        ClubBattle.Result team = ClubBattle.fight(List.of(DEX.mon("pikachu", 20), DEX.mon("bulbasaur", 20), DEX.mon("squirtle", 20)),
                List.of(DEX.mon("charmander", 20), DEX.mon("squirtle", 20)), 7);
        assertTrue(team.events().stream().filter(e -> e.kind() == ClubBattle.Kind.SEND).count() >= 3);
    }

    @Test
    void houseOddsIgnoreTypesAndKeepAnEdge() {
        int[] even = ClubService.odds(List.of(DEX.mon("squirtle", 30)), List.of(DEX.mon("squirtle", 30)), 0.05);
        assertEquals(190, even[0]);
        assertEquals(190, even[1]);
        int[] uneven = ClubService.odds(List.of(DEX.mon("squirtle", 40)), List.of(DEX.mon("squirtle", 20)), 0.05);
        assertTrue(uneven[0] < 150 && uneven[1] > 300, "el favorito paga poco y el otro mucho");
        int[] clamp = ClubService.odds(List.of(DEX.mon("squirtle", 100)), List.of(DEX.mon("squirtle", 1)), 0.05);
        assertEquals(105, clamp[0]);
        assertTrue(clamp[1] <= 1000);
    }

    private static TestFixture fixture() {
        TestFixture f = TestFixture.withMissions(List.of());
        f.core.company().foundVillage(f.state.partyOf(f.alice), "Villa Cari", "minecraft:overworld", 0, 64, 0, 0);
        f.give(f.alice, 10_000);
        return f;
    }

    private static Companion hire(TestFixture f, Party party, int seed) {
        ActionResult[] result = new ActionResult[1];
        Companion c = f.core.company().hire(party, new Random(seed), result);
        assertTrue(result[0].success(), result[0].key());
        return c;
    }

    @Test
    void enrollRecommendAndTrain() {
        TestFixture f = fixture();
        Party party = f.state.partyOf(f.alice);
        Companion lola = hire(f, party, 1);
        ClubService club = f.core.club();
        assertTrue(club.enroll(party.company(), lola.id()).success());
        assertFalse(club.enroll(party.company(), lola.id()).success(), "no dos veces");
        ClubTrainer t = party.company().club().trainer(lola.id());
        assertEquals(f.core.config().club.startLevel, t.level());
        Set<String> caught = Set.of("squirtle", "pikachu");
        assertEquals("caricraft.result.club_unknown_species", club.recommend(party.company(), lola.id(), 0, "charmander", caught, DEX).key(),
                "solo especies que el dúo ha capturado");
        assertTrue(club.recommend(party.company(), lola.id(), 0, "squirtle", caught, DEX).success());
        assertEquals("caricraft.result.club_team_repeated", club.recommend(party.company(), lola.id(), 1, "squirtle", caught, DEX).key());
        assertTrue(club.recommend(party.company(), lola.id(), 1, "pikachu", caught, DEX).success());
        assertEquals(List.of("squirtle", "pikachu"), t.team());
        assertTrue(club.recommend(party.company(), lola.id(), 0, "", caught, DEX).success());
        assertEquals(List.of("pikachu"), t.team());
        long before = party.wallet().balance();
        long cost = club.trainCost(t);
        ActionResult trained = club.train(party, lola.id(), 5);
        assertTrue(trained.success(), trained.key());
        assertEquals(before - cost, party.wallet().balance());
        assertEquals(f.core.config().club.startLevel + f.core.config().club.trainLevels, t.level());
        assertEquals("caricraft.result.club_trained_today", club.train(party, lola.id(), 5).key(), "una vez al día");
        assertTrue(club.train(party, lola.id(), 6).success());
        assertTrue(club.leave(party.company(), lola.id()).success());
        assertEquals(0, party.company().club().trainers().size());
    }

    @Test
    void cardBetsAndPayouts() {
        TestFixture f = fixture();
        Party party = f.state.partyOf(f.alice);
        ClubService club = f.core.club();
        Companion a = hire(f, party, 1);
        Companion b = hire(f, party, 2);
        Companion c = hire(f, party, 3);
        for (Companion x : List.of(a, b, c)) {
            assertTrue(club.enroll(party.company(), x.id()).success());
        }
        Set<String> caught = Set.of("squirtle", "pikachu", "bulbasaur");
        club.recommend(party.company(), a.id(), 0, "squirtle", caught, DEX);
        club.recommend(party.company(), b.id(), 0, "pikachu", caught, DEX);
        // c no tiene equipo: no sale en la cartelera.
        club.refreshCard(party.company(), 10, DEX, new Random(5));
        List<ClubMatch> card = party.company().club().card();
        assertEquals(2, card.size());
        assertTrue(card.stream().noneMatch(m -> m.trainer().equals(c.id())));
        assertTrue(card.stream().allMatch(m -> m.oddsHome() >= 105 && m.oddsAway() >= 105));
        club.refreshCard(party.company(), 10, DEX, new Random(99));
        assertEquals(card, party.company().club().card(), "el mismo día no cambia");
        // c recibe su primer Pokémon: se le añade un combate hoy mismo, sin tocar los otros.
        club.recommend(party.company(), c.id(), 0, "bulbasaur", caught, DEX);
        club.refreshCard(party.company(), 10, DEX, new Random(7));
        assertEquals(3, party.company().club().card().size());
        assertEquals(c.id(), party.company().club().card().get(2).trainer());
        // Cambiar el equipo antes de jugar: el combate pasa a usar el equipo nuevo con cuotas nuevas, y con la cuota vieja no
        // se puede apostar (así no se aprovecha una cuota alta calculada con un equipo flojo).
        ClubMatch oldA = party.company().club().card().stream().filter(m -> m.trainer().equals(a.id())).findFirst().orElseThrow();
        club.recommend(party.company(), a.id(), 0, "pikachu", caught, DEX);
        club.sync(party.company(), DEX);
        ClubMatch ofA = party.company().club().card().stream().filter(m -> m.trainer().equals(a.id())).findFirst().orElseThrow();
        assertEquals(List.of("pikachu"), ofA.homeTeam());
        assertEquals(oldA.seed(), ofA.seed(), "mismo rival y misma semilla");
        // Con un segundo Pokémon, el rival también lleva dos (siempre los mismos para ese combate).
        club.recommend(party.company(), a.id(), 1, "squirtle", caught, DEX);
        club.sync(party.company(), DEX);
        ClubMatch two = party.company().club().card().stream().filter(m -> m.trainer().equals(a.id())).findFirst().orElseThrow();
        assertEquals(2, two.rivalTeam().size());
        assertEquals(oldA.rivalTeam().get(0), two.rivalTeam().get(0), "el primero sigue siendo el mismo");
        club.sync(party.company(), DEX);
        assertEquals(two, party.company().club().card().stream().filter(m -> m.trainer().equals(a.id())).findFirst().orElseThrow());
        club.recommend(party.company(), a.id(), 1, "", caught, DEX);
        club.sync(party.company(), DEX);
        ofA = party.company().club().card().stream().filter(m -> m.trainer().equals(a.id())).findFirst().orElseThrow();
        assertEquals(1, ofA.rivalTeam().size(), "y si vuelve a uno, el rival también");
        if (oldA.oddsHome() != ofA.oddsHome()) {
            assertEquals("caricraft.result.club_odds_changed", club.play(party, ofA.index(), "home", 100, oldA.oddsHome(), 10, 1, DEX, 9).key());
        }
        // Sin equipo, su combate sale de la cartelera (y los demás se renumeran).
        club.recommend(party.company(), c.id(), 0, "", caught, DEX);
        club.sync(party.company(), DEX);
        assertEquals(2, party.company().club().card().size());
        for (int i = 0; i < party.company().club().card().size(); i++) {
            assertEquals(i, party.company().club().card().get(i).index());
        }

        long before = party.wallet().balance();
        assertEquals("caricraft.result.club_bet_limits", club.play(party, 0, "home", 5, 10, 1, DEX, 1).key(), "por debajo del mínimo");
        assertEquals("caricraft.result.club_bet_limits", club.play(party, 0, "home", 600, 10, 1, DEX, 1).key(), "por encima del máximo");
        ActionResult bet = club.play(party, 0, "home", 600, 10, 2, DEX, 1);
        assertTrue(bet.success(), "con el casino ampliado el tope sube: " + bet.key());
        ClubMatch played = party.company().club().card().get(0);
        assertTrue(played.played());
        long expected = before - 600 + played.payout();
        assertEquals(expected, party.wallet().balance(), "se cobra la apuesta y se paga lo ganado");
        if (played.winner() == 0) {
            assertEquals(600L * played.oddsHome() / 100, played.payout());
        } else {
            assertEquals(0, played.payout());
        }
        assertEquals("caricraft.result.club_match_played", club.play(party, 0, "home", 100, 10, 1, DEX, 2).key(), "no se repite");
        assertNotNull(party.company().club().last());
        assertEquals(played.winner(), party.company().club().last().winner());

        // Verlo sin apostar no toca el saldo.
        long balance = party.wallet().balance();
        assertTrue(club.play(party, 1, "", 0, 10, 1, DEX, 3).success());
        assertEquals(balance, party.wallet().balance());
        assertEquals("caricraft.result.club_card_old", club.play(party, 1, "home", 100, 11, 1, DEX, 4).key(), "cartelera de otro día");
        assertEquals(2, party.company().club().battles());
    }

    @Test
    void winningsSplitStakeAndProfit() {
        TestFixture f = fixture();
        Party party = f.state.partyOf(f.alice);
        ClubService club = f.core.club();
        Companion a = hire(f, party, 1);
        club.enroll(party.company(), a.id());
        club.recommend(party.company(), a.id(), 0, "squirtle", Set.of("squirtle"), DEX);
        // Busca una semilla en la que gane el del club, para comprobar el pago.
        for (int seed = 0; seed < 50; seed++) {
            party.company().club().restore(new java.util.ArrayList<>(party.company().club().trainers()), List.of(), Long.MIN_VALUE, 0, 0, 0);
            club.refreshCard(party.company(), 100 + seed, DEX, new Random(seed));
            ClubMatch m = party.company().club().card().get(0);
            if (ClubBattle.fight(List.of(DEX.mon("squirtle", m.homeLevel())),
                    m.rivalTeam().stream().map(s -> DEX.mon(s, m.rivalLevel())).toList(), m.seed()).winner() != 0) {
                continue;
            }
            ActionResult r = club.play(party, 0, "home", 100, 100 + seed, 1, DEX, seed);
            assertEquals("caricraft.result.club_bet_won", r.key());
            var ledger = party.wallet().ledger();
            List<String> reasons = ledger.stream().limit(3).map(e -> e.reason()).toList();
            assertTrue(reasons.contains("club_bet_refund"), "la apuesta vuelve aparte: " + reasons);
            if (100L * m.oddsHome() / 100 > 100) {
                assertTrue(reasons.contains("club_win"), "y la ganancia aparte: " + reasons);
            }
            return;
        }
        throw new AssertionError("ninguna semilla con victoria local");
    }
}
