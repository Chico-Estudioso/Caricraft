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
    GUARD("guard");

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

    public static Profession of(String id) {
        for (Profession profession : values()) {
            if (profession.id.equals(id)) {
                return profession;
            }
        }
        return NONE;
    }
}
