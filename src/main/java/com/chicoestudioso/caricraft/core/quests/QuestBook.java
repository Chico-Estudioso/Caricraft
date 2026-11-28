package com.chicoestudioso.caricraft.core.quests;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Libro de misiones completo: grupos de capítulos, capítulos y misiones. */
public final class QuestBook {
    /** Grupo de capítulos (la barra lateral del libro los agrupa con este título). */
    public record Group(String key, QuestText title) {
        public String id() {
            return QuestIds.hex("group/" + key);
        }
    }

    private final QuestText title;
    private final int version;
    private final Map<String, Group> groups = new LinkedHashMap<>();
    private final List<ChapterDef> chapters = new ArrayList<>();

    public QuestBook(QuestText title, int version) {
        this.title = title;
        this.version = version;
    }

    public Group group(String key, String es, String en) {
        Group group = new Group(key, QuestText.of(es, en));
        groups.put(key, group);
        return group;
    }

    public ChapterDef chapter(String key, Group group, String icon, String es, String en) {
        ChapterDef chapter = new ChapterDef(key, group == null ? null : group.key(), icon, QuestText.of(es, en));
        chapters.add(chapter);
        return chapter;
    }

    public QuestText title() {
        return title;
    }

    public int version() {
        return version;
    }

    public List<Group> groups() {
        return List.copyOf(groups.values());
    }

    public Group groupByKey(String key) {
        return groups.get(key);
    }

    public List<ChapterDef> chapters() {
        return Collections.unmodifiableList(chapters);
    }

    public List<QuestDef> allQuests() {
        List<QuestDef> all = new ArrayList<>();
        chapters.forEach(chapter -> all.addAll(chapter.quests()));
        return all;
    }

    /** Comprueba que el libro se puede cargar: claves e ids únicos, dependencias válidas y sin ciclos. */
    public List<String> validate() {
        List<String> errors = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        Set<String> keys = new HashSet<>();
        Set<QuestDef> inBook = new HashSet<>(allQuests());
        for (Group group : groups.values()) {
            if (!ids.add(group.id())) {
                errors.add("id repetido en el grupo " + group.key());
            }
        }
        for (ChapterDef chapter : chapters) {
            if (!ids.add(chapter.id())) {
                errors.add("id repetido en el capítulo " + chapter.key());
            }
            if (chapter.group() != null && !groups.containsKey(chapter.group())) {
                errors.add("grupo desconocido en " + chapter.key());
            }
            if (chapter.quests().isEmpty()) {
                errors.add("capítulo vacío: " + chapter.key());
            }
            Set<String> positions = new HashSet<>();
            for (QuestDef quest : chapter.quests()) {
                if (!keys.add(quest.key())) {
                    errors.add("clave repetida: " + quest.key());
                }
                if (!ids.add(quest.id())) {
                    errors.add("id repetido: " + quest.key());
                }
                if (!positions.add(quest.x() + "," + quest.y())) {
                    errors.add("dos misiones en la misma casilla: " + quest.key());
                }
                if (quest.title() == null) {
                    errors.add("sin título: " + quest.key());
                }
                if (quest.tasks().isEmpty()) {
                    errors.add("sin tareas: " + quest.key());
                }
                for (int i = 0; i < quest.tasks().size(); i++) {
                    if (!ids.add(QuestIds.hex(quest.key() + "#t" + i))) {
                        errors.add("id de tarea repetido: " + quest.key());
                    }
                }
                for (int i = 0; i < quest.rewards().size(); i++) {
                    if (!ids.add(QuestIds.hex(quest.key() + "#r" + i))) {
                        errors.add("id de recompensa repetido: " + quest.key());
                    }
                }
                for (QuestDef dep : quest.dependencies()) {
                    if (!inBook.contains(dep)) {
                        errors.add("dependencia fuera del libro en " + quest.key());
                    }
                    if (dep == quest) {
                        errors.add("depende de sí misma: " + quest.key());
                    }
                }
            }
        }
        if (hasCycle()) {
            errors.add("hay un ciclo de dependencias");
        }
        return errors;
    }

    private boolean hasCycle() {
        Map<QuestDef, Integer> indegree = new HashMap<>();
        Map<QuestDef, List<QuestDef>> dependents = new HashMap<>();
        List<QuestDef> all = allQuests();
        all.forEach(q -> indegree.put(q, 0));
        for (QuestDef quest : all) {
            for (QuestDef dep : quest.dependencies()) {
                if (indegree.containsKey(dep)) {
                    indegree.merge(quest, 1, Integer::sum);
                    dependents.computeIfAbsent(dep, k -> new ArrayList<>()).add(quest);
                }
            }
        }
        Deque<QuestDef> ready = new ArrayDeque<>();
        indegree.forEach((q, n) -> {
            if (n == 0) {
                ready.add(q);
            }
        });
        int visited = 0;
        while (!ready.isEmpty()) {
            QuestDef next = ready.poll();
            visited++;
            for (QuestDef dependent : dependents.getOrDefault(next, List.of())) {
                if (indegree.merge(dependent, -1, Integer::sum) == 0) {
                    ready.add(dependent);
                }
            }
        }
        return visited != all.size();
    }
}
