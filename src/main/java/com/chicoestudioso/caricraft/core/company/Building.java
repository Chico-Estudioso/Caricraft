package com.chicoestudioso.caricraft.core.company;

/**
 * Construcción declarada de la aldea (cementerio, casa, mercado…): dónde está, su radio y si cumplía lo mínimo la última
 * vez que se comprobó. Ver {@link BuildingType}.
 */
public record Building(String type, String dimension, int x, int y, int z, boolean ok) {
    public Building withOk(boolean value) {
        return new Building(type, dimension, x, y, z, value);
    }

    /** Si la posición cae dentro (en la misma dimensión y a su radio o menos). */
    public boolean contains(String dim, int px, int py, int pz) {
        BuildingType t = BuildingType.byId(type);
        int r = t == null ? 6 : t.radius();
        return dimension.equals(dim) && Math.abs(px - x) <= r && Math.abs(pz - z) <= r && Math.abs(py - y) <= r;
    }
}
