package com.chicoestudioso.caricraft.core.graves;

import java.util.UUID;

/**
 * Reglas de las lápidas del jugador, en Java puro: cuándo se pone una, quién puede abrirla, dónde se coloca y a qué hueco
 * del inventario vuelve cada objeto.
 */
public final class GraveRules {
    /** Hueco libre sin líquidos: el mejor sitio. */
    public static final int GOOD = 1;
    /** Hueco con agua o lava: solo si no hay nada mejor cerca. */
    public static final int FLUID = 2;
    /** No se puede poner (bloque sólido, otro bloque con datos, fuera del mundo...). */
    public static final int BLOCKED = 0;

    private GraveRules() {
    }

    /** Qué hay en una posición del mundo: {@link #GOOD}, {@link #FLUID} o {@link #BLOCKED}. */
    @FunctionalInterface
    public interface SpotTest {
        int test(int x, int y, int z);
    }

    public record Spot(int x, int y, int z) {
    }

    /** Si al morir hay que guardar lo que cae en una lápida. */
    public static boolean shouldPlace(boolean globalEnabled, boolean playerEnabled, boolean keepInventory) {
        return globalEnabled && playerEnabled && !keepInventory;
    }

    /**
     * Si {@code opener} puede abrir la lápida de {@code owner}: su dueño siempre; su compañero de dúo si el servidor lo
     * permite ({@code duoAccess}).
     */
    public static boolean canOpen(UUID owner, UUID opener, UUID ownerParty, UUID openerParty, boolean duoAccess) {
        if (owner == null || opener == null) {
            return false;
        }
        if (owner.equals(opener)) {
            return true;
        }
        return duoAccess && ownerParty != null && ownerParty.equals(openerParty);
    }

    /**
     * Busca dónde poner la lápida cerca de ({@code x}, {@code y}, {@code z}). La altura se ajusta al mundo ({@code minY}
     * a {@code maxY}, ambos incluidos). Gana el hueco sin líquidos más cercano; si no hay ninguno, el más cercano con agua o
     * lava. A igual distancia, primero el de más abajo (para que no quede flotando). {@code null} si no hay sitio.
     */
    public static Spot find(int x, int y, int z, int minY, int maxY, int radius, SpotTest test) {
        if (maxY < minY) {
            return null;
        }
        int cy = Math.max(minY, Math.min(maxY, y));
        int r = Math.max(0, radius);
        Spot best = null;
        int bestKind = BLOCKED;
        long bestDistance = Long.MAX_VALUE;
        for (int dy = -r; dy <= r; dy++) {
            int py = cy + dy;
            if (py < minY || py > maxY) {
                continue;
            }
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    long distance = (long) dx * dx + (long) dy * dy + (long) dz * dz;
                    if (distance > (long) r * r) {
                        continue;
                    }
                    int kind = test.test(x + dx, py, z + dz);
                    if (kind != GOOD && kind != FLUID) {
                        continue;
                    }
                    boolean better = best == null
                            || (kind == GOOD && bestKind != GOOD)
                            || (kind == bestKind && (distance < bestDistance || distance == bestDistance && py < best.y()));
                    if (better) {
                        best = new Spot(x + dx, py, z + dz);
                        bestKind = kind;
                        bestDistance = distance;
                    }
                }
            }
        }
        return best;
    }

    /**
     * A qué hueco vuelve cada objeto al recoger la lápida: al suyo de antes si sigue libre (y nadie más lo ha pedido), o
     * {@code -1} para meterlo donde quepa. {@code wanted[i]} es el hueco de donde salió el objeto {@code i} ({@code -1} si no
     * se sabe); {@code occupied} dice qué huecos del inventario están ocupados ahora.
     */
    public static int[] restoreSlots(int[] wanted, boolean[] occupied) {
        int[] out = new int[wanted.length];
        boolean[] taken = occupied.clone();
        for (int i = 0; i < wanted.length; i++) {
            int slot = wanted[i];
            if (slot >= 0 && slot < taken.length && !taken[slot]) {
                taken[slot] = true;
                out[i] = slot;
            } else {
                out[i] = -1;
            }
        }
        return out;
    }
}
