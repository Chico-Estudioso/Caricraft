package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.challenge.ChallengeScaling;
import com.chicoestudioso.caricraft.core.challenge.ChallengeService;
import com.chicoestudioso.caricraft.core.challenge.ChallengeState;
import com.chicoestudioso.caricraft.core.challenge.ChallengeTier;
import com.chicoestudioso.caricraft.core.chronicle.ChronicleEntry;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.server.StateCodec;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Categorías del Desafío Dúo: superficie suave con gracia, Infierno y Fin exponenciales. */
class ChallengeTierTest {
    private static final long DAY = 100;

    private static TestFixture fixture() {
        return TestFixture.withMissions(List.of());
    }

    @Test
    void overworldGrowsLinearlyUpToItsCap() {
        TestFixture f = fixture();
        ChallengeService service = f.core.challenge();
        ChallengeScaling l5 = service.scaling(ChallengeTier.OVERWORLD, 5);
        assertEquals(1.2, l5.healthFactor(), 1e-9);
        assertEquals(1.2, l5.damageFactor(), 1e-9);
        assertEquals(5, l5.gearLevel());
        assertEquals(0, l5.absorption());
        assertFalse(l5.fireResistance());
        // Por encima de overworldCap (15) no se hace más fuerte.
        ChallengeScaling l30 = service.scaling(ChallengeTier.OVERWORLD, 30);
        assertEquals(15, l30.level());
        assertEquals(15, l30.gearLevel());
        assertEquals(1 + 0.04 * 15, l30.healthFactor(), 1e-9);
        // Al tope, un zombi tiene 32 de vida (antes 56) y su daño propio sube de 3 a 4,8.
        assertEquals(32, 20 * l30.healthFactor(), 1e-9);
        assertEquals(4.8, 3 * l30.damageFactor(), 1e-9);
        // Sin categorías, vuelve la escala de siempre sin techo.
        f.config.challenge.tiers = false;
        assertEquals(30, service.scaling(ChallengeTier.END, 30).gearLevel());
        assertEquals(ChallengeTier.OVERWORLD, service.scaling(ChallengeTier.END, 30).tier());
    }

    @Test
    void netherAndEndGrowExponentiallyAndAlwaysHarder() {
        TestFixture f = fixture();
        ChallengeService service = f.core.challenge();
        double growth = f.config.challenge.nether.healthGrowth;
        for (int level = 1; level <= 30; level++) {
            ChallengeScaling over = service.scaling(ChallengeTier.OVERWORLD, level);
            ChallengeScaling nether = service.scaling(ChallengeTier.NETHER, level);
            ChallengeScaling end = service.scaling(ChallengeTier.END, level);
            assertTrue(nether.healthFactor() > over.healthFactor(), "vida Infierno " + level);
            assertTrue(end.healthFactor() >= nether.healthFactor(), "vida Fin " + level);
            assertTrue(nether.damageFactor() > over.damageFactor() || level > 15, "daño Infierno " + level);
            assertTrue(end.damageFactor() > nether.damageFactor(), "daño Fin " + level);
            assertTrue(nether.gearLevel() > level && end.gearLevel() > nether.gearLevel());
            assertTrue(end.effectLevel() > nether.effectLevel() && nether.effectLevel() > level);
            assertTrue(nether.fireResistance() && end.fireResistance());
            assertTrue(end.healthFactor() <= f.config.challenge.end.maxHealthFactor);
        }
        // Crecimiento exponencial: cada nivel multiplica la vida por healthGrowth (mientras no toca el tope).
        assertEquals(growth, service.scaling(ChallengeTier.NETHER, 11).healthFactor()
                / service.scaling(ChallengeTier.NETHER, 10).healthFactor(), 1e-9);
        assertEquals(1.2 * Math.pow(1.03, 10), service.scaling(ChallengeTier.NETHER, 10).healthFactor(), 1e-9);
        // Topes de vida: ×4 en el Infierno y ×5 en el Fin (antes ×6 y ×8, y antes aún ×20).
        assertEquals(4, service.scaling(ChallengeTier.NETHER, 80).healthFactor(), 1e-9);
        assertEquals(5, service.scaling(ChallengeTier.END, 80).healthFactor(), 1e-9);
        // El Fin a nivel alto llega al tope.
        assertEquals(f.config.challenge.end.maxHealthFactor, service.scaling(ChallengeTier.END, 40).healthFactor(), 1e-9);
        // Absorción: Infierno cada 12 niveles, Fin cada 8.
        assertEquals(0, service.scaling(ChallengeTier.NETHER, 11).absorption());
        assertEquals(1, service.scaling(ChallengeTier.NETHER, 20).absorption());
        assertEquals(3, service.scaling(ChallengeTier.END, 30).absorption());
        // Más élites y hordas en las categorías altas.
        assertTrue(service.eliteChance(10, ChallengeTier.END) > service.eliteChance(10, ChallengeTier.NETHER));
        assertTrue(service.eliteChance(10, ChallengeTier.NETHER) > service.eliteChance(10, ChallengeTier.OVERWORLD));
        assertTrue(service.hordeChance(10, ChallengeTier.END, false) > service.hordeChance(10, ChallengeTier.OVERWORLD, false));
        assertEquals(0, service.hordeChance(10, ChallengeTier.END, true));
    }

