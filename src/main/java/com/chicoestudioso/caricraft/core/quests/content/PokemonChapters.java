package com.chicoestudioso.caricraft.core.quests.content;

import com.chicoestudioso.caricraft.core.quests.ChapterDef;
import com.chicoestudioso.caricraft.core.quests.PokeGoal;
import com.chicoestudioso.caricraft.core.quests.QuestBook;
import com.chicoestudioso.caricraft.core.quests.QuestDef;
import com.chicoestudioso.caricraft.core.quests.QuestTask;

import java.util.ArrayList;
import java.util.List;

/**
 * Capítulos Pokémon de Cobbleverse: los de coleccionista (capturas, Pokédex, tipos, variocolores y
 * legendarios) y los de combate y evolución (combate, dominio de tipos, evolución y piedras).
 */
final class PokemonChapters {
    private PokemonChapters() {
    }

    static void addCollection(QuestBook book, QuestBook.Group group, Anchors anchors) {
        captures(book, group, anchors);
        pokedex(book, group, anchors);
        types(book, group, anchors);
        shinies(book, group, anchors);
        legends(book, group, anchors);
    }

    static void addBattle(QuestBook book, QuestBook.Group group, Anchors anchors) {
        battles(book, group, anchors);
        domination(book, group, anchors);
        evolution(book, group, anchors);
        stones(book, group, anchors);
    }

    /** Nombre para mostrar de una especie de Cobblemon. */
    static String display(String species) {
        return switch (species) {
            case "hooh" -> "Ho-Oh";
            case "kommoo" -> "Kommo-o";
            case "jangmoo" -> "Jangmo-o";
            case "mimejr" -> "Mime Jr.";
            case "mrmime" -> "Mr. Mime";
            case "flabebe" -> "Flabébé";
            case "farfetchd" -> "Farfetch'd";
            default -> Character.toUpperCase(species.charAt(0)) + species.substring(1);
        };
    }

    // ------------------------------------------------------------------ dominio de tipos

    private static void domination(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("dominio_tipos", group, "minecraft:diamond_sword", "Dominio de tipos", "Type mastery")
                .subtitle("Derrota Pokémon de cada tipo: conoce sus debilidades.", "Defeat Pokémon of every type: learn their weaknesses.");
        List<QuestDef> all = new ArrayList<>();
        for (int i = 0; i < Kit.TYPES.length; i++) {
            String[] t = Kit.TYPES[i];
            double x = 2 * (i % 6);
            double y = 1.5 * (i / 6);
            QuestDef a = c.quest(t[0]).at(x, y).after(anchors.firstCatch()).icon(t[3])
                    .title("Contra el tipo " + t[1], "Against " + t[2])
                    .task(PokeGoal.defeat(25).types(t[0]).task()
                            .withTitle("Derrota 25 Pokémon de tipo " + t[1], "Defeat 25 " + t[2] + "-type Pokémon"))
                    .carins(50);
            c.quest(t[0] + "_veterano").at(x, y + 5).after(a).optional().shape("hexagon").icon(t[3])
                    .title("Veterano contra " + t[1], t[2] + " veteran")
                    .task(PokeGoal.defeat(150).types(t[0]).task()
                            .withTitle("Derrota 150 Pokémon de tipo " + t[1], "Defeat 150 " + t[2] + "-type Pokémon"))
                    .carins(150);
            all.add(a);
        }
        c.quest("estratega").at(12.5, 1.5).milestone().size(2).after(all.toArray(QuestDef[]::new)).icon("minecraft:netherite_sword")
                .title("Estratega", "Strategist")
                .line("Has derrotado Pokémon de los 18 tipos.", "You have defeated Pokémon of all 18 types.")
                .task(QuestTask.checkmark().withTitle("¡Los 18!", "All 18!"))
                .carins(800).item("cobblemon:exp_candy_l", 3);
    }

    // ------------------------------------------------------------------ piedras evolutivas

