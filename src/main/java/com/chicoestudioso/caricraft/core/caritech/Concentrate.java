package com.chicoestudioso.caricraft.core.caritech;

/**
 * Concentrados de mena del procesador de Caritech. Una mena entera (con toque de seda) da 2; un mineral en bruto, 1. Se
 * venden al Técnico de Caritech: {@code units} concentrados valen {@code emeralds} esmeraldas, y en Carins lo mismo al
 * precio de venta de la esmeralda de la Tienda Élite.
 */
public enum Concentrate {
    COAL("coal", 0x3A3A3A, "coal", null, 6, 1),
    COPPER("copper", 0xE07A45, "copper", "copper", 4, 1),
    IRON("iron", 0xD8AF93, "iron", "iron", 2, 1),
    GOLD("gold", 0xF5D140, "gold", "gold", 1, 1),
    LAPIS("lapis", 0x2F5FD0, "lapis", null, 2, 1),
    REDSTONE("redstone", 0xD0281C, "redstone", null, 3, 1),
    QUARTZ("quartz", 0xEAE2D6, "quartz", null, 2, 1),
    EMERALD("emerald", 0x2ED16E, "emerald", null, 1, 1),
    DIAMOND("diamond", 0x5FE2DE, "diamond", null, 1, 4),
    NETHERITE("netherite", 0x5A3F38, "netherite_scrap", null, 1, 10);

    private final String id;
    private final int color;
    private final String oreTag;
    private final String rawTag;
    private final int units;
    private final int emeralds;

    Concentrate(String id, int color, String oreTag, String rawTag, int units, int emeralds) {
        this.id = id;
        this.color = color;
        this.oreTag = oreTag;
        this.rawTag = rawTag;
        this.units = units;
        this.emeralds = emeralds;
    }

    public String id() {
        return id;
    }

    /** Id del objeto ({@code caricraft:concentrate_iron}). */
    public String itemId() {
        return "caricraft:concentrate_" + id;
    }

    public int color() {
        return color;
    }

    /** Etiqueta común de las menas ({@code c:ores/<x>}). */
    public String oreTag() {
        return "c:ores/" + oreTag;
    }

    /** Etiqueta común del mineral en bruto ({@code c:raw_materials/<x>}), o {@code null} si no tiene. */
    public String rawTag() {
        return rawTag == null ? null : "c:raw_materials/" + rawTag;
    }

    /** Concentrados que pide el técnico por {@link #emeralds()} esmeraldas. */
    public int units() {
        return units;
    }

    public int emeralds() {
        return emeralds;
    }

    /** Carins por {@code count} concentrados al precio de venta de la esmeralda (redondeado hacia abajo). */
    public long carins(int count, long emeraldSellPrice) {
        return Math.max(0, (long) count * emeralds * emeraldSellPrice / units);
    }

    public static Concentrate byId(String id) {
        for (Concentrate c : values()) {
            if (c.id.equals(id)) {
                return c;
            }
        }
        return null;
    }
}
