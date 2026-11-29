package com.chicoestudioso.caricraft.core.quests;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Convierte un {@link QuestBook} en los archivos de {@code config/ftbquests/quests}: {@code data.snbt},
 * {@code chapter_groups.snbt}, un archivo por capítulo y las traducciones {@code lang/es_es.snbt} y
 * {@code lang/en_us.snbt} (el inglés es el idioma de respaldo de FTB Quests).
 *
 * <p>El formato copia lo que guarda el propio FTB Quests 2101.1.x (versión de archivo 13).
 */
public final class QuestBookWriter {
    public static final int FILE_VERSION = 13;
    public static final List<String> LOCALES = List.of("es_es", "en_us");
    /** Icono de las recompensas en Carins. */
    public static final String CARINS_ICON = "minecraft:gold_nugget";

    private QuestBookWriter() {
    }

    /** Ruta relativa ({@code /} como separador) → contenido. */
    public static Map<String, String> write(QuestBook book) {
        List<String> errors = book.validate();
        if (!errors.isEmpty()) {
            throw new IllegalStateException("libro de misiones no válido: " + errors);
        }
        Map<String, String> files = new LinkedHashMap<>();
        files.put("data.snbt", Snbt.write(data()));
        files.put("chapter_groups.snbt", Snbt.write(groups(book)));
        int order = 0;
        for (ChapterDef chapter : book.chapters()) {
            files.put("chapters/" + chapter.key() + ".snbt", Snbt.write(chapter(book, chapter, order++)));
        }
        for (String locale : LOCALES) {
            files.put("lang/" + locale + ".snbt", Snbt.write(lang(book, locale)));
        }
        return files;
    }

