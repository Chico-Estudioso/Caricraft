package com.chicoestudioso.caricraft.core.quests;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Huella del <b>contenido</b> de un libro de FTB Quests, no de su texto. FTB Quests reescribe los
 * archivos al guardar con su propio formato (otra sangría, el número de unidades de las recompensas
 * fuera del objeto, {@code order_index} renumerado dentro de cada grupo, objetos de mods ausentes
 * envueltos en {@code ftbquests:missing_item}…). Nada de eso cuenta como edición; cambiar un texto,
 * una tarea o añadir una misión sí.
 *
 * <p>Las cantidades de los objetos no entran en la huella: FTB las guarda aparte en las recompensas y
 * las pierde al envolver un objeto de un mod ausente (solo guarda su id). Cambiar solo una cantidad no
 * cuenta, por tanto, como edición.
 */
public final class QuestBookFingerprint {
    private static final String MISSING = "ftbquests:missing_item";

    private QuestBookFingerprint() {
    }

    /**
     * @param files ruta relativa ({@code /}) → contenido de cada {@code .snbt} del libro
     * @throws IllegalArgumentException si algún archivo no es SNBT válido
     */
    public static String of(Map<String, String> files) {
        StringBuilder canonical = new StringBuilder();
        for (Map.Entry<String, String> file : new TreeMap<>(files).entrySet()) {
            if (!file.getKey().endsWith(".snbt")) {
                continue;
            }
            Object tree = normalize(SnbtReader.read(file.getValue()), true);
            canonical.append(file.getKey()).append('=');
            write(canonical, tree);
            canonical.append('\n');
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(canonical.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Object normalize(Object value, boolean root) {
        if (value instanceof Map<?, ?> raw) {
            Map<String, Object> map = new LinkedHashMap<>();
            raw.forEach((k, v) -> map.put((String) k, v));
            if (root) {
                map.remove("order_index");
            }
            Object missing = missingItem(map);
            if (missing != null) {
                map.clear();
                map.put("id", missing);
            }
            // Unidades de un objeto: fuera de la huella (ver la nota de la clase).
            if (map.get("item") instanceof Map<?, ?> item) {
                Map<String, Object> copy = new LinkedHashMap<>();
                item.forEach((k, v) -> copy.put((String) k, v));
                copy.remove("count");
                map.put("item", copy);
                map.remove("count");
            }
            Map<String, Object> out = new TreeMap<>();
            map.forEach((k, v) -> out.put(k, normalize(v, false)));
            return out;
        }
        if (value instanceof List<?> list) {
            return list.stream().map(v -> normalize(v, false)).toList();
        }
        if (value instanceof Boolean b) {
            return b ? BigDecimal.ONE : BigDecimal.ZERO;
        }
        return value;
    }

    private static Object missingItem(Map<String, Object> map) {
        if (MISSING.equals(map.get("id")) && map.get("components") instanceof Map<?, ?> components) {
            Object original = components.get(MISSING);
            if (original instanceof String s) {
                // FTB guarda «3x mod:objeto» cuando había más de una unidad.
                return s.replaceFirst("^\\d+x ", "");
            }
            if (original instanceof Map<?, ?> stack && stack.get("id") instanceof String s) {
                return s;
            }
        }
        return null;
    }

    private static void write(StringBuilder out, Object value) {
        if (value instanceof Map<?, ?> map) {
            out.append('{');
            map.forEach((k, v) -> {
                out.append(Snbt.quote((String) k)).append(':');
                write(out, v);
                out.append(',');
            });
            out.append('}');
        } else if (value instanceof List<?> list) {
            out.append('[');
            list.forEach(v -> {
                write(out, v);
                out.append(',');
            });
            out.append(']');
        } else if (value instanceof BigDecimal number) {
            out.append(number.signum() == 0 ? "0" : number.stripTrailingZeros().toPlainString());
        } else {
            out.append(Snbt.quote(String.valueOf(value)));
        }
    }
}
