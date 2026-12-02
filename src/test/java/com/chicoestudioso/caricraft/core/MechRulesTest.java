package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.mech.MechData;
import com.chicoestudioso.caricraft.core.mech.MechKind;
import com.chicoestudioso.caricraft.core.mech.MechRarity;
import com.chicoestudioso.caricraft.core.mech.MechRules;
import com.chicoestudioso.caricraft.core.mech.MechStat;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MechRulesTest {
    @Test
    void costsGrowAndStayModerate() {
        assertEquals(3, MechRules.cost(1));
        assertEquals(22, MechRules.cost(10));
        assertEquals(62, MechRules.cost(20));
        assertEquals(62, MechRules.cost(25), "por encima del 20 cuesta como el 20");
        assertEquals(109, MechRules.totalCost(10));
        int total = MechRules.totalCost(20);
        assertTrue(total > 500 && total < 560, "del 1 al 20 son unos 530 orbes: " + total);
        assertEquals(1, MechRules.rerollCost(0));
        assertEquals(4, MechRules.rerollCost(3));
        assertEquals(21, MechRules.refund(43), "se devuelve la mitad hacia abajo");
    }

    @Test
    void rarityImprovesWithLevel() {
        for (int level = 1; level <= MechRules.MAX_LEVEL; level++) {
            int[] w = MechRules.rarityPermille(level);
            assertEquals(1000, w[0] + w[1] + w[2] + w[3]);
            assertTrue(w[0] > 0);
        }
        assertEquals(0, MechRules.rarityPermille(1)[2], "sin épicas al principio");
        assertEquals(0, MechRules.rarityPermille(9)[3], "sin legendarias antes del 10");
        assertTrue(MechRules.rarityPermille(20)[3] >= 140);
        assertTrue(MechRules.rarityPermille(20)[0] < MechRules.rarityPermille(1)[0]);
    }

    @Test
    void kindsComeFromItemIds() {
        assertEquals(MechKind.SWORD, MechKind.ofItem("minecraft:iron_sword"));
        assertEquals(MechKind.PICKAXE, MechKind.ofItem("minecraft:netherite_pickaxe"));
        assertEquals(MechKind.AXE, MechKind.ofItem("minecraft:diamond_axe"));
        assertEquals(MechKind.BOW, MechKind.ofItem("minecraft:bow"));
        assertEquals(MechKind.MACE, MechKind.ofItem("minecraft:mace"));
        assertEquals(MechKind.SWORD, MechKind.ofItem("othermod:ruby_sword"));
        assertEquals(MechKind.CHESTPLATE, MechKind.ofItem("minecraft:diamond_chestplate"));
        assertEquals(MechKind.HELMET, MechKind.ofItem("minecraft:turtle_helmet"));
        assertEquals(MechKind.LEGGINGS, MechKind.ofItem("minecraft:netherite_leggings"));
        assertEquals(MechKind.BOOTS, MechKind.ofItem("othermod:ruby_boots"));
        assertNull(MechKind.ofItem("minecraft:elytra"), "los élitros no son armadura mecanizable");
        assertNull(MechKind.ofItem("minecraft:totem_of_undying"));
    }

    @Test
    void armorHasItsOwnStats() {
        for (MechKind kind : new MechKind[]{MechKind.HELMET, MechKind.CHESTPLATE, MechKind.LEGGINGS, MechKind.BOOTS}) {
            assertTrue(kind.armor(), kind.id());
            Set<MechStat> pool = MechStat.poolFor(kind);
            assertTrue(pool.containsAll(Set.of(MechStat.ARMOR, MechStat.TOUGHNESS, MechStat.MAX_HEALTH, MechStat.KNOCKBACK_RESISTANCE,
                    MechStat.CHALLENGE_DEFENSE, MechStat.REFLECT, MechStat.DURABILITY)), kind.id());
            assertFalse(pool.contains(MechStat.DAMAGE) || pool.contains(MechStat.CRIT) || pool.contains(MechStat.MINING_SPEED), kind.id());
            assertTrue(pool.size() >= MechRules.OPTIONS, kind.id());
        }
        assertTrue(MechStat.poolFor(MechKind.BOOTS).contains(MechStat.MOVE_SPEED), "velocidad solo en botas");
        assertFalse(MechStat.poolFor(MechKind.CHESTPLATE).contains(MechStat.MOVE_SPEED));
        assertFalse(MechKind.SWORD.armor());
        assertFalse(MechStat.poolFor(MechKind.SWORD).contains(MechStat.ARMOR), "las armas no tienen estadísticas de armadura");
        // Las defensas que calcula el servidor tienen tope de conjunto por debajo de la suma de 4 piezas al máximo.
        assertTrue(MechStat.SET_CAPS.get(MechStat.CHALLENGE_DEFENSE) < 4 * MechStat.CHALLENGE_DEFENSE.cap());
        assertTrue(MechStat.SET_CAPS.get(MechStat.REFLECT) < 4 * MechStat.REFLECT.cap());
    }

    @Test
    void poolsMatchTheTool() {
        Set<MechStat> sword = MechStat.poolFor(MechKind.SWORD);
        assertTrue(sword.contains(MechStat.DAMAGE));
        assertTrue(sword.contains(MechStat.ARMOR_PIERCE));
        assertFalse(sword.contains(MechStat.MINING_SPEED));
        Set<MechStat> pick = MechStat.poolFor(MechKind.PICKAXE);
        assertTrue(pick.contains(MechStat.MINING_SPEED));
        assertFalse(pick.contains(MechStat.CRIT));
        assertTrue(pick.contains(MechStat.DURABILITY));
        Set<MechStat> bow = MechStat.poolFor(MechKind.BOW);
        assertTrue(bow.contains(MechStat.ARROW_SAVE));
        assertTrue(bow.contains(MechStat.CRIT));
        assertFalse(bow.contains(MechStat.DAMAGE));
        Set<MechStat> axe = MechStat.poolFor(MechKind.AXE);
        assertTrue(axe.contains(MechStat.DAMAGE) && axe.contains(MechStat.MINING_SPEED));
    }

    @Test
    void infuseRerollAndChoose() {
        MechData data = new MechData("id", "owner", MechKind.SWORD);
        Random random = new Random(7);
        assertFalse(MechRules.infuse(data, 2, random).result().success(), "faltan orbes");
        MechRules.Outcome paid = MechRules.infuse(data, 10, random);
        assertTrue(paid.result().success());
        assertEquals(3, paid.orbs());
        assertEquals(3, data.pending.size());
        assertEquals(3, new HashSet<>(data.pending.stream().map(p -> MechData.parse(p).stat()).toList()).size(), "distintas");
        assertFalse(MechRules.infuse(data, 10, random).result().success(), "hay que elegir antes");
        MechRules.Outcome reroll = MechRules.reroll(data, 10, random);
        assertEquals(1, reroll.orbs());
        assertEquals(2, MechRules.reroll(data, 10, random).orbs());
        assertEquals(6, data.spent);
        String chosen = data.pending.get(1);
        assertTrue(MechRules.choose(data, 1).success());
        assertEquals(1, data.level);
        assertEquals(List.of(chosen), data.picks);
        assertTrue(data.pending.isEmpty());
        assertEquals(0, data.rerolls);
        assertFalse(MechRules.choose(data, 0).success());
        assertEquals(3, MechRules.refund(data.spent));
    }

    @Test
    void capsAreRespectedAndCappedStatsAreNotOffered() {
        MechData data = new MechData("id", "owner", MechKind.SWORD);
        for (int i = 0; i < 10; i++) {
            data.picks.add("damage:legendary");
        }
        assertEquals(12.0, data.total(MechStat.DAMAGE), 1e-9);
        Random random = new Random(1);
        for (int i = 0; i < 50; i++) {
            for (String option : MechRules.offer(random, data, 20)) {
                assertTrue(!option.startsWith("damage:"), "el daño ya está en su tope");
            }
        }
    }

    @Test
    void maxLevelStopsInfusions() {
        MechData data = new MechData("id", "owner", MechKind.PICKAXE);
        data.level = MechRules.MAX_LEVEL;
        assertFalse(MechRules.infuse(data, 999, new Random()).result().success());
        assertEquals(MechRarity.COMMON, MechRarity.byId("common"));
        assertTrue(MechRules.slotFree("", "abc"));
        assertTrue(MechRules.slotFree("abc", "abc"));
        assertFalse(MechRules.slotFree("abc", ""));
    }
}
