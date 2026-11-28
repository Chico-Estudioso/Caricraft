package com.chicoestudioso.caricraft.core.quests;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Capítulo del libro: un tablero de misiones con su icono, grupo y subtítulo. */
public final class ChapterDef {
    private final String key;
    private final String group;
    private final String icon;
    private final QuestText title;
    private final List<QuestText> subtitle = new ArrayList<>();
    private final List<QuestDef> quests = new ArrayList<>();
    private String defaultShape = "";

    public ChapterDef(String key, String group, String icon, QuestText title) {
        if (!key.matches("[a-z0-9_]+")) {
            throw new IllegalArgumentException("clave de capítulo no válida: " + key);
        }
        this.key = key;
        this.group = group;
        this.icon = icon;
        this.title = title;
    }

    public ChapterDef subtitle(String es, String en) {
        subtitle.add(QuestText.of(es, en));
        return this;
    }

    public ChapterDef defaultShape(String shape) {
        this.defaultShape = shape;
        return this;
    }

    /** Crea una misión nueva del capítulo con la clave {@code capitulo/local}. */
    public QuestDef quest(String localKey) {
        if (!localKey.matches("[a-z0-9_]+")) {
            throw new IllegalArgumentException("clave de misión no válida: " + localKey);
        }
        QuestDef quest = new QuestDef(key + "/" + localKey, this);
        quests.add(quest);
        return quest;
    }

    public String key() {
        return key;
    }

    public String id() {
        return QuestIds.hex("chapter/" + key);
    }

    public String group() {
        return group;
    }

    public String icon() {
        return icon;
    }

    public QuestText title() {
        return title;
    }

    public List<QuestText> subtitle() {
        return Collections.unmodifiableList(subtitle);
    }

    public List<QuestDef> quests() {
        return Collections.unmodifiableList(quests);
    }

    public String defaultShape() {
        return defaultShape;
    }
}
