package com.chicoestudioso.caricraft.core.caritech;

/**
 * Almas de los mobs del Desafío Dúo y la poción arrojadiza que sale de cada una en el destilador de Caritech. Con 3 almas
 * sale la normal; con 6, la larga, y con 9, la de nivel II (si existen; si no, la mejor que haya).
 */
public enum SoulType {
    ZOMBIE("zombie", "minecraft:zombie", 0x5C8A4A, "strength", true, true),
    HUSK("husk", "minecraft:husk", 0xC2A66B, "fire_resistance", true, false),
    DROWNED("drowned", "minecraft:drowned", 0x3E9C9A, "water_breathing", true, false),
    SKELETON("skeleton", "minecraft:skeleton", 0xD9D9D9, "swiftness", true, true),
    STRAY("stray", "minecraft:stray", 0x9DBBC4, "slowness", true, true),
    SPIDER("spider", "minecraft:spider", 0x5B4A3E, "night_vision", true, false),
    CAVE_SPIDER("cave_spider", "minecraft:cave_spider", 0x1F5A63, "poison", true, true),
    WITCH("witch", "minecraft:witch", 0x6B3A8C, "healing", false, true),
    SLIME("slime", "minecraft:slime", 0x6FC05A, "leaping", true, true),
    ENDERMAN("enderman", "minecraft:enderman", 0x2A1A3A, "invisibility", true, false);

    /** Almas que gasta cada poción según la versión. */
    public static final int BASE = 3;
    public static final int LONG = 6;
    public static final int STRONG = 9;

    private final String id;
    private final String entity;
    private final int color;
    private final String potion;
    private final boolean hasLong;
    private final boolean hasStrong;

    SoulType(String id, String entity, int color, String potion, boolean hasLong, boolean hasStrong) {
        this.id = id;
        this.entity = entity;
        this.color = color;
        this.potion = potion;
        this.hasLong = hasLong;
        this.hasStrong = hasStrong;
    }

    public String id() {
        return id;
    }

    /** Id del objeto ({@code caricraft:soul_zombie}). */
    public String itemId() {
        return "caricraft:soul_" + id;
    }

    /** Tipo de entidad de Minecraft que la suelta. */
    public String entity() {
        return entity;
    }

    public int color() {
        return color;
    }

    /** Poción y almas que se gastan con {@code souls} almas: {@code null} si hay menos de 3. */
    public Brew brew(int souls) {
        if (souls >= STRONG && hasStrong) {
            return new Brew("minecraft:strong_" + potion, STRONG);
        }
        if (souls >= LONG && hasLong) {
            return new Brew("minecraft:long_" + potion, LONG);
        }
        if (souls >= BASE) {
            return new Brew("minecraft:" + potion, BASE);
        }
        return null;
    }

    public record Brew(String potion, int souls) {
    }

    public static SoulType byEntity(String entityId) {
        for (SoulType type : values()) {
            if (type.entity.equals(entityId)) {
                return type;
            }
        }
        return null;
    }

    public static SoulType byId(String id) {
        for (SoulType type : values()) {
            if (type.id.equals(id)) {
                return type;
            }
        }
        return null;
    }
}
