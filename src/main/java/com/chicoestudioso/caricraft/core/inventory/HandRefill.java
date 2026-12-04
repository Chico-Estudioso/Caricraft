package com.chicoestudioso.caricraft.core.inventory;

import java.util.function.IntPredicate;

/**
 * Relleno de la mano: cuando se acaba lo que tienes en la mano al usarlo (el último bloque, la última semilla…), de qué hueco
 * del inventario sale el siguiente montón igual. Java puro: los huecos son los del inventario de Minecraft (0 a 8 la barra
 * rápida, 9 a 35 la mochila).
 */
public final class HandRefill {
    /** La mano secundaria no está en la barra rápida. */
    public static final int OFFHAND = -1;
    public static final int HOTBAR_SIZE = 9;
    public static final int INVENTORY_SIZE = 36;

    private HandRefill() {
    }

    /** Si hay que buscar relleno: tenía algo, se ha gastado entero, y el jugador no está en creativo. */
    public static boolean shouldRefill(boolean enabled, boolean creative, boolean hadItem, boolean handEmptyNow) {
        return enabled && !creative && hadItem && handEmptyNow;
    }

    /**
     * Hueco del que sacar el relleno, o -1 si no hay ninguno igual. Primero la mochila (para no deshacer la barra rápida) y,
     * si no hay, otro hueco de la barra rápida. Nunca el de la propia mano.
     *
     * @param handSlot hueco de la barra rápida de la mano, o {@link #OFFHAND}
     * @param matches  si el hueco tiene un montón igual al que se ha gastado
     */
    public static int source(int handSlot, IntPredicate matches) {
        for (int slot = HOTBAR_SIZE; slot < INVENTORY_SIZE; slot++) {
            if (matches.test(slot)) {
                return slot;
            }
        }
        for (int slot = 0; slot < HOTBAR_SIZE; slot++) {
            if (slot != handSlot && matches.test(slot)) {
                return slot;
            }
        }
        return -1;
    }
}
