package com.chicoestudioso.caricraft.core.energy;

/**
 * Lo que cuenta alrededor del generador termoeléctrico: puntos de calor o de frío por bloque. El servidor mira los 26
 * bloques que lo rodean y suma. El termoeléctrico rinde según el lado que menos tenga, así que hay que equilibrar los dos.
 *
 * <p>El hielo normal se derrite junto a la lava (por la luz); el compacto y el azul no, y valen más. En el Nether no se
 * puede poner agua: hace falta hielo azul.</p>
 */
public enum HeatSource {
    LAVA_SOURCE(4, 0),
    LAVA_FLOWING(1, 0),
    MAGMA_BLOCK(2, 0),
    FIRE(1, 0),
    SOUL_FIRE(2, 0),
    CAMPFIRE(1, 0),
    SOUL_CAMPFIRE(2, 0),
    WATER_SOURCE(0, 2),
    WATER_FLOWING(0, 1),
    ICE(0, 1),
    SNOW_BLOCK(0, 1),
    POWDER_SNOW(0, 2),
    PACKED_ICE(0, 3),
    BLUE_ICE(0, 6);

    private final int heat;
    private final int cold;

    HeatSource(int heat, int cold) {
        this.heat = heat;
        this.cold = cold;
    }

    /** Puntos de calor que da este bloque. */
    public int heat() {
        return heat;
    }

    /** Puntos de frío que da este bloque. */
    public int cold() {
        return cold;
    }
}
