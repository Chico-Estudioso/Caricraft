package com.chicoestudioso.caricraft.core.cobbleverse;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.TreeMap;

/**
 * Pokémon que puede dar el intercambio prodigioso cuando no toca uno de otro jugador. Para que salgan de todos los
 * tipos, primero se elige un tipo al azar y luego una especie de ese tipo. Las formas básicas salen más que las
 * evoluciones, y a nivel bajo no salen evoluciones finales (nada de un Dragonite a nivel 8).
 */
public final class WonderPool {
    /**
     * Una especie que puede salir.
     *
     * @param species id sin espacio de nombres ({@code pikachu})
     * @param types   tipos en minúsculas ({@code electric})
     * @param stage   1 = forma básica (o sin evolución), 2 = primera evolución, 3 = segunda
     */
    public record Candidate(String species, List<String> types, int stage) {
        public Candidate {
            types = List.copyOf(types);
            stage = Math.max(1, Math.min(3, stage));
        }
    }

    /** Peso de cada etapa: las básicas salen seis veces más que las finales. */
    static final int[] STAGE_WEIGHT = {0, 6, 3, 1};

    private final List<Candidate> all;
    private final Map<String, List<Candidate>> byType = new TreeMap<>();

    private WonderPool(List<Candidate> candidates) {
        this.all = List.copyOf(candidates);
        for (Candidate candidate : all) {
            for (String type : candidate.types()) {
                byType.computeIfAbsent(type.toLowerCase(Locale.ROOT), t -> new ArrayList<>()).add(candidate);
            }
        }
    }

    public static WonderPool of(Collection<Candidate> candidates) {
        return new WonderPool(new ArrayList<>(candidates));
    }

    public int size() {
        return all.size();
    }

    /** Tipos con al menos una especie. */
    public int typeCount() {
        return byType.size();
    }

    public List<String> types() {
        return List.copyOf(byType.keySet());
    }

    /** Etapa máxima según el nivel: básicas hasta el 15, primeras evoluciones hasta el 31 y luego todas. */
    static int maxStage(int level) {
        return level < 16 ? 1 : level < 32 ? 2 : 3;
    }

    /**
     * Elige una especie para un Pokémon del nivel dado: un tipo al azar (entre los que tienen especies aptas) y,
     * dentro de él, una especie ponderada por etapa.
     */
    public Optional<Candidate> pick(int level, Random random) {
        int maxStage = maxStage(level);
        List<String> types = new ArrayList<>();
        for (Map.Entry<String, List<Candidate>> entry : byType.entrySet()) {
            if (entry.getValue().stream().anyMatch(c -> c.stage() <= maxStage)) {
                types.add(entry.getKey());
            }
        }
        if (types.isEmpty()) {
            return all.isEmpty() ? Optional.empty() : Optional.of(all.get(random.nextInt(all.size())));
        }
        List<Candidate> options = byType.get(types.get(random.nextInt(types.size()))).stream()
                .filter(c -> c.stage() <= maxStage).toList();
        int total = options.stream().mapToInt(c -> STAGE_WEIGHT[c.stage()]).sum();
        int roll = random.nextInt(total);
        for (Candidate candidate : options) {
            roll -= STAGE_WEIGHT[candidate.stage()];
            if (roll < 0) {
                return Optional.of(candidate);
            }
        }
        return Optional.of(options.getLast());
    }
}
