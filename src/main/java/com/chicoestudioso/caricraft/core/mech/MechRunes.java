package com.chicoestudioso.caricraft.core.mech;

import java.util.LinkedHashMap;
import java.util.Map;

/** Runas de color del Infusor mecánico: colorean el nombre de la herramienta y las partículas al golpear. */
public final class MechRunes {
    /** Color (RGB) de cada runa, en el orden en que salen en la app. */
    public static final Map<String, Integer> COLORS;

    static {
        Map<String, Integer> colors = new LinkedHashMap<>();
        colors.put("red", 0xFF4D4D);
        colors.put("orange", 0xFF9F1C);
        colors.put("gold", 0xFFD23F);
        colors.put("green", 0x4CD964);
        colors.put("cyan", 0x3EDBF0);
        colors.put("blue", 0x4D7CFF);
        colors.put("purple", 0xB15CFF);
        colors.put("pink", 0xFF6FB5);
        colors.put("white", 0xF2F2F2);
        COLORS = java.util.Collections.unmodifiableMap(colors);
    }

    private MechRunes() {
    }

    public static boolean valid(String id) {
        return id != null && COLORS.containsKey(id);
    }

    /** Color RGB de la runa, o -1 si no existe. */
    public static int color(String id) {
        Integer color = id == null ? null : COLORS.get(id);
        return color == null ? -1 : color;
    }
}
