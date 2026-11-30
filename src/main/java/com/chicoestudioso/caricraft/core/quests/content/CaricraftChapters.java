package com.chicoestudioso.caricraft.core.quests.content;

import com.chicoestudioso.caricraft.core.quests.ChapterDef;
import com.chicoestudioso.caricraft.core.quests.PokeGoal;
import com.chicoestudioso.caricraft.core.quests.QuestBook;
import com.chicoestudioso.caricraft.core.quests.QuestDef;
import com.chicoestudioso.caricraft.core.quests.QuestStats;
import com.chicoestudioso.caricraft.core.quests.QuestTask;

import java.util.List;
import java.util.function.LongFunction;

/**
 * Capítulos propios de Caricraft, en tres grupos: CariPhone, Vida en dúo y CobbleCentro. Las tareas
 * leen las estadísticas {@code caricraft:*} que el servidor copia del grupo de cada jugador
 * ({@link QuestStats}). El Desafío Dúo tiene su propio grupo ({@link ChallengeChapters}).
 */
final class CaricraftChapters {
    private CaricraftChapters() {
    }

    private static LongFunction<QuestTask> stat(String key) {
        return n -> QuestTask.stat(QuestStats.id(key), (int) n);
    }

    private static List<QuestDef> ladder(ChapterDef c, String key, long[] amounts, String es, String en, long base, double per,
                                         long cap, String icon, QuestDef after, double x, double y) {
        return Kit.ladder(c, new Kit.Ladder(key, amounts, stat(key), es, en, Kit.scale(base, per, cap), icon), after, x, y, 1.5, 0);
    }

    // ================================================================== CariPhone

    static void addPhone(QuestBook book, QuestBook.Group group, Anchors anchors) {
        QuestDef allApps = apps(book, group, anchors);
        market(book, group, anchors);
        elite(book, group, anchors, allApps);
        routine(book, group, anchors);
    }

    private static void elite(QuestBook book, QuestBook.Group group, Anchors anchors, QuestDef allApps) {
        ChapterDef c = book.chapter("tienda_elite", group, "minecraft:netherite_sword", "Tienda Élite", "Elite Shop")
                .subtitle("La app de lujo: equipo encantado, libros, recursos a montones y objetos imposibles.",
                        "The luxury app: enchanted gear, books, resources by the stack and impossible items.");
        QuestDef savings = c.quest("ahorro_elite").at(0, 0).after(anchors.phone()).shape("diamond").icon("minecraft:gold_block")
                .title("Ahorrando para lo mejor", "Saving for the best")
                .line("La Tienda Élite cuesta 2.000 Carins. Juntad el dinero entre los dos.",
                        "The Elite Shop costs 2,000 Carins. Save up together.")
                .task(QuestTask.stat(QuestStats.id("carins"), 2000).withTitle("2.000 Carins en el monedero", "2,000 Carins in the wallet"))
                .carins(50);
        QuestDef owned = c.quest("abierta").at(1.5, 0).after(savings, allApps).milestone().icon("minecraft:netherite_sword")
                .title("¡Tienda Élite abierta!", "Elite Shop open!")
                .line("Compra la app Tienda Élite en la tienda del CariPhone.", "Buy the Elite Shop app in the CariPhone shop.")
                .line("Es la última app: la tienda solo la vende cuando el dúo ya tiene todas las demás. Una vez comprada, "
                                + "no se vuelve a bloquear aunque salgan apps nuevas.",
                        "It's the last app: the shop only sells it once your duo owns every other app. Once bought, it never "
                                + "locks again, even if new apps come out.")
                .line("Dentro también está el cambio de Carins por esmeraldas y CobbleDollars.",
                        "Inside there is also the Carins exchange for emeralds and CobbleDollars.")
                .task(QuestTask.stat(QuestStats.id("elite_owned"), 1).withTitle("Tienda Élite comprada", "Elite Shop bought"))
                .carins(150);
        ladder(c, "elite_purchases", Kit.of(1, 5, 10, 25, 50, 100), "{n} compras en la Tienda Élite", "{n} Elite Shop purchases",
                30, 4, 600, "minecraft:emerald", owned, 3, 0);
        ladder(c, "elite_spent", Kit.of(5000, 25000, 50000, 100000, 250000), "{n} Carins gastados en la Tienda Élite",
                "{n} Carins spent at the Elite Shop", 50, 0.004, 1200, "minecraft:gold_ingot", owned, 0, 2);
        String[][] goals = {
                {"inmortal", "minecraft:totem_of_undying", "Inmortal", "Immortal", "Un tótem de la inmortalidad: en Cobbleverse no hay evocadores.",
                        "A totem of undying: there are no evokers in Cobbleverse."},
                {"caja_shulker", "minecraft:shulker_box", "Caja de shulker", "Shulker box", "Un inventario que se lleva puesto.",
                        "An inventory you can carry around."},
                {"faro", "minecraft:beacon", "Luz del faro", "Beacon light", "Sin Wither no hay estrella del Nether… salvo en la Tienda Élite.",
                        "No Wither means no nether star… except at the Elite Shop."},
                {"alquimista", "minecraft:brewing_stand", "Alquimista", "Alchemist", "Con las varas de blaze de la tienda ya podéis hacer pociones.",
                        "With the shop's blaze rods you can finally brew potions."},
                {"conducto", "minecraft:conduit", "Conducto", "Conduit", "Respira bajo el agua y ve en la oscuridad del mar.",
                        "Breathe underwater and see in the dark sea."},
                {"elitros_elite", "minecraft:elytra", "Alas de lujo", "Luxury wings", "Élitros con Irrompibilidad III y Reparación.",
                        "Elytra with Unbreaking III and Mending."}};
        for (int i = 0; i < goals.length; i++) {
            String[] g = goals[i];
            c.quest(g[0]).at(1.5 * i, 4).after(owned).optional().hideDependencyLines()
                    .title(g[2], g[3])
                    .line(g[4], g[5])
                    .task(QuestTask.item(g[1]))
                    .carins(100);
        }
    }

