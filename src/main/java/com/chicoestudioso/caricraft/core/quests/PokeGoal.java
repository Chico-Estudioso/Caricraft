package com.chicoestudioso.caricraft.core.quests;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tarea de Cobblemon Quests ({@code cobblemon_tasks:cobblemon_task}). Escribe todos los campos con
 * los valores por defecto del propio mod, porque al leer un campo ausente lo tomaría como 0 (por
 * ejemplo, {@code time_max} a 0 no dejaría completar nada).
 *
 * <p>Las listas se guardan como texto separado por comas y el mod compara sin espacio de nombres ni
 * guiones, así que {@code pikachu} y {@code cobblemon:pikachu} valen igual. {@code region} compara con
 * las etiquetas de la especie ({@code gen1}…{@code gen9}, {@code legendary}, {@code mythical}…).
 */
public final class PokeGoal {
    private final String action;
    private final long amount;
    private final List<String> pokemon = new ArrayList<>();
    private final List<String> types = new ArrayList<>();
    private final List<String> regions = new ArrayList<>();
    private final List<String> balls = new ArrayList<>();
    private final List<String> dimensions = new ArrayList<>();
    private final List<String> biomes = new ArrayList<>();
    private final List<String> raidTiers = new ArrayList<>();
    private final List<String> aspects = new ArrayList<>();
    private boolean shiny;
    private long timeMin = 0;
    private long timeMax = 24000;
    private int minLevel;
    private int maxLevel;
    private String dexProgress = "seen";

    private PokeGoal(String action, long amount) {
        this.action = action;
        this.amount = Math.max(1, amount);
    }

    public static PokeGoal of(String action, long amount) {
        return new PokeGoal(action, amount);
    }

    public static PokeGoal catching(long amount) {
        return of("catch", amount);
    }

    public static PokeGoal defeat(long amount) {
        return of("defeat", amount);
    }

    public static PokeGoal evolve(long amount) {
        return of("evolve_into", amount);
    }

    /** Especies distintas registradas como capturadas en la Pokédex de Cobblemon. */
    public static PokeGoal dexCaught(long amount) {
        PokeGoal goal = of("have_registered", amount);
        goal.dexProgress = "caught";
        return goal;
    }

    /** Especies distintas vistas (o capturadas) en la Pokédex de Cobblemon. */
    public static PokeGoal dexSeen(long amount) {
        return of("have_registered", amount);
    }

    public PokeGoal pokemon(String... species) {
        pokemon.addAll(List.of(species));
        return this;
    }

    public PokeGoal types(String... values) {
        types.addAll(List.of(values));
        return this;
    }

    public PokeGoal regions(String... values) {
        regions.addAll(List.of(values));
        return this;
    }

    public PokeGoal balls(String... values) {
        balls.addAll(List.of(values));
        return this;
    }

    public PokeGoal dimensions(String... values) {
        dimensions.addAll(List.of(values));
        return this;
    }

    public PokeGoal biomes(String... values) {
        biomes.addAll(List.of(values));
        return this;
    }

    public PokeGoal raidTiers(String... values) {
        raidTiers.addAll(List.of(values));
        return this;
    }

    /** Aspectos de Cobblemon (p. ej. {@code alolan}, {@code galarian}, {@code hisuian}, {@code paldean}). */
    public PokeGoal aspects(String... values) {
        aspects.addAll(List.of(values));
        return this;
    }

    public PokeGoal shiny() {
        this.shiny = true;
        return this;
    }

    /** Franja horaria del día en ticks (0–24000). */
    public PokeGoal time(long min, long max) {
        this.timeMin = min;
        this.timeMax = max;
        return this;
    }

    public PokeGoal minLevel(int level) {
        this.minLevel = level;
        return this;
    }

    public QuestTask task() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("amount", amount);
        data.put("shiny", shiny);
        data.put("time_min", timeMin);
        data.put("time_max", timeMax);
        data.put("action", action);
        data.put("biome", String.join(",", biomes));
        data.put("dimension", String.join(",", dimensions));
        data.put("pokemon", String.join(",", pokemon));
        data.put("form", "");
        data.put("aspects", String.join(",", aspects));
        data.put("gender", "");
        data.put("poke_ball_used", String.join(",", balls));
        data.put("pokemon_type", String.join(",", types));
        data.put("region", String.join(",", regions));
        data.put("natures", "");
        data.put("trainers", "");
        data.put("moves", "");
        data.put("held_items", "");
        data.put("raid_tiers", String.join(",", raidTiers));
        data.put("abilities", "");
        data.put("min_level", minLevel);
        data.put("max_level", maxLevel);
        data.put("max_turns", 0);
        data.put("dex_progress", dexProgress);
        data.put("targetPlayer", "");
        return new QuestTask(QuestTask.COBBLEMON_TYPE, data, null);
    }

    public String action() {
        return action;
    }
}
