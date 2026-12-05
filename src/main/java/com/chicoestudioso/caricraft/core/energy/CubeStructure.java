package com.chicoestudioso.caricraft.core.energy;

/**
 * Multibloques de Caritech 6 (caldera de vapor y núcleo estelar): un cubo de 3×3×3 con el controlador en el centro de una
 * de sus caras y las otras 26 posiciones de su carcasa. Java puro: el servidor dice qué hay en cada posición.
 */
public final class CubeStructure {
    /** Las seis direcciones hacia el centro del cubo (el controlador está en el centro de la cara contraria). */
    private static final int[][] TOWARDS_CENTER = {{0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}, {-1, 0, 0}, {1, 0, 0}};

    private CubeStructure() {
    }

    /** Qué hay en una posición del mundo. */
    @FunctionalInterface
    public interface Lookup {
        boolean isCasing(int x, int y, int z);
    }

    /**
     * Busca el cubo formado alrededor del controlador en ({@code x}, {@code y}, {@code z}).
     *
     * @return el centro del cubo {x, y, z}, o {@code null} si no está completo en ninguna dirección. Si hay varios, siempre el
     * primero en el mismo orden (abajo, arriba, norte, sur, oeste, este).
     */
    public static int[] find(int x, int y, int z, Lookup lookup) {
        for (int[] d : TOWARDS_CENTER) {
            int cx = x + d[0];
            int cy = y + d[1];
            int cz = z + d[2];
            if (complete(x, y, z, cx, cy, cz, lookup)) {
                return new int[]{cx, cy, cz};
            }
        }
        return null;
    }

    /** Cuántas carcasas faltan como poco para formar el cubo (0 si ya está), para el aviso del HUD. */
    public static int missing(int x, int y, int z, Lookup lookup) {
        int best = 26;
        for (int[] d : TOWARDS_CENTER) {
            int cx = x + d[0];
            int cy = y + d[1];
            int cz = z + d[2];
            int missing = 0;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        int px = cx + dx;
                        int py = cy + dy;
                        int pz = cz + dz;
                        if ((px != x || py != y || pz != z) && !lookup.isCasing(px, py, pz)) {
                            missing++;
                        }
                    }
                }
            }
            best = Math.min(best, missing);
        }
        return best;
    }

    private static boolean complete(int x, int y, int z, int cx, int cy, int cz, Lookup lookup) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dy = -1; dy <= 1; dy++) {
                for (int dz = -1; dz <= 1; dz++) {
                    int px = cx + dx;
                    int py = cy + dy;
                    int pz = cz + dz;
                    if (px == x && py == y && pz == z) {
                        continue;
                    }
                    if (!lookup.isCasing(px, py, pz)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }
}
