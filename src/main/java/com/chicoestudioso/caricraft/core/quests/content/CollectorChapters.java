package com.chicoestudioso.caricraft.core.quests.content;

import com.chicoestudioso.caricraft.core.quests.ChapterDef;
import com.chicoestudioso.caricraft.core.quests.PokeGoal;
import com.chicoestudioso.caricraft.core.quests.QuestBook;
import com.chicoestudioso.caricraft.core.quests.QuestDef;
import com.chicoestudioso.caricraft.core.quests.QuestTask;

import java.util.ArrayList;
import java.util.List;

/**
 * Capítulos de coleccionista: los iniciales, los Pokémon más conocidos de cada región, las formas
 * regionales y los bebés. Cuentan las especies registradas como capturadas en la Pokédex de Cobblemon,
 * así que vale capturarlas, eclosionarlas, evolucionarlas o recibirlas en un intercambio.
 *
 * <p>Todas las especies se comprobaron en Cobblemon 1.8.4 y en el datapack de COBBLEVERSE 1.8.0:
 * están implementadas y aparecen en el mundo.
 */
final class CollectorChapters {
    private CollectorChapters() {
    }

    /** Región: clave, nombre, etiqueta de generación y especies conocidas (sin iniciales ni legendarios). */
    private record Region(String key, String es, String en, String[] labels, String species) {
    }

    private static final List<Region> REGIONS = List.of(
            new Region("kanto", "Kanto", "Kanto", new String[]{"gen1"},
                    "pikachu jigglypuff meowth psyduck growlithe abra machop geodude gastly onix cubone scyther magikarp lapras ditto porygon snorlax dratini"),
            new Region("johto", "Johto", "Johto", new String[]{"gen2"},
                    "phanpy mareep marill sudowoodo hoppip wooper murkrow misdreavus unown girafarig dunsparce heracross sneasel teddiursa swinub skarmory houndour larvitar"),
            new Region("hoenn", "Hoenn", "Hoenn", new String[]{"gen3"},
                    "ralts zigzagoon wingull shroomish slakoth aron meditite electrike roselia carvanha wailmer trapinch swablu zangoose seviper feebas absol bagon"),
            new Region("sinnoh", "Sinnoh", "Sinnoh", new String[]{"gen4"},
                    "starly shinx skorupi cranidos shieldon combee pachirisu buizel drifloon buneary glameow stunky bronzor gible snover hippopotas croagunk rotom"),
            new Region("teselia", "Teselia", "Unova", new String[]{"gen5"},
                    "lillipup purrloin pidove blitzle roggenrola woobat drilbur audino timburr sandile darumaka scraggy zorua minccino litwick axew deino larvesta"),
            new Region("kalos", "Kalos", "Kalos", new String[]{"gen6"},
                    "fletchling scatterbug litleo flabebe skiddo pancham espurr honedge spritzee swirlix inkay tyrunt amaura hawlucha dedenne goomy klefki noibat"),
            new Region("alola", "Alola", "Alola", new String[]{"gen7"},
                    "pikipek yungoos grubbin crabrawler oricorio cutiefly rockruff mareanie mudbray dewpider fomantis morelull salandit stufful bounsweet wimpod mimikyu jangmoo"),
            new Region("galar", "Galar", "Galar", new String[]{"gen8", "gen8a"},
                    "skwovet rookidee nickit wooloo chewtle yamper rolycoly applin silicobra cufant sizzlipede sinistea hatenna impidimp milcery snom morpeko dreepy"),
            new Region("paldea", "Paldea", "Paldea", new String[]{"gen9"},
                    "lechonk tarountula nymble tandemaus fidough smoliv squawkabilly nacli charcadet tadbulb wattrel maschiff shroodle bramblin toedscool tinkatink wiglett tatsugiri"));

