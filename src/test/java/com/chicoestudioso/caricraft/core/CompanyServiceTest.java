package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.company.Companion;
import com.chicoestudioso.caricraft.core.company.CompanyService;
import com.chicoestudioso.caricraft.core.company.Profession;
import com.chicoestudioso.caricraft.core.company.Village;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.server.StateCodec;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Caricraft & Compañía: aldea, contratar, oficios, corazones y guardado. */
class CompanyServiceTest {
    private static TestFixture fixture() {
        return TestFixture.withMissions(List.of());
    }

    private static Companion hire(TestFixture f, Random random) {
        ActionResult[] result = new ActionResult[1];
        Companion companion = f.core.company().hire(f.state.partyOf(f.alice), random, result);
        assertTrue(result[0].success(), result[0].key());
        return companion;
    }

    @Test
    void needsAVillageAndCarinsToHire() {
        TestFixture f = fixture();
        CompanyService company = f.core.company();
        Party party = f.state.partyOf(f.alice);
        ActionResult[] result = new ActionResult[1];
        assertNull(company.hire(party, new Random(1), result));
        assertEquals("caricraft.result.company_no_village", result[0].key());

        assertEquals("caricraft.result.company_village_founded",
                company.foundVillage(party, "Villa Cari", "minecraft:overworld", 100, 64, -50, 0).key());
        assertNull(company.hire(party, new Random(1), result));
        assertEquals("caricraft.result.insufficient_funds", result[0].key());

        f.give(f.alice, 1000);
        Companion first = hire(f, new Random(1));
        assertEquals(1000 - 150, f.balance(f.alice));
        assertEquals(5, first.hearts());
        assertEquals(Profession.NONE, first.profession());
        // Cada compañero cuesta 50 más que el anterior.
        assertEquals(200, company.hireCost(party));
        hire(f, new Random(2));
        assertEquals(1000 - 150 - 200, f.balance(f.alice));
    }

    @Test
    void namesAreVariedAndTheLimitHolds() {
        TestFixture f = fixture();
        f.config.company.maxCompanions = 6;
        f.config.company.hireCostStep = 0;
        Party party = f.state.partyOf(f.alice);
        f.core.company().foundVillage(party, "Aldea", "minecraft:overworld", 0, 64, 0, 0);
        f.give(f.alice, 10_000);
        Random random = new Random(7);
        Set<String> names = new HashSet<>();
        for (int i = 0; i < 6; i++) {
            names.add(hire(f, random).name());
        }
        assertEquals(6, names.size(), "sin nombres repetidos: " + names);
        ActionResult[] result = new ActionResult[1];
        assertNull(f.core.company().hire(party, random, result));
        assertEquals("caricraft.result.company_full", result[0].key());
        assertEquals(10_000 - 6 * 150, f.balance(f.alice));
    }

    @Test
    void trustComesFromTalkingAndGiftsAndUnlocksJobs() {
        TestFixture f = fixture();
        CompanyService company = f.core.company();
        Party party = f.state.partyOf(f.alice);
        company.foundVillage(party, "Aldea", "minecraft:overworld", 0, 64, 0, 0);
        f.give(f.alice, 1000);
        Companion c = hire(f, new Random(3));
        // Con 5 corazones aún no acepta un oficio.
        assertEquals("caricraft.result.company_needs_trust", company.setProfession(party, c.id(), Profession.FARMER).key());
        // Hablar: una vez al día da corazones.
        assertEquals("caricraft.result.company_talk_hearts", company.talk(party, c.id(), f.alice, 1, new Random(1)).key());
        assertEquals("caricraft.result.company_talk", company.talk(party, c.id(), f.alice, 1, new Random(1)).key());
        assertEquals(8, c.hearts());
        // El compañero de dúo también cuenta.
        assertEquals("caricraft.result.company_talk_hearts", company.talk(party, c.id(), f.bob, 1, new Random(1)).key());
        assertEquals(11, c.hearts());
        assertTrue(company.setProfession(party, c.id(), Profession.FARMER).success());
        assertEquals(Profession.FARMER, c.profession());
        // Regalos: según su valor, con un máximo al día.
        assertEquals("caricraft.result.company_gift", company.gift(party, c.id(), f.alice, 1, 10).key());
        assertEquals(17, c.hearts());
        company.gift(party, c.id(), f.alice, 1, 1);
        company.gift(party, c.id(), f.alice, 1, 1);
        assertEquals("caricraft.result.company_gift_enough", company.gift(party, c.id(), f.alice, 1, 10).key());
        assertEquals(19, c.hearts());
        assertTrue(company.gift(party, c.id(), f.alice, 2, 10).success());
        // Herido: pierde corazones, deja de seguir y vuelve pasado un rato.
        company.toggleFollow(party, c.id(), f.alice);
        assertEquals(f.alice, c.following());
        company.injure(c, 1_000);
        assertNull(c.following());
        assertEquals(20, c.hearts());
        assertTrue(c.injured(1_000 + 60_000));
        assertFalse(c.injured(1_000 + 10 * 60_000));
        assertEquals("friend", CompanyService.band(40));
        assertEquals("angry", CompanyService.band(-1));
    }

