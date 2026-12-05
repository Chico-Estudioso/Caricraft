package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.caritech.Concentrate;
import com.chicoestudioso.caricraft.core.caritech.MinterRules;
import com.chicoestudioso.caricraft.core.caritech.SoulType;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CaritechMachinesTest {
    @Test
    void minterOnlyCollectsAtNight() {
        assertFalse(MinterRules.night(6000));
        assertFalse(MinterRules.night(12_999));
        assertTrue(MinterRules.night(13_000));
        assertTrue(MinterRules.night(18_000 + 24_000 * 5));
        assertFalse(MinterRules.night(23_000));
    }

    @Test
    void minterMintsAboutFiftyCarinsPerDay() {
        long perCarin = 250_000;
        long[] state = {0, 0};
        long total = 0;
        for (int tick = 0; tick < MinterRules.DAY_TICKS; tick++) {
            state = MinterRules.mint(state[0], 512, 1.0, perCarin);
            total += state[1];
        }
        assertEquals(49, total, "512 E/t durante un día son 12.288.000 E: 49 Carins");
        assertEquals(147, MinterRules.cap(512, perCarin, 3), "caben 3 días");
        assertArrayEquals(new long[]{0, 1}, MinterRules.mint(249_744, 256, 1.0, perCarin));
    }

    @Test
    void minterDailyCapKeepsTheEconomy() {
        assertEquals(60, MinterRules.dailyRoom(60, 0));
        assertEquals(10, MinterRules.dailyRoom(60, 50));
        assertEquals(0, MinterRules.dailyRoom(60, 60));
        assertEquals(0, MinterRules.dailyRoom(60, 75));
        assertEquals(Long.MAX_VALUE, MinterRules.dailyRoom(0, 1000), "0 = sin tope");
        // El día cambia cada 24.000 ticks de hora del mundo.
        assertEquals(0, MinterRules.day(23_999));
        assertEquals(1, MinterRules.day(24_000));
        assertEquals(5, MinterRules.day(24_000 * 5 + 18_000));
        // Con cuatro módulos de velocidad (×3) acuñaría 147 al día; con el tope, 60.
        long perCarin = 250_000;
        long[] state = {0, 0};
        long today = 0;
        for (int tick = 0; tick < MinterRules.DAY_TICKS; tick++) {
            state = MinterRules.mint(state[0], 1536, 1.0, perCarin);
            today += Math.min(state[1], MinterRules.dailyRoom(60, today));
        }
        assertEquals(60, today);
    }

    @Test
    void moonChangesTheYield() {
        assertEquals(1.5, MinterRules.moonFactor(0));
        assertEquals(0.5, MinterRules.moonFactor(4));
        assertEquals(1.0, MinterRules.moonFactor(2));
        assertArrayEquals(new long[]{768, 0}, MinterRules.mint(0, 512, 1.5, 250_000));
    }

    @Test
    void concentratesFollowTheEmeraldSellPrice() {
        assertEquals(4, Concentrate.IRON.carins(1, 8), "2 de hierro por una esmeralda: 4 Carins cada uno");
        assertEquals(2, Concentrate.COPPER.carins(1, 8));
        assertEquals(32, Concentrate.DIAMOND.carins(1, 8));
        assertEquals(80, Concentrate.NETHERITE.carins(1, 8));
        assertEquals(1, Concentrate.COAL.carins(1, 8), "6 de carbón por una esmeralda");
        assertEquals("caricraft:concentrate_iron", Concentrate.IRON.itemId());
        assertEquals("c:ores/iron", Concentrate.IRON.oreTag());
        assertEquals("c:raw_materials/iron", Concentrate.IRON.rawTag());
        assertNull(Concentrate.DIAMOND.rawTag());
        assertEquals("c:ores/netherite_scrap", Concentrate.NETHERITE.oreTag());
    }

    @Test
    void soulsBrewTheBestPotionTheyCan() {
        assertNull(SoulType.ZOMBIE.brew(2));
        assertEquals(new SoulType.Brew("minecraft:strength", 3), SoulType.ZOMBIE.brew(5));
        assertEquals(new SoulType.Brew("minecraft:long_strength", 6), SoulType.ZOMBIE.brew(8));
        assertEquals(new SoulType.Brew("minecraft:strong_strength", 9), SoulType.ZOMBIE.brew(20));
        assertEquals(new SoulType.Brew("minecraft:long_invisibility", 6), SoulType.ENDERMAN.brew(64), "sin nivel II");
        assertEquals(new SoulType.Brew("minecraft:strong_healing", 9), SoulType.WITCH.brew(9));
        assertEquals(new SoulType.Brew("minecraft:healing", 3), SoulType.WITCH.brew(8), "la curación no tiene versión larga");
        assertEquals(SoulType.CAVE_SPIDER, SoulType.byEntity("minecraft:cave_spider"));
        assertNull(SoulType.byEntity("minecraft:creeper"));
    }
}
