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
    public static final int VERSION = 1;

    private CaricraftQuestBook() {
    }

    public static QuestBook build() {
        QuestBook book = new QuestBook(QuestText.of("Misiones de Caricraft", "Caricraft Quests"), VERSION);
        QuestBook.Group start = book.group("inicio", "Primeros pasos", "First steps");
        QuestBook.Group league = book.group("liga", "Cobbleverse · Liga Pokémon", "Cobbleverse · Pokémon League");
        QuestBook.Group pokemon = book.group("pokemon", "Cobbleverse · Pokémon", "Cobbleverse · Pokémon");
        QuestBook.Group caricraft = book.group("caricraft", "Caricraft", "Caricraft");
        QuestBook.Group adventure = book.group("aventura", "Aventura", "Adventure");

        Anchors anchors = StartChapters.add(book, start);
        LeagueChapters.add(book, league, anchors);
        PokemonChapters.add(book, pokemon, anchors);
        PokemonExtraChapters.add(book, pokemon, anchors);
        var challenge = CaricraftChapters.add(book, caricraft, anchors);
        AdventureChapters.add(book, adventure, anchors, challenge);
        return book;
    }
}
