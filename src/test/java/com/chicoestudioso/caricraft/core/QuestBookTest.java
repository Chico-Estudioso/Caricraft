package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.core.quests.ChapterDef;
import com.chicoestudioso.caricraft.core.quests.QuestBook;
import com.chicoestudioso.caricraft.core.quests.QuestBookFingerprint;
import com.chicoestudioso.caricraft.core.quests.QuestBookWriter;
import com.chicoestudioso.caricraft.core.quests.QuestDef;
import com.chicoestudioso.caricraft.core.quests.QuestIds;
import com.chicoestudioso.caricraft.core.quests.QuestReward;
import com.chicoestudioso.caricraft.core.quests.QuestRewardService;
import com.chicoestudioso.caricraft.core.quests.QuestStats;
import com.chicoestudioso.caricraft.core.quests.QuestTask;
import com.chicoestudioso.caricraft.core.quests.QuestText;
import com.chicoestudioso.caricraft.core.quests.Snbt;
import com.chicoestudioso.caricraft.core.quests.SnbtReader;
import com.chicoestudioso.caricraft.core.quests.content.CaricraftQuestBook;
import com.chicoestudioso.caricraft.core.shop.AppCatalog;
import com.chicoestudioso.caricraft.server.StateCodec;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Libro de FTB Quests: contenido válido, formato SNBT, ids estables, estadísticas y premios en Carins. */
class QuestBookTest {
    private static final QuestBook BOOK = CaricraftQuestBook.build();
    private static final Map<String, String> FILES = QuestBookWriter.write(BOOK);

    @Test
    void theBookIsHugeAndValid() {
        assertEquals(List.of(), BOOK.validate());
        assertTrue(BOOK.allQuests().size() >= 1000, "misiones: " + BOOK.allQuests().size());
        assertTrue(BOOK.chapters().size() >= 60, "capítulos: " + BOOK.chapters().size());
        Set<String> groups = new HashSet<>();
        BOOK.chapters().forEach(chapter -> groups.add(chapter.group()));
        assertEquals(Set.of("iniciacion", "inicio", "liga", "coleccion", "combate", "vida_pokemon", "desafio", "cariphone", "duo",
                "cobblecentro", "compania", "caritech", "aventura", "mundo", "hogar"), groups);
        // Iniciación tiene un único capítulo, la Guía de Cobbleverse, y es el primero del libro; los demás grupos tienen varios.
        assertEquals(List.of("guia_cobbleverse"), BOOK.chapters().stream().filter(chapter -> chapter.group().equals("iniciacion"))
                .map(ChapterDef::key).toList());
        assertEquals("guia_cobbleverse", BOOK.chapters().get(0).key());
        for (String group : groups) {
            if (!group.equals("iniciacion")) {
                assertTrue(BOOK.chapters().stream().filter(chapter -> group.equals(chapter.group())).count() >= 2, group);
            }
        }
    }

    @Test
    void version9AddsCaritech4CasinoAndCommunalChest() {
        assertEquals(9, BOOK.version());
        Set<String> keys = new HashSet<>();
        BOOK.chapters().forEach(chapter -> keys.add(chapter.key()));
        assertTrue(keys.containsAll(Set.of("aldea", "vecinos", "defensa_comercio", "energia", "maquinas", "taller", "paneles_liga")), keys.toString());
        // v9: Gigaconstructor y armaduras (Caritech), casino y banco con cofre comunitario (Compañía).
        assertTrue(keys.containsAll(Set.of("gigaconstructor", "casino", "banco_cofre")), keys.toString());
        assertEquals("caritech", BOOK.chapters().stream().filter(c -> c.key().equals("gigaconstructor")).findFirst().orElseThrow().group());
        assertEquals("compania", BOOK.chapters().stream().filter(c -> c.key().equals("casino")).findFirst().orElseThrow().group());
        assertFalse(keys.contains("oritech"), "sin Oritech no se escribe su capítulo");
        // Ninguna misión del libro sin Oritech pide objetos de Oritech.
        assertFalse(FILES.values().stream().anyMatch(content -> content.contains("oritech:")));
    }

