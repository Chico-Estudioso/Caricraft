package com.chicoestudioso.caricraft.core.quests.content;

import com.chicoestudioso.caricraft.core.quests.ChapterDef;
import com.chicoestudioso.caricraft.core.quests.QuestBook;
import com.chicoestudioso.caricraft.core.quests.QuestDef;
import com.chicoestudioso.caricraft.core.quests.QuestStats;
import com.chicoestudioso.caricraft.core.quests.QuestTask;

import java.util.ArrayList;
import java.util.List;

/**
 * Grupo «Aventura»: supervivencia, Nether, End, exploración, caza y utilidades del pack.
 *
 * <p>Adaptado a Cobbleverse: MobsBeGone quita todos los monstruos vanilla (los diez del Desafío Dúo solo
 * salen en sus noches y emboscadas); el datapack «No Ender Dragon» mata al dragón al instante (el End
 * sigue abierto); no hay hambre. Por eso no hay misiones de varas de blaze, pociones, tótems ni cajas
 * de shulker, el polvo de blaze y las perlas de Ender salen de Pokémon, y el capítulo Cazador cuelga
 * del Desafío Dúo.
 */
final class AdventureChapters {
    private AdventureChapters() {
    }

    static void add(QuestBook book, QuestBook.Group group, Anchors anchors) {
        survival(book, group, anchors);
        mining(book, group, anchors);
        QuestDef portal = nether(book, group);
        end(book, group, portal);
        explorer(book, group, anchors);
        archaeology(book, group, anchors);
    }

    private static void mining(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("mineria", group, "minecraft:iron_pickaxe", "Minería", "Mining")
                .subtitle("Menas, bloques de mineral y las profundidades.", "Ores, mineral blocks and the depths.");
        List<QuestDef> ores = chain(c, anchors.welcome(), 0, 0,
                step("carbon", "coal", 32, "Carbón", "Coal", 15),
                step("hierro_crudo", "raw_iron", 32, "Hierro en bruto", "Raw iron", 20),
                step("cobre_crudo", "raw_copper", 32, "Cobre en bruto", "Raw copper", 15),
                step("oro_crudo", "raw_gold", 16, "Oro en bruto", "Raw gold", 25),
                step("redstone", "redstone", 32, "Redstone", "Redstone", 20),
                step("lapislazuli", "lapis_lazuli", 32, "Lapislázuli", "Lapis lazuli", 20),
                step("diamantes", "diamond", 8, "Ocho diamantes", "Eight diamonds", 60),
                step("esmeralda", "emerald", 3, "Esmeraldas de la montaña", "Mountain emeralds", 50));
        ores.get(7).line("Las menas de esmeralda solo aparecen en las montañas.", "Emerald ores only appear in mountains.");
        chain(c, ores.get(1), 0, 2,
                step("bloque_carbon", "coal_block", "Bloque de carbón", "Block of coal", 20),
                step("bloque_hierro", "iron_block", 4, "Bloques de hierro", "Blocks of iron", 40),
                step("bloque_cobre", "copper_block", 4, "Bloques de cobre", "Blocks of copper", 25),
                step("bloque_oro", "gold_block", 2, "Bloques de oro", "Blocks of gold", 50),
                step("bloque_redstone", "redstone_block", 2, "Bloques de redstone", "Blocks of redstone", 30),
                step("bloque_lapis", "lapis_block", 2, "Bloques de lapislázuli", "Blocks of lapis", 30),
                step("bloque_diamante", "diamond_block", "Bloque de diamante", "Block of diamond", 120),
                step("bloque_esmeralda", "emerald_block", "Bloque de esmeralda", "Block of emerald", 120));
        chain(c, ores.get(0), 0, 4,
                step("pizarra", "cobbled_deepslate", 64, "Pizarra profunda", "Deepslate", 15),
                step("toba", "tuff", 32, "Toba", "Tuff", 15),
                step("calcita", "calcite", 16, "Calcita", "Calcite", 15),
                step("espeleotema", "pointed_dripstone", 8, "Espeleotemas", "Pointed dripstone", 20),
                step("brote", "amethyst_shard", 16, "Fragmentos de amatista", "Amethyst shards", 25),
                step("obsidiana_llorona", "crying_obsidian", 4, "Obsidiana llorona", "Crying obsidian", 40));
        c.quest("pico_eficiente").at(0, 6).after(ores.get(6)).icon("minecraft:diamond_pickaxe")
                .title("Herramientas de diamante", "Diamond tools")
                .task(QuestTask.item("minecraft:diamond_pickaxe"))
                .task(QuestTask.item("minecraft:diamond_axe"))
                .task(QuestTask.item("minecraft:diamond_shovel"))
                .carins(120);
        Kit.ladder(c, new Kit.Ladder("picados", Kit.of(500, 2500, 10000, 50000, 100000),
                n -> QuestTask.stat(QuestStats.id("blocks_mined"), (int) n), "{n} bloques picados", "{n} blocks mined",
                Kit.scale(20, 0.004, 600), "minecraft:stone_pickaxe"), ores.get(0), 1.5, 6, 1.5, 0);
    }

