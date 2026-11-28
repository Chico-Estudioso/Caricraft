package com.chicoestudioso.caricraft.core.quests.content;

import com.chicoestudioso.caricraft.core.quests.ChapterDef;
import com.chicoestudioso.caricraft.core.quests.QuestBook;
import com.chicoestudioso.caricraft.core.quests.QuestDef;
import com.chicoestudioso.caricraft.core.quests.QuestTask;

import java.util.ArrayList;
import java.util.List;

/**
 * Grupo «Hogar y utilidades»: mochilas, waystones y almacenamiento, muebles y bloques decorativos de los
 * mods de COBBLEVERSE. Todos los objetos tienen receta en su mod (comprobado en los JAR del modpack).
 */
final class HomeChapters {
    private HomeChapters() {
    }

    private record Item(String key, String id, String es, String en, long carins) {
    }

    private static Item it(String key, String id, String es, String en, long carins) {
        return new Item(key, id, es, en, carins);
    }

    private static List<QuestDef> grid(ChapterDef c, QuestDef hub, double x0, double y0, int columns, Item... items) {
        List<QuestDef> quests = new ArrayList<>();
        for (int i = 0; i < items.length; i++) {
            Item item = items[i];
            quests.add(c.quest(item.key()).at(x0 + 1.5 * (i % columns), y0 + 1.5 * (i / columns)).after(hub).hideDependencyLines()
                    .title(item.es(), item.en())
                    .task(QuestTask.item(item.id()))
                    .carins(item.carins()));
        }
        return quests;
    }

    private static List<QuestDef> chain(ChapterDef c, QuestDef after, double x, double y, Item... items) {
        List<QuestDef> quests = new ArrayList<>();
        QuestDef previous = after;
        for (int i = 0; i < items.length; i++) {
            Item item = items[i];
            previous = c.quest(item.key()).at(x + 1.5 * i, y).after(previous)
                    .title(item.es(), item.en())
                    .task(QuestTask.item(item.id()))
                    .carins(item.carins());
            quests.add(previous);
        }
        return quests;
    }

    private static QuestDef hub(ChapterDef c, QuestDef after, String icon, String es, String en, String lineEs, String lineEn) {
        return c.quest("inicio").at(0, 0).after(after).shape("diamond").icon(icon)
                .title(es, en)
                .line(lineEs, lineEn)
                .task(QuestTask.checkmark().withTitle("¡Vamos!", "Let's go!"))
                .carins(10);
    }

    static void add(QuestBook book, QuestBook.Group group, Anchors anchors) {
        utilities(book, group, anchors);
        storage(book, group, anchors);
        furniture(book, group, anchors);
        blocks(book, group, anchors);
    }

    private static void utilities(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("utilidades", group, "sophisticatedbackpacks:backpack", "Mochilas y waystones", "Backpacks & waystones")
                .subtitle("Llevar más cosas y viajar más rápido.", "Carry more and travel faster.");
        List<QuestDef> bags = chain(c, anchors.welcome(), 0, 0,
                it("mochila", "sophisticatedbackpacks:backpack", "Mochila", "Backpack", 30),
                it("mochila_cobre", "sophisticatedbackpacks:copper_backpack", "Mochila de cobre", "Copper backpack", 30),
                it("mochila_hierro", "sophisticatedbackpacks:iron_backpack", "Mochila de hierro", "Iron backpack", 40),
                it("mochila_oro", "sophisticatedbackpacks:gold_backpack", "Mochila de oro", "Gold backpack", 60),
                it("mochila_diamante", "sophisticatedbackpacks:diamond_backpack", "Mochila de diamante", "Diamond backpack", 100),
                it("mochila_netherita", "sophisticatedbackpacks:netherite_backpack", "Mochila de netherita", "Netherite backpack", 200));
        bags.get(5).shape("hexagon");
        grid(c, bags.get(0), 0, 1.5, 6,
                it("mejora_recoger", "sophisticatedbackpacks:pickup_upgrade", "Mejora de recogida", "Pickup upgrade", 30),
                it("mejora_iman", "sophisticatedbackpacks:magnet_upgrade", "Mejora de imán", "Magnet upgrade", 40),
                it("mejora_fundir", "sophisticatedbackpacks:smelting_upgrade", "Mejora de fundición", "Smelting upgrade", 30),
                it("mejora_mesa", "sophisticatedbackpacks:crafting_upgrade", "Mejora de mesa de trabajo", "Crafting upgrade", 30),
                it("mejora_vacio", "sophisticatedbackpacks:void_upgrade", "Mejora de vacío", "Void upgrade", 30),
                it("mejora_compactar", "sophisticatedbackpacks:compacting_upgrade", "Mejora de compactación", "Compacting upgrade", 30));
        QuestDef waystone = c.quest("waystone").at(0, 4).after(anchors.welcome()).shape("diamond")
                .title("Waystone", "Waystone")
                .line("Las waystones conectan lugares del mundo. Encuentra o fabrica una.", "Waystones connect places in the world. Find or craft one.")
                .task(QuestTask.item("waystones:waystone"))
                .carins(40);
        grid(c, waystone, 1.5, 4, 5,
                it("piedra_teletransporte", "waystones:warp_stone", "Piedra de teletransporte", "Warp stone", 60),
                it("pergamino", "waystones:return_scroll", "Pergamino de regreso", "Return scroll", 30),
                it("pergamino_viaje", "waystones:warp_scroll", "Pergamino de viaje", "Warp scroll", 30),
                it("sharestone", "waystones:red_sharestone", "Piedra compartida", "Sharestone", 50),
                it("waystone_musgo", "waystones:mossy_waystone", "Waystone musgosa", "Mossy waystone", 40));
    }

