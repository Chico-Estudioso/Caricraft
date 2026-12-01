package com.chicoestudioso.caricraft.core.company;

/**
 * Aldea del dúo, fundada con el CariPhone: un centro y un radio donde trabajan los compañeros, y el cofre donde
 * dejan lo que recogen.
 *
 * @param chestY {@code Integer.MIN_VALUE} si aún no tiene cofre
 */
public record Village(String name, String dimension, int x, int y, int z, int radius, int chestX, int chestY, int chestZ, long foundedAt) {
    public static final int NO_CHEST = Integer.MIN_VALUE;

    public boolean hasChest() {
        return chestY != NO_CHEST;
    }

    public Village withChest(int cx, int cy, int cz) {
        return new Village(name, dimension, x, y, z, radius, cx, cy, cz, foundedAt);
    }

    public Village withName(String newName) {
        return new Village(newName, dimension, x, y, z, radius, chestX, chestY, chestZ, foundedAt);
    }

    public Village withCenter(String dim, int cx, int cy, int cz) {
        return new Village(name, dim, cx, cy, cz, radius, NO_CHEST, NO_CHEST, NO_CHEST, foundedAt);
    }

    /** El punto está dentro de la aldea (misma dimensión y a {@code radius} bloques o menos en horizontal). */
    public boolean contains(String dim, double px, double pz) {
        double dx = px - (x + 0.5);
        double dz = pz - (z + 0.5);
        return dimension.equals(dim) && dx * dx + dz * dz <= (double) radius * radius;
    }
}
