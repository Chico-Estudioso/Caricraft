package com.chicoestudioso.caricraft.core.quests.content;

import com.chicoestudioso.caricraft.core.quests.ChapterDef;
import com.chicoestudioso.caricraft.core.quests.QuestBook;
import com.chicoestudioso.caricraft.core.quests.QuestDef;
import com.chicoestudioso.caricraft.core.quests.QuestStats;
import com.chicoestudioso.caricraft.core.quests.QuestTask;

/**
 * Capítulos nuevos del libro v9: Caritech 4 (Gigaconstructor, gadgets, portabaterías y armaduras mecanizadas), el casino con su
 * club de entrenadores, y el banco con el cofre comunitario y el trabajo de la aldea sin chunks cargados.
 */
final class V9Chapters {
    private V9Chapters() {
    }

    private static QuestTask stat(String key, long n, String es, String en) {
        return QuestTask.stat(QuestStats.id(key), (int) n).withTitle(es, en);
    }

    private static void ladder(ChapterDef c, String key, long[] amounts, String es, String en, long base, double per, long cap,
                               String icon, QuestDef after, double x, double y) {
        Kit.ladder(c, new Kit.Ladder(key, amounts, n -> QuestTask.stat(QuestStats.id(key), (int) n), es, en, Kit.scale(base, per, cap), icon),
                after, x, y, 1.5, 0);
    }

    // ---------------------------------------------------------------- Caritech 4

    static void addCaritech4(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("gigaconstructor", group, "caricraft:building_gadget", "Gigaconstructor y gadgets",
                        "Gigaconstructor & gadgets")
                .subtitle("Caritech 4: construir, cambiar, quitar y copiar a lo grande, con energía.",
                        "Caritech 4: build, swap, remove and copy big, with energy.");
        QuestDef app = c.quest("giga_app").at(0, 0).after(anchors.phone()).shape("diamond").size(1.25).icon("caricraft:building_gadget")
                .title("El Gigaconstructor", "The Gigaconstructor")
                .line("Compra la app &eGigaconstructor&r en la sección Caritech del CariPhone: con una mesa de crafteo cerca, abre su taller.",
                        "Buy the &eGigaconstructor&r app in the CariPhone's Caritech section: with a crafting table nearby, it opens its workshop.")
                .line("Ahí se fabrican los gadgets y el portabaterías, cargados con la energía de sus baterías.",
                        "That's where gadgets and the battery pack are made, charged with the energy of its batteries.")
                .task(stat("gigaconstructor", 1, "Gigaconstructor comprado", "Gigaconstructor bought"))
                .item("minecraft:redstone", 16)
                .carins(40);
        QuestDef building = c.quest("gadget_construccion").at(1.5, -1).after(app).icon("caricraft:building_gadget")
                .title("Gadget de construcción", "Building gadget")
                .line("Pone columnas, muros y suelos enteros de un clic con los bloques de tu inventario. Deshacer devuelve los bloques.",
                        "Places whole columns, walls and floors in one click with blocks from your inventory. Undo gives them back.")
                .task(QuestTask.item("caricraft:building_gadget"))
                .item("minecraft:stone_bricks", 64)
                .carins(30);
        c.quest("gadget_intercambio").at(3, -1).after(building).icon("caricraft:exchanging_gadget")
                .title("Gadget de intercambio", "Exchanging gadget")
                .line("Cambia una superficie por otro bloque y te devuelve lo que quita (como con toque de seda).",
                        "Swaps a surface for another block and gives back what it removes (like silk touch).")
                .task(QuestTask.item("caricraft:exchanging_gadget"))
                .carins(30);
        c.quest("gadget_destruccion").at(1.5, 0).after(app).icon("caricraft:destruction_gadget")
                .title("Gadget de destrucción", "Destruction gadget")
                .line("Vacía una zona de golpe (y se puede deshacer). Respeta las protecciones del terreno.",
                        "Clears an area at once (and can be undone). It respects land protections.")
                .task(QuestTask.item("caricraft:destruction_gadget"))
                .carins(30);
        QuestDef copy = c.quest("gadget_copiar").at(1.5, 1).after(app).icon("caricraft:copy_paste_gadget")
                .title("Copiar y pegar", "Copy and paste")
                .line("Marca dos esquinas, copia la construcción y pégala en otro sitio con los materiales que pide su lista.",
                        "Mark two corners, copy the build and paste it elsewhere with the materials its list asks for.")
                .task(QuestTask.item("caricraft:copy_paste_gadget"))
                .carins(40);
        c.quest("portabaterias").at(3, 1).after(copy).icon("caricraft:battery_pack")
                .title("Portabaterías", "Battery pack")
                .line("Lleva baterías encima y recarga los gadgets del inventario mientras trabajas.",
                        "Carry batteries with you and recharge the gadgets in your inventory while you work.")
                .task(QuestTask.item("caricraft:battery_pack"))
                .item("caricraft:battery_copper", 1)
                .carins(30);
        QuestDef armour = c.quest("armadura_mecanizada").at(0, 3).after(app).milestone().icon("minecraft:netherite_chestplate")
                .title("Armadura mecanizada", "Mechanized armour")
                .line("El Infusor mecánico también mecaniza armaduras: cada pieza gana atributos propios (vida, defensa, velocidad…).",
                        "The Mechanical Infuser also mechanizes armour: each piece gains its own attributes (health, defence, speed…).")
                .line("Una armadura en la mano no cuenta: hay que llevarla puesta.", "Armour held in hand doesn't count: you have to wear it.")
                .task(stat("mech_armor_infusions", 1, "Una mecanización de armadura", "One armour mechanization"))
                .item("caricraft:mechanical_orb", 2)
                .carins(40);
        ladder(c, "mech_armor_infusions", Kit.of(4, 12, 30), "{n} mecanizaciones de armadura", "{n} armour mechanizations",
                40, 2, 150, "minecraft:netherite_chestplate", armour, 1.5, 3);
    }

