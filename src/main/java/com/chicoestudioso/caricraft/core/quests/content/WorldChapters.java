package com.chicoestudioso.caricraft.core.quests.content;

import com.chicoestudioso.caricraft.core.quests.ChapterDef;
import com.chicoestudioso.caricraft.core.quests.QuestBook;
import com.chicoestudioso.caricraft.core.quests.QuestDef;
import com.chicoestudioso.caricraft.core.quests.QuestStats;
import com.chicoestudioso.caricraft.core.quests.QuestTask;

import java.util.ArrayList;
import java.util.List;

/**
 * Grupo «Vida en el mundo»: granja y pesca, herrería, redstone, transporte, colores, música y comercio.
 *
 * <p>Adaptado a Cobbleverse: no hay animales (MobsBeGone) ni hambre, así que nada pide huevos, leche,
 * lana de oveja ni miel. El cuero, las plumas, el hilo, la tinta y la pólvora los sueltan Pokémon, y los
 * aldeanos sí existen.
 */
final class WorldChapters {
    private WorldChapters() {
    }

    private record Item(String key, String id, int count, String es, String en, long carins) {
    }

    private static Item it(String key, String id, String es, String en, long carins) {
        return new Item(key, "minecraft:" + id, 1, es, en, carins);
    }

    private static Item it(String key, String id, int count, String es, String en, long carins) {
        return new Item(key, "minecraft:" + id, count, es, en, carins);
    }

    /** Cuadrícula de misiones de objeto que dependen todas de {@code hub}. */
    private static List<QuestDef> grid(ChapterDef c, QuestDef hub, double x0, double y0, int columns, Item... items) {
        List<QuestDef> quests = new ArrayList<>();
        for (int i = 0; i < items.length; i++) {
            Item item = items[i];
            quests.add(c.quest(item.key()).at(x0 + 1.5 * (i % columns), y0 + 1.5 * (i / columns)).after(hub).hideDependencyLines()
                    .title(item.es(), item.en())
                    .task(QuestTask.item(item.id(), item.count()))
                    .carins(item.carins()));
        }
        return quests;
    }

    private static QuestDef hub(ChapterDef c, QuestDef after, String key, String icon, String es, String en, String lineEs, String lineEn) {
        return c.quest(key).at(0, 0).after(after).shape("diamond").icon(icon)
                .title(es, en)
                .line(lineEs, lineEn)
                .task(QuestTask.checkmark().withTitle("¡Vamos!", "Let's go!"))
                .carins(10);
    }

    private static QuestDef finale(ChapterDef c, String key, double x, double y, List<QuestDef> deps, String icon, String es, String en, long carins) {
        return c.quest(key).at(x, y).milestone().after(deps.toArray(QuestDef[]::new)).icon(icon)
                .title(es, en)
                .task(QuestTask.checkmark().withTitle("¡Completado!", "Completed!"))
                .carins(carins);
    }

    static void add(QuestBook book, QuestBook.Group group, Anchors anchors) {
        farm(book, group, anchors);
        smithing(book, group, anchors);
        redstone(book, group, anchors);
        transport(book, group, anchors);
        colours(book, group, anchors);
        music(book, group, anchors);
        trade(book, group, anchors);
    }

