package com.chicoestudioso.caricraft.core.company;

import java.util.Random;

/**
 * Aspecto de un compañero, sacado de su semilla: tono de piel, pelo, ojos y ropa. Las skins se pintan en el cliente a
 * partir de esto (no hay imágenes de nadie: todas son nuestras y salen del código). El oficio cambia la ropa.
 */
public record Look(int skin, int hair, int hairStyle, int eyes, int shirt, int pants, int shoes, boolean freckles) {
    /** Tonos de piel (ARGB). */
    public static final int[] SKINS = {0xFFF6D7C3, 0xFFEFC3A4, 0xFFD9A07A, 0xFFB97A56, 0xFF8D5A3B, 0xFF5E3A24};
    /** Colores de pelo. */
    public static final int[] HAIRS = {0xFF2B1B10, 0xFF4A2E1A, 0xFF7A4A24, 0xFFB5823B, 0xFFE3C27A, 0xFF9C3A1E, 0xFF1C1C22, 0xFFB8B8B8};
    /** Estilos de pelo: 0 rapado, 1 corto, 2 media melena, 3 melena larga, 4 coleta. */
    public static final int HAIR_STYLES = 5;
    public static final int[] EYES = {0xFF3B2414, 0xFF2F5D8A, 0xFF3E7A3A, 0xFF6B4A2B};
    /** Camisas sin oficio. */
    public static final int[] SHIRTS = {0xFFC0392B, 0xFF2980B9, 0xFF27AE60, 0xFF8E44AD, 0xFFF39C12, 0xFF16A085, 0xFFD35400, 0xFF7F8C8D,
            0xFFE84393, 0xFF34495E};
    public static final int[] PANTS = {0xFF2C3E50, 0xFF5D4037, 0xFF37474F, 0xFF1B4F72, 0xFF4E342E, 0xFF263238};
    public static final int[] SHOES = {0xFF3E2723, 0xFF212121, 0xFF4E342E, 0xFF5D4037};

    /**
     * Aspecto de un hijo: sale de su semilla, pero la piel, el pelo y los ojos pueden venir del padre o madre compañero
     * ({@code parentSeed}, 0 si no hay).
     */
    public static Look child(long seed, boolean female, long parentSeed) {
        Look own = of(seed, female);
        if (parentSeed == 0) {
            return own;
        }
        Look parent = of(parentSeed, false); // piel, pelo y ojos no dependen del género
        Random random = new Random(seed ^ parentSeed);
        int skin = random.nextBoolean() ? parent.skin : own.skin;
        int hair = random.nextInt(3) > 0 ? parent.hair : own.hair;
        int eyes = random.nextBoolean() ? parent.eyes : own.eyes;
        return new Look(skin, hair, own.hairStyle, eyes, own.shirt, own.pants, own.shoes, own.freckles || parent.freckles && random.nextBoolean());
    }

    public static Look of(long seed, boolean female) {
        Random random = new Random(seed);
        int skin = random.nextInt(SKINS.length);
        int hair = random.nextInt(HAIRS.length - 1); // el gris, poco
        if (random.nextInt(12) == 0) {
            hair = HAIRS.length - 1;
        }
        int style = female ? 2 + random.nextInt(3) : random.nextInt(3);
        return new Look(skin, hair, style, random.nextInt(EYES.length), random.nextInt(SHIRTS.length), random.nextInt(PANTS.length),
                random.nextInt(SHOES.length), random.nextInt(4) == 0);
    }

    public int skinColor() {
        return SKINS[skin];
    }

    public int hairColor() {
        return HAIRS[hair];
    }

    public int eyeColor() {
        return EYES[eyes];
    }

    /** Camisa según el oficio (o la suya si no tiene). */
    public int shirtColor(Profession profession) {
        return switch (profession) {
            case FARMER -> 0xFFE9D8A6;     // camisa clara (con peto vaquero encima)
            case LUMBERJACK -> 0xFFB03A2E; // cuadros rojos
            case GATHERER -> 0xFF6A994E;   // chaleco verde
            case FISHER -> 0xFF457B9D;     // chubasquero azul
            case GUARD -> 0xFF8D99AE;      // cota de malla
            case MINER -> 0xFF5C5148;      // camisa de faena
            case MERCHANT -> 0xFF7B2D8E;   // túnica morada
            case BANKER -> 0xFF1F2937;     // traje oscuro (con camisa blanca y corbata)
            case MILLER -> 0xFFC9B48A;     // camisa de lino (con delantal enharinado)
            case QUARRYMAN -> 0xFF8A8F94;  // blusón gris de cantero
            case NURSERY -> 0xFFF4A6C8;    // bata rosa
            case HUNTER -> 0xFF4E5D2F;     // chaqueta de caza
            case APRICORN -> 0xFFE76F51;   // delantal de recolector
            case CROUPIER -> 0xFF7F1D1D;   // chaleco granate de crupier
            case NONE -> SHIRTS[shirt];
        };
    }

    public int pantsColor(Profession profession) {
        return switch (profession) {
            case FARMER -> 0xFF3A5A8C;     // peto vaquero
            case GUARD -> 0xFF4A4E69;
            case MINER -> 0xFF3B3B3B;
            case BANKER, CROUPIER -> 0xFF1F2937;
            case MILLER -> 0xFF6B4F2E;
            default -> PANTS[pants];
        };
    }

    public int shoeColor() {
        return SHOES[shoes];
    }
}