    private static void archaeology(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("arqueologia", group, "minecraft:brush", "Arqueología", "Archaeology")
                .subtitle("Pinceles, arena sospechosa y vasijas decoradas.", "Brushes, suspicious sand and decorated pots.");
        QuestDef brush = c.quest("pincel").at(0, 0).after(anchors.welcome()).shape("diamond")
                .title("Pincel", "Brush")
                .line("Con el pincel se limpia la arena y la grava sospechosa de pirámides, ruinas y ruinas de senderos.",
                        "Use the brush on suspicious sand and gravel in pyramids, ocean ruins and trail ruins.")
                .task(QuestTask.item("minecraft:brush"))
                .carins(25);
        String[][] sherds = {{"archer_pottery_sherd", "Fragmento de arquero", "Archer sherd"},
                {"arms_up_pottery_sherd", "Fragmento de brazos en alto", "Arms Up sherd"},
                {"prize_pottery_sherd", "Fragmento de premio", "Prize sherd"},
                {"skull_pottery_sherd", "Fragmento de calavera", "Skull sherd"},
                {"angler_pottery_sherd", "Fragmento de pescador", "Angler sherd"},
                {"shelter_pottery_sherd", "Fragmento de refugio", "Shelter sherd"},
                {"snort_pottery_sherd", "Fragmento de resoplido", "Snort sherd"}};
        for (int i = 0; i < sherds.length; i++) {
            String[] sh = sherds[i];
            c.quest(sh[0]).at(1.5 + 1.5 * i, 0).after(brush).optional().hideDependencyLines()
                    .title(sh[1], sh[2])
                    .task(QuestTask.item("minecraft:" + sh[0]))
                    .carins(40);
        }
        c.quest("vasija").at(0, 2).after(brush).icon("minecraft:decorated_pot")
                .title("Vasija decorada", "Decorated pot")
                .task(QuestTask.item("minecraft:decorated_pot"))
                .carins(25);
        c.quest("arcilla").at(1.5, 2).after(brush)
                .title("Arcilla", "Clay")
                .task(QuestTask.item("minecraft:clay_ball", 32))
                .carins(15);
        c.quest("ladrillos").at(3, 2).after(brush)
                .title("Ladrillos", "Bricks")
                .task(QuestTask.item("minecraft:bricks", 32))
                .carins(20);
    }

    private record Step(String key, String item, int count, String es, String en, long carins) {
    }

    /** Cadena de misiones de objeto en fila; devuelve las misiones creadas. */
    private static List<QuestDef> chain(ChapterDef c, QuestDef after, double x, double y, Step... steps) {
        List<QuestDef> quests = new ArrayList<>();
        QuestDef previous = after;
        for (int i = 0; i < steps.length; i++) {
            Step s = steps[i];
            previous = c.quest(s.key()).at(x + 1.5 * i, y).after(previous)
                    .title(s.es(), s.en())
                    .task(QuestTask.item(s.item(), s.count()))
                    .carins(s.carins());
            quests.add(previous);
        }
        return quests;
    }

    private static Step step(String key, String item, String es, String en, long carins) {
        return new Step(key, "minecraft:" + item, 1, es, en, carins);
    }

    private static Step step(String key, String item, int count, String es, String en, long carins) {
        return new Step(key, "minecraft:" + item, count, es, en, carins);
    }