    private static void farm(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("granja", group, "minecraft:wheat", "Granja y pesca", "Farm & fishing")
                .subtitle("Cultivos, cosechas y pesca. En Cobbleverse no hay hambre, pero todo sirve para fabricar.",
                        "Crops, harvests and fishing. There is no hunger in Cobbleverse, but everything is useful for crafting.");
        QuestDef hub = hub(c, anchors.welcome(), "huerto", "minecraft:iron_hoe", "Manos a la tierra", "Hands in the dirt",
                "Planta, riega y cosecha. Las semillas salen de la hierba y de las granjas de las aldeas.",
                "Plant, water and harvest. Seeds come from grass and village farms.");
        List<QuestDef> crops = grid(c, hub, 1.5, 0, 6,
                it("trigo", "wheat", 64, "Trigo", "Wheat", 15), it("zanahorias", "carrot", 32, "Zanahorias", "Carrots", 15),
                it("patatas", "potato", 32, "Patatas", "Potatoes", 15), it("remolachas", "beetroot", 32, "Remolachas", "Beetroots", 15),
                it("calabazas", "pumpkin", 16, "Calabazas", "Pumpkins", 15), it("sandias", "melon_slice", 32, "Rodajas de sandía", "Melon slices", 15),
                it("cana", "sugar_cane", 64, "Caña de azúcar", "Sugar cane", 15), it("cacao", "cocoa_beans", 16, "Granos de cacao", "Cocoa beans", 20),
                it("bayas_dulces", "sweet_berries", 16, "Bayas dulces", "Sweet berries", 15), it("bambu", "bamboo", 64, "Bambú", "Bamboo", 15),
                it("cactus", "cactus", 16, "Cactus", "Cactus", 15), it("algas", "kelp", 32, "Algas", "Kelp", 15));
        List<QuestDef> made = grid(c, hub, 1.5, 3.5, 6,
                it("pan", "bread", 16, "Pan", "Bread", 15), it("galletas", "cookie", 16, "Galletas", "Cookies", 15),
                it("zanahoria_dorada", "golden_carrot", 8, "Zanahorias doradas", "Golden carrots", 30),
                it("sandia_reluciente", "glistering_melon_slice", 4, "Sandía reluciente", "Glistering melon", 30),
                it("fardo", "hay_block", 8, "Fardos de heno", "Hay bales", 15), it("compostador", "composter", "Compostador", "Composter", 10),
                it("harina_hueso", "bone_meal", 32, "Polvo de hueso", "Bone meal", 15),
                it("bloque_algas", "dried_kelp_block", 8, "Bloques de algas secas", "Dried kelp blocks", 15));
        QuestDef rod = c.quest("cana_pescar").at(0, 6.5).after(hub).icon("minecraft:fishing_rod")
                .title("Caña de pescar", "Fishing rod")
                .line("Con la caña vanilla también se pesca: peces, tesoros y basura.", "The vanilla rod fishes too: fish, treasure and junk.")
                .task(QuestTask.item("minecraft:fishing_rod"))
                .carins(15);
        Kit.ladder(c, new Kit.Ladder("peces", Kit.of(10, 50, 200, 500), n -> QuestTask.stat("minecraft:fish_caught", (int) n),
                "Pesca {n} veces", "Fish {n} times", Kit.scale(20, 0.6, 400), "minecraft:cod"), rod, 1.5, 6.5, 1.5, 0);
        List<QuestDef> all = new ArrayList<>(crops);
        all.addAll(made);
        finale(c, "granjero", 11, 1.5, all, "minecraft:hay_block", "Granjero experto", "Expert farmer", 300);
    }

