package com.chicoestudioso.caricraft.core.gadget;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Las formas de los gadgets, en Java puro (el servidor las usa para actuar y el cliente para la vista previa, con el mismo
 * código). No miran el mundo salvo a través de {@link BlockQuery}: si el hueco está libre y si dos bloques son iguales.
 */
public final class GadgetShapes {
    public static final int MAX_RANGE = 15;
    public static final int MAX_DEPTH = 16;

    private GadgetShapes() {
    }

    /** Coordenadas de un bloque. */
    public record Pos(int x, int y, int z) {
        public Pos add(int dx, int dy, int dz) {
            return new Pos(x + dx, y + dy, z + dz);
        }

        public Pos offset(Dir dir, int n) {
            return add(dir.dx * n, dir.dy * n, dir.dz * n);
        }

        public Pos offset(Dir dir) {
            return offset(dir, 1);
        }

        int along(Dir dir) {
            return x * dir.dx + y * dir.dy + z * dir.dz;
        }
    }

    /** Las seis caras (como las de Minecraft). */
    public enum Dir {
        DOWN(0, -1, 0), UP(0, 1, 0), NORTH(0, 0, -1), SOUTH(0, 0, 1), WEST(-1, 0, 0), EAST(1, 0, 0);

        public final int dx;
        public final int dy;
        public final int dz;

        Dir(int dx, int dy, int dz) {
            this.dx = dx;
            this.dy = dy;
            this.dz = dz;
        }

        public boolean horizontal() {
            return dy == 0;
        }

        public Dir opposite() {
            return switch (this) {
                case DOWN -> UP;
                case UP -> DOWN;
                case NORTH -> SOUTH;
                case SOUTH -> NORTH;
                case WEST -> EAST;
                case EAST -> WEST;
            };
        }

        /** Girada 90° en el sentido de las agujas del reloj vista desde arriba (solo horizontales). */
        public Dir clockwise() {
            return switch (this) {
                case NORTH -> EAST;
                case EAST -> SOUTH;
                case SOUTH -> WEST;
                case WEST -> NORTH;
                default -> this;
            };
        }

        public static Dir byName(String name) {
            for (Dir dir : values()) {
                if (dir.name().equalsIgnoreCase(name)) {
                    return dir;
                }
            }
            return UP;
        }
    }

    /** Lo que las formas necesitan saber del mundo. */
    public interface BlockQuery {
        /** Si en ese hueco no hay nada (aire o algo reemplazable). */
        boolean free(Pos pos);

        /** Si los dos bloques son iguales (mismo tipo). */
        boolean same(Pos a, Pos b);
    }

    /**
     * Dónde actúa el gadget.
     *
     * @param hit       bloque pulsado
     * @param face      cara pulsada
     * @param player    bloque de los pies del jugador
     * @param facing    hacia dónde mira el jugador (solo horizontal)
     * @param settings  modo, alcance y opciones del gadget
     */
    public record Context(Pos hit, Dir face, Pos player, Dir facing, GadgetSettings settings) {
    }

    /** Posiciones donde actúa, en orden (de la más cercana a la más lejana). Sin filtrar lo que no se puede tocar. */
    public static List<Pos> positions(GadgetKind kind, Context c, BlockQuery q) {
        GadgetSettings s = c.settings();
        int range = Math.max(1, Math.min(MAX_RANGE, s.range()));
        return switch (kind) {
            case BUILDING -> building(s.mode(), c, q, range);
            case EXCHANGING -> exchanging(s.mode(), c, q, range);
            case DESTRUCTION -> box(c, Math.max(1, Math.min(MAX_RANGE, s.width())), Math.max(1, Math.min(MAX_RANGE, s.height())),
                    Math.max(1, Math.min(MAX_DEPTH, s.depth())));
            case COPY_PASTE -> List.of();
        };
    }

    // ------------------------------------------------------------------ construcción

    private static List<Pos> building(GadgetMode mode, Context c, BlockQuery q, int range) {
        Pos start = c.hit().offset(c.face());
        Dir face = c.face();
        return switch (mode) {
            case BUILD_TO_ME -> {
                int toPlayer = c.player().along(face) - start.along(face);
                int n = Math.max(1, Math.min(range, toPlayer));
                yield line(start, face, n, false);
            }
            case VERTICAL_COLUMN -> face == Dir.UP || face == Dir.DOWN ? line(start, face, range, false)
                    : line(start, Dir.UP, range, true);
            case HORIZONTAL_COLUMN -> line(start, face.horizontal() ? face : c.facing(), range, false);
            case VERTICAL_WALL -> {
                if (face.horizontal()) {
                    yield plane(start, face.clockwise(), Dir.UP, range, range, 1, true, true);
                }
                Dir right = c.facing().clockwise();
                yield plane(start, right, face, range, range, 1, true, false);
            }
            case HORIZONTAL_WALL -> plane(start, c.facing().clockwise(), c.facing(), range, range, 1, true, true);
            case STAIRS -> {
                Dir toward = c.facing().opposite();
                Dir vertical = c.player().y() >= start.y() ? Dir.UP : Dir.DOWN;
                List<Pos> out = new ArrayList<>();
                Pos p = start;
                for (int i = 0; i < range; i++) {
                    out.add(p);
                    p = p.offset(toward).offset(vertical);
                }
                yield out;
            }
            case GRID -> facePlane(start, c, range, 2);
            case SURFACE -> surface(start, c, q, range, false);
            default -> List.of();
        };
    }

    // ------------------------------------------------------------------ intercambio

