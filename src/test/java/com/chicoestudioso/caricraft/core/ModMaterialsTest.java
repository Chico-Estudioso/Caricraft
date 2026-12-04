package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.company.CommerceService;
import com.chicoestudioso.caricraft.core.company.Companion;
import com.chicoestudioso.caricraft.core.company.CompanyService;
import com.chicoestudioso.caricraft.core.company.ForeignMerchant;
import com.chicoestudioso.caricraft.core.company.ModMaterials;
import com.chicoestudioso.caricraft.core.company.ModMaterials.Candidate;
import com.chicoestudioso.caricraft.core.company.ModMaterials.Form;
import com.chicoestudioso.caricraft.core.company.ModMaterials.Valued;
import com.chicoestudioso.caricraft.core.company.Profession;
import com.chicoestudioso.caricraft.core.party.Party;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Minerales de otros mods: qué cuenta, cuánto vale y cómo lo tratan los tres mercaderes, sin que se gane revendiendo. */
class ModMaterialsTest {
    /** Lo que hay en las etiquetas con Oritech, más algún mod inventado. */
    private static final List<Candidate> FOUND = List.of(
            new Candidate("oritech:platinum_ingot", Form.INGOT, "platinum", 0),
            new Candidate("oritech:raw_platinum", Form.RAW, "platinum", 0),
            new Candidate("oritech:platinum_ore", Form.ORE, "platinum", 0),
            new Candidate("oritech:deepslate_platinum_ore", Form.ORE, "platinum", 0),
            new Candidate("oritech:platinum_nugget", Form.NUGGET, "platinum", 0),
            new Candidate("oritech:platinum_dust", Form.DUST, "platinum", 0),
            new Candidate("oritech:platinum_block", Form.STORAGE_BLOCK, "platinum", 0),
            new Candidate("oritech:raw_platinum_block", Form.RAW_BLOCK, "platinum", 0),
            new Candidate("oritech:raw_uranium", Form.RAW, "uranium", 0),
            new Candidate("oritech:uranium_dust", Form.DUST, "uranium", 0),
            new Candidate("oritech:uranium_dust_block", Form.DUST_BLOCK, "uranium", 0),
            new Candidate("oritech:nickel_ingot", Form.INGOT, "nickel", 0),
            new Candidate("oritech:steel_ingot", Form.INGOT, "steel", 0),
            new Candidate("oritech:biosteel_ingot", Form.INGOT, "biosteel", 0),
            // El acero biológico también lleva la etiqueta del acero: vale lo menos de los dos.
            new Candidate("oritech:biosteel_ingot", Form.INGOT, "steel", 0),
            new Candidate("oritech:fluxite", Form.GEM, "fluxite", 0),
            new Candidate("oritech:biomass_block", Form.STORAGE_BLOCK, "biomass", 0),
            new Candidate("oritech:plastic_block", Form.STORAGE_BLOCK, "plastic", 0),
            // Un mod inventado: un metal desconocido que se extrae (cuenta) y un polvo que no (no cuenta).
            new Candidate("othermod:zorbium_ingot", Form.INGOT, "zorbium", 2),
            new Candidate("othermod:zorbium_ore", Form.ORE, "zorbium", 2),
            new Candidate("othermod:sawdust", Form.DUST, "wood", 0),
            new Candidate("othermod:flour", Form.DUST, "wheat", 0));

    private static CaricraftConfig.ModMaterialsConfig settings() {
        return new CaricraftConfig.ModMaterialsConfig();
    }

    private static Map<String, Valued> byItem(List<Valued> list) {
        Map<String, Valued> map = new HashMap<>();
        list.forEach(v -> map.put(v.item(), v));
        return map;
    }

