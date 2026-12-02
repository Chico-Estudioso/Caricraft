package com.chicoestudioso.caricraft.core.gadget;

/**
 * Ajustes de un gadget (se guardan en el propio objeto). Todo se limita a sus rangos al crearlo, así que un valor raro del
 * cliente no rompe nada.
 *
 * @param mode      modo actual
 * @param range     alcance de 1 a {@link GadgetShapes#MAX_RANGE}
 * @param connected solo los bloques conectados al pulsado (superficie)
 * @param fuzzy     cualquier bloque cuenta como igual (superficie e intercambio)
 * @param width     ancho de la caja de destrucción
 * @param height    alto de la caja de destrucción
 * @param depth     profundidad de la caja de destrucción
 * @param rotation  giro al pegar, en cuartos de vuelta (0 a 3)
 */
public record GadgetSettings(GadgetMode mode, int range, boolean connected, boolean fuzzy, int width, int height, int depth,
                             int rotation) {
    public GadgetSettings {
        range = clamp(range, 1, GadgetShapes.MAX_RANGE);
        width = clamp(width, 1, GadgetShapes.MAX_RANGE);
        height = clamp(height, 1, GadgetShapes.MAX_RANGE);
        depth = clamp(depth, 1, GadgetShapes.MAX_DEPTH);
        rotation = Math.floorMod(rotation, 4);
    }

    public static GadgetSettings defaults(GadgetKind kind) {
        return new GadgetSettings(kind.defaultMode(), 5, true, false, 3, 3, 1, 0);
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(max, v));
    }

    public GadgetSettings withMode(GadgetMode value) {
        return new GadgetSettings(value, range, connected, fuzzy, width, height, depth, rotation);
    }

    public GadgetSettings withRange(int value) {
        return new GadgetSettings(mode, value, connected, fuzzy, width, height, depth, rotation);
    }

    public GadgetSettings withConnected(boolean value) {
        return new GadgetSettings(mode, range, value, fuzzy, width, height, depth, rotation);
    }

    public GadgetSettings withFuzzy(boolean value) {
        return new GadgetSettings(mode, range, connected, value, width, height, depth, rotation);
    }

    public GadgetSettings withBox(int w, int h, int d) {
        return new GadgetSettings(mode, range, connected, fuzzy, w, h, d, rotation);
    }

    public GadgetSettings withRotation(int value) {
        return new GadgetSettings(mode, range, connected, fuzzy, width, height, depth, value);
    }

    /**
     * Aplica un cambio pedido por el cliente ({@code clave}, {@code valor}). Devuelve los ajustes nuevos, o {@code null} si
     * no es válido para ese gadget.
     */
    public GadgetSettings apply(GadgetKind kind, String key, String value) {
        try {
            return switch (key) {
                case "mode" -> {
                    GadgetMode m = GadgetMode.byId(value);
                    yield m != null && kind.allows(m) ? withMode(m) : null;
                }
                case "range" -> withRange(Integer.parseInt(value));
                case "connected" -> withConnected(Boolean.parseBoolean(value));
                case "fuzzy" -> withFuzzy(Boolean.parseBoolean(value));
                case "width" -> withBox(Integer.parseInt(value), height, depth);
                case "height" -> withBox(width, Integer.parseInt(value), depth);
                case "depth" -> withBox(width, height, Integer.parseInt(value));
                case "rotation" -> withRotation(Integer.parseInt(value));
                default -> null;
            };
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
