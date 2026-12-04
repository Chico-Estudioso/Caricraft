package com.chicoestudioso.caricraft.core.energy;

/**
 * Módulos de mejora de Caritech que se ponen con clic derecho en una máquina (hasta {@code upgradeMax} de cada uno):
 * <ul>
 *     <li>{@link #SPEED velocidad}: los generadores captan más rápido y las máquinas trabajan más rápido;</li>
 *     <li>{@link #CAPACITY capacidad}: guardan más energía;</li>
 *     <li>{@link #EFFICIENCY eficiencia}: los generadores aprovechan mejor lo que tienen alrededor y las máquinas gastan
 *     menos energía o combustible;</li>
 *     <li>{@link #RANGE alcance}: más bloques a la redonda (resonador de sculk y generador de rancho).</li>
 * </ul>
 */
public enum UpgradeKind {
    SPEED("speed", "SpeedUpgrades"),
    CAPACITY("capacity", "CapacityUpgrades"),
    EFFICIENCY("efficiency", "EfficiencyUpgrades"),
    RANGE("range", "RangeUpgrades");

    private final String id;
    private final String nbtKey;

    UpgradeKind(String id, String nbtKey) {
        this.id = id;
        this.nbtKey = nbtKey;
    }

    public String id() {
        return id;
    }

    /** Clave en los datos del bloque (las dos primeras son las de siempre, para no perder las mejoras ya puestas). */
    public String nbtKey() {
        return nbtKey;
    }
}