    private static final String[][] STARTERS = {
            {"kanto", "Kanto", "Kanto", "bulbasaur charmander squirtle"}, {"johto", "Johto", "Johto", "chikorita cyndaquil totodile"},
            {"hoenn", "Hoenn", "Hoenn", "treecko torchic mudkip"}, {"sinnoh", "Sinnoh", "Sinnoh", "turtwig chimchar piplup"},
            {"teselia", "Teselia", "Unova", "snivy tepig oshawott"}, {"kalos", "Kalos", "Kalos", "chespin fennekin froakie"},
            {"alola", "Alola", "Alola", "rowlet litten popplio"}, {"galar", "Galar", "Galar", "grookey scorbunny sobble"},
            {"paldea", "Paldea", "Paldea", "sprigatito fuecoco quaxly"}};

    /** Tipo principal de cada especie de estos capítulos (de Cobblemon 1.8.4), para su icono. */
    private static final java.util.Map<String, String> TYPE_OF = parseTypes(
            "abra:psychic absol:dark amaura:rock applin:grass aron:steel audino:normal axew:dragon azurill:normal " +
            "bagon:dragon blitzle:electric bonsly:rock bounsweet:grass bramblin:grass bronzor:steel budew:grass " +
            "buizel:water bulbasaur:grass buneary:normal carvanha:water charcadet:fire charmander:fire chespin:grass " +
            "chewtle:water chikorita:grass chimchar:fire chingling:psychic cleffa:fairy combee:bug crabrawler:fighting " +
            "cranidos:rock croagunk:poison cubone:ground cufant:steel cutiefly:bug cyndaquil:fire darumaka:fire " +
            "dedenne:electric deino:dark dewpider:water ditto:normal dratini:dragon dreepy:dragon drifloon:ghost " +
            "drilbur:ground dunsparce:normal electrike:electric elekid:electric espurr:psychic feebas:water fennekin:fire " +
            "fidough:fairy flabebe:fairy fletchling:normal fomantis:grass froakie:water fuecoco:fire gastly:ghost " +
            "geodude:rock gible:dragon girafarig:normal glameow:normal goomy:dragon grookey:grass growlithe:fire " +
            "grubbin:bug happiny:normal hatenna:psychic hawlucha:fighting heracross:bug hippopotas:ground honedge:steel " +
            "hoppip:grass houndour:dark igglybuff:normal impidimp:dark inkay:dark jangmoo:dragon jigglypuff:normal " +
            "klefki:steel lapras:water larvesta:bug larvitar:rock lechonk:normal lillipup:normal litleo:fire litten:fire " +
            "litwick:ghost machop:fighting magby:fire magikarp:water mantyke:water mareanie:poison mareep:electric " +
            "marill:water maschiff:dark meditite:fighting meowth:normal milcery:fairy mimejr:psychic mimikyu:ghost " +
            "minccino:normal misdreavus:ghost morelull:grass morpeko:electric mudbray:ground mudkip:water munchlax:normal " +
            "murkrow:dark nacli:rock nickit:dark noibat:flying nymble:bug onix:rock oricorio:fire oshawott:water " +
            "pachirisu:electric pancham:fighting phanpy:ground pichu:electric pidove:normal pikachu:electric pikipek:normal " +
            "piplup:water popplio:water porygon:normal psyduck:water purrloin:dark quaxly:water ralts:psychic " +
            "riolu:fighting rockruff:rock roggenrola:rock rolycoly:rock rookidee:flying roselia:grass rotom:electric " +
            "rowlet:grass salandit:poison sandile:ground scatterbug:bug scorbunny:fire scraggy:dark scyther:bug " +
            "seviper:poison shieldon:rock shinx:electric shroodle:poison shroomish:grass silicobra:ground sinistea:ghost " +
            "sizzlipede:fire skarmory:steel skiddo:grass skorupi:poison skwovet:normal slakoth:normal smoliv:grass " +
            "smoochum:ice sneasel:dark snivy:grass snom:ice snorlax:normal snover:grass sobble:water sprigatito:grass " +
            "spritzee:fairy squawkabilly:normal squirtle:water starly:normal stufful:normal stunky:poison sudowoodo:rock " +
            "swablu:normal swinub:ice swirlix:fairy tadbulb:electric tandemaus:normal tarountula:bug tatsugiri:dragon " +
            "teddiursa:normal tepig:fire timburr:fighting tinkatink:fairy toedscool:ground togepi:fairy torchic:fire " +
            "totodile:water toxel:electric trapinch:ground treecko:grass turtwig:grass tyrogue:fighting tyrunt:rock " +
            "unown:psychic wailmer:water wattrel:electric wiglett:water wimpod:bug wingull:water woobat:psychic " +
            "wooloo:normal wooper:water wynaut:psychic yamper:electric yungoos:normal zangoose:normal zigzagoon:normal " +
            "zorua:dark ");

