package com.chicoestudioso.caricraft.core.ballbag;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.BiPredicate;

/**
 * Contenido de la mochila de Poké Balls: cuántas hay de cada tipo, en el orden en que entraron, y cuál está elegida para
 * lanzar o sacar. No tiene límite: cada tipo llega hasta {@link Long#MAX_VALUE}. Java puro e inmutable; el tipo {@code K} es lo
 * que identifica cada clase de bola (en el juego, la propia bola) y quien llama dice cuándo dos son la misma.
 *
 * @param <K> lo que identifica cada tipo de bola
 */
public final class BallLedger<K> {
    /** Un tipo de bola y cuántas hay (siempre más de 0). */
    public record Entry<K>(K key, long count) {
    }

    /** Resultado de meter o sacar: cómo queda la mochila y cuántas bolas se han movido. */
    public record Change<K>(BallLedger<K> ledger, long moved) {
    }

    private static final BallLedger<?> EMPTY = new BallLedger<>(List.of(), 0);

    private final List<Entry<K>> entries;
    private final int selected;

    private BallLedger(List<Entry<K>> entries, int selected) {
        this.entries = entries;
        this.selected = selected;
    }

    @SuppressWarnings("unchecked")
    public static <K> BallLedger<K> empty() {
        return (BallLedger<K>) EMPTY;
    }

    /** Mochila con esos tipos. Quita los que no tienen bolas y deja la elegida dentro de la lista. */
    public static <K> BallLedger<K> of(List<Entry<K>> entries, int selected) {
        List<Entry<K>> kept = new ArrayList<>();
        for (Entry<K> e : entries) {
            if (e != null && e.key() != null && e.count() > 0) {
                kept.add(e);
            }
        }
        if (kept.isEmpty()) {
            return empty();
        }
        return new BallLedger<>(Collections.unmodifiableList(kept), clamp(selected, kept.size()));
    }

    public List<Entry<K>> entries() {
        return entries;
    }

    public int selected() {
        return selected;
    }

    public boolean isEmpty() {
        return entries.isEmpty();
    }

    public int types() {
        return entries.size();
    }

    /** El tipo elegido, si hay alguno. */
    public Optional<Entry<K>> selectedEntry() {
        return entries.isEmpty() ? Optional.empty() : Optional.of(entries.get(selected));
    }

    /** Total de bolas (sin pasarse de {@link Long#MAX_VALUE}). */
    public long total() {
        long sum = 0;
        for (Entry<K> e : entries) {
            sum = saturatedAdd(sum, e.count());
        }
        return sum;
    }

    /** Posición de ese tipo, o -1. */
    public int indexOf(K key, BiPredicate<K, K> same) {
        for (int i = 0; i < entries.size(); i++) {
            if (same.test(entries.get(i).key(), key)) {
                return i;
            }
        }
        return -1;
    }

    /** Cuántas hay de ese tipo. */
    public long count(K key, BiPredicate<K, K> same) {
        int i = indexOf(key, same);
        return i < 0 ? 0 : entries.get(i).count();
    }

    /**
     * Mete {@code amount} bolas de ese tipo. Un tipo nuevo va al final; si la mochila estaba vacía, queda elegido. Solo se
     * queda fuera lo que pasaría de {@link Long#MAX_VALUE} en ese tipo.
     */
    public Change<K> insert(K key, long amount, BiPredicate<K, K> same) {
        if (key == null || amount <= 0) {
            return new Change<>(this, 0);
        }
        List<Entry<K>> next = new ArrayList<>(entries);
        int i = indexOf(key, same);
        long accepted;
        if (i < 0) {
            accepted = amount;
            next.add(new Entry<>(key, amount));
        } else {
            long stored = next.get(i).count();
            accepted = Math.min(amount, Long.MAX_VALUE - stored);
            if (accepted <= 0) {
                return new Change<>(this, 0);
            }
            next.set(i, new Entry<>(next.get(i).key(), stored + accepted));
        }
        return new Change<>(new BallLedger<>(Collections.unmodifiableList(next), entries.isEmpty() ? 0 : selected), accepted);
    }

    /**
     * Saca hasta {@code amount} bolas del tipo de esa posición. Si el tipo se acaba, desaparece de la lista y la elegida pasa
     * a la siguiente (o a la última, si era la última).
     */
    public Change<K> take(int index, long amount) {
        if (index < 0 || index >= entries.size() || amount <= 0) {
            return new Change<>(this, 0);
        }
        Entry<K> e = entries.get(index);
        long taken = Math.min(amount, e.count());
        List<Entry<K>> next = new ArrayList<>(entries);
        int nextSelected = selected;
        if (taken == e.count()) {
            next.remove(index);
            if (index < selected) {
                nextSelected--;
            }
        } else {
            next.set(index, new Entry<>(e.key(), e.count() - taken));
        }
        if (next.isEmpty()) {
            return new Change<>(empty(), taken);
        }
        return new Change<>(new BallLedger<>(Collections.unmodifiableList(next), clamp(nextSelected, next.size())), taken);
    }

    /** Saca hasta {@code amount} bolas del tipo elegido. */
    public Change<K> takeSelected(long amount) {
        return take(selected, amount);
    }

    /** Elige el tipo siguiente ({@code step} 1) o el anterior ({@code step} -1), dando la vuelta. */
    public BallLedger<K> cycle(int step) {
        if (entries.size() <= 1) {
            return this;
        }
        return new BallLedger<>(entries, Math.floorMod(selected + step, entries.size()));
    }

    /** Elige ese tipo, si está. */
    public BallLedger<K> select(K key, BiPredicate<K, K> same) {
        int i = indexOf(key, same);
        return i < 0 || i == selected ? this : new BallLedger<>(entries, i);
    }

    /** Cuántas bolas salen de golpe al sacar un montón: un montón entero o lo que quede. */
    public static int stackToTake(long stored, int maxStackSize) {
        if (stored <= 0 || maxStackSize <= 0) {
            return 0;
        }
        return (int) Math.min(stored, maxStackSize);
    }

    /** Dos mochilas son iguales si tienen los mismos tipos, en el mismo orden, con las mismas cantidades y la misma elegida. */
    @Override
    public boolean equals(Object o) {
        return o instanceof BallLedger<?> other && selected == other.selected && entries.equals(other.entries);
    }

    @Override
    public int hashCode() {
        return 31 * entries.hashCode() + selected;
    }

    @Override
    public String toString() {
        return "BallLedger" + entries + "@" + selected;
    }

    static int clamp(int selected, int size) {
        if (size <= 0) {
            return 0;
        }
        return Math.max(0, Math.min(selected, size - 1));
    }

    static long saturatedAdd(long a, long b) {
        long r = a + b;
        return ((a ^ r) & (b ^ r)) < 0 ? Long.MAX_VALUE : r;
    }
}