    @Test
    void readsTheFormAndMaterialFromTheCommonTags() {
        assertEquals(Optional.of(new ModMaterials.Shape(Form.INGOT, "platinum")), ModMaterials.shape("ingots/platinum"));
        assertEquals(Optional.of(new ModMaterials.Shape(Form.GEM, "fluxite")), ModMaterials.shape("gems/fluxite"));
        assertEquals(Optional.of(new ModMaterials.Shape(Form.RAW, "uranium")), ModMaterials.shape("raw_materials/uranium"));
        assertEquals(Optional.of(new ModMaterials.Shape(Form.ORE, "nickel")), ModMaterials.shape("ores/nickel"));
        assertEquals(Optional.of(new ModMaterials.Shape(Form.NUGGET, "platinum")), ModMaterials.shape("nuggets/platinum"));
        assertEquals(Optional.of(new ModMaterials.Shape(Form.DUST, "electrum")), ModMaterials.shape("dusts/electrum"));
        assertEquals(Optional.of(new ModMaterials.Shape(Form.STORAGE_BLOCK, "steel")), ModMaterials.shape("storage_blocks/steel"));
        assertEquals(Optional.of(new ModMaterials.Shape(Form.RAW_BLOCK, "platinum")), ModMaterials.shape("storage_blocks/raw_platinum"));
        assertEquals(Optional.of(new ModMaterials.Shape(Form.DUST_BLOCK, "uranium")), ModMaterials.shape("storage_blocks/uranium_dust"));
        assertTrue(ModMaterials.shape("ingots").isEmpty(), "la etiqueta de todos los lingotes no dice el material");
        assertTrue(ModMaterials.shape("ingots/").isEmpty());
        assertTrue(ModMaterials.shape("tools/pickaxe").isEmpty());
        assertTrue(ModMaterials.shape("ores/in_ground/stone").isEmpty());
        assertTrue(ModMaterials.shape(null).isEmpty());
    }

    @Test
    void valuesEachFormFromTheMaterialAndSkipsWhatIsNotAMineral() {
        Map<String, Valued> v = byItem(ModMaterials.value(FOUND, settings()));
        assertEquals(6.0, v.get("oritech:platinum_ingot").unit(), 1e-9, "el platino vale el doble que el hierro");
        assertEquals(4.5, v.get("oritech:raw_platinum").unit(), 1e-9);
        assertEquals(6.0, v.get("oritech:platinum_ore").unit(), 1e-9);
        assertEquals(6.0 / 9, v.get("oritech:platinum_nugget").unit(), 1e-9);
        assertEquals(4.2, v.get("oritech:platinum_dust").unit(), 1e-9);
        assertEquals(54.0, v.get("oritech:platinum_block").unit(), 1e-9);
        assertEquals(6.0 * 9 * 0.75, v.get("oritech:raw_platinum_block").unit(), 1e-9);
        assertEquals(3.75, v.get("oritech:raw_uranium").unit(), 1e-9);
        assertEquals(5.0 * 9 * 0.7, v.get("oritech:uranium_dust_block").unit(), 1e-9);
        assertEquals(4.0, v.get("oritech:biosteel_ingot").unit(), 1e-9, "con dos materiales, el menor");
        assertEquals(6.0, v.get("oritech:fluxite").unit(), 1e-9);
        // Desconocido que se extrae: 2 Carins por ser raro (×4).
        assertEquals(8.0, v.get("othermod:zorbium_ingot").unit(), 1e-9);
        assertEquals(8.0, v.get("othermod:zorbium_ore").unit(), 1e-9);
        for (String no : List.of("oritech:biomass_block", "oritech:plastic_block", "othermod:sawdust", "othermod:flour")) {
            assertFalse(v.containsKey(no), no + " no es un mineral");
        }
        assertTrue(ModMaterials.known("platinum"));
        assertFalse(ModMaterials.known("zorbium"));
    }

    @Test
    void theConfigCanChangeValuesExcludeAndTurnItOff() {
        CaricraftConfig.ModMaterialsConfig c = settings();
        c.values.put("platinum", 10.0);
        c.values.put("wood", 0.5);
        c.exclude.add("uranium");
        c.exclude.add("oritech:fluxite");
        c.unknownValue = 1.0;
        Map<String, Valued> v = byItem(ModMaterials.value(FOUND, c));
        assertEquals(10.0, v.get("oritech:platinum_ingot").unit(), 1e-9);
        assertEquals(0.35, v.get("othermod:sawdust").unit(), 1e-9, "con precio en la configuración, cuenta aunque no se extraiga");
        assertFalse(v.containsKey("oritech:raw_uranium"), "material excluido");
        assertFalse(v.containsKey("oritech:fluxite"), "objeto excluido");
        assertEquals(4.0, v.get("othermod:zorbium_ingot").unit(), 1e-9);
        c.enabled = false;
        assertTrue(ModMaterials.value(FOUND, c).isEmpty());
        assertTrue(ModMaterials.value(List.of(), settings()).isEmpty());
    }

