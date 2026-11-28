package com.chicoestudioso.caricraft.core.quests.content;

import com.chicoestudioso.caricraft.core.quests.ChapterDef;
import com.chicoestudioso.caricraft.core.quests.PokeGoal;
import com.chicoestudioso.caricraft.core.quests.QuestBook;
import com.chicoestudioso.caricraft.core.quests.QuestDef;
import com.chicoestudioso.caricraft.core.quests.QuestTask;

import java.util.ArrayList;
import java.util.List;

/**
 * Grupo «Liga Pokémon»: las medallas y trofeos de Cobbleverse (mod cobbleversebadges) región a región,
 * y los combates contra entrenadores de Radical Cobblemon Trainers.
 */
final class LeagueChapters {
    private LeagueChapters() {
    }

    /** Una medalla: id del objeto, nombre, líder y ciudad en los dos idiomas. */
    private record Badge(String id, String es, String en, String leader, String cityEs, String cityEn) {
    }

    private record Region(String key, String es, String en, String candy, int candyCount, long badgeBase,
                          long trophyCarins, String trophyItem, int trophyCount, List<Badge> badges) {
    }

    private static final List<Region> REGIONS = List.of(
            new Region("kanto", "Kanto", "Kanto", "cobblemon:exp_candy_s", 3, 100, 1000, "cobblemon:ultra_ball", 10, List.of(
                    new Badge("boulder", "Medalla Roca", "Boulder Badge", "Brock", "Ciudad Plateada", "Pewter City"),
                    new Badge("cascade", "Medalla Cascada", "Cascade Badge", "Misty", "Ciudad Celeste", "Cerulean City"),
                    new Badge("thunder", "Medalla Trueno", "Thunder Badge", "Lt. Surge", "Ciudad Carmín", "Vermilion City"),
                    new Badge("rainbow", "Medalla Arcoíris", "Rainbow Badge", "Erika", "Ciudad Azulona", "Celadon City"),
                    new Badge("soul", "Medalla Alma", "Soul Badge", "Koga", "Ciudad Fucsia", "Fuchsia City"),
                    new Badge("marsh", "Medalla Pantano", "Marsh Badge", "Sabrina", "Ciudad Azafrán", "Saffron City"),
                    new Badge("volcano", "Medalla Volcán", "Volcano Badge", "Blaine", "Isla Canela", "Cinnabar Island"),
                    new Badge("earth", "Medalla Tierra", "Earth Badge", "Giovanni", "Ciudad Verde", "Viridian City"))),
            new Region("johto", "Johto", "Johto", "cobblemon:exp_candy_m", 3, 150, 1500, "cobblemon:ability_capsule", 1, List.of(
                    new Badge("zephyr", "Medalla Céfiro", "Zephyr Badge", "Pegaso", "Ciudad Malva", "Violet City"),
                    new Badge("hive", "Medalla Colmena", "Hive Badge", "Antón", "Pueblo Azalea", "Azalea Town"),
                    new Badge("plain", "Medalla Planicie", "Plain Badge", "Blanca", "Ciudad Trigal", "Goldenrod City"),
                    new Badge("fog", "Medalla Niebla", "Fog Badge", "Morti", "Ciudad Iris", "Ecruteak City"),
                    new Badge("storm", "Medalla Tormenta", "Storm Badge", "Aníbal", "Ciudad Orquídea", "Cianwood City"),
                    new Badge("mineral", "Medalla Mineral", "Mineral Badge", "Yasmina", "Ciudad Olivo", "Olivine City"),
                    new Badge("glacier", "Medalla Glaciar", "Glacier Badge", "Fredo", "Pueblo Caoba", "Mahogany Town"),
                    new Badge("rising", "Medalla Dragón", "Rising Badge", "Débora", "Ciudad Endrino", "Blackthorn City"))),
            new Region("hoenn", "Hoenn", "Hoenn", "cobblemon:exp_candy_l", 3, 200, 2000, "cobblemon:ability_patch", 1, List.of(
                    new Badge("stone", "Medalla Piedra", "Stone Badge", "Petra", "Ciudad Férrica", "Rustboro City"),
                    new Badge("knuckle", "Medalla Puño", "Knuckle Badge", "Marcial", "Pueblo Azuliza", "Dewford Town"),
                    new Badge("dynamo", "Medalla Dinamo", "Dynamo Badge", "Erico", "Ciudad Malvalona", "Mauville City"),
                    new Badge("heat", "Medalla Calor", "Heat Badge", "Candela", "Pueblo Lavacalda", "Lavaridge Town"),
                    new Badge("balance", "Medalla Equilibrio", "Balance Badge", "Norman", "Ciudad Petalia", "Petalburg City"),
                    new Badge("feather", "Medalla Pluma", "Feather Badge", "Alana", "Ciudad Arborada", "Fortree City"),
                    new Badge("mind", "Medalla Mente", "Mind Badge", "Vito y Leti", "Ciudad Algaria", "Mossdeep City"),
                    new Badge("rain", "Medalla Lluvia", "Rain Badge", "Plubio", "Arrecípolis", "Sootopolis City"))),
            new Region("sinnoh", "Sinnoh", "Sinnoh", "cobblemon:exp_candy_xl", 2, 250, 3000, "cobblemon:master_ball", 1, List.of(
                    new Badge("coal", "Medalla Lignito", "Coal Badge", "Roco", "Ciudad Pirita", "Oreburgh City"),
                    new Badge("forest", "Medalla Bosque", "Forest Badge", "Gardenia", "Ciudad Vetusta", "Eterna City"),
                    new Badge("cobble", "Medalla Adoquín", "Cobble Badge", "Brega", "Ciudad Rocavelo", "Veilstone City"),
                    new Badge("fen", "Medalla Ciénaga", "Fen Badge", "Mananti", "Ciudad Pradera", "Pastoria City"),
                    new Badge("relic", "Medalla Reliquia", "Relic Badge", "Fantina", "Ciudad Corazón", "Hearthome City"),
                    new Badge("mine", "Medalla Mina", "Mine Badge", "Acero", "Ciudad Canal", "Canalave City"),
                    new Badge("icicle", "Medalla Carámbano", "Icicle Badge", "Inverna", "Ciudad Puntaneva", "Snowpoint City"),
                    new Badge("beacon", "Medalla Faro", "Beacon Badge", "Lectro", "Ciudad Marina", "Sunyshore City"))));