    /** Evolución por piedra: especie resultante, piedra (id corto) y su nombre en los dos idiomas. */
    private static final String[][] STONE_EVOLUTIONS = {
            {"raichu", "thunder_stone"}, {"ninetales", "fire_stone"}, {"arcanine", "fire_stone"}, {"poliwrath", "water_stone"},
            {"cloyster", "water_stone"}, {"starmie", "water_stone"}, {"exeggutor", "leaf_stone"}, {"vileplume", "leaf_stone"},
            {"victreebel", "leaf_stone"}, {"clefable", "moon_stone"}, {"wigglytuff", "moon_stone"}, {"nidoking", "moon_stone"},
            {"nidoqueen", "moon_stone"}, {"ludicolo", "water_stone"}, {"shiftry", "leaf_stone"}, {"bellossom", "sun_stone"},
            {"sunflora", "sun_stone"}, {"delcatty", "moon_stone"}, {"roserade", "shiny_stone"}, {"togekiss", "shiny_stone"},
            {"froslass", "dawn_stone"}, {"gallade", "dawn_stone"}, {"honchkrow", "dusk_stone"}, {"mismagius", "dusk_stone"},
            {"chandelure", "dusk_stone"}, {"lilligant", "sun_stone"}, {"whimsicott", "sun_stone"}, {"musharna", "moon_stone"},
            {"eelektross", "thunder_stone"}, {"florges", "shiny_stone"}};
    private static final String[][] STONES = {
            {"fire_stone", "Piedra Fuego", "Fire Stone"}, {"water_stone", "Piedra Agua", "Water Stone"},
            {"thunder_stone", "Piedra Trueno", "Thunder Stone"}, {"leaf_stone", "Piedra Hoja", "Leaf Stone"},
            {"moon_stone", "Piedra Lunar", "Moon Stone"}, {"sun_stone", "Piedra Solar", "Sun Stone"},
            {"shiny_stone", "Piedra Día", "Shiny Stone"}, {"dusk_stone", "Piedra Noche", "Dusk Stone"},
            {"dawn_stone", "Piedra Alba", "Dawn Stone"}, {"ice_stone", "Piedra Hielo", "Ice Stone"}};

    private static void stones(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("piedras", group, "cobblemon:moon_stone", "Piedras evolutivas", "Evolution stones")
                .subtitle("Consigue cada piedra y úsala para evolucionar.", "Get every stone and use it to evolve.");
        java.util.Map<String, QuestDef> stoneQuests = new java.util.LinkedHashMap<>();
        for (int i = 0; i < STONES.length; i++) {
            String[] st = STONES[i];
            stoneQuests.put(st[0], c.quest(st[0]).at(1.5 * i, 0).after(anchors.firstCatch()).shape("diamond")
                    .title(st[1], st[2])
                    .task(QuestTask.item("cobblemon:" + st[0]))
                    .carins(30));
        }
        stoneQuests.get("fire_stone").line("Las piedras salen de menas, de botín y de algunos Pokémon.",
                "Stones come from ores, loot and some Pokémon.");
        List<QuestDef> evolved = new ArrayList<>();
        for (int i = 0; i < STONE_EVOLUTIONS.length; i++) {
            String species = STONE_EVOLUTIONS[i][0];
            String name = display(species);
            evolved.add(c.quest("evo_" + species).at(1.5 * (i % 10), 2 + 1.5 * (i / 10)).after(stoneQuests.get(STONE_EVOLUTIONS[i][1]))
                    .hideDependencyLines()
                    .title(name, name)
                    .task(PokeGoal.evolve(1).pokemon(species).task().withTitle("Evoluciona a " + name, "Evolve into " + name))
                    .carins(40));
        }
        c.quest("geologo").at(15, 3.5).milestone().size(2).after(evolved.toArray(QuestDef[]::new)).icon("cobblemon:shiny_stone")
                .title("Geólogo Pokémon", "Pokémon geologist")
                .task(QuestTask.checkmark().withTitle("¡Las 30 evoluciones por piedra!", "All 30 stone evolutions!"))
                .carins(1000).item("cobblemon:rare_candy", 5);
    }

    // ------------------------------------------------------------------ capturas

    private static final String[][] BALLS = {
            {"great_ball", "Super Ball", "Great Ball"}, {"ultra_ball", "Ultra Ball", "Ultra Ball"},
            {"quick_ball", "Veloz Ball", "Quick Ball"}, {"dusk_ball", "Ocaso Ball", "Dusk Ball"},
            {"net_ball", "Malla Ball", "Net Ball"}, {"dive_ball", "Buceo Ball", "Dive Ball"},
            {"heavy_ball", "Peso Ball", "Heavy Ball"}, {"level_ball", "Nivel Ball", "Level Ball"},
            {"love_ball", "Amor Ball", "Love Ball"}, {"moon_ball", "Luna Ball", "Moon Ball"},
            {"friend_ball", "Amigo Ball", "Friend Ball"}, {"luxury_ball", "Lujo Ball", "Luxury Ball"},
            {"timer_ball", "Turno Ball", "Timer Ball"}, {"repeat_ball", "Acopio Ball", "Repeat Ball"},
            {"nest_ball", "Nido Ball", "Nest Ball"}, {"premier_ball", "Honor Ball", "Premier Ball"},
            {"heal_ball", "Sana Ball", "Heal Ball"}, {"fast_ball", "Rapid Ball", "Fast Ball"},
            {"lure_ball", "Cebo Ball", "Lure Ball"}, {"dream_ball", "Ensueño Ball", "Dream Ball"}};