    /** @return la misión «Todas las apps», de la que depende la Tienda Élite */
    private static QuestDef apps(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("cariphone", group, "caricraft:cariphone", "Apps y misiones", "Apps & missions")
                .subtitle("La tienda de apps y las misiones del CariPhone.", "The CariPhone app shop and missions.");
        List<QuestDef> apps = ladder(c, "apps_owned", Kit.of(2, 3, 4, 5, 6, 7), "{n} apps compradas", "{n} apps bought",
                0, 40, 300, "minecraft:emerald", anchors.phone(), 0, 0);
        QuestDef all = c.quest("todas_las_apps").at(9, 0).after(apps.get(5)).optional().milestone().icon("minecraft:emerald_block")
                .title("Todas las apps", "Every app")
                .line("Crónicas, Exploración, Estadísticas, CariLens, TP Dúo, CariCamp, CariBox y Hucha.",
                        "Chronicles, Explorer, Stats, CariLens, Duo TP, CariCamp, CariBox and Piggy Bank.")
                .line("Con todas ellas se puede comprar la última: la Tienda Élite.",
                        "With all of them you can buy the last one: the Elite Shop.")
                .task(QuestTask.stat(QuestStats.id("apps_owned"), 8).withTitle("8 apps compradas", "8 apps bought"))
                .carins(500);
        List<QuestDef> missions = ladder(c, "missions_claimed", Kit.of(5, 10, 25, 50, 100, 150, 250, 500, 1000),
                "{n} misiones del CariPhone", "{n} CariPhone missions", 20, 1.2, 1500, "minecraft:writable_book", anchors.phone(), 0, 2);
        missions.get(3).item("cobblemon:exp_candy_m", 3);
        missions.get(6).item("cobblemon:rare_candy", 3);
        // De serie hay 9: CariBox (3), Centro rápido (2), Más expediciones (2) y Radar variocolor (2). El álbum ya no tiene
        // límite, así que sus ampliaciones solo se venden si el servidor se lo pone.
        List<QuestDef> upgrades = ladder(c, "upgrades", Kit.of(1, 3, 5, 8, 9), "{n} mejoras compradas", "{n} upgrades bought",
                20, 30, 500, "minecraft:anvil", apps.get(0), 0, 4);
        upgrades.get(0).line("Ampliaciones de CariBox y mejoras del CobbleCentro (y del álbum, si el servidor le pone límite).",
                "CariBox expansions and CobbleCentro upgrades (and album ones, if the server limits it).");
        upgrades.get(4).title("Todo mejorado", "Fully upgraded");
        upgrades.get(4).optional();
        return all;
    }

