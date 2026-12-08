package com.chicoestudioso.caricraft.core.shop;

import com.chicoestudioso.caricraft.config.CaricraftConfig;
import com.chicoestudioso.caricraft.core.shop.ShopItem.Kind;
import com.chicoestudioso.caricraft.core.shop.ShopItem.Ownership;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Catálogo extensible de apps y cosméticos. Los precios finales salen de aquí (servidor). */
public final class AppCatalog {
    public static final String MISSIONS = "missions";
    public static final String WALLET = "wallet";
    public static final String DUO = "duo";
    public static final String SHOP = "shop";
    public static final String SETTINGS = "settings";
    public static final String CHRONICLES = "chronicles";
    public static final String EXPLORER = "explorer";
    public static final String STATS = "stats";
    public static final String CARILENS = "carilens";
    public static final String CARICAMP = "caricamp";
    public static final String TPDUO = "tpduo";
    public static final String CHALLENGE = "challenge";
    public static final String CARILENS_ALBUM = "carilens_album";
    public static final String CARIBOX = "caribox";
    public static final String CARIBOX_ROWS = "caribox_rows";
    public static final String MARKET = "market";
    public static final String COBBLECENTRO = "cobblecentro";
    public static final String SHOWCASE = "showcase";
    /** Taller: Infusor de encantamientos y Desencantador (gratis). */
    public static final String WORKSHOP = "workshop";
    /** Caricraft & Compañía: aldea y compañeros (gratis; contratar cuesta Carins). */
    public static final String COMPANY = "company";
    public static final String VILLAGE = "village";
    public static final String CARICHAT = "carichat";
    /** Cari &amp; Company: gestión de vecinos, puestos, casas y construcciones (gratis). */
    public static final String MANAGE = "manage";
    public static final String SAVINGS = "savings";
    /** Banco de experiencia del dúo (gratis). */
    public static final String XP_BANK = "xpbank";
    /** Tienda Élite: objetos potentes por muchos Carins. */
    public static final String ELITE = "elite";
    /** Mejoras del CobbleCentro (Carins). */
    public static final String CC_HEAL = "cc_heal";
    public static final String CC_EXPEDITION = "cc_expedition";
    public static final String CC_RADAR = "cc_radar";
    /** Más ventas de Pokémon al día (3 niveles: 15, 20 y 30 por defecto). */
    public static final String CC_SALES = "cc_sales";
    /** Caritech: Infusor mecánico (Carins y luego materiales dentro de la app). */
    public static final String MECH_INFUSER = "mech_infuser";
    /** Caritech: acuñadoras del dúo (gratis). */
    public static final String MINTERS = "minters";
    /** Caritech 4: Gigaconstructor (fabrica gadgets y portabaterías y carga objetos; junto a una mesa de crafteo). */
    public static final String GIGACONSTRUCTOR = "gigaconstructor";
    /** Lápidas del jugador: encenderlas o apagarlas y ver dónde están (gratis). */
    public static final String GRAVES = "graves";
    /** Club de entrenadores del casino de la aldea (gratis; necesita CobbleCari, Compañía y Caritech). */
    public static final String CLUB = "club";

    private final Map<String, ShopItem> items = new LinkedHashMap<>();

