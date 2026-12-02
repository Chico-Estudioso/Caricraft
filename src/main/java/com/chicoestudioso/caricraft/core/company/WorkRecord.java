package com.chicoestudioso.caricraft.core.company;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * Lo que rinde un trabajador, para que siga produciendo cuando su chunk no está cargado.
 *
 * <p>Mientras está cargado y en condiciones de trabajar, se apunta cuánto tiempo lleva así y qué produce (objetos normales,
 * sin datos especiales), en una ventana de las últimas {@link #WINDOW_MS} de trabajo: de ahí sale su ritmo. Cuando no está
 * cargado se acumula producción a ese ritmo (con un tope por hora) y al cerrar el día se reparte entre el cofre comunitario y
 * el cofre de la aldea. Sin un mínimo de tiempo observado no produce nada fuera de carga: primero hay que verle trabajar.
 */
public final class WorkRecord {
    /** Ventana del ritmo: las últimas 2 h de trabajo observado. */
    public static final long WINDOW_MS = 2 * 3_600_000L;
    /** Como mucho se cuenta esto por paso al acumular: si el servidor estuvo parado o va a tirones, no se inventa trabajo. */
    public static final long MAX_STEP_MS = 60_000L;

    /** Oficio con el que se observó (si cambia, el ritmo anterior ya no vale). */
    String job = "";
    long observedMs;
    final Map<String, Double> produced = new TreeMap<>();
    double units;
    /** Podía trabajar la última vez que se le vio (puesto, herramienta, no sigue a nadie…). */
    boolean couldWork;
    final Map<String, Double> pending = new TreeMap<>();
    double pendingUnits;
    long lastActive;
    long lastAccrual;

    /**
     * Se le ha visto cargado. {@code ms} es el tiempo desde la última vez (se suma si podía trabajar).
     *
     * @param job       su oficio ahora
     * @param couldWork si tenía con qué trabajar (puesto, herramienta…) y no estaba siguiendo a nadie ni herido
     */
    public void observe(String job, boolean couldWork, long ms, long now) {
        if (!this.job.equals(job)) {
            this.job = job;
            observedMs = 0;
            produced.clear();
            units = 0;
        }
        this.couldWork = couldWork;
        lastActive = now;
        lastAccrual = now;
        if (!couldWork || ms <= 0) {
            return;
        }
        observedMs += ms;
        if (observedMs > WINDOW_MS) {
            double keep = (double) WINDOW_MS / observedMs;
            observedMs = WINDOW_MS;
            produced.replaceAll((item, count) -> count * keep);
            produced.values().removeIf(count -> count < 0.01);
            units *= keep;
        }
    }

    /** Ha producido {@code count} de un objeto normal (estando cargado). */
    public void produced(String item, int count) {
        if (count > 0) {
            produced.merge(item, (double) count, Double::sum);
        }
    }

    /** Unidades de trabajo hechas estando cargado (las que cuentan para el sueldo). */
    public void worked(int count) {
        units += Math.max(0, count);
    }

    /** Objetos por hora a su ritmo (0 si aún no hay bastante observado). */
    public double perHour(long minObservedMs) {
        if (observedMs < Math.max(1, minObservedMs)) {
            return 0;
        }
        return produced.values().stream().mapToDouble(Double::doubleValue).sum() / observedMs * 3_600_000d;
    }

    /**
     * Fuera de carga: acumula lo que habría producido desde la última vez, a su ritmo y con un tope de objetos por hora.
     *
     * @return si se ha acumulado algo
     */
    public boolean accrue(long now, long minObservedMs, double maxPerHour) {
        if (lastAccrual == 0 || now <= lastAccrual) {
            lastAccrual = Math.max(lastAccrual, now);
            return false;
        }
        long step = Math.min(MAX_STEP_MS, now - lastAccrual);
        lastAccrual = now;
        double perHour = perHour(minObservedMs);
        if (!couldWork || perHour <= 0) {
            return false;
        }
        double scale = (double) step / observedMs;
        if (maxPerHour > 0 && perHour > maxPerHour) {
            scale *= maxPerHour / perHour;
        }
        for (Map.Entry<String, Double> e : produced.entrySet()) {
            pending.merge(e.getKey(), e.getValue() * scale, Double::sum);
        }
        pendingUnits += units * scale;
        return true;
    }

    /** Saca la parte entera de lo acumulado; la fracción se queda para la próxima vez. */
    public Map<String, Integer> takePending() {
        Map<String, Integer> whole = new LinkedHashMap<>();
        for (Map.Entry<String, Double> e : pending.entrySet()) {
            int n = (int) Math.floor(e.getValue());
            if (n > 0) {
                whole.put(e.getKey(), n);
                e.setValue(e.getValue() - n);
            }
        }
        pending.values().removeIf(v -> v < 1e-6);
        return whole;
    }

    /** Saca las unidades de trabajo enteras acumuladas fuera de carga. */
    public int takePendingUnits() {
        int n = (int) Math.floor(pendingUnits);
        pendingUnits -= n;
        return n;
    }

    /** Parte de {@code n} objetos que va al cofre comunitario con ese porcentaje (2/5 = 40 %), redondeando hacia abajo. */
    public static int communalShare(int n, int percent) {
        return (int) ((long) Math.max(0, n) * Math.max(0, Math.min(100, percent)) / 100);
    }

    public String job() {
        return job;
    }

    public long observedMs() {
        return observedMs;
    }

    public Map<String, Double> produced() {
        return produced;
    }

    public double units() {
        return units;
    }

    public boolean couldWork() {
        return couldWork;
    }

    public Map<String, Double> pending() {
        return pending;
    }

    public double pendingUnits() {
        return pendingUnits;
    }

    public long lastActive() {
        return lastActive;
    }

    public long lastAccrual() {
        return lastAccrual;
    }

    /** Admin/QA: la última acumulación pasa a ser {@code at} (para simular un rato fuera de carga). */
    public void rewind(long at) {
        lastAccrual = at;
    }

    /** Solo para cargar desde disco. */
    public void restore(String job, long observedMs, Map<String, Double> produced, double units, boolean couldWork,
                        Map<String, Double> pending, double pendingUnits, long lastActive, long lastAccrual) {
        this.job = job == null ? "" : job;
        this.observedMs = Math.max(0, observedMs);
        this.produced.clear();
        this.produced.putAll(produced);
        this.units = units;
        this.couldWork = couldWork;
        this.pending.clear();
        this.pending.putAll(pending);
        this.pendingUnits = pendingUnits;
        this.lastActive = lastActive;
        this.lastAccrual = lastAccrual;
    }
}
