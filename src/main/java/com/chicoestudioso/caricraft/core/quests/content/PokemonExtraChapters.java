package com.chicoestudioso.caricraft.core.quests.content;

import com.chicoestudioso.caricraft.core.quests.ChapterDef;
import com.chicoestudioso.caricraft.core.quests.PokeGoal;
import com.chicoestudioso.caricraft.core.quests.QuestBook;
import com.chicoestudioso.caricraft.core.quests.QuestDef;
import com.chicoestudioso.caricraft.core.quests.QuestTask;

import java.util.ArrayList;
import java.util.List;

/**
 * Grupo «Pokémon» (parte 2): crianza (Cobbreeding), fósiles y pesca, megaevolución, teracristal,
 * dinamax y movimientos Z (Mega Showdown), incursiones (Raid Dens), entrenamiento y bayas.
 */
final class PokemonExtraChapters {
    private PokemonExtraChapters() {
    }

    static void add(QuestBook book, QuestBook.Group group, Anchors anchors) {
        breeding(book, group, anchors);
        fossils(book, group, anchors);
        gimmicks(book, group, anchors);
        raids(book, group, anchors);
        training(book, group, anchors);
        berries(book, group, anchors);
    }

    private static String cap(String id) {
        String name = id.substring(id.indexOf(':') + 1).replace('_', ' ');
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    private static void breeding(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("crianza", group, "cobbreeding:pokemon_egg", "Crianza", "Breeding")
                .subtitle("Huevos, pastos y eclosiones con Cobbreeding.", "Eggs, pastures and hatching with Cobbreeding.");
        QuestDef pasture = c.quest("pasto").at(0, 0).after(anchors.firstCatch()).shape("diamond")
                .title("El pasto", "The pasture")
                .line("Deja dos Pokémon compatibles en un pasto y, con el tiempo, aparecerá un huevo.",
                        "Leave two compatible Pokémon in a pasture and, in time, an egg will appear.")
                .task(QuestTask.item("cobblemon:pasture"))
                .carins(40);
        List<QuestDef> eggs = Kit.ladder(c, new Kit.Ladder("recoge", Kit.of(1, 10, 50, 100),
                n -> PokeGoal.of("collect_egg", n).task(), "Recoge {n} huevos", "Collect {n} eggs",
                Kit.scale(20, 2, 400), "cobbreeding:pokemon_egg"), pasture, 1.5, 0, 1.5, 0);
        eggs.get(0).title("Tu primer huevo", "Your first egg");
        List<QuestDef> hatches = Kit.ladder(c, new Kit.Ladder("eclosiona", Kit.of(1, 10, 25, 50, 100, 250),
                n -> PokeGoal.of("hatch_egg", n).task(), "Eclosiona {n} huevos", "Hatch {n} eggs",
                Kit.scale(25, 2.5, 1000), "minecraft:egg"), eggs.get(0), 0, 2.5, 1.5, 0);
        hatches.get(0).title("¡Está naciendo!", "It's hatching!");
        c.quest("dragones").at(0, 5).after(hatches.get(1)).icon("minecraft:dragon_breath")
                .title("Criadero de dragones", "Dragon nursery")
                .task(PokeGoal.of("hatch_egg", 5).types("dragon").task().withTitle("Eclosiona 5 huevos de tipo Dragón", "Hatch 5 Dragon-type eggs"))
                .carins(200);
        c.quest("piedra_eterna").at(1.5, 5).after(hatches.get(0)).optional()
                .title("Naturaleza heredada", "Inherited nature")
                .line("Una piedra eterna equipada hace que la cría herede la naturaleza.",
                        "A held everstone makes the baby inherit the nature.")
                .task(QuestTask.item("cobblemon:everstone"))
                .carins(60);
        c.quest("lazo").at(3, 5).after(hatches.get(0)).optional()
                .title("Lazo destino", "Destiny knot")
                .line("Un lazo destino equipado pasa más estadísticas fundamentales a la cría.",
                        "A held destiny knot passes more IVs to the baby.")
                .task(QuestTask.item("cobblemon:destiny_knot"))
                .carins(100);
    }

    private static final String[] FOSSILS = {"helix_fossil", "dome_fossil", "old_amber_fossil", "root_fossil", "claw_fossil",
            "skull_fossil", "armor_fossil", "cover_fossil", "plume_fossil", "jaw_fossil", "sail_fossil"};
    private static final String[][] FOSSIL_NAMES = {{"Fósil Hélix", "Helix Fossil"}, {"Fósil Domo", "Dome Fossil"},
            {"Ámbar Viejo", "Old Amber"}, {"Fósil Raíz", "Root Fossil"}, {"Fósil Garra", "Claw Fossil"},
            {"Fósil Cráneo", "Skull Fossil"}, {"Fósil Coraza", "Armor Fossil"}, {"Fósil Tapa", "Cover Fossil"},
            {"Fósil Pluma", "Plume Fossil"}, {"Fósil Mandíbula", "Jaw Fossil"}, {"Fósil Aleta", "Sail Fossil"}};

    private static void fossils(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("fosiles_pesca", group, "cobblemon:helix_fossil", "Fósiles y pesca", "Fossils & fishing")
                .subtitle("Revive Pokémon prehistóricos y pesca con la Poké Caña.",
                        "Revive prehistoric Pokémon and fish with the Poké Rod.");
        QuestDef analyzer = c.quest("analizador").at(0, 0).after(anchors.firstCatch()).shape("diamond")
                .title("Analizador de fósiles", "Fossil analyzer")
                .task(QuestTask.item("cobblemon:fossil_analyzer"))
                .carins(60);
        QuestDef tank = c.quest("tanque").at(1.5, 0).after(analyzer)
                .title("Tanque de restauración", "Restoration tank")
                .line("Junto al analizador, el tanque devuelve a la vida a los fósiles.", "Next to the analyzer, the tank revives fossils.")
                .task(QuestTask.item("cobblemon:restoration_tank"))
                .carins(60);
        Kit.ladder(c, new Kit.Ladder("revive", Kit.of(1, 5, 15),
                n -> PokeGoal.of("revive_fossil", n).task(), "Revive {n} fósiles", "Revive {n} fossils",
                Kit.scale(50, 15, 400), "cobblemon:old_amber_fossil"), tank, 3, 0, 1.5, 0);
        for (int i = 0; i < FOSSILS.length; i++) {
            c.quest(FOSSILS[i]).at(1.5 * (i % 6), 1.5 + 1.5 * (i / 6)).after(analyzer).optional()
                    .title(FOSSIL_NAMES[i][0], FOSSIL_NAMES[i][1])
                    .task(QuestTask.item("cobblemon:" + FOSSILS[i]))
                    .carins(40);
        }

        QuestDef rod = c.quest("cana").at(0, 5).after(anchors.firstCatch()).shape("diamond")
                .title("Poké Caña", "Poké Rod")
                .line("Con la Poké Caña y un cebo de bayas pescarás Pokémon de agua.", "With the Poké Rod and berry bait you can fish Pokémon.")
                .task(QuestTask.item("cobblemon:poke_rod"))
                .carins(40);
        List<QuestDef> fishing = Kit.ladder(c, new Kit.Ladder("pesca", Kit.of(1, 10, 50, 200),
                n -> PokeGoal.of("fishing", n).task(), "Pesca {n} Pokémon", "Fish {n} Pokémon",
                Kit.scale(20, 3, 700), "cobblemon:poke_rod"), rod, 1.5, 5, 1.5, 0);
        c.quest("gyarados").at(1.5, 6.5).after(fishing.get(1)).icon("cobblemon:water_stone")
                .title("De Magikarp a Gyarados", "From Magikarp to Gyarados")
                .task(PokeGoal.evolve(1).pokemon("gyarados").task().withTitle("Evoluciona a Gyarados", "Evolve into Gyarados"))
                .carins(150);
    }

    private static void gimmicks(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("megas", group, "mega_showdown:mega_bracelet", "Megas, tera, dinamax y Z", "Megas, Tera, Dynamax & Z")
                .subtitle("Las mecánicas especiales de Mega Showdown.", "The special mechanics of Mega Showdown.");
        QuestDef keystone = c.quest("piedra_llave").at(0, 0).after(anchors.firstCatch()).shape("diamond")
                .title("Piedra activadora", "Key Stone")
                .line("La piedra activadora sale de su mena; con ella se fabrica el megaaro.",
                        "The Key Stone comes from its ore; it is used to craft the Mega Bracelet.")
                .task(QuestTask.item("mega_showdown:keystone"))
                .carins(60);
        QuestDef bracelet = c.quest("megaaro").at(1.5, 0).after(keystone)
                .title("Megaaro", "Mega Bracelet")
                .line("Equípalo y dale a tu Pokémon su megapiedra para megaevolucionar en combate.",
                        "Wear it and give your Pokémon its Mega Stone to Mega Evolve in battle.")
                .task(QuestTask.item("mega_showdown:mega_bracelet"))
                .carins(100);
        Kit.ladder(c, new Kit.Ladder("megaevoluciona", Kit.of(1, 10, 50),
                n -> PokeGoal.of("mega_evolve", n).task(), "Megaevoluciona {n} veces", "Mega Evolve {n} times",
                Kit.scale(80, 8, 600), "mega_showdown:mega_bracelet"), bracelet, 3, 0, 1.5, 0);

        QuestDef orb = c.quest("teraorbe").at(0, 2).after(anchors.firstCatch()).shape("diamond")
                .title("Teraorbe", "Tera Orb")
                .line("Con el teraorbe tu Pokémon teracristaliza y cambia a su teratipo.",
                        "With the Tera Orb your Pokémon Terastallizes into its Tera Type.")
                .task(QuestTask.item("mega_showdown:tera_orb"))
                .carins(100);
        Kit.ladder(c, new Kit.Ladder("teracristaliza", Kit.of(1, 10, 50),
                n -> PokeGoal.of("terastallize", n).task(), "Teracristaliza {n} veces", "Terastallize {n} times",
                Kit.scale(80, 8, 600), "mega_showdown:tera_orb"), orb, 1.5, 2, 1.5, 0);

        QuestDef band = c.quest("dinamaxbanda").at(0, 4).after(anchors.firstCatch()).shape("diamond")
                .title("Maximuñequera", "Dynamax Band")
                .line("Cerca de un punto de poder, la maximuñequera permite dinamaxizar.",
                        "Near a Power Spot, the Dynamax Band lets you Dynamax.")
                .task(QuestTask.item("mega_showdown:dynamax_band"))
                .carins(100);
        Kit.ladder(c, new Kit.Ladder("dinamax", Kit.of(1, 10, 50),
                n -> PokeGoal.of("dynamax", n).task(), "Dinamaxiza {n} veces", "Dynamax {n} times",
                Kit.scale(80, 8, 600), "mega_showdown:dynamax_band"), band, 1.5, 4, 1.5, 0);

        List<QuestDef> z = Kit.ladder(c, new Kit.Ladder("movimiento_z", Kit.of(1, 10),
                n -> PokeGoal.of("use_z_move", n).task(), "Usa {n} movimientos Z", "Use {n} Z-Moves",
                Kit.scale(80, 15, 400), "mega_showdown:blank_z"), anchors.firstCatch(), 0, 6, 1.5, 0);
        z.get(0).line("Necesitas un aro Z y un cristal Z compatible con un movimiento de tu Pokémon.",
                "You need a Z-Ring and a Z-Crystal matching one of your Pokémon's moves.");
        c.quest("ultraexplosion").at(3, 6).after(z.get(0)).optional().icon("minecraft:glowstone_dust")
                .title("Ultraexplosión", "Ultra Burst")
                .task(PokeGoal.of("ultra_burst", 1).task().withTitle("Usa la ultraexplosión de Necrozma", "Use Necrozma's Ultra Burst"))
                .carins(500);
    }

    private static void raids(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("incursiones", group, "cobblemonraiddens:raid_shard", "Incursiones", "Raids")
                .subtitle("Guaridas de incursión: luchad juntos contra Pokémon gigantes.", "Raid dens: fight giant Pokémon together.");
        List<QuestDef> join = Kit.ladder(c, new Kit.Ladder("unete", Kit.of(1, 10, 50),
                n -> PokeGoal.of("join_raid", n).task(), "Únete a {n} incursiones", "Join {n} raids",
                Kit.scale(30, 5, 400), "cobblemonraiddens:raid_shard"), anchors.firstCatch(), 0, 0, 1.5, 0);
        join.get(0).line("Las guaridas brillan con un haz de luz. Entrad los dos para que sea más fácil.",
                "Raid dens glow with a beam of light. Go in together to make it easier.");
        List<QuestDef> wins = Kit.ladder(c, new Kit.Ladder("gana", Kit.of(1, 5, 10, 25, 50, 100),
                n -> PokeGoal.of("win_raid", n).task(), "Gana {n} incursiones", "Win {n} raids",
                Kit.scale(50, 10, 1500), "minecraft:netherite_sword"), join.get(0), 0, 2, 1.5, 0);
        wins.get(3).item("cobblemon:master_ball", 1);
        Kit.ladder(c, new Kit.Ladder("botin", Kit.of(1, 10),
                n -> PokeGoal.of("open_raid_pouch", n).task(), "Abre {n} bolsas de incursión", "Open {n} raid pouches",
                Kit.scale(30, 6, 200), "cobblemonraiddens:raid_pouch"), wins.get(0), 0, 4, 1.5, 0);
        c.quest("amuleto").at(3, 4).after(wins.get(2)).optional()
                .title("Amuleto captura", "Catching charm")
                .task(QuestTask.item("cobblemonraiddens:catching_charm"))
                .carins(250);
    }

    private static final String[][] VITAMINS = {{"hp_up", "Más PS", "HP Up"}, {"protein", "Proteína", "Protein"},
            {"iron", "Hierro", "Iron"}, {"calcium", "Calcio", "Calcium"}, {"zinc", "Zinc", "Zinc"}, {"carbos", "Carburante", "Carbos"}};
    private static final String[][] HELD = {{"choice_band", "Cinta Elección", "Choice Band"}, {"choice_scarf", "Pañuelo Elección", "Choice Scarf"},
            {"choice_specs", "Gafas Elección", "Choice Specs"}, {"leftovers", "Restos", "Leftovers"}, {"life_orb", "Vidasfera", "Life Orb"},
            {"focus_sash", "Banda Focus", "Focus Sash"}, {"assault_vest", "Chaleco Asalto", "Assault Vest"}, {"eviolite", "Mineral Evolutivo", "Eviolite"}};

    private static void training(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("entrenamiento", group, "cobblemon:protein", "Entrenamiento", "Training")
                .subtitle("Vitaminas, objetos equipables, caramelos y estadísticas.", "Vitamins, held items, candies and stats.");
        QuestDef share = c.quest("repartir").at(0, 0).after(anchors.firstCatch()).shape("diamond")
                .title("Repartir experiencia", "Exp. Share")
                .task(QuestTask.item("cobblemon:exp_share"))
                .carins(60);
        List<QuestDef> levels = Kit.ladder(c, new Kit.Ladder("sube", Kit.of(50, 250, 1000, 5000),
                n -> PokeGoal.of("level_up", n).task(), "Sube {n} niveles", "Gain {n} levels",
                Kit.scale(20, 0.2, 1200), "cobblemon:rare_candy"), share, 1.5, 0, 1.5, 0);
        levels.get(1).item("cobblemon:exp_candy_l", 3);
        c.quest("huevo_suerte").at(7.5, 0).after(share).optional()
                .title("Huevo Suerte", "Lucky Egg")
                .task(QuestTask.item("cobblemon:lucky_egg"))
                .carins(150);

        QuestDef previous = share;
        List<QuestDef> vitamins = new ArrayList<>();
        for (int i = 0; i < VITAMINS.length; i++) {
            String[] v = VITAMINS[i];
            previous = c.quest(v[0]).at(1.5 * i, 2).after(i == 0 ? share : previous)
                    .title(v[1], v[2])
                    .task(QuestTask.item("cobblemon:" + v[0]))
                    .carins(40);
            vitamins.add(previous);
        }
        c.quest("dieta").at(9, 2).shape("hexagon").after(vitamins.toArray(QuestDef[]::new)).icon("cobblemon:carbos")
                .title("Dieta de campeón", "Champion's diet")
                .task(QuestTask.checkmark().withTitle("¡Las seis vitaminas!", "All six vitamins!"))
                .carins(150).item("cobblemon:pp_up", 2);

        for (int i = 0; i < HELD.length; i++) {
            String[] h = HELD[i];
            c.quest(h[0]).at(1.5 * i, 4).after(share).optional()
                    .title(h[1], h[2])
                    .task(QuestTask.item("cobblemon:" + h[0]))
                    .carins(80);
        }

        QuestDef cap = c.quest("chapa").at(0, 6).after(levels.get(1)).optional()
                .title("Chapa plateada", "Bottle cap")
                .line("Las chapas suben al máximo una estadística fundamental de tu Pokémon.",
                        "Bottle caps max out one of your Pokémon's IVs.")
                .task(QuestTask.item("obc:bottle_cap"))
                .carins(150);
        c.quest("chapa_oro").at(1.5, 6).after(cap).optional()
                .title("Chapa dorada", "Gold bottle cap")
                .task(QuestTask.item("obc:bottle_cap_gold"))
                .carins(400);
        c.quest("capsula").at(3, 6).after(levels.get(1)).optional()
                .title("Cápsula habilidad", "Ability Capsule")
                .task(QuestTask.item("cobblemon:ability_capsule"))
                .carins(200);
        c.quest("parche").at(4.5, 6).after(levels.get(2)).optional()
                .title("Parche habilidad", "Ability Patch")
                .task(QuestTask.item("cobblemon:ability_patch"))
                .carins(400);
        c.quest("menta").at(6, 6).after(levels.get(0)).optional()
                .title("Menta de naturaleza", "Nature mint")
                .line("Las mentas cambian el efecto de la naturaleza. Consigue una Menta Firme.",
                        "Mints change the effect of a nature. Get an Adamant Mint.")
                .task(QuestTask.item("cobblemon:adamant_mint"))
                .carins(100);
    }

    private static final String[] APRICORNS = {"red", "yellow", "green", "blue", "pink", "black", "white"};
    private static final String[][] APRICORN_NAMES = {{"rojo", "Red"}, {"amarillo", "Yellow"}, {"verde", "Green"},
            {"azul", "Blue"}, {"rosa", "Pink"}, {"negro", "Black"}, {"blanco", "White"}};
    private static final String[][] BERRIES = {{"oran_berry", "Baya Aranja", "Oran Berry"}, {"sitrus_berry", "Baya Zidra", "Sitrus Berry"},
            {"lum_berry", "Baya Ziuela", "Lum Berry"}, {"leppa_berry", "Baya Zanama", "Leppa Berry"},
            {"cheri_berry", "Baya Zreza", "Cheri Berry"}, {"chesto_berry", "Baya Atania", "Chesto Berry"},
            {"pecha_berry", "Baya Meloc", "Pecha Berry"}, {"rawst_berry", "Baya Safre", "Rawst Berry"},
            {"aspear_berry", "Baya Perasi", "Aspear Berry"}, {"persim_berry", "Baya Caquic", "Persim Berry"}};

    private static void berries(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("bayas", group, "cobblemon:red_apricorn", "Bonguris y bayas", "Apricorns & berries")
                .subtitle("Los ingredientes de las Poké Balls y de la cocina Pokémon.", "The ingredients of Poké Balls and Pokémon cooking.");
        QuestDef previous = anchors.welcome();
        List<QuestDef> apricorns = new ArrayList<>();
        for (int i = 0; i < APRICORNS.length; i++) {
            previous = c.quest("bonguri_" + APRICORNS[i]).at(1.5 * i, 0).after(previous)
                    .title("Bonguri " + APRICORN_NAMES[i][0], APRICORN_NAMES[i][1] + " apricorn")
                    .task(QuestTask.item("cobblemon:" + APRICORNS[i] + "_apricorn"))
                    .carins(15);
            apricorns.add(previous);
        }
        apricorns.get(0).line("Los bonguris crecen en árboles de bonguri. Se plantan sus semillas.",
                "Apricorns grow on apricorn trees. Their seeds can be planted.");
        c.quest("arcoiris").at(10.5, 0).shape("hexagon").after(apricorns.toArray(QuestDef[]::new)).icon("cobblemon:white_apricorn")
                .title("Arcoíris de bonguris", "Apricorn rainbow")
                .task(QuestTask.checkmark().withTitle("¡Los siete colores!", "All seven colours!"))
                .carins(100).item("cobblemon:great_ball", 8);

        previous = anchors.welcome();
        List<QuestDef> berries = new ArrayList<>();
        for (int i = 0; i < BERRIES.length; i++) {
            String[] b = BERRIES[i];
            previous = c.quest(b[0]).at(1.5 * (i % 5), 2 + 1.5 * (i / 5)).after(i % 5 == 0 ? anchors.welcome() : previous)
                    .title(b[1], b[2])
                    .task(QuestTask.item("cobblemon:" + b[0]))
                    .carins(15);
            berries.add(previous);
        }
        QuestDef orchard = c.quest("huerto").at(9, 2.75).shape("hexagon").after(berries.toArray(QuestDef[]::new)).icon("cobblemon:oran_berry")
                .title("Huerto de bayas", "Berry orchard")
                .line("Ten 32 Bayas Aranja: tus Pokémon te lo agradecerán.", "Have 32 Oran Berries: your Pokémon will thank you.")
                .task(QuestTask.item("cobblemon:oran_berry", 32))
                .carins(100);
        c.quest("zumo").at(10.5, 2.75).after(orchard)
                .title("Zumo de baya", "Berry juice")
                .task(QuestTask.item("cobblemon:berry_juice"))
                .carins(40);
        c.quest("poffin").at(12, 2.75).after(orchard).optional()
                .title("Pokélito", "Poké Puff")
                .task(QuestTask.item("cobblemon:poke_puff"))
                .carins(60);
    }
}
