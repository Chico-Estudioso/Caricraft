package com.chicoestudioso.caricraft.core.cobbleverse;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * Revisa el banco de CobbleDollars ({@code config/cobbledollars/bank.json}), que es la lista de lo que los mercaderes de
 * CobbleDollars compran a los jugadores. CobbleDollars trae de serie un banco que solo compra esmeraldas, mientras que el
 * modpack COBBLEVERSE trae uno con muchos objetos (monedas reliquia, curas, etc.). Si el servidor arranca con el de serie, no
 * se pueden vender las monedas reliquia y parece un fallo: aquí se detecta para avisar al operador. Java puro: solo mira el
 * texto del archivo, no lo cambia nunca.
 */
public final class CobbleDollarsBank {
    /** El único objeto que compra el banco de serie de CobbleDollars. */
    public static final String DEFAULT_ITEM = "minecraft:emerald";

    public enum Status {
        /** Banco con más cosas que esmeraldas: nada que avisar. */
        OK,
        /** No hay archivo (CobbleDollars usará su banco de serie). */
        MISSING,
        /** El archivo no se entiende como un banco de CobbleDollars. */
        UNREADABLE,
        /** El banco está vacío: los mercaderes no compran nada. */
        EMPTY,
        /** Solo compra esmeraldas: es el banco de serie, no el del COBBLEVERSE. */
        DEFAULT_ONLY
    }

    /** Lo que se ha visto: el estado y cuántos objetos compra el banco. */
    public record Report(Status status, int entries) {
        public boolean warn() {
            return status != Status.OK;
        }
    }

    private CobbleDollarsBank() {
    }

    /** Revisa el texto del {@code bank.json} ({@code null} si no existe). */
    public static Report inspect(String json) {
        if (json == null) {
            return new Report(Status.MISSING, 0);
        }
        JsonArray bank;
        try {
            JsonElement root = JsonParser.parseString(json);
            if (!root.isJsonObject()) {
                return new Report(Status.UNREADABLE, 0);
            }
            JsonObject object = root.getAsJsonObject();
            if (!object.has("bank") || !object.get("bank").isJsonArray()) {
                return new Report(Status.UNREADABLE, 0);
            }
            bank = object.getAsJsonArray("bank");
        } catch (RuntimeException e) {
            return new Report(Status.UNREADABLE, 0);
        }
        int entries = 0;
        boolean onlyEmerald = true;
        for (JsonElement element : bank) {
            if (!element.isJsonObject()) {
                continue;
            }
            JsonElement item = element.getAsJsonObject().get("item");
            if (item == null || !item.isJsonPrimitive()) {
                continue;
            }
            entries++;
            if (!DEFAULT_ITEM.equals(normalize(item.getAsString()))) {
                onlyEmerald = false;
            }
        }
        if (entries == 0) {
            return new Report(Status.EMPTY, 0);
        }
        return new Report(onlyEmerald ? Status.DEFAULT_ONLY : Status.OK, entries);
    }

    /** {@code emerald} y {@code minecraft:emerald} son lo mismo. */
    private static String normalize(String id) {
        String trimmed = id.trim();
        return trimmed.indexOf(':') < 0 ? "minecraft:" + trimmed : trimmed;
    }
}