    private static void market(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("mercado", group, "minecraft:chest", "Mercado y Carins", "Market & Carins")
                .subtitle("Ahorra, compra en el Mercado y en la tienda.", "Save, buy at the Market and in the shop.");
        ladder(c, "carins", Kit.of(250, 500, 1000, 2500, 5000, 10000, 25000), "{n} Carins en el monedero", "{n} Carins in the wallet",
                20, 0.015, 400, "minecraft:gold_ingot", anchors.phone(), 0, 0);
        List<QuestDef> market = ladder(c, "market_purchases", Kit.of(1, 5, 10, 25, 50, 100), "{n} compras en el Mercado",
                "{n} Market purchases", 20, 3, 400, "minecraft:chest", anchors.phone(), 0, 2);
        market.get(0).line("El Mercado del CariPhone vende objetos por Carins con stock diario.",
                "The CariPhone Market sells items for Carins with daily stock.");
        ladder(c, "purchases", Kit.of(1, 5, 10, 20), "{n} compras en la tienda", "{n} shop purchases",
                20, 10, 300, "minecraft:emerald", anchors.phone(), 0, 4);
    }

    private static void routine(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("rutina", group, "minecraft:campfire", "Rutina y medallas", "Routine & medals")
                .subtitle("Racha diaria, eventos semanales y medallas de la Vitrina.", "Daily streak, weekly events and Showcase medals.");
        List<QuestDef> streak = ladder(c, "streak_best", Kit.of(2, 3, 5, 7, 14, 21, 30, 60, 100, 365), "Racha de {n} días", "{n}-day streak",
                15, 5, 2000, "minecraft:campfire", anchors.welcome(), 0, 0);
        streak.get(0).line("Reclamad una misión cada día para mantener la racha del dúo.",
                "Claim a mission every day to keep the duo streak.");
        streak.get(9).optional();
        List<QuestDef> weekly = ladder(c, "weekly_events", Kit.of(1, 3, 5, 10, 25, 50), "{n} eventos semanales", "{n} weekly events",
                40, 10, 600, "minecraft:firework_rocket", anchors.welcome(), 0, 2);
        weekly.get(0).line("Cada semana hay un reto común (capturas, minería, desafío…) con premio para el dúo.",
                "Every week there is a shared goal (catches, mining, challenge…) with a duo reward.");
        List<QuestDef> medals = ladder(c, "medals", Kit.of(1, 3, 5, 10, 15, 20, 30, 40), "{n} tramos de medalla", "{n} medal tiers",
                30, 12, 600, "caricraft:challenge_trophy", anchors.welcome(), 0, 4);
        medals.get(0).line("Las medallas de la Vitrina tienen bronce, plata y oro. Cada tramo cuenta.",
                "Showcase medals have bronze, silver and gold. Each tier counts.");
    }

    // ================================================================== Vida en dúo

    static void addDuo(QuestBook book, QuestBook.Group group, Anchors anchors) {
        trips(book, group, anchors);
        memories(book, group, anchors);
        piggyBank(book, group, anchors);
    }