    @Test
    void oritechChapterOnlyWhenOritechIsInstalled() {
        QuestBook withOritech = CaricraftQuestBook.build(true);
        assertEquals(List.of(), withOritech.validate());
        List<ChapterDef> oritech = withOritech.chapters().stream().filter(chapter -> chapter.key().equals("oritech")).toList();
        assertEquals(1, oritech.size());
        assertEquals("caritech", oritech.get(0).group());
        assertTrue(oritech.get(0).quests().size() >= 10);
        assertEquals(BOOK.allQuests().size() + oritech.get(0).quests().size(), withOritech.allQuests().size());
        // El resto del libro es igual: mismos ids para las mismas misiones (el progreso no se pierde al instalar Oritech).
        Set<String> ids = new HashSet<>();
        withOritech.allQuests().forEach(quest -> ids.add(quest.id()));
        BOOK.allQuests().forEach(quest -> assertTrue(ids.contains(quest.id()), quest.key()));
    }

    @Test
    void newStatTasksUseRealStats() {
        Set<String> stats = new HashSet<>();
        QuestStats.all().forEach(stat -> stats.add(stat.id()));
        for (String key : List.of("village_founded", "town_inaugurated", "villagers", "best_hearts", "marriages", "village_children",
                "buildings", "sieges_won", "goods_bought", "buyer_carins", "black_market", "enchant_infusions", "disenchants",
                "mech_infusions", "challenge_passes", "banner_pulls", "banner_featured", "league_wins", "league_podiums",
                "league_promotions", "gigaconstructor", "mech_armor_infusions", "bank_built", "casino_built", "club_trainers",
                "club_trainings", "club_bets_won", "communal_items", "offline_items")) {
            assertTrue(stats.contains(QuestStats.id(key)), key);
        }
        Party party = new Party(java.util.UUID.randomUUID(), 0L);
        assertEquals("enchant_infusions", com.chicoestudioso.caricraft.core.quests.ActionStats.count(party,
                com.chicoestudioso.caricraft.core.ActionResult.ok("workshop_infused", "x", "y", 3)));
        assertEquals(1, party.stat("enchant_infusions"));
        assertEquals(null, com.chicoestudioso.caricraft.core.quests.ActionStats.count(party,
                com.chicoestudioso.caricraft.core.ActionResult.fail("workshop_need_lapis", 3)));
        assertEquals(null, com.chicoestudioso.caricraft.core.quests.ActionStats.count(party,
                com.chicoestudioso.caricraft.core.ActionResult.ok("market_bought")));
        assertEquals(1, party.stat("enchant_infusions"));
    }

    @Test
    void writesEveryFileFtbQuestsExpects() {
        assertTrue(FILES.containsKey("data.snbt"));
        assertTrue(FILES.containsKey("chapter_groups.snbt"));
        assertTrue(FILES.containsKey("lang/es_es.snbt"));
        assertTrue(FILES.containsKey("lang/en_us.snbt"));
        for (ChapterDef chapter : BOOK.chapters()) {
            String file = FILES.get("chapters/" + chapter.key() + ".snbt");
            assertTrue(file != null && file.contains("filename: \"" + chapter.key() + "\""), chapter.key());
        }
        assertTrue(FILES.get("data.snbt").contains("version: 13"));
        assertTrue(FILES.get("data.snbt").contains("fallback_locale: \"en_us\""));
        FILES.forEach((name, content) -> assertBalanced(name, content));
    }

    @Test
    void everyQuestIsTranslatedInBothLanguages() {
        for (String locale : QuestBookWriter.LOCALES) {
            String lang = FILES.get("lang/" + locale + ".snbt");
            assertTrue(lang.contains("file.0000000000000001.title"));
            for (QuestDef quest : BOOK.allQuests()) {
                assertTrue(lang.contains("quest." + quest.id() + ".title: "), locale + " " + quest.key());
                assertFalse(quest.title().get(locale).isBlank(), quest.key());
            }
        }
        assertTrue(FILES.get("lang/es_es.snbt").contains("\"Liga Kanto\""));
        assertTrue(FILES.get("lang/en_us.snbt").contains("\"Kanto League\""));
    }

