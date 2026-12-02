package com.chicoestudioso.caricraft.core.quests.content;

import com.chicoestudioso.caricraft.core.quests.ChapterDef;
import com.chicoestudioso.caricraft.core.quests.QuestBook;
import com.chicoestudioso.caricraft.core.quests.QuestDef;
import com.chicoestudioso.caricraft.core.quests.QuestStats;
import com.chicoestudioso.caricraft.core.quests.QuestTask;

import java.util.ArrayList;
import java.util.List;

/**
 * Grupo «Desafío Dúo»: noches, monstruos, escuadrones y élites, cofres y jefes. Las tareas leen las
 * estadísticas del grupo y, en Monstruos, las muertes de mobs que FTB Quests cuenta por sí mismo (en
 * Cobbleverse esos diez monstruos solo salen en las noches de desafío y en las emboscadas de sus cofres).
 */
final class ChallengeChapters {
    private ChallengeChapters() {
    }

    private static List<QuestDef> stat(ChapterDef c, String key, long[] amounts, String es, String en, long base, double per,
                                       long cap, String icon, QuestDef after, double x, double y) {
        return Kit.ladder(c, new Kit.Ladder(key, amounts, n -> QuestTask.stat(QuestStats.id(key), (int) n), es, en,
                Kit.scale(base, per, cap), icon), after, x, y, 1.5, 0);
    }

    static void add(QuestBook book, QuestBook.Group group, Anchors anchors) {
        QuestDef intro = nights(book, group, anchors);
        monsters(book, group, intro);
        squads(book, group, intro);
        chests(book, group, intro);
        bosses(book, group, intro);
    }

    private static QuestDef nights(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("noches", group, "minecraft:clock", "Noches de desafío", "Challenge nights")
                .subtitle("Sobrevivid noche tras noche y subid el nivel del desafío.", "Survive night after night and raise the challenge level.");
        QuestDef intro = c.quest("noche_de_desafio").at(0, 0).after(anchors.welcome()).shape("diamond").size(1.25).icon("minecraft:skeleton_skull")
                .title("Noche de desafío", "Challenge night")
                .line("Algunas noches los monstruos vuelven equipados y en grupo. Sobrevivid hasta el amanecer.",
                        "Some nights monsters come back equipped and in groups. Survive until dawn.")
                .line("La app Desafío del CariPhone avisa antes de que empiece y muestra vuestro nivel.",
                        "The CariPhone Challenge app warns before it starts and shows your level.")
                .line("Los primeros 10 días son de gracia para equiparos: los mobs no pasan de nivel 2, luego 3 y luego 4.",
                        "The first 10 days are a grace period to gear up: mobs stay at level 2, then 3, then 4.")
                .task(QuestTask.checkmark().withTitle("Preparados", "Ready"))
                .carins(20);
        List<QuestDef> nights = stat(c, "challenge_nights", Kit.of(1, 3, 5, 10, 25, 50, 100, 200), "{n} noches superadas",
                "{n} nights survived", 30, 7, 2000, "minecraft:clock", intro, 1.5, 0);
        nights.get(0).title("Primera noche superada", "First night survived");
        nights.get(3).item("minecraft:golden_apple", 2);
        stat(c, "challenge_level", Kit.of(2, 3, 5, 8, 10, 15, 20, 25, 30), "Nivel {n} del desafío", "Challenge level {n}",
                20, 25, 1000, "minecraft:experience_bottle", intro, 0, 2);
        QuestDef netherTier = c.quest("categoria_infierno").at(0, 6).after(intro).milestone().icon("minecraft:netherrack")
                .title("Desafío del Infierno", "Nether Challenge")
                .line("La primera vez que alguien del dúo entra en el Nether, el desafío sube a la categoría &cInfierno&r para siempre.",
                        "The first time someone in the duo enters the Nether, the challenge moves up to the &cNether&r tier for good.")
                .line("La vida de los mobs crece de forma exponencial con el nivel, con más efectos, Absorción y mejor equipo. Dan un 50 % más de Carins.",
                        "Mob health grows exponentially with the level, with more effects, Absorption and better gear. They give 50% more Carins.")
                .task(QuestTask.stat(QuestStats.id("challenge_tier"), 2).withTitle("Categoría Infierno", "Nether tier"))
                .carins(150);
        c.quest("categoria_fin").at(1.5, 6).after(netherTier).milestone().icon("minecraft:end_stone")
                .title("Desafío del Fin", "End Challenge")
                .line("Al entrar en el End, el desafío sube a la categoría &dFin&r: la más dura, con el doble de Carins.",
                        "Entering the End moves the challenge up to the &dEnd&r tier: the hardest one, with double Carins.")
                .task(QuestTask.stat(QuestStats.id("challenge_tier"), 3).withTitle("Categoría Fin", "End tier"))
                .carins(300);
        c.quest("armadura").at(0, 4).after(intro).icon("minecraft:iron_chestplate")
                .title("Bien protegidos", "Well protected")
                .line("Los mobs del desafío pegan fuerte: una armadura completa de hierro ayuda mucho.",
                        "Challenge mobs hit hard: a full iron armor set helps a lot.")
                .task(QuestTask.item("minecraft:iron_helmet"))
                .task(QuestTask.item("minecraft:iron_chestplate"))
                .task(QuestTask.item("minecraft:iron_leggings"))
                .task(QuestTask.item("minecraft:iron_boots"))
                .carins(60);
        c.quest("escudo").at(1.5, 4).after(intro).icon("minecraft:shield")
                .title("Escudo en mano", "Shield up")
                .task(QuestTask.item("minecraft:shield"))
                .carins(20);
        QuestDef pass = c.quest("pase_desafio").at(0, 8).after(intro).icon("minecraft:paper")
                .title("Saltarse una noche", "Skipping a night")
                .line("Cada 3 noches superadas ganáis un pase (como mucho 2). En la app Desafío sirve para saltar la próxima noche, pagando unos Carins.",
                        "Every 3 nights survived you earn a pass (2 at most). In the Challenge app it skips the next night for a few Carins.")
                .line("Los asedios a la aldea no se pueden saltar.", "Village sieges can't be skipped.")
                .task(QuestTask.stat(QuestStats.id("challenge_passes"), 1).withTitle("Un pase usado", "One pass used"))
                .carins(10);
        c.quest("pases_5").at(1.5, 8).after(pass).optional().icon("minecraft:map")
                .title("Noches libres", "Nights off")
                .task(QuestTask.stat(QuestStats.id("challenge_passes"), 5).withTitle("Cinco pases usados", "Five passes used"))
                .carins(20);
        c.quest("antorchas").at(3, 4).after(intro).icon("minecraft:torch")
                .title("Base iluminada", "Lit base")
                .line("La luz no evita las oleadas, pero ayuda a verlas venir.", "Light won't stop the waves, but helps you see them coming.")
                .task(QuestTask.item("minecraft:torch", 64))
                .carins(15);
        return intro;
    }

