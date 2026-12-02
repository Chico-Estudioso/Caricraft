package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.challenge.ChallengeTier;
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

    /** Tienda Élite de pago y con bloqueos por categoría (como antes de la v4 de la configuración). */
    private static TestFixture withShop() {
        TestFixture f = TestFixture.withMissions(List.of(), config -> {
            config.elite.unlockedFromStart = false;
            config.elite.tierGating = true;
        });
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

    /** El dúo ha llegado al End: todo a la venta. */
    static void reachEnd(TestFixture f) {
        f.core.challenge().setTier(f.state.partyOf(f.alice), ChallengeTier.END);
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
    void tiersFollowTheChallengeCategory() {
        TestFixture f = withShop();
        buyApp(f);
        EliteShopService elite = f.core.elite();
        Party party = f.state.partyOf(f.alice);
        assertEquals(0, elite.unlockedTier(party));
        // Superficie: lo básico sí; lo del Infierno y del Fin, no (y no cobra nada).
        assertTrue(elite.buy(f.state, f.alice, "espada_hierro", offer -> { }).success());
        long before = f.balance(f.alice);
        assertEquals("caricraft.result.elite_tier_locked", elite.buy(f.state, f.alice, "pocion_resistencia_fuego", offer -> { }).key());
        assertEquals("caricraft.result.elite_tier_locked", elite.buy(f.state, f.alice, "especial_totem", offer -> { }).key());
        assertEquals(before, f.balance(f.alice));
        // Infierno: abre lo del Nether, el Fin sigue cerrado.
        f.core.challenge().reachTier(party, ChallengeTier.NETHER, f.alice, "Alice");
        assertEquals(1, elite.unlockedTier(party));
        assertTrue(elite.buy(f.state, f.alice, "pocion_resistencia_fuego", offer -> { }).success());
        assertEquals("caricraft.result.elite_tier_locked", elite.buy(f.state, f.alice, "especial_totem", offer -> { }).key());
        // Sin bloqueo por niveles (o sin categorías del desafío), todo abierto.
        f.config.elite.tierGating = false;
        assertEquals(2, elite.unlockedTier(party));
        f.config.elite.tierGating = true;
        f.config.challenge.tiers = false;
        assertEquals(2, elite.unlockedTier(party));
    }

    @Test
    void theCatalogIsBalancedByTier() {
        EliteCatalog catalog = defaultCatalog();
        for (String category : EliteCatalog.CATEGORIES) {
            for (String tier : EliteOffer.TIERS) {
                assertTrue(catalog.offers().stream().anyMatch(o -> o.category().equals(category) && o.tier().equals(tier)),
                        category + " sin artículos de " + tier);
            }
        }
        // Lo más potente solo en el Fin: Reparación, netherita, élitros, tótems, estrella del Nether y faro.
        for (EliteOffer offer : catalog.offers()) {
            boolean endGame = offer.enchantments().containsKey("minecraft:mending") || offer.item().contains("netherite")
                    || offer.item().equals("minecraft:elytra") || offer.item().equals("minecraft:totem_of_undying")
                    || offer.item().equals("minecraft:nether_star") || offer.item().equals("minecraft:beacon")
                    || offer.item().equals("minecraft:enchanted_golden_apple");
            if (endGame) {
                assertEquals("end", offer.tier(), offer.id());
            }
        }
        // En la superficie, ningún encantamiento por encima del nivel III.
        assertTrue(catalog.offers().stream().filter(o -> o.tier().equals("overworld"))
                .allMatch(o -> o.enchantments().values().stream().allMatch(level -> level <= 3)));
        // Cuanto más alto el nivel, más caro de media.
        double[] average = new double[3];
        for (int t = 0; t < 3; t++) {
            String tier = EliteOffer.TIERS.get(t);
            average[t] = catalog.offers().stream().filter(o -> o.tier().equals(tier)).mapToLong(EliteOffer::price).average().orElse(0);
        }
        assertTrue(average[0] < average[1] && average[1] < average[2], java.util.Arrays.toString(average));
        // Las pociones llevan su efecto.
        assertTrue(catalog.offers().stream().filter(o -> o.item().equals("minecraft:potion")).allMatch(o -> o.potion() != null));
        assertEquals(List.of("pocion: nivel desconocido mazmorra"), EliteCatalog.of(List.of(
                new EliteOffer("pocion", "especiales", "minecraft:potion", 1, 100, 0, Map.of(), "mazmorra", null)),
                item -> true, ench -> true).rejected());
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
    void theAppCostsTwoThousandAndUnlocksTheShop() {
        TestFixture f = withShop();
        assertEquals(2000, f.core.shop().catalog().get(AppCatalog.ELITE).orElseThrow().price());
        assertEquals("caricraft.result.app_locked",
                f.core.elite().buy(f.state, f.alice, "granel_hierro", offer -> { }).key());
        f.give(f.alice, 2000);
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
        reachEnd(f);
        EliteShopService elite = f.core.elite();
        List<EliteOffer> given = new ArrayList<>();
        long before = f.balance(f.alice);
        assertTrue(elite.buy(f.state, f.alice, "espada_netherita", given::add).success());
        assertEquals(before - 6000, f.balance(f.alice));
        assertEquals("espada_netherita", given.get(0).id());
        assertEquals("caricraft.result.elite_sold_out", elite.buy(f.state, f.alice, "espada_netherita", given::add).key());

        Party party = f.state.partyOf(f.alice);
        EliteOffer logs = elite.catalog().get("granel_troncos");
        assertEquals(-1, elite.stockLeft(party, elite.week(), logs));
        assertTrue(elite.buy(f.state, f.alice, "granel_troncos", given::add).success());
        assertTrue(elite.buy(f.state, f.alice, "granel_troncos", given::add).success());

        f.clock.advance(WEEK);
        f.give(f.alice, 7000);
        assertTrue(elite.buy(f.state, f.alice, "espada_netherita", given::add).success());
        assertEquals(4, party.stat(EliteShopService.STAT_PURCHASES));
    }

    @Test
    void failuresDoNotChargeOrCountTheStock() {
        TestFixture f = withShop();
        f.give(f.alice, 3000);
        ownOtherApps(f);
        assertTrue(f.core.shop().buy(f.state, f.alice, AppCatalog.ELITE).success());
        reachEnd(f);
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
        f.config.elite.unlockedFromStart = false;
        f.config.elite.tierGating = true;
        f.core = new CaricraftCore(f.state, f.config, TestFixture.defaultCatalog(true), f.clock);
        f.core.onPlayerJoin(f.alice, "Alice");
        f.core.elite().setCatalog(defaultCatalog());
        buyApp(f);
        reachEnd(f);
        long before = f.balance(f.alice);
        assertTrue(f.core.elite().buy(f.state, f.alice, "especial_totem", offer -> { }).success());
        assertEquals(before - 1500, f.balance(f.alice));

        CaricraftState loaded = StateCodec.read(StateCodec.write(f.state));
        Party party = loaded.partyOf(f.alice);
        assertFalse(party.elitePurchases().isEmpty());
        assertTrue(party.ownedApps().contains(AppCatalog.ELITE));
        assertNotNull(party.elitePurchases().get(f.core.elite().week() + ":especial_totem"));
    }

    @Test
    void byDefaultTheShopComesBuiltInWithEverythingForSale() {
        TestFixture f = TestFixture.withMissions(List.of());
        f.core.elite().setCatalog(defaultCatalog());
        Party party = f.state.partyOf(f.alice);
        // De serie: sin comprarla, sin las demás apps y sin categoría del desafío, todo a la venta.
        assertTrue(f.core.shop().hasApp(party, AppCatalog.ELITE));
        assertEquals(0, f.core.shop().catalog().get(AppCatalog.ELITE).orElseThrow().price());
        f.give(f.alice, 100_000);
        long before = party.wallet().balance();
        assertTrue(f.core.elite().buy(f.state, f.alice, "libro_reparacion", offer -> { }).success());
        assertEquals(before - 1200, party.wallet().balance());
        assertTrue(f.core.elite().buy(f.state, f.alice, "elitros", offer -> { }).success());
        assertEquals(before - 1200 - 16000, party.wallet().balance());
        assertEquals(1, com.chicoestudioso.caricraft.core.quests.QuestStats.STATS.stream()
                .filter(s -> s.key().equals("elite_owned")).findFirst().orElseThrow().source().applyAsLong(party));
    }
}
