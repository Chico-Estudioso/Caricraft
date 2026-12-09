package com.chicoestudioso.caricraft.core.ranch;

import java.util.Locale;

/**
 * Reloj de la crianza de un rancho con Cobbreeding, sin Minecraft: cuánto falta para el próximo huevo y cuántos tendrá al
 * ponerse al día. Cobbreeding apunta el tick de juego en que empezó a contar ({@code started}, -1 si no cría) y los ticks
 * que pide el huevo siguiente ({@code required}); cuando el rancho vuelve a funcionar recupera el tiempo perdido: pone un
 * huevo por cada {@code required} cumplido (cada uno con un tiempo nuevo al azar) mientras quede hueco.
 */
public final class BreedingClock {
    /** Ranchos que puede vincular cada jugador en el CobbleCentro. */
    public static final int MAX_LINKS = 8;
    /** No cría: desactivado, sin pareja compatible o sin datos de cuándo empezó. */
    public static final long STOPPED = -1;
    /** Todos los huecos llenos: hasta que se saque un huevo no pone más. */
    public static final long FULL = -2;

    private BreedingClock() {
    }

    /**
     * Ticks que faltan para el próximo huevo, {@link #STOPPED} o {@link #FULL}. Con el rancho parado (descargado) sigue
     * contando: al cargarse se pone al día.
     */
    public static long nextEgg(long started, int required, long now, int eggs, int capacity) {
        if (started < 0 || required <= 0) {
            return STOPPED;
        }
        if (capacity > 0 && eggs >= capacity) {
            return FULL;
        }
        return Math.max(0, required - Math.max(0, now - started));
    }

    /**
     * Huevos que tendrá cuando se ponga al día: el primero al cumplir {@code required} y uno más por cada {@code average}
     * (la media de los tiempos al azar), sin pasar de {@code capacity}.
     */
    public static int caughtUp(int eggs, int capacity, long started, int required, long now, int average) {
        if (started < 0 || required <= 0 || eggs >= capacity) {
            return eggs;
        }
        long elapsed = now - started;
        if (elapsed < required) {
            return eggs;
        }
        long more = 1 + (average > 0 ? (elapsed - required) / average : 0);
        return (int) Math.min(capacity, eggs + more);
    }

    /** Media de los tiempos de crianza al azar (entre {@code min} y {@code max} ticks). */
    public static int average(int min, int max) {
        return Math.max(1, (Math.max(0, min) + Math.max(min, max)) / 2);
    }

    /** Cuántos IVs son perfectos (31); los desconocidos ({@code < 0}) no cuentan. */
    public static int perfectIvs(int[] ivs) {
        int perfect = 0;
        for (int iv : ivs) {
            if (iv >= 31) {
                perfect++;
            }
        }
        return perfect;
    }

    /** Suma de los IVs conocidos (sobre 186). */
    public static int ivTotal(int[] ivs) {
        int total = 0;
        for (int iv : ivs) {
            total += Math.max(0, iv);
        }
        return total;
    }

    /** «m:ss» o «h:mm:ss» de unos ticks (20 por segundo). */
    public static String clock(long ticks) {
        long seconds = Math.max(0, ticks) / 20;
        long h = seconds / 3600;
        long m = seconds % 3600 / 60;
        long s = seconds % 60;
        return h > 0 ? String.format(Locale.ROOT, "%d:%02d:%02d", h, m, s) : String.format(Locale.ROOT, "%d:%02d", m, s);
    }

    /**
     * Un rancho vinculado: dimensión y posición del bloque de abajo del redil.
     */
    public record Link(String dimension, int x, int y, int z) {
        public String key() {
            return dimension + "|" + x + "|" + y + "|" + z;
        }

        /** La clave de {@link #key()}, o {@code null} si no lo es. */
        public static Link parse(String key) {
            if (key == null) {
                return null;
            }
            String[] parts = key.split("\\|");
            if (parts.length != 4 || parts[0].isEmpty()) {
                return null;
            }
            try {
                return new Link(parts[0], Integer.parseInt(parts[1]), Integer.parseInt(parts[2]), Integer.parseInt(parts[3]));
            } catch (NumberFormatException e) {
                return null;
            }
        }
    }
}
