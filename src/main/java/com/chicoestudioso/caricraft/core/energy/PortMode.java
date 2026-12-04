package com.chicoestudioso.caricraft.core.energy;

/**
 * Lo que hace una cara de una batería de Caritech: entra energía, sale energía (la empuja a lo que tenga al lado), las dos
 * cosas o nada. Con la llave inglesa se pasa de una a otra en este orden: entrada → salida → entrada y salida → nada → entrada.
 */
public enum PortMode {
    INPUT,
    OUTPUT,
    /** Entrada y salida: en una red de cables, la batería guarda lo que sobra y da lo que falta (ver {@link BatteryFlow}). */
    BOTH,
    NONE;

    /** El siguiente modo al tocar la cara con la llave inglesa. */
    public PortMode next() {
        return switch (this) {
            case INPUT -> OUTPUT;
            case OUTPUT -> BOTH;
            case BOTH -> NONE;
            case NONE -> INPUT;
        };
    }

    /** Si por esta cara le entra energía. */
    public boolean accepts() {
        return this == INPUT || this == BOTH;
    }

    /** Si por esta cara da energía. */
    public boolean gives() {
        return this == OUTPUT || this == BOTH;
    }

    /**
     * Caras de una batería de antes (o recién puesta): sale por la cara {@code front} y entra por las otras cinco. Los índices
     * son los de las direcciones de Minecraft (abajo, arriba, norte, sur, oeste, este).
     */
    public static PortMode[] withOutput(int front) {
        PortMode[] modes = new PortMode[6];
        for (int i = 0; i < modes.length; i++) {
            modes[i] = i == front ? OUTPUT : INPUT;
        }
        return modes;
    }
}
