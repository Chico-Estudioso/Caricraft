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
    MILLER("miller"),
    /** Cantero: saca piedra, andesita, diorita, granito y grava en la cantera (con pico). */
    QUARRYMAN("quarryman"),
    /** CobbleCari: cuida los Pokémon del redil de la guardería (amistad y algo de experiencia). */
    NURSERY("nursery"),
    /** CobbleCari: caza y trae materiales de Pokémon (plumas, pelo, cuero…) al cofre. */
    HUNTER("hunter"),
    /** CobbleCari: recoge los bonguris maduros de la bonguriera y los guarda. */
    APRICORN("apricorn"),
    /** Casino (CobbleCari + Compañía + Caritech): lleva el club de entrenadores y organiza los combates de cada día. */
    CROUPIER("croupier");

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

    /**
     * Herramienta que necesita para trabajar ({@code hoe}, {@code axe}, {@code pickaxe}, {@code rod} o {@code weapon}), o
     * {@code null} si no necesita ninguna. Se la da el jugador en su equipo y se gasta con el trabajo.
     */
    public String tool() {
        return switch (this) {
            case FARMER -> "hoe";
            case LUMBERJACK -> "axe";
            case FISHER -> "rod";
            case MINER, QUARRYMAN -> "pickaxe";
            case GUARD, HUNTER -> "weapon";
            default -> null;
        };
    }

    /** Oficios de CobbleCari (necesitan Cobblemon). */
    public boolean cobblemon() {
        return this == NURSERY || this == HUNTER || this == APRICORN || this == CROUPIER;
    }

    /** Oficios que necesitan la aldea inaugurada (con alcalde). */
    public boolean needsTown() {
        return this == MERCHANT || this == BANKER || this == CROUPIER;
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
