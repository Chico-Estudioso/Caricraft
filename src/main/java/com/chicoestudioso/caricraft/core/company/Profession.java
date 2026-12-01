package com.chicoestudioso.caricraft.core.company;

/** Oficio de un compañero de Caricraft & Compañía. */
public enum Profession {
    /** Sin oficio: pasea por la aldea y charla. */
    NONE("none"),
    /** Cosecha los cultivos maduros de la aldea, los vuelve a plantar y lleva la cosecha al cofre. */
    FARMER("farmer"),
    /** Tala árboles de verdad (troncos con hojas naturales), replanta y lleva la madera al cofre. */
    LUMBERJACK("lumberjack"),
    /** Recoge los objetos tirados por la aldea (los de los ranchos, por ejemplo) y los guarda en el cofre. */
    GATHERER("gatherer"),
    /** Pesca en el agua de la aldea y lleva lo pescado al cofre. */
    FISHER("fisher"),
    /** Defiende la aldea de los monstruos (también en las noches de desafío). */
    GUARD("guard"),
    /** Pica en la piedra de la aldea y saca piedra, carbón y, a veces, menas (sin romper bloques). */
    MINER("miner"),
    /** Vende lo que sobra en el cofre de la aldea (deja 64 de cada cosa) y lo cobrado va a la tesorería. */
    MERCHANT("merchant"),
    /** Abre la sucursal del banco: más tesorería y préstamos en Carins. */
    BANKER("banker"),
    /** Gira la manivela del molino de la aldea y genera energía (Caritech). */
    MILLER("miller");

    private final String id;

    Profession(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    /** Clave de traducción del nombre («caricraft.company.profession.farmer»). */
    public String key() {
        return "caricraft.company.profession." + id;
    }

    /** Oficios que necesitan la aldea inaugurada (con alcalde). */
    public boolean needsTown() {
        return this == MERCHANT || this == BANKER;
    }

    public static Profession of(String id) {
        for (Profession profession : values()) {
            if (profession.id.equals(id)) {
                return profession;
            }
        }
        return NONE;
    }
}
