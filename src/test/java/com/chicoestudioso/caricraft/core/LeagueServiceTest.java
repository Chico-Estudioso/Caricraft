package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.cobbleverse.LeagueService;
import com.chicoestudioso.caricraft.core.cobbleverse.LeagueService.Tier;
import com.chicoestudioso.caricraft.core.party.PlayerProfile;
import com.chicoestudioso.caricraft.server.StateCodec;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Mini Liga de CobbleCari: acceso, equipo, rotación semanal, puntos, top 4, ascenso del primero y la plantilla del mod. */
class LeagueServiceTest {
    private static List<LeagueService.Trainer> roster() {
        List<LeagueService.Trainer> out = new ArrayList<>();
        for (Tier tier : Tier.values()) {
            for (int i = 0; i < 8; i++) {
                out.add(new LeagueService.Trainer(tier.id() + "_" + i, tier, "c" + i, "Rival " + i));
            }
        }
        return out;
    }

    @Test
    void stagesMustExistAtTheTierMaxLevel() {
        assertTrue(LeagueService.eligible(16, Tier.BRONZE), "Charmeleon (16) vale en Bronce (20)");
        assertFalse(LeagueService.eligible(36, Tier.BRONZE), "Charizard (36) no vale en Bronce");
        assertFalse(LeagueService.eligible(36, Tier.SILVER), "ni en Plata (máximo 35)");
        assertTrue(LeagueService.eligible(36, Tier.GOLD), "sí en Oro (máximo 50)");
    }

    @Test
    void levelsAreScaledDownOnlyWhenAbove() {
        assertEquals(20, LeagueService.battleLevel(54, Tier.BRONZE));
        assertEquals(12, LeagueService.battleLevel(12, Tier.BRONZE), "no se sube a nadie");
        assertEquals(100, LeagueService.battleLevel(100, Tier.CHAMPION));
    }

    @Test
    void accessNeedsLevelCapAndChampionsForTheLastTier() {
        assertEquals("caricraft.result.league_level_cap", LeagueService.locked(Tier.GOLD, 40, true).key());
        assertNull(LeagueService.locked(Tier.GOLD, 50, false));
        assertNull(LeagueService.locked(Tier.GOLD, 0, false), "sin RCT (cap 0) no se bloquea por nivel");
        assertEquals("caricraft.result.league_need_champions", LeagueService.locked(Tier.CHAMPION, 100, false).key());
        assertNull(LeagueService.locked(Tier.CHAMPION, 100, true));
    }

    @Test
    void weeklyTrainersAreStableInAWeekAndChangeBetweenWeeks() {
        List<LeagueService.Trainer> roster = roster();
        List<LeagueService.Trainer> week5 = LeagueService.weekly(roster, Tier.SILVER, 5);
        assertEquals(LeagueService.WEEKLY_TRAINERS, week5.size());
        assertTrue(week5.stream().allMatch(t -> t.tier() == Tier.SILVER));
        assertEquals(week5, LeagueService.weekly(new ArrayList<>(roster.reversed()), Tier.SILVER, 5), "mismo orden pase lo que pase");
        boolean changes = false;
        for (long w = 6; w < 12; w++) {
            changes |= !LeagueService.weekly(roster, Tier.SILVER, w).equals(week5);
        }
        assertTrue(changes, "rota entre semanas");
    }

    @Test
    void firstWinGivesPointsAndRewardRepeatsDoNot() {
        PlayerProfile p = new PlayerProfile(UUID.randomUUID(), "Alex");
        LeagueService.Trainer rival = roster().get(0);
        LeagueService.Reward first = LeagueService.recordResult(p, rival, true, 2, 7);
        assertEquals(LeagueService.winReward(Tier.BRONZE), first);
        assertEquals(LeagueService.WIN_POINTS + 2 * LeagueService.SURVIVOR_POINTS, p.leaguePoints());
        assertTrue(LeagueService.recordResult(p, rival, true, 3, 7).empty(), "la revancha no da premio");
        assertTrue(LeagueService.recordResult(p, roster().get(1), false, 0, 7).empty(), "perder no da nada");
        assertEquals(5, p.leaguePoints());
        // Semana nueva: puntos y vencidos a cero, la categoría se queda.
        p.setLeagueTier("gold");
        LeagueService.rollWeek(p, 8);
        assertEquals(0, p.leaguePoints());
        assertTrue(p.leagueBeaten().isEmpty());
        assertEquals("gold", p.leagueTier());
    }

