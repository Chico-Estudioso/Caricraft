package com.chicoestudioso.caricraft.core.quests.content;

import com.chicoestudioso.caricraft.core.quests.ChapterDef;
import com.chicoestudioso.caricraft.core.quests.PokeGoal;
import com.chicoestudioso.caricraft.core.quests.QuestBook;
import com.chicoestudioso.caricraft.core.quests.QuestDef;
import com.chicoestudioso.caricraft.core.quests.QuestReward;
import com.chicoestudioso.caricraft.core.quests.QuestStats;
import com.chicoestudioso.caricraft.core.quests.QuestTask;

/** Grupo «Primeros pasos»: la bienvenida al libro, al CariPhone, al dúo y a Cobblemon. */
final class StartChapters {
    private StartChapters() {
    }

    static Anchors add(QuestBook book, QuestBook.Group group) {
        ChapterDef c = book.chapter("bienvenida", group, "caricraft:cariphone", "¡Bienvenidos!", "Welcome!")
                .subtitle("Primeros pasos con el CariPhone, el dúo y Cobblemon.", "First steps with the CariPhone, the duo and Cobblemon.");

        QuestDef welcome = c.quest("hola").at(0, 0).milestone().icon("minecraft:writable_book")
                .title("¡Bienvenidos a Caricraft!", "Welcome to Caricraft!")
                .subtitle("Lee esto primero", "Read this first")
                .line("Este libro tiene cientos de misiones para jugar en dúo en Cobbleverse.",
                        "This book has hundreds of quests to play as a duo in Cobbleverse.")
                .line("", "")
                .line("Los capítulos de &eCobbleverse&r siguen la Liga, la Pokédex, los tipos, las megas, las incursiones…",
                        "The &eCobbleverse&r chapters follow the League, the Pokédex, types, megas, raids…")
                .line("Los de &eCaricraft&r siguen el CariPhone, la vida en dúo, el Desafío Dúo y la rutina diaria.",
                        "The &eCaricraft&r chapters follow the CariPhone, duo life, the Duo Challenge and the daily routine.")
                .line("", "")
                .line("Muchas recompensas son &6Carins&r: van al monedero del dúo y se cobran &luna sola vez por dúo&r, aunque las completéis los dos.",
                        "Many rewards are &6Carins&r: they go to the duo wallet and are paid &lonce per duo&r, even if both of you complete them.")
                .task(QuestTask.checkmark().withTitle("Entendido", "Got it"))
                .carins(25).item("cobblemon:poke_ball", 5);

        QuestDef phone = c.quest("cariphone").at(2, -1.5).after(welcome)
                .title("Tu CariPhone", "Your CariPhone")
                .line("Tu CariPhone es personal: vuelve contigo al morir y nadie más puede usarlo.",
                        "Your CariPhone is personal: it comes back when you die and nobody else can use it.")
                .line("Ábrelo con clic derecho para ver misiones, monedero, tienda de apps y mucho más.",
                        "Right-click to open it: missions, wallet, app shop and much more.")
                .task(QuestTask.item("caricraft:cariphone"))
                .carins(25);

        QuestDef duo = c.quest("duo").at(2, 1.5).after(welcome).icon("minecraft:cake")
                .title("Formad el dúo", "Team up as a duo")
                .line("Invita a tu compañero desde la app Dúo del CariPhone o con &e/caricraft duo invite <nombre>&r.",
                        "Invite your partner from the Duo app or with &e/caricraft duo invite <name>&r.")
                .line("Compartiréis monedero, apps, misiones, crónicas y estadísticas.",
                        "You will share wallet, apps, missions, chronicles and stats.")
                .task(QuestTask.stat(QuestStats.id("duo_linked"), 1).withTitle("Dúo vinculado", "Duo linked"))
                .carins(150);

        c.quest("equipo_ftb").at(4, 3).after(duo).optional().icon("minecraft:book")
                .title("Un libro para los dos", "One book for both")
                .line("FTB Quests guarda el progreso por equipos. Si queréis completar el libro juntos, cread un grupo:",
                        "FTB Quests tracks progress per team. To complete the book together, create a party:")
                .line("&e/ftbteams party create&r y luego &e/ftbteams party invite <nombre>&r.",
                        "&e/ftbteams party create&r and then &e/ftbteams party invite <name>&r.")
                .line("Si vais por separado también vale: los Carins se cobran igual una sola vez por dúo.",
                        "Playing separately works too: Carins are still paid once per duo.")
                .task(QuestTask.checkmark().withTitle("Hecho (o preferimos ir por separado)", "Done (or we prefer separate books)"))
                .carins(25);

        QuestDef mission = c.quest("primera_mision").at(4, -1.5).after(phone).icon("minecraft:writable_book")
                .title("Primera misión del CariPhone", "First CariPhone mission")
                .line("La app Misiones tiene objetivos diarios, semanales y de historia. Reclama una.",
                        "The Missions app has daily, weekly and story goals. Claim one.")
                .task(QuestTask.stat(QuestStats.id("missions_claimed"), 1).withTitle("Reclama una misión", "Claim a mission"))
                .carins(30);

        QuestDef savings = c.quest("ahorro").at(6, -1.5).after(mission).icon("minecraft:gold_ingot")
                .title("Los primeros Carins", "Your first Carins")
                .line("Junta 100 Carins en el monedero del dúo.", "Gather 100 Carins in the duo wallet.")
                .task(QuestTask.stat(QuestStats.id("carins"), 100).withTitle("100 Carins en el monedero", "100 Carins in the wallet"))
                .carins(25);

        QuestDef app = c.quest("primera_app").at(8, -1.5).after(savings).icon("minecraft:emerald")
                .title("Tu primera app", "Your first app")
                .line("Compra una app en la tienda del CariPhone: Crónicas, CariLens, TP Dúo, CariCamp, CariBox, Hucha…",
                        "Buy an app in the CariPhone shop: Chronicles, CariLens, Duo TP, CariCamp, CariBox, Piggy Bank…")
                .task(QuestTask.stat(QuestStats.id("apps_owned"), 1).withTitle("Una app comprada", "One app bought"))
                .carins(50);

        QuestDef starter = c.quest("inicial").at(0, 3).after(welcome).icon("cobblemon:poke_ball")
                .title("Tu primer compañero", "Your first partner")
                .line("Elige tu Pokémon inicial (tecla del menú de Cobblemon) o captura tu primer Pokémon.",
                        "Choose your starter (Cobblemon menu key) or catch your first Pokémon.")
                .task(PokeGoal.dexCaught(1).task().withTitle("Un Pokémon en la Pokédex", "One Pokémon in the Pokédex"))
                .carins(25).item("cobblemon:poke_ball", 5);

        QuestDef firstCatch = c.quest("primera_captura").at(2, 4.5).after(starter).icon("cobblemon:poke_ball")
                .title("¡Atrapado!", "Gotcha!")
                .line("Debilita un Pokémon salvaje y lánzale una Poké Ball.", "Weaken a wild Pokémon and throw a Poké Ball.")
                .task(PokeGoal.catching(1))
                .carins(25).item("cobblemon:great_ball", 3);

        QuestDef healer = c.quest("curacion").at(4, 4.5).after(firstCatch)
                .title("Centro Pokémon en casa", "A Pokémon Center at home")
                .line("Fabrica una máquina de curación para tu base.", "Craft a healing machine for your base.")
                .task(QuestTask.item("cobblemon:healing_machine"))
                .carins(40);

        QuestDef pc = c.quest("pc").at(6, 4.5).after(healer)
                .title("El PC", "The PC")
                .line("Fabrica un PC para guardar los Pokémon que no lleves encima.", "Craft a PC to store the Pokémon you don't carry.")
                .task(QuestTask.item("cobblemon:pc"))
                .carins(40);

        c.quest("pokenav").at(8, 4.5).after(pc).optional()
                .title("PokeNav", "PokeNav")
                .line("El PokeNav ayuda a encontrar Pokémon cercanos.", "The PokeNav helps you find nearby Pokémon.")
                .task(QuestTask.item("cobblenav:pokenav_item"))
                .carins(40);

        c.quest("bolas").at(4, 6).after(firstCatch)
                .title("Bolsillos llenos", "Full pockets")
                .line("Lleva 16 Poké Balls encima. Se fabrican con bonguris.", "Carry 16 Poké Balls. They are crafted from apricorns.")
                .task(QuestTask.item("cobblemon:poke_ball", 16))
                .carins(30);

        c.quest("mapa").at(10, 1.5).after(app, pc).milestone().icon("minecraft:map")
                .title("¿Y ahora qué?", "What now?")
                .line("Ya conocéis lo básico. Seguid por la Liga Kanto, la Pokédex o el Desafío Dúo: ¡el libro es vuestro!",
                        "You know the basics. Continue with the Kanto League, the Pokédex or the Duo Challenge: the book is yours!")
                .task(QuestTask.checkmark().withTitle("¡Vamos!", "Let's go!"))
                .carins(100).reward(QuestReward.item("cobblemon:exp_candy_s", 3));

        return new Anchors(welcome, firstCatch, duo, phone);
    }
}
