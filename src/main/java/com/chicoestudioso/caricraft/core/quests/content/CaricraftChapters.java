package com.chicoestudioso.caricraft.core.quests.content;

import com.chicoestudioso.caricraft.core.quests.ChapterDef;
import com.chicoestudioso.caricraft.core.quests.QuestBook;
import com.chicoestudioso.caricraft.core.quests.QuestDef;
import com.chicoestudioso.caricraft.core.quests.QuestStats;
import com.chicoestudioso.caricraft.core.quests.QuestTask;

import java.util.List;
import java.util.function.LongFunction;

/**
 * Grupo «Caricraft»: el progreso propio del mod. Todas las tareas leen las estadísticas
 * {@code caricraft:*} que el servidor copia del grupo de cada jugador ({@link QuestStats}).
 */
final class CaricraftChapters {
    private CaricraftChapters() {
    }

    /** @return la misión de inicio del Desafío Dúo (el capítulo Cazador cuelga de ella) */
    static QuestDef add(QuestBook book, QuestBook.Group group, Anchors anchors) {
        phone(book, group, anchors);
        duo(book, group, anchors);
        QuestDef challenge = challenge(book, group, anchors);
        routine(book, group, anchors);
        cobblecentro(book, group, anchors);
        return challenge;
    }

    private static LongFunction<QuestTask> stat(String key) {
        return n -> QuestTask.stat(QuestStats.id(key), (int) n);
    }

    private static List<QuestDef> ladder(ChapterDef c, String key, long[] amounts, String es, String en, long base, double per,
                                         long cap, String icon, QuestDef after, double x, double y) {
        return Kit.ladder(c, new Kit.Ladder(key, amounts, stat(key), es, en, Kit.scale(base, per, cap), icon), after, x, y, 1.5, 0);
    }

    private static void phone(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("cariphone", group, "caricraft:cariphone", "CariPhone", "CariPhone")
                .subtitle("Apps, misiones, Carins y Mercado.", "Apps, missions, Carins and the Market.");
        List<QuestDef> apps = ladder(c, "apps_owned", Kit.of(2, 4, 6), "{n} apps compradas", "{n} apps bought",
                0, 40, 300, "minecraft:emerald", anchors.phone(), 0, 0);
        c.quest("todas_las_apps").at(4.5, 0).after(apps.get(2)).optional().milestone().icon("minecraft:emerald_block")
                .title("Todas las apps", "Every app")
                .line("Crónicas, Exploración, Estadísticas, CariLens, TP Dúo, CariCamp, CariBox y Hucha.",
                        "Chronicles, Explorer, Stats, CariLens, Duo TP, CariCamp, CariBox and Piggy Bank.")
                .task(QuestTask.stat(QuestStats.id("apps_owned"), 8).withTitle("8 apps compradas", "8 apps bought"))
                .carins(500);
        List<QuestDef> missions = ladder(c, "missions_claimed", Kit.of(5, 10, 25, 50, 100, 250, 500),
                "{n} misiones del CariPhone", "{n} CariPhone missions", 20, 1.5, 1000, "minecraft:writable_book", anchors.phone(), 0, 2);
        missions.get(3).item("cobblemon:exp_candy_m", 3);
        ladder(c, "carins", Kit.of(500, 2500, 10000), "{n} Carins en el monedero", "{n} Carins in the wallet",
                20, 0.02, 300, "minecraft:gold_ingot", anchors.phone(), 0, 4);
        List<QuestDef> market = ladder(c, "market_purchases", Kit.of(1, 10, 50), "{n} compras en el Mercado", "{n} Market purchases",
                20, 4, 300, "minecraft:chest", anchors.phone(), 0, 6);
        market.get(0).line("El Mercado del CariPhone vende objetos por Carins con stock diario.",
                "The CariPhone Market sells items for Carins with daily stock.");
        List<QuestDef> upgrades = ladder(c, "upgrades", Kit.of(1, 5, 13), "{n} mejoras compradas", "{n} upgrades bought",
                20, 30, 500, "minecraft:anvil", apps.get(0), 0, 8);
        upgrades.get(0).line("Ampliaciones del álbum y de CariBox, y mejoras del CobbleCentro.",
                "Album and CariBox expansions, and CobbleCentro upgrades.");
        upgrades.get(2).optional();
    }

