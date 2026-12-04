package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.camp.BiomeGps;
import com.chicoestudioso.caricraft.core.party.Party;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** GPS de biomas de CariCamp: reglas de búsqueda, espera, cobro y destino. */
class BiomeGpsTest {
    private static final List<String> OVERWORLD = List.of("minecraft:plains", "minecraft:cherry_grove", "minecraft:desert");

    @Test
    void needsTheAppAndABiomeOfThisDimension() {
        TestFixture f = TestFixture.withDefaultMissions();
        BiomeGps gps = f.core.biomeGps();
        Party party = f.state.partyOf(f.alice);
        assertEquals("caricraft.result.app_locked", gps.begin(party, f.alice, "minecraft:plains", OVERWORLD, false).key());
        assertEquals("caricraft.result.gps_unknown_biome", gps.begin(party, f.alice, "minecraft:nether_wastes", OVERWORLD, true).key());
        assertEquals("caricraft.result.gps_unknown_biome", gps.begin(party, f.alice, null, OVERWORLD, true).key());
        assertFalse(gps.searching(f.alice));
        f.config.camp.biomeGps = false;
        assertEquals("caricraft.result.gps_disabled", gps.begin(party, f.alice, "minecraft:plains", OVERWORLD, true).key());
    }

    @Test
    void oneSearchAtATimeAndACooldownBetweenThem() {
        TestFixture f = TestFixture.withDefaultMissions();
        BiomeGps gps = f.core.biomeGps();
        Party party = f.state.partyOf(f.alice);
        var started = gps.begin(party, f.alice, "minecraft:cherry_grove", OVERWORLD, true);
        assertTrue(started.success());
        assertEquals(List.of("biome.minecraft.cherry_grove", "4000"), started.args());
        assertTrue(gps.searching(f.alice));
        assertEquals("caricraft.result.gps_busy", gps.begin(party, f.alice, "minecraft:desert", OVERWORLD, true).key());
        gps.finish(party, f.alice, "minecraft:cherry_grove", "minecraft:overworld", new int[]{300, 80, 400}, 0, 0);
        assertFalse(gps.searching(f.alice));
        assertEquals("caricraft.result.gps_cooldown", gps.begin(party, f.alice, "minecraft:desert", OVERWORLD, true).key());
        // Bob no espera por Alice.
        assertTrue(gps.begin(party, f.bob, "minecraft:desert", OVERWORLD, true).success());
        f.clock.advance(f.config.camp.biomeGpsCooldownSeconds * 1000L);
        assertTrue(gps.begin(party, f.alice, "minecraft:desert", OVERWORLD, true).success());
    }

    @Test
    void foundSetsTheTargetAndSaysHowFar() {
        TestFixture f = TestFixture.withDefaultMissions();
        BiomeGps gps = f.core.biomeGps();
        Party party = f.state.partyOf(f.alice);
        gps.begin(party, f.alice, "minecraft:cherry_grove", OVERWORLD, true);
        var found = gps.finish(party, f.alice, "minecraft:cherry_grove", "minecraft:overworld", new int[]{300, 80, 400}, 0, 0);
        assertTrue(found.success());
        assertEquals("caricraft.result.gps_found", found.key());
        assertEquals(List.of("biome.minecraft.cherry_grove", "500", "0"), found.args());
        assertEquals(new BiomeGps.Target("minecraft:cherry_grove", "minecraft:overworld", 300, 80, 400), gps.target(f.alice));
        assertNull(gps.target(f.bob));
        assertTrue(gps.clear(f.alice).success());
        assertNull(gps.target(f.alice));
        assertEquals("caricraft.result.gps_no_target", gps.clear(f.alice).key());
    }

    @Test
    void notFoundKeepsTheOldTargetAndDoesNotCharge() {
        TestFixture f = TestFixture.withDefaultMissions();
        f.config.camp.biomeGpsCost = 25;
        f.give(f.alice, 100);
        BiomeGps gps = f.core.biomeGps();
        Party party = f.state.partyOf(f.alice);
        gps.begin(party, f.alice, "minecraft:plains", OVERWORLD, true);
        gps.finish(party, f.alice, "minecraft:plains", "minecraft:overworld", new int[]{10, 64, 10}, 0, 0);
        assertEquals(75, f.balance(f.alice));
        f.clock.advance(f.config.camp.biomeGpsCooldownSeconds * 1000L);
        gps.begin(party, f.alice, "minecraft:desert", OVERWORLD, true);
        var missing = gps.finish(party, f.alice, "minecraft:desert", "minecraft:overworld", null, 0, 0);
        assertEquals("caricraft.result.gps_not_found", missing.key());
        assertEquals(List.of("biome.minecraft.desert", "4000"), missing.args());
        assertEquals(75, f.balance(f.alice));
        assertEquals("minecraft:plains", gps.target(f.alice).biome());
    }

    @Test
    void costIsCheckedBeforeSearchingAndChargedOnlyWhenFound() {
        TestFixture f = TestFixture.withDefaultMissions();
        f.config.camp.biomeGpsCost = 25;
        BiomeGps gps = f.core.biomeGps();
        Party party = f.state.partyOf(f.alice);
        f.core.economy().set(party.wallet(), 10, "test", "");
        assertEquals("caricraft.result.insufficient_funds", gps.begin(party, f.alice, "minecraft:plains", OVERWORLD, true).key());
        assertFalse(gps.searching(f.alice));
        f.core.economy().set(party.wallet(), 30, "test", "");
        assertTrue(gps.begin(party, f.alice, "minecraft:plains", OVERWORLD, true).success());
        // Se lo ha gastado mientras buscaba: no se fija el destino.
        f.core.economy().set(party.wallet(), 5, "test", "");
        assertEquals("caricraft.result.insufficient_funds",
                gps.finish(party, f.alice, "minecraft:plains", "minecraft:overworld", new int[]{1, 64, 1}, 0, 0).key());
        assertNull(gps.target(f.alice));
        assertFalse(gps.searching(f.alice));
    }

    @Test
    void distanceIsHorizontalAndNamesAreTranslationKeys() {
        assertEquals(5, BiomeGps.distance(0, 0, 3, 4));
        assertEquals(1000, BiomeGps.distance(-500, 0, 500, 0));
        assertEquals("biome.terralith.volcanic_peaks", BiomeGps.nameKey("terralith:volcanic_peaks"));
    }
}
