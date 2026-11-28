package com.chicoestudioso.caricraft.core.quests;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Recompensa de una misión. Los Carins no son un tipo de FTB Quests: {@link QuestBookWriter} los
 * convierte en una recompensa de comando que llama a {@code /caricraft misiones premio}, donde el
 * servidor de Caricraft los abona una sola vez por dúo.
 */
public record QuestReward(String type, Map<String, Object> data, QuestText title, long carins) {
    /** Tipo interno de las recompensas en Carins. */
    public static final String CARINS = "caricraft:carins";

    public static QuestReward carins(long amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Carins debe ser positivo");
        }
        return new QuestReward(CARINS, new LinkedHashMap<>(), QuestText.of(amount + " Carins", amount + " Carins"), amount);
    }

    public static QuestReward item(String itemId) {
        return item(itemId, 1);
    }

    public static QuestReward item(String itemId, int count) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("item", QuestTask.stack(itemId, Math.max(1, count)));
        return new QuestReward("item", data, null, 0);
    }

    public static QuestReward xp(int points) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("xp", points);
        return new QuestReward("xp", data, null, 0);
    }

    public static QuestReward xpLevels(int levels) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("xp_levels", levels);
        return new QuestReward("xp_levels", data, null, 0);
    }

    public boolean isCarins() {
        return CARINS.equals(type);
    }

    /** Comando que abona los Carins de la misión {@code questKey}. */
    public static String carinsCommand(String questKey, long amount) {
        return "/caricraft misiones premio {p} " + rewardKey(questKey) + " " + amount;
    }

    /** Clave del premio en el comando: la de la misión con punto (la barra no vale sin comillas). */
    public static String rewardKey(String questKey) {
        return questKey.replace('/', '.');
    }
}