    private static void survival(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("supervivencia", group, "minecraft:iron_pickaxe", "Supervivencia", "Survival")
                .subtitle("De la mesa de trabajo al diamante.", "From the crafting table to diamonds.");
        List<QuestDef> tools = chain(c, anchors.welcome(), 0, 0,
                step("mesa", "crafting_table", "Mesa de trabajo", "Crafting table", 10),
                step("pico_madera", "wooden_pickaxe", "Pico de madera", "Wooden pickaxe", 10),
                step("pico_piedra", "stone_pickaxe", "Pico de piedra", "Stone pickaxe", 10),
                step("horno", "furnace", "Horno", "Furnace", 15),
                step("hierro", "iron_ingot", 8, "Hierro", "Iron", 20),
                step("pico_hierro", "iron_pickaxe", "Pico de hierro", "Iron pickaxe", 25),
                step("diamante", "diamond", "¡Diamantes!", "Diamonds!", 50),
                step("pico_diamante", "diamond_pickaxe", "Pico de diamante", "Diamond pickaxe", 60),
                step("obsidiana", "obsidian", 10, "Obsidiana", "Obsidian", 40));
        tools.get(6).shape("hexagon");
        chain(c, tools.get(4), 0, 2,
                step("escudo", "shield", "Escudo", "Shield", 15),
                step("peto_hierro", "iron_chestplate", "Peto de hierro", "Iron chestplate", 20),
                step("cubo", "bucket", "Cubo", "Bucket", 15),
                step("antorchas", "torch", 64, "Que se haga la luz", "Let there be light", 15),
                step("brujula", "compass", "Brújula", "Compass", 20),
                step("catalejo", "spyglass", "Catalejo", "Spyglass", 25));
        QuestDef armor = c.quest("armadura_diamante").at(0, 4).after(tools.get(6)).shape("hexagon").icon("minecraft:diamond_chestplate")
                .title("Armadura de diamante", "Diamond armor")
                .task(QuestTask.item("minecraft:diamond_helmet"))
                .task(QuestTask.item("minecraft:diamond_chestplate"))
                .task(QuestTask.item("minecraft:diamond_leggings"))
                .task(QuestTask.item("minecraft:diamond_boots"))
                .carins(150);
        List<QuestDef> magic = chain(c, tools.get(6), 1.5, 4,
                step("mesa_encantamientos", "enchanting_table", "Mesa de encantamientos", "Enchanting table", 60),
                step("estanterias", "bookshelf", 15, "Biblioteca", "Library", 60),
                step("yunque", "anvil", "Yunque", "Anvil", 40));
        c.quest("nivel_30").at(6, 4).after(magic.get(1)).icon("minecraft:experience_bottle")
                .title("Nivel 30", "Level 30")
                .line("Llega al nivel 30 de experiencia para los mejores encantamientos.", "Reach experience level 30 for the best enchantments.")
                .task(QuestTask.xpLevels(30))
                .carins(80);
        chain(c, tools.get(3), 0, 6,
                step("cobre", "copper_ingot", 16, "Cobre", "Copper", 15),
                step("amatista", "amethyst_shard", 8, "Amatista", "Amethyst", 20),
                step("farol", "lantern", 4, "Faroles", "Lanterns", 15),
                step("mapa", "map", "Mapa en blanco", "Empty map", 20),
                step("manzana_dorada", "golden_apple", "Manzana dorada", "Golden apple", 40));
        c.quest("diamante_64").at(9, 4).after(armor).optional().icon("minecraft:diamond_block")
                .title("Minero legendario", "Legendary miner")
                .task(QuestTask.item("minecraft:diamond", 64))
                .carins(300);
    }

