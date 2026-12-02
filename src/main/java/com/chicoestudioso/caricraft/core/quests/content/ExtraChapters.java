package com.chicoestudioso.caricraft.core.quests.content;

import com.chicoestudioso.caricraft.core.quests.ChapterDef;
import com.chicoestudioso.caricraft.core.quests.QuestBook;
import com.chicoestudioso.caricraft.core.quests.QuestDef;
import com.chicoestudioso.caricraft.core.quests.QuestStats;
import com.chicoestudioso.caricraft.core.quests.QuestTask;

import java.util.List;

/**
 * Capítulos de la v8 que van en grupos que ya existían: el Taller (grupo CariPhone) y los Paneles destacados con la Mini Liga
 * (grupo CobbleCentro). Las tareas leen {@link QuestStats}.
 */
final class ExtraChapters {
    private ExtraChapters() {
    }

    private static List<QuestDef> ladder(ChapterDef c, String key, long[] amounts, String es, String en, long base, double per,
                                         long cap, String icon, QuestDef after, double x, double y) {
        return Kit.ladder(c, new Kit.Ladder(key, amounts, n -> QuestTask.stat(QuestStats.id(key), (int) n), es, en,
                Kit.scale(base, per, cap), icon), after, x, y, 1.5, 0);
    }

    static void addWorkshop(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("taller", group, "minecraft:enchanting_table", "Taller", "Workshop")
                .subtitle("Elige el encantamiento exacto con el Infusor y sepáralos con el Desencantador (app Taller, gratis).",
                        "Pick the exact enchantment with the Infuser and split them off with the Disenchanter (Workshop app, free).");
        QuestDef table = c.quest("mesa").at(0, 0).after(anchors.phone()).shape("diamond").icon("minecraft:enchanting_table")
                .title("Mesa con estanterías", "Table with bookshelves")
                .line("El Infusor de encantamientos es una mesa de encantamientos rodeada de estanterías: cuantas más, más nivel.",
                        "The Enchantment Infuser is an enchanting table surrounded by bookshelves: the more, the higher the level.")
                .line("Clic derecho con el CariPhone en la mesa para abrirlo. Se desbloquea con nivel 10 del desafío en la categoría Infierno.",
                        "Right-click the table with the CariPhone to open it. It unlocks at challenge level 10 in the Nether tier.")
                .task(QuestTask.item("minecraft:enchanting_table"))
                .task(QuestTask.item("minecraft:bookshelf", 15))
                .item("minecraft:lapis_lazuli", 32)
                .carins(25);
        List<QuestDef> infused = ladder(c, "enchant_infusions", Kit.of(1, 10, 50), "{n} encantamientos infundidos",
                "{n} enchantments infused", 20, 1, 80, "minecraft:enchanted_book", table, 1.5, 0);
        infused.get(0).title("Encantamiento a la carta", "Enchantment to order")
                .line("Elige el encantamiento y el nivel: cuesta niveles de experiencia y lapislázuli.",
                        "Pick the enchantment and level: it costs experience levels and lapis lazuli.")
                .item("minecraft:experience_bottle", 16);
        QuestDef grindstone = c.quest("afilador").at(0, 2).after(table).icon("minecraft:grindstone")
                .title("Desencantador", "Disenchanter")
                .line("Clic derecho con el CariPhone en un afilador: pasa un encantamiento de un objeto a un libro sin perder el resto.",
                        "Right-click a grindstone with the CariPhone: moves one enchantment from an item to a book without losing the rest.")
                .task(QuestTask.item("minecraft:grindstone"))
                .item("minecraft:book", 8)
                .carins(15);
        ladder(c, "disenchants", Kit.of(1, 10, 25), "{n} encantamientos separados", "{n} enchantments removed",
                15, 1, 60, "minecraft:book", grindstone, 1.5, 2);
    }

