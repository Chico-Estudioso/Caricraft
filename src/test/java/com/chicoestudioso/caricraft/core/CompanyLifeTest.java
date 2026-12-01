package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.company.Baby;
import com.chicoestudioso.caricraft.core.company.ChatIntent;
import com.chicoestudioso.caricraft.core.company.ChatLog;
import com.chicoestudioso.caricraft.core.company.ChatService;
import com.chicoestudioso.caricraft.core.company.Companion;
import com.chicoestudioso.caricraft.core.company.CompanyService;
import com.chicoestudioso.caricraft.core.company.Interaction;
import com.chicoestudioso.caricraft.core.company.MarriageRequest;
import com.chicoestudioso.caricraft.core.company.Memory;
import com.chicoestudioso.caricraft.core.company.Personality;
import com.chicoestudioso.caricraft.core.company.Profession;
import com.chicoestudioso.caricraft.core.company.TownService;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.core.party.PlayerProfile;
import com.chicoestudioso.caricraft.server.StateCodec;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Caricraft & Compañía 2: interacciones, bodas, bebés, la aldea con su alcalde, impuestos y banco, y CariChat. */
class CompanyLifeTest {
    private static final long MIN = 60_000L;

    private static TestFixture fixture() {
        TestFixture f = TestFixture.withMissions(List.of());
        f.core.company().foundVillage(f.state.partyOf(f.alice), "Villa Cari", "minecraft:overworld", 0, 64, 0, 0);
        f.give(f.alice, 10_000);
        return f;
    }

    private static Companion hire(TestFixture f, long seed) {
        ActionResult[] result = new ActionResult[1];
        Companion c = f.core.company().hire(f.state.partyOf(f.alice), new Random(seed), result);
        assertTrue(result[0].success(), result[0].key());
        return c;
    }

    private static void setHearts(Companion c, int hearts) {
        CompanyService.addHearts(c, hearts - c.hearts());
    }

    private static PlayerProfile profile(TestFixture f, java.util.UUID player) {
        return f.state.profiles().get(player);
    }

    // ------------------------------------------------------------------ interacciones

    @Test
    void interactionsDependOnTrustAndHaveADailyCap() {
        TestFixture f = fixture();
        Party party = f.state.partyOf(f.alice);
        Companion c = hire(f, 1);
        // Con pocos corazones, besar casi nunca sale bien.
        int bad = 0;
        Random random = new Random(3);
        for (int i = 0; i < 20; i++) {
            ActionResult r = f.core.company().interact(party, c.id(), f.alice, Interaction.KISS, null, f.clock.now(), 1, random);
            if (r.key().endsWith("company_interact_bad")) {
                bad++;
            }
            setHearts(c, 5);
        }
        assertTrue(bad >= 17, "besos fallidos: " + bad);

        // Charlar con confianza sale bien, pero no da más de 15 corazones al día.
        TestFixture g = fixture();
        Party party2 = g.state.partyOf(g.alice);
        Companion d = hire(g, 2);
        setHearts(d, 50);
        int good = 0;
        for (int i = 0; i < 40; i++) {
            ActionResult r = g.core.company().interact(party2, d.id(), g.alice, Interaction.CHAT, null, g.clock.now(), 1, new Random(i));
            assertTrue(r.success());
            if (r.key().endsWith("company_interact_good")) {
                good++;
            }
        }
        assertTrue(good > 5);
        assertTrue(d.hearts() <= 50 + 15, "corazones: " + d.hearts());
        // Otro día vuelve a contar.
        int before = d.hearts();
        boolean gained = false;
        for (int i = 0; i < 5 && !gained; i++) {
            g.core.company().interact(party2, d.id(), g.alice, Interaction.GREET, null, g.clock.now(), 2, new Random(100 + i));
            gained = d.hearts() > before;
        }
        assertTrue(gained);
    }

