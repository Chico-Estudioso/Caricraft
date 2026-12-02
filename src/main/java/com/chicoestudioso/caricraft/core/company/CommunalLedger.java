package com.chicoestudioso.caricraft.core.company;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Cuentas del cofre comunitario de la aldea: cuántas unidades hay de cada cosa (por su clave). Cabe muchísimo: hasta
 * {@code maxTypes} cosas distintas y {@link #MAX_PER_TYPE} unidades de cada una. Los objetos de verdad (con sus datos) los
 * guarda el servidor; aquí solo se cuenta.
 */
public final class CommunalLedger {
    public static final long MAX_PER_TYPE = 1_000_000_000L;

    private final Map<String, Long> counts = new LinkedHashMap<>();

    /** Mete hasta {@code n} unidades; devuelve las que caben. */
    public long add(String key, long n, int maxTypes) {
        if (n <= 0 || key == null || key.isEmpty()) {
            return 0;
        }
        Long current = counts.get(key);
        if (current == null && counts.size() >= maxTypes) {
            return 0;
        }
        long have = current == null ? 0 : current;
        long accepted = Math.min(n, MAX_PER_TYPE - have);
        if (accepted > 0) {
            counts.put(key, have + accepted);
        }
        return Math.max(0, accepted);
    }

    /** Saca hasta {@code n} unidades; devuelve las que había. */
    public long take(String key, long n) {
        Long current = counts.get(key);
        if (current == null || n <= 0) {
            return 0;
        }
        long taken = Math.min(n, current);
        if (taken == current) {
            counts.remove(key);
        } else {
            counts.put(key, current - taken);
        }
        return taken;
    }

    public long count(String key) {
        return counts.getOrDefault(key, 0L);
    }

    public int types() {
        return counts.size();
    }

    public long total() {
        long total = 0;
        for (long n : counts.values()) {
            total += n;
        }
        return total;
    }

    public Map<String, Long> view() {
        return Collections.unmodifiableMap(counts);
    }

    public void clear() {
        counts.clear();
    }
}
