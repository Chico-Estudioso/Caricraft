package com.chicoestudioso.caricraft.core.mech;

/** Rareza de una estadística del Infusor mecánico, como en Brotato: gris, azul, morada y roja. */
public enum MechRarity {
    COMMON("common", 0xFFC8C8C8),
    RARE("rare", 0xFF4DA3FF),
    EPIC("epic", 0xFFB66DFF),
    LEGENDARY("legendary", 0xFFFF5252);

    private final String id;
    private final int color;

    MechRarity(String id, int color) {
        this.id = id;
        this.color = color;
    }

    public String id() {
        return id;
    }

    public int color() {
        return color;
    }

    public static MechRarity byId(String id) {
        for (MechRarity rarity : values()) {
            if (rarity.id.equals(id)) {
                return rarity;
            }
        }
        return null;
    }
}
