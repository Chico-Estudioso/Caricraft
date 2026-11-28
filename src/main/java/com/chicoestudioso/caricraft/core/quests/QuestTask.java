package com.chicoestudioso.caricraft.core.quests;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Tarea de una misión de FTB Quests. {@link #data()} lleva los campos propios del tipo; el id y el
 * tipo los añade {@link QuestBookWriter}.
 *
 * @param type  tipo de FTB Quests (p. ej. {@code item}, {@code stat} o {@code cobblemon_tasks:cobblemon_task})
 * @param data  campos SNBT propios del tipo
 * @param title título opcional (si es {@code null}, FTB Quests muestra uno automático)
 */
public record QuestTask(String type, Map<String, Object> data, QuestText title) {
    /** Id con el que Cobblemon Quests Reloaded registra su tarea (espacio de nombres {@code cobblemon_tasks}). */
    public static final String COBBLEMON_TYPE = "cobblemon_tasks:cobblemon_task";

    public QuestTask withTitle(String es, String en) {
        return new QuestTask(type, data, QuestText.of(es, en));
    }

    /** Tener el objeto en el inventario (no se consume). */
    public static QuestTask item(String itemId) {
        return item(itemId, 1);
    }

    public static QuestTask item(String itemId, long count) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("item", stack(itemId, 1));
        if (count > 1) {
            data.put("count", count);
        }
        return new QuestTask("item", data, null);
    }

    /** Casilla que el jugador marca a mano (misiones de lectura). */
    public static QuestTask checkmark() {
        return new QuestTask("checkmark", new LinkedHashMap<>(), null);
    }

    /** Estadística personalizada o vanilla con un valor mínimo. */
    public static QuestTask stat(String statId, int value) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("stat", statId);
        data.put("value", value);
        return new QuestTask("stat", data, null);
    }

    public static QuestTask kill(String entityId, long value) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("entity", entityId);
        data.put("value", value);
        return new QuestTask("kill", data, null);
    }

    public static QuestTask dimension(String dimensionId) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("dimension", dimensionId);
        return new QuestTask("dimension", data, null);
    }

    /** Bioma o etiqueta de biomas ({@code #minecraft:is_ocean}). */
    public static QuestTask biome(String biome) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("biome", biome);
        return new QuestTask("biome", data, null);
    }

    /** Estructura o etiqueta de estructuras ({@code #minecraft:village}). */
    public static QuestTask structure(String structure) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("structure", structure);
        return new QuestTask("structure", data, null);
    }

    public static QuestTask advancement(String advancementId) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("advancement", advancementId);
        data.put("criterion", "");
        return new QuestTask("advancement", data, null);
    }

    /** Tener cierto número de niveles de experiencia (no se gastan). */
    public static QuestTask xpLevels(long levels) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("value", levels);
        data.put("points", false);
        return new QuestTask("xp", data, null);
    }

    static Map<String, Object> stack(String itemId, int count) {
        Map<String, Object> stack = new LinkedHashMap<>();
        stack.put("count", count);
        stack.put("id", itemId);
        return stack;
    }
}