    @Test
    void romanceRespectsMarriageAndChildrenAndCausesJealousy() {
        TestFixture f = fixture();
        f.formDuo();
        Party party = f.state.partyOf(f.alice);
        Companion lucia = hire(f, 4);
        Companion hugo = hire(f, 5);
        setHearts(lucia, 90);
        setHearts(hugo, 90);
        // Alice se casa con Lucía.
        assertTrue(f.core.family().proposeNpc(party, lucia.id(), profile(f, f.alice), f.clock.now()).success());
        // Bob coquetea con Lucía: está casada, sale mal y baja la confianza.
        ActionResult flirt = f.core.company().interact(party, lucia.id(), f.bob, Interaction.FLIRT, null, f.clock.now(), 1, new Random(1));
        assertEquals("caricraft.result.company_interact_bad", flirt.key());
        assertTrue(lucia.hearts() < 100);
        // Alice coquetea con Hugo y le sale bien: Lucía se pone celosa.
        int luciaBefore = lucia.hearts();
        boolean done = false;
        for (int i = 0; i < 30 && !done; i++) {
            ActionResult r = f.core.company().interact(party, hugo.id(), f.alice, Interaction.FLIRT, lucia.id(), f.clock.now(), 3 + i, new Random(i));
            done = r.key().endsWith("company_interact_good");
        }
        assertTrue(done);
        assertTrue(lucia.hearts() < luciaBefore);
        assertNotNull(lucia.recall(Memory.JEALOUS, f.alice, 0));
        // La próxima vez que Alice charle con Lucía, se lo recuerda.
        ActionResult chat = null;
        for (int i = 0; i < 20; i++) {
            chat = f.core.company().interact(party, lucia.id(), f.alice, Interaction.CHAT, null, f.clock.now(), 50 + i, new Random(i));
            if (chat.key().endsWith("company_interact_good")) {
                break;
            }
        }
        assertEquals("caricraft.company.say.memory.jealous", chat.args().get(1));
        // Personalidades: el bromista disfruta más de los chistes que el gruñón.
        assertTrue(Personality.FUNNY.modifier(Interaction.JOKE) > Personality.GRUMPY.modifier(Interaction.JOKE));
    }

    // ------------------------------------------------------------------ bodas y bebés

    @Test
    void marryingACompanionNeedsTrustAndOnlyOneSpouse() {
        TestFixture f = fixture();
        Party party = f.state.partyOf(f.alice);
        Companion c = hire(f, 6);
        PlayerProfile alice = profile(f, f.alice);
        assertEquals("caricraft.result.company_marry_low", f.core.family().proposeNpc(party, c.id(), alice, 0).key());
        setHearts(c, 85);
        assertEquals("caricraft.result.company_married", f.core.family().proposeNpc(party, c.id(), alice, 0).key());
        assertEquals(c.id(), alice.spouse());
        assertTrue(alice.spouseNpc());
        assertEquals("Alice", c.spouseName());
        Companion other = hire(f, 7);
        setHearts(other, 95);
        assertEquals("caricraft.result.company_already_married", f.core.family().proposeNpc(party, other.id(), alice, 0).key());
        // Casado no se le puede despedir.
        assertEquals("caricraft.result.company_dismiss_married", f.core.company().dismiss(party, c.id()).key());
        // Divorcio: pierde mucha confianza y los dos quedan libres.
        int hearts = c.hearts();
        assertEquals("caricraft.result.company_divorced", f.core.family().divorce(alice, 10).key());
        assertNull(alice.spouse());
        assertNull(c.spouse());
        assertEquals(hearts - 40, c.hearts());
    }