    @Test
    void armorProtectionAndResistanceNeverStopMoreThanTheTierCap() {
        TestFixture f = fixture();
        ChallengeService service = f.core.challenge();
        assertEquals(0.4, service.scaling(ChallengeTier.OVERWORLD, 10).maxReduction(), 1e-9);
        assertEquals(0.4, service.scaling(ChallengeTier.NETHER, 10).maxReduction(), 1e-9);
        assertEquals(0.5, service.scaling(ChallengeTier.END, 10).maxReduction(), 1e-9);
        // Diamante, Protección III y Resistencia quitaban el 85 % de un espadazo de 9: quedaba 1,35. Ahora, al menos el 60 %.
        assertEquals(5.4F, ChallengeScaling.floor(9F, 1.35F, 0.4), 1e-6);
        // Si ya quita menos que el tope, se queda igual.
        assertEquals(8F, ChallengeScaling.floor(9F, 8F, 0.4), 1e-6);
        // Sin tope (1) o valores raros, como en Minecraft.
        assertEquals(1.35F, ChallengeScaling.floor(9F, 1.35F, 1), 1e-6);
        assertEquals(1.35F, ChallengeScaling.floor(9F, 1.35F, Double.NaN), 1e-6);
        assertEquals(0F, ChallengeScaling.floor(0F, 0F, 0.4), 1e-6);
        assertEquals(9F, ChallengeScaling.floor(9F, 1F, -1), 1e-6, "un tope negativo no deja quitar nada");
        // Un zombi del Infierno de nivel 10 (32 de vida) cae en 6 espadazos de diamante con Filo III (antes 30).
        double health = 20 * service.scaling(ChallengeTier.NETHER, 10).healthFactor();
        assertEquals(6, (int) Math.ceil(health / ChallengeScaling.floor(9F, 1.35F, 0.4)));
    }

    @Test
    void newDuosHaveTenGraceDaysWithLowMobs() {
        TestFixture f = fixture();
        ChallengeService service = f.core.challenge();
        Party party = f.state.partyOf(f.alice);
        service.update(party, DAY, false);
        party.challenge().restoreXp(service.xpForLevel(8), false);
        // Tiene nivel 8 por experiencia, pero hoy los mobs salen como mucho a nivel 2.
        assertEquals(8, service.level(party));
        assertEquals(10, service.graceDaysLeft(party));
        assertEquals(2, service.graceCap(party));
        assertEquals(2, service.effectiveLevel(party, 2));
        service.update(party, DAY + 4, false);
        assertEquals(3, service.effectiveLevel(party, 0));
        service.update(party, DAY + 7, false);
        assertEquals(4, service.effectiveLevel(party, 0));
        assertEquals(3, service.graceDaysLeft(party));
        service.update(party, DAY + 10, false);
        assertEquals(0, service.graceDaysLeft(party));
        assertEquals(Integer.MAX_VALUE, service.graceCap(party));
        assertEquals(10, service.effectiveLevel(party, 2));
    }

    @Test
    void duosThatAlreadyPlayedKeepTheirStrengthAndGraceCanBeTurnedOff() {
        TestFixture f = fixture();
        ChallengeService service = f.core.challenge();
        Party party = f.state.partyOf(f.alice);
        party.challenge().restore(ChallengeState.UNSET, ChallengeState.NONE, false, false, 12, 300, 900, 0, 0);
        party.challenge().restoreXp(service.xpForLevel(9), false);
        service.update(party, DAY, false);
        assertEquals(0, service.graceDaysLeft(party));
        assertEquals(9, service.effectiveLevel(party, 0));

        TestFixture g = fixture();
        g.config.challenge.graceDays = 0;
        Party fresh = g.state.partyOf(g.alice);
        g.core.challenge().update(fresh, DAY, false);
        assertEquals(0, g.core.challenge().graceDaysLeft(fresh));
    }

