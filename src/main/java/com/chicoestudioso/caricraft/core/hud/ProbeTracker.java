package com.chicoestudioso.caricraft.core.hud;

import java.util.OptionalLong;

/**
 * Lo que un jugador está mirando con el HUD: limita cuántas consultas acepta el servidor y calcula cuánta energía entra o
 * sale por tick de lo que mira comparando la cantidad guardada entre dos consultas (suavizado).
 */
public final class ProbeTracker {
    private long lastProbe = Long.MIN_VALUE;
    private long pos;
    private long amount;
    private long tick;
    private boolean sampled;
    private double net;
    private boolean hasNet;

    /** Si se acepta una consulta en el tick {@code now} (como mucho una cada {@code minTicks}). */
    public boolean allow(long now, int minTicks) {
        if (lastProbe != Long.MIN_VALUE && now - lastProbe < minTicks && now >= lastProbe) {
            return false;
        }
        lastProbe = now;
        return true;
    }

    /**
     * Apunta lo guardado en {@code pos} en el tick {@code now} y devuelve la entrada neta por tick (positiva si se carga,
     * negativa si se vacía). Vacío en la primera lectura de un bloque.
     */
    public OptionalLong sample(long pos, long amount, long now) {
        if (!sampled || pos != this.pos || now < tick) {
            this.pos = pos;
            this.amount = amount;
            this.tick = now;
            sampled = true;
            hasNet = false;
            return OptionalLong.empty();
        }
        long dt = now - tick;
        if (dt > 0) {
            double instant = (amount - this.amount) / (double) dt;
            net = hasNet ? net * 0.5 + instant * 0.5 : instant;
            hasNet = true;
            this.amount = amount;
            this.tick = now;
        }
        return hasNet ? OptionalLong.of(Math.round(net)) : OptionalLong.empty();
    }

    /** Olvida el bloque (el jugador ha dejado de mirarlo). */
    public void reset() {
        sampled = false;
        hasNet = false;
    }
}
