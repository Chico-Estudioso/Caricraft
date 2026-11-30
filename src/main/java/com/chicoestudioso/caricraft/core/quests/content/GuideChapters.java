package com.chicoestudioso.caricraft.core.quests.content;

import com.chicoestudioso.caricraft.core.quests.ChapterDef;
import com.chicoestudioso.caricraft.core.quests.QuestBook;
import com.chicoestudioso.caricraft.core.quests.QuestDef;
import com.chicoestudioso.caricraft.core.quests.QuestTask;

/**
 * Capítulo «Guía de Cobbleverse» (grupo Iniciación, el primero del libro): lo que trae el modpack explicado para quien
 * no lo conoce. Una fila por tema, cada misión abre la siguiente; la primera está abierta desde el principio.
 * Ranchos (pastos, lag, recursos y huevos), dónde consultar los recursos de cada Pokémon, la tabla de tipos en corto,
 * la Liga y el level cap, los mapas de gimnasios, el Mercader, el PC a distancia y las incursiones. Desde la v6, también
 * cómo capturar bien, las Poké Balls, las formas de evolucionar, la amistad, megas y compañía, los legendarios y los
 * variocolores.
 *
 * <p>Los datos salen de la configuración de COBBLEVERSE 1.8.0 (Cobblemon, PastureLoot, SafePastures, Cobbreeding,
 * Entity Culling, LumyMon, Cobblemon Raid Dens, Mega Showdown, Legendary Monuments) y de su guía oficial, comprobados en
 * los JAR y archivos del modpack (fórmula de captura de Cobblemon, textos de las Poké Balls, recetas y estructuras).
 * Ver {@code docs/QUESTS.md}.
 */
final class GuideChapters {
    private GuideChapters() {
    }

    private static QuestTask read() {
        return QuestTask.checkmark().withTitle("Leído", "Read");
    }

    static void add(QuestBook book, QuestBook.Group group) {
        ChapterDef c = book.chapter("guia_cobbleverse", group, "cobblemon:pokedex_red", "Guía de Cobbleverse", "Cobbleverse guide")
                .subtitle("Para quien no conoce Cobbleverse: ranchos, recursos, tipos, la Liga y más.",
                        "For newcomers to Cobbleverse: ranches, drops, types, the League and more.");

        QuestDef intro = c.quest("que_es").at(0, 0).shape("diamond").size(1.5).icon("cobblemon:pokedex_red")
                .title("¿Qué es Cobbleverse?", "What is Cobbleverse?")
                .line("Cobbleverse es un modpack de &eCobblemon&r: Pokémon de verdad en Minecraft, con gimnasios y Liga, regiones, megaevoluciones, incursiones, crianza y mucho más.",
                        "Cobbleverse is a &eCobblemon&r modpack: real Pokémon in Minecraft, with gyms and a League, regions, mega evolutions, raids, breeding and much more.")
                .line("De serie quita el hambre y casi todos los monstruos (MobsBeGone). En Caricraft, los monstruos vuelven en las &cnoches de desafío&r.",
                        "Out of the box it removes hunger and almost every monster (MobsBeGone). In Caricraft, monsters come back on &cchallenge nights&r.")
                .line("", "")
                .line("Este capítulo explica lo que más vais a usar. Cada fila es un tema: ranchos, tipos, la Liga y el mundo, capturas, evoluciones y megas, legendarios y variocolores.",
                        "This chapter explains what you will use the most. Each row is a topic: ranches, types, the League and the world, catching, evolution and megas, legendaries and shinies.")
                .line("Cada misión se completa marcándola como leída, y se abre la siguiente de su fila.",
                        "Each quest is completed by ticking it as read, which opens the next one in its row.")
                .task(read())
                .carins(20);

        ranches(c, intro);
        types(c, intro);
        world(c, intro);
        trainer(c, intro);
    }

    // ------------------------------------------------------------------ Ranchos

