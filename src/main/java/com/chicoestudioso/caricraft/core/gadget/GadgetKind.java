package com.chicoestudioso.caricraft.core.gadget;

import java.util.List;

/**
 * Los cuatro gadgets de construcción de Caritech (de nivel único). Cada uno tiene sus modos; la energía se gasta por bloque.
 */
public enum GadgetKind {
    /** Pone bloques del material elegido en patrones (hacia mí, columnas, muros, suelo, escaleras, rejilla, superficie). */
    BUILDING("building", List.of(GadgetMode.BUILD_TO_ME, GadgetMode.VERTICAL_COLUMN, GadgetMode.HORIZONTAL_COLUMN,
            GadgetMode.VERTICAL_WALL, GadgetMode.HORIZONTAL_WALL, GadgetMode.STAIRS, GadgetMode.GRID, GadgetMode.SURFACE)),
    /** Cambia bloques por el material elegido. */
    EXCHANGING("exchanging", List.of(GadgetMode.SURFACE, GadgetMode.VERTICAL_COLUMN, GadgetMode.HORIZONTAL_COLUMN, GadgetMode.GRID)),
    /** Quita un bloque de bloques (sin soltar nada), con deshacer. */
    DESTRUCTION("destruction", List.of(GadgetMode.BOX)),
    /** Copia una zona entre dos esquinas y la pega donde se quiera, con los materiales del inventario. */
    COPY_PASTE("copy_paste", List.of(GadgetMode.COPY, GadgetMode.PASTE));

    private final String id;
    private final List<GadgetMode> modes;

    GadgetKind(String id, List<GadgetMode> modes) {
        this.id = id;
        this.modes = modes;
    }

    public String id() {
        return id;
    }

    public List<GadgetMode> modes() {
        return modes;
    }

    public GadgetMode defaultMode() {
        return modes.get(0);
    }

    public boolean allows(GadgetMode mode) {
        return modes.contains(mode);
    }

    public static GadgetKind byId(String id) {
        for (GadgetKind kind : values()) {
            if (kind.id.equals(id)) {
                return kind;
            }
        }
        return null;
    }
}
