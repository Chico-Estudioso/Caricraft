package com.chicoestudioso.caricraft.core.quests.content;

import com.chicoestudioso.caricraft.core.quests.ChapterDef;
import com.chicoestudioso.caricraft.core.quests.QuestDef;
import com.chicoestudioso.caricraft.core.quests.QuestTask;

import java.util.ArrayList;
import java.util.List;
import java.util.function.LongFunction;
import java.util.function.LongUnaryOperator;

/** Utilidades para escribir capítulos: números con formato y escaleras de misiones por tramos. */
final class Kit {
    private Kit() {
    }

    /** {@code 1.000} en español y {@code 1,000} en inglés. */
    static String es(long n) {
        return String.format(java.util.Locale.ROOT, "%,d", n).replace(',', '.');
    }

    static String en(long n) {
        return String.format(java.util.Locale.ROOT, "%,d", n);
    }

    /** Sustituye {@code {n}} por el número con el formato de cada idioma. */
    static String fmtEs(String pattern, long n) {
        return pattern.replace("{n}", es(n));
    }

    static String fmtEn(String pattern, long n) {
        return pattern.replace("{n}", en(n));
    }

    /** Datos de una escalera de misiones: cada tramo depende del anterior. */
    record Ladder(String prefix, long[] amounts, LongFunction<QuestTask> task, String titleEs, String titleEn,
                  LongUnaryOperator carins, String icon) {
    }

    /**
     * Coloca una escalera en línea recta desde {@code (x, y)} con paso {@code (dx, dy)}.
     *
     * @param first dependencia del primer tramo (puede ser {@code null})
     */
    static List<QuestDef> ladder(ChapterDef chapter, Ladder ladder, QuestDef first, double x, double y, double dx, double dy) {
        List<QuestDef> quests = new ArrayList<>();
        QuestDef previous = first;
        for (int i = 0; i < ladder.amounts().length; i++) {
            long n = ladder.amounts()[i];
            QuestDef quest = chapter.quest(ladder.prefix() + "_" + n)
                    .at(x + dx * i, y + dy * i)
                    .title(fmtEs(ladder.titleEs(), n), fmtEn(ladder.titleEn(), n))
                    .task(ladder.task().apply(n))
                    .carins(ladder.carins().applyAsLong(n))
                    .after(previous);
            if (ladder.icon() != null) {
                quest.icon(ladder.icon());
            }
            if (i == ladder.amounts().length - 1 && ladder.amounts().length > 2) {
                quest.shape("hexagon");
            }
            quests.add(quest);
            previous = quest;
        }
        return quests;
    }

    static long[] of(long... values) {
        return values;
    }

    /** Recompensa escalonada: base + factor por unidad, redondeada a múltiplos de 5 y con tope. */
    static LongUnaryOperator scale(long base, double perUnit, long cap) {
        return n -> {
            long value = Math.round(base + perUnit * n);
            value = Math.max(5, Math.round(value / 5.0) * 5);
            return Math.min(cap, value);
        };
    }

    /** Nombre del tipo de Pokémon en cada idioma (minúsculas en inglés de Cobblemon). */
    static final String[][] TYPES = {
            {"normal", "Normal", "Normal", "minecraft:white_wool"},
            {"fire", "Fuego", "Fire", "cobblemon:fire_stone"},
            {"water", "Agua", "Water", "cobblemon:water_stone"},
            {"grass", "Planta", "Grass", "cobblemon:leaf_stone"},
            {"electric", "Eléctrico", "Electric", "cobblemon:thunder_stone"},
            {"ice", "Hielo", "Ice", "cobblemon:ice_stone"},
            {"fighting", "Lucha", "Fighting", "minecraft:iron_sword"},
            {"poison", "Veneno", "Poison", "minecraft:spider_eye"},
            {"ground", "Tierra", "Ground", "minecraft:coarse_dirt"},
            {"flying", "Volador", "Flying", "minecraft:feather"},
            {"psychic", "Psíquico", "Psychic", "minecraft:amethyst_shard"},
            {"bug", "Bicho", "Bug", "minecraft:cobweb"},
            {"rock", "Roca", "Rock", "minecraft:cobblestone"},
            {"ghost", "Fantasma", "Ghost", "minecraft:soul_lantern"},
            {"dragon", "Dragón", "Dragon", "minecraft:dragon_breath"},
            {"dark", "Siniestro", "Dark", "minecraft:obsidian"},
            {"steel", "Acero", "Steel", "minecraft:iron_ingot"},
            {"fairy", "Hada", "Fairy", "minecraft:pink_tulip"}};
}