    private static void captures(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("capturas", group, "cobblemon:poke_ball", "Capturas", "Catching")
                .subtitle("Atrapa Pokémon de todas las formas posibles.", "Catch Pokémon in every possible way.");
        List<QuestDef> ladder = Kit.ladder(c, new Kit.Ladder("atrapa", Kit.of(10, 25, 50, 100, 250, 500, 1000, 2500),
                n -> PokeGoal.catching(n).task(), "Captura {n} Pokémon", "Catch {n} Pokémon",
                Kit.scale(15, 0.5, 1500), "cobblemon:poke_ball"), anchors.firstCatch(), 0, 0, 1.5, 0);
        ladder.get(0).item("cobblemon:great_ball", 5);
        ladder.get(2).item("cobblemon:ultra_ball", 5);
        ladder.get(4).item("cobblemon:ultra_ball", 10);
        ladder.get(6).item("cobblemon:master_ball", 1);

        QuestDef hub = c.quest("especialista").at(0, 2.5).after(ladder.get(0)).shape("diamond").icon("cobblemon:great_ball")
                .title("Especialista en Poké Balls", "Poké Ball specialist")
                .line("Cada Poké Ball tiene su truco: la Ocaso Ball de noche, la Buceo Ball en el agua, la Veloz Ball al empezar…",
                        "Every Poké Ball has its trick: Dusk Ball at night, Dive Ball in water, Quick Ball at the start…")
                .line("Fabrícalas con bonguris y prueba todas.", "Craft them from apricorns and try them all.")
                .task(QuestTask.checkmark().withTitle("¡A probarlas!", "Let's try them!"))
                .carins(20);
        QuestDef previous = hub;
        for (int i = 0; i < BALLS.length; i++) {
            String[] ball = BALLS[i];
            int col = i % 5;
            int row = i / 5;
            QuestDef quest = c.quest("bola_" + ball[0]).at(1.5 + 1.5 * col, 2.5 + 1.5 * row)
                    .after(col == 0 ? hub : previous).icon("cobblemon:" + ball[0])
                    .title("Captura con " + ball[1], "Catch with a " + ball[2])
                    .task(PokeGoal.catching(3).balls("cobblemon:" + ball[0]).task()
                            .withTitle("3 capturas con " + ball[1], "3 catches with a " + ball[2]))
                    .carins(30);
            if (i >= 16) {
                quest.optional();
            }
            previous = quest;
        }
        c.quest("master").at(9.5, 4).after(hub).optional().milestone().icon("cobblemon:master_ball")
                .title("La bola definitiva", "The ultimate ball")
                .line("Captura un Pokémon con una Master Ball. Úsala bien: ¡no falla nunca!",
                        "Catch a Pokémon with a Master Ball. Use it wisely: it never fails!")
                .task(PokeGoal.catching(1).balls("cobblemon:master_ball"))
                .carins(150);

        QuestDef night = c.quest("noche").at(0, 9).after(ladder.get(1)).icon("minecraft:clock")
                .title("Búho nocturno", "Night owl")
                .line("Captura 25 Pokémon de noche: salen especies que de día no verás.",
                        "Catch 25 Pokémon at night: species you won't see by day come out.")
                .task(PokeGoal.catching(25).time(13000, 23000))
                .carins(80).item("cobblemon:dusk_ball", 5);
        QuestDef day = c.quest("dia").at(1.5, 9).after(night).icon("minecraft:sunflower")
                .title("A pleno sol", "Broad daylight")
                .task(PokeGoal.catching(25).time(0, 12000).task().withTitle("25 capturas de día", "25 catches by day"))
                .carins(60);
        QuestDef strong = c.quest("fuertes").at(3, 9).after(day).icon("cobblemon:exp_candy_m")
                .title("Pesos pesados", "Heavyweights")
                .task(PokeGoal.catching(5).minLevel(50).task().withTitle("5 capturas de nivel 50 o más", "5 catches at level 50+"))
                .carins(120);
        c.quest("titanes").at(4.5, 9).after(strong).optional().icon("cobblemon:exp_candy_xl")
                .title("Titanes salvajes", "Wild titans")
                .task(PokeGoal.catching(3).minLevel(80).task().withTitle("3 capturas de nivel 80 o más", "3 catches at level 80+"))
                .carins(250);
        QuestDef nether = c.quest("nether").at(6, 9).after(ladder.get(2)).icon("minecraft:netherrack")
                .title("Pokémon del Nether", "Nether Pokémon")
                .task(PokeGoal.catching(10).dimensions("minecraft:the_nether").task()
                        .withTitle("10 capturas en el Nether", "10 catches in the Nether"))
                .carins(150);
        c.quest("end").at(7.5, 9).after(nether).optional().icon("minecraft:end_stone")
                .title("Pokémon del End", "End Pokémon")
                .task(PokeGoal.catching(5).dimensions("minecraft:the_end").task()
                        .withTitle("5 capturas en el End", "5 catches in the End"))
                .carins(200);
        c.quest("fabrica").at(9, 9).after(ladder.get(0)).icon("cobblemon:ultra_ball")
                .title("Arsenal de capturas", "Catching arsenal")
                .line("Lleva 16 Super Balls y 16 Ultra Balls.", "Carry 16 Great Balls and 16 Ultra Balls.")
                .task(QuestTask.item("cobblemon:great_ball", 16))
                .task(QuestTask.item("cobblemon:ultra_ball", 16))
                .carins(80);
    }