    @Test
    void playersMarryLikeMarryAndHaveBabiesThatGrowUp() {
        TestFixture f = fixture();
        f.formDuo();
        Party party = f.state.partyOf(f.alice);
        PlayerProfile alice = profile(f, f.alice);
        PlayerProfile bob = profile(f, f.bob);
        long now = f.clock.now();
        assertEquals("caricraft.result.marry_sent", f.core.family().requestMarriage(alice, bob, now).key());
        MarriageRequest[] accepted = new MarriageRequest[1];
        Baby[] baby = new Baby[1];
        // Pasado el minuto, caduca.
        assertEquals("caricraft.result.marry_nothing", f.core.family().accept(bob, now + 61_000, new Random(1), accepted, baby).key());
        f.core.family().requestMarriage(alice, bob, now);
        assertEquals("caricraft.result.marry_done", f.core.family().accept(bob, now + 1000, new Random(1), accepted, baby).key());
        assertEquals(f.bob, alice.spouse());
        assertEquals(f.alice, bob.spouse());
        assertFalse(alice.spouseNpc());

        // Bebé: Alice lo pide, Bob acepta y nace en el dúo.
        assertEquals("caricraft.result.baby_sent", f.core.family().requestBaby(alice, now).key());
        assertEquals("caricraft.result.baby_born", f.core.family().accept(bob, now + 1000, new Random(2), accepted, baby).key());
        assertNotNull(baby[0]);
        assertTrue(party.company().babies().containsKey(baby[0].id()));
        // Otro enseguida no: hay que esperar.
        assertEquals("caricraft.result.baby_wait", f.core.family().requestBaby(alice, now + 2000).key());

        // Aún es pequeño para dejarlo en el suelo; a los 20 minutos, sí.
        Companion[] child = new Companion[1];
        assertEquals("caricraft.result.baby_small", f.core.family().placeBaby(party, baby[0].id(), now + 5 * MIN, child).key());
        assertEquals("caricraft.result.baby_placed", f.core.family().placeBaby(party, baby[0].id(), now + 21 * MIN, child).key());
        Companion kid = child[0];
        assertTrue(kid.child());
        assertTrue(kid.born());
        assertEquals(List.of("Alice", "Bob"), kid.parentNames());
        // El mismo bebé (copiado) no vale dos veces.
        assertEquals("caricraft.result.baby_unknown", f.core.family().placeBaby(party, baby[0].id(), now + 22 * MIN, child).key());
        // Los niños no trabajan ni cuentan para contratar.
        setHearts(kid, 90);
        assertEquals("caricraft.result.company_child_job", f.core.company().setProfession(party, kid.id(), Profession.FARMER).key());
        assertEquals(0, party.company().hired());
        // A las dos horas se hace mayor y ya puede trabajar.
        assertTrue(f.core.family().growUp(party, now + 60 * MIN).isEmpty());
        assertEquals(List.of(kid), f.core.family().growUp(party, now + 142 * MIN));
        assertTrue(f.core.company().setProfession(party, kid.id(), Profession.FARMER).success());
        // De la familia: no se despide.
        assertEquals("caricraft.result.company_dismiss_family", f.core.company().dismiss(party, kid.id()).key());
    }

    @Test
    void babiesWithACompanionSpouseAndFamilyLimit() {
        TestFixture f = fixture();
        f.config.company.maxChildren = 1;
        Party party = f.state.partyOf(f.alice);
        Companion c = hire(f, 8);
        setHearts(c, 90);
        PlayerProfile alice = profile(f, f.alice);
        Baby[] baby = new Baby[1];
        assertEquals("caricraft.result.baby_not_spouse", f.core.family().babyWithNpc(party, c.id(), alice, 0, new Random(1), baby).key());
        f.core.family().proposeNpc(party, c.id(), alice, 0);
        assertEquals("caricraft.result.baby_born", f.core.family().babyWithNpc(party, c.id(), alice, 0, new Random(1), baby).key());
        // Se parece a su padre o madre compañero.
        assertEquals(c.skinSeed(), baby[0].parentSeed());
        assertEquals("caricraft.result.baby_family_full",
                f.core.family().babyWithNpc(party, c.id(), alice, 100 * MIN, new Random(2), baby).key());
    }

    // ------------------------------------------------------------------ aldea, impuestos y banco

