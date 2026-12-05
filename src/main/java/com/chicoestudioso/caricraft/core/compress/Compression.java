package com.chicoestudioso.caricraft.core.compress;

import java.util.List;

/**
 * Bloques comprimidos de Caricraft (al estilo de los mods de compresión): 9 bloques de un nivel hacen 1 del siguiente, hasta
 * el nivel {@link #TIERS}, y 1 se deshace en 9 del anterior. Java puro: qué bloques hay, sus ids y las cuentas.
 *
 * <p>Los recursos (modelos, recetas, botín, nombres) los genera {@code tools/compressed_blocks.py} con la misma lista.</p>
 */
public final class Compression {
    /** Niveles por bloque: el 9 guarda 9^9 = 387.420.489 bloques. */
    public static final int TIERS = 9;

    /** Bloques de Minecraft que se comprimen, en el orden de la pestaña del modo creativo. */
    public static final List<String> BASES = List.of(
            "cobblestone", "stone", "cobbled_deepslate", "deepslate", "andesite", "diorite", "granite", "tuff", "calcite",
            "dirt", "gravel", "sand", "red_sand", "clay", "snow_block",
            "netherrack", "soul_sand", "soul_soil", "blackstone", "basalt",
            "end_stone", "obsidian");

    private static final String[] ROMAN = {"I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX"};

    private Compression() {
    }

    /** Id (sin espacio de nombres) del bloque comprimido de ese nivel: {@code compressed_cobblestone_3}. */
    public static String id(String base, int tier) {
        checkTier(tier);
        return "compressed_" + base + "_" + tier;
    }

    /** Cuántos bloques originales guarda un bloque de ese nivel (9 elevado al nivel). */
    public static long blocks(int tier) {
        checkTier(tier);
        long n = 1;
        for (int i = 0; i < tier; i++) {
            n *= 9;
        }
        return n;
    }

    /** El nivel en números romanos (I … IX), como sale en el nombre. */
    public static String roman(int tier) {
        checkTier(tier);
        return ROMAN[tier - 1];
    }

    /** Dureza: la del bloque original y un 50 % más por nivel (el IX tarda 5,5 veces más en romperse). */
    public static float hardness(float base, int tier) {
        checkTier(tier);
        return base * (1.0F + 0.5F * tier);
    }

    /** Resistencia a explosiones: la del original multiplicada por (nivel + 1), sin pasar de la de la roca madre. */
    public static float resistance(float base, int tier) {
        checkTier(tier);
        return Math.min(3_600_000.0F, base * (tier + 1));
    }

    /** Lo que se multiplica el color del bloque en el cliente (1 = igual): cada nivel lo oscurece un 4 %. */
    public static float shade(int tier) {
        checkTier(tier);
        return 1.0F - 0.04F * tier;
    }

    /** Número con espacios cada tres cifras ({@code 387 420 489}): se lee igual en español y en inglés. */
    public static String group(long value) {
        String digits = Long.toString(Math.abs(value));
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < digits.length(); i++) {
            if (i > 0 && (digits.length() - i) % 3 == 0) {
                out.append(' ');
            }
            out.append(digits.charAt(i));
        }
        return value < 0 ? "-" + out : out.toString();
    }

    private static void checkTier(int tier) {
        if (tier < 1 || tier > TIERS) {
            throw new IllegalArgumentException("Nivel de compresión fuera de rango: " + tier);
        }
    }
}
