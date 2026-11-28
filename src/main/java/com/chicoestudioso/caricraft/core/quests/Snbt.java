package com.chicoestudioso.caricraft.core.quests;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;

/**
 * Escritor mínimo de SNBT con el mismo estilo que guarda FTB Quests: compuestos de varias líneas
 * sangrados con tabuladores, claves ordenadas, {@code L} en los long y {@code d} en los double.
 *
 * <p>Valores admitidos: {@link Map} (compuesto), {@link List}, {@link String}, {@link Integer},
 * {@link Long}, {@link Double} y {@link Boolean}.
 */
public final class Snbt {
    private static final Pattern SIMPLE_KEY = Pattern.compile("[A-Za-z0-9._+\\-]+");

    private Snbt() {
    }

    public static String write(Map<String, ?> root) {
        StringBuilder out = new StringBuilder();
        writeCompound(out, root, 0);
        out.append('\n');
        return out.toString();
    }

    private static void writeValue(StringBuilder out, Object value, int depth) {
        if (value instanceof Map<?, ?> map) {
            @SuppressWarnings("unchecked")
            Map<String, ?> compound = (Map<String, ?>) map;
            if (isFlat(compound)) {
                writeInlineCompound(out, compound);
            } else {
                writeCompound(out, compound, depth);
            }
        } else if (value instanceof List<?> list) {
            writeList(out, list, depth);
        } else {
            writePrimitive(out, value);
        }
    }

    private static void writeCompound(StringBuilder out, Map<String, ?> compound, int depth) {
        if (compound.isEmpty()) {
            out.append("{ }");
            return;
        }
        out.append("{\n");
        for (Map.Entry<String, ?> entry : new TreeMap<>(compound).entrySet()) {
            indent(out, depth + 1);
            out.append(key(entry.getKey())).append(": ");
            writeValue(out, entry.getValue(), depth + 1);
            out.append('\n');
        }
        indent(out, depth);
        out.append('}');
    }

    private static void writeInlineCompound(StringBuilder out, Map<String, ?> compound) {
        if (compound.isEmpty()) {
            out.append("{ }");
            return;
        }
        out.append("{ ");
        boolean first = true;
        for (Map.Entry<String, ?> entry : new TreeMap<>(compound).entrySet()) {
            if (!first) {
                out.append(", ");
            }
            first = false;
            out.append(key(entry.getKey())).append(": ");
            writePrimitive(out, entry.getValue());
        }
        out.append(" }");
    }

    private static void writeList(StringBuilder out, List<?> list, int depth) {
        if (list.isEmpty()) {
            out.append("[ ]");
            return;
        }
        boolean nested = list.stream().anyMatch(v -> v instanceof Map<?, ?> || v instanceof List<?>);
        if (!nested) {
            out.append('[');
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) {
                    out.append(", ");
                }
                writePrimitive(out, list.get(i));
            }
            out.append(']');
            return;
        }
        out.append("[\n");
        for (Object value : list) {
            indent(out, depth + 1);
            if (value instanceof Map<?, ?> map) {
                @SuppressWarnings("unchecked")
                Map<String, ?> compound = (Map<String, ?>) map;
                writeCompound(out, compound, depth + 1);
            } else {
                writeValue(out, value, depth + 1);
            }
            out.append('\n');
        }
        indent(out, depth);
        out.append(']');
    }

    private static void writePrimitive(StringBuilder out, Object value) {
        switch (value) {
            case String s -> out.append(quote(s));
            case Boolean b -> out.append(b ? "true" : "false");
            case Integer i -> out.append(i);
            case Long l -> out.append(l).append('L');
            case Double d -> out.append(formatDouble(d)).append('d');
            case null -> throw new IllegalArgumentException("valor nulo en SNBT");
            default -> throw new IllegalArgumentException("tipo no admitido en SNBT: " + value.getClass());
        }
    }

    private static boolean isFlat(Map<String, ?> compound) {
        return compound.values().stream().noneMatch(v -> v instanceof Map<?, ?> || v instanceof List<?>);
    }

    private static String formatDouble(double d) {
        if (d == Math.rint(d) && Math.abs(d) < 1e9) {
            return (long) d + ".0";
        }
        return Double.toString(d);
    }

    static String key(String key) {
        return SIMPLE_KEY.matcher(key).matches() ? key : quote(key);
    }

    static String quote(String s) {
        StringBuilder out = new StringBuilder(s.length() + 2).append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> out.append("\\\"");
                case '\\' -> out.append("\\\\");
                case '\n' -> out.append("\\n");
                case '\t' -> out.append("\\t");
                default -> out.append(c);
            }
        }
        return out.append('"').toString();
    }

    private static void indent(StringBuilder out, int depth) {
        out.append("\t".repeat(depth));
    }
}