    @Test
    void mayorSetsTaxesAndCollectsFromWorkersWages() {
        TestFixture f = fixture();
        // Con los sueldos activados (por defecto vienen apagados) y desde el primer nivel.
        f.config.company.wages = true;
        f.config.company.wagesMinLevel = 1;
        f.formDuo();
        Party party = f.state.partyOf(f.alice);
        TownService town = f.core.town();
        Companion farmer = hire(f, 9);
        setHearts(farmer, 50);
        f.core.company().setProfession(party, farmer.id(), Profession.FARMER);
        // Sin inaugurar no hay alcalde ni impuestos, y no se puede ser comerciante.
        assertEquals("caricraft.result.town_not_inaugurated", town.setTax(party, f.alice, 10, 0).key());
        assertEquals("caricraft.result.company_needs_town", f.core.company().setProfession(party, farmer.id(), Profession.MERCHANT).key());
        assertEquals("caricraft.result.town_inaugurated", town.inaugurate(party, f.alice, "Alice", "Villa Nueva", 0).key());
        assertEquals("Villa Nueva", party.company().village().name());
        // Solo el alcalde; en una aldea pequeña, como mucho un 10 %.
        assertEquals("caricraft.result.town_mayor_only", town.setTax(party, f.bob, 10, 0).key());
        assertEquals("caricraft.result.town_tax_range", town.setTax(party, f.alice, 15, 0).key());
        assertEquals("caricraft.result.town_tax_set", town.setTax(party, f.alice, 10, 0).key());
        // Día 1: el granjero trabaja 30 veces; al cambiar de día cobra 3 + 30/6 = 8 y paga un 10 % (0,8 → 0).
        town.payday(party, 1, 0);
        TownService.recordWork(farmer, 1, 30);
        TownService.Payday payday = town.payday(party, 2, 0);
        assertTrue(payday.closed());
        assertEquals(8, payday.wages());
        assertEquals(0, payday.taxes());
        // Más trabajadores y casas: sube de nivel y se puede cobrar más.
        for (long seed = 10; seed < 13; seed++) {
            Companion worker = hire(f, seed);
            setHearts(worker, 50);
            f.core.company().setProfession(party, worker.id(), Profession.LUMBERJACK);
        }
        party.company().town().setBeds(4);
        assertEquals(2, TownService.level(party.company(), 0));
        assertEquals("caricraft.result.town_tax_set", town.setTax(party, f.alice, 15, 0).key());
        for (Companion c : party.company().companions()) {
            TownService.recordWork(c, 2, 120); // 3 + 20 = 23 → tope de 20
        }
        payday = town.payday(party, 3, 0);
        assertEquals(80, payday.wages());
        assertEquals(12, payday.taxes()); // 3 por trabajador (15 % de 20)
        assertEquals(12, party.company().town().treasury());
        // Subir impuestos enfada a los trabajadores.
        assertTrue(farmer.recall(Memory.TAX_UP, f.alice, 0) != null);
        // El alcalde lo pasa al monedero del dúo.
        long balance = f.balance(f.alice);
        assertEquals("caricraft.result.town_collected", town.collect(party, f.alice).key());
        assertEquals(balance + 12, f.balance(f.alice));
        assertEquals(0, party.company().town().treasury());
        // Sin banco, la tesorería tiene tope.
        party.company().town().restore(f.alice, "Alice", 1, 15, 290, 0, 3, 4, Long.MIN_VALUE, 0, 0, List.of());
        for (Companion c : party.company().companions()) {
            TownService.recordWork(c, 3, 120);
        }
        town.payday(party, 4, 0);
        assertEquals(300, party.company().town().treasury());
    }

    @Test
    void bankLendsWithFeeAndTaxesPayItBack() {
        TestFixture f = fixture();
        // Con los sueldos activados (por defecto vienen apagados) y desde el primer nivel.
        f.config.company.wages = true;
        f.config.company.wagesMinLevel = 1;
        Party party = f.state.partyOf(f.alice);
        TownService town = f.core.town();
        town.inaugurate(party, f.alice, "Alice", "", 0);
        assertEquals("caricraft.result.town_no_bank", town.loan(party, f.alice, 100, 0).key());
        Companion banker = hire(f, 20);
        setHearts(banker, 50);
        assertTrue(f.core.company().setProfession(party, banker.id(), Profession.BANKER).success());
        Companion second = hire(f, 21);
        setHearts(second, 50);
        assertEquals("caricraft.result.company_one_banker", f.core.company().setProfession(party, second.id(), Profession.BANKER).key());
        // Nivel 1: como mucho 250.
        assertEquals("caricraft.result.town_loan_range", town.loan(party, f.alice, 500, 0).key());
        long balance = f.balance(f.alice);
        assertEquals("caricraft.result.town_loan", town.loan(party, f.alice, 200, 0).key());
        assertEquals(balance + 200, f.balance(f.alice));
        assertEquals(220, party.company().town().debt());
        assertEquals("caricraft.result.town_in_debt", town.loan(party, f.alice, 100, 0).key());
        // La mitad de los impuestos del día devuelve la deuda.
        town.setTax(party, f.alice, 10, 0);
        town.payday(party, 1, 0);
        party.company().town().restore(f.alice, "Alice", 1, 10, 0, 220, 1, 0, Long.MIN_VALUE, 0, 0, List.of());
        TownService.recordWork(banker, 1, 5);
        TownService.Payday payday = town.payday(party, 2, 0);
        assertEquals(10, payday.wages()); // el banquero cobra 10 fijos
        assertEquals(1, payday.taxes());
        assertEquals(0, payday.repaid()); // la mitad de 1 se redondea a 0
        // Pagar desde el monedero.
        assertEquals("caricraft.result.town_repaid", town.repay(party, f.alice, -1).key());
        assertEquals(0, party.company().town().debt());
        // Con banco, la tesorería admite mucho más y el comerciante vende según el nivel.
        assertEquals(2000, town.treasuryCap(party.company(), 0));
        assertEquals(30, town.merchantCap(party.company(), 0));
        assertEquals(4.0, town.price("minecraft:oak_log", 64));
        assertEquals(0.0, town.price("minecraft:diamond", 64));
        assertEquals(30, town.recordSale(party, 5, 50, 0));
        assertEquals(0, town.merchantRoom(party, 5, 0));
    }