    private static final String[][] MOBS = {
            {"zombie", "zombis", "zombies", "minecraft:rotten_flesh"},
            {"skeleton", "esqueletos", "skeletons", "minecraft:bone"},
            {"spider", "arañas", "spiders", "minecraft:string"},
            {"cave_spider", "arañas de cueva", "cave spiders", "minecraft:fermented_spider_eye"},
            {"husk", "zombis momificados", "husks", "minecraft:sand"},
            {"stray", "esqueletos glaciales", "strays", "minecraft:tipped_arrow"},
            {"drowned", "ahogados", "drowned", "minecraft:nautilus_shell"},
            {"enderman", "endermans", "endermen", "minecraft:ender_pearl"},
            {"witch", "brujas", "witches", "minecraft:glass_bottle"},
            {"slime", "slimes", "slimes", "minecraft:slime_ball"}};

    private static void monsters(QuestBook book, QuestBook.Group group, QuestDef challenge) {
        ChapterDef c = book.chapter("monstruos", group, "minecraft:bow", "Monstruos del desafío", "Challenge monsters")
                .subtitle("Los diez monstruos que vuelven en las noches de desafío.", "The ten monsters that come back on challenge nights.");
        QuestDef sword = c.quest("espada").at(0, 0).after(challenge).shape("diamond")
                .title("Espada de hierro", "Iron sword")
                .line("Cobbleverse quita los monstruos vanilla del mundo. Estos vuelven solo en las noches de desafío y en las emboscadas de sus cofres.",
                        "Cobbleverse removes vanilla monsters from the world. These come back only on challenge nights and chest ambushes.")
                .task(QuestTask.item("minecraft:iron_sword"))
                .carins(15);
        long[] tiers = {10, 50, 200};
        for (int i = 0; i < MOBS.length; i++) {
            String[] m = MOBS[i];
            QuestDef previous = sword;
            for (int t = 0; t < tiers.length; t++) {
                long n = tiers[t];
                if (m[0].equals("witch") || m[0].equals("cave_spider")) {
                    n = n / 2;
                }
                String nameEs = Character.toUpperCase(m[1].charAt(0)) + m[1].substring(1);
                String nameEn = Character.toUpperCase(m[2].charAt(0)) + m[2].substring(1);
                QuestDef quest = c.quest(m[0] + "_" + (t + 1)).at(1.5 + 1.5 * t, 1.5 * i).after(previous).icon(m[3])
                        .title(nameEs + " " + roman(t + 1), nameEn + " " + roman(t + 1))
                        .task(QuestTask.kill("minecraft:" + m[0], n).withTitle("Derrota " + n + " " + m[1], "Defeat " + n + " " + m[2]))
                        .carins(Math.max(15, Math.round(n * 1.5 / 5) * 5));
                if (t == 0) {
                    quest.hideDependencyLines();
                }
                if (t == tiers.length - 1) {
                    quest.shape("hexagon");
                }
                previous = quest;
            }
        }
        QuestDef kills = c.quest("mobs_500").at(7, 0).after(sword).icon("minecraft:iron_sword")
                .title("Exterminador", "Exterminator")
                .task(QuestTask.stat("minecraft:mob_kills", 500).withTitle("Derrota 500 monstruos", "Defeat 500 mobs"))
                .carins(150);
        QuestDef kills2 = c.quest("mobs_2500").at(7, 1.5).after(kills).icon("minecraft:diamond_sword")
                .title("Leyenda de la noche", "Legend of the night")
                .task(QuestTask.stat("minecraft:mob_kills", 2500).withTitle("Derrota 2.500 monstruos", "Defeat 2,500 mobs"))
                .carins(400);
        c.quest("mobs_10000").at(7, 3).after(kills2).optional().shape("hexagon").icon("minecraft:netherite_sword")
                .title("Pesadilla de los monstruos", "Monsters' nightmare")
                .task(QuestTask.stat("minecraft:mob_kills", 10000).withTitle("Derrota 10.000 monstruos", "Defeat 10,000 mobs"))
                .carins(1200);
        c.quest("tridente").at(7, 4.5).after(sword).optional()
                .title("Tridente", "Trident")
                .line("Algunos ahogados del desafío llevan un tridente. ¡Consíguelo!", "Some challenge drowned carry a trident. Get it!")
                .task(QuestTask.item("minecraft:trident"))
                .carins(250);
        stat(c, "challenge_kills", Kit.of(50, 250, 1000, 2500, 5000, 10000), "{n} mobs del desafío", "{n} challenge mobs",
                20, 0.12, 1500, "minecraft:iron_sword", kills, 9, 0);
    }

