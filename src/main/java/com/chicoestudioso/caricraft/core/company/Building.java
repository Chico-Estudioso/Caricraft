package com.chicoestudioso.caricraft.core.company;

/**
 * Construcción declarada de la aldea (cementerio, casa, granja…): dónde está, su tamaño (1 a 4, amplía el radio), su
 * capacidad (los bloques que miden el trabajo que tiene: tierra de cultivo, troncos, bonguris…) y si cumplía lo mínimo la
 * última vez que se comprobó. Ver {@link BuildingType}.
 */
public record Building(String type, String dimension, int x, int y, int z, boolean ok, int size, int capacity) {
    public Building {
        size = Math.max(1, Math.min(BuildingType.MAX_SIZE, size));
        capacity = Math.max(0, capacity);
    }

    public Building(String type, String dimension, int x, int y, int z, boolean ok) {
        this(type, dimension, x, y, z, ok, 1, 0);
    }

    public Building withOk(boolean value) {
        return new Building(type, dimension, x, y, z, value, size, capacity);
    }

    public Building withState(boolean value, int newCapacity) {
        return new Building(type, dimension, x, y, z, value, size, newCapacity);
    }

    public Building withSize(int newSize) {
        return new Building(type, dimension, x, y, z, ok, newSize, capacity);
    }

    public BuildingType kind() {
        return BuildingType.byId(type);
    }

    public int radius() {
        BuildingType t = kind();
        return t == null ? 6 : t.radius(size);
    }

    /** Clave para referirse a ella («tipo|dimensión|x|y|z»). */
    public String key() {
        return type + "|" + dimension + "|" + x + "|" + y + "|" + z;
    }

    /** Si la posición cae dentro (en la misma dimensión y a su radio o menos). */
    public boolean contains(String dim, int px, int py, int pz) {
        int r = radius();
        return dimension.equals(dim) && Math.abs(px - x) <= r && Math.abs(pz - z) <= r && Math.abs(py - y) <= r;
    }

    /** Carins para ampliarla al siguiente tamaño: 150 × tamaño actual; 0 si ya está al máximo. */
    public long expandCost() {
        return size >= BuildingType.MAX_SIZE ? 0 : 150L * size;
    }
}