    private static Map<String, Object> data() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("default_autoclaim_rewards", "disabled");
        data.put("default_consume_items", false);
        data.put("default_quest_disable_jei", false);
        data.put("default_quest_shape", "circle");
        data.put("default_reward_team", false);
        data.put("detection_delay", 20);
        data.put("disable_gui", false);
        data.put("drop_book_on_death", false);
        data.put("drop_loot_crates", false);
        data.put("emergency_items_cooldown", 300);
        data.put("fallback_locale", "en_us");
        data.put("grid_scale", 0.5);
        data.put("hide_excluded_quests", false);
        data.put("lock_message", "");
        Map<String, Object> crates = new LinkedHashMap<>();
        crates.put("boss", 0);
        crates.put("monster", 600);
        crates.put("passive", 4000);
        data.put("loot_crate_no_drop", crates);
        data.put("pause_game", false);
        data.put("presets", new LinkedHashMap<>());
        data.put("progression_mode", "linear");
        data.put("show_lock_icons", true);
        data.put("verify_on_load", false);
        data.put("version", FILE_VERSION);
        return data;
    }

    private static Map<String, Object> groups(QuestBook book) {
        List<Object> list = new ArrayList<>();
        for (QuestBook.Group group : book.groups()) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("id", group.id());
            list.add(entry);
        }
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("chapter_groups", list);
        return root;
    }

    private static Map<String, Object> chapter(QuestBook book, ChapterDef chapter, int order) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("default_hide_dependency_lines", false);
        root.put("default_quest_shape", chapter.defaultShape());
        root.put("filename", chapter.key());
        QuestBook.Group group = chapter.group() == null ? null : book.groupByKey(chapter.group());
        root.put("group", group == null ? "" : group.id());
        root.put("icon", icon(chapter.icon()));
        root.put("id", chapter.id());
        root.put("images", new ArrayList<>());
        root.put("order_index", order);
        root.put("quest_links", new ArrayList<>());
        List<Object> quests = new ArrayList<>();
        chapter.quests().forEach(quest -> quests.add(quest(quest)));
        root.put("quests", quests);
        return root;
    }

    private static Map<String, Object> quest(QuestDef quest) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", quest.id());
        out.put("x", quest.x());
        out.put("y", quest.y());
        if (quest.shape() != null) {
            out.put("shape", quest.shape());
        }
        if (quest.size() > 0) {
            out.put("size", quest.size());
        }
        if (quest.icon() != null) {
            out.put("icon", icon(quest.icon()));
        }
        if (quest.isOptional()) {
            out.put("optional", true);
        }
        if (!quest.dependencies().isEmpty()) {
            out.put("dependencies", quest.dependencies().stream().map(dep -> (Object) dep.id()).toList());
            if (quest.isAnyDependency()) {
                out.put("dependency_requirement", "one_completed");
            }
            if (quest.isHidingDependencyLines()) {
                out.put("hide_dependency_lines", true);
            }
        }
        List<Object> tasks = new ArrayList<>();
        for (int i = 0; i < quest.tasks().size(); i++) {
            QuestTask task = quest.tasks().get(i);
            Map<String, Object> entry = new LinkedHashMap<>(task.data());
            entry.put("id", QuestIds.hex(quest.key() + "#t" + i));
            entry.put("type", task.type());
            // Las tareas de estadística y de casilla no tienen icono propio: usan el de la misión.
            if (quest.icon() != null && (task.type().equals("stat") || task.type().equals("checkmark"))) {
                entry.put("icon", icon(quest.icon()));
            }
            tasks.add(entry);
        }
        out.put("tasks", tasks);
        if (!quest.rewards().isEmpty()) {
            List<Object> rewards = new ArrayList<>();
            for (int i = 0; i < quest.rewards().size(); i++) {
                rewards.add(reward(quest, i));
            }
            out.put("rewards", rewards);
        }
        return out;
    }

    private static Map<String, Object> reward(QuestDef quest, int index) {
        QuestReward reward = quest.rewards().get(index);
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("id", QuestIds.hex(quest.key() + "#r" + index));
        if (reward.isCarins()) {
            entry.put("type", "command");
            entry.put("icon", icon(CARINS_ICON));
            entry.put("command", QuestReward.carinsCommand(quest.key(), reward.carins()));
            entry.put("permission_level", 2);
            entry.put("silent", true);
        } else {
            entry.putAll(reward.data());
            entry.put("type", reward.type());
        }
        return entry;
    }

    private static Map<String, Object> lang(QuestBook book, String locale) {
        Map<String, Object> lang = new TreeMap<>();
        lang.put("file." + QuestIds.hex(QuestIds.FILE_ID) + ".title", book.title().get(locale));
        for (QuestBook.Group group : book.groups()) {
            lang.put("chapter_group." + group.id() + ".title", group.title().get(locale));
        }
        for (ChapterDef chapter : book.chapters()) {
            lang.put("chapter." + chapter.id() + ".title", chapter.title().get(locale));
            if (!chapter.subtitle().isEmpty()) {
                lang.put("chapter." + chapter.id() + ".chapter_subtitle", lines(chapter.subtitle(), locale));
            }
            for (QuestDef quest : chapter.quests()) {
                String prefix = "quest." + quest.id();
                lang.put(prefix + ".title", quest.title().get(locale));
                if (quest.subtitle() != null) {
                    lang.put(prefix + ".quest_subtitle", quest.subtitle().get(locale));
                }
                // La descripción propia más la guía (qué hacer, de qué depende y qué recompensa da).
                lang.put(prefix + ".quest_desc", new ArrayList<Object>(QuestGuide.description(quest, locale)));
                for (int i = 0; i < quest.tasks().size(); i++) {
                    QuestText title = quest.tasks().get(i).title();
                    if (title != null) {
                        lang.put("task." + QuestIds.hex(quest.key() + "#t" + i) + ".title", title.get(locale));
                    }
                }
                for (int i = 0; i < quest.rewards().size(); i++) {
                    QuestText title = quest.rewards().get(i).title();
                    if (title != null) {
                        lang.put("reward." + QuestIds.hex(quest.key() + "#r" + i) + ".title", title.get(locale));
                    }
                }
            }
        }
        return lang;
    }

    private static List<Object> lines(List<QuestText> texts, String locale) {
        return texts.stream().map(text -> (Object) text.get(locale)).toList();
    }

    private static Map<String, Object> icon(String itemId) {
        Map<String, Object> icon = new LinkedHashMap<>();
        icon.put("id", itemId);
        return icon;
    }
}