    @Test
    void foreignLotsAreRoundAndNeverLetYouProfitFromChangingForms() {
        List<Valued> all = ModMaterials.value(FOUND, settings());
        for (Valued v : all) {
            ForeignMerchant.Lot lot = ModMaterials.lot(v);
            assertTrue(lot.extra());
            assertEquals(v.form().buyable(), lot.buyable(), v.item());
            assertTrue(lot.count() >= 1 && lot.count() <= 64 && Integer.bitCount(lot.count()) == 1, v.item() + " " + lot.count());
            assertTrue(lot.fair() >= 1);
            if (v.unit() <= 15) {
                assertTrue(lot.fair() >= 15 && lot.fair() <= 31, v.item() + " vale " + lot.fair());
            }
        }
        // Sin desventaja (aldea con comerciante): comprar lingotes y venderlos en otra forma nunca da más.
        for (Valued ingot : all) {
            if (!ingot.form().buyable()) {
                continue;
            }
            ForeignMerchant.Lot bought = ModMaterials.lot(ingot);
            double paidPerIngot = ForeignMerchant.buyPrice(bought.fair(), 0) / (double) bought.count();
            assertTrue(paidPerIngot >= ingot.unit() - 1e-9, ingot.item());
            for (Valued other : all) {
                if (!other.material().equals(ingot.material())) {
                    continue;
                }
                ForeignMerchant.Lot sold = ModMaterials.lot(other);
                double paidBackPerIngot = ForeignMerchant.sellPrice(sold.fair(), 0) / (double) sold.count() / other.form().factor();
                assertTrue(paidBackPerIngot <= paidPerIngot + 1e-9, ingot.item() + " → " + other.item());
            }
        }
        Valued platinum = byItem(all).get("oritech:platinum_ingot");
        assertEquals(new ForeignMerchant.Lot("oritech:platinum_ingot", 4, 24, true, true), ModMaterials.lot(platinum));
        assertEquals(42.7, ModMaterials.villagePer64(platinum), 1e-9);
        assertEquals(new CommerceService.Good("oritech:platinum_ingot", 4, 48), ModMaterials.minerGood(platinum));
    }

    @Test
    void theForeignMerchantBuysEverythingButOnlySellsIngotsAndGems() {
        TestFixture f = TestFixture.withMissions(List.of(), c -> c.company.foreign.lots.put("oritech:nickel_ingot",
                new CaricraftConfig.ForeignLot(10, 25)));
        f.core.modMaterials().replace(FOUND);
        Map<String, ForeignMerchant.Lot> lots = f.core.foreign().lots();
        assertTrue(lots.containsKey("minecraft:iron_ingot"), "los de siempre siguen");
        assertFalse(lots.get("minecraft:iron_ingot").extra());
        ForeignMerchant.Lot raw = lots.get("oritech:raw_platinum");
        assertNotNull(raw);
        assertTrue(raw.extra());
        assertFalse(raw.buyable(), "el material en bruto se le vende, no se le compra");
        assertTrue(lots.get("oritech:platinum_ingot").buyable());
        assertEquals(new ForeignMerchant.Lot("oritech:nickel_ingot", 10, 25), lots.get("oritech:nickel_ingot"), "la configuración manda");
        assertFalse(lots.containsKey("oritech:biomass_block"));
        f.core.config().company.modMaterials.enabled = false;
        assertFalse(f.core.foreign().lots().containsKey("oritech:raw_platinum"), "desactivado, solo los de la configuración");
    }

    @Test
    void theVillageMerchantAndBuyerPayForModdedMinerals() {
        TestFixture f = TestFixture.withMissions(List.of());
        CommerceService commerce = f.core.commerce();
        assertFalse(commerce.buys("oritech:platinum_ingot"), "sin buscar en las etiquetas no lo conoce");
        f.core.modMaterials().replace(FOUND);
        assertTrue(commerce.buys("oritech:platinum_ingot"));
        assertTrue(commerce.buys("oritech:raw_uranium"));
        assertFalse(commerce.buys("oritech:biomass_block"));
        assertTrue(commerce.buys("minecraft:wheat"), "y lo de su tabla");
        assertEquals(42.7 * 4 * 1.2, commerce.buyerPrice("oritech:platinum_ingot", 64, 1.2), 1e-9);
        assertEquals(42.7 / 2, f.core.town().price("oritech:platinum_ingot", 32), 1e-9);
        assertEquals(3.0, f.core.town().price("minecraft:wheat", 64), 1e-9);
        assertEquals(0, f.core.town().price("oritech:biomass_block", 64), 1e-9);
        Map<String, Double> modded = commerce.moddedVillagePrices();
        assertEquals(42.7, modded.get("oritech:platinum_ingot"), 1e-9);
        assertFalse(modded.containsKey("minecraft:wheat"));
        // La tabla del comerciante manda sobre el precio estimado.
        f.core.config().company.merchantPrices.put("oritech:platinum_ingot", 99.0);
        assertEquals(99.0, f.core.town().price("oritech:platinum_ingot", 64), 1e-9);
        assertFalse(commerce.moddedVillagePrices().containsKey("oritech:platinum_ingot"));
    }