    // ------------------------------------------------------------------ pokédex

    /** Generación: etiqueta(s), nombre y especies implementadas en Cobblemon 1.8.4. */
    private record Gen(String key, String[] labels, String es, String en, int total, String icon) {
    }

    private static final List<Gen> GENS = List.of(
            new Gen("gen1", new String[]{"gen1"}, "Kanto (1.ª gen.)", "Kanto (Gen 1)", 151, "cobblemon:pokedex_red"),
            new Gen("gen2", new String[]{"gen2"}, "Johto (2.ª gen.)", "Johto (Gen 2)", 96, "cobblemon:pokedex_yellow"),
            new Gen("gen3", new String[]{"gen3"}, "Hoenn (3.ª gen.)", "Hoenn (Gen 3)", 128, "cobblemon:pokedex_green"),
            new Gen("gen4", new String[]{"gen4"}, "Sinnoh (4.ª gen.)", "Sinnoh (Gen 4)", 94, "cobblemon:pokedex_blue"),
            new Gen("gen5", new String[]{"gen5"}, "Teselia (5.ª gen.)", "Unova (Gen 5)", 141, "cobblemon:pokedex_black"),
            new Gen("gen6", new String[]{"gen6"}, "Kalos (6.ª gen.)", "Kalos (Gen 6)", 67, "cobblemon:pokedex_white"),
            new Gen("gen7", new String[]{"gen7"}, "Alola (7.ª gen.)", "Alola (Gen 7)", 60, "cobblemon:pokedex_pink"),
            new Gen("gen8", new String[]{"gen8", "gen8a"}, "Galar e Hisui (8.ª gen.)", "Galar & Hisui (Gen 8)", 85, "cobblemon:pokedex_red"),
            new Gen("gen9", new String[]{"gen9"}, "Paldea (9.ª gen.)", "Paldea (Gen 9)", 83, "cobblemon:pokedex_yellow"));

    private static void pokedex(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("pokedex", group, "cobblemon:pokedex_red", "Pokédex", "Pokédex")
                .subtitle("Registra especies en la Pokédex de Cobblemon.", "Register species in the Cobblemon Pokédex.");
        List<QuestDef> caught = Kit.ladder(c, new Kit.Ladder("capturadas", Kit.of(10, 25, 50, 100, 150, 200, 300, 400, 500, 650, 800),
                n -> PokeGoal.dexCaught(n).task(), "{n} especies capturadas", "{n} species caught",
                Kit.scale(20, 2.5, 3000), "cobblemon:pokedex_red"), anchors.firstCatch(), 0, 0, 1.5, 0);
        caught.get(3).item("cobblemon:rare_candy", 2);
        caught.get(6).item("cobblemon:rare_candy", 5);
        caught.get(10).milestone().item("cobblemon:master_ball", 1);

        Kit.ladder(c, new Kit.Ladder("vistas", Kit.of(50, 150, 300, 500, 750),
                n -> PokeGoal.dexSeen(n).task(), "{n} especies vistas", "{n} species seen",
                Kit.scale(10, 0.6, 600), "minecraft:spyglass"), caught.get(0), 0, 2, 1.5, 0);

        for (int i = 0; i < GENS.size(); i++) {
            Gen g = GENS.get(i);
            int half = (g.total() + 1) / 2;
            QuestDef first = c.quest(g.key() + "_mitad").at(1.5 * i, 4.5).after(caught.get(1)).icon(g.icon())
                    .title("Medio " + g.es(), "Half of " + g.en())
                    .line("Captura " + half + " especies distintas de " + g.es() + ".",
                            "Catch " + half + " different species from " + g.en() + ".")
                    .task(PokeGoal.dexCaught(half).regions(g.labels()))
                    .carins(Math.round(half * 2.0 / 5) * 5);
            c.quest(g.key() + "_completa").at(1.5 * i, 6).after(first).optional().shape("hexagon").icon(g.icon())
                    .title(g.es() + " completo", g.en() + " complete")
                    .line("Captura las " + g.total() + " especies de " + g.es() + " que hay en Cobblemon (legendarios incluidos).",
                            "Catch all " + g.total() + " " + g.en() + " species in Cobblemon (legendaries included).")
                    .task(PokeGoal.dexCaught(g.total()).regions(g.labels()))
                    .carins(Math.round(g.total() * 5.0 / 5) * 5)
                    .item("cobblemon:rare_candy", 5);
        }
    }

    // ------------------------------------------------------------------ tipos