    @Test
    void everyBattlePaysAPurseWinOrLose() {
        for (Tier tier : Tier.values()) {
            LeagueService.Reward win = LeagueService.battlePurse(tier, true);
            LeagueService.Reward loss = LeagueService.battlePurse(tier, false);
            assertTrue(loss.carins() > 0 && loss.dollars() > 0, "perder también paga en " + tier.id());
            assertTrue(win.carins() > loss.carins() && win.dollars() > loss.dollars(), tier.id());
            // La bolsa es menos que el premio de la primera victoria: lo importante sigue siendo ganar a cada uno.
            assertTrue(win.dollars() < LeagueService.winReward(tier).dollars() && win.carins() < LeagueService.winReward(tier).carins());
        }
        assertEquals(new LeagueService.Reward(5, 500, List.of()), LeagueService.battlePurse(Tier.BRONZE, true));
        assertEquals(new LeagueService.Reward(2, 200, List.of()), LeagueService.battlePurse(Tier.BRONZE, false));
        LeagueService.Reward total = LeagueService.winReward(Tier.BRONZE).plus(LeagueService.battlePurse(Tier.BRONZE, true));
        assertEquals(new LeagueService.Reward(30, 2_500, List.of()), total);
        assertEquals(new LeagueService.Reward(10, 1_000, List.of()), LeagueService.battlePurse(Tier.BRONZE, true).times(2));
        assertEquals(LeagueService.Reward.NONE, LeagueService.battlePurse(Tier.BRONZE, true).times(0).plus(LeagueService.Reward.NONE));
    }

    @Test
    void trainingIsUnrankedForYourTierAndPaysUpToADailyCap() {
        PlayerProfile p = new PlayerProfile(UUID.randomUUID(), "Alex");
        List<LeagueService.Trainer> roster = roster();
        List<LeagueService.Trainer> bronze = LeagueService.trainingRoster(roster, Tier.BRONZE);
        assertEquals(8, bronze.size(), "todos los de la categoría, no solo los de la semana");
        LeagueService.Trainer rival = bronze.get(0);
        LeagueService.Trainer silver = roster.stream().filter(t -> t.tier() == Tier.SILVER).findFirst().orElseThrow();
        assertTrue(LeagueService.canTrain(p, rival, 20, false).success());
        assertEquals("caricraft.result.league_training_other_tier", LeagueService.canTrain(p, silver, 40, false).key());
        assertEquals("caricraft.result.league_level_cap", LeagueService.canTrain(p, rival, 15, false).key());
        assertEquals("caricraft.result.league_unknown", LeagueService.canTrain(p, null, 20, false).key());
        long day = 40;
        assertEquals(LeagueService.trainingPurse(Tier.BRONZE, true), LeagueService.recordTraining(p, rival, true, false, day, 3));
        assertEquals(new LeagueService.Reward(0, 100, List.of()), LeagueService.recordTraining(p, rival, false, false, day, 3));
        assertTrue(LeagueService.recordTraining(p, rival, true, true, day, 3).empty(), "cortado a la fuerza: ni paga ni gasta");
        assertEquals(1, LeagueService.trainingPaidLeft(p, day, 3));
        assertFalse(LeagueService.recordTraining(p, rival, true, false, day, 3).empty());
        assertTrue(LeagueService.recordTraining(p, rival, true, false, day, 3).empty(), "agotados los pagados, es práctica");
        // Nada de esto toca la clasificación ni los combates de liga del día.
        assertEquals(0, p.leaguePoints());
        assertEquals(0, LeagueService.battlesToday(p, day));
        assertEquals(3, LeagueService.trainingPaidLeft(p, day + 1, 3), "al día siguiente vuelve a pagar");
    }

