package com.chicoestudioso.caricraft.core.trash;

import java.util.HashMap;
import java.util.Map;

/**
 * Lo que un dúo ha vendido a la papelera en el periodo actual (entre noches de desafío): unidades por objeto,
 * Carins pagados (o su equivalente) y la parte fraccionaria que aún no llega a una moneda entera.
 */
public final class TrashLedger {
    public static final long UNSET = Long.MIN_VALUE;

    final Map<String, Long> sold = new HashMap<>();
    /** Milésimas de la moneda acumuladas que aún no se han pagado. */
    long pendingMillis;
    /** Lo pagado en el periodo, en milésimas de Carin (para el tope por periodo). */
    long paidCarinMillis;
    /** Día en que empezó el periodo. */
    long periodStart = UNSET;

    public Map<String, Long> sold() {
        return sold;
    }

    public long pendingMillis() {
        return pendingMillis;
    }

    public long paidCarinMillis() {
        return paidCarinMillis;
    }

    public long periodStart() {
        return periodStart;
    }

    /** Solo para cargar desde disco. */
    public void restore(Map<String, Long> sold, long pendingMillis, long paidCarinMillis, long periodStart) {
        this.sold.clear();
        this.sold.putAll(sold);
        this.pendingMillis = Math.max(0, pendingMillis);
        this.paidCarinMillis = Math.max(0, paidCarinMillis);
        this.periodStart = periodStart;
    }

    void reset(long day) {
        sold.clear();
        pendingMillis = 0;
        paidCarinMillis = 0;
        periodStart = day;
    }
}