    @Test
    void theMinerAddsUpToTwoModdedIngotsOrGemsToHisStall() {
        TestFixture f = TestFixture.withMissions(List.of());
        Party party = f.state.partyOf(f.alice);
        f.core.company().foundVillage(party, "Villa Cari", "minecraft:overworld", 0, 64, 0, 0);
        f.give(f.alice, 5000);
        ActionResult[] hired = new ActionResult[1];
        Companion miner = f.core.company().hire(party, new Random(1), hired);
        CompanyService.addHearts(miner, 20);
        assertTrue(f.core.company().setProfession(party, miner.id(), Profession.MINER).success());
        Companion farmer = f.core.company().hire(party, new Random(2), hired);
        CompanyService.addHearts(farmer, 20);
        assertTrue(f.core.company().setProfession(party, farmer.id(), Profession.FARMER).success());
        CommerceService commerce = f.core.commerce();
        assertEquals(CommerceService.stall(miner, 10), commerce.goods(miner, 10), "sin minerales de otros mods, lo de siempre");

        f.core.modMaterials().replace(FOUND);
        Map<String, Valued> valued = byItem(f.core.modMaterials().valued(f.core.config().company.modMaterials));
        for (long day = 10; day < 20; day++) {
            List<CommerceService.Good> base = CommerceService.stall(miner, day);
            List<CommerceService.Good> goods = commerce.goods(miner, day);
            assertEquals(base, goods.subList(0, base.size()), "lo suyo primero, en el mismo orden");
            assertEquals(CommerceService.MODDED_MINER_GOODS, goods.size() - base.size());
            assertEquals(goods, commerce.goods(miner, day), "el mismo día, lo mismo");
            for (CommerceService.Good g : goods.subList(base.size(), goods.size())) {
                Valued v = valued.get(g.item());
                assertNotNull(v, g.item());
                assertTrue(v.form().buyable(), "solo lingotes y gemas: " + g.item());
                // Con el descuento máximo sigue costando más que en el mercader extranjero.
                ForeignMerchant.Lot lot = ModMaterials.lot(v);
                assertTrue(CommerceService.price(g, CommerceService.MAX_DISCOUNT) > ForeignMerchant.buyPrice(lot.fair(), 0), g.item());
            }
            assertEquals(CommerceService.stall(farmer, day), commerce.goods(farmer, day), "los demás oficios no cambian");
        }
        // Se compra como lo demás del puesto.
        List<CommerceService.Good> goods = commerce.goods(miner, 10);
        int last = goods.size() - 1;
        CommerceService.Good[] bought = new CommerceService.Good[1];
        assertTrue(commerce.buyGood(party, miner, last, 1, 10, bought).success());
        assertEquals(goods.get(last), bought[0]);
        f.core.config().company.modMaterials.minerStall = false;
        assertEquals(CommerceService.stall(miner, 10), commerce.goods(miner, 10));
    }

    @Test
    void cachedValuesFollowTheConfigAndTheScan() {
        ModMaterials materials = new ModMaterials();
        CaricraftConfig.ModMaterialsConfig c = settings();
        assertNull(materials.find("oritech:platinum_ingot", c));
        materials.replace(FOUND);
        assertEquals(6.0, materials.find("oritech:platinum_ingot", c).unit(), 1e-9);
        c.values.put("platinum", 7.0);
        assertEquals(7.0, materials.find("oritech:platinum_ingot", c).unit(), 1e-9, "se rehace al cambiar la configuración");
        materials.replace(List.of());
        assertNull(materials.find("oritech:platinum_ingot", c), "y al volver a buscar en las etiquetas");
        assertEquals(List.of(), materials.candidates());
    }
}