    private static void types(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("tipos", group, "mega_showdown:stellar_tera_shard", "Los 18 tipos", "The 18 types")
                .subtitle("Captura Pokémon de cada tipo. Premio: teselas teracristal de ese tipo.",
                        "Catch Pokémon of every type. Reward: Tera Shards of that type.");
        List<QuestDef> tier1 = new ArrayList<>();
        List<QuestDef> tier2 = new ArrayList<>();
        for (int i = 0; i < Kit.TYPES.length; i++) {
            String[] t = Kit.TYPES[i];
            double x = 2 * (i % 6);
            double y = 1.5 * (i / 6);
            String shard = "mega_showdown:" + t[0] + "_tera_shard";
            QuestDef a = c.quest(t[0]).at(x, y).after(anchors.firstCatch()).icon(shard)
                    .title("Tipo " + t[1], t[2] + " type")
                    .task(PokeGoal.catching(10).types(t[0]).task()
                            .withTitle("Captura 10 Pokémon de tipo " + t[1], "Catch 10 " + t[2] + "-type Pokémon"))
                    .carins(60).item(shard, 3);
            QuestDef b = c.quest(t[0] + "_experto").at(x, y + 5).after(a).optional().shape("hexagon").icon(shard)
                    .title("Experto en tipo " + t[1], t[2] + " expert")
                    .task(PokeGoal.catching(50).types(t[0]).task()
                            .withTitle("Captura 50 Pokémon de tipo " + t[1], "Catch 50 " + t[2] + "-type Pokémon"))
                    .carins(200).item(shard, 10);
            tier1.add(a);
            tier2.add(b);
        }
        c.quest("maestro").at(12.5, 1.5).milestone().size(2).after(tier1.toArray(QuestDef[]::new))
                .icon("mega_showdown:stellar_tera_shard")
                .title("Maestro de tipos", "Type master")
                .line("Has capturado Pokémon de los 18 tipos.", "You caught Pokémon of all 18 types.")
                .task(QuestTask.checkmark().withTitle("¡Los 18!", "All 18!"))
                .carins(1000).item("mega_showdown:stellar_tera_shard", 5);
        c.quest("gran_maestro").at(12.5, 6.5).milestone().size(2).optional().after(tier2.toArray(QuestDef[]::new))
                .icon("mega_showdown:stellar_tera_shard")
                .title("Gran maestro de tipos", "Grand type master")
                .task(QuestTask.checkmark().withTitle("¡50 de cada!", "50 of each!"))
                .carins(3000).item("cobblemon:master_ball", 1);
    }

    // ------------------------------------------------------------------ evolución

    private static final String[][] EEVEE = {
            {"vaporeon", "cobblemon:water_stone"}, {"jolteon", "cobblemon:thunder_stone"}, {"flareon", "cobblemon:fire_stone"},
            {"espeon", "minecraft:sunflower"}, {"umbreon", "minecraft:black_dye"}, {"leafeon", "cobblemon:leaf_stone"},
            {"glaceon", "cobblemon:ice_stone"}, {"sylveon", "minecraft:pink_dye"}};

    private static final String[][] STARTERS = {
            {"kanto", "Kanto", "venusaur", "charizard", "blastoise"}, {"johto", "Johto", "meganium", "typhlosion", "feraligatr"},
            {"hoenn", "Hoenn", "sceptile", "blaziken", "swampert"}, {"sinnoh", "Sinnoh", "torterra", "infernape", "empoleon"},
            {"teselia", "Teselia|Unova", "serperior", "emboar", "samurott"}, {"kalos", "Kalos", "chesnaught", "delphox", "greninja"},
            {"alola", "Alola", "decidueye", "incineroar", "primarina"}, {"galar", "Galar", "rillaboom", "cinderace", "inteleon"},
            {"paldea", "Paldea", "meowscarada", "skeledirge", "quaquaval"}};

    private static final String[] PSEUDO = {"dragonite", "tyranitar", "salamence", "metagross", "garchomp", "hydreigon",
            "goodra", "kommoo", "dragapult", "baxcalibur"};