    // ---------------------------------------------------------------- casino y club

    static void addCasino(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("casino", group, "caricraft:club_terminal", "Casino y club", "Casino & club")
                .subtitle("El club de entrenadores Pokémon de la aldea: equipos, entrenamientos y apuestas.",
                        "The village's Pokémon trainers club: teams, training and bets.");
        QuestDef casino = c.quest("casino").at(0, 0).after(anchors.phone()).shape("diamond").size(1.25).icon("caricraft:club_terminal")
                .title("¡Abrimos el casino!", "We opened the casino!")
                .line("Con la aldea a nivel 3, declara el &eCasino&r: el terminal del club (con energía), 4 luces y un cartel.",
                        "With the village at level 3, declare the &eCasino&r: the club terminal (powered), 4 lights and a sign.")
                .line("Sin crupier no abre: dale ese oficio a un vecino.", "It won't open without a croupier: give that job to a neighbour.")
                .task(stat("casino_built", 1, "Casino construido", "Casino built"))
                .item("minecraft:lantern", 4)
                .carins(50);
        QuestDef trainers = c.quest("club_miembros").at(1.5, 0).after(casino).icon("cobblemon:poke_ball")
                .title("Nuestro club", "Our club")
                .line("Apunta vecinos al club desde la app &eClub&r y recomiéndales Pokémon de los que ha capturado el dúo.",
                        "Enroll neighbours in the club from the &eClub&r app and recommend them Pokémon the duo has caught.")
                .task(stat("club_trainers", 3, "3 entrenadores en el club", "3 trainers in the club"))
                .carins(40);
        QuestDef train = c.quest("club_entrenar").at(3, 0).after(trainers).icon("cobblemon:exp_candy_m")
                .title("Entrenamiento", "Training")
                .line("Entrena a un vecino del club una vez al día: sube de nivel y su equipo con él.",
                        "Train a club neighbour once a day: they level up, and their team with them.")
                .task(stat("club_trainings", 1, "Un entrenamiento", "One training"))
                .carins(25);
        ladder(c, "club_trainings", Kit.of(7, 30), "{n} entrenamientos", "{n} trainings", 30, 2, 120, "cobblemon:exp_candy_l", train, 4.5, 0);
        QuestDef bet = c.quest("club_apuesta").at(1.5, 1.5).after(trainers).icon("minecraft:gold_nugget")
                .title("Primera apuesta ganada", "First bet won")
                .line("Apuesta Carins en la cartelera del día. El resultado sale de una semilla que solo conoce el servidor.",
                        "Bet Carins on the day's card. The result comes from a seed only the server knows.")
                .line("Juega con cabeza: también se puede mirar el combate sin apostar.", "Play smart: you can also just watch the battle.")
                .task(stat("club_bets_won", 1, "Una apuesta ganada", "One bet won"))
                .carins(30);
        ladder(c, "club_bets_won", Kit.of(5, 20, 50), "{n} apuestas ganadas", "{n} bets won", 40, 1.5, 150, "minecraft:gold_ingot", bet, 3, 1.5);
    }

