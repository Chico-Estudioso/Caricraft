package com.chicoestudioso.caricraft.core.energy;

/**
 * Cómo reparte una red de cables de Caritech la energía entre máquinas y baterías en cada tick. Java puro.
 *
 * <p>Cada batería que toca la red tiene un papel según sus caras que dan a ella:</p>
 * <ul>
 *   <li>{@link Role#SINK} (solo entradas): se carga, como una máquina más.</li>
 *   <li>{@link Role#SOURCE} (solo salidas): da lo que les falta a las máquinas y a las baterías que se cargan.</li>
 *   <li>{@link Role#BUFFER} (entrada y salida, o una cara de cada en la misma red): guarda lo que sobra de los generadores y
 *   da lo que falta. Nunca se carga con energía de otra batería, así que no se devuelve la suya ni se la pasa a otra
 *   batería-depósito.</li>
 * </ul>
 *
 * <p>Orden: primero lo que han metido en la red los generadores (y las máquinas de otros mods) va a las máquinas y a las
 * baterías que se cargan; si no llega, lo que falta sale de las baterías que dan; si sobra, se lo guardan las baterías-depósito.
 * Todo sin pasar de lo que aguanta el cable más flojo.</p>
 */
public final class BatteryFlow {
    private BatteryFlow() {
    }

    /** Papel de una batería en una red. */
    public enum Role {
        SINK,
        SOURCE,
        BUFFER;

        public boolean gives() {
            return this != SINK;
        }

        public boolean storesSurplus() {
            return this == BUFFER;
        }
    }

    /** Papel de una batería según sus caras que dan a la red, o {@code null} si ninguna se conecta. */
    public static Role role(Iterable<PortMode> facesOnNetwork) {
        boolean in = false;
        boolean out = false;
        for (PortMode mode : facesOnNetwork) {
            in |= mode.accepts();
            out |= mode.gives();
        }
        if (in && out) {
            return Role.BUFFER;
        }
        return out ? Role.SOURCE : in ? Role.SINK : null;
    }

    /**
     * Lo que se mueve en un tick.
     *
     * @param toConsumers   lo que recibe cada máquina o batería que se carga
     * @param fromSources   lo que da cada batería que da
     * @param toBuffers     lo que guarda cada batería-depósito
     * @param fromNetwork   lo que sale del depósito de la red (lo de los generadores)
     */
    public record Plan(long[] toConsumers, long[] fromSources, long[] toBuffers, long fromNetwork) {
        public long moved() {
            return sum(toConsumers) + sum(toBuffers);
        }
    }

    /**
     * Reparte un tick.
     *
     * @param rate           lo que aguanta la red por tick
     * @param stored         lo que hay en el depósito de la red (de generadores y de otros mods)
     * @param consumerDemand lo que acepta cada máquina o batería que se carga
     * @param sourceSupply   lo que puede dar ahora cada batería que da (también las depósito)
     * @param bufferRoom     lo que puede guardar ahora cada batería-depósito
     */
    public static Plan plan(long rate, long stored, long[] consumerDemand, long[] sourceSupply, long[] bufferRoom) {
        long cap = Math.max(0, rate);
        long fromStore = Math.max(0, Math.min(stored, cap));
        long want = Math.min(sum(consumerDemand), cap);
        long storeToConsumers = Math.min(fromStore, want);
        long[] fromSources = EnergyRules.distribute(want - storeToConsumers, sourceSupply);
        long pulled = sum(fromSources);
        long[] toConsumers = EnergyRules.distribute(storeToConsumers + pulled, consumerDemand);
        // Lo que sobra de los generadores (si no ha hecho falta sacar de las baterías) se guarda en las baterías-depósito.
        long surplus = Math.min(fromStore - storeToConsumers, cap - storeToConsumers - pulled);
        long[] toBuffers = EnergyRules.distribute(Math.max(0, surplus), bufferRoom);
        return new Plan(toConsumers, fromSources, toBuffers, storeToConsumers + sum(toBuffers));
    }

    static long sum(long[] values) {
        long total = 0;
        for (long v : values) {
            total += Math.max(0, v);
            if (total < 0) {
                return Long.MAX_VALUE;
            }
        }
        return total;
    }
}