    @Test
    void challengeChecksWeekTierCapAndDailyLimit() {
        PlayerProfile p = new PlayerProfile(UUID.randomUUID(), "Alex");
        List<LeagueService.Trainer> roster = roster();
        List<LeagueService.Trainer> week = LeagueService.weekly(roster, Tier.BRONZE, 3);
        LeagueService.Trainer rival = week.get(0);
        assertTrue(LeagueService.canChallenge(p, rival, week, 20, 3, 20, false).success());
        LeagueService.Trainer silver = roster.stream().filter(t -> t.tier() == Tier.SILVER).findFirst().orElseThrow();
        assertEquals("caricraft.result.league_not_this_week", LeagueService.canChallenge(p, silver, week, 20, 3, 20, false).key());
        assertEquals("caricraft.result.league_level_cap", LeagueService.canChallenge(p, rival, week, 20, 3, 15, false).key());
        for (int i = 0; i < LeagueService.DAILY_BATTLES; i++) {
            LeagueService.recordBattle(p, 20);
        }
        assertEquals("caricraft.result.league_daily_limit", LeagueService.canChallenge(p, rival, week, 20, 3, 20, false).key());
        assertTrue(LeagueService.canChallenge(p, rival, week, 21, 3, 20, false).success(), "al día siguiente vuelve a poder");
    }

    @Test
    void topFourGetRewardsThatGrowWithTheTier() {
        for (Tier tier : Tier.values()) {
            for (int pos = 1; pos <= LeagueService.PRIZED_PLACES; pos++) {
                LeagueService.Reward r = LeagueService.podiumReward(tier, pos);
                assertFalse(r.empty(), tier + " " + pos);
                if (pos > 1) {
                    assertTrue(r.carins() < LeagueService.podiumReward(tier, pos - 1).carins(), "mejor puesto, más premio");
                }
                if (tier != Tier.BRONZE) {
                    Tier lower = Tier.values()[tier.ordinal() - 1];
                    assertTrue(r.carins() > LeagueService.podiumReward(lower, pos).carins(), "categoría más alta, más premio");
                    assertTrue(r.dollars() > LeagueService.podiumReward(lower, pos).dollars());
                }
            }
            assertTrue(LeagueService.podiumReward(tier, 5).empty(), "del 5.º en adelante, nada");
        }
    }

    @Test
    void onlyTheFirstIsPromotedAndRewardsWaitToBeClaimed() {
        Map<UUID, PlayerProfile> profiles = new HashMap<>();
        String[] names = {"Ana", "Bea", "Carla", "Dani", "Eva"};
        int[] points = {12, 15, 7, 9, 3};
        for (int i = 0; i < names.length; i++) {
            PlayerProfile p = new PlayerProfile(UUID.randomUUID(), names[i]);
            p.setLeagueTier("silver");
            p.setLeagueWeek(4);
            p.setLeaguePoints(points[i]);
            profiles.put(p.uuid(), p);
        }
        List<LeagueService.Standing> standings = LeagueService.standings(profiles, Tier.SILVER, 4);
        assertEquals(List.of("Bea", "Ana", "Dani", "Carla", "Eva"), standings.stream().map(LeagueService.Standing::name).toList());
        List<Tier> promoted = new ArrayList<>();
        for (int i = 0; i < standings.size(); i++) {
            PlayerProfile p = profiles.get(UUID.fromString(standings.get(i).player()));
            Tier up = LeagueService.closeWeek(p, i + 1);
            if (up != null) {
                promoted.add(up);
            }
        }
        assertEquals(List.of(Tier.GOLD), promoted, "solo asciende el primero");
        PlayerProfile bea = profiles.values().stream().filter(p -> p.name().equals("Bea")).findFirst().orElseThrow();
        PlayerProfile eva = profiles.values().stream().filter(p -> p.name().equals("Eva")).findFirst().orElseThrow();
        assertEquals("gold", bea.leagueTier());
        assertEquals("silver", eva.leagueTier());
        assertEquals(4L, bea.leagueClosed());
        LeagueService.Reward expected = LeagueService.podiumReward(Tier.SILVER, 1);
        LeagueService.Reward promotion = LeagueService.promotionReward(Tier.GOLD);
        LeagueService.Reward taken = LeagueService.takePending(bea);
        assertEquals(expected.carins() + promotion.carins(), taken.carins());
        assertEquals(expected.dollars() + promotion.dollars(), taken.dollars());
        assertEquals(expected.items(), taken.items());
        assertTrue(LeagueService.takePending(bea).empty(), "no se cobra dos veces");
        assertTrue(LeagueService.takePending(eva).empty(), "el 5.º no se lleva nada");
    }