    @Test
    void idsAreStableAndUnique() {
        assertEquals(QuestIds.hex("bienvenida/hola"), QuestIds.hex("bienvenida/hola"));
        assertEquals(16, QuestIds.hex("x").length());
        assertTrue(QuestIds.id("cualquier/cosa") > 1);
        // Ids fijos: si cambian, se pierde el progreso guardado de los jugadores.
        // La guía va primero (grupo Iniciación) y conserva sus ids al cambiar de grupo.
        assertEquals(BOOK.allQuests().get(0).id(), QuestIds.hex("guia_cobbleverse/que_es"));
        assertEquals(1, BOOK.allQuests().stream().filter(q -> q.id().equals(QuestIds.hex("bienvenida/hola"))).count());
        Set<String> ids = new HashSet<>();
        Matcher matcher = Pattern.compile("\\bid: \"([0-9A-F]{16})\"").matcher(String.join("\n", FILES.values()));
        int count = 0;
        while (matcher.find()) {
            count++;
            assertTrue(ids.add(matcher.group(1)), "id repetido " + matcher.group(1));
        }
        assertTrue(count > BOOK.allQuests().size());
    }

    @Test
    void carinsRewardsUseTheCaricraftCommandWithValidKeys() {
        long total = 0;
        for (QuestDef quest : BOOK.allQuests()) {
            for (QuestReward reward : quest.rewards()) {
                if (reward.isCarins()) {
                    assertTrue(QuestRewardService.validKey(QuestReward.rewardKey(quest.key())), quest.key());
                    assertTrue(reward.carins() <= QuestRewardService.MAX_PER_QUEST, quest.key());
                    total += reward.carins();
                }
            }
        }
        assertTrue(total > 50_000, "Carins totales: " + total);
        String kanto = FILES.get("chapters/kanto.snbt");
        assertTrue(kanto.contains("command: \"/caricraft misiones premio {p} kanto.trofeo 1000\""), kanto);
        assertTrue(kanto.contains("permission_level: 2"));
        assertTrue(kanto.contains("item: { count: 1, id: \"cobbleversebadges:kanto_boulder_badge\" }"));
    }

    @Test
    void tasksOnlyUseKnownStatsAndFullCobblemonTasks() {
        Set<String> known = new HashSet<>();
        QuestStats.all().forEach(stat -> known.add(stat.id()));
        for (QuestDef quest : BOOK.allQuests()) {
            for (QuestTask task : quest.tasks()) {
                if (task.type().equals("stat")) {
                    String stat = (String) task.data().get("stat");
                    assertTrue(known.contains(stat) || stat.startsWith("minecraft:"), quest.key() + " " + stat);
                }
                if (task.type().equals(QuestTask.COBBLEMON_TYPE)) {
                    // Sin time_max, Cobblemon Quests lo leería como 0 y la tarea no avanzaría nunca.
                    assertTrue((Long) task.data().get("time_max") > (Long) task.data().get("time_min"), quest.key());
                    assertTrue(((Long) task.data().get("amount")) >= 1);
                    assertFalse(((String) task.data().get("action")).isBlank());
                }
            }
        }
        String types = FILES.get("chapters/tipos.snbt");
        assertTrue(types.contains("type: \"cobblemon_tasks:cobblemon_task\""));
        assertTrue(types.contains("pokemon_type: \"fire\""));
        assertTrue(types.contains("amount: 10L"));
    }

    @Test
    void snbtMatchesTheFtbStyle() {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", "minecraft:diamond");
        item.put("count", 1);
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("x", 1.5);
        root.put("amount", 3L);
        root.put("item", item);
        root.put("name", "dice \"hola\"");
        root.put("list", List.of("A", "B"));
        root.put("empty", List.of());
        root.put("minecraft:custom_data", true);
        assertEquals("""
                {
                \tamount: 3L
                \tempty: [ ]
                \titem: { count: 1, id: "minecraft:diamond" }
                \tlist: ["A", "B"]
                \t"minecraft:custom_data": true
                \tname: "dice \\"hola\\""
                \tx: 1.5d
                }
                """, Snbt.write(root));
    }

