package com.chicoestudioso.caricraft.core.quests.content;

import com.chicoestudioso.caricraft.core.quests.ChapterDef;
import com.chicoestudioso.caricraft.core.quests.QuestBook;
import com.chicoestudioso.caricraft.core.quests.QuestDef;
import com.chicoestudioso.caricraft.core.quests.QuestTask;

/**
 * Capítulo «Guía de Cobbleverse» (grupo Primeros pasos): lo que trae el modpack explicado para quien no lo conoce.
 * Ranchos (pastos, lag, recursos y huevos), dónde consultar los recursos de cada Pokémon, la tabla de tipos en corto,
 * la Liga y el level cap, los mapas de gimnasios, el Mercader, el PC a distancia y las incursiones.
 *
 * <p>Los datos salen de la configuración de COBBLEVERSE 1.8.0 (Cobblemon, PastureLoot, SafePastures, Cobbreeding,
 * Entity Culling, LumyMon, Cobblemon Raid Dens) y de su guía oficial, comprobados en los JAR y archivos del modpack.
 * Ver {@code docs/QUESTS.md}.
 */
final class GuideChapters {
    private GuideChapters() {
    }

    private static QuestTask read() {
        return QuestTask.checkmark().withTitle("Leído", "Read");
    }

    static void add(QuestBook book, QuestBook.Group group, Anchors anchors) {
        ChapterDef c = book.chapter("guia_cobbleverse", group, "cobblemon:pokedex_red", "Guía de Cobbleverse", "Cobbleverse guide")
                .subtitle("Para quien no conoce Cobbleverse: ranchos, recursos, tipos, la Liga y más.",
                        "For newcomers to Cobbleverse: ranches, drops, types, the League and more.");

        QuestDef intro = c.quest("que_es").at(0, 0).after(anchors.welcome()).shape("diamond").size(1.5).icon("cobblemon:pokedex_red")
                .title("¿Qué es Cobbleverse?", "What is Cobbleverse?")
                .line("Cobbleverse es un modpack de &eCobblemon&r: Pokémon de verdad en Minecraft, con gimnasios y Liga, regiones, megaevoluciones, incursiones, crianza y mucho más.",
                        "Cobbleverse is a &eCobblemon&r modpack: real Pokémon in Minecraft, with gyms and a League, regions, mega evolutions, raids, breeding and much more.")
                .line("De serie quita el hambre y casi todos los monstruos (MobsBeGone). En Caricraft, los monstruos vuelven en las &cnoches de desafío&r.",
                        "Out of the box it removes hunger and almost every monster (MobsBeGone). In Caricraft, monsters come back on &cchallenge nights&r.")
                .line("", "")
                .line("Este capítulo explica lo que más vais a usar. Cada misión se completa marcándola como leída.",
                        "This chapter explains what you will use the most. Each quest is completed by ticking it as read.")
                .task(read())
                .carins(20);

        ranches(c, intro);
        types(c, intro);
        world(c, intro);
    }

    // ------------------------------------------------------------------ Ranchos

