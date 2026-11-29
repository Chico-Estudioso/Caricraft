package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.elite.EliteCatalog;
import com.chicoestudioso.caricraft.core.elite.EliteOffer;
import com.chicoestudioso.caricraft.core.elite.EliteShopService;
import com.chicoestudioso.caricraft.core.party.Party;
import com.chicoestudioso.caricraft.core.shop.AppCatalog;
import com.chicoestudioso.caricraft.core.shop.ShopItem;
import com.chicoestudioso.caricraft.core.shop.ShopService;
import com.chicoestudioso.caricraft.server.StateCodec;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tienda Élite: catálogo, app de 3.000 Carins, límite semanal, reembolso y persistencia. */
class EliteShopTest {
    private static final long WEEK = 7 * 86_400_000L;

    private static EliteCatalog defaultCatalog() {
        try (Reader reader = new InputStreamReader(Objects.requireNonNull(
                EliteShopTest.class.getResourceAsStream("/caricraft/default_elite.json")), StandardCharsets.UTF_8)) {
            return EliteCatalog.fromJson(reader, item -> true, ench -> true);
        } catch (java.io.IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private static TestFixture withShop() {
        TestFixture f = TestFixture.withMissions(List.of());
        f.core.elite().setCatalog(defaultCatalog());
        return f;
    }

    /** El dúo ya tiene todas las apps de pago salvo la Élite (sin pagarlas: no es lo que se prueba). */
    static void ownOtherApps(TestFixture f) {
        Party party = f.state.partyOf(f.alice);
        for (ShopItem item : f.core.shop().catalog().all()) {
            if (ShopService.isPaidPartyApp(item) && !item.id().equals(AppCatalog.ELITE)) {
                party.ownedApps().add(item.id());
            }
        }
    }

    static void buyApp(TestFixture f) {
        ownOtherApps(f);
        f.give(f.alice, 20_000);
        assertTrue(f.core.shop().buy(f.state, f.alice, AppCatalog.ELITE).success());
    }

    @Test
    void defaultCatalogIsBigAndCoversEveryCategory() {
        EliteCatalog catalog = defaultCatalog();
        assertTrue(catalog.offers().size() >= 60, "artículos: " + catalog.offers().size());
        assertEquals(List.of(), catalog.rejected());
        for (String category : EliteCatalog.CATEGORIES) {
            assertTrue(catalog.offers().stream().anyMatch(o -> o.category().equals(category)), category);
        }
        EliteOffer sword = catalog.get("espada_netherita");
        assertEquals("minecraft:netherite_sword", sword.item());
        assertEquals(5, sword.enchantments().get("minecraft:sharpness"));
        assertEquals(1, sword.enchantments().get("minecraft:mending"));
        // El orden de los encantamientos se conserva para mostrarlos.
        assertEquals("minecraft:sharpness", sword.enchantments().keySet().iterator().next());
        assertTrue(catalog.offers().stream().filter(o -> o.category().equals(EliteOffer.BOOKS))
                .allMatch(o -> o.item().equals("minecraft:enchanted_book") && o.enchantments().size() == 1));
    }

    @Test
    void unknownItemsAndEnchantmentsAreDropped() {
        EliteCatalog catalog = EliteCatalog.of(List.of(
                new EliteOffer("bueno", "equipo", "minecraft:diamond_sword", 1, 100, 1, Map.of("minecraft:sharpness", 5)),
                new EliteOffer("sin_objeto", "recursos", "mod:inexistente", 1, 100, 0, Map.of()),
                new EliteOffer("sin_encanto", "equipo", "minecraft:bow", 1, 100, 0, Map.of("mod:inventado", 1)),
                new EliteOffer("bueno", "recursos", "minecraft:stone", 1, 100, 0, Map.of())),
                item -> !item.startsWith("mod:"), ench -> !ench.startsWith("mod:"));
        assertEquals(1, catalog.offers().size());
        assertEquals(3, catalog.rejected().size());
    }

    @Test
    void theAppCostsThreeThousandAndUnlocksTheShop() {
        TestFixture f = withShop();
        assertEquals(3000, f.core.shop().catalog().get(AppCatalog.ELITE).orElseThrow().price());
        assertEquals("caricraft.result.app_locked",
                f.core.elite().buy(f.state, f.alice, "granel_hierro", offer -> { }).key());
        f.give(f.alice, 3000);
        ownOtherApps(f);
        assertTrue(f.core.shop().buy(f.state, f.alice, AppCatalog.ELITE).success());
        assertEquals(0, f.balance(f.alice));
        assertTrue(f.core.elite().hasApp(f.state.partyOf(f.alice)));
    }

    @Test
    void theAppNeedsEveryOtherAppFirst() {
        TestFixture f = withShop();
        Party party = f.state.partyOf(f.alice);
        ShopItem elite = f.core.shop().catalog().get(AppCatalog.ELITE).orElseThrow();
        f.give(f.alice, 50_000);
        // Sin apps: faltan todas las de pago (y ninguna gratuita ni «próximamente»).
        List<String> missing = f.core.shop().missingRequirements(party, elite);
        assertTrue(missing.size() >= 8, "faltan: " + missing);
        assertTrue(missing.containsAll(List.of(AppCatalog.CHRONICLES, AppCatalog.SAVINGS, AppCatalog.CARIBOX)), missing.toString());
        assertFalse(missing.contains(AppCatalog.ELITE));
        assertFalse(missing.contains(AppCatalog.MISSIONS));
        var refused = f.core.shop().buy(f.state, f.alice, AppCatalog.ELITE);
        assertEquals("caricraft.result.elite_needs_apps", refused.key());
        assertEquals(List.of(String.valueOf(missing.size())), refused.args());
        assertEquals(50_000, f.balance(f.alice));
        // Comprando las demás de verdad (con su precio) se va abriendo hasta que solo falta la última.
        for (int i = 0; i < missing.size() - 1; i++) {
            assertTrue(f.core.shop().buy(f.state, f.alice, missing.get(i)).success(), missing.get(i));
        }
        assertEquals(List.of(missing.get(missing.size() - 1)), f.core.shop().missingRequirements(party, elite));
        assertFalse(f.core.shop().buy(f.state, f.alice, AppCatalog.ELITE).success());
        assertTrue(f.core.shop().buy(f.state, f.alice, missing.get(missing.size() - 1)).success());
        assertTrue(f.core.shop().requirementsMet(party, elite));
        assertTrue(f.core.shop().buy(f.state, f.alice, AppCatalog.ELITE).success());
    }

    @Test
    void onceBoughtItNeverLocksAgainWhenNewAppsAppear() {
        TestFixture f = withShop();
        buyApp(f);
        Party party = f.state.partyOf(f.alice);
        // Una actualización futura añade una app nueva de pago.
        f.core.shop().catalog().register(new ShopItem("app_futura", ShopItem.Kind.APP, ShopItem.Ownership.PARTY, 900, false, false,
                List.of(), "minecraft:clock", 0xFF00FF00));
        ShopItem elite = f.core.shop().catalog().get(AppCatalog.ELITE).orElseThrow();
        assertEquals(List.of("app_futura"), f.core.shop().missingRequirements(party, elite));
        // Sigue siendo suya: la tienda funciona y no se puede volver a comprar.
        assertTrue(f.core.elite().hasApp(party));
        assertEquals("caricraft.result.already_owned", f.core.shop().buy(f.state, f.alice, AppCatalog.ELITE).key());
        assertTrue(f.core.elite().buy(f.state, f.alice, "granel_hierro", offer -> { }).success());
        // Un dúo nuevo, en cambio, necesita también la app nueva.
        f.core.shop().catalog().register(new ShopItem("app_proxima", ShopItem.Kind.APP, ShopItem.Ownership.PARTY, 900, false, true,
                List.of(), "minecraft:clock", 0xFF00FF00));
        assertFalse(f.core.shop().missingRequirements(f.state.partyOf(f.carol), elite).contains("app_proxima"));
        assertTrue(f.core.shop().missingRequirements(f.state.partyOf(f.carol), elite).contains("app_futura"));
    }

    @Test
    void limitedOffersResetEveryWeekAndUnlimitedNever() {
        TestFixture f = withShop();
        buyApp(f);
        EliteShopService elite = f.core.elite();
        List<EliteOffer> given = new ArrayList<>();
        long before = f.balance(f.alice);
        assertTrue(elite.buy(f.state, f.alice, "espada_netherita", given::add).success());
        assertEquals(before - 4500, f.balance(f.alice));
        assertEquals("espada_netherita", given.get(0).id());
        assertEquals("caricraft.result.elite_sold_out", elite.buy(f.state, f.alice, "espada_netherita", given::add).key());

        Party party = f.state.partyOf(f.alice);
        EliteOffer logs = elite.catalog().get("granel_troncos");
        assertEquals(-1, elite.stockLeft(party, elite.week(), logs));
        assertTrue(elite.buy(f.state, f.alice, "granel_troncos", given::add).success());
        assertTrue(elite.buy(f.state, f.alice, "granel_troncos", given::add).success());

        f.clock.advance(WEEK);
        f.give(f.alice, 5000);
        assertTrue(elite.buy(f.state, f.alice, "espada_netherita", given::add).success());
        assertEquals(4, party.stat(EliteShopService.STAT_PURCHASES));
    }

    @Test
    void failuresDoNotChargeOrCountTheStock() {
        TestFixture f = withShop();
        f.give(f.alice, 3000);
        ownOtherApps(f);
        assertTrue(f.core.shop().buy(f.state, f.alice, AppCatalog.ELITE).success());
        EliteShopService elite = f.core.elite();
        assertEquals("caricraft.result.insufficient_funds", elite.buy(f.state, f.alice, "especial_faro", offer -> { }).key());
        f.give(f.alice, 10_000);
        long before = f.balance(f.alice);
        assertEquals("caricraft.result.internal_error", elite.buy(f.state, f.alice, "especial_faro", offer -> {
            throw new IllegalStateException("inventario roto");
        }).key());
        assertEquals(before, f.balance(f.alice));
        Party party = f.state.partyOf(f.alice);
        assertEquals(1, elite.stockLeft(party, elite.week(), elite.catalog().get("especial_faro")));
        assertEquals("caricraft.result.offer_expired", elite.buy(f.state, f.alice, "no_existe", offer -> { }).key());
    }

    @Test
    void priceMultiplierAndPersistence() {
        TestFixture f = new TestFixture();
        f.config.elite.priceMultiplier = 0.5;
        f.core = new CaricraftCore(f.state, f.config, TestFixture.defaultCatalog(true), f.clock);
        f.core.onPlayerJoin(f.alice, "Alice");
        f.core.elite().setCatalog(defaultCatalog());
        buyApp(f);
        long before = f.balance(f.alice);
        assertTrue(f.core.elite().buy(f.state, f.alice, "especial_totem", offer -> { }).success());
        assertEquals(before - 750, f.balance(f.alice));

        CaricraftState loaded = StateCodec.read(StateCodec.write(f.state));
        Party party = loaded.partyOf(f.alice);
        assertFalse(party.elitePurchases().isEmpty());
        assertTrue(party.ownedApps().contains(AppCatalog.ELITE));
        assertNotNull(party.elitePurchases().get(f.core.elite().week() + ":especial_totem"));
    }
}