    private static void duo(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("vida_duo", group, "minecraft:cake", "Vida en dúo", "Duo life")
                .subtitle("Viajes, campamento, fotos, crónicas, exploración y la hucha del dúo.",
                        "Trips, camp, photos, chronicles, exploring and the duo piggy bank.");
        QuestDef duo = anchors.duo();
        List<QuestDef> travels = ladder(c, "travels", Kit.of(1, 10, 50, 150), "{n} viajes", "{n} trips",
                20, 2, 400, "minecraft:ender_pearl", duo, 0, 0);
        travels.get(0).title("Primer viaje", "First trip")
                .line("Con TP Dúo podéis ir uno junto al otro (estilo /tpa); con CariCamp, volver al campamento.",
                        "With Duo TP you can go to each other (like /tpa); with CariCamp, back to camp.");
        c.quest("campamento").at(6, 0).after(duo).icon("minecraft:campfire")
                .title("Campamento base", "Base camp")
                .line("Monta el campamento del dúo con la app CariCamp.", "Set up the duo camp with the CariCamp app.")
                .task(QuestTask.stat(QuestStats.id("camp_set"), 1).withTitle("Campamento montado", "Camp set up"))
                .carins(50);
        List<QuestDef> photos = ladder(c, "photos", Kit.of(1, 10, 50, 150), "{n} fotos", "{n} photos",
                15, 2, 400, "minecraft:spyglass", duo, 0, 2);
        photos.get(0).title("¡Patata!", "Say cheese!")
                .line("Haz una foto con CariLens y guárdala en el álbum del dúo.", "Take a photo with CariLens and keep it in the duo album.");
        ladder(c, "notes", Kit.of(1, 10, 50), "{n} notas en las crónicas", "{n} chronicle notes",
                15, 2, 150, "minecraft:book", duo, 0, 4);
        List<QuestDef> biomes = ladder(c, "biomes", Kit.of(5, 15, 30, 60), "{n} biomas descubiertos", "{n} biomes discovered",
                20, 5, 400, "minecraft:compass", duo, 0, 6);
        biomes.get(0).line("Con la app Exploración, cada bioma nuevo cuenta (y da Carins).",
                "With the Explorer app, every new biome counts (and pays Carins).");
        List<QuestDef> savings = ladder(c, "savings", Kit.of(100, 1000, 10000), "{n} Carins en la hucha", "{n} Carins in the piggy bank",
                20, 0.03, 400, "minecraft:decorated_pot", duo, 0, 8);
        savings.get(0).line("La hucha crece un poco cada día con lo que dejéis dentro todo el día.",
                "The piggy bank grows a little every day with what you leave inside all day.");
        ladder(c, "savings_interest", Kit.of(50, 500, 2500), "{n} Carins de intereses", "{n} Carins of interest",
                20, 0.2, 500, "minecraft:gold_nugget", savings.get(0), 6, 8);
    }

    private static QuestDef challenge(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("desafio", group, "caricraft:challenge_trophy", "Desafío Dúo", "Duo Challenge")
                .subtitle("Noches de desafío, escuadrones, élites, cofres y jefes.", "Challenge nights, squads, elites, chests and bosses.");
        QuestDef intro = c.quest("noche_de_desafio").at(0, 0).after(anchors.welcome()).shape("diamond").icon("minecraft:skeleton_skull")
                .title("Noche de desafío", "Challenge night")
                .line("Algunas noches los monstruos salen equipados y en grupo. Sobrevivid hasta el amanecer.",
                        "Some nights monsters come out equipped and in groups. Survive until dawn.")
                .line("Cada noche superada sube el nivel del desafío y los mobs se hacen más fuertes.",
                        "Each night survived raises the challenge level and mobs get stronger.")
                .task(QuestTask.checkmark().withTitle("Preparados", "Ready"))
                .carins(20);
        List<QuestDef> nights = ladder(c, "challenge_nights", Kit.of(1, 3, 5, 10, 25, 50, 100), "{n} noches superadas", "{n} nights survived",
                30, 8, 1500, "minecraft:clock", intro, 1.5, 0);
        nights.get(0).title("Primera noche superada", "First night survived");
        ladder(c, "challenge_kills", Kit.of(50, 250, 1000, 2500, 5000, 10000), "{n} mobs del desafío", "{n} challenge mobs",
                20, 0.12, 1500, "minecraft:iron_sword", intro, 0, 2);
        ladder(c, "challenge_level", Kit.of(3, 5, 10, 15, 20, 30), "Nivel {n} del desafío", "Challenge level {n}",
                20, 25, 1000, "minecraft:experience_bottle", intro, 0, 4);
        ladder(c, "challenge_squads", Kit.of(1, 5, 25), "{n} escuadrones derrotados", "{n} squads defeated",
                40, 10, 400, "minecraft:shield", intro, 0, 6);
        ladder(c, "challenge_elites", Kit.of(1, 10, 50), "{n} élites derrotados", "{n} elites defeated",
                40, 6, 400, "minecraft:golden_sword", intro, 5, 6);
        ladder(c, "challenge_chests", Kit.of(1, 5, 25), "{n} cofres del desafío", "{n} challenge chests",
                40, 10, 400, "minecraft:chest", intro, 0, 8);
        List<QuestDef> bosses = ladder(c, "challenge_bosses", Kit.of(1, 3, 6), "{n} jefes derrotados", "{n} bosses defeated",
                100, 100, 1000, "minecraft:wither_skeleton_skull", intro, 5, 8);
        c.quest("trofeo").at(9.5, 8).after(bosses.get(0)).milestone().icon("caricraft:challenge_trophy")
                .title("Trofeo del desafío", "Challenge trophy")
                .line("Los jefes del desafío sueltan un trofeo. Lúcelo en la Vitrina.", "Challenge bosses drop a trophy. Show it off in the Showcase.")
                .task(QuestTask.item("caricraft:challenge_trophy"))
                .carins(250);
        return intro;
    }