    @Test
    void readerParsesFtbFilesAndOurOwn() {
        Object reference = SnbtReader.read("""
                {
                	default_quest_shape: "rsquare"
                	icon: {
                		id: "minecraft:compass"
                	}
                	quests: [{
                		id: "2D639FCBDFDA2337"
                		tasks: [{
                			item: { components: { "minecraft:custom_data": { owner: [I; 712080527, -1137846757 ] } }, count: 1, id: "caricraft:cariphone" }
                			type: "item"
                		}]
                		x: 0.0d
                		y: 2.0d
                	}]
                	list: ['a', "b\\"c"]
                	flag: 1b
                	ok: true
                }
                """);
        Map<?, ?> root = (Map<?, ?>) reference;
        assertEquals("rsquare", root.get("default_quest_shape"));
        assertEquals(List.of("a", "b\"c"), root.get("list"));
        assertEquals(Boolean.TRUE, root.get("ok"));
        Map<?, ?> quest = (Map<?, ?>) ((List<?>) root.get("quests")).get(0);
        assertEquals(0, new java.math.BigDecimal("2.0").compareTo((java.math.BigDecimal) quest.get("y")));
        FILES.forEach((name, content) -> SnbtReader.read(content));
        assertThrows(IllegalArgumentException.class, () -> SnbtReader.read("{ a: 1"));
    }

    @Test
    void fingerprintIgnoresHowFtbRewritesTheBookButNotEdits() {
        String fingerprint = QuestBookFingerprint.of(FILES);
        assertEquals(fingerprint, QuestBookFingerprint.of(QuestBookWriter.write(CaricraftQuestBook.build())));
        // Así reescribe FTB Quests 2101.1.39 un capítulo al guardar (visto en la QA).
        Map<String, String> rewritten = new LinkedHashMap<>(FILES);
        String kanto = rewritten.get("chapters/kanto.snbt");
        String ftbStyle = kanto
                .replace("order_index: 1", "order_index: 0")
                .replace("icon: { id: \"cobbleversebadges:kanto_league_trophy\" }",
                        "icon: {\n\t\tcomponents: {\n\t\t\t\"ftbquests:missing_item\": \"cobbleversebadges:kanto_league_trophy\"\n\t\t}\n\t\tid: \"ftbquests:missing_item\"\n\t}")
                .replace("item: { count: 3, id: \"cobblemon:exp_candy_s\" }", "count: 3\n\t\t\t\t\titem: {\n\t\t\t\t\t\tcount: 1\n\t\t\t\t\t\tid: \"cobblemon:exp_candy_s\"\n\t\t\t\t\t}")
                .replace("silent: true", "silent: 1b");
        assertFalse(ftbStyle.equals(kanto));
        rewritten.put("chapters/kanto.snbt", ftbStyle);
        // Recompensa de un mod ausente: FTB solo guarda el id y la cantidad se pierde.
        String types = rewritten.get("chapters/tipos.snbt");
        String missing = types.replace("item: { count: 3, id: \"mega_showdown:fire_tera_shard\" }",
                "item: { components: { \"ftbquests:missing_item\": \"3x mega_showdown:fire_tera_shard\" }, count: 1, id: \"ftbquests:missing_item\" }");
        assertFalse(missing.equals(types));
        rewritten.put("chapters/tipos.snbt", missing);
        assertEquals(fingerprint, QuestBookFingerprint.of(rewritten));

        Map<String, String> edited = new LinkedHashMap<>(FILES);
        edited.put("lang/es_es.snbt", edited.get("lang/es_es.snbt").replace("\"Liga Kanto\"", "\"Liga de Kanto\""));
        assertFalse(fingerprint.equals(QuestBookFingerprint.of(edited)));
        Map<String, String> added = new LinkedHashMap<>(FILES);
        added.put("chapters/nuevo.snbt", "{ filename: \"nuevo\" }");
        assertFalse(fingerprint.equals(QuestBookFingerprint.of(added)));
    }

    @Test
    void invalidBooksAreRejected() {
        QuestBook book = new QuestBook(QuestText.of("a", "b"), 1);
        ChapterDef chapter = book.chapter("prueba", null, "minecraft:stone", "Prueba", "Test");
        QuestDef a = chapter.quest("a").at(0, 0).title("A", "A").task(QuestTask.checkmark());
        QuestDef b = chapter.quest("b").at(0, 0).title("B", "B").task(QuestTask.checkmark()).after(a);
        a.after(b);
        List<String> errors = book.validate();
        assertTrue(errors.stream().anyMatch(e -> e.contains("ciclo")), errors.toString());
        assertTrue(errors.stream().anyMatch(e -> e.contains("misma casilla")), errors.toString());
        assertThrows(IllegalStateException.class, () -> QuestBookWriter.write(book));
        assertThrows(IllegalArgumentException.class, () -> chapter.quest("Mal/Clave"));
    }