    private static QuestDef nether(QuestBook book, QuestBook.Group group) {
        ChapterDef c = book.chapter("nether", group, "minecraft:netherrack", "El Nether", "The Nether")
                .subtitle("Fortalezas, bastiones y netherita.", "Fortresses, bastions and netherite.");
        QuestDef lighter = c.quest("mechero").at(0, 0).shape("diamond")
                .title("Mechero", "Flint and steel")
                .line("Construye un portal de obsidiana (4×5) y enciéndelo.", "Build an obsidian portal (4×5) and light it.")
                .task(QuestTask.item("minecraft:flint_and_steel"))
                .carins(20);
        QuestDef enter = c.quest("entra").at(1.5, 0).after(lighter).icon("minecraft:netherrack")
                .title("Al otro lado", "To the other side")
                .line("&cOjo:&r al entrar en el Nether, el Desafío Dúo sube a la categoría &cInfierno&r para siempre: id bien equipados.",
                        "&cCareful:&r entering the Nether moves the Duo Challenge up to the &cNether&r tier for good: go well equipped.")
                .task(QuestTask.dimension("minecraft:the_nether").withTitle("Entra en el Nether", "Enter the Nether"))
                .carins(60);
        chain(c, enter, 3, 0,
                step("cuarzo", "quartz", 16, "Cuarzo", "Quartz", 20),
                step("piedra_luminosa", "glowstone_dust", 16, "Polvo de piedra luminosa", "Glowstone dust", 20),
                step("verruga", "nether_wart", 4, "Verrugas del Nether", "Nether wart", 30));
        QuestDef fortress = c.quest("fortaleza").at(1.5, 2).after(enter).icon("minecraft:nether_bricks")
                .title("Fortaleza del Nether", "Nether fortress")
                .task(QuestTask.structure("minecraft:fortress").withTitle("Encuentra una fortaleza", "Find a fortress"))
                .carins(80);
        c.quest("bastion").at(3, 2).after(fortress).icon("minecraft:gilded_blackstone")
                .title("Bastión", "Bastion")
                .line("Aquí no hay piglins, pero los cofres siguen guardando tesoros.", "No piglins here, but the chests still hold treasure.")
                .task(QuestTask.structure("minecraft:bastion_remnant").withTitle("Encuentra un bastión", "Find a bastion"))
                .carins(100);
        List<QuestDef> netherite = chain(c, enter, 1.5, 4,
                step("restos", "ancient_debris", "Escombros ancestrales", "Ancient debris", 80),
                step("chatarra", "netherite_scrap", 4, "Chatarra de netherita", "Netherite scrap", 100),
                step("lingote_netherita", "netherite_ingot", "Lingote de netherita", "Netherite ingot", 200),
                step("pico_netherita", "netherite_pickaxe", "Pico de netherita", "Netherite pickaxe", 150));
        netherite.get(2).shape("hexagon");
        c.quest("ancla").at(7.5, 4).after(netherite.get(0)).optional()
                .title("Nexo de reaparición", "Respawn anchor")
                .task(QuestTask.item("minecraft:respawn_anchor"))
                .carins(80);
        String[][] biomes = {{"crimson_forest", "Bosque carmesí", "Crimson forest", "minecraft:crimson_nylium"},
                {"warped_forest", "Bosque distorsionado", "Warped forest", "minecraft:warped_nylium"},
                {"soul_sand_valley", "Valle de arena de almas", "Soul sand valley", "minecraft:soul_sand"},
                {"basalt_deltas", "Deltas de basalto", "Basalt deltas", "minecraft:basalt"}};
        for (int i = 0; i < biomes.length; i++) {
            String[] b = biomes[i];
            c.quest("bioma_" + b[0]).at(1.5 + 1.5 * i, 6).after(enter).icon(b[3])
                    .title(b[1], b[2])
                    .task(QuestTask.biome("minecraft:" + b[0]).withTitle("Visita: " + b[1], "Visit: " + b[2]))
                    .carins(30);
        }
        return enter;
    }