    private static List<Pos> exchanging(GadgetMode mode, Context c, BlockQuery q, int range) {
        Pos hit = c.hit();
        Dir face = c.face();
        return switch (mode) {
            case SURFACE -> surface(hit, c, q, range, true);
            case VERTICAL_COLUMN -> filterSame(line(hit, Dir.UP, range, true), c, q);
            case HORIZONTAL_COLUMN -> filterSame(line(hit, face.horizontal() ? face.clockwise() : c.facing().clockwise(), range, true), c, q);
            case GRID -> filterSame(facePlane(hit, c, range, 2), c, q);
            default -> List.of();
        };
    }

    /** Intercambio: solo los bloques iguales al pulsado (o cualquiera que no esté libre con «difuso»). */
    private static List<Pos> filterSame(List<Pos> in, Context c, BlockQuery q) {
        List<Pos> out = new ArrayList<>();
        for (Pos p : in) {
            if (c.settings().fuzzy() ? !q.free(p) : q.same(p, c.hit())) {
                out.add(p);
            }
        }
        return out;
    }

    /**
     * Superficie: un cuadrado en el plano de la cara. Construyendo, solo los huecos libres cuyo bloque de detrás es igual al
     * pulsado; intercambiando, los bloques iguales al pulsado. Con «conectado» solo los que se tocan con el primero.
     */
    private static List<Pos> surface(Pos center, Context c, BlockQuery q, int range, boolean exchange) {
        List<Pos> area = facePlane(center, c, range, 1);
        Set<Pos> ok = new LinkedHashSet<>();
        Dir back = c.face().opposite();
        for (Pos p : area) {
            boolean match;
            if (exchange) {
                match = c.settings().fuzzy() ? !q.free(p) : q.same(p, c.hit());
            } else {
                Pos behind = p.offset(back);
                match = q.free(p) && (c.settings().fuzzy() ? !q.free(behind) : q.same(behind, c.hit()));
            }
            if (match) {
                ok.add(p);
            }
        }
        if (!c.settings().connected() || !ok.contains(center)) {
            return c.settings().connected() ? List.of() : new ArrayList<>(ok);
        }
        // Relleno desde el centro por los vecinos del mismo plano.
        Dir[] axes = planeAxes(c);
        List<Pos> out = new ArrayList<>();
        Set<Pos> seen = new HashSet<>();
        Deque<Pos> queue = new ArrayDeque<>();
        queue.add(center);
        seen.add(center);
        while (!queue.isEmpty()) {
            Pos p = queue.poll();
            out.add(p);
            for (Dir d : new Dir[]{axes[0], axes[0].opposite(), axes[1], axes[1].opposite()}) {
                Pos n = p.offset(d);
                if (ok.contains(n) && seen.add(n)) {
                    queue.add(n);
                }
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ destrucción

    /** Caja que entra en el bloque pulsado: {@code depth} hacia dentro y {@code width}×{@code height} en el plano de la cara. */
    private static List<Pos> box(Context c, int width, int height, int depth) {
        Dir in = c.face().opposite();
        Dir[] axes = planeAxes(c);
        List<Pos> out = new ArrayList<>();
        for (int d = 0; d < depth; d++) {
            Pos layer = c.hit().offset(in, d);
            out.addAll(plane(layer, axes[0], axes[1], width, height, 1, true, true));
        }
        return out;
    }

    // ------------------------------------------------------------------ utilidades

    /** Los dos ejes del plano de la cara: para arriba/abajo, la derecha y el frente del jugador; para un lateral, su derecha y arriba. */
    static Dir[] planeAxes(Context c) {
        Dir face = c.face();
        if (face.horizontal()) {
            return new Dir[]{face.clockwise(), Dir.UP};
        }
        return new Dir[]{c.facing().clockwise(), c.facing()};
    }

    private static List<Pos> facePlane(Pos center, Context c, int range, int step) {
        Dir[] axes = planeAxes(c);
        return plane(center, axes[0], axes[1], range, range, step, true, true);
    }

    /** {@code n} bloques en línea; centrada en {@code start} o empezando en él. */
    static List<Pos> line(Pos start, Dir dir, int n, boolean centered) {
        List<Pos> out = new ArrayList<>();
        int from = centered ? -(n - 1) / 2 : 0;
        for (int i = 0; i < n; i++) {
            out.add(start.offset(dir, from + i));
        }
        return out;
    }

    /**
     * Rectángulo de {@code a}×{@code b} en el plano de {@code u} y {@code v}, con paso {@code step} (2 = rejilla). Centrado
     * en cada eje o empezando en {@code start}. Ordenado de dentro afuera.
     */
    static List<Pos> plane(Pos start, Dir u, Dir v, int a, int b, int step, boolean centerU, boolean centerV) {
        List<Pos> out = new ArrayList<>();
        int fromU = centerU ? -(a - 1) / 2 : 0;
        int fromV = centerV ? -(b - 1) / 2 : 0;
        for (int i = 0; i < a; i++) {
            for (int j = 0; j < b; j++) {
                int du = fromU + i;
                int dv = fromV + j;
                if (step > 1 && (Math.floorMod(du, step) != 0 || Math.floorMod(dv, step) != 0)) {
                    continue;
                }
                out.add(start.offset(u, du).offset(v, dv));
            }
        }
        out.sort((p, q) -> Integer.compare(dist(p, start), dist(q, start)));
        return out;
    }

    private static int dist(Pos a, Pos b) {
        return Math.abs(a.x() - b.x()) + Math.abs(a.y() - b.y()) + Math.abs(a.z() - b.z());
    }
}
