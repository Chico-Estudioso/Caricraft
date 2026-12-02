package com.chicoestudioso.caricraft.core;

import com.chicoestudioso.caricraft.core.gadget.GadgetKind;
import com.chicoestudioso.caricraft.core.gadget.GadgetMode;
import com.chicoestudioso.caricraft.core.gadget.GadgetRules;
import com.chicoestudioso.caricraft.core.gadget.GadgetSettings;
import com.chicoestudioso.caricraft.core.gadget.GadgetShapes;
import com.chicoestudioso.caricraft.core.gadget.GadgetShapes.Context;
import com.chicoestudioso.caricraft.core.gadget.GadgetShapes.Dir;
import com.chicoestudioso.caricraft.core.gadget.GadgetShapes.Pos;
import com.chicoestudioso.caricraft.core.gadget.GigaRecipes;
import com.chicoestudioso.caricraft.core.gadget.Template;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Formas de los gadgets de Caritech, sus ajustes, la energía, las plantillas y las recetas del Gigaconstructor. */
class GadgetShapesTest {
    /** Suelo de piedra en y=0 (y por debajo); aire por encima. */
    private static final GadgetShapes.BlockQuery FLAT = new GadgetShapes.BlockQuery() {
        @Override
        public boolean free(Pos pos) {
            return pos.y() > 0;
        }

        @Override
        public boolean same(Pos a, Pos b) {
            return !free(a) && !free(b);
        }
    };

    private static GadgetSettings mode(GadgetKind kind, GadgetMode mode, int range) {
        return GadgetSettings.defaults(kind).withMode(mode).withRange(range);
    }

    /** Pulsando la cara de arriba del bloque (0,0,0), con el jugador en (0,1,5) mirando al norte. */
    private static List<Pos> top(GadgetKind kind, GadgetSettings s) {
        return GadgetShapes.positions(kind, new Context(new Pos(0, 0, 0), Dir.UP, new Pos(0, 1, 5), Dir.NORTH, s), FLAT);
    }

    @Test
    void buildingModes() {
        // Columna vertical desde arriba: 5 hacia arriba empezando encima del bloque.
        List<Pos> column = top(GadgetKind.BUILDING, mode(GadgetKind.BUILDING, GadgetMode.VERTICAL_COLUMN, 5));
        assertEquals(List.of(new Pos(0, 1, 0), new Pos(0, 2, 0), new Pos(0, 3, 0), new Pos(0, 4, 0), new Pos(0, 5, 0)), column);
        // Fila horizontal desde arriba: hacia donde mira el jugador (norte, z−).
        List<Pos> row = top(GadgetKind.BUILDING, mode(GadgetKind.BUILDING, GadgetMode.HORIZONTAL_COLUMN, 3));
        assertEquals(List.of(new Pos(0, 1, 0), new Pos(0, 1, -1), new Pos(0, 1, -2)), row);
        // Suelo 5×5 centrado.
        List<Pos> floor = top(GadgetKind.BUILDING, mode(GadgetKind.BUILDING, GadgetMode.HORIZONTAL_WALL, 5));
        assertEquals(25, floor.size());
        assertTrue(floor.stream().allMatch(p -> p.y() == 1 && Math.abs(p.x()) <= 2 && Math.abs(p.z()) <= 2));
        assertEquals(new Pos(0, 1, 0), floor.get(0), "de dentro afuera");
        // Muro vertical desde arriba: 3×3 que sube, de cara al jugador (a lo ancho en x).
        List<Pos> wall = top(GadgetKind.BUILDING, mode(GadgetKind.BUILDING, GadgetMode.VERTICAL_WALL, 3));
        assertEquals(Set.of(1, 2, 3), new HashSet<>(wall.stream().map(Pos::y).toList()));
        assertTrue(wall.stream().allMatch(p -> p.z() == 0 && Math.abs(p.x()) <= 1));
        // Rejilla: cada dos bloques.
        List<Pos> grid = top(GadgetKind.BUILDING, mode(GadgetKind.BUILDING, GadgetMode.GRID, 5));
        assertEquals(9, grid.size());
        assertTrue(grid.stream().allMatch(p -> p.x() % 2 == 0 && p.z() % 2 == 0));
        // Hacia mí: de la cara hasta el jugador (5 bloques al sur en el lateral).
        List<Pos> toMe = GadgetShapes.positions(GadgetKind.BUILDING, new Context(new Pos(0, 1, 0), Dir.SOUTH, new Pos(0, 1, 5), Dir.NORTH,
                mode(GadgetKind.BUILDING, GadgetMode.BUILD_TO_ME, 15)), FLAT);
        assertEquals(4, toMe.size(), "del 1 al 4, sin llegar al hueco del jugador");
        assertEquals(new Pos(0, 1, 4), toMe.get(3));
        // Escaleras: suben hacia el jugador.
        List<Pos> stairs = GadgetShapes.positions(GadgetKind.BUILDING, new Context(new Pos(0, 0, 0), Dir.UP, new Pos(0, 3, 6), Dir.NORTH,
                mode(GadgetKind.BUILDING, GadgetMode.STAIRS, 3)), FLAT);
        assertEquals(List.of(new Pos(0, 1, 0), new Pos(0, 2, 1), new Pos(0, 3, 2)), stairs);
    }