    private static void smithing(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("herreria", group, "minecraft:anvil", "Herrería y mesas de trabajo", "Smithing & workstations")
                .subtitle("Mesas de trabajo, armaduras y el salto a la netherita.", "Workstations, armor and the leap to netherite.");
        QuestDef hub = hub(c, anchors.welcome(), "taller", "minecraft:smithing_table", "El taller", "The workshop",
                "Cada mesa de trabajo tiene su función. Monta un buen taller en vuestra base.",
                "Every workstation has its use. Set up a good workshop in your base.");
        List<QuestDef> tables = grid(c, hub, 1.5, 0, 6,
                it("mesa_herreria", "smithing_table", "Mesa de herrería", "Smithing table", 15), it("afiladora", "grindstone", "Afiladora", "Grindstone", 15),
                it("cortapiedras", "stonecutter", "Cortapiedras", "Stonecutter", 15), it("alto_horno", "blast_furnace", "Alto horno", "Blast furnace", 20),
                it("ahumador", "smoker", "Ahumador", "Smoker", 15), it("telar", "loom", "Telar", "Loom", 15),
                it("cartografia", "cartography_table", "Mesa de cartografía", "Cartography table", 15),
                it("flechas", "fletching_table", "Mesa de flechería", "Fletching table", 15), it("barril", "barrel", "Barril", "Barrel", 10),
                it("caldero", "cauldron", "Caldero", "Cauldron", 15), it("atril", "lectern", "Atril", "Lectern", 15),
                it("campana", "bell", "Campana", "Bell", 30));
        QuestDef iron = c.quest("set_hierro").at(0, 4).after(hub).icon("minecraft:iron_chestplate")
                .title("Armadura de hierro", "Iron armor")
                .task(QuestTask.item("minecraft:iron_helmet")).task(QuestTask.item("minecraft:iron_chestplate"))
                .task(QuestTask.item("minecraft:iron_leggings")).task(QuestTask.item("minecraft:iron_boots"))
                .carins(60);
        QuestDef gold = c.quest("set_oro").at(1.5, 4).after(iron).optional().icon("minecraft:golden_chestplate")
                .title("Armadura de oro", "Gold armor")
                .task(QuestTask.item("minecraft:golden_helmet")).task(QuestTask.item("minecraft:golden_chestplate"))
                .task(QuestTask.item("minecraft:golden_leggings")).task(QuestTask.item("minecraft:golden_boots"))
                .carins(60);
        QuestDef template = c.quest("plantilla").at(3, 4).after(iron).icon("minecraft:netherite_upgrade_smithing_template")
                .title("Plantilla de mejora de netherita", "Netherite upgrade template")
                .line("Se encuentra en los cofres de los bastiones del Nether. Se puede copiar con diamantes.",
                        "Found in Nether bastion chests. It can be copied with diamonds.")
                .task(QuestTask.item("minecraft:netherite_upgrade_smithing_template"))
                .carins(120);
        c.quest("set_netherita").at(4.5, 4).after(template).milestone().icon("minecraft:netherite_chestplate")
                .title("Armadura de netherita", "Netherite armor")
                .task(QuestTask.item("minecraft:netherite_helmet")).task(QuestTask.item("minecraft:netherite_chestplate"))
                .task(QuestTask.item("minecraft:netherite_leggings")).task(QuestTask.item("minecraft:netherite_boots"))
                .carins(800);
        c.quest("espada_netherita").at(6, 4).after(template).icon("minecraft:netherite_sword")
                .title("Espada de netherita", "Netherite sword")
                .task(QuestTask.item("minecraft:netherite_sword"))
                .carins(200);
        Kit.ladder(c, new Kit.Ladder("fabricados", Kit.of(100, 1000, 5000, 20000),
                n -> QuestTask.stat(QuestStats.id("items_crafted"), (int) n), "{n} objetos fabricados", "{n} items crafted",
                Kit.scale(20, 0.02, 500), "minecraft:crafting_table"), hub, 0, 6, 1.5, 0);
        finale(c, "artesano", 10.5, 0.75, tables, "minecraft:smithing_table", "Taller completo", "Full workshop", 200);
        gold.hideDependencyLines();
    }

    private static void redstone(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("redstone", group, "minecraft:redstone", "Redstone", "Redstone")
                .subtitle("Circuitos, pistones y máquinas.", "Circuits, pistons and machines.");
        QuestDef hub = hub(c, anchors.welcome(), "circuitos", "minecraft:redstone_torch", "Ingeniería", "Engineering",
                "La redstone mueve el mundo: puertas, granjas automáticas y mucho más.",
                "Redstone moves the world: doors, automatic farms and much more.");
        List<QuestDef> parts = grid(c, hub, 1.5, 0, 6,
                it("antorcha_redstone", "redstone_torch", 8, "Antorchas de redstone", "Redstone torches", 10),
                it("palanca", "lever", "Palanca", "Lever", 5), it("repetidor", "repeater", 4, "Repetidores", "Repeaters", 15),
                it("comparador", "comparator", 2, "Comparadores", "Comparators", 25), it("piston", "piston", 4, "Pistones", "Pistons", 15),
                it("piston_pegajoso", "sticky_piston", 2, "Pistones pegajosos", "Sticky pistons", 25),
                it("observador", "observer", 2, "Observadores", "Observers", 20), it("tolva", "hopper", 4, "Tolvas", "Hoppers", 25),
                it("dispensador", "dispenser", "Dispensador", "Dispenser", 15), it("soltador", "dropper", "Soltador", "Dropper", 10),
                it("sensor_luz", "daylight_detector", "Sensor de luz solar", "Daylight detector", 20),
                it("diana", "target", "Diana", "Target", 15), it("lampara_redstone", "redstone_lamp", 4, "Lámparas de redstone", "Redstone lamps", 20),
                it("bloque_notas", "note_block", "Bloque musical", "Note block", 10), it("crafter", "crafter", "Fabricador", "Crafter", 40),
                it("tnt", "tnt", 4, "Dinamita", "TNT", 25));
        parts.get(5).line("La bola de slime la sueltan Pokémon como Goomy o Grimer.", "Slime balls are dropped by Pokémon like Goomy or Grimer.");
        parts.get(15).line("La pólvora la sueltan Voltorb y Electrode.", "Gunpowder is dropped by Voltorb and Electrode.");
        finale(c, "ingeniero", 11, 2.25, parts, "minecraft:comparator", "Ingeniero de redstone", "Redstone engineer", 300);
    }