    private static java.util.Map<String, String> parseTypes(String text) {
        java.util.Map<String, String> map = new java.util.HashMap<>();
        for (String pair : text.trim().split(" ")) {
            String[] kv = pair.split(":");
            map.put(kv[0], kv[1]);
        }
        return map;
    }

    /** Icono del tipo principal de la especie (o una Poké Ball si no se conoce). */
    private static String typeIcon(String species) {
        String type = TYPE_OF.get(species);
        if (type != null) {
            for (String[] t : Kit.TYPES) {
                if (t[0].equals(type)) {
                    return t[3];
                }
            }
        }
        return "cobblemon:poke_ball";
    }

    static void add(QuestBook book, QuestBook.Group group, Anchors anchors) {
        starters(book, group, anchors);
        for (Region region : REGIONS) {
            region(book, group, anchors, region);
        }
        regionalForms(book, group, anchors);
        babies(book, group, anchors);
    }

    private static QuestDef species(ChapterDef c, String species, double x, double y, QuestDef after, long carins) {
        String name = PokemonChapters.display(species);
        return c.quest(species).at(x, y).after(after).icon(typeIcon(species))
                .title(name, name)
                .task(PokeGoal.dexCaught(1).pokemon(species).task().withTitle("Registra a " + name, "Register " + name))
                .carins(carins);
    }

    private static void starters(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("iniciales", group, "cobblemon:poke_ball", "Iniciales", "Starters")
                .subtitle("Los 27 Pokémon iniciales de las nueve regiones.", "The 27 starter Pokémon of the nine regions.");
        QuestDef intro = c.quest("profesor").at(0, 0).after(anchors.firstCatch()).shape("diamond").icon("cobblemon:poke_ball")
                .title("El laboratorio del profesor", "The professor's lab")
                .line("En Cobbleverse los iniciales que no elegiste también aparecen en el mundo, aunque son raros.",
                        "In Cobbleverse the starters you didn't pick also spawn in the world, though they are rare.")
                .line("Vale capturarlos, eclosionarlos de un huevo o recibirlos de tu compañero.",
                        "Catching, hatching or getting them from your partner all count.")
                .task(QuestTask.checkmark().withTitle("¡A buscarlos!", "Let's find them!"))
                .carins(15);
        List<QuestDef> trios = new ArrayList<>();
        for (int r = 0; r < STARTERS.length; r++) {
            String[] s = STARTERS[r];
            String[] names = s[3].split(" ");
            List<QuestDef> three = new ArrayList<>();
            for (int k = 0; k < 3; k++) {
                three.add(species(c, names[k], 1.5 + 1.5 * k, 1.5 * r, intro, 30).hideDependencyLines());
            }
            trios.add(c.quest("trio_" + s[0]).at(6.5, 1.5 * r).shape("hexagon").after(three.toArray(QuestDef[]::new))
                    .icon("cobblemon:great_ball")
                    .title("Trío de " + s[1], s[2] + " trio")
                    .task(QuestTask.checkmark().withTitle("Los tres iniciales de " + s[1], "The three " + s[2] + " starters"))
                    .carins(120));
        }
        c.quest("coleccion").at(9, 6).milestone().size(2).after(trios.toArray(QuestDef[]::new)).icon("cobblemon:master_ball")
                .title("Coleccionista de iniciales", "Starter collector")
                .task(QuestTask.checkmark().withTitle("¡Los 27 iniciales!", "All 27 starters!"))
                .carins(1500).item("cobblemon:master_ball", 1);
    }

