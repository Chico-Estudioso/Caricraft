package com.chicoestudioso.caricraft.core.company;

import java.util.Random;

/**
 * Forma de ser de un compañero, fija y sacada de su semilla. Cambia lo que le gusta: a quien es bromista le hacen gracia
 * los chistes, a quien es tímido le cuestan los abrazos, quien es gruñón no está para bromas…
 */
public enum Personality {
    FRIENDLY("friendly"),
    FUNNY("funny"),
    SHY("shy"),
    GRUMPY("grumpy"),
    FLIRTY("flirty"),
    CONFIDENT("confident");

    private final String id;

    Personality(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    /** Clave de traducción del nombre («caricraft.company.personality.funny»). */
    public String key() {
        return "caricraft.company.personality." + id;
    }

    public static Personality of(long seed) {
        Personality[] values = values();
        return values[new Random(seed ^ 0x5EED_F00DL).nextInt(values.length)];
    }

    /** Lo que suma o resta a la probabilidad de que salga bien cada interacción. */
    public double modifier(Interaction interaction) {
        return switch (this) {
            case FRIENDLY -> switch (interaction) {
                case CHAT -> 0.10;
                case GREET, COMPLIMENT -> 0.05;
                case HUG -> 0.15;
                case FLIRT -> -0.05;
                default -> 0;
            };
            case FUNNY -> switch (interaction) {
                case JOKE -> 0.25;
                case CHAT -> 0.05;
                case COMPLIMENT -> -0.05;
                default -> 0;
            };
            case SHY -> switch (interaction) {
                case GREET, COMPLIMENT -> 0.10;
                case CHAT, JOKE -> -0.05;
                case HUG -> -0.15;
                case FLIRT, KISS -> -0.10;
            };
            case GRUMPY -> switch (interaction) {
                case CHAT, GREET, HUG -> -0.10;
                case JOKE -> -0.25;
                case COMPLIMENT, FLIRT, KISS -> -0.05;
            };
            case FLIRTY -> switch (interaction) {
                case FLIRT -> 0.25;
                case KISS -> 0.15;
                case COMPLIMENT -> 0.10;
                default -> 0;
            };
            case CONFIDENT -> switch (interaction) {
                case COMPLIMENT -> 0.20;
                case JOKE -> 0.05;
                default -> 0;
            };
        };
    }
}
