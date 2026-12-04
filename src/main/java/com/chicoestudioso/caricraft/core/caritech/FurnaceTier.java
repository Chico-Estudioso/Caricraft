package com.chicoestudioso.caricraft.core.caritech;

/**
 * Niveles de los hornos de Caritech, de cobre a netherita. Cada nivel funde más rápido que el anterior y, con el módulo de
 * fábrica, tiene más líneas a la vez. Se sube de nivel con el kit del siguiente (sobre un horno normal, el de cobre).
 */
public enum FurnaceTier {
    COPPER("copper", 160, 3),
    IRON("iron", 120, 4),
    GOLD("gold", 80, 5),
    DIAMOND("diamond", 50, 6),
    EMERALD("emerald", 35, 7),
    OBSIDIAN("obsidian", 25, 7),
    NETHERITE("netherite", 10, 8);

    /** Ticks que tarda un horno normal en fundir un objeto (las recetas normales). */
    public static final int VANILLA_TICKS = 200;
    /** Líneas como mucho (las del horno de netherita con fábrica). */
    public static final int MAX_LANES = 8;

    private final String id;
    private final int ticks;
    private final int lanes;

    FurnaceTier(String id, int ticks, int lanes) {
        this.id = id;
        this.ticks = ticks;
        this.lanes = lanes;
    }

    public String id() {
        return id;
    }

    /** Ticks por objeto con una receta normal y sin módulos de velocidad (un horno normal tarda 200). */
    public int ticks() {
        return ticks;
    }

    /** Líneas que funden a la vez con el módulo de fábrica. */
    public int lanes() {
        return lanes;
    }

    /** Ticks de horno normal que avanza en cada tick (cobre ×1,25 … netherita ×20). */
    public double speed() {
        return VANILLA_TICKS / (double) ticks;
    }

    /** Nivel anterior ({@code null} en el de cobre: se hace sobre un horno normal). */
    public FurnaceTier previous() {
        return ordinal() == 0 ? null : values()[ordinal() - 1];
    }

    public FurnaceTier next() {
        return ordinal() == values().length - 1 ? null : values()[ordinal() + 1];
    }

    public static FurnaceTier of(String id) {
        for (FurnaceTier tier : values()) {
            if (tier.id.equals(id)) {
                return tier;
            }
        }
        return null;
    }

    public static FurnaceTier byOrdinal(int ordinal) {
        FurnaceTier[] all = values();
        return all[Math.max(0, Math.min(all.length - 1, ordinal))];
    }
}