    @Test
    void surfaceOnlyOverTheSameBlock() {
        // Un agujero en el suelo en (1,0,0): ahí debajo no hay piedra, así que la superficie no pone bloque encima.
        GadgetShapes.BlockQuery hole = new GadgetShapes.BlockQuery() {
            @Override
            public boolean free(Pos pos) {
                return pos.y() > 0 || pos.equals(new Pos(1, 0, 0));
            }

            @Override
            public boolean same(Pos a, Pos b) {
                return !free(a) && !free(b);
            }
        };
        GadgetSettings s = mode(GadgetKind.BUILDING, GadgetMode.SURFACE, 3).withConnected(false);
        List<Pos> out = GadgetShapes.positions(GadgetKind.BUILDING, new Context(new Pos(0, 0, 0), Dir.UP, new Pos(0, 1, 5), Dir.NORTH, s), hole);
        assertEquals(8, out.size());
        assertFalse(out.contains(new Pos(1, 1, 0)));
    }

    @Test
    void exchangingAndDestruction() {
        // Intercambio en superficie: los bloques del suelo (y=0) iguales al pulsado, 3×3.
        List<Pos> ex = top(GadgetKind.EXCHANGING, mode(GadgetKind.EXCHANGING, GadgetMode.SURFACE, 3));
        assertEquals(9, ex.size());
        assertTrue(ex.stream().allMatch(p -> p.y() == 0));
        // Destrucción: caja 3×3 de 2 de fondo, hacia dentro desde la cara de arriba.
        GadgetSettings box = GadgetSettings.defaults(GadgetKind.DESTRUCTION).withBox(3, 3, 2);
        List<Pos> destroy = top(GadgetKind.DESTRUCTION, box);
        assertEquals(18, destroy.size());
        assertEquals(Set.of(0, -1), new HashSet<>(destroy.stream().map(Pos::y).toList()));
    }

    @Test
    void settingsAreClampedAndValidated() {
        GadgetSettings s = GadgetSettings.defaults(GadgetKind.BUILDING);
        assertEquals(GadgetShapes.MAX_RANGE, s.withRange(99).range());
        assertEquals(1, s.withRange(-4).range());
        assertEquals(GadgetMode.STAIRS, s.apply(GadgetKind.BUILDING, "mode", "stairs").mode());
        assertNull(s.apply(GadgetKind.EXCHANGING, "mode", "stairs"), "el intercambiador no tiene escaleras");
        assertNull(s.apply(GadgetKind.BUILDING, "range", "abc"));
        assertNull(s.apply(GadgetKind.BUILDING, "nada", "1"));
        assertEquals(3, s.apply(GadgetKind.COPY_PASTE, "rotation", "7").rotation());
        assertEquals(GadgetShapes.MAX_DEPTH, s.withBox(3, 3, 40).depth());
    }

    @Test
    void energyAndTemplates() {
        assertEquals(1000, GadgetRules.cost(GadgetKind.BUILDING, GadgetMode.SURFACE, 10));
        assertEquals(5000, GadgetRules.affordable(GadgetKind.BUILDING, GadgetMode.SURFACE, GadgetRules.CAPACITY));
        assertTrue(GadgetRules.costPerBlock(GadgetKind.COPY_PASTE, GadgetMode.COPY) < GadgetRules.costPerBlock(GadgetKind.COPY_PASTE, GadgetMode.PASTE));
        // Giro: una plantilla de 3 de ancho y 2 de fondo, girada un cuarto, mide 2×3 y sigue empezando en 0.
        assertArrayEquals(new int[]{1, 0}, GadgetRules.rotate(0, 0, 3, 2, 1));
        assertArrayEquals(new int[]{0, 2}, GadgetRules.rotate(2, 1, 3, 2, 1));
        assertArrayEquals(new int[]{2, 1}, GadgetRules.rotate(0, 0, 3, 2, 2));
        assertArrayEquals(new int[]{0, 0}, GadgetRules.rotate(0, 0, 3, 2, 4));
        Template t = new Template(3, 1, 2, List.of("minecraft:stone", "minecraft:oak_slab[type=double]", "minecraft:oak_door[half=upper]"),
                List.of("minecraft:stone", "minecraft:oak_slab", "minecraft:oak_door"), List.of(1, 2, 0),
                List.of(new Template.Block(0, 0, 0, 0), new Template.Block(1, 0, 0, 0), new Template.Block(2, 0, 0, 1),
                        new Template.Block(0, 0, 1, 2)));
        assertArrayEquals(new int[]{2, 1, 3}, t.rotatedSize(1));
        Map<String, Integer> needed = GadgetRules.materials(t);
        assertEquals(Map.of("minecraft:stone", 2, "minecraft:oak_slab", 2), needed, "la mitad de arriba de la puerta no gasta");
        assertEquals(Map.of("minecraft:oak_slab", 1), GadgetRules.missing(needed, Map.of("minecraft:stone", 5, "minecraft:oak_slab", 1)));
        assertTrue(GadgetRules.copyFits(List.of(new int[]{0, 0, 0}, new int[]{31, 10, -31}), 32));
        assertFalse(GadgetRules.copyFits(List.of(new int[]{0, 0, 0}, new int[]{32, 0, 0}), 32));
        assertFalse(GadgetRules.copyFits(List.of(new int[]{0, 0, 0}), 32));
    }

    @Test
    void gigaconstructorRecipes() {
        assertEquals(5, GigaRecipes.ALL.size());
        GigaRecipes.Recipe building = GigaRecipes.byId("building_gadget");
        assertEquals("caricraft:building_gadget", building.result());
        assertTrue(building.ingredients().containsKey("caricraft:circuit"), "piezas de Caritech");
        assertFalse(GigaRecipes.canCraft(building, Map.of("caricraft:circuit", 2)));
        assertTrue(GigaRecipes.canCraft(building, Map.of("caricraft:circuit", 9, "caricraft:copper_coil", 1, "minecraft:iron_ingot", 6,
                "minecraft:redstone", 8)));
        assertNull(GigaRecipes.byId("nada"));
    }
}
