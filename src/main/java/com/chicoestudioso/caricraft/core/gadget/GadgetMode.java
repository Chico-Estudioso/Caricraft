package com.chicoestudioso.caricraft.core.gadget;

/** Modos de los gadgets (ver {@link GadgetShapes} para la forma exacta de cada uno). */
public enum GadgetMode {
    /** Columna desde la cara pulsada hasta donde está el jugador. */
    BUILD_TO_ME("build_to_me"),
    /** Columna vertical: hacia arriba o abajo desde la cara de arriba o de abajo; centrada si se pulsa un lateral. */
    VERTICAL_COLUMN("vertical_column"),
    /** Fila horizontal: hacia donde mira la cara lateral, o hacia donde mira el jugador si se pulsa arriba o abajo. */
    HORIZONTAL_COLUMN("horizontal_column"),
    /** Muro vertical cuadrado, de cara al jugador. */
    VERTICAL_WALL("vertical_wall"),
    /** Suelo (muro horizontal) cuadrado. */
    HORIZONTAL_WALL("horizontal_wall"),
    /** Escalera en diagonal que sube hacia el jugador. */
    STAIRS("stairs"),
    /** Rejilla: como el muro de la cara pulsada, con huecos entre bloques. */
    GRID("grid"),
    /** Superficie: solo donde el bloque de detrás es igual que el pulsado (o cualquiera con «difuso»). */
    SURFACE("surface"),
    /** Caja de destrucción: profundidad, ancho y alto respecto a la cara pulsada. */
    BOX("box"),
    /** Copiar: dos esquinas marcan la zona. */
    COPY("copy"),
    /** Pegar la plantilla guardada. */
    PASTE("paste");

    private final String id;

    GadgetMode(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static GadgetMode byId(String id) {
        for (GadgetMode mode : values()) {
            if (mode.id.equals(id)) {
                return mode;
            }
        }
        return null;
    }
}