    private static void trips(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("viajes", group, "minecraft:ender_pearl", "Viajes y campamento", "Trips & camp")
                .subtitle("TP Dúo, CariCamp y la app Exploración.", "Duo TP, CariCamp and the Explorer app.");
        QuestDef duo = anchors.duo();
        List<QuestDef> travels = ladder(c, "travels", Kit.of(1, 5, 10, 25, 50, 100, 250), "{n} viajes", "{n} trips",
                20, 1.5, 500, "minecraft:ender_pearl", duo, 0, 0);
        travels.get(0).title("Primer viaje", "First trip")
                .line("Con TP Dúo podéis ir uno junto al otro (estilo /tpa); con CariCamp, volver al campamento.",
                        "With Duo TP you can go to each other (like /tpa); with CariCamp, back to camp.");
        c.quest("campamento").at(0, 2).after(duo).icon("minecraft:campfire")
                .title("Campamento base", "Base camp")
                .line("Monta el campamento del dúo con la app CariCamp.", "Set up the duo camp with the CariCamp app.")
                .task(QuestTask.stat(QuestStats.id("camp_set"), 1).withTitle("Campamento montado", "Camp set up"))
                .carins(50);
        List<QuestDef> biomes = ladder(c, "biomes", Kit.of(5, 10, 15, 25, 40, 60, 80), "{n} biomas descubiertos", "{n} biomes discovered",
                20, 4, 500, "minecraft:compass", duo, 0, 4);
        biomes.get(0).line("Con la app Exploración, cada bioma nuevo cuenta (y da Carins).",
                "With the Explorer app, every new biome counts (and pays Carins).");
        biomes.get(6).optional();
    }

    private static void memories(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("recuerdos", group, "minecraft:spyglass", "Recuerdos del dúo", "Duo memories")
                .subtitle("Fotos de CariLens y notas en las crónicas.", "CariLens photos and chronicle notes.");
        QuestDef duo = anchors.duo();
        List<QuestDef> photos = ladder(c, "photos", Kit.of(1, 5, 10, 25, 50, 100, 150), "{n} fotos", "{n} photos",
                15, 2, 400, "minecraft:spyglass", duo, 0, 0);
        photos.get(0).title("¡Patata!", "Say cheese!")
                .line("Haz una foto con CariLens y guárdala en el álbum del dúo.", "Take a photo with CariLens and keep it in the duo album.");
        List<QuestDef> notes = ladder(c, "notes", Kit.of(1, 5, 10, 25, 50), "{n} notas en las crónicas", "{n} chronicle notes",
                15, 2, 150, "minecraft:book", duo, 0, 2);
        notes.get(0).line("Escribe una nota en las Crónicas del dúo: un recuerdo, un plan o una broma interna.",
                "Write a note in the duo Chronicles: a memory, a plan or an inside joke.");
    }

    private static void piggyBank(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("hucha", group, "minecraft:decorated_pot", "Hucha del dúo", "Duo piggy bank")
                .subtitle("Ahorrad juntos: la hucha crece cada día.", "Save together: the piggy bank grows every day.");
        QuestDef duo = anchors.duo();
        List<QuestDef> savings = ladder(c, "savings", Kit.of(100, 500, 1000, 2500, 5000, 10000, 25000), "{n} Carins en la hucha",
                "{n} Carins in the piggy bank", 20, 0.02, 500, "minecraft:decorated_pot", duo, 0, 0);
        savings.get(0).line("La hucha crece un poco cada día con lo que dejéis dentro todo el día.",
                "The piggy bank grows a little every day with what you leave inside all day.");
        ladder(c, "savings_interest", Kit.of(10, 50, 200, 500, 1000, 2500), "{n} Carins de intereses", "{n} Carins of interest",
                15, 0.2, 500, "minecraft:gold_nugget", savings.get(0), 0, 2);
    }

    // ================================================================== CobbleCentro

    static void addCobblecentro(QuestBook book, QuestBook.Group group, Anchors anchors) {
        gifts(book, group, anchors);
        expeditions(book, group, anchors);
        duoDex(book, group, anchors);
    }