    private static void end(QuestBook book, QuestBook.Group group, QuestDef netherEntered) {
        ChapterDef c = book.chapter("end", group, "minecraft:ender_eye", "El End", "The End")
                .subtitle("En Cobbleverse el dragón cae al instante: el End es vuestro.", "In Cobbleverse the dragon falls instantly: the End is yours.");
        QuestDef pearls = c.quest("perlas").at(0, 0).after(netherEntered).shape("diamond")
                .title("Perlas de Ender", "Ender pearls")
                .line("Los endermans solo salen en las noches de desafío, pero Pokémon como Kirlia, Gardevoir o Beldum también sueltan perlas.",
                        "Endermen only come out on challenge nights, but Pokémon like Kirlia, Gardevoir or Beldum drop pearls too.")
                .task(QuestTask.item("minecraft:ender_pearl", 12))
                .carins(60);
        QuestDef powder = c.quest("polvo_blaze").at(0, 2).after(netherEntered).shape("diamond")
                .title("Polvo de blaze", "Blaze powder")
                .line("No hay blazes en Cobbleverse: el polvo de blaze lo sueltan Pokémon de Fuego como Charmander, Ponyta o Houndour.",
                        "There are no blazes in Cobbleverse: Fire Pokémon like Charmander, Ponyta or Houndour drop blaze powder.")
                .task(QuestTask.item("minecraft:blaze_powder", 12))
                .carins(60);
        QuestDef eyes = c.quest("ojos").at(1.5, 1).after(pearls, powder)
                .title("Ojos de Ender", "Eyes of Ender")
                .task(QuestTask.item("minecraft:ender_eye", 12))
                .carins(80);
        QuestDef stronghold = c.quest("fortaleza").at(3, 1).after(eyes).icon("minecraft:end_portal_frame")
                .title("La fortaleza", "The stronghold")
                .task(QuestTask.structure("minecraft:stronghold").withTitle("Encuentra la fortaleza", "Find the stronghold"))
                .carins(100);
        QuestDef enter = c.quest("entra").at(4.5, 1).after(stronghold).milestone().icon("minecraft:end_stone")
                .title("El fin del mundo", "The end of the world")
                .line("&dOjo:&r al entrar en el End, el Desafío Dúo sube a la categoría &dFin&r, la más dura.",
                        "&dCareful:&r entering the End moves the Duo Challenge up to the &dEnd&r tier, the hardest one.")
                .task(QuestTask.dimension("minecraft:the_end").withTitle("Entra en el End", "Enter the End"))
                .carins(250);
        c.quest("huevo").at(6, -0.5).after(enter).optional()
                .title("Huevo de dragón", "Dragon egg")
                .task(QuestTask.item("minecraft:dragon_egg"))
                .carins(300);
        QuestDef city = c.quest("ciudad").at(6, 1).after(enter).icon("minecraft:purpur_block")
                .title("Ciudad del End", "End city")
                .line("Cruza una puerta del End para llegar a las islas exteriores.", "Go through an End gateway to reach the outer islands.")
                .task(QuestTask.structure("minecraft:end_city").withTitle("Encuentra una ciudad del End", "Find an End city"))
                .carins(150);
        c.quest("elitros").at(7.5, 1).after(city).milestone()
                .title("¡A volar!", "Take flight!")
                .task(QuestTask.item("minecraft:elytra"))
                .carins(500);
        c.quest("cabeza").at(7.5, 2.5).after(city).optional()
                .title("Cabeza de dragón", "Dragon head")
                .task(QuestTask.item("minecraft:dragon_head"))
                .carins(150);
        c.quest("coros").at(6, 2.5).after(enter)
                .title("Fruta coral", "Chorus fruit")
                .task(QuestTask.item("minecraft:chorus_fruit", 16))
                .carins(40);
    }