    private static void region(QuestBook book, QuestBook.Group group, Anchors anchors, Region r) {
        ChapterDef c = book.chapter("pokemon_" + r.key(), group, "cobblemon:pokedex_red", "Pokémon de " + r.es(), r.en() + " Pokémon")
                .subtitle("Los Pokémon más conocidos de " + r.es() + ".", "The best-known Pokémon from " + r.en() + ".");
        QuestDef intro = c.quest("explora").at(0, 1.5).after(anchors.firstCatch()).shape("diamond").icon("cobblemon:pokedex_red")
                .title("Pokédex de " + r.es(), r.en() + " Pokédex")
                .line("Registra 10 especies de " + r.es() + " para empezar. Después, a por los más famosos.",
                        "Register 10 " + r.en() + " species to start. Then go for the famous ones.")
                .task(PokeGoal.dexCaught(10).regions(r.labels()).task()
                        .withTitle("10 especies de " + r.es(), "10 " + r.en() + " species"))
                .carins(40);
        String[] list = r.species().split(" ");
        List<QuestDef> all = new ArrayList<>();
        for (int i = 0; i < list.length; i++) {
            all.add(species(c, list[i], 1.5 + 1.5 * (i % 6), 1.5 * (i / 6), intro, 15).hideDependencyLines());
        }
        c.quest("estrellas").at(11, 1.5).milestone().size(2).after(all.toArray(QuestDef[]::new)).icon("cobblemon:ultra_ball")
                .title("Estrellas de " + r.es(), r.en() + " stars")
                .task(QuestTask.checkmark().withTitle("Los " + list.length + " Pokémon de " + r.es(), "All " + list.length + " " + r.en() + " Pokémon"))
                .carins(400).item("cobblemon:rare_candy", 2);
    }

