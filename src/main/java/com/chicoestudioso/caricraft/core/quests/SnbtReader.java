package com.chicoestudioso.caricraft.core.quests;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lector mínimo de SNBT (el de FTB Quests y el de Minecraft): compuestos con entradas separadas por
 * comas o saltos de línea, listas (también {@code [I; …]}), cadenas con comillas dobles o simples,
 * números con sufijo ({@code b s l f d}) y {@code true}/{@code false}.
 *
 * <p>Devuelve {@link Map} (compuesto), {@link List}, {@link String}, {@link BigDecimal} y {@link Boolean}.
 */
public final class SnbtReader {
    private final String text;
    private int pos;

    private SnbtReader(String text) {
        this.text = text;
    }

    public static Object read(String text) {
        SnbtReader reader = new SnbtReader(text);
        Object value = reader.value();
        reader.skip();
        if (reader.pos != text.length()) {
            throw reader.error("texto sobrante");
        }
        return value;
    }

    private Object value() {
        skip();
        if (pos >= text.length()) {
            throw error("fin inesperado");
        }
        char c = text.charAt(pos);
        if (c == '{') {
            return compound();
        }
        if (c == '[') {
            return list();
        }
        if (c == '"' || c == '\'') {
            return string();
        }
        return bare();
    }

    private Map<String, Object> compound() {
        pos++;
        Map<String, Object> map = new LinkedHashMap<>();
        while (true) {
            skip();
            if (pos >= text.length()) {
                throw error("compuesto sin cerrar");
            }
            if (text.charAt(pos) == '}') {
                pos++;
                return map;
            }
            String key = text.charAt(pos) == '"' || text.charAt(pos) == '\'' ? string() : token();
            skip();
            if (pos >= text.length() || text.charAt(pos) != ':') {
                throw error("se esperaba ':'");
            }
            pos++;
            map.put(key, value());
        }
    }

    private List<Object> list() {
        pos++;
        skip();
        if (pos + 1 < text.length() && "BIL".indexOf(text.charAt(pos)) >= 0 && text.charAt(pos + 1) == ';') {
            pos += 2;
        }
        List<Object> list = new ArrayList<>();
        while (true) {
            skip();
            if (pos >= text.length()) {
                throw error("lista sin cerrar");
            }
            if (text.charAt(pos) == ']') {
                pos++;
                return list;
            }
            list.add(value());
        }
    }

    private String string() {
        char quote = text.charAt(pos++);
        StringBuilder out = new StringBuilder();
        while (pos < text.length()) {
            char c = text.charAt(pos++);
            if (c == quote) {
                return out.toString();
            }
            if (c == '\\' && pos < text.length()) {
                char next = text.charAt(pos++);
                out.append(switch (next) {
                    case 'n' -> '\n';
                    case 't' -> '\t';
                    default -> next;
                });
            } else {
                out.append(c);
            }
        }
        throw error("cadena sin cerrar");
    }

    private Object bare() {
        String token = token();
        if (token.equals("true")) {
            return Boolean.TRUE;
        }
        if (token.equals("false")) {
            return Boolean.FALSE;
        }
        String number = token;
        char last = Character.toLowerCase(number.charAt(number.length() - 1));
        if ("bslfd".indexOf(last) >= 0 && number.length() > 1) {
            number = number.substring(0, number.length() - 1);
        }
        try {
            return new BigDecimal(number);
        } catch (NumberFormatException e) {
            return token;
        }
    }

    private String token() {
        int start = pos;
        while (pos < text.length()) {
            char c = text.charAt(pos);
            if (Character.isWhitespace(c) || c == ',' || c == ':' || c == ']' || c == '}' || c == '[' || c == '{') {
                break;
            }
            pos++;
        }
        if (start == pos) {
            throw error("se esperaba un valor");
        }
        return text.substring(start, pos);
    }

    private void skip() {
        while (pos < text.length() && (Character.isWhitespace(text.charAt(pos)) || text.charAt(pos) == ',')) {
            pos++;
        }
    }

    private IllegalArgumentException error(String message) {
        return new IllegalArgumentException("SNBT: " + message + " en la posición " + pos);
    }
}