    private static void ranches(ChapterDef c, QuestDef intro) {
        QuestDef pasture = c.quest("rancho").at(2, -2.5).after(intro).icon("cobblemon:pasture")
                .title("Ranchos: el bloque redil", "Ranches: the pasture block")
                .line("El &eBloque redil&r (pasto) saca Pokémon del PC para que vivan en vuestra base. Clic derecho: eliges quién sale a pastar.",
                        "The &epasture block&r takes Pokémon out of the PC to live in your base. Right-click it to choose who goes out.")
                .line("&7• Hasta &e16&7 Pokémon por pasto.", "&7• Up to &e16&7 Pokémon per pasture.")
                .line("&7• Se alejan hasta &e36&7 bloques del pasto: &lvallad la zona&r&7 o se irán lejos.",
                        "&7• They roam up to &e36&7 blocks away: &lfence the area&r&7 or they will wander off.")
                .line("&7• En el pasto no reciben daño (SafePastures).", "&7• They take no damage while pastured (SafePastures).")
                .line("&7• Hay un límite de densidad: unos &e4 Pokémon pastando por chunk&7 de media alrededor. Si la zona está llena, el pasto no deja meter más: repartid los ranchos.",
                        "&7• There is a density limit: about &e4 pastured Pokémon per chunk&7 on average around it. If the area is full the pasture won't take more: spread your ranches out.")
                .task(QuestTask.item("cobblemon:pasture").withTitle("Ten un bloque redil", "Have a pasture block"))
                .carins(30);

        QuestDef lag = c.quest("rancho_lag").at(4, -3.5).after(pasture).icon("minecraft:stone_bricks")
                .title("¿Por qué tapar el rancho?", "Why wall the ranch in?")
                .line("Cada Pokémon es un modelo 3D animado, y dibujar muchos a la vez hunde los FPS: un rancho lleno a la vista da lag.",
                        "Every Pokémon is an animated 3D model, and drawing many at once tanks your FPS: a full ranch in view causes lag.")
                .line("Cobbleverse trae &eEntity Culling&r: lo que no se ve no se dibuja ni se anima.",
                        "Cobbleverse ships &eEntity Culling&r: what you can't see is neither drawn nor animated.")
                .line("Por eso, &lrodead el rancho con paredes y techo de bloques opacos&r (piedra, ladrillo, madera…): desde fuera no los veis y no dan lag.",
                        "So &lsurround the ranch with walls and a roof of solid blocks&r (stone, bricks, wood…): from outside you can't see them and they cause no lag.")
                .line("&7El cristal, las hojas, las vallas y las verjas dejan ver a través: esos no sirven. Para mirarlos, entrad.",
                        "&7Glass, leaves, fences and gates can be seen through: they don't help. Go inside to look at them.")
                .task(read())
                .carins(20);

        QuestDef loot = c.quest("rancho_recursos").at(4, -1.5).after(pasture).icon("minecraft:hopper")
                .title("Recursos del rancho", "Ranch drops")
                .line("Con &ePastureLoot&r, los Pokémon del pasto sueltan objetos de su tabla de recursos (la misma que al derrotarlos).",
                        "With &ePastureLoot&r, pastured Pokémon drop items from their drop table (the same as when defeated).")
                .line("&7• De media, &e7,5 veces por hora&7 cada uno, mientras alguien esté cerca (chunk cargado).",
                        "&7• On average &e7.5 times per hour&7 each, while someone is nearby (chunk loaded).")
                .line("&7• Con amistad máxima sueltan el &edoble&7.", "&7• At max friendship they drop &etwice&7 as much.")
                .line("&7• No sueltan carne, lana, Pico afilado ni Cola sabrosa.", "&7• They never drop meat, wool, Sharp Beak or Tasty Tail.")
                .line("&7• Si hay &e50 objetos&7 o más tirados en la zona, el pasto deja de soltar.",
                        "&7• With &e50 items&7 or more lying in the area, the pasture stops dropping.")
                .line("Recogedlos con &etolvas&r que lleven a cofres: además, la limpieza del suelo de Caricraft retira lo tirado cada 15 minutos.",
                        "Collect them with &ehoppers&r into chests: Caricraft's ground cleaning also removes dropped items every 15 minutes.")
                .task(QuestTask.item("minecraft:hopper", 4).withTitle("Ten 4 tolvas", "Have 4 hoppers"))
                .carins(30);

        c.quest("rancho_que_suelta").at(6, -1.5).after(loot).icon("cobblenav:pokenav_item_base")
                .title("¿Qué suelta cada Pokémon?", "What does each Pokémon drop?")
                .line("&7• En la &ePokédex&7, la ficha de cada Pokémon tiene el apartado &eRecursos&7: lo que suelta y con qué probabilidad.",
                        "&7• In the &ePokédex&7, each Pokémon's page has a &eDrops&7 section: what it drops and how likely.")
                .line("&7• En la wiki de Cobblemon (wiki.cobblemon.com), en la página de cada Pokémon.",
                        "&7• On the Cobblemon wiki (wiki.cobblemon.com), on each Pokémon's page.")
                .line("&7• El &ePokeNav&7 dice qué aparece cerca: así vais a por el que suelta lo que os falta.",
                        "&7• The &ePokeNav&7 shows what spawns nearby, so you can go for the one that drops what you need.")
                .line("&7• Con REI, &eR&7 sobre un objeto muestra cómo se fabrica y &eU&7 para qué sirve.",
                        "&7• With REI, &eR&7 on an item shows how to craft it and &eU&7 what it is used for.")
                .task(read())
                .carins(20);

        c.quest("rancho_huevos").at(6, -3.5).after(lag).icon("cobbreeding:pokemon_egg")
                .title("Huevos en el rancho", "Eggs at the ranch")
                .line("Con &eCobbreeding&r, dos Pokémon compatibles en el mismo pasto dejan un huevo cada &e7 a 15 minutos&r.",
                        "With &eCobbreeding&r, two compatible Pokémon in the same pasture lay an egg every &e7 to 15 minutes&r.")
                .line("Los huevos se guardan en el propio pasto (3 huecos) y una tolva debajo los saca.",
                        "Eggs are kept in the pasture itself (3 slots) and a hopper below pulls them out.")
                .line("Lleva el huevo encima para que eclosione. El capítulo &eCrianza&r tiene el resto (piedra eterna, lazo destino…).",
                        "Carry the egg to hatch it. The &eBreeding&r chapter has the rest (everstone, destiny knot…).")
                .task(read())
                .carins(20);
    }

