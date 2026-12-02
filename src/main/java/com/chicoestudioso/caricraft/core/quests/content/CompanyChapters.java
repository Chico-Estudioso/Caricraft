package com.chicoestudioso.caricraft.core.quests.content;

import com.chicoestudioso.caricraft.core.quests.ChapterDef;
import com.chicoestudioso.caricraft.core.quests.QuestBook;
import com.chicoestudioso.caricraft.core.quests.QuestDef;
import com.chicoestudioso.caricraft.core.quests.QuestStats;
import com.chicoestudioso.caricraft.core.quests.QuestTask;

import java.util.List;

/**
 * Grupo «Caricraft · Compañía y aldea» (v8): fundar e inaugurar la aldea, vecinos y amistad, bodas e hijos, construcciones,
 * defensa y comercio. Las tareas leen las estadísticas del dúo ({@link QuestStats}); los premios son objetos útiles y pocos
 * Carins.
 */
final class CompanyChapters {
    private CompanyChapters() {
    }

    private static QuestTask stat(String key, long n, String es, String en) {
        return QuestTask.stat(QuestStats.id(key), (int) n).withTitle(es, en);
    }

    private static List<QuestDef> ladder(ChapterDef c, String key, long[] amounts, String es, String en, long base, double per,
                                         long cap, String icon, QuestDef after, double x, double y) {
        return Kit.ladder(c, new Kit.Ladder(key, amounts, n -> QuestTask.stat(QuestStats.id(key), (int) n), es, en,
                Kit.scale(base, per, cap), icon), after, x, y, 1.5, 0);
    }

    static void add(QuestBook book, QuestBook.Group group, Anchors anchors) {
        QuestDef founded = village(book, group, anchors);
        neighbours(book, group, founded);
        defense(book, group, founded);
    }

    private static QuestDef village(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("aldea", group, "minecraft:bell", "Nuestra aldea", "Our village")
                .subtitle("Funda una aldea con la app Compañía, trae vecinos y hazla crecer.",
                        "Found a village with the Company app, bring neighbours and make it grow.");
        QuestDef founded = c.quest("fundar").at(0, 0).after(anchors.phone()).shape("diamond").size(1.25).icon("minecraft:bell")
                .title("¡Fundamos una aldea!", "We founded a village!")
                .line("Abre la app &eCompañía&r del CariPhone (es gratis) y pulsa «Fundar la aldea aquí».",
                        "Open the &eCompany&r app on the CariPhone (it's free) and tap «Found the village here».")
                .line("Después elige el cofre de la aldea con clic derecho del CariPhone: ahí dejan los vecinos lo que producen.",
                        "Then pick the village chest by right-clicking it with the CariPhone: neighbours drop what they make there.")
                .task(stat("village_founded", 1, "Aldea fundada", "Village founded"))
                .item("minecraft:chest", 2)
                .carins(25);
        List<QuestDef> villagers = ladder(c, "villagers", Kit.of(1, 3, 6, 10, 15), "{n} vecinos en la aldea", "{n} neighbours in the village",
                15, 4, 120, "minecraft:villager_spawn_egg", founded, 1.5, 0);
        villagers.get(0).title("Primer vecino", "First neighbour")
                .line("Los vecinos no aparecen solos: en el tablón «Buscan aldea» hay gente buscando dónde vivir.",
                        "Neighbours don't just show up: the «Looking for a village» board has people looking for a home.")
                .line("Convéncelos por &eCariChat&r hablándoles de lo que les importa y la aldea tiene de verdad (casa, trabajo, seguridad…).",
                        "Convince them over &eCariChat&r by talking about what they care about and your village really has (a home, a job, safety…).")
                .item("minecraft:red_bed", 1);
        villagers.get(2).item("minecraft:bread", 16);
        villagers.get(4).item("minecraft:emerald", 16);
        QuestDef inaugurated = c.quest("inaugurar").at(0, 2).after(villagers.get(1)).milestone().icon("minecraft:gold_block")
                .title("Inauguración", "Grand opening")
                .line("Con unos cuantos vecinos, inaugura la aldea desde la app Aldea: quien lo hace es el alcalde.",
                        "With a few neighbours, open the village from the Village app: whoever does it becomes the mayor.")
                .line("A partir de ahí hay tesorería, banco y oficios nuevos.", "From then on there's a treasury, a bank and new jobs.")
                .task(stat("town_inaugurated", 1, "Aldea inaugurada", "Village inaugurated"))
                .item("minecraft:gold_ingot", 8)
                .carins(60);
        List<QuestDef> buildings = ladder(c, "buildings", Kit.of(1, 3, 6, 10), "{n} construcciones declaradas", "{n} buildings declared",
                20, 5, 120, "minecraft:oak_door", founded, 0, 4);
        buildings.get(0).title("Primera construcción", "First building")
                .line("Cada oficio necesita su puesto: casa, granja, aserradero, muelle, mina, cuartel, mercado, banco…",
                        "Each job needs its workplace: house, farm, sawmill, dock, mine, barracks, market, bank…")
                .line("Constrúyelo con los bloques que pide y declara la construcción desde la app Cari & Company.",
                        "Build it with the blocks it asks for and declare it from the Cari & Company app.")
                .item("minecraft:oak_log", 32);
        buildings.get(3).item("minecraft:diamond", 3);
        c.quest("cama_vecino").at(1.5, 2).after(inaugurated).optional().icon("minecraft:white_bed")
                .title("Una casa para cada uno", "A home for everyone")
                .line("Asigna una cama a cada vecino: de noche vuelven a dormir a ella.", "Give each neighbour a bed: at night they sleep in it.")
                .task(QuestTask.item("minecraft:white_bed", 3))
                .carins(15);
        return founded;
    }