    private static void ranches(ChapterDef c, QuestDef intro) {
        QuestDef pasture = c.quest("rancho").at(0, 1.75).after(intro).icon("cobblemon:pasture")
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

        QuestDef lag = c.quest("rancho_lag").at(1.5, 1.75).after(pasture).icon("minecraft:stone_bricks")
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

        QuestDef loot = c.quest("rancho_recursos").at(3, 1.75).after(lag).icon("minecraft:hopper")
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

        QuestDef drops = c.quest("rancho_que_suelta").at(4.5, 1.75).after(loot).icon("cobblenav:pokenav_item_base")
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

        c.quest("rancho_huevos").at(6, 1.75).after(drops).icon("cobbreeding:pokemon_egg")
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
        QuestDef chart = c.quest("tipos").at(0, 3.25).after(intro).hideDependencyLines().icon("cobblemon:water_gem")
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

        c.quest("tipos_combate").at(1.5, 3.25).after(chart).icon("cobblemon:poke_ball")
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
        QuestDef league = c.quest("liga").at(0, 4.75).after(intro).hideDependencyLines().icon("rctmod:trainer_card")
                .title("La Liga y el level cap", "The League and the level cap")
                .line("Por el mundo hay gimnasios de Kanto, Johto, Hoenn y Sinnoh, con sus líderes, medallas y Liga.",
                        "Gyms from Kanto, Johto, Hoenn and Sinnoh are spread across the world, with their leaders, badges and League.")
                .line("Vuestros Pokémon no ganan experiencia por encima del &elevel cap&r. Cada líder que derrotáis lo sube.",
                        "Your Pokémon gain no experience above the &elevel cap&r. Each leader you defeat raises it.")
                .line("La &eTarjeta de entrenador&r muestra vuestro level cap y el siguiente rival.",
                        "The &eTrainer Card&r shows your level cap and your next opponent.")
                .task(QuestTask.item("rctmod:trainer_card").withTitle("Ten la Tarjeta de entrenador", "Have a Trainer Card"))
                .carins(25);

        QuestDef maps = c.quest("mapas").at(1.5, 4.75).after(league).icon("lumymon:kanto_cartography_table")
                .title("Encontrar los gimnasios", "Finding the gyms")
                .line("Los &eGuías Cartógrafos&r (aldeanos de algunas aldeas) venden mapas de los gimnasios.",
                        "&eMap Guides&r (villagers in some villages) sell gym maps.")
                .line("También podéis fabricar la &eMesa de Cartografía&r de una región y ponerla junto a un aldeano para que se haga Guía de esa región.",
                        "You can also craft a region's &eCartography Table&r and place it next to a villager so they become that region's Map Guide.")
                .line("&7Si el gimnasio está en otra dimensión, el Guía tiene que estar en esa dimensión para que el mapa funcione.",
                        "&7If the gym is in another dimension, the Map Guide must be in that dimension for the map to work.")
                .task(QuestTask.item("lumymon:kanto_cartography_table").withTitle("Mesa de Cartografía de Kanto", "Kanto Cartography Table"))
                .carins(40);

        QuestDef merchant = c.quest("mercader").at(3, 4.75).after(maps).icon("cobblemon:display_case")
                .title("El Mercader", "The Merchant")
                .line("Al &eMercader&r se le compran objetos especiales y recursos de monstruos (que con MobsBeGone casi no hay) con &eCobbleDollars&r (₽).",
                        "The &eMerchant&r sells special items and monster drops (rare with MobsBeGone) for &eCobbleDollars&r (₽).")
                .line("Para tener uno, poned una &eVitrina&r cerca de un aldeano sin profesión.",
                        "To get one, place a &eDisplay Case&r near a villager with no profession.")
                .line("En Caricraft también conseguís ₽ vendiendo Pokémon en el CobbleCentro, con el cambio de la Tienda Élite o con la papelera si paga en ₽.",
                        "In Caricraft you also get ₽ by selling Pokémon in the CobbleCentro, with the Elite Shop exchange, or from the trash if it pays in ₽.")
                .task(QuestTask.item("cobblemon:display_case").withTitle("Ten una Vitrina", "Have a Display Case"))
                .carins(25);

        QuestDef pc = c.quest("pc_remoto").at(4.5, 4.75).after(merchant).icon("cobblemon:pc")
                .title("Tu PC a distancia", "Your PC anywhere")
                .line("Con la tecla &eP&r abrís vuestro PC desde cualquier sitio (LumyMon). Se cambia en Controles.",
                        "Press &eP&r to open your PC from anywhere (LumyMon). You can change it in Controls.")
                .task(read())
                .carins(15);

        c.quest("incursiones").at(6, 4.75).after(pc).icon("minecraft:beacon")
                .title("Incursiones", "Raids")
                .line("Las &eguaridas de incursión&r tienen jefes de 1 a 7 estrellas. Id juntos: el botín se reparte según el daño de cada uno.",
                        "&eRaid dens&r hold bosses from 1 to 7 stars. Go together: loot is shared by each player's damage.")
                .line("Dentro de la incursión no recibís daño. El capítulo &eIncursiones&r tiene metas por estrellas.",
                        "You take no damage inside the raid. The &eRaids&r chapter has goals by star level.")
                .task(read())
                .carins(20);
    }