    private static void transport(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("transporte", group, "minecraft:minecart", "Transporte", "Transport")
                .subtitle("Vías, vagonetas, barcas y fuegos artificiales.", "Rails, minecarts, boats and fireworks.");
        QuestDef hub = hub(c, anchors.welcome(), "rutas", "minecraft:rail", "De un lado a otro", "From place to place",
                "Además de montar en tus Pokémon, hay vías, barcas y, en el End, élitros.",
                "Besides riding your Pokémon, there are rails, boats and, in the End, elytra.");
        List<QuestDef> all = grid(c, hub, 1.5, 0, 5,
                it("barca", "oak_boat", "Barca", "Boat", 10), it("barca_cofre", "oak_chest_boat", "Barca con cofre", "Chest boat", 15),
                it("vagoneta", "minecart", "Vagoneta", "Minecart", 15), it("vias", "rail", 64, "Vías", "Rails", 20),
                it("vias_propulsoras", "powered_rail", 16, "Vías propulsoras", "Powered rails", 40),
                it("vias_detectoras", "detector_rail", 4, "Vías detectoras", "Detector rails", 15),
                it("vias_activadoras", "activator_rail", 4, "Vías activadoras", "Activator rails", 15),
                it("vagoneta_cofre", "chest_minecart", "Vagoneta con cofre", "Minecart with chest", 15),
                it("vagoneta_tolva", "hopper_minecart", "Vagoneta con tolva", "Minecart with hopper", 20),
                it("cohetes", "firework_rocket", 16, "Cohetes", "Firework rockets", 25));
        finale(c, "viajero", 9.5, 0.75, all, "minecraft:powered_rail", "Red de transporte", "Transport network", 150);
        c.quest("distancia_10").at(0, 3.5).after(hub).icon("minecraft:leather_boots")
                .title("Trotamundos", "Globetrotter")
                .task(QuestTask.stat(QuestStats.id("distance_m"), 10000).withTitle("Recorre 10 km", "Travel 10 km"))
                .carins(50);
        Kit.ladder(c, new Kit.Ladder("distancia", Kit.of(50000, 100000, 250000, 500000),
                n -> QuestTask.stat(QuestStats.id("distance_m"), (int) n), "Recorre {n} m", "Travel {n} m",
                Kit.scale(50, 0.001, 600), "minecraft:diamond_boots"), c.quests().get(c.quests().size() - 1), 1.5, 3.5, 1.5, 0);
    }

    private static final String[] DYES = {"white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
            "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black"};
    private static final String[][] DYE_NAMES = {{"blanco", "White"}, {"naranja", "Orange"}, {"magenta", "Magenta"},
            {"azul claro", "Light blue"}, {"amarillo", "Yellow"}, {"lima", "Lime"}, {"rosa", "Pink"}, {"gris", "Gray"},
            {"gris claro", "Light gray"}, {"cian", "Cyan"}, {"morado", "Purple"}, {"azul", "Blue"}, {"marrón", "Brown"},
            {"verde", "Green"}, {"rojo", "Red"}, {"negro", "Black"}};