    private static void gifts(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("regalos", group, "minecraft:chest", "Regalos e intercambios", "Gifts & trades")
                .subtitle("Regalo misterioso, intercambio prodigioso y venta de Pokémon.", "Mystery gift, wonder trade and selling Pokémon.");
        QuestDef start = anchors.firstCatch();
        ladder(c, "mystery_gifts", Kit.of(1, 5, 10, 25, 50, 100, 250), "{n} regalos misteriosos", "{n} mystery gifts",
                15, 1.5, 400, "minecraft:chest", start, 0, 0);
        ladder(c, "wonder_trades", Kit.of(1, 5, 10, 25, 50, 100), "{n} intercambios prodigiosos", "{n} wonder trades",
                20, 2.5, 300, "cobblemon:link_cable", start, 0, 2);
        ladder(c, "pokemon_sold", Kit.of(1, 5, 10, 25, 50, 100), "{n} Pokémon vendidos", "{n} Pokémon sold",
                15, 1.5, 200, "minecraft:emerald", start, 0, 4);
    }

    private static void expeditions(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("expediciones", group, "minecraft:compass", "Expediciones y cazas", "Expeditions & hunts")
                .subtitle("Expediciones, caza del día, entrenador personal y Centro de bolsillo.",
                        "Expeditions, daily hunt, personal trainer and Pocket Center.");
        QuestDef start = anchors.firstCatch();
        List<QuestDef> expeditions = ladder(c, "expeditions", Kit.of(1, 5, 10, 25, 50, 100, 200), "{n} expediciones", "{n} expeditions",
                20, 3, 600, "minecraft:compass", start, 0, 0);
        expeditions.get(0).line("Manda a un Pokémon de expedición y vuelve con objetos.", "Send a Pokémon on an expedition and it returns with items.");
        List<QuestDef> hunts = ladder(c, "hunts_cleared", Kit.of(1, 3, 5, 10, 25, 50, 100), "{n} cazas del día", "{n} daily hunts",
                30, 8, 800, "minecraft:bow", start, 0, 2);
        hunts.get(0).line("Completa los tres objetivos de la caza del día del CobbleCentro.",
                "Complete the three CobbleCentro daily hunt targets.");
        ladder(c, "pokemon_trained", Kit.of(5, 15, 25, 50, 100, 250), "{n} niveles con el entrenador", "{n} trainer levels",
                20, 1.5, 400, "cobblemon:exp_candy_m", start, 0, 4);
        ladder(c, "pocket_heals", Kit.of(1, 5, 10, 25, 50, 100), "{n} curas del Centro de bolsillo", "{n} Pocket Center heals",
                15, 1.5, 200, "cobblemon:hyper_potion", start, 0, 6);
    }

    private static void duoDex(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("pokedex_duo", group, "cobblemon:pokedex_red", "Pokédex del dúo", "Duo Pokédex")
                .subtitle("La vitrina compartida del CobbleCentro: especies, legendarios y variocolores.",
                        "The shared CobbleCentro showcase: species, legendaries and shinies.");
        QuestDef start = anchors.firstCatch();
        ladder(c, "duo_species", Kit.of(10, 25, 50, 100, 200, 300, 500), "{n} especies en la Pokédex del dúo",
                "{n} species in the duo Pokédex", 20, 1.5, 900, "cobblemon:pokedex_red", start, 0, 0);
        ladder(c, "duo_legends", Kit.of(1, 3, 5, 10), "{n} legendarios del dúo", "{n} duo legendaries",
                100, 80, 900, "minecraft:dragon_egg", start, 0, 2);
        ladder(c, "shiny_caught", Kit.of(1, 3, 5, 10, 25), "{n} variocolores del dúo", "{n} duo shinies",
                100, 40, 1200, "minecraft:nether_star", start, 0, 4);
        c.quest("capturas_juntos").at(0, 6).after(start).icon("cobblemon:great_ball")
                .title("Capturas en equipo", "Team catches")
                .line("Capturad 100 Pokémon cada uno o entre los dos: la Pokédex del dúo los suma.",
                        "Catch 100 Pokémon each or between you: the duo Pokédex adds them up.")
                .task(PokeGoal.catching(100).task())
                .carins(100);
    }
}