    private static void routine(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("rutina", group, "minecraft:campfire", "Rutina y medallas", "Routine & medals")
                .subtitle("Racha diaria, eventos semanales y medallas de la Vitrina.", "Daily streak, weekly events and Showcase medals.");
        List<QuestDef> streak = ladder(c, "streak_best", Kit.of(3, 7, 14, 30, 60, 100, 365), "Racha de {n} días", "{n}-day streak",
                20, 5, 2000, "minecraft:campfire", anchors.welcome(), 0, 0);
        streak.get(0).line("Jugad (o al menos entrad) cada día para mantener la racha del dúo.",
                "Play (or at least log in) every day to keep the duo streak.");
        streak.get(6).optional();
        List<QuestDef> weekly = ladder(c, "weekly_events", Kit.of(1, 5, 10, 25, 50), "{n} eventos semanales", "{n} weekly events",
                40, 10, 600, "minecraft:firework_rocket", anchors.welcome(), 0, 2);
        weekly.get(0).line("Cada semana hay un reto común (capturas, minería, desafío…) con premio para el dúo.",
                "Every week there is a shared goal (catches, mining, challenge…) with a duo reward.");
        List<QuestDef> medals = ladder(c, "medals", Kit.of(1, 5, 15, 30), "{n} tramos de medalla", "{n} medal tiers",
                30, 15, 600, "caricraft:challenge_trophy", anchors.welcome(), 0, 4);
        medals.get(0).line("Las medallas de la Vitrina tienen bronce, plata y oro. Cada tramo cuenta.",
                "Showcase medals have bronze, silver and gold. Each tier counts.");
    }

    private static void cobblecentro(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("cobblecentro", group, "cobblemon:poke_ball", "CobbleCentro", "CobbleCentro")
                .subtitle("Regalos, intercambios, expediciones, cazas del día y la Pokédex del dúo.",
                        "Gifts, trades, expeditions, daily hunts and the duo Pokédex.");
        QuestDef start = anchors.firstCatch();
        ladder(c, "mystery_gifts", Kit.of(1, 10, 50, 100), "{n} regalos misteriosos", "{n} mystery gifts",
                15, 2, 300, "minecraft:chest", start, 0, 0);
        ladder(c, "wonder_trades", Kit.of(1, 10, 50), "{n} intercambios prodigiosos", "{n} wonder trades",
                20, 3, 250, "cobblemon:link_cable", start, 6.5, 0);
        ladder(c, "pokemon_sold", Kit.of(1, 10, 50), "{n} Pokémon vendidos", "{n} Pokémon sold",
                15, 2, 150, "minecraft:emerald", start, 0, 2);
        ladder(c, "pokemon_trained", Kit.of(5, 25, 100), "{n} niveles con el entrenador", "{n} trainer levels",
                20, 2, 300, "cobblemon:exp_candy_m", start, 5, 2);
        ladder(c, "pocket_heals", Kit.of(1, 10, 50), "{n} curas del Centro de bolsillo", "{n} Pocket Center heals",
                15, 2, 150, "cobblemon:hyper_potion", start, 0, 4);
        List<QuestDef> expeditions = ladder(c, "expeditions", Kit.of(1, 10, 50, 100), "{n} expediciones", "{n} expeditions",
                20, 4, 500, "minecraft:compass", start, 5, 4);
        expeditions.get(0).line("Manda a un Pokémon de expedición y vuelve con objetos.", "Send a Pokémon on an expedition and it returns with items.");
        List<QuestDef> hunts = ladder(c, "hunts_cleared", Kit.of(1, 5, 25, 50), "{n} cazas del día", "{n} daily hunts",
                30, 10, 600, "minecraft:bow", start, 0, 6);
        hunts.get(0).line("Completa los tres objetivos de la caza del día del CobbleCentro.",
                "Complete the three CobbleCentro daily hunt targets.");
        ladder(c, "duo_species", Kit.of(25, 100, 250, 500), "{n} especies en la Pokédex del dúo", "{n} species in the duo Pokédex",
                20, 1.5, 800, "cobblemon:pokedex_red", start, 0, 8);
        ladder(c, "duo_legends", Kit.of(1, 5), "{n} legendarios del dúo", "{n} duo legendaries",
                100, 100, 600, "minecraft:dragon_egg", start, 6.5, 8);
    }
}
