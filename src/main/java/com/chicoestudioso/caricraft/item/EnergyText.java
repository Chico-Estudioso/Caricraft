package com.chicoestudioso.caricraft.item;

/** Cantidades de energía legibles: 12.345 E, 1,2 M E… (separador de miles con punto, como el resto del mod). */
public final class EnergyText {
    private EnergyText() {
    }

    public static String format(long energy) {
        if (energy >= 1_000_000) {
            return String.format(java.util.Locale.ROOT, "%.1f M", energy / 1_000_000.0).replace('.', ',');
        }
        return String.format(java.util.Locale.ROOT, "%,d", energy).replace(',', '.');
    }
}
