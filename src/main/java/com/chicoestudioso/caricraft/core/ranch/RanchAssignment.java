package com.chicoestudioso.caricraft.core.ranch;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Qué rancho va a qué Recolector. Reglas:
 * <ul>
 *   <li>Un rancho cuenta solo para un Recolector, para que poner dos juntos no duplique nada.</li>
 *   <li>Primero los vinculados a mano con la llave (hasta {@code manualRange} bloques), luego los automáticos (hasta
 *   {@code autoRadius} bloques y sin haberlos desvinculado con la llave).</li>
 *   <li>Dentro de cada grupo, gana el Recolector más cercano. Si ese ya tiene {@code max}, el rancho pasa al siguiente que
 *   lo alcance.</li>
 *   <li>Los empates se rompen por la posición, para que el resultado no dependa del orden de carga.</li>
 * </ul>
 */
public final class RanchAssignment {
    private RanchAssignment() {
    }

    /** Un punto del mundo con su clave (la posición empaquetada en un {@code long}). */
    public record Spot(long id, int x, int y, int z) {
        long distanceSqr(Spot other) {
            long dx = x - other.x;
            long dy = y - other.y;
            long dz = z - other.z;
            return dx * dx + dy * dy + dz * dz;
        }
    }

    /** Un Recolector: dónde está, los ranchos que se le vincularon a mano y los que se le quitaron. */
    public record Collector(Spot spot, Set<Long> manual, Set<Long> excluded) {
        public Collector {
            manual = manual == null ? Set.of() : Set.copyOf(manual);
            excluded = excluded == null ? Set.of() : Set.copyOf(excluded);
        }
    }

    private record Candidate(Collector collector, Spot pasture, boolean manual, long distance) {
    }

    /**
     * Reparte los ranchos. Devuelve rancho → Recolector (por sus claves), solo de los que quedan vinculados, en el orden en
     * que se asignaron.
     */
    public static Map<Long, Long> assign(List<Collector> collectors, List<Spot> pastures, int autoRadius, int manualRange, int max) {
        Map<Long, Long> result = new LinkedHashMap<>();
        if (max <= 0 || collectors.isEmpty() || pastures.isEmpty()) {
            return result;
        }
        long auto = (long) Math.max(0, autoRadius) * Math.max(0, autoRadius);
        long manualSq = (long) Math.max(0, manualRange) * Math.max(0, manualRange);
        List<Candidate> candidates = new ArrayList<>();
        for (Collector collector : collectors) {
            for (Spot pasture : pastures) {
                long distance = collector.spot().distanceSqr(pasture);
                if (collector.manual().contains(pasture.id()) && distance <= manualSq) {
                    candidates.add(new Candidate(collector, pasture, true, distance));
                } else if (!collector.excluded().contains(pasture.id()) && distance <= auto) {
                    candidates.add(new Candidate(collector, pasture, false, distance));
                }
            }
        }
        candidates.sort(Comparator.comparing((Candidate c) -> !c.manual())
                .thenComparingLong(Candidate::distance)
                .thenComparingLong(c -> c.collector().spot().id())
                .thenComparingLong(c -> c.pasture().id()));
        Map<Long, Integer> used = new HashMap<>();
        for (Candidate candidate : candidates) {
            long pasture = candidate.pasture().id();
            long collector = candidate.collector().spot().id();
            if (result.containsKey(pasture) || used.getOrDefault(collector, 0) >= max) {
                continue;
            }
            result.put(pasture, collector);
            used.merge(collector, 1, Integer::sum);
        }
        return result;
    }
}
