package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.quests.ChapterDef;
import com.chicoestudioso.caricraft.core.quests.PokeGoal;
import com.chicoestudioso.caricraft.core.quests.QuestBook;
import com.chicoestudioso.caricraft.core.quests.QuestBookWriter;
import com.chicoestudioso.caricraft.core.quests.QuestDef;
import com.chicoestudioso.caricraft.core.quests.QuestGuide;
import com.chicoestudioso.caricraft.core.quests.QuestStats;
import com.chicoestudioso.caricraft.core.quests.QuestTask;
import com.chicoestudioso.caricraft.core.quests.QuestText;
import com.chicoestudioso.caricraft.core.quests.content.CaricraftQuestBook;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Guía de cada misión del libro: qué hacer, de qué depende y qué recompensa da. */
class QuestGuideTest {
    private static String joined(QuestDef quest, String locale) {
        return String.join("\n", QuestGuide.description(quest, locale));
    }

    @Test
    void everyQuestOfTheBookExplainsWhatToDoAndWhatItGives() {
        QuestBook book = CaricraftQuestBook.build();
        String lang = QuestBookWriter.write(book).get("lang/es_es.snbt");
        for (QuestDef quest : book.allQuests()) {
            assertTrue(lang.contains("quest." + quest.id() + ".quest_desc: ["), quest.key());
            for (String locale : QuestBookWriter.LOCALES) {
                List<String> lines = QuestGuide.description(quest, locale);
                String text = String.join("\n", lines);
                boolean es = locale.equals("es_es");
                assertTrue(text.contains(es ? "Recompensa:" : "Reward:") || text.contains(es ? "Sin recompensa" : "No reward"),
                        locale + " " + quest.key());
                assertFalse(text.contains("null"), locale + " " + quest.key() + ": " + text);
                if (quest.description().isEmpty()) {
                    assertEquals(es ? "&6&lQué hacer" : "&6&lWhat to do", lines.get(0), quest.key());
                    assertTrue(lines.get(1).startsWith("&7• ") && lines.get(1).length() > 8, quest.key());
                } else {
                    assertEquals(quest.description().get(0).get(locale), lines.get(0), quest.key());
                }
                if (quest.totalCarins() > 0) {
                    assertTrue(text.contains(" Carins"), quest.key());
                }
            }
        }
    }

    @Test
    void describesTasksRewardsAndCrossChapterUnlocks() {
        QuestBook book = new QuestBook(QuestText.of("Libro", "Book"), 1);
        QuestBook.Group group = book.group("g", "Grupo", "Group");
        ChapterDef first = book.chapter("primero", group, "minecraft:book", "Primero", "First");
        ChapterDef second = book.chapter("segundo", group, "minecraft:book", "Segundo", "Second");
        QuestDef start = first.quest("inicio").title("Empieza", "Start").task(QuestTask.checkmark());
        QuestDef hunt = second.quest("caza").title("Caza", "Hunt").after(start)
                .task(PokeGoal.catching(1500).types("fire").shiny())
                .task(QuestTask.stat(QuestStats.id("carins"), 3000))
                .task(QuestTask.item("minecraft:diamond", 5))
                .task(QuestTask.dimension("minecraft:the_nether"))
                .task(QuestTask.structure("#minecraft:village"))
                .carins(1200).item("minecraft:apple", 3).optional();

        String es = joined(hunt, "es_es");
        assertTrue(es.contains("&7• Captura 1.500 Pokémon de tipo Fuego variocolor."), es);
        assertTrue(es.contains("Llega a 3.000 en «"), es);
        assertTrue(es.contains("Reúne 5 del objeto"), es);
        assertTrue(es.contains("Entra en el Nether."), es);
        assertTrue(es.contains("…y 1 tarea más (mírala a la derecha)."), es);
        assertTrue(es.contains("no se gastan"), es);
        assertTrue(es.contains("Se desbloquea al completar «Empieza» (Primero)."), es);
        assertTrue(es.contains("Opcional"), es);
        assertTrue(es.contains("&e1.200 Carins&6 para el dúo (una vez por dúo) + objetos para ti."), es);

        String en = joined(hunt, "en_us");
        assertTrue(en.contains("Catch 1,500 shiny Fire-type Pokémon."), en);
        assertTrue(en.contains("Unlocks after completing «Start» (First)."), en);
        assertTrue(en.contains("1,200 Carins&6 for the duo"), en);
        assertFalse(en.contains("Recompensa"), en);

        // Misión con su propia explicación: se conserva y solo se añade la recompensa.
        QuestDef read = first.quest("leer").title("Lee", "Read").line("Explicación propia.", "Own text.").task(QuestTask.checkmark());
        List<String> lines = QuestGuide.description(read, "es_es");
        assertEquals("Explicación propia.", lines.get(0));
        assertFalse(String.join("\n", lines).contains("Qué hacer"));
        assertTrue(lines.contains("&8Sin recompensa: es un paso del camino."));
        // Las dependencias del mismo capítulo se ven en el tablero: no se repiten en el texto.
        QuestDef next = first.quest("siguiente").title("Sigue", "Next").after(start).task(QuestTask.checkmark()).carins(10);
        assertFalse(joined(next, "es_es").contains("Se desbloquea"));
    }

    @Test
    void prettyNamesAndNumbers() {
        assertEquals("1.000", QuestGuide.num(1000, true));
        assertEquals("1,000", QuestGuide.num(1000, false));
        assertEquals("Bastion Remnant", QuestGuide.pretty("minecraft:bastion_remnant"));
        assertEquals("Village", QuestGuide.pretty("#minecraft:village"));
    }
}