    private static String roman(int n) {
        return switch (n) {
            case 1 -> "I";
            case 2 -> "II";
            default -> "III";
        };
    }

    private static void squads(QuestBook book, QuestBook.Group group, QuestDef challenge) {
        ChapterDef c = book.chapter("escuadrones", group, "minecraft:shield", "Escuadrones y élites", "Squads & elites")
                .subtitle("Grupos que protegen botín y monstruos élite reforzados.", "Groups guarding loot and reinforced elite monsters.");
        QuestDef intro = c.quest("escuadron").at(0, 0).after(challenge).shape("diamond").icon("minecraft:shield")
                .title("¡Un escuadrón!", "A squad!")
                .line("Algunos mobs llegan en escuadrón con un cofre de botín cerrado: derrotadlos a todos para abrirlo.",
                        "Some mobs arrive as a squad with a locked loot chest: defeat them all to open it.")
                .line("Los élite brillan, pegan más y aguantan más, pero dan mucha más experiencia.",
                        "Elites glow, hit harder and last longer, but give much more experience.")
                .task(QuestTask.checkmark().withTitle("Entendido", "Got it"))
                .carins(15);
        stat(c, "challenge_squads", Kit.of(1, 5, 10, 25, 50, 100), "{n} escuadrones derrotados", "{n} squads defeated",
                40, 6, 800, "minecraft:shield", intro, 1.5, 0);
        stat(c, "challenge_elites", Kit.of(1, 5, 10, 25, 50, 100, 250), "{n} élites derrotados", "{n} elites defeated",
                40, 4, 800, "minecraft:golden_sword", intro, 0, 2);
    }

