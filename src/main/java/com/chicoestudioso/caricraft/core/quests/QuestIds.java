package com.chicoestudioso.caricraft.core.quests;

import java.nio.charset.StandardCharsets;
import java.util.Locale;

/**
 * Ids estables de FTB Quests (16 cifras hexadecimales) derivados de una clave legible. Así, al
 * reinstalar o actualizar el libro, el progreso de los jugadores sigue apuntando a las mismas misiones.
 */
public final class QuestIds {
    /** Id que FTB Quests reserva para el propio archivo de misiones. */
    public static final long FILE_ID = 1L;

    private QuestIds() {
    }

    public static long id(String key) {
        long hash = 0xcbf29ce484222325L;
        for (byte b : ("caricraft/" + key).getBytes(StandardCharsets.UTF_8)) {
            hash ^= b & 0xff;
            hash *= 0x100000001b3L;
        }
        // Mezcla final (splitmix64) para repartir bien claves parecidas.
        hash = (hash ^ (hash >>> 30)) * 0xbf58476d1ce4e5b9L;
        hash = (hash ^ (hash >>> 27)) * 0x94d049bb133111ebL;
        hash = hash ^ (hash >>> 31);
        hash &= Long.MAX_VALUE;
        return hash < 2 ? hash + 2 : hash;
    }

    public static String hex(long id) {
        return String.format(Locale.ROOT, "%016X", id);
    }

    public static String hex(String key) {
        return hex(id(key));
    }
}