    private static void colours(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("colores", group, "minecraft:magenta_dye", "Colores", "Colours")
                .subtitle("Los 16 tintes, cristal, terracota y hormigón.", "The 16 dyes, glass, terracotta and concrete.");
        QuestDef hub = hub(c, anchors.welcome(), "paleta", "minecraft:red_dye", "La paleta", "The palette",
                "Los tintes salen de flores y plantas. El negro, de la tinta que sueltan Pokémon como Octillery o Inkay.",
                "Dyes come from flowers and plants. Black comes from the ink dropped by Pokémon like Octillery or Inkay.");
        List<QuestDef> dyes = new ArrayList<>();
        for (int i = 0; i < DYES.length; i++) {
            dyes.add(c.quest("tinte_" + DYES[i]).at(1.5 + 1.5 * (i % 8), 1.5 * (i / 8)).after(hub).hideDependencyLines()
                    .title("Tinte " + DYE_NAMES[i][0], DYE_NAMES[i][1] + " dye")
                    .task(QuestTask.item("minecraft:" + DYES[i] + "_dye", 4))
                    .carins(15));
        }
        finale(c, "arcoiris", 14, 0.75, dyes, "minecraft:white_dye", "Arcoíris completo", "Full rainbow", 250);
        grid(c, hub, 1.5, 3.5, 6,
                it("cristal", "glass", 64, "Cristal", "Glass", 15), it("cristal_tintado", "light_blue_stained_glass", 32, "Cristal tintado", "Stained glass", 15),
                it("terracota", "terracotta", 32, "Terracota", "Terracotta", 15),
                it("terracota_esmaltada", "orange_glazed_terracotta", 8, "Terracota esmaltada", "Glazed terracotta", 20),
                it("hormigon", "white_concrete", 64, "Hormigón", "Concrete", 20), it("lana", "white_wool", 16, "Lana", "Wool", 15),
                it("alfombra", "red_carpet", 8, "Alfombra", "Carpet", 10), it("estandarte", "white_banner", "Estandarte", "Banner", 15),
                it("velas", "candle", 4, "Velas", "Candles", 15), it("macetas", "flower_pot", 4, "Macetas", "Flower pots", 10));
    }

    private static void music(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("musica", group, "minecraft:jukebox", "Música", "Music")
                .subtitle("Tocadiscos, bloques musicales y discos escondidos.", "Jukeboxes, note blocks and hidden discs.");
        QuestDef hub = hub(c, anchors.welcome(), "fiesta", "minecraft:note_block", "¡Que suene!", "Let it play!",
                "Los discos se esconden en cofres de mazmorras, ciudades antiguas y otras estructuras.",
                "Discs hide in dungeon chests, ancient cities and other structures.");
        grid(c, hub, 1.5, 0, 4,
                it("tocadiscos", "jukebox", "Tocadiscos", "Jukebox", 30), it("bloque_musical", "note_block", 4, "Bloques musicales", "Note blocks", 15),
                it("campana_musica", "bell", "Campana", "Bell", 20), it("disco_13", "music_disc_13", "Disco «13»", "Disc «13»", 80),
                it("disco_cat", "music_disc_cat", "Disco «cat»", "Disc «cat»", 80), it("disco_otherside", "music_disc_otherside", "Disco «otherside»", "Disc «otherside»", 150),
                it("disco_pigstep", "music_disc_pigstep", "Disco «Pigstep»", "Disc «Pigstep»", 150), it("disco_relic", "music_disc_relic", "Disco «Relic»", "Disc «Relic»", 150));
        for (QuestDef q : c.quests()) {
            if (q.key().contains("disco_")) {
                q.optional();
            }
        }
    }

    private static void trade(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("comercio", group, "minecraft:emerald", "Comercio con aldeanos", "Villager trading")
                .subtitle("Los aldeanos sí existen en Cobbleverse: comercia con ellos.", "Villagers do exist in Cobbleverse: trade with them.");
        QuestDef hub = c.quest("aldea").at(0, 0).after(anchors.welcome()).shape("diamond").icon("minecraft:bell")
                .title("Buenos vecinos", "Good neighbours")
                .line("Encuentra una aldea y comercia con sus aldeanos: cada profesión vende cosas distintas.",
                        "Find a village and trade with its villagers: each profession sells different things.")
                .task(QuestTask.structure("#minecraft:village").withTitle("Encuentra una aldea", "Find a village"))
                .carins(20);
        Kit.ladder(c, new Kit.Ladder("tratos", Kit.of(1, 10, 50, 200, 500), n -> QuestTask.stat("minecraft:traded_with_villager", (int) n),
                "Comercia {n} veces", "Trade {n} times", Kit.scale(15, 0.8, 500), "minecraft:emerald"), hub, 1.5, 0, 1.5, 0);
        grid(c, hub, 0, 2, 5,
                it("esmeraldas", "emerald", 16, "Esmeraldas", "Emeralds", 30), it("bloque_esmeralda_comercio", "emerald_block", "Bloque de esmeralda", "Emerald block", 60),
                it("libro_encantado", "enchanted_book", "Libro encantado", "Enchanted book", 40), it("mapa_explorador", "filled_map", "Mapa de explorador", "Explorer map", 40),
                it("botella_experiencia", "experience_bottle", 8, "Frascos de experiencia", "Bottles o' enchanting", 40));
    }
}