    // ------------------------------------------------------------------ CariChat

    @Test
    void chatUnderstandsIntentsAndRemembers() {
        assertEquals(ChatIntent.GREETING, ChatIntent.detect("¡Hola, Lucía!"));
        assertEquals(ChatIntent.HOW_ARE_YOU, ChatIntent.detect("hola, ¿qué tal estás?"));
        assertEquals(ChatIntent.INSULT, ChatIntent.detect("eres un inútil"));
        assertEquals(ChatIntent.LOVE, ChatIntent.detect("te quiero mucho"));
        assertEquals(ChatIntent.THANKS, ChatIntent.detect("gracias por el regalo"));
        assertEquals(ChatIntent.PROMISE, ChatIntent.detect("mañana te traigo una tarta"));
        assertEquals(ChatIntent.COME, ChatIntent.detect("ven aquí, porfa"));
        assertEquals(ChatIntent.WORK, ChatIntent.detect("¿cómo va la cosecha?"));
        assertEquals(ChatIntent.JOKE, ChatIntent.detect("jajajaja"));
        assertEquals(ChatIntent.QUESTION, ChatIntent.detect("¿y el Snorlax?"));
        assertEquals(ChatIntent.UNKNOWN, ChatIntent.detect("Snorlax"));

        TestFixture f = fixture();
        Party party = f.state.partyOf(f.alice);
        Companion c = hire(f, 30);
        setHearts(c, 40);
        ChatService chat = f.core.chat();
        ChatService.Where where = new ChatService.Where(12, false, true);
        // «¡Ven!» hace que te siga.
        ChatService.Reply come = chat.reply(c, f.alice, ChatIntent.COME, where, f.clock.now(), 1, new Random(1));
        assertEquals(ChatService.Effect.FOLLOW, come.effect());
        assertEquals(f.alice, c.following());
        assertTrue(come.key().startsWith("caricraft.chat.reply.come.yes."));
        // Prometer un regalo se recuerda y, al cumplirlo en persona, da más corazones.
        chat.reply(c, f.alice, ChatIntent.PROMISE, where, f.clock.now(), 1, new Random(1));
        assertNotNull(c.recall(Memory.PROMISE, f.alice, 0));
        assertEquals("caricraft.result.company_gift_promise", f.core.company().gift(party, c.id(), f.alice, 1, 5).key());
        assertNull(c.recall(Memory.PROMISE, f.alice, 0));
        // Insultar quita corazones y se recuerda.
        int hearts = c.hearts();
        chat.reply(c, f.alice, ChatIntent.INSULT, where, f.clock.now(), 1, new Random(1));
        assertEquals(hearts - 3, c.hearts());
        assertNotNull(c.recall(Memory.INSULT, f.alice, 0));
        // El trabajo de hoy sale en la respuesta.
        c.restore(Profession.FISHER, c.hearts(), null, 0);
        TownService.recordWork(c, 1, 7);
        ChatService.Reply work = chat.reply(c, f.alice, ChatIntent.WORK, where, f.clock.now(), 1, new Random(1));
        assertEquals(List.of("7", "caricraft.company.profession.fisher"), work.args());

        // Conversaciones: sin leer y leídas.
        ChatLog log = party.company().chat();
        log.post(ChatLog.VILLAGE, c.id().toString(), c.name(), true, "caricraft.chat.event.back", List.of(), 1);
        log.post(ChatLog.VILLAGE, f.alice.toString(), "Alice", false, "¡Bien!", List.of(), 2);
        assertEquals(1, log.unread(f.alice, ChatLog.VILLAGE));
        assertEquals(2, log.unread(f.bob, ChatLog.VILLAGE));
        log.markRead(f.bob, ChatLog.VILLAGE);
        assertEquals(0, log.unread(f.bob, ChatLog.VILLAGE));
    }