    private static void storage(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("almacenamiento", group, "toms_storage:storage_terminal", "Almacenamiento", "Storage")
                .subtitle("Cofres mejorados y redes de almacenamiento.", "Upgraded chests and storage networks.");
        chain(c, anchors.welcome(), 0, 0,
                it("cofre_sofisticado", "sophisticatedstorage:chest", "Cofre sofisticado", "Sophisticated chest", 20),
                it("cofre_cobre", "sophisticatedstorage:copper_chest", "Cofre de cobre", "Copper chest", 25),
                it("cofre_hierro", "sophisticatedstorage:iron_chest", "Cofre de hierro", "Iron chest", 30),
                it("cofre_oro", "sophisticatedstorage:gold_chest", "Cofre de oro", "Gold chest", 40),
                it("cofre_diamante", "sophisticatedstorage:diamond_chest", "Cofre de diamante", "Diamond chest", 80),
                it("cofre_netherita", "sophisticatedstorage:netherite_chest", "Cofre de netherita", "Netherite chest", 150));
        chain(c, anchors.welcome(), 0, 2,
                it("barril_sofisticado", "sophisticatedstorage:barrel", "Barril sofisticado", "Sophisticated barrel", 20),
                it("barril_hierro", "sophisticatedstorage:iron_barrel", "Barril de hierro", "Iron barrel", 30),
                it("barril_diamante", "sophisticatedstorage:diamond_barrel", "Barril de diamante", "Diamond barrel", 80));
        chain(c, anchors.welcome(), 0, 4,
                it("terminal", "toms_storage:storage_terminal", "Terminal de almacenamiento", "Storage terminal", 50),
                it("conector", "toms_storage:inventory_connector", "Conector de inventario", "Inventory connector", 30),
                it("cable", "toms_storage:inventory_cable", "Cable de inventario", "Inventory cable", 15),
                it("terminal_crafteo", "toms_storage:crafting_terminal", "Terminal de fabricación", "Crafting terminal", 60),
                it("terminal_inalambrico", "toms_storage:wireless_terminal", "Terminal inalámbrico", "Wireless terminal", 80));
    }

