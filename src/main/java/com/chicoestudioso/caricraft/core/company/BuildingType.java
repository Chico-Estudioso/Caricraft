package com.chicoestudioso.caricraft.core.company;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Tipos de construcción que se pueden declarar en la aldea: lo mínimo que piden alrededor de quien la declara (en su
 * radio), el grupo de bloques que mide su <b>capacidad</b> (cuanto más, más trabajo hay) y el oficio que trabaja en ella
 * (su puesto). Los grupos los cuenta el servidor: {@code soil} tierra o hierba al aire, {@code fence} vallas o muros,
 * {@code light} fuentes de luz, {@code bed} camas, {@code door} puertas, {@code farmland} tierra de cultivo, {@code water}
 * agua, {@code log} troncos, {@code stone} piedra, {@code chest} cofres, {@code barrel} barriles, {@code sign} carteles,
 * {@code lectern} atriles, {@code gold} bloques de oro, {@code bell} campanas, {@code crafting} mesas de trabajo,
 * {@code mill} molinos de Caritech, {@code pasture} rediles de Cobblemon, {@code fletching} mesas de flechas,
 * {@code apricorn} bonguris, {@code apricorn_tree} árboles de bonguri (la base de su tronco) y {@code club} terminales del
 * club.
 *
 * <p>Algunas tienen un <b>máximo</b> de capacidad por tamaño ({@link #capacityCap(int)}): lo que pasa no cuenta y el vecino
 * solo trabaja en lo más cercano al centro hasta ampliarla. Ver {@link BuildingPlan}.
 */
public enum BuildingType {
    /** Cementerio: donde se colocan las lápidas para revivir a los aldeanos. */
    GRAVEYARD("graveyard", 6, null, "soil", needs("soil", 9, "fence", 4, "light", 1)),
    /** Casa: camas para los aldeanos. */
    HOUSE("house", 5, null, "bed", needs("bed", 1, "door", 1, "light", 1)),
    FARM("farm", 6, Profession.FARMER, "farmland", needs("farmland", 9, "water", 1, "chest", 1)),
    SAWMILL("sawmill", 8, Profession.LUMBERJACK, "log", needs("crafting", 1, "chest", 1, "log", 4)),
    DOCK("dock", 6, Profession.FISHER, "water", needs("water", 12, "chest", 1)),
    MINE("mine", 6, Profession.MINER, "stone", needs("stone", 30, "light", 1, "chest", 1)),
    QUARRY("quarry", 7, Profession.QUARRYMAN, "stone", needs("stone", 25, "chest", 1)),
    BARRACKS("barracks", 5, Profession.GUARD, "bed", needs("bed", 2, "bell", 1)),
    MARKET("market", 5, Profession.MERCHANT, "barrel", needs("barrel", 2, "sign", 1)),
    BANK("bank", 5, Profession.BANKER, "gold", needs("lectern", 1, "gold", 1, "chest", 1)),
    MILL("mill", 5, Profession.MILLER, "mill", needs("mill", 1)),
    WAREHOUSE("warehouse", 5, Profession.GATHERER, "chest", needs("chest", 2, "barrel", 1)),
    /** CobbleCari: guardería con un redil. */
    NURSERY("nursery", 7, Profession.NURSERY, "pasture", needs("pasture", 1, "fence", 4)),
    /** CobbleCari: puesto de caza. */
    HUNTING_POST("hunting_post", 5, Profession.HUNTER, "fletching", needs("fletching", 1, "chest", 1)),
    /** CobbleCari: bonguriera (árboles de bonguri). */
    APRICORN_GROVE("apricorn_grove", 7, Profession.APRICORN, "apricorn_tree", needs("apricorn", 4, "chest", 1)),
    /**
     * Casino con el club de entrenadores Pokémon: hace falta CobbleCari, Caritech y la aldea a buen nivel. Pide el terminal
     * del club (que tiene que tener energía siempre), luz y un cartel.
     */
    CASINO("casino", 7, Profession.CROUPIER, "light", needs("club", 1, "light", 4, "sign", 1));

    /** Tamaño máximo al ampliar (cada nivel, +2 bloques de radio). */
    public static final int MAX_SIZE = 4;

    private final String id;
    private final int radius;
    private final Profession worker;
    private final String capacityGroup;
    private final Map<String, Integer> needs;

    /** Lo que pide, en el orden en que se escribe (el mensaje de «falta» enseña lo que hay en ese mismo orden). */
    private static Map<String, Integer> needs(Object... groupAndCount) {
        Map<String, Integer> needs = new LinkedHashMap<>();
        for (int i = 0; i < groupAndCount.length; i += 2) {
            needs.put((String) groupAndCount[i], (Integer) groupAndCount[i + 1]);
        }
        return needs;
    }

    BuildingType(String id, int radius, Profession worker, String capacityGroup, Map<String, Integer> needs) {
        this.id = id;
        this.radius = radius;
        this.worker = worker;
        this.capacityGroup = capacityGroup;
        this.needs = new LinkedHashMap<>(needs);
    }

    public String id() {
        return id;
    }

    /** Radio con el tamaño 1. */
    public int radius() {
        return radius;
    }

    /** Radio con ese tamaño (1 a 4): +2 bloques por nivel. */
    public int radius(int size) {
        return radius + 2 * (Math.max(1, Math.min(MAX_SIZE, size)) - 1);
    }

    /** Oficio que trabaja aquí, o {@code null}. */
    public Profession worker() {
        return worker;
    }

    public String capacityGroup() {
        return capacityGroup;
    }

    public Map<String, Integer> needs() {
        return needs;
    }

    /**
     * Máximo de su capacidad con ese tamaño, o {@code -1} si no tiene: la granja cuenta hasta 80 de tierra de cultivo por
     * tamaño (un campo de 9×9 con su agua cabe en el tamaño 1), la bonguriera 8 árboles de bonguri por tamaño y la
     * guardería 2 rediles por tamaño.
     */
    public int capacityCap(int size) {
        int s = Math.max(1, Math.min(MAX_SIZE, size));
        return switch (this) {
            case FARM -> 80 * s;
            case APRICORN_GROVE -> 8 * s;
            case NURSERY -> 2 * s;
            default -> -1;
        };
    }

    /** Si hace falta CobbleCari (Cobblemon) para declararla. */
    public boolean cobblemon() {
        return this == NURSERY || this == HUNTING_POST || this == APRICORN_GROVE || this == CASINO;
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

    /** Puesto de un oficio, o {@code null} si no necesita ninguno (sin oficio). */
    public static BuildingType workplaceOf(Profession profession) {
        for (BuildingType type : values()) {
            if (type.worker == profession) {
                return type;
            }
        }
        return null;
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