    private static void evolution(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("evolucion", group, "cobblemon:fire_stone", "Evolución", "Evolution")
                .subtitle("Piedras, intercambios, amistad y las evoluciones más buscadas.",
                        "Stones, trades, friendship and the most wanted evolutions.");
        List<QuestDef> ladder = Kit.ladder(c, new Kit.Ladder("evoluciona", Kit.of(1, 10, 25, 50, 100, 250),
                n -> PokeGoal.evolve(n).task(), "Evoluciona {n} Pokémon", "Evolve {n} Pokémon",
                Kit.scale(20, 3, 1000), "cobblemon:rare_candy"), anchors.firstCatch(), 0, 0, 1.5, 0);
        ladder.get(0).title("Tu primera evolución", "Your first evolution");

        QuestDef eevee = c.quest("eevee").at(0, 2.5).after(ladder.get(0)).shape("diamond").icon("minecraft:cake")
                .title("El Pokémon evolución", "The Evolution Pokémon")
                .line("Eevee puede evolucionar de ocho formas: piedras, amistad de día o de noche, frío, musgo, cariño…",
                        "Eevee can evolve in eight ways: stones, friendship by day or night, cold, moss, affection…")
                .task(PokeGoal.catching(1).pokemon("eevee").task().withTitle("Captura un Eevee", "Catch an Eevee"))
                .carins(40);
        List<QuestDef> eeveelutions = new ArrayList<>();
        for (int i = 0; i < EEVEE.length; i++) {
            String name = EEVEE[i][0];
            String display = Character.toUpperCase(name.charAt(0)) + name.substring(1);
            eeveelutions.add(c.quest(name).at(1.5 + 1.5 * i, 2.5).after(eevee).hideDependencyLines().icon(EEVEE[i][1])
                    .title(display, display)
                    .task(PokeGoal.evolve(1).pokemon(name).task().withTitle("Evoluciona un Eevee en " + display,
                            "Evolve an Eevee into " + display))
                    .carins(60));
        }
        c.quest("familia_eevee").at(14, 2.5).milestone().after(eeveelutions.toArray(QuestDef[]::new)).icon("minecraft:cake")
                .title("Familia Eevee", "Eevee family")
                .task(QuestTask.checkmark().withTitle("¡Las ocho evoluciones!", "All eight evolutions!"))
                .carins(500);

        QuestDef cable = c.quest("cable").at(0, 5).after(ladder.get(1)).icon("cobblemon:link_cable")
                .title("Cable de conexión", "Link cable")
                .line("En Cobblemon, las evoluciones por intercambio se hacen dándole al Pokémon un cable de conexión.",
                        "In Cobblemon, trade evolutions happen by giving the Pokémon a link cable.")
                .task(QuestTask.item("cobblemon:link_cable"))
                .carins(40);
        String[] trade = {"alakazam", "machamp", "golem", "gengar"};
        List<QuestDef> trades = new ArrayList<>();
        for (int i = 0; i < trade.length; i++) {
            String display = Character.toUpperCase(trade[i].charAt(0)) + trade[i].substring(1);
            trades.add(c.quest(trade[i]).at(1.5 + 1.5 * i, 5).after(cable).hideDependencyLines().icon("cobblemon:link_cable")
                    .title(display, display)
                    .task(PokeGoal.evolve(1).pokemon(trade[i]).task().withTitle("Evoluciona a " + display, "Evolve into " + display))
                    .carins(75));
        }
        c.quest("cuarteto").at(8, 5).shape("hexagon").after(trades.toArray(QuestDef[]::new)).icon("cobblemon:link_cable")
                .title("Cuarteto del intercambio", "Trade quartet")
                .task(QuestTask.checkmark().withTitle("¡Los cuatro!", "All four!"))
                .carins(250);

        for (int i = 0; i < STARTERS.length; i++) {
            String[] s = STARTERS[i];
            String[] names = s[1].split("\\|");
            String es = names[0];
            String en = names.length > 1 ? names[1] : names[0];
            QuestDef trio = c.quest("iniciales_" + s[0]).at(1.5 * i, 7.5).after(ladder.get(1)).icon("cobblemon:poke_ball")
                    .title("Iniciales de " + es, en + " starters")
                    .line("Evoluciona los tres iniciales de " + es + " hasta su forma final.",
                            "Evolve the three " + en + " starters into their final forms.");
            for (int k = 2; k <= 4; k++) {
                String display = Character.toUpperCase(s[k].charAt(0)) + s[k].substring(1);
                trio.task(PokeGoal.evolve(1).pokemon(s[k]).task().withTitle(display, display));
            }
            trio.carins(300).item("cobblemon:exp_candy_l", 2);
            if (i > 0) {
                trio.optional();
            }
        }

        for (int i = 0; i < PSEUDO.length; i++) {
            String display = PSEUDO[i].equals("kommoo") ? "Kommo-o" : Character.toUpperCase(PSEUDO[i].charAt(0)) + PSEUDO[i].substring(1);
            c.quest("pseudo_" + PSEUDO[i]).at(1.5 * i, 10).after(ladder.get(2)).optional().shape("diamond").icon("minecraft:dragon_breath")
                    .title(display, display)
                    .line("Uno de los pseudolegendarios: evoluciona hasta " + display + ".",
                            "One of the pseudo-legendaries: evolve into " + display + ".")
                    .task(PokeGoal.evolve(1).pokemon(PSEUDO[i]).task().withTitle("Evoluciona a " + display, "Evolve into " + display))
                    .carins(400).item("cobblemon:rare_candy", 3);
        }
    }

    // ------------------------------------------------------------------ combate