    private static void furniture(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("muebles", group, "handcrafted:oak_chair", "Muebles", "Furniture")
                .subtitle("Handcrafted, Cozy Home, Beautify y Comforts.", "Handcrafted, Cozy Home, Beautify and Comforts.");
        QuestDef hub = hub(c, anchors.welcome(), "handcrafted:oak_chair", "Una casa acogedora", "A cosy home",
                "Los muebles del pack se fabrican en la mesa de trabajo normal (Handcrafted y Cozy Home) o en su banco (Beautify).",
                "The pack's furniture is crafted at the normal crafting table (Handcrafted and Cozy Home) or at its bench (Beautify).");
        List<QuestDef> all = new ArrayList<>();
        all.addAll(grid(c, hub, 1.5, 0, 6,
                it("silla", "handcrafted:oak_chair", "Silla de roble", "Oak chair", 15), it("mesa", "handcrafted:oak_table", "Mesa de roble", "Oak table", 15),
                it("sofa", "handcrafted:oak_couch", "Sofá de roble", "Oak couch", 20), it("banco", "handcrafted:oak_bench", "Banco de roble", "Oak bench", 15),
                it("escritorio", "handcrafted:oak_desk", "Escritorio de roble", "Oak desk", 15), it("cajonera", "handcrafted:oak_drawer", "Cajonera de roble", "Oak drawer", 15),
                it("mesilla", "handcrafted:oak_nightstand", "Mesilla de roble", "Oak nightstand", 15), it("estanteria", "handcrafted:oak_shelf", "Estante de roble", "Oak shelf", 15),
                it("aparador", "handcrafted:oak_cupboard", "Aparador de roble", "Oak cupboard", 15), it("cama_elegante", "handcrafted:oak_fancy_bed", "Cama elegante", "Fancy bed", 25),
                it("mermelada", "handcrafted:berry_jam_jar", "Tarro de mermelada", "Berry jam jar", 10), it("cuadro", "handcrafted:fancy_painting", "Cuadro elegante", "Fancy painting", 15)));
        all.addAll(grid(c, hub, 1.5, 3.5, 6,
                it("reloj_pie", "cozyhome:oak_grandfather_clock", "Reloj de pie", "Grandfather clock", 25),
                it("reloj_pared", "cozyhome:oak_wall_clock", "Reloj de pared", "Wall clock", 15),
                it("espejo", "cozyhome:oak_wall_mirror", "Espejo de pared", "Wall mirror", 15),
                it("lampara_cozy", "cozyhome:oak_lamp", "Lámpara de roble", "Oak lamp", 15),
                it("banera", "cozyhome:andesite_bathtub", "Bañera", "Bathtub", 25), it("lavabo", "cozyhome:andesite_sink", "Lavabo", "Sink", 15),
                it("chimenea", "cozyhome:brick_chimney", "Chimenea", "Chimney", 20), it("fuente", "cozyhome:brick_fountain", "Fuente", "Fountain", 25)));
        all.addAll(grid(c, hub, 1.5, 7, 6,
                it("candelabro", "beautify:lamp_candelabra", "Candelabro", "Candelabra", 15), it("bombilla", "beautify:lamp_light_bulb", "Bombilla", "Light bulb", 15),
                it("tarro_luz", "beautify:lamp_jar", "Tarro de luz", "Lamp jar", 10), it("maceta_colgante", "beautify:hanging_pot", "Maceta colgante", "Hanging pot", 10),
                it("persianas", "beautify:oak_blinds", "Persianas", "Blinds", 10), it("marco", "beautify:oak_picture_frame", "Marco de fotos", "Picture frame", 10),
                it("enrejado", "beautify:oak_trellis", "Enrejado", "Trellis", 10), it("libros_apilados", "beautify:bookstack", "Pila de libros", "Book stack", 10),
                it("saco_dormir", "comforts:sleeping_bag_red", "Saco de dormir", "Sleeping bag", 15), it("hamaca", "comforts:hammock_red", "Hamaca", "Hammock", 15)));
        c.quest("interiorista").at(11, 4).milestone().size(2).after(all.toArray(QuestDef[]::new)).icon("cozyhome:oak_grandfather_clock")
                .title("Interiorista", "Interior designer")
                .task(QuestTask.checkmark().withTitle("¡Casa de revista!", "Magazine-worthy home!"))
                .carins(500);
    }

    private static void blocks(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("bloques", group, "rechiseled:chisel", "Bloques decorativos", "Decorative blocks")
                .subtitle("Rechiseled, Moar Concrete y Carved Wood.", "Rechiseled, Moar Concrete and Carved Wood.");
        QuestDef hub = hub(c, anchors.welcome(), "rechiseled:chisel", "Constructores", "Builders",
                "Con el cincel de Rechiseled cambias el diseño de muchos bloques. Moar Concrete y Carved Wood añaden más variantes.",
                "The Rechiseled chisel changes the design of many blocks. Moar Concrete and Carved Wood add more variants.");
        List<QuestDef> all = grid(c, hub, 1.5, 0, 5,
                it("cincel", "rechiseled:chisel", "Cincel", "Chisel", 20),
                it("ladrillos_hormigon", "moarconcrete:red_concrete_bricks", "Ladrillos de hormigón", "Concrete bricks", 15),
                it("escaleras_hormigon", "moarconcrete:red_concrete_stairs", "Escaleras de hormigón", "Concrete stairs", 10),
                it("losas_hormigon", "moarconcrete:red_concrete_slab", "Losas de hormigón", "Concrete slabs", 10),
                it("muro_hormigon", "moarconcrete:red_concrete_wall", "Muro de hormigón", "Concrete wall", 10),
                it("mosaico", "carved_wood:oak_mosaic", "Mosaico de roble", "Oak mosaic", 10),
                it("azulejos", "carved_wood:oak_tiles", "Azulejos de roble", "Oak tiles", 10),
                it("pilar", "carved_wood:oak_pillar", "Pilar de roble", "Oak pillar", 10),
                it("tablas", "carved_wood:oak_boards", "Tablas de roble", "Oak boards", 10),
                it("farol_madera", "carved_wood:oak_lantern", "Farol de roble", "Oak lantern", 15));
        c.quest("arquitecto").at(9.5, 0.75).milestone().after(all.toArray(QuestDef[]::new)).icon("rechiseled:chisel")
                .title("Arquitecto", "Architect")
                .task(QuestTask.checkmark().withTitle("¡Todos los bloques!", "All the blocks!"))
                .carins(250);
    }
}
