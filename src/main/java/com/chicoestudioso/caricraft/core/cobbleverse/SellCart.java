package com.chicoestudioso.caricraft.core.cobbleverse;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Pokémon marcados para vender en la pestaña Vender del CobbleCentro (del equipo o del PC) y la caja del PC que se está
 * mirando. Vive en el servidor mientras el jugador está conectado: el cliente solo pide marcar, desmarcar y vender.
 */
public final class SellCart {
    /** Cajas que se pueden mirar como mucho (las del PC de Cobblemon por defecto son 30). */
    public static final int MAX_BOXES = 100;

    public enum Toggle { MARKED, UNMARKED, FULL }

    private final Set<String> marked = new LinkedHashSet<>();
    private int box = -1;

    /**
     * Marca o desmarca un Pokémon. No deja marcar más de los que aún puede vender hoy ({@code left}).
     */
    public Toggle toggle(String pokemon, int left) {
        if (marked.remove(pokemon)) {
            return Toggle.UNMARKED;
        }
        if (marked.size() >= Math.max(0, left)) {
            return Toggle.FULL;
        }
        marked.add(pokemon);
        return Toggle.MARKED;
    }

    public boolean isMarked(String pokemon) {
        return marked.contains(pokemon);
    }

    /** Marcados, en el orden en que se marcaron. */
    public List<String> marked() {
        return List.copyOf(marked);
    }

    public int size() {
        return marked.size();
    }

    /** Quita los que ya no están (vendidos, soltados, enviados a una expedición…). */
    public void retain(Predicate<String> stillThere) {
        marked.removeIf(stillThere.negate());
    }

    /** Deja solo los primeros {@code left} (p. ej. si ha vendido otros desde otra pestaña). */
    public void trim(int left) {
        List<String> keep = new ArrayList<>(marked);
        marked.clear();
        marked.addAll(keep.subList(0, Math.min(keep.size(), Math.max(0, left))));
    }

    public void unmark(String pokemon) {
        marked.remove(pokemon);
    }

    public void clear() {
        marked.clear();
    }

    /** Caja del PC que está mirando, o -1 si está con el equipo. */
    public int box() {
        return box;
    }

    /** Elige la caja del PC que se enseña (-1 para volver al equipo). Sin cajas se queda en la 0 (la vista dirá que no hay). */
    public void showBox(int box, int boxes) {
        this.box = box < 0 ? -1 : Math.max(0, Math.min(box, Math.min(boxes, MAX_BOXES) - 1));
    }
}
