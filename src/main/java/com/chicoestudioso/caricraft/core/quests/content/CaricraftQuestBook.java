package com.chicoestudioso.caricraft.core.quests.content;

import com.chicoestudioso.caricraft.core.quests.QuestBook;
import com.chicoestudioso.caricraft.core.quests.QuestText;

/**
 * El libro de misiones de Caricraft para FTB Quests + Cobblemon Quests: capítulos de Cobbleverse
 * (Liga, Pokémon y mecánicas de sus mods) y capítulos propios de Caricraft.
 *
 * <p>Sube {@link #VERSION} cada vez que cambie el contenido: así el servidor actualiza solo los libros
 * instalados que nadie ha editado. Las claves de las misiones no deben cambiar (de ellas salen los ids
 * y, por tanto, el progreso guardado de los jugadores).
 */
public final class CaricraftQuestBook {
    public static final int VERSION = 9;

    private CaricraftQuestBook() {
    }

    /** El libro sin los capítulos de mods opcionales (Oritech). */
    public static QuestBook build() {
        return build(false);
    }

    /**
     * @param oritech si Oritech está instalado: añade su capítulo al grupo Caritech (sin él, sus objetos saldrían como
     *                «objeto que falta» en FTB Quests)
     */
    public static QuestBook build(boolean oritech) {
        QuestBook book = new QuestBook(QuestText.of("Misiones de Caricraft", "Caricraft Quests"), VERSION);
        QuestBook.Group initiation = book.group("iniciacion", "Iniciación", "Initiation");
        QuestBook.Group start = book.group("inicio", "Primeros pasos", "First steps");
        QuestBook.Group league = book.group("liga", "Cobbleverse · Liga Pokémon", "Cobbleverse · Pokémon League");
        QuestBook.Group collector = book.group("coleccion", "Cobbleverse · Coleccionista", "Cobbleverse · Collector");
        QuestBook.Group battle = book.group("combate", "Cobbleverse · Combate y evolución", "Cobbleverse · Battle & evolution");
        QuestBook.Group life = book.group("vida_pokemon", "Cobbleverse · Vida Pokémon", "Cobbleverse · Pokémon life");
        QuestBook.Group challenge = book.group("desafio", "Desafío Dúo", "Duo Challenge");
        QuestBook.Group phone = book.group("cariphone", "Caricraft · CariPhone", "Caricraft · CariPhone");
        QuestBook.Group duo = book.group("duo", "Caricraft · Vida en dúo", "Caricraft · Duo life");
        QuestBook.Group centro = book.group("cobblecentro", "Caricraft · CobbleCentro", "Caricraft · CobbleCentro");
        QuestBook.Group company = book.group("compania", "Caricraft · Compañía y aldea", "Caricraft · Company & village");
        QuestBook.Group caritech = book.group("caritech", "Caritech", "Caritech");
        QuestBook.Group adventure = book.group("aventura", "Aventura", "Adventure");
        QuestBook.Group world = book.group("mundo", "Vida en el mundo", "Life in the world");
        QuestBook.Group home = book.group("hogar", "Hogar y utilidades", "Home & utilities");

        GuideChapters.add(book, initiation);
        Anchors anchors = StartChapters.add(book, start);
        LeagueChapters.add(book, league, anchors);
        PokemonChapters.addCollection(book, collector, anchors);
        CollectorChapters.add(book, collector, anchors);
        PokemonChapters.addBattle(book, battle, anchors);
        PokemonExtraChapters.addBattle(book, battle, anchors);
        PokemonExtraChapters.addLife(book, life, anchors);
        ChallengeChapters.add(book, challenge, anchors);
        CaricraftChapters.addPhone(book, phone, anchors);
        CaricraftChapters.addDuo(book, duo, anchors);
        CaricraftChapters.addCobblecentro(book, centro, anchors);
        ExtraChapters.addWorkshop(book, phone, anchors);
        ExtraChapters.addBannersAndLeague(book, centro, anchors);
        CompanyChapters.add(book, company, anchors);
        CaritechChapters.add(book, caritech, anchors, oritech);
        V9Chapters.addCaritech4(book, caritech, anchors);
        V9Chapters.addCasino(book, company, anchors);
        V9Chapters.addStore(book, company, anchors);
        AdventureChapters.add(book, adventure, anchors);
        WorldChapters.add(book, world, anchors);
        HomeChapters.add(book, home, anchors);
        return book;
    }
}
