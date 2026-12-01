package com.chicoestudioso.caricraft.core.company;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Tipos de construcción que se pueden declarar en la aldea y lo mínimo que piden alrededor de quien la declara (en un
 * radio). Los grupos de bloques los cuenta el servidor: {@code soil} tierra o hierba, {@code fence} vallas o muros,
 * {@code light} cualquier fuente de luz…
 */
public enum BuildingType {
    /** Cementerio: donde se colocan las lápidas para revivir a los aldeanos. */
    GRAVEYARD("graveyard", 6, Map.of("soil", 9, "fence", 4, "light", 1));

    private final String id;
    private final int radius;
    private final Map<String, Integer> needs;

    BuildingType(String id, int radius, Map<String, Integer> needs) {
        this.id = id;
        this.radius = radius;
        this.needs = new LinkedHashMap<>(needs);
    }

    public String id() {
        return id;
    }

    public int radius() {
        return radius;
    }

    public Map<String, Integer> needs() {
        return needs;
    }

    /** Lo que falta ({@code grupo → cuántos más}); vacío si cumple. */
    public Map<String, Integer> missing(Map<String, Integer> counts) {
        Map<String, Integer> missing = new LinkedHashMap<>();
        needs.forEach((group, need) -> {
            int have = counts.getOrDefault(group, 0);
            if (have < need) {
                missing.put(group, need - have);
            }
        });
        return missing;
    }

    public static BuildingType byId(String id) {
        for (BuildingType type : values()) {
            if (type.id.equals(id)) {
                return type;
            }
        }
        return null;
    }
}