    /** Catálogo por defecto con precios y desactivaciones de la configuración aplicados. */
    public static AppCatalog createDefault(CaricraftConfig config) {
        AppCatalog catalog = new AppCatalog();
        catalog.register(builtin(MISSIONS, "minecraft:writable_book", 0xFFFF9F1C));
        catalog.register(builtin(WALLET, "minecraft:gold_ingot", 0xFFF4C430));
        catalog.register(builtin(DUO, "minecraft:cake", 0xFFE71D36));
        catalog.register(builtin(SHOP, "minecraft:emerald", 0xFF2A9D8F));
        catalog.register(builtin(SETTINGS, "minecraft:comparator", 0xFF6C757D));
        if (config.market.enabled) {
            catalog.register(builtin(MARKET, "minecraft:chest", 0xFF6A4C93));
        }
        if (config.cobbleverse.enabled) {
            catalog.register(builtin(COBBLECENTRO, "cobblemon:poke_ball", 0xFF1B998B));
            catalog.register(new ShopItem(CC_HEAL, Kind.UPGRADE, Ownership.PARTY, 300, false, false, List.of(COBBLECENTRO),
                    "cobblemon:hyper_potion", 0xFFE5484D, 2));
            catalog.register(new ShopItem(CC_EXPEDITION, Kind.UPGRADE, Ownership.PARTY, 400, false, false, List.of(COBBLECENTRO),
                    "minecraft:compass", 0xFF3A86FF, 2));
            catalog.register(new ShopItem(CC_RADAR, Kind.UPGRADE, Ownership.PARTY, 250, false, false, List.of(COBBLECENTRO),
                    "minecraft:nether_star", 0xFFFFD166, 2));
            if (config.cobbleverse.sellPokemon) {
                catalog.register(new ShopItem(CC_SALES, Kind.UPGRADE, Ownership.PARTY, 500, false, false, List.of(COBBLECENTRO),
                        "cobblemon:relic_coin", 0xFFE9C46A, 3));
            }
        }
        if (config.challenge.enabled) {
            catalog.register(builtin(CHALLENGE, "minecraft:skeleton_skull", 0xFF9D0208));
        }
        if (config.routine.medals) {
            catalog.register(builtin(SHOWCASE, "caricraft:challenge_trophy", 0xFFE9C46A));
        }
        if (config.workshop.enabled) {
            catalog.register(builtin(WORKSHOP, "minecraft:enchanting_table", 0xFF5A189A));
        }
        if (config.company.enabled) {
            catalog.register(builtin(COMPANY, "minecraft:bell", 0xFF2D6A4F));
            catalog.register(builtin(VILLAGE, "minecraft:lectern", 0xFF6A4C93));
            catalog.register(builtin(CARICHAT, "minecraft:paper", 0xFF25D366));
            catalog.register(builtin(MANAGE, "minecraft:cartography_table", 0xFF8D6E63));
            if (config.club.enabled && config.cobbleverse.enabled && config.caritech.enabled) {
                catalog.register(builtin(CLUB, "caricraft:club_terminal", 0xFF7F1D1D));
            }
        }
        catalog.register(app(CHRONICLES, 250, "minecraft:book", 0xFF8E5A3C));
        catalog.register(app(EXPLORER, 400, "minecraft:compass", 0xFF3A86FF));
        catalog.register(app(STATS, 200, "minecraft:clock", 0xFF8338EC));
        catalog.register(app(CARILENS, 300, "minecraft:spyglass", 0xFF00B4D8));
        if (config.lens.basePhotos > 0) {
            // Con el álbum sin límite (por defecto) no tiene sentido vender ampliaciones.
            catalog.register(new ShopItem(CARILENS_ALBUM, Kind.UPGRADE, Ownership.PARTY, 200, false, false, List.of(CARILENS),
                    "minecraft:writable_book", 0xFF48CAE4, 4));
        }
        catalog.register(app(TPDUO, 300, "minecraft:ender_pearl", 0xFF7209B7));
        catalog.register(app(CARICAMP, 400, "minecraft:campfire", 0xFFFB5607));
        catalog.register(app(CARIBOX, 400, "minecraft:ender_chest", 0xFF3D5A80));
        if (config.caritech.enabled) {
            catalog.register(builtin(MINTERS, "caricraft:minter", 0xFFD4A017));
            catalog.register(app(MECH_INFUSER, 800, "caricraft:mechanical_orb", 0xFF2EC4B6));
            catalog.register(app(GIGACONSTRUCTOR, 800, "caricraft:building_gadget", 0xFF4CC9F0));
        }
        if (config.savings.enabled) {
            catalog.register(app(SAVINGS, 300, "minecraft:decorated_pot", 0xFFE76F51));
        }
        if (config.graves.enabled) {
            catalog.register(builtin(GRAVES, "caricraft:tombstone", 0xFF6B7280));
        }
        if (config.xpBank.enabled) {
            catalog.register(builtin(XP_BANK, "minecraft:experience_bottle", 0xFF7CB518));
        }
        if (config.elite.enabled) {
            // De serie: abierta desde el principio (salvo que el servidor quiera venderla).
            catalog.register(config.elite.unlockedFromStart ? builtin(ELITE, "minecraft:netherite_sword", 0xFFD4AF37)
                    : app(ELITE, 2000, "minecraft:netherite_sword", 0xFFD4AF37));
        }
        catalog.register(new ShopItem(CARIBOX_ROWS, Kind.UPGRADE, Ownership.PARTY, 250, false, false, List.of(CARIBOX),
                "minecraft:chest", 0xFF5C7AA6, 3));
        catalog.register(theme("theme_sunset", "minecraft:orange_dye", 0xFFFF7B54));
        catalog.register(theme("theme_ocean", "minecraft:light_blue_dye", 0xFF0077B6));
        catalog.register(theme("theme_forest", "minecraft:lime_dye", 0xFF2D6A4F));
        catalog.applyConfig(config);
        return catalog;
    }

    private static ShopItem builtin(String id, String icon, int color) {
        return new ShopItem(id, Kind.APP, Ownership.PARTY, 0, true, false, List.of(), icon, color);
    }

    private static ShopItem app(String id, long price, String icon, int color) {
        return new ShopItem(id, Kind.APP, Ownership.PARTY, price, false, false, List.of(), icon, color);
    }

    private static ShopItem comingSoon(String id, long price, String icon, int color) {
        return new ShopItem(id, Kind.APP, Ownership.PARTY, price, false, true, List.of(), icon, color);
    }

    private static ShopItem theme(String id, String icon, int color) {
        return new ShopItem(id, Kind.COSMETIC, Ownership.PERSONAL, 150, false, false, List.of(), icon, color);
    }

    public void register(ShopItem item) {
        items.put(item.id(), item);
    }

    private void applyConfig(CaricraftConfig config) {
        config.prices.forEach((id, price) -> {
            ShopItem item = items.get(id);
            if (item != null && !item.builtin()) {
                items.put(id, item.withPrice(price));
            }
        });
        config.disabledItems.forEach(id -> {
            ShopItem item = items.get(id);
            if (item != null && !item.builtin()) {
                items.remove(id);
            }
        });
    }

    public Optional<ShopItem> get(String id) {
        return Optional.ofNullable(items.get(id));
    }

    public Collection<ShopItem> all() {
        return Collections.unmodifiableCollection(items.values());
    }
}