    // ------------------------------------------------------------------ Tipos

    private static void types(ChapterDef c, QuestDef intro) {
        QuestDef chart = c.quest("tipos").at(2, 0).after(intro).icon("cobblemon:water_gem")
                .title("La tabla de tipos, en corto", "The type chart, in short")
                .line("Cada Pokémon tiene uno o dos tipos y cada movimiento, uno. Un ataque &asúper eficaz&r hace el doble de daño; uno &cpoco eficaz&r, la mitad; y algunos &8no afectan&r.",
                        "Every Pokémon has one or two types and every move has one. A &asuper effective&r hit does double damage; a &cnot very effective&r one, half; and some have &8no effect&r.")
                .line("Si el movimiento es del mismo tipo que el Pokémon que lo usa, hace un 50 % más.",
                        "If the move shares a type with the Pokémon using it, it does 50% more.")
                .line("", "")
                .line("&6Lo más útil (fuerte contra…)", "&6Most useful (strong against…)")
                .line("&7• &9Agua&7 → Fuego, Tierra y Roca. &cFuego&7 → Planta, Hielo, Bicho y Acero. &aPlanta&7 → Agua, Tierra y Roca.",
                        "&7• &9Water&7 → Fire, Ground and Rock. &cFire&7 → Grass, Ice, Bug and Steel. &aGrass&7 → Water, Ground and Rock.")
                .line("&7• &eEléctrico&7 → Agua y Volador. &6Tierra&7 → Eléctrico, Fuego, Veneno, Roca y Acero. &bHielo&7 → Planta, Tierra, Volador y Dragón.",
                        "&7• &eElectric&7 → Water and Flying. &6Ground&7 → Electric, Fire, Poison, Rock and Steel. &bIce&7 → Grass, Ground, Flying and Dragon.")
                .line("&7• Lucha → Normal, Hielo, Roca, Siniestro y Acero. Psíquico → Lucha y Veneno. Siniestro y Fantasma → Psíquico y Fantasma. Hada → Lucha, Dragón y Siniestro.",
                        "&7• Fighting → Normal, Ice, Rock, Dark and Steel. Psychic → Fighting and Poison. Dark and Ghost → Psychic and Ghost. Fairy → Fighting, Dragon and Dark.")
                .line("", "")
                .line("&6No afecta", "&6No effect")
                .line("&7Normal y Lucha a Fantasma · Fantasma a Normal · Eléctrico a Tierra · Tierra a Volador · Psíquico a Siniestro · Dragón a Hada · Veneno a Acero.",
                        "&7Normal and Fighting on Ghost · Ghost on Normal · Electric on Ground · Ground on Flying · Psychic on Dark · Dragon on Fairy · Poison on Steel.")
                .task(read())
                .carins(25);

        c.quest("tipos_combate").at(4, 0).after(chart).icon("cobblemon:poke_ball")
                .title("Los tipos en combate", "Types in battle")
                .line("No hace falta memorizarlo: en los combates, &eCobblemon Battle Extras&r (de Cobbleverse) marca cada movimiento como «¡Súper Eficaz!», «No Muy Eficaz»… y colorea tu equipo según la ventaja de tipos frente al rival.",
                        "No need to memorise it: in battle, &eCobblemon Battle Extras&r (part of Cobbleverse) labels every move as «Super Effective!», «Not Very Effective»… and colours your team by type matchup against the foe.")
                .line("Llevad un equipo con tipos variados y cambiad de Pokémon cuando el rival os tenga ventaja.",
                        "Bring a team with varied types and switch out when the foe has the advantage.")
                .task(read())
                .carins(20);
    }

