package com.chicoestudioso.caricraft.core.quests;

import java.util.Objects;

/** Texto del libro en los dos idiomas que se publican (español y, como respaldo, inglés). */
public record QuestText(String es, String en) {
    public QuestText {
        Objects.requireNonNull(es, "es");
        Objects.requireNonNull(en, "en");
    }

    public static QuestText of(String es, String en) {
        return new QuestText(es, en);
    }

    public String get(String locale) {
        return "es_es".equals(locale) ? es : en;
    }
}
