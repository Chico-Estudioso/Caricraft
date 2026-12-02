package com.chicoestudioso.caricraft.core.company;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Gobierno y cuentas de la aldea: alcalde, inauguración, impuestos, tesorería, préstamo del banco y el resumen de los
 * últimos días. Lo gestiona {@link TownService}.
 */
public final class Town {
    /** Días del resumen que se guardan. */
    public static final int LOG_DAYS = 7;

    UUID mayor;
    String mayorName = "";
    long inauguratedAt;
    /** Impuesto sobre los sueldos, en %. */
    int taxRate;
    long treasury;
    /** Lo que se debe al banco (con la comisión ya sumada). */
    long debt;
    /** Último día cerrado (sueldos e impuestos pagados). */
    long payday = Long.MIN_VALUE;
    /** Camas dentro de la aldea (casas), contadas por el servidor. */
    int beds;
    long salesDay = Long.MIN_VALUE;
    long salesToday;
    long totalTaxes;
    final List<DayLog> log = new ArrayList<>();
    /** Asedios y construcciones declaradas. */
    public final TownDefense defense = new TownDefense();
    /** Puestos de los vecinos, comprador de mercancías, retirada del alcalde y mercado negro. */
    public final TownMarket market = new TownMarket();
    /**
     * Producción calculada de los trabajadores que no estaban cargados (sus 3/5) que espera a entrar en el cofre de la aldea,
     * de donde vende el comerciante: id del objeto → unidades.
     */
    public final java.util.Map<String, Long> pendingMarket = new java.util.TreeMap<>();
    /** Último reparto de producción fuera de carga: día cerrado, objetos al cofre comunitario y objetos al de la aldea. */
    public long offlineDay = Long.MIN_VALUE;
    public long offlineCommunal;
    public long offlineMarket;

    public long pendingMarketTotal() {
        long total = 0;
        for (long n : pendingMarket.values()) {
            total += n;
        }
        return total;
    }

    /**
     * @param wages  sueldos de todos los trabajadores
     * @param taxes  impuestos que fueron a la tesorería
     * @param sales  ventas del comerciante
     * @param repaid devuelto al banco
     */
    public record DayLog(long day, long wages, long taxes, long sales, long repaid) {
    }

    public UUID mayor() {
        return mayor;
    }

    public String mayorName() {
        return mayorName;
    }

    public boolean inaugurated() {
        return inauguratedAt > 0;
    }

    public long inauguratedAt() {
        return inauguratedAt;
    }

    public int taxRate() {
        return taxRate;
    }

    public long treasury() {
        return treasury;
    }

    public long debt() {
        return debt;
    }

    public long payday() {
        return payday;
    }

    public int beds() {
        return beds;
    }

    public void setBeds(int beds) {
        this.beds = Math.max(0, beds);
    }

    public long salesDay() {
        return salesDay;
    }

    public long salesToday() {
        return salesToday;
    }

    public long totalTaxes() {
        return totalTaxes;
    }

    public List<DayLog> log() {
        return log;
    }

    /** Solo para cargar desde disco. */
    public void restore(UUID mayor, String mayorName, long inauguratedAt, int taxRate, long treasury, long debt, long payday, int beds,
                        long salesDay, long salesToday, long totalTaxes, List<DayLog> log) {
        this.mayor = mayor;
        this.mayorName = mayorName == null ? "" : mayorName;
        this.inauguratedAt = inauguratedAt;
        this.taxRate = taxRate;
        this.treasury = treasury;
        this.debt = debt;
        this.payday = payday;
        this.beds = beds;
        this.salesDay = salesDay;
        this.salesToday = salesToday;
        this.totalTaxes = totalTaxes;
        this.log.clear();
        this.log.addAll(log);
    }

    /** Al juntarse dos dúos: si este no tenía alcalde, se queda con el del otro, y se suman las cuentas. */
    void mergeFrom(Town other) {
        if (mayor == null && other.mayor != null) {
            mayor = other.mayor;
            mayorName = other.mayorName;
            inauguratedAt = other.inauguratedAt;
            taxRate = other.taxRate;
        }
        treasury += other.treasury;
        debt += other.debt;
        totalTaxes += other.totalTaxes;
        defense.mergeFrom(other.defense);
        other.pendingMarket.forEach((item, n) -> pendingMarket.merge(item, n, Long::sum));
    }
}