    private static void chests(QuestBook book, QuestBook.Group group, QuestDef challenge) {
        ChapterDef c = book.chapter("cofres", group, "minecraft:chest", "Cofres y emboscadas", "Chests & ambushes")
                .subtitle("Cofres que aparecen por el mundo: emboscadas por oleadas o un Pokémon guardián.",
                        "Chests that appear in the world: wave ambushes or a guardian Pokémon.");
        QuestDef intro = c.quest("cofre").at(0, 0).after(challenge).shape("diamond").icon("minecraft:chest")
                .title("Una columna morada", "A purple beam")
                .line("De vez en cuando aparece un cofre del desafío cerca del dúo, con una columna de luz morada.",
                        "Every now and then a challenge chest appears near the duo, with a purple light beam.")
                .line("Para ganarlo hay que sobrevivir a una emboscada o vencer (o capturar) a su Pokémon guardián.",
                        "To win it you must survive an ambush or defeat (or catch) its guardian Pokémon.")
                .task(QuestTask.checkmark().withTitle("A por él", "Let's get it"))
                .carins(15);
        List<QuestDef> chests = stat(c, "challenge_chests", Kit.of(1, 3, 5, 10, 25, 50, 100), "{n} cofres del desafío", "{n} challenge chests",
                40, 8, 1000, "minecraft:chest", intro, 1.5, 0);
        chests.get(2).item("cobblemon:ultra_ball", 5);
        c.quest("botin_diamante").at(0, 2).after(chests.get(0)).icon("minecraft:diamond")
                .title("Botín brillante", "Shiny loot")
                .line("Los cofres del desafío pueden traer equipo encantado, diamantes y objetos de Cobblemon.",
                        "Challenge chests can hold enchanted gear, diamonds and Cobblemon items.")
                .task(QuestTask.item("minecraft:diamond", 5))
                .carins(60);
        c.quest("botin_esmeralda").at(1.5, 2).after(chests.get(0)).icon("minecraft:emerald")
                .title("Esmeraldas del botín", "Emerald loot")
                .task(QuestTask.item("minecraft:emerald", 5))
                .carins(40);
    }

    private static void bosses(QuestBook book, QuestBook.Group group, QuestDef challenge) {
        ChapterDef c = book.chapter("jefes", group, "caricraft:challenge_trophy", "Jefes del desafío", "Challenge bosses")
                .subtitle("Cada cinco niveles, un jefe gigante aparece en la noche de desafío.", "Every five levels, a giant boss appears on the challenge night.");
        QuestDef intro = c.quest("aviso").at(0, 0).after(challenge).shape("diamond").icon("minecraft:wither_skeleton_skull")
                .title("Barra de jefe", "Boss bar")
                .line("Al llegar a un nivel múltiplo de 5, la siguiente noche de desafío trae un jefe con barra propia.",
                        "At every level that is a multiple of 5, the next challenge night brings a boss with its own bar.")
                .line("Si amanece sin vencerlo, vuelve otra noche.", "If dawn comes before you beat it, it returns another night.")
                .task(QuestTask.stat(QuestStats.id("challenge_level"), 5).withTitle("Nivel 5 del desafío", "Challenge level 5"))
                .carins(50);
        List<QuestDef> bosses = stat(c, "challenge_bosses", Kit.of(1, 2, 3, 4, 5, 6), "{n} jefes derrotados", "{n} bosses defeated",
                100, 80, 1000, "minecraft:wither_skeleton_skull", intro, 1.5, 0);
        bosses.get(0).title("¡Primer jefe derrotado!", "First boss defeated!");
        QuestDef trophy = c.quest("trofeo").at(1.5, 2).after(bosses.get(0)).milestone().icon("caricraft:challenge_trophy")
                .title("Trofeo del desafío", "Challenge trophy")
                .line("Los jefes sueltan un trofeo con su nombre y el del dúo. Lúcelo en la Vitrina.",
                        "Bosses drop a trophy with their name and the duo's. Show it off in the Showcase.")
                .task(QuestTask.item("caricraft:challenge_trophy"))
                .carins(250);
        c.quest("vitrina_llena").at(3, 2).after(trophy).optional().shape("hexagon").icon("caricraft:challenge_trophy")
                .title("Vitrina de trofeos", "Trophy cabinet")
                .task(QuestTask.item("caricraft:challenge_trophy", 3).withTitle("Ten 3 trofeos del desafío", "Have 3 challenge trophies"))
                .carins(500);
        c.quest("botin_jefe").at(0, 2).after(bosses.get(0)).icon("minecraft:golden_apple")
                .title("Botín de jefe", "Boss loot")
                .task(QuestTask.item("minecraft:golden_apple", 3))
                .carins(60);
    }
}
