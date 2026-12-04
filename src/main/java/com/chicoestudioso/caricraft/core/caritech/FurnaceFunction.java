package com.chicoestudioso.caricraft.core.caritech;

/**
 * Lo que hace un horno de Caritech según su módulo de función (solo cabe uno):
 * <ul>
 *     <li>{@link #FUEL}: sin módulo, funde un objeto cada vez con combustible, como un horno normal pero más rápido;</li>
 *     <li>{@link #FACTORY}: con el módulo de fábrica, funde en varias líneas a la vez con energía y sin combustible;</li>
 *     <li>{@link #GENERATOR}: con el módulo generador, no funde: quema el combustible y da energía.</li>
 * </ul>
 */
public enum FurnaceFunction {
    FUEL("fuel"),
    FACTORY("factory"),
    GENERATOR("generator");

    private final String id;

    FurnaceFunction(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static FurnaceFunction of(String id) {
        for (FurnaceFunction function : values()) {
            if (function.id.equals(id)) {
                return function;
            }
        }
        return FUEL;
    }

    public static FurnaceFunction byOrdinal(int ordinal) {
        FurnaceFunction[] all = values();
        return ordinal < 0 || ordinal >= all.length ? FUEL : all[ordinal];
    }
}
