package com.chicoestudioso.caricraft.server.cobbleverse;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Lo que la Mini Liga necesita de Radical Cobblemon Trainers (rctapi) y Cobblemon, sin tipos suyos (la implementación está
 * en {@code integration.rct} y solo se carga si los dos mods están instalados).
 */
public interface LeagueBackend {
    /**
     * Un Pokémon del equipo visto para una categoría.
     *
     * @param stageMinLevel nivel mínimo al que existe su etapa evolutiva
     * @param battleLevel   nivel con el que combatiría (el suyo o el máximo de la categoría)
     */
    record LeagueMon(String species, int level, int battleLevel, int stageMinLevel, boolean eligible) {
    }

    /** Resultado de un combate de la liga. {@code forced}: se cortó a la fuerza (comando, error), no se jugó hasta el final. */
    record Result(UUID player, String trainerId, boolean won, int survivors, boolean forced) {
    }

    /**
     * Carga (o recarga) los entrenadores: id → modelo en el formato de rctapi ({@code name}, {@code ai}, {@code bag},
     * {@code team}). Completa el sexo que falte según la especie y descarta (anotándolo en {@code problems}) los que tengan
     * especies, movimientos, habilidades u objetos que no existen, o etapas que no pueden existir a su nivel.
     *
     * @param problems aquí se apuntan, en español y listos para enseñar, los fallos de cada entrenador
     * @return ids de los entrenadores que quedaron listos
     */
    java.util.Set<String> init(MinecraftServer server, java.util.Map<String, com.google.gson.JsonObject> trainers, List<String> problems);

    /** El equipo del jugador visto para una categoría de nivel máximo {@code maxLevel}. */
    List<LeagueMon> team(ServerPlayer player, int maxLevel);

    boolean inBattle(ServerPlayer player);

    /**
     * Empieza el combate contra ese entrenador con copias del equipo (bajadas al nivel máximo y curadas). Lo real no se toca.
     *
     * @return vacío si empezó, o la clave del fallo
     */
    String start(ServerPlayer player, String trainerId, int maxLevel, int minTeam);

    /** A quién avisar cuando acaba un combate de la liga. */
    void onResult(Consumer<Result> listener);
}
