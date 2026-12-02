package com.chicoestudioso.caricraft.core.hud;

/**
 * Media móvil exponencial de lo que pasa por algo cada tick (la energía que mueve una red de cables). Se suaviza para
 * que el HUD no baile de un tick a otro y vuelve a 0 enseguida cuando deja de pasar energía.
 */
public final class FlowAverage {
    /** Peso de cada muestra nueva (con 0,1 la media llega casi al valor real en un par de segundos). */
    public static final double ALPHA = 0.1;
    private double value;

    /** Añade lo que ha pasado en este tick. */
    public void add(long sample) {
        value += (Math.max(0, sample) - value) * ALPHA;
        if (sample <= 0 && value < 0.5) {
            value = 0;
        }
    }

    /** Media actual, redondeada. */
    public long get() {
        return Math.round(value);
    }
}
