package com.chicoestudioso.caricraft.core.quests.content;

import com.chicoestudioso.caricraft.core.quests.ChapterDef;
import com.chicoestudioso.caricraft.core.quests.QuestBook;
import com.chicoestudioso.caricraft.core.quests.QuestDef;
import com.chicoestudioso.caricraft.core.quests.QuestStats;
import com.chicoestudioso.caricraft.core.quests.QuestTask;

/**
 * Grupo «Caritech» (v8): energía, máquinas e Infusor mecánico, y un capítulo de Oritech que solo se escribe si Oritech está
 * instalado (si no, sus objetos saldrían como «objeto que falta» en FTB Quests). Las tareas son de inventario (los objetos se
 * marcan solos y no se gastan) salvo las mecanizaciones, que lee {@link QuestStats}.
 */
final class CaritechChapters {
    private CaritechChapters() {
    }

    static void add(QuestBook book, QuestBook.Group group, Anchors anchors, boolean oritech) {
        QuestDef energy = energy(book, group, anchors);
        QuestDef machines = machines(book, group, energy);
        if (oritech) {
            oritech(book, group, energy, machines);
        }
    }

    private static QuestDef have(ChapterDef c, String key, String item, int count, String es, String en, double x, double y, QuestDef after) {
        return c.quest(key).at(x, y).after(after).icon(item).title(es, en).task(QuestTask.item(item, count));
    }

    private static QuestDef energy(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("energia", group, "caricraft:solar_panel", "Energía", "Energy")
                .subtitle("Genera, guarda y lleva energía con Caritech (compatible con Oritech y Tech Reborn).",
                        "Generate, store and move energy with Caritech (compatible with Oritech and Tech Reborn).");
        QuestDef cable = c.quest("cables").at(0, 0).after(anchors.phone()).shape("diamond").size(1.25).icon("caricraft:cable_copper")
                .title("Primeros cables", "First cables")
                .line("Caritech usa la energía común de Fabric (Team Reborn Energy): sus cables y baterías se conectan con las máquinas de otros mods.",
                        "Caritech uses Fabric's shared energy (Team Reborn Energy): its cables and batteries connect to other mods' machines.")
                .line("Las recetas están en REI/JEI y en la sección Caritech del CariPhone.", "Recipes are in REI/JEI and in the Caritech section of the CariPhone.")
                .task(QuestTask.item("caricraft:cable_copper", 8))
                .item("minecraft:copper_ingot", 16)
                .carins(15);
        QuestDef solar = have(c, "panel_solar", "caricraft:solar_panel", 1, "Panel solar", "Solar panel", 1.5, 0, cable)
                .line("Da energía de día y a cielo abierto.", "Makes energy by day under open sky.")
                .item("minecraft:glass", 8).carins(20);
        QuestDef battery = have(c, "bateria", "caricraft:battery_copper", 1, "Batería de cobre", "Copper battery", 1.5, 1.5, cable)
                .line("Guarda lo que sobra para la noche.", "Stores the surplus for the night.")
                .item("minecraft:redstone", 16).carins(20);
        have(c, "aerogenerador", "caricraft:wind_turbine", 1, "Aerogenerador", "Wind turbine", 3, 0, solar)
                .line("Cuanto más alto, más viento y más energía.", "The higher it is, the more wind and energy.")
                .item("minecraft:iron_ingot", 8).carins(25);
        QuestDef advanced = have(c, "panel_avanzado", "caricraft:solar_panel_advanced", 1, "Panel solar avanzado", "Advanced solar panel",
                4.5, 0, solar).item("minecraft:diamond", 1).carins(40);
        QuestDef ironBattery = have(c, "bateria_hierro", "caricraft:battery_iron", 1, "Batería de hierro", "Iron battery", 3, 1.5, battery)
                .item("minecraft:iron_block", 1).carins(30);
        have(c, "bateria_diamante", "caricraft:battery_diamond", 1, "Batería de diamante", "Diamond battery", 4.5, 1.5, ironBattery)
                .shape("hexagon").item("minecraft:diamond", 2).carins(60);
        QuestDef ironCable = have(c, "cable_hierro", "caricraft:cable_iron", 8, "Cables de hierro", "Iron cables", 0, 3, cable)
                .line("Llevan más energía por segundo que los de cobre.", "They carry more energy per second than copper ones.")
                .carins(15);
        QuestDef goldCable = have(c, "cable_oro", "caricraft:cable_gold", 8, "Cables de oro", "Gold cables", 1.5, 3, ironCable).carins(20);
        have(c, "cable_diamante", "caricraft:cable_diamond", 8, "Cables de diamante", "Diamond cables", 3, 3, goldCable).carins(40);
        QuestDef wrench = have(c, "llave", "caricraft:wrench", 1, "Llave inglesa", "Wrench", 0, 4.5, cable)
                .line("Gira, desmonta y configura las caras de las máquinas y los cables.", "Rotates, dismantles and configures machine and cable faces.")
                .carins(10);
        have(c, "mejora_velocidad", "caricraft:speed_upgrade", 1, "Mejora de velocidad", "Speed upgrade", 1.5, 4.5, wrench).carins(25);
        have(c, "mejora_capacidad", "caricraft:capacity_upgrade", 1, "Mejora de capacidad", "Capacity upgrade", 3, 4.5, wrench).carins(25);
        have(c, "resonador", "caricraft:sculk_resonator", 1, "Resonador de sculk", "Sculk resonator", 6, 0, advanced).optional()
                .line("Genera energía con las vibraciones que hay cerca: pasos, puertas, bloques que se ponen o se rompen.",
                        "Generates energy from nearby vibrations: footsteps, doors, blocks placed or broken.")
                .carins(30);
        have(c, "generador_rancho", "caricraft:ranch_generator", 1, "Generador de rancho", "Ranch generator", 6, 1.5, advanced).optional()
                .line("Cuenta los Pokémon de los ranchos (rediles de Cobblemon) cercanos; los de tipo eléctrico dan el triple.",
                        "Counts the Pokémon in nearby ranches (Cobblemon pastures); Electric types give triple.")
                .carins(30);
        have(c, "molino", "caricraft:village_mill", 1, "Molino de la aldea", "Village mill", 6, 3, advanced).optional()
                .line("Lo mueve el molinero de la aldea mientras trabaja.", "The village miller powers it while working.")
                .carins(30);
        return cable;
    }