    static void add(QuestBook book, QuestBook.Group group, Anchors anchors) {
        QuestDef previousTrophy = null;
        for (Region region : REGIONS) {
            previousTrophy = region(book, group, region, previousTrophy == null ? anchors.firstCatch() : previousTrophy,
                    previousTrophy == null);
        }
        trainers(book, group, anchors);
    }

    private static QuestDef region(QuestBook book, QuestBook.Group group, Region r, QuestDef after, boolean first) {
        String trophy = "cobbleversebadges:" + r.key() + "_league_trophy";
        ChapterDef c = book.chapter(r.key(), group, trophy, "Liga " + r.es(), r.en() + " League")
                .subtitle("Las ocho medallas de " + r.es() + " y su trofeo de campeón.",
                        "The eight " + r.en() + " badges and its champion trophy.");

        QuestDef intro = c.quest("rumbo").at(0, 0).shape("diamond").size(1.25).icon("cobbleversebadges:" + r.key() + "_badge_box")
                .title("Rumbo a la Liga " + r.es(), "Off to the " + r.en() + " League")
                .line(first
                                ? "Los gimnasios de Cobbleverse están repartidos por el mundo. Cada líder te da una medalla al vencerle."
                                : "Ya eres campeón de la región anterior. ¡Nuevos gimnasios y líderes más duros te esperan!",
                        first
                                ? "Cobbleverse gyms are spread across the world. Each leader gives you a badge when defeated."
                                : "You are the previous region's champion. New gyms and tougher leaders await!")
                .line("Con cada medalla sube el nivel máximo de tus Pokémon (level cap de Radical Cobblemon Trainers).",
                        "Each badge raises your Pokémon level cap (Radical Cobblemon Trainers).")
                .line("Para que cuente, lleva la medalla en el inventario (fuera de la caja de medallas) o pulsa «Entregar».",
                        "To count, carry the badge in your inventory (outside the badge box) or press «Submit».")
                .task(QuestTask.checkmark().withTitle("¡A por ellos!", "Let's go!"))
                .after(after)
                .carins(first ? 50 : 100);

        List<QuestDef> badges = new ArrayList<>();
        for (int i = 0; i < r.badges().size(); i++) {
            Badge b = r.badges().get(i);
            double x = 2 + 2 * (i % 4);
            double y = i < 4 ? -1.5 : 1.5;
            QuestDef badge = c.quest(b.id()).at(x, y).after(intro).shape("rsquare")
                    .title(b.es(), b.en())
                    .subtitle(b.leader() + " · " + b.cityEs(), b.leader() + " · " + b.cityEn())
                    .line("Derrota a " + b.leader() + " en su gimnasio y consigue la " + b.es() + ".",
                            "Defeat " + b.leader() + " in their gym and earn the " + b.en() + ".")
                    .task(QuestTask.item("cobbleversebadges:" + r.key() + "_" + b.id() + "_badge"))
                    .carins(r.badgeBase() + 25L * i)
                    .item(r.candy(), r.candyCount());
            badges.add(badge);
        }

        c.quest("caja").at(0, 3).after(intro).optional()
                .title("Caja de medallas", "Badge box")
                .line("Guarda tus medallas de " + r.es() + " en su caja.", "Keep your " + r.en() + " badges in their box.")
                .task(QuestTask.item("cobbleversebadges:" + r.key() + "_badge_box"))
                .carins(50);

        return c.quest("trofeo").at(10, 0).milestone().size(2).after(badges.toArray(QuestDef[]::new))
                .title("Campeón de " + r.es(), r.en() + " Champion")
                .line("Con las ocho medallas, supera a la Liga y llévate el trofeo de campeón de " + r.es() + ".",
                        "With all eight badges, beat the League and take the " + r.en() + " champion trophy.")
                .task(QuestTask.item(trophy))
                .carins(r.trophyCarins())
                .item(r.trophyItem(), r.trophyCount())
                .item("cobblemon:rare_candy", 3);
    }