    private static void battles(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("combate", group, "minecraft:iron_sword", "Combate", "Battles")
                .subtitle("Combates contra Pokémon salvajes.", "Battles against wild Pokémon.");
        List<QuestDef> ladder = Kit.ladder(c, new Kit.Ladder("derrota", Kit.of(10, 50, 100, 250, 500, 1000, 2500, 5000),
                n -> PokeGoal.defeat(n).task(), "Derrota {n} Pokémon", "Defeat {n} Pokémon",
                Kit.scale(15, 0.3, 1500), "minecraft:iron_sword"), anchors.firstCatch(), 0, 0, 1.5, 0);
        ladder.get(1).item("cobblemon:exp_share", 1);

        int[][] levels = {{30, 10}, {50, 10}, {70, 10}, {90, 5}};
        QuestDef previous = ladder.get(0);
        for (int i = 0; i < levels.length; i++) {
            int level = levels[i][0];
            int amount = levels[i][1];
            QuestDef quest = c.quest("nivel_" + level).at(1.5 * i, 2.5).after(previous).icon("cobblemon:exp_candy_" + new String[]{"s", "m", "l", "xl"}[i])
                    .title("Rivales de nivel " + level, "Level " + level + " rivals")
                    .task(PokeGoal.defeat(amount).minLevel(level).task().withTitle(
                            "Derrota " + amount + " Pokémon de nivel " + level + " o más", "Defeat " + amount + " Pokémon at level " + level + "+"))
                    .carins(50L + 50L * i);
            if (i == levels.length - 1) {
                quest.optional();
            }
            previous = quest;
        }

        Kit.ladder(c, new Kit.Ladder("movimientos", Kit.of(100, 500, 2000),
                n -> PokeGoal.of("use_move", n).task(), "Usa {n} movimientos", "Use {n} moves",
                Kit.scale(20, 0.1, 400), "cobblemon:pp_up"), ladder.get(0), 7, 2.5, 1.5, 0);

        String[][] hunters = {{"dragon", "Cazadragones", "Dragon slayer"}, {"ghost", "Exorcista", "Exorcist"},
                {"steel", "Rompehierros", "Steelbreaker"}, {"fairy", "Antihadas", "Fairy foe"}};
        previous = ladder.get(1);
        for (int i = 0; i < hunters.length; i++) {
            String[] h = hunters[i];
            String[] type = typeOf(h[0]);
            previous = c.quest("caza_" + h[0]).at(1.5 * i, 5).after(previous).icon(type[3])
                    .title(h[1], h[2])
                    .task(PokeGoal.defeat(25).types(h[0]).task().withTitle("Derrota 25 Pokémon de tipo " + type[1],
                            "Defeat 25 " + type[2] + "-type Pokémon"))
                    .carins(120);
        }
        c.quest("leyenda").at(7, 5).after(ladder.get(3)).optional().milestone().icon("minecraft:nether_star")
                .title("Frente a una leyenda", "Facing a legend")
                .task(PokeGoal.defeat(1).regions("legendary").task().withTitle("Derrota a un Pokémon legendario", "Defeat a legendary Pokémon"))
                .carins(300);
    }

    static String[] typeOf(String key) {
        for (String[] t : Kit.TYPES) {
            if (t[0].equals(key)) {
                return t;
            }
        }
        throw new IllegalArgumentException(key);
    }

    // ------------------------------------------------------------------ variocolores

    private static void shinies(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("variocolores", group, "minecraft:nether_star", "Variocolores", "Shinies")
                .subtitle("Los Pokémon más raros del mundo. El radar variocolor del CariPhone ayuda.",
                        "The rarest Pokémon in the world. The CariPhone shiny radar helps.");
        List<QuestDef> ladder = Kit.ladder(c, new Kit.Ladder("shiny", Kit.of(1, 3, 5, 10, 25, 50, 100),
                n -> PokeGoal.catching(n).shiny().task(), "Captura {n} variocolores", "Catch {n} shinies",
                Kit.scale(150, 30, 4000), "minecraft:nether_star"), anchors.firstCatch(), 0, 0, 1.5, 0);
        ladder.get(0).title("¡Brilla!", "It sparkles!")
                .line("Cuando aparece un variocolor cerca, el CariPhone os avisa a los dos.",
                        "When a shiny spawns nearby, the CariPhone alerts both of you.");
        ladder.get(2).item("cobblemon:master_ball", 1);

        QuestDef hatch = c.quest("huevo").at(0, 2.5).after(ladder.get(0)).optional().icon("minecraft:egg")
                .title("Nacido brillante", "Born shiny")
                .task(PokeGoal.of("hatch_egg", 1).shiny().task().withTitle("Eclosiona un huevo variocolor", "Hatch a shiny egg"))
                .carins(300);
        c.quest("evoluciona").at(1.5, 2.5).after(ladder.get(0)).icon("cobblemon:shiny_stone")
                .title("Brillo que crece", "Growing sparkle")
                .task(PokeGoal.evolve(1).shiny().task().withTitle("Evoluciona un variocolor", "Evolve a shiny"))
                .carins(150);
        c.quest("legendario").at(3, 2.5).after(ladder.get(1)).optional().milestone().icon("minecraft:dragon_egg")
                .title("Leyenda variocolor", "Shiny legend")
                .task(PokeGoal.catching(1).shiny().regions("legendary").task().withTitle("Captura un legendario variocolor", "Catch a shiny legendary"))
                .carins(2500);
        c.quest("inicial").at(4.5, 2.5).after(hatch).optional().icon("cobblemon:poke_ball")
                .title("Inicial brillante", "Shiny starter")
                .task(PokeGoal.catching(1).shiny().regions("starter").task().withTitle("Captura un inicial variocolor", "Catch a shiny starter"))
                .carins(400);
    }