    private static void regionalForms(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("formas_regionales", group, "cobblemon:ice_stone", "Formas regionales", "Regional forms")
                .subtitle("Pokémon de siempre con el aspecto de Alola, Galar, Hisui y Paldea.",
                        "Classic Pokémon with their Alola, Galar, Hisui and Paldea looks.");
        String[][] forms = {{"alolan", "Alola", "Alolan", "cobblemon:ice_stone"}, {"galarian", "Galar", "Galarian", "cobblemon:galarica_cuff"},
                {"hisuian", "Hisui", "Hisuian", "minecraft:spruce_log"}, {"paldean", "Paldea", "Paldean", "minecraft:mud"}};
        List<QuestDef> heads = new ArrayList<>();
        for (int i = 0; i < forms.length; i++) {
            String[] f = forms[i];
            QuestDef first = c.quest(f[0]).at(0, 1.5 * i).after(anchors.firstCatch()).icon(f[3])
                    .title("Forma de " + f[1], f[2] + " form")
                    .task(PokeGoal.catching(1).aspects(f[0]).task()
                            .withTitle("Captura un Pokémon con forma de " + f[1], "Catch a Pokémon in its " + f[2] + " form"))
                    .carins(60);
            QuestDef many = c.quest(f[0] + "_coleccion").at(1.5, 1.5 * i).after(first).shape("hexagon").icon(f[3])
                    .title("Colección de " + f[1], f[2] + " collection")
                    .task(PokeGoal.catching(f[0].equals("paldean") ? 3 : 10).aspects(f[0]).task()
                            .withTitle("Captura " + (f[0].equals("paldean") ? 3 : 10) + " Pokémon con forma de " + f[1],
                                    "Catch " + (f[0].equals("paldean") ? 3 : 10) + " " + f[2] + "-form Pokémon"))
                    .carins(150);
            heads.add(many);
        }
        String[][] specific = {{"vulpix", "alolan", "Vulpix de Alola", "Alolan Vulpix"}, {"meowth", "alolan", "Meowth de Alola", "Alolan Meowth"},
                {"geodude", "alolan", "Geodude de Alola", "Alolan Geodude"}, {"ponyta", "galarian", "Ponyta de Galar", "Galarian Ponyta"},
                {"slowpoke", "galarian", "Slowpoke de Galar", "Galarian Slowpoke"}, {"zigzagoon", "galarian", "Zigzagoon de Galar", "Galarian Zigzagoon"},
                {"growlithe", "hisuian", "Growlithe de Hisui", "Hisuian Growlithe"}, {"zorua", "hisuian", "Zorua de Hisui", "Hisuian Zorua"},
                {"voltorb", "hisuian", "Voltorb de Hisui", "Hisuian Voltorb"}, {"wooper", "paldean", "Wooper de Paldea", "Paldean Wooper"},
                {"tauros", "paldean", "Tauros de Paldea", "Paldean Tauros"}};
        for (int i = 0; i < specific.length; i++) {
            String[] sp = specific[i];
            c.quest(sp[0] + "_" + sp[1]).at(3.5 + 1.5 * (i % 6), 1.5 * (i / 6)).after(heads.get(indexOf(forms, sp[1]))).optional()
                    .hideDependencyLines()
                    .title(sp[2], sp[3])
                    .task(PokeGoal.catching(1).pokemon(sp[0]).aspects(sp[1]).task().withTitle("Captura un " + sp[2], "Catch an " + sp[3]))
                    .carins(60);
        }
        c.quest("viajero").at(6, 4.5).milestone().after(heads.toArray(QuestDef[]::new)).icon("minecraft:filled_map")
                .title("Viajero entre regiones", "Region traveller")
                .task(QuestTask.checkmark().withTitle("Formas de las cuatro regiones", "Forms from all four regions"))
                .carins(500);
    }

    private static int indexOf(String[][] forms, String aspect) {
        for (int i = 0; i < forms.length; i++) {
            if (forms[i][0].equals(aspect)) {
                return i;
            }
        }
        throw new IllegalArgumentException(aspect);
    }

    private static final String BABIES = "pichu cleffa igglybuff togepi tyrogue smoochum elekid magby azurill wynaut budew chingling bonsly mimejr happiny munchlax riolu mantyke toxel";

    private static void babies(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("bebes", group, "minecraft:egg", "Pokémon bebé", "Baby Pokémon")
                .subtitle("Los más pequeños: casi todos salen de huevos.", "The little ones: most of them hatch from eggs.");
        QuestDef intro = c.quest("guarderia").at(0, 0.75).after(anchors.firstCatch()).shape("diamond").icon("minecraft:egg")
                .title("La guardería", "The nursery")
                .line("Muchos bebés solo se consiguen criando a su evolución en un pasto (a veces con un incienso).",
                        "Many babies can only be obtained by breeding their evolution in a pasture (sometimes with an incense).")
                .task(PokeGoal.dexCaught(3).regions("baby").task().withTitle("Registra 3 Pokémon bebé", "Register 3 baby Pokémon"))
                .carins(40);
        String[] list = BABIES.split(" ");
        List<QuestDef> all = new ArrayList<>();
        for (int i = 0; i < list.length; i++) {
            all.add(species(c, list[i], 1.5 + 1.5 * (i % 7), 1.5 * (i / 7) - 0.75, intro, 25).hideDependencyLines());
        }
        c.quest("nidada").at(12.5, 0.75).milestone().size(2).after(all.toArray(QuestDef[]::new)).icon("cobbreeding:pokemon_egg")
                .title("La gran nidada", "The great clutch")
                .task(QuestTask.checkmark().withTitle("Los " + list.length + " bebés", "All " + list.length + " babies"))
                .carins(600);
    }
}