    private static void trainers(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("entrenadores", group, "rctmod:trainer_card", "Entrenadores", "Trainers")
                .subtitle("Combates contra entrenadores de Cobbleverse y contra tu dúo.",
                        "Battles against Cobbleverse trainers and your duo partner.");
        QuestDef card = c.quest("tarjeta").at(0, 0).after(anchors.firstCatch()).shape("diamond")
                .title("Tarjeta de entrenador", "Trainer card")
                .line("La tarjeta de entrenador muestra tu progreso y tu level cap.", "The trainer card shows your progress and level cap.")
                .task(QuestTask.item("rctmod:trainer_card"))
                .carins(30);

        Kit.ladder(c, new Kit.Ladder("vence", Kit.of(1, 5, 10, 25, 50, 100, 250, 500),
                n -> PokeGoal.of("defeat_trainer", n).task(),
                "Vence a {n} entrenadores", "Defeat {n} trainers",
                Kit.scale(20, 4, 1500), "minecraft:iron_sword"), card, 2, 0, 1.5, 0);

        QuestDef duel = c.quest("duelo").at(2, 2.5).after(anchors.duo(), card).icon("minecraft:golden_sword")
                .title("Duelo amistoso", "Friendly duel")
                .line("Desafía a tu compañero de dúo a un combate Pokémon y gánale.", "Challenge your duo partner to a Pokémon battle and win.")
                .task(PokeGoal.of("defeat_player", 1))
                .carins(75);
        c.quest("rivales").at(4, 2.5).after(duel).optional().icon("minecraft:diamond_sword")
                .title("Rivales eternos", "Eternal rivals")
                .line("Gana 10 combates contra otros jugadores.", "Win 10 battles against other players.")
                .task(PokeGoal.of("defeat_player", 10))
                .carins(250);
    }
}
