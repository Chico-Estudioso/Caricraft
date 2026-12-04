package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.company.ForeignMerchant;
import com.chicoestudioso.caricraft.core.party.Party;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ForeignMerchantTest {
    @Test
    void chargesTenPercentMoreAndPaysTheFairPriceUntilTheVillageHasAMerchant() {
        TestFixture f = TestFixture.withMissions(List.of());
        ForeignMerchant merchant = f.core.foreign();
        assertEquals(10, merchant.penalty(false));
        assertEquals(0, merchant.penalty(true), "con mercado y comerciante en la aldea, precio justo");
        assertEquals(0, merchant.sellPenalty(false), "al venderle paga el precio justo");
        assertEquals(0, merchant.sellPenalty(true));
        // Comprar cuesta más y vender paga menos (redondeando siempre a favor del mercader).
        assertEquals(27, ForeignMerchant.buyPrice(24, 10));
        assertEquals(21, ForeignMerchant.sellPrice(24, 10));
        assertEquals(50, ForeignMerchant.buyPrice(45, 10));
        assertEquals(40, ForeignMerchant.sellPrice(45, 10));
        assertEquals(1, ForeignMerchant.sellPrice(1, 10), "nunca paga 0");
        assertEquals(24, ForeignMerchant.buyPrice(24, 0));
        assertEquals(24, ForeignMerchant.sellPrice(24, 0));
        // Ningún lote deja comprar y vender con ganancia, ni siquiera sin desventaja.
        for (ForeignMerchant.Lot lot : merchant.lots().values()) {
            assertTrue(ForeignMerchant.buyPrice(lot.fair(), 10) > ForeignMerchant.sellPrice(lot.fair(), 10), lot.item());
            assertTrue(ForeignMerchant.buyPrice(lot.fair(), 0) >= ForeignMerchant.sellPrice(lot.fair(), 0), lot.item());
            // Lo de serie: compra con el 10 % y paga el precio justo.
            assertTrue(ForeignMerchant.buyPrice(lot.fair(), 10) > ForeignMerchant.sellPrice(lot.fair(), 0), lot.item());
        }
        assertTrue(merchant.lots().containsKey("minecraft:diamond"));
        assertTrue(merchant.lots().containsKey("minecraft:raw_iron"));
    }

    @Test
    void theVillageCanTurnOffTheFairPriceAndTheConfigCanChangeTheMargin() {
        TestFixture f = TestFixture.withMissions(List.of(), c -> {
            c.company.foreign.penaltyPercent = 25;
            c.company.foreign.sellPenaltyPercent = 15;
            c.company.foreign.villageMerchantRemovesPenalty = false;
        });
        assertEquals(25, f.core.foreign().penalty(false));
        assertEquals(25, f.core.foreign().penalty(true));
        assertEquals(15, f.core.foreign().sellPenalty(false));
        assertEquals(15, f.core.foreign().sellPenalty(true));
    }

    @Test
    void salesPayTheDuoWalletUpToADailyCap() {
        TestFixture f = TestFixture.withMissions(List.of(), c -> c.company.foreign.dailySellCap = 100);
        Party party = f.formDuo();
        ForeignMerchant merchant = f.core.foreign();
        long start = party.wallet().balance();
        assertEquals(100, merchant.room(party, 5));
        // 3 lotes a 21: caben 63.
        assertEquals(3, merchant.sellableLots(party, 5, 21, 3));
        assertTrue(merchant.paySale(party, "minecraft:iron_ingot", 3, 21, 5).success());
        assertEquals(start + 63, party.wallet().balance());
        assertEquals(37, merchant.room(party, 5));
        // Solo cabe uno más; pagar más del tope se rechaza.
        assertEquals(1, merchant.sellableLots(party, 5, 21, 10));
        assertFalse(merchant.paySale(party, "minecraft:iron_ingot", 2, 21, 5).success());
        assertEquals(start + 63, party.wallet().balance());
        // Al día siguiente vuelve a pagar.
        assertEquals(100, merchant.room(party, 6));
        assertEquals(4, merchant.sellableLots(party, 6, 21, 4));
        assertTrue(merchant.paySale(party, "minecraft:iron_ingot", 4, 21, 6).success());
        assertEquals(84, merchant.soldToday(party, 6));
    }

    @Test
    void buyingNeedsTheMoneyAndSellingDoesNotCountForTheBankBonus() {
        TestFixture f = TestFixture.withMissions(List.of());
        Party party = f.formDuo();
        ForeignMerchant merchant = f.core.foreign();
        long balance = party.wallet().balance();
        assertEquals("caricraft.result.insufficient_funds",
                merchant.chargeBuy(party, "minecraft:diamond", 1, balance + 50).key());
        f.give(f.alice, 1000);
        balance = party.wallet().balance();
        assertTrue(merchant.chargeBuy(party, "minecraft:diamond", 2, 50).success());
        assertEquals(balance - 100, party.wallet().balance());
        // Con el banco de la aldea, vender al mercader no suma el +2 % (no hay bucle de comprar y vender).
        f.core.economy().setIncomeBonus(w -> 0.02);
        long before = party.wallet().balance();
        merchant.paySale(party, "minecraft:diamond", 2, 50, 1);
        assertEquals(before + 100, party.wallet().balance());
    }

    @Test
    void lotsFromTheConfigAreValidated() {
        CaricraftConfig config = new CaricraftConfig();
        config.company.foreign.lots.put("minecraft:dirt", new CaricraftConfig.ForeignLot(0, 5));
        config.company.foreign.lots.put("minecraft:stone", new CaricraftConfig.ForeignLot(64, -1));
        config.company.foreign.penaltyPercent = 400;
        config = config.validated();
        assertFalse(config.company.foreign.lots.containsKey("minecraft:dirt"));
        assertFalse(config.company.foreign.lots.containsKey("minecraft:stone"));
        assertEquals(90, config.company.foreign.penaltyPercent);
    }
}