    static void addBannersAndLeague(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("paneles_liga", group, "cobblemon:master_ball", "Paneles y Mini Liga", "Banners & Mini League")
                .subtitle("Tira en los paneles destacados del CobbleCentro y sube de categoría en la Mini Liga semanal.",
                        "Pull on the CobbleCentro featured banners and climb the weekly Mini League.");
        QuestDef banner = c.quest("primer_panel").at(0, 0).after(anchors.firstCatch()).shape("diamond").icon("cobblemon:master_ball")
                .title("Paneles destacados", "Featured banners")
                .line("Pestaña Paneles del CobbleCentro: cada 3 días hay un Pokémon destacado con 6 IV, habilidad oculta y un movimiento que no puede aprender.",
                        "The CobbleCentro Banners tab: every 3 days there's a featured Pokémon with 6 IVs, its hidden ability and a move it can't learn.")
                .line("Se tira con CobbleDollars. El destacado sale con un 0,8 %, más a partir de la tirada 60, y es seguro en la 80.",
                        "Pulls cost CobbleDollars. The featured one has a 0.8% chance, rising from pull 60, and is guaranteed on pull 80.")
                .task(QuestTask.stat(QuestStats.id("banner_pulls"), 1).withTitle("Una tirada", "One pull"))
                .item("cobblemon:great_ball", 5)
                .carins(10);
        ladder(c, "banner_pulls", Kit.of(10, 50, 100), "{n} tiradas en los paneles", "{n} banner pulls",
                10, 0.5, 60, "cobblemon:ultra_ball", banner, 1.5, 0);
        QuestDef featured = c.quest("destacado").at(0, 1.5).after(banner).milestone().icon("cobblemon:master_ball")
                .title("¡El destacado es mío!", "The featured one is mine!")
                .task(QuestTask.stat(QuestStats.id("banner_featured"), 1).withTitle("Un Pokémon destacado", "A featured Pokémon"))
                .item("cobblemon:rare_candy", 3)
                .carins(40);
        c.quest("tres_destacados").at(1.5, 1.5).after(featured).optional().shape("hexagon").icon("cobblemon:master_ball")
                .title("Coleccionista de destacados", "Featured collector")
                .task(QuestTask.stat(QuestStats.id("banner_featured"), 3).withTitle("Tres Pokémon destacados", "Three featured Pokémon"))
                .item("cobblemon:ability_capsule", 1)
                .carins(60);

        QuestDef league = c.quest("liga").at(0, 3.5).after(anchors.firstCatch()).shape("diamond").icon("cobblemon:ability_patch")
                .title("Mini Liga semanal", "Weekly Mini League")
                .line("Pestaña Liga del CobbleCentro: 5 entrenadores por semana en tu categoría, de Bronce (nivel 20) a Campeones (nivel 100).",
                        "CobbleCentro League tab: 5 trainers a week in your tier, from Bronze (level 20) to Champions (level 100).")
                .line("Combates con copias de tu equipo bajadas al nivel máximo: tus Pokémon reales no cambian. Necesitas el level cap de COBBLEVERSE de la categoría.",
                        "You battle with copies of your team scaled down to the max level: your real Pokémon don't change. You need the tier's COBBLEVERSE level cap.")
                .task(QuestTask.stat(QuestStats.id("league_wins"), 1).withTitle("Una victoria de liga", "A league win"))
                .item("cobblemon:exp_candy_m", 2)
                .carins(15);
        List<QuestDef> wins = ladder(c, "league_wins", Kit.of(5, 20, 50), "{n} victorias de liga", "{n} league wins",
                15, 1, 80, "cobblemon:exp_candy_l", league, 1.5, 3.5);
        wins.get(2).item("cobblemon:rare_candy", 5);
        QuestDef podium = c.quest("podio").at(0, 5).after(league).icon("minecraft:gold_ingot")
                .title("En el podio", "On the podium")
                .line("Al cerrar la semana, el top 4 de cada categoría se lleva premios. Se cobran en la pestaña Liga.",
                        "When the week closes, the top 4 of each tier get rewards. Claim them in the League tab.")
                .task(QuestTask.stat(QuestStats.id("league_podiums"), 1).withTitle("Una semana en el top 4", "A week in the top 4"))
                .carins(25);
        ladder(c, "league_podiums", Kit.of(5, 10), "{n} semanas en el top 4", "{n} weeks in the top 4",
                20, 3, 80, "minecraft:gold_block", podium, 1.5, 5);
        String[][] tiers = {
                {"plata", "Plata", "Silver", "minecraft:iron_ingot"},
                {"oro", "Oro", "Gold", "minecraft:gold_ingot"},
                {"platino", "Platino", "Platinum", "minecraft:diamond"},
                {"maestro", "Maestro", "Master", "minecraft:netherite_ingot"},
                {"campeones", "Campeones", "Champions", "minecraft:nether_star"}};
        QuestDef previous = league;
        for (int i = 0; i < tiers.length; i++) {
            String[] t = tiers[i];
            QuestDef q = c.quest("ascenso_" + t[0]).at(1.5 * i, 6.5).after(previous).icon(t[3])
                    .title("Ascenso a " + t[1], "Promoted to " + t[2])
                    .task(QuestTask.stat(QuestStats.id("league_promotions"), i + 1)
                            .withTitle((i + 1) + (i == 0 ? " ascenso" : " ascensos"), (i + 1) + (i == 0 ? " promotion" : " promotions")))
                    .carins(20 + 20L * i);
            if (i == 0) {
                q.line("Solo el 1.º de cada categoría asciende al cerrar la semana.", "Only the 1st of each tier is promoted when the week closes.");
            }
            if (i == tiers.length - 1) {
                q.milestone().line("La liga de Campeones se abre al vencer a los campeones de las 4 regiones de COBBLEVERSE.",
                                "The Champions league opens after beating the champions of the 4 COBBLEVERSE regions.")
                        .item("cobblemon:master_ball", 1);
            }
            previous = q;
        }
    }
}
