package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.core.xp.XpBank;
import com.chicoestudioso.caricraft.core.xp.XpMath;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class XpBankTest {
    @Test
    void levelsAndPointsMatchMinecraft() {
        assertEquals(0, XpMath.pointsForLevel(0));
        assertEquals(7, XpMath.pointsForLevel(1));
        assertEquals(160, XpMath.pointsForLevel(10));
        assertEquals(352, XpMath.pointsForLevel(16));
        assertEquals(394, XpMath.pointsForLevel(17));
        assertEquals(1395, XpMath.pointsForLevel(30));
        assertEquals(1507, XpMath.pointsForLevel(31));
        assertEquals(1628, XpMath.pointsForLevel(32));
        assertEquals(5345, XpMath.pointsForLevel(50));
        // Las fórmulas cuadran con sumar nivel a nivel.
        long sum = 0;
        for (int level = 0; level < 200; level++) {
            assertEquals(sum, XpMath.pointsForLevel(level), "nivel " + level);
            sum += XpMath.neededForNext(level);
        }
        assertEquals(30, XpMath.levelOf(1395));
        assertEquals(29, XpMath.levelOf(1394));
        assertEquals(0, XpMath.levelOf(6));
        assertEquals(XpMath.MAX_LEVEL, XpMath.levelOf(Long.MAX_VALUE));
        assertTrue(XpMath.pointsForLevel(XpMath.MAX_LEVEL) < Integer.MAX_VALUE, "cabe en lo que guarda el juego");
        assertEquals(1395 + 56, XpMath.total(30, 0.5f));
        assertEquals(1395 + 111, XpMath.total(30, 1f), "la barra llena nunca pasa al nivel siguiente");
    }

    @Test
    void depositingAndWithdrawingNeverLosesPoints() {
        XpBank bank = new XpBank();
        long max = 1_000_000;
        // Nivel 30 justo: guardar un nivel baja al 29.
        long player = XpMath.pointsForLevel(30);
        long take = bank.depositAmount(player, "1", max);
        assertEquals(XpMath.pointsForLevel(30) - XpMath.pointsForLevel(29), take);
        // Con la barra a medias, el primer nivel es lo que lleva del actual.
        long half = XpMath.total(30, 0.5f);
        assertEquals(56, bank.depositAmount(half, "1", max));
        assertEquals(half - XpMath.pointsForLevel(21), bank.depositAmount(half, "10", max));
        assertEquals(half, bank.depositAmount(half, "all", max));
        assertEquals(0, bank.depositAmount(0, "all", max));
        assertEquals(0, bank.depositAmount(half, "-3", max));
        assertEquals(0, bank.depositAmount(half, "nada", max));

        // Guardar 50 niveles y sacarlos empezando de 0 da los mismos puntos.
        bank.deposit(XpMath.pointsForLevel(50));
        assertEquals(XpMath.pointsForLevel(30), bank.withdrawAmount(0, "to30", Long.MAX_VALUE));
        assertEquals(XpMath.pointsForLevel(1), bank.withdrawAmount(0, "1", Long.MAX_VALUE));
        assertEquals(XpMath.pointsForLevel(50), bank.withdrawAmount(0, "all", Long.MAX_VALUE));
        assertEquals(0, bank.withdrawAmount(XpMath.pointsForLevel(31), "to30", Long.MAX_VALUE), "ya tiene el 30");
        assertEquals(XpMath.pointsForLevel(50), bank.withdraw(bank.withdrawAmount(0, "all", Long.MAX_VALUE)));
        assertEquals(0, bank.points());
        assertEquals(XpMath.pointsForLevel(50), bank.deposited());
        assertEquals(XpMath.pointsForLevel(50), bank.withdrawn());

        // El tope del banco y el del jugador.
        bank.deposit(900);
        assertEquals(100, bank.depositAmount(5000, "all", 1000));
        assertEquals(0, bank.depositAmount(5000, "all", 900));
        assertEquals(50, bank.withdrawAmount(950, "all", 1000));
    }

    @Test
    void theDuoSharesTheBankAndSplitsItWhenLeaving() {
        TestFixture f = TestFixture.withMissions(List.of());
        f.state.partyOf(f.alice).xpBank().deposit(1000);
        f.state.partyOf(f.bob).xpBank().deposit(500);
        Party duo = f.formDuo();
        assertEquals(1500, duo.xpBank().points());
        f.core.parties().requestLeave(f.state, f.bob);
        assertTrue(f.core.parties().confirmLeave(f.state, f.bob).success());
        assertEquals(750, f.state.partyOf(f.alice).xpBank().points());
        assertEquals(750, f.state.partyOf(f.bob).xpBank().points());
    }
}
