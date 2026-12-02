package com.chicoestudioso.caricraft.core.gadget;

import java.util.List;

/**
 * Una estructura copiada con el gadget de copiar y pegar: su tamaño, una paleta de estados de bloque (con el objeto que
 * hace falta para ponerlo y cuántos) y cada bloque con su posición relativa (sin el aire). La guarda el servidor.
 *
 * @param palette    estado de bloque de cada entrada de la paleta (texto de Minecraft, p. ej. {@code minecraft:oak_stairs[facing=north]})
 * @param items      objeto que hace falta para cada entrada ("" si no se puede poner a mano)
 * @param itemCounts cuántos objetos gasta cada entrada (2 en una losa doble; 0 en la mitad de arriba de una puerta o cama)
 */
public record Template(int width, int height, int depth, List<String> palette, List<String> items, List<Integer> itemCounts,
                       List<Block> blocks) {
    /** Un bloque de la plantilla. */
    public record Block(int x, int y, int z, int palette) {
    }

    public int size() {
        return blocks.size();
    }

    /** Tamaño tras girarla {@code quarters} cuartos de vuelta: ancho y fondo se cambian en los giros impares. */
    public int[] rotatedSize(int quarters) {
        return Math.floorMod(quarters, 2) == 1 ? new int[]{depth, height, width} : new int[]{width, height, depth};
    }
}