    // ------------------------------------------------------------------ Liga y mundo

    private static void world(ChapterDef c, QuestDef intro) {
        QuestDef league = c.quest("liga").at(2, 2.5).after(intro).icon("rctmod:trainer_card")
                .title("La Liga y el level cap", "The League and the level cap")
                .line("Por el mundo hay gimnasios de Kanto, Johto, Hoenn y Sinnoh, con sus líderes, medallas y Liga.",
                        "Gyms from Kanto, Johto, Hoenn and Sinnoh are spread across the world, with their leaders, badges and League.")
                .line("Vuestros Pokémon no ganan experiencia por encima del &elevel cap&r. Cada líder que derrotáis lo sube.",
                        "Your Pokémon gain no experience above the &elevel cap&r. Each leader you defeat raises it.")
                .line("La &eTarjeta de entrenador&r muestra vuestro level cap y el siguiente rival.",
                        "The &eTrainer Card&r shows your level cap and your next opponent.")
                .task(QuestTask.item("rctmod:trainer_card").withTitle("Ten la Tarjeta de entrenador", "Have a Trainer Card"))
                .carins(25);

        c.quest("mapas").at(4, 3.5).after(league).icon("lumymon:kanto_cartography_table")
                .title("Encontrar los gimnasios", "Finding the gyms")
                .line("Los &eGuías Cartógrafos&r (aldeanos de algunas aldeas) venden mapas de los gimnasios.",
                        "&eMap Guides&r (villagers in some villages) sell gym maps.")
                .line("También podéis fabricar la &eMesa de Cartografía&r de una región y ponerla junto a un aldeano para que se haga Guía de esa región.",
                        "You can also craft a region's &eCartography Table&r and place it next to a villager so they become that region's Map Guide.")
                .line("&7Si el gimnasio está en otra dimensión, el Guía tiene que estar en esa dimensión para que el mapa funcione.",
                        "&7If the gym is in another dimension, the Map Guide must be in that dimension for the map to work.")
                .task(QuestTask.item("lumymon:kanto_cartography_table").withTitle("Mesa de Cartografía de Kanto", "Kanto Cartography Table"))
                .carins(40);

        c.quest("mercader").at(4, 1.5).after(league).icon("cobblemon:display_case")
                .title("El Mercader", "The Merchant")
                .line("Al &eMercader&r se le compran objetos especiales y recursos de monstruos (que con MobsBeGone casi no hay) con &eCobbleDollars&r (₽).",
                        "The &eMerchant&r sells special items and monster drops (rare with MobsBeGone) for &eCobbleDollars&r (₽).")
                .line("Para tener uno, poned una &eVitrina&r cerca de un aldeano sin profesión.",
                        "To get one, place a &eDisplay Case&r near a villager with no profession.")
                .line("En Caricraft también conseguís ₽ vendiendo Pokémon en el CobbleCentro, con el cambio de la Tienda Élite o con la papelera si paga en ₽.",
                        "In Caricraft you also get ₽ by selling Pokémon in the CobbleCentro, with the Elite Shop exchange, or from the trash if it pays in ₽.")
                .task(QuestTask.item("cobblemon:display_case").withTitle("Ten una Vitrina", "Have a Display Case"))
                .carins(25);

        c.quest("pc_remoto").at(6, 2.5).after(league).icon("cobblemon:pc")
                .title("Tu PC a distancia", "Your PC anywhere")
                .line("Con la tecla &eP&r abrís vuestro PC desde cualquier sitio (LumyMon). Se cambia en Controles.",
                        "Press &eP&r to open your PC from anywhere (LumyMon). You can change it in Controls.")
                .task(read())
                .carins(15);

        c.quest("incursiones").at(6, 4.5).after(league).icon("minecraft:beacon")
                .title("Incursiones", "Raids")
                .line("Las &eguaridas de incursión&r tienen jefes de 1 a 7 estrellas. Id juntos: el botín se reparte según el daño de cada uno.",
                        "&eRaid dens&r hold bosses from 1 to 7 stars. Go together: loot is shared by each player's damage.")
                .line("Dentro de la incursión no recibís daño. El capítulo &eIncursiones&r tiene metas por estrellas.",
                        "You take no damage inside the raid. The &eRaids&r chapter has goals by star level.")
                .task(read())
                .carins(20);
    }
}