    @Test
    void questRewardsPayOncePerDuoEvenAfterLinking() {
        TestFixture f = TestFixture.withMissions(List.of());
        QuestRewardService rewards = f.core.questRewards();
        Party alice = f.state.partyOf(f.alice);
        assertEquals(QuestRewardService.Outcome.PAID, rewards.claim(alice, "kanto.trofeo", 1000).outcome());
        assertEquals(1000, f.balance(f.alice));
        assertEquals(QuestRewardService.Outcome.ALREADY_CLAIMED, rewards.claim(alice, "kanto.trofeo", 1000).outcome());
        assertEquals(QuestRewardService.Outcome.INVALID, rewards.claim(alice, "sin-punto", 10).outcome());
        assertEquals(QuestRewardService.Outcome.INVALID, rewards.claim(alice, "a.b", QuestRewardService.MAX_PER_QUEST + 1).outcome());

        Party duo = f.formDuo();
        assertTrue(duo.questRewards().contains("kanto.trofeo"));
        // Bob completa la misma misión: el monedero compartido no cobra dos veces.
        assertEquals(QuestRewardService.Outcome.ALREADY_CLAIMED, rewards.claim(f.state.partyOf(f.bob), "kanto.trofeo", 1000).outcome());
        assertEquals(QuestRewardService.Outcome.PAID, rewards.claim(f.state.partyOf(f.bob), "johto.trofeo", 1500).outcome());

        CaricraftState loaded = StateCodec.read(StateCodec.write(f.state));
        assertEquals(Set.of("kanto.trofeo", "johto.trofeo"), loaded.partyOf(f.alice).questRewards());
    }

    @Test
    void rewardMultiplierComesFromTheConfig() {
        TestFixture f = new TestFixture();
        f.config.quests.rewardMultiplier = 0.5;
        f.core = new CaricraftCore(f.state, f.config, TestFixture.defaultCatalog(true), f.clock);
        f.core.onPlayerJoin(f.alice, "Alice");
        QuestRewardService.Claim claim = f.core.questRewards().claim(f.state.partyOf(f.alice), "tipos.fire", 60);
        assertEquals(30, claim.amount());
        assertEquals(30, f.balance(f.alice));
    }

    @Test
    void statsMirrorTheDuoProgress() {
        TestFixture f = TestFixture.withMissions(List.of());
        f.give(f.alice, 5_000);
        assertTrue(f.core.shop().buy(f.state, f.alice, AppCatalog.CHRONICLES).success());
        Party party = f.formDuo();
        party.incrementStat("missions_claimed", 7);
        Map<String, Integer> values = QuestStats.values(party, f.core.challenge()::level);
        assertEquals(1, values.get("caricraft:duo_linked"));
        assertEquals(1, values.get("caricraft:apps_owned"));
        assertEquals(7, values.get("caricraft:missions_claimed"));
        assertEquals((int) party.wallet().balance(), values.get("caricraft:carins"));
        assertEquals(1, values.get("caricraft:challenge_level"));
        assertEquals(QuestStats.all().size(), values.size());
    }

    /** Llaves y corchetes equilibrados fuera de las cadenas. */
    private static void assertBalanced(String name, String content) {
        int depth = 0;
        boolean inString = false;
        for (int i = 0; i < content.length(); i++) {
            char c = content.charAt(i);
            if (inString) {
                if (c == '\\') {
                    i++;
                } else if (c == '"') {
                    inString = false;
                }
            } else if (c == '"') {
                inString = true;
            } else if (c == '{' || c == '[') {
                depth++;
            } else if (c == '}' || c == ']') {
                depth--;
                assertTrue(depth >= 0, name);
            }
        }
        assertFalse(inString, name);
        assertEquals(0, depth, name);
    }
}