    // ------------------------------------------------------------------ Entrenador: capturas, evoluciones y más

    private static void trainer(ChapterDef c, QuestDef intro) {
        QuestDef capture = c.quest("capturar").at(0, 6.25).after(intro).hideDependencyLines().icon("cobblemon:great_ball")
                .title("Capturar bien", "Catching well")
                .line("Cuanto más débil esté, más fácil. Lo que dice la fórmula de Cobblemon:",
                        "The weaker it is, the easier. What Cobblemon's formula says:")
                .line("&7• &eVida baja&7: con muy poca vida, hasta &e×3&7 más fácil que con la vida llena.",
                        "&7• &eLow HP&7: at very low HP, up to &e×3&7 easier than at full HP.")
                .line("&7• &eDormido o congelado&7: ×2,5. &eParalizado, quemado o envenenado&7: ×1,5.",
                        "&7• &eAsleep or frozen&7: ×2.5. &eParalysed, burned or poisoned&7: ×1.5.")
                .line("&7• &eEn combate&7: lanzar la Poké Ball sin combatir da la &cmitad&7 de probabilidad.",
                        "&7• &eIn battle&7: throwing a ball without battling gives &chalf&7 the chance.")
                .line("&7• Los Pokémon de &enivel bajo&7 (menos de 13) son más fáciles de capturar.",
                        "&7• &eLow-level&7 Pokémon (below 13) are easier to catch.")
                .line("Lo ideal: combatid, bajadle la vida sin debilitarlo (Falso Tortazo es perfecto), dormidlo o paralizadlo y lanzad.",
                        "Ideal: battle, bring its HP down without fainting it (False Swipe is perfect), put it to sleep or paralyse it, then throw.")
                .task(read())
                .carins(20);

        c.quest("poke_balls").at(1.5, 6.25).after(capture).icon("cobblemon:quick_ball")
                .title("¿Qué Poké Ball uso?", "Which Poké Ball?")
                .line("&7• &eSuper Ball&7 ×1,5 y &eUltra Ball&7 ×2, siempre.", "&7• &eGreat Ball&7 ×1.5 and &eUltra Ball&7 ×2, always.")
                .line("&7• &eVeloz Ball&7 ×5 en el primer turno. &eTurno Ball&7 hasta ×4 tras 10 turnos.",
                        "&7• &eQuick Ball&7 ×5 on the first turn. &eTimer Ball&7 up to ×4 after 10 turns.")
                .line("&7• &eOcaso Ball&7 ×3 a ×3,5 con poca luz (de noche, en cuevas). &eEnsueño Ball&7 ×4 si está dormido.",
                        "&7• &eDusk Ball&7 ×3 to ×3.5 in low light (at night, in caves). &eDream Ball&7 ×4 if it is asleep.")
                .line("&7• &eMalla Ball&7 ×3 a Agua y Bicho. &eBuceo Ball&7 ×3,5 bajo el agua. &eCebo Ball&7 ×4 a los pescados.",
                        "&7• &eNet Ball&7 ×3 on Water and Bug. &eDive Ball&7 ×3.5 underwater. &eLure Ball&7 ×4 on fished ones.")
                .line("&7• &eNivel Ball&7 hasta ×4 si tu Pokémon tiene más nivel. &eNido Ball&7 hasta ×4 por debajo de nivel 30. &eAcopio Ball&7 ×3,5 a especies ya capturadas.",
                        "&7• &eLevel Ball&7 up to ×4 if your Pokémon is higher level. &eNest Ball&7 up to ×4 below level 30. &eRepeat Ball&7 ×3.5 on species already caught.")
                .line("&7• &eLujo Ball&7: gana amistad el doble de rápido. &eAmigo Ball&7: empieza con 150 de amistad.",
                        "&7• &eLuxury Ball&7: gains friendship twice as fast. &eFriend Ball&7: starts at 150 friendship.")
                .line("&7• &eMaster Ball&7 y &eOrigen Ball antigua&7: captura garantizada. Guardadlas para los legendarios.",
                        "&7• &eMaster Ball&7 and &eAncient Origin Ball&7: guaranteed catch. Save them for legendaries.")
                .line("&8Pasa el ratón por encima de cada Poké Ball: su descripción dice su efecto.",
                        "&8Hover over each Poké Ball: its tooltip says what it does.")
                .task(read())
                .carins(20);

        QuestDef evolve = c.quest("evolucionar").at(0, 7.75).after(intro).hideDependencyLines().icon("cobblemon:fire_stone")
                .title("Formas de evolucionar", "Ways to evolve")
                .line("&7• &eSubiendo de nivel&7. A veces con condiciones: de día o de noche, conociendo un movimiento de cierto tipo o en ciertos biomas (las formas regionales).",
                        "&7• &eLevelling up&7. Sometimes with conditions: day or night, knowing a move of some type or in certain biomes (regional forms).")
                .line("&7• &eCon una piedra&7: sacad al Pokémon y usad la piedra sobre él (clic derecho).",
                        "&7• &eWith a stone&7: send the Pokémon out and use the stone on it (right-click).")
                .line("&7• &ePor intercambio&7 (Kadabra, Machoke, Haunter…): intercambiadlo entre vosotros con la opción &eIntercambio&7 de Cobblemon y devolvéoslo después.",
                        "&7• &eBy trade&7 (Kadabra, Machoke, Haunter…): trade it between you with Cobblemon's &eTrade&7 option, then trade it back.")
                .line("&7• &ePor amistad&7 (Golbat, Pichu, Eevee en Espeon o Umbreon…): suben de nivel con &e160&7 de amistad o más.",
                        "&7• &eBy friendship&7 (Golbat, Pichu, Eevee into Espeon or Umbreon…): they level up with &e160&7 friendship or more.")
                .line("Cuando puede evolucionar, avisa («¡… parece listo para evolucionar!»): aceptadlo con el botón &eEvolucionar&r en su ficha. Con una &ePiedra eterna&r equipada no evoluciona.",
                        "When it can evolve you get a notice («… seems ready to evolve!»): accept it with the &eEvolve&r button on its summary. Holding an &eEverstone&r stops it from evolving.")
                .task(read())
                .carins(20);

        QuestDef friendship = c.quest("amistad").at(1.5, 7.75).after(evolve).icon("cobblemon:soothe_bell")
                .title("Subir la amistad", "Raising friendship")
                .line("&7• Sube al ganar experiencia y subir de nivel.", "&7• It goes up when gaining experience and levelling up.")
                .line("&7• Llevarlo &efuera de la Poké Ball&7 (o en el hombro) la sube poco a poco hasta 160: justo lo que piden las evoluciones por amistad.",
                        "&7• Keeping it &eoutside its Poké Ball&7 (or on your shoulder) slowly raises it up to 160: exactly what friendship evolutions need.")
                .line("&7• El &eCascabel alivio&7 equipado hace que gane más. La &eLujo Ball&7 la dobla y la &eAmigo Ball&7 empieza en 150.",
                        "&7• A held &eSoothe Bell&7 makes it gain more. The &eLuxury Ball&7 doubles it and the &eFriend Ball&7 starts at 150.")
                .line("&7• Algunas bayas la suben (y bajan sus estadísticas de esfuerzo).", "&7• Some berries raise it (and lower its effort values).")
                .line("&8En la ficha del Pokémon se ve cuánta tiene.", "&8You can see it on the Pokémon's summary.")
                .task(read())
                .carins(20);

        QuestDef megas = c.quest("megas").at(3, 7.75).after(friendship).icon("mega_showdown:mega_bracelet")
                .title("Megaevolución", "Mega Evolution")
                .line("Con &eMega Showdown&r, Cobbleverse trae megas, movimientos Z, Dinamax y Teracristal. Para megaevolucionar hacen falta dos cosas:",
                        "With &eMega Showdown&r, Cobbleverse has megas, Z-Moves, Dynamax and Terastal. To Mega Evolve you need two things:")
                .line("&7• La &eMegapulsera&7: Piedra activadora (de la mena que hay en los &eMega Meteoritos&7 caídos por el mundo) + diamante, hierro y bonguris blancos.",
                        "&7• The &eMega Bracelet&7: a Keystone (from the ore inside the &eMega Meteorites&7 around the world) + diamond, iron and white apricorns.")
                .line("&7• La &emegapiedra de ese Pokémon&7, equipada: se fabrica con una Megapiedra (de los Cristales de Megapiedra, en otros restos de meteorito) y objetos de su tipo. Ej.: Charizardita X = Megapiedra + Colmillo dragón + hierro + diamante.",
                        "&7• That Pokémon's &eMega Stone&7, held: crafted from a raw Mega Stone (from Mega Stone Crystals, at other meteorite sites) and items of its type. E.g. Charizardite X = Mega Stone + Dragon Fang + iron + diamond.")
                .line("Con las dos, puede megaevolucionar en combate. Fuera de combate también, si su amistad es alta (200).",
                        "With both, it can Mega Evolve in battle. Outside battle too, if its friendship is high (200).")
                .line("&8REI muestra la receta de cada megapiedra (R sobre ella).", "&8REI shows each Mega Stone's recipe (R on it).")
                .task(read())
                .carins(25);

        QuestDef zmoves = c.quest("movimientos_z").at(4.5, 7.75).after(megas).icon("mega_showdown:z_ring")
                .title("Movimientos Z", "Z-Moves")
                .line("&7• &ePulsera Z&7: Piedra Brillante (en los yacimientos arqueológicos del desierto) + hierro y bonguris blancos.",
                        "&7• &eZ-Ring&7: a Sparkling Stone (in desert archaeological sites) + iron and white apricorns.")
                .line("&7• &eCristal Z&7 de un tipo: Cristal Z en blanco (en los observatorios de la jungla) + 4 gemas de ese tipo. Ej.: Pirostal Z = 4 Gemas fuego.",
                        "&7• A type's &eZ-Crystal&7: a Blank Z-Crystal (in jungle observatories) + 4 gems of that type. E.g. Firium Z = 4 Fire Gems.")
                .line("El Pokémon que lleva el cristal convierte sus movimientos de ese tipo en movimientos Z.",
                        "The Pokémon holding the crystal turns its moves of that type into Z-Moves.")
                .task(read())
                .carins(20);

        QuestDef dynamax = c.quest("dinamax").at(6, 7.75).after(zmoves).icon("mega_showdown:dynamax_band")
                .title("Dinamax", "Dynamax")
                .line("&7• &eBanda Dinamax&7: Estrella Deseo (de sus cristales, en biomas tenebrosos como el bosque oscuro) + hierro y bonguris rosas y azules.",
                        "&7• &eDynamax Band&7: a Wishing Star (from its crystals, in spooky biomes like the dark forest) + iron and pink and blue apricorns.")
                .line("&7• Solo funciona a menos de &e32 bloques&7 de un &eNido Dinamax&7: Estrella Deseo + Maxiseta + redstone + piedra.",
                        "&7• It only works within &e32 blocks&7 of a &ePower Spot&7: Wishing Star + Max Mushroom + redstone + stone.")
                .line("&7• Con &eMaxisopa&7 (de Maxisetas), algunos Pokémon pueden Gigamaxizarse.",
                        "&7• With &eMax Soup&7 (from Max Mushrooms), some Pokémon can Gigantamax.")
                .task(read())
                .carins(20);

        c.quest("teracristal").at(7.5, 7.75).after(dynamax).icon("mega_showdown:tera_orb")
                .title("Teracristalización", "Terastallization")
                .line("&7• &eOrbe Teracristal&7: diamante, fragmentos de amatista, perla de Ender, polvo de piedra luminosa y polvo de blaze.",
                        "&7• &eTera Orb&7: diamond, amethyst shards, ender pearl, glowstone dust and blaze powder.")
                .line("&7• En combate cambia el tipo del Pokémon a su teratipo y potencia sus movimientos de ese tipo.",
                        "&7• In battle it changes the Pokémon's type to its Tera Type and boosts its moves of that type.")
                .line("&7• Para cambiar el teratipo hacen falta &e50 Teralitos&7 del tipo nuevo.",
                        "&7• Changing the Tera Type takes &e50 Tera Shards&7 of the new type.")
                .task(read())
                .carins(20);

        QuestDef legends = c.quest("legendarios").at(0, 9.25).after(intro).hideDependencyLines().icon("lumymon:poke_radar")
                .title("Cómo se consiguen los legendarios", "How to get legendaries")
                .line("Cada legendario tiene su &eestructura&r (torre, templo, isla…) y aparece allí. Para encontrarla:",
                        "Each legendary has its own &estructure&r (tower, temple, island…) and appears there. To find it:")
                .line("&7• Fabricad un &ePokéradar&7: Chip Localizador + hierro + redstone. El chip sale en los tesoros de bastiones y ciudades del End, en las bóvedas ominosas de las cámaras de desafío y de los Ingenieros del Team Galaxia.",
                        "&7• Craft a &ePoké Radar&7: Locator Chip + iron + redstone. The chip is found in bastion and End city treasure, in trial chambers' ominous vaults and from Team Galactic Engineers.")
                .line("&7• Con el Pokéradar y objetos de su tipo se fabrica el &eradar de cada legendario&7 (Articuno, Lugia, Ho-Oh, los Regis, Kyogre, Groudon, Rayquaza…), que localiza su estructura.",
                        "&7• The Poké Radar plus items of its type makes each &elegendary's radar&7 (Articuno, Lugia, Ho-Oh, the Regis, Kyogre, Groudon, Rayquaza…), which locates its structure.")
                .line("&7• Salen a nivel alto: de 40-50 (los Regis) a 70-80 (Mega-Rayquaza). Subid antes el level cap.",
                        "&7• They are high level: from 40-50 (the Regis) to 70-80 (Mega Rayquaza). Raise your level cap first.")
                .line("&7• La primera vez que cada uno entra en el End aparece un &eRayquaza variocolor de nivel 100&7 en el centro.",
                        "&7• The first time each of you enters the End, a &elevel 100 shiny Rayquaza&7 appears in the centre.")
                .line("Para capturarlos: dormidlos o paralizadlos y usad Turno, Ocaso o Ensueño Ball; o una Master Ball.",
                        "To catch them: put them to sleep or paralyse them and use Timer, Dusk or Dream Balls; or a Master Ball.")
                .task(read())
                .carins(30);

        c.quest("variocolores").at(1.5, 9.25).after(legends).icon("cobblemon:shiny_stone")
                .title("Buscar variocolores", "Shiny hunting")
                .line("&7• En Cobbleverse, &e1 de cada 2.048&7 Pokémon que aparecen es variocolor. Sueltan partículas que se ven desde 48 bloques.",
                        "&7• In Cobbleverse, &e1 in 2,048&7 spawned Pokémon is shiny. They give off particles visible from 48 blocks.")
                .line("&7• Caricraft os avisa a los dos de los variocolores cercanos con una &ebrújula&7 en la barra de acción (más alcance con el Radar variocolor del CobbleCentro).",
                        "&7• Caricraft warns both of you about nearby shinies with a &ecompass&7 on the action bar (longer range with the CobbleCentro's Shiny Radar).")
                .line("&7• &eHuevos&7 (Cobbreeding): siempre ×8 (1 de cada 256). ×2 más si los padres tienen &edistinto entrenador original&7 (uno capturado por cada uno del dúo) y ×2 por cada padre variocolor. Se multiplican: hasta 1 de cada 32.",
                        "&7• &eEggs&7 (Cobbreeding): always ×8 (1 in 256). ×2 more if the parents have &edifferent original trainers&7 (one caught by each of you) and ×2 per shiny parent. They multiply: up to 1 in 32.")
                .line("&7• &eFósiles&7 revividos: 1 de cada 96 sale variocolor.", "&7• Revived &efossils&7: 1 in 96 comes out shiny.")
                .line("&7• Los Pokémon que atrae la miel untada en los troncos: 1 de cada 1.536.",
                        "&7• Pokémon drawn by honey slathered on trunks: 1 in 1,536.")
                .task(read())
                .carins(30);
    }
}