    private static QuestDef machines(QuestBook book, QuestBook.Group group, QuestDef energy) {
        ChapterDef c = book.chapter("maquinas", group, "caricraft:minter", "Máquinas", "Machines")
                .subtitle("Máquinas que gastan energía y el Infusor mecánico de la sección Caritech.",
                        "Machines that use energy and the Mechanical Infuser in the Caritech section.");
        QuestDef casing = c.quest("carcasa").at(0, 0).after(energy).shape("diamond").icon("caricraft:machine_casing")
                .title("Carcasa de máquina", "Machine casing")
                .line("La base de todas las máquinas de Caritech, junto con bobinas de cobre y circuitos.",
                        "The base of every Caritech machine, along with copper coils and circuits.")
                .task(QuestTask.item("caricraft:machine_casing"))
                .task(QuestTask.item("caricraft:copper_coil", 2))
                .task(QuestTask.item("caricraft:circuit", 2))
                .item("minecraft:iron_ingot", 16)
                .carins(25);
        have(c, "acunadora", "caricraft:minter", 1, "Acuñadora", "Minter", 1.5, 0, casing)
                .line("Acuña Carins con energía; lo acuñado se recoge de noche (y con luna llena acuña más).",
                        "Mints Carins with energy; what it mints is collected at night (and it mints more under a full moon).")
                .item("minecraft:gold_ingot", 4).carins(40);
        QuestDef ore = have(c, "procesador", "caricraft:ore_processor", 1, "Procesador de menas", "Ore processor", 1.5, 1.5, casing)
                .line("Convierte menas en concentrados, que el Técnico de Caritech compra por Carins o esmeraldas.",
                        "Turns ores into concentrates, which the Caritech Technician buys for Carins or emeralds.")
                .item("minecraft:raw_iron", 16).carins(40);
        have(c, "concentrado", "caricraft:concentrate_iron", 4, "Concentrado de hierro", "Iron concentrate", 3, 1.5, ore).carins(15);
        have(c, "destilador", "caricraft:potion_distiller", 1, "Destilador de pociones", "Potion distiller", 1.5, 3, casing)
                .line("Pociones arrojadizas con energía, cristal, agua y las almas que sueltan los mobs del desafío.",
                        "Splash potions from energy, glass, water and the souls challenge mobs drop.")
                .item("minecraft:glass_bottle", 8).carins(40);
        have(c, "terminal", "caricraft:caritech_terminal", 1, "Terminal Caritech", "Caritech terminal", 3, 0, ore).optional()
                .line("Un aldeano sin oficio que lo encuentra se hace Técnico de Caritech y compra tus concentrados.",
                        "A jobless villager that finds it becomes a Caritech Technician and buys your concentrates.")
                .carins(30);
        QuestDef orb = have(c, "orbe", "caricraft:mechanical_orb", 1, "Orbe mecánico", "Mechanical orb", 0, 6, casing)
                .line("El Infusor mecánico se compra en la sección Caritech del CariPhone y se alimenta con orbes mecánicos.",
                        "The Mechanical Infuser is bought in the CariPhone's Caritech section and runs on mechanical orbs.")
                .carins(20);
        QuestDef mech = c.quest("mecanizar").at(1.5, 6).after(orb).milestone().icon("minecraft:netherite_sword")
                .title("Arma mecanizada", "Mechanized weapon")
                .line("Mecaniza un arma, armadura o herramienta: gana estadísticas que suben con cada infusión.",
                        "Mechanize a weapon, armour or tool: it gains stats that grow with each infusion.")
                .task(QuestTask.stat(QuestStats.id("mech_infusions"), 1).withTitle("Una mecanización", "One mechanization"))
                .item("caricraft:mechanical_orb", 2)
                .carins(40);
        Kit.ladder(c, new Kit.Ladder("mech_infusions", Kit.of(5, 20, 50),
                n -> QuestTask.stat(QuestStats.id("mech_infusions"), (int) n), "{n} mecanizaciones", "{n} mechanizations",
                Kit.scale(30, 1.5, 120), "caricraft:mechanical_orb"), mech, 3, 6, 1.5, 0);
        return casing;
    }