    // ---------------------------------------------------------------- banco y cofre comunitario

    static void addStore(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("banco_cofre", group, "caricraft:communal_chest", "Banco y cofre comunitario",
                        "Bank & communal chest")
                .subtitle("El dinero y las cosas de la aldea: banco, cofre comunitario y trabajo sin estar cerca.",
                        "The village's money and goods: bank, communal chest and work while you're away.");
        QuestDef chest = c.quest("cofre_comunitario").at(0, 0).after(anchors.phone()).shape("diamond").size(1.25)
                .icon("caricraft:communal_chest")
                .title("Cofre comunitario", "Communal chest")
                .line("Fabrica un &eCofre comunitario&r y ponlo dentro de la aldea: los trabajadores dejan ahí 2/5 de lo que producen.",
                        "Craft a &eCommunal chest&r and place it inside the village: workers leave 2/5 of what they produce there.")
                .line("Solo lo abren los dueños de la aldea, y cabe muchísimo.", "Only the village owners can open it, and it holds a huge amount.")
                .task(QuestTask.item("caricraft:communal_chest"))
                .item("minecraft:barrel", 2)
                .carins(30);
        QuestDef first = c.quest("cofre_primeros").at(1.5, 0).after(chest).icon("minecraft:wheat")
                .title("La parte de la aldea", "The village's share")
                .line("Cuando tus trabajadores producen, una parte va sola al cofre comunitario.",
                        "When your workers produce, a share goes to the communal chest on its own.")
                .task(stat("communal_items", 64, "64 objetos en el cofre comunitario", "64 items in the communal chest"))
                .carins(25);
        ladder(c, "communal_items", Kit.of(1_000, 10_000, 50_000), "{n} objetos al cofre comunitario", "{n} items to the communal chest",
                40, 0.01, 200, "caricraft:communal_chest", first, 3, 0);
        QuestDef offline = c.quest("trabajo_lejos").at(1.5, 1.5).after(first).icon("minecraft:clock")
                .title("Trabajan aunque no estés", "They work while you're away")
                .line("Con la aldea descargada, los trabajadores siguen produciendo a su ritmo (hay que verles trabajar un rato antes).",
                        "With the village unloaded, workers keep producing at their own pace (you have to see them work for a while first).")
                .line("Al cerrar el día, 2/5 van al cofre comunitario y el resto al cofre de la aldea.",
                        "When the day closes, 2/5 go to the communal chest and the rest to the village chest.")
                .task(stat("offline_items", 100, "100 objetos producidos sin cargar", "100 items produced while unloaded"))
                .carins(30);
        ladder(c, "offline_items", Kit.of(2_000, 20_000), "{n} objetos producidos sin cargar", "{n} items produced while unloaded",
                40, 0.01, 150, "minecraft:clock", offline, 3, 1.5);
        c.quest("banco").at(0, 3).after(chest).milestone().icon("minecraft:gold_block")
                .title("Banco de la aldea", "Village bank")
                .line("Declara el &eBanco&r (atril, bloque de oro y cofre) y dale un banquero: la tesorería crece y el dúo gana un 2 % extra de Carins.",
                        "Declare the &eBank&r (lectern, gold block and chest) and give it a banker: the treasury grows and the duo earns 2% extra Carins.")
                .task(stat("bank_built", 1, "Banco construido", "Bank built"))
                .item("minecraft:gold_ingot", 8)
                .carins(50);
    }
}