    @Test
    void tiersOnlyGoUpAndEndTheGrace() {
        TestFixture f = fixture();
        ChallengeService service = f.core.challenge();
        Party party = f.state.partyOf(f.alice);
        service.update(party, DAY, false);
        assertEquals(10, service.graceDaysLeft(party));
        assertFalse(service.reachTier(party, ChallengeTier.OVERWORLD, f.alice, "Alice"));
        assertTrue(service.reachTier(party, ChallengeTier.NETHER, f.alice, "Alice"));
        assertEquals(ChallengeTier.NETHER, service.tier(party));
        assertEquals(0, service.graceDaysLeft(party), "entrar en el Nether termina la gracia");
        assertEquals(ChronicleEntry.CHALLENGE_TIER, party.chronicle().getFirst().type());
        assertEquals(List.of(ChallengeTier.NETHER.key()), party.chronicle().getFirst().args());
        assertFalse(service.reachTier(party, ChallengeTier.NETHER, f.alice, "Alice"));
        assertTrue(service.reachTier(party, ChallengeTier.END, f.alice, "Alice"));
        assertFalse(service.reachTier(party, ChallengeTier.NETHER, f.alice, "Alice"), "nunca baja");
        assertEquals(ChallengeTier.END, service.tier(party));
        // El administrador sí puede bajarla.
        service.setTier(party, ChallengeTier.OVERWORLD);
        assertEquals(ChallengeTier.OVERWORLD, service.tier(party));
        // Desactivadas: siempre superficie y no sube.
        f.config.challenge.tiers = false;
        assertFalse(service.reachTier(party, ChallengeTier.END, f.alice, "Alice"));
        assertEquals(ChallengeTier.OVERWORLD, service.tier(party));
        assertEquals(ChallengeTier.NETHER, ChallengeTier.ofDimension("minecraft:the_nether"));
        assertEquals(ChallengeTier.END, ChallengeTier.ofDimension("minecraft:the_end"));
        assertEquals(null, ChallengeTier.ofDimension("minecraft:overworld"));
    }

    @Test
    void higherTiersPayMoreCarins() {
        TestFixture f = fixture();
        ChallengeService service = f.core.challenge();
        Party party = f.state.partyOf(f.alice);
        service.update(party, DAY, false);
        assertTrue(service.bringForward(party, DAY, true).success());
        service.update(party, DAY, true);
        long overworld = service.onKill(party, 10, false);
        service.reachTier(party, ChallengeTier.NETHER, f.alice, "Alice");
        long nether = service.onKill(party, 10, false);
        service.reachTier(party, ChallengeTier.END, f.alice, "Alice");
        long end = service.onKill(party, 10, false);
        assertEquals(7, overworld);
        assertEquals(Math.round(7 * 1.5), nether);
        assertEquals(14, end);
        assertEquals(2.0, service.rewardMultiplier(party));
        assertEquals(2.0, service.bossHealthMultiplier(party));
    }

    @Test
    void tierAndStartDaySurviveSavingLinkingAndSplitting() {
        TestFixture f = fixture();
        ChallengeService service = f.core.challenge();
        Party alice = f.state.partyOf(f.alice);
        Party bob = f.state.partyOf(f.bob);
        service.update(alice, DAY, false);
        service.update(bob, DAY - 5, false);
        service.reachTier(bob, ChallengeTier.NETHER, f.bob, "Bob");

        CaricraftState loaded = StateCodec.read(StateCodec.write(f.state));
        assertEquals(ChallengeTier.NETHER, loaded.partyOf(f.bob).challenge().tier());
        assertEquals(DAY - 5, loaded.partyOf(f.bob).challenge().startDay());

        Party duo = f.formDuo();
        assertEquals(ChallengeTier.NETHER, duo.challenge().tier(), "el dúo se queda con la categoría más alta");
        assertEquals(DAY - 5, duo.challenge().startDay());

        ChallengeState split = new ChallengeState();
        split.copyFrom(duo.challenge());
        assertEquals(ChallengeTier.NETHER, split.tier());
    }
}