    private static void explorer(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("explorador", group, "minecraft:compass", "Explorador", "Explorer")
                .subtitle("Estructuras y biomas de todo el mundo.", "Structures and biomes all over the world.");
        String[][] structures = {
                {"#minecraft:village", "Aldea", "Village", "minecraft:bell", ""},
                {"minecraft:pillager_outpost", "Puesto de saqueadores", "Pillager outpost", "minecraft:crossbow", ""},
                {"#minecraft:mineshaft", "Mina abandonada", "Abandoned mineshaft", "minecraft:rail", ""},
                {"minecraft:desert_pyramid", "Templo del desierto", "Desert temple", "minecraft:sandstone", ""},
                {"minecraft:jungle_pyramid", "Templo de la jungla", "Jungle temple", "minecraft:mossy_cobblestone", ""},
                {"minecraft:swamp_hut", "Cabaña de bruja", "Witch hut", "minecraft:cauldron", ""},
                {"minecraft:igloo", "Iglú", "Igloo", "minecraft:snow_block", "o"},
                {"#minecraft:shipwreck", "Naufragio", "Shipwreck", "minecraft:oak_boat", ""},
                {"#minecraft:ruined_portal", "Portal en ruinas", "Ruined portal", "minecraft:crying_obsidian", ""},
                {"#minecraft:ocean_ruin", "Ruinas oceánicas", "Ocean ruins", "minecraft:prismarine", ""},
                {"minecraft:monument", "Monumento oceánico", "Ocean monument", "minecraft:prismarine_bricks", "o"},
                {"minecraft:trail_ruins", "Ruinas de senderos", "Trail ruins", "minecraft:brush", "o"},
                {"minecraft:trial_chambers", "Cámaras de desafío", "Trial chambers", "minecraft:copper_bulb", ""},
                {"minecraft:ancient_city", "Ciudad antigua", "Ancient city", "minecraft:sculk", ""},
                {"minecraft:mansion", "Mansión del bosque", "Woodland mansion", "minecraft:dark_oak_log", "o"}};
        List<QuestDef> found = new ArrayList<>();
        for (int i = 0; i < structures.length; i++) {
            String[] s = structures[i];
            QuestDef quest = c.quest("e_" + s[0].replace("#", "").replace("minecraft:", ""))
                    .at(1.5 * (i % 5), 1.5 * (i / 5)).after(anchors.welcome()).icon(s[3])
                    .title(s[1], s[2])
                    .task(QuestTask.structure(s[0]).withTitle("Encuentra: " + s[1], "Find: " + s[2]))
                    .carins(i >= 12 ? 120 : 40);
            if (!s[4].isEmpty()) {
                quest.optional();
            }
            found.add(quest);
        }
        c.quest("arqueologo").at(8, 1.5).milestone().after(found.get(0), found.get(2), found.get(3), found.get(4), found.get(12), found.get(13))
                .icon("minecraft:brush")
                .title("Arqueólogo", "Archaeologist")
                .task(QuestTask.checkmark().withTitle("Las grandes estructuras", "The great structures"))
                .carins(400);

        String[][] biomes = {
                {"minecraft:cherry_grove", "Arboleda de cerezos", "Cherry grove", "minecraft:cherry_sapling"},
                {"minecraft:mushroom_fields", "Campo de champiñones", "Mushroom fields", "minecraft:red_mushroom_block"},
                {"minecraft:ice_spikes", "Picos de hielo", "Ice spikes", "minecraft:packed_ice"},
                {"#minecraft:is_badlands", "Badlands", "Badlands", "minecraft:red_sand"},
                {"#minecraft:is_jungle", "Jungla", "Jungle", "minecraft:jungle_sapling"},
                {"minecraft:desert", "Desierto", "Desert", "minecraft:cactus"},
                {"minecraft:mangrove_swamp", "Manglar", "Mangrove swamp", "minecraft:mangrove_propagule"},
                {"#minecraft:is_deep_ocean", "Océano profundo", "Deep ocean", "minecraft:kelp"},
                {"minecraft:lush_caves", "Cuevas frondosas", "Lush caves", "minecraft:moss_block"},
                {"minecraft:dripstone_caves", "Cuevas de espeleotemas", "Dripstone caves", "minecraft:pointed_dripstone"},
                {"minecraft:deep_dark", "Oscuridad profunda", "Deep dark", "minecraft:sculk_shrieker"},
                {"#minecraft:is_savanna", "Sabana", "Savanna", "minecraft:acacia_sapling"},
                {"#minecraft:is_taiga", "Taiga", "Taiga", "minecraft:spruce_sapling"},
                {"minecraft:meadow", "Pradera", "Meadow", "minecraft:cornflower"},
                {"#minecraft:is_mountain", "Montaña", "Mountain", "minecraft:snow_block"}};
        for (int i = 0; i < biomes.length; i++) {
            String[] b = biomes[i];
            c.quest("b_" + b[0].replace("#", "").replace("minecraft:", ""))
                    .at(1.5 * (i % 5), 5 + 1.5 * (i / 5)).after(anchors.welcome()).icon(b[3])
                    .title(b[1], b[2])
                    .task(QuestTask.biome(b[0]).withTitle("Visita: " + b[1], "Visit: " + b[2]))
                    .carins(25);
        }
        QuestDef walk10 = c.quest("camina_10").at(8, 5).after(anchors.welcome()).icon("minecraft:leather_boots")
                .title("10 km a pie", "10 km on foot")
                .task(QuestTask.stat("minecraft:walk_one_cm", 1_000_000).withTitle("Camina 10 km", "Walk 10 km"))
                .carins(60);
        c.quest("camina_100").at(9.5, 5).after(walk10).shape("hexagon").icon("minecraft:diamond_boots")
                .title("100 km a pie", "100 km on foot")
                .task(QuestTask.stat("minecraft:walk_one_cm", 10_000_000).withTitle("Camina 100 km", "Walk 100 km"))
                .carins(300);
    }

}