    // ------------------------------------------------------------------ legendarios

    private record Legend(String key, String es, String en, String[] species) {
    }

    private static final List<Legend> LEGENDS = List.of(
            new Legend("aves", "Aves legendarias", "Legendary birds", new String[]{"articuno", "zapdos", "moltres"}),
            new Legend("mewtwo", "Mewtwo", "Mewtwo", new String[]{"mewtwo"}),
            new Legend("mew", "Mew", "Mew", new String[]{"mew"}),
            new Legend("bestias", "Bestias legendarias", "Legendary beasts", new String[]{"raikou", "entei", "suicune"}),
            new Legend("torre", "Guardianes de las torres", "Tower guardians", new String[]{"lugia", "hooh"}),
            new Legend("celebi", "Celebi", "Celebi", new String[]{"celebi"}),
            new Legend("regis", "Trío Regi", "Regi trio", new String[]{"regirock", "regice", "registeel"}),
            new Legend("eon", "Dúo Eón", "Eon duo", new String[]{"latias", "latios"}),
            new Legend("clima", "Trío del clima", "Weather trio", new String[]{"kyogre", "groudon", "rayquaza"}),
            new Legend("jirachi", "Jirachi", "Jirachi", new String[]{"jirachi"}),
            new Legend("deoxys", "Deoxys", "Deoxys", new String[]{"deoxys"}),
            new Legend("creacion", "Trío de la creación", "Creation trio", new String[]{"dialga", "palkia", "giratina"}),
            new Legend("heatran", "Heatran", "Heatran", new String[]{"heatran"}),
            new Legend("lunar", "Dúo lunar", "Lunar duo", new String[]{"cresselia", "darkrai"}),
            new Legend("arceus", "Arceus", "Arceus", new String[]{"arceus"}));

    private static void legends(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("legendarios", group, "minecraft:dragon_egg", "Legendarios", "Legendaries")
                .subtitle("Altares, santuarios y monumentos de Cobbleverse esconden a los Pokémon legendarios.",
                        "Cobbleverse altars, shrines and monuments hide the legendary Pokémon.");
        List<QuestDef> ladder = Kit.ladder(c, new Kit.Ladder("legendarios", Kit.of(1, 3, 5, 10, 20),
                n -> PokeGoal.catching(n).regions("legendary").task(), "Captura {n} legendarios", "Catch {n} legendaries",
                Kit.scale(300, 150, 5000), "minecraft:dragon_egg"), anchors.firstCatch(), 0, 0, 1.5, 0);
        ladder.get(0).title("Tu primer legendario", "Your first legendary")
                .line("Busca altares, santuarios y monumentos legendarios por el mundo. Prepara buenas Poké Balls.",
                        "Look for legendary altars, shrines and monuments around the world. Bring good Poké Balls.");

        QuestDef mythical = c.quest("mitico").at(0, 2).after(ladder.get(0)).shape("diamond").icon("minecraft:end_crystal")
                .title("Mítico", "Mythical")
                .task(PokeGoal.catching(1).regions("mythical").task().withTitle("Captura un Pokémon mítico", "Catch a mythical Pokémon"))
                .carins(600);
        c.quest("miticos").at(1.5, 2).after(mythical).optional().icon("minecraft:end_crystal")
                .title("Coleccionista de míticos", "Mythical collector")
                .task(PokeGoal.catching(3).regions("mythical").task().withTitle("Captura 3 Pokémon míticos", "Catch 3 mythical Pokémon"))
                .carins(1500);
        c.quest("ultraente").at(3, 2).after(ladder.get(0)).optional().icon("cobblemon:beast_ball")
                .title("Ultraente", "Ultra Beast")
                .task(PokeGoal.catching(1).regions("ultra_beast").task().withTitle("Captura un ultraente", "Catch an Ultra Beast"))
                .carins(800);
        c.quest("paradoja").at(4.5, 2).after(ladder.get(0)).optional().icon("minecraft:clock")
                .title("Pokémon paradoja", "Paradox Pokémon")
                .task(PokeGoal.catching(1).regions("paradox").task().withTitle("Captura un Pokémon paradoja", "Catch a Paradox Pokémon"))
                .carins(800);

        for (int i = 0; i < LEGENDS.size(); i++) {
            Legend l = LEGENDS.get(i);
            QuestDef quest = c.quest("l_" + l.key()).at(1.5 * (i % 8), 4 + 1.5 * (i / 8)).after(ladder.get(0)).optional()
                    .shape(l.species().length > 1 ? "hexagon" : "circle").icon("minecraft:nether_star")
                    .title(l.es(), l.en());
            for (String species : l.species()) {
                String display = species.equals("hooh") ? "Ho-Oh" : Character.toUpperCase(species.charAt(0)) + species.substring(1);
                quest.task(PokeGoal.catching(1).pokemon(species).task().withTitle("Captura a " + display, "Catch " + display));
            }
            quest.carins(500L * l.species().length);
        }
    }
}