    private static void neighbours(QuestBook book, QuestBook.Group group, QuestDef founded) {
        ChapterDef c = book.chapter("vecinos", group, "minecraft:poppy", "Vecinos y familia", "Neighbours & family")
                .subtitle("Habla con ellos, hazles regalos y ganaos su confianza. Quizá hasta haya boda.",
                        "Talk to them, give gifts and earn their trust. There may even be a wedding.");
        QuestDef friend = c.quest("amistad").at(0, 0).after(founded).shape("diamond").icon("minecraft:poppy")
                .title("Buenos vecinos", "Good neighbours")
                .line("Habla con tus vecinos cada día y hazles regalos (clic derecho con el objeto): suben los corazones.",
                        "Talk to your neighbours every day and give them gifts (right-click with the item): their hearts go up.")
                .line("Sin confianza no aceptan oficios: a partir de 10 corazones ya trabajan para la aldea.",
                        "Without trust they won't take jobs: from 10 hearts on they work for the village.")
                .task(stat("best_hearts", 10, "Un vecino con 10 corazones", "A neighbour with 10 hearts"))
                .item("minecraft:cookie", 16)
                .carins(15);
        List<QuestDef> hearts = ladder(c, "best_hearts", Kit.of(25, 50, 75, 100), "Un vecino con {n} corazones", "A neighbour with {n} hearts",
                15, 0.6, 80, "minecraft:pink_tulip", friend, 1.5, 0);
        hearts.get(3).title("Amistad máxima", "Best friends").item("minecraft:diamond", 2);
        QuestDef wedding = c.quest("boda").at(0, 2).after(hearts.get(1)).milestone().icon("caricraft:wedding_ring")
                .title("¡Vivan los novios!", "Here comes the bride!")
                .line("Con mucha confianza, un vecino puede casarse contigo (con un anillo de boda) o con otro vecino.",
                        "With enough trust, a neighbour can marry you (with a wedding ring) or another neighbour.")
                .task(stat("marriages", 1, "Una boda en la aldea", "A wedding in the village"))
                .item("minecraft:cake", 1)
                .item("minecraft:firework_rocket", 16)
                .carins(50);
        QuestDef baby = c.quest("bebe").at(1.5, 2).after(wedding).icon("caricraft:baby_girl")
                .title("¡Ha nacido!", "It's a baby!")
                .line("Los matrimonios pueden tener hijos. El bebé crece en la aldea y de mayor será un vecino más.",
                        "Married couples can have children. The baby grows up in the village and will become a neighbour.")
                .task(stat("village_children", 1, "Un niño de la aldea", "A village child"))
                .item("minecraft:milk_bucket", 1)
                .carins(40);
        c.quest("familia_grande").at(3, 2).after(baby).optional().shape("hexagon").icon("caricraft:baby_boy")
                .title("Familia numerosa", "Big family")
                .task(stat("village_children", 3, "Tres niños de la aldea", "Three village children"))
                .item("minecraft:golden_apple", 2)
                .carins(60);
        c.quest("carichat").at(0, 4).after(friend).optional().icon("caricraft:cariphone")
                .title("Mensajes con los vecinos", "Texting the neighbours")
                .line("En &eCariChat&r puedes escribirles: responden según su personalidad y se acuerdan de lo que habláis (sin IA).",
                        "In &eCariChat&r you can text them: they answer according to their personality and remember what you talk about (no AI).")
                .task(QuestTask.checkmark().withTitle("He escrito a un vecino", "I texted a neighbour"))
                .carins(10);
    }

