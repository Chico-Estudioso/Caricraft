package com.chicoestudioso.caricraft.core.energy;

/**
 * Lo que hace una cara de una batería de Caritech: entra energía, sale energía (la empuja a lo que tenga al lado) o nada.
 * Con la llave inglesa se pasa de una a otra en este orden: entrada → salida → nada → entrada.
 */
public enum PortMode {
    INPUT,
    OUTPUT,
    NONE;

    /** El siguiente modo al tocar la cara con la llave inglesa. */
    public PortMode next() {
        return switch (this) {
            case INPUT -> OUTPUT;
            case OUTPUT -> NONE;
            case NONE -> INPUT;
        };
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