    @Test
    void villageChestMustBeInsideAndEverythingIsSaved() {
        TestFixture f = fixture();
        CompanyService company = f.core.company();
        Party party = f.state.partyOf(f.alice);
        company.foundVillage(party, "Villa Cari", "minecraft:overworld", 0, 64, 0, 0);
        assertEquals("caricraft.result.company_chest_outside", company.setChest(party, "minecraft:overworld", 200, 64, 0).key());
        assertEquals("caricraft.result.company_chest_outside", company.setChest(party, "minecraft:the_nether", 5, 64, 5).key());
        assertTrue(company.setChest(party, "minecraft:overworld", 10, 64, -10).success());
        f.give(f.alice, 1000);
        Companion c = hire(f, new Random(9));
        c.seenAt("minecraft:overworld", 3, 65, 4);
        company.talk(party, c.id(), f.alice, 4, new Random(2));

        CaricraftState loaded = StateCodec.read(StateCodec.write(f.state));
        Party back = loaded.partyOf(f.alice);
        Village village = back.company().village();
        assertNotNull(village);
        assertEquals("Villa Cari", village.name());
        assertTrue(village.hasChest());
        assertEquals(-10, village.chestZ());
        Companion saved = back.company().get(c.id());
        assertEquals(c.name(), saved.name());
        assertEquals(c.skinSeed(), saved.skinSeed());
        assertEquals(c.female(), saved.female());
        assertEquals(8, saved.hearts());
        assertEquals(65, saved.lastY());
        assertEquals(4L, saved.lastTalk().get(f.alice));
        // Mover la aldea olvida el cofre (puede quedar fuera).
        assertEquals("caricraft.result.company_village_moved",
                company.foundVillage(party, "Otro nombre", "minecraft:overworld", 500, 70, 500, 10).key());
        assertFalse(party.company().village().hasChest());
        assertEquals("Villa Cari", party.company().village().name());
    }

    @Test
    void looksAreStableAndVaried() {
        assertEquals(com.chicoestudioso.caricraft.core.company.Look.of(42, true), com.chicoestudioso.caricraft.core.company.Look.of(42, true));
        Set<com.chicoestudioso.caricraft.core.company.Look> looks = new HashSet<>();
        Random random = new Random(5);
        for (int i = 0; i < 200; i++) {
            com.chicoestudioso.caricraft.core.company.Look look = com.chicoestudioso.caricraft.core.company.Look.of(random.nextLong(), i % 2 == 0);
            looks.add(look);
            // Melena larga o coleta solo en compañeras; rapado solo en compañeros.
            if (i % 2 == 0) {
                assertTrue(look.hairStyle() >= 2);
            } else {
                assertTrue(look.hairStyle() <= 2);
            }
        }
        assertTrue(looks.size() > 190, "aspectos distintos: " + looks.size());
        // El oficio cambia la ropa.
        com.chicoestudioso.caricraft.core.company.Look look = com.chicoestudioso.caricraft.core.company.Look.of(1, false);
        assertTrue(look.shirtColor(Profession.FARMER) != look.shirtColor(Profession.GUARD));
    }
}