    /** Solo con Oritech instalado. Ids comprobados en el JAR de Oritech 1.2.14. */
    private static void oritech(QuestBook book, QuestBook.Group group, QuestDef energy, QuestDef machines) {
        ChapterDef c = book.chapter("oritech", group, "oritech:pulverizer_block", "Oritech", "Oritech")
                .subtitle("Oritech usa la misma energía que Caritech: sus máquinas y las tuyas se conectan con cables o tuberías.",
                        "Oritech uses the same energy as Caritech: its machines and yours connect with cables or pipes.");
        QuestDef generator = c.quest("generador_basico").at(0, 0).after(energy).shape("diamond").size(1.25)
                .icon("oritech:basic_generator_block")
                .title("Generador básico", "Basic generator")
                .line("Quema combustible para dar energía. Un cable de Caritech o una tubería de energía de Oritech la llevan a cualquier máquina.",
                        "Burns fuel for energy. A Caritech cable or an Oritech energy pipe carries it to any machine.")
                .task(QuestTask.item("oritech:basic_generator_block"))
                .item("minecraft:coal", 16)
                .carins(20);
        QuestDef pipes = have(c, "tuberias", "oritech:energy_pipe", 16, "Tuberías de energía", "Energy pipes", 1.5, 0, generator).carins(10);
        QuestDef pulverizer = have(c, "pulverizador", "oritech:pulverizer_block", 1, "Pulverizador", "Pulverizer", 3, 0, pipes)
                .line("Muele menas en polvos: dos lingotes por mena.", "Grinds ores into dust: two ingots per ore.")
                .carins(25);
        QuestDef furnace = have(c, "horno", "oritech:powered_furnace_block", 1, "Horno eléctrico", "Powered furnace", 4.5, 0, pulverizer).carins(20);
        QuestDef frame = have(c, "marco", "oritech:machine_frame_block", 4, "Marcos de máquina", "Machine frames", 0, 1.5, generator)
                .line("Las máquinas grandes de Oritech se montan sobre marcos.", "Oritech's big machines are built on frames.")
                .carins(15);
        QuestDef assembler = have(c, "ensambladora", "oritech:assembler_block", 1, "Ensambladora", "Assembler", 1.5, 1.5, frame).carins(30);
        QuestDef foundry = have(c, "fundicion", "oritech:foundry_block", 1, "Fundición", "Foundry", 3, 1.5, assembler).carins(30);
        QuestDef steel = have(c, "acero", "oritech:steel_ingot", 8, "Acero", "Steel", 4.5, 1.5, foundry).carins(20);
        QuestDef core = have(c, "nucleo", "oritech:machine_core_1", 1, "Núcleo de máquina primitivo", "Primitive machine core", 0, 3, frame)
                .carins(20);
        QuestDef centrifuge = have(c, "centrifugadora", "oritech:centrifuge_block", 1, "Centrifugadora", "Centrifuge", 1.5, 3, core).carins(35);
        have(c, "bateria_oritech", "oritech:basic_battery", 1, "Batería básica de Oritech", "Oritech basic battery", 3, 3, centrifuge)
                .line("Se carga en el cargador de equipo de Oritech o conectada a tu red de Caritech.",
                        "Charges in Oritech's equipment charger or hooked to your Caritech network.")
                .carins(25);
        c.quest("red_compartida").at(0, 4.5).after(generator, machines).icon("caricraft:battery_copper")
                .title("Una sola red", "One shared grid")
                .line("Conecta un generador de Oritech a una batería de Caritech (o al revés): la energía pasa sin adaptadores.",
                        "Connect an Oritech generator to a Caritech battery (or the other way round): energy flows with no adapters.")
                .task(QuestTask.item("caricraft:battery_copper"))
                .task(QuestTask.item("oritech:basic_generator_block"))
                .item("caricraft:cable_iron", 8)
                .carins(30);
        have(c, "laser", "oritech:laser_arm_block", 1, "Láser endérico", "Enderic laser", 6, 1.5, steel).optional().shape("hexagon").carins(60);
        have(c, "forja_atomica", "oritech:atomic_forge_block", 1, "Forja atómica", "Atomic forge", 6, 0, furnace).optional().carins(60);
        have(c, "jetpack", "oritech:jetpack", 1, "Mochila propulsora", "Jetpack", 4.5, 3, centrifuge).optional().carins(50);
    }
}