    private static void defense(QuestBook book, QuestBook.Group group, QuestDef founded) {
        ChapterDef c = book.chapter("defensa_comercio", group, "minecraft:iron_sword", "Defensa y comercio", "Defence & trade")
                .subtitle("Equipa a los vecinos para los asedios y saca partido de los puestos, el comprador y el mercado negro.",
                        "Equip your neighbours for sieges and make the most of the stalls, the buyer and the black market.");
        QuestDef equip = c.quest("equipar").at(0, 0).after(founded).shape("diamond").icon("minecraft:iron_chestplate")
                .title("Guardia de la aldea", "Village guard")
                .line("Desde la pantalla del vecino, botón «Equipo»: armadura, arma y flechas. Equipados, defienden la aldea.",
                        "From the neighbour's screen, «Equipment» button: armour, weapon and arrows. Equipped, they defend the village.")
                .task(QuestTask.item("minecraft:iron_sword"))
                .task(QuestTask.item("minecraft:iron_chestplate"))
                .item("minecraft:arrow", 32)
                .carins(15);
        List<QuestDef> sieges = ladder(c, "sieges_won", Kit.of(1, 3, 5, 10), "{n} asedios ganados", "{n} sieges won",
                30, 10, 200, "minecraft:shield", equip, 1.5, 0);
        sieges.get(0).title("Primer asedio ganado", "First siege won")
                .line("Cada pocas noches de desafío llega un asedio con oleadas desde el borde de la aldea. Se gana con el 60 % de la aldea en pie.",
                        "Every few challenge nights a siege comes in waves from the edge of the village. You win with 60% of the village standing.")
                .item("minecraft:golden_apple", 1);
        sieges.get(3).item("minecraft:totem_of_undying", 1);
        QuestDef stalls = c.quest("puestos").at(0, 2).after(founded).icon("minecraft:emerald")
                .title("De compras por la aldea", "Shopping in the village")
                .line("En la app Aldea → Comercio, cada vecino tiene un puesto con cosas de su oficio, con descuento por corazones.",
                        "In the Village app → Trade, each neighbour has a stall with goods from their job, discounted by hearts.")
                .task(stat("goods_bought", 1, "Una compra en un puesto", "A stall purchase"))
                .carins(10);
        ladder(c, "goods_bought", Kit.of(10, 50), "{n} compras en los puestos", "{n} stall purchases",
                15, 0.8, 60, "minecraft:emerald", stalls, 1.5, 2);
        QuestDef buyer = c.quest("comprador").at(0, 4).after(founded).icon("minecraft:gold_nugget")
                .title("Llega el comprador", "The buyer is here")
                .line("Día sí, día no, pasa un comprador de mercancías que paga en la tesorería de la aldea.",
                        "Every other day a goods buyer comes by and pays into the village treasury.")
                .task(stat("buyer_carins", 100, "100 Carins del comprador", "100 Carins from the buyer"))
                .carins(15);
        ladder(c, "buyer_carins", Kit.of(1000, 5000), "{n} Carins del comprador", "{n} Carins from the buyer",
                20, 0.01, 80, "minecraft:gold_ingot", buyer, 1.5, 4);
        c.quest("mercado_negro").at(0, 6).after(sieges.get(0)).optional().icon("minecraft:netherite_scrap")
                .title("Mercado negro", "Black market")
                .line("Tras ganar un asedio abre el mercado negro: tótems, libros por encima del máximo y Pokémon peculiares.",
                        "After winning a siege the black market opens: totems, books above the max level and peculiar Pokémon.")
                .task(stat("black_market", 1, "Una compra en el mercado negro", "A black market purchase"))
                .carins(25);
    }
}