    @Test
    void championsTierIsTheLastOne() {
        PlayerProfile p = new PlayerProfile(UUID.randomUUID(), "Alex");
        p.setLeagueTier("champion");
        p.setLeagueWeek(9);
        assertNull(LeagueService.closeWeek(p, 1));
        assertEquals("champion", p.leagueTier());
        assertFalse(LeagueService.takePending(p).empty(), "pero el premio del 1.º sí");
    }

    @Test
    void leagueStateSurvivesSaving() {
        PlayerProfile p = new PlayerProfile(UUID.randomUUID(), "Alex");
        p.setLeagueTier("platinum");
        p.setLeagueWeek(12);
        p.setLeaguePoints(14);
        p.leagueBeaten().add("platinum_lia");
        LeagueService.addPending(p, LeagueService.podiumReward(Tier.PLATINUM, 2));
        TestFixture f = TestFixture.withMissions(List.of());
        f.state.profiles().put(p.uuid(), p);
        var copy = StateCodec.read(StateCodec.write(f.state)).profiles().get(p.uuid());
        assertNotNull(copy);
        assertEquals("platinum", copy.leagueTier());
        assertEquals(12, copy.leagueWeek());
        assertEquals(14, copy.leaguePoints());
        assertEquals(Set.of("platinum_lia"), copy.leagueBeaten());
        assertEquals(p.leaguePending(), copy.leaguePending());
        assertEquals(p.leaguePendingDollars(), copy.leaguePendingDollars());
        assertEquals(p.leaguePendingItems(), copy.leaguePendingItems());
    }

    /** La plantilla que trae el mod tiene que cumplir las reglas de la documentación (docs/LEAGUE_TRAINERS.md). */
    @Test
    void bundledTrainersFollowTheFormat() throws Exception {
        JsonObject doc;
        try (Reader reader = new InputStreamReader(Objects.requireNonNull(
                LeagueServiceTest.class.getResourceAsStream("/data/caricraft/league/trainers.json")), StandardCharsets.UTF_8)) {
            doc = JsonParser.parseReader(reader).getAsJsonObject();
        }
        assertTrue(doc.has("_guide"), "la plantilla lleva su guía");
        JsonObject tiers = doc.getAsJsonObject("tiers");
        Set<String> ids = new HashSet<>();
        Map<Tier, Integer> perTier = new HashMap<>();
        for (JsonElement e : doc.getAsJsonArray("trainers")) {
            JsonObject t = e.getAsJsonObject();
            String id = t.get("id").getAsString();
            assertTrue(ids.add(id), "id repetido: " + id);
            Tier tier = Tier.byId(t.get("tier").getAsString());
            assertEquals(tier.id(), t.get("tier").getAsString(), id);
            assertEquals(tier.maxLevel(), tiers.getAsJsonObject(tier.id()).get("maxLevel").getAsInt(), "maxLevel de " + tier.id());
            assertFalse(t.get("name").getAsString().isBlank(), id);
            var team = t.getAsJsonArray("team");
            assertTrue(!team.isEmpty() && team.size() <= 6, id);
            perTier.merge(tier, 1, Integer::sum);
            for (JsonElement m : team) {
                JsonObject mon = m.getAsJsonObject();
                assertFalse(mon.get("species").getAsString().isBlank(), id);
                int level = mon.get("level").getAsInt();
                assertEquals(tier.maxLevel(), level, id + ": los rivales van siempre al máximo de su categoría");
                assertTrue(mon.getAsJsonArray("moveset").size() >= 1 && mon.getAsJsonArray("moveset").size() <= 4, id);
                assertTrue(Set.of("MALE", "FEMALE", "GENDERLESS").contains(mon.get("gender").getAsString()), id);
                int evTotal = 0;
                for (var ev : mon.getAsJsonObject("evs").entrySet()) {
                    assertTrue(ev.getValue().getAsInt() <= 252, id);
                    evTotal += ev.getValue().getAsInt();
                }
                assertTrue(evTotal <= 510, id);
                for (var iv : mon.getAsJsonObject("ivs").entrySet()) {
                    assertTrue(iv.getValue().getAsInt() >= 0 && iv.getValue().getAsInt() <= 31, id);
                }
            }
        }
        for (Tier tier : Tier.values()) {
            assertTrue(perTier.getOrDefault(tier, 0) >= LeagueService.WEEKLY_TRAINERS, "pocos entrenadores en " + tier.id());
        }
        assertNotEquals(0, ids.size());
    }
}