    @Test
    void everyChatAndInteractionLineExistsInBothLanguages() throws Exception {
        for (String lang : List.of("es_es", "en_us")) {
            JsonObject json = JsonParser.parseReader(new InputStreamReader(
                    CompanyLifeTest.class.getResourceAsStream("/assets/caricraft/lang/" + lang + ".json"), StandardCharsets.UTF_8)).getAsJsonObject();
            // Todas las respuestas posibles de CariChat, probando cada intención en cada situación.
            ChatService chat = new ChatService();
            for (ChatIntent intent : ChatIntent.values()) {
                for (int hearts : new int[]{-20, 5, 40, 70}) {
                    for (int variant = 0; variant < 6; variant++) {
                        Companion c = new Companion(java.util.UUID.randomUUID(), "X", true, variant);
                        CompanyService.addHearts(c, hearts);
                        c.restore(variant % 2 == 0 ? Profession.FARMER : Profession.NONE, hearts, null, variant == 5 ? Long.MAX_VALUE : 0);
                        java.util.UUID me = java.util.UUID.randomUUID();
                        if (variant == 3) {
                            c.restoreLife(-8, 1, me, "Yo", false, false, 0, List.of(), List.of(), 0, 0, 0, 0, 0);
                        } else if (variant == 4) {
                            c.restoreLife(8, 1, java.util.UUID.randomUUID(), "Otro", true, true, 0, List.of(), List.of(), 0, 0, 0, 0, 0);
                        }
                        for (int seed = 0; seed < 4; seed++) {
                            ChatService.Where where = new ChatService.Where(seed - 1, seed == 2, seed == 3);
                            String key = chat.reply(c, me, intent, where, 2, 0, new Random(seed)).key();
                            assertTrue(json.has(key), lang + " sin " + key);
                        }
                    }
                }
            }
            for (Interaction interaction : Interaction.values()) {
                assertTrue(json.has(interaction.key()), lang + " sin " + interaction.key());
                for (int n = 0; n < 3; n++) {
                    assertTrue(json.has("caricraft.company.say." + interaction.id() + ".ok." + n), lang);
                    assertTrue(json.has("caricraft.company.say." + interaction.id() + ".fail." + n), lang);
                }
            }
            for (Personality p : Personality.values()) {
                assertTrue(json.has(p.key()) && json.has(p.key() + ".desc"), lang + " " + p);
            }
            for (Profession p : Profession.values()) {
                assertTrue(json.has(p.key()), lang + " " + p);
            }
            for (int i = 0; i < ChatService.BANTER_TOPICS; i++) {
                assertTrue(json.has("caricraft.chat.banter." + i + ".a") && json.has("caricraft.chat.banter." + i + ".b"), lang);
            }
        }
    }

    // ------------------------------------------------------------------ guardado

    @Test
    void familyTownAndChatAreSaved() {
        TestFixture f = fixture();
        f.formDuo();
        Party party = f.state.partyOf(f.alice);
        Companion c = hire(f, 40);
        setHearts(c, 90);
        PlayerProfile alice = profile(f, f.alice);
        f.core.family().proposeNpc(party, c.id(), alice, 5);
        Baby[] baby = new Baby[1];
        f.core.family().babyWithNpc(party, c.id(), alice, 10, new Random(3), baby);
        f.core.town().inaugurate(party, f.alice, "Alice", "Villa Guardada", 7);
        f.core.town().setTax(party, f.alice, 10, 0);
        TownService.recordWork(c, 9, 12);
        party.company().chat().post(c.id().toString(), f.alice.toString(), "Alice", false, "¡Hola!", List.of(), 20);
        party.company().chat().markRead(f.alice, c.id().toString());
        c.addMood(4, 1000);
        c.remember(new Memory(Memory.PROMISE, f.alice, 30, ""));

        CaricraftState loaded = StateCodec.read(StateCodec.write(f.state));
        Party back = loaded.partyOf(f.alice);
        Companion saved = back.company().get(c.id());
        assertEquals(f.alice, saved.spouse());
        assertEquals("Alice", saved.spouseName());
        assertEquals(12, saved.workUnits());
        assertEquals(c.mood(1000), saved.mood(1000));
        assertNotNull(saved.recall(Memory.PROMISE, f.alice, 0));
        PlayerProfile savedAlice = loaded.profiles().get(f.alice);
        assertEquals(c.id(), savedAlice.spouse());
        assertTrue(savedAlice.spouseNpc());
        assertEquals(1, back.company().babies().size());
        assertEquals(c.skinSeed(), back.company().babies().get(baby[0].id()).parentSeed());
        assertTrue(back.company().town().inaugurated());
        assertEquals(f.alice, back.company().town().mayor());
        assertEquals(10, back.company().town().taxRate());
        assertEquals("Villa Guardada", back.company().village().name());
        assertEquals("¡Hola!", back.company().chat().thread(c.id().toString()).get(0).text());
        assertEquals(0, back.company().chat().unread(f.alice, c.id().toString()));
    }
}
