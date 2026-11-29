package com.chicoestudioso.caricraft.core.challenge;

/**
 * Categoría del Desafío Dúo. Sube para siempre la primera vez que alguien del dúo entra en el Nether o en
 * el End, y nunca baja. Ver docs/CHALLENGE.md.
 */
public enum ChallengeTier {
    /** Superficie: crecimiento suave, con días de gracia al empezar y un techo de fuerza. */
    OVERWORLD("overworld"),
    /** Infierno: vida que crece de forma exponencial con el nivel, más efectos y mejor equipo. */
    NETHER("nether"),
    /** Fin: lo mismo, todavía más fuerte. */
    END("end");

    private final String id;

    ChallengeTier(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    /** Clave de traducción del nombre ({@code caricraft.challenge.tier.nether}). */
    public String key() {
        return "caricraft.challenge.tier." + id;
    }

    public static ChallengeTier of(int ordinal) {
        ChallengeTier[] values = values();
        return values[Math.max(0, Math.min(values.length - 1, ordinal))];
    }

    /** Categoría de una dimensión ({@code minecraft:the_nether}…), o {@code null} si no sube ninguna. */
    public static ChallengeTier ofDimension(String dimension) {
        return switch (dimension) {
            case "minecraft:the_nether" -> NETHER;
            case "minecraft:the_end" -> END;
            default -> null;
        };
    }
}
